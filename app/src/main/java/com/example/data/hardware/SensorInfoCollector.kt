package com.example.data.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import com.example.model.SensorDetail
import com.example.util.SensorNameFormatter

class SensorInfoCollector(private val context: Context) {

    @Volatile
    private var cachedSensors: List<SensorDetail>? = null

    internal fun peekCached(): List<SensorDetail>? = cachedSensors

    fun collect(forceRefresh: Boolean = false): List<SensorDetail> {
        if (!forceRefresh) {
            cachedSensors?.let { return it }
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return emptyList()

        return sensorManager.getSensorList(Sensor.TYPE_ALL)
            .map { sensor -> mapSensor(sensor) }
            .sortedWith(
                compareBy<SensorDetail> { it.displayName }
                    .thenBy { it.vendor }
                    .thenBy { it.rawName }
            )
            .also { cachedSensors = it }
    }

    internal fun mapSensor(sensor: Sensor): SensorDetail {
        val rawName = sensor.name?.trim()?.takeIf { it.isNotEmpty() } ?: "Unnamed Sensor"
        val stringType = sensor.stringType?.trim()?.takeIf { it.isNotEmpty() }
        val formatted = SensorNameFormatter.format(
            type = sensor.type,
            stringType = stringType,
            rawName = rawName,
            rawVendor = sensor.vendor,
            isWakeUp = sensor.isWakeUpSensor
        )

        return SensorDetail(
            displayName = formatted.displayName,
            rawName = rawName,
            typeName = formatted.typeName,
            stringType = stringType,
            rawType = sensor.type,
            vendor = formatted.vendor,
            version = sensor.version,
            powerMa = sensor.power,
            resolution = sensor.resolution,
            maxRange = sensor.maximumRange,
            isWakeUp = sensor.isWakeUpSensor
        )
    }
}
