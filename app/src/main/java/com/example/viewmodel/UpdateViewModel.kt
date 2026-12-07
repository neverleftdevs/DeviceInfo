package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.repository.UpdateRepository
import com.example.data.update.ApkInstaller
import com.example.model.ReleaseInfo
import com.example.model.UpdateUiState
import com.example.util.VersionComparator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class UpdateViewModel(
    private val repository: UpdateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    private val _hasUpdateBadge = MutableStateFlow(false)
    val hasUpdateBadge: StateFlow<Boolean> = _hasUpdateBadge.asStateFlow()

    private var hasCheckedOnStartup = false

    fun checkOnStartupIfEnabled(autoCheckEnabled: Boolean) {
        if (!autoCheckEnabled || hasCheckedOnStartup) return
        hasCheckedOnStartup = true
        checkForUpdates(silent = true)
    }

    fun checkForUpdates(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.value = UpdateUiState.Checking
            }
            val currentVersion = BuildConfig.VERSION_NAME
            val result = repository.fetchLatestStableRelease()
            result.fold(
                onSuccess = { release ->
                    if (release == null) {
                        _hasUpdateBadge.value = false
                        if (!silent) {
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
                    } else {
                        _hasUpdateBadge.value = false
                        if (!silent) {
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

    fun downloadAndVerify(release: ReleaseInfo) {
        viewModelScope.launch {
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
                onStage = { stage ->
                    _uiState.value = UpdateUiState.Verifying(release = release, stage = stage)
                }
            )

            result.fold(
                onSuccess = { verified ->
                    _uiState.value = UpdateUiState.ReadyToInstall(
                        release = release,
                        apkPath = verified.apkFile.absolutePath,
                        verifiedSha256 = verified.computedSha256,
                        checksumMatched = verified.checksumMatched,
                        signatureMatched = verified.signatureMatched,
                        canRequestInstall = verified.canRequestInstall
                    )
                },
                onFailure = { error ->
                    _uiState.value = UpdateUiState.Error(
                        title = "Download or Verification Failed",
                        message = error.message ?: "The APK could not be downloaded or verified.",
                        releaseUrl = release.htmlUrl
                    )
                }
            )
        }
    }

    fun refreshInstallPermission(context: Context) {
        val current = _uiState.value
        if (current is UpdateUiState.ReadyToInstall) {
            _uiState.value = current.copy(
                canRequestInstall = ApkInstaller.canRequestPackageInstalls(context)
            )
        }
    }

    companion object {
        fun factory(repository: UpdateRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return UpdateViewModel(repository) as T
                }
            }
    }
}
