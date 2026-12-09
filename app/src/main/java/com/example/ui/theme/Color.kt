package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Precision Cobalt & Teal Expressive Fallback Palette (used when Dynamic Color is disabled or API < 31)
val PrimaryLight = Color(0xFF005AC1)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFD8E2FF)
val OnPrimaryContainerLight = Color(0xFF001A41)

val SecondaryLight = Color(0xFF006A60)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFF9DF2E3)
val OnSecondaryContainerLight = Color(0xFF00201C)

val TertiaryLight = Color(0xFF8F4C00)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFFFDCC2)
val OnTertiaryContainerLight = Color(0xFF2E1500)

val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)

val BackgroundLight = Color(0xFFF8F9FF)
val OnBackgroundLight = Color(0xFF181C23)
val SurfaceLight = Color(0xFFF8F9FF)
val OnSurfaceLight = Color(0xFF181C23)
val SurfaceVariantLight = Color(0xFFE0E2EC)
val OnSurfaceVariantLight = Color(0xFF44474F)
val OutlineLight = Color(0xFF74777F)
val OutlineVariantLight = Color(0xFFC4C6D0)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF1F3FC)
val SurfaceContainerLight = Color(0xFFEBEEF7)
val SurfaceContainerHighLight = Color(0xFFE5E8F1)
val SurfaceContainerHighestLight = Color(0xFFDFE2EB)

val PrimaryDark = Color(0xFFADC6FF)
val OnPrimaryDark = Color(0xFF002E69)
val PrimaryContainerDark = Color(0xFF004494)
val OnPrimaryContainerDark = Color(0xFFD8E2FF)

val SecondaryDark = Color(0xFF81D5C7)
val OnSecondaryDark = Color(0xFF003731)
val SecondaryContainerDark = Color(0xFF005048)
val OnSecondaryContainerDark = Color(0xFF9DF2E3)

val TertiaryDark = Color(0xFFFFB77C)
val OnTertiaryDark = Color(0xFF4C2700)
val TertiaryContainerDark = Color(0xFF6D3900)
val OnTertiaryContainerDark = Color(0xFFFFDCC2)

val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)

val BackgroundDark = Color(0xFF0F131A)
val OnBackgroundDark = Color(0xFFE1E2EC)
val SurfaceDark = Color(0xFF0F131A)
val OnSurfaceDark = Color(0xFFE1E2EC)
val SurfaceVariantDark = Color(0xFF44474F)
val OnSurfaceVariantDark = Color(0xFFC4C6D0)
val OutlineDark = Color(0xFF8E9099)
val OutlineVariantDark = Color(0xFF44474F)
val SurfaceContainerLowestDark = Color(0xFF0A0E14)
val SurfaceContainerLowDark = Color(0xFF171B23)
val SurfaceContainerDark = Color(0xFF1B1F27)
val SurfaceContainerHighDark = Color(0xFF252A32)
val SurfaceContainerHighestDark = Color(0xFF30353D)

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

val LightStatusColors = DiagnosticStatusColors(
    positive = Color(0xFF0F7A47),
    positiveContainer = Color(0xFFD5F5E3),
    onPositiveContainer = Color(0xFF04381E),
    warning = Color(0xFF9E5100),
    warningContainer = Color(0xFFFFE5BD),
    onWarningContainer = Color(0xFF3B1D00),
    critical = Color(0xFFBA1A1A),
    criticalContainer = Color(0xFFFFDAD6),
    onCriticalContainer = Color(0xFF410002),
    info = Color(0xFF005AC1),
    infoContainer = Color(0xFFD8E2FF),
    onInfoContainer = Color(0xFF001A41),
    neutral = Color(0xFF5A606B),
    neutralContainer = Color(0xFFE6E9F0),
    onNeutralContainer = Color(0xFF2B3038)
)

val DarkStatusColors = DiagnosticStatusColors(
    positive = Color(0xFF6FE0A2),
    positiveContainer = Color(0xFF0D4428),
    onPositiveContainer = Color(0xFFD5F5E3),
    warning = Color(0xFFFFCA62),
    warningContainer = Color(0xFF523400),
    onWarningContainer = Color(0xFFFFE6B8),
    critical = Color(0xFFFFB4AB),
    criticalContainer = Color(0xFF690005),
    onCriticalContainer = Color(0xFFFFDAD6),
    info = Color(0xFFADC6FF),
    infoContainer = Color(0xFF003B82),
    onInfoContainer = Color(0xFFD8E2FF),
    neutral = Color(0xFFB5BAC5),
    neutralContainer = Color(0xFF2B3038),
    onNeutralContainer = Color(0xFFE1E4EC)
)

// True AMOLED Black Palette (pure #000000 canvas + deep OLED surfaces with crisp borders)
val PrimaryAmoled = Color(0xFFADC6FF)
val OnPrimaryAmoled = Color(0xFF002A63)
val PrimaryContainerAmoled = Color(0xFF0A264E)
val OnPrimaryContainerAmoled = Color(0xFFDCE7FF)

val SecondaryAmoled = Color(0xFF81D5C7)
val OnSecondaryAmoled = Color(0xFF003731)
val SecondaryContainerAmoled = Color(0xFF07332E)
val OnSecondaryContainerAmoled = Color(0xFFA8F5E7)

val TertiaryAmoled = Color(0xFFFFB77C)
val OnTertiaryAmoled = Color(0xFF4C2700)
val TertiaryContainerAmoled = Color(0xFF3E2000)
val OnTertiaryContainerAmoled = Color(0xFFFFDCC2)

val ErrorAmoled = Color(0xFFFFB4AB)
val OnErrorAmoled = Color(0xFF690005)
val ErrorContainerAmoled = Color(0xFF560006)
val OnErrorContainerAmoled = Color(0xFFFFDAD6)

val BackgroundAmoled = Color(0xFF000000)
val OnBackgroundAmoled = Color(0xFFF3F5FA)
val SurfaceAmoled = Color(0xFF000000)
val OnSurfaceAmoled = Color(0xFFF3F5FA)
val SurfaceVariantAmoled = Color(0xFF181C24)
val OnSurfaceVariantAmoled = Color(0xFFB4BAC6)
val OutlineAmoled = Color(0xFF7D8594)
val OutlineVariantAmoled = Color(0xFF343B46)
val SurfaceContainerLowestAmoled = Color(0xFF000000)
val SurfaceContainerLowAmoled = Color(0xFF090B0E)
val SurfaceContainerAmoled = Color(0xFF101318)
val SurfaceContainerHighAmoled = Color(0xFF161A20)
val SurfaceContainerHighestAmoled = Color(0xFF1E232B)
val InverseSurfaceAmoled = Color(0xFFE9ECF4)
val InverseOnSurfaceAmoled = Color(0xFF14171D)
val InversePrimaryAmoled = Color(0xFF005AC1)

val AmoledStatusColors = DiagnosticStatusColors(
    positive = Color(0xFF72E8A8),
    positiveContainer = Color(0xFF092E1B),
    onPositiveContainer = Color(0xFFD8F7E6),
    warning = Color(0xFFFFCE6B),
    warningContainer = Color(0xFF382300),
    onWarningContainer = Color(0xFFFFE8BE),
    critical = Color(0xFFFFB4AB),
    criticalContainer = Color(0xFF470004),
    onCriticalContainer = Color(0xFFFFDAD6),
    info = Color(0xFFADC6FF),
    infoContainer = Color(0xFF072856),
    onInfoContainer = Color(0xFFDCE7FF),
    neutral = Color(0xFFB8BEC9),
    neutralContainer = Color(0xFF1A1E25),
    onNeutralContainer = Color(0xFFE6E9F2)
)
