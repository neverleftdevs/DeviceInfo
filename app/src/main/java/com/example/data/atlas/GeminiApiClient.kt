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
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * Hardened HTTPS client for Google's Gemini REST API with dynamic text-chat model discovery.
 *
 * Security safeguards:
 * - Strict HTTPS host (`generativelanguage.googleapis.com`).
 * - API key passed strictly via `x-goog-api-key` HTTP header (never in URL query string).
 * - Queries Google's ListModels (`/models?pageSize=100`) and strictly filters to general
 *   text-chat Gemini models (excluding TTS, audio, image, video, embedding, robotics, etc.).
 * - Caches discovered models keyed by SHA-256 hash of the API key (never caches raw key).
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

        // Check v1beta first (home for Gemini 2.5/3.x and latest aliases), then v1.
        // pageSize=100 ensures we don't miss models pushed onto page 2.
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

        if (sorted.isNotEmpty()) {
            cachedKeyHash = keyHash
            cachedDiscoveredModels = sorted
        }
        sorted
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

        // 1. Discover live text-chat models available for this specific API key
        val available = fetchAvailableModels(cleanedKey, forceRefresh = true)
        if (available.isNotEmpty()) {
            val chosen = if (model != AtlasModelOption.AUTO) {
                available.firstOrNull { it.apiId == model.apiId } ?: available.first()
            } else {
                available.first()
            }
            return@withContext AtlasKeyValidationResult.Valid(
                "${chosen.displayName} (${available.size} chat models ready)"
            )
        }

        // 2. If discovery returned empty or was restricted, surface any real auth/network error
        var lastMessage: String? = null
        for (version in listOf("v1beta", "v1")) {
            val pingUrl = "https://generativelanguage.googleapis.com/$version/models?pageSize=100"
            val request = Request.Builder()
                .url(pingUrl)
                .get()
                .header(API_KEY_HEADER, cleanedKey)
                .header("Accept", "application/json")
                .build()

            val res = runCatching { executeSuspend(request) }.getOrNull()
            if (res != null) {
                if (res.code in 200..299) {
                    return@withContext AtlasKeyValidationResult.Valid("Google Gemini API")
                } else {
                    lastMessage = parseApiErrorMessage(res.code, res.body, cleanedKey)
                    return@withContext AtlasKeyValidationResult.Invalid(lastMessage)
                }
            }
        }

        AtlasKeyValidationResult.Invalid(
            lastMessage ?: "Unable to reach Google Gemini API. Please check your internet connection."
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

        // Ensure non-empty, error-free history starting with a user turn and strictly alternating roles.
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

        // 1. Fetch live active text-chat models for this key from Google
        val available = fetchAvailableModels(cleanedKey, forceRefresh = false)

        // 2. Build ordered candidate endpoints (modelId + apiVersion)
        val candidateEndpoints = mutableListOf<Pair<String, String>>()

        if (available.isNotEmpty()) {
            if (model != AtlasModelOption.AUTO) {
                val matched = available.firstOrNull { it.apiId == model.apiId }
                if (matched != null) {
                    candidateEndpoints.add(matched.apiId to matched.apiVersion)
                }
            }
            // Already sorted by modelPriorityScore descending (stable Flash -> Lite -> Pro -> Preview)
            available.forEach { m ->
                val pair = m.apiId to m.apiVersion
                if (pair !in candidateEndpoints) {
                    candidateEndpoints.add(pair)
                }
            }
        }

        // 3. Fallback candidates across v1beta & v1 if ListModels didn't return any usable models
        if (candidateEndpoints.isEmpty()) {
            val fallbackIds = buildList {
                if (model != AtlasModelOption.AUTO) add(model.apiId)
                add("gemini-2.5-flash")
                add("gemini-flash-latest")
                add("gemini-2.5-flash-lite")
                add("gemini-2.0-flash")
                add("gemini-2.5-pro")
            }.distinct()
            for (v in listOf("v1beta", "v1")) {
                for (id in fallbackIds) {
                    candidateEndpoints.add(id to v)
                }
            }
        }

        // Cap attempts so a broken key never loops excessively
        val attempts = candidateEndpoints.take(MAX_FALLBACK_ATTEMPTS)
        var lastError: String? = null

        for ((index, endpoint) in attempts.withIndex()) {
            val (targetModelId, targetVersion) = endpoint
            val hasNextAttempt = index < attempts.lastIndex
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
                        if (hasNextAttempt) {
                            lastError = "ATLAS AI received an empty response from $targetModelId."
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
                    // Model incompatible with text multi-turn chat or retired/not found; try next candidate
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

    private fun shouldFallbackToNextModel(code: Int, rawBody: String): Boolean {
        if (code == 404) return true
        val lower = rawBody.lowercase()
        // Never fallback on invalid API key errors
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
        if (code == 429) {
            // Only skip models with zero free-tier quota (`limit: 0`); real rate limits should surface
            return lower.contains("limit: 0") || lower.contains("quota exceeded for metric")
        }
        return false
    }

    private fun isTextChatModel(apiId: String, displayName: String): Boolean {
        val id = apiId.lowercase()
        val name = displayName.lowercase()

        // Only consider standard Gemini models for ATLAS text chat
        if (!id.startsWith("gemini-")) return false

        // Exclude non-text, audio/TTS, image/video generation, embedding, and specialized agent models
        val excludedIdTokens = listOf(
            "-tts",
            "tts-",
            "audio",
            "dialog",
            "live",
            "image",
            "imagen",
            "veo",
            "video",
            "embedding",
            "embed",
            "aqa",
            "robotics",
            "computer-use",
            "deep-research",
            "transcribe",
            "speech",
            "banana",
            "customtools",
            "tuning",
            "medlm",
            "learnlm"
        )
        if (excludedIdTokens.any { id.contains(it) }) return false

        val excludedNameTokens = listOf(
            " tts",
            "text-to-speech",
            "image generation",
            "native audio",
            "audio",
            "robotics",
            "computer use",
            "deep research",
            "embedding"
        )
        if (excludedNameTokens.any { name.contains(it) }) return false

        return true
    }

    private fun modelPriorityScore(apiId: String): Int {
        val id = apiId.lowercase()
        return when (id) {
            "gemini-2.5-flash" -> 1000
            "gemini-flash-latest" -> 980
            "gemini-2.5-flash-lite" -> 940
            "gemini-flash-lite-latest" -> 920
            "gemini-3-flash-preview" -> 900
            "gemini-2.0-flash" -> 860
            "gemini-2.0-flash-001" -> 850
            "gemini-2.0-flash-lite" -> 820
            "gemini-2.0-flash-lite-001" -> 810
            "gemini-2.5-pro" -> 760
            "gemini-pro-latest" -> 740
            else -> {
                var score = 400
                when {
                    id.startsWith("gemini-3") -> score += 260
                    id.startsWith("gemini-2.5") -> score += 240
                    id.startsWith("gemini-2.0") -> score += 180
                    id.startsWith("gemini-1.5") -> score += 100
                }
                val isLite = id.contains("lite")
                when {
                    id.contains("flash") && !isLite -> score += 120
                    id.contains("flash") && isLite -> score += 90
                    id.contains("pro") -> score += 60
                }
                val isPreviewOrDated = id.contains("preview") ||
                    id.contains("exp") ||
                    DATED_SUFFIX_REGEX.containsMatchIn(id)
                if (isPreviewOrDated) score -= 180
                if (id.contains("thinking")) score -= 60
                score
            }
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
                val partObj = parts.optJSONObject(i) ?: continue
                // Skip internal thinking parts when Gemini returns thought summaries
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
            clean == "flash-latest" -> "Flash Latest"
            clean == "flash-lite-latest" -> "Flash-Lite"
            clean == "pro-latest" -> "Pro Latest"
            clean.startsWith("2.5-flash-lite") -> "2.5 Lite"
            clean.startsWith("2.5-flash") -> "2.5 Flash"
            clean.startsWith("2.5-pro") -> "2.5 Pro"
            clean.startsWith("2.0-flash-lite") -> "2.0 Lite"
            clean.startsWith("2.0-flash") -> "2.0 Flash"
            clean.startsWith("1.5-flash") -> "1.5 Flash"
            clean.startsWith("1.5-pro") -> "1.5 Pro"
            else -> clean.replace('-', ' ').replaceFirstChar { it.uppercase() }
        }
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val API_KEY_HEADER = "x-goog-api-key"
        private const val MAX_HISTORY_MESSAGES = 16
        private const val MAX_FALLBACK_ATTEMPTS = 8
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val DATED_SUFFIX_REGEX = Regex("-\\d{2}-\\d{2}|-\\d{4}")

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()
    }
}
