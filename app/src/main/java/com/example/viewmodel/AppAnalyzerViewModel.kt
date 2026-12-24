package com.example.viewmodel

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.apps.AppAnalyzerRepository
import com.example.model.AppAnalyzerListUiState
import com.example.model.AppDetailedInspection
import com.example.model.DecompiledApkResult
import com.example.model.DecompiledClassSource
import com.example.model.DecompiledDexClassSummary
import com.example.model.DecompiledEntryPreview
import com.example.model.InstalledAppSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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

    private val _decompiledApk = MutableStateFlow<DecompiledApkResult?>(null)
    val decompiledApk: StateFlow<DecompiledApkResult?> = _decompiledApk.asStateFlow()

    private val _isDecompilingApk = MutableStateFlow(false)
    val isDecompilingApk: StateFlow<Boolean> = _isDecompilingApk.asStateFlow()

    private val _selectedClassSource = MutableStateFlow<DecompiledClassSource?>(null)
    val selectedClassSource: StateFlow<DecompiledClassSource?> = _selectedClassSource.asStateFlow()

    private val _isDecompilingClass = MutableStateFlow(false)
    val isDecompilingClass: StateFlow<Boolean> = _isDecompilingClass.asStateFlow()

    private val _selectedEntryPreview = MutableStateFlow<DecompiledEntryPreview?>(null)
    val selectedEntryPreview: StateFlow<DecompiledEntryPreview?> = _selectedEntryPreview.asStateFlow()

    private val _isLoadingEntryPreview = MutableStateFlow(false)
    val isLoadingEntryPreview: StateFlow<Boolean> = _isLoadingEntryPreview.asStateFlow()

    private val _searchedStrings = MutableStateFlow<List<String>>(emptyList())
    val searchedStrings: StateFlow<List<String>> = _searchedStrings.asStateFlow()

    private val _isExportingDecompiledZip = MutableStateFlow(false)
    val isExportingDecompiledZip: StateFlow<Boolean> = _isExportingDecompiledZip.asStateFlow()

    private var pendingExtractSourcePath: String? = null
    private var lastExternalApkUri: Uri? = null
    private var refreshJob: Job? = null
    private var detailJob: Job? = null
    private var decompileJob: Job? = null
    private var classDecompileJob: Job? = null
    private var entryPreviewJob: Job? = null
    private var stringSearchJob: Job? = null
    private var lastAppsRefreshAtMillis: Long = 0L

    init {
        refreshApps(force = true)
    }

    fun refreshApps(force: Boolean = true) {
        if (!force && refreshJob?.isActive == true) return
        val existingReady = _listState.value as? AppAnalyzerListUiState.Ready
        val shizukuChanged = existingReady != null && existingReady.shizukuConnected != repository.isShizukuConnected()
        val withinCooldown = !force &&
            !shizukuChanged &&
            existingReady != null &&
            (System.currentTimeMillis() - lastAppsRefreshAtMillis) < APPS_RESUME_COOLDOWN_MS
        if (withinCooldown) return

        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            if (_listState.value !is AppAnalyzerListUiState.Ready) {
                _listState.value = AppAnalyzerListUiState.Loading
            }
            repository.loadInstalledApps().fold(
                onSuccess = { (apps, shizukuConnected) ->
                    lastAppsRefreshAtMillis = System.currentTimeMillis()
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

    fun syncOnResume(force: Boolean = false) {
        if (_decompiledApk.value != null && !force) return
        refreshApps(force = force)
        if (force) {
            val current = _selectedInspection.value
            if (current != null && !current.isExternalApk) {
                openInstalledApp(current.summary)
            }
        }
    }

    fun openInstalledApp(summary: InstalledAppSummary) {
        lastExternalApkUri = null
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            _isLoadingDetail.value = true
            try {
                repository.inspectInstalledApp(summary.packageName, summary.sourceApkPath).fold(
                    onSuccess = { detail ->
                        _selectedInspection.value = detail
                    },
                    onFailure = {
                        // Fallback gracefully with summary info if package disappeared
                        _selectedInspection.value = null
                    }
                )
            } finally {
                if (detailJob === coroutineContext[Job]) {
                    _isLoadingDetail.value = false
                }
            }
        }
    }

    fun inspectExternalApk(uri: Uri, onError: (String) -> Unit) {
        lastExternalApkUri = uri
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            _isLoadingDetail.value = true
            try {
                repository.inspectExternalApkUri(uri).fold(
                    onSuccess = { detail ->
                        _selectedInspection.value = detail
                    },
                    onFailure = { err ->
                        onError(err.message ?: "Unable to inspect selected APK file.")
                    }
                )
            } finally {
                if (detailJob === coroutineContext[Job]) {
                    _isLoadingDetail.value = false
                }
            }
        }
    }

    fun closeDetail() {
        detailJob?.cancel()
        _isLoadingDetail.value = false
        _selectedInspection.value = null
        lastExternalApkUri = null
    }

    fun decompileExternalApk(uri: Uri, onError: (String) -> Unit) {
        decompileJob?.cancel()
        classDecompileJob?.cancel()
        entryPreviewJob?.cancel()
        stringSearchJob?.cancel()
        decompileJob = viewModelScope.launch {
            _isDecompilingApk.value = true
            _selectedClassSource.value = null
            _selectedEntryPreview.value = null
            try {
                repository.decompileApkUri(uri).fold(
                    onSuccess = { result ->
                        _decompiledApk.value = result
                        _searchedStrings.value = result.sampleStrings
                    },
                    onFailure = { err ->
                        onError(err.message ?: "Unable to decompile selected APK.")
                    }
                )
            } finally {
                if (decompileJob === coroutineContext[Job]) {
                    _isDecompilingApk.value = false
                }
            }
        }
    }

    fun decompileInstalledApp(summary: InstalledAppSummary, onError: (String) -> Unit) {
        val apkPath = summary.sourceApkPath
        if (apkPath.isNullOrBlank()) {
            onError("APK path is not accessible for ${summary.appName}.")
            return
        }
        decompileJob?.cancel()
        classDecompileJob?.cancel()
        entryPreviewJob?.cancel()
        stringSearchJob?.cancel()
        decompileJob = viewModelScope.launch {
            _isDecompilingApk.value = true
            _selectedClassSource.value = null
            _selectedEntryPreview.value = null
            try {
                repository.decompileInstalledApk(apkPath, summary.appName).fold(
                    onSuccess = { result ->
                        _decompiledApk.value = result
                        _searchedStrings.value = result.sampleStrings
                    },
                    onFailure = { err ->
                        onError(err.message ?: "Unable to decompile ${summary.appName}.")
                    }
                )
            } finally {
                if (decompileJob === coroutineContext[Job]) {
                    _isDecompilingApk.value = false
                }
            }
        }
    }

    fun decompileCurrentDetail(onError: (String) -> Unit) {
        val detail = _selectedInspection.value ?: return
        if (detail.isExternalApk) {
            val uri = lastExternalApkUri
            if (uri != null) {
                decompileExternalApk(uri, onError)
            } else {
                onError("Please re-select the external APK file to decompile.")
            }
        } else {
            decompileInstalledApp(detail.summary, onError)
        }
    }

    fun openDecompiledClass(classSummary: DecompiledDexClassSummary, onError: (String) -> Unit) {
        classDecompileJob?.cancel()
        classDecompileJob = viewModelScope.launch {
            _isDecompilingClass.value = true
            try {
                repository.decompileDexClass(classSummary).fold(
                    onSuccess = { src ->
                        _selectedClassSource.value = src
                    },
                    onFailure = { err ->
                        onError(err.message ?: "Unable to decompile ${classSummary.simpleName}.")
                    }
                )
            } finally {
                if (classDecompileJob === coroutineContext[Job]) {
                    _isDecompilingClass.value = false
                }
            }
        }
    }

    fun closeDecompiledClass() {
        classDecompileJob?.cancel()
        _isDecompilingClass.value = false
        _selectedClassSource.value = null
    }

    fun openEntryPreview(entryPath: String, onError: (String) -> Unit) {
        entryPreviewJob?.cancel()
        entryPreviewJob = viewModelScope.launch {
            _isLoadingEntryPreview.value = true
            try {
                repository.readDecompiledEntryPreview(entryPath).fold(
                    onSuccess = { preview ->
                        _selectedEntryPreview.value = preview
                    },
                    onFailure = { err ->
                        onError(err.message ?: "Unable to open $entryPath.")
                    }
                )
            } finally {
                if (entryPreviewJob === coroutineContext[Job]) {
                    _isLoadingEntryPreview.value = false
                }
            }
        }
    }

    fun closeEntryPreview() {
        entryPreviewJob?.cancel()
        _isLoadingEntryPreview.value = false
        _selectedEntryPreview.value = null
    }

    fun searchDecompiledStrings(query: String) {
        stringSearchJob?.cancel()
        if (query.isBlank()) {
            _searchedStrings.value = _decompiledApk.value?.sampleStrings.orEmpty()
            return
        }
        stringSearchJob = viewModelScope.launch {
            delay(120L)
            _searchedStrings.value = repository.searchDecompiledStrings(query)
        }
    }

    fun suggestedDecompileExportName(): String {
        val pkg = _decompiledApk.value?.packageName ?: "decompiled"
        val ver = _decompiledApk.value?.versionName ?: "1.0"
        val safePkg = pkg.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val safeVer = ver.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return "${safePkg}_v${safeVer}_decompiled.zip"
    }

    fun exportDecompiledZip(destUri: Uri, onComplete: (Result<Long>) -> Unit) {
        if (_isExportingDecompiledZip.value) return
        viewModelScope.launch {
            _isExportingDecompiledZip.value = true
            val res = try {
                repository.exportDecompiledZip(destUri)
            } finally {
                _isExportingDecompiledZip.value = false
            }
            onComplete(res)
        }
    }

    fun closeDecompiler() {
        decompileJob?.cancel()
        classDecompileJob?.cancel()
        entryPreviewJob?.cancel()
        stringSearchJob?.cancel()
        _isDecompilingApk.value = false
        _isDecompilingClass.value = false
        _isLoadingEntryPreview.value = false
        _selectedClassSource.value = null
        _selectedEntryPreview.value = null
        _decompiledApk.value = null
        _searchedStrings.value = emptyList()
        repository.closeDecompileSession()
    }

    override fun onCleared() {
        super.onCleared()
        repository.closeDecompileSession()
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
        if (_busyPermissionName.value != null) {
            return
        }
        viewModelScope.launch {
            _busyPermissionName.value = permissionName
            try {
                val opResult = repository.setPermissionGrantedViaShizuku(
                    packageName = packageName,
                    permission = permissionName,
                    grant = targetGranted
                )
                opResult.fold(
                    onSuccess = {
                        val action = if (targetGranted) "Granted" else "Revoked"
                        onResultMessage("$action ${permissionName.substringAfterLast('.')}")
                        // Refresh live permission state only if this installed app's detail sheet is still open
                        val currentDetail = _selectedInspection.value
                        if (currentDetail != null && !currentDetail.isExternalApk && currentDetail.summary.packageName == packageName) {
                            repository.inspectInstalledApp(packageName, currentDetail.summary.sourceApkPath).onSuccess { refreshed ->
                                val latest = _selectedInspection.value
                                if (latest != null && !latest.isExternalApk && latest.summary.packageName == packageName) {
                                    _selectedInspection.value = refreshed
                                }
                            }
                        }
                        refreshApps()
                    },
                    onFailure = { err ->
                        onResultMessage(
                            err.message ?: "System denied permission change; try toggling it inside App Info."
                        )
                    }
                )
            } finally {
                if (_busyPermissionName.value == permissionName) {
                    _busyPermissionName.value = null
                }
            }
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
            val result = try {
                repository.extractApkToUri(source, destUri)
            } finally {
                _isExtractingApk.value = false
            }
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
                if (_selectedInspection.value?.summary?.packageName == packageName) {
                    _selectedInspection.value = null
                }
                refreshApps()
            }
            onResult(res)
        }
    }

    fun buildAppInfoIntent(packageName: String): Intent = repository.buildAppInfoIntent(packageName)

    fun buildDeleteAppIntent(packageName: String): Intent = repository.buildDeleteAppIntent(packageName)

    companion object {
        private const val APPS_RESUME_COOLDOWN_MS = 15_000L

        fun factory(repository: AppAnalyzerRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AppAnalyzerViewModel(repository) as T
                }
            }
    }
}
