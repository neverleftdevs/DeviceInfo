package com.example.data.atlas

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * Hardened HTTPS client for Google's Gemini REST API.
 *
 * Security safeguards:
 * - Strict HTTPS host (`generativelanguage.googleapis.com`).
 * - API key passed strictly via `x-goog-api-key` HTTP header.
 * - 30-second read/call timeouts with connection pooling and retry on connection failure.
 * - Immediate fallback on SocketTimeoutException, HTTP 503, or HTTP 429 to faster models.
 * - Lists all attempted models if every fallback candidate times out or fails.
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
    private var cachedKeyHash: String? = null

    @Volatile
    private var cachedDiscoveredModels: List<DiscoveredModel> = emptyList()

    suspend fun fetchAvailableModels(
        apiKey: String,
        forceRefresh: Boolean = false
    ): List<DiscoveredModel> = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        if (!AtlasKeyStore.isValidKeyFormat(cleanedKey)) return@withContext emptyList()

        val keyHash = sha256(cleanedKey)
        if (!forceRefresh && cachedKeyHash == keyHash && cachedDiscoveredModels.isNotEmpty()) {
            return@withContext cachedDiscoveredModels
        }

        val discovered = mutableListOf<DiscoveredModel>()

        for (version in listOf("v1beta", "v1")) {
            val listUrl = "https://generativelanguage.googleapis.com/$version/models?pageSize=100"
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

        val sorted = discovered
            .distinctBy { it.apiId }
            .sortedByDescending { modelPriorityScore(it.apiId) }

        val finalModels = if (sorted.isNotEmpty()) {
            sorted
        } else {
            listOf(
                DiscoveredModel("gemini-helium", "Gemini Helium", "v1beta"),
                DiscoveredModel("gemini-hydrogen", "Gemini Hydrogen", "v1beta"),
                DiscoveredModel("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", "v1beta"),
                DiscoveredModel("flash-lite-latest", "Flash Lite Latest", "v1beta")
            )
        }

        cachedKeyHash = keyHash
        cachedDiscoveredModels = finalModels
        finalModels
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
            if (supportsGenerate && isTextChatModel(id, displayName)) {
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

        var lastMessage: String? = null
        var lastError: Throwable? = null
        for (version in listOf("v1beta", "v1")) {
            val pingUrl = "https://generativelanguage.googleapis.com/$version/models?pageSize=100"
            val request = Request.Builder()
                .url(pingUrl)
                .get()
                .header(API_KEY_HEADER, cleanedKey)
                .header("Accept", "application/json")
                .build()

            val res = runCatching { executeSuspend(request) }
                .onFailure { err ->
                    if (err is kotlinx.coroutines.CancellationException) throw err
                    lastError = err
                }
                .getOrNull()

            if (res != null) {
                if (res.code in 200..299) {
                    val parsed = parseModelsJson(res.body, version)
                        .distinctBy { it.apiId }
                        .sortedByDescending { modelPriorityScore(it.apiId) }
                    if (parsed.isNotEmpty()) {
                        cachedKeyHash = sha256(cleanedKey)
                        cachedDiscoveredModels = parsed
                        val chosen = parsed.firstOrNull { it.apiId == model.apiId } ?: parsed.first()
                        return@withContext AtlasKeyValidationResult.Valid(
                            "${chosen.displayName} (${parsed.size} chat models ready)"
                        )
                    }
                    return@withContext AtlasKeyValidationResult.Valid("Google Gemini API")
                } else {
                    lastMessage = parseApiErrorMessage(res.code, res.body, cleanedKey)
                    if (res.code in listOf(400, 401, 403)) {
                        return@withContext AtlasKeyValidationResult.Invalid(lastMessage)
                    }
                }
            }
        }

        val networkDetail = lastError?.let {
            val safeMsg = it.message.orEmpty().replace(cleanedKey, "[REDACTED]")
            "[${it.javaClass.simpleName}]: ${safeMsg.ifBlank { "Connection failed" }}"
        }
        AtlasKeyValidationResult.Invalid(
            lastMessage ?: networkDetail ?: "Unable to reach Google Gemini API. Please check your internet connection."
        )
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

        // Normalize history turns (strictly alternating user/model roles)
        val normalizedTurns = mutableListOf<Pair<String, String>>()
        history
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(MAX_HISTORY_MESSAGES)
            .dropWhile { it.role != AtlasRole.USER }
            .forEach { msg ->
                val role = if (msg.role == AtlasRole.USER) "user" else "model"
                val text = msg.text.trim()
                if (normalizedTurns.isNotEmpty() && normalizedTurns.last().first == role) {
                    val last = normalizedTurns.removeAt(normalizedTurns.lastIndex)
                    normalizedTurns.add(role to "${last.second}\n\n$text")
                } else {
                    normalizedTurns.add(role to text)
                }
            }

        if (normalizedTurns.isEmpty()) {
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
                    normalizedTurns.forEach { (role, text) ->
                        put(
                            JSONObject()
                                .put("role", role)
                                .put("parts", JSONArray().put(JSONObject().put("text", text)))
                        )
                    }
                }
            )
            put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.5)
                    .put("maxOutputTokens", 2048)
            )
        }

        val requestBody = payload.toString().toRequestBody(JSON_MEDIA_TYPE)

        // Build fallback chain: selected model first, followed by gemini-3.5-flash-lite and flash-lite-latest
        val candidateEndpoints = mutableListOf<String>()
        candidateEndpoints.add(model.apiId)
        val defaultFallbacks = listOf(
            "gemini-3.5-flash-lite",
            "flash-lite-latest",
            "gemini-3.5-flash-latest",
            "gemini-helium",
            "gemini-hydrogen"
        )
        for (fb in defaultFallbacks) {
            if (fb !in candidateEndpoints) {
                candidateEndpoints.add(fb)
            }
        }

        val attemptedModels = mutableListOf<String>()
        var lastError: String? = null

        for ((index, targetModelId) in candidateEndpoints.withIndex()) {
            attemptedModels.add(targetModelId)
            val hasNextAttempt = index < candidateEndpoints.lastIndex
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$targetModelId:generateContent"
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
                        if (hasNextAttempt) {
                            lastError = "Empty response from $targetModelId"
                            null
                        } else {
                            AtlasGenerationResult.Error(
                                "ATLAS AI received an empty response. Try rephrasing your question."
                            )
                        }
                    } else {
                        AtlasGenerationResult.Success(
                            text = parsedText.trim(),
                            modelLabel = formatModelLabel(targetModelId)
                        )
                    }
                } else if (hasNextAttempt && shouldFallbackToNextModel(responseData.code, responseData.body)) {
                    // Timeout, 503, 429, or 404 -> immediately fall back to next model
                    lastError = parseApiErrorMessage(responseData.code, responseData.body, cleanedKey)
                    null
                } else {
                    AtlasGenerationResult.Error(
                        parseApiErrorMessage(responseData.code, responseData.body, cleanedKey)
                    )
                }
            }.getOrElse { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                val errorClass = error.javaClass.simpleName
                val errorMsg = error.message.orEmpty().replace(cleanedKey, "[REDACTED]")
                val formatted = "[$errorClass]: ${errorMsg.ifBlank { error.toString() }}"
                if (hasNextAttempt && (error is java.net.SocketTimeoutException || error is java.io.InterruptedIOException)) {
                    // Timeout -> immediately fall back to next model in list
                    lastError = formatted
                    null
                } else {
                    AtlasGenerationResult.Error("Network Error $formatted")
                }
            }

            if (attemptResult != null) {
                return@withContext attemptResult
            }
        }

        val attemptedListStr = attemptedModels.joinToString(", ")
        AtlasGenerationResult.Error("All models timed out or failed. Attempted models: [$attemptedListStr]. Last error: ${lastError ?: "Unknown error"}")
    }

    private fun shouldFallbackToNextModel(code: Int, rawBody: String): Boolean {
        if (code == 404 || code == 503 || code == 429) return true
        val lower = rawBody.lowercase()
        if (lower.contains("api_key_invalid") || lower.contains("api key not valid")) return false
        if (code == 400) {
            return lower.contains("modality") ||
                lower.contains("modalities") ||
                lower.contains("multiturn") ||
                lower.contains("not supported") ||
                lower.contains("not enabled") ||
                lower.contains("developer instruction") ||
                lower.contains("system instruction") ||
                lower.contains("deprecated") ||
                lower.contains("no longer available")
        }
        return false
    }

    private fun isTextChatModel(apiId: String, @Suppress("UNUSED_PARAMETER") displayName: String): Boolean {
        val id = apiId.lowercase()
        if (!id.startsWith("gemini-") && !id.startsWith("flash-")) return false

        val excludedIdTokens = listOf(
            "-tts", "tts-", "audio", "dialog", "live", "image", "imagen", "veo",
            "video", "embedding", "embed", "aqa", "robotics", "computer-use",
            "deep-research", "transcribe", "speech", "banana", "customtools", "tuning", "medlm", "learnlm"
        )
        if (excludedIdTokens.any { id.contains(it) }) return false
        return true
    }

    private fun modelPriorityScore(apiId: String): Int {
        val id = apiId.lowercase()
        return when {
            id.contains("helium") -> 1000
            id.contains("hydrogen") -> 950
            id.contains("3.5-flash-lite") -> 900
            id.contains("3.5-flash-latest") -> 850
            id.contains("flash-lite-latest") -> 800
            else -> 500
        }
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
                        try {
                            val bodyText = res.body?.string().orEmpty()
                            if (continuation.isActive) {
                                continuation.resume(RawHttpResponse(res.code, bodyText))
                            }
                        } catch (e: IOException) {
                            if (continuation.isActive) {
                                continuation.resumeWith(Result.failure(e))
                            }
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
                val partObj = parts.optJSONObject(i) ?: continue
                if (partObj.optBoolean("thought", false)) continue
                val partText = partObj.optString("text").orEmpty()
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
                else -> "Selected Gemini model was not found for this key (HTTP 404)."
            }
            429 -> when {
                remoteMessage.isNotBlank() -> "$remoteMessage (HTTP 429)"
                else -> "Rate limit or quota exceeded (HTTP 429)."
            }
            503 -> "Gemini service temporarily overloaded (HTTP 503)."
            in 500..599 -> "Gemini service is temporarily unavailable (HTTP $code)."
            else -> remoteMessage.ifBlank { "Request failed with HTTP $code." }
        }
    }

    private fun formatModelLabel(modelId: String): String {
        val clean = modelId.removePrefix("models/").removePrefix("gemini-")
        return when {
            clean == "helium" -> "Helium"
            clean == "hydrogen" -> "Hydrogen"
            clean.startsWith("3.5-flash-lite") -> "3.5 Lite"
            clean.startsWith("3.5-flash-latest") -> "3.5 Latest"
            clean == "flash-lite-latest" -> "Flash Lite"
            else -> clean.replace('-', ' ').replaceFirstChar { it.uppercase() }
        }
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val API_KEY_HEADER = "x-goog-api-key"
        private const val MAX_HISTORY_MESSAGES = 12
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
            .followRedirects(false)
            .build()
    }
}
