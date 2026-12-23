package com.example.report

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.text.LineBreaker
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.withTranslation
import com.example.model.StatusTone
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Renders a [DeviceReportDocument] into a multi-page A4 PDF using Android's native [PdfDocument]
 * and [StaticLayout] text wrapping, with repeated table headers across page breaks, keep-with-next
 * section headers, status tone highlights, and "Page X of Y" footers.
 */
object DeviceReportPdfGenerator {

    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842
    const val MARGIN_LEFT = 36f
    const val MARGIN_RIGHT = 36f
    const val MARGIN_TOP = 32f
    const val FOOTER_HEIGHT = 28f
    const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_LEFT - MARGIN_RIGHT // 523pt
    const val CONTENT_BOTTOM = PAGE_HEIGHT - FOOTER_HEIGHT - 10f

    // Key-Value Table column widths (sum = 523pt)
    private const val KV_PROP_WIDTH = 178f
    private const val KV_VAL_WIDTH = CONTENT_WIDTH - KV_PROP_WIDTH // 345pt

    // Sensor Table column widths (sum = 523pt)
    private const val SENSOR_COL_NAME = 128f
    private const val SENSOR_COL_TYPE = 132f
    private const val SENSOR_COL_VENDOR = 104f
    private const val SENSOR_COL_RANGE = 107f
    private const val SENSOR_COL_POWER = CONTENT_WIDTH -
        SENSOR_COL_NAME - SENSOR_COL_TYPE - SENSOR_COL_VENDOR - SENSOR_COL_RANGE // 52pt

    private const val CELL_PAD_H = 7f
    private const val CELL_PAD_V = 5f
    private const val RUNNING_HEADER_HEIGHT = 26f

    // Restrained technical report palette (light paper print-friendly)
    private val COLOR_PRIMARY = Color.rgb(0, 90, 193)        // DeviceInfo cobalt
    private val COLOR_PRIMARY_TINT = Color.rgb(235, 242, 252)
    private val COLOR_INK = Color.rgb(25, 28, 34)
    private val COLOR_INK_MUTED = Color.rgb(84, 92, 106)
    private val COLOR_BORDER = Color.rgb(212, 219, 229)
    private val COLOR_ZEBRA = Color.rgb(247, 249, 252)
    private val COLOR_HEADER_BG = Color.rgb(238, 242, 248)
    private val COLOR_NOTE_BG = Color.rgb(245, 247, 250)

    private val COLOR_TONE_POSITIVE = Color.rgb(14, 124, 58)
    private val COLOR_TONE_CRITICAL = Color.rgb(198, 40, 40)
    private val COLOR_TONE_WARNING = Color.rgb(178, 94, 2)
    private val COLOR_TONE_INFO = Color.rgb(0, 90, 193)
    private val COLOR_TONE_NEUTRAL = Color.rgb(90, 98, 112)

    internal sealed interface PageElement {
        val top: Float
        val bottom: Float

        data class ReportCoverHeader(
            override val top: Float,
            override val bottom: Float,
            val report: DeviceReportDocument,
            val subtitleLayout: StaticLayout,
            val privacyLayout: StaticLayout
        ) : PageElement

        data class SectionHeaderBanner(
            override val top: Float,
            override val bottom: Float,
            val code: String,
            val title: String,
            val subtitle: String?
        ) : PageElement

        data class KeyValueTableHeader(
            override val top: Float,
            override val bottom: Float,
            val sectionCode: String,
            val isContinuation: Boolean
        ) : PageElement

        data class KeyValueTableRow(
            override val top: Float,
            override val bottom: Float,
            val sectionCode: String,
            val rowIndex: Int,
            val labelLayout: StaticLayout,
            val valueLayout: StaticLayout,
            val tone: StatusTone?
        ) : PageElement

        data class SensorTableHeader(
            override val top: Float,
            override val bottom: Float,
            val sectionCode: String,
            val isContinuation: Boolean
        ) : PageElement

        data class SensorTableRow(
            override val top: Float,
            override val bottom: Float,
            val sectionCode: String,
            val rowIndex: Int,
            val nameLayout: StaticLayout,
            val typeLayout: StaticLayout,
            val vendorLayout: StaticLayout,
            val rangeLayout: StaticLayout,
            val powerLayout: StaticLayout
        ) : PageElement

        data class SectionNoteBox(
            override val top: Float,
            override val bottom: Float,
            val sectionCode: String,
            val noteLayout: StaticLayout
        ) : PageElement
    }

    internal data class ReportPage(
        val pageNumber: Int,
        val hasRunningHeader: Boolean,
        val elements: List<PageElement>
    )

    private class TypographySuite {
        val reportTitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            fontFeatureSettings = "liga 0"
        }
        val reportDevice = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_PRIMARY
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            fontFeatureSettings = "liga 0"
        }
        val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            fontFeatureSettings = "liga 0"
        }
        val bodyMuted = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_MUTED
            textSize = 8.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            fontFeatureSettings = "liga 0"
        }
        val bodyBold = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            fontFeatureSettings = "liga 0"
        }
        val mono = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 8.2f
            typeface = Typeface.MONOSPACE
            fontFeatureSettings = "liga 0"
        }
        val sectionBadge = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            fontFeatureSettings = "liga 0"
        }
        val sectionTitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            fontFeatureSettings = "liga 0"
        }
        val tableHeader = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_MUTED
            textSize = 8.0f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            fontFeatureSettings = "liga 0"
        }
        val sensorCell = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 7.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            fontFeatureSettings = "liga 0"
        }
        val sensorCellBold = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 7.9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            fontFeatureSettings = "liga 0"
        }
        val footer = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_MUTED
            textSize = 7.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            fontFeatureSettings = "liga 0"
        }

        fun valuePaint(isMonospace: Boolean, tone: StatusTone?): TextPaint {
            if (tone == null && !isMonospace) return body
            if (tone == null && isMonospace) return mono
            return TextPaint(if (isMonospace) mono else bodyBold).apply {
                color = toneColor(tone!!)
                fontFeatureSettings = "liga 0"
            }
        }

        private fun toneColor(tone: StatusTone): Int = when (tone) {
            StatusTone.POSITIVE -> COLOR_TONE_POSITIVE
            StatusTone.CRITICAL -> COLOR_TONE_CRITICAL
            StatusTone.WARNING -> COLOR_TONE_WARNING
            StatusTone.INFO -> COLOR_TONE_INFO
            StatusTone.NEUTRAL -> COLOR_TONE_NEUTRAL
        }
    }

    internal interface PdfPageHandle {
        val canvas: Canvas
    }

    internal interface PdfDocumentSession : AutoCloseable {
        fun startPage(width: Int, height: Int, pageNumber: Int): PdfPageHandle
        fun finishPage(page: PdfPageHandle)
        @Throws(IOException::class)
        fun writeTo(outputStream: OutputStream)
    }

    private class AndroidPdfDocumentSession : PdfDocumentSession {
        private val document = PdfDocument()

        private class AndroidPageHandle(val pdfPage: PdfDocument.Page) : PdfPageHandle {
            override val canvas: Canvas get() = pdfPage.canvas
        }

        override fun startPage(width: Int, height: Int, pageNumber: Int): PdfPageHandle {
            val info = PdfDocument.PageInfo.Builder(width, height, pageNumber).create()
            return AndroidPageHandle(document.startPage(info))
        }

        override fun finishPage(page: PdfPageHandle) {
            document.finishPage((page as AndroidPageHandle).pdfPage)
        }

        override fun writeTo(outputStream: OutputStream) {
            document.writeTo(outputStream)
        }

        override fun close() {
            document.close()
        }
    }

    /**
     * Generates PDF bytes directly into [outputStream]. Caller owns closing [outputStream].
     */
    @Throws(IOException::class)
    fun generateToStream(
        report: DeviceReportDocument,
        outputStream: OutputStream
    ) {
        generateToStream(report, outputStream) { AndroidPdfDocumentSession() }
    }

    @Throws(IOException::class)
    internal fun generateToStream(
        report: DeviceReportDocument,
        outputStream: OutputStream,
        sessionFactory: () -> PdfDocumentSession
    ) {
        val pages = paginate(report)
        val session = sessionFactory()
        try {
            val suite = TypographySuite()
            val totalPages = pages.size
            pages.forEach { page ->
                val pdfPage = session.startPage(PAGE_WIDTH, PAGE_HEIGHT, page.pageNumber)
                renderPage(
                    canvas = pdfPage.canvas,
                    report = report,
                    page = page,
                    totalPages = totalPages,
                    suite = suite
                )
                session.finishPage(pdfPage)
            }
            session.writeTo(outputStream)
            outputStream.flush()
        } catch (e: IOException) {
            throw e
        } catch (t: Throwable) {
            throw IOException(t.message ?: "Unable to render PDF document", t)
        } finally {
            session.close()
        }
    }

    @Throws(IOException::class)
    fun generateBytes(report: DeviceReportDocument): ByteArray {
        val buffer = ByteArrayOutputStream(32 * 1024)
        generateToStream(report, buffer)
        return buffer.toByteArray()
    }

    suspend fun writeBytesToUri(
        context: Context,
        uri: Uri,
        pdfBytes: ByteArray
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: context.contentResolver.openOutputStream(uri)
                ?: throw IOException("Unable to open destination file for writing.")
            stream.use { out ->
                out.write(pdfBytes)
                out.flush()
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun writePdfReport(
        context: Context,
        uri: Uri,
        report: DeviceReportDocument
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: context.contentResolver.openOutputStream(uri)
                ?: throw IOException("Unable to open destination file for writing.")
            stream.use { out ->
                generateToStream(report, out)
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    internal fun paginate(report: DeviceReportDocument): List<ReportPage> {
        val suite = TypographySuite()
        val pages = mutableListOf<ReportPage>()

        var pageNumber = 1
        var currentElements = mutableListOf<PageElement>()
        var hasRunningHeader = false

        val cover = buildCoverHeader(report, suite, MARGIN_TOP)
        currentElements.add(cover)
        var cursorY = cover.bottom + 14f

        fun startNewPage() {
            pages.add(
                ReportPage(
                    pageNumber = pageNumber,
                    hasRunningHeader = hasRunningHeader,
                    elements = currentElements
                )
            )
            pageNumber++
            hasRunningHeader = true
            currentElements = mutableListOf()
            cursorY = MARGIN_TOP + RUNNING_HEADER_HEIGHT + 8f
        }

        report.sections.forEachIndexed { sectionIndex, section ->
            if (sectionIndex > 0) {
                cursorY += 12f
            }

            val sectionHeaderHeight = measureSectionHeaderHeight(section.subtitle)
            val tableHeaderHeight = 20f

            when (val content = section.content) {
                is ReportSectionContent.KeyValueTable -> {
                    val preparedRows = content.rows.ifEmpty {
                        listOf(
                            ReportKeyValueRow(
                                label = "Status",
                                value = "Unavailable (No entries reported for this section)"
                            )
                        )
                    }.mapIndexed { idx, row ->
                        val labelLayout = buildStaticLayout(
                            row.label,
                            suite.bodyBold,
                            (KV_PROP_WIDTH - 2 * CELL_PAD_H).toInt()
                        )
                        val valueLayout = buildStaticLayout(
                            row.value,
                            suite.valuePaint(row.isMonospace, row.tone),
                            (KV_VAL_WIDTH - 2 * CELL_PAD_H).toInt()
                        )
                        val rowHeight = maxOf(labelLayout.height, valueLayout.height) + 2f * CELL_PAD_V
                        Triple(idx, row to (labelLayout to valueLayout), rowHeight)
                    }

                    val minRowsHeight = preparedRows.take(2).sumOf { it.third.toDouble() }.toFloat()
                    val minInitialBlock = sectionHeaderHeight + 4f + tableHeaderHeight + minRowsHeight
                    if (currentElements.isNotEmpty() && cursorY + minInitialBlock > CONTENT_BOTTOM) {
                        startNewPage()
                    }

                    val headerElement = PageElement.SectionHeaderBanner(
                        top = cursorY,
                        bottom = cursorY + sectionHeaderHeight,
                        code = section.code,
                        title = section.title,
                        subtitle = section.subtitle
                    )
                    currentElements.add(headerElement)
                    cursorY = headerElement.bottom + 4f

                    val tableHeader = PageElement.KeyValueTableHeader(
                        top = cursorY,
                        bottom = cursorY + tableHeaderHeight,
                        sectionCode = section.code,
                        isContinuation = false
                    )
                    currentElements.add(tableHeader)
                    cursorY = tableHeader.bottom

                    preparedRows.forEach { (idx, pair, rowHeight) ->
                        val (row, layouts) = pair
                        if (cursorY + rowHeight > CONTENT_BOTTOM) {
                            startNewPage()
                            val continuedHeader = PageElement.KeyValueTableHeader(
                                top = cursorY,
                                bottom = cursorY + tableHeaderHeight,
                                sectionCode = section.code,
                                isContinuation = true
                            )
                            currentElements.add(continuedHeader)
                            cursorY = continuedHeader.bottom
                        }
                        val rowElement = PageElement.KeyValueTableRow(
                            top = cursorY,
                            bottom = cursorY + rowHeight,
                            sectionCode = section.code,
                            rowIndex = idx,
                            labelLayout = layouts.first,
                            valueLayout = layouts.second,
                            tone = row.tone
                        )
                        currentElements.add(rowElement)
                        cursorY = rowElement.bottom
                    }

                    content.note?.takeIf { it.isNotBlank() }?.let { noteText ->
                        val noteLayout = buildStaticLayout(
                            noteText,
                            suite.bodyMuted,
                            (CONTENT_WIDTH - 16f).toInt()
                        )
                        val noteHeight = noteLayout.height + 12f
                        if (cursorY + 6f + noteHeight > CONTENT_BOTTOM) {
                            startNewPage()
                        } else {
                            cursorY += 6f
                        }
                        val noteElement = PageElement.SectionNoteBox(
                            top = cursorY,
                            bottom = cursorY + noteHeight,
                            sectionCode = section.code,
                            noteLayout = noteLayout
                        )
                        currentElements.add(noteElement)
                        cursorY = noteElement.bottom
                    }
                }

                is ReportSectionContent.SensorTable -> {
                    val sensorRows = content.rows
                    if (sensorRows.isEmpty()) {
                        val emptyLayout = buildStaticLayout(
                            content.emptyMessage,
                            suite.bodyMuted,
                            (CONTENT_WIDTH - 16f).toInt()
                        )
                        val noteHeight = emptyLayout.height + 14f
                        if (cursorY + sectionHeaderHeight + 4f + noteHeight > CONTENT_BOTTOM) {
                            startNewPage()
                        }
                        val headerElement = PageElement.SectionHeaderBanner(
                            top = cursorY,
                            bottom = cursorY + sectionHeaderHeight,
                            code = section.code,
                            title = section.title,
                            subtitle = section.subtitle
                        )
                        currentElements.add(headerElement)
                        cursorY = headerElement.bottom + 6f

                        val noteElement = PageElement.SectionNoteBox(
                            top = cursorY,
                            bottom = cursorY + noteHeight,
                            sectionCode = section.code,
                            noteLayout = emptyLayout
                        )
                        currentElements.add(noteElement)
                        cursorY = noteElement.bottom
                    } else {
                        val preparedSensors = sensorRows.mapIndexed { idx, row ->
                            val nameLayout = buildStaticLayout(
                                row.displayName,
                                suite.sensorCellBold,
                                (SENSOR_COL_NAME - 2 * CELL_PAD_H).toInt()
                            )
                            val typeLayout = buildStaticLayout(
                                row.typeSummary,
                                suite.sensorCell,
                                (SENSOR_COL_TYPE - 2 * CELL_PAD_H).toInt()
                            )
                            val vendorLayout = buildStaticLayout(
                                row.vendorAndVersion,
                                suite.sensorCell,
                                (SENSOR_COL_VENDOR - 2 * CELL_PAD_H).toInt()
                            )
                            val rangeLayout = buildStaticLayout(
                                row.resolutionAndRange,
                                suite.sensorCell,
                                (SENSOR_COL_RANGE - 2 * CELL_PAD_H).toInt()
                            )
                            val powerLayout = buildStaticLayout(
                                row.power,
                                suite.sensorCell,
                                (SENSOR_COL_POWER - 2 * CELL_PAD_H).toInt()
                            )
                            val maxH = maxOf(
                                nameLayout.height,
                                typeLayout.height,
                                vendorLayout.height,
                                rangeLayout.height,
                                powerLayout.height
                            ) + 2f * CELL_PAD_V
                            Pair(
                                idx,
                                listOf(nameLayout, typeLayout, vendorLayout, rangeLayout, powerLayout) to maxH
                            )
                        }

                        val minRowsH = preparedSensors.take(2).sumOf { it.second.second.toDouble() }.toFloat()
                        if (currentElements.isNotEmpty() &&
                            cursorY + sectionHeaderHeight + 4f + tableHeaderHeight + minRowsH > CONTENT_BOTTOM
                        ) {
                            startNewPage()
                        }

                        val headerElement = PageElement.SectionHeaderBanner(
                            top = cursorY,
                            bottom = cursorY + sectionHeaderHeight,
                            code = section.code,
                            title = section.title,
                            subtitle = section.subtitle
                        )
                        currentElements.add(headerElement)
                        cursorY = headerElement.bottom + 4f

                        val tableHeader = PageElement.SensorTableHeader(
                            top = cursorY,
                            bottom = cursorY + tableHeaderHeight,
                            sectionCode = section.code,
                            isContinuation = false
                        )
                        currentElements.add(tableHeader)
                        cursorY = tableHeader.bottom

                        preparedSensors.forEach { (idx, pair) ->
                            val (layouts, rowHeight) = pair
                            if (cursorY + rowHeight > CONTENT_BOTTOM) {
                                startNewPage()
                                val continuedHeader = PageElement.SensorTableHeader(
                                    top = cursorY,
                                    bottom = cursorY + tableHeaderHeight,
                                    sectionCode = section.code,
                                    isContinuation = true
                                )
                                currentElements.add(continuedHeader)
                                cursorY = continuedHeader.bottom
                            }
                            val sensorRowElement = PageElement.SensorTableRow(
                                top = cursorY,
                                bottom = cursorY + rowHeight,
                                sectionCode = section.code,
                                rowIndex = idx,
                                nameLayout = layouts[0],
                                typeLayout = layouts[1],
                                vendorLayout = layouts[2],
                                rangeLayout = layouts[3],
                                powerLayout = layouts[4]
                            )
                            currentElements.add(sensorRowElement)
                            cursorY = sensorRowElement.bottom
                        }
                    }
                }
            }
        }

        if (currentElements.isNotEmpty()) {
            pages.add(
                ReportPage(
                    pageNumber = pageNumber,
                    hasRunningHeader = hasRunningHeader,
                    elements = currentElements
                )
            )
        }
        return pages
    }

    private fun buildCoverHeader(
        report: DeviceReportDocument,
        suite: TypographySuite,
        top: Float
    ): PageElement.ReportCoverHeader {
        val innerWidth = (CONTENT_WIDTH - 24f).toInt()
        val subtitleLayout = buildStaticLayout(report.deviceSubtitle, suite.bodyMuted, innerWidth)
        val privacyLayout = buildStaticLayout(report.privacyStatement, suite.footer, innerWidth)
        val totalHeight = 14f + 20f + 16f + subtitleLayout.height + 8f + 22f + 8f + privacyLayout.height + 12f
        return PageElement.ReportCoverHeader(
            top = top,
            bottom = top + totalHeight,
            report = report,
            subtitleLayout = subtitleLayout,
            privacyLayout = privacyLayout
        )
    }

    private fun measureSectionHeaderHeight(subtitle: String?): Float {
        return if (subtitle.isNullOrBlank()) 24f else 34f
    }

    private fun buildStaticLayout(
        text: String,
        paint: TextPaint,
        maxWidthPx: Int
    ): StaticLayout {
        val safeText = insertSoftBreaksForLongTokens(text.ifEmpty { " " })
        val safeWidth = maxWidthPx.coerceAtLeast(16)
        val builder = StaticLayout.Builder
            .obtain(safeText, 0, safeText.length, paint, safeWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(1.5f, 1.0f)
            .setIncludePad(false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setBreakStrategy(LineBreaker.BREAK_STRATEGY_HIGH_QUALITY)
        } else {
            @SuppressLint("WrongConstant")
            fun setLegacyBreakStrategy() {
                builder.setBreakStrategy(Layout.BREAK_STRATEGY_HIGH_QUALITY)
            }
            setLegacyBreakStrategy()
        }
        return builder.build()
    }

    private fun insertSoftBreaksForLongTokens(text: String, maxUnbrokenLength: Int = 24): String {
        if (text.length <= maxUnbrokenLength) return text
        val result = StringBuilder(text.length + 16)
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (ch.isWhitespace()) {
                result.append(ch)
                i++
                continue
            }
            val start = i
            while (i < text.length && !text[i].isWhitespace()) {
                i++
            }
            val tokenLen = i - start
            if (tokenLen <= maxUnbrokenLength) {
                result.append(text, start, i)
            } else {
                var runWithoutBreak = 0
                for (j in start until i) {
                    val tc = text[j]
                    result.append(tc)
                    runWithoutBreak++
                    val isLastInToken = j == i - 1
                    if (!isLastInToken) {
                        val isDelimiter = tc == '/' || tc == ':' || tc == '_' || tc == '.' || tc == '-' || tc == ','
                        if ((isDelimiter && runWithoutBreak >= 6) || runWithoutBreak >= maxUnbrokenLength) {
                            result.append('\u200B')
                            runWithoutBreak = 0
                        }
                    }
                }
            }
        }
        return result.toString()
    }

    private fun renderPage(
        canvas: Canvas,
        report: DeviceReportDocument,
        page: ReportPage,
        totalPages: Int,
        suite: TypographySuite
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = COLOR_BORDER
            strokeWidth = 0.75f
        }

        if (page.hasRunningHeader) {
            drawRunningHeader(canvas, report, suite, strokePaint)
        }

        page.elements.forEach { element ->
            when (element) {
                is PageElement.ReportCoverHeader -> drawCoverHeader(canvas, element, suite, fillPaint, strokePaint)
                is PageElement.SectionHeaderBanner -> drawSectionHeader(canvas, element, suite, fillPaint)
                is PageElement.KeyValueTableHeader -> drawKeyValueHeader(canvas, element, suite, fillPaint, strokePaint)
                is PageElement.KeyValueTableRow -> drawKeyValueRow(canvas, element, fillPaint, strokePaint)
                is PageElement.SensorTableHeader -> drawSensorHeader(canvas, element, suite, fillPaint, strokePaint)
                is PageElement.SensorTableRow -> drawSensorRow(canvas, element, fillPaint, strokePaint)
                is PageElement.SectionNoteBox -> drawNoteBox(canvas, element, fillPaint, strokePaint)
            }
        }

        drawFooter(canvas, report, page.pageNumber, totalPages, suite, strokePaint)
    }

    private fun drawRunningHeader(
        canvas: Canvas,
        report: DeviceReportDocument,
        suite: TypographySuite,
        strokePaint: Paint
    ) {
        val textY = MARGIN_TOP + 12f
        val leftText = "${report.reportTitle} · ${report.deviceSummary}"
        canvas.drawText(leftText, MARGIN_LEFT, textY, suite.tableHeader)

        val rightText = report.generatedAtFormatted
        val rightWidth = suite.footer.measureText(rightText)
        canvas.drawText(rightText, MARGIN_LEFT + CONTENT_WIDTH - rightWidth, textY, suite.footer)

        val lineY = MARGIN_TOP + RUNNING_HEADER_HEIGHT - 4f
        canvas.drawLine(MARGIN_LEFT, lineY, MARGIN_LEFT + CONTENT_WIDTH, lineY, strokePaint)
    }

    private fun drawCoverHeader(
        canvas: Canvas,
        element: PageElement.ReportCoverHeader,
        suite: TypographySuite,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        val report = element.report
        val boxRect = RectF(MARGIN_LEFT, element.top, MARGIN_LEFT + CONTENT_WIDTH, element.bottom)

        fillPaint.color = COLOR_PRIMARY_TINT
        canvas.drawRoundRect(boxRect, 8f, 8f, fillPaint)

        strokePaint.color = COLOR_BORDER
        canvas.drawRoundRect(boxRect, 8f, 8f, strokePaint)

        // Left cobalt accent bar
        fillPaint.color = COLOR_PRIMARY
        canvas.drawRoundRect(
            RectF(MARGIN_LEFT, element.top, MARGIN_LEFT + 5f, element.bottom),
            3f,
            3f,
            fillPaint
        )

        var y = element.top + 22f
        val leftX = MARGIN_LEFT + 14f

        canvas.drawText(report.reportTitle, leftX, y, suite.reportTitle)
        y += 18f
        canvas.drawText(report.deviceSummary, leftX, y, suite.reportDevice)
        y += 6f

        canvas.save()
        canvas.translate(leftX, y)
        element.subtitleLayout.draw(canvas)
        canvas.restore()
        y += element.subtitleLayout.height + 8f

        // Metadata line
        val metaText = "Generated: ${report.generatedAtFormatted}   ·   App v${report.appVersion}   ·   Schema v${report.schemaVersion}"
        canvas.drawText(metaText, leftX, y + 10f, suite.bodyBold)
        y += 22f

        canvas.withTranslation(leftX, y) {
            element.privacyLayout.draw(this)
        }
    }

    private fun drawSectionHeader(
        canvas: Canvas,
        element: PageElement.SectionHeaderBanner,
        suite: TypographySuite,
        fillPaint: Paint
    ) {
        val badgeSize = 18f
        val badgeTop = element.top + 2f
        fillPaint.color = COLOR_PRIMARY
        canvas.drawRoundRect(
            RectF(MARGIN_LEFT, badgeTop, MARGIN_LEFT + badgeSize, badgeTop + badgeSize),
            4f,
            4f,
            fillPaint
        )

        val codeWidth = suite.sectionBadge.measureText(element.code)
        canvas.drawText(
            element.code,
            MARGIN_LEFT + (badgeSize - codeWidth) / 2f,
            badgeTop + 12.5f,
            suite.sectionBadge
        )

        val textX = MARGIN_LEFT + badgeSize + 8f
        canvas.drawText(element.title, textX, badgeTop + 13f, suite.sectionTitle)

        element.subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
            canvas.drawText(sub, textX, badgeTop + 25f, suite.bodyMuted)
        }
    }

    private fun drawKeyValueHeader(
        canvas: Canvas,
        element: PageElement.KeyValueTableHeader,
        suite: TypographySuite,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        val rect = RectF(MARGIN_LEFT, element.top, MARGIN_LEFT + CONTENT_WIDTH, element.bottom)
        fillPaint.color = COLOR_HEADER_BG
        canvas.drawRect(rect, fillPaint)
        strokePaint.color = COLOR_BORDER
        canvas.drawRect(rect, strokePaint)

        val dividerX = MARGIN_LEFT + KV_PROP_WIDTH
        canvas.drawLine(dividerX, element.top, dividerX, element.bottom, strokePaint)

        val baseline = element.top + 13f
        val propHeader = if (element.isContinuation) "PROPERTY (CONTINUED)" else "PROPERTY"
        canvas.drawText(propHeader, MARGIN_LEFT + CELL_PAD_H, baseline, suite.tableHeader)
        canvas.drawText("VALUE", dividerX + CELL_PAD_H, baseline, suite.tableHeader)
    }

    private fun drawKeyValueRow(
        canvas: Canvas,
        element: PageElement.KeyValueTableRow,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        val rect = RectF(MARGIN_LEFT, element.top, MARGIN_LEFT + CONTENT_WIDTH, element.bottom)
        if (element.rowIndex % 2 == 1) {
            fillPaint.color = COLOR_ZEBRA
            canvas.drawRect(rect, fillPaint)
        }
        strokePaint.color = COLOR_BORDER
        canvas.drawRect(rect, strokePaint)

        val dividerX = MARGIN_LEFT + KV_PROP_WIDTH
        canvas.drawLine(dividerX, element.top, dividerX, element.bottom, strokePaint)

        canvas.withTranslation(MARGIN_LEFT + CELL_PAD_H, element.top + CELL_PAD_V) {
            element.labelLayout.draw(this)
        }

        canvas.withTranslation(dividerX + CELL_PAD_H, element.top + CELL_PAD_V) {
            element.valueLayout.draw(this)
        }
    }

    private fun drawSensorHeader(
        canvas: Canvas,
        element: PageElement.SensorTableHeader,
        suite: TypographySuite,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        val rect = RectF(MARGIN_LEFT, element.top, MARGIN_LEFT + CONTENT_WIDTH, element.bottom)
        fillPaint.color = COLOR_HEADER_BG
        canvas.drawRect(rect, fillPaint)
        strokePaint.color = COLOR_BORDER
        canvas.drawRect(rect, strokePaint)

        val cols = listOf(
            SENSOR_COL_NAME to if (element.isContinuation) "SENSOR (CONT.)" else "SENSOR",
            SENSOR_COL_TYPE to "TYPE",
            SENSOR_COL_VENDOR to "VENDOR / VER",
            SENSOR_COL_RANGE to "RES / MAX RANGE",
            SENSOR_COL_POWER to "POWER"
        )
        var x = MARGIN_LEFT
        val baseline = element.top + 13f
        cols.forEachIndexed { idx, (width, title) ->
            canvas.drawText(title, x + CELL_PAD_H, baseline, suite.tableHeader)
            x += width
            if (idx < cols.lastIndex) {
                canvas.drawLine(x, element.top, x, element.bottom, strokePaint)
            }
        }
    }

    private fun drawSensorRow(
        canvas: Canvas,
        element: PageElement.SensorTableRow,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        val rect = RectF(MARGIN_LEFT, element.top, MARGIN_LEFT + CONTENT_WIDTH, element.bottom)
        if (element.rowIndex % 2 == 1) {
            fillPaint.color = COLOR_ZEBRA
            canvas.drawRect(rect, fillPaint)
        }
        strokePaint.color = COLOR_BORDER
        canvas.drawRect(rect, strokePaint)

        val cols = listOf(
            SENSOR_COL_NAME to element.nameLayout,
            SENSOR_COL_TYPE to element.typeLayout,
            SENSOR_COL_VENDOR to element.vendorLayout,
            SENSOR_COL_RANGE to element.rangeLayout,
            SENSOR_COL_POWER to element.powerLayout
        )
        var x = MARGIN_LEFT
        cols.forEachIndexed { idx, (width, layout) ->
            canvas.withTranslation(x + CELL_PAD_H, element.top + CELL_PAD_V) {
                layout.draw(this)
            }
            x += width
            if (idx < cols.lastIndex) {
                canvas.drawLine(x, element.top, x, element.bottom, strokePaint)
            }
        }
    }

    private fun drawNoteBox(
        canvas: Canvas,
        element: PageElement.SectionNoteBox,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        val rect = RectF(MARGIN_LEFT, element.top, MARGIN_LEFT + CONTENT_WIDTH, element.bottom)
        fillPaint.color = COLOR_NOTE_BG
        canvas.drawRoundRect(rect, 4f, 4f, fillPaint)
        strokePaint.color = COLOR_BORDER
        canvas.drawRoundRect(rect, 4f, 4f, strokePaint)

        canvas.withTranslation(MARGIN_LEFT + 8f, element.top + 6f) {
            element.noteLayout.draw(this)
        }
    }

    private fun drawFooter(
        canvas: Canvas,
        report: DeviceReportDocument,
        pageNumber: Int,
        totalPages: Int,
        suite: TypographySuite,
        strokePaint: Paint
    ) {
        val lineY = PAGE_HEIGHT - FOOTER_HEIGHT
        strokePaint.color = COLOR_BORDER
        canvas.drawLine(MARGIN_LEFT, lineY, MARGIN_LEFT + CONTENT_WIDTH, lineY, strokePaint)

        val baseline = lineY + 14f
        val leftText = "Bonnet v${report.appVersion} · Report Schema v${report.schemaVersion} · Local Diagnostics Only"
        canvas.drawText(leftText, MARGIN_LEFT, baseline, suite.footer)

        val rightText = "Page $pageNumber of $totalPages"
        val rightWidth = suite.footer.measureText(rightText)
        canvas.drawText(rightText, MARGIN_LEFT + CONTENT_WIDTH - rightWidth, baseline, suite.footer)
    }
}
