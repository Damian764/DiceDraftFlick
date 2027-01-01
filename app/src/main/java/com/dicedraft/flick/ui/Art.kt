package com.dicedraft.flick.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.dicedraft.flick.model.EnemyId
import com.dicedraft.flick.model.HeroId

private fun spriteOf(id: EnemyId) = when (id) {
    EnemyId.GOBLIN -> SPRITE_GOBLIN
    EnemyId.THORNBACK -> SPRITE_THORNBACK
    EnemyId.JINX -> SPRITE_JINX
    EnemyId.WARDEN -> SPRITE_WARDEN
    EnemyId.CUTPURSE -> SPRITE_CUTPURSE
    EnemyId.OOZE -> SPRITE_OOZE
    EnemyId.GARGOYLE -> SPRITE_GARGOYLE
    EnemyId.SKELETON -> SPRITE_SKELETON
    EnemyId.WRAITH -> SPRITE_WRAITH
    EnemyId.REVENANT -> SPRITE_REVENANT
    EnemyId.IMP -> SPRITE_IMP
    EnemyId.HOUND -> SPRITE_HOUND
    EnemyId.PRIEST -> SPRITE_PRIEST
    EnemyId.DRAKE -> SPRITE_DRAKE
    EnemyId.MIMIC -> SPRITE_MIMIC
    EnemyId.SOUL_EATER -> SPRITE_SOUL_EATER
    EnemyId.LAVA_MAW -> SPRITE_LAVA_MAW
    EnemyId.BAT -> SPRITE_BAT
    EnemyId.ICE_KNIGHT -> SPRITE_ICE_KNIGHT
    EnemyId.SALAMANDER -> SPRITE_SALAMANDER
}

/** Two-frame idle animation. */
@Composable
private fun idle(millis: Int): () -> Int {
    val t by rememberInfiniteTransition(label = "idle").animateFloat(
        initialValue = 0f, targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(millis, easing = LinearEasing)),
        label = "frame",
    )
    return { if (t < 1f) 0 else 1 }
}

@Composable
fun EnemyArt(id: EnemyId, modifier: Modifier, animate: Boolean = true, tint: Color? = null) {
    PixelSprite(spriteOf(id), modifier, if (animate) idle(1100) else ({ 0 }), tint)
}

@Composable
fun HeroArt(modifier: Modifier, hero: HeroId = HeroId.KNIGHT, animate: Boolean = true, tint: Color? = null) {
    val sprite = when (hero) {
        HeroId.KNIGHT -> SPRITE_HERO
        HeroId.ROGUE -> SPRITE_ROGUE
        HeroId.BERSERKER -> SPRITE_BERSERKER
    }
    PixelSprite(sprite, modifier, if (animate) idle(1400) else ({ 0 }), tint)
}

/** Brick wall, tiled floor and two torches, all on one chunky pixel grid. */
@Composable
fun DungeonBackdrop(modifier: Modifier, zone: Int = 0) {
    // Brick dark, brick light, brick edge, floor, floor tile.
    val stone = when (zone) {
        1 -> listOf(0xFF2F4456, 0xFF385066, 0xFF5C7E99, 0xFF24323E, 0xFF3A5566)
        2 -> listOf(0xFF4A2A28, 0xFF57312C, 0xFF7A4438, 0xFF2A1A18, 0xFF4A2C26)
        else -> listOf(0xFF33374A, 0xFF3B3F52, 0xFF4A4F66, 0xFF2E2A2C, 0xFF3F3A3A)
    }.map { Color(it) }
    val frame by rememberInfiniteTransition(label = "torch").animateFloat(
        initialValue = 0f, targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(540, easing = LinearEasing)),
        label = "flame",
    )
    Canvas(modifier) {
        val u = (size.width / 96f).toInt().coerceAtLeast(1).toFloat()
        val cols = (size.width / u).toInt() + 1
        val rows = (size.height / u).toInt() + 1
        fun px(color: Color, x: Int, y: Int, w: Int = 1, h: Int = 1) =
            drawRect(color, Offset(x * u, y * u), Size(w * u, h * u))

        px(Color(0xFF1B1D28), 0, 0, cols, rows)
        val floor = rows * 72 / 100
        // Bricks, 12 x 6, with a lit top edge.
        var row = 0
        var y = 0
        while (y < floor) {
            var x = if (row % 2 == 0) 0 else -6
            while (x < cols) {
                val odd = (row * 7 + (x + 12) / 12 * 3) % 5
                val face = if (odd == 0) stone[1] else stone[0]
                px(face, x, y, 11, 5)
                px(stone[2], x, y, 11, 1)
                if (odd == 2) px(Color(0xFF272A39), x + 3, y + 2, 2, 1)
                x += 12
            }
            y += 6
            row++
        }
        // Flagstones, getting taller towards the front.
        px(stone[3], 0, floor, cols, rows - floor)
        px(Color(0xFF55504C), 0, floor, cols, 1)
        var top = floor + 1
        var height = 3
        var band = 0
        while (top < rows) {
            var x = -(band % 2) * 8
            while (x < cols) {
                px(stone[4], x, top, 15, height - 1)
                px(Color(0xFF4D4746), x, top, 15, 1)
                x += 16
            }
            top += height
            height += 2
            band++
        }
        val f = frame.toInt()
        listOf(8, cols - 10).forEach { tx ->
            val ty = rows * 36 / 100
            // Stepped glow instead of a smooth gradient.
            listOf(14, 10, 6).forEach { r ->
                px(Color(0x14FF9A2E), tx + 1 - r, ty - r / 2, r * 2, r)
                px(Color(0x14FF9A2E), tx + 1 - r / 2, ty - r, r, r * 2)
            }
            px(Color(0xFF6B4226), tx, ty + 2, 2, 9)
            px(Color(0xFF9AA3AD), tx - 1, ty + 2, 4, 2)
            px(Color(0xFFD63A3A), tx - 1, ty - 1, 4, 3)
            px(Color(0xFFFF8A1F), tx, ty - 3 - f % 2, 2, 4)
            px(Color(0xFFFFE08A), tx, ty - 1, 2, 2)
            px(Color(0xFFFF8A1F), tx + (f - 1), ty - 5, 1, 1)
        }
        px(Color(0x66000000), 0, 0, cols, 3)
        px(Color(0x33000000), 0, 3, cols, 3)
    }
}
