package com.blisko.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import kotlin.math.min

fun decodeAvatarBitmap(data: String): ImageBitmap? {
    if (data.isEmpty()) return null
    return runCatching {
        val bytes = Base64.decode(data, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

@Suppress("unused")
fun decodeUriBitmap(context: Context, uri: Uri, maxDim: Int = 512): ImageBitmap? =
    runCatching { decodeUriBitmapRaw(context, uri, maxDim)?.asImageBitmap() }.getOrNull()

fun decodeUriBitmapRaw(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxDim || bounds.outHeight / (sample * 2) >= maxDim) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
}

fun compressAvatar(context: Context, uri: Uri): String? = runCatching {
    val src = decodeUriBitmapRaw(context, uri, 512) ?: return null
    val side = min(src.width, src.height)
    val x = (src.width - side) / 2
    val y = (src.height - side) / 2
    val cropped = if (src.width == side && src.height == side) src else Bitmap.createBitmap(src, x, y, side, side)
    val scaled = Bitmap.createScaledBitmap(cropped, 160, 160, true)
    val out = ByteArrayOutputStream()
    if (!scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)) return null
    Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}.getOrNull()
