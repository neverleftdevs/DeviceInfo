package com.example.data.repository

import android.content.Context
import com.example.BuildConfig
import com.example.data.update.ApkInstaller
import com.example.data.update.ApkSecurityVerifier
import com.example.data.update.GitHubReleaseDto
import com.example.data.update.GitHubReleasesApi
import com.example.model.ReleaseInfo
import com.example.util.VersionComparator
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class UpdateRepository(private val context: Context) {

    companion object {
        const val GITHUB_REPO_URL = "https://github.com/neverleftdevs/DeviceInfo"
        const val GITHUB_ORG_URL = "https://github.com/neverleftdevs"
        const val GITHUB_RELEASES_URL = "https://github.com/neverleftdevs/DeviceInfo/releases"
        private val SHA256_REGEX = Regex("\\b([a-fA-F0-9]{64})\\b")
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "DeviceInfo-Android/${BuildConfig.VERSION_NAME}")
                .build()
            chain.proceed(request)
        }
        .build()

    private val api: GitHubReleasesApi = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(okHttpClient)
        .addConverterFactory(
            MoshiConverterFactory.create(
                Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            )
        )
        .build()
        .create(GitHubReleasesApi::class.java)

    suspend fun fetchLatestStableRelease(): Result<ReleaseInfo?> = withContext(Dispatchers.IO) {
        try {
            val releases = api.listReleases()
            val latestStable = releases.firstOrNull { !it.draft && !it.prerelease }
                ?: return@withContext Result.success(null)

            Result.success(mapRelease(latestStable))
        } catch (e: HttpException) {
            val msg = when (e.code()) {
                404 -> "No published GitHub Releases were found for neverleftdevs/DeviceInfo yet."
                403 -> "GitHub API rate limit reached. You can still check releases directly on GitHub."
                else -> "GitHub API returned HTTP ${e.code()}."
            }
            Result.failure(IOException(msg, e))
        } catch (e: IOException) {
            Result.failure(IOException("Unable to reach GitHub. Check your internet connection and try again.", e))
        } catch (e: Throwable) {
            Result.failure(IOException("Invalid release response received from GitHub.", e))
        }
    }

    private suspend fun mapRelease(dto: GitHubReleaseDto): ReleaseInfo {
        val apkAsset = dto.assets.firstOrNull {
            it.name.endsWith(".apk", ignoreCase = true)
        }
        val checksumAsset = dto.assets.firstOrNull { asset ->
            val n = asset.name.lowercase()
            n.endsWith(".sha256") || n.endsWith(".sha256sum") || n.contains("checksum")
        }

        val expectedSha256 = resolveExpectedSha256(
            apkFileName = apkAsset?.name,
            checksumAssetUrl = checksumAsset?.browserDownloadUrl,
            releaseBody = dto.body.orEmpty()
        )

        return ReleaseInfo(
            tagName = dto.tagName,
            versionName = VersionComparator.normalize(dto.tagName),
            releaseName = dto.name?.takeIf { it.isNotBlank() } ?: dto.tagName,
            publishedAt = dto.publishedAt.orEmpty(),
            body = dto.body?.trim().orEmpty().ifBlank { "No release notes provided." },
            htmlUrl = dto.htmlUrl,
            apkDownloadUrl = apkAsset?.browserDownloadUrl,
            apkFileName = apkAsset?.name,
            apkSizeBytes = apkAsset?.size?.takeIf { it > 0L },
            expectedSha256 = expectedSha256,
            isPrerelease = dto.prerelease
        )
    }

    private suspend fun resolveExpectedSha256(
        apkFileName: String?,
        checksumAssetUrl: String?,
        releaseBody: String
    ): String? {
        // 1. Prefer dedicated SHA-256 checksum asset from official GitHub host
        if (checksumAssetUrl != null && ApkSecurityVerifier.isOfficialDownloadUrl(checksumAssetUrl)) {
            val text = runCatching {
                val request = Request.Builder().url(checksumAssetUrl).build()
                okHttpClient.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
            }.getOrNull()
            if (!text.isNullOrBlank()) {
                val matchedLine = if (apkFileName != null) {
                    text.lineSequence().firstOrNull { it.contains(apkFileName, ignoreCase = true) }
                } else null
                val hash = SHA256_REGEX.find(matchedLine ?: text)?.groupValues?.get(1)
                if (!hash.isNullOrBlank()) return hash.lowercase()
            }
        }
        // 2. Fall back to SHA-256 hash published in the GitHub release notes body
        return SHA256_REGEX.find(releaseBody)?.groupValues?.get(1)?.lowercase()
    }

    data class VerifiedDownloadResult(
        val apkFile: File,
        val computedSha256: String,
        val checksumMatched: Boolean,
        val signatureMatched: Boolean,
        val canRequestInstall: Boolean
    )

    suspend fun downloadAndVerifyApk(
        release: ReleaseInfo,
        onProgress: (downloaded: Long, total: Long, fraction: Float) -> Unit,
        onStage: (String) -> Unit
    ): Result<VerifiedDownloadResult> = withContext(Dispatchers.IO) {
        val url = release.apkDownloadUrl
            ?: return@withContext Result.failure(IllegalStateException("This release does not include an APK asset."))

        if (!ApkSecurityVerifier.isOfficialDownloadUrl(url)) {
            return@withContext Result.failure(
                SecurityException("Blocked download from unofficial host. Only official GitHub release assets are permitted.")
            )
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean previous cached APKs
        updatesDir.listFiles()?.forEach { it.delete() }

        val safeName = (release.apkFileName ?: "DeviceInfo-${release.versionName}.apk")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val targetFile = File(updatesDir, safeName)

        try {
            val request = Request.Builder().url(url).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("Download failed with HTTP ${response.code}.")
                    )
                }
                val body = response.body
                    ?: return@withContext Result.failure(IOException("Empty download response."))
                val totalBytes = body.contentLength().takeIf { it > 0L } ?: (release.apkSizeBytes ?: -1L)

                body.byteStream().use { input ->
                    targetFile.outputStream().buffered().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var read = input.read(buffer)
                        while (read != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            val fraction = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            onProgress(downloaded, totalBytes, fraction)
                            read = input.read(buffer)
                        }
                    }
                }
            }

            if (!targetFile.exists() || targetFile.length() == 0L) {
                return@withContext Result.failure(IOException("Downloaded APK file is empty or missing."))
            }

            onStage("Verifying SHA-256 checksum...")
            val computedSha256 = ApkSecurityVerifier.computeSha256(targetFile)
            val expected = release.expectedSha256
            if (expected.isNullOrBlank()) {
                targetFile.delete()
                return@withContext Result.failure(
                    SecurityException(
                        "Release does not publish a verifiable SHA-256 checksum. Installation was blocked for security; download manually from GitHub if desired."
                    )
                )
            }
            val checksumMatched = computedSha256.equals(expected, ignoreCase = true)
            if (!checksumMatched) {
                targetFile.delete()
                return@withContext Result.failure(
                    SecurityException(
                        "SHA-256 checksum mismatch! Expected $expected but got $computedSha256. Downloaded file was deleted."
                    )
                )
            }

            onStage("Verifying APK signing certificate...")
            val signatureMatched = ApkSecurityVerifier.verifySigningIdentityMatchesInstalled(context, targetFile)
            if (!signatureMatched) {
                targetFile.delete()
                return@withContext Result.failure(
                    SecurityException(
                        "APK signing identity does not match the installed DeviceInfo signature. Installation was blocked to prevent tampering."
                    )
                )
            }

            Result.success(
                VerifiedDownloadResult(
                    apkFile = targetFile,
                    computedSha256 = computedSha256,
                    checksumMatched = true,
                    signatureMatched = true,
                    canRequestInstall = ApkInstaller.canRequestPackageInstalls(context)
                )
            )
        } catch (e: Throwable) {
            targetFile.delete()
            Result.failure(e)
        }
    }
}
