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
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.max

data class SpeedTestEndpoints(
    val serverLabel: String = "Cloudflare Edge (HTTPS)",
    val pingUrl: String = "https://speed.cloudflare.com/__down?bytes=0",
    val fallbackPingUrl: String = "https://www.google.com/generate_204",
    val downloadUrl: String = "https://speed.cloudflare.com/__down?bytes=15000000",
    val uploadUrl: String = "https://speed.cloudflare.com/__up"
)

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
            ) { liveMbps, phaseProgress, peakMbps, samples, bytesTotal ->
                state = state.copy(
                    phase = SpeedTestPhase.DOWNLOAD,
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

    private fun executeSinglePing(url: String, activeCalls: MutableSet<Call>): Double? {
        val request = Request.Builder()
            .url(url)
            .header("Cache-Control", "no-store, no-cache")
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
        val samples: List<Float>
    )

    private suspend fun measureDownload(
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
        val phaseBytes = AtomicLong(0L)
        val firstError = Collections.synchronizedList(mutableListOf<Throwable>())
        val startNs = System.nanoTime()
        val durationNs = downloadDurationMs * 1_000_000L
        val warmupNs = minOf(350_000_000L, durationNs / 4L)
        var warmupBytes = 0L
        var warmupCaptured = false

        val workers = (0 until parallelDownloadStreams.coerceAtLeast(1)).map {
            async(ioDispatcher) {
                val buffer = ByteArray(32 * 1024)
                while (isActive && (System.nanoTime() - startNs) < durationNs) {
                    val req = Request.Builder()
                        .url(endpoints.downloadUrl)
                        .header("Cache-Control", "no-store")
                        .get()
                        .build()
                    val call = okHttpClient.newCall(req)
                    activeCalls.add(call)
                    try {
                        call.execute().use { resp ->
                            if (!resp.isSuccessful) {
                                throw IOException("Download server returned HTTP ${resp.code}")
                            }
                            val stream = resp.body?.byteStream()
                                ?: throw IOException("Empty download stream")
                            stream.use { input ->
                                while (isActive && (System.nanoTime() - startNs) < durationNs) {
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    phaseBytes.addAndGet(read.toLong())
                                    totalTransferred.addAndGet(read.toLong())
                                }
                            }
                        }
                    } catch (t: Throwable) {
                        if (t is CancellationException) throw t
                        if (phaseBytes.get() == 0L) {
                            firstError.add(t)
                        }
                        break
                    } finally {
                        activeCalls.remove(call)
                        if (call.isCanceled()) {
                            // Ensure stream aborts cleanly at duration cutoff
                        }
                    }
                }
            }
        }

        // Cancel remaining active streaming calls cleanly right after deadline if blocked on read
        val watchdog = launch(ioDispatcher) {
            delay(downloadDurationMs + 250L)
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
            onTick(liveMbps, phaseProgress, peakMbps, samples.toList(), totalTransferred.get())

            if (elapsedNs >= durationNs || workers.all { it.isCompleted }) break
            lastTickTimeNs = nowNs
            delay(120L)
        }

        watchdog.cancel()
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
        val phaseBytes = AtomicLong(0L)
        val firstError = Collections.synchronizedList(mutableListOf<Throwable>())
        val startNs = System.nanoTime()
        val durationNs = uploadDurationMs * 1_000_000L
        val warmupNs = minOf(350_000_000L, durationNs / 4L)
        var warmupBytes = 0L
        var warmupCaptured = false

        val workers = (0 until parallelUploadStreams.coerceAtLeast(1)).map {
            async(ioDispatcher) {
                var chunkBytes = 256L * 1024L
                while (isActive && (System.nanoTime() - startNs) < durationNs) {
                    val chunkStartNs = System.nanoTime()
                    val body = CountingZeroRequestBody(
                        totalBytes = chunkBytes,
                        onBytesWritten = { delta ->
                            phaseBytes.addAndGet(delta)
                            totalTransferred.addAndGet(delta)
                        }
                    )
                    val req = Request.Builder()
                        .url(endpoints.uploadUrl)
                        .header("Cache-Control", "no-store")
                        .post(body)
                        .build()
                    val call = okHttpClient.newCall(req)
                    activeCalls.add(call)
                    try {
                        call.execute().use { resp ->
                            resp.body?.close()
                            if (!resp.isSuccessful) {
                                throw IOException("Upload server returned HTTP ${resp.code}")
                            }
                        }
                    } catch (t: Throwable) {
                        if (t is CancellationException) throw t
                        if (phaseBytes.get() == 0L) {
                            firstError.add(t)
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
                    .header("User-Agent", "DeviceInfo-Android/${BuildConfig.VERSION_NAME}")
                    .build()
                chain.proceed(req)
            }
            .build()
    }
}
