package com.example.data.atlas

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * Hardened HTTPS client for Google's Gemini REST API using the user's own API key.
 *
 * Security safeguards:
 * - Strict HTTPS host (`generativelanguage.googleapis.com`) and allowlisted model IDs.
 * - API key passed strictly via `x-goog-api-key` HTTP header (never in URL query string).
 * - Error responses are sanitized so the user's API key is never echoed in UI or logs.
 */
class GeminiApiClient(
    private val httpClient: OkHttpClient = defaultHttpClient()
) {

    suspend fun validateApiKey(
        apiKey: String,
        model: AtlasModelOption = AtlasModelOption.DEFAULT
    ): AtlasKeyValidationResult = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        if (!AtlasKeyStore.isValidKeyFormat(cleanedKey)) {
            return@withContext AtlasKeyValidationResult.Invalid(
                "Please enter a valid Gemini API key (no spaces or line breaks)."
            )
        }
        if (!AtlasModelOption.isAllowedApiId(model.apiId)) {
            return@withContext AtlasKeyValidationResult.Invalid("Selected model is not supported.")
        }

        // 1. First attempt to validate with the selected model
        val directUrl = "$BASE_URL/models/${model.apiId}"
        val directRequest = Request.Builder()
            .url(directUrl)
            .get()
            .header(API_KEY_HEADER, cleanedKey)
            .header("Accept", "application/json")
            .build()

        runCatching {
            val responseData = executeSuspend(directRequest)
            if (responseData.code in 200..299) {
                return@withContext AtlasKeyValidationResult.Valid(model.displayName)
            }
            // 2. If the specific model ID returned 404, verify the key itself against the models catalog
            if (responseData.code == 404) {
                val listUrl = "$BASE_URL/models"
                val listRequest = Request.Builder()
                    .url(listUrl)
                    .get()
                    .header(API_KEY_HEADER, cleanedKey)
                    .header("Accept", "application/json")
                    .build()
                val listResponse = executeSuspend(listRequest)
                if (listResponse.code in 200..299) {
                    return@withContext AtlasKeyValidationResult.Valid("${model.displayName} (Verified)")
                }
            }
            val message = parseApiErrorMessage(responseData.code, responseData.body, cleanedKey)
            AtlasKeyValidationResult.Invalid(message)
        }.getOrElse { error ->
            AtlasKeyValidationResult.Invalid(sanitizeNetworkError(error, cleanedKey))
        }
    }

    suspend fun generateReply(
        apiKey: String,
        model: AtlasModelOption,
        systemInstruction: String,
        history: List<AtlasMessage>
    ): AtlasGenerationResult = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        if (!AtlasKeyStore.isValidKeyFormat(cleanedKey)) {
            return@withContext AtlasGenerationResult.Error(
                "No valid Gemini API key configured. Open ATLAS settings to add your key."
            )
        }
        if (!AtlasModelOption.isAllowedApiId(model.apiId)) {
            return@withContext AtlasGenerationResult.Error("Selected Gemini model is not allowed.")
        }

        val trimmedHistory = history
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(MAX_HISTORY_MESSAGES)

        if (trimmedHistory.isEmpty()) {
            return@withContext AtlasGenerationResult.Error("Please enter a question for ATLAS AI.")
        }

        val payload = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstruction))
                )
            )
            put(
                "contents",
                JSONArray().apply {
                    trimmedHistory.forEach { msg ->
                        val role = if (msg.role == AtlasRole.USER) "user" else "model"
                        put(
                            JSONObject()
                                .put("role", role)
                                .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                        )
                    }
                }
            )
            put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.5)
                    .put("maxOutputTokens", 1536)
            )
        }

        val requestBody = payload.toString().toRequestBody(JSON_MEDIA_TYPE)

        // Try the user's selected model first, then intelligent fallbacks if 404 occurs
        val candidateModels = buildList {
            add(model.apiId to model.shortLabel)
            if (model.apiId != "gemini-2.0-flash") add("gemini-2.0-flash" to "2.0 Flash")
            if (model.apiId != "gemini-1.5-flash") add("gemini-1.5-flash" to "1.5 Flash")
        }.distinctBy { it.first }

        var lastError: String? = null

        for ((candidateApiId, candidateLabel) in candidateModels) {
            val url = "$BASE_URL/models/${candidateApiId}:generateContent"
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .header(API_KEY_HEADER, cleanedKey)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .build()

            val attemptResult = runCatching {
                val responseData = executeSuspend(request)
                if (responseData.code in 200..299) {
                    val parsedText = extractCandidateText(responseData.body)
                    if (parsedText.isNullOrBlank()) {
                        AtlasGenerationResult.Error(
                            "ATLAS AI received an empty response. Try rephrasing your question."
                        )
                    } else {
                        AtlasGenerationResult.Success(
                            text = parsedText.trim(),
                            modelLabel = if (candidateApiId == model.apiId) candidateLabel else "$candidateLabel (fallback)"
                        )
                    }
                } else if (responseData.code == 404 && candidateApiId != candidateModels.last().first) {
                    // Try next fallback model silently
                    lastError = parseApiErrorMessage(responseData.code, responseData.body, cleanedKey)
                    null
                } else {
                    AtlasGenerationResult.Error(
                        parseApiErrorMessage(responseData.code, responseData.body, cleanedKey)
                    )
                }
            }.getOrElse { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                AtlasGenerationResult.Error(sanitizeNetworkError(error, cleanedKey))
            }

            if (attemptResult != null) {
                return@withContext attemptResult
            }
        }

        AtlasGenerationResult.Error(lastError ?: "Failed to reach Gemini API.")
    }

    private data class RawHttpResponse(val code: Int, val body: String)

    private suspend fun executeSuspend(request: Request): RawHttpResponse =
        suspendCancellableCoroutine { continuation ->
            val call = httpClient.newCall(request)
            continuation.invokeOnCancellation {
                call.cancel()
            }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) {
                        continuation.resumeWith(Result.failure(e))
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { res ->
                        val bodyText = runCatching { res.body?.string().orEmpty() }.getOrDefault("")
                        if (continuation.isActive) {
                            continuation.resume(RawHttpResponse(res.code, bodyText))
                        }
                    }
                }
            })
        }

    private fun extractCandidateText(rawJson: String): String? = runCatching {
        val root = JSONObject(rawJson)
        val candidates = root.optJSONArray("candidates") ?: return@runCatching null
        if (candidates.length() == 0) return@runCatching null
        val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return@runCatching null
        val parts = content.optJSONArray("parts") ?: return@runCatching null
        buildString {
            for (i in 0 until parts.length()) {
                val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
                if (partText.isNotEmpty()) {
                    if (isNotEmpty()) append("\n")
                    append(partText)
                }
            }
        }
    }.getOrNull()

    private fun parseApiErrorMessage(code: Int, rawBody: String, apiKey: String): String {
        val remoteMessage = runCatching {
            JSONObject(rawBody).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
            .replace(apiKey, "[REDACTED]")
            .trim()

        return when (code) {
            400 -> when {
                remoteMessage.contains("API key", ignoreCase = true) ->
                    "Invalid Gemini API key. Double-check the key copied from Google AI Studio."
                remoteMessage.isNotBlank() -> remoteMessage
                else -> "The Gemini API rejected this request (HTTP 400)."
            }
            401, 403 -> "Authentication failed (HTTP $code). Verify your Gemini API key has access to the Gemini API."
            404 -> when {
                remoteMessage.isNotBlank() -> "$remoteMessage (HTTP 404)"
                else -> "Selected Gemini model was not found for this key (HTTP 404). Try switching to Gemini 2.0 Flash or Gemini 1.5 Flash in ATLAS settings."
            }
            429 -> when {
                remoteMessage.isNotBlank() -> "$remoteMessage (HTTP 429)"
                else -> "Rate limit or quota exceeded (HTTP 429). Wait a moment or switch to Gemini 1.5 Flash."
            }
            in 500..599 -> "Gemini service is temporarily unavailable (HTTP $code). Please try again shortly."
            else -> remoteMessage.ifBlank { "Request failed with HTTP $code." }
        }
    }

    private fun sanitizeNetworkError(error: Throwable, apiKey: String): String {
        val raw = error.message.orEmpty().replace(apiKey, "[REDACTED]")
        return when {
            raw.contains("Unable to resolve host", ignoreCase = true) ->
                "No internet connection. Check Wi-Fi or mobile data and try again."
            raw.contains("timeout", ignoreCase = true) ->
                "Request timed out waiting for Gemini. Please try again."
            raw.isNotBlank() -> "Connection error: $raw"
            else -> "Unable to reach Gemini API. Please check your connection."
        }
    }

    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private const val API_KEY_HEADER = "x-goog-api-key"
        private const val MAX_HISTORY_MESSAGES = 16
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()
    }
}
