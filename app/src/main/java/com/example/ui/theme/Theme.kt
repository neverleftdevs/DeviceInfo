package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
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
    val targetColorScheme = resolveDeviceInfoColorScheme(
        context = context,
        themeMode = themeMode,
        systemDark = systemDark,
        dynamicColor = dynamicColor
    )
    val targetStatusColors = when {
        isAmoled -> AmoledStatusColors
        darkTheme -> DarkStatusColors
        else -> LightStatusColors
    }

    val reducedMotion = rememberReducedMotionEnabled()
    val colorScheme = rememberAnimatedColorScheme(
        target = targetColorScheme,
        reducedMotion = reducedMotion
    )
    val statusColors = rememberAnimatedStatusColors(
        target = targetStatusColors,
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
        LocalIsAmoledTheme provides isAmoled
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
private fun rememberAnimatedColorScheme(
    target: ColorScheme,
    reducedMotion: Boolean
): ColorScheme {
    val spec: FiniteAnimationSpec<Color> = if (reducedMotion) {
        tween(durationMillis = 0)
    } else {
        tween(
            durationMillis = DeviceInfoMotion.DURATION_STANDARD_MS,
            easing = DeviceInfoMotion.StandardEasing
        )
    }

    @Composable
    fun anim(value: Color, label: String): Color {
        val state by animateColorAsState(targetValue = value, animationSpec = spec, label = label)
        return state
    }

    val background = anim(target.background, "theme_bg")
    val surface = anim(target.surface, "theme_surface")
    val surfaceContainerHighest = anim(target.surfaceContainerHighest, "theme_sc_highest")

    return target.copy(
        primary = anim(target.primary, "theme_primary"),
        onPrimary = anim(target.onPrimary, "theme_on_primary"),
        primaryContainer = anim(target.primaryContainer, "theme_primary_c"),
        onPrimaryContainer = anim(target.onPrimaryContainer, "theme_on_primary_c"),
        secondary = anim(target.secondary, "theme_secondary"),
        onSecondary = anim(target.onSecondary, "theme_on_secondary"),
        secondaryContainer = anim(target.secondaryContainer, "theme_secondary_c"),
        onSecondaryContainer = anim(target.onSecondaryContainer, "theme_on_secondary_c"),
        tertiary = anim(target.tertiary, "theme_tertiary"),
        onTertiary = anim(target.onTertiary, "theme_on_tertiary"),
        tertiaryContainer = anim(target.tertiaryContainer, "theme_tertiary_c"),
        onTertiaryContainer = anim(target.onTertiaryContainer, "theme_on_tertiary_c"),
        error = anim(target.error, "theme_error"),
        onError = anim(target.onError, "theme_on_error"),
        errorContainer = anim(target.errorContainer, "theme_error_c"),
        onErrorContainer = anim(target.onErrorContainer, "theme_on_error_c"),
        background = background,
        onBackground = anim(target.onBackground, "theme_on_bg"),
        surface = surface,
        onSurface = anim(target.onSurface, "theme_on_surface"),
        surfaceVariant = anim(target.surfaceVariant, "theme_surface_var"),
        onSurfaceVariant = anim(target.onSurfaceVariant, "theme_on_surface_var"),
        surfaceDim = background,
        surfaceBright = surfaceContainerHighest,
        surfaceContainerLowest = anim(target.surfaceContainerLowest, "theme_sc_lowest"),
        surfaceContainerLow = anim(target.surfaceContainerLow, "theme_sc_low"),
        surfaceContainer = anim(target.surfaceContainer, "theme_sc"),
        surfaceContainerHigh = anim(target.surfaceContainerHigh, "theme_sc_high"),
        surfaceContainerHighest = surfaceContainerHighest,
        outline = anim(target.outline, "theme_outline"),
        outlineVariant = anim(target.outlineVariant, "theme_outline_var"),
        inverseSurface = anim(target.inverseSurface, "theme_inv_surface"),
        inverseOnSurface = anim(target.inverseOnSurface, "theme_inv_on_surface"),
        inversePrimary = anim(target.inversePrimary, "theme_inv_primary"),
        surfaceTint = anim(target.surfaceTint, "theme_surface_tint")
    )
}

@Composable
private fun rememberAnimatedStatusColors(
    target: DiagnosticStatusColors,
    reducedMotion: Boolean
): DiagnosticStatusColors {
    val spec: FiniteAnimationSpec<Color> = if (reducedMotion) {
        tween(durationMillis = 0)
    } else {
        tween(
            durationMillis = DeviceInfoMotion.DURATION_STANDARD_MS,
            easing = DeviceInfoMotion.StandardEasing
        )
    }

    @Composable
    fun anim(value: Color, label: String): Color {
        val state by animateColorAsState(targetValue = value, animationSpec = spec, label = label)
        return state
    }

    return DiagnosticStatusColors(
        positive = anim(target.positive, "status_pos"),
        positiveContainer = anim(target.positiveContainer, "status_pos_c"),
        onPositiveContainer = anim(target.onPositiveContainer, "status_on_pos_c"),
        warning = anim(target.warning, "status_warn"),
        warningContainer = anim(target.warningContainer, "status_warn_c"),
        onWarningContainer = anim(target.onWarningContainer, "status_on_warn_c"),
        critical = anim(target.critical, "status_crit"),
        criticalContainer = anim(target.criticalContainer, "status_crit_c"),
        onCriticalContainer = anim(target.onCriticalContainer, "status_on_crit_c"),
        info = anim(target.info, "status_info"),
        infoContainer = anim(target.infoContainer, "status_info_c"),
        onInfoContainer = anim(target.onInfoContainer, "status_on_info_c"),
        neutral = anim(target.neutral, "status_neut"),
        neutralContainer = anim(target.neutralContainer, "status_neut_c"),
        onNeutralContainer = anim(target.onNeutralContainer, "status_on_neut_c")
    )
}
