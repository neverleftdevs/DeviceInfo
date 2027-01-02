package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.model.ThemeMode
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BeszelRadius
import com.example.ui.theme.LocalBeszelChartColors
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.rememberReducedMotionEnabled
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Exact Beszel Card container: rounded-lg (12.dp), border-border/60, bg-card, subtle shadow-xs.
 */
@Composable
fun BeszelCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    cornerRadius: Dp = BeszelRadius.Card,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val isAmoled = LocalIsAmoledTheme.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(
            width = if (isAmoled) 0.75.dp else 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isAmoled) 0.85f else 0.78f)
        ),
        shadowElevation = if (isAmoled) 0.dp else 0.5.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Bold geometric wordmark modeled after Beszel's Righteous SVG wordmark (`logo.tsx`).
 * Displays "bonnet" in heavy tight-tracked geometric letterforms with the signature
 * `#747BFF -> #24EB5C` gradient reveal on press.
 */
@Composable
fun BeszelLogoWordmark(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String = "bonnet"
) {
    val chartColors = LocalBeszelChartColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(BeszelRadius.Small))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("beszel_navbar_logo"),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text.uppercase(Locale.US),
            style = TextStyle(
                fontWeight = FontWeight.Black,
                fontSize = 19.sp,
                letterSpacing = 1.6.sp,
                lineHeight = 22.sp,
                brush = if (pressed) {
                    Brush.linearGradient(
                        listOf(chartColors.logoGradientStart, chartColors.logoGradientEnd)
                    )
                } else {
                    SolidColor(scheme.onSurface)
                }
            ),
            maxLines = 1
        )
    }
}

/**
 * Exact Beszel status indicator dot matching `IndicatorDot` and `InfoBar`'s ping beacon.
 */
@Composable
fun BeszelIndicatorDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 8.dp,
    pulse: Boolean = false
) {
    val reducedMotion = rememberReducedMotionEnabled()
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        if (pulse && !reducedMotion) {
            val transition = rememberInfiniteTransition(label = "beszel_ping")
            val scale by transition.animateFloat(
                initialValue = 1f,
                targetValue = 2.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1500, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "ping_scale"
            )
            val alpha by transition.animateFloat(
                initialValue = 0.72f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1500, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "ping_alpha"
            )
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Exact Beszel `TableCellWithMeter`: tabular percentage + horizontal `1em` rounded-sm bar in `bg-muted`.
 */
@Composable
fun BeszelMeterBar(
    percent: Float,
    modifier: Modifier = Modifier,
    labelText: String? = null,
    isActive: Boolean = true,
    barHeight: Dp = 14.dp,
    valueMinWidth: Dp = 42.dp
) {
    val clamped = percent.coerceIn(0f, 100f)
    val chartColors = LocalBeszelChartColors.current
    val fillColor = when {
        !isActive -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
        clamped >= 90f -> chartColors.meterCrit
        clamped >= 65f -> chartColors.meterWarn
        else -> chartColors.meterGood
    }
    val formatted = labelText ?: if (clamped >= 10f) {
        String.format(Locale.US, "%.1f%%", clamped)
    } else {
        String.format(Locale.US, "%.2f%%", clamped)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = formatted,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.widthIn(min = valueMinWidth)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(barHeight)
                .clip(RoundedCornerShape(BeszelRadius.Meter))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            if (clamped > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped / 100f)
                        .height(barHeight)
                        .background(fillColor)
                )
            }
        }
    }
}

/**
 * Exact Beszel floating Navbar (`navbar.tsx`):
 * `h-14 bg-card px-4 border border-border/60 rounded-md mx-4 mt-3 mb-2`.
 */
@Composable
fun BeszelNavbar(
    themeMode: ThemeMode,
    hasUpdateBadge: Boolean,
    showBackButton: Boolean = false,
    onLogoClick: () -> Unit,
    onBackClick: () -> Unit = {},
    onCycleTheme: () -> Unit,
    onOpenSearch: () -> Unit,
    onNavigateSystemDetail: () -> Unit,
    onNavigateApps: () -> Unit,
    onNavigateSpeedTest: () -> Unit,
    onNavigateAtlas: () -> Unit,
    onNavigateAccess: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateUpdates: () -> Unit,
    onNavigateAbout: () -> Unit,
    onExportPdf: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val themeIcon = when (themeMode) {
        ThemeMode.LIGHT -> AppIcons.Lucide.Sun
        ThemeMode.DARK, ThemeMode.AMOLED -> AppIcons.Lucide.MoonStar
        ThemeMode.SYSTEM -> AppIcons.Lucide.SunMoon
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("beszel_navbar"),
            shape = RoundedCornerShape(BeszelRadius.Control),
            color = scheme.surfaceContainerLow,
            border = BorderStroke(
                width = if (LocalIsAmoledTheme.current) 0.75.dp else 1.dp,
                color = scheme.outlineVariant.copy(alpha = 0.75f)
            ),
            shadowElevation = if (LocalIsAmoledTheme.current) 0.dp else 0.5.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("beszel_navbar_back")
                    ) {
                        Icon(
                            imageVector = AppIcons.Lucide.ChevronLeft,
                            contentDescription = "Back",
                            tint = scheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }

                BeszelLogoWordmark(onClick = onLogoClick)

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = onCycleTheme,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("beszel_navbar_theme_toggle")
                ) {
                    Icon(
                        imageVector = themeIcon,
                        contentDescription = "Switch theme",
                        tint = scheme.onSurface,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("beszel_navbar_search")
                ) {
                    Icon(
                        imageVector = AppIcons.Lucide.Search,
                        contentDescription = "Search",
                        tint = scheme.onSurface,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("beszel_navbar_menu")
                    ) {
                        BadgedBox(
                            badge = {
                                if (hasUpdateBadge) {
                                    Badge()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = AppIcons.Lucide.Menu,
                                contentDescription = "Open Menu",
                                tint = scheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier
                            .widthIn(min = 216.dp)
                            .background(scheme.surfaceContainerLow)
                            .border(
                                1.dp,
                                scheme.outlineVariant.copy(alpha = 0.8f),
                                RoundedCornerShape(BeszelRadius.Inner)
                            )
                    ) {
                        Text(
                            text = "Local Android Device",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.65f))
                        BeszelMenuRow("All Systems", AppIcons.Lucide.Server) {
                            menuExpanded = false; onLogoClick()
                        }
                        BeszelMenuRow("System Detail", AppIcons.Lucide.Activity) {
                            menuExpanded = false; onNavigateSystemDetail()
                        }
                        BeszelMenuRow("All Apps", AppIcons.Lucide.Package) {
                            menuExpanded = false; onNavigateApps()
                        }
                        BeszelMenuRow("Network Speed Test", AppIcons.Lucide.Network) {
                            menuExpanded = false; onNavigateSpeedTest()
                        }
                        BeszelMenuRow("Atlas AI", AppIcons.Lucide.Sparkles) {
                            menuExpanded = false; onNavigateAtlas()
                        }
                        BeszelMenuRow("System Access", AppIcons.Lucide.Shield) {
                            menuExpanded = false; onNavigateAccess()
                        }
                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.65f))
                        BeszelMenuRow("Refresh Telemetry", AppIcons.Lucide.RefreshCw) {
                            menuExpanded = false; onRefresh()
                        }
                        BeszelMenuRow("Export PDF Report", AppIcons.Lucide.FileText) {
                            menuExpanded = false; onExportPdf()
                        }
                        BeszelMenuRow(
                            label = if (hasUpdateBadge) "Updates (Available)" else "Updates",
                            icon = AppIcons.Lucide.Download
                        ) {
                            menuExpanded = false; onNavigateUpdates()
                        }
                        BeszelMenuRow("Settings", AppIcons.Lucide.Settings) {
                            menuExpanded = false; onNavigateSettings()
                        }
                        BeszelMenuRow("About", AppIcons.Lucide.Info) {
                            menuExpanded = false; onNavigateAbout()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BeszelMenuRow(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        onClick = onClick
    )
}

/**
 * Exact Beszel `TabsList` & `TabsTrigger` (`ui/tabs.tsx`):
 * `h-11 p-1.5 bg-muted rounded-md` with active `bg-background rounded-sm shadow-xs`.
 */
@Composable
fun BeszelTabsList(
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = RoundedCornerShape(BeszelRadius.Control),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .then(if (scrollable) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                .padding(5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = content
        )
    }
}

@Composable
fun BeszelTabTrigger(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(BeszelRadius.Small))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(BeszelRadius.Small),
        color = if (selected) scheme.surfaceContainerLowest else Color.Transparent,
        shadowElevation = if (selected && !LocalIsAmoledTheme.current) 1.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Exact Beszel `TableFilterInput` (`h-9 ps-3 pe-8 rounded-md border border-input bg-card`).
 */
@Composable
fun BeszelFilterInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "Filter...",
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(BeszelRadius.Inner))
            .background(scheme.surfaceContainerLow)
            .border(
                width = 1.dp,
                color = scheme.outlineVariant,
                shape = RoundedCornerShape(BeszelRadius.Inner)
            )
            .padding(start = 12.dp, end = if (value.isNotEmpty()) 6.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            IconButton(
                onClick = { onValueChange("") },
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Lucide.X,
                    contentDescription = "Clear",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Outlined shadcn/Beszel control button (`h-9 rounded-md border bg-card`).
 */
@Composable
fun BeszelOutlineButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    label: String? = null,
    contentDescription: String? = label
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(BeszelRadius.Inner))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(BeszelRadius.Inner),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (label != null) 12.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = if (label == null) contentDescription else null,
                    tint = scheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Exact Beszel compact badge pill for system tags (e.g., `Android 15`, `arm64-v8a`).
 */
@Composable
fun BeszelBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(BeszelRadius.Small),
        color = containerColor,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun BeszelSeparatorVertical(
    height: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(1.dp)
            .height(height)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f))
    )
}

/**
 * Exact Beszel `ChartCard` (`components/routes/system/chart-card.tsx`).
 */
@Composable
fun BeszelChartCard(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    cornerEl: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    BeszelCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = if (cornerEl != null) 10.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (cornerEl != null) {
                cornerEl()
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        content()
    }
}

@Immutable
data class BeszelChartSeries(
    val label: String,
    val color: Color,
    val values: List<Float?>,
    val fillOpacity: Float = 0.36f,
    val isLineOnly: Boolean = false,
    val stacked: Boolean = false
)

/**
 * Pixel-accurate Compose Canvas replica of Beszel's Recharts `AreaChartDefault` & `LineChartDefault`:
 * - Dashed horizontal `CartesianGrid` (`vertical = false`)
 * - Left-aligned `YAxis` ticks in tabular-nums muted foreground
 * - Bottom `XAxis` timestamps (`HH:mm:ss`)
 * - Isolated dots when only 1 sample exists (`isolatedDot`)
 * - Interactive tap/drag crosshair + floating `ChartTooltipContent` popover card
 * - Centered bottom legend with colored square swatches (`ChartLegendContent`)
 */
@Composable
fun BeszelTimeSeriesChart(
    timestamps: List<Long>,
    series: List<BeszelChartSeries>,
    yTickFormatter: (Float) -> String,
    tooltipFormatter: (Float) -> String,
    modifier: Modifier = Modifier,
    minY: Float = 0f,
    maxY: Float? = null,
    height: Dp = 210.dp,
    showTotal: Boolean = false,
    emptyMessage: String = "Collecting live samples..."
) {
    val scheme = MaterialTheme.colorScheme
    val chartColors = LocalBeszelChartColors.current
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val tickStyle = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = "tnum",
        color = scheme.onSurfaceVariant
    )
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    val hasAnyValue = remember(series) {
        series.any { s -> s.values.any { it != null && it.isFinite() } }
    }

    if (timestamps.isEmpty() || !hasAnyValue) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .border(
                    1.dp,
                    scheme.outlineVariant.copy(alpha = 0.45f),
                    RoundedCornerShape(BeszelRadius.Small)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        return
    }

    val computedMaxY = remember(series, maxY, minY) {
        if (maxY != null) {
            maxY.coerceAtLeast(minY + 0.001f)
        } else {
            val isStacked = series.any { it.stacked }
            val rawMax = if (isStacked) {
                var peak = 0f
                for (i in timestamps.indices) {
                    var sum = 0f
                    for (s in series) {
                        if (s.stacked) sum += (s.values.getOrNull(i) ?: 0f).coerceAtLeast(0f)
                    }
                    if (sum > peak) peak = sum
                }
                peak
            } else {
                series.flatMap { it.values }.filterNotNull().maxOrNull() ?: 100f
            }
            val padded = if (rawMax <= minY) minY + 10f else rawMax * 1.15f
            padded.coerceAtLeast(minY + 0.001f)
        }
    }

    val yTicks = remember(minY, computedMaxY) {
        val span = computedMaxY - minY
        (0..4).map { i -> minY + (span * i / 4f) }
    }

    val yAxisWidthPx = remember(yTicks, tickStyle) {
        yTicks.maxOfOrNull { v ->
            textMeasurer.measure(yTickFormatter(v), tickStyle).size.width
        } ?: 0
    }

    var selectedIndex by remember(timestamps.size) { mutableStateOf<Int?>(null) }
    var chartWidthPx by remember { mutableStateOf(1f) }
    val leftPaddingPx = yAxisWidthPx + with(density) { 10.dp.toPx() }
    val rightPaddingPx = with(density) { 8.dp.toPx() }
    val topPaddingPx = with(density) { 8.dp.toPx() }
    val bottomPaddingPx = with(density) { 24.dp.toPx() }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .onSizeChanged { chartWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(timestamps.size, leftPaddingPx, rightPaddingPx) {
                    detectTapGestures { offset ->
                        val plotW = (size.width - leftPaddingPx - rightPaddingPx).coerceAtLeast(1f)
                        val rel = ((offset.x - leftPaddingPx) / plotW).coerceIn(0f, 1f)
                        val idx = if (timestamps.size <= 1) 0 else (rel * (timestamps.size - 1)).roundToInt()
                        selectedIndex = if (selectedIndex == idx) null else idx
                    }
                }
                .pointerInput(timestamps.size, leftPaddingPx, rightPaddingPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = { },
                        onDragCancel = { selectedIndex = null },
                        onHorizontalDrag = { change, _ ->
                            val plotW = (size.width - leftPaddingPx - rightPaddingPx).coerceAtLeast(1f)
                            val rel = ((change.position.x - leftPaddingPx) / plotW).coerceIn(0f, 1f)
                            selectedIndex = if (timestamps.size <= 1) 0 else (rel * (timestamps.size - 1)).roundToInt()
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val plotLeft = leftPaddingPx
                val plotRight = size.width - rightPaddingPx
                val plotTop = topPaddingPx
                val plotBottom = size.height - bottomPaddingPx
                val plotW = (plotRight - plotLeft).coerceAtLeast(1f)
                val plotH = (plotBottom - plotTop).coerceAtLeast(1f)
                val rangeY = (computedMaxY - minY).coerceAtLeast(0.001f)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)

                // Horizontal dashed gridlines + Y-axis labels
                yTicks.forEachIndexed { idx, tickVal ->
                    val frac = (tickVal - minY) / rangeY
                    val y = plotBottom - frac * plotH
                    drawLine(
                        color = chartColors.gridLine,
                        start = Offset(plotLeft, y),
                        end = Offset(plotRight, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (idx == 0) null else dashEffect
                    )
                    val labelLayout = textMeasurer.measure(yTickFormatter(tickVal), tickStyle)
                    drawText(
                        textLayoutResult = labelLayout,
                        topLeft = Offset(
                            x = (plotLeft - labelLayout.size.width - 8.dp.toPx()).coerceAtLeast(0f),
                            y = y - labelLayout.size.height / 2f
                        )
                    )
                }

                // Bottom X-axis timestamps (first, middle, last)
                val xIndices = when {
                    timestamps.size == 1 -> listOf(0)
                    timestamps.size <= 3 -> listOf(0, timestamps.lastIndex)
                    else -> listOf(0, timestamps.lastIndex / 2, timestamps.lastIndex)
                }
                xIndices.forEach { i ->
                    val x = if (timestamps.size <= 1) plotLeft + plotW / 2f
                    else plotLeft + (i.toFloat() / timestamps.lastIndex) * plotW
                    val label = timeFormat.format(Date(timestamps[i]))
                    val layout = textMeasurer.measure(label, tickStyle)
                    val xDraw = (x - layout.size.width / 2f)
                        .coerceIn(plotLeft, (plotRight - layout.size.width).coerceAtLeast(plotLeft))
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(xDraw, plotBottom + 6.dp.toPx())
                    )
                }

                // Compute stacked baselines if needed
                val runningBase = FloatArray(timestamps.size) { minY }

                series.forEach { s ->
                    val topValues = FloatArray(timestamps.size) { Float.NaN }
                    val baseValues = FloatArray(timestamps.size) { minY }

                    for (i in timestamps.indices) {
                        val raw = s.values.getOrNull(i)
                        if (raw != null && raw.isFinite()) {
                            if (s.stacked) {
                                baseValues[i] = runningBase[i]
                                topValues[i] = (runningBase[i] + raw.coerceAtLeast(0f)).coerceAtMost(computedMaxY)
                                runningBase[i] = topValues[i]
                            } else {
                                baseValues[i] = minY
                                topValues[i] = raw.coerceIn(minY, computedMaxY)
                            }
                        }
                    }

                    val validIndices = timestamps.indices.filter { !topValues[it].isNaN() }
                    if (validIndices.isEmpty()) return@forEach

                    fun xAt(idx: Int): Float =
                        if (timestamps.size <= 1) plotLeft + plotW / 2f
                        else plotLeft + (idx.toFloat() / timestamps.lastIndex) * plotW

                    fun yAt(v: Float): Float =
                        plotBottom - (((v - minY) / rangeY).coerceIn(0f, 1f) * plotH)

                    if (validIndices.size == 1) {
                        val i = validIndices.first()
                        val cx = xAt(i)
                        val cy = yAt(topValues[i])
                        drawCircle(color = s.color.copy(alpha = 0.25f), radius = 7.dp.toPx(), center = Offset(cx, cy))
                        drawCircle(color = s.color, radius = 3.5.dp.toPx(), center = Offset(cx, cy))
                    } else {
                        val linePath = Path()
                        val fillPath = Path()
                        val firstIdx = validIndices.first()
                        linePath.moveTo(xAt(firstIdx), yAt(topValues[firstIdx]))
                        fillPath.moveTo(xAt(firstIdx), yAt(baseValues[firstIdx]))
                        fillPath.lineTo(xAt(firstIdx), yAt(topValues[firstIdx]))

                        for (k in 1 until validIndices.size) {
                            val prev = validIndices[k - 1]
                            val cur = validIndices[k]
                            val x0 = xAt(prev); val y0 = yAt(topValues[prev])
                            val x1 = xAt(cur); val y1 = yAt(topValues[cur])
                            val ctrlX = (x0 + x1) / 2f
                            linePath.cubicTo(ctrlX, y0, ctrlX, y1, x1, y1)
                            fillPath.cubicTo(ctrlX, y0, ctrlX, y1, x1, y1)
                        }

                        if (!s.isLineOnly && s.fillOpacity > 0f) {
                            for (k in validIndices.lastIndex downTo 0) {
                                val cur = validIndices[k]
                                fillPath.lineTo(xAt(cur), yAt(baseValues[cur]))
                            }
                            fillPath.close()
                            drawPath(
                                path = fillPath,
                                color = s.color.copy(alpha = s.fillOpacity)
                            )
                        }
                        drawPath(
                            path = linePath,
                            color = s.color,
                            style = Stroke(
                                width = 1.75.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                // Active crosshair cursor + dots
                val sel = selectedIndex?.coerceIn(0, timestamps.lastIndex)
                if (sel != null) {
                    val cx = if (timestamps.size <= 1) plotLeft + plotW / 2f
                    else plotLeft + (sel.toFloat() / timestamps.lastIndex) * plotW
                    drawLine(
                        color = scheme.outlineVariant,
                        start = Offset(cx, plotTop),
                        end = Offset(cx, plotBottom),
                        strokeWidth = 1.dp.toPx()
                    )
                    var stackedY = minY
                    series.forEach { s ->
                        val v = s.values.getOrNull(sel)
                        if (v != null && v.isFinite()) {
                            val yVal = if (s.stacked) {
                                stackedY = (stackedY + v.coerceAtLeast(0f)).coerceAtMost(computedMaxY)
                                stackedY
                            } else {
                                v.coerceIn(minY, computedMaxY)
                            }
                            val cy = plotBottom - (((yVal - minY) / rangeY).coerceIn(0f, 1f) * plotH)
                            drawCircle(color = scheme.surfaceContainerLow, radius = 5.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(color = s.color, radius = 3.5.dp.toPx(), center = Offset(cx, cy))
                        }
                    }
                }
            }

            // Floating Beszel ChartTooltipContent popover
            val sel = selectedIndex?.coerceIn(0, timestamps.lastIndex)
            if (sel != null) {
                val plotW = (chartWidthPx - leftPaddingPx - rightPaddingPx).coerceAtLeast(1f)
                val cx = if (timestamps.size <= 1) leftPaddingPx + plotW / 2f
                else leftPaddingPx + (sel.toFloat() / timestamps.lastIndex) * plotW
                val tooltipAlignRight = cx > chartWidthPx * 0.52f
                val offsetX = if (tooltipAlignRight) {
                    (cx - with(density) { 172.dp.toPx() }).coerceAtLeast(leftPaddingPx).roundToInt()
                } else {
                    (cx + with(density) { 10.dp.toPx() })
                        .coerceAtMost((chartWidthPx - with(density) { 164.dp.toPx() }).coerceAtLeast(0f))
                        .roundToInt()
                }

                Surface(
                    modifier = Modifier
                        .offset { IntOffset(offsetX, with(density) { 8.dp.toPx() }.roundToInt()) }
                        .widthIn(min = 148.dp, max = 188.dp),
                    shape = RoundedCornerShape(BeszelRadius.Small),
                    color = scheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, scheme.outlineVariant),
                    shadowElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = timeFormat.format(Date(timestamps[sel])),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = scheme.onSurface
                        )
                        series.forEach { s ->
                            val v = s.values.getOrNull(sel)
                            if (v != null && v.isFinite()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(s.color)
                                        )
                                        Text(
                                            text = s.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = tooltipFormatter(v),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = scheme.onSurface
                                    )
                                }
                            }
                        }
                        if (showTotal && series.size > 1) {
                            val total = series.sumOf { (it.values.getOrNull(sel) ?: 0f).toDouble() }.toFloat()
                            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Total",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant
                                )
                                Text(
                                    text = tooltipFormatter(total),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = scheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Centered bottom legend (`ChartLegendContent`)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            series.forEachIndexed { idx, s ->
                if (idx > 0) Spacer(modifier = Modifier.width(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(s.color)
                    )
                    Text(
                        text = s.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Exact Beszel `FooterRepoLink` (`footer-repo-link.tsx`).
 */
@Composable
fun BeszelFooterRepoLink(
    onOpenGitHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 16.dp, end = 6.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onOpenGitHub)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = AppIcons.Lucide.Code,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "GitHub",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        BeszelSeparatorVertical(height = 10.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Bonnet v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = scheme.onSurfaceVariant
        )
    }
}

data class CommandPaletteEntry(
    val title: String,
    val subtitle: String,
    val group: String,
    val icon: ImageVector,
    val onSelect: () -> Unit
)

/**
 * Exact Beszel `CommandPalette` modal dialog (`command-palette.tsx`).
 */
@Composable
fun BeszelCommandPalette(
    entries: List<CommandPaletteEntry>,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(entries, query) {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) entries else entries.filter {
            it.title.lowercase(Locale.US).contains(q) ||
                it.subtitle.lowercase(Locale.US).contains(q) ||
                it.group.lowercase(Locale.US).contains(q)
        }
    }
    val grouped = remember(filtered) { filtered.groupBy { it.group } }
    val scheme = MaterialTheme.colorScheme

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 18.dp, vertical = 40.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            BeszelCard(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .heightIn(max = 580.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                containerColor = scheme.surfaceContainerLowest
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Lucide.Search,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search systems, tabs, tools, or settings...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
                            cursorBrush = SolidColor(scheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("beszel_command_palette_input")
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = AppIcons.Lucide.X,
                            contentDescription = "Close",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.75f))

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No results found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.testTag("beszel_command_palette_list"),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        grouped.forEach { (groupName, groupItems) ->
                            item(key = "hdr_$groupName") {
                                Text(
                                    text = groupName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            items(groupItems, key = { "${it.group}_${it.title}" }) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onDismiss()
                                            item.onSelect()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("palette_item_${item.title.lowercase(Locale.US).replace(" ", "_")}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = scheme.onSurface
                                        )
                                        if (item.subtitle.isNotBlank()) {
                                            Text(
                                                text = item.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = scheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = AppIcons.Lucide.ChevronRight,
                                        contentDescription = null,
                                        tint = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
