package com.example.data.system

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Base64
import com.example.model.IntegrityCheckOutcome
import com.example.model.PlayIntegrityReport
import com.example.model.PlayIntegrityRequestStatus
import com.example.model.PlayIntegrityVerdict
import com.google.android.play.core.integrity.IntegrityManager
import com.google.android.play.core.integrity.IntegrityManagerFactory
import com.google.android.play.core.integrity.IntegrityServiceException
import com.google.android.play.core.integrity.IntegrityTokenRequest
import com.google.android.play.core.integrity.model.IntegrityErrorCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class PlayIntegrityConfig(
    val cloudProjectNumber: Long? = null,
    val verificationEndpointUrl: String? = null
)

data class PlayIntegrityBackendVerdicts(
    val meetsBasicIntegrity: Boolean?,
    val meetsDeviceIntegrity: Boolean?,
    val meetsStrongIntegrity: Boolean?,
    val explanation: String? = null
)

interface PlayIntegrityBackendVerifier {
    suspend fun verifyToken(
        token: String,
        nonce: String,
        packageName: String
    ): Result<PlayIntegrityBackendVerdicts>
}

class HttpPlayIntegrityBackendVerifier(
    private val endpointUrl: String,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build(),
    private val currentTimeMillisProvider: () -> Long = { System.currentTimeMillis() }
) : PlayIntegrityBackendVerifier {

    override suspend fun verifyToken(
        token: String,
        nonce: String,
        packageName: String
    ): Result<PlayIntegrityBackendVerdicts> = withContext(Dispatchers.IO) {
        runCatching {
            val parsedUrl = endpointUrl.trim().toHttpUrlOrNull()
                ?: throw IllegalArgumentException("Invalid verification endpoint URL.")
            if (!parsedUrl.isHttps) {
                throw SecurityException("Verification endpoint must use HTTPS.")
            }
            require(token.isNotBlank()) { "Play Integrity token must not be blank." }
            require(nonce.isNotBlank()) { "Play Integrity nonce must not be blank." }

            val payload = JSONObject()
                .put("token", token)
                .put("nonce", nonce)
                .put("packageName", packageName)
                .toString()

            val request = Request.Builder()
                .url(parsedUrl)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException("Verification server returned HTTP ${response.code}")
                }
                parseBackendResponse(
                    jsonBody = body,
                    expectedNonce = nonce,
                    expectedPackageName = packageName
                )
            }
        }
    }

    internal fun parseBackendResponse(
        jsonBody: String,
        expectedNonce: String? = null,
        expectedPackageName: String? = null
    ): PlayIntegrityBackendVerdicts {
        require(jsonBody.isNotBlank()) { "Empty backend verification response." }
        val root = JSONObject(jsonBody)

        // Fail closed on explicit backend error/invalid/expired indicators
        val errorText = root.optString("error").takeIf { it.isNotBlank() }
        if (errorText != null) {
            throw IllegalStateException("Backend verification rejected response: $errorText")
        }
        if (root.has("valid") && !root.optBoolean("valid", false)) {
            throw IllegalStateException("Play Integrity response marked invalid.")
        }
        if (root.has("verified") && !root.optBoolean("verified", false)) {
            throw IllegalStateException("Play Integrity response marked unverified.")
        }
        if (root.optBoolean("expired", false)) {
            throw IllegalStateException("Play Integrity token or verdict is expired.")
        }

        // Authenticate request binding via nonceMatched == true OR Google requestDetails.nonce match
        val requestDetails = root.optJSONObject("requestDetails")
        val responseNonce = requestDetails?.optString("nonce")?.takeIf { it.isNotBlank() }
            ?: root.optString("nonce").takeIf { it.isNotBlank() }
        val hasNonceMatchedFlag = root.has("nonceMatched")
        if (hasNonceMatchedFlag && !root.optBoolean("nonceMatched", false)) {
            throw IllegalStateException("Play Integrity nonce verification failed.")
        }
        if (expectedNonce != null) {
            if (responseNonce != null && responseNonce != expectedNonce) {
                throw IllegalStateException("Play Integrity nonce mismatch.")
            }
            if (!hasNonceMatchedFlag && responseNonce == null) {
                throw IllegalStateException("Backend response missing nonce verification proof.")
            }
        } else if (!hasNonceMatchedFlag) {
            throw IllegalStateException("Backend response missing nonce verification proof.")
        }

        // Verify package binding if reported by backend / Google payload
        val appIntegrity = root.optJSONObject("appIntegrity")
        val reportedPackage = requestDetails?.optString("requestPackageName")?.takeIf { it.isNotBlank() }
            ?: appIntegrity?.optString("packageName")?.takeIf { it.isNotBlank() }
            ?: root.optString("packageName").takeIf { it.isNotBlank() }
        if (expectedPackageName != null && reportedPackage != null && reportedPackage != expectedPackageName) {
            throw IllegalStateException("Play Integrity package name mismatch.")
        }

        // Reject expired or excessively skewed timestamps when timestampMillis is present
        val timestampMillis = when {
            requestDetails?.has("timestampMillis") == true -> requestDetails.optLong("timestampMillis", -1L)
            root.has("timestampMillis") -> root.optLong("timestampMillis", -1L)
            else -> null
        }
        if (timestampMillis != null) {
            if (timestampMillis <= 0L) {
                throw IllegalStateException("Invalid Play Integrity timestamp.")
            }
            val now = currentTimeMillisProvider()
            val ageMillis = now - timestampMillis
            if (ageMillis > MAX_TOKEN_AGE_MILLIS || ageMillis < -MAX_CLOCK_SKEW_MILLIS) {
                throw IllegalStateException("Play Integrity verdict timestamp is expired or invalid.")
            }
        }

        val deviceIntegrity = root.optJSONObject("deviceIntegrity") ?: root
        val verdictArray = deviceIntegrity.optJSONArray("deviceRecognitionVerdict")
            ?: throw IllegalStateException("Missing deviceRecognitionVerdict in backend response.")
        val verdicts = buildSet {
            for (i in 0 until verdictArray.length()) {
                val entry = verdictArray.optString(i)
                if (entry.isNotBlank()) add(entry)
            }
        }
        val unavailableArray = deviceIntegrity.optJSONArray("unavailableVerdicts")
        val unavailable = buildSet {
            if (unavailableArray != null) {
                for (i in 0 until unavailableArray.length()) {
                    val entry = unavailableArray.optString(i)
                    if (entry.isNotBlank()) add(entry)
                }
            }
        }
        val strongAvailable = if (deviceIntegrity.has("strongIntegrityAvailable")) {
            deviceIntegrity.optBoolean("strongIntegrityAvailable", true)
        } else {
            PlayIntegrityDataSource.VERDICT_STRONG !in unavailable
        }

        return PlayIntegrityBackendVerdicts(
            meetsBasicIntegrity = if (PlayIntegrityDataSource.VERDICT_BASIC in unavailable) {
                null
            } else {
                PlayIntegrityDataSource.VERDICT_BASIC in verdicts
            },
            meetsDeviceIntegrity = if (PlayIntegrityDataSource.VERDICT_DEVICE in unavailable) {
                null
            } else {
                PlayIntegrityDataSource.VERDICT_DEVICE in verdicts
            },
            meetsStrongIntegrity = when {
                !strongAvailable || PlayIntegrityDataSource.VERDICT_STRONG in unavailable -> null
                else -> PlayIntegrityDataSource.VERDICT_STRONG in verdicts
            },
            explanation = root.optString("explanation").takeIf { it.isNotBlank() }
        )
    }

    companion object {
        private const val MAX_TOKEN_AGE_MILLIS = 5 * 60 * 1000L
        private const val MAX_CLOCK_SKEW_MILLIS = 60 * 1000L
    }
}

/**
 * Interfaces with the official Google Play Integrity API (com.google.android.play:integrity).
 *
 * Security & Accuracy Rules:
 * - Never decodes Play Integrity tokens locally or infers verdicts from local system properties.
 * - Verdicts (MEETS_BASIC_INTEGRITY, MEETS_DEVICE_INTEGRITY, MEETS_STRONG_INTEGRITY) are only
 *   marked PASSED or FAILED when decrypted and verified by a trusted backend verification server.
 * - Clearly distinguishes NOT_CONFIGURED, UNAVAILABLE, NETWORK_UNAVAILABLE, API_ERROR, and VERIFIED.
 * - API or network failures never produce a PASSED verdict and never falsely mark device verdicts FAILED.
 */
class PlayIntegrityDataSource(
    private val context: Context,
    private val config: PlayIntegrityConfig = PlayIntegrityConfig(),
    private val packageChecker: (String) -> Boolean = { pkg -> isPackageInstalled(context, pkg) },
    private val networkChecker: () -> Boolean = { isNetworkConnected(context) },
    private val managerFactory: () -> IntegrityManager = { IntegrityManagerFactory.create(context) },
    private val tokenRequester: (suspend (IntegrityManager, Long, String) -> Result<String>)? = null,
    private val backendVerifier: PlayIntegrityBackendVerifier? = config.verificationEndpointUrl
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let { HttpPlayIntegrityBackendVerifier(it) }
) {

    suspend fun evaluate(): PlayIntegrityReport {
        val playServicesInstalled = packageChecker(PKG_GMS)
        val playStoreInstalled = packageChecker(PKG_PLAY_STORE)
        val gmsReady = playServicesInstalled && playStoreInstalled

        if (!gmsReady) {
            val detail = "Requires Google Play Services and Google Play Store."
            return PlayIntegrityReport(
                apiAvailable = false,
                cloudProjectConfigured = isCloudProjectConfigured(),
                serverVerificationConfigured = backendVerifier != null,
                tokenAcquired = false,
                statusHeadline = "Play Integrity API Unavailable",
                statusExplanation = "Google Play Services or Google Play Store is not present on this device, so Play Integrity checks cannot run.",
                verdicts = uniformVerdicts(IntegrityCheckOutcome.UNAVAILABLE, detail),
                requestStatus = PlayIntegrityRequestStatus.UNAVAILABLE
            )
        }

        val manager = runCatching { managerFactory() }.getOrNull()
        if (manager == null) {
            val detail = "Google Play Integrity manager could not be initialized on this device."
            return PlayIntegrityReport(
                apiAvailable = false,
                cloudProjectConfigured = isCloudProjectConfigured(),
                serverVerificationConfigured = backendVerifier != null,
                tokenAcquired = false,
                statusHeadline = "Play Integrity API Unavailable",
                statusExplanation = detail,
                verdicts = uniformVerdicts(IntegrityCheckOutcome.UNAVAILABLE, detail),
                requestStatus = PlayIntegrityRequestStatus.UNAVAILABLE
            )
        }

        val projectNumber = config.cloudProjectNumber?.takeIf { it > 0L }
        val verifier = backendVerifier
        if (projectNumber == null || verifier == null) {
            val detail = "Requires Play Console Cloud Project & backend token verification server"
            return PlayIntegrityReport(
                apiAvailable = true,
                cloudProjectConfigured = projectNumber != null,
                serverVerificationConfigured = verifier != null,
                tokenAcquired = false,
                statusHeadline = "Server Verification Not Configured",
                statusExplanation = "Official Google Play Integrity SDK is integrated and Play Services is available on this device. However, no Google Cloud Project number or backend verdict-decryption endpoint is configured in this build, so Play Integrity verdicts remain unconfigured.",
                verdicts = uniformVerdicts(IntegrityCheckOutcome.NOT_CONFIGURED, detail),
                requestStatus = PlayIntegrityRequestStatus.NOT_CONFIGURED
            )
        }

        if (!networkChecker()) {
            val detail = "Active internet connection required to query Google Play Integrity."
            return PlayIntegrityReport(
                apiAvailable = true,
                cloudProjectConfigured = true,
                serverVerificationConfigured = true,
                tokenAcquired = false,
                statusHeadline = "Network Connection Unavailable",
                statusExplanation = "Play Integrity could not contact Google servers because no active internet connection was detected. Verdicts were not evaluated.",
                verdicts = uniformVerdicts(IntegrityCheckOutcome.UNAVAILABLE, detail),
                requestStatus = PlayIntegrityRequestStatus.NETWORK_UNAVAILABLE,
                errorDetail = "No active internet connection"
            )
        }

        val nonce = generateNonce()
        val tokenResult = if (tokenRequester != null) {
            tokenRequester.invoke(manager, projectNumber, nonce)
        } else {
            requestIntegrityToken(manager, projectNumber, nonce)
        }

        if (tokenResult.isFailure) {
            val error = tokenResult.exceptionOrNull()
            return mapTokenFailure(error)
        }

        val token = tokenResult.getOrNull().orEmpty()
        if (token.isBlank()) {
            return PlayIntegrityReport(
                apiAvailable = true,
                cloudProjectConfigured = true,
                serverVerificationConfigured = true,
                tokenAcquired = false,
                statusHeadline = "Play Integrity API Request Failed",
                statusExplanation = "Google Play Integrity returned an empty token response. Verdicts could not be evaluated.",
                verdicts = uniformVerdicts(
                    IntegrityCheckOutcome.UNAVAILABLE,
                    "Not evaluated due to empty token response"
                ),
                requestStatus = PlayIntegrityRequestStatus.API_ERROR,
                errorDetail = "Empty Play Integrity token"
            )
        }

        val verificationResult = verifier.verifyToken(
            token = token,
            nonce = nonce,
            packageName = context.packageName
        )

        if (verificationResult.isFailure) {
            val error = verificationResult.exceptionOrNull()
            val errorMsg = error?.message ?: "Backend verification failed"
            val isNetworkError = error is IOException && !networkChecker()
            return PlayIntegrityReport(
                apiAvailable = true,
                cloudProjectConfigured = true,
                serverVerificationConfigured = true,
                tokenAcquired = true,
                statusHeadline = if (isNetworkError) {
                    "Network Connection Unavailable"
                } else {
                    "Play Integrity Verification Error"
                },
                statusExplanation = "An encrypted integrity token was issued by Google Play, but server-side verdict decryption did not complete ($errorMsg). Verdicts could not be evaluated.",
                verdicts = uniformVerdicts(
                    IntegrityCheckOutcome.UNAVAILABLE,
                    "Not evaluated because backend verification did not complete"
                ),
                requestStatus = if (isNetworkError) {
                    PlayIntegrityRequestStatus.NETWORK_UNAVAILABLE
                } else {
                    PlayIntegrityRequestStatus.API_ERROR
                },
                errorDetail = errorMsg
            )
        }

        val backendVerdicts = verificationResult.getOrThrow()
        val verdicts = listOf(
            mapVerdict(
                name = VERDICT_BASIC,
                met = backendVerdicts.meetsBasicIntegrity,
                passedDetail = "Device meets Google Play basic integrity requirements.",
                failedDetail = "Google Play Integrity reported that the device did not meet basic integrity.",
                unavailableDetail = "Basic integrity verdict was not returned by Google Play Integrity."
            ),
            mapVerdict(
                name = VERDICT_DEVICE,
                met = backendVerdicts.meetsDeviceIntegrity,
                passedDetail = "Device meets Google Play certified device integrity requirements.",
                failedDetail = "Google Play Integrity reported that the device did not meet device integrity.",
                unavailableDetail = "Device integrity verdict was not returned by Google Play Integrity."
            ),
            mapVerdict(
                name = VERDICT_STRONG,
                met = backendVerdicts.meetsStrongIntegrity,
                passedDetail = "Device meets hardware-backed strong integrity requirements.",
                failedDetail = "Google Play Integrity reported that the device did not meet strong integrity.",
                unavailableDetail = "Strong integrity is unavailable or unsupported on this device configuration."
            )
        )

        val failedCount = verdicts.count { it.outcome == IntegrityCheckOutcome.FAILED }
        val passedCount = verdicts.count { it.outcome == IntegrityCheckOutcome.PASSED }
        val unavailableCount = verdicts.count { it.outcome == IntegrityCheckOutcome.UNAVAILABLE }

        val headline = when {
            failedCount > 0 && passedCount > 0 -> "Play Integrity Partial Failure"
            failedCount > 0 -> "Play Integrity Failed"
            passedCount > 0 && unavailableCount > 0 -> "Play Integrity Passed (Partial)"
            passedCount > 0 -> "Play Integrity Passed"
            else -> "Play Integrity Unavailable"
        }

        val explanation = backendVerdicts.explanation ?: when {
            failedCount > 0 -> "Verified by Google Play Integrity backend: $failedCount verdict${if (failedCount == 1) "" else "s"} failed, $passedCount passed${if (unavailableCount > 0) ", $unavailableCount unavailable" else ""}."
            passedCount > 0 && unavailableCount > 0 -> "Verified by Google Play Integrity backend: $passedCount verdict${if (passedCount == 1) "" else "s"} passed and $unavailableCount unavailable."
            passedCount > 0 -> "All evaluated Google Play Integrity verdicts passed server-side verification."
            else -> "Google Play Integrity could not confirm any device verdicts."
        }

        return PlayIntegrityReport(
            apiAvailable = true,
            cloudProjectConfigured = true,
            serverVerificationConfigured = true,
            tokenAcquired = true,
            statusHeadline = headline,
            statusExplanation = explanation,
            verdicts = verdicts,
            requestStatus = PlayIntegrityRequestStatus.VERIFIED
        )
    }

    private fun isCloudProjectConfigured(): Boolean =
        (config.cloudProjectNumber ?: 0L) > 0L

    private fun mapTokenFailure(error: Throwable?): PlayIntegrityReport {
        val serviceException = error as? IntegrityServiceException
        val errorCode = serviceException?.errorCode
        val errorLabel = errorCode?.let { describeErrorCode(it) }
        val rawMessage = error?.message ?: "Integrity token request failed"

        return when (errorCode) {
            IntegrityErrorCode.NETWORK_ERROR -> PlayIntegrityReport(
                apiAvailable = true,
                cloudProjectConfigured = true,
                serverVerificationConfigured = true,
                tokenAcquired = false,
                statusHeadline = "Network Connection Unavailable",
                statusExplanation = "Google Play Integrity reported a network error while contacting Google servers ($rawMessage). Verdicts were not evaluated.",
                verdicts = uniformVerdicts(
                    IntegrityCheckOutcome.UNAVAILABLE,
                    "Not evaluated due to network unavailability"
                ),
                requestStatus = PlayIntegrityRequestStatus.NETWORK_UNAVAILABLE,
                errorDetail = errorLabel ?: rawMessage
            )

            IntegrityErrorCode.PLAY_SERVICES_NOT_FOUND,
            IntegrityErrorCode.PLAY_STORE_NOT_FOUND,
            IntegrityErrorCode.API_NOT_AVAILABLE,
            IntegrityErrorCode.PLAY_SERVICES_VERSION_OUTDATED,
            IntegrityErrorCode.PLAY_STORE_VERSION_OUTDATED,
            IntegrityErrorCode.APP_NOT_INSTALLED -> PlayIntegrityReport(
                apiAvailable = false,
                cloudProjectConfigured = true,
                serverVerificationConfigured = true,
                tokenAcquired = false,
                statusHeadline = "Play Integrity API Unavailable",
                statusExplanation = "Google Play Integrity is unavailable on this device configuration (${errorLabel ?: rawMessage}).",
                verdicts = uniformVerdicts(
                    IntegrityCheckOutcome.UNAVAILABLE,
                    "Unavailable: ${errorLabel ?: rawMessage}"
                ),
                requestStatus = PlayIntegrityRequestStatus.UNAVAILABLE,
                errorDetail = errorLabel ?: rawMessage
            )

            else -> PlayIntegrityReport(
                apiAvailable = true,
                cloudProjectConfigured = true,
                serverVerificationConfigured = true,
                tokenAcquired = false,
                statusHeadline = "Play Integrity API Request Failed",
                statusExplanation = "Google Play Integrity API request failed (${errorLabel ?: rawMessage}). This is an API execution error, not a confirmed device integrity failure.",
                verdicts = uniformVerdicts(
                    IntegrityCheckOutcome.UNAVAILABLE,
                    "Not evaluated because the Google Play Integrity API request failed"
                ),
                requestStatus = PlayIntegrityRequestStatus.API_ERROR,
                errorDetail = errorLabel ?: rawMessage
            )
        }
    }

    private fun describeErrorCode(code: Int): String = when (code) {
        IntegrityErrorCode.API_NOT_AVAILABLE -> "API_NOT_AVAILABLE ($code)"
        IntegrityErrorCode.PLAY_STORE_NOT_FOUND -> "PLAY_STORE_NOT_FOUND ($code)"
        IntegrityErrorCode.NETWORK_ERROR -> "NETWORK_ERROR ($code)"
        IntegrityErrorCode.PLAY_STORE_ACCOUNT_NOT_FOUND -> "PLAY_STORE_ACCOUNT_NOT_FOUND ($code)"
        IntegrityErrorCode.APP_NOT_INSTALLED -> "APP_NOT_INSTALLED ($code)"
        IntegrityErrorCode.PLAY_SERVICES_NOT_FOUND -> "PLAY_SERVICES_NOT_FOUND ($code)"
        IntegrityErrorCode.APP_UID_MISMATCH -> "APP_UID_MISMATCH ($code)"
        IntegrityErrorCode.TOO_MANY_REQUESTS -> "TOO_MANY_REQUESTS ($code)"
        IntegrityErrorCode.CANNOT_BIND_TO_SERVICE -> "CANNOT_BIND_TO_SERVICE ($code)"
        IntegrityErrorCode.NONCE_TOO_SHORT -> "NONCE_TOO_SHORT ($code)"
        IntegrityErrorCode.NONCE_TOO_LONG -> "NONCE_TOO_LONG ($code)"
        IntegrityErrorCode.GOOGLE_SERVER_UNAVAILABLE -> "GOOGLE_SERVER_UNAVAILABLE ($code)"
        IntegrityErrorCode.NONCE_IS_NOT_BASE64 -> "NONCE_IS_NOT_BASE64 ($code)"
        IntegrityErrorCode.PLAY_STORE_VERSION_OUTDATED -> "PLAY_STORE_VERSION_OUTDATED ($code)"
        IntegrityErrorCode.PLAY_SERVICES_VERSION_OUTDATED -> "PLAY_SERVICES_VERSION_OUTDATED ($code)"
        IntegrityErrorCode.CLOUD_PROJECT_NUMBER_IS_INVALID -> "CLOUD_PROJECT_NUMBER_IS_INVALID ($code)"
        IntegrityErrorCode.CLIENT_TRANSIENT_ERROR -> "CLIENT_TRANSIENT_ERROR ($code)"
        IntegrityErrorCode.INTERNAL_ERROR -> "INTERNAL_ERROR ($code)"
        else -> "ERROR_CODE_$code"
    }

    private fun mapVerdict(
        name: String,
        met: Boolean?,
        passedDetail: String,
        failedDetail: String,
        unavailableDetail: String
    ): PlayIntegrityVerdict = when (met) {
        true -> PlayIntegrityVerdict(name, IntegrityCheckOutcome.PASSED, passedDetail)
        false -> PlayIntegrityVerdict(name, IntegrityCheckOutcome.FAILED, failedDetail)
        null -> PlayIntegrityVerdict(name, IntegrityCheckOutcome.UNAVAILABLE, unavailableDetail)
    }

    private suspend fun requestIntegrityToken(
        manager: IntegrityManager,
        projectNumber: Long,
        nonce: String
    ): Result<String> = suspendCancellableCoroutine { continuation ->
        try {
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

    private fun generateNonce(): String {
        val nonceBytes = ByteArray(32)
        SecureRandom().nextBytes(nonceBytes)
        return Base64.encodeToString(
            nonceBytes,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
    }

    private fun uniformVerdicts(
        outcome: IntegrityCheckOutcome,
        detail: String
    ): List<PlayIntegrityVerdict> = listOf(
        PlayIntegrityVerdict(VERDICT_BASIC, outcome, detail),
        PlayIntegrityVerdict(VERDICT_DEVICE, outcome, detail),
        PlayIntegrityVerdict(VERDICT_STRONG, outcome, detail)
    )

    companion object {
        const val VERDICT_BASIC = "MEETS_BASIC_INTEGRITY"
        const val VERDICT_DEVICE = "MEETS_DEVICE_INTEGRITY"
        const val VERDICT_STRONG = "MEETS_STRONG_INTEGRITY"
        private const val PKG_GMS = "com.google.android.gms"
        private const val PKG_PLAY_STORE = "com.android.vending"

        @Suppress("DEPRECATION")
        private fun isPackageInstalled(context: Context, pkg: String): Boolean {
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

        private fun isNetworkConnected(context: Context): Boolean {
            return try {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                    ?: return false
                val network = cm.activeNetwork ?: return false
                val capabilities = cm.getNetworkCapabilities(network) ?: return false
                val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                val notSuspended = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_SUSPENDED)
                } else {
                    true
                }
                hasInternet && notSuspended
            } catch (_: Throwable) {
                false
            }
        }
    }
}
