package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.net.toUri

data class InstalledAppVersion(
    val versionName: String,
    val versionCode: Long
)

object InstalledAppVersionReader {
    fun read(context: Context): InstalledAppVersion {
        return try {
            val pm = context.packageManager
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            val versionName = packageInfo.versionName?.takeIf { it.isNotBlank() } ?: "Unknown"
            val versionCode = PackageInfoCompat.getLongVersionCode(packageInfo)
            InstalledAppVersion(
                versionName = versionName,
                versionCode = versionCode
            )
        } catch (_: Throwable) {
            InstalledAppVersion(
                versionName = "Unknown",
                versionCode = 0L
            )
        }
    }
}

object ExternalLinkOpener {
    const val GITHUB_URL = "https://github.com/neverleftdevs/DeviceInfo"
    const val INSTAGRAM_URL = "https://www.instagram.com/rather_jahanzeb"
    const val GITHUB_PACKAGE = "com.github.android"
    const val INSTAGRAM_PACKAGE = "com.instagram.android"

    enum class Target {
        DEDICATED_APP,
        BROWSER_FALLBACK,
        UNAVAILABLE
    }

    data class OpenResult(
        val launched: Boolean,
        val target: Target,
        val launchedIntent: Intent? = null,
        val feedbackMessage: String? = null
    )

    fun openGitHub(context: Context): OpenResult = openUrl(
        context = context,
        url = GITHUB_URL,
        preferredAppPackage = GITHUB_PACKAGE
    )

    fun openInstagram(context: Context): OpenResult = openUrl(
        context = context,
        url = INSTAGRAM_URL,
        preferredAppPackage = INSTAGRAM_PACKAGE
    )

    fun openUrl(
        context: Context,
        url: String,
        preferredAppPackage: String? = null
    ): OpenResult {
        val uri = runCatching { url.toUri() }.getOrNull()
            ?: return OpenResult(
                launched = false,
                target = Target.UNAVAILABLE,
                feedbackMessage = "Unable to open invalid link."
            )

        val pm = context.packageManager
        val needsNewTask = context !is Activity

        if (!preferredAppPackage.isNullOrBlank()) {
            val appIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(preferredAppPackage)
                if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (canResolve(pm, appIntent)) {
                if (tryStartActivity(context, appIntent)) {
                    return OpenResult(
                        launched = true,
                        target = Target.DEDICATED_APP,
                        launchedIntent = appIntent
                    )
                }
            }
        }

        val browsableIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (canResolve(pm, browsableIntent)) {
            if (tryStartActivity(context, browsableIntent)) {
                return OpenResult(
                    launched = true,
                    target = Target.BROWSER_FALLBACK,
                    launchedIntent = browsableIntent
                )
            }
        }

        val genericViewIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (canResolve(pm, genericViewIntent)) {
            if (tryStartActivity(context, genericViewIntent)) {
                return OpenResult(
                    launched = true,
                    target = Target.BROWSER_FALLBACK,
                    launchedIntent = genericViewIntent
                )
            }
        }

        return OpenResult(
            launched = false,
            target = Target.UNAVAILABLE,
            feedbackMessage = "No compatible app or browser found to open this link."
        )
    }

    private fun canResolve(pm: PackageManager, intent: Intent): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                ) != null
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) != null
            }
        }.getOrDefault(false)
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
