package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Beszel Design System Palette (ported from Beszel's index.css light/dark tokens)
// Light: warm alabaster canvas (#FAF9F8), crisp white bordered cards (#FFFFFF),
// zinc-900 primary controls (#18181B), and semantic blue/emerald/amber/rose chart accents.
val PrimaryLight = Color(0xFF18181B)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFF4F4F5)
val OnPrimaryContainerLight = Color(0xFF18181B)

val SecondaryLight = Color(0xFF2663D9)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFEDF2FC)
val OnSecondaryContainerLight = Color(0xFF15387D)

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
val SurfaceVariantLight = Color(0xFFF0EFED)
val OnSurfaceVariantLight = Color(0xFF5C5957)
val OutlineLight = Color(0xFF7D7975)
val OutlineVariantLight = Color(0xFFDCDAD7)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFFFFFFF)
val SurfaceContainerLight = Color(0xFFF7F7F8)
val SurfaceContainerHighLight = Color(0xFFF4F4F5)
val SurfaceContainerHighestLight = Color(0xFFF0EFED)

// Dark: Beszel cool slate canvas (hsl(220 5.5% 9%) = #161719),
// elevated bordered cards (hsl(220 5.5% 10.5%) = #191B1E), hairline #2A2B2D borders.
val PrimaryDark = Color(0xFFF4F5F6)
val OnPrimaryDark = Color(0xFF18191B)
val PrimaryContainerDark = Color(0xFF27282B)
val OnPrimaryContainerDark = Color(0xFFF7F7F8)

val SecondaryDark = Color(0xFF5C8FF0)
val OnSecondaryDark = Color(0xFF0A1936)
val SecondaryContainerDark = Color(0xFF1D2940)
val OnSecondaryContainerDark = Color(0xFFD6E4FF)

val TertiaryDark = Color(0xFF3FD19E)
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
val OutlineDark = Color(0xFF474A52)
val OutlineVariantDark = Color(0xFF2A2B2D)
val SurfaceContainerLowestDark = Color(0xFF131416)
val SurfaceContainerLowDark = Color(0xFF191B1E)
val SurfaceContainerDark = Color(0xFF1F2023)
val SurfaceContainerHighDark = Color(0xFF26282B)
val SurfaceContainerHighestDark = Color(0xFF2E3035)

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
    val chart1: Color, // CPU / Primary Blue
    val chart2: Color, // Memory / Emerald
    val chart3: Color, // Disk / Amber
    val chart4: Color, // Network / Violet
    val chart5: Color, // Thermal / Rose
    val meterGood: Color,
    val meterWarn: Color,
    val meterCrit: Color,
    val tableHeader: Color
)

val LightBeszelChartColors = BeszelChartColors(
    chart1 = Color(0xFF2663D9),
    chart2 = Color(0xFF2EB88A),
    chart3 = Color(0xFFE88B30),
    chart4 = Color(0xFFA855D9),
    chart5 = Color(0xFFE3356F),
    meterGood = Color(0xFF3DB866),
    meterWarn = Color(0xFFD99B26),
    meterCrit = Color(0xFFD63838),
    tableHeader = Color(0xFFF7F7F8)
)

val DarkBeszelChartColors = BeszelChartColors(
    chart1 = Color(0xFF5C8FF0),
    chart2 = Color(0xFF3FD19E),
    chart3 = Color(0xFFF09A42),
    chart4 = Color(0xFFB970E5),
    chart5 = Color(0xFFEB5285),
    meterGood = Color(0xFF47C772),
    meterWarn = Color(0xFFEAB308),
    meterCrit = Color(0xFFEF4444),
    tableHeader = Color(0xFF1F2023)
)

val AmoledBeszelChartColors = DarkBeszelChartColors.copy(
    tableHeader = Color(0xFF101215)
)

val LightStatusColors = DiagnosticStatusColors(
    positive = Color(0xFF16A34A),
    positiveContainer = Color(0xFFDCFCE7),
    onPositiveContainer = Color(0xFF166534),
    warning = Color(0xFFCA8A04),
    warningContainer = Color(0xFFFEF9C3),
    onWarningContainer = Color(0xFF854D0E),
    critical = Color(0xFFDC2626),
    criticalContainer = Color(0xFFFEE2E2),
    onCriticalContainer = Color(0xFF991B1B),
    info = Color(0xFF2663D9),
    infoContainer = Color(0xFFEDF2FC),
    onInfoContainer = Color(0xFF15387D),
    neutral = Color(0xFF5C5957),
    neutralContainer = Color(0xFFF0EFED),
    onNeutralContainer = Color(0xFF1A1A1A)
)

val DarkStatusColors = DiagnosticStatusColors(
    positive = Color(0xFF47C772),
    positiveContainer = Color(0xFF152E20),
    onPositiveContainer = Color(0xFFBDF2CE),
    warning = Color(0xFFEAB308),
    warningContainer = Color(0xFF2E2610),
    onWarningContainer = Color(0xFFFDF0B8),
    critical = Color(0xFFFF8A8A),
    criticalContainer = Color(0xFF381617),
    onCriticalContainer = Color(0xFFFECACA),
    info = Color(0xFF5C8FF0),
    infoContainer = Color(0xFF1B2740),
    onInfoContainer = Color(0xFFD6E4FF),
    neutral = Color(0xFFA8AAB0),
    neutralContainer = Color(0xFF26282B),
    onNeutralContainer = Color(0xFFF7F7F8)
)

// True AMOLED Black Palette (pure #000000 canvas + Beszel neutral slate surfaces with crisp hairline borders)
val PrimaryAmoled = Color(0xFFF4F5F6)
val OnPrimaryAmoled = Color(0xFF121316)
val PrimaryContainerAmoled = Color(0xFF181A1E)
val OnPrimaryContainerAmoled = Color(0xFFF7F7F8)

val SecondaryAmoled = Color(0xFF5C8FF0)
val OnSecondaryAmoled = Color(0xFF0A1936)
val SecondaryContainerAmoled = Color(0xFF141E30)
val OnSecondaryContainerAmoled = Color(0xFFD6E4FF)

val TertiaryAmoled = Color(0xFF3FD19E)
val OnTertiaryAmoled = Color(0xFF052B1D)
val TertiaryContainerAmoled = Color(0xFF10261F)
val OnTertiaryContainerAmoled = Color(0xFFC9F5E3)

val ErrorAmoled = Color(0xFFEF4444)
val OnErrorAmoled = Color(0xFF450A0A)
val ErrorContainerAmoled = Color(0xFF331010)
val OnErrorContainerAmoled = Color(0xFFFECACA)

val BackgroundAmoled = Color(0xFF000000)
val OnBackgroundAmoled = Color(0xFFF7F7F8)
val SurfaceAmoled = Color(0xFF000000)
val OnSurfaceAmoled = Color(0xFFF7F7F8)
val SurfaceVariantAmoled = Color(0xFF141619)
val OnSurfaceVariantAmoled = Color(0xFFA8AAB0)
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
