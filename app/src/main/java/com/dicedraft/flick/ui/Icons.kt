package com.dicedraft.flick.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/** 10 x 10 pixel icons. */
enum class Glyph(vararg val rows: String) {
    SWORD(
        ".......###", "......####", ".....####.", "....####..", ".#.####...",
        ".#####....", "..###.....", ".#####....", "###.##....", "##........",
    ),
    SHIELD(
        "##########", "##########", "##########", "##########", "##########",
        ".########.", ".########.", "..######..", "...####...", "....##....",
    ),
    DODGE(
        "......#...", "......##..", "########..", "......##..", "..........",
        "..#...####", ".##.......", "########..", ".##.......", "..#.......",
    ),
    BOLT(
        ".....####.", "....####..", "...####...", "..####....", ".########.",
        "....####..", "...####...", "...###....", "..##......", "..#.......",
    ),
    HOURGLASS(
        "##########", ".#......#.", ".##....##.", "..##..##..", "...####...",
        "...####...", "..##..##..", ".##.##.##.", ".#.####.#.", "##########",
    ),
    BROKEN_SHIELD(
        "####..####", "###..#####", "####..####", "#####..###", "####..####",
        ".##..####.", ".###..###.", "..###.##..", "...##.#...", "....#.....",
    ),
    REROLL(
        "...####..#", "..######.#", ".##....###", "##....####", "##........",
        "##......##", "##......##", ".##....##.", "..######..", "...####...",
    ),
    FLIP(
        "......#...", "......##..", "#########.", "......##..", "......#...",
        "...#......", "..##......", ".#########", "..##......", "...#......",
    ),
}

@Composable
fun GlyphIcon(glyph: Glyph, color: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 10f
        glyph.rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, c ->
                // Slight overlap hides seams between pixels.
                if (c == '#') drawRect(color, Offset(x * u, y * u), Size(u + 0.5f, u + 0.5f))
            }
        }
    }
}
