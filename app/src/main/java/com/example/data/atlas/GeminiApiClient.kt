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
 * Hardened HTTPS client for Google's Gemini REST API with dynamic model discovery.
 *
 * Security safeguards:
 * - Strict HTTPS host (`generativelanguage.googleapis.com`).
 * - API key passed strictly via `x-goog-api-key` HTTP header (never in URL query string).
 * - Queries Google's ListModels (`/models`) dynamically to find active models supported by the key.
 * - Error responses are sanitized so the user's API key is never echoed in UI or logs.
 */
class GeminiApiClient(
    private val httpClient: OkHttpClient = defaultHttpClient()
) {

    data class DiscoveredModel(
        val apiId: String,
        val displayName: String,
        val apiVersion: String
    )

    @Volatile
    private var cachedDiscoveredModels: List<DiscoveredModel>? = null

    suspend fun fetchAvailableModels(apiKey: String): List<DiscoveredModel> = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        if (!AtlasKeyStore.isValidKeyFormat(cleanedKey)) return@withContext emptyList()

        val discovered = mutableListOf<DiscoveredModel>()

        // Check v1beta first (active home for Gemini 2.5 and preview models), then v1
        for (version in listOf("v1beta", "v1")) {
            val listUrl = "https://generativelanguage.googleapis.com/$version/models"
            val request = Request.Builder()
                .url(listUrl)
                .get()
                .header(API_KEY_HEADER, cleanedKey)
                .header("Accept", "application/json")
                .build()

            val res = runCatching { executeSuspend(request) }.getOrNull() ?: continue
            if (res.code in 200..299) {
                val parsed = parseModelsJson(res.body, version)
                if (parsed.isNotEmpty()) {
                    discovered.addAll(parsed)
                    break
                }
            }
        }

        if (discovered.isNotEmpty()) {
            cachedDiscoveredModels = discovered
        }
        discovered
    }

    private fun parseModelsJson(jsonStr: String, version: String): List<DiscoveredModel> = runCatching {
        val root = JSONObject(jsonStr)
        val arr = root.optJSONArray("models") ?: return@runCatching emptyList()
        val list = mutableListOf<DiscoveredModel>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val rawName = item.optString("name").trim()
            val id = rawName.removePrefix("models/")
            if (id.isBlank()) continue
            val displayName = item.optString("displayName").ifBlank { id }
            val methods = item.optJSONArray("supportedGenerationMethods")
            var supportsGenerate = false
            if (methods != null) {
                for (j in 0 until methods.length()) {
                    if (methods.optString(j) == "generateContent") {
                        supportsGenerate = true
                        break
                    }
                }
            }
            if (supportsGenerate) {
                list.add(DiscoveredModel(apiId = id, displayName = displayName, apiVersion = version))
            }
        }
        list
    }.getOrDefault(emptyList())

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

        // 1. Discover live available models for this specific API key
        val available = fetchAvailableModels(cleanedKey)
        if (available.isNotEmpty()) {
            val chosen = if (model != AtlasModelOption.AUTO) {
                available.firstOrNull { it.apiId == model.apiId } ?: available.first()
            } else {
                available.first()
            }
            return@withContext AtlasKeyValidationResult.Valid(
                "Connected (${available.size} models active, using ${chosen.displayName})"
            )
        }

        // 2. If listModels was restricted or returned empty, test the models endpoint directly
        for (version in listOf("v1beta", "v1")) {
            val pingUrl = "https://generativelanguage.googleapis.com/$version/models"
            val request = Request.Builder()
                .url(pingUrl)
                .get()
                .header(API_KEY_HEADER, cleanedKey)
                .header("Accept", "application/json")
                .build()

            val res = runCatching { executeSuspend(request) }.getOrNull()
            if (res != null) {
                if (res.code in 200..299) {
                    return@withContext AtlasKeyValidationResult.Valid("Connected to Google Gemini API")
                } else {
                    val msg = parseApiErrorMessage(res.code, res.body, cleanedKey)
                    return@withContext AtlasKeyValidationResult.Invalid(msg)
                }
            }
        }

        AtlasKeyValidationResult.Invalid("Unable to reach Google Gemini API. Please check your internet connection.")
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

        // 1. Fetch live active models for this key from Google
        var available = cachedDiscoveredModels
        if (available.isNullOrEmpty()) {
            available = fetchAvailableModels(cleanedKey)
        }

        // 2. Build candidate endpoints (modelId + apiVersion)
        val candidateEndpoints = mutableListOf<Pair<String, String>>()

        if (!available.isNullOrEmpty()) {
            // If user selected a specific model (and not AUTO), try that first if present
            if (model != AtlasModelOption.AUTO) {
                val matched = available.firstOrNull { it.apiId == model.apiId }
                if (matched != null) {
                    candidateEndpoints.add(matched.apiId to matched.apiVersion)
                }
            }
            // Sort remaining available models: prefer flash models first, then pro
            val sortedAvailable = available.sortedByDescending { m ->
                when {
                    m.apiId.contains("2.5-flash") -> 100
                    m.apiId.contains("flash") -> 90
                    m.apiId.contains("2.5-pro") -> 80
                    m.apiId.contains("pro") -> 70
                    else -> 50
                }
            }
            sortedAvailable.forEach { m ->
                val pair = m.apiId to m.apiVersion
                if (pair !in candidateEndpoints) {
                    candidateEndpoints.add(pair)
                }
            }
        }

        // 3. Fallback candidates across v1beta & v1 if discovery couldn't query
        if (candidateEndpoints.isEmpty()) {
            val fallbackIds = listOf("gemini-2.5-flash", "gemini-2.0-flash", "gemini-2.5-pro")
            for (v in listOf("v1beta", "v1")) {
                for (id in fallbackIds) {
                    candidateEndpoints.add(id to v)
                }
            }
        }

        var lastError: String? = null

        for ((targetModelId, targetVersion) in candidateEndpoints) {
            val url = "https://generativelanguage.googleapis.com/$targetVersion/models/$targetModelId:generateContent"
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
                            modelLabel = formatModelLabel(targetModelId)
                        )
                    }
                } else if (responseData.code == 404 && (targetModelId to targetVersion) != candidateEndpoints.last()) {
                    // This model returned 404 on this version, try next available candidate silently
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
                else -> "Selected Gemini model was not found for this key (HTTP 404). Try Auto (Smart Detect) in ATLAS settings."
            }
            429 -> when {
                remoteMessage.isNotBlank() -> "$remoteMessage (HTTP 429)"
                else -> "Rate limit or quota exceeded (HTTP 429). Please wait a moment."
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

    private fun formatModelLabel(modelId: String): String {
        val clean = modelId.removePrefix("models/").removePrefix("gemini-")
        return when {
            clean.startsWith("2.5-flash") -> "2.5 Flash"
            clean.startsWith("2.5-pro") -> "2.5 Pro"
            clean.startsWith("2.0-flash") -> "2.0 Flash"
            clean.startsWith("1.5-flash") -> "1.5 Flash"
            clean.startsWith("1.5-pro") -> "1.5 Pro"
            else -> clean.replaceFirstChar { it.uppercase() }
        }
    }

    companion object {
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
