package com.example.data.storage

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import com.example.model.StorageInfo
import com.example.model.StorageVolumeDetail
import com.example.util.FormatUtils
import java.io.File

class StorageInfoCollector(private val context: Context) {

    private data class CachedExternalVolumes(
        val volumes: List<StorageVolumeDetail>,
        val restrictionNote: String?,
        val collectedAtMillis: Long
    )

    @Volatile
    private var cachedExternal: CachedExternalVolumes? = null

    fun collect(refreshExternal: Boolean = true): StorageInfo {
        val dataDir = Environment.getDataDirectory()
        val (totalInternal, availInternal) = statPath(dataDir)
        val usedInternal = (totalInternal - availInternal).coerceAtLeast(0L)
        val percentInternal = FormatUtils.calculatePercentage(usedInternal, totalInternal)

        val now = System.currentTimeMillis()
        val currentCache = cachedExternal
        val shouldRefreshExternal = refreshExternal ||
            currentCache == null ||
            (now - currentCache.collectedAtMillis) >= EXTERNAL_CACHE_TTL_MS

        val externalSnapshot = if (shouldRefreshExternal) {
            enumerateExternalVolumes(now).also { cachedExternal = it }
        } else {
            currentCache
        }

        return StorageInfo(
            internalTotalBytes = totalInternal,
            internalUsedBytes = usedInternal,
            internalAvailableBytes = availInternal,
            internalUsagePercent = percentInternal,
            externalVolumes = externalSnapshot.volumes,
            restrictionNote = externalSnapshot.restrictionNote
        )
    }

    private fun enumerateExternalVolumes(nowMillis: Long): CachedExternalVolumes {
        val externalVolumes = mutableListOf<StorageVolumeDetail>()
        var restrictionNote: String? = null

        try {
            val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
            val volumes = storageManager?.storageVolumes.orEmpty()
            val externalDirs = context.getExternalFilesDirs(null).filterNotNull()

            for (volume in volumes) {
                if (volume.isPrimary) continue
                val description = volume.getDescription(context).orEmpty().ifBlank {
                    if (volume.isRemovable) "Removable Storage" else "Secondary Volume"
                }
                val dir: File? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    volume.directory
                } else {
                    val uuid = volume.uuid
                    externalDirs.firstOrNull { f -> uuid != null && f.absolutePath.contains(uuid) }
                }

                if (dir != null && dir.exists()) {
                    val (volTotal, volAvail) = statPath(dir)
                    val volUsed = (volTotal - volAvail).coerceAtLeast(0L)
                    val volPct = FormatUtils.calculatePercentage(volUsed, volTotal)
                    externalVolumes.add(
                        StorageVolumeDetail(
                            name = description,
                            path = dir.absolutePath,
                            totalBytes = volTotal,
                            usedBytes = volUsed,
                            availableBytes = volAvail,
                            usagePercent = volPct,
                            isRemovable = volume.isRemovable,
                            isEmulated = volume.isEmulated,
                            state = volume.state
                        )
                    )
                } else {
                    externalVolumes.add(
                        StorageVolumeDetail(
                            name = description,
                            path = null,
                            totalBytes = -1L,
                            usedBytes = -1L,
                            availableBytes = -1L,
                            usagePercent = 0,
                            isRemovable = volume.isRemovable,
                            isEmulated = volume.isEmulated,
                            state = volume.state
                        )
                    )
                    restrictionNote = "Some external volume paths require scoped directory access or are currently unmounted."
                }
            }
        } catch (_: Throwable) {
            restrictionNote = "External volume enumeration is restricted by Android storage policies."
        }

        return CachedExternalVolumes(
            volumes = externalVolumes,
            restrictionNote = restrictionNote,
            collectedAtMillis = nowMillis
        )
    }

    private companion object {
        private const val EXTERNAL_CACHE_TTL_MS = 15_000L
    }

    private fun statPath(path: File): Pair<Long, Long> {
        return try {
            val stat = StatFs(path.path)
            stat.totalBytes.coerceAtLeast(0L) to stat.availableBytes.coerceAtLeast(0L)
        } catch (_: Throwable) {
            0L to 0L
        }
    }
}
