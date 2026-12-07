package com.example.data.system

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Base64
import com.example.model.IntegrityCheckOutcome
import com.example.model.PlayIntegrityReport
import com.example.model.PlayIntegrityVerdict
import com.google.android.play.core.integrity.IntegrityManagerFactory
import com.google.android.play.core.integrity.IntegrityTokenRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import java.security.SecureRandom
import kotlin.coroutines.resume

/**
 * Interfaces with the official Google Play Integrity API (com.google.android.play:integrity).
 *
 * Security & Honesty Rules:
 * - Never decodes Play Integrity tokens locally or treats them as verified verdicts.
 * - Verdicts (MEETS_BASIC_INTEGRITY, MEETS_DEVICE_INTEGRITY, MEETS_STRONG_INTEGRITY) can ONLY
 *   be decrypted and verified by a trusted backend server holding the app's Play Console credentials.
 * - Clearly distinguishes between NOT_CONFIGURED, UNAVAILABLE, FAILED, and PASSED.
 */
class PlayIntegrityDataSource(private val context: Context) {

    /**
     * Optional Cloud Project Number and backend verification endpoint.
     * For open-source self-hosted/GitHub builds, no private developer server is bundled.
     * A distributor publishing on Google Play can configure these values for their backend.
     */
    private val cloudProjectNumber: Long? = null
    private val verificationEndpointConfigured: Boolean = false

    suspend fun evaluate(): PlayIntegrityReport {
        val playServicesInstalled = isPackageInstalled("com.google.android.gms")
        val playStoreInstalled = isPackageInstalled("com.android.vending")
        val apiAvailable = playServicesInstalled && playStoreInstalled

        if (!apiAvailable) {
            val detail = "Requires Google Play Services and Google Play Store."
            return PlayIntegrityReport(
                apiAvailable = false,
                cloudProjectConfigured = cloudProjectNumber != null,
                serverVerificationConfigured = verificationEndpointConfigured,
                tokenAcquired = false,
                statusHeadline = "Play Integrity API Unavailable",
                statusExplanation = "Google Play Services or Google Play Store is not present on this device, so Play Integrity checks cannot run.",
                verdicts = buildVerdicts(IntegrityCheckOutcome.UNAVAILABLE, detail)
            )
        }

        val projectNumber = cloudProjectNumber
        if (projectNumber == null || !verificationEndpointConfigured) {
            // Confirm official IntegrityManager initializes cleanly on this device without faking verdicts
            val managerReady = runCatching {
                IntegrityManagerFactory.create(context)
                true
            }.getOrDefault(false)

            val headline = if (managerReady) {
                "Server Verification Not Configured"
            } else {
                "Play Integrity Unavailable"
            }
            val explanation = buildString {
                append("Official Google Play Integrity SDK is integrated and Play Services is available on this device. ")
                append("However, open-source builds of DeviceInfo do not ship with a private Google Cloud Project number or remote verdict-decryption server. ")
                append("Because DeviceInfo never transmits device telemetry to third-party servers and never treats locally decoded tokens as verified verdicts, Play Integrity verdicts remain unconfigured.")
            }
            val detail = "Requires Play Console Cloud Project & backend token verification server"
            return PlayIntegrityReport(
                apiAvailable = managerReady,
                cloudProjectConfigured = projectNumber != null,
                serverVerificationConfigured = false,
                tokenAcquired = false,
                statusHeadline = headline,
                statusExplanation = explanation,
                verdicts = buildVerdicts(IntegrityCheckOutcome.NOT_CONFIGURED, detail)
            )
        }

        // If configured by a distributor with a real Cloud Project Number and verification server,
        // request an encrypted integrity token using the official Play Integrity API.
        val tokenResult = requestIntegrityToken(projectNumber)
        return if (tokenResult.isSuccess) {
            // Even when a token is obtained, never locally decode or fabricate verdicts.
            PlayIntegrityReport(
                apiAvailable = true,
                cloudProjectConfigured = true,
                serverVerificationConfigured = true,
                tokenAcquired = true,
                statusHeadline = "Token Acquired — Pending Server Verification",
                statusExplanation = "An encrypted integrity token was issued by Google Play. Connect your backend verification endpoint to decrypt and validate verdicts.",
                verdicts = buildVerdicts(
                    IntegrityCheckOutcome.NOT_CONFIGURED,
                    "Awaiting server-side Play Integrity decryption"
                )
            )
        } else {
            val errorMsg = tokenResult.exceptionOrNull()?.message ?: "Integrity token request failed"
            PlayIntegrityReport(
                apiAvailable = true,
                cloudProjectConfigured = true,
                serverVerificationConfigured = true,
                tokenAcquired = false,
                statusHeadline = "Play Integrity Request Failed",
                statusExplanation = errorMsg,
                verdicts = buildVerdicts(IntegrityCheckOutcome.FAILED, errorMsg)
            )
        }
    }

    private suspend fun requestIntegrityToken(projectNumber: Long): Result<String> =
        suspendCancellableCoroutine { continuation ->
            try {
                val manager = IntegrityManagerFactory.create(context)
                val nonceBytes = ByteArray(32)
                SecureRandom().nextBytes(nonceBytes)
                val nonce = Base64.encodeToString(
                    nonceBytes,
                    Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
                )
                val request = IntegrityTokenRequest.builder()
                    .setCloudProjectNumber(projectNumber)
                    .setNonce(nonce)
                    .build()

                manager.requestIntegrityToken(request)
                    .addOnSuccessListener { response ->
                        if (continuation.isActive) {
                            continuation.resume(Result.success(response.token()))
                        }
                    }
                    .addOnFailureListener { exception ->
                        if (continuation.isActive) {
                            continuation.resume(Result.failure(exception))
                        }
                    }
            } catch (t: Throwable) {
                if (continuation.isActive) {
                    continuation.resume(Result.failure(t))
                }
            }
        }

    private fun buildVerdicts(
        outcome: IntegrityCheckOutcome,
        detail: String
    ): List<PlayIntegrityVerdict> = listOf(
        PlayIntegrityVerdict("MEETS_BASIC_INTEGRITY", outcome, detail),
        PlayIntegrityVerdict("MEETS_DEVICE_INTEGRITY", outcome, detail),
        PlayIntegrityVerdict("MEETS_STRONG_INTEGRITY", outcome, detail)
    )

    @Suppress("DEPRECATION")
    private fun isPackageInstalled(pkg: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                context.packageManager.getPackageInfo(pkg, 0)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }
}
