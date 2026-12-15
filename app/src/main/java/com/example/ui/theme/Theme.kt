package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.database.ContentObserver
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark
)

private val AmoledColorScheme = darkColorScheme(
    primary = PrimaryAmoled,
    onPrimary = OnPrimaryAmoled,
    primaryContainer = PrimaryContainerAmoled,
    onPrimaryContainer = OnPrimaryContainerAmoled,
    secondary = SecondaryAmoled,
    onSecondary = OnSecondaryAmoled,
    secondaryContainer = SecondaryContainerAmoled,
    onSecondaryContainer = OnSecondaryContainerAmoled,
    tertiary = TertiaryAmoled,
    onTertiary = OnTertiaryAmoled,
    tertiaryContainer = TertiaryContainerAmoled,
    onTertiaryContainer = OnTertiaryContainerAmoled,
    error = ErrorAmoled,
    onError = OnErrorAmoled,
    errorContainer = ErrorContainerAmoled,
    onErrorContainer = OnErrorContainerAmoled,
    background = BackgroundAmoled,
    onBackground = OnBackgroundAmoled,
    surface = SurfaceAmoled,
    onSurface = OnSurfaceAmoled,
    surfaceVariant = SurfaceVariantAmoled,
    onSurfaceVariant = OnSurfaceVariantAmoled,
    surfaceDim = BackgroundAmoled,
    surfaceBright = SurfaceContainerHighestAmoled,
    outline = OutlineAmoled,
    outlineVariant = OutlineVariantAmoled,
    surfaceContainerLowest = SurfaceContainerLowestAmoled,
    surfaceContainerLow = SurfaceContainerLowAmoled,
    surfaceContainer = SurfaceContainerAmoled,
    surfaceContainerHigh = SurfaceContainerHighAmoled,
    surfaceContainerHighest = SurfaceContainerHighestAmoled,
    inverseSurface = InverseSurfaceAmoled,
    inverseOnSurface = InverseOnSurfaceAmoled,
    inversePrimary = InversePrimaryAmoled,
    scrim = Color.Black
)

internal fun ColorScheme.toAmoledColorScheme(): ColorScheme = copy(
    background = BackgroundAmoled,
    onBackground = OnBackgroundAmoled,
    surface = SurfaceAmoled,
    onSurface = OnSurfaceAmoled,
    surfaceVariant = SurfaceVariantAmoled,
    onSurfaceVariant = OnSurfaceVariantAmoled,
    surfaceDim = BackgroundAmoled,
    surfaceBright = SurfaceContainerHighestAmoled,
    surfaceContainerLowest = SurfaceContainerLowestAmoled,
    surfaceContainerLow = SurfaceContainerLowAmoled,
    surfaceContainer = SurfaceContainerAmoled,
    surfaceContainerHigh = SurfaceContainerHighAmoled,
    surfaceContainerHighest = SurfaceContainerHighestAmoled,
    outline = OutlineAmoled,
    outlineVariant = OutlineVariantAmoled,
    inverseSurface = InverseSurfaceAmoled,
    inverseOnSurface = InverseOnSurfaceAmoled,
    scrim = Color.Black
)

internal fun resolveDeviceInfoColorScheme(
    context: Context,
    themeMode: ThemeMode,
    systemDark: Boolean,
    dynamicColor: Boolean
): ColorScheme {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val isAmoled = themeMode == ThemeMode.AMOLED
    val supportsDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    return when {
        isAmoled && supportsDynamic -> dynamicDarkColorScheme(context).toAmoledColorScheme()
        isAmoled -> AmoledColorScheme
        supportsDynamic -> if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        isDark -> DarkColorScheme
        else -> LightColorScheme
    }
}

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }
val LocalIsAmoledTheme = staticCompositionLocalOf { false }

@Composable
fun DeviceInfoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val isAmoled = themeMode == ThemeMode.AMOLED

    val context = LocalContext.current
    var reducedMotion by remember(context) {
        mutableStateOf(readReducedMotionFromSettings(context))
    }
    DisposableEffect(context) {
        val resolver = context.contentResolver
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reducedMotion = readReducedMotionFromSettings(context)
            }
        }
        runCatching {
            resolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observer
            )
        }
        onDispose {
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }

    val targetColorScheme = remember(context, themeMode, systemDark, dynamicColor) {
        resolveDeviceInfoColorScheme(
            context = context,
            themeMode = themeMode,
            systemDark = systemDark,
            dynamicColor = dynamicColor
        )
    }
    val targetStatusColors = when {
        isAmoled -> AmoledStatusColors
        darkTheme -> DarkStatusColors
        else -> LightStatusColors
    }

    val (colorScheme, statusColors) = rememberAnimatedThemePalette(
        targetColorScheme = targetColorScheme,
        targetStatusColors = targetStatusColors,
        reducedMotion = reducedMotion
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        val windowBgArgb = targetColorScheme.background.toArgb()
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.setBackgroundDrawable(ColorDrawable(windowBgArgb))
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalStatusColors provides statusColors,
        LocalIsAmoledTheme provides isAmoled,
        LocalReducedMotionEnabled provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DeviceInfoTypography,
            shapes = DeviceInfoShapes,
            content = content
        )
    }
}

@Composable
private fun rememberAnimatedThemePalette(
    targetColorScheme: ColorScheme,
    targetStatusColors: DiagnosticStatusColors,
    reducedMotion: Boolean
): Pair<ColorScheme, DiagnosticStatusColors> {
    var fromColorScheme by remember { mutableStateOf(targetColorScheme) }
    var fromStatusColors by remember { mutableStateOf(targetStatusColors) }
    var settledColorScheme by remember { mutableStateOf(targetColorScheme) }
    var settledStatusColors by remember { mutableStateOf(targetStatusColors) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(targetColorScheme, targetStatusColors, reducedMotion) {
        if (settledColorScheme === targetColorScheme && settledStatusColors == targetStatusColors) {
            return@LaunchedEffect
        }
        if (reducedMotion) {
            fromColorScheme = targetColorScheme
            fromStatusColors = targetStatusColors
            settledColorScheme = targetColorScheme
            settledStatusColors = targetStatusColors
            progress.snapTo(1f)
        } else {
            val currentT = progress.value
            fromColorScheme = if (currentT >= 1f) {
                settledColorScheme
            } else {
                lerpColorScheme(fromColorScheme, settledColorScheme, currentT)
            }
            fromStatusColors = if (currentT >= 1f) {
                settledStatusColors
            } else {
                lerpStatusColors(fromStatusColors, settledStatusColors, currentT)
            }
            settledColorScheme = targetColorScheme
            settledStatusColors = targetStatusColors
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = DeviceInfoMotion.DURATION_STANDARD_MS,
                    easing = DeviceInfoMotion.StandardEasing
                )
            )
            fromColorScheme = targetColorScheme
            fromStatusColors = targetStatusColors
        }
    }

    val fraction = progress.value
    if (reducedMotion || fraction >= 1f || (fromColorScheme === targetColorScheme && fromStatusColors == targetStatusColors)) {
        return targetColorScheme to targetStatusColors
    }
    return lerpColorScheme(fromColorScheme, targetColorScheme, fraction) to
        lerpStatusColors(fromStatusColors, targetStatusColors, fraction)
}

private fun lerpColorScheme(
    start: ColorScheme,
    stop: ColorScheme,
    fraction: Float
): ColorScheme {
    val background = lerp(start.background, stop.background, fraction)
    val surface = lerp(start.surface, stop.surface, fraction)
    val surfaceContainerHighest = lerp(start.surfaceContainerHighest, stop.surfaceContainerHighest, fraction)
    return stop.copy(
        primary = lerp(start.primary, stop.primary, fraction),
        onPrimary = lerp(start.onPrimary, stop.onPrimary, fraction),
        primaryContainer = lerp(start.primaryContainer, stop.primaryContainer, fraction),
        onPrimaryContainer = lerp(start.onPrimaryContainer, stop.onPrimaryContainer, fraction),
        secondary = lerp(start.secondary, stop.secondary, fraction),
        onSecondary = lerp(start.onSecondary, stop.onSecondary, fraction),
        secondaryContainer = lerp(start.secondaryContainer, stop.secondaryContainer, fraction),
        onSecondaryContainer = lerp(start.onSecondaryContainer, stop.onSecondaryContainer, fraction),
        tertiary = lerp(start.tertiary, stop.tertiary, fraction),
        onTertiary = lerp(start.onTertiary, stop.onTertiary, fraction),
        tertiaryContainer = lerp(start.tertiaryContainer, stop.tertiaryContainer, fraction),
        onTertiaryContainer = lerp(start.onTertiaryContainer, stop.onTertiaryContainer, fraction),
        error = lerp(start.error, stop.error, fraction),
        onError = lerp(start.onError, stop.onError, fraction),
        errorContainer = lerp(start.errorContainer, stop.errorContainer, fraction),
        onErrorContainer = lerp(start.onErrorContainer, stop.onErrorContainer, fraction),
        background = background,
        onBackground = lerp(start.onBackground, stop.onBackground, fraction),
        surface = surface,
        onSurface = lerp(start.onSurface, stop.onSurface, fraction),
        surfaceVariant = lerp(start.surfaceVariant, stop.surfaceVariant, fraction),
        onSurfaceVariant = lerp(start.onSurfaceVariant, stop.onSurfaceVariant, fraction),
        surfaceDim = background,
        surfaceBright = surfaceContainerHighest,
        surfaceContainerLowest = lerp(start.surfaceContainerLowest, stop.surfaceContainerLowest, fraction),
        surfaceContainerLow = lerp(start.surfaceContainerLow, stop.surfaceContainerLow, fraction),
        surfaceContainer = lerp(start.surfaceContainer, stop.surfaceContainer, fraction),
        surfaceContainerHigh = lerp(start.surfaceContainerHigh, stop.surfaceContainerHigh, fraction),
        surfaceContainerHighest = surfaceContainerHighest,
        outline = lerp(start.outline, stop.outline, fraction),
        outlineVariant = lerp(start.outlineVariant, stop.outlineVariant, fraction),
        inverseSurface = lerp(start.inverseSurface, stop.inverseSurface, fraction),
        inverseOnSurface = lerp(start.inverseOnSurface, stop.inverseOnSurface, fraction),
        inversePrimary = lerp(start.inversePrimary, stop.inversePrimary, fraction),
        surfaceTint = lerp(start.surfaceTint, stop.surfaceTint, fraction)
    )
}

private fun lerpStatusColors(
    start: DiagnosticStatusColors,
    stop: DiagnosticStatusColors,
    fraction: Float
): DiagnosticStatusColors = DiagnosticStatusColors(
    positive = lerp(start.positive, stop.positive, fraction),
    positiveContainer = lerp(start.positiveContainer, stop.positiveContainer, fraction),
    onPositiveContainer = lerp(start.onPositiveContainer, stop.onPositiveContainer, fraction),
    warning = lerp(start.warning, stop.warning, fraction),
    warningContainer = lerp(start.warningContainer, stop.warningContainer, fraction),
    onWarningContainer = lerp(start.onWarningContainer, stop.onWarningContainer, fraction),
    critical = lerp(start.critical, stop.critical, fraction),
    criticalContainer = lerp(start.criticalContainer, stop.criticalContainer, fraction),
    onCriticalContainer = lerp(start.onCriticalContainer, stop.onCriticalContainer, fraction),
    info = lerp(start.info, stop.info, fraction),
    infoContainer = lerp(start.infoContainer, stop.infoContainer, fraction),
    onInfoContainer = lerp(start.onInfoContainer, stop.onInfoContainer, fraction),
    neutral = lerp(start.neutral, stop.neutral, fraction),
    neutralContainer = lerp(start.neutralContainer, stop.neutralContainer, fraction),
    onNeutralContainer = lerp(start.onNeutralContainer, stop.onNeutralContainer, fraction)
)
