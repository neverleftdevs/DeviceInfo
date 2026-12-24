package com.example.data.repository

import android.content.Context
import com.example.BuildConfig
import com.example.data.update.ApkInstaller
import com.example.data.update.ApkSecurityVerifier
import com.example.data.update.GitHubReleaseDto
import com.example.data.update.GitHubReleasesApi
import com.example.model.ChangelogEntry
import com.example.model.ReleaseInfo
import com.example.model.Sha256Source
import com.example.model.UpdateChannel
import com.example.util.VersionComparator
import com.squareup.moshi.Moshi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class UpdateRepository internal constructor(
    private val context: Context,
    baseApiUrl: String,
    extraInterceptor: Interceptor? = null,
    private val signatureVerifier: (Context, File) -> Boolean = { ctx, file ->
        ApkSecurityVerifier.verifySigningIdentityMatchesInstalled(ctx, file)
    },
    private val installPermissionChecker: (Context) -> Boolean = { ctx ->
        ApkInstaller.canRequestPackageInstalls(ctx)
    },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    constructor(context: Context) : this(
        context = context,
        baseApiUrl = "https://api.github.com/"
    )

    companion object {
        const val GITHUB_REPO_URL = "https://github.com/neverleftdevs/DeviceInfo"
        const val GITHUB_RELEASES_URL = "https://github.com/neverleftdevs/DeviceInfo/releases"

        fun filterReleasesForChangelog(
            releases: List<GitHubReleaseDto>,
            previousVersionName: String?,
            currentVersionName: String,
            showAllWhenEmptyPrevious: Boolean = false,
            channel: UpdateChannel = UpdateChannel.STABLE
        ): List<ChangelogEntry> {
            val eligible = releases.filter {
                !it.draft && (channel == UpdateChannel.PRERELEASE || !it.prerelease)
            }
            if (eligible.isEmpty()) return emptyList()

            val normalizedPrev = previousVersionName?.trim()?.takeIf { it.isNotEmpty() }
            val filtered = if (normalizedPrev != null &&
                VersionComparator.compare(currentVersionName, normalizedPrev) > 0
            ) {
                eligible.filter { dto ->
                    VersionComparator.compare(dto.tagName, normalizedPrev) > 0 &&
                        VersionComparator.compare(dto.tagName, currentVersionName) <= 0
                }
            } else if (showAllWhenEmptyPrevious) {
                eligible.take(10)
            } else {
                val upToCurrent = eligible.filter { dto ->
                    VersionComparator.compare(dto.tagName, currentVersionName) <= 0
                }
                (if (upToCurrent.isNotEmpty()) upToCurrent else eligible).take(3)
            }

            return filtered
                .sortedWith { a, b -> VersionComparator.compare(b.tagName, a.tagName) }
                .map { dto ->
                    ChangelogEntry(
                        versionName = VersionComparator.normalize(dto.tagName),
                        tagName = dto.tagName,
                        releaseName = dto.name?.takeIf { it.isNotBlank() } ?: dto.tagName,
                        publishedAt = dto.publishedAt.orEmpty(),
                        body = dto.body?.trim().orEmpty().ifBlank { "No release notes provided." },
                        htmlUrl = dto.htmlUrl.ifBlank { GITHUB_RELEASES_URL }
                    )
                }
        }

        fun fallbackChangelogForVersion(versionName: String): List<ChangelogEntry> {
            val cleanVersion = VersionComparator.normalize(versionName).ifBlank { BuildConfig.VERSION_NAME }
            val tag = "v$cleanVersion"
            val summary = buildString {
                appendLine("### What's New in $tag")
                appendLine("- New interactive Welcome Guide with theme setup and replay support in Settings")
                appendLine("- Dedicated Permissions & Access page explaining Shizuku/Sui, Root (su), Notifications, and Update Install permissions")
                appendLine("- Fixed silent APK updates via Shizuku on non-root ADB/Wireless Debugging setups")
                appendLine("- Smaller, faster app footprint with lightweight inline Material vectors and trimmed resources")
                append("- Concurrency, DEX parser, and onboarding notification reliability fixes")
            }
            return listOf(
                ChangelogEntry(
                    versionName = cleanVersion,
                    tagName = tag,
                    releaseName = "Bonnet $tag",
                    publishedAt = "",
                    body = summary,
                    htmlUrl = GITHUB_RELEASES_URL
                )
            )
        }
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "Bonnet-Android/${BuildConfig.VERSION_NAME}")
                .build()
            chain.proceed(request)
        }
        .apply {
            if (extraInterceptor != null) {
                addInterceptor(extraInterceptor)
            }
        }
        .build()

    private val api: GitHubReleasesApi = Retrofit.Builder()
        .baseUrl(baseApiUrl)
        .client(okHttpClient)
        .addConverterFactory(
            MoshiConverterFactory.create(
                Moshi.Builder().build()
            )
        )
        .build()
        .create(GitHubReleasesApi::class.java)

    suspend fun fetchLatestStableRelease(): Result<ReleaseInfo?> =
        fetchLatestRelease(channel = UpdateChannel.STABLE)

    suspend fun fetchLatestRelease(
        channel: UpdateChannel = UpdateChannel.STABLE
    ): Result<ReleaseInfo?> = withContext(ioDispatcher) {
        try {
            val releases = api.listReleases()
            val candidates = releases.filter {
                !it.draft && (channel == UpdateChannel.PRERELEASE || !it.prerelease)
            }
            val latest = candidates.maxWithOrNull { a, b ->
                VersionComparator.compare(a.tagName, b.tagName)
            } ?: return@withContext Result.success(null)

            Result.success(mapRelease(latest))
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: HttpException) {
            currentCoroutineContext().ensureActive()
            val msg = when (e.code()) {
                404 -> "No published GitHub Releases were found for neverleftdevs/DeviceInfo yet."
                403 -> "GitHub API rate limit reached. You can still check releases directly on GitHub."
                else -> "GitHub API returned HTTP ${e.code()}."
            }
            Result.failure(IOException(msg, e))
        } catch (e: IOException) {
            currentCoroutineContext().ensureActive()
            Result.failure(IOException("Unable to reach GitHub. Check your internet connection and try again.", e))
        } catch (e: Throwable) {
            currentCoroutineContext().ensureActive()
            Result.failure(IOException("Invalid release response received from GitHub.", e))
        }
    }

    suspend fun fetchChangelogEntries(
        previousVersionName: String?,
        currentVersionName: String,
        showAllWhenEmptyPrevious: Boolean = false,
        channel: UpdateChannel = UpdateChannel.STABLE
    ): Result<List<ChangelogEntry>> = withContext(ioDispatcher) {
        try {
            val releases = api.listReleases()
            val entries = filterReleasesForChangelog(
                releases = releases,
                previousVersionName = previousVersionName,
                currentVersionName = currentVersionName,
                showAllWhenEmptyPrevious = showAllWhenEmptyPrevious,
                channel = channel
            )
            Result.success(entries)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: HttpException) {
            currentCoroutineContext().ensureActive()
            Result.failure(IOException("GitHub API returned HTTP ${e.code()}.", e))
        } catch (e: IOException) {
            currentCoroutineContext().ensureActive()
            Result.failure(IOException("Unable to reach GitHub releases.", e))
        } catch (e: Throwable) {
            currentCoroutineContext().ensureActive()
            Result.failure(IOException("Invalid release notes received from GitHub.", e))
        }
    }

    internal fun mapRelease(dto: GitHubReleaseDto): ReleaseInfo {
        val apkAsset = dto.assets.firstOrNull {
            it.name.endsWith(".apk", ignoreCase = true)
        }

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
            expectedSha256 = null,
            isPrerelease = dto.prerelease,
            sha256Source = Sha256Source.NONE,
            checksumResolutionError = null
        )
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
    ): Result<VerifiedDownloadResult> = withContext(ioDispatcher) {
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

        val safeName = (release.apkFileName ?: "Bonnet-${release.versionName}.apk")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val targetFile = File(updatesDir, safeName)

        try {
            val request = Request.Builder().url(url).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (response.priorResponse != null &&
                    !ApkSecurityVerifier.isOfficialDownloadUrl(response.request.url.toString())
                ) {
                    return@withContext Result.failure(
                        SecurityException("Blocked redirect to unofficial host. Only official GitHub release assets are permitted.")
                    )
                }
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
                        var lastReportedPercent = -1
                        var lastReportedBytes = 0L
                        var read = input.read(buffer)
                        while (read != -1) {
                            currentCoroutineContext().ensureActive()
                            output.write(buffer, 0, read)
                            downloaded += read
                            val fraction = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            val percent = (fraction * 100f).toInt()
                            val shouldReport = if (totalBytes > 0L) {
                                percent != lastReportedPercent || downloaded >= totalBytes
                            } else {
                                downloaded - lastReportedBytes >= 131_072L || lastReportedBytes == 0L
                            }
                            if (shouldReport) {
                                lastReportedPercent = percent
                                lastReportedBytes = downloaded
                                onProgress(downloaded, totalBytes, fraction)
                            }
                            read = input.read(buffer)
                        }
                        if (downloaded != lastReportedBytes) {
                            val finalFraction = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else 1f
                            onProgress(downloaded, totalBytes, finalFraction)
                        }
                    }
                }
            }

            if (!targetFile.exists() || targetFile.length() == 0L) {
                return@withContext Result.failure(IOException("Downloaded APK file is empty or missing."))
            }

            Result.success(
                VerifiedDownloadResult(
                    apkFile = targetFile,
                    computedSha256 = "",
                    checksumMatched = false,
                    signatureMatched = false,
                    canRequestInstall = installPermissionChecker(context)
                )
            )
        } catch (ce: CancellationException) {
            targetFile.delete()
            throw ce
        } catch (e: Throwable) {
            targetFile.delete()
            currentCoroutineContext().ensureActive()
            Result.failure(e)
        }
    }
}
