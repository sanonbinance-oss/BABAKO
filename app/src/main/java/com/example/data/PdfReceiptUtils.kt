package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ReceiptInput(
    val shopName: String,
    val sellerPhone: String,
    val sellerCity: String,
    val customerName: String,
    val productTitle: String,
    val quantity: Int,
    val totalAmountFcfa: Int,
    val paymentStatus: String // "Payé" ou "Paiement à la livraison"
)

/**
 * Generates a clean A5-style PDF receipt locally on the device and shares it via WhatsApp / Android share sheet.
 */
fun generateAndSharePdfReceipt(
    context: Context,
    receipt: ReceiptInput
): Boolean {
    return try {
        val pageWidth = 595
        val pageHeight = 842
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        // Background
        canvas.drawColor(Color.WHITE)

        // Header Emerald banner
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F766E") }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 120f, headerPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("BABAKO", 40f, 58f, brandPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCFBF1")
            textSize = 14f
        }
        canvas.drawText("REÇU DE COMMANDE OFFICIEL", 40f, 88f, subPaint)

        val dateStr = SimpleDateFormat("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE).format(Date())
        val refCode = "BBK-${System.currentTimeMillis().toString().takeLast(6)}"
        val rightMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Réf : $refCode", pageWidth - 40f, 56f, rightMetaPaint)
        canvas.drawText("Date : $dateStr", pageWidth - 40f, 78f, rightMetaPaint)

        // Shop & Customer info box
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val infoRect = RectF(40f, 150f, pageWidth - 40f, 260f)
        canvas.drawRoundRect(infoRect, 12f, 12f, boxPaint)
        canvas.drawRoundRect(infoRect, 12f, 12f, borderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val normalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 13f
        }

        // Left: Boutique
        canvas.drawText("BOUTIQUE / VENDEUR", 58f, 178f, labelPaint)
        canvas.drawText(receipt.shopName.ifBlank { "Boutique BABAKO" }, 58f, 200f, valuePaint)
        canvas.drawText(receipt.sellerCity.ifBlank { "Burkina Faso" }, 58f, 222f, normalPaint)
        canvas.drawText("Tél : ${receipt.sellerPhone}", 58f, 242f, normalPaint)

        // Right: Client
        canvas.drawText("CLIENT", 330f, 178f, labelPaint)
        canvas.drawText(receipt.customerName.ifBlank { "Client" }, 330f, 200f, valuePaint)

        // Table Header
        val tableTop = 300f
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }
        canvas.drawRoundRect(RectF(40f, tableTop, pageWidth - 40f, tableTop + 38f), 6f, 6f, tableHeaderPaint)

        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("ARTICLE", 56f, tableTop + 24f, thPaint)
        canvas.drawText("QTÉ", 355f, tableTop + 24f, thPaint)
        thPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("MONTANT", pageWidth - 56f, tableTop + 24f, thPaint)

        // Table Row
        val rowY = tableTop + 74f
        val rowTitle = if (receipt.productTitle.length > 36) {
            receipt.productTitle.take(35) + "…"
        } else {
            receipt.productTitle
        }
        canvas.drawText(rowTitle, 56f, rowY, valuePaint)
        canvas.drawText("${receipt.quantity.coerceAtLeast(1)}", 360f, rowY, normalPaint)
        val amountRight = Paint(valuePaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(formatFcfa(receipt.totalAmountFcfa), pageWidth - 56f, rowY, amountRight)

        // Divider
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1.2f
        }
        canvas.drawLine(40f, rowY + 26f, pageWidth - 40f, rowY + 26f, linePaint)

        // Total Box
        val totalBoxRect = RectF(280f, rowY + 52f, pageWidth - 40f, rowY + 124f)
        val totalBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#ECFDF5") }
        canvas.drawRoundRect(totalBoxRect, 10f, 10f, totalBgPaint)

        val totalLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F766E")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("TOTAL À PAYER / PAYÉ", 298f, rowY + 80f, totalLabelPaint)

        val totalAmountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#065F46")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(formatFcfa(receipt.totalAmountFcfa), 298f, rowY + 110f, totalAmountPaint)

        // Payment status badge
        val isPaid = receipt.paymentStatus.equals("Payé", ignoreCase = true)
        val statusRect = RectF(40f, rowY + 58f, 240f, rowY + 104f)
        val statusBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isPaid) Color.parseColor("#DCFCE7") else Color.parseColor("#FEF3C7")
        }
        val statusText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isPaid) Color.parseColor("#166534") else Color.parseColor("#92400E")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawRoundRect(statusRect, 8f, 8f, statusBg)
        canvas.drawText(
            if (isPaid) "STATUT : PAYÉ" else "PAIEMENT À LA LIVRAISON",
            statusRect.centerX(),
            statusRect.centerY() + 5f,
            statusText
        )

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 11f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawLine(40f, pageHeight - 86f, pageWidth - 40f, pageHeight - 86f, linePaint)
        canvas.drawText("Merci pour votre confiance !", pageWidth / 2f, pageHeight - 60f, footerPaint)
        canvas.drawText("Reçu généré automatiquement via l'application BABAKO (Burkina Faso)", pageWidth / 2f, pageHeight - 40f, footerPaint)

        pdfDocument.finishPage(page)

        // Save in FileProvider cache folder
        val dir = File(context.cacheDir, "shared_posters").apply { mkdirs() }
        val file = File(dir, "recu_${refCode}.pdf")
        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val caption = buildString {
            append("Bonjour ${receipt.customerName.ifBlank { "cher client" }},\n")
            append("Voici votre reçu de commande de chez ${receipt.shopName.ifBlank { "ma boutique" }} sur BABAKO :\n")
            append("• Article : ${receipt.productTitle} (x${receipt.quantity})\n")
            append("• Montant : ${formatFcfa(receipt.totalAmountFcfa)}\n")
            append("• Statut : ${receipt.paymentStatus}\n")
            append("• Réf : $refCode\n")
            append("Merci pour votre achat !")
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Envoyer le reçu PDF via WhatsApp"))
        true
    } catch (_: Exception) {
        false
    }
}
