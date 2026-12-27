package com.dicedraft.flick.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.config.EnemyConfig
import com.dicedraft.flick.engine.GameEngine
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette

@Composable
fun HpBar(hp: Int, max: Int, shield: Int, modifier: Modifier = Modifier) {
    val fraction by animateFloatAsState((hp.toFloat() / max).coerceIn(0f, 1f), label = "hp")
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.weight(1f).height(18.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xCC000000)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.align(Alignment.CenterStart).fillMaxHeight()
                    .fillMaxWidth(fraction).background(Palette.blood),
            )
            Text("HP $hp / $max", fontSize = 11.sp, lineHeight = 12.sp,
                fontWeight = FontWeight.Black, color = Color.White)
        }
        if (shield > 0) {
            Spacer(Modifier.width(4.dp))
            Text(
                "🛡 $shield", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White,
                modifier = Modifier.background(Palette.shield, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp),
            )
        }
    }
}

private fun intentText(game: GameState, incoming: Int): String {
    val intent = game.enemy.intent
    if (game.enemyStunned) return "STUNNED · HEAVY STRIKE READY"
    if (intent.interrupt > 0) return "${intent.name}: DEAL ${intent.interrupt}+ TO INTERRUPT"
    val parts = mutableListOf("${intent.name}: $incoming DMG")
    if (intent.unblockable) parts += "UNBLOCKABLE"
    if (intent.undodgeable) parts += "CAN'T DODGE" else parts += "SPEED ${intent.speed}"
    if (intent.shield > 0) parts += "+${intent.shield} SHIELD"
    if (intent.hex == Hex.LOCK_SLOT) parts += "LOCKS ${game.lockedSlot?.title}"
    if (intent.hex == Hex.FLIP_DIE) parts += "FLIPS A DIE"
    return parts.joinToString(" · ")
}

private fun nextText(game: GameState): String {
    val next = GameEngine.nextIntent(game)
    val detail = when {
        next.interrupt > 0 -> "winds up"
        next.unblockable -> "${next.damage} unblockable"
        next.undodgeable -> "${next.damage}, can't dodge"
        else -> "${next.damage} dmg"
    }
    return "NEXT: ${next.name} ($detail)"
}

@Composable
fun EnemyZone(game: GameState, step: ResolveStep?, incoming: Int, modifier: Modifier) {
    val enemy = game.enemy
    Box(modifier) {
        DungeonBackdrop(Modifier.matchParentSize())
        Column(
            Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val title = EnemyConfig.run[game.fightIndex].title
            Text(
                if (title.isEmpty()) enemy.name else "$title · ${enemy.name}",
                fontSize = 15.sp, fontWeight = FontWeight.Black, color = Palette.parchment,
            )
            HpBar(step?.enemyHp ?: enemy.hp, enemy.maxHp, step?.enemyShield ?: enemy.shield)
            Spacer(Modifier.height(4.dp))
            Text(
                intentText(game, incoming),
                fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.White,
                modifier = Modifier
                    .background(Color(0xFF8E1F1F), RoundedCornerShape(8.dp))
                    .border(2.dp, Palette.blood, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                textAlign = TextAlign.Center,
            )
            Text(nextText(game), fontSize = 11.sp, color = Palette.parchment)
            EnemyArt(enemy.id, Modifier.weight(1f).fillMaxWidth())
        }
    }
}
