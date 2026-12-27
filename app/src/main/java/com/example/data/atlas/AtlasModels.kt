package com.example.data.atlas

import androidx.compose.runtime.Immutable

enum class AtlasRole {
    USER,
    ASSISTANT
}

enum class AtlasModelOption(
    val apiId: String,
    val displayName: String,
    val shortLabel: String,
    val description: String,
    val badge: String
) {
    GEMINI_HYDROGEN(
        apiId = "gemini-hydrogen",
        displayName = "Gemini Hydrogen",
        shortLabel = "Hydrogen",
        description = "High-performance specialized diagnostic reasoning model",
        badge = "Hydrogen"
    ),
    GEMINI_HELIUM(
        apiId = "gemini-helium",
        displayName = "Gemini Helium",
        shortLabel = "Helium",
        description = "Lightweight fast-response model for instant device insights",
        badge = "Helium"
    ),
    GEMINI_3_5_FLASH_LITE(
        apiId = "gemini-3.5-flash-lite",
        displayName = "Gemini 3.5 Flash-Lite",
        shortLabel = "3.5 Lite",
        description = "Optimized for minimal quota consumption and rapid answers",
        badge = "Lite"
    ),
    GEMINI_3_5_FLASH_LATEST(
        apiId = "gemini-3.5-flash-latest",
        displayName = "Gemini 3.5 Flash Latest",
        shortLabel = "3.5 Latest",
        description = "Up-to-date stable Gemini 3.5 Flash multimodal reasoning",
        badge = "Stable"
    ),
    FLASH_LITE_LATEST(
        apiId = "flash-lite-latest",
        displayName = "Flash Lite Latest",
        shortLabel = "Lite Latest",
        description = "Latest bleeding-edge flash-lite alias for balanced speed",
        badge = "Latest"
    );

    companion object {
        val DEFAULT: AtlasModelOption = GEMINI_HELIUM

        fun fromStorage(raw: String?): AtlasModelOption = when (raw) {
            "GEMINI_HYDROGEN", "gemini-hydrogen" -> GEMINI_HYDROGEN
            "GEMINI_HELIUM", "gemini-helium" -> GEMINI_HELIUM
            "GEMINI_3_5_FLASH_LITE", "gemini-3.5-flash-lite" -> GEMINI_3_5_FLASH_LITE
            "GEMINI_3_5_FLASH_LATEST", "gemini-3.5-flash-latest" -> GEMINI_3_5_FLASH_LATEST
            "FLASH_LITE_LATEST", "flash-lite-latest" -> FLASH_LITE_LATEST
            else -> entries.firstOrNull { it.name == raw || it.apiId == raw } ?: DEFAULT
        }

        fun isAllowedApiId(apiId: String): Boolean = true
    }
}

enum class AtlasConnectionState {
    UNCONFIGURED,
    CONFIGURED,
    TESTING,
    VALID,
    INVALID
}

@Immutable
data class AtlasConfigSnapshot(
    val hasApiKey: Boolean = false,
    val maskedKeyPreview: String = "",
    val selectedModel: AtlasModelOption = AtlasModelOption.DEFAULT,
    val includeDeviceContext: Boolean = true,
    val includeAccessStatus: Boolean = true,
    val connectionState: AtlasConnectionState = AtlasConnectionState.UNCONFIGURED
)

@Immutable
data class AtlasMessage(
    val id: String,
    val role: AtlasRole,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val modelLabel: String? = null,
    val includedDeviceContext: Boolean = false,
    val isError: Boolean = false
)

sealed interface AtlasKeyValidationResult {
    data class Valid(val modelDisplayName: String) : AtlasKeyValidationResult
    data class Invalid(val message: String) : AtlasKeyValidationResult
}

sealed interface AtlasGenerationResult {
    data class Success(val text: String, val modelLabel: String) : AtlasGenerationResult
    data class Error(val message: String) : AtlasGenerationResult
}

@Immutable
data class AtlasQuickPrompt(
    val id: String,
    val title: String,
    val subtitle: String,
    val prompt: String
)

object AtlasQuickPrompts {
    val starterCards: List<AtlasQuickPrompt> = listOf(
        AtlasQuickPrompt(
            id = "full_check",
            title = "Full health check",
            subtitle = "Summarize CPU, RAM, battery & thermals",
            prompt = "Run a complete diagnostic health check on my device using the live specs. Highlight anything healthy, anything warm or constrained, and give 2-3 practical tips."
        ),
        AtlasQuickPrompt(
            id = "battery",
            title = "Battery analysis",
            subtitle = "Health, temperature, charge & wear",
            prompt = "Analyze my battery health, charging status, voltage, temperature, and cycle count if available. Tell me if anything looks unusual and how to keep it healthy."
        ),
        AtlasQuickPrompt(
            id = "performance",
            title = "CPU & RAM status",
            subtitle = "Live clocks, load & memory headroom",
            prompt = "Inspect my SoC, CPU core frequencies, governor, and live RAM usage. Explain whether my device has plenty of headroom or looks under memory pressure."
        ),
        AtlasQuickPrompt(
            id = "storage_display",
            title = "Storage & display",
            subtitle = "Free space, refresh rate & GPU",
            prompt = "Review my internal storage usage, screen resolution, refresh rate, HDR capabilities, and GPU renderer. Summarize what my display and graphics stack are good for."
        ),
        AtlasQuickPrompt(
            id = "security",
            title = "Access & security",
            subtitle = "Patch level, root, Shizuku & ADB",
            prompt = "Review my Android version, security patch level, and system access state (root, Shizuku, ADB). Explain what each status means in plain English."
        ),
        AtlasQuickPrompt(
            id = "app_guide",
            title = "Explore Bonnet",
            subtitle = "What tools & features are built in",
            prompt = "Give me a quick tour of Bonnet's features and tell me which built-in tool I should use to inspect apps, test internet speed, export a PDF report, or customize my layout."
        )
    )
}
