package com.dicedraft.flick.ui

import com.dicedraft.flick.engine.Camp
import com.dicedraft.flick.engine.tr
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
import androidx.compose.ui.draw.clip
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
import com.dicedraft.flick.engine.Fog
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

private fun describe(node: MapNode, game: GameState): Pair<String, String> {
    val enemy = EnemyConfig.all.getValue(node.enemy)
    return when (node.kind) {
        NodeKind.FIGHT -> tr(enemy.name) to tr(enemy.trait)
        NodeKind.ELITE -> tr("ELITE %s", tr(enemy.name)) to
            tr("%s A bit tougher. More gold, +%s max HP, rare relic.", tr(enemy.trait), Rules.ELITE_MAX_HP_REWARD)
        NodeKind.BOSS -> tr("BOSS: %s", tr(enemy.name)) to tr(enemy.trait)
        NodeKind.REST -> tr("Rest") to tr("Heal %s HP.", Rules.REST_HEAL)
        NodeKind.TRAIN -> tr("Train") to tr("+1 Flip in every fight from now on.")
        NodeKind.SHOP -> tr("Shop") to tr("Relics for sale. You have %s gold.", game.gold)
        NodeKind.FORGE -> tr("Forge") to tr("Upgrade a die or a relic.")
        NodeKind.EVENT -> tr("Unknown") to tr("Something is waiting. It may help, or it may cost you.")
        NodeKind.TREASURE -> tr("Treasure") to tr("+%s gold and heal %s.", Rules.TREASURE_GOLD, Rules.TREASURE_HEAL)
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
        MapFloor(game.zone % ZoneConfig.all.size, Modifier.matchParentSize().clip(PixelShape()))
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
            val lit = Fog.visible(game, node)
            val reachable = node in open
            val color = if (lit) colorOf(node.kind) else Palette.stone
            // Rooms left behind go dim, but stay solid so the paths do not show through.
            val faded = !(here || reachable || node.row > game.row)
            val edge = if (here) Palette.gold else color
            Box(
                Modifier
                    .offset(x(node) - NODE / 2, y(node) - NODE / 2)
                    .size(NODE)
                    .background(if (node == selected) Color(0xFF4A3A1C) else if (lit) Palette.panel else Color(0xF20A0C12), PixelShape())
                    .border(if (reachable || here) 3.dp else 1.dp, if (faded) edge.copy(alpha = 0.3f) else edge, PixelShape())
                    .semantics { contentDescription = "map ${node.row} ${node.col}" }
                    .clickable { onSelect(node) },
                contentAlignment = Alignment.Center,
            ) {
                val art = Modifier.size(NODE * 0.8f).alpha(if (faded) 0.35f else 1f)
                val room = roomSprite(node.kind)
                // A room in the dark is just a dark square.
                if (lit) {
                    if (room == null) EnemyArt(node.enemy, art, animate = false) else PixelSprite(room, art)
                }
            }
        }
    }
}

private fun levelText(level: Int) = when (level) {
    0 -> tr("Normal")
    1 -> tr("Enemies have more HP")
    2 -> tr("More HP and damage")
    3 -> tr("Also no healing after fights, -1 Flip")
    4 -> tr("Also shops charge more")
    5 -> tr("Also bosses have more HP")
    6 -> tr("Also you start with less HP")
    7 -> tr("Also enemies raise more Shield")
    else -> tr("Everything, and enemies hit harder still")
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
            Text(tr("SEED  %s", seed), fontWeight = FontWeight.Black, color = Palette.parchment, modifier = Modifier.weight(1f))
            OutlinedButton(shape = PixelShape(), onClick = { clipboard.setText(AnnotatedString(seed)); copied = true }) {
                Text(if (copied) tr("COPIED") else tr("COPY"))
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
                        if (open) tr(HeroConfig.all.getValue(id).title) else tr("LOCKED"), fontSize = 12.sp,
                        fontWeight = FontWeight.Black, color = Palette.parchment, maxLines = 1,
                    )
                }
            }
        }
        val picked = HeroConfig.all.getValue(hero)
        Text(tr("%s HP. %s", picked.hp, tr(picked.description)), fontSize = 12.sp, color = Palette.parchment)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val own = if (Camp.usesSecond(progress, hero)) picked.secondDice else picked.dice
            own.forEach { DieFace(Die(0, it, 6), 28.dp) }
            Text(tr("Starts with %s and %s.", tr(own[0].name), tr(own[1].name)), fontSize = 12.sp, color = Palette.parchment)
        }
        Unlock.entries.filter { it.hero != null && !progress.isOpen(it) }.forEach {
            Text(
                "${tr(HeroConfig.all.getValue(it.hero!!).title)}: ${tr(it.requirement)}",
                fontSize = 11.sp, color = Palette.parchment.copy(alpha = 0.6f),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(shape = PixelShape(), onClick = { level--; armed = false }, enabled = level > 0) { Text("-") }
            Text(
                tr("LEVEL %s: %s", level, levelText(level)), fontSize = 12.sp, color = Palette.gold,
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
            )
            OutlinedButton(shape = PixelShape(), onClick = { level++; armed = false }, enabled = level < unlocked) { Text("+") }
        }
        if (unlocked < Rules.MAX_LEVEL) {
            Text(tr("Win a run to unlock the next level."), fontSize = 11.sp, color = Palette.parchment.copy(alpha = 0.6f))
        }
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = Seeds.clean(it); armed = false },
            label = { Text(tr("Seed (blank = random)")) },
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
                    armed -> tr("TAP AGAIN TO ABANDON THIS RUN")
                    typed.isEmpty() -> tr("NEW RANDOM RUN")
                    else -> tr("PLAY SEED %s", typed)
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
        tr("ZONE %s: %s", game.zone + 1, tr(ZoneConfig.of(game.zone).title)),
        fontSize = 22.sp, fontWeight = FontWeight.Black, color = Palette.gold,
    )
    Text(
        tr("HP %s/%s · Gold %s · Seed %s", game.playerHp, game.playerMaxHp, game.gold, game.seed),
        fontSize = 12.sp, color = Palette.parchment,
    )
    if (seeds) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            SeedPanel(game, progress, confirm = true, onNewRun = onNewRun)
        }
        OutlinedButton(shape = PixelShape(), onClick = { seeds = false }, modifier = Modifier.fillMaxWidth()) { Text(tr("BACK TO THE MAP")) }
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
                Text(tr("Tap a node to see what is there."), fontSize = 13.sp, color = Palette.parchment)
            } else {
                val lit = Fog.visible(game, node)
                val (title, detail) =
                    if (lit) describe(node, game)
                    else tr("In the dark") to tr("Too far to see. Get closer, or find a Lantern.")
                Text(title, fontWeight = FontWeight.Black, color = if (lit) colorOf(node.kind) else Palette.parchment)
                Text(detail, fontSize = 12.sp, lineHeight = 15.sp, color = Palette.parchment, textAlign = TextAlign.Center)
            }
        }
        if (choosing) {
            Button(
                shape = PixelShape(), onClick = { onPick(index) },
                enabled = node != null && index >= 0,
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text(tr("GO"), fontWeight = FontWeight.Black) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(shape = PixelShape(), onClick = { seeds = true }, modifier = Modifier.weight(1f)) { Text(tr("HERO / NEW RUN")) }
            if (onClose != null) {
                OutlinedButton(shape = PixelShape(), onClick = onClose, modifier = Modifier.weight(1f)) { Text(tr("CLOSE MAP")) }
            } else {
                OutlinedButton(shape = PixelShape(), onClick = onMenu, modifier = Modifier.weight(1f)) { Text(tr("MAIN MENU")) }
            }
        }
    }
}
