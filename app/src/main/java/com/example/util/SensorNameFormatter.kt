package com.example.util

import android.hardware.Sensor
import android.os.Build
import java.util.Locale

object SensorNameFormatter {

    data class FormattedSensor(
        val displayName: String,
        val typeName: String,
        val vendor: String
    )

    private val stringTypeMap: Map<String, String> = mapOf(
        "android.sensor.accelerometer" to "Accelerometer",
        "android.sensor.magnetic_field" to "Magnetometer",
        "android.sensor.orientation" to "Orientation Sensor",
        "android.sensor.gyroscope" to "Gyroscope",
        "android.sensor.light" to "Ambient Light Sensor",
        "android.sensor.pressure" to "Barometer",
        "android.sensor.temperature" to "Device Temperature Sensor",
        "android.sensor.proximity" to "Proximity Sensor",
        "android.sensor.gravity" to "Gravity Sensor",
        "android.sensor.linear_acceleration" to "Linear Acceleration Sensor",
        "android.sensor.rotation_vector" to "Rotation Vector",
        "android.sensor.relative_humidity" to "Relative Humidity Sensor",
        "android.sensor.ambient_temperature" to "Ambient Temperature Sensor",
        "android.sensor.magnetic_field_uncalibrated" to "Uncalibrated Magnetometer",
        "android.sensor.game_rotation_vector" to "Game Rotation Vector",
        "android.sensor.gyroscope_uncalibrated" to "Uncalibrated Gyroscope",
        "android.sensor.significant_motion" to "Significant Motion",
        "android.sensor.step_detector" to "Step Detector",
        "android.sensor.step_counter" to "Step Counter",
        "android.sensor.geomagnetic_rotation_vector" to "Geomagnetic Rotation Vector",
        "android.sensor.heart_rate" to "Heart Rate Sensor",
        "android.sensor.tilt_detector" to "Tilt Detector",
        "android.sensor.wake_gesture" to "Wake Gesture",
        "android.sensor.glance_gesture" to "Glance Gesture",
        "android.sensor.pick_up_gesture" to "Pick-up Gesture",
        "android.sensor.wrist_tilt_gesture" to "Wrist Tilt Gesture",
        "android.sensor.device_orientation" to "Device Orientation",
        "android.sensor.pose_6dof" to "6DoF Pose",
        "android.sensor.stationary_detect" to "Stationary Detector",
        "android.sensor.motion_detect" to "Motion Detector",
        "android.sensor.heart_beat" to "Heart Beat Sensor",
        "android.sensor.dynamic_sensor_meta" to "Dynamic Sensor Meta",
        "android.sensor.low_latency_offbody_detect" to "Off-Body Detector",
        "android.sensor.accelerometer_uncalibrated" to "Uncalibrated Accelerometer",
        "android.sensor.hinge_angle" to "Hinge Angle Sensor",
        "android.sensor.head_tracker" to "Head Tracker",
        "android.sensor.accelerometer_limited_axes" to "Limited-Axes Accelerometer",
        "android.sensor.gyroscope_limited_axes" to "Limited-Axes Gyroscope",
        "android.sensor.accelerometer_limited_axes_uncalibrated" to "Uncalibrated Limited-Axes Accelerometer",
        "android.sensor.gyroscope_limited_axes_uncalibrated" to "Uncalibrated Limited-Axes Gyroscope",
        "android.sensor.heading" to "Heading Sensor"
    )

    private val tokenReplacements: Map<String, String> = mapOf(
        "uncali" to "Uncalibrated",
        "uncal" to "Uncalibrated",
        "uncalibrated" to "Uncalibrated",
        "acc" to "Accelerometer",
        "accel" to "Accelerometer",
        "accelerometer" to "Accelerometer",
        "gyro" to "Gyroscope",
        "gyroscope" to "Gyroscope",
        "mag" to "Magnetometer",
        "magnetometer" to "Magnetometer",
        "prox" to "Proximity",
        "proximity" to "Proximity",
        "baro" to "Barometer",
        "temp" to "Temperature",
        "geomag" to "Geomagnetic",
        "sig" to "Significant",
        "rot" to "Rotation",
        "rotvec" to "Rotation Vector",
        "tof" to "ToF",
        "sar" to "SAR",
        "ir" to "IR",
        "rgb" to "RGB",
        "uv" to "UV",
        "als" to "Ambient Light Sensor",
        "imu" to "IMU",
        "6dof" to "6DoF",
        "dof" to "DoF",
        "amd" to "Absolute Motion Detector",
        "rmd" to "Relative Motion Detector",
        "smd" to "Significant Motion Detector",
        "pedometer" to "Pedometer"
    )

    fun format(sensor: Sensor): FormattedSensor = format(
        type = sensor.type,
        stringType = sensor.stringType,
        rawName = sensor.name,
        rawVendor = sensor.vendor,
        isWakeUp = sensor.isWakeUpSensor
    )

    fun format(
        type: Int,
        stringType: String?,
        rawName: String?,
        rawVendor: String?,
        isWakeUp: Boolean
    ): FormattedSensor {
        val baseTypeName = resolveStandardType(type)
            ?: resolveStandardStringType(stringType)
            ?: resolveCustomOrVendorName(type = type, stringType = stringType, rawName = rawName)

        val displayName = if (
            isWakeUp &&
            !baseTypeName.contains("wake", ignoreCase = true)
        ) {
            "$baseTypeName (Wake-up)"
        } else {
            baseTypeName
        }

        val vendor = rawVendor
            ?.trim()
            ?.replace(Regex("\\s+"), " ")
            ?.takeIf { it.isNotEmpty() }
            ?: "Unknown Vendor"

        return FormattedSensor(
            displayName = displayName,
            typeName = baseTypeName,
            vendor = vendor
        )
    }

    @Suppress("DEPRECATION")
    private fun resolveStandardType(type: Int): String? = when (type) {
        Sensor.TYPE_ACCELEROMETER -> "Accelerometer"
        Sensor.TYPE_MAGNETIC_FIELD -> "Magnetometer"
        Sensor.TYPE_ORIENTATION -> "Orientation Sensor"
        Sensor.TYPE_GYROSCOPE -> "Gyroscope"
        Sensor.TYPE_LIGHT -> "Ambient Light Sensor"
        Sensor.TYPE_PRESSURE -> "Barometer"
        Sensor.TYPE_TEMPERATURE -> "Device Temperature Sensor"
        Sensor.TYPE_PROXIMITY -> "Proximity Sensor"
        Sensor.TYPE_GRAVITY -> "Gravity Sensor"
        Sensor.TYPE_LINEAR_ACCELERATION -> "Linear Acceleration Sensor"
        Sensor.TYPE_ROTATION_VECTOR -> "Rotation Vector"
        Sensor.TYPE_RELATIVE_HUMIDITY -> "Relative Humidity Sensor"
        Sensor.TYPE_AMBIENT_TEMPERATURE -> "Ambient Temperature Sensor"
        Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> "Uncalibrated Magnetometer"
        Sensor.TYPE_GAME_ROTATION_VECTOR -> "Game Rotation Vector"
        Sensor.TYPE_GYROSCOPE_UNCALIBRATED -> "Uncalibrated Gyroscope"
        Sensor.TYPE_SIGNIFICANT_MOTION -> "Significant Motion"
        Sensor.TYPE_STEP_DETECTOR -> "Step Detector"
        Sensor.TYPE_STEP_COUNTER -> "Step Counter"
        Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> "Geomagnetic Rotation Vector"
        Sensor.TYPE_HEART_RATE -> "Heart Rate Sensor"
        Sensor.TYPE_POSE_6DOF -> "6DoF Pose"
        Sensor.TYPE_STATIONARY_DETECT -> "Stationary Detector"
        Sensor.TYPE_MOTION_DETECT -> "Motion Detector"
        Sensor.TYPE_HEART_BEAT -> "Heart Beat Sensor"
        Sensor.TYPE_LOW_LATENCY_OFFBODY_DETECT -> "Off-Body Detector"
        Sensor.TYPE_ACCELEROMETER_UNCALIBRATED -> "Uncalibrated Accelerometer"
        else -> when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && type == Sensor.TYPE_HINGE_ANGLE ->
                "Hinge Angle Sensor"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && type == Sensor.TYPE_HEAD_TRACKER ->
                "Head Tracker"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && type == Sensor.TYPE_ACCELEROMETER_LIMITED_AXES ->
                "Limited-Axes Accelerometer"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && type == Sensor.TYPE_GYROSCOPE_LIMITED_AXES ->
                "Limited-Axes Gyroscope"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && type == Sensor.TYPE_ACCELEROMETER_LIMITED_AXES_UNCALIBRATED ->
                "Uncalibrated Limited-Axes Accelerometer"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && type == Sensor.TYPE_GYROSCOPE_LIMITED_AXES_UNCALIBRATED ->
                "Uncalibrated Limited-Axes Gyroscope"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && type == Sensor.TYPE_HEADING ->
                "Heading Sensor"
            else -> null
        }
    }

    private fun resolveStandardStringType(stringType: String?): String? {
        val normalized = stringType?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() } ?: return null
        stringTypeMap[normalized]?.let { return it }
        if (normalized.startsWith("android.sensor.")) {
            val suffix = normalized.removePrefix("android.sensor.")
            val formatted = formatIdentifierTokens(suffix)
            if (formatted != null) return formatted
        }
        return null
    }

    private fun resolveCustomOrVendorName(
        type: Int,
        stringType: String?,
        rawName: String?
    ): String {
        val rawCandidate = formatIdentifierTokens(rawName)
        val stringTypeCandidate = formatStringTypeSuffix(stringType)

        return when {
            rawCandidate != null && stringTypeCandidate != null -> {
                // Prefer the cleaner descriptive candidate; if rawName has obscure chip prefixes or is identical,
                // stringType suffix from vendor HAL (e.g. com.vendor.sensor.sar_detect) is often cleaner.
                if (rawCandidate.length <= 4 && stringTypeCandidate.length > rawCandidate.length) {
                    stringTypeCandidate
                } else {
                    rawCandidate
                }
            }
            rawCandidate != null -> rawCandidate
            stringTypeCandidate != null -> stringTypeCandidate
            type >= Sensor.TYPE_DEVICE_PRIVATE_BASE -> "Vendor Sensor (Type $type)"
            else -> "Unknown Sensor (Type $type)"
        }
    }

    private fun formatStringTypeSuffix(stringType: String?): String? {
        val cleaned = stringType?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val suffix = cleaned.substringAfterLast('.')
            .takeIf { it.isNotBlank() } ?: return null
        return formatIdentifierTokens(suffix)
    }

    internal fun formatIdentifierTokens(identifier: String?): String? {
        val trimmed = identifier?.trim()?.takeIf { it.isNotEmpty() } ?: return null

        // Split snake_case, kebab-case, dots, spaces, and camelCase boundaries.
        val separated = trimmed
            .replace(Regex("([a-z0-9])([A-Z])"), "$1 $2")
            .replace(Regex("[_\\-./]+"), " ")
            .trim()

        if (separated.isEmpty()) return null

        val rawTokens = separated.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val filteredTokens = rawTokens.filterNot { token ->
            val lower = token.lowercase(Locale.US)
            lower == "wakeup" || lower == "nonwakeup"
        }

        val activeTokens = if (filteredTokens.isNotEmpty()) filteredTokens else rawTokens
        val formattedTokens = activeTokens.mapNotNull { token ->
            val lower = token.lowercase(Locale.US)
            when {
                tokenReplacements.containsKey(lower) -> tokenReplacements.getValue(lower)
                token.any { it.isDigit() } && token.any { it.isLetter() } ->
                    token.uppercase(Locale.US)
                else -> lower.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
                }
            }
        }

        return formattedTokens.joinToString(" ").takeIf { it.isNotBlank() }
    }
}
