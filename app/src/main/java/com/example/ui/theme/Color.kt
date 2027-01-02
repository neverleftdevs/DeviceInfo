package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light palette (kept clean & accessible)
val PrimaryLight = Color(0xFF4B56F0)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFE8EAFF)
val OnPrimaryContainerLight = Color(0xFF1A1F6B)

val SecondaryLight = Color(0xFF60A5FA)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFEBF4FF)
val OnSecondaryContainerLight = Color(0xFF15387D)

val TertiaryLight = Color(0xFF4ADE80)
val OnTertiaryLight = Color(0xFF052B1D)
val TertiaryContainerLight = Color(0xFFE7F7EF)
val OnTertiaryContainerLight = Color(0xFF0E4D38)

val ErrorLight = Color(0xFFF472B6)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFDECEC)
val OnErrorContainerLight = Color(0xFF7A1212)

val BackgroundLight = Color(0xFFF5F6FA)
val OnBackgroundLight = Color(0xFF121226)
val SurfaceLight = Color(0xFFF5F6FA)
val OnSurfaceLight = Color(0xFF121226)
val SurfaceVariantLight = Color(0xFFEAEBF5)
val OnSurfaceVariantLight = Color(0xFF5A5B7A)
val OutlineLight = Color(0xFF8B8CA8)
val OutlineVariantLight = Color(0xFFD6D7E8)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFFFFFFF)
val SurfaceContainerLight = Color(0xFFF0F1FA)
val SurfaceContainerHighLight = Color(0xFFE8E9F5)
val SurfaceContainerHighestLight = Color(0xFFDFE0F0)

// Dark: Deep Midnight Indigo/Navy matching the reference screenshots
val PrimaryDark = Color(0xFF8B93FF)
val OnPrimaryDark = Color(0xFF0D0B21)
val PrimaryContainerDark = Color(0xFF282756)
val OnPrimaryContainerDark = Color(0xFFFFFFFF)

val SecondaryDark = Color(0xFF60A5FA)
val OnSecondaryDark = Color(0xFF0A1936)
val SecondaryContainerDark = Color(0xFF1E294E)
val OnSecondaryContainerDark = Color(0xFFD6E4FF)

val TertiaryDark = Color(0xFF4ADE80)
val OnTertiaryDark = Color(0xFF052B1D)
val TertiaryContainerDark = Color(0xFF163829)
val OnTertiaryContainerDark = Color(0xFFC9F5E3)

val ErrorDark = Color(0xFFF472B6)
val OnErrorDark = Color(0xFF2B0A1A)
val ErrorContainerDark = Color(0xFF3B1628)
val OnErrorContainerDark = Color(0xFFFCDADA)

val BackgroundDark = Color(0xFF0D0B21)
val OnBackgroundDark = Color(0xFFFFFFFF)
val SurfaceDark = Color(0xFF0D0B21)
val OnSurfaceDark = Color(0xFFFFFFFF)
val SurfaceVariantDark = Color(0xFF23224A)
val OnSurfaceVariantDark = Color(0xFFA5A6C8)
val OutlineDark = Color(0xFF3D3C6B)
val OutlineVariantDark = Color(0xFF26254E)
val SurfaceContainerLowestDark = Color(0xFF0A091A)
val SurfaceContainerLowDark = Color(0xFF1A193B)
val SurfaceContainerDark = Color(0xFF1F1E44)
val SurfaceContainerHighDark = Color(0xFF25244E)
val SurfaceContainerHighestDark = Color(0xFF2E2D5E)

@Immutable
data class DiagnosticStatusColors(
    val positive: Color,
    val positiveContainer: Color,
    val onPositiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val critical: Color,
    val criticalContainer: Color,
    val onCriticalContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val neutral: Color,
    val neutralContainer: Color,
    val onNeutralContainer: Color
)

@Immutable
data class BeszelChartColors(
    val chart1: Color, // Lavender-Indigo (CPU / Clock)
    val chart2: Color, // Green (Battery / Android)
    val chart3: Color, // Blue (Download / Storage)
    val chart4: Color, // Amber (Warning / Thermal)
    val chart5: Color, // Rose-Pink (Upload / Memory)
    val meterGood: Color,
    val meterWarn: Color,
    val meterCrit: Color,
    val tableHeader: Color,
    val gridLine: Color,
    val logoGradientStart: Color = Color(0xFF4B56F0),
    val logoGradientEnd: Color = Color(0xFF8B93FF)
)

val LightBeszelChartColors = BeszelChartColors(
    chart1 = Color(0xFF4B56F0),
    chart2 = Color(0xFF2EB88A),
    chart3 = Color(0xFF3B82F6),
    chart4 = Color(0xFFF59E0B),
    chart5 = Color(0xFFEC4899),
    meterGood = Color(0xFF22C55E),
    meterWarn = Color(0xFFF59E0B),
    meterCrit = Color(0xFFEF4444),
    tableHeader = Color(0xFFF0F1FA),
    gridLine = Color(0xFFE0E1F0)
)

val DarkBeszelChartColors = BeszelChartColors(
    chart1 = Color(0xFF8B93FF),
    chart2 = Color(0xFF4ADE80),
    chart3 = Color(0xFF60A5FA),
    chart4 = Color(0xFFFBBF24),
    chart5 = Color(0xFFF472B6),
    meterGood = Color(0xFF4ADE80),
    meterWarn = Color(0xFFFBBF24),
    meterCrit = Color(0xFFF472B6),
    tableHeader = Color(0xFF1F1E44),
    gridLine = Color(0xFF26254E)
)

val AmoledBeszelChartColors = BeszelChartColors(
    chart1 = Color(0xFF8B93FF),
    chart2 = Color(0xFF4ADE80),
    chart3 = Color(0xFF60A5FA),
    chart4 = Color(0xFFFBBF24),
    chart5 = Color(0xFFF472B6),
    meterGood = Color(0xFF4ADE80),
    meterWarn = Color(0xFFFBBF24),
    meterCrit = Color(0xFFFF8A8A),
    tableHeader = Color(0xFF0A0B0D),
    gridLine = Color(0xFF25272B)
)

val LightStatusColors = DiagnosticStatusColors(
    positive = Color(0xFF16A34A),
    positiveContainer = Color(0xFFEBF7EF),
    onPositiveContainer = Color(0xFF134E27),
    warning = Color(0xFFD97706),
    warningContainer = Color(0xFFFEF6DC),
    onWarningContainer = Color(0xFF713F12),
    critical = Color(0xFFDC2626),
    criticalContainer = Color(0xFFFDECEC),
    onCriticalContainer = Color(0xFF7A1212),
    info = Color(0xFF4B56F0),
    infoContainer = Color(0xFFE8EAFF),
    onInfoContainer = Color(0xFF1A1F6B),
    neutral = Color(0xFF5A5B7A),
    neutralContainer = Color(0xFFEAEBF5),
    onNeutralContainer = Color(0xFF121226)
)

val DarkStatusColors = DiagnosticStatusColors(
    positive = Color(0xFF4ADE80),
    positiveContainer = Color(0xFF163829),
    onPositiveContainer = Color(0xFFC9F5E3),
    warning = Color(0xFFFBBF24),
    warningContainer = Color(0xFF33290E),
    onWarningContainer = Color(0xFFFDF0B8),
    critical = Color(0xFFF472B6),
    criticalContainer = Color(0xFF3B1628),
    onCriticalContainer = Color(0xFFFECACA),
    info = Color(0xFF8B93FF),
    infoContainer = Color(0xFF25244E),
    onInfoContainer = Color(0xFFE0E2FF),
    neutral = Color(0xFFA5A6C8),
    neutralContainer = Color(0xFF23224A),
    onNeutralContainer = Color(0xFFFFFFFF)
)

// Pure-Black AMOLED Theme Tokens (preserves high WCAG contrast for AmoledThemeTest)
val PrimaryAmoled = Color(0xFFF4F5F6)
val OnPrimaryAmoled = Color(0xFF000000)
val PrimaryContainerAmoled = Color(0xFF1D2025)
val OnPrimaryContainerAmoled = Color(0xFFF7F7F8)

val SecondaryAmoled = Color(0xFF5C8FF0)
val OnSecondaryAmoled = Color(0xFF000000)
val SecondaryContainerAmoled = Color(0xFF16181C)
val OnSecondaryContainerAmoled = Color(0xFFF7F7F8)

val TertiaryAmoled = Color(0xFF47C772)
val OnTertiaryAmoled = Color(0xFF000000)
val TertiaryContainerAmoled = Color(0xFF0E2418)
val OnTertiaryContainerAmoled = Color(0xFFBDF2CE)

val ErrorAmoled = Color(0xFFFF8A8A)
val OnErrorAmoled = Color(0xFF000000)
val ErrorContainerAmoled = Color(0xFF2E1010)
val OnErrorContainerAmoled = Color(0xFFFECACA)

val BackgroundAmoled = Color(0xFF000000)
val OnBackgroundAmoled = Color(0xFFF7F7F8)
val SurfaceAmoled = Color(0xFF000000)
val OnSurfaceAmoled = Color(0xFFF7F7F8)
val SurfaceVariantAmoled = Color(0xFF16181C)
val OnSurfaceVariantAmoled = Color(0xFFB0B3B8)
val OutlineAmoled = Color(0xFF90949E)
val OutlineVariantAmoled = Color(0xFF25272B)
val SurfaceContainerLowestAmoled = Color(0xFF000000)
val SurfaceContainerLowAmoled = Color(0xFF0A0B0D)
val SurfaceContainerAmoled = Color(0xFF101215)
val SurfaceContainerHighAmoled = Color(0xFF16181C)
val SurfaceContainerHighestAmoled = Color(0xFF1D2025)
val InverseSurfaceAmoled = Color(0xFFF4F5F6)
val InverseOnSurfaceAmoled = Color(0xFF161719)
val InversePrimaryAmoled = Color(0xFF18181B)

@Immutable
data class MidnightPalette(
    val canvas: Color,
    val card: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val navBar: Color,
    val navBorder: Color,
    val navPillActive: Color,
    val navPillOnActive: Color,
    val navIconIdle: Color,
    val ink: Color,
    val inkMuted: Color,
    val divider: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val lavender: Color,
    val blue: Color,
    val pink: Color,
    val green: Color,
    val amber: Color,
    val chassis: Color,
    val chassisLight: Color,
    val isDark: Boolean
)

val LightMidnightPalette = MidnightPalette(
    canvas = Color(0xFFF4F5FC),
    card = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFECEEFE),
    cardBorder = Color(0xFFE0E2F2),
    navBar = Color(0xFFFFFFFF),
    navBorder = Color(0xFFDDE0F0),
    navPillActive = Color(0xFF4B56F0),
    navPillOnActive = Color(0xFFFFFFFF),
    navIconIdle = Color(0xFF5B5E82),
    ink = Color(0xFF10112A),
    inkMuted = Color(0xFF5B5E82),
    divider = Color(0x1410112A),
    heroStart = Color(0xFF5965FF),
    heroMid = Color(0xFF424CE0),
    heroEnd = Color(0xFF3438B0),
    lavender = Color(0xFF4B56F0),
    blue = Color(0xFF2563EB),
    pink = Color(0xFFDB447A),
    green = Color(0xFF16A34A),
    amber = Color(0xFFD97706),
    chassis = Color(0xFFDCE0F5),
    chassisLight = Color(0xFFC5CBE8),
    isDark = false
)

val DarkMidnightPalette = MidnightPalette(
    canvas = Color(0xFF0D0B21),
    card = Color(0xFF19183A),
    cardElevated = Color(0xFF22214B),
    cardBorder = Color(0x14FFFFFF),
    navBar = Color(0xFF1E1D46),
    navBorder = Color(0x18FFFFFF),
    navPillActive = Color(0xFF939BFF),
    navPillOnActive = Color(0xFF0E0C24),
    navIconIdle = Color(0xFFC8CAE8),
    ink = Color(0xFFFFFFFF),
    inkMuted = Color(0xFFA3A5C9),
    divider = Color(0x12FFFFFF),
    heroStart = Color(0xFF5965FF),
    heroMid = Color(0xFF424CE0),
    heroEnd = Color(0xFF3438B0),
    lavender = Color(0xFF939BFF),
    blue = Color(0xFF60A5FA),
    pink = Color(0xFFF4729B),
    green = Color(0xFF4ADE80),
    amber = Color(0xFFFBBF24),
    chassis = Color(0xFF2B2A5A),
    chassisLight = Color(0xFF3E3D72),
    isDark = true
)

val AmoledMidnightPalette = MidnightPalette(
    canvas = Color(0xFF000000),
    card = Color(0xFF0F0F18),
    cardElevated = Color(0xFF181826),
    cardBorder = Color(0xFF25272B),
    navBar = Color(0xFF141420),
    navBorder = Color(0xFF2B2D36),
    navPillActive = Color(0xFF939BFF),
    navPillOnActive = Color(0xFF000000),
    navIconIdle = Color(0xFFC8CAE8),
    ink = Color(0xFFFFFFFF),
    inkMuted = Color(0xFFB0B3C6),
    divider = Color(0x1AFFFFFF),
    heroStart = Color(0xFF4B56F0),
    heroMid = Color(0xFF3942B8),
    heroEnd = Color(0xFF252882),
    lavender = Color(0xFF939BFF),
    blue = Color(0xFF60A5FA),
    pink = Color(0xFFF4729B),
    green = Color(0xFF47C772),
    amber = Color(0xFFFBBF24),
    chassis = Color(0xFF1C1C2E),
    chassisLight = Color(0xFF2A2A42),
    isDark = true
)

val AmoledStatusColors = DiagnosticStatusColors(
    positive = Color(0xFF47C772),
    positiveContainer = Color(0xFF0E2418),
    onPositiveContainer = Color(0xFFBDF2CE),
    warning = Color(0xFFEAB308),
    warningContainer = Color(0xFF261F0A),
    onWarningContainer = Color(0xFFFDF0B8),
    critical = Color(0xFFFF8A8A),
    criticalContainer = Color(0xFF2E1010),
    onCriticalContainer = Color(0xFFFECACA),
    info = Color(0xFF5C8FF0),
    infoContainer = Color(0xFF131E33),
    onInfoContainer = Color(0xFFD6E4FF),
    neutral = Color(0xFFA8AAB0),
    neutralContainer = Color(0xFF16181C),
    onNeutralContainer = Color(0xFFF7F7F8)
)
