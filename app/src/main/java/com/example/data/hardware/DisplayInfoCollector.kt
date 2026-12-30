package com.example.data.hardware

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import com.example.model.DisplayInfo
import kotlin.math.hypot

class DisplayInfoCollector(private val context: Context) {

    @Volatile
    private var cachedStaticInfo: DisplayInfo? = null

    @Suppress("DEPRECATION")
    fun collect(forceRefresh: Boolean = false): DisplayInfo {
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)

        val cached = if (!forceRefresh) cachedStaticInfo else null
        if (cached != null) {
            val activeRefresh = display?.mode?.refreshRate ?: display?.refreshRate ?: cached.refreshRateHz
            return if (activeRefresh == cached.refreshRateHz) cached else cached.copy(refreshRateHz = activeRefresh)
        }

        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

        val metrics = DisplayMetrics()
        if (display != null) {
            display.getRealMetrics(metrics)
        } else {
            metrics.setTo(context.resources.displayMetrics)
        }

        val activeMode = display?.mode
        val widthPx = when {
            activeMode != null && activeMode.physicalWidth > 0 -> activeMode.physicalWidth
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && windowManager != null ->
                windowManager.maximumWindowMetrics.bounds.width()
            else -> metrics.widthPixels
        }
        val heightPx = when {
            activeMode != null && activeMode.physicalHeight > 0 -> activeMode.physicalHeight
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && windowManager != null ->
                windowManager.maximumWindowMetrics.bounds.height()
            else -> metrics.heightPixels
        }

        val refreshRate = activeMode?.refreshRate ?: display?.refreshRate ?: 60f
        val supportedRates = display?.supportedModes
            ?.map { it.refreshRate }
            ?.distinctBy { kotlin.math.round(it * 10f) }
            ?.sorted()
            .orEmpty()

        val densityDpi = metrics.densityDpi
        val densityBucket = when {
            densityDpi <= DisplayMetrics.DENSITY_LOW -> "ldpi"
            densityDpi <= DisplayMetrics.DENSITY_MEDIUM -> "mdpi"
            densityDpi <= DisplayMetrics.DENSITY_HIGH -> "hdpi"
            densityDpi <= DisplayMetrics.DENSITY_XHIGH -> "xhdpi"
            densityDpi <= DisplayMetrics.DENSITY_XXHIGH -> "xxhdpi"
            densityDpi <= DisplayMetrics.DENSITY_XXXHIGH -> "xxxhdpi"
            else -> "${densityDpi}dpi"
        }

        val diagonalInches = if (metrics.xdpi > 50f && metrics.ydpi > 50f) {
            val wInches = widthPx / metrics.xdpi.toDouble()
            val hInches = heightPx / metrics.ydpi.toDouble()
            val diag = hypot(wInches, hInches)
            if (diag in 1.5..40.0) diag else null
        } else null

        val hdrTypes = mutableListOf<String>()
        val hdrSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            display?.isHdr == true
        } else {
            false
        }
        val hdrCapabilities = display?.hdrCapabilities
        if (hdrCapabilities != null) {
            val supportedTypes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                display.mode.supportedHdrTypes
            } else {
                hdrCapabilities.supportedHdrTypes
            }
            supportedTypes.forEach { type ->
                when (type) {
                    Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> hdrTypes.add("Dolby Vision")
                    Display.HdrCapabilities.HDR_TYPE_HDR10 -> hdrTypes.add("HDR10")
                    Display.HdrCapabilities.HDR_TYPE_HLG -> hdrTypes.add("HLG")
                    Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> hdrTypes.add("HDR10+")
                    else -> hdrTypes.add("HDR Type $type")
                }
            }
        }

        val wideColorGamut = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.resources.configuration.isScreenWideColorGamut
        } else {
            false
        }
        val cutoutPresent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            display?.cutout != null
        } else false
        val arrSupported = if (Build.VERSION.SDK_INT >= 36 && display != null) {
            try {
                val method = Display::class.java.getMethod("hasArrSupport")
                method.invoke(display) as? Boolean
            } catch (_: Throwable) {
                null
            }
        } else null

        return DisplayInfo(
            resolutionPx = "$widthPx × $heightPx",
            widthPx = widthPx,
            heightPx = heightPx,
            densityDpi = densityDpi,
            densityBucket = densityBucket,
            refreshRateHz = refreshRate,
            supportedRefreshRates = supportedRates,
            xdpi = metrics.xdpi,
            ydpi = metrics.ydpi,
            diagonalInches = diagonalInches,
            hdrCapabilities = hdrTypes.distinct(),
            hdrSupported = hdrSupported || hdrTypes.isNotEmpty(),
            wideColorGamut = wideColorGamut,
            cutoutPresent = cutoutPresent,
            arrSupported = arrSupported
        ).also { cachedStaticInfo = it }
    }
}
