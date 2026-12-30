package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Bonnet Expressive Fallback Palette (Android 8-11 & Dynamic Colour Off)
// Dynamic Color (Material You) takes priority on API 31+; this palette pairs
// vibrant Tidal Teal (primary), Electric Iris-Blue (secondary), and Solar Amber (tertiary).
val PrimaryLight = Color(0xFF006970)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFA7F1F8)
val OnPrimaryContainerLight = Color(0xFF002022)

val SecondaryLight = Color(0xFF3F59A5)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFDCE1FF)
val OnSecondaryContainerLight = Color(0xFF00164E)

val TertiaryLight = Color(0xFF9F4300)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFFFDBC9)
val OnTertiaryContainerLight = Color(0xFF351100)

val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)

val BackgroundLight = Color(0xFFF2F7F8)
val OnBackgroundLight = Color(0xFF10181A)
val SurfaceLight = Color(0xFFF2F7F8)
val OnSurfaceLight = Color(0xFF10181A)
val SurfaceVariantLight = Color(0xFFD6E4E6)
val OnSurfaceVariantLight = Color(0xFF3B4A4D)
val OutlineLight = Color(0xFF68797D)
val OutlineVariantLight = Color(0xFFB8C9CD)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFFAFDFF)
val SurfaceContainerLight = Color(0xFFE7F0F2)
val SurfaceContainerHighLight = Color(0xFFDEE9EC)
val SurfaceContainerHighestLight = Color(0xFFD3E1E5)

val PrimaryDark = Color(0xFF62D8E2)
val OnPrimaryDark = Color(0xFF00363A)
val PrimaryContainerDark = Color(0xFF004F55)
val OnPrimaryContainerDark = Color(0xFFA7F1F8)

val SecondaryDark = Color(0xFFB6C4FF)
val OnSecondaryDark = Color(0xFF0E2B75)
val SecondaryContainerDark = Color(0xFF27428D)
val OnSecondaryContainerDark = Color(0xFFDCE1FF)

val TertiaryDark = Color(0xFFFFB68B)
val OnTertiaryDark = Color(0xFF552100)
val TertiaryContainerDark = Color(0xFF793200)
val OnTertiaryContainerDark = Color(0xFFFFDBC9)

val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)

val BackgroundDark = Color(0xFF0A0F12)
val OnBackgroundDark = Color(0xFFE2ECEE)
val SurfaceDark = Color(0xFF0A0F12)
val OnSurfaceDark = Color(0xFFE2ECEE)
val SurfaceVariantDark = Color(0xFF3A494D)
val OnSurfaceVariantDark = Color(0xFFB2C5C9)
val OutlineDark = Color(0xFF7C8F94)
val OutlineVariantDark = Color(0xFF344347)
val SurfaceContainerLowestDark = Color(0xFF06090B)
val SurfaceContainerLowDark = Color(0xFF11181C)
val SurfaceContainerDark = Color(0xFF161F24)
val SurfaceContainerHighDark = Color(0xFF1F2A30)
val SurfaceContainerHighestDark = Color(0xFF29363D)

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
    positive = Color(0xFF0C7444),
    positiveContainer = Color(0xFFCFF5E2),
    onPositiveContainer = Color(0xFF03351C),
    warning = Color(0xFF9B4E00),
    warningContainer = Color(0xFFFFE4BC),
    onWarningContainer = Color(0xFF391A00),
    critical = Color(0xFFBA1A1A),
    criticalContainer = Color(0xFFFFDAD6),
    onCriticalContainer = Color(0xFF410002),
    info = Color(0xFF006A61),
    infoContainer = Color(0xFFB4F1E8),
    onInfoContainer = Color(0xFF00201D),
    neutral = Color(0xFF516066),
    neutralContainer = Color(0xFFE3EAEC),
    onNeutralContainer = Color(0xFF222E33)
)

val DarkStatusColors = DiagnosticStatusColors(
    positive = Color(0xFF6FE4A6),
    positiveContainer = Color(0xFF0B4126),
    onPositiveContainer = Color(0xFFD2F7E3),
    warning = Color(0xFFFFCB69),
    warningContainer = Color(0xFF4F3100),
    onWarningContainer = Color(0xFFFFE6BA),
    critical = Color(0xFFFFB4AB),
    criticalContainer = Color(0xFF690005),
    onCriticalContainer = Color(0xFFFFDAD6),
    info = Color(0xFF67DACB),
    infoContainer = Color(0xFF004F48),
    onInfoContainer = Color(0xFFB4F1E8),
    neutral = Color(0xFFB1C0C6),
    neutralContainer = Color(0xFF232D32),
    onNeutralContainer = Color(0xFFE0E9EC)
)

// True AMOLED Black Palette (pure #000000 canvas + deep OLED surfaces with crisp hairline borders)
val PrimaryAmoled = Color(0xFF67DACB)
val OnPrimaryAmoled = Color(0xFF00332E)
val PrimaryContainerAmoled = Color(0xFF062C28)
val OnPrimaryContainerAmoled = Color(0xFFB6F5EC)

val SecondaryAmoled = Color(0xFFA9CAD6)
val OnSecondaryAmoled = Color(0xFF0E303A)
val SecondaryContainerAmoled = Color(0xFF132A32)
val OnSecondaryContainerAmoled = Color(0xFFCFEBF5)

val TertiaryAmoled = Color(0xFFFFB874)
val OnTertiaryAmoled = Color(0xFF4D2500)
val TertiaryContainerAmoled = Color(0xFF391D00)
val OnTertiaryContainerAmoled = Color(0xFFFFDCC2)

val ErrorAmoled = Color(0xFFFFB4AB)
val OnErrorAmoled = Color(0xFF690005)
val ErrorContainerAmoled = Color(0xFF560006)
val OnErrorContainerAmoled = Color(0xFFFFDAD6)

val BackgroundAmoled = Color(0xFF000000)
val OnBackgroundAmoled = Color(0xFFF1F6F6)
val SurfaceAmoled = Color(0xFF000000)
val OnSurfaceAmoled = Color(0xFFF1F6F6)
val SurfaceVariantAmoled = Color(0xFF161D20)
val OnSurfaceVariantAmoled = Color(0xFFB2C0C4)
val OutlineAmoled = Color(0xFF7B8C93)
val OutlineVariantAmoled = Color(0xFF2C363B)
val SurfaceContainerLowestAmoled = Color(0xFF000000)
val SurfaceContainerLowAmoled = Color(0xFF090D0E)
val SurfaceContainerAmoled = Color(0xFF101517)
val SurfaceContainerHighAmoled = Color(0xFF161D20)
val SurfaceContainerHighestAmoled = Color(0xFF1F272B)
val InverseSurfaceAmoled = Color(0xFFE7EFF0)
val InverseOnSurfaceAmoled = Color(0xFF12181B)
val InversePrimaryAmoled = Color(0xFF006A61)

val AmoledStatusColors = DiagnosticStatusColors(
    positive = Color(0xFF74ECA9),
    positiveContainer = Color(0xFF082D1A),
    onPositiveContainer = Color(0xFFD6F9E5),
    warning = Color(0xFFFFCF6E),
    warningContainer = Color(0xFF362100),
    onWarningContainer = Color(0xFFFFE8BF),
    critical = Color(0xFFFFB4AB),
    criticalContainer = Color(0xFF470004),
    onCriticalContainer = Color(0xFFFFDAD6),
    info = Color(0xFF67DACB),
    infoContainer = Color(0xFF062C28),
    onInfoContainer = Color(0xFFB6F5EC),
    neutral = Color(0xFFB4C3C8),
    neutralContainer = Color(0xFF171E21),
    onNeutralContainer = Color(0xFFE4ECEE)
)
