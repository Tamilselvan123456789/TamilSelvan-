package com.example.service

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

sealed class ExcelCell {
    data class Text(val value: String) : ExcelCell()
    data class Number(val value: Double) : ExcelCell()
    data class Formula(val expression: String) : ExcelCell()
}

/**
 * Zero-dependency pure Kotlin OOXML (.xlsx) spreadsheet generator.
 * Produces real Excel workbooks with styled emerald header rows, auto-sized columns,
 * numeric cells, and live Excel =SUM(...) formula totals — opens cleanly in Excel,
 * Google Sheets, WPS Office, and LibreOffice.
 */
class ExcelReportService(private val context: Context) {

    private val reportsDir: File
        get() = File(context.cacheDir, "reports").apply { if (!exists()) mkdirs() }

    suspend fun generateWorkbook(
        baseFileName: String,
        sheetTitle: String,
        headers: List<String>,
        rows: List<List<ExcelCell>>,
        sumColumnIndices: Set<Int> = emptySet()
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val safeSheet = sheetTitle.take(28).replace(Regex("[\\\\/*?:\\[\\]]"), " ").ifBlank { "Report" }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(reportsDir, "${baseFileName}_$stamp.xlsx")

            val colWidths = headers.indices.map { c ->
                val headerLen = headers[c].length
                val maxDataLen = rows.maxOfOrNull { r ->
                    when (val cell = r.getOrNull(c)) {
                        is ExcelCell.Text -> cell.value.length
                        is ExcelCell.Number -> "%.2f".format(cell.value).length + 2
                        is ExcelCell.Formula -> 12
                        null -> 0
                    }
                } ?: 8
                (maxOf(headerLen, maxDataLen) + 4).coerceIn(10, 42)
            }

            val sheetXml = buildSheetXml(headers, rows, colWidths, sumColumnIndices)

            ZipOutputStream(FileOutputStream(outFile)).use { zip ->
                writeEntry(zip, "[Content_Types].xml", contentTypesXml())
                writeEntry(zip, "_rels/.rels", rootRelsXml())
                writeEntry(zip, "xl/workbook.xml", workbookXml(safeSheet))
                writeEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
                writeEntry(zip, "xl/styles.xml", stylesXml())
                writeEntry(zip, "xl/worksheets/sheet1.xml", sheetXml)
            }
            outFile
        }
    }

    suspend fun copyToUri(file: File, targetUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                file.inputStream().use { it.copyTo(out) }
            } ?: error("Cannot open destination file")
            Unit
        }
    }

    private fun writeEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildSheetXml(
        headers: List<String>,
        rows: List<List<ExcelCell>>,
        colWidths: List<Int>,
        sumColumnIndices: Set<Int>
    ): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("<cols>")
        colWidths.forEachIndexed { idx, w ->
            sb.append("""<col min="${idx + 1}" max="${idx + 1}" width="$w" customWidth="1"/>""")
        }
        sb.append("</cols>")
        sb.append("<sheetData>")

        // Header row (style s=1: bold white on deep emerald)
        sb.append("""<row r="1" ht="24" customHeight="1">""")
        headers.forEachIndexed { cIdx, title ->
            val ref = "${colLetter(cIdx)}1"
            sb.append("""<c r="$ref" t="inlineStr" s="1"><is><t>${xmlEsc(title)}</t></is></c>""")
        }
        sb.append("</row>")

        // Data rows
        rows.forEachIndexed { rIdx, rowCells ->
            val rowNum = rIdx + 2
            sb.append("""<row r="$rowNum">""")
            rowCells.forEachIndexed { cIdx, cell ->
                val ref = "${colLetter(cIdx)}$rowNum"
                when (cell) {
                    is ExcelCell.Text ->
                        sb.append("""<c r="$ref" t="inlineStr" s="0"><is><t>${xmlEsc(cell.value)}</t></is></c>""")
                    is ExcelCell.Number ->
                        sb.append("""<c r="$ref" s="2"><v>${cell.value}</v></c>""")
                    is ExcelCell.Formula ->
                        sb.append("""<c r="$ref" s="4"><f>${xmlEsc(cell.expression)}</f></c>""")
                }
            }
            sb.append("</row>")
        }

        // Totals row with live Excel =SUM(...) formulas
        if (sumColumnIndices.isNotEmpty() && rows.isNotEmpty()) {
            val totalRowNum = rows.size + 2
            val firstDataRow = 2
            val lastDataRow = rows.size + 1
            sb.append("""<row r="$totalRowNum" ht="22" customHeight="1">""")
            headers.indices.forEach { cIdx ->
                val ref = "${colLetter(cIdx)}$totalRowNum"
                when {
                    cIdx == 0 && cIdx !in sumColumnIndices ->
                        sb.append("""<c r="$ref" t="inlineStr" s="3"><is><t>TOTAL</t></is></c>""")
                    cIdx in sumColumnIndices -> {
                        val letter = colLetter(cIdx)
                        sb.append("""<c r="$ref" s="4"><f>SUM($letter$firstDataRow:$letter$lastDataRow)</f></c>""")
                    }
                    else ->
                        sb.append("""<c r="$ref" t="inlineStr" s="3"><is><t></t></is></c>""")
                }
            }
            sb.append("</row>")
        }

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun colLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A' + (n % 26)))
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun xmlEsc(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun contentTypesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
            <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
            <Default Extension="xml" ContentType="application/xml"/>
            <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
            <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
            <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
        </Types>
    """.trimIndent()

    private fun rootRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
            <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
    """.trimIndent()

    private fun workbookXml(sheetName: String): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                  xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
            <sheets>
                <sheet name="${xmlEsc(sheetName)}" sheetId="1" r:id="rId1"/>
            </sheets>
        </workbook>
    """.trimIndent()

    private fun workbookRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
            <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
            <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
        </Relationships>
    """.trimIndent()

    private fun stylesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
            <numFmts count="1">
                <numFmt numFmtId="164" formatCode="#,##0.00"/>
            </numFmts>
            <fonts count="3">
                <font><sz val="11"/><name val="Calibri"/></font>
                <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
                <font><b/><sz val="11"/><color rgb="FF0B4A3A"/><name val="Calibri"/></font>
            </fonts>
            <fills count="4">
                <fill><patternFill patternType="none"/></fill>
                <fill><patternFill patternType="gray125"/></fill>
                <fill><patternFill patternType="solid"><fgColor rgb="FF0B4A3A"/></patternFill></fill>
                <fill><patternFill patternType="solid"><fgColor rgb="FFE3EEE9"/></patternFill></fill>
            </fills>
            <borders count="2">
                <border><left/><right/><top/><bottom/><diagonal/></border>
                <border>
                    <left style="thin"><color rgb="FFD0DDD6"/></left>
                    <right style="thin"><color rgb="FFD0DDD6"/></right>
                    <top style="thin"><color rgb="FFD0DDD6"/></top>
                    <bottom style="thin"><color rgb="FFD0DDD6"/></bottom>
                    <diagonal/>
                </border>
            </borders>
            <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
            <cellXfs count="5">
                <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1"/>
                <xf numFmtId="0" fontId="1" fillId="2" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
                <xf numFmtId="164" fontId="0" fillId="0" borderId="1" applyNumberFormat="1" applyBorder="1"/>
                <xf numFmtId="0" fontId="2" fillId="3" borderId="1" applyFont="1" applyFill="1" applyBorder="1"/>
                <xf numFmtId="164" fontId="2" fillId="3" borderId="1" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
            </cellXfs>
        </styleSheet>
    """.trimIndent()
}
