package com.example.rentalmarketplace

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import java.io.ByteArrayOutputStream
import java.io.IOException

// Photo handling for chat messages only. Kept separate from the
// listing photo code so the two features can change independently.
object MessageImageHelper {

    // Longest side of a stored photo, in pixels.
    private const val MAX_SIZE = 1024
    private const val JPEG_QUALITY = 80

    // Decoded photos by message id, so scrolling doesn't re-decode them.
    // Sized in kilobytes, using an eighth of the app's memory.
    private val cache = object : LruCache<Int, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt()
    ) {
        override fun sizeOf(key: Int, value: Bitmap): Int =
            value.byteCount / 1024
    }

    // Reads a picked photo, shrinks it and returns JPEG bytes.
    // Does disk work, so call it off the main thread.
    fun loadAndCompress(context: Context, uri: Uri): ByteArray {
        val resolver = context.contentResolver

        // First pass: read only the dimensions.
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("Not a readable image")
        }

        // Second pass: decode a roughly sized copy to save memory.
        var sampleSize = 1
        while (
            bounds.outWidth / (sampleSize * 2) >= MAX_SIZE ||
            bounds.outHeight / (sampleSize * 2) >= MAX_SIZE
        ) {
            sampleSize *= 2
        }

        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(
                it,
                null,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            )
        } ?: throw IOException("Unable to read photo")

        // Final exact resize so the longest side is at most MAX_SIZE.
        val scale = minOf(
            1f,
            MAX_SIZE.toFloat() / decoded.width,
            MAX_SIZE.toFloat() / decoded.height
        )

        val resized = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            decoded
        }

        return ByteArrayOutputStream().use { out ->
            resized.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            out.toByteArray()
        }
    }

    // Returns the photo of a message, decoding it once and caching it.
    fun getBitmap(messageDAO: MessageDAO, messageId: Int): Bitmap? {
        cache.get(messageId)?.let { return it }

        val bytes = messageDAO.getMessageImage(messageId) ?: return null
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: return null

        cache.put(messageId, bitmap)
        return bitmap
    }
}
