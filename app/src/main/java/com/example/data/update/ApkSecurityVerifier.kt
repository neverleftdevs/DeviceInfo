package com.example.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.example.BuildConfig
import java.io.File
import java.security.MessageDigest

/**
 * Verifies downloaded update APKs before Android installation is ever offered:
 * 1. Validates official GitHub HTTPS download host.
 * 2. Computes and compares SHA-256 checksum against published release checksum.
 * 3. Compares APK signing certificate SHA-256 digests against the currently installed app's signature.
 */
object ApkSecurityVerifier {

    private val SHA256_HEX_REGEX = Regex("^[a-fA-F0-9]{64}$")
    private val DIGEST_ALGORITHM_REGEX = Regex("^[a-z0-9][a-z0-9._-]*$")
    private val HEX_LOWER_CHARS = "0123456789abcdef".toCharArray()

    private fun ByteArray.toHexLower(): String {
        val out = CharArray(size * 2)
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            out[i * 2] = HEX_LOWER_CHARS[v ushr 4]
            out[i * 2 + 1] = HEX_LOWER_CHARS[v and 0x0F]
        }
        return String(out)
    }

    sealed interface DigestParseResult {
        data class Valid(val sha256Hex: String) : DigestParseResult
        data object Missing : DigestParseResult
        data class UnsupportedAlgorithm(val algorithm: String) : DigestParseResult
        data object InvalidFormat : DigestParseResult
    }

    private val allowedDownloadHosts = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    fun isOfficialDownloadUrl(url: String): Boolean {
        val uri = runCatching { url.toUri() }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        if (host == "github.com") {
            val path = uri.path.orEmpty()
            return path.startsWith("/neverleftdevs/DeviceInfo/", ignoreCase = true)
        }
        return host in allowedDownloadHosts
    }

    fun isValidSha256Hex(value: String?): Boolean {
        return !value.isNullOrBlank() && SHA256_HEX_REGEX.matches(value.trim())
    }

    /**
     * Parses GitHub's native asset `digest` string (expected format: `"sha256:<64-char hex>"`).
     */
    fun parseGitHubAssetDigest(rawDigest: String?): DigestParseResult {
        if (rawDigest.isNullOrBlank()) return DigestParseResult.Missing
        val trimmed = rawDigest.trim()
        val separatorIndex = trimmed.indexOf(':')
        if (separatorIndex <= 0 || separatorIndex == trimmed.lastIndex) {
            return DigestParseResult.InvalidFormat
        }
        val algorithm = trimmed.substring(0, separatorIndex).trim().lowercase()
        val hashPart = trimmed.substring(separatorIndex + 1).trim()
        if (!DIGEST_ALGORITHM_REGEX.matches(algorithm)) {
            return DigestParseResult.InvalidFormat
        }
        if (algorithm != "sha256") {
            return DigestParseResult.UnsupportedAlgorithm(algorithm)
        }
        if (!SHA256_HEX_REGEX.matches(hashPart)) {
            return DigestParseResult.InvalidFormat
        }
        return DigestParseResult.Valid(hashPart.lowercase())
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(16 * 1024)
            var bytesRead = input.read(buffer)
            while (bytesRead != -1) {
                digest.update(buffer, 0, bytesRead)
                bytesRead = input.read(buffer)
            }
        }
        return digest.digest().toHexLower()
    }

    fun verifyFileSha256(file: File, expectedSha256Hex: String?): Pair<Boolean, String> {
        val computed = computeSha256(file)
        val expected = expectedSha256Hex?.trim()
        if (!isValidSha256Hex(expected)) {
            return false to computed
        }
        return computed.equals(expected, ignoreCase = true) to computed
    }

    /**
     * Checks that the downloaded APK archive has the exact same package name and shares a valid
     * signing certificate digest with the currently installed DeviceInfo application.
     */
    @Suppress("DEPRECATION")
    fun verifySigningIdentityMatchesInstalled(context: Context, apkFile: File): Boolean {
        val pm = context.packageManager
        val installedDigests = getInstalledAppSignatureDigests(context)
        if (installedDigests.isEmpty()) return false

        val archiveInfo = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                ) ?: pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNATURES)
            }
        } catch (_: Throwable) {
            null
        } ?: return false

        if (archiveInfo.packageName != context.packageName) {
            return false
        }

        val archiveDigests = extractSignatureDigests(archiveInfo)
        if (archiveDigests.isEmpty()) return false
        return archiveDigests.any { it in installedDigests }
    }

    @Suppress("DEPRECATION")
    private fun getInstalledAppSignatureDigests(context: Context): Set<String> {
        val pm = context.packageManager
        val pkgInfo = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            }
        } catch (_: Throwable) {
            null
        } ?: return emptySet()
        return extractSignatureDigests(pkgInfo)
    }

    @Suppress("DEPRECATION")
    private fun extractSignatureDigests(pkgInfo: android.content.pm.PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = pkgInfo.signingInfo
            if (signingInfo != null) {
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                null
            }
        } else {
            pkgInfo.signatures
        } ?: return emptySet()

        return signatures.mapNotNull { sig ->
            runCatching {
                val md = MessageDigest.getInstance("SHA-256")
                md.digest(sig.toByteArray()).toHexLower()
            }.getOrNull()
        }.toSet()
    }
}

object ApkInstaller {
    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildInstallPermissionIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:${context.packageName}".toUri()
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildInstallApkIntent(context: Context, apkFile: File): Intent {
        val apkUri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
