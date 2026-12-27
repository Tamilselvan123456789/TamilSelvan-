package com.example.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.db.AmountGivenEntity
import com.example.data.db.ChitGroupEntity
import com.example.data.db.MemberEntity
import com.example.data.db.PaymentEntity
import com.example.data.model.AppPreferences
import com.example.data.model.MemberSummary
import com.example.domain.CurrencyUtils
import com.example.domain.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PdfTableColumn(
    val header: String,
    val weight: Float,
    val alignRight: Boolean = false
)

class PdfReportService(private val context: Context) {

    private val reportsDir: File
        get() = File(context.cacheDir, "reports").apply { if (!exists()) mkdirs() }

    private fun loadTypeface(): Typeface {
        return try {
            ResourcesCompat.getFont(context, R.font.noto_sans_tamil)
                ?: ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
                ?: Typeface.SANS_SERIF
        } catch (_: Exception) {
            Typeface.SANS_SERIF
        }
    }

    suspend fun generateIndividualMemberPdf(
        prefs: AppPreferences,
        summary: MemberSummary,
        group: ChitGroupEntity?,
        payments: List<PaymentEntity>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cols = listOf(
                PdfTableColumn("Chit Month", 1.1f),
                PdfTableColumn("Date", 1.2f),
                PdfTableColumn("Amount", 1.2f, alignRight = true),
                PdfTableColumn("Finish Amt", 1.2f, alignRight = true),
                PdfTableColumn("Balance Amt", 1.2f, alignRight = true)
            )
            var runningPaid = 0.0
            val rows = payments.sortedBy { it.paymentDate }.map { p ->
                runningPaid += p.amount
                val bal = (summary.totalChitAmount - runningPaid).coerceAtLeast(0.0)
                listOf(
                    "M${p.monthNumber} (${p.monthKey})",
                    DateUtils.formatIsoDisplay(p.paymentDate),
                    CurrencyUtils.formatInr(p.amount),
                    CurrencyUtils.formatInr(summary.totalChitAmount),
                    CurrencyUtils.formatInr(bal)
                )
            }
            val totals = listOf(
                "TOTAL",
                "${payments.size} entries",
                CurrencyUtils.formatInr(summary.totalPaid),
                CurrencyUtils.formatInr(summary.totalChitAmount),
                CurrencyUtils.formatInr(summary.remainingBalance)
            )
            val metaLines = listOf(
                "Member: ${summary.member.name} (${summary.member.id})   •   Mobile: ${summary.member.mobile}",
                "Chit Group: ${summary.groupName}${group?.let { " (${it.durationMonths} Months)" }.orEmpty()}",
                "Finish Amount: ${CurrencyUtils.formatInr(summary.totalChitAmount)}   •   Paid: ${CurrencyUtils.formatInr(summary.totalPaid)}   •   Balance: ${CurrencyUtils.formatInr(summary.remainingBalance)}"
            )
            val safeName = summary.member.id.replace(Regex("[^A-Za-z0-9_]"), "_")
            renderReportPdf(
                fileName = "DEGO_Member_${safeName}_${stamp()}.pdf",
                prefs = prefs,
                reportTitle = "Individual Member Statement",
                metaLines = metaLines,
                columns = cols,
                rows = rows,
                totalsRow = totals
            )
        }
    }

    suspend fun generateCombinedMembersPdf(
        prefs: AppPreferences,
        summaries: List<MemberSummary>,
        paymentsByMember: Map<String, List<PaymentEntity>>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cols = listOf(
                PdfTableColumn("Member / ID", 1.8f),
                PdfTableColumn("Group", 1.3f),
                PdfTableColumn("Last Month", 1.0f),
                PdfTableColumn("Paid Amt", 1.1f, alignRight = true),
                PdfTableColumn("Finish Amt", 1.1f, alignRight = true),
                PdfTableColumn("Balance Amt", 1.1f, alignRight = true)
            )
            val rows = summaries.map { s ->
                val lastPay = paymentsByMember[s.member.id].orEmpty().maxByOrNull { it.paymentDate }
                listOf(
                    "${s.member.name} (${s.member.id})",
                    s.groupName,
                    lastPay?.let { "M${it.monthNumber} ${it.monthKey}" } ?: "-",
                    CurrencyUtils.formatInr(s.totalPaid),
                    CurrencyUtils.formatInr(s.totalChitAmount),
                    CurrencyUtils.formatInr(s.remainingBalance)
                )
            }
            val totals = listOf(
                "TOTAL (${summaries.size})",
                "",
                "",
                CurrencyUtils.formatInr(summaries.sumOf { it.totalPaid }),
                CurrencyUtils.formatInr(summaries.sumOf { it.totalChitAmount }),
                CurrencyUtils.formatInr(summaries.sumOf { it.remainingBalance })
            )
            renderReportPdf(
                fileName = "DEGO_Combined_Members_${stamp()}.pdf",
                prefs = prefs,
                reportTitle = "Combined Members Statement",
                metaLines = listOf(
                    "Members Included: ${summaries.size}",
                    "Generated On: ${DateUtils.formatIsoDisplay(DateUtils.todayIso())}"
                ),
                columns = cols,
                rows = rows,
                totalsRow = totals
            )
        }
    }

    suspend fun generateCollectionStatementPdf(
        prefs: AppPreferences,
        title: String,
        subtitle: String,
        payments: List<PaymentEntity>,
        groupMap: Map<String, ChitGroupEntity>,
        memberMap: Map<String, MemberEntity>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cols = listOf(
                PdfTableColumn("Member", 1.5f),
                PdfTableColumn("Group", 1.3f),
                PdfTableColumn("Month", 0.9f),
                PdfTableColumn("Date", 1.1f),
                PdfTableColumn("Amount", 1.1f, alignRight = true)
            )
            val rows = payments.sortedByDescending { it.paymentDate }.map { p ->
                val m = memberMap[p.memberId]
                val g = groupMap[p.groupId]
                listOf(
                    m?.let { "${it.name} (${it.id})" } ?: p.memberId,
                    g?.name ?: p.groupId,
                    "M${p.monthNumber} ${p.monthKey}",
                    DateUtils.formatIsoDisplay(p.paymentDate),
                    CurrencyUtils.formatInr(p.amount)
                )
            }
            val totals = listOf(
                "TOTAL (${payments.size})",
                "",
                "",
                "",
                CurrencyUtils.formatInr(payments.sumOf { it.amount })
            )
            renderReportPdf(
                fileName = "DEGO_Collection_${stamp()}.pdf",
                prefs = prefs,
                reportTitle = title,
                metaLines = listOf(subtitle, "Generated On: ${DateUtils.formatIsoDisplay(DateUtils.todayIso())}"),
                columns = cols,
                rows = rows,
                totalsRow = totals
            )
        }
    }

    suspend fun generateAmountGivenPdf(
        prefs: AppPreferences,
        distributions: List<AmountGivenEntity>,
        groupMap: Map<String, ChitGroupEntity>,
        memberMap: Map<String, MemberEntity>,
        subtitle: String = "Complete Distribution Statement"
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cols = listOf(
                PdfTableColumn("Member", 1.4f),
                PdfTableColumn("Group", 1.2f),
                PdfTableColumn("Month", 0.9f),
                PdfTableColumn("Date", 1.0f),
                PdfTableColumn("Given Amt", 1.1f, alignRight = true),
                PdfTableColumn("Balance", 1.1f, alignRight = true)
            )
            val rows = distributions.sortedByDescending { it.givenDate }.map { d ->
                val m = memberMap[d.memberId]
                val g = groupMap[d.groupId]
                listOf(
                    m?.let { "${it.name} (${it.id})" } ?: d.memberId,
                    g?.name ?: d.groupId,
                    "M${d.monthNumber} ${d.monthKey}",
                    DateUtils.formatIsoDisplay(d.givenDate),
                    CurrencyUtils.formatInr(d.givenAmount),
                    CurrencyUtils.formatInr(d.remainingAmount)
                )
            }
            val totals = listOf(
                "TOTAL (${distributions.size})",
                "",
                "",
                "",
                CurrencyUtils.formatInr(distributions.sumOf { it.givenAmount }),
                ""
            )
            renderReportPdf(
                fileName = "DEGO_AmountGiven_${stamp()}.pdf",
                prefs = prefs,
                reportTitle = "Amount Given Report",
                metaLines = listOf(subtitle, "Generated On: ${DateUtils.formatIsoDisplay(DateUtils.todayIso())}"),
                columns = cols,
                rows = rows,
                totalsRow = totals
            )
        }
    }

    private fun renderReportPdf(
        fileName: String,
        prefs: AppPreferences,
        reportTitle: String,
        metaLines: List<String>,
        columns: List<PdfTableColumn>,
        rows: List<List<String>>,
        totalsRow: List<String>?
    ): File {
        val pageWidth = 595 // A4 pt
        val pageHeight = 842
        val margin = 32f
        val contentWidth = pageWidth - margin * 2
        val emerald = Color.parseColor("#0B4A3A")
        val gold = Color.parseColor("#D4A843")
        val zebra = Color.parseColor("#F1F6F3")
        val border = Color.parseColor("#D0DDD6")
        val darkText = Color.parseColor("#132620")
        val mutedText = Color.parseColor("#4C665D")
        val baseTf = loadTypeface()

        val pdf = PdfDocument()
        val weightSum = columns.sumOf { it.weight.toDouble() }.toFloat()
        val colWidths = columns.map { contentWidth * (it.weight / weightSum) }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 18f; typeface = Typeface.create(baseTf, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3EFEB"); textSize = 10f; typeface = baseTf
        }
        val reportTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emerald; textSize = 13.5f; typeface = Typeface.create(baseTf, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText; textSize = 9.2f; typeface = baseTf
        }
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 8.8f; typeface = Typeface.create(baseTf, Typeface.BOLD)
        }
        val tdPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText; textSize = 8.6f; typeface = baseTf
        }
        val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emerald; textSize = 8.9f; typeface = Typeface.create(baseTf, Typeface.BOLD)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = border; strokeWidth = 0.7f
        }

        val rowHeight = 23f
        val headerHeight = 26f
        val footerReserved = 42f

        var pageNum = 1
        var rowIndex = 0
        var drewTotals = false

        fun drawHeader(canvas: Canvas, includeMeta: Boolean): Float {
            // Top branded banner
            fillPaint.color = emerald
            canvas.drawRoundRect(RectF(margin, margin, pageWidth - margin, margin + 62f), 8f, 8f, fillPaint)
            fillPaint.color = gold
            canvas.drawRect(margin, margin + 58f, pageWidth - margin, margin + 62f, fillPaint)

            canvas.drawText(prefs.companyName.ifBlank { "DEGO CHIT" }, margin + 16f, margin + 27f, titlePaint)
            val contactParts = listOfNotNull(
                prefs.companyPhone.takeIf { it.isNotBlank() },
                prefs.companyAddress.takeIf { it.isNotBlank() }
            ).joinToString("  •  ")
            canvas.drawText(
                contactParts.ifBlank { "Chit Fund & Financial Collection Ledger" },
                margin + 16f,
                margin + 46f,
                subtitlePaint
            )

            var y = margin + 84f
            canvas.drawText(reportTitle, margin, y, reportTitlePaint)
            y += 14f
            if (includeMeta) {
                metaLines.forEach { line ->
                    canvas.drawText(truncateText(line, metaPaint, contentWidth), margin, y, metaPaint)
                    y += 13f
                }
                y += 4f
            } else {
                y += 6f
            }

            // Table header bar
            fillPaint.color = emerald
            canvas.drawRect(margin, y, pageWidth - margin, y + headerHeight, fillPaint)
            var x = margin
            columns.forEachIndexed { idx, col ->
                val cw = colWidths[idx]
                val tx = if (col.alignRight) {
                    x + cw - 6f - thPaint.measureText(col.header)
                } else {
                    x + 6f
                }
                canvas.drawText(truncateText(col.header, thPaint, cw - 10f), tx, y + 17f, thPaint)
                x += cw
            }
            return y + headerHeight
        }

        fun drawFooter(canvas: Canvas, number: Int) {
            canvas.drawLine(margin, pageHeight - margin - 18f, pageWidth - margin, pageHeight - margin - 18f, linePaint)
            val left = "${prefs.companyName.ifBlank { "DEGO CHIT" }} • Offline Verified Ledger"
            val right = "Page $number"
            canvas.drawText(left, margin, pageHeight - margin - 5f, metaPaint)
            canvas.drawText(right, pageWidth - margin - metaPaint.measureText(right), pageHeight - margin - 5f, metaPaint)
        }

        do {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas
            var y = drawHeader(canvas, includeMeta = pageNum == 1)

            if (rows.isEmpty() && pageNum == 1) {
                fillPaint.color = zebra
                canvas.drawRect(margin, y, pageWidth - margin, y + 36f, fillPaint)
                canvas.drawText("No records available for the selected criteria.", margin + 12f, y + 22f, metaPaint)
                y += 36f
            }

            while (rowIndex < rows.size && y + rowHeight < pageHeight - margin - footerReserved) {
                if (rowIndex % 2 == 1) {
                    fillPaint.color = zebra
                    canvas.drawRect(margin, y, pageWidth - margin, y + rowHeight, fillPaint)
                }
                val r = rows[rowIndex]
                var x = margin
                columns.forEachIndexed { cIdx, col ->
                    val cw = colWidths[cIdx]
                    val raw = r.getOrNull(cIdx).orEmpty()
                    val clipped = truncateText(raw, tdPaint, cw - 10f)
                    val tx = if (col.alignRight) {
                        x + cw - 6f - tdPaint.measureText(clipped)
                    } else {
                        x + 6f
                    }
                    canvas.drawText(clipped, tx, y + 15f, tdPaint)
                    x += cw
                }
                canvas.drawLine(margin, y + rowHeight, pageWidth - margin, y + rowHeight, linePaint)
                y += rowHeight
                rowIndex++
            }

            if (rowIndex >= rows.size && !drewTotals && totalsRow != null &&
                y + rowHeight + 4f < pageHeight - margin - footerReserved
            ) {
                fillPaint.color = Color.parseColor("#E3EEE9")
                canvas.drawRect(margin, y, pageWidth - margin, y + rowHeight + 3f, fillPaint)
                var x = margin
                columns.forEachIndexed { cIdx, col ->
                    val cw = colWidths[cIdx]
                    val raw = totalsRow.getOrNull(cIdx).orEmpty()
                    val clipped = truncateText(raw, totalPaint, cw - 10f)
                    val tx = if (col.alignRight) {
                        x + cw - 6f - totalPaint.measureText(clipped)
                    } else {
                        x + 6f
                    }
                    canvas.drawText(clipped, tx, y + 16f, totalPaint)
                    x += cw
                }
                canvas.drawLine(margin, y + rowHeight + 3f, pageWidth - margin, y + rowHeight + 3f, linePaint)
                drewTotals = true
            }

            drawFooter(canvas, pageNum)
            pdf.finishPage(page)
            pageNum++
        } while (rowIndex < rows.size || (totalsRow != null && !drewTotals))

        val outFile = File(reportsDir, fileName)
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    private fun truncateText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    suspend fun copyFileToUri(file: File, targetUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                file.inputStream().use { it.copyTo(out) }
            } ?: error("Cannot open output destination")
            Unit
        }
    }

    suspend fun renderPdfPreviewPages(file: File, maxPages: Int = 5): List<Bitmap> = withContext(Dispatchers.IO) {
        val result = mutableListOf<Bitmap>()
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val count = renderer.pageCount.coerceAtMost(maxPages)
            for (i in 0 until count) {
                val page = renderer.openPage(i)
                val scale = 2
                val bitmap = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
                Canvas(bitmap).drawColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                result.add(bitmap)
            }
        } catch (_: Exception) {
            // graceful fallback
        } finally {
            renderer?.close()
            pfd?.close()
        }
        result
    }

    private fun stamp(): String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
}
