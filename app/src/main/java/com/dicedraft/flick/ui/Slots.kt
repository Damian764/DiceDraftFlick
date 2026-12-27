package com.dicedraft.flick.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.engine.Preview
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette

private fun caption(
    slot: SlotType, game: GameState, shown: Preview, charge: Int, highlighted: Boolean,
): String = when (slot) {
    SlotType.ATTACK -> if (shown.attack > 0) "+${shown.attack} ATK" else "DAMAGE"
    SlotType.GUARD -> when {
        shown.parry -> "PARRY!"
        shown.guard > 0 -> "+${shown.guard} SHIELD"
        else -> "SHIELD"
    }
    SlotType.EVADE -> if (game.diceIn(slot).isNotEmpty() || highlighted || shown.dodgeChance > 0) {
        "${shown.dodgeChance}% DODGE"
    } else {
        "CHANCE"
    }
    SlotType.CHARGE -> "$charge/${Rules.CHARGE_MAX}"
}

@Composable
fun ActionSlot(
    slot: SlotType,
    game: GameState,
    /** Current draft, or the draft including the die being dragged. */
    shown: Preview,
    highlighted: Boolean,
    /** Meter value to display, including any dice drafted into it. */
    charge: Int,
    drag: DragState,
    onClick: () -> Unit,
    die: @Composable (Die) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locked = game.lockedSlot == slot
    val color = if (locked) Palette.stone else Palette.slot(slot)
    val scale by animateFloatAsState(if (highlighted) 1.08f else 1f, label = "magnet")
    Column(
        modifier
            .onGloballyPositioned { drag.slotBounds[slot] = it.boundsInRoot() }
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .drawBehind {
                val radius = CornerRadius(12.dp.toPx())
                drawRoundRect(color.copy(alpha = if (highlighted) 0.55f else 0.22f), cornerRadius = radius)
                val dashes = if (slot == SlotType.EVADE)
                    PathEffect.dashPathEffect(floatArrayOf(14f, 10f)) else null
                // A wide faint stroke under a thin solid one reads as a glow.
                drawRoundRect(color.copy(alpha = 0.25f), cornerRadius = radius, style = Stroke(7.dp.toPx()))
                drawRoundRect(color, cornerRadius = radius, style = Stroke(2.dp.toPx(), pathEffect = dashes))
            }
            .clickable(onClickLabel = "Place selected die in ${slot.title}", onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            slot.title,
            fontSize = 11.sp, fontWeight = FontWeight.Black, color = color, maxLines = 1,
        )
        if (locked) {
            Text("🔒", fontSize = 24.sp)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                game.diceIn(slot).forEach { die(it) }
            }
        }
        if (slot == SlotType.CHARGE) {
            Box(Modifier.fillMaxWidth(0.85f).height(5.dp).background(Palette.night)) {
                val f = (charge.toFloat() / Rules.CHARGE_MAX).coerceAtMost(1f)
                Box(Modifier.fillMaxHeight().fillMaxWidth(f).background(Palette.charge))
            }
        }
        Text(
            if (locked) "HEXED" else caption(slot, game, shown, charge, highlighted),
            fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold,
            color = Palette.parchment, textAlign = TextAlign.Center, maxLines = 1,
        )
    }
}
