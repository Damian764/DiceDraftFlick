package com.dicedraft.flick.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.model.Die
import com.dicedraft.flick.ui.theme.Palette

private val PIPS: Map<Int, List<Pair<Int, Int>>> = mapOf(
    1 to listOf(1 to 1),
    2 to listOf(0 to 0, 2 to 2),
    3 to listOf(0 to 0, 1 to 1, 2 to 2),
    4 to listOf(0 to 0, 2 to 0, 0 to 2, 2 to 2),
    5 to listOf(0 to 0, 2 to 0, 1 to 1, 0 to 2, 2 to 2),
    6 to listOf(0 to 0, 2 to 0, 0 to 1, 2 to 1, 0 to 2, 2 to 2),
)

/** A chunky die: darker side edge below, lit top face, pips. */
@Composable
fun DieFace(die: Die, size: Dp, modifier: Modifier = Modifier, selected: Boolean = false) {
    val body = Palette.die(die.type)
    Box(modifier.size(size), contentAlignment = Alignment.TopEnd) {
        Canvas(Modifier.size(size)) {
            val w = this.size.width
            val depth = w * 0.12f
            val face = Size(w - depth / 2, w - depth)
            val radius = CornerRadius(w * 0.2f)
            drawRoundRect(Color.Black.copy(alpha = 0.35f), Offset(depth / 2, depth), face, radius)
            drawRoundRect(lerp(body, Color.Black, 0.4f), Offset(0f, depth), face, radius)
            drawRoundRect(body, Offset.Zero, face, radius)
            drawRoundRect(
                Color.White.copy(alpha = 0.35f), Offset(w * 0.06f, w * 0.05f),
                Size(face.width - w * 0.12f, face.height * 0.3f), CornerRadius(w * 0.14f),
            )
            PIPS[die.face]?.forEach { (x, y) ->
                drawCircle(
                    Color(0xFF1B1B1F), w * 0.085f,
                    Offset(face.width * (0.24f + 0.26f * x), face.height * (0.24f + 0.26f * y)),
                )
            }
            if (selected || die.hexed) {
                drawRoundRect(
                    if (selected) Palette.gold else Palette.charge,
                    Offset.Zero, face, radius, style = Stroke(w * 0.08f),
                )
            }
        }
        if (die.bonus > 0) {
            Text("+${die.bonus}", color = Palette.blood, fontSize = 13.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.size(width = 20.dp, height = 18.dp))
        }
    }
}
