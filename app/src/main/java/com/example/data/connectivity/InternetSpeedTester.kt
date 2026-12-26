package com.example.data.connectivity

import com.example.BuildConfig
import com.example.model.SpeedTestPhase
import com.example.model.SpeedTestState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.IOException
import java.util.Collections
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.max

data class SpeedTestDownloadEndpoint(
    val serverLabel: String,
    val url: String
)

data class SpeedTestEndpoints(
    val serverLabel: String = DEFAULT_SERVER_LABEL,
    val pingUrl: String = DEFAULT_PING_URL,
    val fallbackPingUrl: String = DEFAULT_FALLBACK_PING_URL,
    val downloadUrl: String = DEFAULT_DOWNLOAD_URL,
    val uploadUrl: String = DEFAULT_UPLOAD_URL,
    val fallbackDownloadEndpoints: List<SpeedTestDownloadEndpoint> = if (downloadUrl == DEFAULT_DOWNLOAD_URL) {
        DEFAULT_FALLBACK_DOWNLOAD_ENDPOINTS
    } else {
        emptyList()
    },
    val fallbackUploadUrls: List<String> = if (uploadUrl == DEFAULT_UPLOAD_URL) {
        DEFAULT_FALLBACK_UPLOAD_URLS
    } else {
        emptyList()
    }
) {
    companion object {
        const val DEFAULT_SERVER_LABEL = "Cloudflare Edge (HTTPS)"
        const val DEFAULT_PING_URL = "https://speed.cloudflare.com/__down?bytes=0"
        const val DEFAULT_FALLBACK_PING_URL = "https://www.google.com/generate_204"
        const val DEFAULT_DOWNLOAD_URL = "https://speed.cloudflare.com/__down?bytes=15000000"
        const val DEFAULT_UPLOAD_URL = "https://speed.cloudflare.com/__up"

        val DEFAULT_FALLBACK_DOWNLOAD_ENDPOINTS: List<SpeedTestDownloadEndpoint> = listOf(
            SpeedTestDownloadEndpoint("OVHcloud Edge (HTTPS)", "https://proof.ovh.net/files/10Mb.dat"),
            SpeedTestDownloadEndpoint("CacheFly CDN (HTTPS)", "https://cachefly.cachefly.net/100mb.test"),
            SpeedTestDownloadEndpoint("Hetzner Edge (HTTPS)", "https://nbg1-speed.hetzner.com/100MB.bin")
        )

        val DEFAULT_FALLBACK_UPLOAD_URLS: List<String> = listOf(
            "https://h3.speed.cloudflare.com/__up"
        )
    }
}

class InternetSpeedTester(
    private val okHttpClient: OkHttpClient = defaultOkHttpClient(),
    private val endpoints: SpeedTestEndpoints = SpeedTestEndpoints(),
    private val pingCount: Int = 5,
    private val downloadDurationMs: Long = 5_000L,
    private val uploadDurationMs: Long = 4_500L,
    private val parallelDownloadStreams: Int = 3,
    private val parallelUploadStreams: Int = 2,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    fun runSpeedTest(transportLabel: String): Flow<SpeedTestState> = flow {
        val activeCalls = Collections.synchronizedSet(mutableSetOf<Call>())
        var state = SpeedTestState(
            phase = SpeedTestPhase.PING,
            progress = 0.02f,
            serverLabel = endpoints.serverLabel,
            transportLabel = transportLabel
        )
        emit(state)

        try {
            // 1. Ping & Jitter measurement
            val pingSamples = measurePingSamples(activeCalls) { completedCount ->
                val pingFraction = (completedCount.toFloat() / pingCount.coerceAtLeast(1)) * 0.14f
                state = state.copy(progress = (0.02f + pingFraction).coerceIn(0f, 0.16f))
                emit(state)
            }
            if (pingSamples.isEmpty()) {
                throw IOException("Unable to reach speed test server. Check your internet connection.")
            }

            // Drop the first cold TLS handshake RTT when multiple samples exist
            val steadyRtts = if (pingSamples.size > 2) pingSamples.drop(1) else pingSamples
            val pingMs = median(steadyRtts)
            val jitterMs = computeJitter(steadyRtts)

            state = state.copy(
                phase = SpeedTestPhase.DOWNLOAD,
                pingMs = pingMs,
                jitterMs = jitterMs,
                liveMbps = 0.0,
                progress = 0.16f
            )
            emit(state)

            // 2. Download Throughput measurement
            val totalTransferred = AtomicLong(0L)
            val downloadResult = measureDownload(
                activeCalls = activeCalls,
                totalTransferred = totalTransferred
            ) { liveMbps, phaseProgress, peakMbps, samples, bytesTotal, activeServer ->
                state = state.copy(
                    phase = SpeedTestPhase.DOWNLOAD,
                    serverLabel = activeServer,
                    liveMbps = liveMbps,
                    downloadMbps = liveMbps,
                    peakDownloadMbps = peakMbps,
                    progress = 0.16f + phaseProgress * 0.44f,
                    bytesTransferred = bytesTotal,
                    downloadSamples = samples
                )
                emit(state)
            }

            state = state.copy(
                phase = SpeedTestPhase.UPLOAD,
                serverLabel = downloadResult.activeServerLabel ?: state.serverLabel,
                downloadMbps = downloadResult.sustainedMbps,
                peakDownloadMbps = downloadResult.peakMbps,
                downloadSamples = downloadResult.samples,
                bytesTransferred = totalTransferred.get(),
                liveMbps = 0.0,
                progress = 0.60f
            )
            emit(state)

            // 3. Upload Throughput measurement
            val uploadResult = measureUpload(
                activeCalls = activeCalls,
                totalTransferred = totalTransferred
            ) { liveMbps, phaseProgress, peakMbps, samples, bytesTotal ->
                state = state.copy(
                    phase = SpeedTestPhase.UPLOAD,
                    liveMbps = liveMbps,
                    uploadMbps = liveMbps,
                    peakUploadMbps = peakMbps,
                    progress = 0.60f + phaseProgress * 0.38f,
                    bytesTransferred = bytesTotal,
                    uploadSamples = samples
                )
                emit(state)
            }

            emit(
                state.copy(
                    phase = SpeedTestPhase.COMPLETED,
                    serverLabel = downloadResult.activeServerLabel ?: state.serverLabel,
                    liveMbps = 0.0,
                    progress = 1f,
                    pingMs = pingMs,
                    jitterMs = jitterMs,
                    downloadMbps = downloadResult.sustainedMbps,
                    uploadMbps = uploadResult.sustainedMbps,
                    peakDownloadMbps = downloadResult.peakMbps,
                    peakUploadMbps = uploadResult.peakMbps,
                    bytesTransferred = totalTransferred.get(),
                    downloadSamples = downloadResult.samples,
                    uploadSamples = uploadResult.samples,
                    completedAtMillis = System.currentTimeMillis(),
                    errorMessage = null
                )
            )
        } catch (ce: CancellationException) {
            cancelAllCalls(activeCalls)
            throw ce
        } catch (t: Throwable) {
            cancelAllCalls(activeCalls)
            emit(
                state.copy(
                    phase = SpeedTestPhase.ERROR,
                    liveMbps = 0.0,
                    errorMessage = mapNetworkError(t)
                )
            )
        } finally {
            cancelAllCalls(activeCalls)
        }
    }.flowOn(ioDispatcher)

    private suspend fun measurePingSamples(
        activeCalls: MutableSet<Call>,
        onStep: suspend (Int) -> Unit
    ): List<Double> {
        val rtts = mutableListOf<Double>()
        var activeUrl = endpoints.pingUrl
        for (i in 0 until pingCount.coerceAtLeast(1)) {
            var rtt = executeSinglePing(activeUrl, activeCalls)
            if (rtt == null && i == 0 && endpoints.fallbackPingUrl.isNotBlank()) {
                rtt = executeSinglePing(endpoints.fallbackPingUrl, activeCalls)
                if (rtt != null) {
                    activeUrl = endpoints.fallbackPingUrl
                }
            }
            if (rtt != null) {
                rtts.add(rtt)
            }
            onStep(i + 1)
        }
        return rtts
    }

    private fun Request.Builder.applySpeedTestHeaders(url: String): Request.Builder {
        header("Cache-Control", "no-store, no-cache")
        header("Accept", "*/*")
        header("Accept-Encoding", "identity")
        if (url.contains("speed.cloudflare.com", ignoreCase = true)) {
            header("Origin", "https://speed.cloudflare.com")
            header("Referer", "https://speed.cloudflare.com/")
        }
        return this
    }

    private fun executeSinglePing(url: String, activeCalls: MutableSet<Call>): Double? {
        val request = Request.Builder()
            .url(url)
            .applySpeedTestHeaders(url)
            .get()
            .build()
        val call = okHttpClient.newCall(request)
        activeCalls.add(call)
        return try {
            val startNs = System.nanoTime()
            call.execute().use { response ->
                response.body?.bytes()
                if (response.isSuccessful || response.code in 200..299) {
                    (System.nanoTime() - startNs) / 1_000_000.0
                } else {
                    null
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        } finally {
            activeCalls.remove(call)
        }
    }

    private data class TransferResult(
        val sustainedMbps: Double,
        val peakMbps: Double,
        val samples: List<Float>,
        val activeServerLabel: String? = null
    )

    private suspend fun measureDownload(
        activeCalls: MutableSet<Call>,
        totalTransferred: AtomicLong,
        onTick: suspend (
            liveMbps: Double,
            phaseProgress: Float,
            peakMbps: Double,
            samples: List<Float>,
            bytesTotal: Long,
            activeServerLabel: String
        ) -> Unit
    ): TransferResult = coroutineScope {
        val candidates = buildList {
            add(SpeedTestDownloadEndpoint(endpoints.serverLabel, endpoints.downloadUrl))
            addAll(endpoints.fallbackDownloadEndpoints)
        }
        val activeCandidateIndex = AtomicInteger(0)
        val activeServerLabel = AtomicReference(candidates.first().serverLabel)
        val phaseBytes = AtomicLong(0L)
        val firstDataNs = AtomicLong(0L)
        val firstError = Collections.synchronizedList(mutableListOf<Throwable>())
        val phaseStopping = AtomicBoolean(false)
        val startNs = System.nanoTime()
        val durationNs = downloadDurationMs * 1_000_000L
        val warmupNs = minOf(350_000_000L, durationNs / 4L)
        var warmupBytes = 0L
        var warmupCaptured = false

        val workers = (0 until parallelDownloadStreams.coerceAtLeast(1)).map {
            async(ioDispatcher) {
                val buffer = ByteArray(32 * 1024)
                while (isActive && (System.nanoTime() - startNs) < durationNs) {
                    val idx = activeCandidateIndex.get()
                    if (idx >= candidates.size) break
                    val candidate = candidates[idx]
                    val req = Request.Builder()
                        .url(candidate.url)
                        .applySpeedTestHeaders(candidate.url)
                        .get()
                        .build()
                    val call = okHttpClient.newCall(req)
                    activeCalls.add(call)
                    try {
                        call.execute().use { resp ->
                            if (!resp.isSuccessful) {
                                val error = IOException("Download server returned HTTP ${resp.code}")
                                if (phaseBytes.get() == 0L && idx + 1 < candidates.size) {
                                    firstError.add(error)
                                    activeCandidateIndex.compareAndSet(idx, idx + 1)
                                    return@use
                                }
                                throw error
                            }
                            activeServerLabel.set(candidate.serverLabel)
                            val stream = resp.body?.byteStream()
                                ?: throw IOException("Empty download stream")
                            stream.use { input ->
                                while (isActive && (System.nanoTime() - startNs) < durationNs) {
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    if (read > 0) {
                                        firstDataNs.compareAndSet(0L, System.nanoTime())
                                        phaseBytes.addAndGet(read.toLong())
                                        totalTransferred.addAndGet(read.toLong())
                                    }
                                }
                            }
                        }
                    } catch (t: Throwable) {
                        if (t is CancellationException) throw t
                        if (phaseStopping.get()) break
                        if (phaseBytes.get() == 0L) {
                            firstError.add(t)
                            if (idx + 1 < candidates.size) {
                                activeCandidateIndex.compareAndSet(idx, idx + 1)
                                continue
                            }
                        }
                        break
                    } finally {
                        activeCalls.remove(call)
                    }
                }
            }
        }

        // Cancel remaining active streaming calls cleanly right after deadline if blocked on read
        val watchdog = launch(ioDispatcher) {
            delay(downloadDurationMs + 250L)
            phaseStopping.set(true)
            cancelAllCalls(activeCalls)
        }

        val samples = mutableListOf<Float>()
        val recentSnapshots = ArrayDeque<Pair<Long, Long>>()
        var peakMbps = 0.0
        var lastTickTimeNs = startNs

        while (isActive) {
            val nowNs = System.nanoTime()
            val elapsedNs = nowNs - startNs
            val currentBytes = phaseBytes.get()
            if (!warmupCaptured && elapsedNs >= warmupNs) {
                warmupBytes = currentBytes
                warmupCaptured = true
            }

            recentSnapshots.addLast(nowNs to currentBytes)
            while (recentSnapshots.size > 1 && (nowNs - recentSnapshots.first().first) > 480_000_000L) {
                recentSnapshots.removeFirst()
            }
            val oldest = recentSnapshots.first()
            val windowDeltaNs = (nowNs - oldest.first).coerceAtLeast(1_000_000L)
            val windowDeltaBytes = (currentBytes - oldest.second).coerceAtLeast(0L)
            val liveMbps = if (nowNs == lastTickTimeNs && currentBytes == 0L) {
                0.0
            } else {
                bytesToMbps(windowDeltaBytes, windowDeltaNs)
            }
            if (liveMbps > peakMbps) peakMbps = liveMbps
            if (samples.size >= 40) {
                samples.removeAt(0)
            }
            samples.add(liveMbps.toFloat())

            val phaseProgress = (elapsedNs.toFloat() / durationNs.toFloat()).coerceIn(0f, 1f)
            onTick(
                liveMbps,
                phaseProgress,
                peakMbps,
                samples.toList(),
                totalTransferred.get(),
                activeServerLabel.get()
            )

            if (elapsedNs >= durationNs || workers.all { it.isCompleted }) break
            lastTickTimeNs = nowNs
            delay(120L)
        }

        watchdog.cancel()
        phaseStopping.set(true)
        cancelAllCalls(activeCalls)
        workers.awaitAll()

        val endNs = System.nanoTime()
        val dataStartNs = firstDataNs.get().takeIf { it > 0L } ?: startNs
        val effectiveElapsedNs = (endNs - dataStartNs).coerceAtLeast(1_000_000L)
        val finalElapsedNs = (endNs - startNs).coerceAtLeast(1_000_000L)
        val totalPhaseBytes = phaseBytes.get()
        if (totalPhaseBytes <= 0L && firstError.isNotEmpty()) {
            throw firstError.last()
        }
        val measuredBytes = if (dataStartNs == startNs && warmupCaptured && finalElapsedNs > warmupNs + 400_000_000L) {
            (totalPhaseBytes - warmupBytes).coerceAtLeast(totalPhaseBytes / 2)
        } else {
            totalPhaseBytes
        }
        val measuredDurationNs = if (dataStartNs == startNs && warmupCaptured && finalElapsedNs > warmupNs + 400_000_000L) {
            finalElapsedNs - warmupNs
        } else {
            effectiveElapsedNs
        }
        val sustainedMbps = max(bytesToMbps(measuredBytes, measuredDurationNs), 0.0)
        TransferResult(
            sustainedMbps = sustainedMbps,
            peakMbps = max(peakMbps, sustainedMbps),
            samples = samples.toList(),
            activeServerLabel = activeServerLabel.get()
        )
    }

    private suspend fun measureUpload(
        activeCalls: MutableSet<Call>,
        totalTransferred: AtomicLong,
        onTick: suspend (
            liveMbps: Double,
            phaseProgress: Float,
            peakMbps: Double,
            samples: List<Float>,
            bytesTotal: Long
        ) -> Unit
    ): TransferResult = coroutineScope {
        val uploadCandidates = buildList {
            add(endpoints.uploadUrl)
            addAll(endpoints.fallbackUploadUrls)
        }
        val activeUploadIndex = AtomicInteger(0)
        val phaseBytes = AtomicLong(0L)
        val succeededUploads = AtomicInteger(0)
        val firstError = Collections.synchronizedList(mutableListOf<Throwable>())
        val phaseStopping = AtomicBoolean(false)
        val startNs = System.nanoTime()
        val durationNs = uploadDurationMs * 1_000_000L
        val warmupNs = minOf(350_000_000L, durationNs / 4L)
        var warmupBytes = 0L
        var warmupCaptured = false

        val workers = (0 until parallelUploadStreams.coerceAtLeast(1)).map {
            async(ioDispatcher) {
                var chunkBytes = 256L * 1024L
                while (isActive && (System.nanoTime() - startNs) < durationNs) {
                    val idx = activeUploadIndex.get()
                    if (idx >= uploadCandidates.size) break
                    val uploadUrl = uploadCandidates[idx]
                    val chunkStartNs = System.nanoTime()
                    val attemptBytes = AtomicLong(0L)
                    val body = CountingZeroRequestBody(
                        totalBytes = chunkBytes,
                        onBytesWritten = { delta ->
                            attemptBytes.addAndGet(delta)
                            phaseBytes.addAndGet(delta)
                            totalTransferred.addAndGet(delta)
                        }
                    )
                    val req = Request.Builder()
                        .url(uploadUrl)
                        .applySpeedTestHeaders(uploadUrl)
                        .post(body)
                        .build()
                    val call = okHttpClient.newCall(req)
                    activeCalls.add(call)
                    try {
                        call.execute().use { resp ->
                            resp.body?.close()
                            if (!resp.isSuccessful) {
                                val written = attemptBytes.getAndSet(0L)
                                if (written > 0L) {
                                    phaseBytes.addAndGet(-written)
                                    totalTransferred.addAndGet(-written)
                                }
                                val error = IOException("Upload server returned HTTP ${resp.code}")
                                if (succeededUploads.get() == 0 && idx + 1 < uploadCandidates.size) {
                                    firstError.add(error)
                                    activeUploadIndex.compareAndSet(idx, idx + 1)
                                    return@use
                                }
                                throw error
                            }
                            succeededUploads.incrementAndGet()
                        }
                    } catch (t: Throwable) {
                        val stoppedByDeadline = phaseStopping.get()
                        if (!stoppedByDeadline) {
                            val written = attemptBytes.getAndSet(0L)
                            if (written > 0L) {
                                phaseBytes.addAndGet(-written)
                                totalTransferred.addAndGet(-written)
                            }
                        }
                        if (t is CancellationException) throw t
                        if (stoppedByDeadline) break
                        if (succeededUploads.get() == 0) {
                            firstError.add(t)
                            if (idx + 1 < uploadCandidates.size) {
                                activeUploadIndex.compareAndSet(idx, idx + 1)
                                continue
                            }
                        }
                        break
                    } finally {
                        activeCalls.remove(call)
                    }
                    val chunkElapsedMs = (System.nanoTime() - chunkStartNs) / 1_000_000L
                    if (chunkElapsedMs < 800L && chunkBytes < 2L * 1024L * 1024L) {
                        chunkBytes = (chunkBytes * 2L).coerceAtMost(2L * 1024L * 1024L)
                    }
                }
            }
        }

        val watchdog = launch(ioDispatcher) {
            delay(uploadDurationMs + 350L)
            phaseStopping.set(true)
            cancelAllCalls(activeCalls)
        }

        val samples = mutableListOf<Float>()
        val recentSnapshots = ArrayDeque<Pair<Long, Long>>()
        var peakMbps = 0.0

        while (isActive) {
            val nowNs = System.nanoTime()
            val elapsedNs = nowNs - startNs
            val currentBytes = phaseBytes.get()
            if (!warmupCaptured && elapsedNs >= warmupNs) {
                warmupBytes = currentBytes
                warmupCaptured = true
            }

            recentSnapshots.addLast(nowNs to currentBytes)
            while (recentSnapshots.size > 1 && (nowNs - recentSnapshots.first().first) > 480_000_000L) {
                recentSnapshots.removeFirst()
            }
            val oldest = recentSnapshots.first()
            val windowDeltaNs = (nowNs - oldest.first).coerceAtLeast(1_000_000L)
            val windowDeltaBytes = (currentBytes - oldest.second).coerceAtLeast(0L)
            val liveMbps = bytesToMbps(windowDeltaBytes, windowDeltaNs)
            if (liveMbps > peakMbps) peakMbps = liveMbps
            if (samples.size >= 40) {
                samples.removeAt(0)
            }
            samples.add(liveMbps.toFloat())

            val phaseProgress = (elapsedNs.toFloat() / durationNs.toFloat()).coerceIn(0f, 1f)
            onTick(liveMbps, phaseProgress, peakMbps, samples.toList(), totalTransferred.get())

            if (elapsedNs >= durationNs || workers.all { it.isCompleted }) break
            delay(120L)
        }

        watchdog.cancel()
        phaseStopping.set(true)
        cancelAllCalls(activeCalls)
        workers.awaitAll()

        val finalElapsedNs = (System.nanoTime() - startNs).coerceAtLeast(1_000_000L)
        val totalPhaseBytes = phaseBytes.get()
        if (totalPhaseBytes <= 0L && firstError.isNotEmpty()) {
            throw firstError.first()
        }
        val measuredBytes = if (warmupCaptured && finalElapsedNs > warmupNs + 400_000_000L) {
            (totalPhaseBytes - warmupBytes).coerceAtLeast(totalPhaseBytes / 2)
        } else {
            totalPhaseBytes
        }
        val measuredDurationNs = if (warmupCaptured && finalElapsedNs > warmupNs + 400_000_000L) {
            finalElapsedNs - warmupNs
        } else {
            finalElapsedNs
        }
        val sustainedMbps = max(bytesToMbps(measuredBytes, measuredDurationNs), 0.0)
        TransferResult(
            sustainedMbps = sustainedMbps,
            peakMbps = max(peakMbps, sustainedMbps),
            samples = samples.toList()
        )
    }

    private fun cancelAllCalls(calls: MutableSet<Call>) {
        synchronized(calls) {
            calls.toList().forEach { runCatching { it.cancel() } }
            calls.clear()
        }
    }

    private class CountingZeroRequestBody(
        private val totalBytes: Long,
        private val onBytesWritten: (Long) -> Unit
    ) : RequestBody() {
        private val mediaType: MediaType = "application/octet-stream".toMediaType()
        private val chunk = ByteArray(32 * 1024)

        override fun contentType(): MediaType = mediaType

        override fun contentLength(): Long = totalBytes

        override fun writeTo(sink: BufferedSink) {
            var remaining = totalBytes
            while (remaining > 0L) {
                val toWrite = minOf(remaining, chunk.size.toLong()).toInt()
                sink.write(chunk, 0, toWrite)
                remaining -= toWrite
                onBytesWritten(toWrite.toLong())
            }
            sink.flush()
        }
    }

    private fun mapNetworkError(t: Throwable): String {
        val msg = t.message.orEmpty()
        return when {
            msg.contains("Unable to resolve host", ignoreCase = true) ->
                "DNS lookup failed. Check your internet connection and try again."
            msg.contains("timeout", ignoreCase = true) ->
                "Connection timed out while measuring network speed."
            msg.contains("HTTP 404", ignoreCase = true) ->
                "Speed test server returned HTTP 404 and fallback servers were unavailable. Please try again later."
            msg.isNotBlank() -> msg
            else -> "Network speed test could not be completed."
        }
    }

    companion object {
        internal fun bytesToMbps(bytes: Long, durationNs: Long): Double {
            if (bytes <= 0L || durationNs <= 0L) return 0.0
            val seconds = durationNs / 1_000_000_000.0
            return (bytes * 8.0) / (seconds * 1_000_000.0)
        }

        internal fun median(values: List<Double>): Double {
            if (values.isEmpty()) return 0.0
            val sorted = values.sorted()
            val mid = sorted.size / 2
            return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2.0
        }

        internal fun computeJitter(values: List<Double>): Double {
            if (values.size < 2) return 0.0
            var deltaSum = 0.0
            for (i in 1 until values.size) {
                deltaSum += abs(values[i] - values[i - 1])
            }
            return deltaSum / (values.size - 1)
        }

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "Bonnet-Android/${BuildConfig.VERSION_NAME}")
                    .build()
                chain.proceed(req)
            }
            .build()
    }
}
