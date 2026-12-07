package com.example.data.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import com.example.model.SensorDetail

class SensorInfoCollector(private val context: Context) {

    @Volatile
    private var cachedSensors: List<SensorDetail>? = null

    fun collect(forceRefresh: Boolean = false): List<SensorDetail> {
        if (!forceRefresh) {
            cachedSensors?.let { return it }
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return emptyList()

        return sensorManager.getSensorList(Sensor.TYPE_ALL)
            .map { sensor ->
                SensorDetail(
                    name = sensor.name.ifBlank { "Unnamed Sensor" },
                    typeName = friendlySensorType(sensor),
                    vendor = sensor.vendor.ifBlank { "Unknown" },
                    version = sensor.version,
                    powerMa = sensor.power,
                    resolution = sensor.resolution,
                    maxRange = sensor.maximumRange,
                    isWakeUp = sensor.isWakeUpSensor
                )
            }
            .sortedWith(compareBy<SensorDetail> { it.typeName }.thenBy { it.name })
            .also { cachedSensors = it }
    }

    private fun friendlySensorType(sensor: Sensor): String {
        return when (sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> "Accelerometer"
            Sensor.TYPE_MAGNETIC_FIELD -> "Magnetometer"
            Sensor.TYPE_GYROSCOPE -> "Gyroscope"
            Sensor.TYPE_LIGHT -> "Ambient Light"
            Sensor.TYPE_PRESSURE -> "Barometer"
            Sensor.TYPE_PROXIMITY -> "Proximity"
            Sensor.TYPE_GRAVITY -> "Gravity"
            Sensor.TYPE_LINEAR_ACCELERATION -> "Linear Acceleration"
            Sensor.TYPE_ROTATION_VECTOR -> "Rotation Vector"
            Sensor.TYPE_RELATIVE_HUMIDITY -> "Humidity"
            Sensor.TYPE_AMBIENT_TEMPERATURE -> "Ambient Temperature"
            Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> "Uncalibrated Magnetometer"
            Sensor.TYPE_GAME_ROTATION_VECTOR -> "Game Rotation Vector"
            Sensor.TYPE_GYROSCOPE_UNCALIBRATED -> "Uncalibrated Gyroscope"
            Sensor.TYPE_SIGNIFICANT_MOTION -> "Significant Motion"
            Sensor.TYPE_STEP_DETECTOR -> "Step Detector"
            Sensor.TYPE_STEP_COUNTER -> "Step Counter"
            Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> "Geomagnetic Rotation Vector"
            Sensor.TYPE_HEART_RATE -> "Heart Rate"
            Sensor.TYPE_POSE_6DOF -> "6DoF Pose"
            Sensor.TYPE_STATIONARY_DETECT -> "Stationary Detect"
            Sensor.TYPE_MOTION_DETECT -> "Motion Detect"
            Sensor.TYPE_HEART_BEAT -> "Heart Beat"
            Sensor.TYPE_ACCELEROMETER_UNCALIBRATED -> "Uncalibrated Accelerometer"
            else -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && sensor.type == Sensor.TYPE_HINGE_ANGLE) {
                    "Hinge Angle"
                } else {
                    sensor.stringType
                        ?.substringAfterLast('.')
                        ?.replace('_', ' ')
                        ?.replaceFirstChar { it.uppercase() }
                        ?: "Custom Sensor (${sensor.type})"
                }
            }
        }
    }
}
