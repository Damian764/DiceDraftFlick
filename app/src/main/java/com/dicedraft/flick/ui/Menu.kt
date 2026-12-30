package com.dicedraft.flick.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dicedraft.flick.GameViewModel
import com.dicedraft.flick.Screen
import com.dicedraft.flick.UiState
import com.dicedraft.flick.config.AnvilConfig
import com.dicedraft.flick.config.DiceConfig
import com.dicedraft.flick.config.EnemyConfig
import com.dicedraft.flick.config.HeroConfig
import com.dicedraft.flick.config.RelicConfig
import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.config.ZoneConfig
import com.dicedraft.flick.engine.Daily
import com.dicedraft.flick.feedback.Audio
import com.dicedraft.flick.feedback.Sfx
import com.dicedraft.flick.feedback.Track
import com.dicedraft.flick.engine.Progress
import com.dicedraft.flick.engine.RunOutcome
import com.dicedraft.flick.engine.RunRecord
import com.dicedraft.flick.engine.Settings
import com.dicedraft.flick.engine.Unlock
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private object NoHaptics : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

/** The whole app: the menu and its pages around the game. */
@Composable
fun App(viewModel: GameViewModel, audio: Audio? = null) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val settings = ui.progress.settings
    val game = ui.game
    val boss = game.enemy.id == ZoneConfig.of(game.zone).boss && !game.elite &&
        game.phase !in listOf(Phase.PATH, Phase.SHOP, Phase.EVENT, Phase.REWARD, Phase.ANVIL)
    val track = when {
        ui.screen != Screen.GAME -> Track.MENU
        game.phase == Phase.GAME_OVER -> null
        boss -> Track.BOSS
        else -> listOf(Track.ZONE1, Track.ZONE2, Track.ZONE3)[game.zone % 3]
    }
    SideEffect {
        audio?.soundOn = settings.sound
        audio?.musicOn = settings.music
        audio?.music(track)
    }
    val haptics = if (ui.progress.settings.haptics) LocalHapticFeedback.current else NoHaptics
    val menu = { viewModel.show(Screen.MENU) }
    CompositionLocalProvider(LocalHapticFeedback provides haptics, LocalAudio provides audio) {
        if (ui.screen != Screen.GAME && ui.screen != Screen.MENU) BackHandler(onBack = menu)
        Crossfade(ui.screen, animationSpec = tween(180), label = "screen") { screen ->
        when (screen) {
            Screen.GAME -> GameScreen(viewModel)
            Screen.MENU -> MainMenu(ui, viewModel::show, viewModel::dailyRun, viewModel::startTutorial)
            Screen.NEW_RUN -> Page("NEW RUN", menu) {
                val game = ui.game
                SeedPanel(game, ui.progress, confirm = inProgress(game), onNewRun = viewModel::newRun)
            }
            Screen.CODEX -> CodexPage(ui.progress, menu)
            Screen.UNLOCKS -> Page("UNLOCKS", menu) { Unlocks(ui.progress) }
            Screen.HISTORY -> Page("RUN HISTORY", menu) { History(ui, viewModel::newRun) }
            Screen.SETTINGS -> Page("SETTINGS", menu) {
                SettingsList(ui.progress.settings, viewModel::changeSettings, viewModel::resetProgress)
            }
        }
        }
    }
}

private fun inProgress(game: GameState) =
    game.phase != Phase.GAME_OVER && game.afterResolve != Phase.GAME_OVER && (game.zone > 0 || game.row > 0 || game.turn > 1)

private fun heroName(hero: HeroId) = HeroConfig.all.getValue(hero).title

@Composable
private fun MainMenu(ui: UiState, show: (Screen) -> Unit, daily: (String) -> Unit, tutorial: () -> Unit) {
    val game = ui.game
    // Someone who has never played is led to the tutorial, not to an untouched "continue".
    val newcomer = !ui.progress.tutorialSeen && ui.progress.runs == 0 && !inProgress(game)
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date()) }
    var armed by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Palette.night)) {
        // The backdrop ends at the characters' feet, so they stand on its floor.
        Box(Modifier.weight(1f).fillMaxWidth()) {
            DungeonBackdrop(Modifier.matchParentSize())
            Column(
                Modifier.fillMaxSize().statusBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(0.3f))
                Text("DICE-DRAFT", fontSize = 40.sp, fontWeight = FontWeight.Black, color = Palette.parchment)
                Text("FLICK", fontSize = 56.sp, fontWeight = FontWeight.Black, color = Palette.gold)
                Row(Modifier.weight(0.7f).fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    HeroArt(Modifier.weight(1f).heightIn(max = 110.dp).fillMaxHeight(), game.hero)
                    EnemyArt(game.enemy.id, Modifier.weight(1f).heightIn(max = 110.dp).fillMaxHeight())
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (newcomer) MenuItem("HOW TO PLAY", primary = true, onClick = tutorial)
                if (game.phase != Phase.GAME_OVER && !newcomer) {
                    MenuItem("CONTINUE", primary = true) { show(Screen.GAME) }
                    Text(
                        "${heroName(game.hero)} · Level ${game.level} · Zone ${game.zone + 1}, step ${game.row + 1} · " +
                            "HP ${game.playerHp}",
                        fontSize = 12.sp, color = Palette.parchment, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                MenuItem("NEW RUN", primary = game.phase == Phase.GAME_OVER) { show(Screen.NEW_RUN) }
                MenuItem(if (armed) "TAP AGAIN: ABANDONS RUN" else "DAILY RUN") {
                    if (inProgress(game) && !armed) armed = true else daily(today)
                }
                val best = ui.progress.dailyScore.takeIf { ui.progress.dailyDate == today }
                Text(
                    "Today: ${heroName(Daily.hero(today))}" +
                        (best?.let { " · your best $it" } ?: " · not played yet") +
                        (ui.progress.bestScore.takeIf { it > 0 }?.let { " · record $it" } ?: ""),
                    fontSize = 12.sp, color = Palette.parchment, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MenuItem("CODEX", Modifier.weight(1f)) { show(Screen.CODEX) }
                    MenuItem("UNLOCKS", Modifier.weight(1f)) { show(Screen.UNLOCKS) }
                }
                if (!newcomer) MenuItem("HOW TO PLAY", onClick = tutorial)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MenuItem("HISTORY", Modifier.weight(1f)) { show(Screen.HISTORY) }
                    MenuItem("SETTINGS", Modifier.weight(1f)) { show(Screen.SETTINGS) }
                }
            }
        }
    }
}

@Composable
private fun MenuItem(
    label: String, modifier: Modifier = Modifier.fillMaxWidth(), primary: Boolean = false, onClick: () -> Unit,
) {
    val audio = LocalAudio.current
    val tap = { audio?.play(Sfx.CLICK); onClick() }
    if (primary) {
        Button(tap, modifier.height(54.dp), shape = PixelShape()) {
            Text(label, fontSize = 18.sp, fontWeight = FontWeight.Black)
        }
    } else {
        OutlinedButton(tap, modifier.height(48.dp), shape = PixelShape()) {
            Text(label, fontWeight = FontWeight.Black)
        }
    }
}

/** Title, scrolling body and a back button within thumb reach. */
@Composable
private fun Page(
    title: String, onBack: () -> Unit,
    header: @Composable ColumnScope.() -> Unit = {},
    scrollKey: Any = title,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(Palette.night)
            .systemBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Palette.gold)
        header()
        key(scrollKey) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
        }
        OutlinedButton(onBack, Modifier.fillMaxWidth().height(48.dp), shape = PixelShape()) {
            Text("BACK", fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().background(Palette.panel, PixelShape()).padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(3.dp),
    content = content,
)

@Composable
private fun Title(text: String, color: Color = Palette.parchment) =
    Text(text, fontWeight = FontWeight.Black, color = color)

@Composable
private fun Detail(text: String) =
    Text(text, fontSize = 12.sp, lineHeight = 15.sp, color = Palette.parchment.copy(alpha = 0.8f))

private enum class CodexTab { ENEMIES, RELICS, DICE, RULES }

@Composable
private fun CodexPage(progress: Progress, onBack: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(CodexTab.ENEMIES) }
    Page(
        "CODEX", onBack,
        header = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CodexTab.entries.forEach { entry ->
                    Text(
                        entry.name, fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1,
                        textAlign = TextAlign.Center,
                        color = if (entry == tab) Palette.night else Palette.parchment,
                        modifier = Modifier.weight(1f)
                            .background(if (entry == tab) Palette.gold else Palette.panel, PixelShape())
                            .clickable { tab = entry }
                            .padding(vertical = 10.dp),
                    )
                }
            }
        },
        scrollKey = tab,
    ) {
        when (tab) {
            CodexTab.ENEMIES -> EnemyConfig.all.keys.forEach { EnemyEntry(it, progress) }
            CodexTab.RELICS -> {
                Detail("Found ${progress.seenRelics.size} of ${RelicId.entries.size}")
                RelicId.entries.forEach { RelicEntry(it, progress) }
            }
            CodexTab.DICE -> {
                Panel {
                    Title("FACE STAMPS", Palette.gold)
                    Detail("Work faces at a forge or as a fight reward.")
                    Work.entries.forEach { Detail("${AnvilConfig.title(it)}: ${AnvilConfig.description(it)}") }
                }
                (DieType.entries - DieType.BONE).forEach { type ->
                Panel {
                    Title("${type.name} DIE", Palette.die(type))
                    Detail(DiceConfig.description(type, false))
                    if (type != DieType.STANDARD) Detail("Upgraded: " + DiceConfig.description(type, true))
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DiceConfig.faces.getValue(type).forEachIndexed { i, face -> DieFace(Die(i, type, face), 30.dp) }
                    }
                }
                }
            }
            CodexTab.RULES -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { RulesContent() }
        }
    }
}

@Composable
private fun EnemyEntry(id: EnemyId, progress: Progress) {
    val enemy = EnemyConfig.all.getValue(id)
    val seen = id in progress.seenEnemies
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EnemyArt(id, Modifier.size(64.dp), animate = false, tint = if (seen) null else Palette.stone)
            Column(Modifier.padding(start = 10.dp)) {
                Title(if (seen) enemy.name else "???")
                Detail(if (seen) enemy.trait else "Not met yet.")
                if (seen && enemy.rule.isNotEmpty()) Detail("Boss rule: ${enemy.rule}")
                if (seen) Detail("Defeated ${progress.kills[id] ?: 0}")
            }
        }
        if (seen) enemy.pattern.forEach { Detail(moveLine(it)) }
    }
}

/** Base numbers: later fights and higher levels add damage. */
private fun moveLine(move: Intent): String {
    val parts = buildList {
        if (move.damage > 0) add("${move.damage} dmg")
        if (move.damage > 0 && !move.undodgeable) add("speed ${move.speed}")
        if (move.shield > 0) add("${move.shield} shield")
        if (move.unblockable) add("unblockable")
        if (move.undodgeable) add("undodgeable")
        if (move.interrupt > 0) add("deal ${move.interrupt} to interrupt")
        if (move.heal > 0) add("heals ${move.heal}")
        when (move.hex) {
            Hex.LOCK_SLOT -> add("locks a slot")
            Hex.FLIP_DIE -> add("flips a die")
            Hex.STEAL_DIE -> add("steals a die")
            Hex.CHILL -> add("chills a die")
            Hex.NONE -> Unit
        }
    }
    return "${move.name}: ${parts.joinToString(", ")}"
}

@Composable
private fun RelicEntry(id: RelicId, progress: Progress) {
    val relic = RelicConfig.all.getValue(id)
    val locked = Unlock.entries.find { it.relic == id && !progress.isOpen(it) }
    val found = id in progress.seenRelics
    val tier = relic.tier
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (locked == null && found) RelicIcon(id, 40.dp, Modifier.padding(end = 10.dp))
            Column {
                when {
                    locked != null -> {
                        Title("LOCKED", Palette.parchment.copy(alpha = 0.55f))
                        Detail("${locked.requirement} to unlock.")
                    }
                    found -> {
                        Title(relic.title, tierColor(tier))
                        Detail("${tier.name} · ${RelicConfig.price.getValue(tier)}g in shops")
                        Detail(relic.description(false))
                        Detail("Upgraded: ${relic.description(true)}")
                    }
                    else -> {
                        Title("???")
                        Detail("${tier.name} · not found yet.")
                    }
                }
            }
        }
    }
}

@Composable
private fun Unlocks(progress: Progress) {
    val open = Unlock.entries.count { progress.isOpen(it) }
    Detail("$open of ${Unlock.entries.size} earned · ${progress.totalKills} enemies defeated")
    Unlock.entries.forEach { unlock ->
        val done = progress.isOpen(unlock)
        val current = if (done) unlock.target else unlock.current(progress).coerceAtMost(unlock.target)
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                unlock.hero?.let { HeroArt(Modifier.padding(end = 10.dp).size(40.dp), it, animate = false) }
                Column(Modifier.weight(1f)) {
                    Title(
                        (if (unlock.hero != null) "Hero: " else "Relic: ") + unlockTitle(unlock),
                        if (done) Palette.gold else Palette.parchment,
                    )
                    Detail(unlock.requirement)
                }
                Text(
                    if (done) "DONE" else "$current/${unlock.target}",
                    fontWeight = FontWeight.Black, color = if (done) Palette.gold else Palette.parchment,
                )
            }
            Bar(current.toFloat() / unlock.target)
        }
    }
    Panel {
        Title("Difficulty level ${progress.maxLevel} of ${Rules.MAX_LEVEL} open", Palette.gold)
        Detail("Win a run on your highest level to open the next one.")
    }
}

@Composable
private fun Bar(fraction: Float) {
    Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(6.dp).background(Palette.stoneDark)) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Palette.gold))
    }
}

@Composable
private fun History(ui: UiState, replay: (String, HeroId, Int) -> Unit) {
    val progress = ui.progress
    Panel {
        Title("Runs ${progress.runs} · Wins ${progress.wins} · Furthest zone ${progress.bestZone}")
        Detail("Enemies defeated ${progress.totalKills} · Parries ${progress.parries} · Dodges ${progress.dodges}")
    }
    if (progress.history.isEmpty()) Detail("Finished runs will show up here.")
    var armed by remember { mutableStateOf<RunRecord?>(null) }
    var openRun by remember { mutableStateOf<RunRecord?>(null) }
    val date = remember { SimpleDateFormat("d MMM, HH:mm", Locale.ENGLISH) }
    progress.history.forEach { run ->
        val color = when (run.outcome) {
            RunOutcome.WON -> Palette.gold
            RunOutcome.DIED -> Palette.blood
            RunOutcome.ABANDONED -> Palette.stone
        }
        val result = when (run.outcome) {
            RunOutcome.WON -> "Cleared the dungeon"
            RunOutcome.DIED -> "Fell to ${EnemyConfig.all.getValue(run.enemy).name}, fight ${run.fight}"
            RunOutcome.ABANDONED -> "Abandoned at fight ${run.fight}"
        }
        Panel(
            Modifier.border(1.dp, color, PixelShape()).clickable(onClickLabel = "Run details") {
                openRun = if (openRun == run) null else run
                armed = null
            },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HeroArt(Modifier.padding(end = 10.dp).size(40.dp), run.hero, animate = false)
                Column {
                    Title(result, if (run.outcome == RunOutcome.ABANDONED) Palette.parchment else color)
                    Detail("${heroName(run.hero)} · Level ${run.level} · ${date.format(Date(run.endedAt))}")
                    if (run.score > 0) {
                        Detail("Score ${run.score}" + if (run.daily.isNotEmpty()) " · daily ${run.daily}" else "")
                    }
                }
            }
            if (openRun == run) {
                Detail("Seed ${run.seed}")
                if (run.relics.isEmpty()) Detail("No relics.")
                run.relics.toList().chunked(8).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { row.forEach { RelicIcon(it, 28.dp) } }
                }
                val confirm = inProgress(ui.game)
                Button(
                    onClick = {
                        if (confirm && armed != run) armed = run else replay(run.seed, run.hero, run.level)
                    },
                    modifier = Modifier.fillMaxWidth(), shape = PixelShape(),
                ) {
                    Text(
                        if (armed == run) "TAP AGAIN TO ABANDON CURRENT RUN" else "REPLAY THIS SEED",
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsList(settings: Settings, change: (Settings) -> Unit, reset: () -> Unit) {
    Toggle("Sound effects", "Dice, hits and jingles.", settings.sound) { change(settings.copy(sound = it)) }
    Toggle("Music", "Chiptune for the menu and each zone.", settings.music) { change(settings.copy(music = it)) }
    Toggle("Knucklebones talks", "The die has opinions.", settings.chatter) { change(settings.copy(chatter = it)) }
    Toggle("Vibration", "Haptic ticks and thuds.", settings.haptics) { change(settings.copy(haptics = it)) }
    Toggle("Screen shake", "Shake on heavy hits.", settings.shake) { change(settings.copy(shake = it)) }
    Toggle("Fast animations", "Turns resolve about twice as fast.", settings.fast) { change(settings.copy(fast = it)) }
    Toggle("Unlock everything", "All heroes, relics and levels. For testing.", settings.unlockAll) {
        change(settings.copy(unlockAll = it))
    }
    var armed by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = { if (armed) { reset(); armed = false } else armed = true },
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp), shape = PixelShape(),
    ) {
        Text(
            if (armed) "TAP AGAIN TO ERASE EVERYTHING" else "RESET PROGRESS",
            color = Palette.blood, fontWeight = FontWeight.Black,
        )
    }
    Detail("Erases unlocks, codex and run history. The current run and these settings stay.")
}

@Composable
private fun Toggle(title: String, detail: String, on: Boolean, change: (Boolean) -> Unit) {
    Panel(Modifier.clickable { change(!on) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Title(title)
                Detail(detail)
            }
            Switch(checked = on, onCheckedChange = change)
        }
    }
}
