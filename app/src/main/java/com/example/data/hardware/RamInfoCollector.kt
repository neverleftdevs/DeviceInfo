package com.example.data.hardware

import android.app.ActivityManager
import android.content.Context
import com.example.model.RamInfo
import com.example.util.FormatUtils

class RamInfoCollector(private val context: Context) {

    fun collect(): RamInfo {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memoryInfo)

        val total = memoryInfo.totalMem.coerceAtLeast(0L)
        val avail = memoryInfo.availMem.coerceAtLeast(0L)
        val used = (total - avail).coerceAtLeast(0L)
        val percent = FormatUtils.calculatePercentage(used, total)

        return RamInfo(
            totalBytes = total,
            availableBytes = avail,
            usedBytes = used,
            usagePercent = percent,
            lowMemory = memoryInfo.lowMemory,
            thresholdBytes = memoryInfo.threshold
        )
    }
}
