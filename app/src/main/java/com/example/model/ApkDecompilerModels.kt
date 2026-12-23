package com.example.model

import androidx.compose.runtime.Immutable

enum class ApkEntryCategory(val label: String) {
    MANIFEST("Manifest"),
    DEX("DEX"),
    RESOURCES("Resources"),
    NATIVE_LIBS("Native Libs"),
    ASSETS("Assets"),
    SIGNATURES("META-INF"),
    OTHER("Other")
}

@Immutable
data class DecompiledApkEntry(
    val path: String,
    val compressedSize: Long,
    val uncompressedSize: Long,
    val crc32: Long,
    val category: ApkEntryCategory,
    val isBinaryXml: Boolean
)

@Immutable
data class DexSummaryInfo(
    val fileName: String,
    val dexVersion: String,
    val fileSizeBytes: Int,
    val stringCount: Int,
    val typeCount: Int,
    val protoCount: Int,
    val fieldCount: Int,
    val methodCount: Int,
    val classDefCount: Int
)

@Immutable
data class DecompiledDexClassSummary(
    val dexFileName: String,
    val descriptor: String,
    val className: String,
    val packageName: String,
    val simpleName: String,
    val superclassName: String?,
    val interfaces: List<String>,
    val accessFlags: Int,
    val sourceFile: String?,
    val classDataOffset: Int
)

@Immutable
data class DecompiledDexField(
    val name: String,
    val typeName: String,
    val modifiers: String,
    val isStatic: Boolean
)

@Immutable
data class DecompiledDexMethod(
    val name: String,
    val returnType: String,
    val parameterTypes: List<String>,
    val modifiers: String,
    val registersCount: Int,
    val insCount: Int,
    val instructionCount: Int,
    val smaliInstructions: List<String>,
    val pseudoStatements: List<String>
)

@Immutable
data class DecompiledClassSource(
    val summary: DecompiledDexClassSummary,
    val javaPseudocode: String,
    val smaliCode: String,
    val fields: List<DecompiledDexField>,
    val methods: List<DecompiledDexMethod>
)

@Immutable
data class DecompiledManifestHighlights(
    val packageName: String?,
    val versionName: String?,
    val versionCode: String?,
    val minSdk: String?,
    val targetSdk: String?,
    val permissions: List<String>,
    val activities: List<String>,
    val services: List<String>,
    val receivers: List<String>,
    val providers: List<String>
)

@Immutable
data class DecompiledApkResult(
    val sessionId: String,
    val sourceLabel: String,
    val packageName: String,
    val versionName: String,
    val apkSizeBytes: Long,
    val elapsedMillis: Long,
    val manifestXml: String,
    val manifestHighlights: DecompiledManifestHighlights,
    val dexSummaries: List<DexSummaryInfo>,
    val classes: List<DecompiledDexClassSummary>,
    val entries: List<DecompiledApkEntry>,
    val nativeAbis: List<String>,
    val sampleStrings: List<String>,
    val totalStringCount: Int,
    val totalMethodCount: Int,
    val totalUncompressedBytes: Long
)

@Immutable
data class DecompiledEntryPreview(
    val path: String,
    val content: String,
    val isDecodedXml: Boolean,
    val truncated: Boolean
)

enum class DecompilerTab(val label: String) {
    MANIFEST("Manifest"),
    CLASSES("Classes"),
    FILES("Files & Res"),
    STRINGS("Strings")
}
