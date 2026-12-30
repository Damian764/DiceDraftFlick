package com.dicedraft.flick.ui

import com.dicedraft.flick.engine.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.engine.GameEngine
import com.dicedraft.flick.feedback.Sfx
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette
import kotlinx.coroutines.delay

private val BoneBlack = Color(0xFF241C2E)
private val BoneWhite = Color(0xFFE9E0C9)

/* The face he talks with, and the one that bites. # bone, r ember eye. */
private val SKULL = listOf(
    "...######...",
    "..########..",
    ".##########.",
    ".#rr####rr#.",
    ".#rr####rr#.",
    ".####..####.",
    "..########..",
    "...#.##.#...",
    "...######...",
)

/** A black die with a skull on it. [angry] turns the eyes and rim red. */
@Composable
fun BoneDie(size: Dp, modifier: Modifier = Modifier, angry: Boolean = false) {
    Canvas(modifier.size(size)) {
        val u = this.size.width / 16f
        fun px(color: Color, x: Int, y: Int, w: Int, h: Int) =
            drawRect(color, Offset(x * u, y * u), Size(w * u + 0.5f, h * u + 0.5f))
        val rim = if (angry) Palette.blood else Color(0xFF6B5A80)
        px(rim, 1, 0, 14, 16)
        px(rim, 0, 1, 16, 14)
        px(BoneBlack, 1, 1, 14, 14)
        SKULL.forEachIndexed { y, row ->
            row.forEachIndexed { x, c ->
                if (c == '#') px(BoneWhite, 2 + x, 3 + y, 1, 1)
                if (c == 'r') px(if (angry) Color(0xFFFF3B30) else Color(0xFFFF9A2A), 2 + x, 3 + y, 1, 1)
            }
        }
    }
}

/** The die, waiting under the tray: its odds in plain sight. Tap it, or flick it upward. */
@Composable
fun BoneStrip(game: GameState, onThrow: () -> Unit, modifier: Modifier = Modifier) {
    val open = GameEngine.canThrow(game)
    val bite = GameEngine.bite(game)
    val wobble by rememberInfiniteTransition(label = "bone").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "wobble",
    )
    val fire by rememberUpdatedState(onThrow)
    Row(
        modifier.fillMaxWidth()
            .background(Color(0x66000000), PixelShape())
            .border(2.dp, if (!open) Palette.stone else if (game.hunger >= 4) Palette.blood else Palette.gold, PixelShape())
            .pointerInput(open) {
                if (!open) return@pointerInput
                var lifted = 0f
                detectVerticalDragGestures(
                    onDragStart = { lifted = 0f },
                    onDragEnd = { if (lifted < -24.dp.toPx()) fire() },
                ) { change, amount -> change.consume(); lifted += amount }
            }
            .clickable(enabled = open, onClickLabel = "Throw the bone die") { onThrow() }
            .semantics { contentDescription = "Knucklebones, ${game.hunger} in 6 to bite" }
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The hungrier it is, the harder it rattles.
        BoneDie(
            34.dp, Modifier.graphicsLayer { if (open) rotationZ = wobble * game.hunger * 3f },
            angry = game.hunger >= 4,
        )
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Text(
                when {
                    game.bitten -> tr("BITTEN. Next turn.")
                    open -> tr("THROW THE BONE")
                    game.playerHp <= bite -> tr("NOT ENOUGH BLOOD")
                    else -> tr("BONES SPENT")
                },
                fontSize = 14.sp, lineHeight = 16.sp, fontWeight = FontWeight.Black,
                color = if (open) Palette.parchment else Palette.parchment.copy(alpha = 0.55f),
            )
            Text(
                tr("Skull bites %s HP", bite) + if (game.hunger > 1) tr(" · numbers +%s", game.hunger - 1) else "",
                fontSize = 11.sp, lineHeight = 13.sp, color = Palette.parchment.copy(alpha = 0.75f),
            )
        }
        // Six faces: how many of them are skulls.
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(6) { i ->
                Box(
                    Modifier.size(width = 7.dp, height = 18.dp)
                        .background(if (i < game.hunger) Palette.blood else BoneWhite),
                )
            }
        }
    }
}

/** What a throw came to: [face] is null on a bite. */
data class Toss(val face: Int?, val bite: Int, val hunger: Int, val number: Int)

/** The held breath: the die spins, ticks faster, and lands. Tap to hurry. */
@Composable
fun TossOverlay(toss: Toss, fast: Boolean, onDone: (Toss) -> Unit) {
    val audio = LocalAudio.current
    val done by rememberUpdatedState(onDone)
    var frame by remember(toss.number) { mutableStateOf(0) }
    var landed by remember(toss.number) { mutableStateOf(false) }
    val pop = remember(toss.number) { Animatable(0f) }
    LaunchedEffect(toss.number) {
        audio?.play(Sfx.RATTLE)
        // The hungrier the die, the longer it makes you wait.
        val beats = 8 + toss.hunger * 2
        repeat(beats) { i ->
            frame = i + 1
            audio?.play(Sfx.CLICK, rate = 0.6f + i.toFloat() / beats, volume = 0.5f)
            delay(((if (fast) 24L else 45L) + i * i / (if (fast) 6L else 3L)))
        }
        landed = true
        audio?.play(if (toss.face == null) Sfx.BITE else Sfx.PARRY, rate = if (toss.face == null) 1f else 1.2f)
        pop.animateTo(1f, tween(220))
        delay(if (fast) 350 else 750)
        done(toss)
    }
    val bitten = landed && toss.face == null
    Column(
        Modifier.fillMaxSize()
            .background(if (bitten) Color(0xF23A0508) else Color(0xE6000000))
            .clickable(onClickLabel = "Skip") { if (landed) done(toss) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val turn = if (landed) 0f else frame * 47f
        val scale = if (landed) 1.35f - pop.value * 0.35f else 1f
        val spin = Modifier.graphicsLayer {
            rotationZ = turn
            scaleX = scale
            scaleY = scale
            translationY = if (landed) 0f else if (frame % 2 == 0) -30f else 20f
        }
        val shown = when {
            !landed -> if (frame % 3 == 0) null else 1 + frame * 5 % 6
            else -> toss.face
        }
        if (shown == null) BoneDie(150.dp, spin, angry = true)
        else DieFace(Die(0, DieType.BONE, shown), 150.dp, spin)
        Spacer(Modifier.height(24.dp))
        Text(
            when {
                !landed -> tr("%s IN 6...", toss.hunger)
                toss.face == null -> tr("SNAP! -%s HP", toss.bite)
                else -> tr("+%s DIE", toss.face)
            },
            style = loud(44, if (bitten) Color(0xFFFF5A4A) else Palette.gold),
        )
        Text(
            when {
                !landed -> ""
                toss.face == null -> tr("This turn's bones are gone.")
                toss.hunger < Rules.HUNGER_MAX -> tr("Place it. The die grows hungrier.")
                else -> tr("Place it, you lunatic.")
            },
            fontSize = 14.sp, color = Palette.parchment, textAlign = TextAlign.Center,
        )
    }
}

/** Knucklebones talking: letters arrive one by one, with a little chatter. */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier, onDone: () -> Unit) {
    val audio = LocalAudio.current
    val done by rememberUpdatedState(onDone)
    var shown by remember(text) { mutableStateOf(0) }
    LaunchedEffect(text) {
        while (shown < text.length) {
            shown++
            if (shown % 3 == 1 && text[shown - 1] != ' ') {
                audio?.play(Sfx.TALK, rate = 0.85f + (text[shown - 1].code % 7) * 0.07f, volume = 0.45f)
            }
            delay(22)
        }
        delay(1700L + text.length * 35L)
        done()
    }
    Row(
        modifier.background(Color(0xF2120D1A), PixelShape())
            .border(2.dp, Color(0xFF8B72B0), PixelShape())
            .clickable(onClickLabel = "Hush", onClick = onDone)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoneDie(30.dp)
        // The unspoken rest is laid out invisibly, so the bubble does not grow while he talks.
        Box(Modifier.padding(start = 8.dp)) {
            Text(text, fontSize = 13.sp, lineHeight = 15.sp, color = Color.Transparent)
            Text(text.take(shown), fontSize = 13.sp, lineHeight = 15.sp, color = Palette.parchment)
        }
    }
}
