package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.DeviceInfoRepository
import com.example.model.IntegrityReport
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface IntegrityUiState {
    data object Initial : IntegrityUiState
    data object Loading : IntegrityUiState
    data class Ready(
        val report: IntegrityReport,
        val isRefreshing: Boolean = false
    ) : IntegrityUiState
    data class Error(val message: String) : IntegrityUiState
}

class IntegrityViewModel(
    private val repository: DeviceInfoRepository,
    autoRunOnInit: Boolean = true
) : ViewModel() {

    private val _uiState = MutableStateFlow<IntegrityUiState>(IntegrityUiState.Initial)
    val uiState: StateFlow<IntegrityUiState> = _uiState.asStateFlow()

    private var activeCheckJob: Job? = null

    init {
        if (autoRunOnInit) {
            runCheck()
        }
    }

    fun ensureLoaded() {
        if (_uiState.value is IntegrityUiState.Initial) {
            runCheck()
        }
    }

    fun runCheck() {
        if (activeCheckJob?.isActive == true) return
        activeCheckJob = viewModelScope.launch {
            val previousReady = _uiState.value as? IntegrityUiState.Ready
            _uiState.value = if (previousReady != null) {
                previousReady.copy(isRefreshing = true)
            } else {
                IntegrityUiState.Loading
            }
            try {
                val report = repository.runIntegrityCheck()
                _uiState.value = IntegrityUiState.Ready(report = report, isRefreshing = false)
            } catch (t: Throwable) {
                _uiState.value = IntegrityUiState.Error(
                    t.message ?: "Integrity check could not complete."
                )
            }
        }
    }

    suspend fun awaitReportForExport(): IntegrityReport? {
        val current = _uiState.value
        if (current is IntegrityUiState.Ready) return current.report
        if (current is IntegrityUiState.Initial || current is IntegrityUiState.Error) {
            runCheck()
        }
        activeCheckJob?.join()
        return (_uiState.value as? IntegrityUiState.Ready)?.report
    }

    companion object {
        fun factory(
            repository: DeviceInfoRepository,
            autoRunOnInit: Boolean = true
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return IntegrityViewModel(repository, autoRunOnInit = autoRunOnInit) as T
                }
            }
    }
}
