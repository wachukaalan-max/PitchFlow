package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.ui.graphics.Color
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object CardAssetHelper {

    data class AccentPreset(val label: String, val hex: String, val color: Color?)

    val accentPresets: List<AccentPreset> = listOf(
        AccentPreset("Default", "", null),
        AccentPreset("Gold", "#F5C542", Color(0xFFF5C542)),
        AccentPreset("Violet", "#A06DFF", Color(0xFFA06DFF)),
        AccentPreset("Safari Amber", "#F4A24B", Color(0xFFF4A24B)),
        AccentPreset("Emerald", "#2DD49A", Color(0xFF2DD49A)),
        AccentPreset("Glass Cyan", "#5AE4FF", Color(0xFF5AE4FF)),
        AccentPreset("Rose", "#FF5C8A", Color(0xFFFF5C8A)),
        AccentPreset("Ice", "#E2E8F0", Color(0xFFE2E8F0))
    )

    fun applyCustomAccent(design: CardDesignSpec, hex: String): CardDesignSpec {
        if (hex.isBlank()) return design
        val parsed = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull() ?: return design
        return design.copy(
            accentColor = parsed,
            bgAccent = parsed
        )
    }

    data class ProcessedImageResult(
        val localHdPath: String,
        val cloudThumbBase64: String
    )

    /**
     * Auto-crops the picked image into a crisp centered square, enhances clarity/contrast into HD
     * (1024×1024 PNG stored privately for instant local rendering & cross-brand card/NFC sharing),
     * and produces a compact cloud thumbnail base64 (< 55 KB) so logos sync with the user's account.
     */
    fun savePickedImage(
        context: Context,
        sourceUri: Uri,
        fileName: String,
        hdDimensionPx: Int = 1024
    ): Result<ProcessedImageResult> = runCatching {
        val dir = File(context.filesDir, "card_assets").apply { if (!exists()) mkdirs() }
        val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
            ?: error("Could not read selected image")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > hdDimensionPx * 2 || bounds.outHeight / sampleSize > hdDimensionPx * 2) {
            sampleSize *= 2
        }
        val decoded = BitmapFactory.decodeByteArray(
            rawBytes, 0, rawBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: error("Unsupported image format")

        // 1. Center square auto-crop
        val side = minOf(decoded.width, decoded.height).coerceAtLeast(1)
        val xOffset = ((decoded.width - side) / 2).coerceAtLeast(0)
        val yOffset = ((decoded.height - side) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(decoded, xOffset, yOffset, side, side)
        if (cropped !== decoded) decoded.recycle()

        // 2. High-definition upscale/scale with subtle clarity & contrast boost
        val hdBitmap = Bitmap.createBitmap(hdDimensionPx, hdDimensionPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(hdBitmap)
        val scale = hdDimensionPx.toFloat() / side.toFloat()
        val matrix = Matrix().apply { postScale(scale, scale) }
        val clarityMatrix = ColorMatrix().apply {
            val contrast = 1.06f
            val translate = (-0.5f * contrast + 0.5f) * 255f
            set(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, translate,
                    0f, contrast, 0f, 0f, translate,
                    0f, 0f, contrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            // Subtle vibrance boost
            val sat = ColorMatrix().apply { setSaturation(1.08f) }
            postConcat(sat)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(clarityMatrix)
        }
        canvas.drawBitmap(cropped, matrix, paint)
        cropped.recycle()

        // 3. Persist HD PNG locally
        val outFile = File(dir, "$fileName.png")
        FileOutputStream(outFile).use { out ->
            hdBitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
        }

        // 4. Encode compact WebP/JPEG thumbnail for Firestore account sync (<= 55 KB)
        val thumbSize = 192
        val thumb = Bitmap.createScaledBitmap(hdBitmap, thumbSize, thumbSize, true)
        val baos = ByteArrayOutputStream()
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.JPEG
        }
        thumb.compress(format, 76, baos)
        val thumbBytes = baos.toByteArray()
        thumb.recycle()
        hdBitmap.recycle()

        val b64 = if (thumbBytes.size <= 60_000) {
            Base64.encodeToString(thumbBytes, Base64.NO_WRAP)
        } else ""

        ProcessedImageResult(localHdPath = outFile.absolutePath, cloudThumbBase64 = b64)
    }

    fun loadBitmap(path: String): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun decodeBase64Thumb(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun loadBestBitmap(localPath: String, cloudThumbB64: String): Bitmap? {
        return loadBitmap(localPath) ?: decodeBase64Thumb(cloudThumbB64)
    }

    fun deleteFile(path: String) {
        if (path.isBlank()) return
        runCatching { File(path).delete() }
    }
}
