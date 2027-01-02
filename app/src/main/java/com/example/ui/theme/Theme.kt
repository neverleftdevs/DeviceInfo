package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.database.ContentObserver
import android.os.Build
import androidx.core.graphics.drawable.toDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
val LocalBeszelChartColors = staticCompositionLocalOf { LightBeszelChartColors }
val LocalMidnightPalette = staticCompositionLocalOf { DarkMidnightPalette }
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

    val colorScheme = remember(context, themeMode, systemDark, dynamicColor) {
        resolveDeviceInfoColorScheme(
            context = context,
            themeMode = themeMode,
            systemDark = systemDark,
            dynamicColor = dynamicColor
        )
    }
    val statusColors = when {
        isAmoled -> AmoledStatusColors
        darkTheme -> DarkStatusColors
        else -> LightStatusColors
    }
    val chartColors = when {
        isAmoled -> AmoledBeszelChartColors
        darkTheme -> DarkBeszelChartColors
        else -> LightBeszelChartColors
    }
    val midnightPalette = when {
        isAmoled -> AmoledMidnightPalette
        darkTheme -> DarkMidnightPalette
        else -> LightMidnightPalette
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        val windowBgArgb = colorScheme.background.toArgb()
        LaunchedEffect(view, windowBgArgb, darkTheme) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.setBackgroundDrawable(windowBgArgb.toDrawable())
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalStatusColors provides statusColors,
        LocalBeszelChartColors provides chartColors,
        LocalMidnightPalette provides midnightPalette,
        LocalIsAmoledTheme provides isAmoled,
        LocalReducedMotionEnabled provides reducedMotion
    ) {
        @OptIn(ExperimentalMaterial3ExpressiveApi::class)
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = DeviceInfoShapes,
            typography = DeviceInfoTypography,
            content = content
        )
    }
}
