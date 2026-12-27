package com.dicedraft.flick.model

enum class Phase { TELEGRAPH, ROLLING, DRAFTING, RESOLVING, NEXT_TURN, REWARD, GAME_OVER }

enum class SlotType(val title: String, val capacity: Int) {
    ATTACK("ATTACK", 2),
    GUARD("GUARD", 2),
    EVADE("EVADE", 2),
    CHARGE("CHARGE", 2),
}

enum class DieType { STANDARD, HEAVY, SWINGY, FROST }

enum class RelicId { LOADED_EDGE, MOMENTUM, DOUBLE_DOWN, QUICK_HAND, SPIKED_SHIELD, HEAVY_METAL }

enum class EnemyId { GOBLIN, THORNBACK, JINX, WARDEN }

enum class Hex { NONE, LOCK_SLOT, FLIP_DIE }

/** [face] is what was rolled, [bonus] comes from relics. */
data class Die(
    val id: Int,
    val type: DieType,
    val face: Int = 1,
    val bonus: Int = 0,
    val slot: SlotType? = null,
    val hexed: Boolean = false,
) {
    val value: Int get() = face + bonus
}

data class Intent(
    val name: String,
    val damage: Int,
    val shield: Int = 0,
    val hex: Hex = Hex.NONE,
    /** Faster attacks are harder to dodge. */
    val speed: Int = 0,
)

data class EnemyState(
    val id: EnemyId,
    val name: String,
    val hp: Int,
    val maxHp: Int,
    val shield: Int = 0,
    val intent: Intent,
)

sealed interface Reward {
    data class NewDie(val type: DieType) : Reward
    data class NewRelic(val id: RelicId) : Reward
}

data class GameState(
    val rngState: Long,
    val phase: Phase,
    val fightIndex: Int,
    val turn: Int,
    val gold: Int,
    val playerHp: Int,
    val playerMaxHp: Int,
    val playerShield: Int,
    val charge: Int,
    val heavyStrikeReady: Boolean,
    /** True while the Heavy Strike turn is being played: the enemy cannot act. */
    val enemyStunned: Boolean,
    val enemy: EnemyState,
    val dice: List<Die>,
    val relics: Set<RelicId>,
    val turnRerolls: Int,
    /** Quick Hand pool, refilled once per combat. */
    val combatRerolls: Int,
    val lockedSlot: SlotType?,
    val rewards: List<Reward> = emptyList(),
    /** Phase to enter once the resolve animation finishes. */
    val afterResolve: Phase? = null,
    val victory: Boolean = false,
) {
    val rerollsLeft: Int get() = turnRerolls + combatRerolls
    fun diceIn(slot: SlotType): List<Die> = dice.filter { it.slot == slot }
}

sealed interface Action {
    /** Moves the state machine forward from the phases that need no player input. */
    data object Advance : Action
    data class Assign(val dieId: Int, val slot: SlotType) : Action
    data class Unassign(val dieId: Int) : Action
    data object Reroll : Action
    data object EndTurn : Action
    data class PickReward(val index: Int) : Action
}

enum class StepKind { ATTACK, THORNS, GUARD, EVADE, CHARGE, HEAVY_STRIKE, ENEMY_HIT, PARRY, DODGE, STUNNED }

/** One beat of the resolve animation, with the values to show after it. */
data class ResolveStep(
    val kind: StepKind,
    val text: String,
    val onEnemy: Boolean,
    val playerHp: Int,
    val playerShield: Int,
    val enemyHp: Int,
    val enemyShield: Int,
    val charge: Int,
)

data class Transition(val state: GameState, val steps: List<ResolveStep> = emptyList())
