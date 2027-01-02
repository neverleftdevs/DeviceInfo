package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.SettingsRepository
import com.example.model.AppSettings
import com.example.model.CopyMode
import com.example.model.OverviewCustomizationConfig
import com.example.model.ThemeMode
import com.example.model.UpdateChannel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository
) : ViewModel() {

    private val _hasLoadedSettings = MutableStateFlow(false)
    val hasLoadedSettings: StateFlow<Boolean> = _hasLoadedSettings.asStateFlow()

    private val pendingCustomization = MutableStateFlow<OverviewCustomizationConfig?>(null)
    private val customizationWrites = Channel<OverviewCustomizationConfig>(Channel.CONFLATED)

    init {
        viewModelScope.launch {
            for (config in customizationWrites) {
                try {
                    repository.setOverviewCustomization(config)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    // Keep the writer loop alive after transient DataStore I/O errors.
                }
            }
        }
    }

    val settings: StateFlow<AppSettings> = combine(
        repository.settingsFlow.onEach { _hasLoadedSettings.value = true },
        pendingCustomization
    ) { persisted, pending ->
        if (pending != null) {
            persisted.copy(overviewCustomization = pending)
        } else {
            persisted
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.setDynamicColor(enabled) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoCheckUpdates(enabled) }
    }

    fun setAutoInstallUpdatesWithShizuku(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoInstallUpdatesWithShizuku(enabled) }
    }

    fun setCopyMode(mode: CopyMode) {
        viewModelScope.launch { repository.setCopyMode(mode) }
    }

    fun setUpdateChannel(channel: UpdateChannel) {
        viewModelScope.launch { repository.setUpdateChannel(channel) }
    }

    fun setUpdateNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setUpdateNotificationsEnabled(enabled) }
    }

    fun markUpdateNotified(tagName: String) {
        viewModelScope.launch { repository.markUpdateNotified(tagName) }
    }

    fun markNotificationPermissionRequested() {
        viewModelScope.launch { repository.markNotificationPermissionRequested() }
    }

    fun markVersionSeen(versionCode: Long, versionName: String) {
        viewModelScope.launch { repository.markVersionSeen(versionCode, versionName) }
    }

    fun setHasCompletedWelcome(completed: Boolean) {
        viewModelScope.launch { repository.setHasCompletedWelcome(completed) }
    }

    fun setFloatingNavBar(enabled: Boolean) {
        viewModelScope.launch { repository.setFloatingNavBar(enabled) }
    }

    fun setThermalAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setThermalAlertsEnabled(enabled) }
    }

    fun setThermalAlertThresholdCelsius(celsius: Float) {
        viewModelScope.launch { repository.setThermalAlertThresholdCelsius(celsius) }
    }

    fun setBatteryLowAlertEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setBatteryLowAlertEnabled(enabled) }
    }

    fun setBatteryLowThresholdPercent(percent: Int) {
        viewModelScope.launch { repository.setBatteryLowThresholdPercent(percent) }
    }

    fun setSlowChargingAlertEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setSlowChargingAlertEnabled(enabled) }
    }

    fun completeWelcome(versionCode: Long, versionName: String) {
        viewModelScope.launch { repository.completeWelcome(versionCode, versionName) }
    }

    private fun currentEffectiveCustomization(): OverviewCustomizationConfig =
        (pendingCustomization.value ?: settings.value.overviewCustomization).normalized()

    fun setOverviewCustomization(config: OverviewCustomizationConfig) {
        val normalized = config.normalized()
        if (normalized == currentEffectiveCustomization() && pendingCustomization.value != null) {
            return
        }
        pendingCustomization.value = normalized
        customizationWrites.trySend(normalized)
    }

    fun updateOverviewCustomization(
        transform: (OverviewCustomizationConfig) -> OverviewCustomizationConfig
    ) {
        val current = currentEffectiveCustomization()
        val updated = transform(current).normalized()
        if (updated == current) return
        pendingCustomization.value = updated
        customizationWrites.trySend(updated)
    }

    fun resetOverviewCustomization() {
        val defaultConfig = OverviewCustomizationConfig()
        pendingCustomization.value = defaultConfig
        customizationWrites.trySend(defaultConfig)
    }

    companion object {
        fun factory(repository: SettingsRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(repository) as T
                }
            }
    }
}
