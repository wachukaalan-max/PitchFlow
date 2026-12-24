package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import java.io.File
import java.io.FileOutputStream

object CardAssetHelper {

    data class AccentPreset(val label: String, val hex: String, val color: Color?)

    val accentPresets: List<AccentPreset> = listOf(
        AccentPreset("Default", "", null),
        AccentPreset("Violet", "#A06DFF", Color(0xFFA06DFF)),
        AccentPreset("Coral", "#FF7A3D", Color(0xFFFF7A3D)),
        AccentPreset("Gold", "#F5C542", Color(0xFFF5C542)),
        AccentPreset("Emerald", "#2DD49A", Color(0xFF2DD49A)),
        AccentPreset("Cyan", "#3FD5FF", Color(0xFF3FD5FF)),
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

    /**
     * Copies a photo picked via the zero-permission Android Photo Picker into app-private storage,
     * downsampling safely so avatars/logos stay crisp and lightweight for Compose & HD PNG rendering.
     */
    fun savePickedImage(
        context: Context,
        sourceUri: Uri,
        fileName: String,
        maxDimensionPx: Int = 512
    ): Result<String> = runCatching {
        val dir = File(context.filesDir, "card_assets").apply { if (!exists()) mkdirs() }
        val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
            ?: error("Could not read selected image")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDimensionPx * 2 || bounds.outHeight / sampleSize > maxDimensionPx * 2) {
            sampleSize *= 2
        }
        val decoded = BitmapFactory.decodeByteArray(
            rawBytes, 0, rawBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: error("Unsupported image format")

        val scale = minOf(
            1f,
            maxDimensionPx.toFloat() / maxOf(decoded.width, decoded.height).coerceAtLeast(1)
        )
        val finalBitmap = if (scale < 1f) {
            val w = (decoded.width * scale).toInt().coerceAtLeast(1)
            val h = (decoded.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, w, h, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else decoded

        val outFile = File(dir, "$fileName.png")
        FileOutputStream(outFile).use { out ->
            finalBitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
        finalBitmap.recycle()
        outFile.absolutePath
    }

    fun loadBitmap(path: String): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun deleteFile(path: String) {
        if (path.isBlank()) return
        runCatching { File(path).delete() }
    }
}
