package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.ui.graphics.Color
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Editable crop & orientation parameters shared between the Compose Crop Editor preview
 * and the final HD Bitmap exporter so output matches the preview pixel-for-pixel.
 */
data class ImageTransformSpec(
    val scale: Float = 1f,
    val offsetXFraction: Float = 0f, // relative to crop square size (-1..1)
    val offsetYFraction: Float = 0f, // relative to crop square size (-1..1)
    val rotation90Steps: Int = 0, // 0, 1, 2, 3 (clockwise 90° steps)
    val fineAngleDeg: Float = 0f, // -45°..+45°
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false
) {
    val totalRotationDegrees: Float
        get() = ((rotation90Steps % 4) * 90f) + fineAngleDeg
}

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
     * Decodes PNG, JPEG, JPG, WEBP, and HEIC/HEIF images with automatic EXIF orientation handling.
     * Uses ImageDecoder on API 28+ (native HEIC/WEBP support + automatic EXIF rotation) and
     * falls back to BitmapFactory + ExifInterface on API 24–27.
     */
    fun decodeOrientedBitmap(
        context: Context,
        sourceUri: Uri,
        maxDimensionPx: Int = 2048
    ): Result<Bitmap> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, sourceUri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
                val maxSide = maxOf(info.size.width, info.size.height)
                if (maxSide > maxDimensionPx) {
                    val ratio = maxDimensionPx.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * ratio).toInt().coerceAtLeast(1),
                        (info.size.height * ratio).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: error("Could not read selected image")
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDimensionPx || bounds.outHeight / sampleSize > maxDimensionPx) {
                sampleSize *= 2
            }
            val decoded = BitmapFactory.decodeByteArray(
                rawBytes, 0, rawBytes.size,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            ) ?: error("Unsupported image format. Supported: PNG, JPEG, JPG, WEBP, HEIC.")

            val orientation = runCatching {
                ExifInterface(ByteArrayInputStream(rawBytes))
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
            }
            if (matrix.isIdentity) {
                decoded
            } else {
                val oriented = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                if (oriented !== decoded) decoded.recycle()
                oriented
            }
        }
    }

    /**
     * Renders the user-transformed image into a crisp square HD PNG + compact cloud thumbnail
     * matching the exact preview shown in the Crop & Adjust editor.
     */
    fun applyTransformAndSave(
        context: Context,
        sourceBitmap: Bitmap,
        transform: ImageTransformSpec,
        fileName: String,
        hdDimensionPx: Int = 1024
    ): Result<ProcessedImageResult> = runCatching {
        val dir = File(context.filesDir, "card_assets").apply { if (!exists()) mkdirs() }
        val outSize = hdDimensionPx.toFloat()
        val hdBitmap = Bitmap.createBitmap(hdDimensionPx, hdDimensionPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(hdBitmap)

        // Base center-crop scale so image fills the square at scale = 1f
        val baseCoverScale = maxOf(
            outSize / sourceBitmap.width.toFloat().coerceAtLeast(1f),
            outSize / sourceBitmap.height.toFloat().coerceAtLeast(1f)
        )
        val matrix = Matrix().apply {
            // Move image center to origin
            postTranslate(-sourceBitmap.width / 2f, -sourceBitmap.height / 2f)
            // Apply flips
            val fx = if (transform.flipHorizontal) -1f else 1f
            val fy = if (transform.flipVertical) -1f else 1f
            postScale(fx * baseCoverScale * transform.scale, fy * baseCoverScale * transform.scale)
            // Apply rotation (90° steps + fine angle)
            postRotate(transform.totalRotationDegrees)
            // Translate to canvas center + user pan offset
            postTranslate(
                outSize / 2f + transform.offsetXFraction * outSize,
                outSize / 2f + transform.offsetYFraction * outSize
            )
        }

        val clarityMatrix = ColorMatrix().apply {
            val contrast = 1.04f
            val translate = (-0.5f * contrast + 0.5f) * 255f
            set(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, translate,
                    0f, contrast, 0f, 0f, translate,
                    0f, 0f, contrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            postConcat(ColorMatrix().apply { setSaturation(1.06f) })
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(clarityMatrix)
        }
        canvas.drawBitmap(sourceBitmap, matrix, paint)

        // Persist HD PNG locally
        val outFile = File(dir, "$fileName.png")
        FileOutputStream(outFile).use { out ->
            hdBitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
        }

        // Encode compact WebP/JPEG thumbnail for Firestore account sync (<= 55 KB)
        val thumbSize = 224
        val thumb = Bitmap.createScaledBitmap(hdBitmap, thumbSize, thumbSize, true)
        val baos = ByteArrayOutputStream()
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.JPEG
        }
        thumb.compress(format, 80, baos)
        val thumbBytes = baos.toByteArray()
        thumb.recycle()
        hdBitmap.recycle()

        val b64 = if (thumbBytes.size <= 60_000) {
            Base64.encodeToString(thumbBytes, Base64.NO_WRAP)
        } else ""

        ProcessedImageResult(localHdPath = outFile.absolutePath, cloudThumbBase64 = b64)
    }

    /**
     * Auto-crops the picked image into a crisp centered square using native oriented decoding.
     */
    fun savePickedImage(
        context: Context,
        sourceUri: Uri,
        fileName: String,
        hdDimensionPx: Int = 1024
    ): Result<ProcessedImageResult> = runCatching {
        val decoded = decodeOrientedBitmap(context, sourceUri, hdDimensionPx * 2).getOrThrow()
        try {
            applyTransformAndSave(context, decoded, ImageTransformSpec(), fileName, hdDimensionPx).getOrThrow()
        } finally {
            decoded.recycle()
        }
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
