package com.dicedraft.flick.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

enum class Glyph { SWORD, SHIELD, DODGE, BOLT, HOURGLASS, BROKEN_SHIELD, REROLL, FLIP }

/** Small vector icons drawn on a 24x24 grid. */
@Composable
fun GlyphIcon(glyph: Glyph, color: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { glyph(glyph, color) }
}

private fun DrawScope.glyph(glyph: Glyph, color: Color) {
    val u = size.minDimension / 24f
    val line = Stroke(2.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun path(vararg p: Int, close: Boolean = false) = Path().apply {
        moveTo(p[0] * u, p[1] * u)
        for (i in 2 until p.size step 2) lineTo(p[i] * u, p[i + 1] * u)
        if (close) close()
    }
    fun arc(start: Float, sweep: Float) = drawArc(
        color, start, sweep, false, Offset(4 * u, 4 * u), Size(16 * u, 16 * u), style = line,
    )
    when (glyph) {
        Glyph.SWORD -> {
            drawPath(path(21, 3, 20, 8, 10, 18, 6, 14, 16, 4, close = true), color)
            drawPath(path(4, 12, 12, 20), color, style = line)
            drawPath(path(7, 17, 3, 21), color, style = line)
        }
        Glyph.SHIELD -> drawPath(path(12, 2, 21, 5, 19, 16, 12, 22, 5, 16, 3, 5, close = true), color)
        Glyph.BROKEN_SHIELD -> {
            drawPath(path(10, 2, 3, 5, 5, 16, 10, 21, 12, 15, 8, 11, 12, 7, close = true), color)
            drawPath(path(14, 2, 21, 5, 19, 16, 13, 22, 16, 15, 12, 11, 16, 7, close = true), color)
        }
        Glyph.DODGE -> {
            drawPath(path(3, 7, 15, 7, 11, 3), color, style = line)
            drawPath(path(7, 12, 21, 12, 17, 8), color, style = line)
            drawPath(path(3, 18, 13, 18), color, style = line)
        }
        Glyph.BOLT -> drawPath(path(14, 1, 4, 14, 11, 14, 9, 23, 20, 9, 13, 9, close = true), color)
        Glyph.HOURGLASS -> {
            drawPath(path(6, 3, 18, 3, 6, 21, 18, 21, close = true), color, style = line)
            drawPath(path(8, 20, 12, 15, 16, 20, close = true), color)
        }
        Glyph.REROLL -> {
            arc(-30f, 250f)
            drawPath(path(21, 3, 21, 10, 14, 9, close = true), color)
        }
        Glyph.FLIP -> {
            drawPath(path(4, 8, 19, 8, 15, 3), color, style = line)
            drawPath(path(20, 16, 5, 16, 9, 21), color, style = line)
        }
    }
}
