package com.example

import android.hardware.Sensor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.model.SensorDetail
import com.example.ui.screens.SensorEntryCard
import com.example.ui.theme.DeviceInfoTheme
import com.example.util.SensorNameFormatter
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SensorNameFormatterTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `standard sensor types map to clean human-readable names`() {
        assertEquals(
            "Step Detector",
            SensorNameFormatter.format(
                type = Sensor.TYPE_STEP_DETECTOR,
                stringType = "android.sensor.step_detector",
                rawName = "STEP_DETECTOR",
                rawVendor = "Qualcomm",
                isWakeUp = false
            ).displayName
        )

        assertEquals(
            "Uncalibrated Accelerometer",
            SensorNameFormatter.format(
                type = Sensor.TYPE_ACCELEROMETER_UNCALIBRATED,
                stringType = "android.sensor.accelerometer_uncalibrated",
                rawName = "UNCALI_ACC",
                rawVendor = "Bosch",
                isWakeUp = false
            ).displayName
        )

        assertEquals(
            "Uncalibrated Gyroscope",
            SensorNameFormatter.format(
                type = Sensor.TYPE_GYROSCOPE_UNCALIBRATED,
                stringType = "android.sensor.gyroscope_uncalibrated",
                rawName = "UNCALI_GYRO",
                rawVendor = "TDK-Invensense",
                isWakeUp = false
            ).displayName
        )

        assertEquals(
            "Uncalibrated Magnetometer",
            SensorNameFormatter.format(
                type = Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED,
                stringType = "android.sensor.magnetic_field_uncalibrated",
                rawName = "UNCALI_MAG",
                rawVendor = "AKM",
                isWakeUp = false
            ).displayName
        )

        val light = SensorNameFormatter.format(
            type = Sensor.TYPE_LIGHT,
            stringType = "android.sensor.light",
            rawName = "stk33c0 LIGHT",
            rawVendor = "Sensortek",
            isWakeUp = false
        )
        assertEquals("Ambient Light Sensor", light.displayName)
        assertEquals("Sensortek", light.vendor)
    }

    @Test
    fun `wake-up variants and stringType system gestures format cleanly`() {
        assertEquals(
            "Step Detector (Wake-up)",
            SensorNameFormatter.format(
                type = Sensor.TYPE_STEP_DETECTOR,
                stringType = "android.sensor.step_detector",
                rawName = "STEP_DETECTOR_WAKEUP",
                rawVendor = "Qualcomm",
                isWakeUp = true
            ).displayName
        )

        assertEquals(
            "Wake Gesture",
            SensorNameFormatter.format(
                type = 23,
                stringType = "android.sensor.wake_gesture",
                rawName = "WAKE_GESTURE",
                rawVendor = "AOSP",
                isWakeUp = true
            ).displayName
        )
    }

    @Test
    fun `vendor-specific and unknown sensors format gracefully without inventing types or vendors`() {
        val vendorSensor = SensorNameFormatter.format(
            type = Sensor.TYPE_DEVICE_PRIVATE_BASE + 7,
            stringType = "com.vendor.sensor.sar_proximity",
            rawName = "SAR_PROXIMITY_WAKEUP",
            rawVendor = "  Goodix  ",
            isWakeUp = true
        )
        assertEquals("SAR Proximity (Wake-up)", vendorSensor.displayName)
        assertEquals("Goodix", vendorSensor.vendor)

        val tokenExpanded = SensorNameFormatter.format(
            type = Sensor.TYPE_DEVICE_PRIVATE_BASE + 9,
            stringType = null,
            rawName = "UNCALI_ACC",
            rawVendor = "",
            isWakeUp = false
        )
        assertEquals("Uncalibrated Accelerometer", tokenExpanded.displayName)
        assertEquals("Unknown Vendor", tokenExpanded.vendor)

        val completelyUnknown = SensorNameFormatter.format(
            type = 999,
            stringType = null,
            rawName = null,
            rawVendor = null,
            isWakeUp = false
        )
        assertEquals("Unknown Sensor (Type 999)", completelyUnknown.displayName)
        assertEquals("Unknown Vendor", completelyUnknown.vendor)
    }

    @Test
    fun `sensor card shows readable name vendor chips and expandable technical details`() {
        val sensor = SensorDetail(
            displayName = "Ambient Light Sensor",
            rawName = "stk33c0 LIGHT",
            typeName = "Ambient Light Sensor",
            stringType = "android.sensor.light",
            rawType = Sensor.TYPE_LIGHT,
            vendor = "Sensortek",
            version = 1,
            powerMa = 0.15f,
            resolution = 1.0f,
            maxRange = 65535f,
            isWakeUp = false
        )

        composeTestRule.setContent {
            DeviceInfoTheme {
                SensorEntryCard(sensor = sensor, onCopy = { _, _ -> })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Ambient Light Sensor").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sensortek").assertIsDisplayed()
        composeTestRule.onNodeWithText("v1").assertIsDisplayed()
        composeTestRule.onNodeWithText("0.15 mA").assertIsDisplayed()
        composeTestRule.onNodeWithText("Wake-up").assertDoesNotExist()
        composeTestRule.onNodeWithText("stk33c0 LIGHT").assertDoesNotExist()

        composeTestRule.onNodeWithTag("sensor_technical_details_toggle").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("stk33c0 LIGHT").assertIsDisplayed()
        composeTestRule.onNodeWithText("android.sensor.light").assertIsDisplayed()
    }

    @Test
    fun `deduplicate collapses feature AOD Linux wake-up and uncalibrated sensor variants`() {
        val rawSensors = listOf(
            SensorDetail(
                displayName = "Ambient Light Sensor Linux AOD",
                rawName = "als_linux_aod",
                typeName = "Ambient Light Sensor Linux AOD",
                stringType = "com.vendor.als_aod",
                rawType = Sensor.TYPE_DEVICE_PRIVATE_BASE + 1,
                vendor = "Sensortek",
                version = 1,
                powerMa = 0.05f,
                resolution = 1f,
                maxRange = 10000f,
                isWakeUp = true
            ),
            SensorDetail(
                displayName = "Ambient Light Sensor (Wake-up)",
                rawName = "stk33c0 LIGHT WAKEUP",
                typeName = "Ambient Light Sensor",
                stringType = "android.sensor.light",
                rawType = Sensor.TYPE_LIGHT,
                vendor = "Sensortek",
                version = 1,
                powerMa = 0.15f,
                resolution = 1f,
                maxRange = 65535f,
                isWakeUp = true
            ),
            SensorDetail(
                displayName = "Ambient Light Sensor",
                rawName = "stk33c0 LIGHT",
                typeName = "Ambient Light Sensor",
                stringType = "android.sensor.light",
                rawType = Sensor.TYPE_LIGHT,
                vendor = "Sensortek",
                version = 1,
                powerMa = 0.15f,
                resolution = 1f,
                maxRange = 65535f,
                isWakeUp = false
            ),
            SensorDetail(
                displayName = "Uncalibrated Gyroscope",
                rawName = "icm42607_gyro_uncal",
                typeName = "Uncalibrated Gyroscope",
                stringType = "android.sensor.gyroscope_uncalibrated",
                rawType = Sensor.TYPE_GYROSCOPE_UNCALIBRATED,
                vendor = "TDK-Invensense",
                version = 1,
                powerMa = 0.55f,
                resolution = 0.001f,
                maxRange = 34.9f,
                isWakeUp = false
            ),
            SensorDetail(
                displayName = "Gyroscope",
                rawName = "icm42607_gyro",
                typeName = "Gyroscope",
                stringType = "android.sensor.gyroscope",
                rawType = Sensor.TYPE_GYROSCOPE,
                vendor = "TDK-Invensense",
                version = 1,
                powerMa = 0.55f,
                resolution = 0.001f,
                maxRange = 34.9f,
                isWakeUp = false
            ),
            SensorDetail(
                displayName = "Proximity Sensor (Wake-up)",
                rawName = "prox_wakeup",
                typeName = "Proximity Sensor",
                stringType = "android.sensor.proximity",
                rawType = Sensor.TYPE_PROXIMITY,
                vendor = "Goodix",
                version = 1,
                powerMa = 0.2f,
                resolution = 5f,
                maxRange = 5f,
                isWakeUp = true
            )
        )

        val result = SensorNameFormatter.deduplicate(rawSensors)
        assertEquals(
            listOf("Ambient Light Sensor", "Gyroscope", "Proximity Sensor"),
            result.map { it.displayName }
        )
        assertEquals("stk33c0 LIGHT", result.first { it.displayName == "Ambient Light Sensor" }.rawName)
        assertEquals("icm42607_gyro", result.first { it.displayName == "Gyroscope" }.rawName)
    }
}
