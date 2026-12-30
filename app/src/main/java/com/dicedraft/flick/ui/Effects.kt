package com.dicedraft.flick.ui

import com.dicedraft.flick.engine.tr
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.feedback.Audio
import com.dicedraft.flick.ui.theme.Palette
import com.dicedraft.flick.ui.theme.PixelFont
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Null in previews and screenshot tests, where nothing should make a sound. */
val LocalAudio = staticCompositionLocalOf<Audio?> { null }

/** Square pixel sparks. Positions are in root coordinates. */
class Particles {
    private class Spark(
        var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float,
        val span: Float, val size: Float, val color: Color,
    )

    private val sparks = ArrayList<Spark>()
    var alive by mutableStateOf(false)
        private set
    private var frame by mutableStateOf(0)

    fun burst(at: Offset, colors: List<Color>, count: Int, speed: Float, size: Float) {
        if (at == Offset.Zero) return
        repeat(count) {
            val angle = Random.nextFloat() * 6.2831f
            val push = speed * (0.25f + Random.nextFloat() * 0.75f)
            val span = 0.35f + Random.nextFloat() * 0.45f
            sparks += Spark(
                at.x, at.y, cos(angle) * push, sin(angle) * push - speed * 0.4f, span, span,
                size * (0.6f + Random.nextFloat() * 0.8f), colors.random(),
            )
        }
        alive = sparks.isNotEmpty()
    }

    fun advance(seconds: Float, gravity: Float) {
        val iterator = sparks.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.life -= seconds
            if (p.life <= 0f) {
                iterator.remove()
                continue
            }
            p.vy += gravity * seconds
            p.x += p.vx * seconds
            p.y += p.vy * seconds
        }
        alive = sparks.isNotEmpty()
        frame++
    }

    @Composable
    fun Layer(origin: Offset) {
        LaunchedEffect(alive) {
            if (!alive) return@LaunchedEffect
            var last = withFrameNanos { it }
            while (alive) {
                val now = withFrameNanos { it }
                advance(((now - last) / 1e9f).coerceAtMost(0.05f), 1800f)
                last = now
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            frame // Redraw on every step.
            sparks.forEach {
                val side = it.size * (it.life / it.span).coerceIn(0.35f, 1f)
                drawRect(it.color, Offset(it.x - origin.x - side / 2, it.y - origin.y - side / 2), Size(side, side))
            }
        }
    }
}

/** Heavy pixel lettering with a hard drop shadow, readable over anything. */
fun loud(sizeSp: Int, color: Color) = TextStyle(
    color = color,
    fontFamily = PixelFont,
    fontSynthesis = FontSynthesis.None,
    fontSize = sizeSp.sp,
    lineHeight = (sizeSp + 2).sp,
    fontWeight = FontWeight.Black,
    textAlign = TextAlign.Center,
    shadow = Shadow(Color.Black, Offset(5f, 6f), 0f),
)

/** A number that slams in, holds and floats away. Bigger hits are bigger. */
@Composable
fun BoxScope.HitText(text: String, key: Int, color: Color, amount: Int, heightFraction: Float) {
    val life = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { life.animateTo(1f, tween(620, easing = LinearEasing)) }
    val size = 30 + amount.coerceIn(0, 50) * 2 / 3
    Text(
        text,
        style = loud(size, color),
        modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 8.dp)
            .graphicsLayer {
                val t = life.value
                val pop = if (t < 0.18f) 1.7f - t / 0.18f * 0.7f else 1f
                scaleX = pop
                scaleY = pop
                translationY = 800.dp.toPx() * heightFraction - t * t * 110f
                alpha = if (t < 0.7f) 1f else (1f - t) / 0.3f
                rotationZ = if (amount >= 15) (if (key % 2 == 0) -5f else 5f) else 0f
            },
    )
}

/** Red edges that breathe while the hero is close to death. */
@Composable
fun DangerEdges() {
    val pulse by rememberInfiniteTransition(label = "danger").animateFloat(
        0.15f, 0.45f, infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "pulse",
    )
    Canvas(Modifier.fillMaxSize()) {
        val red = Palette.blood.copy(alpha = pulse)
        val edge = 46.dp.toPx()
        drawRect(Brush.horizontalGradient(listOf(red, Color.Transparent), 0f, edge), size = Size(edge, size.height))
        drawRect(
            Brush.horizontalGradient(listOf(Color.Transparent, red), size.width - edge, size.width),
            Offset(size.width - edge, 0f), Size(edge, size.height),
        )
    }
}

/** A strip that sweeps across to name a boss or a new zone. Touches pass through. */
@Composable
fun BoxScope.Banner(title: String, subtitle: String, color: Color, key: Any) {
    val life = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { life.animateTo(1f, tween(1700, easing = LinearEasing)) }
    if (life.value >= 1f) return
    Column(
        Modifier.align(Alignment.Center).fillMaxWidth()
            .graphicsLayer {
                val t = life.value
                translationX = when {
                    t < 0.15f -> -size.width * (1f - t / 0.15f)
                    t > 0.85f -> size.width * ((t - 0.85f) / 0.15f)
                    else -> 0f
                }
            }
            .background(Color(0xF2000000))
            .border(2.dp, color)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = loud(34, color))
        Text(subtitle, style = loud(16, Palette.parchment))
    }
}

/** One short hint for a first run. Tap to dismiss. */
@Composable
fun TipCard(text: String, modifier: Modifier, onDismiss: () -> Unit) {
    Column(
        modifier.background(Color(0xF21C222E), PixelShape())
            .border(2.dp, Palette.gold, PixelShape())
            .clickable(onClickLabel = "Dismiss tip", onClick = onDismiss)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, fontSize = 13.sp, lineHeight = 15.sp, color = Palette.parchment, textAlign = TextAlign.Center)
        Text(tr("tap to close"), fontSize = 10.sp, color = Palette.gold)
    }
}
