package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Compresses a gallery-picked image into a compact JPEG data URL suitable for
 * real-time sharing across devices directly in Firestore (no Storage bucket needed).
 * Caps output below ~210 KB base64 per photo so multi-photo posts stay safely
 * under Firestore's 1 MB document size limit.
 */
suspend fun encodePickedImageForFirestore(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int = 720,
    maxBase64Chars: Int = 210_000
): String? = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return@withContext null

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        var sampleSize = 1
        while (
            bounds.outWidth / sampleSize > maxDimensionPx * 2 ||
            bounds.outHeight / sampleSize > maxDimensionPx * 2
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val raw = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        val maxSide = max(raw.width, raw.height)
        val scaled = if (maxSide > maxDimensionPx) {
            val ratio = maxDimensionPx.toFloat() / maxSide.toFloat()
            val targetW = (raw.width * ratio).roundToInt().coerceAtLeast(1)
            val targetH = (raw.height * ratio).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(raw, targetW, targetH, true).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }

        try {
            val baos = ByteArrayOutputStream()
            for (quality in listOf(78, 66, 54, 42)) {
                baos.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                if (encoded.length <= maxBase64Chars) {
                    return@withContext "data:image/jpeg;base64,$encoded"
                }
            }
            // Final fallback with smaller dimensions
            val tiny = Bitmap.createScaledBitmap(
                scaled,
                (scaled.width * 0.65f).roundToInt().coerceAtLeast(1),
                (scaled.height * 0.65f).roundToInt().coerceAtLeast(1),
                true
            )
            baos.reset()
            tiny.compress(Bitmap.CompressFormat.JPEG, 55, baos)
            if (tiny !== scaled) tiny.recycle()
            val finalEncoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$finalEncoded"
        } finally {
            scaled.recycle()
        }
    } catch (_: Exception) {
        null
    }
}
