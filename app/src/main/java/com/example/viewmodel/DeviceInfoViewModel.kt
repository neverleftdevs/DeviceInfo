package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.DeviceInfoRepository
import com.example.model.DiagnosticsUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DeviceInfoViewModel(
    private val repository: DeviceInfoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<DiagnosticsUiState>(DiagnosticsUiState.Loading)
    val uiState: StateFlow<DiagnosticsUiState> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isVerifyingRoot = MutableStateFlow(false)
    val isVerifyingRoot: StateFlow<Boolean> = _isVerifyingRoot.asStateFlow()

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
                    val updatedOverview = current.snapshot.overview.copy(
                        shizukuSummary = latestShizuku.headline,
                        shizukuTone = repository.mapShizukuTone(latestShizuku.state)
                    )
                    val updatedAccess = current.snapshot.access.copy(shizuku = latestShizuku)
                    _uiState.value = DiagnosticsUiState.Ready(
                        current.snapshot.copy(
                            overview = updatedOverview,
                            access = updatedAccess,
                            lastUpdatedMillis = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    private fun startPeriodicDynamicRefresh() {
        liveRefreshJob?.cancel()
        liveRefreshJob = viewModelScope.launch {
            while (isActive) {
                delay(5_000L)
                if (_uiState.value is DiagnosticsUiState.Ready && !_isRefreshing.value) {
                    runCatching { repository.collectSnapshot(forceRefreshStatic = false) }
                        .onSuccess { snapshot ->
                            _uiState.value = DiagnosticsUiState.Ready(snapshot)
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
                _uiState.value = DiagnosticsUiState.Ready(snapshot)
            } catch (t: Throwable) {
                if (_uiState.value !is DiagnosticsUiState.Ready) {
                    _uiState.value = DiagnosticsUiState.Error(
                        t.message ?: "Unable to collect device diagnostics."
                    )
                }
            } finally {
                _isRefreshing.value = false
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
                val current = _uiState.value
                if (current is DiagnosticsUiState.Ready) {
                    val updatedOverview = current.snapshot.overview.copy(
                        rootSummary = updatedRoot.headline,
                        rootTone = repository.mapRootTone(updatedRoot.state)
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

    fun requestShizukuPermission(): Boolean {
        return repository.requestShizukuPermission()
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
