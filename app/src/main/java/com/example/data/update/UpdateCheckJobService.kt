package com.example.data.update

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.example.BuildConfig
import com.example.DeviceInfoApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

object UpdateCheckScheduler {
    const val JOB_ID = 4201
    private val CHECK_INTERVAL_MS = TimeUnit.HOURS.toMillis(6)

    fun syncSchedule(context: Context, enabled: Boolean) {
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
        if (!enabled) {
            scheduler.cancel(JOB_ID)
            return
        }
        val existing = scheduler.getPendingJob(JOB_ID)
        if (existing != null) return

        val component = ComponentName(context, UpdateCheckJobService::class.java)
        val jobInfo = JobInfo.Builder(JOB_ID, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(CHECK_INTERVAL_MS)
            .build()
        scheduler.schedule(jobInfo)
    }
}

class UpdateCheckJobService : JobService() {

    private var jobScope: CoroutineScope? = null
    private var activeJob: Job? = null
    private val runCounter = AtomicInteger(0)
    @Volatile
    private var activeStoppedFlag: AtomicBoolean? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val app = application as? DeviceInfoApplication ?: return false
        val runId = runCounter.incrementAndGet()
        val thisStopped = AtomicBoolean(false)
        activeStoppedFlag?.set(true)
        activeJob?.cancel()
        jobScope?.cancel()
        activeStoppedFlag = thisStopped

        val container = app.container
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        jobScope = scope

        activeJob = scope.launch {
            try {
                val settings = container.settingsRepository.settingsFlow.first()
                if (!settings.updateNotificationsEnabled ||
                    !UpdateNotificationManager.hasNotificationPermission(this@UpdateCheckJobService)
                ) {
                    return@launch
                }

                val release = container.updateRepository
                    .fetchLatestRelease(settings.updateChannel)
                    .getOrNull()
                    ?: return@launch

                if (UpdateNotificationManager.shouldNotifyForRelease(
                        release = release,
                        currentVersionName = BuildConfig.VERSION_NAME,
                        channel = settings.updateChannel,
                        notificationsEnabled = settings.updateNotificationsEnabled,
                        lastNotifiedTag = settings.lastNotifiedUpdateTag
                    )
                ) {
                    if (UpdateNotificationManager.notifyUpdateAvailable(this@UpdateCheckJobService, release)) {
                        container.settingsRepository.markUpdateNotified(release.tagName)
                    }
                }
            } finally {
                if (!thisStopped.get() && runCounter.get() == runId) {
                    activeJob = null
                    jobScope = null
                    activeStoppedFlag = null
                    jobFinished(params, false)
                }
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeStoppedFlag?.set(true)
        activeJob?.cancel()
        jobScope?.cancel()
        activeJob = null
        jobScope = null
        activeStoppedFlag = null
        return true
    }
}
