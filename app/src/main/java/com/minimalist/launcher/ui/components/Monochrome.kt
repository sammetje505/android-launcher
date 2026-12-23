package com.minimalist.launcher.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.minimalist.launcher.nativecore.NativeCore

fun Bitmap.toMonochrome(maxSize: Int? = null): Bitmap {
    val src = if (maxSize != null && (width > maxSize || height > maxSize)) {
        val ratio = width.toFloat() / height.toFloat().coerceAtLeast(1f)
        if (width >= height) {
            val w = maxSize
            val h = (maxSize / ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(this, w, h, true)
        } else {
            val w = (maxSize * ratio).toInt().coerceAtLeast(1)
            val h = maxSize
            Bitmap.createScaledBitmap(this, w, h, true)
        }
    } else {
        this
    }
    val w = src.width.coerceAtLeast(1)
    val h = src.height.coerceAtLeast(1)
    val pixels = IntArray(w * h)
    src.getPixels(pixels, 0, w, 0, 0, w, h)
    // Heavy per-pixel work is done in Rust (falls back to Kotlin if unavailable).
    val monoPixels = NativeCore.monochromePixels(pixels)
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    out.setPixels(monoPixels, 0, w, 0, 0, w, h)
    return out
}

fun Drawable.toMonochromeBitmap(size: Int = 112): ImageBitmap? {
    return runCatching {
        // Draw into a transparent bitmap so the icon shape/transparency is kept,
        // then convert the rendered result to monochrome in Rust.
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        setBounds(0, 0, size, size)
        draw(canvas)
        bitmap.toMonochrome().asImageBitmap()
    }.getOrNull()
}

fun Drawable.toMonochromeBitmapScaled(size: Int): ImageBitmap? {
    return toMonochromeBitmap(size)
}
