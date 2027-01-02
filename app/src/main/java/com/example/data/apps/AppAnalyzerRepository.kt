package com.example.data.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.data.shizuku.ShizukuPrivilegeBridge
import com.example.data.update.ApkSecurityVerifier
import com.example.model.AppDetailedInspection
import com.example.model.AppPermissionEntry
import com.example.model.AppSigningCertificateInfo
import com.example.model.DecompiledApkResult
import com.example.model.DecompiledClassSource
import com.example.model.DecompiledDexClassSummary
import com.example.model.DecompiledEntryPreview
import com.example.model.HighRiskPermissions
import com.example.model.InstalledAppSummary
import com.example.model.PermissionProtectionCategory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.DSAPublicKey
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipFile

class AppAnalyzerRepository(
    private val context: Context,
    private val shizukuBridge: ShizukuPrivilegeBridge,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val decompilerEngine: ApkDecompilerEngine = ApkDecompilerEngine(context, ioDispatcher)
) {

    private val permissionCategoryCache = ConcurrentHashMap<String, PermissionProtectionCategory>()
    private val permissionLabelCache = ConcurrentHashMap<String, String>()
    private val abiCache = ConcurrentHashMap<String, List<String>>()

    fun isShizukuConnected(): Boolean = shizukuBridge.isReady()

    private fun resolveAppAbis(appInfo: ApplicationInfo?, apkPath: String?): List<String> {
        val cacheKey = apkPath ?: appInfo?.packageName ?: return emptyList()
        abiCache[cacheKey]?.let { return it }

        val abis = linkedSetOf<String>()

        // 1. Check split APK filenames for ABI splits (e.g. split_config.arm64_v8a.apk)
        appInfo?.splitSourceDirs?.forEach { splitPath ->
            val lower = File(splitPath).name.lowercase()
            when {
                "arm64_v8a" in lower || "arm64-v8a" in lower -> abis += "arm64-v8a"
                "armeabi_v7a" in lower || "armeabi-v7a" in lower -> abis += "armeabi-v7a"
                "x86_64" in lower -> abis += "x86_64"
                "x86" in lower -> abis += "x86"
            }
        }

        // 2. Inspect APK zip central directory for lib/<abi>/ entries when readable
        val candidateApks = buildList {
            if (!apkPath.isNullOrBlank()) add(apkPath)
            appInfo?.splitSourceDirs?.forEach { split ->
                val name = File(split).name.lowercase()
                if (name.contains("arm") || name.contains("x86")) add(split)
            }
        }
        candidateApks.forEach { path ->
            runCatching {
                val file = File(path)
                if (file.exists() && file.canRead()) {
                    ZipFile(file).use { zip ->
                        val entries = zip.entries()
                        while (entries.hasMoreElements()) {
                            val name = entries.nextElement().name
                            if (name.startsWith("lib/")) {
                                val abi = name.removePrefix("lib/").substringBefore('/')
                                if (abi.isNotBlank() && abi != name) {
                                    abis += abi
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Fallback to ApplicationInfo.nativeLibraryDir naming
        if (abis.isEmpty()) {
            appInfo?.nativeLibraryDir?.let { dirPath ->
                val dir = File(dirPath)
                val hasSoFiles = dir.exists() && (dir.listFiles()?.any { it.name.endsWith(".so") } == true)
                if (hasSoFiles) {
                    when (dir.name.lowercase()) {
                        "arm64" -> abis += "arm64-v8a"
                        "arm" -> abis += "armeabi-v7a"
                        "x86_64" -> abis += "x86_64"
                        "x86" -> abis += "x86"
                    }
                }
            }
        }

        val resolved = abis.toList().sorted()
        abiCache[cacheKey] = resolved
        return resolved
    }

    @Suppress("DEPRECATION")
    suspend fun loadInstalledApps(): Result<Pair<List<InstalledAppSummary>, Boolean>> =
        withContext(ioDispatcher) {
            try {
                val pm = context.packageManager
                val shizukuReady = shizukuBridge.isReady()
                val packagePathHints = linkedMapOf<String, String?>()

                // Always include launcher apps via Play-policy-compliant <queries> filter
                val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(
                        launcherIntent,
                        PackageManager.ResolveInfoFlags.of(0)
                    )
                } else {
                    pm.queryIntentActivities(launcherIntent, 0)
                }
                resolveInfos.forEach { info ->
                    val pkg = info.activityInfo?.packageName
                    if (!pkg.isNullOrBlank()) {
                        packagePathHints[pkg] = info.activityInfo?.applicationInfo?.publicSourceDir
                            ?: info.activityInfo?.applicationInfo?.sourceDir
                    }
                }

                // Always include self
                packagePathHints.putIfAbsent(context.packageName, context.applicationInfo.sourceDir)

                // When Shizuku is connected, enumerate all user & system packages as well
                if (shizukuReady) {
                    shizukuBridge.listPackagesWithPaths().getOrNull()?.forEach { (pkg, path) ->
                        if (pkg.isNotBlank()) {
                            packagePathHints.putIfAbsent(pkg, path)
                        }
                    }
                }

                val entriesList = packagePathHints.entries.toList()
                val chunkSize = ((entriesList.size + 3) / 4).coerceAtLeast(16)
                val summaries = coroutineScope {
                    entriesList.chunked(chunkSize).map { batch ->
                        async(ioDispatcher) {
                            batch.mapNotNull { (pkg, pathHint) ->
                                buildSummary(pm, pkg, pathHint)
                            }
                        }
                    }.awaitAll().flatten()
                }.sortedWith(
                    compareBy<InstalledAppSummary>(
                        { it.appName.lowercase() },
                        { it.packageName }
                    )
                )

                Result.success(summaries to shizukuReady)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    @Suppress("DEPRECATION")
    private fun buildSummary(
        pm: PackageManager,
        packageName: String,
        fallbackApkPath: String?
    ): InstalledAppSummary? {
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                )
            } else {
                pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
            }
        }.getOrNull() ?: fallbackApkPath?.let { path ->
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageArchiveInfo(
                        path,
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                    )?.apply {
                        applicationInfo?.sourceDir = path
                        applicationInfo?.publicSourceDir = path
                    }
                } else {
                    pm.getPackageArchiveInfo(path, PackageManager.GET_PERMISSIONS)?.apply {
                        applicationInfo?.sourceDir = path
                        applicationInfo?.publicSourceDir = path
                    }
                }
            }.getOrNull()
        } ?: return null

        val appInfo = pkgInfo.applicationInfo
        val label = runCatching {
            appInfo?.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: packageName

        val sourcePath = appInfo?.publicSourceDir ?: appInfo?.sourceDir ?: fallbackApkPath
        val apkSize = sourcePath?.let { path ->
            runCatching { File(path).takeIf { it.exists() }?.length() }.getOrNull()
        } ?: 0L

        val isSystem = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val dedupedPerms = deduplicateRequestedPermissions(
            requestedPermissions = pkgInfo.requestedPermissions,
            requestedPermissionsFlags = pkgInfo.requestedPermissionsFlags,
            isExternalApk = false
        )
        var grantedCount = 0
        var runtimeCount = 0

        dedupedPerms.forEach { (perm, granted) ->
            if (granted) grantedCount++
            if (resolveProtectionCategory(pm, perm) == PermissionProtectionCategory.RUNTIME) {
                runtimeCount++
            }
        }

        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toLong()
        }

        val abis = resolveAppAbis(appInfo, sourcePath)
        val splitCount = appInfo?.splitSourceDirs?.size ?: 0
        val highRiskPerms = HighRiskPermissions.extractHighRiskShortNames(dedupedPerms.keys)

        return InstalledAppSummary(
            packageName = packageName,
            appName = label,
            versionName = pkgInfo.versionName ?: "Unknown",
            versionCode = versionCode,
            isSystemApp = isSystem,
            sourceApkPath = sourcePath,
            apkSizeBytes = apkSize,
            targetSdk = appInfo?.targetSdkVersion ?: 0,
            minSdk = appInfo?.minSdkVersion ?: 0,
            grantedPermissionsCount = grantedCount,
            totalPermissionsCount = dedupedPerms.size,
            runtimePermissionsCount = runtimeCount,
            primaryAbi = abis.firstOrNull(),
            supportedAbis = abis,
            splitApkCount = splitCount,
            highRiskPermissions = highRiskPerms
        )
    }

    @Suppress("DEPRECATION")
    private fun getPackageInfoCompat(pm: PackageManager, packageName: String): PackageInfo {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                val flags = (PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNING_CERTIFICATES).toLong()
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags))
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                pm.getPackageInfo(
                    packageName,
                    PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNING_CERTIFICATES
                )
            }
            else -> {
                pm.getPackageInfo(
                    packageName,
                    PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNATURES
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun getPackageArchiveInfoCompat(pm: PackageManager, apkPath: String): PackageInfo? {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                val flags = PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNING_CERTIFICATES
                pm.getPackageArchiveInfo(apkPath, PackageManager.PackageInfoFlags.of(flags.toLong()))
                    ?: pm.getPackageArchiveInfo(apkPath, flags)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                pm.getPackageArchiveInfo(
                    apkPath,
                    PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNING_CERTIFICATES
                )
            }
            else -> {
                pm.getPackageArchiveInfo(
                    apkPath,
                    PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNATURES
                )
            }
        }
    }

    suspend fun inspectInstalledApp(
        packageName: String,
        fallbackApkPath: String? = null
    ): Result<AppDetailedInspection> = withContext(ioDispatcher) {
        try {
            val pm = context.packageManager
            val pkgInfo = runCatching {
                getPackageInfoCompat(pm, packageName)
            }.getOrNull() ?: fallbackApkPath?.let { path ->
                getPackageArchiveInfoCompat(pm, path)?.apply {
                    applicationInfo?.sourceDir = path
                    applicationInfo?.publicSourceDir = path
                }
            } ?: error("Package $packageName is not accessible on this device.")

            Result.success(
                buildDetailedInspection(
                    pm = pm,
                    pkgInfo = pkgInfo,
                    fallbackApkPath = fallbackApkPath,
                    isExternalApk = false
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun inspectExternalApkUri(uri: Uri): Result<AppDetailedInspection> =
        withContext(ioDispatcher) {
            val tempFile = File(context.cacheDir, "inspect_external_${UUID.randomUUID()}.apk")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().buffered(128 * 1024).use { output ->
                        input.copyTo(output, bufferSize = 128 * 1024)
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected APK file."))

                if (!tempFile.exists() || tempFile.length() == 0L) {
                    return@withContext Result.failure(IllegalStateException("Selected APK file is empty."))
                }

                val pm = context.packageManager
                val archiveInfo = getPackageArchiveInfoCompat(pm, tempFile.absolutePath)
                    ?: return@withContext Result.failure(IllegalArgumentException("The selected file is not a valid Android APK."))

                archiveInfo.applicationInfo?.apply {
                    sourceDir = tempFile.absolutePath
                    publicSourceDir = tempFile.absolutePath
                }

                Result.success(
                    buildDetailedInspection(
                        pm = pm,
                        pkgInfo = archiveInfo,
                        fallbackApkPath = tempFile.absolutePath,
                        isExternalApk = true
                    )
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            } finally {
                tempFile.delete()
            }
        }

    private fun buildDetailedInspection(
        pm: PackageManager,
        pkgInfo: PackageInfo,
        fallbackApkPath: String?,
        isExternalApk: Boolean
    ): AppDetailedInspection {
        val appInfo = pkgInfo.applicationInfo
        val pkgName = pkgInfo.packageName
        val appName = runCatching {
            appInfo?.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: pkgName

        val apkPath = appInfo?.publicSourceDir ?: appInfo?.sourceDir ?: fallbackApkPath
        val apkFile = apkPath?.let { File(it) }?.takeIf { it.exists() && it.canRead() }
        val apkSize = apkFile?.length() ?: 0L
        val apkSha256 = apkFile?.let { runCatching { ApkSecurityVerifier.computeSha256(it) }.getOrNull() }

        val installerPackage = if (isExternalApk) {
            null
        } else {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    pm.getInstallSourceInfo(pkgName).installingPackageName
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstallerPackageName(pkgName)
                }
            }.getOrNull()
        }

        val (hasMultipleSigners, hasHistory, certificates) = parseCertificates(pkgInfo)
        val dedupedPerms = deduplicateRequestedPermissions(
            requestedPermissions = pkgInfo.requestedPermissions,
            requestedPermissionsFlags = pkgInfo.requestedPermissionsFlags,
            isExternalApk = isExternalApk
        )

        val permissions = dedupedPerms.entries.map { (permName, granted) ->
            val category = resolveProtectionCategory(pm, permName)
            val label = resolvePermissionLabel(pm, permName)
            val shortName = permName.substringAfterLast('.')
            AppPermissionEntry(
                name = permName,
                shortName = shortName,
                label = label,
                category = category,
                isGranted = granted,
                isRevocable = !isExternalApk &&
                    category == PermissionProtectionCategory.RUNTIME &&
                    pkgName != context.packageName
            )
        }.sortedWith(
            compareBy<AppPermissionEntry>(
                { it.category.ordinal },
                { !it.isGranted },
                { it.shortName }
            )
        )

        val grantedCount = permissions.count { it.isGranted }
        val runtimeCount = permissions.count { it.category == PermissionProtectionCategory.RUNTIME }
        val isSystem = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toLong()
        }

        val abis = resolveAppAbis(appInfo, apkPath)
        val splitCount = appInfo?.splitSourceDirs?.size ?: 0
        val highRiskPerms = HighRiskPermissions.extractHighRiskShortNames(dedupedPerms.keys)

        val summary = InstalledAppSummary(
            packageName = pkgName,
            appName = appName,
            versionName = pkgInfo.versionName ?: "Unknown",
            versionCode = versionCode,
            isSystemApp = isSystem,
            sourceApkPath = apkPath,
            apkSizeBytes = apkSize,
            targetSdk = appInfo?.targetSdkVersion ?: 0,
            minSdk = appInfo?.minSdkVersion ?: 0,
            grantedPermissionsCount = grantedCount,
            totalPermissionsCount = permissions.size,
            runtimePermissionsCount = runtimeCount,
            primaryAbi = abis.firstOrNull(),
            supportedAbis = abis,
            splitApkCount = splitCount,
            highRiskPermissions = highRiskPerms
        )

        return AppDetailedInspection(
            summary = summary,
            isExternalApk = isExternalApk,
            installerPackage = installerPackage,
            firstInstallTimeMillis = pkgInfo.firstInstallTime,
            lastUpdateTimeMillis = pkgInfo.lastUpdateTime,
            apkSha256 = apkSha256,
            splitApkCount = appInfo?.splitSourceDirs?.size ?: 0,
            hasMultipleSigners = hasMultipleSigners,
            hasSigningHistory = hasHistory,
            certificates = certificates,
            permissions = permissions
        )
    }

    internal fun deduplicateRequestedPermissions(
        requestedPermissions: Array<String>?,
        requestedPermissionsFlags: IntArray?,
        isExternalApk: Boolean
    ): Map<String, Boolean> {
        val requested = requestedPermissions ?: return emptyMap()
        val flags = requestedPermissionsFlags
        val merged = linkedMapOf<String, Boolean>()
        requested.forEachIndexed { idx, permName ->
            if (permName.isBlank()) return@forEachIndexed
            val granted = if (isExternalApk) {
                false
            } else {
                flags != null && idx < flags.size &&
                    (flags[idx] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
            }
            merged[permName] = (merged[permName] == true) || granted
        }
        return merged
    }

    @Suppress("DEPRECATION")
    private fun resolveProtectionCategory(
        pm: PackageManager,
        permissionName: String
    ): PermissionProtectionCategory {
        permissionCategoryCache[permissionName]?.let { return it }
        val info = runCatching { pm.getPermissionInfo(permissionName, 0) }.getOrNull()
        val resolved = if (info == null) {
            guessPermissionCategory(permissionName)
        } else {
            val base = info.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE
            when (base) {
                PermissionInfo.PROTECTION_DANGEROUS -> PermissionProtectionCategory.RUNTIME
                PermissionInfo.PROTECTION_NORMAL -> PermissionProtectionCategory.NORMAL
                else -> PermissionProtectionCategory.SIGNATURE_OR_SPECIAL
            }
        }
        permissionCategoryCache[permissionName] = resolved
        return resolved
    }

    private fun guessPermissionCategory(permissionName: String): PermissionProtectionCategory {
        val short = permissionName.substringAfterLast('.')
        return if (short in KNOWN_RUNTIME_PERMS) {
            PermissionProtectionCategory.RUNTIME
        } else {
            PermissionProtectionCategory.NORMAL
        }
    }

    private fun resolvePermissionLabel(pm: PackageManager, permissionName: String): String {
        permissionLabelCache[permissionName]?.let { return it }
        val info = runCatching { pm.getPermissionInfo(permissionName, 0) }.getOrNull()
        val raw = runCatching { info?.loadLabel(pm)?.toString() }.getOrNull()
        val label = if (!raw.isNullOrBlank() && raw != permissionName) {
            raw.replaceFirstChar { it.uppercase() }
        } else {
            permissionName.substringAfterLast('.')
                .lowercase()
                .split('_')
                .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
        }
        permissionLabelCache[permissionName] = label
        return label
    }

    @Suppress("DEPRECATION")
    private fun parseCertificates(
        pkgInfo: PackageInfo
    ): Triple<Boolean, Boolean, List<AppSigningCertificateInfo>> {
        var multipleSigners = false
        var hasHistory = false
        val rawSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = pkgInfo.signingInfo
            if (signingInfo != null) {
                multipleSigners = signingInfo.hasMultipleSigners()
                hasHistory = signingInfo.hasPastSigningCertificates()
                if (multipleSigners) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory ?: signingInfo.apkContentsSigners
                }
            } else {
                pkgInfo.signatures
            }
        } else {
            pkgInfo.signatures
        } ?: return Triple(false, false, emptyList())

        val certFactory = CertificateFactory.getInstance("X.509")
        val certs = rawSignatures.mapNotNull { sig ->
            runCatching {
                val bytes = sig.toByteArray()
                val x509 = certFactory.generateCertificate(ByteArrayInputStream(bytes)) as X509Certificate
                val sha256 = digestHex("SHA-256", x509.encoded)
                val sha1 = digestHex("SHA-1", x509.encoded)
                val keyBits = when (val pub = x509.publicKey) {
                    is RSAPublicKey -> pub.modulus.bitLength()
                    is ECPublicKey -> pub.params?.order?.bitLength()
                    is DSAPublicKey -> pub.params?.p?.bitLength()
                    else -> null
                }
                AppSigningCertificateInfo(
                    sha256Fingerprint = sha256,
                    sha1Fingerprint = sha1,
                    subjectDn = x509.subjectX500Principal.name,
                    issuerDn = x509.issuerX500Principal.name,
                    serialNumberHex = x509.serialNumber.toString(16).uppercase(),
                    signatureAlgorithm = x509.sigAlgName,
                    publicKeyAlgorithm = x509.publicKey.algorithm,
                    publicKeyBits = keyBits,
                    validFromMillis = x509.notBefore.time,
                    validUntilMillis = x509.notAfter.time
                )
            }.getOrNull()
        }
        return Triple(multipleSigners, hasHistory, certs)
    }

    private fun digestHex(algorithm: String, bytes: ByteArray): String {
        val digest = MessageDigest.getInstance(algorithm).digest(bytes)
        if (digest.isEmpty()) return ""
        val out = CharArray(digest.size * 3 - 1)
        for (i in digest.indices) {
            val v = digest[i].toInt() and 0xFF
            val base = i * 3
            out[base] = HEX_UPPER_CHARS[v ushr 4]
            out[base + 1] = HEX_UPPER_CHARS[v and 0x0F]
            if (i < digest.lastIndex) {
                out[base + 2] = ':'
            }
        }
        return String(out)
    }

    suspend fun extractApkToUri(sourceApkPath: String, destUri: Uri): Result<Long> =
        withContext(ioDispatcher) {
            try {
                val source = File(sourceApkPath)
                require(source.exists() && source.canRead()) {
                    "APK file is not directly readable from storage."
                }
                var totalCopied = 0L
                context.contentResolver.openOutputStream(destUri)?.buffered(128 * 1024)?.use { out ->
                    source.inputStream().buffered(128 * 1024).use { input ->
                        val buffer = ByteArray(128 * 1024)
                        var read = input.read(buffer)
                        while (read != -1) {
                            out.write(buffer, 0, read)
                            totalCopied += read
                            read = input.read(buffer)
                        }
                    }
                    out.flush()
                } ?: error("Unable to open destination file for APK export.")
                Result.success(totalCopied)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    suspend fun setPermissionGrantedViaShizuku(
        packageName: String,
        permission: String,
        grant: Boolean
    ): Result<Unit> {
        return if (grant) {
            shizukuBridge.grantPermission(packageName, permission)
        } else {
            shizukuBridge.revokePermission(packageName, permission)
        }
    }

    suspend fun uninstallViaShizuku(packageName: String): Result<Unit> {
        return shizukuBridge.uninstallPackage(packageName)
    }

    fun buildAppInfoIntent(packageName: String): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildDeleteAppIntent(packageName: String): Intent {
        return Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    suspend fun decompileApkUri(uri: Uri): Result<DecompiledApkResult> =
        decompilerEngine.decompileUri(uri)

    suspend fun decompileInstalledApk(apkPath: String, appLabel: String?): Result<DecompiledApkResult> =
        decompilerEngine.decompileInstalledApk(apkPath, appLabel)

    suspend fun decompileDexClass(classSummary: DecompiledDexClassSummary): Result<DecompiledClassSource> =
        decompilerEngine.decompileClass(classSummary)

    suspend fun searchDecompiledStrings(query: String): List<String> =
        decompilerEngine.searchStrings(query)

    suspend fun readDecompiledEntryPreview(entryPath: String): Result<DecompiledEntryPreview> =
        decompilerEngine.readEntryPreview(entryPath)

    suspend fun exportDecompiledZip(destUri: Uri): Result<Long> =
        decompilerEngine.exportDecompiledZip(destUri)

    fun closeDecompileSession() {
        decompilerEngine.closeCurrentSession()
    }

    private companion object {
        val HEX_UPPER_CHARS = "0123456789ABCDEF".toCharArray()
        val KNOWN_RUNTIME_PERMS = setOf(
            "CAMERA", "RECORD_AUDIO", "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION",
            "ACCESS_BACKGROUND_LOCATION", "READ_CONTACTS", "WRITE_CONTACTS",
            "READ_CALENDAR", "WRITE_CALENDAR", "READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE",
            "READ_MEDIA_IMAGES", "READ_MEDIA_VIDEO", "READ_MEDIA_AUDIO",
            "POST_NOTIFICATIONS", "READ_PHONE_STATE", "CALL_PHONE",
            "BLUETOOTH_CONNECT", "BLUETOOTH_SCAN", "BLUETOOTH_ADVERTISE",
            "ACTIVITY_RECOGNITION", "BODY_SENSORS", "NEARBY_WIFI_DEVICES"
        )
    }
}
