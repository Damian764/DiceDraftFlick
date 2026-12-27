package com.dicedraft.flick.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import com.dicedraft.flick.model.EnemyId
import com.dicedraft.flick.ui.theme.Palette

/** All art is drawn in code, so the project needs no image assets. */
@Composable
fun DungeonBackdrop(modifier: Modifier) {
    val flicker by rememberInfiniteTransition(label = "torch").animateFloat(
        initialValue = 0.8f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "flicker",
    )
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Palette.stoneDark)
        val brickW = w / 6f
        val brickH = brickW * 0.5f
        var row = 0
        var y = 0f
        while (y < h) {
            var x = if (row % 2 == 0) 0f else -brickW / 2
            while (x < w) {
                drawRoundRect(
                    Palette.stone.copy(alpha = if ((row + (x / brickW).toInt()) % 3 == 0) 0.55f else 0.4f),
                    Offset(x + 2f, y + 2f), Size(brickW - 4f, brickH - 4f), CornerRadius(5f),
                )
                x += brickW
            }
            y += brickH
            row++
        }
        listOf(w * 0.08f, w * 0.92f).forEach { tx ->
            val flame = Offset(tx, h * 0.4f)
            val glow = w * 0.3f * flicker
            drawCircle(
                Brush.radialGradient(listOf(Color(0x66FF9A2E), Color.Transparent), flame, glow),
                glow, flame,
            )
            drawLine(Palette.wood, flame, flame + Offset(0f, h * 0.18f), w * 0.02f, StrokeCap.Round)
            drawCircle(Color(0xFFFF8A1F), w * 0.022f * flicker, flame)
            drawCircle(Color(0xFFFFE08A), w * 0.012f * flicker, flame)
        }
        // Flagstone floor in rough perspective.
        val floor = h * 0.74f
        drawRect(Color(0xFF34302C), Offset(0f, floor), Size(w, h - floor))
        for (i in -4..4) {
            drawLine(Color(0x66000000), Offset(w / 2 + i * w * 0.11f, floor), Offset(w / 2 + i * w * 0.26f, h), 2f)
        }
        for (f in listOf(0f, 0.3f, 0.68f)) {
            val y = floor + (h - floor) * f
            drawLine(Color(0x66000000), Offset(0f, y), Offset(w, y), 2f)
        }
        drawRect(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent, Color(0x66000000))))
    }
}

@Composable
fun EnemyArt(id: EnemyId, modifier: Modifier) {
    Canvas(modifier) {
        // Drawn on a 100x100 grid, centred.
        val u = minOf(size.width, size.height) / 100f
        translate((size.width - 100 * u) / 2, size.height - 100 * u) {
            drawOval(Color(0x77000000), Offset(18 * u, 90 * u), Size(64 * u, 10 * u))
            when (id) {
                EnemyId.GOBLIN -> goblin(u)
                EnemyId.THORNBACK -> golem(u)
                EnemyId.JINX -> weaver(u)
                EnemyId.WARDEN -> warden(u)
                EnemyId.CUTPURSE -> cutpurse(u)
                EnemyId.OOZE -> ooze(u)
                EnemyId.GARGOYLE -> gargoyle(u)
            }
        }
    }
}

private fun DrawScope.box(u: Float, c: Color, x: Int, y: Int, w: Int, h: Int, r: Int = 4) =
    drawRoundRect(c, Offset(x * u, y * u), Size(w * u, h * u), CornerRadius(r * u))

private fun DrawScope.dot(u: Float, c: Color, x: Int, y: Int, r: Int) =
    drawCircle(c, r * u, Offset(x * u, y * u))

private fun DrawScope.triangle(u: Float, c: Color, vararg p: Int) {
    drawPath(
        Path().apply {
            moveTo(p[0] * u, p[1] * u)
            lineTo(p[2] * u, p[3] * u)
            lineTo(p[4] * u, p[5] * u)
            close()
        },
        c,
    )
}

private fun DrawScope.goblin(u: Float) {
    val skin = Color(0xFF7BAA3C)
    box(u, Color(0xFF6B4226), 34, 52, 32, 30, 8)
    box(u, skin, 36, 78, 10, 18)
    box(u, skin, 54, 78, 10, 18)
    triangle(u, skin, 34, 30, 8, 22, 32, 46)
    triangle(u, skin, 66, 30, 92, 22, 68, 46)
    dot(u, skin, 50, 38, 20)
    dot(u, Color(0xFFFFD83A), 42, 34, 4)
    dot(u, Color(0xFFFFD83A), 58, 34, 4)
    box(u, Color(0xFF20240F), 40, 46, 20, 4, 2)
    triangle(u, Color(0xFFD8DCE2), 70, 66, 92, 36, 78, 68)
}

private fun DrawScope.golem(u: Float) {
    val rock = Color(0xFF8A8577)
    val moss = Color(0xFF5E8C3A)
    box(u, rock, 22, 36, 56, 44, 12)
    box(u, rock, 6, 42, 20, 42, 9)
    box(u, rock, 74, 42, 20, 42, 9)
    box(u, rock, 30, 76, 16, 20, 5)
    box(u, rock, 54, 76, 16, 20, 5)
    box(u, rock, 36, 18, 28, 28, 9)
    box(u, moss, 22, 36, 18, 8)
    box(u, moss, 62, 36, 16, 8)
    val crystal = Color(0xFFD9ECF2)
    triangle(u, crystal, 44, 20, 50, 2, 56, 20)
    triangle(u, crystal, 24, 38, 18, 20, 34, 36)
    triangle(u, crystal, 66, 36, 82, 20, 76, 38)
    dot(u, Color.White, 43, 30, 3)
    dot(u, Color.White, 57, 30, 3)
}

private fun DrawScope.weaver(u: Float) {
    val robe = Color(0xFF5B2A86)
    triangle(u, robe, 50, 26, 18, 96, 82, 96)
    dot(u, Color(0xFFCBB7D9), 50, 36, 14)
    triangle(u, Color(0xFF3A1760), 50, 0, 28, 32, 72, 32)
    box(u, Color(0xFF3A1760), 22, 28, 56, 7)
    dot(u, Color(0xFF3CF2B0), 45, 39, 3)
    dot(u, Color(0xFF3CF2B0), 55, 39, 3)
    dot(u, Color(0x553CF2B0), 84, 50, 12)
    dot(u, Color(0xFF3CF2B0), 84, 50, 6)
}

private fun DrawScope.warden(u: Float) {
    val iron = Color(0xFF6D7683)
    val dark = Color(0xFF3C424C)
    box(u, Color(0xFF7A1F26), 24, 34, 52, 58, 6)
    box(u, iron, 28, 34, 44, 42, 8)
    dot(u, dark, 26, 40, 12)
    dot(u, dark, 74, 40, 12)
    box(u, dark, 32, 74, 14, 22)
    box(u, dark, 54, 74, 14, 22)
    box(u, iron, 37, 10, 26, 28, 7)
    triangle(u, dark, 37, 16, 24, 0, 46, 10)
    triangle(u, dark, 63, 16, 76, 0, 54, 10)
    box(u, Color(0xFFFF4A2E), 41, 22, 18, 4, 1)
    box(u, Palette.wood, 84, 20, 5, 70, 2)
    triangle(u, Color(0xFFCDD3DB), 86, 18, 100, 8, 100, 46)
}

private fun DrawScope.cutpurse(u: Float) {
    val cloak = Color(0xFF3E5C50)
    triangle(u, cloak, 50, 24, 22, 92, 78, 92)
    box(u, Color(0xFF2A2F33), 36, 78, 10, 18)
    box(u, Color(0xFF2A2F33), 54, 78, 10, 18)
    dot(u, cloak, 50, 34, 19)
    box(u, Color(0xFFE0B48C), 38, 30, 24, 18, 8)
    box(u, Color(0xFF20242A), 37, 32, 26, 7, 3)
    dot(u, Color.White, 44, 35, 2)
    dot(u, Color.White, 56, 35, 2)
    dot(u, Color(0xFF8A5A2B), 76, 70, 11)
    dot(u, Palette.gold, 76, 66, 3)
    triangle(u, Color(0xFFD8DCE2), 24, 66, 8, 44, 30, 62)
}

private fun DrawScope.ooze(u: Float) {
    val slime = Color(0xFF58B884)
    drawOval(slime, Offset(14 * u, 40 * u), Size(72 * u, 56 * u))
    dot(u, slime, 34, 48, 16)
    dot(u, slime, 66, 54, 14)
    dot(u, Color(0x66FFFFFF), 34, 46, 6)
    dot(u, Color(0xFFEDE6D0), 62, 72, 9)
    dot(u, Color(0xFF1F3B2C), 59, 71, 2)
    dot(u, Color(0xFF1F3B2C), 65, 71, 2)
    dot(u, Color(0xFF10261B), 40, 62, 5)
    dot(u, Color(0xFF10261B), 56, 56, 5)
}

private fun DrawScope.gargoyle(u: Float) {
    val stone = Color(0xFF7D7A8C)
    val dark = Color(0xFF55536A)
    triangle(u, dark, 40, 46, 2, 14, 14, 70)
    triangle(u, dark, 60, 46, 98, 14, 86, 70)
    box(u, stone, 32, 42, 36, 40, 12)
    box(u, stone, 30, 76, 14, 20)
    box(u, stone, 56, 76, 14, 20)
    dot(u, stone, 50, 32, 17)
    triangle(u, dark, 36, 24, 28, 6, 46, 18)
    triangle(u, dark, 64, 24, 72, 6, 54, 18)
    dot(u, Color(0xFFFF9B3D), 43, 31, 4)
    dot(u, Color(0xFFFF9B3D), 57, 31, 4)
}

@Composable
fun HeroArt(modifier: Modifier) {
    Canvas(modifier) {
        val u = minOf(size.width, size.height) / 100f
        val steel = Color(0xFF9DAABA)
        box(u, Color(0xFF2F5C8F), 30, 54, 36, 30, 8)
        box(u, steel, 34, 82, 11, 16)
        box(u, steel, 52, 82, 11, 16)
        dot(u, steel, 48, 32, 24)
        box(u, Color(0xFFF0C8A0), 36, 30, 24, 18, 7)
        dot(u, Palette.night, 43, 38, 3)
        dot(u, Palette.night, 54, 38, 3)
        box(u, Palette.blood, 44, 2, 8, 12)
        dot(u, Palette.wood, 26, 66, 16)
        dot(u, steel, 26, 66, 6)
        triangle(u, Color(0xFFE9EEF5), 66, 66, 96, 24, 76, 70)
        box(u, Palette.gold, 62, 66, 18, 6, 2)
    }
}
