package com.example.data.apps

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.ApkEntryCategory
import com.example.model.DecompiledApkEntry
import com.example.model.DecompiledApkResult
import com.example.model.DecompiledClassSource
import com.example.model.DecompiledDexClassSummary
import com.example.model.DecompiledEntryPreview
import com.example.model.DecompiledManifestHighlights
import com.example.model.DexSummaryInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * High-speed APK decompiler engine powered by O(1) ZipFile central-directory access,
 * parallel coroutine DEX/AXML decoding, and lazy on-demand class disassembly.
 */
class ApkDecompilerEngine(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) {

    class ActiveSession(
        val result: DecompiledApkResult,
        val apkFile: File,
        val deleteOnClose: Boolean,
        val dexArchives: Map<String, ParsedDexArchive>
    ) {
        fun close() {
            if (deleteOnClose) {
                runCatching { apkFile.delete() }
            }
        }
    }

    @Volatile
    private var currentSession: ActiveSession? = null

    fun closeCurrentSession() {
        currentSession?.close()
        currentSession = null
    }

    suspend fun decompileInstalledApk(
        apkPath: String,
        appLabel: String? = null
    ): Result<DecompiledApkResult> = withContext(ioDispatcher) {
        try {
            val file = File(apkPath)
            require(file.exists() && file.canRead()) {
                "APK file is not readable at $apkPath."
            }
            val label = appLabel?.takeIf { it.isNotBlank() } ?: file.name
            Result.success(decompileFileInternal(file = file, sourceLabel = label, deleteOnClose = false))
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun decompileUri(uri: Uri): Result<DecompiledApkResult> = withContext(ioDispatcher) {
        try {
            val sessionsDir = File(context.cacheDir, "decompile_sessions").apply { mkdirs() }
            // Clean up any stale files from prior runs
            sessionsDir.listFiles()?.forEach { old ->
                if (old.isFile && old.name != currentSession?.apkFile?.name) {
                    runCatching { old.delete() }
                }
            }

            val displayName = resolveDisplayName(uri) ?: "selected.apk"
            val workFile = File(sessionsDir, "apk_${UUID.randomUUID()}.apk")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BufferedOutputStream(workFile.outputStream(), COPY_BUFFER_BYTES).use { out ->
                        val buffer = ByteArray(COPY_BUFFER_BYTES)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            out.write(buffer, 0, read)
                        }
                        out.flush()
                    }
                } ?: error("Unable to open selected APK file.")

                require(workFile.exists() && workFile.length() > 0L) {
                    "Selected APK file is empty."
                }
                Result.success(decompileFileInternal(file = workFile, sourceLabel = displayName, deleteOnClose = true))
            } catch (t: Throwable) {
                runCatching { workFile.delete() }
                throw t
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private suspend fun decompileFileInternal(
        file: File,
        sourceLabel: String,
        deleteOnClose: Boolean
    ): DecompiledApkResult {
        val startNs = System.nanoTime()
        var manifestBytes: ByteArray? = null
        val dexPayloads = linkedMapOf<String, ByteArray>()
        val entries = ArrayList<DecompiledApkEntry>(256)
        val abis = linkedSetOf<String>()
        var totalUncompressed = 0L

        ZipFile(file).use { zip ->
            val enum = zip.entries()
            while (enum.hasMoreElements()) {
                val entry = enum.nextElement()
                if (entry.isDirectory) continue
                val name = entry.name
                val size = entry.size.coerceAtLeast(0L)
                totalUncompressed += size

                val category = categorizeEntry(name)
                if (category == ApkEntryCategory.NATIVE_LIBS) {
                    val parts = name.split('/')
                    if (parts.size >= 3 && parts[0] == "lib") {
                        abis.add(parts[1])
                    }
                }

                val isXml = name.endsWith(".xml", ignoreCase = true)
                entries.add(
                    DecompiledApkEntry(
                        path = name,
                        compressedSize = entry.compressedSize.coerceAtLeast(0L),
                        uncompressedSize = size,
                        crc32 = entry.crc,
                        category = category,
                        isBinaryXml = isXml
                    )
                )

                if (name == "AndroidManifest.xml") {
                    manifestBytes = zip.getInputStream(entry).use { it.readBytes() }
                } else if (DEX_FILE_REGEX.matches(name)) {
                    dexPayloads[name] = zip.getInputStream(entry).use { it.readBytes() }
                }
            }
        }

        require(entries.isNotEmpty() && (manifestBytes != null || dexPayloads.isNotEmpty())) {
            "Selected file is not a valid Android APK archive."
        }

        val (manifestXml, manifestHighlights, dexArchives, dexSummaries, allClasses, sampleStrings) =
            coroutineScope {
                val manifestJob = async(computeDispatcher) {
                    val raw = manifestBytes
                    if (raw != null) {
                        BinaryXmlDecoder.decodeManifest(raw)
                    } else {
                        "<!-- AndroidManifest.xml not found -->" to emptyHighlights()
                    }
                }

                val dexJobs = dexPayloads.entries.sortedBy { it.key }.map { (dexName, rawBytes) ->
                    async(computeDispatcher) {
                        val archive = ParsedDexArchive(dexName, rawBytes)
                        val summary = archive.summaryInfo()
                        val classes = archive.readAllClassSummaries()
                        val samples = archive.readSampleStrings(150)
                        DexParseBundle(archive, summary, classes, samples)
                    }
                }

                val (decodedManifest, highlights) = manifestJob.await()
                val bundles = dexJobs.awaitAll()

                val archiveMap = LinkedHashMap<String, ParsedDexArchive>(bundles.size)
                val summaryList = ArrayList<DexSummaryInfo>(bundles.size)
                val classList = ArrayList<DecompiledDexClassSummary>(
                    bundles.sumOf { it.classes.size }
                )
                val stringList = ArrayList<String>(400)

                bundles.forEach { b ->
                    archiveMap[b.archive.fileName] = b.archive
                    summaryList.add(b.summary)
                    classList.addAll(b.classes)
                    if (stringList.size < 400) {
                        stringList.addAll(b.samples.take(400 - stringList.size))
                    }
                }

                classList.sortWith(compareBy({ it.packageName }, { it.simpleName }))
                entries.sortWith(compareBy({ it.category.ordinal }, { it.path }))

                DecompileComputeResult(
                    manifestXml = decodedManifest,
                    highlights = highlights,
                    dexArchives = archiveMap,
                    dexSummaries = summaryList,
                    classes = classList,
                    sampleStrings = stringList.distinct()
                )
            }

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        val pkgName = manifestHighlights.packageName
            ?: entries.firstOrNull()?.path?.let { sourceLabel.removeSuffix(".apk") }
            ?: "unknown.package"

        val result = DecompiledApkResult(
            sessionId = UUID.randomUUID().toString(),
            sourceLabel = sourceLabel,
            packageName = pkgName,
            versionName = manifestHighlights.versionName ?: "Unknown",
            apkSizeBytes = file.length(),
            elapsedMillis = elapsedMs,
            manifestXml = manifestXml,
            manifestHighlights = manifestHighlights,
            dexSummaries = dexSummaries,
            classes = allClasses,
            entries = entries,
            nativeAbis = abis.sorted(),
            sampleStrings = sampleStrings,
            totalStringCount = dexSummaries.sumOf { it.stringCount },
            totalMethodCount = dexSummaries.sumOf { it.methodCount },
            totalUncompressedBytes = totalUncompressed
        )

        closeCurrentSession()
        currentSession = ActiveSession(
            result = result,
            apkFile = file,
            deleteOnClose = deleteOnClose,
            dexArchives = dexArchives
        )

        return result
    }

    suspend fun decompileClass(classSummary: DecompiledDexClassSummary): Result<DecompiledClassSource> =
        withContext(computeDispatcher) {
            try {
                val session = currentSession ?: error("No active APK decompile session.")
                val dex = session.dexArchives[classSummary.dexFileName]
                    ?: error("DEX archive ${classSummary.dexFileName} not loaded.")
                Result.success(dex.decompileClass(classSummary))
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    suspend fun searchStrings(query: String, limit: Int = 250): List<String> =
        withContext(computeDispatcher) {
            val session = currentSession ?: return@withContext emptyList()
            if (query.isBlank()) return@withContext session.result.sampleStrings
            val out = LinkedHashSet<String>()
            for (archive in session.dexArchives.values) {
                val matches = archive.searchStrings(query, limit = limit - out.size)
                out.addAll(matches)
                if (out.size >= limit) break
            }
            out.toList()
        }

    suspend fun readEntryPreview(entryPath: String): Result<DecompiledEntryPreview> =
        withContext(ioDispatcher) {
            try {
                val session = currentSession ?: error("No active APK decompile session.")
                if (entryPath == "AndroidManifest.xml") {
                    return@withContext Result.success(
                        DecompiledEntryPreview(
                            path = entryPath,
                            content = session.result.manifestXml,
                            isDecodedXml = true,
                            truncated = false
                        )
                    )
                }

                ZipFile(session.apkFile).use { zip ->
                    val entry = zip.getEntry(entryPath) ?: error("Entry $entryPath not found in APK.")
                    val (raw, truncated) = zip.getInputStream(entry).use { input ->
                        readBoundedPreviewBytes(input, MAX_PREVIEW_BYTES)
                    }

                    if (entryPath.endsWith(".xml", ignoreCase = true) && BinaryXmlDecoder.isBinaryXml(raw)) {
                        val fullRaw = if (truncated) {
                            zip.getInputStream(entry).use { it.readBytes() }
                        } else {
                            raw
                        }
                        val decoded = BinaryXmlDecoder.decodeXml(fullRaw)
                        return@withContext Result.success(
                            DecompiledEntryPreview(
                                path = entryPath,
                                content = decoded.take(MAX_PREVIEW_CHARS),
                                isDecodedXml = true,
                                truncated = decoded.length > MAX_PREVIEW_CHARS
                            )
                        )
                    }

                    val isTextLike = isReadableTextEntry(entryPath, raw)
                    val displaySize = if (entry.size >= 0L) entry.size else raw.size.toLong()
                    val rawText = if (isTextLike) raw.toString(Charsets.UTF_8) else null
                    val content = if (rawText != null) {
                        rawText.take(MAX_PREVIEW_CHARS)
                    } else {
                        buildHexPreview(entryPath, displaySize, raw)
                    }
                    Result.success(
                        DecompiledEntryPreview(
                            path = entryPath,
                            content = content,
                            isDecodedXml = false,
                            truncated = truncated || (rawText != null && rawText.length > MAX_PREVIEW_CHARS)
                        )
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    internal fun readBoundedPreviewBytes(
        input: java.io.InputStream,
        maxBytes: Int = MAX_PREVIEW_BYTES
    ): Pair<ByteArray, Boolean> {
        val baos = ByteArrayOutputStream(minOf(maxBytes, 16 * 1024))
        val chunk = ByteArray(8 * 1024)
        var remaining = maxBytes
        while (remaining > 0) {
            val read = input.read(chunk, 0, minOf(chunk.size, remaining))
            if (read <= 0) break
            baos.write(chunk, 0, read)
            remaining -= read
        }
        val truncated = if (remaining == 0) input.read() != -1 else false
        return baos.toByteArray() to truncated
    }

    suspend fun exportDecompiledZip(destUri: Uri): Result<Long> = withContext(ioDispatcher) {
        try {
            val session = currentSession ?: error("No active APK decompile session.")
            val result = session.result
            var exportedEntries = 0L

            context.contentResolver.openOutputStream(destUri)?.let { rawOut ->
                ZipOutputStream(BufferedOutputStream(rawOut, COPY_BUFFER_BYTES)).use { zos ->
                    zos.setLevel(Deflater.BEST_SPEED)
                    val writtenEntries = HashSet<String>(512)

                    fun writeUniqueEntry(name: String, bytes: ByteArray) {
                        if (!writtenEntries.add(name)) return
                        zos.putNextEntry(ZipEntry(name))
                        zos.write(bytes)
                        zos.closeEntry()
                        exportedEntries++
                    }

                    // 1. Write decoded AndroidManifest.xml
                    writeUniqueEntry("AndroidManifest.xml", result.manifestXml.toByteArray(Charsets.UTF_8))

                    // 2. Write decompile summary report
                    writeUniqueEntry("decompile-report.txt", buildExportSummary(result).toByteArray(Charsets.UTF_8))

                    // 3. Copy & decode XML resources from APK (stream binary entries to avoid OOM on large APKs)
                    val copyBuffer = ByteArray(COPY_BUFFER_BYTES)
                    ZipFile(session.apkFile).use { zip ->
                        val entries = zip.entries()
                        while (entries.hasMoreElements()) {
                            currentCoroutineContext().ensureActive()
                            val e = entries.nextElement()
                            if (e.isDirectory || e.name in writtenEntries) continue
                            if (e.name.endsWith(".xml", ignoreCase = true)) {
                                val data = zip.getInputStream(e).use { it.readBytes() }
                                if (BinaryXmlDecoder.isBinaryXml(data)) {
                                    writeUniqueEntry(
                                        e.name,
                                        BinaryXmlDecoder.decodeXml(data).toByteArray(Charsets.UTF_8)
                                    )
                                } else {
                                    writeUniqueEntry(e.name, data)
                                }
                            } else if (writtenEntries.add(e.name)) {
                                zos.putNextEntry(ZipEntry(e.name))
                                zip.getInputStream(e).use { input ->
                                    var read = input.read(copyBuffer)
                                    while (read != -1) {
                                        currentCoroutineContext().ensureActive()
                                        zos.write(copyBuffer, 0, read)
                                        read = input.read(copyBuffer)
                                    }
                                }
                                zos.closeEntry()
                                exportedEntries++
                            }
                        }
                    }

                    // 4. Write decompiled Java-pseudocode & Smali sources for app classes (capped for speed)
                    val targetPkgPrefix = result.packageName.substringBeforeLast('.').ifBlank { result.packageName }
                    val priorityClasses = result.classes
                        .sortedByDescending { it.className.startsWith(targetPkgPrefix) }
                        .take(MAX_EXPORT_CLASSES)

                    priorityClasses.forEach { cls ->
                        currentCoroutineContext().ensureActive()
                        val dex = session.dexArchives[cls.dexFileName] ?: return@forEach
                        val relPath = cls.className.replace('.', '/')
                        val javaPath = "sources/java/$relPath.java"
                        val smaliPath = "sources/smali/$relPath.smali"
                        if (javaPath in writtenEntries && smaliPath in writtenEntries) return@forEach
                        val src = dex.decompileClass(cls)
                        writeUniqueEntry(javaPath, src.javaPseudocode.toByteArray(Charsets.UTF_8))
                        writeUniqueEntry(smaliPath, src.smaliCode.toByteArray(Charsets.UTF_8))
                    }
                }
            } ?: error("Unable to open destination file for decompiled archive.")

            Result.success(exportedEntries)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun buildExportSummary(result: DecompiledApkResult): String = buildString {
        appendLine("Bonnet Fast APK Decompiler Report")
        appendLine("Source: ${result.sourceLabel}")
        appendLine("Package: ${result.packageName}")
        appendLine("Version: ${result.versionName}")
        appendLine("Decompile Time: ${result.elapsedMillis} ms")
        appendLine("DEX Files: ${result.dexSummaries.size}")
        appendLine("Classes: ${result.classes.size}")
        appendLine("Methods: ${result.totalMethodCount}")
        appendLine("Strings: ${result.totalStringCount}")
        appendLine("Native ABIs: ${result.nativeAbis.joinToString(", ").ifEmpty { "None" }}")
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun emptyHighlights() = DecompiledManifestHighlights(
        packageName = null,
        versionName = null,
        versionCode = null,
        minSdk = null,
        targetSdk = null,
        permissions = emptyList(),
        activities = emptyList(),
        services = emptyList(),
        receivers = emptyList(),
        providers = emptyList()
    )

    private fun isReadableTextEntry(path: String, bytes: ByteArray): Boolean {
        val ext = path.substringAfterLast('.', "").lowercase()
        if (ext in TEXT_EXTENSIONS) return true
        if (ext in BINARY_EXTENSIONS) return false
        if (bytes.isEmpty()) return true
        var controlCount = 0
        val sampleSize = minOf(bytes.size, 512)
        for (i in 0 until sampleSize) {
            val b = bytes[i].toInt() and 0xFF
            if (b == 0) return false
            if (b < 0x09 || (b in 0x0E..0x1F)) controlCount++
        }
        return controlCount * 10 < sampleSize
    }

    private fun buildHexPreview(path: String, fullSize: Long, bytes: ByteArray): String = buildString {
        appendLine("// Binary entry: $path ($fullSize bytes)")
        appendLine("// Showing first ${minOf(bytes.size, 512)} bytes in hex")
        appendLine()
        val limit = minOf(bytes.size, 512)
        var offset = 0
        while (offset < limit) {
            append(String.format("%04X: ", offset))
            val end = minOf(offset + 16, limit)
            for (i in offset until end) {
                append(String.format("%02X ", bytes[i].toInt() and 0xFF))
            }
            for (i in end until offset + 16) append("   ")
            append(" |")
            for (i in offset until end) {
                val c = bytes[i].toInt() and 0xFF
                append(if (c in 32..126) c.toChar() else '.')
            }
            appendLine('|')
            offset += 16
        }
    }

    private fun categorizeEntry(path: String): ApkEntryCategory = when {
        path == "AndroidManifest.xml" -> ApkEntryCategory.MANIFEST
        DEX_FILE_REGEX.matches(path) -> ApkEntryCategory.DEX
        path.startsWith("res/") || path == "resources.arsc" -> ApkEntryCategory.RESOURCES
        path.startsWith("lib/") && path.endsWith(".so", ignoreCase = true) -> ApkEntryCategory.NATIVE_LIBS
        path.startsWith("assets/") -> ApkEntryCategory.ASSETS
        path.startsWith("META-INF/") -> ApkEntryCategory.SIGNATURES
        else -> ApkEntryCategory.OTHER
    }

    private data class DexParseBundle(
        val archive: ParsedDexArchive,
        val summary: DexSummaryInfo,
        val classes: List<DecompiledDexClassSummary>,
        val samples: List<String>
    )

    private data class DecompileComputeResult(
        val manifestXml: String,
        val highlights: DecompiledManifestHighlights,
        val dexArchives: Map<String, ParsedDexArchive>,
        val dexSummaries: List<DexSummaryInfo>,
        val classes: List<DecompiledDexClassSummary>,
        val sampleStrings: List<String>
    )

    private companion object {
        const val COPY_BUFFER_BYTES = 128 * 1024
        const val MAX_PREVIEW_BYTES = 256 * 1024
        const val MAX_PREVIEW_CHARS = 48_000
        const val MAX_EXPORT_CLASSES = 500
        val DEX_FILE_REGEX = Regex("^classes\\d*\\.dex$", RegexOption.IGNORE_CASE)
        val TEXT_EXTENSIONS = setOf(
            "xml", "txt", "json", "properties", "pro", "cfg", "conf",
            "mf", "sf", "version", "html", "css", "js", "md", "yaml", "yml"
        )
        val BINARY_EXTENSIONS = setOf(
            "so", "dex", "arsc", "png", "webp", "jpg", "jpeg", "gif", "ico",
            "ttf", "otf", "woff", "woff2", "ogg", "mp3", "mp4", "wav",
            "rsa", "dsa", "ec", "kotlin_builtins", "kotlin_module", "bin"
        )
    }
}
