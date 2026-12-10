package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * In-memory LRU cache keyed by compact string signature so LazyColumn scrolling
 * never re-decodes Base64 images on the main thread.
 */
private object DecodedImageCache {
    private const val MAX_CACHE_BYTES = 20 * 1024 * 1024 // 20 MB

    private val cache = object : LruCache<String, ImageBitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return (value.width * value.height * 4).coerceAtLeast(1024)
        }
    }

    fun keyFor(raw: String): String {
        val len = raw.length
        val prefix = raw.take(24)
        val suffix = raw.takeLast(24)
        return "${len}_${raw.hashCode()}_${prefix}_$suffix"
    }

    fun get(raw: String): ImageBitmap? = cache.get(keyFor(raw))

    fun put(raw: String, bmp: ImageBitmap) {
        cache.put(keyFor(raw), bmp)
    }
}

private fun calculateInSampleSize(width: Int, height: Int, reqDim: Int): Int {
    var inSampleSize = 1
    if (height > reqDim || width > reqDim) {
        val halfHeight = height / 2
        val halfWidth = width / 2
        while (halfHeight / inSampleSize >= reqDim && halfWidth / inSampleSize >= reqDim) {
            inSampleSize *= 2
        }
    }
    return inSampleSize.coerceAtLeast(1)
}

suspend fun compressImageUriToBase64(
    context: Context,
    uri: Uri,
    maxDim: Int = 720,
    maxBytes: Int = 210_000
): String? = withContext(Dispatchers.IO) {
    runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        } ?: return@runCatching null

        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val sampled = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@runCatching null

        val scale = minOf(1f, maxDim.toFloat() / max(sampled.width, sampled.height).toFloat())
        val resized = if (scale < 1f) {
            val w = (sampled.width * scale).toInt().coerceAtLeast(1)
            val h = (sampled.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(sampled, w, h, true).also {
                if (it != sampled) sampled.recycle()
            }
        } else {
            sampled
        }

        try {
            var quality = 74
            var bytes: ByteArray
            do {
                val out = ByteArrayOutputStream()
                resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
                bytes = out.toByteArray()
                quality -= 12
            } while (bytes.size > maxBytes && quality >= 24)

            if (bytes.size > maxBytes + 35_000) return@runCatching null
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } finally {
            if (!resized.isRecycled) resized.recycle()
        }
    }.getOrNull()
}

suspend fun compressAvatarUriToBase64(context: Context, uri: Uri): String? {
    return compressImageUriToBase64(context, uri, maxDim = 256, maxBytes = 42_000)
}

fun decodeBase64ImageBitmap(raw: String): ImageBitmap? {
    if (raw.isBlank()) return null
    DecodedImageCache.get(raw)?.let { return it }
    val cleanBase64 = if (raw.startsWith("data:image")) {
        raw.substringAfter("base64,", "")
    } else {
        raw
    }
    if (cleanBase64.isBlank()) return null
    return runCatching {
        val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
        bitmap.asImageBitmap().also { DecodedImageCache.put(raw, it) }
    }.getOrNull()
}

fun decodeBase64Bitmap(base64: String): Bitmap? {
    if (base64.isBlank()) return null
    val cleanBase64 = if (base64.startsWith("data:image")) {
        base64.substringAfter("base64,", "")
    } else {
        base64
    }
    return runCatching {
        val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}
