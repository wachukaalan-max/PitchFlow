package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

object CardExportHelper {

    fun primaryQrPayload(profile: FounderProfile): String {
        val deck = profile.pitchDeckUrl.trim()
        val site = profile.websiteUrl.trim()
        return when {
            deck.isNotEmpty() -> normalizeUrl(deck)
            site.isNotEmpty() -> normalizeUrl(site)
            else -> buildVCard(profile)
        }
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed
        else "https://$trimmed"
    }

    fun buildVCard(profile: FounderProfile): String {
        val fullName = profile.fullName.trim().ifEmpty { "Founder" }
        val parts = fullName.split(Regex("\\s+"))
        val first = parts.firstOrNull().orEmpty()
        val last = if (parts.size > 1) parts.drop(1).joinToString(" ") else ""
        val lines = mutableListOf(
            "BEGIN:VCARD",
            "VERSION:3.0",
            "N:${escapeVCard(last)};${escapeVCard(first)};;;",
            "FN:${escapeVCard(fullName)}"
        )
        if (profile.company.isNotBlank()) lines += "ORG:${escapeVCard(profile.company.trim())}"
        if (profile.title.isNotBlank()) lines += "TITLE:${escapeVCard(profile.title.trim())}"
        if (profile.phone.isNotBlank()) lines += "TEL;TYPE=CELL:${escapeVCard(profile.phone.trim())}"
        if (profile.email.isNotBlank()) lines += "EMAIL;TYPE=WORK:${escapeVCard(profile.email.trim())}"
        val site = normalizeUrl(profile.websiteUrl)
        if (site.isNotBlank()) lines += "URL:${escapeVCard(site)}"
        val deck = normalizeUrl(profile.pitchDeckUrl)
        if (deck.isNotBlank()) lines += "NOTE:Pitch Deck: ${escapeVCard(deck)}" +
            if (profile.tagline.isNotBlank()) "\\n${escapeVCard(profile.tagline.trim())}" else ""
        else if (profile.tagline.isNotBlank()) lines += "NOTE:${escapeVCard(profile.tagline.trim())}"
        if (profile.location.isNotBlank()) lines += "ADR;TYPE=WORK:;;${escapeVCard(profile.location.trim())};;;;"
        lines += "END:VCARD"
        return lines.joinToString("\r\n")
    }

    private fun escapeVCard(value: String): String = value
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\n", "\\n")

    fun buildShareText(profile: FounderProfile): String {
        val name = profile.fullName.trim().ifEmpty { "Founder" }
        val roleLine = listOf(profile.title.trim(), profile.company.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" at ")
        return buildString {
            appendLine(name)
            if (roleLine.isNotEmpty()) appendLine(roleLine)
            if (profile.tagline.isNotBlank()) appendLine("\"${profile.tagline.trim()}\"")
            appendLine()
            if (profile.email.isNotBlank()) appendLine("Email: ${profile.email.trim()}")
            if (profile.phone.isNotBlank()) appendLine("Phone: ${profile.phone.trim()}")
            if (profile.pitchDeckUrl.isNotBlank()) appendLine("Pitch Deck: ${normalizeUrl(profile.pitchDeckUrl)}")
            if (profile.websiteUrl.isNotBlank()) appendLine("Web: ${normalizeUrl(profile.websiteUrl)}")
            if (profile.linkedinHandle.isNotBlank()) appendLine("LinkedIn: ${profile.linkedinHandle.trim()}")
            if (profile.xHandle.isNotBlank()) appendLine("X: ${profile.xHandle.trim()}")
            if (profile.location.isNotBlank()) appendLine("Location: ${profile.location.trim()}")
        }.trim()
    }

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 600,
        darkColor: Int = 0xFF1A1426.toInt(),
        lightColor: Int = 0xFFFFFFFF.toInt()
    ): Bitmap {
        val payload = content.ifBlank { "https://pitchflow.app" }
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1
        )
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val rowOffset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[rowOffset + x] = if (matrix.get(x, y)) darkColor else lightColor
            }
        }
        return Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    }

    /**
     * Renders an ultra-sharp 2100x1200 HD PNG business card matching the selected design.
     */
    fun renderCardHdPng(
        context: Context,
        profile: FounderProfile,
        design: CardDesignSpec,
        widthPx: Int = 2100,
        heightPx: Int = 1200,
        avatarBitmap: Bitmap? = null,
        logoBitmap: Bitmap? = null,
        eventTag: String = ""
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        val radius = 78f

        val displayFont = runCatching {
            ResourcesCompat.getFont(context, R.font.bricolage_grotesque)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val bodyFont = runCatching {
            ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        }.getOrNull() ?: Typeface.DEFAULT
        val monoFont = Typeface.MONOSPACE

        val titleTypeface = if (design.useMono) Typeface.create(monoFont, Typeface.BOLD) else Typeface.create(displayFont, Typeface.BOLD)
        val regularTypeface = if (design.useMono) monoFont else bodyFont

        val cardRect = RectF(0f, 0f, w, h)
        val clipPath = Path().apply { addRoundRect(cardRect, radius, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clipPath)

        // Base gradient surface
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w, h,
                design.bgStart.toArgb(),
                design.bgEnd.toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(cardRect, bgPaint)

        // Distinct decorative geometry per layout variant
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = design.bgAccent.toArgb() }
        when (design.layout) {
            CardLayoutVariant.SIGNATURE_PILL -> {
                accentPaint.alpha = 110
                canvas.drawCircle(w * 0.92f, h * 0.14f, 340f, accentPaint)
                accentPaint.color = design.accentColor.toArgb()
                accentPaint.alpha = 70
                canvas.drawCircle(w * 0.08f, h * 0.96f, 260f, accentPaint)
            }
            CardLayoutVariant.METAL_BRUSHED -> {
                val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    alpha = 14
                    strokeWidth = 3f
                }
                var y = 16f
                while (y < h) {
                    canvas.drawLine(0f, y, w, y - 40f, stripePaint)
                    y += 28f
                }
                val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = design.accentColor.toArgb(); alpha = 90 }
                canvas.drawRect(0f, h - 18f, w, h, bar)
            }
            CardLayoutVariant.EDITORIAL_SPLIT -> {
                canvas.drawRect(0f, 0f, 44f, h, accentPaint)
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = design.borderColor.toArgb()
                    strokeWidth = 4f
                }
                canvas.drawLine(128f, h * 0.62f, w - 128f, h * 0.62f, linePaint)
            }
            CardLayoutVariant.GLASS_STACK -> {
                accentPaint.alpha = 95
                canvas.drawCircle(w * 0.85f, h * 0.82f, 360f, accentPaint)
                val glass = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    alpha = 34
                }
                canvas.drawRoundRect(RectF(72f, 72f, w - 72f, h - 72f), 56f, 56f, glass)
            }
            CardLayoutVariant.SUNSET_BAND -> {
                accentPaint.alpha = 95
                canvas.drawCircle(w * 0.78f, h * 0.2f, 420f, accentPaint)
                val band = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb(65, 20, 4, 16)
                }
                canvas.drawRect(0f, h * 0.72f, w, h, band)
            }
            CardLayoutVariant.LEDGER_RULE -> {
                val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = design.accentColor.toArgb()
                    strokeWidth = 6f
                    alpha = 200
                }
                canvas.drawRoundRect(RectF(56f, 56f, w - 56f, h - 56f), 42f, 42f, frame)
                canvas.drawLine(128f, 240f, 420f, 240f, frame)
            }
            CardLayoutVariant.BRUTALIST_GRID -> {
                val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb(38, 0, 0, 0)
                    strokeWidth = 3f
                }
                var gx = 0f
                while (gx < w) { canvas.drawLine(gx, 0f, gx, h, grid); gx += 120f }
                var gy = 0f
                while (gy < h) { canvas.drawLine(0f, gy, w, gy, grid); gy += 120f }
                val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF101010.toInt() }
                canvas.drawRect(0f, 0f, w, 128f, bar)
            }
            CardLayoutVariant.AURORA_WAVE -> {
                accentPaint.alpha = 90
                canvas.drawCircle(w * 0.22f, h * 0.12f, 430f, accentPaint)
                val pink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFCB6CE6.toInt(); alpha = 90 }
                canvas.drawCircle(w * 0.85f, h * 0.88f, 480f, pink)
            }
            CardLayoutVariant.TERMINAL_WINDOW -> {
                val header = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF21262D.toInt() }
                canvas.drawRect(0f, 0f, w, 118f, header)
                val dotColors = listOf(0xFFFF5F56.toInt(), 0xFFFFBD2E.toInt(), 0xFF27C93F.toInt())
                dotColors.forEachIndexed { idx, c ->
                    val dp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c }
                    canvas.drawCircle(96f + idx * 62f, 59f, 19f, dp)
                }
            }
            CardLayoutVariant.KEYNOTE_STRIPE -> {
                val stripe = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    alpha = 46
                }
                val path = Path().apply {
                    moveTo(w * 0.62f, 0f)
                    lineTo(w * 0.78f, 0f)
                    lineTo(w * 0.56f, h)
                    lineTo(w * 0.40f, h)
                    close()
                }
                canvas.drawPath(path, stripe)
            }
            CardLayoutVariant.ARCTIC_WATERMARK -> {
                val wm = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = design.accentColor.toArgb()
                    alpha = 24
                    typeface = titleTypeface
                    textSize = 720f
                }
                val initial = profile.fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"
                canvas.drawText(initial, w * 0.62f, h * 0.86f, wm)
            }
            CardLayoutVariant.ROYAL_FOIL -> {
                val foil = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = design.accentColor.toArgb()
                    style = Paint.Style.STROKE
                    strokeWidth = 7f
                }
                canvas.drawRoundRect(RectF(48f, 48f, w - 48f, h - 48f), 50f, 50f, foil)
                val rib = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = design.accentColor.toArgb()
                    alpha = 36
                }
                canvas.drawRect(0f, 0f, w, 34f, rib)
                canvas.drawRect(0f, h - 34f, w, h, rib)
            }
            CardLayoutVariant.IMAGE_BACKDROP -> {
                val resId = design.bgDrawableRes
                if (resId != null) {
                    runCatching {
                        val bmp = android.graphics.BitmapFactory.decodeResource(context.resources, resId)
                        if (bmp != null) {
                            canvas.drawBitmap(bmp, null, cardRect, Paint(Paint.FILTER_BITMAP_FLAG))
                            bmp.recycle()
                        }
                    }
                    val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f, 0f, w, h,
                            if (design.isDark) android.graphics.Color.argb(150, 8, 10, 16) else android.graphics.Color.argb(120, 255, 255, 255),
                            if (design.isDark) android.graphics.Color.argb(200, 8, 10, 16) else android.graphics.Color.argb(175, 245, 246, 250),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(cardRect, scrim)
                }
                val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = design.accentColor.toArgb()
                    style = Paint.Style.STROKE
                    strokeWidth = 5f
                    alpha = 110
                }
                canvas.drawRoundRect(RectF(44f, 44f, w - 44f, h - 44f), 48f, 48f, inner)
            }
            CardLayoutVariant.CARBON_WEAVE -> {
                val cell = 36f
                val weave = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb(16, 255, 255, 255)
                }
                var row = 0
                var y = 0f
                while (y < h) {
                    var x = if (row % 2 == 0) 0f else cell / 2f
                    while (x < w) {
                        canvas.drawRect(x, y, x + cell * 0.55f, y + cell * 0.55f, weave)
                        x += cell
                    }
                    row++
                    y += cell
                }
                val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = design.accentColor.toArgb()
                    alpha = 110
                }
                canvas.drawRect(0f, h - 18f, w, h, bar)
            }
        }

        // Border stroke
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = design.borderColor.toArgb()
            strokeWidth = if (design.layout == CardLayoutVariant.BRUTALIST_GRID) 14f else 4f
        }
        canvas.drawRoundRect(cardRect, radius, radius, borderPaint)

        // Company / header pill
        val topY = if (design.layout == CardLayoutVariant.TERMINAL_WINDOW || design.layout == CardLayoutVariant.BRUTALIST_GRID) 236f else 188f
        val leftX = if (design.layout == CardLayoutVariant.EDITORIAL_SPLIT) 148f else 128f
        val companyText = profile.company.trim().ifEmpty { "PITCHFLOW FOUNDER" }.uppercase()

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = design.badgeBg.toArgb() }
        val companyTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = design.badgeText.toArgb()
            typeface = Typeface.create(regularTypeface, Typeface.BOLD)
            textSize = 36f
            letterSpacing = 0.08f
        }
        if (design.layout == CardLayoutVariant.TERMINAL_WINDOW) {
            companyTextPaint.color = 0xFFE6EDF3.toInt()
            canvas.drawText("founder@pitchflow:~/$companyText", 310f, 72f, companyTextPaint)
        } else if (design.layout == CardLayoutVariant.BRUTALIST_GRID) {
            companyTextPaint.color = design.badgeText.toArgb()
            canvas.drawText("// $companyText", leftX, 78f, companyTextPaint)
        } else {
            val logoOffset = if (logoBitmap != null) 62f else 0f
            val textW = companyTextPaint.measureText(companyText)
            val pillRect = RectF(leftX, topY - 56f, leftX + textW + 64f + logoOffset, topY + 26f)
            canvas.drawRoundRect(pillRect, 44f, 44f, badgePaint)
            if (logoBitmap != null) {
                val logoDst = RectF(leftX + 20f, topY - 40f, leftX + 70f, topY + 10f)
                val logoClip = Path().apply { addRoundRect(logoDst, 12f, 12f, Path.Direction.CW) }
                canvas.save()
                canvas.clipPath(logoClip)
                canvas.drawBitmap(logoBitmap, null, logoDst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                canvas.restore()
            }
            canvas.drawText(companyText, leftX + 32f + logoOffset, topY - 2f, companyTextPaint)
        }

        // NFC badge top-right
        if (profile.nfcChipEnabled) {
            val nfcText = "NFC READY"
            val nfcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = design.accentColor.toArgb()
                typeface = Typeface.create(regularTypeface, Typeface.BOLD)
                textSize = 30f
                letterSpacing = 0.08f
                textAlign = Paint.Align.RIGHT
            }
            val nfcY = if (design.layout == CardLayoutVariant.TERMINAL_WINDOW || design.layout == CardLayoutVariant.BRUTALIST_GRID) 74f else topY - 4f
            if (design.layout == CardLayoutVariant.BRUTALIST_GRID) nfcPaint.color = design.badgeText.toArgb()
            canvas.drawText(nfcText, w - 128f, nfcY, nfcPaint)
        }

        // Optional event tag badge near top-right below NFC
        if (eventTag.isNotBlank() && design.layout != CardLayoutVariant.TERMINAL_WINDOW) {
            val etPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = design.secondaryText.toArgb()
                typeface = Typeface.create(regularTypeface, Typeface.BOLD)
                textSize = 26f
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(truncateToWidth(eventTag.trim(), etPaint, 480f), w - 128f, topY + 46f, etPaint)
        }

        // Optional founder avatar beside name
        val avatarShift = if (avatarBitmap != null) 216f else 0f
        val nameY = h * 0.48f
        if (avatarBitmap != null) {
            val cx = leftX + 86f
            val cy = nameY - 4f
            val r = 86f
            val avatarDst = RectF(cx - r, cy - r, cx + r, cy + r)
            val circleClip = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(circleClip)
            canvas.drawBitmap(avatarBitmap, null, avatarDst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = design.accentColor.toArgb()
                strokeWidth = 6f
            }
            canvas.drawCircle(cx, cy, r, ringPaint)
        }

        // Founder name & role
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = design.primaryText.toArgb()
            typeface = titleTypeface
            textSize = 112f
        }
        val displayName = profile.fullName.trim().ifEmpty { "Founder Name" }
        canvas.drawText(truncateToWidth(displayName, namePaint, w - 680f - avatarShift), leftX + avatarShift, nameY, namePaint)

        val rolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = design.accentColor.toArgb()
            typeface = Typeface.create(regularTypeface, Typeface.BOLD)
            textSize = 48f
        }
        val roleText = profile.title.trim().ifEmpty { "Founder & CEO" }
        canvas.drawText(truncateToWidth(roleText, rolePaint, w - 680f - avatarShift), leftX + avatarShift, nameY + 78f, rolePaint)

        if (profile.tagline.isNotBlank()) {
            val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = design.secondaryText.toArgb()
                typeface = regularTypeface
                textSize = 38f
            }
            canvas.drawText(truncateToWidth(profile.tagline.trim(), tagPaint, w - 680f), leftX, nameY + 150f, tagPaint)
        }

        // Bottom contact rows
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = design.secondaryText.toArgb()
            typeface = regularTypeface
            textSize = 34f
        }
        val contactLines = buildList {
            if (profile.email.isNotBlank()) add(profile.email.trim())
            if (profile.phone.isNotBlank()) add(profile.phone.trim())
            val web = profile.pitchDeckUrl.trim().ifEmpty { profile.websiteUrl.trim() }
            if (web.isNotBlank()) add(web)
            if (profile.location.isNotBlank()) add(profile.location.trim())
        }.take(3)
        var cy = h - 110f - (contactLines.size - 1) * 52f
        contactLines.forEach { line ->
            canvas.drawText(truncateToWidth(line, metaPaint, w - 680f), leftX, cy, metaPaint)
            cy += 52f
        }

        // Optional crisp QR code on right
        if (profile.showQrOnCard) {
            val qrSize = 360
            val qrBitmap = generateQrBitmap(
                content = primaryQrPayload(profile),
                sizePx = qrSize,
                darkColor = design.qrDark,
                lightColor = design.qrLight
            )
            val qrLeft = w - 128f - qrSize - 32f
            val qrTop = h - 118f - qrSize - 32f
            val qrCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = design.qrLight }
            canvas.drawRoundRect(
                RectF(qrLeft - 24f, qrTop - 24f, qrLeft + qrSize + 24f, qrTop + qrSize + 24f),
                36f, 36f, qrCardPaint
            )
            canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)
            qrBitmap.recycle()

            val scanHint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = design.secondaryText.toArgb()
                typeface = regularTypeface
                textSize = 26f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("SCAN TO CONNECT", qrLeft + qrSize / 2f, qrTop - 42f, scanHint)
        }

        canvas.restore()
        return bitmap
    }

    private fun truncateToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end).trimEnd() + "…"
    }

    private fun cardCacheDir(context: Context): File {
        val dir = File(context.cacheDir, "shared_cards")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun sharePngViaProvider(context: Context, bitmap: Bitmap, fileName: String = "pitchflow_card.png"): Result<Unit> =
        runCatching {
            val file = File(cardCacheDir(context), fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share HD Business Card"))
        }

    fun shareVCardViaProvider(context: Context, vCard: String, fileName: String = "founder_contact.vcf"): Result<Unit> =
        runCatching {
            val file = File(cardCacheDir(context), fileName)
            file.writeText(vCard, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/x-vcard"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Contact vCard"))
        }

    fun shareText(context: Context, text: String, title: String = "Share Founder Card") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun savePngToUri(context: Context, uri: Uri, bitmap: Bitmap): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) { "PNG compression failed" }
        } ?: error("Unable to open destination file")
    }

    fun saveVCardToUri(context: Context, uri: Uri, vCard: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(vCard.toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open destination file")
    }
}
