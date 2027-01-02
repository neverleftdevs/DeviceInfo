package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.ConnectivityInfo
import com.example.model.CopyMode
import com.example.model.SpecRow
import com.example.model.SpeedTestPhase
import com.example.model.StatusTone
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.ExpressiveSpecGroup
import com.example.ui.components.ExpressiveWavyLinearProgress
import com.example.ui.components.LocalCopyMode
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.beszelCardBorder
import com.example.ui.components.isCopyAllowed
import com.example.ui.theme.AppIcons
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.LocalBeszelChartColors
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.FormatUtils
import com.example.viewmodel.SpeedTestViewModel
import java.util.Locale
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SpeedTestScreen(
    viewModel: SpeedTestViewModel,
    connectivity: ConnectivityInfo,
    onCopy: (String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val reducedMotion = rememberReducedMotionEnabled()

    val isRunning = state.phase == SpeedTestPhase.PING ||
        state.phase == SpeedTestPhase.DOWNLOAD ||
        state.phase == SpeedTestPhase.UPLOAD

    val phasePill = when (state.phase) {
        SpeedTestPhase.IDLE -> "Ready" to StatusTone.NEUTRAL
        SpeedTestPhase.PING -> "Measuring Ping" to StatusTone.INFO
        SpeedTestPhase.DOWNLOAD -> "Downloading" to StatusTone.INFO
        SpeedTestPhase.UPLOAD -> "Uploading" to StatusTone.INFO
        SpeedTestPhase.COMPLETED -> "Completed" to StatusTone.POSITIVE
        SpeedTestPhase.ERROR -> "Error" to StatusTone.WARNING
    }

    val targetGaugeMbps = when (state.phase) {
        SpeedTestPhase.DOWNLOAD, SpeedTestPhase.UPLOAD -> state.liveMbps
        SpeedTestPhase.COMPLETED -> state.downloadMbps ?: 0.0
        else -> 0.0
    }
    val targetFraction = remember(targetGaugeMbps) { mbpsToGaugeFraction(targetGaugeMbps) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.screen_speed_test),
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("speed_test_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("speed_test_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Speedometer Hero Card
            item(key = "speedometer_hero", contentType = "speedometer") {
                val scheme = MaterialTheme.colorScheme
                val chartColors = LocalBeszelChartColors.current
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("speed_test_gauge_card"),
                    shape = RoundedCornerShape(12.dp),
                    color = scheme.surfaceContainerLow,
                    border = beszelCardBorder(0.72f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        SectionHeader(
                            title = "Throughput Meter",
                            subtitle = if (connectivity.isConnected) {
                                "${connectivity.activeTransport} · ${state.serverLabel}"
                            } else {
                                "Offline · No active internet connection"
                            },
                            icon = AppIcons.Outlined.Speed,
                            trailing = { StatusPill(text = phasePill.first, tone = phasePill.second) }
                        )

                    Spacer(modifier = Modifier.height(14.dp))

                    val gaugeAccent = when (state.phase) {
                        SpeedTestPhase.UPLOAD -> chartColors.chart2
                        SpeedTestPhase.ERROR -> scheme.error
                        else -> chartColors.chart1
                    }
                    val gaugeSecondary = chartColors.chart2
                    val trackColor = scheme.surfaceContainerHighest

                    val mainNumberText = when (state.phase) {
                        SpeedTestPhase.IDLE -> "0.0"
                        SpeedTestPhase.PING -> state.pingMs?.let { formatDecimal(it, 0) } ?: "—"
                        SpeedTestPhase.DOWNLOAD, SpeedTestPhase.UPLOAD -> formatSpeedNumber(state.liveMbps)
                        SpeedTestPhase.COMPLETED -> state.downloadMbps?.let { formatSpeedNumber(it) } ?: "0.0"
                        SpeedTestPhase.ERROR -> "—"
                    }
                    val unitLabel = when (state.phase) {
                        SpeedTestPhase.PING -> "ms RTT"
                        SpeedTestPhase.DOWNLOAD -> "Mbps ↓"
                        SpeedTestPhase.UPLOAD -> "Mbps ↑"
                        SpeedTestPhase.COMPLETED -> "Mbps Avg ↓"
                        else -> "Mbps"
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 236.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        SpeedometerArcGauge(
                            targetFraction = targetFraction,
                            reducedMotion = reducedMotion,
                            gaugeSecondary = gaugeSecondary,
                            gaugeAccent = gaugeAccent,
                            trackColor = trackColor,
                            modifier = Modifier.size(234.dp)
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .widthIn(max = 170.dp)
                                .padding(top = 12.dp, start = 4.dp, end = 4.dp)
                        ) {
                            Text(
                                text = mainNumberText,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = unitLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = gaugeAccent,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when (state.phase) {
                                    SpeedTestPhase.IDLE -> "Tap Start to test live throughput"
                                    SpeedTestPhase.PING -> "Probing latency..."
                                    SpeedTestPhase.DOWNLOAD -> "Multi-stream HTTPS download"
                                    SpeedTestPhase.UPLOAD -> "Multi-stream HTTPS upload"
                                    SpeedTestPhase.COMPLETED -> "Down & Up verified"
                                    SpeedTestPhase.ERROR -> "Test failed"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (isRunning) {
                        Spacer(modifier = Modifier.height(8.dp))
                        ExpressiveWavyLinearProgress(
                            progress = state.progress.coerceIn(0f, 1f),
                            accentColor = gaugeAccent,
                            trackColor = trackColor,
                            strokeWidth = 5.5.dp,
                            amplitude = 3.dp,
                            wavelength = 24.dp,
                            animateWave = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    state.errorMessage?.let { err ->
                        Spacer(modifier = Modifier.height(12.dp))
                        NoticeBanner(
                            text = err,
                            tone = StatusTone.WARNING,
                            icon = AppIcons.Outlined.NetworkCheck
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    if (isRunning) {
                        FilledTonalButton(
                            onClick = { viewModel.stopTest() },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("speed_test_action_button")
                        ) {
                            Icon(AppIcons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Stop Speed Test",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    } else {
                        Button(
                            onClick = { viewModel.startTest(connectivity) },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("speed_test_action_button")
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                when (state.phase) {
                                    SpeedTestPhase.COMPLETED -> "Run Speed Test Again"
                                    SpeedTestPhase.ERROR -> "Retry Speed Test"
                                    else -> "Start Speed Test"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                    }
                }
            }

            // Live 4-Metric Beszel Grid
            item(key = "metric_tiles", contentType = "metric_tiles") {
                val scheme = MaterialTheme.colorScheme
                val chartColors = LocalBeszelChartColors.current
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpeedMetricTile(
                            label = "Ping",
                            value = state.pingMs?.let { "${formatDecimal(it, 1)} ms" } ?: "—",
                            subLabel = "Median RTT",
                            icon = AppIcons.Outlined.Timer,
                            accent = chartColors.chart1,
                            badgeShape = RoundedCornerShape(6.dp),
                            cardContainer = scheme.surfaceContainerLow,
                            badgeContainer = scheme.surfaceContainerHigh,
                            badgeContent = scheme.onSurface,
                            onClick = {
                                state.pingMs?.let { onCopy("Ping", "${formatDecimal(it, 1)} ms") }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("speed_metric_ping")
                        )
                        SpeedMetricTile(
                            label = "Jitter",
                            value = state.jitterMs?.let { "${formatDecimal(it, 1)} ms" } ?: "—",
                            subLabel = "RTT Variance",
                            icon = AppIcons.Outlined.Timeline,
                            accent = chartColors.chart4,
                            badgeShape = RoundedCornerShape(6.dp),
                            cardContainer = scheme.surfaceContainerLow,
                            badgeContainer = scheme.surfaceContainerHigh,
                            badgeContent = scheme.onSurface,
                            onClick = {
                                state.jitterMs?.let { onCopy("Jitter", "${formatDecimal(it, 1)} ms") }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("speed_metric_jitter")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpeedMetricTile(
                            label = "Download",
                            value = state.downloadMbps?.let { "${formatSpeedNumber(it)} Mbps" } ?: "—",
                            subLabel = state.peakDownloadMbps?.let { "Peak ${formatSpeedNumber(it)} Mbps" } ?: "Sustained",
                            icon = AppIcons.Outlined.ArrowDownward,
                            accent = chartColors.chart1,
                            badgeShape = RoundedCornerShape(6.dp),
                            cardContainer = scheme.surfaceContainerLow,
                            badgeContainer = scheme.surfaceContainerHigh,
                            badgeContent = scheme.onSurface,
                            onClick = {
                                state.downloadMbps?.let { onCopy("Download Speed", "${formatSpeedNumber(it)} Mbps") }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("speed_metric_download")
                        )
                        SpeedMetricTile(
                            label = "Upload",
                            value = state.uploadMbps?.let { "${formatSpeedNumber(it)} Mbps" } ?: "—",
                            subLabel = state.peakUploadMbps?.let { "Peak ${formatSpeedNumber(it)} Mbps" } ?: "Sustained",
                            icon = AppIcons.Outlined.ArrowUpward,
                            accent = chartColors.chart2,
                            badgeShape = RoundedCornerShape(6.dp),
                            cardContainer = scheme.surfaceContainerLow,
                            badgeContainer = scheme.surfaceContainerHigh,
                            badgeContent = scheme.onSurface,
                            onClick = {
                                state.uploadMbps?.let { onCopy("Upload Speed", "${formatSpeedNumber(it)} Mbps") }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("speed_metric_upload")
                        )
                    }
                }
            }

            // Live Waveform Graph
            item(key = "waveform_card", contentType = "waveform") {
                val chartColors = LocalBeszelChartColors.current
                DiagnosticCard(modifier = Modifier.testTag("speed_test_chart_card")) {
                    SectionHeader(
                        title = "Throughput Timeline",
                        subtitle = "Live Download & Upload waveform",
                        icon = AppIcons.Outlined.Timeline
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SpeedSparklineChart(
                        downloadSamples = state.downloadSamples,
                        uploadSamples = state.uploadSamples,
                        downloadColor = chartColors.chart1,
                        uploadColor = chartColors.chart2,
                        gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                }
            }

            // Session Details
            item(key = "session_details", contentType = "details") {
                val copyMode = LocalCopyMode.current
                DiagnosticCard(modifier = Modifier.testTag("speed_test_details_card")) {
                    SectionHeader(
                        title = "Test Session Details",
                        subtitle = if (copyMode == CopyMode.ALL) "Tap any value to copy" else "Session details",
                        icon = AppIcons.Outlined.Public
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val rows = remember(state, connectivity) {
                        buildList {
                            add(SpecRow("Test Server", state.serverLabel))
                            add(
                                SpecRow(
                                    "Network Transport",
                                    if (state.transportLabel != "Unknown") state.transportLabel else connectivity.activeTransport
                                )
                            )
                            add(
                                SpecRow(
                                    "Data Consumed",
                                    if (state.bytesTransferred > 0L) FormatUtils.formatBytesBinary(state.bytesTransferred) else "0 B",
                                    isMonospace = true
                                )
                            )
                            state.peakDownloadMbps?.let {
                                add(SpecRow("Peak Download", "${formatSpeedNumber(it)} Mbps", isMonospace = true))
                            }
                            state.peakUploadMbps?.let {
                                add(SpecRow("Peak Upload", "${formatSpeedNumber(it)} Mbps", isMonospace = true))
                            }
                            state.completedAtMillis?.let { ts ->
                                add(SpecRow("Completed At", FormatUtils.formatTimestamp(ts), isMonospace = true))
                            }
                        }
                    }
                    ExpressiveSpecGroup(rows = rows, onCopy = onCopy)
                }
            }

            item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

private val SpeedometerTickFractions = floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f)

@Composable
private fun SpeedometerArcGauge(
    targetFraction: Float,
    reducedMotion: Boolean,
    gaugeSecondary: Color,
    gaugeAccent: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val animatedGaugeFractionState = animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (reducedMotion) tween(0) else DeviceInfoMotion.meterSpring(),
        label = "speedometer_sweep"
    )
    val sweepColors = remember(gaugeSecondary, gaugeAccent) {
        listOf(gaugeSecondary, gaugeAccent, gaugeAccent)
    }

    Spacer(
        modifier = modifier.drawWithCache {
            val strokePx = 16.dp.toPx()
            val inset = strokePx / 2f
            val topLeft = Offset(inset, inset)
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val arcStroke = Stroke(width = strokePx, cap = StrokeCap.Round)
            val sweepBrush = Brush.sweepGradient(colors = sweepColors)
            val startAngle = 140f
            val totalSweep = 260f

            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = (size.width / 2f) - strokePx - 8.dp.toPx()
            val innerR = outerR - 6.dp.toPx()
            val tickStrokePx = 2.dp.toPx()
            val tickPoints = Array(SpeedometerTickFractions.size) { i ->
                val deg = startAngle + totalSweep * SpeedometerTickFractions[i]
                val rad = Math.toRadians(deg.toDouble())
                val cosVal = cos(rad).toFloat()
                val sinVal = sin(rad).toFloat()
                Offset(center.x + innerR * cosVal, center.y + innerR * sinVal) to
                    Offset(center.x + outerR * cosVal, center.y + outerR * sinVal)
            }

            onDrawBehind {
                drawArc(
                    color = trackColor,
                    startAngle = startAngle,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = arcStroke
                )

                val activeSweep = (totalSweep * animatedGaugeFractionState.value).coerceIn(0f, totalSweep)
                if (activeSweep > 0.5f) {
                    drawArc(
                        brush = sweepBrush,
                        startAngle = startAngle,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = arcStroke
                    )
                }

                for (i in tickPoints.indices) {
                    val (p1, p2) = tickPoints[i]
                    drawLine(
                        color = trackColor,
                        start = p1,
                        end = p2,
                        strokeWidth = tickStrokePx,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SpeedMetricTile(
    label: String,
    value: String,
    subLabel: String,
    icon: ImageVector,
    accent: Color,
    badgeShape: Shape,
    cardContainer: Color,
    badgeContainer: Color,
    badgeContent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canCopy = isCopyAllowed(LocalCopyMode.current, label)
    val tileShape = RoundedCornerShape(10.dp)
    Surface(
        modifier = modifier
            .clip(tileShape)
            .minimumInteractiveComponentSize()
            .then(
                if (canCopy) {
                    Modifier.clickable(
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        shape = tileShape,
        color = cardContainer,
        border = beszelCardBorder(0.72f)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = badgeShape,
                    color = badgeContainer,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = badgeContent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subLabel,
                style = MonoCaptionStyle,
                color = accent.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SpeedSparklineChart(
    downloadSamples: List<Float>,
    uploadSamples: List<Float>,
    downloadColor: Color,
    uploadColor: Color,
    gridColor: Color
) {
    val hasSamples = downloadSamples.isNotEmpty() || uploadSamples.isNotEmpty()
    if (!hasSamples) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Run a speed test to plot real-time download and upload throughput",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val peak = remember(downloadSamples, uploadSamples) {
        max(
            max(downloadSamples.maxOrNull() ?: 1f, uploadSamples.maxOrNull() ?: 1f),
            1f
        )
    }
    val peakText = remember(peak) { "Scale: 0 – ${formatSpeedNumber(peak.toDouble())} Mbps" }

    val seriesPath = remember { Path() }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .drawWithCache {
                    val gridStroke = 1.dp.toPx()
                    val midY = size.height / 2f
                    val bottomY = size.height - gridStroke
                    val seriesStroke = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                    val verticalPad = 4.dp.toPx()
                    val chartHeight = size.height - verticalPad * 2f

                    fun drawSeries(
                        scope: androidx.compose.ui.graphics.drawscope.DrawScope,
                        points: List<Float>,
                        color: Color
                    ) {
                        if (points.size < 2) return
                        seriesPath.reset()
                        val stepX = scope.size.width / (points.size - 1).coerceAtLeast(1)
                        points.forEachIndexed { idx, v ->
                            val x = idx * stepX
                            val normalized = (v / peak).coerceIn(0f, 1f)
                            val y = scope.size.height - normalized * chartHeight - verticalPad
                            if (idx == 0) seriesPath.moveTo(x, y) else seriesPath.lineTo(x, y)
                        }
                        scope.drawPath(
                            path = seriesPath,
                            color = color,
                            style = seriesStroke
                        )
                    }

                    onDrawBehind {
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, midY),
                            end = Offset(size.width, midY),
                            strokeWidth = gridStroke
                        )
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, bottomY),
                            end = Offset(size.width, bottomY),
                            strokeWidth = gridStroke
                        )
                        drawSeries(this, downloadSamples, downloadColor)
                        drawSeries(this, uploadSamples, uploadColor)
                    }
                }
        )
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "● Download",
                    style = MaterialTheme.typography.labelSmall,
                    color = downloadColor,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "● Upload",
                    style = MaterialTheme.typography.labelSmall,
                    color = uploadColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = peakText,
                style = MonoCaptionStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal fun mbpsToGaugeFraction(mbps: Double): Float {
    if (mbps <= 0.0) return 0f
    // Logarithmic mapping from 0..1000 Mbps so mobile (5-50 Mbps) & fiber (300-1000 Mbps) both read clearly
    val clamped = mbps.coerceIn(0.0, 1200.0)
    val maxLog = ln(1201.0)
    return (ln(clamped + 1.0) / maxLog).toFloat().coerceIn(0f, 1f)
}

internal fun formatSpeedNumber(mbps: Double): String = when {
    mbps >= 100.0 -> String.format(Locale.US, "%.0f", mbps)
    mbps >= 10.0 -> String.format(Locale.US, "%.1f", mbps)
    else -> String.format(Locale.US, "%.2f", mbps)
}

private fun formatDecimal(value: Double, decimals: Int): String {
    return String.format(Locale.US, "%.${decimals}f", value)
}
