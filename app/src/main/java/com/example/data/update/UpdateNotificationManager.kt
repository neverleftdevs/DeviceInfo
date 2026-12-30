package com.example.data.update

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.example.model.ReleaseInfo
import com.example.model.UpdateChannel
import com.example.util.VersionComparator

object UpdateNotificationManager {
    const val CHANNEL_ID = "bonnet_updates"
    const val NOTIFICATION_ID = 10042
    const val EXTRA_OPEN_UPDATES = "dev.neverleft.deviceinfo.extra.OPEN_UPDATES"

    fun hasNotificationPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_updates_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_updates_desc)
        }
        manager.createNotificationChannel(channel)
    }

    fun shouldNotifyForRelease(
        release: ReleaseInfo,
        currentVersionName: String = BuildConfig.VERSION_NAME,
        channel: UpdateChannel,
        notificationsEnabled: Boolean,
        lastNotifiedTag: String?
    ): Boolean {
        if (!notificationsEnabled) return false
        // Strictly block pre-release notifications when user selected Stable only.
        if (channel == UpdateChannel.STABLE && release.isPrerelease) return false
        if (VersionComparator.compare(release.versionName, currentVersionName) <= 0) return false
        if (!lastNotifiedTag.isNullOrBlank() && lastNotifiedTag == release.tagName) return false
        return true
    }

    @SuppressLint("MissingPermission")
    fun notifyUpdateAvailable(
        context: Context,
        release: ReleaseInfo
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        ensureChannel(context)

        val openUpdatesIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_UPDATES, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openUpdatesIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (release.isPrerelease) {
            context.getString(R.string.notification_update_title_prerelease, release.versionName)
        } else {
            context.getString(R.string.notification_update_title_stable, release.versionName)
        }
        val body = if (release.isPrerelease) {
            context.getString(R.string.notification_update_body_prerelease)
        } else {
            context.getString(R.string.notification_update_body_stable)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_update)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
        return true
    }
}
