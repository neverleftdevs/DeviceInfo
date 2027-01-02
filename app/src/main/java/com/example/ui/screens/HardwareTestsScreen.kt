package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.MidnightCard
import com.example.ui.components.MidnightIconTile
import com.example.ui.components.MidnightPillShape
import com.example.ui.components.MidnightSectionHeader
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalMidnightPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

enum class HardwareTestId(val title: String) {
    DISPLAY("Display & Dead Pixel"),
    TOUCH("Multi-Touch Digitizer"),
    AUDIO("Speaker & Mic Loopback"),
    HAPTICS("Vibration Motor"),
    TORCH("Flashlight Torch"),
    SENSORS("Live Sensor Graphs")
}

enum class HardwareTestVerdict(val label: String) {
    UNTESTED("Untested"),
    PASS("Pass"),
    FAIL("Fail")
}

private enum class LiveSensorStreamType(val label: String, val sensorType: Int, val unit: String) {
    ACCEL("Accelerometer", Sensor.TYPE_ACCELEROMETER, "m/s²"),
    GYRO("Gyroscope", Sensor.TYPE_GYROSCOPE, "rad/s"),
    MAG("Magnetometer", Sensor.TYPE_MAGNETIC_FIELD, "µT"),
    LIGHT("Light", Sensor.TYPE_LIGHT, "lx"),
    PRESSURE("Barometer", Sensor.TYPE_PRESSURE, "hPa")
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HardwareTestsScreen(
    deviceModel: String,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val verdicts = remember {
        mutableStateMapOf<HardwareTestId, HardwareTestVerdict>().apply {
            HardwareTestId.entries.forEach { put(it, HardwareTestVerdict.UNTESTED) }
        }
    }

    // 1. Dead pixel fullscreen mode
    var showDeadPixelOverlay by rememberSaveable { mutableStateOf(false) }
    var deadPixelIndex by rememberSaveable { mutableIntStateOf(0) }

    // 2. Multi-touch tracking state
    val activePointers = remember { mutableStateMapOf<Long, Offset>() }
    val touchTrail = remember { mutableStateListOf<Offset>() }
    var maxSimultaneousTouches by rememberSaveable { mutableIntStateOf(0) }

    // 3. Audio tone & mic loopback state
    var isPlayingTone by remember { mutableStateOf(false) }
    var toneJob by remember { mutableStateOf<Job?>(null) }
    var isListeningMic by remember { mutableStateOf(false) }
    var micJob by remember { mutableStateOf<Job?>(null) }
    var micDbLevel by remember { mutableFloatStateOf(-60f) }
    var recordedLoopbackSamples by remember { mutableStateOf<ShortArray?>(null) }
    var isPlayingLoopback by remember { mutableStateOf(false) }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val startMicMonitor: () -> Unit = {
        if (!isListeningMic) {
            isListeningMic = true
            micJob?.cancel()
            micJob = scope.launch(Dispatchers.IO) {
                val sampleRate = 16_000
                val minBuf = AudioRecord.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)
                val recorder = runCatching {
                    @Suppress("MissingPermission")
                    AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        sampleRate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        minBuf
                    )
                }.getOrNull()

                if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                    recorder?.release()
                    withContext(Dispatchers.Main) {
                        isListeningMic = false
                        onShowMessage("Microphone hardware is unavailable.")
                    }
                    return@launch
                }

                val captured = ShortArray(sampleRate * 2) // 2-second rolling loopback buffer
                var capturedOffset = 0
                val readBuf = ShortArray(minBuf / 2)
                try {
                    recorder.startRecording()
                    while (isActive) {
                        val read = recorder.read(readBuf, 0, readBuf.size)
                        if (read > 0) {
                            var sumSq = 0.0
                            for (i in 0 until read) {
                                val s = readBuf[i].toDouble()
                                sumSq += s * s
                                if (capturedOffset < captured.size) {
                                    captured[capturedOffset++] = readBuf[i]
                                }
                            }
                            val rms = sqrt(sumSq / read.coerceAtLeast(1))
                            val db = if (rms > 1.0) (20.0 * log10(rms / 32768.0)).toFloat().coerceIn(-60f, 0f) else -60f
                            withContext(Dispatchers.Main) {
                                micDbLevel = db
                            }
                            if (capturedOffset >= captured.size) {
                                recordedLoopbackSamples = captured.copyOf()
                                capturedOffset = 0
                            }
                        }
                    }
                } catch (_: Throwable) {
                    // Clean shutdown
                } finally {
                    runCatching { recorder.stop() }
                    runCatching { recorder.release() }
                    if (capturedOffset > 1000 && recordedLoopbackSamples == null) {
                        recordedLoopbackSamples = captured.copyOf(capturedOffset)
                    }
                    withContext(Dispatchers.Main) {
                        isListeningMic = false
                    }
                }
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            startMicMonitor()
        } else {
            onShowMessage("Microphone permission denied.")
        }
    }

    // 5. Torch state
    var torchEnabled by remember { mutableStateOf(false) }
    val torchCameraId = remember(context) {
        runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            cm?.cameraIdList?.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    // 6. Live sensor graph state
    var selectedSensorStream by rememberSaveable { mutableStateOf(LiveSensorStreamType.ACCEL) }
    val sensorHistoryX = remember { mutableStateListOf<Float>() }
    val sensorHistoryY = remember { mutableStateListOf<Float>() }
    val sensorHistoryZ = remember { mutableStateListOf<Float>() }
    var sensorAvailable by remember { mutableStateOf(true) }

    DisposableEffect(selectedSensorStream) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(selectedSensorStream.sensorType)
        sensorHistoryX.clear()
        sensorHistoryY.clear()
        sensorHistoryZ.clear()
        sensorAvailable = sensor != null

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val values = event?.values ?: return
                val x = values.getOrElse(0) { 0f }
                val y = values.getOrElse(1) { 0f }
                val z = values.getOrElse(2) { 0f }
                if (sensorHistoryX.size >= 60) sensorHistoryX.removeAt(0)
                if (sensorHistoryY.size >= 60) sensorHistoryY.removeAt(0)
                if (sensorHistoryZ.size >= 60) sensorHistoryZ.removeAt(0)
                sensorHistoryX.add(x)
                sensorHistoryY.add(y)
                sensorHistoryZ.add(z)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (sensor != null) {
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            toneJob?.cancel()
            micJob?.cancel()
            if (torchEnabled && torchCameraId != null) {
                runCatching {
                    val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                    cm?.setTorchMode(torchCameraId, false)
                }
            }
        }
    }

    if (showDeadPixelOverlay) {
        DeadPixelTestOverlay(
            colorIndex = deadPixelIndex,
            onNextColor = { deadPixelIndex = (deadPixelIndex + 1) % 6 },
            onPass = {
                verdicts[HardwareTestId.DISPLAY] = HardwareTestVerdict.PASS
                showDeadPixelOverlay = false
            },
            onFail = {
                verdicts[HardwareTestId.DISPLAY] = HardwareTestVerdict.FAIL
                showDeadPixelOverlay = false
            },
            onClose = { showDeadPixelOverlay = false }
        )
    }

    val passedCount = verdicts.values.count { it == HardwareTestVerdict.PASS }
    val failedCount = verdicts.values.count { it == HardwareTestVerdict.FAIL }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .navigationBarsPadding()
            .testTag("hardware_tests_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "topbar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.card,
                    border = BorderStroke(0.75.dp, palette.cardBorder),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .testTag("hardware_tests_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.Lucide.ChevronLeft, contentDescription = "Back", tint = palette.ink, modifier = Modifier.size(20.dp))
                    }
                }
                TextButtonResetAction(
                    onReset = {
                        HardwareTestId.entries.forEach { verdicts[it] = HardwareTestVerdict.UNTESTED }
                        touchTrail.clear()
                        activePointers.clear()
                        maxSimultaneousTouches = 0
                    }
                )
            }
        }

        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Hardware Tests",
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold),
                    color = palette.ink
                )
                Text(
                    text = "$deviceModel · Interactive diagnostics & live sensor graphs",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted
                )
                MidnightCard(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MidnightIconTile(AppIcons.Lucide.Wrench, palette.lavender, size = 36.dp, iconSize = 18.dp)
                            Column {
                                Text("Diagnostic Scorecard", style = MaterialTheme.typography.titleSmall, color = palette.ink)
                                Text(
                                    "$passedCount/${HardwareTestId.entries.size} passed · $failedCount failed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkMuted
                                )
                            }
                        }
                        Surface(
                            shape = MidnightPillShape,
                            color = (if (failedCount > 0) palette.pink else palette.green).copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "$passedCount/${HardwareTestId.entries.size}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (failedCount > 0) palette.pink else palette.green,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 1. Live Sensor Graphs
        item(key = "live_sensors") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MidnightSectionHeader(
                    title = "Live Sensor Graphs",
                    icon = AppIcons.Lucide.Activity,
                    iconTint = palette.lavender,
                    polygon = BonnetMaterialShapes.Cookie7
                )
                MidnightCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiveSensorStreamType.entries.forEach { stream ->
                            FilterChip(
                                selected = selectedSensorStream == stream,
                                onClick = { selectedSensorStream = stream },
                                label = { Text(stream.label, maxLines = 1) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("sensor_stream_${stream.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (!sensorAvailable) {
                        Text(
                            text = "${selectedSensorStream.label} is not present on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted
                        )
                    } else {
                        val lx = sensorHistoryX.lastOrNull() ?: 0f
                        val ly = sensorHistoryY.lastOrNull() ?: 0f
                        val lz = sensorHistoryZ.lastOrNull() ?: 0f
                        val isSingleAxis = selectedSensorStream == LiveSensorStreamType.LIGHT ||
                            selectedSensorStream == LiveSensorStreamType.PRESSURE
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (isSingleAxis) {
                                SensorAxisReadout("Value", String.format(Locale.US, "%.2f %s", lx, selectedSensorStream.unit), palette.lavender)
                            } else {
                                SensorAxisReadout("X", String.format(Locale.US, "%.2f", lx), palette.lavender)
                                SensorAxisReadout("Y", String.format(Locale.US, "%.2f", ly), palette.green)
                                SensorAxisReadout("Z", String.format(Locale.US, "%.2f", lz), palette.pink)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LiveSensorMultiAxisChart(
                            xValues = sensorHistoryX,
                            yValues = if (isSingleAxis) emptyList() else sensorHistoryY,
                            zValues = if (isSingleAxis) emptyList() else sensorHistoryZ,
                            xColor = palette.lavender,
                            yColor = palette.green,
                            zColor = palette.pink,
                            gridColor = palette.divider,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .testTag("live_sensor_graph_canvas")
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    VerdictActionRow(
                        verdict = verdicts[HardwareTestId.SENSORS] ?: HardwareTestVerdict.UNTESTED,
                        onSetVerdict = { verdicts[HardwareTestId.SENSORS] = it },
                        testIdPrefix = "test_sensors"
                    )
                }
            }
        }

        // 2. Display & Dead Pixel Test
        item(key = "display_test") {
            HardwareTestCard(
                title = HardwareTestId.DISPLAY.title,
                subtitle = "Full-screen RGB, white, black, and alignment grid to spot dead/stuck pixels or uniformity tint",
                icon = AppIcons.Lucide.Monitor,
                tint = palette.blue,
                verdict = verdicts[HardwareTestId.DISPLAY] ?: HardwareTestVerdict.UNTESTED,
                onSetVerdict = { verdicts[HardwareTestId.DISPLAY] = it },
                testIdPrefix = "test_display"
            ) {
                Button(
                    onClick = {
                        deadPixelIndex = 0
                        showDeadPixelOverlay = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("launch_dead_pixel_test_button")
                ) {
                    Text("Launch Full-Screen Color Cycle")
                }
            }
        }

        // 3. Multi-Touch Digitizer
        item(key = "touch_test") {
            HardwareTestCard(
                title = HardwareTestId.TOUCH.title,
                subtitle = "Drag multiple fingers inside the pad to verify digitizer response & multi-touch tracking",
                icon = AppIcons.Lucide.Smartphone,
                tint = palette.pink,
                verdict = verdicts[HardwareTestId.TOUCH] ?: HardwareTestVerdict.UNTESTED,
                onSetVerdict = { verdicts[HardwareTestId.TOUCH] = it },
                testIdPrefix = "test_touch"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Active touches: ${activePointers.size} · Peak: $maxSimultaneousTouches",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.ink
                        )
                        if (touchTrail.isNotEmpty() || maxSimultaneousTouches > 0) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.lavender,
                                modifier = Modifier.clickable {
                                    touchTrail.clear()
                                    activePointers.clear()
                                    maxSimultaneousTouches = 0
                                }
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.cardElevated,
                        border = BorderStroke(1.dp, palette.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .testTag("multitouch_pad")
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            activePointers.clear()
                                            event.changes.forEach { change ->
                                                if (change.pressed) {
                                                    activePointers[change.id.value] = change.position
                                                    if (touchTrail.size >= 160) touchTrail.removeAt(0)
                                                    touchTrail.add(change.position)
                                                    change.consume()
                                                }
                                            }
                                            if (activePointers.size > maxSimultaneousTouches) {
                                                maxSimultaneousTouches = activePointers.size
                                            }
                                        }
                                    }
                                }
                        ) {
                            touchTrail.forEach { pt ->
                                drawCircle(
                                    color = palette.pink.copy(alpha = 0.25f),
                                    radius = 10f,
                                    center = pt
                                )
                            }
                            activePointers.values.forEach { pos ->
                                drawCircle(
                                    color = palette.lavender.copy(alpha = 0.35f),
                                    radius = 44f,
                                    center = pos
                                )
                                drawCircle(
                                    color = palette.ink,
                                    radius = 12f,
                                    center = pos
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Speaker & Microphone Loopback
        item(key = "audio_test") {
            HardwareTestCard(
                title = HardwareTestId.AUDIO.title,
                subtitle = "Play a clean 440 Hz speaker tone or record a 2s mic clip for loopback check",
                icon = AppIcons.Lucide.Volume2,
                tint = palette.green,
                verdict = verdicts[HardwareTestId.AUDIO] ?: HardwareTestVerdict.UNTESTED,
                onSetVerdict = { verdicts[HardwareTestId.AUDIO] = it },
                testIdPrefix = "test_audio"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isPlayingTone) {
                                    toneJob?.cancel()
                                    isPlayingTone = false
                                } else {
                                    isPlayingTone = true
                                    toneJob = scope.launch(Dispatchers.IO) {
                                        playSineTone(freqHz = 440.0)
                                        withContext(Dispatchers.Main) { isPlayingTone = false }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("audio_tone_button")
                        ) {
                            Icon(AppIcons.Lucide.Volume2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isPlayingTone) "Stop Tone" else "440 Hz Tone", maxLines = 1)
                        }

                        FilledTonalButton(
                            onClick = {
                                if (isListeningMic) {
                                    micJob?.cancel()
                                    isListeningMic = false
                                } else if (hasAudioPermission) {
                                    startMicMonitor()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mic_test_button")
                        ) {
                            Icon(AppIcons.Lucide.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isListeningMic) "Stop Mic" else "Mic Meter", maxLines = 1)
                        }
                    }

                    // Live Mic dBFS level bar
                    val normalizedLevel = ((micDbLevel + 60f) / 60f).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Mic Input Level", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                            Text(
                                text = String.format(Locale.US, "%.1f dBFS", micDbLevel),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = palette.ink
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(MidnightPillShape)
                                .background(palette.cardElevated)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(normalizedLevel)
                                    .height(8.dp)
                                    .clip(MidnightPillShape)
                                    .background(if (normalizedLevel > 0.8f) palette.pink else palette.green)
                            )
                        }
                    }

                    recordedLoopbackSamples?.let { samples ->
                        OutlinedButton(
                            onClick = {
                                if (!isPlayingLoopback) {
                                    isPlayingLoopback = true
                                    scope.launch(Dispatchers.IO) {
                                        playPcmSamples(samples)
                                        withContext(Dispatchers.Main) { isPlayingLoopback = false }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mic_loopback_play_button")
                        ) {
                            Text(if (isPlayingLoopback) "Playing 2s Loopback..." else "Play Recorded 2s Loopback Clip")
                        }
                    }
                }
            }
        }

        // 5. Vibration Motor / Haptics
        item(key = "haptics_test") {
            HardwareTestCard(
                title = HardwareTestId.HAPTICS.title,
                subtitle = "Trigger click, double pulse, and heavy vibration waveforms",
                icon = AppIcons.Lucide.Vibrate,
                tint = palette.amber,
                verdict = verdicts[HardwareTestId.HAPTICS] ?: HardwareTestVerdict.UNTESTED,
                onSetVerdict = { verdicts[HardwareTestId.HAPTICS] = it },
                testIdPrefix = "test_haptics"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val ok = triggerVibration(context, doublePulse = false)
                            if (!ok) onShowMessage("Vibration motor unavailable on this device.")
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("haptics_pulse_button")
                    ) {
                        Text("Single Pulse", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = {
                            val ok = triggerVibration(context, doublePulse = true)
                            if (!ok) onShowMessage("Vibration motor unavailable on this device.")
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("haptics_pattern_button")
                    ) {
                        Text("Double Pattern", maxLines = 1)
                    }
                }
            }
        }

        // 6. Flashlight / Torch
        item(key = "torch_test") {
            HardwareTestCard(
                title = HardwareTestId.TORCH.title,
                subtitle = "Toggle rear camera LED flash to verify torch hardware",
                icon = AppIcons.Lucide.Flashlight,
                tint = palette.amber,
                verdict = verdicts[HardwareTestId.TORCH] ?: HardwareTestVerdict.UNTESTED,
                onSetVerdict = { verdicts[HardwareTestId.TORCH] = it },
                testIdPrefix = "test_torch"
            ) {
                if (torchCameraId == null) {
                    Text(
                        text = "No camera flash hardware detected on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted
                    )
                } else {
                    Button(
                        onClick = {
                            val next = !torchEnabled
                            val result = runCatching {
                                val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                                cm.setTorchMode(torchCameraId, next)
                            }
                            if (result.isSuccess) {
                                torchEnabled = next
                            } else {
                                onShowMessage("Unable to toggle flashlight torch.")
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("torch_toggle_button")
                    ) {
                        Icon(AppIcons.Lucide.Flashlight, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (torchEnabled) "Turn Torch Off" else "Turn Torch On")
                    }
                }
            }
        }
    }
}

@Composable
private fun TextButtonResetAction(onReset: () -> Unit) {
    val palette = LocalMidnightPalette.current
    Surface(
        shape = MidnightPillShape,
        color = palette.card,
        border = BorderStroke(0.75.dp, palette.cardBorder),
        modifier = Modifier
            .clip(MidnightPillShape)
            .clickable(onClick = onReset)
            .testTag("hardware_tests_reset_button")
    ) {
        Text(
            text = "Reset",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.ink,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun HardwareTestCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    verdict: HardwareTestVerdict,
    onSetVerdict: (HardwareTestVerdict) -> Unit,
    testIdPrefix: String,
    content: @Composable () -> Unit
) {
    val palette = LocalMidnightPalette.current
    MidnightCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MidnightIconTile(icon, tint, size = 36.dp, iconSize = 18.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = palette.ink)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        content()
        Spacer(modifier = Modifier.height(12.dp))
        VerdictActionRow(verdict = verdict, onSetVerdict = onSetVerdict, testIdPrefix = testIdPrefix)
    }
}

@Composable
private fun VerdictActionRow(
    verdict: HardwareTestVerdict,
    onSetVerdict: (HardwareTestVerdict) -> Unit,
    testIdPrefix: String
) {
    val palette = LocalMidnightPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = {
                onSetVerdict(if (verdict == HardwareTestVerdict.PASS) HardwareTestVerdict.UNTESTED else HardwareTestVerdict.PASS)
            },
            shape = RoundedCornerShape(8.dp),
            colors = if (verdict == HardwareTestVerdict.PASS) {
                ButtonDefaults.outlinedButtonColors(
                    containerColor = palette.green.copy(alpha = 0.20f),
                    contentColor = palette.green
                )
            } else {
                ButtonDefaults.outlinedButtonColors(contentColor = palette.inkMuted)
            },
            modifier = Modifier
                .weight(1f)
                .testTag("${testIdPrefix}_pass")
        ) {
            Icon(AppIcons.Lucide.CheckCircle2, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Pass", maxLines = 1)
        }
        OutlinedButton(
            onClick = {
                onSetVerdict(if (verdict == HardwareTestVerdict.FAIL) HardwareTestVerdict.UNTESTED else HardwareTestVerdict.FAIL)
            },
            shape = RoundedCornerShape(8.dp),
            colors = if (verdict == HardwareTestVerdict.FAIL) {
                ButtonDefaults.outlinedButtonColors(
                    containerColor = palette.pink.copy(alpha = 0.20f),
                    contentColor = palette.pink
                )
            } else {
                ButtonDefaults.outlinedButtonColors(contentColor = palette.inkMuted)
            },
            modifier = Modifier
                .weight(1f)
                .testTag("${testIdPrefix}_fail")
        ) {
            Icon(AppIcons.Lucide.XCircle, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Fail", maxLines = 1)
        }
    }
}

@Composable
private fun SensorAxisReadout(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
            color = LocalMidnightPalette.current.ink
        )
    }
}

@Composable
private fun LiveSensorMultiAxisChart(
    xValues: List<Float>,
    yValues: List<Float>,
    zValues: List<Float>,
    xColor: Color,
    yColor: Color,
    zColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawLine(gridColor, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 1.5f)
        val combined = xValues + yValues + zValues
        if (combined.size < 2) return@Canvas
        val minVal = combined.minOrNull() ?: -1f
        val maxVal = combined.maxOrNull() ?: 1f
        val span = (maxVal - minVal).coerceAtLeast(0.5f)

        fun drawSeries(values: List<Float>, color: Color) {
            if (values.size < 2) return
            val path = Path()
            values.forEachIndexed { idx, v ->
                val px = (idx.toFloat() / (values.size - 1).coerceAtLeast(1)) * w
                val norm = ((v - minVal) / span).coerceIn(0f, 1f)
                val py = h - norm * (h - 12f) - 6f
                if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        drawSeries(xValues, xColor)
        drawSeries(yValues, yColor)
        drawSeries(zValues, zColor)
    }
}

@Composable
private fun DeadPixelTestOverlay(
    colorIndex: Int,
    onNextColor: () -> Unit,
    onPass: () -> Unit,
    onFail: () -> Unit,
    onClose: () -> Unit
) {
    val swatches = listOf(
        Color.Red to "Pure Red (Tap for next)",
        Color.Green to "Pure Green (Tap for next)",
        Color.Blue to "Pure Blue (Tap for next)",
        Color.White to "Pure White (Tap for next)",
        Color.Black to "Pure Black (Tap for next)",
        Color(0xFF1F1E44) to "Alignment Grid (Tap to cycle)"
    )
    val (bg, label) = swatches[colorIndex % swatches.size]
    val fg = if (bg == Color.White || bg == Color.Green) Color.Black else Color.White

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onClose)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .clickable(onClick = onNextColor)
                .testTag("dead_pixel_overlay")
        ) {
            if (colorIndex % swatches.size == 5) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 64f
                    var x = 0f
                    while (x <= size.width) {
                        drawLine(Color.White.copy(alpha = 0.25f), Offset(x, 0f), Offset(x, size.height), 1f)
                        x += step
                    }
                    var y = 0f
                    while (y <= size.height) {
                        drawLine(Color.White.copy(alpha = 0.25f), Offset(0f, y), Offset(size.width, y), 1f)
                        y += step
                    }
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MidnightPillShape,
                    color = Color.Black.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = fg.let { Color.White },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onPass) { Text("Pass") }
                    OutlinedButton(onClick = onFail) { Text("Fail", color = Color.White) }
                    OutlinedButton(onClick = onClose) { Text("Exit", color = Color.White) }
                }
            }
        }
    }
}

private fun triggerVibration(context: Context, doublePulse: Boolean): Boolean {
    return runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return false
        if (!vibrator.hasVibrator()) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = if (doublePulse) {
                VibrationEffect.createWaveform(longArrayOf(0L, 120L, 90L, 200L), -1)
            } else {
                VibrationEffect.createOneShot(140L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            vibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            if (doublePulse) vibrator.vibrate(longArrayOf(0L, 120L, 90L, 200L), -1) else vibrator.vibrate(140L)
        }
        true
    }.getOrDefault(false)
}

private fun playSineTone(freqHz: Double, durationMs: Int = 1800) {
    val sampleRate = 44_100
    val numSamples = (sampleRate * durationMs) / 1000
    val buffer = ShortArray(numSamples)
    val twoPiF = 2.0 * PI * freqHz
    for (i in 0 until numSamples) {
        val envelope = when {
            i < 440 -> i / 440.0
            i > numSamples - 440 -> (numSamples - i) / 440.0
            else -> 1.0
        }
        buffer[i] = (sin(twoPiF * i / sampleRate) * 0.25 * Short.MAX_VALUE * envelope).toInt().toShort()
    }
    playPcmSamples(buffer, sampleRate)
}

private fun playPcmSamples(samples: ShortArray, sampleRate: Int = 16_000) {
    if (samples.isEmpty()) return
    val minBuf = AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    ).coerceAtLeast(2048)

    val track = AudioTrack.Builder()
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .setAudioFormat(
            AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
        )
        .setBufferSizeInBytes(maxOf(minBuf, samples.size * 2))
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()

    try {
        track.write(samples, 0, samples.size)
        track.play()
        val durationMs = ((samples.size.toLong() * 1000L) / sampleRate).coerceAtLeast(200L)
        Thread.sleep(durationMs + 80L)
    } catch (_: Throwable) {
        // Ignore interruption
    } finally {
        runCatching { track.stop() }
        runCatching { track.release() }
    }
}
