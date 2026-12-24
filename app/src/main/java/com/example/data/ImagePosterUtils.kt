package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.local.ProductEntity
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

fun isDataImageUri(raw: String): Boolean {
    val trimmed = raw.trim()
    return trimmed.startsWith("data:image/") && trimmed.contains(";base64,")
}

/**
 * Decodes a Base64 Data URI into a ByteArray for Coil, passes HTTP(S) URLs through,
 * and returns null for obsolete local file/content URIs from other devices.
 */
fun decodeProductImageModel(raw: String?): Any? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    if (isDataImageUri(trimmed)) {
        return try {
            val base64Part = trimmed.substringAfter(";base64,").replace("\\s".toRegex(), "")
            Base64.decode(base64Part, Base64.DEFAULT)
        } catch (_: IllegalArgumentException) {
            null
        }
    }
    if (isValidHttpUrl(trimmed)) return trimmed
    return null
}

fun decodeBitmapFromProductImage(raw: String?): Bitmap? {
    val trimmed = raw?.trim().orEmpty()
    if (!trimmed.contains("base64,", ignoreCase = true)) return null
    return try {
        val markerIdx = trimmed.indexOf("base64,", ignoreCase = true)
        val base64Part = trimmed.substring(markerIdx + "base64,".length).replace("\\s".toRegex(), "")
        if (base64Part.isEmpty()) return null
        val bytes = Base64.decode(base64Part, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

/**
 * Compresses any picked photo safely (avoiding OOM) to max 800px, JPEG 75% bytes.
 */
fun compressImageToJpegBytes(
    context: Context,
    uri: Uri,
    maxSide: Int = 800,
    quality: Int = 75
): ByteArray? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxSide * 2 || bounds.outHeight / sampleSize > maxSide * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val longest = maxOf(decoded.width, decoded.height).coerceAtLeast(1)
        val scale = minOf(1f, maxSide.toFloat() / longest.toFloat())
        val resized = if (scale < 1f) {
            val w = (decoded.width * scale).toInt().coerceAtLeast(1)
            val h = (decoded.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, w, h, true).also {
                if (it != decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val outBytes = ByteArrayOutputStream().use { out ->
            resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.toByteArray()
        }
        resized.recycle()
        outBytes.takeIf { it.isNotEmpty() }
    } catch (_: Exception) {
        null
    }
}

/**
 * Compresses any picked photo safely (avoiding OOM) to max 800px, JPEG 75%,
 * and encodes it as a portable Data URI Base64 fallback string.
 */
fun compressImageToDataUri(context: Context, uri: Uri, maxSide: Int = 800, quality: Int = 75): String? {
    val bytes = compressImageToJpegBytes(context, uri, maxSide = maxSide, quality = quality) ?: return null
    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
    return "data:image/jpeg;base64,$encoded"
}

/**
 * Generates a crisp 1080x1350 branded JPEG poster for WhatsApp Status and shares it via FileProvider.
 */
fun shareWhatsAppStatusPoster(
    context: Context,
    product: ProductEntity,
    loadedBitmap: Bitmap? = null
): Boolean {
    return try {
        val width = 1080
        val height = 1350
        val poster = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(poster)

        // Background
        canvas.drawColor(Color.parseColor("#F8FAFC"))

        // Top Emerald Header
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F766E") }
        canvas.drawRect(0f, 0f, width.toFloat(), 150f, headerPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("BABAKO", 56f, 88f, brandPaint)

        val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCFBF1")
            textSize = 26f
        }
        canvas.drawText("Marketplace Burkina Faso", 56f, 126f, subBrandPaint)

        // Verified or City pill on header right
        val pillLabel = if (product.sellerVerified) "Vendeur Vérifié" else product.sellerCity.ifBlank { "Burkina Faso" }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (product.sellerVerified) Color.parseColor("#16A34A") else Color.parseColor("#D97706")
        }
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pillWidth = pillTextPaint.measureText(pillLabel) + 52f
        val pillRect = RectF(width - 56f - pillWidth, 48f, width - 56f, 108f)
        canvas.drawRoundRect(pillRect, 30f, 30f, pillPaint)
        canvas.drawText(pillLabel, pillRect.left + 26f, pillRect.top + 40f, pillTextPaint)

        // Product Image Frame
        val imgRect = RectF(56f, 186f, width - 56f, 820f)
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0") }
        canvas.drawRoundRect(imgRect, 32f, 32f, framePaint)

        val photo = loadedBitmap ?: decodeBitmapFromProductImage(product.imageUrl)
        if (photo != null) {
            val path = android.graphics.Path().apply {
                addRoundRect(imgRect, 32f, 32f, android.graphics.Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(path)
            val srcRatio = photo.width.toFloat() / photo.height.toFloat().coerceAtLeast(1f)
            val dstRatio = imgRect.width() / imgRect.height()
            val dst = if (srcRatio > dstRatio) {
                val drawW = imgRect.height() * srcRatio
                val offset = (drawW - imgRect.width()) / 2f
                Rect((imgRect.left - offset).toInt(), imgRect.top.toInt(), (imgRect.right + offset).toInt(), imgRect.bottom.toInt())
            } else {
                val drawH = imgRect.width() / srcRatio
                val offset = (drawH - imgRect.height()) / 2f
                Rect(imgRect.left.toInt(), (imgRect.top - offset).toInt(), imgRect.right.toInt(), (imgRect.bottom + offset).toInt())
            }
            canvas.drawBitmap(photo, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        } else {
            val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 40f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(product.category.ifBlank { "Produit BABAKO" }, width / 2f, imgRect.centerY() + 14f, placeholderPaint)
        }

        // Title
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titleLayout = StaticLayout.Builder.obtain(
            product.title,
            0,
            product.title.length,
            titlePaint,
            width - 112
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(56f, 856f)
        titleLayout.draw(canvas)
        canvas.restore()

        // Retail Price
        val priceY = 856f + titleLayout.height + 68f
        val retailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F766E")
            textSize = 58f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(formatFcfa(product.unitPrice), 56f, priceY, retailPaint)

        // Wholesale Price Badge (if present)
        var nextY = priceY + 34f
        if (product.wholesalePrice != null && product.wholesalePrice > 0) {
            val wsText = "Prix Gros : ${formatFcfa(product.wholesalePrice)} dès ${product.moq} u."
            val wsTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#92400E")
                textSize = 32f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val wsRect = RectF(56f, nextY, width - 56f, nextY + 68f)
            val wsBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF3C7") }
            canvas.drawRoundRect(wsRect, 18f, 18f, wsBg)
            canvas.drawText(wsText, 84f, nextY + 46f, wsTextPaint)
            nextY += 96f
        }

        // Vendor Info & Star Rating
        val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 30f
        }
        val ratingPart = if (product.sellerReviewCount > 0) {
            "  •  ★ ${String.format(Locale.US, "%.1f", product.sellerAvgRating)} (${product.sellerReviewCount} avis)"
        } else {
            ""
        }
        canvas.drawText(
            "${product.sellerName.ifBlank { "Boutique BABAKO" }}$ratingPart",
            56f,
            nextY + 26f,
            infoPaint
        )
        canvas.drawText(
            "${product.sellerCity.ifBlank { "Burkina Faso" }}  •  Tél : ${product.whatsappPhone.ifBlank { product.sellerPhone }}",
            56f,
            nextY + 68f,
            infoPaint
        )

        // Bottom CTA Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B3B35") }
        canvas.drawRect(0f, height - 118f, width.toFloat(), height.toFloat(), footerPaint)
        val ctaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 38f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Commandez sur BABAKO", width / 2f, height - 46f, ctaPaint)

        // Save to FileProvider cache dir
        val dir = File(context.cacheDir, "shared_posters").apply { mkdirs() }
        val file = File(dir, "babako_${product.id.take(12)}.jpg")
        FileOutputStream(file).use { out ->
            poster.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        poster.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val caption = buildString {
            append("${product.title}\n")
            append("Prix détail : ${formatFcfa(product.unitPrice)}\n")
            if (product.wholesalePrice != null && product.wholesalePrice > 0) {
                append("Prix gros : ${formatFcfa(product.wholesalePrice)} dès ${product.moq} u.\n")
            }
            if (product.sellerReviewCount > 0) {
                append("Note vendeur : ★ ${String.format(Locale.US, "%.1f", product.sellerAvgRating)} (${product.sellerReviewCount} avis)\n")
            }
            append("Contact : ${product.whatsappPhone.ifBlank { product.sellerPhone }}\n")
            append("Commandez sur BABAKO !")
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Partager l'affiche sur WhatsApp"))
        true
    } catch (_: Exception) {
        false
    }
}
