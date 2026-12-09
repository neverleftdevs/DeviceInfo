package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

object SettingsNavigator {

    enum class TargetScreen {
        DEVELOPER_OPTIONS,
        ABOUT_PHONE,
        MAIN_SETTINGS
    }

    data class LaunchResult(
        val launched: Boolean,
        val openedScreen: TargetScreen?,
        val usedFallback: Boolean,
        val feedbackMessage: String?
    )

    data class CandidateIntent(
        val target: TargetScreen,
        val intent: Intent
    )

    fun buildUsbDebuggingCandidates(
        developerOptionsEnabled: Boolean?
    ): List<CandidateIntent> = buildList {
        if (developerOptionsEnabled == false) {
            add(CandidateIntent(TargetScreen.ABOUT_PHONE, Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)))
            add(CandidateIntent(TargetScreen.DEVELOPER_OPTIONS, Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)))
        } else {
            add(CandidateIntent(TargetScreen.DEVELOPER_OPTIONS, Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)))
            add(CandidateIntent(TargetScreen.ABOUT_PHONE, Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)))
        }
        add(CandidateIntent(TargetScreen.MAIN_SETTINGS, Intent(Settings.ACTION_SETTINGS)))
    }

    fun openUsbDebuggingSettings(
        context: Context,
        developerOptionsEnabled: Boolean?
    ): LaunchResult {
        val candidates = buildUsbDebuggingCandidates(developerOptionsEnabled)
        return launchFirstSupported(
            context = context,
            candidates = candidates
        )
    }

    internal fun launchFirstSupported(
        context: Context,
        candidates: List<CandidateIntent>
    ): LaunchResult {
        val pm = context.packageManager
        val primaryTarget = candidates.firstOrNull()?.target

        for (candidate in candidates) {
            val intent = Intent(candidate.intent).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            if (!isIntentResolvable(pm, intent)) continue
            try {
                context.startActivity(intent)
                val usedFallback = primaryTarget != null && candidate.target != primaryTarget
                return LaunchResult(
                    launched = true,
                    openedScreen = candidate.target,
                    usedFallback = usedFallback,
                    feedbackMessage = if (usedFallback) fallbackMessageFor(candidate.target) else null
                )
            } catch (_: Throwable) {
                // Try the next safe fallback intent if OEM blocks or rejects the intent.
            }
        }

        return LaunchResult(
            launched = false,
            openedScreen = null,
            usedFallback = false,
            feedbackMessage = "Unable to open Android Settings on this device."
        )
    }

    @Suppress("DEPRECATION")
    internal fun isIntentResolvable(pm: PackageManager, intent: Intent): Boolean {
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        } ?: return false
        return resolved.activityInfo?.exported != false
    }

    private fun fallbackMessageFor(target: TargetScreen): String = when (target) {
        TargetScreen.ABOUT_PHONE -> "Developer Options unavailable directly; opened About phone instead."
        TargetScreen.DEVELOPER_OPTIONS -> "Opened Developer options."
        TargetScreen.MAIN_SETTINGS -> "Opened Android Settings as fallback."
    }
}
