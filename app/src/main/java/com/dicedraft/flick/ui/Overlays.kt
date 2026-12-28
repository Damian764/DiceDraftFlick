package com.dicedraft.flick.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.dicedraft.flick.engine.GameEngine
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

/** One reward or upgrade: what it is, what it does, and its icon or faces. */
@Composable
private fun RewardCard(game: GameState, reward: Reward, onClick: () -> Unit) {
    val relicId = (reward as? Reward.NewRelic)?.id ?: (reward as? Reward.UpgradeRelic)?.id
    val relic = relicId?.let { RelicConfig.all.getValue(it) }
    val (title, description) = when (reward) {
        is Reward.NewDie -> "NEW ${reward.type.name} DIE" to DiceConfig.description(reward.type, false)
        is Reward.UpgradeDie -> "UPGRADE ${reward.type.name} DIE" to DiceConfig.description(reward.type, true)
        is Reward.NewRelic -> "${relic!!.title} · ${relic.tier.name}" to relic.description(false)
        is Reward.UpgradeRelic -> "UPGRADE ${relic!!.title}" to relic.description(true)
    }
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = PixelShape()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (relicId != null) {
                RelicIcon(relicId, 40.dp, Modifier.padding(end = 10.dp), upgraded = reward is Reward.UpgradeRelic)
            }
            Column {
                Text(title, fontWeight = FontWeight.Black, fontSize = 16.sp)
                Text(description, fontSize = 13.sp, lineHeight = 16.sp)
                // Show every face of the die.
                val die = when (reward) {
                    is Reward.NewDie -> reward.type to false
                    is Reward.UpgradeDie -> reward.type to true
                    else -> null
                }
                if (die != null) {
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DiceConfig.faces.getValue(die.first).forEachIndexed { i, face ->
                            DieFace(Die(i, die.first, face, upgraded = die.second), 28.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RewardOverlay(game: GameState, onPick: (Int) -> Unit) = Scrim {
    Text("CHOOSE A REWARD", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Palette.gold)
    game.rewards.forEachIndexed { index, reward -> RewardCard(game, reward) { onPick(index) } }
}

@Composable
fun ForgeOverlay(game: GameState, onPick: (Int) -> Unit) = Scrim {
    Text("THE FORGE", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Palette.gold)
    Text("Upgrade one die or relic for free.", fontSize = 13.sp, color = Palette.parchment)
    // Identical dice are offered once.
    game.rewards.withIndex()
        .distinctBy { (_, r) -> if (r is Reward.UpgradeDie) r.type else r }
        .forEach { (index, reward) -> RewardCard(game, reward) { onPick(index) } }
}

/** Full screen: five slots, each selling one relic once. */
@Composable
fun ShopScreen(game: GameState, onBuy: (Int) -> Unit, onReroll: () -> Unit, onLeave: () -> Unit) = Column(
    Modifier.fillMaxSize().background(Palette.night)
        .pointerInput(Unit) { detectTapGestures { } }
        .systemBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
) {
    Text("SHOP", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Palette.gold)
    Text(
        "GOLD ${game.gold} · HP ${game.playerHp}/${game.playerMaxHp}",
        fontWeight = FontWeight.Black, color = Palette.parchment,
    )
    Column(
        Modifier.weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        game.shop.forEachIndexed { slot, id ->
            val row = Modifier.fillMaxWidth().background(Palette.panel, PixelShape()).padding(8.dp)
            if (id == null) {
                Box(row.heightIn(min = 52.dp), contentAlignment = Alignment.Center) {
                    Text("EMPTY", fontWeight = FontWeight.Black, color = Palette.stone)
                }
            } else {
                val relic = RelicConfig.all.getValue(id)
                Row(row, verticalAlignment = Alignment.CenterVertically) {
                    RelicIcon(id, 40.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text(relic.title, fontWeight = FontWeight.Black, fontSize = 14.sp, color = tierColor(relic.tier))
                        Text(relic.description(false), fontSize = 11.sp, lineHeight = 13.sp, color = Palette.parchment)
                    }
                    Button(
                        onClick = { onBuy(slot) }, enabled = game.gold >= GameEngine.price(id),
                        shape = PixelShape(), contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.semantics { contentDescription = "Buy ${relic.title}" },
                    ) { Text("${GameEngine.price(id)}g", fontWeight = FontWeight.Black) }
                }
            }
        }
    }
    OutlinedButton(
        onClick = onReroll, enabled = GameEngine.canRerollShop(game),
        shape = PixelShape(), modifier = Modifier.fillMaxWidth().height(48.dp),
    ) { Text("REROLL SHOP · ${GameEngine.rerollCost(game)}g", fontWeight = FontWeight.Black) }
    Button(onClick = onLeave, shape = PixelShape(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text("LEAVE SHOP", fontWeight = FontWeight.Black)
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
    Text("Zone ${game.zone + 1}, step ${game.row + 1} · Run gold ${game.gold}", color = Palette.parchment)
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
                val better = it in game.upgradedRelics
                Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    RelicIcon(it, 30.dp, upgraded = better)
                    Text(
                        "${relic.title}${if (better) " +" else ""}: ${relic.description(better)}",
                        fontSize = 13.sp, lineHeight = 16.sp, color = Palette.parchment,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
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
