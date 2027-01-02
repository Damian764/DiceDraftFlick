package com.dicedraft.flick

import com.dicedraft.flick.engine.Npc
import com.dicedraft.flick.engine.CampItem
import com.dicedraft.flick.engine.Settings
import com.dicedraft.flick.engine.Lang
import android.app.Application
import android.os.Looper
import java.time.Duration
import org.robolectric.Shadows.shadowOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.dicedraft.flick.config.EventId
import com.dicedraft.flick.engine.Faces
import com.dicedraft.flick.engine.GameEngine
import com.dicedraft.flick.engine.Progress
import com.dicedraft.flick.engine.ProgressCodec
import com.dicedraft.flick.engine.RunOutcome
import com.dicedraft.flick.engine.RunRecord
import com.dicedraft.flick.engine.SaveCodec
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.App
import com.dicedraft.flick.ui.GameScreen
import com.dicedraft.flick.ui.theme.DiceDraftTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders the real screen from a prepared save file. Images land in build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xhdpi")
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()

    @After fun english() { Lang.polish = false }

    private fun polish() = sample().copy(settings = Settings(language = "pl"))

    private fun capture(name: String, state: GameState, then: () -> Unit = {}) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        File(app.filesDir, "run.save").writeText(SaveCodec.encode(state))
        val viewModel = GameViewModel(app)
        compose.mainClock.autoAdvance = false
        compose.setContent { DiceDraftTheme { GameScreen(viewModel) } }
        compose.mainClock.advanceTimeBy(2500)
        then()
        compose.mainClock.advanceTimeBy(800)
        compose.onRoot().captureRoboImage("build/screens/$name.png")
    }

    @Test fun event() = capture("28-event", drafting().copy(phase = Phase.EVENT, event = EventId.GAMBLER, gold = 40))

    @Test fun eventResult() = capture(
        "29-event-result",
        drafting().copy(phase = Phase.EVENT, event = EventId.SPRING, eventResult = "Healed 14 HP."),
    )

    @Test fun eventRescue() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        File(app.filesDir, "progress.save").writeText(ProgressCodec.encode(campers()))
        capture("73-event-rescue", drafting().copy(phase = Phase.EVENT, event = EventId.SMITH, eventResult = "Healed 14 HP."))
    }

    private fun fallen() = drafting().copy(
        phase = Phase.GAME_OVER, victory = false, kills = 7, damageDealt = 412, bestTurn = 31,
        turnsPlayed = 29, gold = 54, playerHp = 0,
    ).let { it.copy(enemy = it.enemy.copy(hp = 6)) }

    @Test fun runEnd() = capture("30-run-end", fallen())

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallRunEnd() = capture("31-run-end-small", fallen())

    /** Frames from the middle of a resolving turn, to see the effects. */
    @Test fun impact() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val state = drafting().put(0, SlotType.ATTACK).put(1, SlotType.ATTACK).put(2, SlotType.GUARD)
        File(app.filesDir, "run.save").writeText(SaveCodec.encode(state))
        val viewModel = GameViewModel(app)
        compose.mainClock.autoAdvance = false
        compose.setContent { DiceDraftTheme { GameScreen(viewModel) } }
        compose.mainClock.advanceTimeBy(2500)
        compose.runOnUiThread { viewModel.endTurn() }
        fun run(millis: Long) {
            repeat((millis / 50).toInt()) {
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
                compose.mainClock.advanceTimeBy(50)
            }
        }
        run(350)
        compose.onRoot().captureRoboImage("build/screens/32-impact.png")
        run(700)
        compose.onRoot().captureRoboImage("build/screens/33-impact-later.png")
    }

    private fun forged() = drafting().let { s ->
        val stamps = listOf(Work.EMBER, Work.COIN, Work.ECHO, Work.WARD)
        s.copy(
            dice = s.dice.mapIndexed { i, d -> Faces.forge(d, 5, stamps[i % 4]).let { Faces.forge(it, 0, Work.REFORGE) } },
        )
    }

    @Test fun anvil() = capture("34-anvil", forged().copy(phase = Phase.ANVIL, anvil = Work.SPARK))

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallAnvil() = capture("35-anvil-small", forged().copy(phase = Phase.ANVIL, anvil = Work.REFORGE))

    @Test fun stampedFight() = capture(
        "36-stamped",
        forged().let { s -> s.copy(dice = s.dice.map { Faces.show(it, 5) }) },
    )

    @Test fun anvilReward() = capture(
        "37-anvil-reward",
        drafting().copy(
            phase = Phase.REWARD,
            rewards = listOf(
                Reward.NewDie(DieType.FROST), Reward.NewRelic(RelicId.GEMINI), Reward.NewRelic(RelicId.FULL_HOUSE),
                Reward.Anvil(Work.ECHO),
            ),
        ),
    )

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun bossRule() = capture(
        "38-boss-rule",
        drafting().let { it.copy(enemy = it.enemy.copy(id = EnemyId.DRAKE, name = "Ember Drake"), zone = 2, turn = 2) },
    )

    @Test fun victory() = capture("39-victory", fallen().copy(victory = true, zone = 2, playerHp = 12))

    private fun gambling() = drafting().let {
        it.copy(hunger = 4, throws = 3, dice = it.dice + Die(100, DieType.BONE, 7) + Die(101, DieType.BONE, 3))
    }

    @Test fun bones() = capture("40-bones", gambling())

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallBones() = capture("41-bones-small", gambling().let { it.copy(dice = it.dice + Die(102, DieType.BONE, 9) + Die(4, DieType.STANDARD, 2)) })

    @Test fun tossing() = capture("42-toss", drafting().copy(hunger = 3)) {
        compose.onNodeWithContentDescription("Knucklebones, 3 in 6 to bite").performClick()
        compose.mainClock.advanceTimeBy(200)
    }

    @Test fun tossed() = capture("43-tossed", drafting().copy(hunger = 3)) {
        compose.onNodeWithContentDescription("Knucklebones, 3 in 6 to bite").performClick()
        compose.mainClock.advanceTimeBy(1200)
    }

    /** The whole app, starting on the menu, with some history behind it. */
    private fun menu(name: String, progress: Progress = sample(), turn: Int = 3, then: () -> Unit = {}) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        File(app.filesDir, "run.save").writeText(SaveCodec.encode(drafting().copy(turn = turn)))
        File(app.filesDir, "progress.save").writeText(ProgressCodec.encode(progress))
        val viewModel = GameViewModel(app)
        compose.mainClock.autoAdvance = false
        compose.setContent { DiceDraftTheme { App(viewModel) } }
        compose.mainClock.advanceTimeBy(500)
        then()
        compose.mainClock.advanceTimeBy(800)
        compose.onRoot().captureRoboImage("build/screens/$name.png")
    }

    private fun tutorial(name: String, then: (GameViewModel) -> Unit = {}) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = GameViewModel(app)
        compose.mainClock.autoAdvance = false
        compose.setContent { DiceDraftTheme { App(viewModel) } }
        compose.runOnUiThread { viewModel.startTutorial() }
        compose.mainClock.advanceTimeBy(2500)
        then(viewModel)
        compose.mainClock.advanceTimeBy(1500)
        compose.onRoot().captureRoboImage("build/screens/$name.png")
    }

    /** Plays [count] lessons the right way, waiting for each turn to resolve. */
    private fun playLessons(viewModel: GameViewModel, count: Int) {
        val moves = listOf(
            listOf(0 to SlotType.ATTACK, 1 to SlotType.ATTACK),
            listOf(0 to SlotType.GUARD, 1 to SlotType.GUARD),
            listOf(0 to SlotType.GUARD, 1 to SlotType.GUARD),
            listOf(0 to SlotType.ATTACK, 2 to SlotType.ATTACK),
            listOf(0 to SlotType.EVADE),
            listOf(),
            listOf(0 to SlotType.CHARGE),
            listOf(0 to SlotType.ATTACK, 1 to SlotType.ATTACK),
        )
        for (index in 0 until count) {
            compose.runOnUiThread {
                if (index == 5) { viewModel.selectDie(0); viewModel.flip() }
                moves[index].forEach { (die, slot) -> check(viewModel.assign(die, slot)) }
                viewModel.endTurn()
            }
            repeat(100) {
                compose.mainClock.advanceTimeBy(100)
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
            }
        }
    }

    @Test fun tutorialStart() = tutorial("44-tutorial")

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun tutorialNudge() = tutorial("45-tutorial-nudge-small") { viewModel ->
        compose.runOnUiThread { viewModel.endTurn() }
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun tutorialFlip() = tutorial("46-tutorial-flip-small") { viewModel ->
        playLessons(viewModel, 5)
        check(viewModel.ui.value.lesson == 5) { "stuck at ${viewModel.ui.value.lesson}" }
        compose.runOnUiThread { viewModel.selectDie(0) }
    }

    @Test fun tutorialDone() = tutorial("47-tutorial-done") { viewModel ->
        playLessons(viewModel, 8)
        check(viewModel.ui.value.tutorialOver) { "stuck at ${viewModel.ui.value.lesson}" }
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun newcomerMenu() = menu("48-menu-newcomer-small", Progress(storySeen = true), turn = 1)

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun story() = menu("61-story-small", Progress(), turn = 1)

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishStory() = menu("62-pl-story-small", Progress(settings = Settings(language = "pl")), turn = 1)

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishMap() = polishCapture("63-pl-map-small", drafting().copy(phase = Phase.PATH)) {
        compose.onNodeWithContentDescription("map 1 0").performClick()
    }

    @Test fun frozenMap() = capture("64-map-zone2", drafting().copy(phase = Phase.PATH, zone = 1))

    @Test fun emberMap() = capture("65-map-zone3", drafting().copy(phase = Phase.PATH, zone = 2, row = 4))

    private fun sample() = Progress(
        storySeen = true,
        unlockedLevel = 1, runs = 4, wins = 1, bestFight = 21, bestZone = 3, parries = 3, dodges = 7,
        kills = mapOf(EnemyId.GOBLIN to 6, EnemyId.JINX to 4, EnemyId.THORNBACK to 2),
        seenEnemies = setOf(EnemyId.GOBLIN, EnemyId.JINX, EnemyId.THORNBACK),
        seenRelics = setOf(RelicId.MOMENTUM, RelicId.VITALITY),
        history = listOf(
            RunRecord(0, "K7M2QX", HeroId.ROGUE, 1, RunOutcome.DIED, 4, EnemyId.GOBLIN, setOf(RelicId.VITALITY)),
            RunRecord(0, "7", HeroId.KNIGHT, 0, RunOutcome.WON, 6, EnemyId.WARDEN, setOf(RelicId.MOMENTUM)),
            RunRecord(0, "ABC", HeroId.KNIGHT, 0, RunOutcome.ABANDONED, 2, EnemyId.JINX, emptySet()),
        ),
    )

    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
        compose.mainClock.advanceTimeBy(500)
    }

    @Test fun mainMenu() = menu("15-menu")

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallMenu() = menu("16-menu-small")

    @Test fun codex() = menu("17-codex") { tap("CODEX") }

    @Test fun codexRelics() = menu("18-codex-relics") { tap("CODEX"); tap("RELICS") }

    @Test fun unlocks() = menu("19-unlocks") { tap("UNLOCKS") }

    @Test fun history() = menu("20-history") {
        tap("HISTORY")
        tap("Cleared the dungeon")
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun settings() = menu("21-settings") { tap("SETTINGS") }

    @Test fun continueRun() = menu("22-continue") { tap("CONTINUE") }

    private fun shopping() = drafting().copy(
        phase = Phase.SHOP, gold = 90, relics = setOf(RelicId.VITALITY),
        shop = listOf(RelicId.MOMENTUM, null, RelicId.DOUBLE_DOWN, RelicId.EMBERS, RelicId.SNAKE_EYES),
    )

    @Test fun shop() = capture("23-shop", shopping())

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallShop() = capture("24-shop-small", shopping())

    @Test fun forge() = capture(
        "25-forge",
        drafting().copy(
            phase = Phase.FORGE,
            rewards = listOf(Reward.UpgradeDie(0, DieType.STANDARD), Reward.UpgradeRelic(RelicId.LEECH)),
        ),
    )

    /** Special dice, many relics, a die selected: the busiest the fight screen gets. */
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun busy() {
        val s = drafting()
        val types = listOf(DieType.EMBER, DieType.PRISM, DieType.VAMPIRE, DieType.STONE, DieType.GALE)
        val faces = listOf(5, 2, 6, 3, 4)
        capture(
            "26-busy",
            s.copy(
                zone = 1, row = 4, relics = RelicId.entries.take(7).toSet(), upgradedRelics = setOf(RelicId.MOMENTUM),
                enemy = s.enemy.copy(id = EnemyId.WRAITH, name = "Frost Wraith", intent = Intent("CHILL TOUCH", 13, hex = Hex.CHILL, speed = 3)),
                dice = types.mapIndexed { i, t -> Die(i, t, faces[i], upgraded = i == 0, bonus = if (i == 0) 1 else 0) },
            ),
        ) { compose.onNodeWithContentDescription("vampire die showing 6").performClick() }
    }

    @Test fun lastBoss() {
        val s = drafting()
        capture(
            "27-drake",
            s.copy(
                zone = 2, row = 9,
                enemy = s.enemy.copy(id = EnemyId.DRAKE, name = "Ember Drake", intent = Intent("DRAGONFIRE", 34, undodgeable = true, unblockable = true)),
            ),
        )
    }

    private fun drafting(): GameState {
        var s = GameEngine.newRun(7)
        repeat(2) { s = GameEngine.reduce(s, Action.Advance).state }
        return s.copy(dice = s.dice.mapIndexed { i, d -> d.copy(face = listOf(4, 3, 6, 2)[i]) })
    }

    private fun GameState.put(id: Int, slot: SlotType) =
        GameEngine.reduce(this, Action.Assign(id, slot)).state

    // The same screens in Polish, mostly on the narrow phone where long words would not fit.
    private fun polishCapture(name: String, state: GameState, then: () -> Unit = {}) {
        Lang.polish = true
        capture(name, state, then)
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishFight() = polishCapture("49-pl-fight-small", drafting().put(0, SlotType.ATTACK).put(1, SlotType.GUARD))

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishShop() = polishCapture("50-pl-shop-small", shopping())

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishRunEnd() = polishCapture("51-pl-run-end-small", fallen())

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishBones() = polishCapture("52-pl-bones-small", gambling())

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishAnvil() = polishCapture("53-pl-anvil-small", forged().copy(phase = Phase.ANVIL, anvil = Work.REFORGE))

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishEvent() = polishCapture("54-pl-event-small", drafting().copy(phase = Phase.EVENT, event = EventId.GAMBLER, gold = 40))

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishMenu() = menu("55-pl-menu-small", polish())

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishSettings() = menu("56-pl-settings-small", polish()) { tap("USTAWIENIA") }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishCodex() = menu("57-pl-codex-small", polish()) { tap("KODEKS") }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishNewRun() = menu("58-pl-new-run-small", polish()) { tap("NOWA WYPRAWA") }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishTutorial() {
        Lang.phonePolish = true
        try {
            tutorial("59-pl-tutorial-small") { viewModel -> compose.runOnUiThread { viewModel.endTurn() } }
        } finally {
            Lang.phonePolish = false
        }
    }

    /** Picking Polski in Settings turns the screen Polish at once. Tall, so nothing needs scrolling. */
    @Test @Config(qualifiers = "w360dp-h1100dp-xhdpi")
    fun languageSwitch() = menu("60-language-switch") {
        tap("SETTINGS")
        tap("Polski")
        compose.onNodeWithText("Język").assertExists()
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun lanternMap() = capture(
        "66-map-lantern",
        drafting().copy(phase = Phase.PATH, relics = setOf(RelicId.LANTERN, RelicId.TREASURE_MAP)),
    ) { compose.onNodeWithContentDescription("map 7 0").performClick() }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishDarkRoom() = polishCapture("67-pl-map-dark-small", drafting().copy(phase = Phase.PATH)) {
        compose.onNodeWithContentDescription("map 6 0").performClick()
    }

    @Test fun newRelics() = capture(
        "68-new-relics",
        drafting().copy(phase = Phase.SHOP, gold = 90, shop = listOf(RelicId.LANTERN, RelicId.TREASURE_MAP, RelicId.MOMENTUM, null, null, RelicId.LANTERN)),
    )

    private fun campers(language: String = "en") = sample().copy(
        echoes = 32, rescued = setOf(Npc.SMITH, Npc.COLLECTOR), bought = setOf(CampItem.ANVIL_WARD),
        settings = Settings(language = language),
    )

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun camp() = menu("69-camp-small", campers()) { tap("CAMP") }

    @Test fun campStranger() = menu("70-camp-stranger", campers()) {
        tap("CAMP")
        compose.onNodeWithContentDescription("camp gambler").performClick()
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishCamp() = menu("71-pl-camp-small", campers("pl")) { tap("OBÓZ") }

    @Test fun campSecondDice() = menu(
        "74-camp-second-dice", campers().copy(bought = setOf(CampItem.HEART_DIE, CampItem.KNIGHT_SET), secondSets = setOf(HeroId.KNIGHT)),
    ) {
        tap("CAMP")
        compose.onNodeWithContentDescription("camp collector").performClick()
    }

    @Test @Config(qualifiers = "w360dp-h1100dp-xhdpi")
    fun newRunDice() = menu("75-pl-new-run-dice", sample().copy(settings = Settings(language = "pl"))) { tap("NOWA WYPRAWA") }

    private fun facing(id: EnemyId, name: String) = drafting().let {
        it.copy(enemy = it.enemy.copy(id = id, name = name))
    }

    @Test fun mimic() = capture("76-mimic", facing(EnemyId.MIMIC, "Mimic"))
    @Test fun soulEater() = capture("77-soul-eater", facing(EnemyId.SOUL_EATER, "Soul Eater").copy(zone = 1))
    @Test fun lavaMaw() = capture("78-lava-maw", facing(EnemyId.LAVA_MAW, "Lava Maw").copy(zone = 2))

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun polishOrb() = polishCapture("79-pl-orb-small", drafting().copy(phase = Phase.EVENT, event = EventId.ORB))

    @Test fun bat() = capture("80-bat", facing(EnemyId.BAT, "Blood Bat").copy(turn = 2))
    @Test fun iceKnight() = capture("81-ice-knight", facing(EnemyId.ICE_KNIGHT, "Rime Knight").copy(zone = 1, turn = 2))
    @Test fun salamander() = capture("82-salamander", facing(EnemyId.SALAMANDER, "Salamander").copy(zone = 2, turn = 2))

    @Test fun newestDice() = capture(
        "83-newest-dice",
        drafting().let { s -> s.copy(dice = s.dice.mapIndexed { i, d -> if (i < 3) d.copy(type = listOf(DieType.BRAMBLE, DieType.CINDER, DieType.WILD)[i]) else d }) },
    )

    private fun offering() = drafting().copy(
        phase = Phase.REWARD,
        rewards = listOf(Reward.NewRelic(RelicId.DRAGON_HEART), Reward.NewRelic(RelicId.HAGGLER), Reward.NewDie(DieType.WILD)),
    )

    @Test fun legendaryReward() = capture("85-legendary-reward", offering())

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun legendaryShop() = polishCapture(
        "86-pl-legendary-shop",
        drafting().copy(phase = Phase.SHOP, gold = 200, shop = listOf(RelicId.MIDAS_DIE, RelicId.PHOENIX_CROWN, RelicId.STORM_CROWN, RelicId.AEGIS, RelicId.THUNDERSTONE)),
    )

    @Test fun codexLegends() = menu("87-codex-legends", sample().copy(seenRelics = setOf(RelicId.HOURGLASS, RelicId.PHANTOM_VEIL, RelicId.GLASS_CANNON))) {
        tap("CODEX")
        tap("RELICS")
    }

    @Test fun newDice() = capture(
        "72-new-dice",
        drafting().let { s -> s.copy(dice = s.dice.mapIndexed { i, d -> if (i < 2) d.copy(type = listOf(DieType.BLADE, DieType.HEART)[i]) else d }) },
    )

    @Test fun start() = capture("1-start", drafting())

    @Test fun selected() = capture("6-selected", drafting()) {
        compose.onNodeWithContentDescription("standard die showing 6").performClick()
    }

    @Test fun help() = capture("7-help", drafting()) {
        compose.onNodeWithText("?").performClick()
    }

    @Test fun path() = capture("8-map-choose", drafting().copy(phase = Phase.PATH)) {
        compose.onNodeWithContentDescription("map 1 0").performClick()
    }

    @Test fun mapDuringFight() = capture("9-map-seed", drafting()) {
        compose.onNodeWithText("MAP").performClick()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("HERO / NEW RUN").performClick()
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallNewRun() = capture("14-newrun-small", drafting()) {
        compose.onNodeWithText("MAP").performClick()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("HERO / NEW RUN").performClick()
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallMap() = capture("12-map-small", drafting().copy(phase = Phase.PATH))

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun thief() {
        val s = drafting()
        capture(
            "10-thief",
            s.copy(
                enemy = s.enemy.copy(
                    id = EnemyId.CUTPURSE, name = "Cutpurse",
                    intent = Intent("PICKPOCKET", 8, hex = Hex.STEAL_DIE, speed = 3),
                ),
                dice = s.dice.map { if (it.id == 2) it.copy(stolen = true) else it },
            ),
        )
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun gargoyle() {
        val s = drafting()
        capture(
            "11-gargoyle",
            s.copy(
                elite = true,
                enemy = s.enemy.copy(id = EnemyId.GARGOYLE, name = "Gargoyle", intent = Intent("TAKE WING", 0, interrupt = 10)),
            ),
        )
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun rogue() = capture("13-rogue", drafting().copy(hero = HeroId.ROGUE))

    @Test fun drafted() = capture(
        "2-drafted",
        drafting().put(0, SlotType.ATTACK).put(1, SlotType.ATTACK).put(2, SlotType.EVADE),
    )

    @Test fun windUp() {
        val s = drafting()
        capture(
            "3-windup",
            s.copy(enemy = s.enemy.copy(intent = Intent("CROUCH", 0, interrupt = 11)))
                .put(2, SlotType.ATTACK),
        )
    }

    @Test fun reward() = capture(
        "4-reward",
        drafting().copy(
            phase = Phase.REWARD,
            rewards = listOf(Reward.NewDie(DieType.EMBER), Reward.NewRelic(RelicId.DOUBLE_DOWN), Reward.UpgradeDie(0, DieType.STANDARD)),
        ),
    )

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallPhone() = capture("5-small", drafting().put(0, SlotType.GUARD).put(1, SlotType.GUARD))
}
