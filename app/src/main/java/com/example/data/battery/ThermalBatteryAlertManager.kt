package com.example.data.battery

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.update.UpdateNotificationManager
import com.example.model.AppSettings
import com.example.model.BatteryInfo
import com.example.util.FormatUtils
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

enum class BatteryAlertKind(val notificationId: Int) {
    THERMAL_HIGH(10101),
    BATTERY_LOW(10102),
    SLOW_CHARGING(10103)
}

data class BatteryAlertSignal(
    val kind: BatteryAlertKind,
    val title: String,
    val message: String,
    val highPriority: Boolean
)

object ThermalBatteryAlertEvaluator {
    const val DEFAULT_COOLDOWN_MS = 30L * 60L * 1000L
    private const val SLOW_CHARGE_MIN_WATTS = 2.2
    private const val SLOW_CHARGE_MIN_MA = 450.0

    fun evaluate(
        battery: BatteryInfo,
        settings: AppSettings,
        nowMillis: Long,
        lastAlertTimes: Map<BatteryAlertKind, Long>,
        cooldownMillis: Long = DEFAULT_COOLDOWN_MS
    ): List<BatteryAlertSignal> {
        val signals = mutableListOf<BatteryAlertSignal>()

        fun notOnCooldown(kind: BatteryAlertKind): Boolean {
            val prev = lastAlertTimes[kind] ?: return true
            return (nowMillis - prev) >= cooldownMillis
        }

        // 1. High battery temperature / overheat alert
        if (settings.thermalAlertsEnabled && notOnCooldown(BatteryAlertKind.THERMAL_HIGH)) {
            val tempC = battery.temperatureCelsius
            val overheated = battery.health.equals("Overheat", ignoreCase = true)
            if (overheated || (tempC != null && tempC >= settings.thermalAlertThresholdCelsius)) {
                val tempText = tempC?.let { String.format(Locale.US, "%.1f°C", it) } ?: "Overheat"
                val threshText = String.format(Locale.US, "%.0f°C", settings.thermalAlertThresholdCelsius)
                signals += BatteryAlertSignal(
                    kind = BatteryAlertKind.THERMAL_HIGH,
                    title = "High Battery Temperature ($tempText)",
                    message = if (overheated) {
                        "Android reports battery health as Overheat ($tempText). Let the device cool down."
                    } else {
                        "Battery temperature reached $tempText (alert threshold $threshText). Consider pausing heavy tasks or fast charging."
                    },
                    highPriority = true
                )
            }
        }

        // 2. Low battery alert while discharging
        if (settings.batteryLowAlertEnabled && notOnCooldown(BatteryAlertKind.BATTERY_LOW)) {
            val pct = battery.percentage
            if (!battery.isCharging && pct != null && pct <= settings.batteryLowThresholdPercent) {
                signals += BatteryAlertSignal(
                    kind = BatteryAlertKind.BATTERY_LOW,
                    title = "Battery Low ($pct%)",
                    message = "Battery dropped to $pct% (threshold ${settings.batteryLowThresholdPercent}%). Plug in soon to avoid shutdown.",
                    highPriority = false
                )
            }
        }

        // 3. Slow charging alert (only below 85% so normal trickle top-off doesn't trigger false alerts)
        if (settings.slowChargingAlertEnabled && notOnCooldown(BatteryAlertKind.SLOW_CHARGING)) {
            val pct = battery.percentage
            val isActivelyCharging = battery.isCharging &&
                battery.chargingStatus == "Charging" &&
                (pct == null || pct < 85)
            if (isActivelyCharging && battery.currentNowMicroAmps != null) {
                val ma = FormatUtils.normalizeCurrentMa(battery.currentNowMicroAmps, isCharging = true)
                val mv = battery.voltageMv?.let { FormatUtils.normalizeBatteryVoltageMv(it) }
                val watts = if (ma != null && mv != null) (mv.toDouble() * ma) / 1_000_000.0 else null
                val isSlow = (watts != null && watts < SLOW_CHARGE_MIN_WATTS) ||
                    (watts == null && ma != null && ma < SLOW_CHARGE_MIN_MA)
                if (isSlow) {
                    val rateDesc = watts?.let { String.format(Locale.US, "%.1f W", it) }
                        ?: ma?.let { String.format(Locale.US, "%.0f mA", it) }
                        ?: "low power"
                    signals += BatteryAlertSignal(
                        kind = BatteryAlertKind.SLOW_CHARGING,
                        title = "Slow Charging Detected ($rateDesc)",
                        message = "Connected to ${battery.chargingSource}, but charge rate is $rateDesc. Check cable, adapter, or thermal throttling.",
                        highPriority = false
                    )
                }
            }
        }

        return signals
    }
}

object ThermalBatteryAlertManager {
    const val CHANNEL_ID = "bonnet_alerts"
    const val EXTRA_OPEN_POWER = "dev.neverleft.deviceinfo.extra.OPEN_POWER"

    private val lastNotifiedTimes = ConcurrentHashMap<BatteryAlertKind, Long>()

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Thermal & Battery Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when battery temperature spikes, charge drops low, or slow charging is detected"
        }
        manager.createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun evaluateAndNotify(
        context: Context,
        battery: BatteryInfo,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (!settings.thermalAlertsEnabled && !settings.batteryLowAlertEnabled && !settings.slowChargingAlertEnabled) {
            return 0
        }
        if (!UpdateNotificationManager.hasNotificationPermission(context)) return 0
        val manager = context.getSystemService(NotificationManager::class.java) ?: return 0

        val signals = ThermalBatteryAlertEvaluator.evaluate(
            battery = battery,
            settings = settings,
            nowMillis = nowMillis,
            lastAlertTimes = lastNotifiedTimes
        )
        if (signals.isEmpty()) return 0

        ensureChannel(context)

        val openPowerIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_POWER, true)
        }

        var sentCount = 0
        signals.forEach { signal ->
            val pendingIntent = PendingIntent.getActivity(
                context,
                signal.kind.notificationId,
                openPowerIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_update)
                .setContentTitle(signal.title)
                .setContentText(signal.message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(signal.message))
                .setPriority(if (signal.highPriority) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            manager.notify(signal.kind.notificationId, notification)
            lastNotifiedTimes[signal.kind] = nowMillis
            sentCount++
        }
        return sentCount
    }
}
