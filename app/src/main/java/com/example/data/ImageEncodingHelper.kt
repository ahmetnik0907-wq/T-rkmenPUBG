package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val DATA_URI_PREFIX = "data:image/jpeg;base64,"
private const val MAX_IMAGE_DIMENSION_PX = 760
private const val MAX_BASE64_LENGTH = 165_000

suspend fun encodePickedImageToDataUri(
    context: Context,
    uri: Uri,
): String? = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

        var sampleSize = 1
        val maxSide = max(bounds.outWidth, bounds.outHeight)
        while (maxSide / sampleSize > MAX_IMAGE_DIMENSION_PX * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@runCatching null

        val scaledBitmap = scaleDownBitmap(rawBitmap, MAX_IMAGE_DIMENSION_PX)
        if (scaledBitmap !== rawBitmap) {
            rawBitmap.recycle()
        }

        val compressedBytes = compressToBudget(scaledBitmap)
        scaledBitmap.recycle()

        val base64 = Base64.encodeToString(compressedBytes, Base64.NO_WRAP)
        val dataUri = DATA_URI_PREFIX + base64
        if (dataUri.length <= MAX_BASE64_LENGTH) dataUri else null
    }.getOrNull()
}

private fun scaleDownBitmap(source: Bitmap, maxDim: Int): Bitmap {
    val width = source.width
    val height = source.height
    if (width <= maxDim && height <= maxDim) return source

    val ratio = maxDim.toFloat() / max(width, height).toFloat()
    val targetW = (width * ratio).roundToInt().coerceAtLeast(1)
    val targetH = (height * ratio).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, targetW, targetH, true)
}

private fun compressToBudget(bitmap: Bitmap): ByteArray {
    var quality = 70
    var bytes = ByteArray(0)
    while (quality >= 30) {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        bytes = out.toByteArray()
        // Base64 expands by ~1.37x
        if (bytes.size * 4 / 3 < MAX_BASE64_LENGTH - 64) {
            return bytes
        }
        quality -= 15
    }
    return bytes
}

fun decodeDataUriToImageBitmap(dataUri: String): ImageBitmap? = runCatching {
    val payload = dataUri.removePrefix(DATA_URI_PREFIX)
    val bytes = Base64.decode(payload, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()
