package com.dicedraft.flick.model

import com.dicedraft.flick.config.EventId

enum class Phase { TELEGRAPH, ROLLING, DRAFTING, RESOLVING, NEXT_TURN, REWARD, PATH, SHOP, FORGE, ANVIL, EVENT, GAME_OVER }

enum class SlotType(val title: String, val capacity: Int) {
    ATTACK("ATTACK", 2),
    GUARD("GUARD", 2),
    EVADE("EVADE", 2),
    CHARGE("CHARGE", 2),
}

enum class DieType { STANDARD, HEAVY, SWINGY, FROST, EMBER, VAMPIRE, STONE, GALE, SPARK, GILDED, PRISM,
    /** Thrown by Knucklebones; gone when the turn ends. */
    BONE, BLADE, HEART, BRAMBLE, CINDER, WILD,
}

enum class Tier { COMMON, RARE, EPIC, LEGENDARY }

enum class RelicId { LOADED_EDGE, MOMENTUM, DOUBLE_DOWN, QUICK_HAND, SPIKED_SHIELD, HEAVY_METAL,
    RIPOSTE, EMBERS, TRICKSTER, LEECH, SHIELD_BASH, ACROBAT, CAPACITOR, LUCKY_SIX,
    SNAKE_EYES, VITALITY, GOLD_TOOTH, OPENING_MOVE, BLOOD_PACT, IRON_WILL,
    TWINS, GEMINI, MAKERS_MARK, SOUL_ANVIL, SECOND_NATURE, FULL_HOUSE, MISER, LANTERN, TREASURE_MAP,
    TEMPERED_STEEL, ANVIL_WARD, LUCKY_COIN, RABBIT_FOOT,
    LONE_WOLF, SMOKE_CLOAK, KINDLING, TOWER_SHIELD,
    SMALL_FRY, EVEN_KEEL, ODD_SOCK, WAR_HORN, PIGGY_BANK, THORN_MAIL, BANDAGES, BATTERY, EXECUTIONER,
    LUCKY_SEVEN, TRINITY, RED_FANG,
    GLASS_CANNON, TURTLE_SHELL, FIRST_STRIKE, LAST_WALL, SPARK_PLUG, HEADSMAN, HAGGLER, MEDITATION,
    DRAGON_HEART, AEGIS, PHOENIX_CROWN, MIDAS_DIE, HOURGLASS, THUNDERSTONE, PHANTOM_VEIL, STORM_CROWN,
}

enum class HeroId { KNIGHT, ROGUE, BERSERKER }

enum class EnemyId { GOBLIN, THORNBACK, JINX, WARDEN, CUTPURSE, OOZE, GARGOYLE,
    SKELETON, WRAITH, REVENANT, IMP, HOUND, PRIEST, DRAKE,
    MIMIC, SOUL_EATER, LAVA_MAW, BAT, ICE_KNIGHT, SALAMANDER,
}

enum class Hex { NONE, LOCK_SLOT, FLIP_DIE, STEAL_DIE, CHILL }

enum class Combo { PAIR, RUN }

/** Work done at an anvil: [REFORGE] raises a face, the rest stamp an effect onto one. */
enum class Work { REFORGE, EMBER, COIN, WARD, MEND, SPARK, ECHO }

/** One face of a forged die. */
data class Side(val value: Int, val stamp: Work? = null)

/** [face] is what was rolled, [bonus] comes from upgrades and relics. */
data class Die(
    val id: Int,
    val type: DieType,
    val face: Int = 1,
    val bonus: Int = 0,
    val slot: SlotType? = null,
    val hexed: Boolean = false,
    /** Taken by a Cutpurse: unusable this turn. */
    val stolen: Boolean = false,
    val upgraded: Boolean = false,
    /** The six faces once forged; null while the die is as it came. */
    val sides: List<Side>? = null,
    /** Which of [sides] is up. */
    val side: Int = 0,
    /** The stamp on the face that is up. */
    val stamp: Work? = null,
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
    /** Shield does not absorb it and it cannot be parried. */
    val unblockable: Boolean = false,
    val undodgeable: Boolean = false,
    /** Deal this much HP damage this turn to cancel the next move. 0 = not a wind-up. */
    val interrupt: Int = 0,
    /** HP the enemy regains when this move goes off. */
    val heal: Int = 0,
)

data class EnemyState(
    val id: EnemyId,
    val name: String,
    val hp: Int,
    val maxHp: Int,
    val shield: Int = 0,
    val intent: Intent,
    /** Position in the enemy's fixed move cycle. */
    val patternStep: Int = 0,
    /** Damage taken at the end of every turn. */
    val burn: Int = 0,
)

enum class NodeKind {
    FIGHT, ELITE, BOSS, REST, TRAIN, SHOP, TREASURE, FORGE, EVENT;

    val isFight: Boolean get() = this == FIGHT || this == ELITE || this == BOSS
}

enum class RowType { START, MIXED, CAMP, BOSS }

/** [next] holds the columns in the following row that this node leads to. */
data class MapNode(
    val row: Int,
    val col: Int,
    val kind: NodeKind,
    val enemy: EnemyId,
    val next: List<Int> = emptyList(),
)

sealed interface Reward {
    data class NewDie(val type: DieType) : Reward
    data class NewRelic(val id: RelicId) : Reward
    data class UpgradeDie(val dieId: Int, val type: DieType) : Reward
    data class UpgradeRelic(val id: RelicId) : Reward
    data class Anvil(val work: Work) : Reward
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
    val flips: Int = 0,
    val elite: Boolean = false,
    /** Extra Flips per fight, gained by training. */
    val flipBonus: Int = 0,
    val seed: String = "",
    val hero: HeroId = HeroId.KNIGHT,
    /** Difficulty, 0 is normal. */
    val level: Int = 0,
    /** Relics not yet unlocked when the run began. */
    val lockedRelics: Set<RelicId> = emptySet(),
    /** Special dice this run cannot find, because the camp does not sell them yet. */
    val lockedDice: Set<DieType> = emptySet(),
    val upgradedRelics: Set<RelicId> = emptySet(),
    /** Relics on sale; a bought slot stays empty for the rest of the visit. */
    val shop: List<RelicId?> = emptyList(),
    val shopRerolls: Int = 0,
    val zone: Int = 0,
    // Run tallies, for the score.
    val kills: Int = 0,
    val damageDealt: Int = 0,
    val bestTurn: Int = 0,
    val turnsPlayed: Int = 0,
    /** Date of a daily run, or empty. */
    val daily: String = "",
    val event: EventId? = null,
    /** What the chosen event option did; set until the player moves on. */
    val eventResult: String? = null,
    /** The work waiting for a face to be picked, and the screen it came from. */
    val anvil: Work? = null,
    val anvilFrom: Phase = Phase.REWARD,
    /** Skulls on Knucklebones' die: the chance in six that the next throw bites. */
    val hunger: Int = 1,
    /** Bitten this turn, so no more throws until the next. */
    val bitten: Boolean = false,
    /** Run tallies: throws that paid, and bites taken. */
    val throws: Int = 0,
    val bites: Int = 0,
    /** Playing on after the dungeon was cleared. */
    val endless: Boolean = false,
    /** Current position on the zone's map. */
    val row: Int = 0,
    val col: Int = 0,
    /** Choices on the reward or forge screen. */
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
    data class Flip(val dieId: Int) : Action
    data object EndTurn : Action
    data class PickReward(val index: Int) : Action
    data class PickPath(val index: Int) : Action
    data class BuyRelic(val slot: Int) : Action
    data object RerollShop : Action
    data object LeaveShop : Action
    data class ChooseEvent(val index: Int) : Action
    data object LeaveEvent : Action
    data class Strike(val dieId: Int, val side: Int) : Action
    data object LeaveAnvil : Action
    data object KeepGoing : Action
    data object ThrowBone : Action
}

enum class StepKind { ATTACK, THORNS, GUARD, EVADE, CHARGE, HEAVY_STRIKE, ENEMY_HIT, PARRY, DODGE, STUNNED, HEAL, INTERRUPT, WIND_UP, OVERKILL }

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
