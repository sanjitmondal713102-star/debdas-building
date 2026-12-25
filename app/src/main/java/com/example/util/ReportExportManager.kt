package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ReportTableData(
    val title: String,
    val subtitle: String,
    val companyName: String,
    val companyAddress: String,
    val generatedAt: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val summaryItems: List<Pair<String, String>> = emptyList(),
    val columnWeights: List<Float> = emptyList()
)

object ReportExportManager {

    private const val PAGE_WIDTH = 842  // A4 Landscape in points for spacious tables
    private const val PAGE_HEIGHT = 595
    private const val MARGIN = 32f

    suspend fun writeCsv(outputStream: OutputStream, report: ReportTableData) =
        withContext(Dispatchers.IO) {
            val sb = StringBuilder()
            // UTF-8 BOM ensures Microsoft Excel displays Bengali characters cleanly
            sb.append('\uFEFF')
            sb.appendLine(csvRow(listOf(report.companyName)))
            if (report.companyAddress.isNotBlank()) {
                sb.appendLine(csvRow(listOf(report.companyAddress)))
            }
            sb.appendLine(csvRow(listOf(report.title, report.subtitle)))
            sb.appendLine(csvRow(listOf("Generated", report.generatedAt)))
            sb.appendLine()
            sb.appendLine(csvRow(report.headers))
            for (row in report.rows) {
                sb.appendLine(csvRow(row))
            }
            if (report.summaryItems.isNotEmpty()) {
                sb.appendLine()
                for ((label, value) in report.summaryItems) {
                    sb.appendLine(csvRow(listOf(label, value)))
                }
            }
            outputStream.write(sb.toString().toByteArray(StandardCharsets.UTF_8))
            outputStream.flush()
        }

    /**
     * Writes a genuine minimal Office Open XML (.xlsx) workbook using ZipOutputStream
     * (zero bulky POI dependency, full Bengali Unicode inlineStr support).
     */
    suspend fun writeXlsx(outputStream: OutputStream, report: ReportTableData) =
        withContext(Dispatchers.IO) {
            val allRows = mutableListOf<List<String>>()
            allRows.add(listOf(report.companyName))
            if (report.companyAddress.isNotBlank()) allRows.add(listOf(report.companyAddress))
            allRows.add(listOf(report.title, report.subtitle))
            allRows.add(listOf("Generated", report.generatedAt))
            allRows.add(emptyList())
            val headerRowIndex = allRows.size + 1
            allRows.add(report.headers)
            allRows.addAll(report.rows)
            if (report.summaryItems.isNotEmpty()) {
                allRows.add(emptyList())
                report.summaryItems.forEach { (k, v) -> allRows.add(listOf(k, v)) }
            }

            val bytes = buildXlsxBytes(allRows, headerRowIndex)
            outputStream.write(bytes)
            outputStream.flush()
        }

    fun buildXlsxBytes(rows: List<List<String>>, headerRowIndex1Based: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            zip.putEntryText("[Content_Types].xml", CONTENT_TYPES_XML)
            zip.putEntryText("_rels/.rels", ROOT_RELS_XML)
            zip.putEntryText("xl/workbook.xml", WORKBOOK_XML)
            zip.putEntryText("xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
            zip.putEntryText("xl/styles.xml", STYLES_XML)
            zip.putEntryText("xl/worksheets/sheet1.xml", buildSheetXml(rows, headerRowIndex1Based))
        }
        return baos.toByteArray()
    }

    /**
     * Renders a clean, paginated A4 landscape PDF with Bengali font shaping via StaticLayout.
     */
    suspend fun writePdf(context: Context, outputStream: OutputStream, report: ReportTableData) =
        withContext(Dispatchers.IO) {
            val bengaliTypeface: Typeface = runCatching {
                ResourcesCompat.getFont(context, R.font.noto_sans_bengali)
            }.getOrNull() ?: Typeface.DEFAULT

            val boldTypeface = Typeface.create(bengaliTypeface, Typeface.BOLD)
            val contentWidth = PAGE_WIDTH - (MARGIN * 2)
            val colCount = report.headers.size.coerceAtLeast(1)
            val weights = if (report.columnWeights.size == colCount) {
                report.columnWeights
            } else {
                List(colCount) { 1f }
            }
            val weightSum = weights.sum().coerceAtLeast(1f)
            val colWidths = weights.map { (it / weightSum) * contentWidth }

            val navyPaint = Paint().apply { color = Color.parseColor("#0F2544") }
            val orangePaint = Paint().apply { color = Color.parseColor("#F26419") }
            val zebraPaint = Paint().apply { color = Color.parseColor("#F4F6FA") }
            val linePaint = Paint().apply {
                color = Color.parseColor("#D9E0EC")
                strokeWidth = 0.8f
            }
            val summaryBgPaint = Paint().apply { color = Color.parseColor("#FFF0E6") }

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 15f
                typeface = boldTypeface
            }
            val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DCE6F5")
                textSize = 9.5f
                typeface = bengaliTypeface
            }
            val headerCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.5f
                typeface = boldTypeface
            }
            val bodyCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1A2332")
                textSize = 8f
                typeface = bengaliTypeface
            }
            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#5F6B7E")
                textSize = 7.5f
                typeface = bengaliTypeface
            }

            val document = PdfDocument()
            try {
                var pageNum = 1
                var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                var canvas = page.canvas
                var y = drawPdfHeader(canvas, report, MARGIN, contentWidth, navyPaint, orangePaint, titlePaint, subtitlePaint)
                y = drawTableRow(canvas, report.headers, colWidths, MARGIN, y, headerCellPaint, navyPaint, linePaint, isHeader = true)

                for ((rowIdx, row) in report.rows.withIndex()) {
                    val estimatedHeight = measureRowHeight(row, colWidths, bodyCellPaint)
                    if (y + estimatedHeight > PAGE_HEIGHT - 54f) {
                        drawPdfFooter(canvas, report.companyName, pageNum, footerPaint)
                        document.finishPage(page)
                        pageNum++
                        page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                        canvas = page.canvas
                        y = MARGIN
                        y = drawTableRow(canvas, report.headers, colWidths, MARGIN, y, headerCellPaint, navyPaint, linePaint, isHeader = true)
                    }
                    val bg = if (rowIdx % 2 == 1) zebraPaint else null
                    y = drawTableRow(canvas, row, colWidths, MARGIN, y, bodyCellPaint, bg, linePaint, isHeader = false)
                }

                if (report.summaryItems.isNotEmpty()) {
                    y += 12f
                    val summaryHeight = 22f * ((report.summaryItems.size + 1) / 2) + 12f
                    if (y + summaryHeight > PAGE_HEIGHT - 44f) {
                        drawPdfFooter(canvas, report.companyName, pageNum, footerPaint)
                        document.finishPage(page)
                        pageNum++
                        page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                        canvas = page.canvas
                        y = MARGIN
                    }
                    canvas.drawRect(MARGIN, y, MARGIN + contentWidth, y + summaryHeight, summaryBgPaint)
                    canvas.drawRect(MARGIN, y, MARGIN + 4f, y + summaryHeight, orangePaint)
                    var sx = MARGIN + 14f
                    var sy = y + 8f
                    val colW = (contentWidth - 28f) / 2f
                    report.summaryItems.forEachIndexed { i, (label, value) ->
                        val text = "$label: $value"
                        val layout = StaticLayout.Builder.obtain(
                            text, 0, text.length, bodyCellPaint, colW.toInt().coerceAtLeast(20)
                        ).build()
                        canvas.save()
                        canvas.translate(sx, sy)
                        layout.draw(canvas)
                        canvas.restore()
                        if (i % 2 == 0) {
                            sx = MARGIN + 14f + colW
                        } else {
                            sx = MARGIN + 14f
                            sy += 20f
                        }
                    }
                }

                drawPdfFooter(canvas, report.companyName, pageNum, footerPaint)
                document.finishPage(page)
                document.writeTo(outputStream)
                outputStream.flush()
            } finally {
                runCatching { document.close() }
            }
        }

    fun shareExportFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun getExportCacheFile(context: Context, fileName: String): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, fileName)
    }

    private fun drawPdfHeader(
        canvas: Canvas,
        report: ReportTableData,
        margin: Float,
        contentWidth: Float,
        navyPaint: Paint,
        orangePaint: Paint,
        titlePaint: TextPaint,
        subtitlePaint: TextPaint
    ): Float {
        val headerHeight = 68f
        canvas.drawRect(margin, margin, margin + contentWidth, margin + headerHeight, navyPaint)
        canvas.drawRect(margin, margin + headerHeight - 4f, margin + contentWidth, margin + headerHeight, orangePaint)

        val titleLayout = StaticLayout.Builder.obtain(
            report.companyName, 0, report.companyName.length, titlePaint, (contentWidth - 28f).toInt()
        ).build()
        canvas.save()
        canvas.translate(margin + 14f, margin + 10f)
        titleLayout.draw(canvas)
        canvas.restore()

        val meta = "${report.title}  |  ${report.subtitle}  |  ${report.generatedAt}"
        val subLayout = StaticLayout.Builder.obtain(
            meta, 0, meta.length, subtitlePaint, (contentWidth - 28f).toInt()
        ).build()
        canvas.save()
        canvas.translate(margin + 14f, margin + 36f)
        subLayout.draw(canvas)
        canvas.restore()

        return margin + headerHeight + 10f
    }

    private fun measureRowHeight(
        cells: List<String>,
        colWidths: List<Float>,
        paint: TextPaint
    ): Float {
        var maxH = 18f
        for (i in colWidths.indices) {
            val text = cells.getOrNull(i).orEmpty()
            val innerW = (colWidths[i] - 8f).toInt().coerceAtLeast(16)
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, innerW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            val h = layout.height + 8f
            if (h > maxH) maxH = h
        }
        return maxH
    }

    private fun drawTableRow(
        canvas: Canvas,
        cells: List<String>,
        colWidths: List<Float>,
        startX: Float,
        startY: Float,
        paint: TextPaint,
        bgPaint: Paint?,
        linePaint: Paint,
        isHeader: Boolean
    ): Float {
        val rowHeight = measureRowHeight(cells, colWidths, paint) + if (isHeader) 4f else 0f
        val totalWidth = colWidths.sum()
        if (bgPaint != null) {
            canvas.drawRect(startX, startY, startX + totalWidth, startY + rowHeight, bgPaint)
        }
        var x = startX
        for (i in colWidths.indices) {
            val w = colWidths[i]
            val text = cells.getOrNull(i).orEmpty()
            val innerW = (w - 8f).toInt().coerceAtLeast(16)
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, innerW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            canvas.save()
            canvas.translate(x + 4f, startY + 5f)
            layout.draw(canvas)
            canvas.restore()
            x += w
        }
        canvas.drawLine(startX, startY + rowHeight, startX + totalWidth, startY + rowHeight, linePaint)
        return startY + rowHeight
    }

    private fun drawPdfFooter(
        canvas: Canvas,
        companyName: String,
        pageNum: Int,
        paint: TextPaint
    ) {
        canvas.drawText(
            "$companyName • Offline Report",
            MARGIN,
            PAGE_HEIGHT - 18f,
            paint
        )
        canvas.drawText(
            "Page $pageNum",
            PAGE_WIDTH - MARGIN - 42f,
            PAGE_HEIGHT - 18f,
            paint
        )
    }

    fun csvRow(fields: List<String>): String =
        fields.joinToString(",") { raw ->
            val safe = sanitizeForSpreadsheet(raw)
            val escaped = safe.replace("\"", "\"\"")
            "\"$escaped\""
        }

    private fun sanitizeForSpreadsheet(value: String): String {
        if (value.isEmpty()) return value
        val first = value[0]
        return if (first == '=' || first == '@' || first == '\t' || first == '\r') {
            "'$value"
        } else {
            value
        }
    }

    private fun xmlEscape(text: String): String =
        sanitizeForSpreadsheet(text)
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    private fun colName(index0: Int): String {
        var n = index0
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A' + (n % 26)))
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun buildSheetXml(rows: List<List<String>>, headerRow1Based: Int): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            val styleAttr = if (rNum == 1 || rNum == headerRow1Based) """ s="1"""" else ""
            sb.append("""<row r="$rNum">""")
            row.forEachIndexed { cIdx, cell ->
                val ref = "${colName(cIdx)}$rNum"
                val num = cell.toDoubleOrNull()
                if (num != null && !cell.startsWith("0") && cell.length < 15 && rNum != headerRow1Based) {
                    sb.append("""<c r="$ref"$styleAttr><v>$num</v></c>""")
                } else {
                    sb.append("""<c r="$ref" t="inlineStr"$styleAttr><is><t xml:space="preserve">${xmlEscape(cell)}</t></is></c>""")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun ZipOutputStream.putEntryText(name: String, content: String) {
        putNextEntry(ZipEntry(name))
        write(content.toByteArray(StandardCharsets.UTF_8))
        closeEntry()
    }

    private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private const val WORKBOOK_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Report" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

    private const val WORKBOOK_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0F2544"/></patternFill></fill>
  </fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""
}
