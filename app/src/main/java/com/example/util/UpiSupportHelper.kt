package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import java.util.Locale

object UpiSupportHelper {
    const val UPI_ID = "6006029540@fam"
    const val PAYEE_NAME = "Jahanzeb | neverleftdevs"
    const val CURRENCY = "INR"
    const val TRANSACTION_NOTE = "Support DeviceInfo Development"
    val PRESET_AMOUNTS_INR = listOf(49, 99, 199)

    data class LaunchResult(
        val launched: Boolean,
        val launchedIntent: Intent? = null,
        val feedbackMessage: String? = null
    )

    fun buildUpiUri(
        amountInr: Int? = null,
        note: String = TRANSACTION_NOTE
    ): Uri {
        val builder = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", UPI_ID)
            .appendQueryParameter("pn", PAYEE_NAME)
            .appendQueryParameter("cu", CURRENCY)
            .appendQueryParameter("tn", note.trim().ifBlank { TRANSACTION_NOTE })

        if (amountInr != null && amountInr > 0) {
            builder.appendQueryParameter("am", String.format(Locale.US, "%d.00", amountInr))
        }
        return builder.build()
    }

    fun parseCustomAmount(raw: String): Int? {
        val cleaned = raw.trim().filter { it.isDigit() }
        if (cleaned.isEmpty()) return null
        val value = cleaned.toIntOrNull() ?: return null
        return value.takeIf { it in 1..100_000 }
    }

    fun launchUpiApp(
        context: Context,
        amountInr: Int? = null,
        note: String = TRANSACTION_NOTE
    ): LaunchResult {
        val uri = buildUpiUri(amountInr = amountInr, note = note)
        val baseIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        val pm = context.packageManager
        val canHandle = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    baseIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                ).isNotEmpty() || pm.resolveActivity(
                    baseIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                ) != null
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(baseIntent, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty() ||
                    pm.resolveActivity(baseIntent, PackageManager.MATCH_DEFAULT_ONLY) != null
            }
        }.getOrDefault(false)

        if (!canHandle) {
            return LaunchResult(
                launched = false,
                feedbackMessage = "No UPI app found on this device. Scan the QR code or copy $UPI_ID."
            )
        }

        val chooserIntent = Intent.createChooser(baseIntent, "Pay with UPI app").apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        return runCatching {
            context.startActivity(chooserIntent)
            LaunchResult(
                launched = true,
                launchedIntent = baseIntent
            )
        }.getOrElse {
            LaunchResult(
                launched = false,
                feedbackMessage = "Could not open a UPI app. Please copy $UPI_ID or scan the QR code."
            )
        }
    }
}
