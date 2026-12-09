package com.example.report

import com.example.model.StatusTone
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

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

    private val fileDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
    private val timestampFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z", Locale.US)

    fun defaultFileName(
        epochMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        return "DeviceInfo_Report_${fileDateFormatter.format(date)}.pdf"
    }

    fun formatGeneratedTimestamp(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val zoned = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        return timestampFormatter.format(zoned)
    }
}
