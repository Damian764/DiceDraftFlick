package com.dicedraft.flick.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.config.DiceConfig
import com.dicedraft.flick.config.EnemyConfig
import com.dicedraft.flick.engine.GameEngine
import com.dicedraft.flick.config.RelicConfig
import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette

/** Dims the board and swallows touches. Cards sit low, within thumb reach. */
@Composable
private fun Scrim(content: @Composable ColumnScope.() -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xF2000000))
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .navigationBarsPadding().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
fun RewardOverlay(rewards: List<Reward>, onPick: (Int) -> Unit) = Scrim {
    Text("CHOOSE A REWARD", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Palette.gold)
    rewards.forEachIndexed { index, reward ->
        val (title, description) = when (reward) {
            is Reward.NewDie ->
                "🎲 ${reward.type.name} DIE" to DiceConfig.description.getValue(reward.type)
            is Reward.NewRelic -> RelicConfig.all.getValue(reward.id).let { "✦ ${it.title}" to it.description }
        }
        Card(Modifier.fillMaxWidth().clickable { onPick(index) }, shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(title, fontWeight = FontWeight.Black, fontSize = 17.sp)
                Text(description, fontSize = 14.sp)
                // Show every face of a new die.
                if (reward is Reward.NewDie) {
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DiceConfig.faces.getValue(reward.type).forEachIndexed { i, face ->
                            DieFace(Die(i, reward.type, face), 32.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PathOverlay(game: GameState, onPick: (Int) -> Unit) = Scrim {
    val camp = game.paths.firstOrNull()?.kind == PathKind.REST
    Text(
        if (camp) "MAKE CAMP" else "CHOOSE YOUR PATH",
        fontSize = 22.sp, fontWeight = FontWeight.Black, color = Palette.gold,
    )
    Text(
        "HP ${game.playerHp}/${game.playerMaxHp} · Gold ${game.gold}" +
            if (camp) " · Next: ${EnemyConfig.all.getValue(game.paths.first().enemy).name}" else "",
        fontSize = 13.sp, color = Palette.parchment,
    )
    game.paths.forEachIndexed { index, option ->
        val enemy = EnemyConfig.all.getValue(option.enemy)
        val (title, detail) = when (option.kind) {
            PathKind.FIGHT -> enemy.name to enemy.trait
            PathKind.ELITE -> "ELITE ${enemy.name}" to
                "${enemy.trait} Tougher. Double gold and +${Rules.ELITE_MAX_HP_REWARD} max HP."
            PathKind.REST -> "Rest" to "Heal ${Rules.REST_HEAL} HP."
            PathKind.TRAIN -> "Train" to "+1 Flip in every fight from now on."
            PathKind.BUY -> "Buy a relic · ${Rules.RELIC_PRICE} gold" to "A random relic you do not own."
        }
        val open = GameEngine.canTake(game, option)
        Card(
            Modifier.fillMaxWidth().alpha(if (open) 1f else 0.4f).clickable(enabled = open) { onPick(index) },
            shape = RoundedCornerShape(14.dp),
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!camp) EnemyArt(option.enemy, Modifier.size(64.dp).padding(end = 8.dp))
                Column {
                    Text(
                        title, fontWeight = FontWeight.Black, fontSize = 17.sp,
                        color = if (option.kind == PathKind.ELITE) Palette.gold else Palette.parchment,
                    )
                    Text(detail, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(game: GameState, onNewRun: () -> Unit) = Scrim {
    Text(
        if (game.victory) "DUNGEON CLEARED" else "YOU FELL",
        fontSize = 30.sp, fontWeight = FontWeight.Black,
        color = if (game.victory) Palette.gold else Palette.blood,
    )
    Text("Fight ${game.fightIndex + 1} · Run gold ${game.gold}", color = Palette.parchment)
    Button(onClick = onNewRun, modifier = Modifier.fillMaxWidth().height(56.dp)) {
        Text("NEW RUN", fontWeight = FontWeight.Black)
    }
}

@Composable
fun HelpOverlay(onClose: () -> Unit) = Scrim {
    Text("COMBOS", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Palette.gold)
    Text("Two dice in one slot. Pair: 3+3. Run: 3+4.", fontSize = 13.sp, color = Palette.parchment)
    val rows = listOf(
        SlotType.ATTACK to "Pair pierces Shield · Run +${Rules.ATTACK_RUN_BONUS} damage",
        SlotType.GUARD to "Pair heals ${Rules.GUARD_PAIR_HEAL} · Run +1 Flip",
        SlotType.EVADE to "Pair +${Rules.EVADE_PAIR_BONUS}% dodge",
        SlotType.CHARGE to "Pair +${Rules.CHARGE_PAIR_BONUS} · Run +${Rules.CHARGE_RUN_BONUS}",
    )
    rows.forEach { (slot, text) ->
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text(slot.title, fontWeight = FontWeight.Black, color = Palette.slot(slot))
                Text(text, fontSize = 14.sp)
            }
        }
    }
    Text(
        "Parry: Guard dice equal the hit. Dodge: (Evade total − speed) × ${Rules.EVADE_PERCENT_PER_PIP}%. " +
            "Flip: turns a tray die to its opposite face. A full Charge meter stuns.",
        fontSize = 13.sp, color = Palette.parchment,
    )
    Button(onClick = onClose, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text("BACK TO THE FIGHT", fontWeight = FontWeight.Black)
    }
}
