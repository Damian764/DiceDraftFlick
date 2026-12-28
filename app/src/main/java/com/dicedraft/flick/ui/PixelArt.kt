package com.dicedraft.flick.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** A rectangle with stair-stepped corners, the pixel version of rounding. */
class PixelShape(private val step: Dp = 3.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val s = with(density) { step.toPx() }.coerceAtMost(size.minDimension / 4)
        val w = size.width
        val h = size.height
        val points = listOf(
            2 * s to 0f, w - 2 * s to 0f, w - 2 * s to s, w - s to s, w - s to 2 * s, w to 2 * s,
            w to h - 2 * s, w - s to h - 2 * s, w - s to h - s, w - 2 * s to h - s, w - 2 * s to h,
            2 * s to h, 2 * s to h - s, s to h - s, s to h - 2 * s, 0f to h - 2 * s,
            0f to 2 * s, s to 2 * s, s to s, 2 * s to s,
        )
        val path = Path()
        path.moveTo(points[0].first, points[0].second)
        points.drop(1).forEach { path.lineTo(it.first, it.second) }
        path.close()
        return Outline.Generic(path)
    }
}

private fun bitmapOf(rows: List<String>): ImageBitmap {
    val width = rows.first().length
    val pixels = IntArray(width * rows.size) { i -> SPRITE_PALETTE[rows[i / width][i % width]] ?: 0 }
    return Bitmap.createBitmap(pixels, width, rows.size, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/**
 * Draws a sprite at a whole-number scale so the pixels stay square.
 * [bob] lifts it by that many sprite pixels.
 */
@Composable
fun PixelSprite(rows: List<String>, modifier: Modifier, bob: () -> Int = { 0 }, tint: Color? = null) {
    val image = remember(rows) { bitmapOf(rows) }
    Canvas(modifier) {
        val fit = minOf(size.width / image.width, size.height / image.height)
        val scale = fit.toInt().coerceAtLeast(1)
        val w = image.width * scale
        val h = image.height * scale
        drawImage(
            image,
            dstOffset = IntOffset(((size.width - w) / 2).toInt(), (size.height - h).toInt() - bob() * scale),
            dstSize = IntSize(w, h),
            filterQuality = FilterQuality.None,
            colorFilter = tint?.let { ColorFilter.tint(it) },
        )
    }
}
