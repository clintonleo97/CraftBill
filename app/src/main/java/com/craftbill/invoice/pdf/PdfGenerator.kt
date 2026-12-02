package com.craftbill.invoice.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.craftbill.invoice.data.BusinessProfileEntity
import com.craftbill.invoice.data.DocumentStatus
import com.craftbill.invoice.data.DocumentType
import com.craftbill.invoice.data.DocumentWithItems
import com.craftbill.invoice.data.PdfTemplate
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun generateDocumentPdf(
        context: Context,
        docWithItems: DocumentWithItems,
        profile: BusinessProfileEntity,
        isPro: Boolean
    ): File {
        val doc = docWithItems.document
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val brandColor = parseColorSafe(profile.brandColorHex, "#4F46E5")
        val lightTint = blendWithWhite(brandColor, 0.90f)
        val template = runCatching { PdfTemplate.valueOf(profile.pdfTemplate) }
            .getOrDefault(PdfTemplate.MODERN_BANNER)

        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val whiteBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 9.5f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 9f
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandColor
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }
        val brandFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = brandColor }
        val tintFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightTint }
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
        val zebraFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }

        val logoBitmap = loadScaledLogo(profile.logoPath, 52)
        val typeLabel = if (doc.type == DocumentType.INVOICE) "INVOICE" else "ESTIMATE"
        val docNumText = "#${doc.docNumber}"
        var y = 0f

        when (template) {
            PdfTemplate.MODERN_BANNER -> {
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 118f, brandFill)
                var textStartX = MARGIN
                if (logoBitmap != null) {
                    canvas.drawBitmap(logoBitmap, MARGIN, 28f, null)
                    textStartX = MARGIN + logoBitmap.width + 14f
                }
                canvas.drawText(profile.businessName.ifBlank { "My Business" }, textStartX, 46f, whiteBold)
                var subY = 62f
                if (profile.ownerName.isNotBlank()) {
                    canvas.drawText(profile.ownerName, textStartX, subY, whiteBody)
                    subY += 13f
                }
                val contact = listOf(profile.email, profile.phone).filter { it.isNotBlank() }.joinToString("  •  ")
                if (contact.isNotBlank()) {
                    canvas.drawText(contact, textStartX, subY, whiteBody)
                    subY += 13f
                }
                if (profile.address.isNotBlank()) {
                    canvas.drawText(profile.address.take(48), textStartX, subY, whiteBody)
                }

                val rightTypePaint = Paint(whiteBold).apply { textSize = 16f }
                canvas.drawText(typeLabel, PAGE_WIDTH - MARGIN - rightTypePaint.measureText(typeLabel), 46f, rightTypePaint)
                canvas.drawText(docNumText, PAGE_WIDTH - MARGIN - whiteBody.measureText(docNumText), 64f, whiteBody)
                if (profile.taxIdValue.isNotBlank()) {
                    val taxTxt = "${profile.taxIdLabel}: ${profile.taxIdValue}"
                    canvas.drawText(taxTxt, PAGE_WIDTH - MARGIN - whiteBody.measureText(taxTxt), 80f, whiteBody)
                }
                y = 136f
            }

            PdfTemplate.CLASSIC_EXECUTIVE -> {
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 8f, brandFill)
                var textStartX = MARGIN
                if (logoBitmap != null) {
                    canvas.drawBitmap(logoBitmap, MARGIN, 24f, null)
                    textStartX = MARGIN + logoBitmap.width + 14f
                }
                canvas.drawText(profile.businessName.ifBlank { "My Business" }, textStartX, 44f, titlePaint)
                var subY = 60f
                if (profile.ownerName.isNotBlank()) {
                    canvas.drawText(profile.ownerName, textStartX, subY, bodyPaint)
                    subY += 13f
                }
                val contact = listOf(profile.email, profile.phone).filter { it.isNotBlank() }.joinToString("  •  ")
                if (contact.isNotBlank()) {
                    canvas.drawText(contact, textStartX, subY, mutedPaint)
                    subY += 13f
                }
                if (profile.address.isNotBlank()) {
                    canvas.drawText(profile.address.take(48), textStartX, subY, mutedPaint)
                    subY += 13f
                }
                if (profile.taxIdValue.isNotBlank()) {
                    canvas.drawText("${profile.taxIdLabel}: ${profile.taxIdValue}", textStartX, subY, mutedPaint)
                }

                canvas.drawText(typeLabel, PAGE_WIDTH - MARGIN - accentPaint.measureText(typeLabel), 44f, accentPaint)
                canvas.drawText(docNumText, PAGE_WIDTH - MARGIN - headingPaint.measureText(docNumText), 62f, headingPaint)
                y = 122f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
                y += 16f
            }

            PdfTemplate.MINIMAL_BOLD -> {
                canvas.drawRect(MARGIN, 28f, MARGIN + 6f, 102f, brandFill)
                var textStartX = MARGIN + 16f
                if (logoBitmap != null) {
                    canvas.drawBitmap(logoBitmap, textStartX, 30f, null)
                    textStartX += logoBitmap.width + 12f
                }
                canvas.drawText(profile.businessName.ifBlank { "My Business" }, textStartX, 48f, titlePaint)
                val contact = listOf(profile.ownerName, profile.email, profile.phone)
                    .filter { it.isNotBlank() }.joinToString("  •  ")
                if (contact.isNotBlank()) {
                    canvas.drawText(contact.take(54), textStartX, 66f, mutedPaint)
                }
                if (profile.address.isNotBlank()) {
                    canvas.drawText(profile.address.take(54), textStartX, 80f, mutedPaint)
                }
                if (profile.taxIdValue.isNotBlank()) {
                    canvas.drawText("${profile.taxIdLabel}: ${profile.taxIdValue}", textStartX, 94f, mutedPaint)
                }
                canvas.drawText(typeLabel, PAGE_WIDTH - MARGIN - accentPaint.measureText(typeLabel), 48f, accentPaint)
                canvas.drawText(docNumText, PAGE_WIDTH - MARGIN - headingPaint.measureText(docNumText), 66f, headingPaint)
                y = 124f
            }
        }

        // Info Cards: Bill To (left) + Dates & Status (right)
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val cardTop = y
        val cardHeight = 84f
        val leftCard = RectF(MARGIN, cardTop, 330f, cardTop + cardHeight)
        val rightCard = RectF(344f, cardTop, PAGE_WIDTH - MARGIN, cardTop + cardHeight)
        canvas.drawRoundRect(leftCard, 8f, 8f, cardFill)
        canvas.drawRoundRect(rightCard, 8f, 8f, cardFill)

        canvas.drawText("BILL TO", MARGIN + 12f, cardTop + 18f, mutedPaint)
        canvas.drawText(doc.clientName, MARGIN + 12f, cardTop + 35f, headingPaint)
        val cContact = listOf(doc.clientEmail, doc.clientPhone).filter { it.isNotBlank() }.joinToString(" • ")
        if (cContact.isNotBlank()) {
            canvas.drawText(cContact.take(40), MARGIN + 12f, cardTop + 50f, mutedPaint)
        }
        if (doc.clientAddress.isNotBlank()) {
            canvas.drawText(doc.clientAddress.take(40), MARGIN + 12f, cardTop + 64f, mutedPaint)
        }

        val rX = 356f
        val rEnd = PAGE_WIDTH - MARGIN - 12f
        canvas.drawText("ISSUE DATE", rX, cardTop + 20f, mutedPaint)
        val issueStr = dateFormat.format(Date(doc.issueDateMillis))
        canvas.drawText(issueStr, rEnd - bodyPaint.measureText(issueStr), cardTop + 20f, bodyPaint)

        canvas.drawText("DUE DATE", rX, cardTop + 40f, mutedPaint)
        val dueStr = dateFormat.format(Date(doc.dueDateMillis))
        canvas.drawText(dueStr, rEnd - bodyPaint.measureText(dueStr), cardTop + 40f, bodyPaint)

        canvas.drawText("STATUS", rX, cardTop + 60f, mutedPaint)
        val statusStr = doc.status.name
        val statusPaint = Paint(headingPaint).apply {
            color = when (doc.status) {
                DocumentStatus.PAID -> Color.parseColor("#059669")
                DocumentStatus.OVERDUE -> Color.parseColor("#DC2626")
                else -> brandColor
            }
        }
        canvas.drawText(statusStr, rEnd - statusPaint.measureText(statusStr), cardTop + 60f, statusPaint)

        y = cardTop + cardHeight + 20f

        // Table Header with well-spaced right-aligned numeric columns
        val headerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 26f)
        canvas.drawRoundRect(headerRect, 6f, 6f, tintFill)

        val colDesc = MARGIN + 10f
        val colQtyRight = 325f
        val colRateRight = 432f
        val colAmountRight = PAGE_WIDTH - MARGIN - 10f

        canvas.drawText("DESCRIPTION", colDesc, y + 17f, headingPaint)
        canvas.drawText("QTY", colQtyRight - headingPaint.measureText("QTY"), y + 17f, headingPaint)
        canvas.drawText("RATE", colRateRight - headingPaint.measureText("RATE"), y + 17f, headingPaint)
        canvas.drawText("AMOUNT", colAmountRight - headingPaint.measureText("AMOUNT"), y + 17f, headingPaint)
        y += 34f

        val currency = profile.currencySymbol
        docWithItems.items.forEachIndexed { idx, item ->
            if (y > PAGE_HEIGHT - 220f) return@forEachIndexed
            if (idx % 2 == 1) {
                canvas.drawRect(MARGIN, y - 14f, PAGE_WIDTH - MARGIN, y + 10f, zebraFill)
            }
            val descLines = wrapText(item.description, bodyPaint, 224f).take(2)
            canvas.drawText(descLines.firstOrNull().orEmpty(), colDesc, y, bodyPaint)

            val qtyText = formatQty(item.quantity)
            val rateText = "$currency${formatMoney(item.unitPrice)}"
            val amtText = "$currency${formatMoney(item.lineTotal)}"

            drawRightAlignedFitted(canvas, qtyText, colQtyRight, y, 48f, bodyPaint)
            drawRightAlignedFitted(canvas, rateText, colRateRight, y, 98f, bodyPaint)
            drawRightAlignedFitted(canvas, amtText, colAmountRight, y, 108f, bodyPaint)

            if (descLines.size > 1) {
                y += 13f
                canvas.drawText(descLines[1], colDesc, y, mutedPaint)
            }
            y += 22f
            canvas.drawLine(MARGIN, y - 10f, PAGE_WIDTH - MARGIN, y - 10f, linePaint)
        }

        y += 10f

        // Totals Block (Right side)
        val totalsLeft = 315f
        val totalsRight = PAGE_WIDTH - MARGIN - 10f
        var totalsY = y

        fun drawTotalRow(label: String, value: String, bold: Boolean = false) {
            val p = if (bold) headingPaint else bodyPaint
            canvas.drawText(label, totalsLeft, totalsY, p)
            drawRightAlignedFitted(canvas, value, totalsRight, totalsY, 130f, p)
            totalsY += 18f
        }

        drawTotalRow("Subtotal", "$currency${formatMoney(doc.subtotal)}")
        if (doc.discountAmount > 0) {
            drawTotalRow("Discount", "-$currency${formatMoney(doc.discountAmount)}")
        }
        if (doc.taxPercent > 0) {
            val tLabel = profile.taxLabel.ifBlank { "Tax" }
            drawTotalRow("$tLabel (${formatQty(doc.taxPercent)}%)", "$currency${formatMoney(doc.taxAmount)}")
        }

        totalsY += 4f
        val totalWhitePaint = Paint(whiteBold).apply { textSize = 12f }
        val totalLabel = if (doc.type == DocumentType.INVOICE) {
            if (doc.amountPaid > 0 && doc.balanceDue > 0) "BALANCE DUE" else "TOTAL DUE"
        } else "ESTIMATE TOTAL"
        val displayAmount = if (doc.type == DocumentType.INVOICE && doc.amountPaid > 0) doc.balanceDue else doc.totalAmount
        if (doc.amountPaid > 0) {
            drawTotalRow("Total", "$currency${formatMoney(doc.totalAmount)}")
            drawTotalRow("Amount Paid", "-$currency${formatMoney(doc.amountPaid)}")
            totalsY += 4f
        }
        val pillRect = RectF(totalsLeft - 10f, totalsY - 16f, PAGE_WIDTH - MARGIN, totalsY + 12f)
        canvas.drawRoundRect(pillRect, 8f, 8f, brandFill)
        val totalVal = "$currency${formatMoney(displayAmount)}"
        canvas.drawText(totalLabel, totalsLeft, totalsY + 2f, totalWhitePaint)
        drawRightAlignedFitted(canvas, totalVal, totalsRight, totalsY + 2f, 128f, totalWhitePaint)

        // PAID stamp badge if invoice is settled
        if (doc.status == DocumentStatus.PAID) {
            canvas.save()
            canvas.rotate(-14f, 270f, y + 35f)
            val stampStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#059669")
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            val stampText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#059669")
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawRoundRect(RectF(225f, y + 12f, 305f, y + 48f), 6f, 6f, stampStroke)
            canvas.drawText("PAID", 243f, y + 37f, stampText)
            canvas.restore()
        }

        // Payment QR Code Box (Left side, only when enabled & valid link/UPI exists)
        if (profile.showPaymentQr && doc.type == DocumentType.INVOICE && doc.totalAmount > 0) {
            val qrPayload = when {
                profile.paymentLink.isNotBlank() -> profile.paymentLink.trim()
                profile.upiId.isNotBlank() -> buildUpiUri(
                    upiId = profile.upiId,
                    payeeName = profile.businessName.ifBlank { "Merchant" },
                    amount = doc.totalAmount,
                    note = "Invoice ${doc.docNumber}"
                )
                else -> null
            }
            if (qrPayload != null) {
                val qrBoxTop = y
                val qrBox = RectF(MARGIN, qrBoxTop, 210f, qrBoxTop + 108f)
                canvas.drawRoundRect(qrBox, 8f, 8f, cardFill)
                generateQrBitmap(qrPayload, 78)?.let { qr ->
                    canvas.drawBitmap(qr, MARGIN + 10f, qrBoxTop + 14f, null)
                    canvas.drawText("Scan to Pay", MARGIN + 96f, qrBoxTop + 34f, headingPaint)
                    val modeLabel = if (profile.paymentLink.isNotBlank()) "Online Payment" else "UPI Payment"
                    canvas.drawText(modeLabel, MARGIN + 96f, qrBoxTop + 50f, mutedPaint)
                    val shortTarget = profile.paymentLink.ifBlank { profile.upiId }.take(16)
                    canvas.drawText(shortTarget, MARGIN + 96f, qrBoxTop + 64f, mutedPaint)
                }
            }
        }

        // Notes & Signature Footer
        val footerTop = PAGE_HEIGHT - 108f
        canvas.drawLine(MARGIN, footerTop, PAGE_WIDTH - MARGIN, footerTop, linePaint)

        val finalNotes = doc.notes.ifBlank { profile.paymentNotes }
        if (finalNotes.isNotBlank()) {
            canvas.drawText("NOTES & PAYMENT TERMS", MARGIN, footerTop + 18f, mutedPaint)
            val noteLines = wrapText(finalNotes, bodyPaint, 320f).take(2)
            noteLines.forEachIndexed { idx, line ->
                canvas.drawText(line, MARGIN, footerTop + 34f + idx * 14f, bodyPaint)
            }
        }

        val sigBmp = loadScaledLogo(profile.signaturePath, 76)
        if (sigBmp != null || template == PdfTemplate.CLASSIC_EXECUTIVE || profile.ownerName.isNotBlank()) {
            val sigX = 400f
            if (sigBmp != null) {
                canvas.drawBitmap(sigBmp, sigX, footerTop + 4f, null)
            }
            canvas.drawLine(sigX, footerTop + 46f, PAGE_WIDTH - MARGIN, footerTop + 46f, linePaint)
            val sigLabel = profile.ownerName.ifBlank { "Authorized Signature" }
            canvas.drawText(sigLabel, sigX, footerTop + 60f, mutedPaint)
        }

        if (!isPro) {
            val watermark = "Generated with CraftBill Free • Upgrade to Pro to remove"
            canvas.drawText(watermark, MARGIN, PAGE_HEIGHT - 22f, mutedPaint)
        } else {
            val bizWatermark = profile.businessName.ifBlank { "CRAFTBILL" }.uppercase(Locale.getDefault())
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(14, 15, 23, 42)
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.save()
            canvas.rotate(-32f, PAGE_WIDTH / 2f, PAGE_HEIGHT / 2f)
            var wy = 160f
            while (wy < PAGE_HEIGHT + 160f) {
                var wx = -120f
                while (wx < PAGE_WIDTH + 160f) {
                    canvas.drawText(bizWatermark, wx, wy, wmPaint)
                    wx += wmPaint.measureText(bizWatermark) + 80f
                }
                wy += 130f
            }
            canvas.restore()
        }
        canvas.drawRect(0f, PAGE_HEIGHT - 6f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), brandFill)

        pdf.finishPage(page)

        val outDir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val safeName = doc.docNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(outDir, "$safeName.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    fun exportCsv(context: Context, docs: List<DocumentWithItems>): File {
        val outDir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(outDir, "craftbill_export_${System.currentTimeMillis()}.csv")
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        file.bufferedWriter().use { writer ->
            writer.appendLine("DocNumber,Type,Status,Client,IssueDate,DueDate,Subtotal,Discount,Tax,Total")
            docs.forEach { (d, _) ->
                val clientSafe = d.clientName.replace("\"", "\"\"")
                writer.appendLine(
                    "${d.docNumber},${d.type},${d.status},\"$clientSafe\",${dateFormat.format(Date(d.issueDateMillis))},${dateFormat.format(Date(d.dueDateMillis))},${d.subtotal},${d.discountAmount},${d.taxAmount},${d.totalAmount}"
                )
            }
        }
        return file
    }

    private fun loadScaledLogo(path: String, maxSize: Int): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
            var sample = 1
            while (boundsOpts.outWidth / sample > maxSize * 2 && boundsOpts.outHeight / sample > maxSize * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
            val ratio = minOf(maxSize.toFloat() / raw.width, maxSize.toFloat() / raw.height)
            val w = (raw.width * ratio).toInt().coerceAtLeast(1)
            val h = (raw.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(raw, w, h, true)
        } catch (_: Exception) {
            null
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    private fun parseColorSafe(hex: String, fallback: String): Int {
        return try {
            Color.parseColor(hex)
        } catch (_: Exception) {
            Color.parseColor(fallback)
        }
    }

    private fun blendWithWhite(color: Int, whiteRatio: Float): Int {
        val r = (Color.red(color) * (1 - whiteRatio) + 255 * whiteRatio).toInt()
        val g = (Color.green(color) * (1 - whiteRatio) + 255 * whiteRatio).toInt()
        val b = (Color.blue(color) * (1 - whiteRatio) + 255 * whiteRatio).toInt()
        return Color.rgb(r, g, b)
    }

    private fun buildUpiUri(upiId: String, payeeName: String, amount: Double, note: String): String {
        return Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", upiId.trim())
            .appendQueryParameter("pn", payeeName.trim())
            .appendQueryParameter("am", String.format(Locale.US, "%.2f", amount))
            .appendQueryParameter("cu", "INR")
            .appendQueryParameter("tn", note)
            .build()
            .toString()
    }

    private fun generateQrBitmap(content: String, sizePx: Int): Bitmap? {
        return try {
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            bmp
        } catch (_: Exception) {
            null
        }
    }

    private fun drawRightAlignedFitted(
        canvas: Canvas,
        text: String,
        rightX: Float,
        y: Float,
        maxWidth: Float,
        basePaint: Paint
    ) {
        val paint = Paint(basePaint)
        var size = basePaint.textSize
        while (paint.measureText(text) > maxWidth && size > 6.5f) {
            size -= 0.5f
            paint.textSize = size
        }
        canvas.drawText(text, rightX - paint.measureText(text), y, paint)
    }

    private fun formatMoney(value: Double): String =
        NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(value)

    private fun formatQty(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.2f", value)
}
