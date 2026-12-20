package com.example.viewmodel

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.apps.AppAnalyzerRepository
import com.example.model.AppAnalyzerListUiState
import com.example.model.AppDetailedInspection
import com.example.model.InstalledAppSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppAnalyzerViewModel(
    private val repository: AppAnalyzerRepository
) : ViewModel() {

    private val _listState = MutableStateFlow<AppAnalyzerListUiState>(AppAnalyzerListUiState.Loading)
    val listState: StateFlow<AppAnalyzerListUiState> = _listState.asStateFlow()

    private val _selectedInspection = MutableStateFlow<AppDetailedInspection?>(null)
    val selectedInspection: StateFlow<AppDetailedInspection?> = _selectedInspection.asStateFlow()

    private val _isLoadingDetail = MutableStateFlow(false)
    val isLoadingDetail: StateFlow<Boolean> = _isLoadingDetail.asStateFlow()

    private val _busyPermissionName = MutableStateFlow<String?>(null)
    val busyPermissionName: StateFlow<String?> = _busyPermissionName.asStateFlow()

    private val _isExtractingApk = MutableStateFlow(false)
    val isExtractingApk: StateFlow<Boolean> = _isExtractingApk.asStateFlow()

    private var pendingExtractSourcePath: String? = null

    init {
        refreshApps()
    }

    fun refreshApps() {
        viewModelScope.launch {
            if (_listState.value !is AppAnalyzerListUiState.Ready) {
                _listState.value = AppAnalyzerListUiState.Loading
            }
            repository.loadInstalledApps().fold(
                onSuccess = { (apps, shizukuConnected) ->
                    _listState.value = AppAnalyzerListUiState.Ready(
                        apps = apps,
                        shizukuConnected = shizukuConnected
                    )
                },
                onFailure = { err ->
                    _listState.value = AppAnalyzerListUiState.Error(
                        err.message ?: "Unable to read installed applications."
                    )
                }
            )
        }
    }

    fun openInstalledApp(summary: InstalledAppSummary) {
        viewModelScope.launch {
            _isLoadingDetail.value = true
            repository.inspectInstalledApp(summary.packageName, summary.sourceApkPath).fold(
                onSuccess = { detail ->
                    _selectedInspection.value = detail
                },
                onFailure = {
                    // Fallback gracefully with summary info if package disappeared
                    _selectedInspection.value = null
                }
            )
            _isLoadingDetail.value = false
        }
    }

    fun inspectExternalApk(uri: Uri, onError: (String) -> Unit) {
        viewModelScope.launch {
            _isLoadingDetail.value = true
            repository.inspectExternalApkUri(uri).fold(
                onSuccess = { detail ->
                    _selectedInspection.value = detail
                },
                onFailure = { err ->
                    onError(err.message ?: "Unable to inspect selected APK file.")
                }
            )
            _isLoadingDetail.value = false
        }
    }

    fun closeDetail() {
        _selectedInspection.value = null
    }

    fun togglePermission(
        packageName: String,
        permissionName: String,
        targetGranted: Boolean,
        onRequireAppInfoFallback: () -> Unit,
        onResultMessage: (String) -> Unit
    ) {
        if (!repository.isShizukuConnected()) {
            onRequireAppInfoFallback()
            return
        }
        viewModelScope.launch {
            _busyPermissionName.value = permissionName
            val opResult = repository.setPermissionGrantedViaShizuku(
                packageName = packageName,
                permission = permissionName,
                grant = targetGranted
            )
            opResult.fold(
                onSuccess = {
                    val action = if (targetGranted) "Granted" else "Revoked"
                    onResultMessage("$action ${permissionName.substringAfterLast('.')}")
                    // Refresh live permission state
                    val currentSource = _selectedInspection.value?.summary?.sourceApkPath
                    repository.inspectInstalledApp(packageName, currentSource).onSuccess { refreshed ->
                        _selectedInspection.value = refreshed
                    }
                    refreshApps()
                },
                onFailure = { err ->
                    onResultMessage(
                        err.message ?: "System denied permission change; try toggling it inside App Info."
                    )
                }
            )
            _busyPermissionName.value = null
        }
    }

    fun prepareApkExtraction(sourceApkPath: String?, packageName: String, versionName: String): String? {
        if (sourceApkPath.isNullOrBlank()) return null
        pendingExtractSourcePath = sourceApkPath
        val safePkg = packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val safeVer = versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return "${safePkg}_v${safeVer}.apk"
    }

    fun completeApkExtraction(destUri: Uri, onComplete: (Result<Long>) -> Unit) {
        val source = pendingExtractSourcePath
        pendingExtractSourcePath = null
        if (source.isNullOrBlank()) {
            onComplete(Result.failure(IllegalStateException("No APK source path available.")))
            return
        }
        viewModelScope.launch {
            _isExtractingApk.value = true
            val result = repository.extractApkToUri(source, destUri)
            _isExtractingApk.value = false
            onComplete(result)
        }
    }

    fun clearPendingExtraction() {
        pendingExtractSourcePath = null
    }

    fun uninstallViaShizuku(packageName: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.uninstallViaShizuku(packageName)
            if (res.isSuccess) {
                _selectedInspection.value = null
                refreshApps()
            }
            onResult(res)
        }
    }

    fun buildAppInfoIntent(packageName: String): Intent = repository.buildAppInfoIntent(packageName)

    fun buildDeleteAppIntent(packageName: String): Intent = repository.buildDeleteAppIntent(packageName)

    companion object {
        fun factory(repository: AppAnalyzerRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AppAnalyzerViewModel(repository) as T
                }
            }
    }
}
