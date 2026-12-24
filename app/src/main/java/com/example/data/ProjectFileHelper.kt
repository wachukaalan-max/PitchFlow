package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import java.io.BufferedReader
import java.io.InputStreamReader

object ProjectFileHelper {

    fun inspectAttachment(context: Context, uri: Uri): ProjectAttachmentDraft {
        val resolver = context.contentResolver
        var displayName = "document"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
            }
        }
        val mimeType = resolver.getType(uri) ?: guessMimeFromName(displayName)
        val isImage = mimeType.startsWith("image/")
        val snippet = if (!isImage && isReadableText(mimeType, displayName)) {
            runCatching {
                resolver.openInputStream(uri)?.use { input ->
                    BufferedReader(InputStreamReader(input)).use { reader ->
                        buildString {
                            var total = 0
                            while (total < 2400) {
                                val line = reader.readLine() ?: break
                                appendLine(line)
                                total += line.length + 1
                            }
                        }.trim().take(2400)
                    }
                }.orEmpty()
            }.getOrDefault("")
        } else {
            ""
        }
        return ProjectAttachmentDraft(
            fileName = displayName,
            mimeType = mimeType,
            extractedSnippet = snippet,
            uriString = uri.toString(),
            isImage = isImage
        )
    }

    fun loadScaledBitmap(context: Context, uriString: String, maxDim: Int = 768): Bitmap? {
        return runCatching {
            val uri = Uri.parse(uriString)
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            var sample = 1
            while (opts.outWidth / sample > maxDim * 2 || opts.outHeight / sample > maxDim * 2) {
                sample *= 2
            }
            val decoded = BitmapFactory.decodeByteArray(
                bytes, 0, bytes.size,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return null
            val scale = minOf(1f, maxDim.toFloat() / maxOf(decoded.width, decoded.height).coerceAtLeast(1))
            if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== decoded) decoded.recycle() }
            } else decoded
        }.getOrNull()
    }

    private fun isReadableText(mime: String, name: String): Boolean {
        val lower = name.lowercase()
        return mime.startsWith("text/") ||
            mime == "application/json" ||
            mime == "application/csv" ||
            lower.endsWith(".txt") || lower.endsWith(".md") ||
            lower.endsWith(".csv") || lower.endsWith(".json") ||
            lower.endsWith(".html")
    }

    private fun guessMimeFromName(name: String): String {
        val lower = name.lowercase()
        return when {
            lower.endsWith(".pdf") -> "application/pdf"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            lower.endsWith(".webp") -> "image/webp"
            lower.endsWith(".md") -> "text/markdown"
            lower.endsWith(".csv") -> "text/csv"
            lower.endsWith(".txt") -> "text/plain"
            else -> "application/octet-stream"
        }
    }
}
