package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.connectivity.InternetSpeedTester
import com.example.model.ConnectivityInfo
import com.example.model.SpeedTestPhase
import com.example.model.SpeedTestState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SpeedTestViewModel(
    private val speedTester: InternetSpeedTester = InternetSpeedTester()
) : ViewModel() {

    private val _state = MutableStateFlow(SpeedTestState())
    val state: StateFlow<SpeedTestState> = _state.asStateFlow()

    private var activeJob: Job? = null

    fun isRunning(): Boolean {
        return when (_state.value.phase) {
            SpeedTestPhase.PING, SpeedTestPhase.DOWNLOAD, SpeedTestPhase.UPLOAD -> true
            else -> false
        }
    }

    fun startTest(connectivity: ConnectivityInfo) {
        if (isRunning()) return

        if (!connectivity.isConnected) {
            _state.value = SpeedTestState(
                phase = SpeedTestPhase.ERROR,
                transportLabel = connectivity.activeTransport,
                errorMessage = "Device is offline. Connect to Wi-Fi or Mobile Data to run a speed test."
            )
            return
        }

        val transportLabel = buildString {
            append(connectivity.activeTransport)
            connectivity.mobileNetworkType?.takeIf { connectivity.activeTransport == "Mobile Data" }?.let {
                append(" · $it")
            }
            connectivity.wifiStandard?.takeIf { connectivity.activeTransport == "Wi-Fi" }?.let {
                append(" · $it")
            }
        }

        activeJob?.cancel()
        _state.value = SpeedTestState(
            phase = SpeedTestPhase.PING,
            progress = 0.02f,
            transportLabel = transportLabel
        )
        activeJob = viewModelScope.launch(Dispatchers.IO) {
            speedTester.runSpeedTest(transportLabel).collect { next ->
                if (isActive) {
                    _state.value = next
                }
            }
        }
    }

    fun stopTest() {
        activeJob?.cancel()
        activeJob = null
        val prev = _state.value
        _state.value = prev.copy(
            phase = SpeedTestPhase.IDLE,
            liveMbps = 0.0,
            progress = 0f,
            errorMessage = null
        )
    }

    override fun onCleared() {
        super.onCleared()
        activeJob?.cancel()
    }

    companion object {
        fun factory(speedTester: InternetSpeedTester): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SpeedTestViewModel(speedTester) as T
                }
            }
    }
}
