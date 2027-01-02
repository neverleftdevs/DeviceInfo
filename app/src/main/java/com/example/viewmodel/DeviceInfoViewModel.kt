package com.example.viewmodel

import android.content.Context
import android.net.TrafficStats
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.repository.DeviceInfoRepository
import com.example.data.shizuku.ShizukuMonitor
import com.example.model.AccessInfo
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.DiagnosticsUiState
import com.example.model.HardwareInfo
import com.example.model.RootStatusInfo
import com.example.model.ShizukuStatusInfo
import com.example.model.TelemetrySample
import com.example.model.computeCpuUsageFromClocks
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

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

    private val _telemetryHistory = MutableStateFlow<List<TelemetrySample>>(emptyList())
    val telemetryHistory: StateFlow<List<TelemetrySample>> = _telemetryHistory.asStateFlow()

    private var lastTrafficTxBytes: Long = -1L
    private var lastTrafficRxBytes: Long = -1L
    private var lastTrafficSampleMs: Long = 0L

    private fun recordTelemetrySample(snapshot: DeviceDiagnosticsSnapshot) {
        val nowMs = System.currentTimeMillis()
        val (txRaw, rxRaw) = runCatching {
            val tx = TrafficStats.getTotalTxBytes()
            val rx = TrafficStats.getTotalRxBytes()
            tx to rx
        }.getOrElse { TrafficStats.UNSUPPORTED.toLong() to TrafficStats.UNSUPPORTED.toLong() }

        var txRate = 0f
        var rxRate = 0f
        if (txRaw >= 0L && rxRaw >= 0L) {
            if (lastTrafficSampleMs > 0L && lastTrafficTxBytes >= 0L && lastTrafficRxBytes >= 0L) {
                val elapsedSec = ((nowMs - lastTrafficSampleMs).coerceAtLeast(1L)) / 1000f
                val dTx = (txRaw - lastTrafficTxBytes).coerceAtLeast(0L)
                val dRx = (rxRaw - lastTrafficRxBytes).coerceAtLeast(0L)
                txRate = dTx / elapsedSec
                rxRate = dRx / elapsedSec
            }
            lastTrafficTxBytes = txRaw
            lastTrafficRxBytes = rxRaw
            lastTrafficSampleMs = nowMs
        }

        val (cpuAvg, corePercents) = computeCpuUsageFromClocks(snapshot.hardware.cpu)
        val uptimeMs = runCatching { SystemClock.elapsedRealtime() }.getOrElse { 0L }

        val sample = TelemetrySample(
            timestampMillis = nowMs,
            cpuUsagePercent = cpuAvg,
            corePercents = corePercents,
            ramUsedBytes = snapshot.hardware.ram.usedBytes,
            ramTotalBytes = snapshot.hardware.ram.totalBytes,
            ramPercent = snapshot.hardware.ram.usagePercent.toFloat().coerceIn(0f, 100f),
            diskUsedBytes = snapshot.storage.internalUsedBytes,
            diskTotalBytes = snapshot.storage.internalTotalBytes,
            diskPercent = snapshot.storage.internalUsagePercent.toFloat().coerceIn(0f, 100f),
            batteryPercent = snapshot.battery.percentage?.toFloat()?.coerceIn(0f, 100f),
            batteryTempCelsius = snapshot.battery.temperatureCelsius,
            txBytesPerSec = txRate,
            rxBytesPerSec = rxRate,
            wifiRssiDbm = snapshot.connectivity.wifiRssiDbm,
            uptimeMillis = uptimeMs
        )

        _telemetryHistory.update { history ->
            val updated = if (history.size >= MAX_TELEMETRY_SAMPLES) {
                history.subList(history.size - MAX_TELEMETRY_SAMPLES + 1, history.size) + sample
            } else {
                history + sample
            }
            updated
        }
    }

    private data class PreparedPdfExport(
        val fileName: String,
        val pdfBytes: ByteArray
    )

    @Volatile
    private var pendingPdfExport: PreparedPdfExport? = null

    @Volatile
    private var isForegroundActive: Boolean = true

    @Volatile
    private var isTelemetryScreenActive: Boolean = true

    @Volatile
    private var latestVerifiedRoot: RootStatusInfo? = null

    private var liveRefreshJob: Job? = null
    private var refreshJob: Job? = null
    private val refreshSequence = AtomicInteger(0)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.startShizukuMonitoring()
        }
        refresh(forceRefreshStatic = false)
        observeShizukuChanges()
        startPeriodicDynamicRefresh()
    }

    private fun observeShizukuChanges() {
        viewModelScope.launch {
            repository.shizukuStatusFlow.collect { latestShizuku ->
                _uiState.update { current ->
                    if (current is DiagnosticsUiState.Ready &&
                        current.snapshot.access.shizuku != latestShizuku
                    ) {
                        DiagnosticsUiState.Ready(mergeShizuku(current.snapshot, latestShizuku))
                    } else {
                        current
                    }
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

    private fun mergeRoot(
        snapshot: DeviceDiagnosticsSnapshot,
        updatedRoot: RootStatusInfo
    ): DeviceDiagnosticsSnapshot {
        val updatedOverview = snapshot.overview.copy(
            rootSummary = updatedRoot.headline,
            rootTone = repository.mapRootTone(updatedRoot)
        )
        val updatedAccess = snapshot.access.copy(root = updatedRoot)
        return snapshot.copy(
            overview = updatedOverview,
            access = updatedAccess,
            lastUpdatedMillis = System.currentTimeMillis()
        )
    }

    private fun mergeLatestAccess(snapshot: DeviceDiagnosticsSnapshot): DeviceDiagnosticsSnapshot {
        val latestShizuku = repository.shizukuStatusFlow.value
        val verifiedRoot = latestVerifiedRoot
        val withRoot = if (verifiedRoot != null && snapshot.access.root.rootAccessVerified == null) {
            mergeRoot(snapshot, verifiedRoot)
        } else {
            snapshot
        }
        return if (withRoot.access.shizuku != latestShizuku) {
            mergeShizuku(withRoot, latestShizuku)
        } else {
            withRoot
        }
    }

    private fun stabilizeReferences(
        previous: DeviceDiagnosticsSnapshot,
        next: DeviceDiagnosticsSnapshot
    ): DeviceDiagnosticsSnapshot {
        val overview = if (previous.overview == next.overview) previous.overview else next.overview
        val cpu = if (previous.hardware.cpu == next.hardware.cpu) previous.hardware.cpu else next.hardware.cpu
        val gpu = if (previous.hardware.gpu == next.hardware.gpu) previous.hardware.gpu else next.hardware.gpu
        val ram = if (previous.hardware.ram == next.hardware.ram) previous.hardware.ram else next.hardware.ram
        val display = if (previous.hardware.display == next.hardware.display) previous.hardware.display else next.hardware.display
        val sensors = if (previous.hardware.sensors == next.hardware.sensors) previous.hardware.sensors else next.hardware.sensors
        val hardware = if (
            cpu === previous.hardware.cpu &&
            gpu === previous.hardware.gpu &&
            ram === previous.hardware.ram &&
            display === previous.hardware.display &&
            sensors === previous.hardware.sensors
        ) {
            previous.hardware
        } else {
            HardwareInfo(cpu, gpu, ram, display, sensors)
        }
        val system = if (previous.system == next.system) previous.system else next.system
        val root = if (previous.access.root == next.access.root) previous.access.root else next.access.root
        val shizuku = if (previous.access.shizuku == next.access.shizuku) previous.access.shizuku else next.access.shizuku
        val adb = if (previous.access.adb == next.access.adb) previous.access.adb else next.access.adb
        val access = if (
            root === previous.access.root &&
            shizuku === previous.access.shizuku &&
            adb === previous.access.adb
        ) {
            previous.access
        } else {
            AccessInfo(root, shizuku, adb)
        }
        val battery = if (previous.battery == next.battery) previous.battery else next.battery
        val storage = if (previous.storage == next.storage) previous.storage else next.storage
        val connectivity = if (previous.connectivity == next.connectivity) previous.connectivity else next.connectivity
        return next.copy(
            overview = overview,
            hardware = hardware,
            system = system,
            access = access,
            battery = battery,
            storage = storage,
            connectivity = connectivity
        )
    }

    fun setForegroundActive(active: Boolean) {
        val wasInactive = !isForegroundActive
        isForegroundActive = active
        if (active && wasInactive && isTelemetryScreenActive && _uiState.value is DiagnosticsUiState.Ready) {
            startPeriodicDynamicRefresh(immediateTick = true)
        }
    }

    fun setTelemetryScreenActive(active: Boolean) {
        val wasInactive = !isTelemetryScreenActive
        isTelemetryScreenActive = active
        if (active && wasInactive && isForegroundActive && _uiState.value is DiagnosticsUiState.Ready) {
            startPeriodicDynamicRefresh(immediateTick = true)
        }
    }

    private fun startPeriodicDynamicRefresh(immediateTick: Boolean = false) {
        liveRefreshJob?.cancel()
        liveRefreshJob = viewModelScope.launch {
            var tickCount = 0
            while (isActive) {
                if (!immediateTick || tickCount > 0) {
                    delay(LIVE_TELEMETRY_INTERVAL_MS)
                }
                val currentState = _uiState.value
                if (isForegroundActive &&
                    isTelemetryScreenActive &&
                    currentState is DiagnosticsUiState.Ready &&
                    !_isRefreshing.value &&
                    _pdfExportState.value == PdfExportUiState.Idle
                ) {
                    val runFullSnapshot = tickCount > 0 && tickCount % FULL_DYNAMIC_SYNC_EVERY_N_TICKS == 0
                    val result = runCatching {
                        if (runFullSnapshot) {
                            repository.collectSnapshot(forceRefreshStatic = false)
                        } else {
                            repository.collectLiveTelemetry(currentState.snapshot)
                        }
                    }
                    result.onSuccess { snapshot ->
                        recordTelemetrySample(snapshot)
                        _uiState.update { current ->
                            val merged = mergeLatestAccess(snapshot)
                            val ready = current as? DiagnosticsUiState.Ready
                            if (ready == null || !ready.snapshot.hasSamePayloadAs(merged)) {
                                val nextSnapshot = if (ready != null) {
                                    stabilizeReferences(ready.snapshot, merged)
                                } else {
                                    merged
                                }
                                DiagnosticsUiState.Ready(nextSnapshot)
                            } else {
                                current
                            }
                        }
                    }
                }
                tickCount += 1
            }
        }
    }

    fun refresh(forceRefreshStatic: Boolean = false) {
        if (!forceRefreshStatic && refreshJob?.isActive == true) return
        if (forceRefreshStatic) refreshJob?.cancel()
        val seq = refreshSequence.incrementAndGet()
        refreshJob = viewModelScope.launch {
            collectAndPublishSnapshot(forceRefreshStatic = forceRefreshStatic, seq = seq)
        }
    }

    private suspend fun collectAndPublishSnapshot(forceRefreshStatic: Boolean, seq: Int) {
        _isRefreshing.value = true
        try {
            val snapshot = repository.collectSnapshot(forceRefreshStatic = forceRefreshStatic)
            recordTelemetrySample(snapshot)
            _uiState.update { current ->
                val merged = mergeLatestAccess(snapshot)
                val ready = current as? DiagnosticsUiState.Ready
                val nextSnapshot = if (ready != null) {
                    stabilizeReferences(ready.snapshot, merged)
                } else {
                    merged
                }
                DiagnosticsUiState.Ready(nextSnapshot)
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            if (_uiState.value !is DiagnosticsUiState.Ready) {
                _uiState.value = DiagnosticsUiState.Error(
                    t.message ?: "Unable to collect device diagnostics."
                )
            }
        } finally {
            if (refreshSequence.get() == seq) {
                _isRefreshing.value = false
            }
            _isInitialLoadComplete.value = true
        }
    }

    /**
     * Immediately re-checks Shizuku binder and authorization state when the app returns to
     * foreground (e.g., after the user manually grants permission in the Shizuku app).
     */
    fun onAppResumed() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.invalidateResumeCaches()
                repository.refreshShizuku()
            }
            val current = _uiState.value
            if (current is DiagnosticsUiState.Ready &&
                refreshJob?.isActive != true &&
                !_isRefreshing.value &&
                (System.currentTimeMillis() - current.snapshot.lastUpdatedMillis) >= RESUME_REFRESH_COOLDOWN_MS
            ) {
                refresh(forceRefreshStatic = false)
            }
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
                latestVerifiedRoot = updatedRoot
                _uiState.update { current ->
                    if (current is DiagnosticsUiState.Ready) {
                        val withRoot = mergeRoot(current.snapshot, updatedRoot)
                        DiagnosticsUiState.Ready(
                            mergeShizuku(withRoot, repository.shizukuStatusFlow.value)
                        )
                    } else {
                        current
                    }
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
    suspend fun preparePdfExport(includeFullIpAddress: Boolean = false): Result<String> {
        if (_pdfExportState.value != PdfExportUiState.Idle) {
            return Result.failure(IllegalStateException("A PDF export is already in progress."))
        }
        return try {
            _pdfExportState.value = PdfExportUiState.PreparingSnapshot
            val collected = repository.collectSnapshot(forceRefreshStatic = false)
            val freshSnapshot = mergeLatestAccess(collected)
            _uiState.update { current ->
                val ready = current as? DiagnosticsUiState.Ready
                val next = if (ready != null) {
                    stabilizeReferences(ready.snapshot, freshSnapshot)
                } else {
                    freshSnapshot
                }
                DiagnosticsUiState.Ready(next)
            }

            _pdfExportState.value = PdfExportUiState.WritingPdf
            val generatedAtMillis = freshSnapshot.lastUpdatedMillis
            val fileName = DeviceReportNaming.defaultFileName(generatedAtMillis)
            val pdfBytes = withContext(Dispatchers.IO) {
                val document = DeviceReportBuilder.build(
                    snapshot = freshSnapshot,
                    appVersion = BuildConfig.VERSION_NAME,
                    generatedAtMillis = generatedAtMillis,
                    maskIpAddresses = !includeFullIpAddress
                )
                DeviceReportPdfGenerator.generateBytes(document)
            }
            pendingPdfExport = PreparedPdfExport(fileName = fileName, pdfBytes = pdfBytes)
            Result.success(fileName)
        } catch (ce: kotlinx.coroutines.CancellationException) {
            pendingPdfExport = null
            throw ce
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
        refreshJob?.cancel()
        repository.stopShizukuMonitoring()
    }

    companion object {
        private const val LIVE_TELEMETRY_INTERVAL_MS = 1_500L
        private const val FULL_DYNAMIC_SYNC_EVERY_N_TICKS = 10
        private const val RESUME_REFRESH_COOLDOWN_MS = 12_000L
        private const val MAX_TELEMETRY_SAMPLES = 2_400

        fun factory(repository: DeviceInfoRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DeviceInfoViewModel(repository) as T
                }
            }
    }
}
