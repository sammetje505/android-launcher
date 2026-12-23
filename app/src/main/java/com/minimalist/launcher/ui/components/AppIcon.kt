package com.minimalist.launcher.ui.components

import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val iconCache = LruCache<String, ImageBitmap>(160)

/**
 * Loads an app icon reduced to a minimalist monochrome (black/white/gray) image.
 * Adaptive icons are rendered from their foreground/monochrome layer when possible so
 * the colored background is dropped and the wallpaper can show through.
 */
fun loadAppIcon(context: Context, packageName: String): ImageBitmap? {
    iconCache.get(packageName)?.let { return it }
    return runCatching {
        val pm = context.packageManager
        val drawable = pm.getApplicationIcon(packageName)
        val adaptive = drawable as? AdaptiveIconDrawable
        val monochromeLayer: Drawable? = if (adaptive != null && Build.VERSION.SDK_INT >= 33) {
            adaptive.monochrome
        } else {
            null
        }
        val foregroundLayer: Drawable? = adaptive?.foreground
        val bitmap: ImageBitmap? = when {
            monochromeLayer != null -> monochromeLayer.toMonochromeBitmap(112)
            foregroundLayer != null -> foregroundLayer.toMonochromeBitmap(112)
            else -> drawable.toMonochromeBitmap(112)
        }
        if (bitmap != null) iconCache.put(packageName, bitmap)
        bitmap
    }.getOrNull()
}

@Composable
fun AppIcon(
    packageName: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = 10.dp,
    monochrome: Boolean = true
) {
    val context = LocalContext.current
    val bitmap = remember(packageName, monochrome) {
        if (monochrome) {
            loadAppIcon(context, packageName)
        } else {
            runCatching {
                val d = context.packageManager.getApplicationIcon(packageName)
                d.toMonochromeBitmapScaled(112)
            }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius)),
            contentScale = ContentScale.Fit
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
        )
    }
}
