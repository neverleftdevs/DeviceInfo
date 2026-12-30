package com.example.report

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.model.StatusTone
import java.text.SimpleDateFormat
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class ReportKeyValueRow(
    val label: String,
    val value: String,
    val tone: StatusTone? = null,
    val isMonospace: Boolean = false
)

data class ReportSensorRow(
    val displayName: String,
    val typeSummary: String,
    val vendorAndVersion: String,
    val resolutionAndRange: String,
    val power: String
)

sealed interface ReportSectionContent {
    data class KeyValueTable(
        val rows: List<ReportKeyValueRow>,
        val note: String? = null
    ) : ReportSectionContent

    data class SensorTable(
        val totalCount: Int,
        val rows: List<ReportSensorRow>,
        val emptyMessage: String = "Not detected (No sensors reported by Android SensorManager)"
    ) : ReportSectionContent
}

data class ReportSection(
    val code: String,
    val title: String,
    val subtitle: String? = null,
    val content: ReportSectionContent
)

data class DeviceReportDocument(
    val reportTitle: String,
    val schemaVersion: String,
    val appVersion: String,
    val generatedAtMillis: Long,
    val generatedAtFormatted: String,
    val deviceSummary: String,
    val deviceSubtitle: String,
    val privacyStatement: String,
    val sections: List<ReportSection>
)

sealed interface PdfExportUiState {
    data object Idle : PdfExportUiState
    data object PreparingSnapshot : PdfExportUiState
    data object WritingPdf : PdfExportUiState
}

object DeviceReportNaming {
    const val REPORT_MIME_TYPE = "application/pdf"
    const val REPORT_SCHEMA_VERSION = "1.0"

    fun defaultFileName(
        epochMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            this.timeZone = timeZone
        }
        return "Bonnet_Report_${formatter.format(Date(epochMillis))}.pdf"
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun defaultFileName(
        epochMillis: Long,
        zoneId: ZoneId
    ): String = defaultFileName(epochMillis, TimeZone.getTimeZone(zoneId.id))

    fun formatGeneratedTimestamp(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).apply {
            this.timeZone = timeZone
        }
        return formatter.format(Date(epochMillis))
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun formatGeneratedTimestamp(
        epochMillis: Long,
        zoneId: ZoneId
    ): String = formatGeneratedTimestamp(epochMillis, TimeZone.getTimeZone(zoneId.id))
}
