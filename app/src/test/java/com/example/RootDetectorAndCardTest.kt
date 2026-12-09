package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.example.data.root.RootDetector
import com.example.model.AccessInfo
import com.example.model.AdbAuthorizationState
import com.example.model.AdbInfo
import com.example.model.RootDetectionState
import com.example.model.RootManagerMatch
import com.example.model.RootStatusInfo
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.StatusTone
import com.example.ui.screens.AccessScreen
import com.example.ui.theme.DeviceInfoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RootDetectorAndCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun magisk(pkg: String = "com.topjohnwu.magisk") =
        RootManagerMatch("Magisk", pkg, "27.0")

    private fun kernelSu(pkg: String = "me.weishu.kernelsu") =
        RootManagerMatch("KernelSU", pkg, "1.0.0")

    private fun aPatch() =
        RootManagerMatch("APatch", "me.bmax.apatch", "10940")

    @Test
    fun `resolveRootManager returns single canonical name or Not Detected`() {
        assertEquals(
            "Not Detected",
            RootDetector.resolveRootManager(emptyList(), RootDetector.ActiveRootEvidence())
        )
        assertEquals(
            "Not Detected",
            RootDetector.resolveRootManager(
                listOf(RootManagerMatch("SuperSU", "eu.chainfire.supersu", "2.82")),
                RootDetector.ActiveRootEvidence()
            )
        )
        assertEquals(
            "Magisk",
            RootDetector.resolveRootManager(
                listOf(magisk("io.github.vvb2060.magisk")),
                RootDetector.ActiveRootEvidence()
            )
        )
        assertEquals(
            "KernelSU",
            RootDetector.resolveRootManager(
                listOf(kernelSu("com.rifsxd.ksunext")),
                RootDetector.ActiveRootEvidence()
            )
        )
        assertEquals(
            "APatch",
            RootDetector.resolveRootManager(
                listOf(aPatch()),
                RootDetector.ActiveRootEvidence()
            )
        )
    }

    @Test
    fun `resolveRootManager disambiguates multiple managers only with reliable active evidence`() {
        val multiple = listOf(magisk(), kernelSu(), aPatch())

        // Without active evidence -> never arbitrarily selects one, returns Not Detected
        assertEquals(
            "Not Detected",
            RootDetector.resolveRootManager(multiple, RootDetector.ActiveRootEvidence())
        )

        // With conflicting passive markers -> never arbitrarily selects one
        assertEquals(
            "Not Detected",
            RootDetector.resolveRootManager(
                multiple,
                RootDetector.ActiveRootEvidence(
                    magiskMarkerPresent = true,
                    kernelSuMarkerPresent = true
                )
            )
        )

        // With single passive marker -> selects that reliably active manager
        assertEquals(
            "APatch",
            RootDetector.resolveRootManager(
                multiple,
                RootDetector.ActiveRootEvidence(aPatchMarkerPresent = true)
            )
        )

        // With verified `su -v` output -> authoritatively selects active implementation
        assertEquals(
            "KernelSU",
            RootDetector.resolveRootManager(
                multiple,
                RootDetector.ActiveRootEvidence(suVersionOutput = "11986:KernelSU")
            )
        )
        assertEquals(
            "Magisk",
            RootDetector.resolveRootManager(
                multiple,
                RootDetector.ActiveRootEvidence(suVersionOutput = "27000:MAGISKSU")
            )
        )
    }

    @Test
    fun `root card shows only Available or Not Available and never lists multiple managers`() {
        val detectedButNotRooted = RootStatusInfo(
            state = RootDetectionState.ROOT_MANAGER_ONLY,
            headline = "Root Manager Installed",
            explanation = "A root manager package is installed.",
            suBinaryFound = false,
            suBinaryPaths = emptyList(),
            magiskInstalled = false,
            kernelSuInstalled = true,
            aPatchInstalled = false,
            detectedRootManager = "KernelSU",
            installedManagers = listOf(kernelSu()),
            rootAccessVerified = null,
            testKeysDetected = false,
            busyBoxFound = false,
            checkNotes = emptyList()
        )

        composeTestRule.setContent {
            DeviceInfoTheme {
                AccessScreen(
                    access = AccessInfo(
                        root = detectedButNotRooted,
                        shizuku = ShizukuStatusInfo(
                            state = ShizukuConnectionState.NOT_INSTALLED,
                            headline = "Not Installed",
                            explanation = "",
                            isInstalled = false,
                            installedVersion = null,
                            implementationName = null,
                            managerPackageName = null,
                            isServiceRunning = false,
                            apiVersion = null,
                            serverUid = null,
                            permissionGranted = false,
                            binderAccessible = false,
                            isPreV11 = false,
                            shouldShowRationale = false,
                            lastPermissionDenied = false
                        ),
                        adb = AdbInfo(
                            usbDebuggingEnabled = false,
                            developerOptionsEnabled = false,
                            authorizationState = AdbAuthorizationState.DISABLED,
                            statusHeadline = "Disabled",
                            statusTone = StatusTone.CRITICAL,
                            statusExplanation = "",
                            usbConnectionSummary = "",
                            adbProperties = emptyList(),
                            restrictionNotes = emptyList()
                        )
                    ),
                    isVerifyingRoot = false,
                    onVerifyRootAccess = {},
                    onRequestShizukuPermission = {},
                    onReconnectShizuku = {},
                    onOpenShizukuApp = {},
                    onOpenUsbDebuggingSettings = {},
                    onCopy = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Root Access").assertIsDisplayed()
        // Both header pill and Root Access row show "Not Available"
        composeTestRule.onAllNodesWithText("Not Available").assertCountEquals(2)
        composeTestRule.onAllNodesWithText("Available").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Not Tested (Requires User Action)").assertCountEquals(0)

        composeTestRule.onNodeWithText("Root Manager").assertIsDisplayed()
        composeTestRule.onNodeWithText("KernelSU").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Magisk").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("APatch").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Detected Root Manager Packages").assertCountEquals(0)
    }

    @Test
    fun `root card shows Available when root access is explicitly verified`() {
        val rooted = RootStatusInfo(
            state = RootDetectionState.ROOT_ACCESS_AVAILABLE,
            headline = "Root Access Available",
            explanation = "Superuser (uid=0) access verified.",
            suBinaryFound = true,
            suBinaryPaths = listOf("/system/bin/su"),
            magiskInstalled = true,
            kernelSuInstalled = false,
            aPatchInstalled = false,
            detectedRootManager = "Magisk",
            installedManagers = listOf(magisk()),
            rootAccessVerified = true,
            testKeysDetected = false,
            busyBoxFound = false,
            checkNotes = emptyList()
        )

        composeTestRule.setContent {
            DeviceInfoTheme {
                AccessScreen(
                    access = AccessInfo(
                        root = rooted,
                        shizuku = ShizukuStatusInfo(
                            state = ShizukuConnectionState.NOT_INSTALLED,
                            headline = "Not Installed",
                            explanation = "",
                            isInstalled = false,
                            installedVersion = null,
                            implementationName = null,
                            managerPackageName = null,
                            isServiceRunning = false,
                            apiVersion = null,
                            serverUid = null,
                            permissionGranted = false,
                            binderAccessible = false,
                            isPreV11 = false,
                            shouldShowRationale = false,
                            lastPermissionDenied = false
                        ),
                        adb = AdbInfo(
                            usbDebuggingEnabled = false,
                            developerOptionsEnabled = false,
                            authorizationState = AdbAuthorizationState.DISABLED,
                            statusHeadline = "Disabled",
                            statusTone = StatusTone.CRITICAL,
                            statusExplanation = "",
                            usbConnectionSummary = "",
                            adbProperties = emptyList(),
                            restrictionNotes = emptyList()
                        )
                    ),
                    isVerifyingRoot = false,
                    onVerifyRootAccess = {},
                    onRequestShizukuPermission = {},
                    onReconnectShizuku = {},
                    onOpenShizukuApp = {},
                    onOpenUsbDebuggingSettings = {},
                    onCopy = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("Available").assertCountEquals(2)
        composeTestRule.onAllNodesWithText("Not Available").assertCountEquals(0)
        composeTestRule.onNodeWithText("Magisk").assertIsDisplayed()
    }
}
