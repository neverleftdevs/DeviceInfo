package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.battery.BatteryInfoCollector
import com.example.data.hardware.RamInfoCollector
import com.example.data.storage.StorageInfoCollector
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.util.FormatUtils
import java.util.Locale

data class BonnetWidgetData(
    val deviceModel: String,
    val ramPercent: Int,
    val ramDetail: String,
    val batteryPercent: Int?,
    val batteryDetail: String,
    val batteryTempShort: String,
    val storagePercent: Int,
    val storageDetail: String,
    val updatedAtText: String
)

object BonnetWidgetUpdater {
    const val ACTION_REFRESH_WIDGETS = "dev.neverleft.deviceinfo.action.REFRESH_WIDGETS"

    fun buildData(context: Context, snapshot: DeviceDiagnosticsSnapshot? = null): BonnetWidgetData {
        val ram = snapshot?.hardware?.ram ?: RamInfoCollector(context).collect()
        val battery = snapshot?.battery ?: BatteryInfoCollector(context).collect()
        val storage = snapshot?.storage ?: StorageInfoCollector(context).collect()
        val model = snapshot?.overview?.model?.takeIf { it.isNotBlank() } ?: Build.MODEL

        val ramUsedGb = ram.usedBytes / (1024.0 * 1024.0 * 1024.0)
        val ramTotalGb = ram.totalBytes / (1024.0 * 1024.0 * 1024.0)
        val ramDetail = String.format(Locale.US, "%.1f / %.1f GB", ramUsedGb, ramTotalGb)

        val tempShort = battery.temperatureCelsius?.let {
            String.format(Locale.US, "%.1f°C", it)
        } ?: "--°C"
        val batteryDetail = if (battery.isCharging) "⚡ $tempShort" else tempShort

        val storageAvail = FormatUtils.formatStorageDecimal(storage.internalAvailableBytes)
        val storageDetail = "$storageAvail free"

        val updatedText = "Updated ${FormatUtils.formatTimestamp(System.currentTimeMillis())}"

        return BonnetWidgetData(
            deviceModel = model,
            ramPercent = ram.usagePercent.coerceIn(0, 100),
            ramDetail = ramDetail,
            batteryPercent = battery.percentage?.coerceIn(0, 100),
            batteryDetail = batteryDetail,
            batteryTempShort = tempShort,
            storagePercent = storage.internalUsagePercent.coerceIn(0, 100),
            storageDetail = storageDetail,
            updatedAtText = updatedText
        )
    }

    fun updateAllWidgets(context: Context, snapshot: DeviceDiagnosticsSnapshot? = null) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val data = runCatching { buildData(context, snapshot) }.getOrNull() ?: return

        val vitalsComponent = ComponentName(context, BonnetVitalsWidgetProvider::class.java)
        val vitalsIds = manager.getAppWidgetIds(vitalsComponent)
        if (vitalsIds.isNotEmpty()) {
            val views = buildVitalsViews(context, data)
            vitalsIds.forEach { id -> manager.updateAppWidget(id, views) }
        }

        val compactComponent = ComponentName(context, BonnetCompactWidgetProvider::class.java)
        val compactIds = manager.getAppWidgetIds(compactComponent)
        if (compactIds.isNotEmpty()) {
            val views = buildCompactViews(context, data)
            compactIds.forEach { id -> manager.updateAppWidget(id, views) }
        }
    }

    fun buildVitalsViews(context: Context, data: BonnetWidgetData): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_bonnet_vitals)
        views.setTextViewText(R.id.widget_vitals_title, "${data.deviceModel} · Vitals")
        views.setTextViewText(R.id.widget_vitals_subtitle, data.updatedAtText)

        views.setTextViewText(R.id.widget_ram_value, "${data.ramPercent}%")
        views.setProgressBar(R.id.widget_ram_progress, 100, data.ramPercent, false)
        views.setTextViewText(R.id.widget_ram_detail, data.ramDetail)

        val batPct = data.batteryPercent ?: 0
        views.setTextViewText(R.id.widget_battery_value, data.batteryPercent?.let { "$it%" } ?: "--%")
        views.setProgressBar(R.id.widget_battery_progress, 100, batPct, false)
        views.setTextViewText(R.id.widget_battery_detail, data.batteryDetail)

        views.setTextViewText(R.id.widget_storage_value, "${data.storagePercent}%")
        views.setProgressBar(R.id.widget_storage_progress, 100, data.storagePercent, false)
        views.setTextViewText(R.id.widget_storage_detail, data.storageDetail)

        views.setOnClickPendingIntent(R.id.widget_vitals_root, openAppPendingIntent(context, 9001))
        views.setOnClickPendingIntent(
            R.id.widget_vitals_refresh,
            refreshPendingIntent(context, BonnetVitalsWidgetProvider::class.java, 9002)
        )
        return views
    }

    fun buildCompactViews(context: Context, data: BonnetWidgetData): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_bonnet_compact)
        views.setTextViewText(R.id.widget_compact_ram, "${data.ramPercent}%")
        views.setTextViewText(R.id.widget_compact_battery, data.batteryPercent?.let { "$it%" } ?: "--%")
        views.setTextViewText(R.id.widget_compact_temp, data.batteryTempShort)

        views.setOnClickPendingIntent(R.id.widget_compact_root, openAppPendingIntent(context, 9003))
        views.setOnClickPendingIntent(
            R.id.widget_compact_refresh,
            refreshPendingIntent(context, BonnetCompactWidgetProvider::class.java, 9004)
        )
        return views
    }

    fun requestPinVitalsWidget(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context) ?: return false
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, BonnetVitalsWidgetProvider::class.java)
        return runCatching {
            manager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
    }

    private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun refreshPendingIntent(context: Context, providerClass: Class<*>, requestCode: Int): PendingIntent {
        val intent = Intent(context, providerClass).apply {
            action = ACTION_REFRESH_WIDGETS
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class BonnetVitalsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val data = runCatching { BonnetWidgetUpdater.buildData(context) }.getOrNull() ?: return
        val views = BonnetWidgetUpdater.buildVitalsViews(context, data)
        appWidgetIds.forEach { id -> appWidgetManager.updateAppWidget(id, views) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == BonnetWidgetUpdater.ACTION_REFRESH_WIDGETS) {
            BonnetWidgetUpdater.updateAllWidgets(context)
        }
    }
}

class BonnetCompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val data = runCatching { BonnetWidgetUpdater.buildData(context) }.getOrNull() ?: return
        val views = BonnetWidgetUpdater.buildCompactViews(context, data)
        appWidgetIds.forEach { id -> appWidgetManager.updateAppWidget(id, views) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == BonnetWidgetUpdater.ACTION_REFRESH_WIDGETS) {
            BonnetWidgetUpdater.updateAllWidgets(context)
        }
    }
}
