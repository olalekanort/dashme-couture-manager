package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.entity.BusinessSettingsEntity
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.ReceiptEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object PdfAndCsvExporter {

    private const val PAGE_WIDTH = 595 // A4 points at 72 dpi
    private const val PAGE_HEIGHT = 842

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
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
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    suspend fun generateReceiptPdfToFile(
        context: Context,
        receipt: ReceiptEntity,
        settings: BusinessSettingsEntity
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
        val file = File(dir, "Receipt_${receipt.receiptNumber}.pdf")
        FileOutputStream(file).use { out ->
            writeReceiptPdf(out, receipt, settings)
        }
        file
    }

    suspend fun writeReceiptPdfToUri(
        context: Context,
        uri: Uri,
        receipt: ReceiptEntity,
        settings: BusinessSettingsEntity
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                writeReceiptPdf(out, receipt, settings)
            } ?: false
        }.getOrDefault(false)
    }

    private fun writeReceiptPdf(
        outputStream: OutputStream,
        receipt: ReceiptEntity,
        settings: BusinessSettingsEntity
    ): Boolean {
        val pdf = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val deepPurple = Color.parseColor("#32134F")
            val royalPurple = Color.parseColor("#54247B")
            val gold = Color.parseColor("#D4AF65")
            val darkText = Color.parseColor("#25212B")
            val mutedText = Color.parseColor("#6B6475")
            val lightBg = Color.parseColor("#F8F6FA")

            // Header Banner
            val headerPaint = Paint().apply { color = deepPurple }
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 150f, headerPaint)

            val goldPaint = Paint().apply {
                color = gold
                strokeWidth = 4f
            }
            canvas.drawLine(0f, 150f, PAGE_WIDTH.toFloat(), 150f, goldPaint)

            // Monogram circle
            val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = royalPurple
                style = Paint.Style.FILL
            }
            val circleStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = gold
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            canvas.drawCircle(68f, 75f, 32f, circlePaint)
            canvas.drawCircle(68f, 75f, 32f, circleStroke)

            val monogramPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = gold
                textSize = 34f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("D", 68f, 87f, monogramPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 24f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            canvas.drawText(settings.businessName.ifBlank { "Dashme Couture" }, 118f, 64f, titlePaint)

            val taglinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = gold
                textSize = 12f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.12f
            }
            canvas.drawText(settings.tagline.uppercase(), 118f, 85f, taglinePaint)

            val contactPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E6DDF0")
                textSize = 10.5f
            }
            val contactLine = listOf(settings.phoneNumber, settings.address)
                .filter { it.isNotBlank() }
                .joinToString("  •  ")
            if (contactLine.isNotBlank()) {
                canvas.drawText(contactLine.take(72), 118f, 108f, contactPaint)
            }

            // Receipt Title Bar
            val labelHeader = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepPurple
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("OFFICIAL PAYMENT RECEIPT", 40f, 198f, labelHeader)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedText
                textSize = 12f
            }
            canvas.drawText("Receipt No: ${receipt.receiptNumber}", 40f, 222f, subPaint)
            canvas.drawText("Issued: ${Formatters.formatDateTime(receipt.generatedAt)}", 40f, 240f, subPaint)

            // Info Box
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightBg }
            val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E0D7EA")
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            }
            val boxRect = RectF(40f, 265f, PAGE_WIDTH - 40f, 415f)
            canvas.drawRoundRect(boxRect, 12f, 12f, boxPaint)
            canvas.drawRoundRect(boxRect, 12f, 12f, boxStroke)

            val rowLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedText
                textSize = 12f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val rowValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            var y = 298f
            val rows = listOf(
                "Customer Name" to receipt.customerName,
                "Order Number" to receipt.orderNumber,
                "Payment Date" to Formatters.formatDate(receipt.paymentDate),
                "Payment Method" to PaymentMethod.displayLabel(receipt.paymentMethod)
            )
            rows.forEach { (k, v) ->
                canvas.drawText(k, 60f, y, rowLabelPaint)
                canvas.drawText(v, 220f, y, rowValuePaint)
                y += 28f
            }

            // Financial Summary Box
            val finRect = RectF(40f, 440f, PAGE_WIDTH - 40f, 615f)
            canvas.drawRoundRect(finRect, 12f, 12f, boxPaint)
            canvas.drawRoundRect(finRect, 12f, 12f, boxStroke)

            val amountHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepPurple
                textSize = 18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val sym = settings.currencySymbol.ifBlank { "₦" }
            canvas.drawText("Previous Outstanding Balance", 60f, 480f, rowLabelPaint)
            canvas.drawText(Formatters.currency(receipt.previousBalance, sym), 370f, 480f, rowValuePaint)

            canvas.drawText("Amount Paid Now", 60f, 522f, amountHighlight)
            canvas.drawText(Formatters.currency(receipt.amount, sym), 370f, 522f, amountHighlight)

            val dividerPaint = Paint().apply {
                color = gold
                strokeWidth = 2f
            }
            canvas.drawLine(60f, 545f, PAGE_WIDTH - 60f, 545f, dividerPaint)

            val newBalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (receipt.newBalance <= 0.0) Color.parseColor("#1B7A43") else Color.parseColor("#B3261E")
                textSize = 16f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("New Outstanding Balance", 60f, 582f, rowLabelPaint)
            canvas.drawText(Formatters.currency(receipt.newBalance, sym), 370f, 582f, newBalPaint)

            // Footer
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedText
                textSize = 11f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "Thank you for trusting ${settings.businessName.ifBlank { "Dashme Couture" }} with your bespoke attire.",
                PAGE_WIDTH / 2f,
                730f,
                footerPaint
            )
            canvas.drawText(
                "${settings.businessName} • ${settings.tagline}",
                PAGE_WIDTH / 2f,
                752f,
                footerPaint
            )

            pdf.finishPage(page)
            pdf.writeTo(outputStream)
            return true
        } finally {
            pdf.close()
        }
    }

    suspend fun generateReportPdfToFile(
        context: Context,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        summaryLines: List<Pair<String, String>>,
        settings: BusinessSettingsEntity
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
        val safeTitle = title.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "Dashme_${safeTitle}_${Formatters.fileTimestamp()}.pdf")
        FileOutputStream(file).use { out ->
            writeReportPdf(out, title, subtitle, headers, rows, summaryLines, settings)
        }
        file
    }

    suspend fun writeReportPdfToUri(
        context: Context,
        uri: Uri,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        summaryLines: List<Pair<String, String>>,
        settings: BusinessSettingsEntity
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                writeReportPdf(out, title, subtitle, headers, rows, summaryLines, settings)
            } ?: false
        }.getOrDefault(false)
    }

    private fun writeReportPdf(
        outputStream: OutputStream,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        summaryLines: List<Pair<String, String>>,
        settings: BusinessSettingsEntity
    ): Boolean {
        val pdf = PdfDocument()
        try {
            val deepPurple = Color.parseColor("#32134F")
            val gold = Color.parseColor("#D4AF65")
            val darkText = Color.parseColor("#25212B")
            val muted = Color.parseColor("#6B6475")
            val stripeBg = Color.parseColor("#F8F6FA")

            val headerBannerPaint = Paint().apply { color = deepPurple }
            val goldLinePaint = Paint().apply { color = gold; strokeWidth = 3f }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val subBannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = gold
                textSize = 11f
            }
            val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepPurple
                textSize = 10f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 9.5f
            }
            val summaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = muted
                textSize = 9f
            }

            val margin = 32f
            val usableWidth = PAGE_WIDTH - margin * 2
            val colCount = headers.size.coerceAtLeast(1)
            val colWidth = usableWidth / colCount

            var pageNumber = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            fun drawHeader(c: Canvas) {
                c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 88f, headerBannerPaint)
                c.drawLine(0f, 88f, PAGE_WIDTH.toFloat(), 88f, goldLinePaint)
                c.drawText("${settings.businessName.ifBlank { "Dashme Couture" }} — $title", margin, 40f, titlePaint)
                c.drawText(subtitle, margin, 64f, subBannerPaint)
            }

            drawHeader(canvas)
            var y = 112f

            if (summaryLines.isNotEmpty()) {
                summaryLines.forEach { (k, v) ->
                    canvas.drawText("$k: $v", margin, y, summaryPaint)
                    y += 18f
                }
                y += 10f
            }

            fun drawTableHeader(c: Canvas, yPos: Float): Float {
                headers.forEachIndexed { idx, h ->
                    c.drawText(h.take(20), margin + idx * colWidth, yPos, thPaint)
                }
                c.drawLine(margin, yPos + 5f, PAGE_WIDTH - margin, yPos + 5f, goldLinePaint)
                return yPos + 20f
            }

            y = drawTableHeader(canvas, y)

            rows.forEachIndexed { rIdx, row ->
                if (y > PAGE_HEIGHT - 55f) {
                    canvas.drawText("Page $pageNumber", PAGE_WIDTH - 72f, PAGE_HEIGHT - 24f, footerPaint)
                    pdf.finishPage(page)
                    pageNumber += 1
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    drawHeader(canvas)
                    y = drawTableHeader(canvas, 112f)
                }
                if (rIdx % 2 == 1) {
                    val stripe = Paint().apply { color = stripeBg }
                    canvas.drawRect(margin - 4f, y - 12f, PAGE_WIDTH - margin + 4f, y + 6f, stripe)
                }
                row.forEachIndexed { idx, cell ->
                    val maxChars = (colWidth / 5.5f).toInt().coerceAtLeast(8)
                    canvas.drawText(cell.take(maxChars), margin + idx * colWidth, y, cellPaint)
                }
                y += 18f
            }

            canvas.drawText("Generated ${Formatters.formatDateTime(System.currentTimeMillis())} • Page $pageNumber", margin, PAGE_HEIGHT - 24f, footerPaint)
            pdf.finishPage(page)
            pdf.writeTo(outputStream)
            return true
        } finally {
            pdf.close()
        }
    }

    fun buildCsvContent(headers: List<String>, rows: List<List<String>>): String {
        fun escapeCsv(value: String): String {
            val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
            val escaped = value.replace("\"", "\"\"")
            return if (needsQuotes) "\"$escaped\"" else escaped
        }
        val sb = StringBuilder()
        sb.appendLine(headers.joinToString(",") { escapeCsv(it) })
        rows.forEach { row ->
            sb.appendLine(row.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString()
    }

    suspend fun generateCsvToFile(
        context: Context,
        prefix: String,
        headers: List<String>,
        rows: List<List<String>>
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
        val safePrefix = prefix.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "Dashme_${safePrefix}_${Formatters.fileTimestamp()}.csv")
        file.writeText(buildCsvContent(headers, rows), Charsets.UTF_8)
        file
    }

    suspend fun writeCsvToUri(
        context: Context,
        uri: Uri,
        headers: List<String>,
        rows: List<List<String>>
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val csv = buildCsvContent(headers, rows)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return@withContext false
            true
        }.getOrDefault(false)
    }
}
