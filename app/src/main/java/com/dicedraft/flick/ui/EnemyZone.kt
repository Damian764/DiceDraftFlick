package com.dicedraft.flick.ui

import com.dicedraft.flick.engine.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.config.EnemyConfig
import com.dicedraft.flick.config.ZoneConfig
import com.dicedraft.flick.engine.GameEngine
import com.dicedraft.flick.engine.Preview
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette

/** [loss] is the HP this turn is about to remove, shown as a pale segment. */
@Composable
fun HpBar(hp: Int, max: Int, shield: Int, modifier: Modifier = Modifier, loss: Int = 0) {
    val fraction by animateFloatAsState((hp.toFloat() / max).coerceIn(0f, 1f), label = "hp")
    val after = (hp - loss).coerceAtLeast(0)
    val kept by animateFloatAsState((after.toFloat() / max).coerceIn(0f, 1f), label = "after")
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.weight(1f).height(20.dp).clip(PixelShape()).background(Color(0xCC000000)),
            contentAlignment = Alignment.Center,
        ) {
            val bar = Modifier.align(Alignment.CenterStart).fillMaxHeight()
            if (loss > 0) Box(bar.fillMaxWidth(fraction).background(Color(0xFFFFD27A)))
            Box(bar.fillMaxWidth(if (loss > 0) kept else fraction).background(Palette.blood))
            Text(
                when {
                    loss <= 0 -> tr("HP %s / %s", hp, max)
                    after == 0 -> tr("HP %s → LETHAL", hp)
                    else -> "HP $hp → $after"
                },
                fontSize = 12.sp, lineHeight = 13.sp, fontWeight = FontWeight.Black, color = Color.White,
                modifier = Modifier.background(Color(0x99000000), PixelShape(1.5.dp))
                    .padding(horizontal = 6.dp),
            )
        }
        if (shield > 0) {
            Spacer(Modifier.width(4.dp))
            Row(
                Modifier.background(Palette.shield, PixelShape()).padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlyphIcon(Glyph.SHIELD, Color.White, 12.dp)
                Text(" $shield", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
            }
        }
    }
}

@Composable
private fun Chip(text: String, color: Color) {
    Text(
        text, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Black, color = color,
        modifier = Modifier.border(1.dp, color, PixelShape(1.5.dp)).padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/** Big icon and number first, details as chips. */
@Composable
private fun IntentPanel(game: GameState, preview: Preview) {
    val intent = game.enemy.intent
    val windUp = !game.enemyStunned && intent.interrupt > 0
    val (glyph, tint) = when {
        game.enemyStunned -> Glyph.BOLT to Palette.charge
        windUp -> Glyph.HOURGLASS to Palette.gold
        intent.unblockable -> Glyph.BROKEN_SHIELD to Color(0xFFFF6B4A)
        else -> Glyph.SWORD to Color(0xFFFF6B4A)
    }
    Row(
        Modifier
            .background(Color(0xE6140C0E), PixelShape())
            .border(2.dp, tint, PixelShape())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        GlyphIcon(glyph, tint, 26.dp)
        if (!game.enemyStunned && !windUp) {
            Text("${preview.incoming}", fontSize = 28.sp, lineHeight = 30.sp, fontWeight = FontWeight.Black, color = Color.White)
        }
        Column {
            Text(
                if (game.enemyStunned) tr("STUNNED") else tr(intent.name),
                fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.Black, color = Color.White,
            )
            when {
                game.enemyStunned -> Chip(tr("HEAVY STRIKE READY"), tint)
                windUp -> {
                    // How close the drafted dice are to cancelling the big hit.
                    val done = preview.damageDealt >= intent.interrupt
                    Text(
                        if (done) tr("WILL INTERRUPT") else tr("INTERRUPT: %s / %s", preview.damageDealt, intent.interrupt),
                        fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Black, color = tint,
                    )
                    if (intent.heal > 0) Text(tr("or it heals %s", intent.heal), fontSize = 10.sp, lineHeight = 12.sp, color = Color.White)
                    Box(Modifier.width(120.dp).height(5.dp).background(Color(0x55FFFFFF))) {
                        val f = (preview.damageDealt.toFloat() / intent.interrupt).coerceIn(0f, 1f)
                        Box(Modifier.fillMaxHeight().fillMaxWidth(f).background(tint))
                    }
                }
                else -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (intent.unblockable) Chip(tr("UNBLOCKABLE"), tint)
                    if (intent.undodgeable) Chip(tr("NO DODGE"), tint) else Chip(tr("SPEED %s", intent.speed), Palette.gold)
                    if (intent.shield > 0) Chip(tr("+%s SHIELD", intent.shield), Palette.shield)
                    if (intent.hex == Hex.LOCK_SLOT) Chip(tr("LOCKS %s", game.lockedSlot?.let { tr(it.title) }), Palette.charge)
                    if (intent.hex == Hex.FLIP_DIE) Chip(tr("FLIPS A DIE"), Palette.charge)
                    if (intent.hex == Hex.STEAL_DIE) Chip(tr("STEALS A DIE"), Palette.charge)
                    if (intent.hex == Hex.CHILL) Chip(tr("CHILLS A DIE"), Palette.shield)
                }
            }
        }
    }
}

private fun nextText(game: GameState): String {
    val next = GameEngine.nextIntent(game)
    val detail = when {
        next.interrupt > 0 -> tr("winds up")
        next.unblockable -> tr("%s unblockable", next.damage)
        next.undodgeable -> tr("%s, no dodge", next.damage)
        else -> tr("%s dmg", next.damage)
    }
    return tr("Next: %s · %s", tr(next.name), detail)
}

@Composable
fun EnemyZone(
    game: GameState, step: ResolveStep?, stepNumber: Int, preview: Preview, modifier: Modifier,
    /** The line naming the enemy's following move. */
    showNext: Boolean = true,
    /** Reports where the sprite stands, for sparks. */
    onPlaced: (Offset) -> Unit = {},
) {
    val enemy = game.enemy
    // Recoil and flash when a step damages the enemy.
    val recoil = remember { Animatable(0f) }
    LaunchedEffect(stepNumber) {
        val hit = step != null && step.onEnemy &&
            step.kind in listOf(StepKind.ATTACK, StepKind.PARRY, StepKind.HEAVY_STRIKE)
        if (hit) {
            recoil.snapTo(1f)
            recoil.animateTo(0f, tween(360))
        }
    }
    val strike = remember { Animatable(0f) }
    LaunchedEffect(stepNumber) {
        if (step?.kind == StepKind.ENEMY_HIT) {
            strike.animateTo(1f, tween(80))
            strike.animateTo(0f, tween(240))
        }
    }
    // The sprite comes apart once its health is gone.
    val dead = (step?.enemyHp ?: enemy.hp) <= 0
    val fade by animateFloatAsState(if (dead) 1f else 0f, tween(450), label = "death")
    Box(modifier.clipToBounds()) {
        DungeonBackdrop(Modifier.matchParentSize(), game.zone % ZoneConfig.all.size)
        Column(
            Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val title = when {
                game.elite -> tr("ELITE")
                enemy.id == ZoneConfig.of(game.zone).boss -> tr("BOSS")
                else -> ""
            }
            Text(
                if (title.isEmpty()) tr(enemy.name) else "$title · ${tr(enemy.name)}",
                fontSize = 15.sp, fontWeight = FontWeight.Black, color = Palette.parchment,
            )
            HpBar(
                step?.enemyHp ?: enemy.hp, enemy.maxHp, step?.enemyShield ?: enemy.shield,
                loss = if (game.phase == Phase.DRAFTING) preview.damageDealt else 0,
            )
            Spacer(Modifier.height(4.dp))
            IntentPanel(game, preview)
            if (enemy.burn > 0) {
                Text(tr("BURNING %s", enemy.burn), fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFFFF8A1F))
            }
            if (showNext) Text(nextText(game), fontSize = 11.sp, color = Color(0xB3F4EBD8))
            val def = EnemyConfig.all.getValue(enemy.id)
            if (def.rule.isNotEmpty()) {
                Text(
                    tr(def.rule), fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Black, color = Color(0xFFFF8A5A),
                )
            }
            val standing = setOf(EnemyId.GARGOYLE, EnemyId.THORNBACK, EnemyId.MIMIC, EnemyId.SOUL_EATER, EnemyId.LAVA_MAW)
            if (enemy.id in standing) {
                Text(
                    tr(def.trait),
                    fontSize = 11.sp, fontWeight = FontWeight.Black, color = Palette.gold,
                )
            }
            EnemyArt(
                enemy.id,
                Modifier.weight(1f).fillMaxWidth()
                    .onGloballyPositioned { onPlaced(it.boundsInRoot().center) }
                    .graphicsLayer {
                        val r = recoil.value
                        val s = strike.value
                        translationY = -r * 24f + s * 70f - fade * 40f
                        scaleX = 1f + r * 0.08f + s * 0.25f + fade * 0.5f
                        scaleY = 1f - r * 0.08f + s * 0.25f - fade * 0.6f
                        alpha = 1f - fade
                    },
                tint = if (recoil.value > 0.6f) Color.White else null,
            )
        }
    }
}
