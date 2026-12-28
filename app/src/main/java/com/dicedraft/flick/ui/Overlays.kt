package com.dicedraft.flick.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.config.DiceConfig
import com.dicedraft.flick.config.HeroConfig
import com.dicedraft.flick.config.RelicConfig
import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.engine.Progress
import com.dicedraft.flick.engine.Unlock
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette

/** Dims the board and swallows touches. Cards sit low, within thumb reach. */
@Composable
internal fun Scrim(content: @Composable ColumnScope.() -> Unit) {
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
        Card(Modifier.fillMaxWidth().clickable { onPick(index) }, shape = PixelShape()) {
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
fun GameOverOverlay(
    game: GameState, progress: Progress, fresh: List<Unlock>,
    onNewRun: (String, HeroId, Int) -> Unit, onMenu: () -> Unit,
) = Scrim {
    Text(
        if (game.victory) "DUNGEON CLEARED" else "YOU FELL",
        fontSize = 30.sp, fontWeight = FontWeight.Black,
        color = if (game.victory) Palette.gold else Palette.blood,
    )
    Text("Fight ${game.fightIndex + 1} · Run gold ${game.gold}", color = Palette.parchment)
    fresh.forEach {
        Text("UNLOCKED: ${unlockTitle(it)}", fontWeight = FontWeight.Black, color = Palette.gold)
    }
    SeedPanel(game, progress, confirm = false, onNewRun = onNewRun)
    OutlinedButton(onClick = onMenu, shape = PixelShape(), modifier = Modifier.fillMaxWidth()) { Text("MAIN MENU") }
}

fun unlockTitle(unlock: Unlock): String = unlock.hero?.let { HeroConfig.all.getValue(it).title }
    ?: RelicConfig.all.getValue(unlock.relic!!).title

@Composable
fun HelpOverlay(game: GameState, onClose: () -> Unit) = Scrim {
    if (game.relics.isNotEmpty()) {
        Text("YOUR RELICS", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Palette.gold)
        Column(Modifier.fillMaxWidth()) {
            game.relics.forEach {
                val relic = RelicConfig.all.getValue(it)
                Text("${relic.title}: ${relic.description}", fontSize = 13.sp, color = Palette.parchment)
            }
        }
    }
    RulesContent()
    Button(onClick = onClose, shape = PixelShape(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text("BACK TO THE FIGHT", fontWeight = FontWeight.Black)
    }
}

/** Combos and core rules, shared by the help overlay and the codex. */
@Composable
internal fun ColumnScope.RulesContent() {
    Text("COMBOS", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Palette.gold)
    Text("Two dice in one slot. Pair: 3+3. Run: 3+4.", fontSize = 13.sp, color = Palette.parchment)
    val rows = listOf(
        SlotType.ATTACK to "Pair pierces Shield · Run +${Rules.ATTACK_RUN_BONUS} damage",
        SlotType.GUARD to "Pair heals ${Rules.GUARD_PAIR_HEAL} · Run +1 Flip",
        SlotType.EVADE to "Pair +${Rules.EVADE_PAIR_BONUS}% dodge",
        SlotType.CHARGE to "Pair +${Rules.CHARGE_PAIR_BONUS} · Run +${Rules.CHARGE_RUN_BONUS}",
    )
    rows.forEach { (slot, text) ->
        Card(Modifier.fillMaxWidth(), shape = PixelShape()) {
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
}
