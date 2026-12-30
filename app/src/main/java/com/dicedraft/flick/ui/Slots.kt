package com.dicedraft.flick.ui

import com.dicedraft.flick.engine.tr
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawOutline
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
import com.dicedraft.flick.engine.Combat
import com.dicedraft.flick.engine.Preview
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette

/** Short name of the bonus a two-dice combo gives in this slot. */
private fun comboLabel(slot: SlotType, combo: Combo): String? = when (slot) {
    SlotType.ATTACK -> if (combo == Combo.PAIR) tr("PIERCE") else tr("RUN +%s", Rules.ATTACK_RUN_BONUS)
    SlotType.GUARD -> if (combo == Combo.PAIR) tr("HEAL %s", Rules.GUARD_PAIR_HEAL) else tr("+1 FLIP")
    SlotType.EVADE -> if (combo == Combo.PAIR) "+${Rules.EVADE_PAIR_BONUS}%" else null
    SlotType.CHARGE ->
        "+" + if (combo == Combo.PAIR) Rules.CHARGE_PAIR_BONUS else Rules.CHARGE_RUN_BONUS
}

@Composable
fun ActionSlot(
    slot: SlotType,
    game: GameState,
    /** Current draft, or the draft including the die being dragged. */
    shown: Preview,
    highlighted: Boolean,
    /** The selected die can be placed here. */
    inviting: Boolean,
    /** Meter value to display, including any dice drafted into it. */
    charge: Int,
    drag: DragState,
    onClick: () -> Unit,
    die: @Composable (Die) -> Unit,
    /** Combo formed by the dice shown, including one being dragged in. */
    combo: Combo?,
    /** What this slot would read with the selected die in it. */
    projected: String? = null,
    /** This slot's dice are resolving right now. */
    firing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val locked = game.lockedSlot == slot
    val useless = slot == SlotType.EVADE && !Combat.canDodge(game)
    val color = if (locked || useless) Palette.stone else Palette.slot(slot)
    val scale by animateFloatAsState(if (firing) 1.14f else if (highlighted) 1.08f else 1f, label = "magnet")
    val dice = game.diceIn(slot)
    val glyph = when (slot) {
        SlotType.ATTACK -> Glyph.SWORD
        SlotType.GUARD -> Glyph.SHIELD
        SlotType.EVADE -> Glyph.DODGE
        SlotType.CHARGE -> Glyph.BOLT
    }
    // The one number that matters for this slot.
    val value = when {
        locked || useless -> ""
        slot == SlotType.ATTACK -> shown.attack.takeIf { it > 0 }?.toString()
        slot == SlotType.GUARD -> shown.guard.takeIf { it > 0 }?.toString()
        slot == SlotType.EVADE -> "${shown.dodgeChance}%".takeIf { dice.isNotEmpty() || highlighted }
        else -> "$charge"
    } ?: "–"
    val note = when {
        locked -> tr("HEXED")
        useless -> tr("NO DODGE")
        combo != null && comboLabel(slot, combo) != null -> comboLabel(slot, combo)!!
        slot == SlotType.GUARD && shown.parry -> tr("PARRY!")
        slot == SlotType.CHARGE -> tr("OF %s", Rules.CHARGE_MAX)
        else -> null
    }
    Column(
        modifier
            .onGloballyPositioned { drag.slotBounds[slot] = it.boundsInRoot() }
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .drawBehind {
                val outline = PixelShape(4.dp).createOutline(size, layoutDirection, this)
                val strength = if (firing) 1f else if (highlighted) 0.75f else if (inviting) 0.5f else 0.28f
                drawOutline(outline, Palette.night)
                // Three flat bands instead of a smooth gradient.
                drawOutline(outline, color.copy(alpha = strength * 0.3f))
                drawRect(
                    color.copy(alpha = strength * 0.35f), Offset(4.dp.toPx(), 4.dp.toPx()),
                    Size(size.width - 8.dp.toPx(), size.height * 0.34f),
                )
                drawRect(
                    color.copy(alpha = strength * 0.2f), Offset(4.dp.toPx(), 4.dp.toPx() + size.height * 0.34f),
                    Size(size.width - 8.dp.toPx(), size.height * 0.16f),
                )
                val dashes = if (slot == SlotType.EVADE)
                    PathEffect.dashPathEffect(floatArrayOf(14f, 10f)) else null
                val glow = if (firing) 16.dp else if (highlighted || inviting) 10.dp else 6.dp
                drawOutline(outline, color.copy(alpha = 0.25f), style = Stroke(glow.toPx()))
                drawOutline(outline, color, style = Stroke(3.dp.toPx(), pathEffect = dashes))
            }
            .clickable(onClickLabel = "Place selected die in ${slot.title}", onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphIcon(glyph, color, 11.dp)
            Text(
                " ${tr(slot.title)}", fontSize = 11.sp, lineHeight = 13.sp,
                fontWeight = FontWeight.Black, color = color, maxLines = 1,
            )
        }
        Text(
            projected?.let { "→$it" } ?: value,
            fontSize = 22.sp, lineHeight = 24.sp, fontWeight = FontWeight.Black,
            color = if (projected != null) Palette.gold else Palette.parchment, maxLines = 1,
        )
        // Sockets show how many dice fit.
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(Combat.capacity(game, slot)) { i ->
                Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    val d = dice.getOrNull(i)
                    if (d != null) {
                        die(d)
                    } else {
                        Box(
                            Modifier.size(32.dp).border(
                                1.5.dp, color.copy(alpha = 0.45f), PixelShape(),
                            ),
                        )
                    }
                }
            }
        }
        if (note != null) {
            Text(
                note, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Black,
                color = Palette.night, textAlign = TextAlign.Center, maxLines = 1,
                modifier = Modifier.background(color, PixelShape(1.5.dp)).padding(horizontal = 4.dp),
            )
        } else {
            Spacer(Modifier.height(12.dp))
        }
    }
}
