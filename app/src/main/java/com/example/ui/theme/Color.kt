package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Exact Beszel Design System Palette converted from internal/site/src/index.css HSL tokens.
// Light:
// --background: hsl(30 8% 98%)   = #FAF9F8
// --foreground: hsl(30 0% 10%)   = #1A1A1A
// --card: hsl(30 0% 100%)        = #FFFFFF
// --primary: hsl(240 5.88% 10%)  = #18181B
// --secondary: hsl(240 4.76% 95.88%) = #F4F4F5
// --muted: hsl(26 6% 94%)        = #F1EFEE
// --muted-foreground: hsl(24 2.79% 35.1%) = #5C5957
// --border: hsl(30 8.11% 85.49%) = #DDDAD7
// --input: hsl(30 4.29% 72.55%)  = #BCB8B5
// --table-header: hsl(225 6% 97%) = #F7F7F8
val PrimaryLight = Color(0xFF18181B)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFF4F4F5)
val OnPrimaryContainerLight = Color(0xFF18181B)

val SecondaryLight = Color(0xFF2663D9)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFF1EFEE)
val OnSecondaryContainerLight = Color(0xFF18181B)

val TertiaryLight = Color(0xFF2EB88A)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFE7F7F1)
val OnTertiaryContainerLight = Color(0xFF0E4D38)

val ErrorLight = Color(0xFFD63838)
val OnErrorLight = Color(0xFFFAFAFA)
val ErrorContainerLight = Color(0xFFFDECEC)
val OnErrorContainerLight = Color(0xFF7A1212)

val BackgroundLight = Color(0xFFFAF9F8)
val OnBackgroundLight = Color(0xFF1A1A1A)
val SurfaceLight = Color(0xFFFAF9F8)
val OnSurfaceLight = Color(0xFF1A1A1A)
val SurfaceVariantLight = Color(0xFFF1EFEE)
val OnSurfaceVariantLight = Color(0xFF5C5957)
val OutlineLight = Color(0xFF817D79)
val OutlineVariantLight = Color(0xFFDDDAD7)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFFFFFFF)
val SurfaceContainerLight = Color(0xFFF7F7F8)
val SurfaceContainerHighLight = Color(0xFFF1EFEE)
val SurfaceContainerHighestLight = Color(0xFFEBE8E5)

// Dark:
// --background: hsl(220 5.5% 9%)    = #161719
// --foreground: hsl(220 2% 97%)     = #F7F7F8
// --card: hsl(220 5.5% 10.5%)       = #191B1E
// --primary: hsl(220 2% 96%)        = #F4F5F6
// --secondary: hsl(220 4% 16%)      = #27292C
// --muted: hsl(220 6% 16%)          = #26282B
// --muted-foreground: hsl(220 4% 67%) = #A8ABB0
// --border: hsl(220 3% 17%)         = #2A2B2D
// --input: hsl(220 4% 22%)          = #36383C
// --table-header: hsl(220 6% 13%)   = #1F2124
val PrimaryDark = Color(0xFFF4F5F6)
val OnPrimaryDark = Color(0xFF18191B)
val PrimaryContainerDark = Color(0xFF27292C)
val OnPrimaryContainerDark = Color(0xFFF7F7F8)

val SecondaryDark = Color(0xFF5C8FF0)
val OnSecondaryDark = Color(0xFF0A1936)
val SecondaryContainerDark = Color(0xFF26282B)
val OnSecondaryContainerDark = Color(0xFFF7F7F8)

val TertiaryDark = Color(0xFF3AC496)
val OnTertiaryDark = Color(0xFF052B1D)
val TertiaryContainerDark = Color(0xFF163329)
val OnTertiaryContainerDark = Color(0xFFC9F5E3)

val ErrorDark = Color(0xFFBF2E2E)
val OnErrorDark = Color(0xFFFAFAFA)
val ErrorContainerDark = Color(0xFF3B1616)
val OnErrorContainerDark = Color(0xFFFCDADA)

val BackgroundDark = Color(0xFF161719)
val OnBackgroundDark = Color(0xFFF7F7F8)
val SurfaceDark = Color(0xFF161719)
val OnSurfaceDark = Color(0xFFF7F7F8)
val SurfaceVariantDark = Color(0xFF26282B)
val OnSurfaceVariantDark = Color(0xFFA8AAB0)
val OutlineDark = Color(0xFF36383C)
val OutlineVariantDark = Color(0xFF2A2B2D)
val SurfaceContainerLowestDark = Color(0xFF131416)
val SurfaceContainerLowDark = Color(0xFF191B1E)
val SurfaceContainerDark = Color(0xFF1F2124)
val SurfaceContainerHighDark = Color(0xFF26282B)
val SurfaceContainerHighestDark = Color(0xFF2E3136)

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
    val chart1: Color, // hsl(220 70% 50%) CPU / Primary Blue
    val chart2: Color, // hsl(160 60% 45%) Memory / Emerald
    val chart3: Color, // hsl(30 80% 55%)  Disk / Amber
    val chart4: Color, // hsl(280 65% 60%) Purple (WiFi / Load)
    val chart5: Color, // hsl(340 75% 55%) Rose (Sent / Temp)
    val meterGood: Color, // --color-green-500: hsl(140 50% 48%)
    val meterWarn: Color, // yellow-500
    val meterCrit: Color, // red-500
    val tableHeader: Color,
    val gridLine: Color,
    val logoGradientStart: Color = Color(0xFF747BFF),
    val logoGradientEnd: Color = Color(0xFF24EB5C)
)

val LightBeszelChartColors = BeszelChartColors(
    chart1 = Color(0xFF2663D9),
    chart2 = Color(0xFF2EB88A),
    chart3 = Color(0xFFE88B30),
    chart4 = Color(0xFFA855D9),
    chart5 = Color(0xFFE3356F),
    meterGood = Color(0xFF3DB866),
    meterWarn = Color(0xFFEAB308),
    meterCrit = Color(0xFFEF4444),
    tableHeader = Color(0xFFF7F7F8),
    gridLine = Color(0xFFE5E2DF)
)

val DarkBeszelChartColors = BeszelChartColors(
    chart1 = Color(0xFF4A80E8),
    chart2 = Color(0xFF3AC496),
    chart3 = Color(0xFFED9A45),
    chart4 = Color(0xFFB36CE0),
    chart5 = Color(0xFFE84F82),
    meterGood = Color(0xFF3DB866),
    meterWarn = Color(0xFFEAB308),
    meterCrit = Color(0xFFEF4444),
    tableHeader = Color(0xFF1F2124),
    gridLine = Color(0xFF2A2B2D)
)

val AmoledBeszelChartColors = BeszelChartColors(
    chart1 = Color(0xFF5C8FF0),
    chart2 = Color(0xFF47C772),
    chart3 = Color(0xFFF2A455),
    chart4 = Color(0xFFBC7CE6),
    chart5 = Color(0xFFEC5E8C),
    meterGood = Color(0xFF3DB866),
    meterWarn = Color(0xFFEAB308),
    meterCrit = Color(0xFFEF4444),
    tableHeader = Color(0xFF0A0B0D),
    gridLine = Color(0xFF25272B)
)

val LightStatusColors = DiagnosticStatusColors(
    positive = Color(0xFF2E9C52),
    positiveContainer = Color(0xFFEBF7EF),
    onPositiveContainer = Color(0xFF134E27),
    warning = Color(0xFFA16207),
    warningContainer = Color(0xFFFEF6DC),
    onWarningContainer = Color(0xFF713F12),
    critical = Color(0xFFD63838),
    criticalContainer = Color(0xFFFDECEC),
    onCriticalContainer = Color(0xFF7A1212),
    info = Color(0xFF2663D9),
    infoContainer = Color(0xFFEDF2FC),
    onInfoContainer = Color(0xFF15387D),
    neutral = Color(0xFF5C5957),
    neutralContainer = Color(0xFFF1EFEE),
    onNeutralContainer = Color(0xFF1A1A1A)
)

val DarkStatusColors = DiagnosticStatusColors(
    positive = Color(0xFF3DB866),
    positiveContainer = Color(0xFF12281B),
    onPositiveContainer = Color(0xFFBDF2CE),
    warning = Color(0xFFEAB308),
    warningContainer = Color(0xFF2E250B),
    onWarningContainer = Color(0xFFFDF0B8),
    critical = Color(0xFFFF8A8A),
    criticalContainer = Color(0xFF381616),
    onCriticalContainer = Color(0xFFFECACA),
    info = Color(0xFF5C8FF0),
    infoContainer = Color(0xFF17233B),
    onInfoContainer = Color(0xFFD6E4FF),
    neutral = Color(0xFFA8AAB0),
    neutralContainer = Color(0xFF26282B),
    onNeutralContainer = Color(0xFFF7F7F8)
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
