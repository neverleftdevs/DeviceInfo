package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.repository.UpdateRepository
import com.example.data.shizuku.ShizukuPrivilegeBridge
import com.example.data.update.ApkInstaller
import com.example.model.ChangelogUiState
import com.example.model.ReleaseInfo
import com.example.model.UpdateChannel
import com.example.model.UpdateUiState
import com.example.util.VersionComparator
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class UpdateViewModel(
    private val repository: UpdateRepository,
    private val shizukuBridge: ShizukuPrivilegeBridge? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    private val _hasUpdateBadge = MutableStateFlow(false)
    val hasUpdateBadge: StateFlow<Boolean> = _hasUpdateBadge.asStateFlow()

    private val _changelogState = MutableStateFlow<ChangelogUiState>(ChangelogUiState.Idle)
    val changelogState: StateFlow<ChangelogUiState> = _changelogState.asStateFlow()

    private var hasCheckedOnStartup = false
    private var hasCheckedNotificationOnStartup = false
    private var hasCheckedPopupOnLaunch = false
    private var lastPopupCheckTimeMillis = 0L
    private var hasAutoInstalledTag: String? = null
    private var checkJob: Job? = null
    private var downloadJob: Job? = null
    private var installJob: Job? = null
    private var changelogJob: Job? = null

    fun checkOnStartupIfEnabled(
        autoCheckEnabled: Boolean,
        autoInstallWithShizuku: Boolean = false,
        shizukuConnected: Boolean = false,
        channel: UpdateChannel = UpdateChannel.STABLE
    ) {
        if (!autoCheckEnabled || hasCheckedOnStartup) return
        hasCheckedOnStartup = true
        hasCheckedNotificationOnStartup = true
        hasCheckedPopupOnLaunch = true
        lastPopupCheckTimeMillis = System.currentTimeMillis()
        checkForUpdates(
            silent = true,
            autoInstallWithShizuku = autoInstallWithShizuku,
            shizukuConnected = shizukuConnected,
            channel = channel
        )
    }

    fun checkForNotificationUpdateOnce(
        channel: UpdateChannel,
        notificationsEnabled: Boolean
    ) {
        if (!notificationsEnabled || hasCheckedNotificationOnStartup || hasCheckedOnStartup) return
        hasCheckedNotificationOnStartup = true
        hasCheckedPopupOnLaunch = true
        lastPopupCheckTimeMillis = System.currentTimeMillis()
        checkForUpdates(
            silent = true,
            channel = channel
        )
    }

    fun checkForUpdatePopupOnLaunch(
        channel: UpdateChannel = UpdateChannel.STABLE,
        autoInstallWithShizuku: Boolean = false,
        shizukuConnected: Boolean = false
    ) {
        if (hasCheckedPopupOnLaunch || hasCheckedOnStartup || hasCheckedNotificationOnStartup) return
        hasCheckedPopupOnLaunch = true
        lastPopupCheckTimeMillis = System.currentTimeMillis()
        checkForUpdates(
            silent = true,
            autoInstallWithShizuku = autoInstallWithShizuku,
            shizukuConnected = shizukuConnected,
            channel = channel
        )
    }

    fun checkForUpdatePopupOnForeground(
        channel: UpdateChannel = UpdateChannel.STABLE,
        autoInstallWithShizuku: Boolean = false,
        shizukuConnected: Boolean = false
    ) {
        if (!hasCheckedPopupOnLaunch) return
        val now = System.currentTimeMillis()
        if ((now - lastPopupCheckTimeMillis) < POPUP_CHECK_COOLDOWN_MS) return
        lastPopupCheckTimeMillis = now
        checkForUpdates(
            silent = true,
            autoInstallWithShizuku = autoInstallWithShizuku,
            shizukuConnected = shizukuConnected,
            channel = channel
        )
    }

    fun tryAutoInstallIfAvailable(
        autoInstallWithShizuku: Boolean,
        shizukuConnected: Boolean
    ) {
        if (!autoInstallWithShizuku || !shizukuConnected || shizukuBridge?.isReady() != true) return
        if (downloadJob?.isActive == true || installJob?.isActive == true) return
        val current = _uiState.value
        if (current is UpdateUiState.UpdateAvailable &&
            hasAutoInstalledTag != current.release.tagName &&
            current.release.apkDownloadUrl != null
        ) {
            hasAutoInstalledTag = current.release.tagName
            downloadAndVerify(current.release, installWithShizukuWhenVerified = true)
        }
    }

    private fun isBusyWithInstallFlow(state: UpdateUiState): Boolean = when (state) {
        is UpdateUiState.Downloading,
        is UpdateUiState.Verifying,
        is UpdateUiState.ReadyToInstall,
        is UpdateUiState.InstallingViaShizuku,
        is UpdateUiState.InstalledViaShizuku -> true
        else -> false
    }

    fun onUpdateChannelChanged(newChannel: UpdateChannel) {
        if (newChannel == UpdateChannel.STABLE) {
            val current = _uiState.value
            if (current is UpdateUiState.UpdateAvailable && current.release.isPrerelease) {
                _hasUpdateBadge.value = false
                _uiState.value = UpdateUiState.Idle
            }
        }
    }

    fun checkForUpdates(
        silent: Boolean = false,
        autoInstallWithShizuku: Boolean = false,
        shizukuConnected: Boolean = false,
        channel: UpdateChannel = UpdateChannel.STABLE
    ) {
        if (silent && isBusyWithInstallFlow(_uiState.value)) return
        checkJob?.cancel()
        checkJob = viewModelScope.launch {
            if (!silent) {
                _uiState.value = UpdateUiState.Checking
            }
            val currentVersion = BuildConfig.VERSION_NAME
            val result = repository.fetchLatestRelease(channel)
            result.fold(
                onSuccess = { release ->
                    val currentUi = _uiState.value
                    if (silent && isBusyWithInstallFlow(currentUi)) return@fold

                    if (release == null) {
                        _hasUpdateBadge.value = false
                        if (!silent || currentUi is UpdateUiState.UpdateAvailable) {
                            _uiState.value = UpdateUiState.UpToDate(
                                currentVersion = currentVersion,
                                latestRelease = null
                            )
                        }
                    } else if (VersionComparator.compare(release.versionName, currentVersion) > 0) {
                        _hasUpdateBadge.value = true
                        _uiState.value = UpdateUiState.UpdateAvailable(
                            currentVersion = currentVersion,
                            release = release
                        )
                        if (autoInstallWithShizuku &&
                            shizukuConnected &&
                            shizukuBridge?.isReady() == true &&
                            downloadJob?.isActive != true &&
                            installJob?.isActive != true &&
                            hasAutoInstalledTag != release.tagName &&
                            release.apkDownloadUrl != null
                        ) {
                            hasAutoInstalledTag = release.tagName
                            downloadAndVerify(release, installWithShizukuWhenVerified = true)
                        }
                    } else {
                        _hasUpdateBadge.value = false
                        if (!silent || currentUi is UpdateUiState.UpdateAvailable) {
                            _uiState.value = UpdateUiState.UpToDate(
                                currentVersion = currentVersion,
                                latestRelease = release
                            )
                        }
                    }
                },
                onFailure = { error ->
                    if (!silent) {
                        _uiState.value = UpdateUiState.Error(
                            title = "Update Check Failed",
                            message = error.message ?: "Unable to retrieve releases from GitHub.",
                            releaseUrl = UpdateRepository.GITHUB_RELEASES_URL
                        )
                    }
                }
            )
        }
    }

    fun downloadAndVerify(
        release: ReleaseInfo,
        installWithShizukuWhenVerified: Boolean = false
    ) {
        if (downloadJob?.isActive == true || installJob?.isActive == true) return
        checkJob?.cancel()
        downloadJob = viewModelScope.launch {
            _uiState.value = UpdateUiState.Downloading(
                release = release,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes ?: -1L,
                progress = 0f
            )

            val result = repository.downloadAndVerifyApk(
                release = release,
                onProgress = { downloaded, total, fraction ->
                    _uiState.value = UpdateUiState.Downloading(
                        release = release,
                        downloadedBytes = downloaded,
                        totalBytes = total,
                        progress = fraction
                    )
                },
                onStage = { /* Direct install skips SHA-256 and signature checks */ }
            )

            result.fold(
                onSuccess = { verified ->
                    if (installWithShizukuWhenVerified && shizukuBridge != null && shizukuBridge.isReady()) {
                        performShizukuInstall(release, verified.apkFile)
                    } else {
                        _uiState.value = UpdateUiState.ReadyToInstall(
                            release = release,
                            apkPath = verified.apkFile.absolutePath,
                            verifiedSha256 = verified.computedSha256,
                            checksumMatched = verified.checksumMatched,
                            signatureMatched = verified.signatureMatched,
                            canRequestInstall = verified.canRequestInstall
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.value = UpdateUiState.Error(
                        title = "Download Failed",
                        message = error.message ?: "The APK could not be downloaded.",
                        releaseUrl = release.htmlUrl
                    )
                }
            )
        }
    }

    fun installVerifiedApkViaShizuku(release: ReleaseInfo, apkPath: String) {
        if (installJob?.isActive == true) return
        installJob = viewModelScope.launch {
            performShizukuInstall(release, File(apkPath))
        }
    }

    private suspend fun performShizukuInstall(release: ReleaseInfo, apkFile: File) {
        val bridge = shizukuBridge
        if (bridge == null || !bridge.isReady()) {
            _uiState.value = UpdateUiState.Error(
                title = "Shizuku Unavailable",
                message = "Shizuku service is not connected or permission was not granted.",
                releaseUrl = release.htmlUrl
            )
            return
        }
        _uiState.value = UpdateUiState.InstallingViaShizuku(
            release = release,
            stage = "Installing v${release.versionName} APK via Shizuku..."
        )
        val installResult = bridge.installApk(apkFile)
        installResult.fold(
            onSuccess = { msg ->
                _hasUpdateBadge.value = false
                _uiState.value = UpdateUiState.InstalledViaShizuku(
                    release = release,
                    message = msg
                )
            },
            onFailure = { err ->
                _uiState.value = UpdateUiState.Error(
                    title = "Shizuku Auto-Install Failed",
                    message = err.message ?: "Unable to install update via Shizuku.",
                    releaseUrl = release.htmlUrl
                )
            }
        )
    }

    fun refreshInstallPermission(context: Context) {
        val current = _uiState.value
        if (current is UpdateUiState.ReadyToInstall) {
            _uiState.value = current.copy(
                canRequestInstall = ApkInstaller.canRequestPackageInstalls(context)
            )
        }
    }

    fun loadChangelog(
        previousVersionName: String? = null,
        currentVersionName: String = BuildConfig.VERSION_NAME,
        showAllWhenEmptyPrevious: Boolean = false,
        channel: UpdateChannel = UpdateChannel.STABLE
    ) {
        changelogJob?.cancel()
        changelogJob = viewModelScope.launch {
            _changelogState.value = ChangelogUiState.Loading
            val result = repository.fetchChangelogEntries(
                previousVersionName = previousVersionName,
                currentVersionName = currentVersionName,
                showAllWhenEmptyPrevious = showAllWhenEmptyPrevious,
                channel = channel
            )
            result.fold(
                onSuccess = { entries ->
                    if (entries.isNotEmpty()) {
                        _changelogState.value = ChangelogUiState.Loaded(
                            entries = entries,
                            isFallback = false
                        )
                    } else {
                        _changelogState.value = ChangelogUiState.Loaded(
                            entries = UpdateRepository.fallbackChangelogForVersion(currentVersionName),
                            isFallback = true,
                            noticeMessage = "No GitHub release notes found for this version range yet. Showing built-in summary."
                        )
                    }
                },
                onFailure = { error ->
                    _changelogState.value = ChangelogUiState.Loaded(
                        entries = UpdateRepository.fallbackChangelogForVersion(currentVersionName),
                        isFallback = true,
                        noticeMessage = error.message
                            ?: "Showing offline release summary. Connect to view full GitHub release notes."
                    )
                }
            )
        }
    }

    companion object {
        private const val POPUP_CHECK_COOLDOWN_MS = 5 * 60 * 1000L

        fun factory(
            repository: UpdateRepository,
            shizukuBridge: ShizukuPrivilegeBridge? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return UpdateViewModel(repository, shizukuBridge) as T
                }
            }
    }
}
