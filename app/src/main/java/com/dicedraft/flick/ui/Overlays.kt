package com.dicedraft.flick.ui

import androidx.compose.foundation.BorderStroke
import com.dicedraft.flick.engine.tr
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.border
import com.dicedraft.flick.engine.Lesson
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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.config.AnvilConfig
import com.dicedraft.flick.config.DiceConfig
import com.dicedraft.flick.engine.Faces
import com.dicedraft.flick.config.HeroConfig
import com.dicedraft.flick.config.RelicConfig
import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.engine.Unlock
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette

/** Dims the board and swallows touches. Cards sit low, within thumb reach. */
@Composable
internal fun Scrim(content: @Composable ColumnScope.() -> Unit) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(260)) }
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = enter.value }.background(Color(0xF2000000))
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth()
                .graphicsLayer { translationY = (1f - enter.value) * 90f }
                .verticalScroll(rememberScrollState())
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
        is Reward.NewDie -> tr("NEW DIE: %s", tr(reward.type.name)) to DiceConfig.description(reward.type, false)
        is Reward.UpgradeDie -> tr("UPGRADE DIE: %s", tr(reward.type.name)) to DiceConfig.description(reward.type, true)
        is Reward.NewRelic -> "${tr(relic!!.title)} · ${tr(relic.tier.name)}" to relic.description(false)
        is Reward.UpgradeRelic -> tr("UPGRADE %s", tr(relic!!.title)) to relic.description(true)
        is Reward.Anvil -> tr("ANVIL: %s", AnvilConfig.title(reward.work)) to AnvilConfig.description(reward.work)
    }
    val legendary = relicId != null && GameEngine.isLegendary(relicId)
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = PixelShape(),
        border = if (legendary) BorderStroke(3.dp, tierColor(Tier.LEGENDARY)) else null,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (relicId != null) {
                RelicIcon(relicId, 40.dp, Modifier.padding(end = 10.dp), upgraded = reward is Reward.UpgradeRelic)
            }
            if (reward is Reward.Anvil) {
                val face = if (reward.work == Work.REFORGE) Die(0, DieType.STANDARD, 6)
                else Die(0, DieType.STANDARD, 5, stamp = reward.work)
                DieFace(face, 40.dp, Modifier.padding(end = 10.dp))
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
    Text(tr("CHOOSE A REWARD"), fontSize = 22.sp, fontWeight = FontWeight.Black, color = Palette.gold)
    game.rewards.forEachIndexed { index, reward -> RewardCard(game, reward) { onPick(index) } }
}

@Composable
fun ForgeOverlay(game: GameState, onPick: (Int) -> Unit) = Scrim {
    Text(tr("THE FORGE"), fontSize = 22.sp, fontWeight = FontWeight.Black, color = Palette.gold)
    Text(tr("Work one die face, or upgrade a die or relic."), fontSize = 13.sp, color = Palette.parchment)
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
    Text(tr("SHOP"), fontSize = 24.sp, fontWeight = FontWeight.Black, color = Palette.gold)
    Text(
        tr("GOLD %s · HP %s/%s", game.gold, game.playerHp, game.playerMaxHp),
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
                    Text(tr("EMPTY"), fontWeight = FontWeight.Black, color = Palette.stone)
                }
            } else {
                val relic = RelicConfig.all.getValue(id)
                Row(row, verticalAlignment = Alignment.CenterVertically) {
                    RelicIcon(id, 40.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text(tr(relic.title), fontWeight = FontWeight.Black, fontSize = 14.sp, color = tierColor(relic.tier))
                        Text(relic.description(false), fontSize = 11.sp, lineHeight = 13.sp, color = Palette.parchment)
                    }
                    Button(
                        onClick = { onBuy(slot) }, enabled = game.gold >= GameEngine.price(game, id),
                        shape = PixelShape(), contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.semantics { contentDescription = "Buy ${relic.title}" },
                    ) { Text(tr("%sg", GameEngine.price(game, id)), fontWeight = FontWeight.Black) }
                }
            }
        }
    }
    OutlinedButton(
        onClick = onReroll, enabled = GameEngine.canRerollShop(game),
        shape = PixelShape(), modifier = Modifier.fillMaxWidth().height(48.dp),
    ) { Text(tr("REROLL SHOP · %sg", GameEngine.rerollCost(game)), fontWeight = FontWeight.Black) }
    Button(onClick = onLeave, shape = PixelShape(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text(tr("LEAVE SHOP"), fontWeight = FontWeight.Black)
    }
}

fun unlockTitle(unlock: Unlock): String = unlock.hero?.let { tr(HeroConfig.all.getValue(it).title) }
    ?: tr(RelicConfig.all.getValue(unlock.relic!!).title)

@Composable
fun HelpOverlay(game: GameState, onClose: () -> Unit) = Scrim {
    if (game.relics.isNotEmpty()) {
        Text(tr("YOUR RELICS"), fontSize = 18.sp, fontWeight = FontWeight.Black, color = Palette.gold)
        Column(Modifier.fillMaxWidth()) {
            game.relics.forEach {
                val relic = RelicConfig.all.getValue(it)
                val better = it in game.upgradedRelics
                Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    RelicIcon(it, 30.dp, upgraded = better)
                    Text(
                        "${tr(relic.title)}${if (better) " +" else ""}: ${relic.description(better)}",
                        fontSize = 13.sp, lineHeight = 16.sp, color = Palette.parchment,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
    Text(tr("YOUR DICE"), fontSize = 18.sp, fontWeight = FontWeight.Black, color = Palette.gold)
    game.dice.filter { it.type != DieType.BONE }.forEach { die ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Faces.of(die).forEach { side ->
                DieFace(Die(die.id, die.type, side.value, stamp = side.stamp, upgraded = die.upgraded), 40.dp)
            }
        }
    }
    game.dice.flatMap { Faces.of(it) }.mapNotNull { it.stamp }.distinct().forEach {
        Text(
            "${tr(it.name)}: ${AnvilConfig.description(it)}", fontSize = 13.sp, lineHeight = 15.sp,
            fontWeight = FontWeight.Black, color = stampColor(it),
        )
    }
    RulesContent()
    Button(onClick = onClose, shape = PixelShape(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text(tr("BACK TO THE FIGHT"), fontWeight = FontWeight.Black)
    }
}

/** What to do now, over the enemy's half of the screen. */
@Composable
fun LessonCard(lesson: Lesson, nudged: Boolean, modifier: Modifier) {
    Column(
        modifier.fillMaxWidth().background(Color(0xF21C222E), PixelShape())
            .border(2.dp, Palette.gold, PixelShape())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(tr(lesson.title), fontSize = 15.sp, fontWeight = FontWeight.Black, color = Palette.gold)
        Text(tr(lesson.text), fontSize = 13.sp, lineHeight = 15.sp, color = Palette.parchment, textAlign = TextAlign.Center)
        if (nudged) {
            Text(
                tr(lesson.nudge), fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Black,
                color = Color(0xFFFF8A5A), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** The end of the guided fight, with the few things it did not show. */
@Composable
fun TutorialDone(onPlay: () -> Unit, onMenu: () -> Unit) = Scrim {
    Text(tr("YOU'RE READY"), fontSize = 26.sp, fontWeight = FontWeight.Black, color = Palette.gold)
    Text(
        tr(
            "A run is three zones, each ending in a boss. Win fights to pick new dice and relics.\n\n" +
                "In a real fight Knucklebones, the talking die, offers an extra die for the turn. " +
                "Roll a skull and it bites.\n\n" +
                "The ? button in a fight has every rule.",
        ),
        fontSize = 14.sp, lineHeight = 18.sp, color = Palette.parchment, textAlign = TextAlign.Center,
    )
    Button(onClick = onPlay, shape = PixelShape(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text(tr("START A RUN"), fontWeight = FontWeight.Black)
    }
    OutlinedButton(onClick = onMenu, shape = PixelShape(), modifier = Modifier.fillMaxWidth().height(48.dp)) {
        Text(tr("MENU"), fontWeight = FontWeight.Black)
    }
}

/** Combos and core rules, shared by the help overlay and the codex. */
@Composable
internal fun ColumnScope.RulesContent() {
    Text(tr("COMBOS"), fontSize = 22.sp, fontWeight = FontWeight.Black, color = Palette.gold)
    Text(tr("Two dice in one slot. Pair: 3+3. Run: 3+4."), fontSize = 13.sp, color = Palette.parchment)
    val rows = listOf(
        SlotType.ATTACK to tr("Pair pierces Shield · Run +%s damage", Rules.ATTACK_RUN_BONUS),
        SlotType.GUARD to tr("Pair heals %s · Run +1 Flip", Rules.GUARD_PAIR_HEAL),
        SlotType.EVADE to tr("Pair +%s%% dodge", Rules.EVADE_PAIR_BONUS),
        SlotType.CHARGE to tr("Pair +%s · Run +%s", Rules.CHARGE_PAIR_BONUS, Rules.CHARGE_RUN_BONUS),
    )
    rows.forEach { (slot, text) ->
        Card(Modifier.fillMaxWidth(), shape = PixelShape()) {
            Column(Modifier.padding(12.dp)) {
                Text(tr(slot.title), fontWeight = FontWeight.Black, color = Palette.slot(slot))
                Text(text, fontSize = 14.sp)
            }
        }
    }
    Text(
        tr(
            "Parry: Guard dice (plus Stone bonus) equal the hit. Dodge: (Evade total − speed) × %s%%. " +
                "Flip: turns a tray die to its opposite face. A full Charge meter stuns, though never twice in a row. " +
                "Knucklebones: a number on his die joins your hand for one turn; a skull bites. Each throw adds a skull until the next fight or bite.",
            Rules.EVADE_PERCENT_PER_PIP,
        ),
        fontSize = 13.sp, color = Palette.parchment,
    )
}
