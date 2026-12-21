package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.SettingsRepository
import com.example.model.AppSettings
import com.example.model.CopyMode
import com.example.model.OverviewCustomizationConfig
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository
) : ViewModel() {

    private val _hasLoadedSettings = MutableStateFlow(false)
    val hasLoadedSettings: StateFlow<Boolean> = _hasLoadedSettings.asStateFlow()

    val settings: StateFlow<AppSettings> = repository.settingsFlow
        .onEach { _hasLoadedSettings.value = true }
        .stateIn(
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

    fun markVersionSeen(versionCode: Long, versionName: String) {
        viewModelScope.launch { repository.markVersionSeen(versionCode, versionName) }
    }

    fun setOverviewCustomization(config: OverviewCustomizationConfig) {
        viewModelScope.launch { repository.setOverviewCustomization(config) }
    }

    fun resetOverviewCustomization() {
        viewModelScope.launch { repository.resetOverviewCustomization() }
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
