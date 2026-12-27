package com.dicedraft.flick.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    content: @Composable () -> Unit,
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
    ) { content() }
}

@Composable
fun DiceTray(
    game: GameState,
    bounce: Pair<Int, Offset>?,
    onBounceDone: () -> Unit,
    onReroll: () -> Unit,
    onEndTurn: () -> Unit,
    canFlip: Boolean,
    onFlip: () -> Unit,
    die: @Composable (Die) -> Unit,
    modifier: Modifier,
) {
    val drafting = game.phase == Phase.DRAFTING
    Column(
        modifier
            .padding(8.dp)
            .background(Palette.felt, RoundedCornerShape(16.dp))
            .border(8.dp, Palette.wood, RoundedCornerShape(16.dp))
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (game.phase != Phase.TELEGRAPH) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    game.dice.forEach { d ->
                        // Empty cells keep the others still when a die leaves.
                        Box(Modifier.size(56.dp)) {
                            if (d.slot == null) {
                                key(d.id) {
                                    TraySpot(
                                        die = d,
                                        rollKey = listOf(game.fightIndex, game.turn, game.rerollsLeft),
                                        returnFrom = bounce?.takeIf { it.first == d.id }?.second,
                                        animateOnEnter = game.phase == Phase.ROLLING,
                                        onReturned = onBounceDone,
                                    ) { die(d) }
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Button(
                onClick = onReroll,
                enabled = drafting && game.rerollsLeft > 0 && game.dice.any { it.slot == null },
                colors = ButtonDefaults.buttonColors(containerColor = Palette.gold),
                modifier = Modifier.height(48.dp),
            ) { Text("REROLL ${game.rerollsLeft}", fontWeight = FontWeight.Black) }
            Button(
                onClick = onFlip,
                enabled = drafting && canFlip && game.flips > 0,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.charge),
                modifier = Modifier.height(48.dp),
            ) { Text("FLIP ${game.flips}", fontWeight = FontWeight.Black) }
            Button(
                onClick = onEndTurn,
                enabled = drafting,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.parchment),
                modifier = Modifier.height(48.dp),
            ) { Text("END TURN", fontWeight = FontWeight.Black) }
        }
    }
}
