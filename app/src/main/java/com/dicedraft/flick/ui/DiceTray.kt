package com.dicedraft.flick.ui

import com.dicedraft.flick.engine.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.dicedraft.flick.engine.Faces
import com.dicedraft.flick.config.DiceConfig
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette

/**
 * Tray position for one die. It tumbles in on a new roll and springs home
 * from [returnFrom] after a rejected drop.
 */
@Composable
private fun TraySpot(
    die: Die,
    rollKey: Any,
    /** Root coordinates. */
    returnFrom: Offset?,
    animateOnEnter: Boolean,
    onReturned: () -> Unit,
    content: @Composable (Die) -> Unit,
) {
    val tumble = remember { Animatable(0f) }
    val home = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var entered by remember { mutableStateOf(false) }
    var center by remember { mutableStateOf<Offset?>(null) }
    LaunchedEffect(rollKey) {
        // A die pulled back out of a slot reappears without tumbling.
        val roll = entered || animateOnEnter
        entered = true
        if (roll) {
            tumble.snapTo(1f)
            tumble.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
        }
    }
    LaunchedEffect(returnFrom) {
        if (returnFrom != null) {
            home.snapTo(returnFrom - (center ?: returnFrom))
            home.animateTo(Offset.Zero, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
            onReturned()
        }
    }
    Box(
        Modifier
            .onGloballyPositioned { center = it.boundsInRoot().center }
            .graphicsLayer {
            val t = tumble.value
            translationX = home.value.x
            translationY = home.value.y - t * 90f
            rotationZ = t * (if (die.id % 2 == 0) 360f else -360f) + (die.id * 7 % 17 - 8)
        },
    ) {
        // Faces flash past while the die is tumbling.
        val t = tumble.value
        content(if (t > 0.12f) die.copy(face = 1 + ((t * 23).toInt() + die.id) % 6) else die)
    }
}

@Composable
fun DiceTray(
    game: GameState,
    bounce: Pair<Int, Offset>?,
    onBounceDone: () -> Unit,
    onReroll: () -> Unit,
    onEndTurn: () -> Unit,
    /** The selected tray die, if any. */
    selected: Die?,
    onFlip: () -> Unit,
    die: @Composable (Die, Dp) -> Unit,
    modifier: Modifier,
    /** Knucklebones' place, above the buttons. */
    bone: @Composable () -> Unit = {},
) {
    val drafting = game.phase == Phase.DRAFTING
    Column(
        modifier
            .padding(8.dp)
            .clip(PixelShape(5.dp))
            .drawBehind { trayArt() }
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (game.phase != Phase.TELEGRAPH) {
                BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val cell = minOf(64.dp, (maxWidth - 6.dp * (game.dice.size - 1)) / game.dice.size)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    game.dice.forEach { d ->
                        // Empty cells keep the others still when a die leaves.
                        Box(Modifier.size(cell)) {
                            if (d.slot == null) {
                                key(d.id) {
                                    if (d.stolen) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Box(Modifier.alpha(0.3f)) { die(d, cell) }
                                            Text(
                                                tr("STOLEN"), fontSize = 10.sp,
                                                fontWeight = FontWeight.Black, color = Palette.gold,
                                            )
                                        }
                                    } else TraySpot(
                                        die = d,
                                        rollKey = listOf(game.fightIndex, game.turn, game.rerollsLeft),
                                        returnFrom = bounce?.takeIf { it.first == d.id }?.second,
                                        animateOnEnter = game.phase == Phase.ROLLING,
                                        onReturned = onBounceDone,
                                    ) { die(it, cell) }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
        val canFlip = selected != null && game.flips > 0
        val hint = when {
            !drafting -> null
            selected != null ->
                "${tr(selected.type.name)}: ${DiceConfig.description(selected.type, selected.upgraded)}"
            else -> null
        }
        if (hint != null) {
            Text(
                hint, fontSize = 11.sp, lineHeight = 13.sp, color = Palette.parchment.copy(alpha = 0.85f),
                textAlign = TextAlign.Center, maxLines = 2,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        if (drafting && hint == null) Box(Modifier.padding(bottom = 6.dp)) { bone() }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TrayButton(
                Glyph.REROLL, tr("REROLL"), tr("%s left", game.rerollsLeft), Palette.gold,
                enabled = drafting && game.rerollsLeft > 0 &&
                    game.dice.any { it.slot == null && !it.stolen && it.type != DieType.BONE },
                onClick = onReroll, modifier = Modifier.weight(1f),
            )
            TrayButton(
                Glyph.FLIP,
                // Say what the flip would do before it is spent.
                if (canFlip) "${selected!!.value} → ${selected.value - selected.face + Faces.turned(selected).face}" else tr("FLIP"),
                tr("%s left", game.flips), Palette.charge,
                enabled = drafting && canFlip,
                onClick = onFlip, modifier = Modifier.weight(1f),
            )
            TrayButton(
                Glyph.SWORD, tr("END TURN"), null, Palette.parchment,
                enabled = drafting, onClick = onEndTurn, modifier = Modifier.weight(1.4f),
            )
        }
    }
}

/** A raised tabletop-style button. */
@Composable
private fun TrayButton(
    glyph: Glyph, label: String, sub: String?, color: Color,
    enabled: Boolean, onClick: () -> Unit, modifier: Modifier,
) {
    val face = if (enabled) color else Color(0xFF5E4A4C)
    val ink = if (enabled) Palette.night else Color(0xFFB9A8A8)
    val shape = PixelShape()
    Box(
        modifier
            .height(52.dp)
            .background(lerp(face, Color.Black, 0.45f), shape)
            .padding(bottom = 4.dp)
            .background(face, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            GlyphIcon(glyph, ink, 16.dp)
            Column {
                Text(label, fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.Black, color = ink, maxLines = 1)
                if (sub != null) {
                    Text(sub, fontSize = 10.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
                }
            }
        }
    }
}

/** Wooden frame with brass corners around speckled red felt. */
private fun DrawScope.trayArt() {
    val u = 3.dp.toPx()
    fun block(color: Color, x: Float, y: Float, w: Float, h: Float) = drawRect(color, Offset(x, y), Size(w, h))
    val w = size.width
    val h = size.height
    block(Color(0xFF3D2416), 0f, 0f, w, h)
    block(Palette.wood, u, u, w - 2 * u, h - 2 * u)
    block(Color(0xFFA8743F), u, u, w - 2 * u, u)
    block(Color(0xFF5A3720), 3 * u, 3 * u, w - 6 * u, h - 6 * u)
    block(Palette.felt, 4 * u, 4 * u, w - 8 * u, h - 8 * u)
    block(Color(0x55000000), 4 * u, 4 * u, w - 8 * u, u)
    // Fixed scatter, so the felt does not shimmer between frames.
    for (i in 0 until 260) {
        val x = 4 * u + (i * 73 % 101) / 101f * (w - 9 * u)
        val y = 5 * u + (i * 37 % 263) / 263f * (h - 10 * u)
        block(if (i % 2 == 0) Color(0xFF8C2830) else Color(0xFF681920), x, y, u, u)
    }
    for (x in listOf(u, w - 5 * u)) for (y in listOf(u, h - 5 * u)) {
        block(Palette.gold, x, y, 4 * u, 4 * u)
        block(Color(0xFF8A6418), x + u * 1.5f, y + u * 1.5f, u, u)
    }
}
