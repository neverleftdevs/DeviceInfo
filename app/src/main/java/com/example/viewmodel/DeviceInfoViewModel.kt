package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.repository.DeviceInfoRepository
import com.example.data.shizuku.ShizukuMonitor
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.DiagnosticsUiState
import com.example.model.IntegrityReport
import com.example.model.ShizukuStatusInfo
import com.example.report.DeviceReportBuilder
import com.example.report.DeviceReportNaming
import com.example.report.DeviceReportPdfGenerator
import com.example.report.PdfExportUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DeviceInfoViewModel(
    private val repository: DeviceInfoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<DiagnosticsUiState>(DiagnosticsUiState.Loading)
    val uiState: StateFlow<DiagnosticsUiState> = _uiState.asStateFlow()

    private val _isInitialLoadComplete = MutableStateFlow(false)
    val isInitialLoadComplete: StateFlow<Boolean> = _isInitialLoadComplete.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isVerifyingRoot = MutableStateFlow(false)
    val isVerifyingRoot: StateFlow<Boolean> = _isVerifyingRoot.asStateFlow()

    private val _pdfExportState = MutableStateFlow<PdfExportUiState>(PdfExportUiState.Idle)
    val pdfExportState: StateFlow<PdfExportUiState> = _pdfExportState.asStateFlow()

    private data class PreparedPdfExport(
        val fileName: String,
        val pdfBytes: ByteArray
    )

    @Volatile
    private var pendingPdfExport: PreparedPdfExport? = null

    @Volatile
    private var isForegroundActive: Boolean = true

    private var liveRefreshJob: Job? = null

    init {
        repository.startShizukuMonitoring()
        refresh(forceRefreshStatic = false)
        observeShizukuChanges()
        startPeriodicDynamicRefresh()
    }

    private fun observeShizukuChanges() {
        viewModelScope.launch {
            repository.shizukuStatusFlow.collect { latestShizuku ->
                val current = _uiState.value
                if (current is DiagnosticsUiState.Ready &&
                    current.snapshot.access.shizuku != latestShizuku
                ) {
                    _uiState.value = DiagnosticsUiState.Ready(
                        mergeShizuku(current.snapshot, latestShizuku)
                    )
                }
            }
        }
    }

    private fun mergeShizuku(
        snapshot: DeviceDiagnosticsSnapshot,
        latestShizuku: ShizukuStatusInfo
    ): DeviceDiagnosticsSnapshot {
        val updatedOverview = snapshot.overview.copy(
            shizukuSummary = latestShizuku.headline,
            shizukuTone = repository.mapShizukuTone(latestShizuku.state)
        )
        val updatedAccess = snapshot.access.copy(shizuku = latestShizuku)
        return snapshot.copy(
            overview = updatedOverview,
            access = updatedAccess,
            lastUpdatedMillis = System.currentTimeMillis()
        )
    }

    fun setForegroundActive(active: Boolean) {
        isForegroundActive = active
    }

    private fun startPeriodicDynamicRefresh() {
        liveRefreshJob?.cancel()
        liveRefreshJob = viewModelScope.launch {
            while (isActive) {
                delay(5_000L)
                if (isForegroundActive &&
                    _uiState.value is DiagnosticsUiState.Ready &&
                    !_isRefreshing.value &&
                    _pdfExportState.value == PdfExportUiState.Idle
                ) {
                    runCatching { repository.collectSnapshot(forceRefreshStatic = false) }
                        .onSuccess { snapshot ->
                            val latestShizuku = repository.shizukuStatusFlow.value
                            val merged = mergeShizuku(snapshot, latestShizuku)
                            val current = _uiState.value as? DiagnosticsUiState.Ready
                            if (current == null || !current.snapshot.hasSamePayloadAs(merged)) {
                                _uiState.value = DiagnosticsUiState.Ready(merged)
                            }
                        }
                }
            }
        }
    }

    fun refresh(forceRefreshStatic: Boolean = false) {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                val snapshot = repository.collectSnapshot(forceRefreshStatic = forceRefreshStatic)
                val latestShizuku = repository.shizukuStatusFlow.value
                _uiState.value = DiagnosticsUiState.Ready(
                    mergeShizuku(snapshot, latestShizuku)
                )
            } catch (t: Throwable) {
                if (_uiState.value !is DiagnosticsUiState.Ready) {
                    _uiState.value = DiagnosticsUiState.Error(
                        t.message ?: "Unable to collect device diagnostics."
                    )
                }
            } finally {
                _isRefreshing.value = false
                _isInitialLoadComplete.value = true
            }
        }
    }

    /**
     * Immediately re-checks Shizuku binder and authorization state when the app returns to
     * foreground (e.g., after the user manually grants permission in the Shizuku app).
     */
    fun onAppResumed() {
        repository.invalidateResumeCaches()
        repository.refreshShizuku()
        val current = _uiState.value
        if (current is DiagnosticsUiState.Ready &&
            !_isRefreshing.value &&
            (System.currentTimeMillis() - current.snapshot.lastUpdatedMillis) >= 1_000L
        ) {
            refresh(forceRefreshStatic = false)
        }
    }

    /**
     * Explicit user-initiated root shell check (`su -c id`).
     * Never triggered automatically during startup or passive refreshes.
     */
    fun verifyRootAccessExplicitly() {
        if (_isVerifyingRoot.value) return
        viewModelScope.launch {
            _isVerifyingRoot.value = true
            try {
                val updatedRoot = repository.verifyRootAccessExplicitly()
                val current = _uiState.value
                if (current is DiagnosticsUiState.Ready) {
                    val updatedOverview = current.snapshot.overview.copy(
                        rootSummary = updatedRoot.headline,
                        rootTone = repository.mapRootTone(updatedRoot)
                    )
                    _uiState.value = DiagnosticsUiState.Ready(
                        current.snapshot.copy(
                            overview = updatedOverview,
                            access = current.snapshot.access.copy(root = updatedRoot),
                            lastUpdatedMillis = System.currentTimeMillis()
                        )
                    )
                }
            } finally {
                _isVerifyingRoot.value = false
            }
        }
    }

    fun requestShizukuPermission(): ShizukuMonitor.PermissionRequestDispatchResult {
        return repository.requestShizukuPermission()
    }

    fun reconnectShizuku() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.reconnectShizuku()
        }
    }

    /**
     * Collects the latest device snapshot, builds the structured diagnostic report, and
     * renders the PDF bytes before opening Android's Storage Access Framework picker.
     */
    suspend fun preparePdfExport(integrityReport: IntegrityReport?): Result<String> {
        if (_pdfExportState.value != PdfExportUiState.Idle) {
            return Result.failure(IllegalStateException("A PDF export is already in progress."))
        }
        return try {
            _pdfExportState.value = PdfExportUiState.PreparingSnapshot
            val collected = repository.collectSnapshot(forceRefreshStatic = false)
            val freshSnapshot = mergeShizuku(collected, repository.shizukuStatusFlow.value)
            _uiState.value = DiagnosticsUiState.Ready(freshSnapshot)

            _pdfExportState.value = PdfExportUiState.WritingPdf
            val generatedAtMillis = freshSnapshot.lastUpdatedMillis
            val fileName = DeviceReportNaming.defaultFileName(generatedAtMillis)
            val pdfBytes = withContext(Dispatchers.IO) {
                val document = DeviceReportBuilder.build(
                    snapshot = freshSnapshot,
                    appVersion = BuildConfig.VERSION_NAME,
                    generatedAtMillis = generatedAtMillis,
                    integrityReport = integrityReport
                )
                DeviceReportPdfGenerator.generateBytes(document)
            }
            pendingPdfExport = PreparedPdfExport(fileName = fileName, pdfBytes = pdfBytes)
            Result.success(fileName)
        } catch (t: Throwable) {
            pendingPdfExport = null
            Result.failure(t)
        } finally {
            _pdfExportState.value = PdfExportUiState.Idle
        }
    }

    fun clearPendingPdfExport() {
        pendingPdfExport = null
    }

    suspend fun savePreparedPdfToUri(context: Context, uri: Uri): Result<String> {
        val prepared = pendingPdfExport
            ?: return Result.failure(IllegalStateException("Prepared PDF report is unavailable. Please try exporting again."))
        return try {
            _pdfExportState.value = PdfExportUiState.WritingPdf
            DeviceReportPdfGenerator.writeBytesToUri(
                context = context.applicationContext,
                uri = uri,
                pdfBytes = prepared.pdfBytes
            ).map { prepared.fileName }
        } finally {
            pendingPdfExport = null
            _pdfExportState.value = PdfExportUiState.Idle
        }
    }

    override fun onCleared() {
        super.onCleared()
        liveRefreshJob?.cancel()
        repository.stopShizukuMonitoring()
    }

    companion object {
        fun factory(repository: DeviceInfoRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DeviceInfoViewModel(repository) as T
                }
            }
    }
}
