package com.example.util

import android.os.Build
import java.util.concurrent.TimeUnit

/**
 * API 24-compatible helpers for timed [Process] waits and forced termination.
 * Avoids `NoSuchMethodError` on Android 7.0/7.1 where `Process.waitFor(long, TimeUnit)`
 * and `Process.destroyForcibly()` are unavailable.
 */
object ProcessUtils {

    fun waitForCompat(process: Process, timeout: Long, unit: TimeUnit): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return process.waitFor(timeout, unit)
        }
        val deadlineNanos = System.nanoTime() + unit.toNanos(timeout)
        while (true) {
            try {
                process.exitValue()
                return true
            } catch (_: IllegalThreadStateException) {
                val remainingNanos = deadlineNanos - System.nanoTime()
                if (remainingNanos <= 0L) {
                    return false
                }
                val sleepMillis = TimeUnit.NANOSECONDS.toMillis(remainingNanos).coerceIn(1L, 50L)
                Thread.sleep(sleepMillis)
            }
        }
    }

    fun destroyForciblyCompat(process: Process) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            process.destroyForcibly()
        } else {
            process.destroy()
        }
    }
}
