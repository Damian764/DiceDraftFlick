package com.dicedraft.flick.config

import com.dicedraft.flick.model.DieType
import com.dicedraft.flick.model.EnemyId
import com.dicedraft.flick.model.HeroId
import com.dicedraft.flick.model.Hex
import com.dicedraft.flick.model.Intent
import com.dicedraft.flick.model.RelicId
import com.dicedraft.flick.model.RowType

object Rules {
    const val PLAYER_HP = 35
    const val HEAL_BETWEEN_FIGHTS = 6
    const val REST_HEAL = 14
    const val RELIC_PRICE = 60
    const val TREASURE_GOLD = 35
    const val TREASURE_HEAL = 6
    // Difficulty levels stack: 1 adds HP, 2 adds damage, 3 removes healing and a Flip.
    const val MAX_LEVEL = 3
    const val LEVEL_HP_PERCENT = 115
    const val LEVEL_DAMAGE_BONUS = 2

    // Relic strengths.
    const val RIPOSTE_CHARGE = 5
    const val EMBERS_BURN = 3
    const val TRICKSTER_DAMAGE = 3
    const val LEECH_HEAL = 3
    const val ACROBAT_DAMAGE = 8
    const val CAPACITOR_BONUS = 10
    const val SNAKE_EYES_DAMAGE = 4
    const val VITALITY_HP = 10
    const val GOLD_TOOTH_GOLD = 15
    const val OPENING_BONUS = 8
    const val BLOOD_PACT_BONUS = 4
    const val IRON_WILL_CHARGE = 4

    const val ELITE_HP_PERCENT = 125
    const val ELITE_DAMAGE_BONUS = 2
    const val ELITE_MAX_HP_REWARD = 5
    /** Against a Gargoyle, Attack dice below this deal nothing. */
    const val STONE_SKIN_MIN = 4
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
        RelicId.RIPOSTE to RelicDef("Riposte", "A Parry adds 5 Charge."),
        RelicId.EMBERS to RelicDef("Embers", "An Attack pair sets 3 Burn, which stacks."),
        RelicId.TRICKSTER to RelicDef("Trickster", "Each Flip deals 3 damage."),
        RelicId.LEECH to RelicDef("Leech Blade", "An Attack run heals 3."),
        RelicId.SHIELD_BASH to RelicDef("Shield Bash", "Guard also deals half its total as damage."),
        RelicId.ACROBAT to RelicDef("Acrobat", "A successful dodge deals 8 damage."),
        RelicId.CAPACITOR to RelicDef("Capacitor", "Heavy Strike deals +10."),
        RelicId.LUCKY_SIX to RelicDef("Lucky Six", "Each placed 6 adds 1 Charge."),
        RelicId.SNAKE_EYES to RelicDef("Snake Eyes", "Each placed 1 deals 4 damage."),
        RelicId.VITALITY to RelicDef("Vitality", "+10 max HP."),
        RelicId.GOLD_TOOTH to RelicDef("Gold Tooth", "+15 gold for every fight won."),
        RelicId.OPENING_MOVE to RelicDef("Opening Move", "Attack +8 on the first turn."),
        RelicId.BLOOD_PACT to RelicDef("Blood Pact", "Attack +4 below half HP."),
        RelicId.IRON_WILL to RelicDef("Iron Will", "A Guard pair adds 4 Charge."),
    )
}

/** [pattern] is played in order and repeats. */
data class HeroDef(
    val title: String,
    val description: String,
    val hp: Int,
    val bonusFlips: Int = 0,
    val dodgeBonus: Int = 0,
    val guardSlots: Int = 2,
    val evadeSlots: Int = 2,
    /** +1 Attack for each this many missing HP. 0 = off. */
    val ragePerHp: Int = 0,
    /** Counter damage on a successful dodge. */
    val dodgeDamage: Int = 0,
)

object HeroConfig {
    val all: Map<HeroId, HeroDef> = mapOf(
        HeroId.KNIGHT to HeroDef("Knight", "Balanced. No weakness.", hp = 35),
        HeroId.ROGUE to HeroDef(
            "Rogue", "+2 Flips, +25% dodge, dodges strike back. One Guard slot.",
            hp = 36, bonusFlips = 2, dodgeBonus = 25, guardSlots = 1, dodgeDamage = 8,
        ),
        HeroId.BERSERKER to HeroDef(
            "Berserker", "Attack grows as HP drops. One Evade slot.",
            hp = 44, evadeSlots = 1, ragePerHp = 4,
        ),
    )
}

data class EnemyDef(
    val name: String,
    val pattern: List<Intent>,
    /** Scales the fight's HP for this enemy. */
    val hpPercent: Int = 100,
    /** One-line special rule shown in the path choice. */
    val trait: String = "",
)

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
                Intent("QUICK SLASH", speed = 4, damage = 12),
                Intent("GUARDED JAB", speed = 3, damage = 11, shield = 6),
                Intent("CROUCH", damage = 0, interrupt = 11),
                Intent("AMBUSH", speed = 1, damage = 23),
            ),
            hpPercent = 92,
            trait = "Crouches, then ambushes.",
        ),
        EnemyId.THORNBACK to EnemyDef(
            "Thornback Golem",
            listOf(
                Intent("BARK SKIN", speed = 2, damage = 11, shield = 8),
                Intent("QUAKE", damage = 16, undodgeable = true),
                Intent("RAISE BOULDER", damage = 0, interrupt = 13),
                Intent("BOULDER SLAM", speed = 0, damage = 27),
                Intent("HEAVY SWIPE", speed = 1, damage = 19),
            ),
            hpPercent = 100,
            trait = "Attack dice of 1-2 hurt you.",
        ),
        EnemyId.JINX to EnemyDef(
            "Jinx Weaver",
            listOf(
                Intent("SLOT HEX", speed = 3, damage = 12, hex = Hex.LOCK_SLOT),
                Intent("FLIP CURSE", speed = 2, damage = 15, hex = Hex.FLIP_DIE),
                Intent("WEAVING", damage = 0, interrupt = 12),
                Intent("DOOM BOLT", speed = 2, damage = 25, unblockable = true),
            ),
            hpPercent = 100,
            trait = "Locks slots and curses dice.",
        ),
        EnemyId.WARDEN to EnemyDef(
            "Iron Warden",
            listOf(
                Intent("IRON CLEAVE", speed = 2, damage = 21),
                Intent("FORTIFY", speed = 3, damage = 12, shield = 9),
                Intent("CHAIN SWEEP", damage = 22, undodgeable = true),
                Intent("SHARPEN", damage = 0, interrupt = 18),
                Intent("EXECUTION", speed = 1, damage = 28, unblockable = true),
            ),
            hpPercent = 100,
            trait = "Executes after sharpening.",
        ),
        EnemyId.CUTPURSE to EnemyDef(
            "Cutpurse",
            listOf(
                Intent("SHIV", speed = 4, damage = 11),
                Intent("PICKPOCKET", speed = 3, damage = 8, hex = Hex.STEAL_DIE),
                Intent("SMOKE BOMB", speed = 3, damage = 7, shield = 9),
                Intent("BACKSTAB", speed = 2, damage = 18),
            ),
            hpPercent = 85,
            trait = "Steals your best die.",
        ),
        EnemyId.OOZE to EnemyDef(
            "Grave Ooze",
            listOf(
                Intent("SLAP", speed = 1, damage = 14),
                Intent("BUBBLING", damage = 0, interrupt = 12, heal = 16),
                Intent("ENGULF", damage = 16, undodgeable = true),
                Intent("ACID SPIT", speed = 3, damage = 13, unblockable = true),
            ),
            hpPercent = 90,
            trait = "Heals unless interrupted.",
        ),
        EnemyId.GARGOYLE to EnemyDef(
            "Gargoyle",
            listOf(
                Intent("CLAW", speed = 3, damage = 13),
                Intent("STONE FORM", speed = 0, damage = 6, shield = 10),
                Intent("TAKE WING", damage = 0, interrupt = 10),
                Intent("DIVE", speed = 2, damage = 23),
            ),
            hpPercent = 65,
            trait = "Attack dice of 1-3 bounce off.",
        ),
    )

    /** Enemies that can be offered as a path. The first fight is always the Goblin. */
    val roaming = listOf(EnemyId.GOBLIN, EnemyId.JINX, EnemyId.CUTPURSE, EnemyId.OOZE, EnemyId.GARGOYLE)

    /** [enemy] is the default; roaming fights are replaced by the chosen path. */
    val run: List<FightDef> = listOf(
        FightDef(EnemyId.GOBLIN, hp = 65, damageBonus = 0, gold = 20),
        FightDef(EnemyId.JINX, hp = 69, damageBonus = 0, gold = 25),
        FightDef(EnemyId.THORNBACK, hp = 89, damageBonus = 0, gold = 45, title = "MINI-BOSS", grantsExtraDie = true),
        FightDef(EnemyId.GOBLIN, hp = 97, damageBonus = 1, gold = 30),
        FightDef(EnemyId.JINX, hp = 102, damageBonus = 1, gold = 35),
        FightDef(EnemyId.WARDEN, hp = 161, damageBonus = 0, gold = 100, title = "BOSS"),
    )
}

object MapConfig {
    /** Bottom to top. Each row with a fight uses the next entry of EnemyConfig.run. */
    val rows = listOf(
        RowType.START, RowType.MIXED, RowType.CAMP, RowType.BOSS,
        RowType.MIXED, RowType.MIXED, RowType.CAMP, RowType.BOSS,
    )
    /** Which entry of EnemyConfig.run a row uses: camp rows do not count. */
    fun fightNumber(row: Int): Int = rows.take(row).count { it != RowType.CAMP }

    const val ELITE_PERCENT = 45
    const val TREASURE_PERCENT = 20
}
