package com.dicedraft.flick

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dicedraft.flick.data.SaveRepository
import com.dicedraft.flick.engine.Camp
import com.dicedraft.flick.engine.CampItem
import com.dicedraft.flick.engine.Daily
import com.dicedraft.flick.engine.GameEngine
import com.dicedraft.flick.engine.Progress
import com.dicedraft.flick.engine.Settings
import com.dicedraft.flick.engine.Tracker
import com.dicedraft.flick.engine.Tutorial
import com.dicedraft.flick.engine.Unlock
import com.dicedraft.flick.engine.Seeds
import com.dicedraft.flick.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiState(
    val game: GameState,
    /** Set while the resolve animation plays; HP bars read from it. */
    val step: ResolveStep? = null,
    val stepNumber: Int = 0,
    val selectedDie: Int? = null,
    val progress: Progress = Progress(),
    /** Unlocked during this run, to announce when it ends. */
    val fresh: List<Unlock> = emptyList(),
    val screen: Screen = Screen.MENU,
    /** Index of the tutorial lesson being played; null in a real run. */
    val lesson: Int? = null,
    /** END TURN was pressed before the lesson was done. */
    val nudged: Boolean = false,
    val tutorialOver: Boolean = false,
)

enum class Screen { MENU, GAME, NEW_RUN, CODEX, UNLOCKS, HISTORY, SETTINGS, CAMP }

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = SaveRepository(app)
    private val _ui = MutableStateFlow(
        repository.loadProgress().let { progress ->
            UiState(repository.load() ?: freshRun("", HeroId.KNIGHT, 0, progress), progress = progress)
        },
    )
    val ui: StateFlow<UiState> = _ui.asStateFlow()
    private var driver: Job? = null

    init {
        val game = _ui.value.game
        repository.save(game)
        // A save made mid-animation already holds the result, so just move on.
        if (game.phase == Phase.RESOLVING) apply(Action.Advance) else drive()
    }

    fun show(screen: Screen) {
        if (screen != Screen.GAME) leaveTutorial()
        _ui.update { it.copy(screen = screen, selectedDie = null) }
    }

    fun startTutorial() {
        driver?.cancel()
        keep(_ui.value.progress.copy(tutorialSeen = true))
        _ui.value = UiState(
            Tutorial.lessons.first().state, progress = _ui.value.progress, screen = Screen.GAME, lesson = 0,
        )
    }

    /** Puts the saved run back. The tutorial never writes to it. */
    private fun leaveTutorial() {
        if (_ui.value.lesson == null) return
        driver?.cancel()
        val progress = _ui.value.progress
        val saved = repository.load() ?: freshRun("", HeroId.KNIGHT, 0, progress)
        _ui.value = UiState(saved, progress = progress, screen = _ui.value.screen)
        if (saved.phase == Phase.RESOLVING) apply(Action.Advance) else drive()
    }

    fun changeSettings(settings: Settings) = keep(_ui.value.progress.copy(settings = settings))

    /** Forgets unlocks, codex and history. Settings and the current run stay. */
    fun resetProgress() {
        keep(Progress(settings = _ui.value.progress.settings))
    }

    fun selectDie(id: Int?) = _ui.update { it.copy(selectedDie = if (it.selectedDie == id) null else id) }

    fun assign(dieId: Int, slot: SlotType): Boolean {
        if (!GameEngine.canAssign(_ui.value.game, dieId, slot)) return false
        apply(Action.Assign(dieId, slot))
        return true
    }

    fun unassign(dieId: Int) = apply(Action.Unassign(dieId))
    fun reroll() = apply(Action.Reroll)

    /** Keeps the die selected, so it can be placed straight after flipping. */
    fun flip() {
        val die = _ui.value.selectedDie ?: return
        apply(Action.Flip(die))
        _ui.update { it.copy(selectedDie = die) }
    }
    fun pickReward(index: Int) = apply(Action.PickReward(index))
    fun pickPath(index: Int) = apply(Action.PickPath(index))
    fun buy(slot: Int) = apply(Action.BuyRelic(slot))
    fun rerollShop() = apply(Action.RerollShop)
    fun leaveShop() = apply(Action.LeaveShop)
    fun chooseEvent(index: Int) = apply(Action.ChooseEvent(index))
    fun leaveEvent() = apply(Action.LeaveEvent)
    fun strike(dieId: Int, side: Int) = apply(Action.Strike(dieId, side))
    fun leaveAnvil() = apply(Action.LeaveAnvil)
    fun keepGoing() = apply(Action.KeepGoing)
    fun buyCamp(item: CampItem) = keep(Camp.buy(_ui.value.progress, item))
    fun swapDice(item: CampItem) = keep(Camp.swap(_ui.value.progress, item))
    fun closeStory() = keep(_ui.value.progress.copy(storySeen = true))
    fun throwBone() = apply(Action.ThrowBone)

    /** A blank seed starts a random run. */
    fun newRun(typed: String, hero: HeroId, level: Int) = start { freshRun(typed, hero, level, it) }

    /** [date] is yyyy-MM-dd. Everyone gets the same map and hero, with every relic in the pool. */
    fun dailyRun(date: String) = start {
        GameEngine.newRun(Daily.seed(date), Daily.hero(date), 0, emptySet(), daily = date)
    }

    private fun start(create: (Progress) -> GameState) {
        leaveTutorial()
        driver?.cancel()
        val progress = Tracker.abandon(_ui.value.progress, _ui.value.game, System.currentTimeMillis())
        val game = create(progress)
        repository.save(game)
        _ui.value = UiState(game, progress = progress, screen = Screen.GAME)
        keep(Tracker.observe(progress, game, game))
        drive()
    }

    private fun freshRun(typed: String, hero: HeroId, level: Int, progress: Progress): GameState {
        val playing = hero.takeIf { progress.isOpen(it) } ?: HeroId.KNIGHT
        return GameEngine.newRun(
            Seeds.clean(typed).ifEmpty { seed() },
            playing,
            level.coerceIn(0, progress.maxLevel),
            progress.lockedRelics,
            lockedDice = progress.lockedDice,
            secondDice = Camp.usesSecond(progress, playing),
        )
    }

    private fun keep(progress: Progress) {
        val old = _ui.value.progress
        // Turning "unlock all" on or off is not an achievement.
        val earned = if (progress.settings != old.settings) emptyList() else {
            Unlock.entries.filter { progress.isOpen(it) && !old.isOpen(it) }
        }
        _ui.update { it.copy(progress = progress, fresh = it.fresh + earned) }
        repository.saveProgress(progress)
    }

    fun endTurn() {
        val before = _ui.value.game
        if (before.phase != Phase.DRAFTING) return
        val lesson = _ui.value.lesson
        if (lesson != null && !Tutorial.lessons[lesson].done(before)) {
            _ui.update { it.copy(nudged = true) }
            return
        }
        val result = GameEngine.reduce(before, Action.EndTurn)
        // Persist the outcome first, so closing the app mid-animation loses nothing.
        if (lesson == null) {
            repository.save(result.state)
            keep(Tracker.observe(_ui.value.progress, before, result.state, result.steps, System.currentTimeMillis()))
        }
        driver?.cancel()
        driver = viewModelScope.launch {
            // Keep the old numbers on screen until each step lands.
            val opening = ResolveStep(
                StepKind.STUNNED, "", false, before.playerHp, before.playerShield,
                before.enemy.hp, before.enemy.shield, before.charge,
            )
            _ui.update { it.copy(game = result.state, step = opening, stepNumber = 0, selectedDie = null) }
            val fast = _ui.value.progress.settings.fast
            delay(if (fast) 60 else 150)
            result.steps.forEachIndexed { i, step ->
                _ui.update { it.copy(step = step, stepNumber = i + 1) }
                delay(if (fast) 300 else 650)
            }
            // Let a kill be seen before the reward covers it.
            if (result.state.enemy.hp <= 0) delay(if (fast) 200 else 550)
            _ui.update { it.copy(step = null, stepNumber = 0) }
            if (lesson == null) apply(Action.Advance) else nextLesson(lesson + 1)
        }
    }

    private fun nextLesson(index: Int) = _ui.update {
        val next = Tutorial.lessons.getOrNull(index)
        if (next == null) it.copy(tutorialOver = true)
        else it.copy(game = next.state, lesson = index, nudged = false, selectedDie = null)
    }

    private fun apply(action: Action) {
        val current = _ui.value.game
        val next = GameEngine.reduce(current, action).state
        if (next == current) return
        _ui.update { it.copy(game = next, step = null, stepNumber = 0, selectedDie = null, nudged = false) }
        // Placing and flipping in the tutorial change the screen and nothing else.
        if (_ui.value.lesson != null) return
        repository.save(next)
        val progress = Tracker.observe(_ui.value.progress, current, next)
        if (progress != _ui.value.progress) keep(progress)
        drive()
    }

    /** Runs the phases that need no input. */
    private fun drive() {
        val wait = when (_ui.value.game.phase) {
            Phase.TELEGRAPH -> if (_ui.value.progress.settings.fast) 300L else 700L
            Phase.ROLLING -> if (_ui.value.progress.settings.fast) 300L else 650L
            Phase.NEXT_TURN -> 200L
            else -> return
        }
        driver?.cancel()
        driver = viewModelScope.launch {
            delay(wait)
            // Detach before apply(), which may start the next driver.
            driver = null
            apply(Action.Advance)
        }
    }

    private fun seed() = Seeds.random(System.nanoTime())
}
