package com.dicedraft.flick.config

import com.dicedraft.flick.model.DieType
import com.dicedraft.flick.model.EnemyId
import com.dicedraft.flick.model.Hex
import com.dicedraft.flick.model.Intent
import com.dicedraft.flick.model.RelicId

object Rules {
    const val PLAYER_HP = 35
    const val HEAL_BETWEEN_FIGHTS = 6
    const val STARTING_DICE = 4
    const val MAX_DICE = 5
    const val REROLLS_PER_TURN = 1
    const val QUICK_HAND_REROLLS = 1
    /** Dodge chance = (Evade dice total - attack speed) x this, in percent. */
    const val EVADE_PERCENT_PER_PIP = 10
    const val EVADE_MAX_PERCENT = 90
    const val CHARGE_MAX = 20
    const val HEAVY_STRIKE_DAMAGE = 10
    const val MOMENTUM_CAP = 5
    const val HEAVY_METAL_MIN = 5
    const val HEAVY_METAL_BONUS = 2
    const val THORNS_MAX_FACE = 2
    const val THORNS_DAMAGE = 2
    const val WAVES_PER_FLOOR = 3
    const val FLIPS_PER_FIGHT = 3
    const val FLIPS_MAX = 4

    // Combos: two dice in one slot, equal (pair) or one apart (run).
    const val ATTACK_RUN_BONUS = 4
    const val GUARD_PAIR_HEAL = 3
    const val EVADE_PAIR_BONUS = 20
    const val CHARGE_PAIR_BONUS = 4
    const val CHARGE_RUN_BONUS = 2
}

object DiceConfig {
    val faces: Map<DieType, List<Int>> = mapOf(
        DieType.STANDARD to listOf(1, 2, 3, 4, 5, 6),
        DieType.HEAVY to listOf(2, 2, 4, 4, 6, 6),
        DieType.SWINGY to listOf(1, 1, 1, 5, 5, 6),
        DieType.FROST to listOf(1, 2, 3, 4, 5, 6),
    )
    val description: Map<DieType, String> = mapOf(
        DieType.STANDARD to "Faces 1-6.",
        DieType.HEAVY to "Faces 2,2,4,4,6,6. Replaces a d6.",
        DieType.SWINGY to "Faces 1,1,1,5,5,6. Replaces a d6.",
        DieType.FROST to "Faces 1-6. In any slot, cuts the enemy hit by its value. Replaces a d6.",
    )
}

data class RelicDef(val title: String, val description: String)

object RelicConfig {
    val all: Map<RelicId, RelicDef> = mapOf(
        RelicId.LOADED_EDGE to RelicDef("Loaded Edge", "Your lowest die gets +1 each roll."),
        RelicId.MOMENTUM to RelicDef("Momentum", "Unused Shield carries over (max 5)."),
        RelicId.DOUBLE_DOWN to RelicDef("Double Down", "A matching pair in one slot triggers twice."),
        RelicId.QUICK_HAND to RelicDef("Quick Hand", "+1 Reroll per combat."),
        RelicId.SPIKED_SHIELD to RelicDef("Spiked Shield", "Parry reflects 100% instead of 50%."),
        RelicId.HEAVY_METAL to RelicDef("Heavy Metal", "Attack dice of 5+ deal +2."),
    )
}

/** [pattern] is played in order and repeats. */
data class EnemyDef(val name: String, val pattern: List<Intent>)

data class FightDef(
    val enemy: EnemyId,
    val hp: Int,
    val damageBonus: Int,
    val gold: Int,
    val title: String = "",
    val grantsExtraDie: Boolean = false,
)

object EnemyConfig {
    val all: Map<EnemyId, EnemyDef> = mapOf(
        EnemyId.GOBLIN to EnemyDef(
            "Goblin Skirmisher",
            listOf(
                Intent("QUICK SLASH", speed = 4, damage = 11),
                Intent("GUARDED JAB", speed = 3, damage = 10, shield = 6),
                Intent("CROUCH", damage = 0, interrupt = 11),
                Intent("AMBUSH", speed = 1, damage = 22),
            ),
        ),
        EnemyId.THORNBACK to EnemyDef(
            "Thornback Golem",
            listOf(
                Intent("BARK SKIN", speed = 2, damage = 10, shield = 8),
                Intent("QUAKE", damage = 15, undodgeable = true),
                Intent("RAISE BOULDER", damage = 0, interrupt = 13),
                Intent("BOULDER SLAM", speed = 0, damage = 27),
                Intent("HEAVY SWIPE", speed = 1, damage = 18),
            ),
        ),
        EnemyId.JINX to EnemyDef(
            "Jinx Weaver",
            listOf(
                Intent("SLOT HEX", speed = 3, damage = 11, hex = Hex.LOCK_SLOT),
                Intent("FLIP CURSE", speed = 2, damage = 14, hex = Hex.FLIP_DIE),
                Intent("WEAVING", damage = 0, interrupt = 12),
                Intent("DOOM BOLT", speed = 2, damage = 24, unblockable = true),
            ),
        ),
        EnemyId.WARDEN to EnemyDef(
            "Iron Warden",
            listOf(
                Intent("IRON CLEAVE", speed = 2, damage = 20),
                Intent("FORTIFY", speed = 3, damage = 11, shield = 9),
                Intent("CHAIN SWEEP", damage = 21, undodgeable = true),
                Intent("SHARPEN", damage = 0, interrupt = 18),
                Intent("EXECUTION", speed = 1, damage = 28, unblockable = true),
            ),
        ),
    )

    val run: List<FightDef> = listOf(
        FightDef(EnemyId.GOBLIN, hp = 57, damageBonus = 0, gold = 20),
        FightDef(EnemyId.JINX, hp = 66, damageBonus = 0, gold = 25),
        FightDef(EnemyId.THORNBACK, hp = 85, damageBonus = 0, gold = 45, title = "MINI-BOSS", grantsExtraDie = true),
        FightDef(EnemyId.GOBLIN, hp = 88, damageBonus = 1, gold = 30),
        FightDef(EnemyId.JINX, hp = 97, damageBonus = 1, gold = 35),
        FightDef(EnemyId.WARDEN, hp = 153, damageBonus = 0, gold = 100, title = "BOSS"),
    )
}
