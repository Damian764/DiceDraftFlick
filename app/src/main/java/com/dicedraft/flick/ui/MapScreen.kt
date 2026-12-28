package com.dicedraft.flick.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.config.EnemyConfig
import com.dicedraft.flick.config.HeroConfig
import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.config.ZoneConfig
import com.dicedraft.flick.engine.GameEngine
import com.dicedraft.flick.engine.MapGen
import com.dicedraft.flick.engine.Progress
import com.dicedraft.flick.engine.Unlock
import com.dicedraft.flick.engine.Seeds
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette

private val MAX_ROW = 66.dp
private val MAX_NODE = 48.dp

private fun colorOf(kind: NodeKind) = when (kind) {
    NodeKind.FIGHT -> Palette.parchment
    NodeKind.ELITE -> Color(0xFFFF6B4A)
    NodeKind.BOSS -> Palette.blood
    NodeKind.REST -> Color(0xFF6FCF7C)
    NodeKind.TRAIN -> Palette.charge
    NodeKind.FORGE -> Color(0xFFFF9A52)
    NodeKind.SHOP, NodeKind.TREASURE -> Palette.gold
    NodeKind.EVENT -> Palette.shield
}

private fun symbolOf(kind: NodeKind) = when (kind) {
    NodeKind.REST -> "REST"
    NodeKind.TRAIN -> "TRAIN"
    NodeKind.SHOP -> "SHOP"
    NodeKind.TREASURE -> "LOOT"
    NodeKind.FORGE -> "FORGE"
    NodeKind.EVENT -> "?"
    else -> null
}

private fun describe(node: MapNode, game: GameState): Pair<String, String> {
    val enemy = EnemyConfig.all.getValue(node.enemy)
    return when (node.kind) {
        NodeKind.FIGHT -> enemy.name to enemy.trait
        NodeKind.ELITE -> "ELITE ${enemy.name}" to
            "${enemy.trait} A bit tougher. More gold, +${Rules.ELITE_MAX_HP_REWARD} max HP, rare relic."
        NodeKind.BOSS -> "BOSS: ${enemy.name}" to enemy.trait
        NodeKind.REST -> "Rest" to "Heal ${Rules.REST_HEAL} HP."
        NodeKind.TRAIN -> "Train" to "+1 Flip in every fight from now on."
        NodeKind.SHOP -> "Shop" to "Relics for sale. You have ${game.gold} gold."
        NodeKind.FORGE -> "Forge" to "Upgrade a die or a relic."
        NodeKind.EVENT -> "Unknown" to "Something is waiting. It may help, or it may cost you."
        NodeKind.TREASURE -> "Treasure" to "+${Rules.TREASURE_GOLD} gold and heal ${Rules.TREASURE_HEAL}."
    }
}

/** Boss at the top, start at the bottom. */
@Composable
private fun RunMap(game: GameState, selected: MapNode?, modifier: Modifier, onSelect: (MapNode) -> Unit) {
    val map = MapGen.map(game.seed, game.zone)
    val open = if (game.phase == Phase.PATH) GameEngine.choices(game) else emptyList()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = maxWidth
        // Rows shrink to fit, so the buttons below never leave the screen.
        val ROW = minOf(MAX_ROW, maxHeight / map.size)
        val NODE = minOf(MAX_NODE, ROW - 5.dp)
        val top = (maxHeight - ROW * map.size) / 2
        fun x(node: MapNode) = width * ((node.col + 1f) / (map[node.row].size + 1f))
        fun y(node: MapNode) = top + ROW * (map.size - 1 - node.row) + ROW / 2
        Canvas(Modifier.matchParentSize()) {
            map.flatten().forEach { node ->
                node.next.forEach { col ->
                    val to = map[node.row + 1][col]
                    val live = node.row == game.row && node.col == game.col && to in open
                    drawLine(
                        if (live) Palette.gold else Color(0x55F4EBD8),
                        Offset(x(node).toPx(), y(node).toPx()), Offset(x(to).toPx(), y(to).toPx()),
                        strokeWidth = if (live) 4.dp.toPx() else 3.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                    )
                }
            }
        }
        map.flatten().forEach { node ->
            val here = node.row == game.row && node.col == game.col
            val reachable = node in open
            val color = colorOf(node.kind)
            Box(
                Modifier
                    .offset(x(node) - NODE / 2, y(node) - NODE / 2)
                    .size(NODE)
                    .alpha(if (here || reachable || node.row > game.row) 1f else 0.35f)
                    .background(if (node == selected) Color(0xFF4A3A1C) else Palette.panel, PixelShape())
                    .border(if (reachable || here) 3.dp else 1.dp, if (here) Palette.gold else color, PixelShape())
                    .semantics { contentDescription = "map ${node.row} ${node.col}" }
                    .clickable { onSelect(node) },
                contentAlignment = Alignment.Center,
            ) {
                val symbol = symbolOf(node.kind)
                if (symbol == null) {
                    EnemyArt(node.enemy, Modifier.size(NODE * 0.8f), animate = false)
                } else {
                    Text(symbol, fontSize = 10.sp, fontWeight = FontWeight.Black, color = color)
                }
            }
        }
    }
}

private fun levelText(level: Int) = when (level) {
    0 -> "Normal"
    1 -> "Enemies have more HP"
    2 -> "More HP and damage"
    3 -> "Also no healing after fights, -1 Flip"
    4 -> "Also shops charge more"
    5 -> "Also bosses have more HP"
    6 -> "Also you start with less HP"
    7 -> "Also enemies raise more Shield"
    else -> "Everything, and enemies hit harder still"
}

/** Seed of this run, and starting another one. [confirm] guards a run in progress. */
@Composable
fun SeedPanel(game: GameState, progress: Progress, confirm: Boolean, onNewRun: (String, HeroId, Int) -> Unit) {
    val unlocked = progress.maxLevel
    val seed = game.seed
    var hero by remember { mutableStateOf(game.hero.takeIf { progress.isOpen(it) } ?: HeroId.KNIGHT) }
    var level by remember { mutableStateOf(game.level.coerceAtMost(unlocked)) }
    var typed by remember { mutableStateOf("") }
    var armed by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("SEED  $seed", fontWeight = FontWeight.Black, color = Palette.parchment, modifier = Modifier.weight(1f))
            OutlinedButton(shape = PixelShape(), onClick = { clipboard.setText(AnnotatedString(seed)); copied = true }) {
                Text(if (copied) "COPIED" else "COPY")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroId.entries.forEach { id ->
                val open = progress.isOpen(id)
                Column(
                    Modifier.weight(1f)
                        .background(if (id == hero) Color(0xFF4A3A1C) else Palette.panel, PixelShape())
                        .border(2.dp, if (id == hero) Palette.gold else Palette.stone, PixelShape())
                        .clickable(enabled = open) { hero = id; armed = false }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    HeroArt(Modifier.size(56.dp).alpha(if (open) 1f else 0.25f), id, animate = false)
                    Text(
                        if (open) HeroConfig.all.getValue(id).title else "LOCKED", fontSize = 12.sp,
                        fontWeight = FontWeight.Black, color = Palette.parchment, maxLines = 1,
                    )
                }
            }
        }
        val picked = HeroConfig.all.getValue(hero)
        Text("${picked.hp} HP. ${picked.description}", fontSize = 12.sp, color = Palette.parchment)
        Unlock.entries.filter { it.hero != null && !progress.isOpen(it) }.forEach {
            Text(
                "${HeroConfig.all.getValue(it.hero!!).title}: ${it.requirement}",
                fontSize = 11.sp, color = Palette.parchment.copy(alpha = 0.6f),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(shape = PixelShape(), onClick = { level--; armed = false }, enabled = level > 0) { Text("-") }
            Text(
                "LEVEL $level: ${levelText(level)}", fontSize = 12.sp, color = Palette.gold,
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
            )
            OutlinedButton(shape = PixelShape(), onClick = { level++; armed = false }, enabled = level < unlocked) { Text("+") }
        }
        if (unlocked < Rules.MAX_LEVEL) {
            Text("Win a run to unlock the next level.", fontSize = 11.sp, color = Palette.parchment.copy(alpha = 0.6f))
        }
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = Seeds.clean(it); armed = false },
            label = { Text("Seed (blank = random)") },
            singleLine = true,
            shape = PixelShape(),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            shape = PixelShape(), onClick = { if (confirm && !armed) armed = true else onNewRun(typed, hero, level) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(
                when {
                    armed -> "TAP AGAIN TO ABANDON THIS RUN"
                    typed.isEmpty() -> "NEW RANDOM RUN"
                    else -> "PLAY SEED $typed"
                },
                fontWeight = FontWeight.Black,
            )
        }
    }
}

/**
 * The map. Between fights it is where the next node is chosen; during a fight
 * it can be opened to plan ahead and to manage seeds.
 */
@Composable
fun MapOverlay(
    game: GameState,
    onPick: (Int) -> Unit,
    onNewRun: (String, HeroId, Int) -> Unit,
    progress: Progress,
    onMenu: () -> Unit,
    onClose: (() -> Unit)?,
) = Column(
    Modifier.fillMaxSize().background(Palette.night)
        // Nothing behind the map can be touched.
        .pointerInput(Unit) { detectTapGestures { } }
        .systemBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
) {
    var selected by remember(game.zone, game.row, game.col, game.seed) { mutableStateOf<MapNode?>(null) }
    var seeds by remember { mutableStateOf(false) }
    val choosing = game.phase == Phase.PATH
    Text(
        "ZONE ${game.zone + 1}: ${ZoneConfig.of(game.zone).title}",
        fontSize = 22.sp, fontWeight = FontWeight.Black, color = Palette.gold,
    )
    Text(
        "HP ${game.playerHp}/${game.playerMaxHp} · Gold ${game.gold} · Seed ${game.seed}",
        fontSize = 12.sp, color = Palette.parchment,
    )
    if (seeds) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            SeedPanel(game, progress, confirm = true, onNewRun = onNewRun)
        }
        OutlinedButton(shape = PixelShape(), onClick = { seeds = false }, modifier = Modifier.fillMaxWidth()) { Text("BACK TO THE MAP") }
    } else {
        RunMap(game, selected, Modifier.weight(1f)) { selected = it }

        val node = selected
        val index = if (choosing) GameEngine.choices(game).indexOf(node) else -1
        Column(
            Modifier.fillMaxWidth().heightIn(min = 62.dp)
                .background(Palette.panel, PixelShape()).padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (node == null) {
                Text("Tap a node to see what is there.", fontSize = 13.sp, color = Palette.parchment)
            } else {
                val (title, detail) = describe(node, game)
                Text(title, fontWeight = FontWeight.Black, color = colorOf(node.kind))
                Text(detail, fontSize = 12.sp, lineHeight = 15.sp, color = Palette.parchment, textAlign = TextAlign.Center)
            }
        }
        if (choosing) {
            Button(
                shape = PixelShape(), onClick = { onPick(index) },
                enabled = node != null && index >= 0,
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text("GO", fontWeight = FontWeight.Black) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(shape = PixelShape(), onClick = { seeds = true }, modifier = Modifier.weight(1f)) { Text("HERO / NEW RUN") }
            if (onClose != null) {
                OutlinedButton(shape = PixelShape(), onClick = onClose, modifier = Modifier.weight(1f)) { Text("CLOSE MAP") }
            } else {
                OutlinedButton(shape = PixelShape(), onClick = onMenu, modifier = Modifier.weight(1f)) { Text("MAIN MENU") }
            }
        }
    }
}
