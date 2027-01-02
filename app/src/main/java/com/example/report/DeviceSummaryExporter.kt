package com.example.report

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.util.FormatUtils
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale

data class SummaryCardMetric(
    val label: String,
    val value: String,
    val detail: String,
    val accentHex: Int
)

data class DeviceSummaryCardModel(
    val deviceTitle: String,
    val subtitle: String,
    val appVersion: String,
    val generatedAtFormatted: String,
    val redacted: Boolean,
    val metrics: List<SummaryCardMetric>,
    val specRows: List<Pair<String, String>>
)

object DeviceSummaryExporter {

    fun buildModel(
        snapshot: DeviceDiagnosticsSnapshot,
        appVersion: String,
        generatedAtMillis: Long = snapshot.lastUpdatedMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
        maskIpAddresses: Boolean = true
    ): DeviceSummaryCardModel {
        val ov = snapshot.overview
        val hw = snapshot.hardware
        val sys = snapshot.system
        val bat = snapshot.battery
        val st = snapshot.storage
        val net = snapshot.connectivity

        val deviceTitle = "${ov.manufacturer} ${ov.model}".trim().ifBlank {
            ov.deviceName.ifBlank { "Android Device" }
        }
        val subtitle = buildString {
            append("Android ${ov.androidVersion} (API ${ov.apiLevel})")
            if (ov.marketCodename.isNotBlank()) {
                append(" · ${ov.marketCodename}")
            }
        }
        val socName = hw.cpu.socModel?.takeIf { it.isNotBlank() } ?: hw.cpu.processorModel
        val ramDetail = "${FormatUtils.formatBytesBinary(hw.ram.usedBytes)} / ${FormatUtils.formatBytesBinary(hw.ram.totalBytes)}"
        val storageDetail = "${FormatUtils.formatStorageDecimal(st.internalUsedBytes)} / ${FormatUtils.formatStorageDecimal(st.internalTotalBytes)}"
        val batValue = bat.percentage?.let { "$it%" } ?: "N/A"
        val batDetail = buildList {
            add(bat.chargingStatus)
            bat.temperatureCelsius?.let { add(FormatUtils.formatTemperatureCelsiusShort(it)) }
        }.joinToString(" · ")
        val displaySummary = "${ov.screenResolution} @ ${FormatUtils.formatRefreshRate(ov.refreshRateHz)}"

        val ipDisplay = if (maskIpAddresses) {
            FormatUtils.maskIpAddress(net.ipv4Address)
        } else {
            net.ipv4Address ?: "Unavailable"
        }

        val metrics = listOf(
            SummaryCardMetric(
                label = "CPU / SoC",
                value = "${hw.cpu.coreCount} Cores",
                detail = socName.ifBlank { hw.cpu.architecture },
                accentHex = 0xFF8B93FF.toInt()
            ),
            SummaryCardMetric(
                label = "Memory",
                value = "${hw.ram.usagePercent}%",
                detail = ramDetail,
                accentHex = 0xFFF4729B.toInt()
            ),
            SummaryCardMetric(
                label = "Storage",
                value = "${st.internalUsagePercent}%",
                detail = storageDetail,
                accentHex = 0xFF60A5FA.toInt()
            ),
            SummaryCardMetric(
                label = "Battery",
                value = batValue,
                detail = batDetail,
                accentHex = 0xFF4ADE80.toInt()
            )
        )

        val specRows = listOf(
            "GPU" to "${hw.gpu.renderer} (${if (hw.gpu.vulkanSupported) "Vulkan" else "OpenGL ES"})",
            "Display" to displaySummary,
            "Architecture" to "${sys.architecture} (${hw.cpu.supportedAbis.joinToString(", ").ifBlank { "N/A" }})",
            "Security Patch" to sys.securityPatchLevel.ifBlank { "Unavailable" },
            "Kernel" to sys.kernelVersion.substringBefore('\n').take(44),
            "Access" to "Root: ${ov.rootSummary} · Shizuku: ${ov.shizukuSummary}",
            "Network" to "${net.activeTransport} · IPv4: $ipDisplay · VPN: ${if (net.isVpnActive) "On" else "Off"}",
            "Sensors" to "${hw.sensors.size} hardware sensors detected"
        )

        return DeviceSummaryCardModel(
            deviceTitle = deviceTitle,
            subtitle = subtitle,
            appVersion = appVersion.ifBlank { "1.0" },
            generatedAtFormatted = DeviceReportNaming.formatGeneratedTimestamp(generatedAtMillis),
            redacted = maskIpAddresses,
            metrics = metrics,
            specRows = specRows
        )
    }

    fun toMarkdown(
        snapshot: DeviceDiagnosticsSnapshot,
        appVersion: String,
        generatedAtMillis: Long = snapshot.lastUpdatedMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
        maskIpAddresses: Boolean = true
    ): String {
        val model = buildModel(snapshot, appVersion, generatedAtMillis, maskIpAddresses)
        return buildString {
            appendLine("## ${model.deviceTitle} — Bonnet Summary")
            appendLine("_${model.subtitle}_")
            appendLine()
            appendLine("| Metric | Value | Details |")
            appendLine("| --- | --- | --- |")
            model.metrics.forEach { m ->
                appendLine("| **${m.label}** | `${m.value}` | ${m.detail} |")
            }
            appendLine()
            model.specRows.forEach { (k, v) ->
                appendLine("- **$k:** `$v`")
            }
            appendLine()
            val privacyTag = if (model.redacted) "IPs redacted" else "Full IPs included"
            appendLine("> Generated on-device by Bonnet v${model.appVersion} · ${model.generatedAtFormatted} ($privacyTag)")
        }.trimEnd()
    }

    fun toJson(
        snapshot: DeviceDiagnosticsSnapshot,
        appVersion: String,
        generatedAtMillis: Long = snapshot.lastUpdatedMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
        maskIpAddresses: Boolean = true
    ): String {
        val model = buildModel(snapshot, appVersion, generatedAtMillis, maskIpAddresses)
        val ov = snapshot.overview
        val hw = snapshot.hardware
        val sys = snapshot.system
        val bat = snapshot.battery
        val st = snapshot.storage
        val net = snapshot.connectivity

        val root = JSONObject().apply {
            put("generator", "Bonnet")
            put("appVersion", model.appVersion)
            put("generatedAt", model.generatedAtFormatted)
            put("redacted", model.redacted)
            put("device", JSONObject().apply {
                put("manufacturer", ov.manufacturer)
                put("model", ov.model)
                put("codename", ov.marketCodename)
                put("androidVersion", ov.androidVersion)
                put("apiLevel", ov.apiLevel)
                put("securityPatch", sys.securityPatchLevel)
                put("kernel", sys.kernelVersion)
            })
            put("hardware", JSONObject().apply {
                put("soc", hw.cpu.socModel ?: hw.cpu.processorModel)
                put("architecture", hw.cpu.architecture)
                put("supportedAbis", JSONArray(hw.cpu.supportedAbis))
                put("cpuCores", hw.cpu.coreCount)
                put("gpuRenderer", hw.gpu.renderer)
                put("vulkanSupported", hw.gpu.vulkanSupported)
                put("ramTotalBytes", hw.ram.totalBytes)
                put("ramUsedBytes", hw.ram.usedBytes)
                put("ramUsagePercent", hw.ram.usagePercent)
                put("displayResolution", ov.screenResolution)
                put("refreshRateHz", ov.refreshRateHz.toDouble())
                put("sensorCount", hw.sensors.size)
            })
            put("storage", JSONObject().apply {
                put("internalTotalBytes", st.internalTotalBytes)
                put("internalUsedBytes", st.internalUsedBytes)
                put("internalUsagePercent", st.internalUsagePercent)
            })
            put("battery", JSONObject().apply {
                put("percentage", bat.percentage ?: JSONObject.NULL)
                put("status", bat.chargingStatus)
                put("health", bat.health)
                put("temperatureCelsius", bat.temperatureCelsius?.toDouble() ?: JSONObject.NULL)
                put("voltageMv", bat.voltageMv ?: JSONObject.NULL)
            })
            put("access", JSONObject().apply {
                put("root", ov.rootSummary)
                put("shizuku", ov.shizukuSummary)
                put("adb", snapshot.access.adb.statusHeadline)
            })
            put("network", JSONObject().apply {
                put("transport", net.activeTransport)
                put("connected", net.isConnected)
                put("vpnActive", net.isVpnActive)
                put("ipv4", if (maskIpAddresses) FormatUtils.maskIpAddress(net.ipv4Address) else (net.ipv4Address ?: JSONObject.NULL))
            })
        }
        return root.toString(2)
    }

    fun renderPngBytes(
        snapshot: DeviceDiagnosticsSnapshot,
        appVersion: String,
        generatedAtMillis: Long = snapshot.lastUpdatedMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
        maskIpAddresses: Boolean = true
    ): ByteArray {
        val model = buildModel(snapshot, appVersion, generatedAtMillis, maskIpAddresses)
        val width = 1080
        val height = 1360
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Midnight Indigo background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF0D0B21.toInt(), 0xFF151336.toInt(), 0xFF0B091D.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Hero Banner
        val pad = 56f
        val heroRect = RectF(pad, 56f, width - pad, 290f)
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                heroRect.left, heroRect.top, heroRect.right, heroRect.bottom,
                intArrayOf(0xFF5965FF.toInt(), 0xFF424CE0.toInt(), 0xFF3438B0.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(heroRect, 36f, 36f, heroPaint)

        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD6E4FF.toInt()
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("BONNET · DEVICE SNAPSHOT", heroRect.left + 40f, heroRect.top + 64f, eyebrowPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(truncateToWidth(model.deviceTitle, titlePaint, heroRect.width() - 80f), heroRect.left + 40f, heroRect.top + 132f, titlePaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE0E2FF.toInt()
            textSize = 30f
        }
        canvas.drawText(truncateToWidth(model.subtitle, subtitlePaint, heroRect.width() - 80f), heroRect.left + 40f, heroRect.top + 186f, subtitlePaint)

        // 2x2 Metrics Grid
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF19183A.toInt() }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x24FFFFFF
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val metricGap = 24f
        val metricWidth = (width - pad * 2f - metricGap) / 2f
        val metricHeight = 164f
        val gridTop = heroRect.bottom + 28f

        model.metrics.forEachIndexed { idx, metric ->
            val col = idx % 2
            val row = idx / 2
            val left = pad + col * (metricWidth + metricGap)
            val top = gridTop + row * (metricHeight + metricGap)
            val rect = RectF(left, top, left + metricWidth, top + metricHeight)
            canvas.drawRoundRect(rect, 28f, 28f, cardPaint)
            canvas.drawRoundRect(rect, 28f, 28f, borderPaint)

            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = metric.accentHex }
            canvas.drawCircle(left + 32f, top + 38f, 8f, dotPaint)

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFA3A5C9.toInt()
                textSize = 26f
            }
            canvas.drawText(metric.label, left + 52f, top + 47f, labelPaint)

            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 44f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(truncateToWidth(metric.value, valPaint, metricWidth - 56f), left + 28f, top + 102f, valPaint)

            val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = metric.accentHex
                textSize = 24f
            }
            canvas.drawText(truncateToWidth(metric.detail, detailPaint, metricWidth - 56f), left + 28f, top + 140f, detailPaint)
        }

        // Specs Card
        val specsTop = gridTop + 2 * metricHeight + metricGap + 12f
        val specsBottom = height - 110f
        val specsRect = RectF(pad, specsTop, width - pad, specsBottom)
        canvas.drawRoundRect(specsRect, 32f, 32f, cardPaint)
        canvas.drawRoundRect(specsRect, 32f, 32f, borderPaint)

        val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFA3A5C9.toInt()
            textSize = 26f
        }
        val rowValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x16FFFFFF
            strokeWidth = 1.5f
        }

        val rowHeight = (specsRect.height() - 40f) / model.specRows.size.coerceAtLeast(1)
        model.specRows.forEachIndexed { idx, (k, v) ->
            val cy = specsRect.top + 28f + idx * rowHeight + rowHeight * 0.52f
            canvas.drawText(k, specsRect.left + 32f, cy, keyPaint)
            val maxValWidth = specsRect.width() * 0.68f
            canvas.drawText(truncateToWidth(v, rowValPaint, maxValWidth), specsRect.right - 32f, cy, rowValPaint)
            if (idx < model.specRows.lastIndex) {
                val divY = specsRect.top + 24f + (idx + 1) * rowHeight
                canvas.drawLine(specsRect.left + 32f, divY, specsRect.right - 32f, divY, dividerPaint)
            }
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFA3A5C9.toInt()
            textSize = 24f
        }
        val privacyNote = if (model.redacted) "IPs redacted · On-device" else "Full IPs · On-device"
        canvas.drawText("Bonnet v${model.appVersion} · $privacyNote", pad, height - 48f, footerPaint)
        val rightFooterPaint = Paint(footerPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(model.generatedAtFormatted, width - pad, height - 48f, rightFooterPaint)

        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        bitmap.recycle()
        return out.toByteArray()
    }

    fun writeCachePngForShare(
        context: Context,
        snapshot: DeviceDiagnosticsSnapshot,
        appVersion: String,
        maskIpAddresses: Boolean = true
    ): Uri {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "bonnet_summary_card.png")
        val pngBytes = renderPngBytes(snapshot, appVersion, maskIpAddresses = maskIpAddresses)
        file.writeBytes(pngBytes)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun truncateToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }
}
