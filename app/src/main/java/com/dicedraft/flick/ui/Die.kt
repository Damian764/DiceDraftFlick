package com.dicedraft.flick.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.model.Die
import com.dicedraft.flick.model.DieType
import com.dicedraft.flick.model.Work
import com.dicedraft.flick.ui.theme.Palette

private val PIPS: Map<Int, List<Pair<Int, Int>>> = mapOf(
    1 to listOf(1 to 1),
    2 to listOf(0 to 0, 2 to 2),
    3 to listOf(0 to 0, 1 to 1, 2 to 2),
    4 to listOf(0 to 0, 2 to 0, 0 to 2, 2 to 2),
    5 to listOf(0 to 0, 2 to 0, 1 to 1, 0 to 2, 2 to 2),
    6 to listOf(0 to 0, 2 to 0, 0 to 1, 2 to 1, 0 to 2, 2 to 2),
    // Reforged faces.
    7 to listOf(0 to 0, 2 to 0, 0 to 1, 1 to 1, 2 to 1, 0 to 2, 2 to 2),
    8 to listOf(0 to 0, 1 to 0, 2 to 0, 0 to 1, 2 to 1, 0 to 2, 1 to 2, 2 to 2),
    9 to listOf(0 to 0, 1 to 0, 2 to 0, 0 to 1, 1 to 1, 2 to 1, 0 to 2, 1 to 2, 2 to 2),
)

/** One colour per stamp, used on faces and in the lists that explain them. */
fun stampColor(work: Work) = when (work) {
    Work.REFORGE -> Color(0xFFB8B4AA)
    Work.EMBER -> Color(0xFFFF6A1F)
    Work.COIN -> Color(0xFFF2B51E)
    Work.WARD -> Color(0xFF2F7FE0)
    Work.MEND -> Color(0xFF2FA84F)
    Work.SPARK -> Color(0xFF8A45D6)
    Work.ECHO -> Color(0xFFE0409A)
}

private val MARKS = mapOf(
    DieType.HEAVY to "#### #### ....",
    DieType.SWINGY to "#..# .##. #..#",
    DieType.FROST to ".#.# ..#. .#.#",
    DieType.EMBER to ".#.. ###. ###.",
    DieType.VAMPIRE to "#..# #..# ....",
    DieType.STONE to ".##. #### ####",
    DieType.GALE to "###. ...# ###.",
    DieType.SPARK to "..## .##. ##..",
    DieType.GILDED to ".##. #..# .##.",
    DieType.PRISM to ".#.. ###. ####",
    DieType.BLADE to "...# ..#. ##..",
    DieType.HEART to "#..# #### .##.",
    DieType.BRAMBLE to "#.#. .#.# #.#.",
    DieType.CINDER to "..#. .##. .###",
    DieType.WILD to "#..# .##. #..#",
)

/** A 16 x 16 pixel die: outline, lit face, darker side below, square pips. */
@Composable
fun DieFace(die: Die, size: Dp, modifier: Modifier = Modifier, selected: Boolean = false) {
    val body = Palette.die(die.type)
    val edge = when {
        selected -> Palette.gold
        die.hexed -> Palette.charge
        // A stamped face is rimmed in the stamp's colour.
        die.stamp != null -> stampColor(die.stamp)
        else -> Color(0xFF181020)
    }
    Box(modifier.size(size), contentAlignment = Alignment.TopEnd) {
        Canvas(Modifier.size(size)) {
            val u = this.size.width / 16f
            fun px(color: Color, x: Int, y: Int, w: Int, h: Int) =
                drawRect(color, Offset(x * u, y * u), Size(w * u + 0.5f, h * u + 0.5f))
            // Outline with cut corners.
            px(edge, 1, 0, 14, 16)
            px(edge, 0, 1, 16, 14)
            px(lerp(body, Color.Black, 0.4f), 1, 12, 14, 3)
            px(body, 1, 1, 14, 11)
            px(lerp(body, Color.White, 0.6f), 2, 1, 12, 1)
            px(lerp(body, Color.White, 0.6f), 1, 2, 1, 8)
            px(lerp(body, Color.Black, 0.18f), 14, 2, 1, 9)
            // A small mark in the lower side tells special dice apart without colour.
            MARKS[die.type]?.let { mark ->
                mark.split(' ').forEachIndexed { y, row ->
                    row.forEachIndexed { x, c -> if (c == '#') px(Color(0xFF181020), 6 + x, 12 + y, 1, 1) }
                }
            }
            if (die.upgraded) {
                px(Color(0xFFF2C14E), 1, 12, 3, 3)
                px(Color.White, 2, 13, 1, 1)
            }
            val pip = if (die.type == DieType.BONE) Color(0xFFF4EBD8) else Color(0xFF181020)
            PIPS[die.face]?.forEach { (x, y) -> px(pip, 3 + 4 * x, 2 + 3 * y + y / 2, 2, 2) }
            // And carries a gem on its lower side, clear of the pips.
            die.stamp?.let { work ->
                px(Color(0xFF181020), 10, 11, 6, 5)
                px(stampColor(work), 11, 12, 4, 3)
                px(Color.White, 12, 12, 1, 1)
            }
        }
        if (die.bonus > 0) {
            Text("+${die.bonus}", color = Palette.blood, fontSize = 13.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.size(width = 20.dp, height = 18.dp))
        }
    }
}
