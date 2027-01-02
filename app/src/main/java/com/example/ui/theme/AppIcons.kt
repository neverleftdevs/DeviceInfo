package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Lightweight inline Material vectors replacing the ~40 MB material-icons-extended artifact.
 */
object AppIcons {

    private data class IconPath(val data: String, val evenOdd: Boolean = false)

    private fun buildIcon(
        name: String,
        pathData: String,
        autoMirror: Boolean = false
    ): ImageVector = buildMultiPathIcon(name, listOf(IconPath(pathData)), autoMirror)

    private fun buildMultiPathIcon(
        name: String,
        paths: List<IconPath>,
        autoMirror: Boolean = false
    ): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror
        )
        val black = SolidColor(Color.Black)
        for (entry in paths) {
            builder.addPath(
                pathData = PathParser().parsePathString(entry.data).toNodes(),
                pathFillType = if (entry.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
                fill = black
            )
        }
        return builder.build()
    }

    private fun buildStrokeIcon(
        name: String,
        paths: List<String>,
        strokeWidth: Float = 1.9f
    ): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        val stroke = SolidColor(Color.Black)
        for (data in paths) {
            builder.addPath(
                pathData = PathParser().parsePathString(data).toNodes(),
                fill = null,
                stroke = stroke,
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        return builder.build()
    }

    /**
     * Exact Lucide-style thin-stroke icons matching Beszel's lucide-react iconography.
     */
    object Lucide {
        val Search: ImageVector by lazy {
            buildStrokeIcon("Lucide.Search", listOf(
                "M11 3a8 8 0 1 0 0 16a8 8 0 1 0 0 -16",
                "m21 21 -4.3 -4.3"
            ))
        }
        val Menu: ImageVector by lazy {
            buildStrokeIcon("Lucide.Menu", listOf(
                "M4 6h16",
                "M4 12h16",
                "M4 18h16"
            ))
        }
        val Sun: ImageVector by lazy {
            buildStrokeIcon("Lucide.Sun", listOf(
                "M12 8a4 4 0 1 0 0 8a4 4 0 1 0 0 -8",
                "M12 2v2", "M12 20v2",
                "m4.93 4.93 1.41 1.41", "m17.66 17.66 1.41 1.41",
                "M2 12h2", "M20 12h2",
                "m6.34 17.66 -1.41 1.41", "m19.07 4.93 -1.41 1.41"
            ))
        }
        val MoonStar: ImageVector by lazy {
            buildStrokeIcon("Lucide.MoonStar", listOf(
                "M12 3a6 6 0 0 0 9 9a9 9 0 1 1 -9 -9Z",
                "M20 3v4", "M22 5h-4"
            ))
        }
        val SunMoon: ImageVector by lazy {
            buildStrokeIcon("Lucide.SunMoon", listOf(
                "M12 8a2.83 2.83 0 0 0 4 4a4 4 0 1 1 -4 -4",
                "M12 2v2", "M12 20v2",
                "m4.9 4.9 1.4 1.4", "m17.7 17.7 1.4 1.4",
                "M2 12h2", "M20 12h2",
                "m6.3 17.7 -1.4 1.4", "m19.1 4.9 -1.4 1.4"
            ))
        }
        val Cpu: ImageVector by lazy {
            buildStrokeIcon("Lucide.Cpu", listOf(
                "M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2H6a2 2 0 0 1 -2 -2V6a2 2 0 0 1 2 -2Z",
                "M9 9h6v6H9Z",
                "M15 2v2", "M15 20v2", "M2 15h2", "M2 9h2",
                "M20 15h2", "M20 9h2", "M9 2v2", "M9 20v2"
            ))
        }
        val MemoryStick: ImageVector by lazy {
            buildStrokeIcon("Lucide.MemoryStick", listOf(
                "M6 19v-3", "M10 19v-3", "M14 19v-3", "M18 19v-3",
                "M8 11V9", "M16 11V9", "M12 11V9",
                "M2 15h20",
                "M2 7a2 2 0 0 1 2 -2h16a2 2 0 0 1 2 2v1.1a2 2 0 0 0 0 3.8V17a2 2 0 0 1 -2 2H4a2 2 0 0 1 -2 -2v-5.1a2 2 0 0 0 0 -3.8Z"
            ))
        }
        val HardDrive: ImageVector by lazy {
            buildStrokeIcon("Lucide.HardDrive", listOf(
                "M22 12H2",
                "M5.45 5.11 2 12v6a2 2 0 0 0 2 2h16a2 2 0 0 0 2 -2v-6l-3.45 -6.89A2 2 0 0 0 16.76 4H7.24a2 2 0 0 0 -1.79 1.11Z",
                "M6 16h.01", "M10 16h.01"
            ))
        }
        val Network: ImageVector by lazy {
            buildStrokeIcon("Lucide.Network", listOf(
                "M17 16h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1Z",
                "M3 16h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1H3a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1Z",
                "M10 2h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1V3a1 1 0 0 1 1 -1Z",
                "M5 16v-3a1 1 0 0 1 1 -1h12a1 1 0 0 1 1 1v3",
                "M12 12V8"
            ))
        }
        val Thermometer: ImageVector by lazy {
            buildStrokeIcon("Lucide.Thermometer", listOf(
                "M14 4v10.54a4 4 0 1 1 -4 0V4a2 2 0 0 1 4 0Z"
            ))
        }
        val Battery: ImageVector by lazy {
            buildStrokeIcon("Lucide.Battery", listOf(
                "M4 7h12a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2H4a2 2 0 0 1 -2 -2V9a2 2 0 0 1 2 -2Z",
                "M22 11v2"
            ))
        }
        val BatteryCharging: ImageVector by lazy {
            buildStrokeIcon("Lucide.BatteryCharging", listOf(
                "M15 7h1a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2h-2",
                "M6 7H4a2 2 0 0 0 -2 2v6a2 2 0 0 0 2 2h1",
                "m11 7 -3 5h4l-3 5",
                "M22 11v2"
            ))
        }
        val Clock: ImageVector by lazy {
            buildStrokeIcon("Lucide.Clock", listOf(
                "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0 -20",
                "M12 6v6l4 2"
            ))
        }
        val Globe: ImageVector by lazy {
            buildStrokeIcon("Lucide.Globe", listOf(
                "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0 -20",
                "M12 2a14.5 14.5 0 0 0 0 20a14.5 14.5 0 0 0 0 -20",
                "M2 12h20"
            ))
        }
        val Monitor: ImageVector by lazy {
            buildStrokeIcon("Lucide.Monitor", listOf(
                "M4 3h16a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2H4a2 2 0 0 1 -2 -2V5a2 2 0 0 1 2 -2Z",
                "M8 21h8", "M12 17v4"
            ))
        }
        val Server: ImageVector by lazy {
            buildStrokeIcon("Lucide.Server", listOf(
                "M4 2h16a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2H4a2 2 0 0 1 -2 -2V4a2 2 0 0 1 2 -2Z",
                "M4 14h16a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2H4a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2Z",
                "M6 6h.01", "M6 18h.01"
            ))
        }
        val Settings: ImageVector by lazy {
            buildStrokeIcon("Lucide.Settings", listOf(
                "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0 -6",
                "M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1 -2.83 2.83l-.06-.06a1.65 1.65 0 0 0 -1.82 -.33a1.65 1.65 0 0 0 -1 1.51V21a2 2 0 1 1 -4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0 -1.82 .33l-.06.06a2 2 0 1 1 -2.83 -2.83l.06-.06a1.65 1.65 0 0 0 .33 -1.82a1.65 1.65 0 0 0 -1.51 -1H3a2 2 0 1 1 0 -4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0 -.33 -1.82l-.06-.06a2 2 0 1 1 2.83 -2.83l.06.06a1.65 1.65 0 0 0 1.82 .33H9a1.65 1.65 0 0 0 1 -1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51a1.65 1.65 0 0 0 1.82 -.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0 -.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0 -1.51 1Z"
            ))
        }
        val MoreHorizontal: ImageVector by lazy {
            buildStrokeIcon("Lucide.MoreHorizontal", listOf(
                "M12 11a1 1 0 1 0 0 2a1 1 0 1 0 0 -2",
                "M19 11a1 1 0 1 0 0 2a1 1 0 1 0 0 -2",
                "M5 11a1 1 0 1 0 0 2a1 1 0 1 0 0 -2"
            ))
        }
        val LayoutGrid: ImageVector by lazy {
            buildStrokeIcon("Lucide.LayoutGrid", listOf(
                "M4 3h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1H4a1 1 0 0 1 -1 -1V4a1 1 0 0 1 1 -1Z",
                "M15 3h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1V4a1 1 0 0 1 1 -1Z",
                "M15 14h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1Z",
                "M4 14h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1H4a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1Z"
            ))
        }
        val LayoutList: ImageVector by lazy {
            buildStrokeIcon("Lucide.LayoutList", listOf(
                "M4 3h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1H4a1 1 0 0 1 -1 -1V4a1 1 0 0 1 1 -1Z",
                "M4 14h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1H4a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1Z",
                "M14 4h7", "M14 9h7", "M14 15h7", "M14 20h7"
            ))
        }
        val SlidersHorizontal: ImageVector by lazy {
            buildStrokeIcon("Lucide.SlidersHorizontal", listOf(
                "M21 4h-7", "M10 4H3", "M21 12h-9", "M8 12H3",
                "M21 20h-5", "M12 20H3",
                "M14 2v4", "M8 10v4", "M16 18v4"
            ))
        }
        val Shield: ImageVector by lazy {
            buildStrokeIcon("Lucide.Shield", listOf(
                "M20 13c0 5 -3.5 7.5 -7.66 8.95a1 1 0 0 1 -.67 -.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1 -1c2 0 4.5 -1.2 6.24 -2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1Z"
            ))
        }
        val Terminal: ImageVector by lazy {
            buildStrokeIcon("Lucide.Terminal", listOf(
                "m4 17 6 -6 -6 -6",
                "M12 19h8"
            ))
        }
        val Package: ImageVector by lazy {
            buildStrokeIcon("Lucide.Package", listOf(
                "m7.5 4.27 9 5.15",
                "M21 8a2 2 0 0 0 -1 -1.73l-7 -4a2 2 0 0 0 -2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7 -4A2 2 0 0 0 21 16Z",
                "m3.3 7 8.7 5 8.7 -5",
                "M12 22V12"
            ))
        }
        val Activity: ImageVector by lazy {
            buildStrokeIcon("Lucide.Activity", listOf(
                "M22 12h-2.48a2 2 0 0 0 -1.93 1.46l-2.35 8.36a.25.25 0 0 1 -.48 0L9.24 2.18a.25.25 0 0 0 -.48 0l-2.35 8.36A2 2 0 0 1 4.49 12H2"
            ))
        }
        val Wifi: ImageVector by lazy {
            buildStrokeIcon("Lucide.Wifi", listOf(
                "M12 20h.01",
                "M2 8.82a15 15 0 0 1 20 0",
                "M5 12.859a10 10 0 0 1 14 0",
                "M8.5 16.429a5 5 0 0 1 7 0"
            ))
        }
        val RefreshCw: ImageVector by lazy {
            buildStrokeIcon("Lucide.RefreshCw", listOf(
                "M3 12a9 9 0 0 1 9 -9a9.75 9.75 0 0 1 6.74 2.74L21 8",
                "M21 3v5h-5",
                "M21 12a9 9 0 0 1 -9 9a9.75 9.75 0 0 1 -6.74 -2.74L3 16",
                "M8 16H3v5"
            ))
        }
        val ChevronDown: ImageVector by lazy {
            buildStrokeIcon("Lucide.ChevronDown", listOf("m6 9 6 6 6 -6"))
        }
        val ChevronLeft: ImageVector by lazy {
            buildStrokeIcon("Lucide.ChevronLeft", listOf("m15 18 -6 -6 6 -6"))
        }
        val ChevronRight: ImageVector by lazy {
            buildStrokeIcon("Lucide.ChevronRight", listOf("m9 18 6 -6 -6 -6"))
        }
        val X: ImageVector by lazy {
            buildStrokeIcon("Lucide.X", listOf("M18 6 6 18", "m6 6 12 12"))
        }
        val Check: ImageVector by lazy {
            buildStrokeIcon("Lucide.Check", listOf("M20 6 9 17l-5 -5"))
        }
        val ArrowUpDown: ImageVector by lazy {
            buildStrokeIcon("Lucide.ArrowUpDown", listOf(
                "m21 16 -4 4 -4 -4", "M17 20V4",
                "m3 8 4 -4 4 4", "M7 4v16"
            ))
        }
        val Eye: ImageVector by lazy {
            buildStrokeIcon("Lucide.Eye", listOf(
                "M2.062 12.348a1 1 0 0 1 0 -.696a10.75 10.75 0 0 1 19.876 0a1 1 0 0 1 0 .696a10.75 10.75 0 0 1 -19.876 0",
                "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0 -6"
            ))
        }
        val FileText: ImageVector by lazy {
            buildStrokeIcon("Lucide.FileText", listOf(
                "M15 2H6a2 2 0 0 0 -2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2 -2V7Z",
                "M14 2v4a2 2 0 0 0 2 2h4",
                "M10 9H8", "M16 13H8", "M16 17H8"
            ))
        }
        val Sparkles: ImageVector by lazy {
            buildStrokeIcon("Lucide.Sparkles", listOf(
                "M9.937 15.5A2 2 0 0 0 8.5 14.063l-6.135 -1.582a.5.5 0 0 1 0 -.962L8.5 9.936A2 2 0 0 0 9.937 8.5l1.582 -6.135a.5.5 0 0 1 .963 0L14.063 8.5A2 2 0 0 0 15.5 9.937l6.135 1.581a.5.5 0 0 1 0 .964L15.5 14.063a2 2 0 0 0 -1.437 1.437l-1.582 6.135a.5.5 0 0 1 -.963 0Z",
                "M20 3v4", "M22 5h-4"
            ))
        }
        val Gauge: ImageVector by lazy {
            buildStrokeIcon("Lucide.Gauge", listOf(
                "m12 14 4 -4",
                "M3.34 19a10 10 0 1 1 17.32 0"
            ))
        }
        val Layers: ImageVector by lazy {
            buildStrokeIcon("Lucide.Layers", listOf(
                "m12.83 2.18a2 2 0 0 0 -1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58 -3.9a1 1 0 0 0 0 -1.83Z",
                "m22 17.65 -9.17 4.16a2 2 0 0 1 -1.66 0L2 17.65",
                "m22 12.65 -9.17 4.16a2 2 0 0 1 -1.66 0L2 12.65"
            ))
        }
        val Download: ImageVector by lazy {
            buildStrokeIcon("Lucide.Download", listOf(
                "M21 15v4a2 2 0 0 1 -2 2H5a2 2 0 0 1 -2 -2v-4",
                "m7 10 5 5 5 -5",
                "M12 15V3"
            ))
        }
        val Info: ImageVector by lazy {
            buildStrokeIcon("Lucide.Info", listOf(
                "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0 -20",
                "M12 16v-4",
                "M12 8h.01"
            ))
        }
        val Copy: ImageVector by lazy {
            buildStrokeIcon("Lucide.Copy", listOf(
                "M10 8h10a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2H10a2 2 0 0 1 -2 -2V10a2 2 0 0 1 2 -2Z",
                "M4 16c-1.1 0 -2 -.9 -2 -2V4c0 -1.1 .9 -2 2 -2h10c1.1 0 2 .9 2 2"
            ))
        }
        val Bell: ImageVector by lazy {
            buildStrokeIcon("Lucide.Bell", listOf(
                "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3 -2 3 -9",
                "M10.3 21a1.94 1.94 0 0 0 3.4 0"
            ))
        }
        val ExternalLink: ImageVector by lazy {
            buildStrokeIcon("Lucide.ExternalLink", listOf(
                "M15 3h6v6",
                "M10 14 21 3",
                "M18 13v6a2 2 0 0 1 -2 2H5a2 2 0 0 1 -2 -2V8a2 2 0 0 1 2 -2h6"
            ))
        }
        val Code: ImageVector by lazy {
            buildStrokeIcon("Lucide.Code", listOf(
                "m16 18 6 -6 -6 -6",
                "m8 6 -6 6 6 6"
            ))
        }
        val Filter: ImageVector by lazy {
            buildStrokeIcon("Lucide.Filter", listOf(
                "M22 3H2l8 9.46V19l4 2v-8.54L22 3Z"
            ))
        }
        val SquareTerminal: ImageVector by lazy {
            buildStrokeIcon("Lucide.SquareTerminal", listOf(
                "m7 11 2 -2 -2 -2",
                "M11 13h4",
                "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2H5a2 2 0 0 1 -2 -2V5a2 2 0 0 1 2 -2Z"
            ))
        }
        val Share2: ImageVector by lazy {
            buildStrokeIcon("Lucide.Share2", listOf(
                "M18 2a3 3 0 1 0 0 6a3 3 0 1 0 0 -6",
                "M6 9a3 3 0 1 0 0 6a3 3 0 1 0 0 -6",
                "M18 16a3 3 0 1 0 0 6a3 3 0 1 0 0 -6",
                "m8.59 13.51 6.83 3.98",
                "m15.41 6.51 -6.82 3.98"
            ))
        }
        val Wrench: ImageVector by lazy {
            buildStrokeIcon("Lucide.Wrench", listOf(
                "M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77 -3.77a6 6 0 0 1 -7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1 -3 -3l6.91 -6.91a6 6 0 0 1 7.94 -7.94l-3.76 3.76Z"
            ))
        }
        val Volume2: ImageVector by lazy {
            buildStrokeIcon("Lucide.Volume2", listOf(
                "M11 4.702a.705.705 0 0 0 -1.203 -.498L6.413 7.587A1.4 1.4 0 0 1 5.416 8H3a1 1 0 0 0 -1 1v6a1 1 0 0 0 1 1h2.416a1.4 1.4 0 0 1 .997 .413l3.383 3.384A.705.705 0 0 0 11 19.298Z",
                "M16 9a5 5 0 0 1 0 6",
                "M19.364 18.364a9 9 0 0 0 0 -12.728"
            ))
        }
        val Mic: ImageVector by lazy {
            buildStrokeIcon("Lucide.Mic", listOf(
                "M12 2a3 3 0 0 0 -3 3v7a3 3 0 0 0 6 0V5a3 3 0 0 0 -3 -3Z",
                "M19 10v2a7 7 0 0 1 -14 0v-2",
                "M12 19v3"
            ))
        }
        val Vibrate: ImageVector by lazy {
            buildStrokeIcon("Lucide.Vibrate", listOf(
                "m2 8 2 2 -2 2 2 2 -2 2",
                "m22 8 -2 2 2 2 -2 2 2 2",
                "M9 5h6a1 1 0 0 1 1 1v12a1 1 0 0 1 -1 1H9a1 1 0 0 1 -1 -1V6a1 1 0 0 1 1 -1Z"
            ))
        }
        val Flashlight: ImageVector by lazy {
            buildStrokeIcon("Lucide.Flashlight", listOf(
                "M18 6c0 2 -2 2 -2 4v10a2 2 0 0 1 -2 2h-4a2 2 0 0 1 -2 -2V10c0 -2 -2 -2 -2 -4V2h12Z",
                "M6 6h12",
                "M12 12h.01"
            ))
        }
        val Smartphone: ImageVector by lazy {
            buildStrokeIcon("Lucide.Smartphone", listOf(
                "M7 2h10a2 2 0 0 1 2 2v16a2 2 0 0 1 -2 2H7a2 2 0 0 1 -2 -2V4a2 2 0 0 1 2 -2Z",
                "M12 18h.01"
            ))
        }
        val AlertTriangle: ImageVector by lazy {
            buildStrokeIcon("Lucide.AlertTriangle", listOf(
                "m21.73 18 -8 -14a2 2 0 0 0 -3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73 -3",
                "M12 9v4",
                "M12 17h.01"
            ))
        }
        val Zap: ImageVector by lazy {
            buildStrokeIcon("Lucide.Zap", listOf(
                "M4 14a1 1 0 0 1 -.78 -1.63l9.9 -10.2a.5.5 0 0 1 .86 .46l-1.92 6.02A1 1 0 0 0 13 10h7a1 1 0 0 1 .78 1.63l-9.9 10.2a.5.5 0 0 1 -.86 -.46l1.92 -6.02A1 1 0 0 0 11 14Z"
            ))
        }
        val CheckCircle2: ImageVector by lazy {
            buildStrokeIcon("Lucide.CheckCircle2", listOf(
                "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0 -20",
                "m9 12 2 2 4 -4"
            ))
        }
        val XCircle: ImageVector by lazy {
            buildStrokeIcon("Lucide.XCircle", listOf(
                "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0 -20",
                "m15 9 -6 6",
                "m9 9 6 6"
            ))
        }
        val Image: ImageVector by lazy {
            buildStrokeIcon("Lucide.Image", listOf(
                "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2H5a2 2 0 0 1 -2 -2V5a2 2 0 0 1 2 -2Z",
                "M9 7a2 2 0 1 0 0 4a2 2 0 1 0 0 -4",
                "m21 15 -3.086 -3.086a2 2 0 0 0 -2.828 0L6 21"
            ))
        }
    }

    object Filled {
        val AddCircleOutline: ImageVector by lazy { buildIcon("Filled.AddCircleOutline", "M13 7h-2v4L7 11v2h4v4h2v-4h4v-2h-4L13 7ZM12 2C6.48 2 2 6.48 2 12s4.48 10 10 10s10 -4.48 10 -10S17.52 2 12 2ZM12 20c-4.41 0 -8 -3.59 -8 -8s3.59 -8 8 -8s8 3.59 8 8s-3.59 8 -8 8Z") }
        val AdminPanelSettings: ImageVector by lazy { buildMultiPathIcon("Filled.AdminPanelSettings", listOf(IconPath("M17 11c0.34 0 0.67 0.04 1 0.09V6.27L10.5 3L3 6.27v4.91c0 4.54 3.2 8.79 7.5 9.82c0.55 -0.13 1.08 -0.32 1.6 -0.55C11.41 19.47 11 18.28 11 17C11 13.69 13.69 11 17 11Z", evenOdd = false), IconPath("M17 13c-2.21 0 -4 1.79 -4 4c0 2.21 1.79 4 4 4s4 -1.79 4 -4C21 14.79 19.21 13 17 13ZM17 14.38c0.62 0 1.12 0.51 1.12 1.12s-0.51 1.12 -1.12 1.12s-1.12 -0.51 -1.12 -1.12S16.38 14.38 17 14.38ZM17 19.75c-0.93 0 -1.74 -0.46 -2.24 -1.17c0.05 -0.72 1.51 -1.08 2.24 -1.08s2.19 0.36 2.24 1.08C18.74 19.29 17.93 19.75 17 19.75Z", evenOdd = false))) }
        val BatteryChargingFull: ImageVector by lazy { buildIcon("Filled.BatteryChargingFull", "M15.67 4H14V2h-4v2H8.33C7.6 4 7 4.6 7 5.33v15.33C7 21.4 7.6 22 8.33 22h7.33c0.74 0 1.34 -0.6 1.34 -1.33V5.33C17 4.6 16.4 4 15.67 4ZM11 20v-5.5H9L13 7v5.5h2L11 20Z") }
        val Dashboard: ImageVector by lazy { buildIcon("Filled.Dashboard", "M3 13h8L11 3L3 3v10ZM3 21h8v-6L3 15v6ZM13 21h8L21 11h-8v10ZM13 3v6h8L21 3h-8Z") }
        val DeveloperBoard: ImageVector by lazy { buildIcon("Filled.DeveloperBoard", "M22 9L22 7h-2L20 5c0 -1.1 -0.9 -2 -2 -2L4 3c-1.1 0 -2 0.9 -2 2v14c0 1.1 0.9 2 2 2h14c1.1 0 2 -0.9 2 -2v-2h2v-2h-2v-2h2v-2h-2L20 9h2ZM18 19L4 19L4 5h14v14ZM6 13h5v4L6 17ZM12 7h4v3h-4ZM6 7h5v5L6 12ZM12 11h4v6h-4Z") }
        val PhoneAndroid: ImageVector by lazy { buildIcon("Filled.PhoneAndroid", "M16 1L8 1C6.34 1 5 2.34 5 4v16c0 1.66 1.34 3 3 3h8c1.66 0 3 -1.34 3 -3L19 4c0 -1.66 -1.34 -3 -3 -3ZM14 21h-4v-1h4v1ZM17.25 18L6.75 18L6.75 4h10.5v14Z") }
    }

    object Outlined {
        val Adb: ImageVector by lazy { buildIcon("Outlined.Adb", "M5 16c0 3.87 3.13 7 7 7s7 -3.13 7 -7v-4L5 12v4ZM16.12 4.37l2.1 -2.1l-0.82 -0.83l-2.3 2.31C14.16 3.28 13.12 3 12 3s-2.16 0.28 -3.09 0.75L6.6 1.44l-0.82 0.83l2.1 2.1C6.14 5.64 5 7.68 5 10v1h14v-1c0 -2.32 -1.14 -4.36 -2.88 -5.63ZM9 9c-0.55 0 -1 -0.45 -1 -1s0.45 -1 1 -1s1 0.45 1 1s-0.45 1 -1 1ZM15 9c-0.55 0 -1 -0.45 -1 -1s0.45 -1 1 -1s1 0.45 1 1s-0.45 1 -1 1Z") }
        val AdminPanelSettings: ImageVector by lazy { buildMultiPathIcon("Outlined.AdminPanelSettings", listOf(IconPath("M17 15.5m-1.12 0a1.12 1.12 0 1 1 2.24 0a1.12 1.12 0 1 1 -2.24 0", evenOdd = true), IconPath("M17 17.5c-0.73 0 -2.19 0.36 -2.24 1.08c0.5 0.71 1.32 1.17 2.24 1.17s1.74 -0.46 2.24 -1.17C19.19 17.86 17.73 17.5 17 17.5Z", evenOdd = true), IconPath("M18 11.09V6.27L10.5 3L3 6.27v4.91c0 4.54 3.2 8.79 7.5 9.82c0.55 -0.13 1.08 -0.32 1.6 -0.55C13.18 21.99 14.97 23 17 23c3.31 0 6 -2.69 6 -6C23 14.03 20.84 11.57 18 11.09ZM11 17c0 0.56 0.08 1.11 0.23 1.62c-0.24 0.11 -0.48 0.22 -0.73 0.3c-3.17 -1 -5.5 -4.24 -5.5 -7.74v-3.6l5.5 -2.4l5.5 2.4v3.51C13.16 11.57 11 14.03 11 17ZM17 21c-2.21 0 -4 -1.79 -4 -4c0 -2.21 1.79 -4 4 -4s4 1.79 4 4C21 19.21 19.21 21 17 21Z", evenOdd = true))) }
        val Android: ImageVector by lazy { buildIcon("Outlined.Android", "M17.6 9.48l1.84 -3.18c0.16 -0.31 0.04 -0.69 -0.26 -0.85c-0.29 -0.15 -0.65 -0.06 -0.83 0.22l-1.88 3.24c-2.86 -1.21 -6.08 -1.21 -8.94 0L5.65 5.67c-0.19 -0.29 -0.58 -0.38 -0.87 -0.2C4.5 5.65 4.41 6.01 4.56 6.3L6.4 9.48C3.3 11.25 1.28 14.44 1 18h22C22.72 14.44 20.7 11.25 17.6 9.48ZM7 15.25c-0.69 0 -1.25 -0.56 -1.25 -1.25c0 -0.69 0.56 -1.25 1.25 -1.25S8.25 13.31 8.25 14C8.25 14.69 7.69 15.25 7 15.25ZM17 15.25c-0.69 0 -1.25 -0.56 -1.25 -1.25c0 -0.69 0.56 -1.25 1.25 -1.25s1.25 0.56 1.25 1.25C18.25 14.69 17.69 15.25 17 15.25Z") }
        val Apps: ImageVector by lazy { buildIcon("Outlined.Apps", "M4 8h4L8 4L4 4v4ZM10 20h4v-4h-4v4ZM4 20h4v-4L4 16v4ZM4 14h4v-4L4 10v4ZM10 14h4v-4h-4v4ZM16 4v4h4L20 4h-4ZM10 8h4L14 4h-4v4ZM16 14h4v-4h-4v4ZM16 20h4v-4h-4v4Z") }
        val ArrowDownward: ImageVector by lazy { buildIcon("Outlined.ArrowDownward", "M20 12l-1.41 -1.41L13 16.17V4h-2v12.17l-5.58 -5.59L4 12l8 8l8 -8Z") }
        val ArrowUpward: ImageVector by lazy { buildIcon("Outlined.ArrowUpward", "M4 12l1.41 1.41L11 7.83V20h2V7.83l5.58 5.59L20 12l-8 -8l-8 8Z") }
        val AutoAwesome: ImageVector by lazy { buildMultiPathIcon("Outlined.AutoAwesome", listOf(IconPath("M19 9l1.25 -2.75l2.75 -1.25l-2.75 -1.25l-1.25 -2.75l-1.25 2.75l-2.75 1.25l2.75 1.25Z", evenOdd = false), IconPath("M19 15l-1.25 2.75l-2.75 1.25l2.75 1.25l1.25 2.75l1.25 -2.75l2.75 -1.25l-2.75 -1.25Z", evenOdd = false), IconPath("M11.5 9.5L9 4L6.5 9.5L1 12l5.5 2.5L9 20l2.5 -5.5L17 12L11.5 9.5ZM9.99 12.99L9 15.17l-0.99 -2.18L5.83 12l2.18 -0.99L9 8.83l0.99 2.18L12.17 12L9.99 12.99Z", evenOdd = false))) }
        val BatteryChargingFull: ImageVector by lazy { buildIcon("Outlined.BatteryChargingFull", "M15.67 4H14V2h-4v2H8.33C7.6 4 7 4.6 7 5.33v15.33C7 21.4 7.6 22 8.33 22h7.33c0.74 0 1.34 -0.6 1.34 -1.33V5.33C17 4.6 16.4 4 15.67 4ZM11 20v-5.5H9L13 7v5.5h2L11 20Z") }
        val BatteryStd: ImageVector by lazy { buildIcon("Outlined.BatteryStd", "M15.67 4H14V2h-4v2H8.33C7.6 4 7 4.6 7 5.33v15.33C7 21.4 7.6 22 8.33 22h7.33c0.74 0 1.34 -0.6 1.34 -1.33V5.33C17 4.6 16.4 4 15.67 4Z") }
        val Bolt: ImageVector by lazy { buildIcon("Outlined.Bolt", "M11 21h-1l1 -7H7.5c-0.88 0 -0.33 -0.75 -0.31 -0.78C8.48 10.94 10.42 7.54 13.01 3h1l-1 7h3.51c0.4 0 0.62 0.19 0.4 0.66C12.97 17.55 11 21 11 21Z") }
        val BugReport: ImageVector by lazy { buildIcon("Outlined.BugReport", "M20 8h-2.81c-0.45 -0.78 -1.07 -1.45 -1.82 -1.96L17 4.41L15.59 3l-2.17 2.17C12.96 5.06 12.49 5 12 5s-0.96 0.06 -1.41 0.17L8.41 3L7 4.41l1.62 1.63C7.88 6.55 7.26 7.22 6.81 8L4 8v2h2.09c-0.05 0.33 -0.09 0.66 -0.09 1v1L4 12v2h2v1c0 0.34 0.04 0.67 0.09 1L4 16v2h2.81c1.04 1.79 2.97 3 5.19 3s4.15 -1.21 5.19 -3L20 18v-2h-2.09c0.05 -0.33 0.09 -0.66 0.09 -1v-1h2v-2h-2v-1c0 -0.34 -0.04 -0.67 -0.09 -1L20 10L20 8ZM16 12v3c0 0.22 -0.03 0.47 -0.07 0.7l-0.1 0.65l-0.37 0.65c-0.72 1.24 -2.04 2 -3.46 2s-2.74 -0.77 -3.46 -2l-0.37 -0.64l-0.1 -0.65C8.03 15.48 8 15.23 8 15v-4c0 -0.23 0.03 -0.48 0.07 -0.7l0.1 -0.65l0.37 -0.65c0.3 -0.52 0.72 -0.97 1.21 -1.31l0.57 -0.39l0.74 -0.18c0.31 -0.08 0.63 -0.12 0.94 -0.12c0.32 0 0.63 0.04 0.95 0.12l0.68 0.16l0.61 0.42c0.5 0.34 0.91 0.78 1.21 1.31l0.38 0.65l0.1 0.65c0.04 0.22 0.07 0.47 0.07 0.69v1ZM10 14h4v2h-4ZM10 10h4v2h-4Z") }
        val CloudOff: ImageVector by lazy { buildIcon("Outlined.CloudOff", "M24 15c0 -2.64 -2.05 -4.78 -4.65 -4.96C18.67 6.59 15.64 4 12 4c-1.33 0 -2.57 0.36 -3.65 0.97l1.49 1.49C10.51 6.17 11.23 6 12 6c3.04 0 5.5 2.46 5.5 5.5v0.5H19c1.66 0 3 1.34 3 3c0 0.99 -0.48 1.85 -1.21 2.4l1.41 1.41c1.09 -0.92 1.8 -2.27 1.8 -3.81ZM4.41 3.86L3 5.27l2.77 2.77h-0.42C2.34 8.36 0 10.91 0 14c0 3.31 2.69 6 6 6h11.73l2 2l1.41 -1.41L4.41 3.86ZM6 18c-2.21 0 -4 -1.79 -4 -4s1.79 -4 4 -4h1.73l8 8H6Z") }
        val CloudQueue: ImageVector by lazy { buildIcon("Outlined.CloudQueue", "M19.35 10.04C18.67 6.59 15.64 4 12 4C9.11 4 6.6 5.64 5.35 8.04C2.34 8.36 0 10.91 0 14c0 3.31 2.69 6 6 6h13c2.76 0 5 -2.24 5 -5c0 -2.64 -2.05 -4.78 -4.65 -4.96ZM19 18H6c-2.21 0 -4 -1.79 -4 -4s1.79 -4 4 -4h0.71C7.37 7.69 9.48 6 12 6c3.04 0 5.5 2.46 5.5 5.5v0.5H19c1.66 0 3 1.34 3 3s-1.34 3 -3 3Z") }
        val Code: ImageVector by lazy { buildIcon("Outlined.Code", "M9.4 16.6L4.8 12l4.6 -4.6L8 6l-6 6l6 6l1.4 -1.4ZM14.6 16.6l4.6 -4.6l-4.6 -4.6L16 6l6 6l-6 6l-1.4 -1.4Z") }
        val ContentCopy: ImageVector by lazy { buildIcon("Outlined.ContentCopy", "M16 1L4 1c-1.1 0 -2 0.9 -2 2v14h2L4 3h12L16 1ZM19 5L8 5c-1.1 0 -2 0.9 -2 2v14c0 1.1 0.9 2 2 2h11c1.1 0 2 -0.9 2 -2L21 7c0 -1.1 -0.9 -2 -2 -2ZM19 21L8 21L8 7h11v14Z") }
        val Dashboard: ImageVector by lazy { buildIcon("Outlined.Dashboard", "M19 5v2h-4L15 5h4M9 5v6L5 11L5 5h4m10 8v6h-4v-6h4M9 17v2L5 19v-2h4M21 3h-8v6h8L21 3ZM11 3L3 3v10h8L11 3ZM21 11h-8v10h8L21 11ZM11 15L3 15v6h8v-6Z") }
        val DashboardCustomize: ImageVector by lazy { buildMultiPathIcon("Outlined.DashboardCustomize", listOf(IconPath("M3 11h8V3H3V11ZM5 5h4v4H5V5Z", evenOdd = false), IconPath("M13 3v8h8V3H13ZM19 9h-4V5h4V9Z", evenOdd = false), IconPath("M3 21h8v-8H3V21ZM5 15h4v4H5V15Z", evenOdd = false), IconPath("M18 13l-2 0l0 3l-3 0l0 2l3 0l0 3l2 0l0 -3l3 0l0 -2l-3 0Z", evenOdd = false))) }
        val DeleteOutline: ImageVector by lazy { buildIcon("Outlined.DeleteOutline", "M6 19c0 1.1 0.9 2 2 2h8c1.1 0 2 -0.9 2 -2L18 7L6 7v12ZM8 9h8v10L8 19L8 9ZM15.5 4l-1 -1h-5l-1 1L5 4v2h14L19 4h-3.5Z") }
        val Description: ImageVector by lazy { buildIcon("Outlined.Description", "M8 16h8v2L8 18ZM8 12h8v2L8 14ZM14 2L6 2c-1.1 0 -2 0.9 -2 2v16c0 1.1 0.89 2 1.99 2L18 22c1.1 0 2 -0.9 2 -2L20 8l-6 -6ZM18 20L6 20L6 4h7v5h5v11Z") }
        val DeveloperBoard: ImageVector by lazy { buildIcon("Outlined.DeveloperBoard", "M22 9L22 7h-2L20 5c0 -1.1 -0.9 -2 -2 -2L4 3c-1.1 0 -2 0.9 -2 2v14c0 1.1 0.9 2 2 2h14c1.1 0 2 -0.9 2 -2v-2h2v-2h-2v-2h2v-2h-2L20 9h2ZM18 19L4 19L4 5h14v14ZM6 13h5v4L6 17v-4ZM12 7h4v3h-4L12 7ZM6 7h5v5L6 12L6 7ZM12 11h4v6h-4v-6Z") }
        val Devices: ImageVector by lazy { buildIcon("Outlined.Devices", "M4 6h18L22 4L4 4c-1.1 0 -2 0.9 -2 2v11L0 17v3h14v-3L4 17L4 6ZM23 8h-6c-0.55 0 -1 0.45 -1 1v10c0 0.55 0.45 1 1 1h6c0.55 0 1 -0.45 1 -1L24 9c0 -0.55 -0.45 -1 -1 -1ZM22 17h-4v-7h4v7Z") }
        val DisplaySettings: ImageVector by lazy { buildMultiPathIcon("Outlined.DisplaySettings", listOf(IconPath("M20 3H4C2.89 3 2 3.89 2 5v12c0 1.1 0.89 2 2 2h4v2h8v-2h4c1.1 0 2 -0.9 2 -2V5C22 3.89 21.1 3 20 3ZM20 17H4V5h16V17Z", evenOdd = false), IconPath("M6 8.25h8v1.5h-8Z", evenOdd = false), IconPath("M16.5 9.75l1.5 0l0 -1.5l-1.5 0l0 -1.25l-1.5 0l0 4l1.5 0Z", evenOdd = false), IconPath("M10 12.25h8v1.5h-8Z", evenOdd = false), IconPath("M7.5 15l1.5 0l0 -4l-1.5 0l0 1.25l-1.5 0l0 1.5l1.5 0Z", evenOdd = false))) }
        val Download: ImageVector by lazy { buildIcon("Outlined.Download", "M19 9h-4L15 3L9 3v6L5 9l7 7l7 -7ZM11 11L11 5h2v6h1.17L12 13.17L9.83 11L11 11ZM5 18h14v2L5 20Z") }
        val ErrorOutline: ImageVector by lazy { buildIcon("Outlined.ErrorOutline", "M11 15h2v2h-2v-2ZM11 7h2v6h-2L11 7ZM11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2ZM12 20c-4.42 0 -8 -3.58 -8 -8s3.58 -8 8 -8s8 3.58 8 8s-3.58 8 -8 8Z") }
        val FileOpen: ImageVector by lazy { buildIcon("Outlined.FileOpen", "M15 22H6c-1.1 0 -2 -0.9 -2 -2V4c0 -1.1 0.9 -2 2 -2h8l6 6v6h-2V9h-5V4H6v16h9V22ZM19 21.66l0 -2.24l2.95 2.95l1.41 -1.41L20.41 18h2.24v-2H17v5.66H19Z") }
        val FolderZip: ImageVector by lazy { buildIcon("Outlined.FolderZip", "M20 6h-8l-2 -2H4C2.9 4 2.01 4.9 2.01 6L2 18c0 1.1 0.9 2 2 2h16c1.1 0 2 -0.9 2 -2V8C22 6.9 21.1 6 20 6ZM16 16h2v-2h-2v-2h2v-2h-2V8h4v10h-4V16ZM16 16h-2v2H4V6h5.17l2 2H14v2h2v2h-2v2h2V16Z") }
        val Groups: ImageVector by lazy { buildIcon("Outlined.Groups", "M4 13c1.1 0 2 -0.9 2 -2c0 -1.1 -0.9 -2 -2 -2s-2 0.9 -2 2C2 12.1 2.9 13 4 13ZM5.13 14.1C4.76 14.04 4.39 14 4 14c-0.99 0 -1.93 0.21 -2.78 0.58C0.48 14.9 0 15.62 0 16.43V18l4.5 0v-1.61C4.5 15.56 4.73 14.78 5.13 14.1ZM20 13c1.1 0 2 -0.9 2 -2c0 -1.1 -0.9 -2 -2 -2s-2 0.9 -2 2C18 12.1 18.9 13 20 13ZM24 16.43c0 -0.81 -0.48 -1.53 -1.22 -1.85C21.93 14.21 20.99 14 20 14c-0.39 0 -0.76 0.04 -1.13 0.1c0.4 0.68 0.63 1.46 0.63 2.29V18l4.5 0V16.43ZM16.24 13.65c-1.17 -0.52 -2.61 -0.9 -4.24 -0.9c-1.63 0 -3.07 0.39 -4.24 0.9C6.68 14.13 6 15.21 6 16.39V18h12v-1.61C18 15.21 17.32 14.13 16.24 13.65ZM8.07 16c0.09 -0.23 0.13 -0.39 0.91 -0.69c0.97 -0.38 1.99 -0.56 3.02 -0.56s2.05 0.18 3.02 0.56c0.77 0.3 0.81 0.46 0.91 0.69H8.07ZM12 8c0.55 0 1 0.45 1 1s-0.45 1 -1 1s-1 -0.45 -1 -1S11.45 8 12 8M12 6c-1.66 0 -3 1.34 -3 3c0 1.66 1.34 3 3 3s3 -1.34 3 -3C15 7.34 13.66 6 12 6L12 6Z") }
        val InstallMobile: ImageVector by lazy { buildMultiPathIcon("Outlined.InstallMobile", listOf(IconPath("M17 18H7V6h7V4H7V3h7V1.01L7 1C5.9 1 5 1.9 5 3v18c0 1.1 0.9 2 2 2h10c1.1 0 2 -0.9 2 -2v-5h-2V18ZM17 21H7v-1h10V21Z", evenOdd = false), IconPath("M18 14l5 -5l-1.41 -1.41l-2.59 2.58l0 -7.17l-2 0l0 7.17l-2.59 -2.58l-1.41 1.41Z", evenOdd = false))) }
        val Key: ImageVector by lazy { buildIcon("Outlined.Key", "M21 10h-8.35C11.83 7.67 9.61 6 7 6c-3.31 0 -6 2.69 -6 6s2.69 6 6 6c2.61 0 4.83 -1.67 5.65 -4H13l2 2l2 -2l2 2l4 -4.04L21 10ZM7 15c-1.65 0 -3 -1.35 -3 -3c0 -1.65 1.35 -3 3 -3s3 1.35 3 3C10 13.65 8.65 15 7 15Z") }
        val Lightbulb: ImageVector by lazy { buildIcon("Outlined.Lightbulb", "M9 21c0 0.55 0.45 1 1 1h4c0.55 0 1 -0.45 1 -1v-1L9 20v1ZM12 2C8.14 2 5 5.14 5 9c0 2.38 1.19 4.47 3 5.74L8 17c0 0.55 0.45 1 1 1h6c0.55 0 1 -0.45 1 -1v-2.26c1.81 -1.27 3 -3.36 3 -5.74c0 -3.86 -3.14 -7 -7 -7ZM14.85 13.1l-0.85 0.6L14 16h-4v-2.3l-0.85 -0.6C7.8 12.16 7 10.63 7 9c0 -2.76 2.24 -5 5 -5s5 2.24 5 5c0 1.63 -0.8 3.16 -2.15 4.1Z") }
        val Memory: ImageVector by lazy { buildIcon("Outlined.Memory", "M15 9L9 9v6h6L15 9ZM13 13h-2v-2h2v2ZM21 11L21 9h-2L19 7c0 -1.1 -0.9 -2 -2 -2h-2L15 3h-2v2h-2L11 3L9 3v2L7 5c-1.1 0 -2 0.9 -2 2v2L3 9v2h2v2L3 13v2h2v2c0 1.1 0.9 2 2 2h2v2h2v-2h2v2h2v-2h2c1.1 0 2 -0.9 2 -2v-2h2v-2h-2v-2h2ZM17 17L7 17L7 7h10v10Z") }
        val NetworkCheck: ImageVector by lazy { buildIcon("Outlined.NetworkCheck", "M15.9 5c-0.17 0 -0.32 0.09 -0.41 0.23l-0.07 0.15l-5.18 11.65c-0.16 0.29 -0.26 0.61 -0.26 0.96c0 1.11 0.9 2.01 2.01 2.01c0.96 0 1.77 -0.68 1.96 -1.59l0.01 -0.03L16.4 5.5c0 -0.28 -0.22 -0.5 -0.5 -0.5ZM1 9l2 2c2.88 -2.88 6.79 -4.08 10.53 -3.62l1.19 -2.68C9.89 3.84 4.74 5.27 1 9ZM21 11l2 -2c-1.64 -1.64 -3.55 -2.82 -5.59 -3.57l-0.53 2.82c1.5 0.62 2.9 1.53 4.12 2.75ZM17 15l2 -2c-0.8 -0.8 -1.7 -1.42 -2.66 -1.89l-0.55 2.92c0.42 0.27 0.83 0.59 1.21 0.97ZM5 13l2 2c1.13 -1.13 2.56 -1.79 4.03 -2l1.28 -2.88c-2.63 -0.08 -5.3 0.87 -7.31 2.88Z") }
        val NotificationsActive: ImageVector by lazy { buildIcon("Outlined.NotificationsActive", "M12 22c1.1 0 2 -0.9 2 -2h-4c0 1.1 0.9 2 2 2ZM18 16v-5c0 -3.07 -1.63 -5.64 -4.5 -6.32L13.5 4c0 -0.83 -0.67 -1.5 -1.5 -1.5s-1.5 0.67 -1.5 1.5v0.68C7.64 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2 -2ZM16 17L8 17v-6c0 -2.48 1.51 -4.5 4 -4.5s4 2.02 4 4.5v6ZM7.58 4.08L6.15 2.65C3.75 4.48 2.17 7.3 2.03 10.5h2c0.15 -2.65 1.51 -4.97 3.55 -6.42ZM19.97 10.5h2c-0.15 -3.2 -1.73 -6.02 -4.12 -7.85l-1.42 1.43c2.02 1.45 3.39 3.77 3.54 6.42Z") }
        val Palette: ImageVector by lazy { buildMultiPathIcon("Outlined.Palette", listOf(IconPath("M12 22C6.49 22 2 17.51 2 12S6.49 2 12 2s10 4.04 10 9c0 3.31 -2.69 6 -6 6h-1.77c-0.28 0 -0.5 0.22 -0.5 0.5c0 0.12 0.05 0.23 0.13 0.33c0.41 0.47 0.64 1.06 0.64 1.67C14.5 20.88 13.38 22 12 22ZM12 4c-4.41 0 -8 3.59 -8 8s3.59 8 8 8c0.28 0 0.5 -0.22 0.5 -0.5c0 -0.16 -0.08 -0.28 -0.14 -0.35c-0.41 -0.46 -0.63 -1.05 -0.63 -1.65c0 -1.38 1.12 -2.5 2.5 -2.5H16c2.21 0 4 -1.79 4 -4C20 7.14 16.41 4 12 4Z", evenOdd = false), IconPath("M6.5 11.5m-1.5 0a1.5 1.5 0 1 1 3 0a1.5 1.5 0 1 1 -3 0", evenOdd = false), IconPath("M9.5 7.5m-1.5 0a1.5 1.5 0 1 1 3 0a1.5 1.5 0 1 1 -3 0", evenOdd = false), IconPath("M14.5 7.5m-1.5 0a1.5 1.5 0 1 1 3 0a1.5 1.5 0 1 1 -3 0", evenOdd = false), IconPath("M17.5 11.5m-1.5 0a1.5 1.5 0 1 1 3 0a1.5 1.5 0 1 1 -3 0", evenOdd = false))) }
        val PhoneAndroid: ImageVector by lazy { buildIcon("Outlined.PhoneAndroid", "M16 1L8 1C6.34 1 5 2.34 5 4v16c0 1.66 1.34 3 3 3h8c1.66 0 3 -1.34 3 -3L19 4c0 -1.66 -1.34 -3 -3 -3ZM17 18L7 18L7 4h10v14ZM14 21h-4v-1h4v1Z") }
        val PictureAsPdf: ImageVector by lazy { buildIcon("Outlined.PictureAsPdf", "M20 2L8 2c-1.1 0 -2 0.9 -2 2v12c0 1.1 0.9 2 2 2h12c1.1 0 2 -0.9 2 -2L22 4c0 -1.1 -0.9 -2 -2 -2ZM20 16L8 16L8 4h12v12ZM4 6L2 6v14c0 1.1 0.9 2 2 2h14v-2L4 20L4 6ZM16 12L16 9c0 -0.55 -0.45 -1 -1 -1h-2v5h2c0.55 0 1 -0.45 1 -1ZM14 9h1v3h-1L14 9ZM18 11h1v-1h-1L18 9h1L19 8h-2v5h1ZM10 11h1c0.55 0 1 -0.45 1 -1L12 9c0 -0.55 -0.45 -1 -1 -1L9 8v5h1v-2ZM10 9h1v1h-1L10 9Z") }
        val PrivacyTip: ImageVector by lazy { buildIcon("Outlined.PrivacyTip", "M12 3.19l7 3.11V11c0 4.52 -2.98 8.69 -7 9.93C7.98 19.69 5 15.52 5 11V6.3L12 3.19M12 1L3 5v6c0 5.55 3.84 10.74 9 12c5.16 -1.26 9 -6.45 9 -12V5L12 1L12 1ZM11 7h2v2h-2V7ZM11 11h2v6h-2V11Z") }
        val Public: ImageVector by lazy { buildIcon("Outlined.Public", "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10s10 -4.48 10 -10S17.52 2 12 2ZM4 12c0 -0.61 0.08 -1.21 0.21 -1.78L8.99 15v1c0 1.1 0.9 2 2 2v1.93C7.06 19.43 4 16.07 4 12ZM17.89 17.4c-0.26 -0.81 -1 -1.4 -1.9 -1.4h-1v-3c0 -0.55 -0.45 -1 -1 -1h-6v-2h2c0.55 0 1 -0.45 1 -1L10.99 7h2c1.1 0 2 -0.9 2 -2v-0.41C17.92 5.77 20 8.65 20 12c0 2.08 -0.81 3.98 -2.11 5.4Z") }
        val RestartAlt: ImageVector by lazy { buildIcon("Outlined.RestartAlt", "M6 13c0 -1.65 0.67 -3.15 1.76 -4.24L6.34 7.34C4.9 8.79 4 10.79 4 13c0 4.08 3.05 7.44 7 7.93v-2.02C8.17 18.43 6 15.97 6 13ZM20 13c0 -4.42 -3.58 -8 -8 -8c-0.06 0 -0.12 0.01 -0.18 0.01l1.09 -1.09L11.5 2.5L8 6l3.5 3.5l1.41 -1.41l-1.08 -1.08C11.89 7.01 11.95 7 12 7c3.31 0 6 2.69 6 6c0 2.97 -2.17 5.43 -5 5.91v2.02C16.95 20.44 20 17.08 20 13Z") }
        val SdStorage: ImageVector by lazy { buildIcon("Outlined.SdStorage", "M18 4v16L6 20L6 8.83L10.83 4L18 4m0 -2h-8L4 8v12c0 1.1 0.9 2 2 2h12c1.1 0 2 -0.9 2 -2L20 4c0 -1.1 -0.9 -2 -2 -2ZM9 7h2v4L9 11ZM12 7h2v4h-2ZM15 7h2v4h-2Z") }
        val Security: ImageVector by lazy { buildIcon("Outlined.Security", "M12 1L3 5v6c0 5.55 3.84 10.74 9 12c5.16 -1.26 9 -6.45 9 -12L21 5l-9 -4ZM12 11.99h7c-0.53 4.12 -3.28 7.79 -7 8.94L12 12L5 12L5 6.3l7 -3.11v8.8Z") }
        val Sensors: ImageVector by lazy { buildIcon("Outlined.Sensors", "M7.76 16.24C6.67 15.16 6 13.66 6 12s0.67 -3.16 1.76 -4.24l1.42 1.42C8.45 9.9 8 10.9 8 12c0 1.1 0.45 2.1 1.17 2.83L7.76 16.24ZM16.24 16.24C17.33 15.16 18 13.66 18 12s-0.67 -3.16 -1.76 -4.24l-1.42 1.42C15.55 9.9 16 10.9 16 12c0 1.1 -0.45 2.1 -1.17 2.83L16.24 16.24ZM12 10c-1.1 0 -2 0.9 -2 2s0.9 2 2 2s2 -0.9 2 -2S13.1 10 12 10ZM20 12c0 2.21 -0.9 4.21 -2.35 5.65l1.42 1.42C20.88 17.26 22 14.76 22 12s-1.12 -5.26 -2.93 -7.07l-1.42 1.42C19.1 7.79 20 9.79 20 12ZM6.35 6.35L4.93 4.93C3.12 6.74 2 9.24 2 12s1.12 5.26 2.93 7.07l1.42 -1.42C4.9 16.21 4 14.21 4 12S4.9 7.79 6.35 6.35Z") }
        val SettingsEthernet: ImageVector by lazy { buildIcon("Outlined.SettingsEthernet", "M7.77 6.76L6.23 5.48L0.82 12l5.41 6.52l1.54 -1.28L3.42 12l4.35 -5.24ZM7 13h2v-2L7 11v2ZM17 11h-2v2h2v-2ZM11 13h2v-2h-2v2ZM17.77 5.48l-1.54 1.28L20.58 12l-4.35 5.24l1.54 1.28L23.18 12l-5.41 -6.52Z") }
        val Shield: ImageVector by lazy { buildIcon("Outlined.Shield", "M12 2L4 5v6.09c0 5.05 3.41 9.76 8 10.91c4.59 -1.15 8 -5.86 8 -10.91V5L12 2ZM18 11.09c0 4 -2.55 7.7 -6 8.83c-3.45 -1.13 -6 -4.82 -6 -8.83v-4.7l6 -2.25l6 2.25V11.09Z") }
        val SignalCellularAlt: ImageVector by lazy { buildIcon("Outlined.SignalCellularAlt", "M17 4h3v16h-3L17 4ZM5 14h3v6L5 20v-6ZM11 9h3v11h-3L11 9Z") }
        val Speed: ImageVector by lazy { buildMultiPathIcon("Outlined.Speed", listOf(IconPath("M20.38 8.57l-1.23 1.85a8 8 0 0 1 -0.22 7.58H5.07A8 8 0 0 1 15.58 6.85l1.85 -1.23A10 10 0 0 0 3.35 19a2 2 0 0 0 1.72 1h13.85a2 2 0 0 0 1.74 -1a10 10 0 0 0 -0.27 -10.44Z", evenOdd = false), IconPath("M10.59 15.41a2 2 0 0 0 2.83 0l5.66 -8.49l-8.49 5.66a2 2 0 0 0 0 2.83Z", evenOdd = false))) }
        val Stop: ImageVector by lazy { buildIcon("Outlined.Stop", "M16 8v8H8V8h8m2 -2H6v12h12V6Z") }
        val Storage: ImageVector by lazy { buildIcon("Outlined.Storage", "M2 20h20v-4L2 16v4ZM4 17h2v2L4 19v-2ZM2 4v4h20L22 4L2 4ZM6 7L4 7L4 5h2v2ZM2 14h20v-4L2 10v4ZM4 11h2v2L4 13v-2Z") }
        val SystemUpdate: ImageVector by lazy { buildIcon("Outlined.SystemUpdate", "M17 1.01L7 1c-1.1 0 -2 0.9 -2 2v18c0 1.1 0.9 2 2 2h10c1.1 0 2 -0.9 2 -2L19 3c0 -1.1 -0.9 -1.99 -2 -1.99ZM17 19L7 19L7 5h10v14ZM16 13h-3L13 8h-2v5L8 13l4 4l4 -4Z") }
        val Terminal: ImageVector by lazy { buildIcon("Outlined.Terminal", "M20 4H4C2.89 4 2 4.9 2 6v12c0 1.1 0.89 2 2 2h16c1.1 0 2 -0.9 2 -2V6C22 4.9 21.11 4 20 4ZM20 18H4V8h16V18ZM18 17h-6v-2h6V17ZM7.5 17l-1.41 -1.41L8.67 13l-2.59 -2.59L7.5 9l4 4L7.5 17Z") }
        val Timeline: ImageVector by lazy { buildIcon("Outlined.Timeline", "M23 8c0 1.1 -0.9 2 -2 2c-0.18 0 -0.35 -0.02 -0.51 -0.07l-3.56 3.55C16.98 13.64 17 13.82 17 14c0 1.1 -0.9 2 -2 2s-2 -0.9 -2 -2c0 -0.18 0.02 -0.36 0.07 -0.52l-2.55 -2.55C10.36 10.98 10.18 11 10 11c-0.18 0 -0.36 -0.02 -0.52 -0.07l-4.55 4.56C4.98 15.65 5 15.82 5 16c0 1.1 -0.9 2 -2 2s-2 -0.9 -2 -2s0.9 -2 2 -2c0.18 0 0.35 0.02 0.51 0.07l4.56 -4.55C8.02 9.36 8 9.18 8 9c0 -1.1 0.9 -2 2 -2s2 0.9 2 2c0 0.18 -0.02 0.36 -0.07 0.52l2.55 2.55C14.64 12.02 14.82 12 15 12c0.18 0 0.36 0.02 0.52 0.07l3.55 -3.56C19.02 8.35 19 8.18 19 8c0 -1.1 0.9 -2 2 -2S23 6.9 23 8Z") }
        val Timer: ImageVector by lazy { buildIcon("Outlined.Timer", "M15 1H9v2h6V1ZM11 14h2V8h-2V14ZM19.03 7.39l1.42 -1.42c-0.43 -0.51 -0.9 -0.99 -1.41 -1.41l-1.42 1.42C16.07 4.74 14.12 4 12 4c-4.97 0 -9 4.03 -9 9s4.02 9 9 9s9 -4.03 9 -9C21 10.88 20.26 8.93 19.03 7.39ZM12 20c-3.87 0 -7 -3.13 -7 -7s3.13 -7 7 -7s7 3.13 7 7S15.87 20 12 20Z") }
        val Tune: ImageVector by lazy { buildIcon("Outlined.Tune", "M3 17v2h6v-2L3 17ZM3 5v2h10L13 5L3 5ZM13 21v-2h8v-2h-8v-2h-2v6h2ZM7 9v2L3 11v2h4v2h2L9 9L7 9ZM21 13v-2L11 11v2h10ZM15 9h2L17 7h4L21 5h-4L17 3h-2v6Z") }
        val Usb: ImageVector by lazy { buildIcon("Outlined.Usb", "M15 7v4h1v2h-3V5h2l-3 -4l-3 4h2v8H8v-2.07c0.7 -0.37 1.2 -1.08 1.2 -1.93c0 -1.21 -0.99 -2.2 -2.2 -2.2S4.8 7.79 4.8 9c0 0.85 0.5 1.56 1.2 1.93V13c0 1.11 0.89 2 2 2h3v3.05c-0.71 0.37 -1.2 1.1 -1.2 1.95c0 1.22 0.99 2.2 2.2 2.2s2.2 -0.98 2.2 -2.2c0 -0.85 -0.49 -1.58 -1.2 -1.95V15h3c1.11 0 2 -0.89 2 -2v-2h1V7h-4Z") }
        val VerifiedUser: ImageVector by lazy { buildIcon("Outlined.VerifiedUser", "M12 1L3 5v6c0 5.55 3.84 10.74 9 12c5.16 -1.26 9 -6.45 9 -12L21 5l-9 -4ZM19 11c0 4.52 -2.98 8.69 -7 9.93c-4.02 -1.24 -7 -5.41 -7 -9.93L5 6.3l7 -3.11l7 3.11L19 11ZM7.41 11.59L6 13l4 4l8 -8l-1.41 -1.42L10 14.17Z") }
        val Visibility: ImageVector by lazy { buildIcon("Outlined.Visibility", "M12 6c3.79 0 7.17 2.13 8.82 5.5C19.17 14.87 15.79 17 12 17s-7.17 -2.13 -8.82 -5.5C4.83 8.13 8.21 6 12 6m0 -2C7 4 2.73 7.11 1 11.5C2.73 15.89 7 19 12 19s9.27 -3.11 11 -7.5C21.27 7.11 17 4 12 4ZM12 9c1.38 0 2.5 1.12 2.5 2.5S13.38 14 12 14s-2.5 -1.12 -2.5 -2.5S10.62 9 12 9m0 -2c-2.48 0 -4.5 2.02 -4.5 4.5S9.52 16 12 16s4.5 -2.02 4.5 -4.5S14.48 7 12 7Z") }
        val VisibilityOff: ImageVector by lazy { buildIcon("Outlined.VisibilityOff", "M12 6c3.79 0 7.17 2.13 8.82 5.5c-0.59 1.22 -1.42 2.27 -2.41 3.12l1.41 1.41c1.39 -1.23 2.49 -2.77 3.18 -4.53C21.27 7.11 17 4 12 4c-1.27 0 -2.49 0.2 -3.64 0.57l1.65 1.65C10.66 6.09 11.32 6 12 6ZM10.93 7.14L13 9.21c0.57 0.25 1.03 0.71 1.28 1.28l2.07 2.07c0.08 -0.34 0.14 -0.7 0.14 -1.07C16.5 9.01 14.48 7 12 7c-0.37 0 -0.72 0.05 -1.07 0.14ZM2.01 3.87l2.68 2.68C3.06 7.83 1.77 9.53 1 11.5C2.73 15.89 7 19 12 19c1.52 0 2.98 -0.29 4.32 -0.82l3.42 3.42l1.41 -1.41L3.42 2.45L2.01 3.87ZM9.51 11.37l2.61 2.61c-0.04 0.01 -0.08 0.02 -0.12 0.02c-1.38 0 -2.5 -1.12 -2.5 -2.5c0 -0.05 0.01 -0.08 0.01 -0.13ZM6.11 7.97l1.75 1.75c-0.23 0.55 -0.36 1.15 -0.36 1.78c0 2.48 2.02 4.5 4.5 4.5c0.63 0 1.23 -0.13 1.77 -0.36l0.98 0.98c-0.88 0.24 -1.8 0.38 -2.75 0.38c-3.79 0 -7.17 -2.13 -8.82 -5.5c0.7 -1.43 1.72 -2.61 2.93 -3.53Z") }
        val VpnLock: ImageVector by lazy { buildIcon("Outlined.VpnLock", "M18.92 12c0.04 0.33 0.08 0.66 0.08 1c0 2.08 -0.8 3.97 -2.1 5.39c-0.26 -0.81 -1 -1.39 -1.9 -1.39h-1v-3c0 -0.55 -0.45 -1 -1 -1L7 13v-2h2c0.55 0 1 -0.45 1 -1L10 8h2c1.1 0 2 -0.9 2 -2L14 3.46c-0.95 -0.3 -1.95 -0.46 -3 -0.46C5.48 3 1 7.48 1 13s4.48 10 10 10s10 -4.48 10 -10c0 -0.34 -0.02 -0.67 -0.05 -1h-2.03ZM10 20.93c-3.95 -0.49 -7 -3.85 -7 -7.93c0 -0.62 0.08 -1.21 0.21 -1.79L8 16v1c0 1.1 0.9 2 2 2v1.93ZM22 4v-0.5C22 2.12 20.88 1 19.5 1S17 2.12 17 3.5L17 4c-0.55 0 -1 0.45 -1 1v4c0 0.55 0.45 1 1 1h5c0.55 0 1 -0.45 1 -1L23 5c0 -0.55 -0.45 -1 -1 -1ZM21 4h-3v-0.5c0 -0.83 0.67 -1.5 1.5 -1.5s1.5 0.67 1.5 1.5L21 4Z") }
        val WavingHand: ImageVector by lazy { buildIcon("Outlined.WavingHand", "M7.03 4.95L3.49 8.49c-3.32 3.32 -3.32 8.7 0 12.02s8.7 3.32 12.02 0l6.01 -6.01c0.97 -0.97 0.97 -2.56 0 -3.54c-0.12 -0.12 -0.25 -0.23 -0.39 -0.32l0.39 -0.39c0.97 -0.97 0.97 -2.56 0 -3.54c-0.16 -0.16 -0.35 -0.3 -0.54 -0.41c0.4 -0.92 0.23 -2.02 -0.52 -2.77c-0.87 -0.87 -2.22 -0.96 -3.2 -0.28c-0.1 -0.15 -0.21 -0.29 -0.34 -0.42c-0.97 -0.97 -2.56 -0.97 -3.54 0l-2.51 2.51c-0.09 -0.14 -0.2 -0.27 -0.32 -0.39C9.58 3.98 8 3.98 7.03 4.95ZM8.44 6.37c0.2 -0.2 0.51 -0.2 0.71 0c0.2 0.2 0.2 0.51 0 0.71l-3.18 3.18c1.17 1.17 1.17 3.07 0 4.24l1.41 1.41c1.45 -1.45 1.82 -3.57 1.12 -5.36l6.3 -6.3c0.2 -0.2 0.51 -0.2 0.71 0s0.2 0.51 0 0.71l-4.6 4.6l1.41 1.41l6.01 -6.01c0.2 -0.2 0.51 -0.2 0.71 0c0.2 0.2 0.2 0.51 0 0.71l-6.01 6.01l1.41 1.41l4.95 -4.95c0.2 -0.2 0.51 -0.2 0.71 0c0.2 0.2 0.2 0.51 0 0.71l-5.66 5.66l1.41 1.41l3.54 -3.54c0.2 -0.2 0.51 -0.2 0.71 0c0.2 0.2 0.2 0.51 0 0.71L14.1 19.1c-2.54 2.54 -6.65 2.54 -9.19 0s-2.54 -6.65 0 -9.19L8.44 6.37ZM23 17c0 3.31 -2.69 6 -6 6v-1.5c2.48 0 4.5 -2.02 4.5 -4.5H23ZM1 7c0 -3.31 2.69 -6 6 -6v1.5C4.52 2.5 2.5 4.52 2.5 7H1Z") }
        val Wifi: ImageVector by lazy { buildIcon("Outlined.Wifi", "M1 9l2 2c4.97 -4.97 13.03 -4.97 18 0l2 -2C16.93 2.93 7.08 2.93 1 9ZM9 17l3 3l3 -3c-1.65 -1.66 -4.34 -1.66 -6 0ZM5 13l2 2c2.76 -2.76 7.24 -2.76 10 0l2 -2C15.14 9.14 8.87 9.14 5 13Z") }
    }

    object Rounded {
        val AccountBalanceWallet: ImageVector by lazy { buildIcon("Rounded.AccountBalanceWallet", "M10 16L10 8c0 -1.1 0.89 -2 2 -2h9L21 5c0 -1.1 -0.9 -2 -2 -2L5 3c-1.11 0 -2 0.9 -2 2v14c0 1.1 0.89 2 2 2h14c1.1 0 2 -0.9 2 -2v-1h-9c-1.11 0 -2 -0.9 -2 -2ZM13 8c-0.55 0 -1 0.45 -1 1v6c0 0.55 0.45 1 1 1h9L22 8h-9ZM16 13.5c-0.83 0 -1.5 -0.67 -1.5 -1.5s0.67 -1.5 1.5 -1.5s1.5 0.67 1.5 1.5s-0.67 1.5 -1.5 1.5Z") }
        val AutoAwesome: ImageVector by lazy { buildIcon("Rounded.AutoAwesome", "M19.46 8l0.79 -1.75L22 5.46c0.39 -0.18 0.39 -0.73 0 -0.91l-1.75 -0.79L19.46 2c-0.18 -0.39 -0.73 -0.39 -0.91 0l-0.79 1.75L16 4.54c-0.39 0.18 -0.39 0.73 0 0.91l1.75 0.79L18.54 8C18.72 8.39 19.28 8.39 19.46 8ZM11.5 9.5L9.91 6C9.56 5.22 8.44 5.22 8.09 6L6.5 9.5L3 11.09c-0.78 0.36 -0.78 1.47 0 1.82l3.5 1.59L8.09 18c0.36 0.78 1.47 0.78 1.82 0l1.59 -3.5l3.5 -1.59c0.78 -0.36 0.78 -1.47 0 -1.82L11.5 9.5ZM18.54 16l-0.79 1.75L16 18.54c-0.39 0.18 -0.39 0.73 0 0.91l1.75 0.79L18.54 22c0.18 0.39 0.73 0.39 0.91 0l0.79 -1.75L22 19.46c0.39 -0.18 0.39 -0.73 0 -0.91l-1.75 -0.79L19.46 16C19.28 15.61 18.72 15.61 18.54 16Z") }
        val Cancel: ImageVector by lazy { buildIcon("Rounded.Cancel", "M12 2C6.47 2 2 6.47 2 12s4.47 10 10 10s10 -4.47 10 -10S17.53 2 12 2ZM16.3 16.3c-0.39 0.39 -1.02 0.39 -1.41 0L12 13.41L9.11 16.3c-0.39 0.39 -1.02 0.39 -1.41 0c-0.39 -0.39 -0.39 -1.02 0 -1.41L10.59 12L7.7 9.11c-0.39 -0.39 -0.39 -1.02 0 -1.41c0.39 -0.39 1.02 -0.39 1.41 0L12 10.59l2.89 -2.89c0.39 -0.39 1.02 -0.39 1.41 0c0.39 0.39 0.39 1.02 0 1.41L13.41 12l2.89 2.89c0.38 0.38 0.38 1.02 0 1.41Z") }
        val ChevronRight: ImageVector by lazy { buildIcon("Rounded.ChevronRight", "M9.29 6.71c-0.39 0.39 -0.39 1.02 0 1.41L13.17 12l-3.88 3.88c-0.39 0.39 -0.39 1.02 0 1.41c0.39 0.39 1.02 0.39 1.41 0l4.59 -4.59c0.39 -0.39 0.39 -1.02 0 -1.41L10.7 6.7c-0.38 -0.38 -1.02 -0.38 -1.41 0.01Z") }
        val ContentCopy: ImageVector by lazy { buildIcon("Rounded.ContentCopy", "M15 20H5V7c0 -0.55 -0.45 -1 -1 -1h0C3.45 6 3 6.45 3 7v13c0 1.1 0.9 2 2 2h10c0.55 0 1 -0.45 1 -1v0C16 20.45 15.55 20 15 20ZM20 16V4c0 -1.1 -0.9 -2 -2 -2H9C7.9 2 7 2.9 7 4v12c0 1.1 0.9 2 2 2h9C19.1 18 20 17.1 20 16ZM18 16H9V4h9V16Z") }
        val DragHandle: ImageVector by lazy { buildIcon("Rounded.DragHandle", "M19 9H5c-0.55 0 -1 0.45 -1 1s0.45 1 1 1h14c0.55 0 1 -0.45 1 -1s-0.45 -1 -1 -1ZM5 15h14c0.55 0 1 -0.45 1 -1s-0.45 -1 -1 -1H5c-0.55 0 -1 0.45 -1 1s0.45 1 1 1Z") }
        val DragIndicator: ImageVector by lazy { buildIcon("Rounded.DragIndicator", "M11 18c0 1.1 -0.9 2 -2 2s-2 -0.9 -2 -2s0.9 -2 2 -2s2 0.9 2 2ZM9 10c-1.1 0 -2 0.9 -2 2s0.9 2 2 2s2 -0.9 2 -2s-0.9 -2 -2 -2ZM9 4c-1.1 0 -2 0.9 -2 2s0.9 2 2 2s2 -0.9 2 -2s-0.9 -2 -2 -2ZM15 8c1.1 0 2 -0.9 2 -2s-0.9 -2 -2 -2s-2 0.9 -2 2s0.9 2 2 2ZM15 10c-1.1 0 -2 0.9 -2 2s0.9 2 2 2s2 -0.9 2 -2s-0.9 -2 -2 -2ZM15 16c-1.1 0 -2 0.9 -2 2s0.9 2 2 2s2 -0.9 2 -2s-0.9 -2 -2 -2Z") }
        val ExpandMore: ImageVector by lazy { buildIcon("Rounded.ExpandMore", "M15.88 9.29L12 13.17L8.12 9.29c-0.39 -0.39 -1.02 -0.39 -1.41 0c-0.39 0.39 -0.39 1.02 0 1.41l4.59 4.59c0.39 0.39 1.02 0.39 1.41 0l4.59 -4.59c0.39 -0.39 0.39 -1.02 0 -1.41c-0.39 -0.38 -1.03 -0.39 -1.42 0Z") }
        val QrCode2: ImageVector by lazy { buildIcon("Rounded.QrCode2", "M15 21h-2v-2h2V21ZM13 14h-2v5h2V14ZM21 12h-2v4h2V12ZM19 10h-2v2h2V10ZM7 12H5v2h2V12ZM5 10H3v2h2V10ZM12 5h2V3h-2V5ZM4.5 4.5v3h3v-3H4.5ZM8 9H4C3.45 9 3 8.55 3 8V4c0 -0.55 0.45 -1 1 -1h4c0.55 0 1 0.45 1 1v4C9 8.55 8.55 9 8 9ZM4.5 16.5v3h3v-3H4.5ZM8 21H4c-0.55 0 -1 -0.45 -1 -1v-4c0 -0.55 0.45 -1 1 -1h4c0.55 0 1 0.45 1 1v4C9 20.55 8.55 21 8 21ZM16.5 4.5v3h3v-3H16.5ZM20 9h-4c-0.55 0 -1 -0.45 -1 -1V4c0 -0.55 0.45 -1 1 -1h4c0.55 0 1 0.45 1 1v4C21 8.55 20.55 9 20 9ZM19 19v-3l-4 0v2h2v3h4v-2H19ZM17 12l-4 0v2h4V12ZM13 10H7v2h2v2h2v-2h2V10ZM14 9V7h-2V5h-2v4L14 9ZM6.75 5.25h-1.5v1.5h1.5V5.25ZM6.75 17.25h-1.5v1.5h1.5V17.25ZM18.75 5.25h-1.5v1.5h1.5V5.25Z") }
    }

    object AutoMirrored {
        object Rounded {
            val HelpOutline: ImageVector by lazy { buildIcon("AutoMirrored.Rounded.HelpOutline", "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10s10 -4.48 10 -10S17.52 2 12 2ZM12 20c-4.41 0 -8 -3.59 -8 -8s3.59 -8 8 -8s8 3.59 8 8s-3.59 8 -8 8ZM11 16h2v2h-2ZM12.61 6.04c-2.06 -0.3 -3.88 0.97 -4.43 2.79c-0.18 0.58 0.26 1.17 0.87 1.17h0.2c0.41 0 0.74 -0.29 0.88 -0.67c0.32 -0.89 1.27 -1.5 2.3 -1.28c0.95 0.2 1.65 1.13 1.57 2.1c-0.1 1.34 -1.62 1.63 -2.45 2.88c0 0.01 -0.01 0.01 -0.01 0.02c-0.01 0.02 -0.02 0.03 -0.03 0.05c-0.09 0.15 -0.18 0.32 -0.25 0.5c-0.01 0.03 -0.03 0.05 -0.04 0.08c-0.01 0.02 -0.01 0.04 -0.02 0.07c-0.12 0.34 -0.2 0.75 -0.2 1.25h2c0 -0.42 0.11 -0.77 0.28 -1.07c0.02 -0.03 0.03 -0.06 0.05 -0.09c0.08 -0.14 0.18 -0.27 0.28 -0.39c0.01 -0.01 0.02 -0.03 0.03 -0.04c0.1 -0.12 0.21 -0.23 0.33 -0.34c0.96 -0.91 2.26 -1.65 1.99 -3.56c-0.24 -1.74 -1.61 -3.21 -3.35 -3.47Z", autoMirror = true) }
            val OpenInNew: ImageVector by lazy { buildIcon("AutoMirrored.Rounded.OpenInNew", "M18 19H6c-0.55 0 -1 -0.45 -1 -1V6c0 -0.55 0.45 -1 1 -1h5c0.55 0 1 -0.45 1 -1s-0.45 -1 -1 -1H5c-1.11 0 -2 0.9 -2 2v14c0 1.1 0.9 2 2 2h14c1.1 0 2 -0.9 2 -2v-6c0 -0.55 -0.45 -1 -1 -1s-1 0.45 -1 1v5c0 0.55 -0.45 1 -1 1ZM14 4c0 0.55 0.45 1 1 1h2.59l-9.13 9.13c-0.39 0.39 -0.39 1.02 0 1.41c0.39 0.39 1.02 0.39 1.41 0L19 6.41V9c0 0.55 0.45 1 1 1s1 -0.45 1 -1V4c0 -0.55 -0.45 -1 -1 -1h-5c-0.55 0 -1 0.45 -1 1Z", autoMirror = true) }
        }
    }
}
