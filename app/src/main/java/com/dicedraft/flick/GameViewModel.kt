package com.dicedraft.flick

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.data.SaveRepository
import com.dicedraft.flick.engine.GameEngine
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
    val unlockedLevel: Int = 0,
)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = SaveRepository(app)
    private val _ui = MutableStateFlow(
        UiState(repository.load() ?: GameEngine.newRun(seed()), unlockedLevel = repository.unlockedLevel()),
    )
    val ui: StateFlow<UiState> = _ui.asStateFlow()
    private var driver: Job? = null

    init {
        val game = _ui.value.game
        repository.save(game)
        // A save made mid-animation already holds the result, so just move on.
        if (game.phase == Phase.RESOLVING) apply(Action.Advance) else drive()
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

    /** A blank seed starts a random run. */
    fun newRun(typed: String, hero: HeroId, level: Int) {
        driver?.cancel()
        val game = GameEngine.newRun(
            Seeds.clean(typed).ifEmpty { seed() }, hero, level.coerceIn(0, repository.unlockedLevel()),
        )
        repository.save(game)
        _ui.value = UiState(game, unlockedLevel = repository.unlockedLevel())
        drive()
    }

    fun endTurn() {
        val before = _ui.value.game
        if (before.phase != Phase.DRAFTING) return
        val result = GameEngine.reduce(before, Action.EndTurn)
        // Persist the outcome first, so closing the app mid-animation loses nothing.
        repository.save(result.state)
        if (result.state.victory) {
            repository.unlockLevel(minOf(result.state.level + 1, Rules.MAX_LEVEL))
        }
        driver?.cancel()
        driver = viewModelScope.launch {
            // Keep the old numbers on screen until each step lands.
            val opening = ResolveStep(
                StepKind.STUNNED, "", false, before.playerHp, before.playerShield,
                before.enemy.hp, before.enemy.shield, before.charge,
            )
            _ui.value = UiState(result.state, step = opening, unlockedLevel = repository.unlockedLevel())
            delay(150)
            result.steps.forEachIndexed { i, step ->
                _ui.update { it.copy(step = step, stepNumber = i + 1) }
                delay(650)
            }
            _ui.update { it.copy(step = null, stepNumber = 0) }
            apply(Action.Advance)
        }
    }

    private fun apply(action: Action) {
        val current = _ui.value.game
        val next = GameEngine.reduce(current, action).state
        if (next == current) return
        _ui.value = UiState(next, unlockedLevel = repository.unlockedLevel())
        repository.save(next)
        drive()
    }

    /** Runs the phases that need no input. */
    private fun drive() {
        val wait = when (_ui.value.game.phase) {
            Phase.TELEGRAPH -> 700L
            Phase.ROLLING -> 650L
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
