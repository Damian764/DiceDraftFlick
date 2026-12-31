package com.dicedraft.flick.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.config.DiceConfig
import com.dicedraft.flick.config.HeroConfig
import com.dicedraft.flick.config.RelicConfig
import com.dicedraft.flick.engine.Camp
import com.dicedraft.flick.engine.CampItem
import com.dicedraft.flick.engine.Npc
import com.dicedraft.flick.engine.Progress
import com.dicedraft.flick.engine.tr
import com.dicedraft.flick.model.Die
import com.dicedraft.flick.model.NodeKind
import com.dicedraft.flick.ui.theme.Palette

/** The one place time does not touch: whoever was rescued waits here and sells what they know. */
@Composable
internal fun ColumnScope.CampContent(progress: Progress, buy: (CampItem) -> Unit, swap: (CampItem) -> Unit) {
    var picked by rememberSaveable {
        mutableStateOf(Npc.entries.firstOrNull { Camp.isRescued(progress, it) } ?: Npc.SMITH)
    }
    Text(
        tr("ECHOES: %s", progress.echoes), fontSize = 18.sp, fontWeight = FontWeight.Black, color = Palette.shield,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
    )
    Box(Modifier.fillMaxWidth().height(150.dp)) {
        DungeonBackdrop(Modifier.matchParentSize())
        Row(Modifier.matchParentSize().padding(bottom = 10.dp), verticalAlignment = Alignment.Bottom) {
            Person(progress, Npc.SMITH, picked) { picked = it }
            roomSprite(NodeKind.REST)?.let { PixelSprite(it, Modifier.weight(0.8f).height(64.dp)) }
            Person(progress, Npc.GAMBLER, picked) { picked = it }
            Person(progress, Npc.COLLECTOR, picked) { picked = it }
        }
    }
    val here = Camp.isRescued(progress, picked)
    Column(
        Modifier.fillMaxWidth().background(Palette.panel, PixelShape()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(tr(picked.title), fontWeight = FontWeight.Black, color = Palette.gold)
        Text(
            if (here) tr(picked.line) else tr("Not rescued yet. Look for them in ? rooms and take their offer."),
            fontSize = 13.sp, lineHeight = 16.sp, color = Palette.parchment,
        )
    }
    CampItem.entries.filter { it.npc == picked }.forEach { Goods(progress, it, buy, swap) }
    Text(
        tr("Every run leaves Echoes behind. Spend them here; what you buy can show up in later runs."),
        fontSize = 12.sp, lineHeight = 15.sp, color = Palette.parchment.copy(alpha = 0.7f),
    )
}

@Composable
private fun RowScope.Person(progress: Progress, npc: Npc, picked: Npc, onPick: (Npc) -> Unit) {
    val here = Camp.isRescued(progress, npc)
    Box(
        Modifier.weight(1f).height(96.dp)
            .border(2.dp, if (npc == picked) Palette.gold else Color.Transparent, PixelShape())
            .semantics { contentDescription = "camp ${npc.name.lowercase()}" }
            .clickable { onPick(npc) }
            .padding(6.dp),
    ) {
        // Someone still lost in the dungeon is only a shape.
        PixelSprite(npcSprite(npc), Modifier.matchParentSize(), tint = if (here) null else Color(0x66000000))
    }
}

/** One thing for sale: a relic or a new die, with its price. */
@Composable
private fun Goods(progress: Progress, item: CampItem, buy: (CampItem) -> Unit, swap: (CampItem) -> Unit) {
    val owned = Camp.owns(progress, item)
    Row(
        Modifier.fillMaxWidth().background(Palette.panel, PixelShape()).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item.relic?.let { RelicIcon(it, 40.dp) }
        item.die?.let { DieFace(Die(0, it, 6), 40.dp) }
        item.set?.let { hero -> HeroArt(Modifier.size(40.dp), hero, animate = false) }
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            val relic = item.relic?.let { RelicConfig.all.getValue(it) }
            val hero = item.set?.let { HeroConfig.all.getValue(it) }
            Text(
                when {
                    relic != null -> tr(relic.title)
                    hero != null -> tr("%s: second dice", tr(hero.title))
                    else -> tr("DIE: %s", tr(item.die!!.name))
                },
                fontSize = 14.sp, fontWeight = FontWeight.Black, color = Palette.parchment,
            )
            Text(
                when {
                    relic != null -> relic.description(false)
                    hero != null -> tr(
                        "Start with %s and %s instead of %s and %s.",
                        tr(hero.secondDice[0].name), tr(hero.secondDice[1].name),
                        tr(hero.dice[0].name), tr(hero.dice[1].name),
                    )
                    else -> DiceConfig.description(item.die!!, false)
                },
                fontSize = 12.sp, lineHeight = 14.sp, color = Palette.parchment.copy(alpha = 0.8f),
            )
        }
        if (owned && item.set != null) {
            OutlinedButton(onClick = { swap(item) }, shape = PixelShape()) {
                Text(if (Camp.usesSecond(progress, item.set)) tr("IN USE") else tr("USE"), fontWeight = FontWeight.Black)
            }
        } else if (owned) {
            Text(tr("OWNED"), fontWeight = FontWeight.Black, color = Palette.gold)
        } else {
            Button(onClick = { buy(item) }, enabled = Camp.canBuy(progress, item), shape = PixelShape()) {
                Text(tr("BUY · %s", item.price), fontWeight = FontWeight.Black)
            }
        }
    }
}
