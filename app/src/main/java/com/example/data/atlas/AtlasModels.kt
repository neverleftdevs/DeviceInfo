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
    AUTO(
        apiId = "auto",
        displayName = "Auto (Smart Detect)",
        shortLabel = "Auto",
        description = "Automatically detects and uses the fastest active model on your key",
        badge = "Recommended"
    ),
    GEMINI_2_5_FLASH(
        apiId = "gemini-2.5-flash",
        displayName = "Gemini 2.5 Flash",
        shortLabel = "2.5 Flash",
        description = "Next-gen multimodal speed and reasoning for everyday device diagnostics",
        badge = "Fast"
    ),
    GEMINI_2_5_PRO(
        apiId = "gemini-2.5-pro",
        displayName = "Gemini 2.5 Pro",
        shortLabel = "2.5 Pro",
        description = "Deepest analysis for complex hardware, kernel, and system questions",
        badge = "Deep"
    ),
    GEMINI_2_0_FLASH(
        apiId = "gemini-2.0-flash",
        displayName = "Gemini 2.0 Flash",
        shortLabel = "2.0 Flash",
        description = "Balanced multimodal performance with low latency",
        badge = "2.0"
    );

    companion object {
        val DEFAULT: AtlasModelOption = AUTO

        fun fromStorage(raw: String?): AtlasModelOption = when (raw) {
            "AUTO", "auto" -> AUTO
            "GEMINI_2_5_FLASH", "gemini-2.5-flash" -> GEMINI_2_5_FLASH
            "GEMINI_2_5_PRO", "gemini-2.5-pro" -> GEMINI_2_5_PRO
            "GEMINI_2_0_FLASH", "gemini-2.0-flash" -> GEMINI_2_0_FLASH
            "GEMINI_1_5_FLASH", "gemini-1.5-flash" -> AUTO
            "GEMINI_1_5_PRO", "gemini-1.5-pro" -> GEMINI_2_5_PRO
            "GEMINI_2_0_FLASH_LITE", "gemini-2.0-flash-lite" -> GEMINI_2_0_FLASH
            "GEMINI_2_5_FLASH_LITE", "gemini-2.5-flash-lite" -> GEMINI_2_5_FLASH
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
