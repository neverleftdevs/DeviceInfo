package com.example.data.battery

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.example.DeviceInfoApplication
import com.example.data.update.UpdateNotificationManager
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

object ThermalBatteryAlertScheduler {
    const val JOB_ID = 4202
    private val CHECK_INTERVAL_MS = TimeUnit.MINUTES.toMillis(15)

    fun syncSchedule(context: Context, enabled: Boolean) {
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
        if (!enabled) {
            scheduler.cancel(JOB_ID)
            return
        }
        val existing = scheduler.getPendingJob(JOB_ID)
        if (existing != null) return

        val component = ComponentName(context, ThermalBatteryJobService::class.java)
        val jobInfo = JobInfo.Builder(JOB_ID, component)
            .setPeriodic(CHECK_INTERVAL_MS)
            .build()
        scheduler.schedule(jobInfo)
    }
}

class ThermalBatteryJobService : JobService() {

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
                val anyEnabled = settings.thermalAlertsEnabled ||
                    settings.batteryLowAlertEnabled ||
                    settings.slowChargingAlertEnabled
                if (!anyEnabled || !UpdateNotificationManager.hasNotificationPermission(this@ThermalBatteryJobService)) {
                    return@launch
                }
                val battery = BatteryInfoCollector(this@ThermalBatteryJobService).collect()
                ThermalBatteryAlertManager.evaluateAndNotify(
                    context = this@ThermalBatteryJobService,
                    battery = battery,
                    settings = settings
                )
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
