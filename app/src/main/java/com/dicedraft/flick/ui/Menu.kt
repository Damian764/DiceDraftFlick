package com.dicedraft.flick.ui

import com.dicedraft.flick.engine.GameEngine
import com.dicedraft.flick.engine.Camp
import com.dicedraft.flick.engine.Lang
import com.dicedraft.flick.engine.tr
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
    Lang.use(ui.progress.settings.language)
    // Everything on screen is rebuilt when the language changes.
    key(Lang.polish) {
    CompositionLocalProvider(LocalHapticFeedback provides haptics, LocalAudio provides audio) {
        if (ui.screen != Screen.GAME && ui.screen != Screen.MENU) BackHandler(onBack = menu)
        Crossfade(ui.screen, animationSpec = tween(180), label = "screen") { screen ->
        when (screen) {
            Screen.GAME -> GameScreen(viewModel)
            Screen.MENU ->
                if (ui.progress.storySeen) MainMenu(ui, viewModel::show, viewModel::dailyRun, viewModel::startTutorial)
                else Story(viewModel::closeStory)
            Screen.NEW_RUN -> Page(tr("NEW RUN"), menu) {
                val game = ui.game
                SeedPanel(game, ui.progress, confirm = inProgress(game), onNewRun = viewModel::newRun)
            }
            Screen.CODEX -> CodexPage(ui.progress, menu)
            Screen.UNLOCKS -> Page(tr("UNLOCKS"), menu) { Unlocks(ui.progress) }
            Screen.CAMP -> Page(tr("CAMP"), menu) { CampContent(ui.progress, viewModel::buyCamp, viewModel::swapDice) }
            Screen.HISTORY -> Page(tr("RUN HISTORY"), menu) { History(ui, viewModel::newRun) }
            Screen.SETTINGS -> Page(tr("SETTINGS"), menu) {
                SettingsList(ui.progress.settings, viewModel::changeSettings, viewModel::resetProgress)
            }
        }
        }
    }
    }
}

private fun inProgress(game: GameState) =
    game.phase != Phase.GAME_OVER && game.afterResolve != Phase.GAME_OVER && (game.zone > 0 || game.row > 0 || game.turn > 1)

private fun heroName(hero: HeroId) = tr(HeroConfig.all.getValue(hero).title)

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
                if (ui.progress.runs > 0) {
                    Text(tr("LOOP %s", ui.progress.runs + 1), fontSize = 14.sp, fontWeight = FontWeight.Black, color = Palette.parchment)
                }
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
                if (newcomer) MenuItem(tr("HOW TO PLAY"), primary = true, onClick = tutorial)
                if (game.phase != Phase.GAME_OVER && !newcomer) {
                    MenuItem(tr("CONTINUE"), primary = true) { show(Screen.GAME) }
                    Text(
                        tr(
                            "%s · Level %s · Zone %s, step %s · HP %s",
                            heroName(game.hero), game.level, game.zone + 1, game.row + 1, game.playerHp,
                        ),
                        fontSize = 12.sp, color = Palette.parchment, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                MenuItem(tr("NEW RUN"), primary = game.phase == Phase.GAME_OVER) { show(Screen.NEW_RUN) }
                MenuItem(if (armed) tr("TAP AGAIN: ABANDONS RUN") else tr("DAILY RUN")) {
                    if (inProgress(game) && !armed) armed = true else daily(today)
                }
                val best = ui.progress.dailyScore.takeIf { ui.progress.dailyDate == today }
                Text(
                    tr("Today: %s", heroName(Daily.hero(today))) +
                        (best?.let { tr(" · your best %s", it) } ?: tr(" · not played yet")) +
                        (ui.progress.bestScore.takeIf { it > 0 }?.let { tr(" · record %s", it) } ?: ""),
                    fontSize = 12.sp, color = Palette.parchment, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MenuItem(tr("CAMP"), Modifier.weight(1f)) { show(Screen.CAMP) }
                    MenuItem(tr("CODEX"), Modifier.weight(1f)) { show(Screen.CODEX) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MenuItem(tr("UNLOCKS"), Modifier.weight(1f)) { show(Screen.UNLOCKS) }
                    if (!newcomer) MenuItem(tr("HOW TO PLAY"), Modifier.weight(1f), onClick = tutorial)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MenuItem(tr("HISTORY"), Modifier.weight(1f)) { show(Screen.HISTORY) }
                    MenuItem(tr("SETTINGS"), Modifier.weight(1f)) { show(Screen.SETTINGS) }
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
            Text(tr("BACK"), fontWeight = FontWeight.Black)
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
        tr("CODEX"), onBack,
        header = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CodexTab.entries.forEach { entry ->
                    Text(
                        tr(entry.name), fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1,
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
                Detail(tr("Found %s of %s", progress.seenRelics.size, RelicId.entries.size))
                // Legendaries first, so there is always something to chase.
                RelicId.entries.sortedByDescending { GameEngine.isLegendary(it) }.forEach { RelicEntry(it, progress) }
            }
            CodexTab.DICE -> {
                Panel {
                    Title(tr("FACE STAMPS"), Palette.gold)
                    Detail(tr("Work faces at a forge or as a fight reward."))
                    Work.entries.forEach { Detail("${AnvilConfig.title(it)}: ${AnvilConfig.description(it)}") }
                }
                (DieType.entries - DieType.BONE).forEach { type ->
                Panel {
                    Title(tr("DIE: %s", tr(type.name)), Palette.die(type))
                    Detail(DiceConfig.description(type, false))
                    if (type != DieType.STANDARD) Detail(tr("Upgraded: %s", DiceConfig.description(type, true)))
                    if (type in progress.lockedDice) Detail(tr("Sold at the camp."))
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DiceConfig.faces.getValue(type).forEachIndexed { i, face -> DieFace(Die(i, type, face), 30.dp) }
                    }
                }
                }
            }
            CodexTab.RULES -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Panel {
                    Title(tr("THE LOOP"), Palette.gold)
                    Detail(storyText())
                }
                RulesContent()
            }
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
                Title(if (seen) tr(enemy.name) else "???")
                Detail(if (seen) tr(enemy.trait) else tr("Not met yet."))
                if (seen && enemy.rule.isNotEmpty()) Detail(tr("Boss rule: %s", tr(enemy.rule)))
                if (seen) Detail(tr("Defeated %s", progress.kills[id] ?: 0))
            }
        }
        if (seen) enemy.pattern.forEach { Detail(moveLine(it)) }
    }
}

/** Base numbers: later fights and higher levels add damage. */
private fun moveLine(move: Intent): String {
    val parts = buildList {
        if (move.damage > 0) add(tr("%s dmg", move.damage))
        if (move.damage > 0 && !move.undodgeable) add(tr("speed %s", move.speed))
        if (move.shield > 0) add(tr("%s shield", move.shield))
        if (move.unblockable) add(tr("unblockable"))
        if (move.undodgeable) add(tr("undodgeable"))
        if (move.interrupt > 0) add(tr("deal %s to interrupt", move.interrupt))
        if (move.heal > 0) add(tr("heals %s", move.heal))
        when (move.hex) {
            Hex.LOCK_SLOT -> add(tr("locks a slot"))
            Hex.FLIP_DIE -> add(tr("flips a die"))
            Hex.STEAL_DIE -> add(tr("steals a die"))
            Hex.CHILL -> add(tr("chills a die"))
            Hex.NONE -> Unit
        }
    }
    return "${tr(move.name)}: ${parts.joinToString(", ")}"
}

@Composable
private fun RelicEntry(id: RelicId, progress: Progress) {
    val relic = RelicConfig.all.getValue(id)
    val locked = Unlock.entries.find { it.relic == id && !progress.isOpen(it) }
    val atCamp = Camp.locked(progress).any { it.relic == id }
    val found = id in progress.seenRelics
    val tier = relic.tier
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (locked == null && !atCamp && found) RelicIcon(id, 40.dp, Modifier.padding(end = 10.dp))
            Column {
                when {
                    atCamp -> {
                        Title(tr("LOCKED"), Palette.parchment.copy(alpha = 0.55f))
                        Detail(tr("Sold at the camp."))
                    }
                    locked != null -> {
                        Title(tr("LOCKED"), Palette.parchment.copy(alpha = 0.55f))
                        Detail(tr("%s to unlock.", tr(locked.requirement)))
                    }
                    found -> {
                        Title(tr(relic.title), tierColor(tier))
                        Detail(tr("%s · %sg in shops", tr(tier.name), RelicConfig.price.getValue(tier)))
                        Detail(relic.description(false))
                        Detail(tr("Upgraded: %s", relic.description(true)))
                    }
                    else -> {
                        Title("???")
                        Detail(tr("%s · not found yet.", tr(tier.name)))
                    }
                }
            }
        }
    }
}

@Composable
private fun Unlocks(progress: Progress) {
    val open = Unlock.entries.count { progress.isOpen(it) }
    Detail(tr("%s of %s earned · %s enemies defeated", open, Unlock.entries.size, progress.totalKills))
    Unlock.entries.forEach { unlock ->
        val done = progress.isOpen(unlock)
        val current = if (done) unlock.target else unlock.current(progress).coerceAtMost(unlock.target)
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                unlock.hero?.let { HeroArt(Modifier.padding(end = 10.dp).size(40.dp), it, animate = false) }
                Column(Modifier.weight(1f)) {
                    Title(
                        tr(if (unlock.hero != null) "Hero: %s" else "Relic: %s", unlockTitle(unlock)),
                        if (done) Palette.gold else Palette.parchment,
                    )
                    Detail(tr(unlock.requirement))
                }
                Text(
                    if (done) tr("DONE") else "$current/${unlock.target}",
                    fontWeight = FontWeight.Black, color = if (done) Palette.gold else Palette.parchment,
                )
            }
            Bar(current.toFloat() / unlock.target)
        }
    }
    Panel {
        Title(tr("Difficulty level %s of %s open", progress.maxLevel, Rules.MAX_LEVEL), Palette.gold)
        Detail(tr("Win a run on your highest level to open the next one."))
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
        Title(tr("Runs %s · Wins %s · Furthest zone %s", progress.runs, progress.wins, progress.bestZone))
        Detail(tr("Enemies defeated %s · Parries %s · Dodges %s", progress.totalKills, progress.parries, progress.dodges))
    }
    if (progress.history.isEmpty()) Detail(tr("Finished runs will show up here."))
    var armed by remember { mutableStateOf<RunRecord?>(null) }
    var openRun by remember { mutableStateOf<RunRecord?>(null) }
    val date = remember { SimpleDateFormat("d MMM, HH:mm", Locale(if (Lang.polish) "pl" else "en")) }
    progress.history.forEach { run ->
        val color = when (run.outcome) {
            RunOutcome.WON -> Palette.gold
            RunOutcome.DIED -> Palette.blood
            RunOutcome.ABANDONED -> Palette.stone
        }
        val result = when (run.outcome) {
            RunOutcome.WON -> tr("Cleared the dungeon")
            RunOutcome.DIED -> tr("Fell to %s, fight %s", tr(EnemyConfig.all.getValue(run.enemy).name), run.fight)
            RunOutcome.ABANDONED -> tr("Abandoned at fight %s", run.fight)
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
                    Detail(tr("%s · Level %s · %s", heroName(run.hero), run.level, date.format(Date(run.endedAt))))
                    if (run.score > 0) {
                        Detail(tr("Score %s", run.score) + if (run.daily.isNotEmpty()) tr(" · daily %s", run.daily) else "")
                    }
                }
            }
            if (openRun == run) {
                Detail(tr("Seed %s", run.seed))
                if (run.relics.isEmpty()) Detail(tr("No relics."))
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
                        if (armed == run) tr("TAP AGAIN TO ABANDON CURRENT RUN") else tr("REPLAY THIS SEED"),
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsList(settings: Settings, change: (Settings) -> Unit, reset: () -> Unit) {
    Toggle(tr("Sound effects"), tr("Dice, hits and jingles."), settings.sound) { change(settings.copy(sound = it)) }
    Toggle(tr("Music"), tr("Chiptune for the menu and each zone."), settings.music) { change(settings.copy(music = it)) }
    Toggle(tr("Knucklebones talks"), tr("The die has opinions."), settings.chatter) { change(settings.copy(chatter = it)) }
    Toggle(tr("Vibration"), tr("Haptic ticks and thuds."), settings.haptics) { change(settings.copy(haptics = it)) }
    Toggle(tr("Screen shake"), tr("Shake on heavy hits."), settings.shake) { change(settings.copy(shake = it)) }
    Toggle(tr("Fast animations"), tr("Turns resolve about twice as fast."), settings.fast) { change(settings.copy(fast = it)) }
    Toggle(tr("Unlock everything"), tr("All heroes, relics and levels. For testing."), settings.unlockAll) {
        change(settings.copy(unlockAll = it))
    }
    LanguageRow(settings.language) { change(settings.copy(language = it)) }
    var armed by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = { if (armed) { reset(); armed = false } else armed = true },
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp), shape = PixelShape(),
    ) {
        Text(
            if (armed) tr("TAP AGAIN TO ERASE EVERYTHING") else tr("RESET PROGRESS"),
            color = Palette.blood, fontWeight = FontWeight.Black,
        )
    }
    Detail(tr("Erases unlocks, codex and run history. The current run and these settings stay."))
}

@Composable
private fun LanguageRow(current: String, change: (String) -> Unit) {
    Panel {
        Title(tr("Language"))
        Detail(tr("Auto follows your phone."))
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("auto" to "Auto", "en" to "English", "pl" to "Polski").forEach { (code, label) ->
                Text(
                    label, fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, textAlign = TextAlign.Center,
                    color = if (code == current) Palette.night else Palette.parchment,
                    modifier = Modifier.weight(1f)
                        .background(if (code == current) Palette.gold else Palette.stoneDark, PixelShape())
                        .clickable { change(code) }
                        .padding(vertical = 10.dp),
                )
            }
        }
    }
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
