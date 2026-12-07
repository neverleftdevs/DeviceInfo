package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.DeviceInfoRepository
import com.example.model.IntegrityReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface IntegrityUiState {
    data object Loading : IntegrityUiState
    data class Ready(val report: IntegrityReport) : IntegrityUiState
    data class Error(val message: String) : IntegrityUiState
}

class IntegrityViewModel(
    private val repository: DeviceInfoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<IntegrityUiState>(IntegrityUiState.Loading)
    val uiState: StateFlow<IntegrityUiState> = _uiState.asStateFlow()

    init {
        runCheck()
    }

    fun runCheck() {
        viewModelScope.launch {
            _uiState.value = IntegrityUiState.Loading
            try {
                val report = repository.runIntegrityCheck()
                _uiState.value = IntegrityUiState.Ready(report)
            } catch (t: Throwable) {
                _uiState.value = IntegrityUiState.Error(
                    t.message ?: "Integrity check could not complete."
                )
            }
        }
    }

    companion object {
        fun factory(repository: DeviceInfoRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return IntegrityViewModel(repository) as T
                }
            }
    }
}
