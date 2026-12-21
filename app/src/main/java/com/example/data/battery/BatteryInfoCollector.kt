package com.example.data.battery

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.example.model.BatteryInfo
import com.example.util.FormatUtils
import java.io.File

class BatteryInfoCollector(private val context: Context) {

    @Volatile
    private var cachedDesignCapacity: Pair<Double?, String?>? = null

    fun collect(): BatteryInfo {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percentage = if (level >= 0 && scale > 0) {
            FormatUtils.calculatePercentage(level.toLong(), scale.toLong())
        } else {
            val propCap = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            propCap?.takeIf { it in 0..100 }
        }

        val statusInt = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val chargingStatus = when (statusInt) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
            else -> "Unknown"
        }
        val isCharging = statusInt == BatteryManager.BATTERY_STATUS_CHARGING ||
            statusInt == BatteryManager.BATTERY_STATUS_FULL

        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val chargingSource = when {
            plugged == 0 -> "Battery (Unplugged)"
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> "AC Adapter"
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> "USB Port"
            (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> "Wireless Charger"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                (plugged and BatteryManager.BATTERY_PLUGGED_DOCK) != 0 -> "Dock"
            else -> "External Power"
        }

        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val temperatureCelsius = tempTenths?.takeIf { it != Int.MIN_VALUE && it > -500 && it < 1500 }
            ?.let { it / 10f }

        val voltageRaw = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val voltageMv = FormatUtils.normalizeBatteryVoltageMv(voltageRaw)

        val technology = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
            ?.takeIf { it.isNotBlank() }

        val healthInt = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val health = when (healthInt) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Unspecified Failure"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown / Unavailable"
        }

        val (capacityMah, capacityNote) = cachedDesignCapacity ?: readDesignCapacity().also {
            cachedDesignCapacity = it
        }

        val currentNow = readCurrentProperty(batteryManager)

        val chargeCounter = batteryManager?.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            ?.takeIf { it != Long.MIN_VALUE && it != Int.MIN_VALUE.toLong() && it > 0L }

        val cycleCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            intent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)?.takeIf { it > 0 }
        } else null

        return BatteryInfo(
            percentage = percentage,
            chargingStatus = chargingStatus,
            isCharging = isCharging,
            chargingSource = chargingSource,
            temperatureCelsius = temperatureCelsius,
            voltageMv = voltageMv,
            technology = technology,
            health = health,
            capacityMah = capacityMah,
            capacityNote = capacityNote,
            currentNowMicroAmps = currentNow,
            chargeCounterMicroAh = chargeCounter,
            cycleCount = cycleCount
        )
    }

    private fun readCurrentProperty(batteryManager: BatteryManager?): Long? {
        val now = batteryManager?.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            ?.takeIf { it != Long.MIN_VALUE && it != Int.MIN_VALUE.toLong() && it != 0L }
        if (now != null) return now

        val avg = batteryManager?.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)
            ?.takeIf { it != Long.MIN_VALUE && it != Int.MIN_VALUE.toLong() && it != 0L }
        if (avg != null) return avg

        return try {
            File("/sys/class/power_supply/battery/current_now")
                .takeIf { it.canRead() }
                ?.readText()
                ?.trim()
                ?.toLongOrNull()
                ?.takeIf { it != 0L }
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Attempts to read OEM-reported design battery capacity from Android's internal PowerProfile.
     * Never fabricates a value if hidden-API restrictions block access.
     */
    @SuppressLint("PrivateApi")
    private fun readDesignCapacity(): Pair<Double?, String?> {
        return try {
            val clazz = Class.forName("com.android.internal.os.PowerProfile")
            val ctor = clazz.getConstructor(Context::class.java)
            val profile = ctor.newInstance(context)
            val method = clazz.getMethod("getBatteryCapacity")
            val cap = (method.invoke(profile) as? Double) ?: 0.0
            if (cap >= 200.0 && cap <= 50_000.0) {
                cap to "Design capacity reported by system PowerProfile (estimated)"
            } else {
                null to "Not reliably exposed by this device firmware"
            }
        } catch (_: Throwable) {
            null to "Unavailable — restricted or not exposed by Android on this device"
        }
    }
}
