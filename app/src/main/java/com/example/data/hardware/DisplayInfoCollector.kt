package com.example.data.hardware

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import com.example.model.DisplayInfo
import kotlin.math.hypot

class DisplayInfoCollector(
    private val context: Context,
    private val stableDensityDpiProvider: () -> Int = { DisplayMetrics.DENSITY_DEVICE_STABLE }
) {

    @Volatile
    private var cachedStaticInfo: DisplayInfo? = null

    @Suppress("DEPRECATION")
    fun collect(forceRefresh: Boolean = false): DisplayInfo {
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

        val metrics = DisplayMetrics()
        if (display != null) {
            display.getRealMetrics(metrics)
        } else {
            metrics.setTo(context.resources.displayMetrics)
        }

        val activeMode = display?.mode
        val currentWidthPx = when {
            display != null && metrics.widthPixels > 0 -> metrics.widthPixels
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && windowManager != null ->
                runCatching { windowManager.maximumWindowMetrics.bounds.width() }
                    .getOrDefault(metrics.widthPixels)
            else -> metrics.widthPixels
        }
        val currentHeightPx = when {
            display != null && metrics.heightPixels > 0 -> metrics.heightPixels
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && windowManager != null ->
                runCatching { windowManager.maximumWindowMetrics.bounds.height() }
                    .getOrDefault(metrics.heightPixels)
            else -> metrics.heightPixels
        }

        val rawNativeWidth = activeMode?.physicalWidth?.takeIf { it > 0 } ?: currentWidthPx
        val rawNativeHeight = activeMode?.physicalHeight?.takeIf { it > 0 } ?: currentHeightPx
        val currentIsLandscape = currentWidthPx > currentHeightPx
        val nativeIsLandscape = rawNativeWidth > rawNativeHeight
        val (nativeWidthPx, nativeHeightPx) = if (
            currentWidthPx > 0 && currentHeightPx > 0 &&
            rawNativeWidth > 0 && rawNativeHeight > 0 &&
            currentWidthPx != currentHeightPx &&
            rawNativeWidth != rawNativeHeight &&
            currentIsLandscape != nativeIsLandscape
        ) {
            rawNativeHeight to rawNativeWidth
        } else {
            rawNativeWidth to rawNativeHeight
        }

        val currentMinor = minOf(currentWidthPx, currentHeightPx)
        val currentMajor = maxOf(currentWidthPx, currentHeightPx)
        val nativeMinor = minOf(nativeWidthPx, nativeHeightPx)
        val nativeMajor = maxOf(nativeWidthPx, nativeHeightPx)
        val isResolutionOverridden = currentWidthPx > 0 && currentHeightPx > 0 &&
            nativeMinor > 0 && nativeMajor > 0 &&
            (currentMinor != nativeMinor || currentMajor != nativeMajor)

        val currentDensityDpi = metrics.densityDpi
        val nativeDensityDpi = runCatching { stableDensityDpiProvider() }
            .getOrDefault(0)
            .takeIf { it > 0 }
            ?: currentDensityDpi.takeIf { it > 0 }
        val isDensityOverridden = nativeDensityDpi != null &&
            currentDensityDpi > 0 &&
            nativeDensityDpi != currentDensityDpi

        val refreshRate = activeMode?.refreshRate ?: display?.refreshRate ?: 60f

        val cached = if (!forceRefresh) cachedStaticInfo else null
        if (cached != null &&
            cached.widthPx == currentWidthPx &&
            cached.heightPx == currentHeightPx &&
            cached.nativeWidthPx == nativeWidthPx &&
            cached.nativeHeightPx == nativeHeightPx &&
            cached.densityDpi == currentDensityDpi &&
            cached.nativeDensityDpi == nativeDensityDpi
        ) {
            return if (refreshRate == cached.refreshRateHz) cached else cached.copy(refreshRateHz = refreshRate)
        }

        val supportedRates = display?.supportedModes
            ?.map { it.refreshRate }
            ?.distinctBy { kotlin.math.round(it * 10f) }
            ?.sorted()
            .orEmpty()

        val densityBucket = densityBucketFor(currentDensityDpi)
        val nativeDensityBucket = nativeDensityDpi?.let(::densityBucketFor)

        val diagonalWidthPx = if (nativeWidthPx > 0) nativeWidthPx else currentWidthPx
        val diagonalHeightPx = if (nativeHeightPx > 0) nativeHeightPx else currentHeightPx
        val diagonalInches = if (metrics.xdpi > 50f && metrics.ydpi > 50f) {
            val wInches = diagonalWidthPx / metrics.xdpi.toDouble()
            val hInches = diagonalHeightPx / metrics.ydpi.toDouble()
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

        val currentResolutionStr = "$currentWidthPx × $currentHeightPx"
        val nativeResolutionStr = if (nativeWidthPx > 0 && nativeHeightPx > 0) {
            "$nativeWidthPx × $nativeHeightPx"
        } else {
            null
        }

        return DisplayInfo(
            resolutionPx = currentResolutionStr,
            widthPx = currentWidthPx,
            heightPx = currentHeightPx,
            densityDpi = currentDensityDpi,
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
            arrSupported = arrSupported,
            nativeResolutionPx = nativeResolutionStr,
            nativeWidthPx = nativeWidthPx,
            nativeHeightPx = nativeHeightPx,
            isResolutionOverridden = isResolutionOverridden,
            nativeDensityDpi = nativeDensityDpi,
            nativeDensityBucket = nativeDensityBucket,
            isDensityOverridden = isDensityOverridden
        ).also { cachedStaticInfo = it }
    }

    internal companion object {
        fun densityBucketFor(densityDpi: Int): String = when {
            densityDpi <= DisplayMetrics.DENSITY_LOW -> "ldpi"
            densityDpi <= DisplayMetrics.DENSITY_MEDIUM -> "mdpi"
            densityDpi <= DisplayMetrics.DENSITY_HIGH -> "hdpi"
            densityDpi <= DisplayMetrics.DENSITY_XHIGH -> "xhdpi"
            densityDpi <= DisplayMetrics.DENSITY_XXHIGH -> "xxhdpi"
            densityDpi <= DisplayMetrics.DENSITY_XXXHIGH -> "xxxhdpi"
            else -> "${densityDpi}dpi"
        }
    }
}
