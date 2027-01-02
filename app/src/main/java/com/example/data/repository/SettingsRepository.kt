package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import com.example.model.CopyMode
import com.example.model.OverviewCustomizationConfig
import com.example.model.OverviewGaugeId
import com.example.model.OverviewSectionId
import com.example.model.ThemeMode
import com.example.model.UpdateChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "deviceinfo_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val AUTO_INSTALL_SHIZUKU = booleanPreferencesKey("auto_install_updates_shizuku")
        val COPY_MODE = stringPreferencesKey("copy_mode")
        val UPDATE_CHANNEL = stringPreferencesKey("update_channel")
        val UPDATE_NOTIFICATIONS_ENABLED = booleanPreferencesKey("update_notifications_enabled")
        val LAST_NOTIFIED_UPDATE_TAG = stringPreferencesKey("last_notified_update_tag")
        val HAS_REQUESTED_NOTIFICATION_PERMISSION = booleanPreferencesKey("has_requested_notification_permission")
        val LAST_SEEN_VERSION_CODE = longPreferencesKey("last_seen_version_code")
        val LAST_SEEN_VERSION_NAME = stringPreferencesKey("last_seen_version_name")
        val HAS_COMPLETED_WELCOME = booleanPreferencesKey("has_completed_welcome")
        val FLOATING_NAV_BAR = booleanPreferencesKey("floating_nav_bar")
        val THERMAL_ALERTS_ENABLED = booleanPreferencesKey("thermal_alerts_enabled")
        val THERMAL_ALERT_THRESHOLD_C = floatPreferencesKey("thermal_alert_threshold_c")
        val BATTERY_LOW_ALERT_ENABLED = booleanPreferencesKey("battery_low_alert_enabled")
        val BATTERY_LOW_THRESHOLD_PCT = intPreferencesKey("battery_low_threshold_pct")
        val SLOW_CHARGING_ALERT_ENABLED = booleanPreferencesKey("slow_charging_alert_enabled")
        val OVERVIEW_SECTION_ORDER = stringPreferencesKey("overview_section_order")
        val OVERVIEW_HIDDEN_SECTIONS = stringPreferencesKey("overview_hidden_sections")
        val OVERVIEW_GAUGE_ORDER = stringPreferencesKey("overview_gauge_order")
        val OVERVIEW_VISIBLE_GAUGES = stringPreferencesKey("overview_visible_gauges")
        val BOTTOM_NAV_ORDER = stringPreferencesKey("bottom_nav_order")
        val HARDWARE_TAB_ORDER = stringPreferencesKey("hardware_tab_order")
        val POWER_TAB_ORDER = stringPreferencesKey("power_tab_order")
        val ACCESS_CARD_ORDER = stringPreferencesKey("access_card_order")
        val SYSTEM_CATEGORY_ORDER = stringPreferencesKey("system_category_order")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.SYSTEM)
        val copyModeName = prefs[Keys.COPY_MODE] ?: CopyMode.ALL.name
        val copyMode = runCatching { CopyMode.valueOf(copyModeName) }.getOrDefault(CopyMode.ALL)
        val updateChannelName = prefs[Keys.UPDATE_CHANNEL] ?: UpdateChannel.STABLE.name
        val updateChannel = runCatching { UpdateChannel.valueOf(updateChannelName) }
            .getOrDefault(UpdateChannel.STABLE)

        val defaultCustomization = OverviewCustomizationConfig()
        val parsedOrder = prefs[Keys.OVERVIEW_SECTION_ORDER]
            ?.split(',')
            ?.mapNotNull { name -> runCatching { OverviewSectionId.valueOf(name.trim()) }.getOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: defaultCustomization.sectionOrder

        val parsedHidden = prefs[Keys.OVERVIEW_HIDDEN_SECTIONS]
            ?.split(',')
            ?.filter { it.isNotBlank() }
            ?.mapNotNull { name -> runCatching { OverviewSectionId.valueOf(name.trim()) }.getOrNull() }
            ?.toSet()
            ?: defaultCustomization.hiddenSections

        val parsedGaugeOrder = prefs[Keys.OVERVIEW_GAUGE_ORDER]
            ?.split(',')
            ?.mapNotNull { name -> runCatching { OverviewGaugeId.valueOf(name.trim()) }.getOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: defaultCustomization.gaugeOrder

        val parsedGauges = prefs[Keys.OVERVIEW_VISIBLE_GAUGES]
            ?.split(',')
            ?.filter { it.isNotBlank() }
            ?.mapNotNull { name -> runCatching { OverviewGaugeId.valueOf(name.trim()) }.getOrNull() }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: defaultCustomization.visibleGauges

        fun parseStringOrder(key: Preferences.Key<String>, fallback: List<String>): List<String> =
            prefs[key]?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.takeIf { it.isNotEmpty() }
                ?: fallback

        AppSettings(
            themeMode = themeMode,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: false,
            autoInstallUpdatesWithShizuku = prefs[Keys.AUTO_INSTALL_SHIZUKU] ?: false,
            copyMode = copyMode,
            updateChannel = updateChannel,
            updateNotificationsEnabled = prefs[Keys.UPDATE_NOTIFICATIONS_ENABLED] ?: true,
            lastNotifiedUpdateTag = prefs[Keys.LAST_NOTIFIED_UPDATE_TAG]?.takeIf { it.isNotBlank() },
            hasRequestedNotificationPermission = prefs[Keys.HAS_REQUESTED_NOTIFICATION_PERMISSION] ?: false,
            lastSeenVersionCode = prefs[Keys.LAST_SEEN_VERSION_CODE] ?: 0L,
            lastSeenVersionName = prefs[Keys.LAST_SEEN_VERSION_NAME]?.takeIf { it.isNotBlank() },
            hasCompletedWelcome = prefs[Keys.HAS_COMPLETED_WELCOME] ?: false,
            floatingNavBar = prefs[Keys.FLOATING_NAV_BAR] ?: true,
            thermalAlertsEnabled = prefs[Keys.THERMAL_ALERTS_ENABLED] ?: false,
            thermalAlertThresholdCelsius = (prefs[Keys.THERMAL_ALERT_THRESHOLD_C] ?: 42f).coerceIn(36f, 55f),
            batteryLowAlertEnabled = prefs[Keys.BATTERY_LOW_ALERT_ENABLED] ?: false,
            batteryLowThresholdPercent = (prefs[Keys.BATTERY_LOW_THRESHOLD_PCT] ?: 20).coerceIn(5, 50),
            slowChargingAlertEnabled = prefs[Keys.SLOW_CHARGING_ALERT_ENABLED] ?: false,
            overviewCustomization = OverviewCustomizationConfig(
                sectionOrder = parsedOrder,
                hiddenSections = parsedHidden,
                gaugeOrder = parsedGaugeOrder,
                visibleGauges = parsedGauges,
                bottomNavOrder = parseStringOrder(Keys.BOTTOM_NAV_ORDER, defaultCustomization.bottomNavOrder),
                hardwareTabOrder = parseStringOrder(Keys.HARDWARE_TAB_ORDER, defaultCustomization.hardwareTabOrder),
                powerTabOrder = parseStringOrder(Keys.POWER_TAB_ORDER, defaultCustomization.powerTabOrder),
                accessCardOrder = parseStringOrder(Keys.ACCESS_CARD_ORDER, defaultCustomization.accessCardOrder),
                systemCategoryOrder = parseStringOrder(Keys.SYSTEM_CATEGORY_ORDER, defaultCustomization.systemCategoryOrder)
            ).normalized()
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setAutoInstallUpdatesWithShizuku(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_INSTALL_SHIZUKU] = enabled }
    }

    suspend fun setCopyMode(mode: CopyMode) {
        context.settingsDataStore.edit { it[Keys.COPY_MODE] = mode.name }
    }

    suspend fun setUpdateChannel(channel: UpdateChannel) {
        context.settingsDataStore.edit { it[Keys.UPDATE_CHANNEL] = channel.name }
    }

    suspend fun setUpdateNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.UPDATE_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun markUpdateNotified(tagName: String) {
        context.settingsDataStore.edit { it[Keys.LAST_NOTIFIED_UPDATE_TAG] = tagName.trim() }
    }

    suspend fun markNotificationPermissionRequested() {
        context.settingsDataStore.edit { it[Keys.HAS_REQUESTED_NOTIFICATION_PERMISSION] = true }
    }

    suspend fun markVersionSeen(versionCode: Long, versionName: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_SEEN_VERSION_CODE] = versionCode
            prefs[Keys.LAST_SEEN_VERSION_NAME] = versionName.trim()
        }
    }

    suspend fun setHasCompletedWelcome(completed: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAS_COMPLETED_WELCOME] = completed }
    }

    suspend fun setFloatingNavBar(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.FLOATING_NAV_BAR] = enabled }
    }

    suspend fun setThermalAlertsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.THERMAL_ALERTS_ENABLED] = enabled }
    }

    suspend fun setThermalAlertThresholdCelsius(celsius: Float) {
        context.settingsDataStore.edit { it[Keys.THERMAL_ALERT_THRESHOLD_C] = celsius.coerceIn(36f, 55f) }
    }

    suspend fun setBatteryLowAlertEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BATTERY_LOW_ALERT_ENABLED] = enabled }
    }

    suspend fun setBatteryLowThresholdPercent(percent: Int) {
        context.settingsDataStore.edit { it[Keys.BATTERY_LOW_THRESHOLD_PCT] = percent.coerceIn(5, 50) }
    }

    suspend fun setSlowChargingAlertEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SLOW_CHARGING_ALERT_ENABLED] = enabled }
    }

    suspend fun completeWelcome(versionCode: Long, versionName: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_WELCOME] = true
            val existingCode = prefs[Keys.LAST_SEEN_VERSION_CODE] ?: 0L
            if (existingCode == 0L) {
                prefs[Keys.LAST_SEEN_VERSION_CODE] = versionCode
                prefs[Keys.LAST_SEEN_VERSION_NAME] = versionName.trim()
            }
        }
    }

    suspend fun setOverviewCustomization(config: OverviewCustomizationConfig) {
        val normalized = config.normalized()
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.OVERVIEW_SECTION_ORDER] = normalized.sectionOrder.joinToString(",") { it.name }
            prefs[Keys.OVERVIEW_HIDDEN_SECTIONS] = normalized.hiddenSections.joinToString(",") { it.name }
            prefs[Keys.OVERVIEW_GAUGE_ORDER] = normalized.gaugeOrder.joinToString(",") { it.name }
            prefs[Keys.OVERVIEW_VISIBLE_GAUGES] = normalized.visibleGauges.joinToString(",") { it.name }
            prefs[Keys.BOTTOM_NAV_ORDER] = normalized.bottomNavOrder.joinToString(",")
            prefs[Keys.HARDWARE_TAB_ORDER] = normalized.hardwareTabOrder.joinToString(",")
            prefs[Keys.POWER_TAB_ORDER] = normalized.powerTabOrder.joinToString(",")
            prefs[Keys.ACCESS_CARD_ORDER] = normalized.accessCardOrder.joinToString(",")
            prefs[Keys.SYSTEM_CATEGORY_ORDER] = normalized.systemCategoryOrder.joinToString(",")
        }
    }

    suspend fun resetOverviewCustomization() {
        setOverviewCustomization(OverviewCustomizationConfig())
    }
}
