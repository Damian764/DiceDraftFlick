package com.dicedraft.flick.config

import com.dicedraft.flick.engine.tr
import com.dicedraft.flick.model.DieType
import com.dicedraft.flick.model.EnemyId
import com.dicedraft.flick.model.HeroId
import com.dicedraft.flick.model.Hex
import com.dicedraft.flick.model.Intent
import com.dicedraft.flick.model.RelicId
import com.dicedraft.flick.model.RowType
import com.dicedraft.flick.model.Tier
import com.dicedraft.flick.model.Work

object Rules {
    const val MIMIC_GOLD = 8
    const val SOUL_HEAL = 6
    const val MAW_HEAL = 14

    /** Floors of the map visible above the hero. */
    const val MAP_SIGHT = 2

    const val PLAYER_HP = 33
    const val HEAL_BETWEEN_FIGHTS = 6
    /** Share of missing HP restored on entering a new zone. */
    const val ZONE_HEAL_PERCENT = 60
    const val REST_HEAL = 14
    const val TREASURE_GOLD = 30
    const val TREASURE_HEAL = 6
    /** Damage past zero on the killing blow turns into gold. */
    const val OVERKILL_PER_GOLD = 2
    const val OVERKILL_GOLD_MAX = 15

    // Shop.
    const val SHOP_SLOTS = 5
    const val SHOP_REROLL_BASE = 10
    const val SHOP_REROLL_STEP = 10
    const val SHOP_REROLL_MAX = 40

    // Difficulty levels stack: 1 adds HP, 2 adds damage, 3 removes healing and a Flip.
    const val MAX_LEVEL = 8
    const val LEVEL_PRICE_PERCENT = 125
    const val LEVEL_BOSS_HP_PERCENT = 120
    const val LEVEL_HP_LOSS = 6
    const val LEVEL_SHIELD = 3

    // Stamps, triggered when the face is placed in any slot.
    const val STAMP_BURN = 4
    const val STAMP_GOLD = 4
    const val STAMP_SHIELD = 4
    const val STAMP_HEAL = 3
    const val STAMP_CHARGE = 5
    /** Reforging sets a low face to this; a higher face gains one, up to the maximum. */
    const val REFORGE_TO = 8
    const val FACE_MAX = 9

    // Knucklebones' die.
    const val HUNGER_MAX = 5
    const val BITE_PER_SKULL = 2
    const val BONES_PER_TURN = 3

    // Boss rules.
    const val SCORCH_DAMAGE = 2
    const val LEVEL_HP_PERCENT = 115
    const val LEVEL_DAMAGE_BONUS = 2

    // Elites: a little tougher, clearly better rewards.
    const val ELITE_HP_PERCENT = 118
    const val ELITE_DAMAGE_PERCENT = 110
    const val ELITE_GOLD_PERCENT = 160
    const val ELITE_MAX_HP_REWARD = 5

    /** Against a Gargoyle, Attack dice below this deal nothing. */
    const val STONE_SKIN_MIN = 4
    const val STARTING_DICE = 4
    const val MAX_DICE = 5
    /** The fifth die arrives after this many wins. */
    const val EXTRA_DIE_AFTER = 4
    const val REROLLS_PER_TURN = 1
    /** Dodge chance = (Evade dice total - attack speed) x this, in percent. */
    const val EVADE_PERCENT_PER_PIP = 10
    const val EVADE_MAX_PERCENT = 90
    const val CHARGE_MAX = 20
    const val HEAVY_STRIKE_DAMAGE = 10
    const val HEAVY_METAL_MIN = 5
    const val THORNS_MAX_FACE = 2
    const val THORNS_DAMAGE = 2
    const val CHILL_AMOUNT = 2
    const val FLIPS_PER_FIGHT = 3
    const val FLIPS_MAX = 4

    // Combos: two dice in one slot, equal (pair) or one apart (run).
    const val ATTACK_RUN_BONUS = 4
    const val GUARD_PAIR_HEAL = 3
    const val EVADE_PAIR_BONUS = 20
    const val CHARGE_PAIR_BONUS = 4
    const val CHARGE_RUN_BONUS = 2
}

/** [effect] is the die's special strength, plain and upgraded. */
data class DieDef(
    val faces: List<Int>,
    val effect: Int = 0,
    val upgradedEffect: Int = 0,
    val text: (Int) -> String,
) {
    fun effect(upgraded: Boolean) = if (upgraded) upgradedEffect else effect
}

object DiceConfig {
    private val d6 = listOf(1, 2, 3, 4, 5, 6)

    /** An upgraded die also counts +1. */
    val all: Map<DieType, DieDef> = mapOf(
        DieType.STANDARD to DieDef(d6) { tr("A plain die.") },
        DieType.HEAVY to DieDef(listOf(2, 4, 4, 4, 6, 6)) { tr("Only even faces.") },
        DieType.SWINGY to DieDef(listOf(1, 1, 1, 6, 6, 6)) { tr("Very low or very high.") },
        DieType.FROST to DieDef(d6) { tr("In any slot, cuts the enemy hit by half its value.") },
        DieType.EMBER to DieDef(d6, 3, 4) { tr("In Attack, adds %s Burn.", it) },
        DieType.VAMPIRE to DieDef(listOf(1, 2, 2, 3, 4, 5), 2, 3) { tr("In Attack, heals %s.", it) },
        DieType.STONE to DieDef(listOf(3, 3, 3, 4, 4, 4), 4, 6) { tr("In Guard, +%s extra Shield.", it) },
        DieType.GALE to DieDef(d6, 20, 30) { tr("In Evade, +%s%% dodge.", it) },
        DieType.SPARK to DieDef(d6, 4, 6) { tr("In Charge, +%s extra Charge.", it) },
        DieType.GILDED to DieDef(d6, 2, 4) { tr("In any slot, earns %s gold.", it) },
        DieType.PRISM to DieDef(d6) { tr("Makes a pair with any die beside it.") },
        DieType.BLADE to DieDef(d6, 2, 3) { tr("In Attack, +%s damage.", it) },
        DieType.HEART to DieDef(d6, 2, 3) { tr("In Guard, heals %s.", it) },
        DieType.BRAMBLE to DieDef(d6, 4, 6) { tr("In Guard, deals %s damage.", it) },
        DieType.CINDER to DieDef(d6, 2, 3) { tr("In Charge, adds %s Burn.", it) },
        DieType.WILD to DieDef(listOf(1, 2, 3, 5, 6, 8)) { tr("Can roll an 8.") },
        DieType.BONE to DieDef(d6) { tr("Knucklebones' gift. Gone at the end of the turn.") },
    )
    val faces: Map<DieType, List<Int>> = all.mapValues { it.value.faces }

    fun description(type: DieType, upgraded: Boolean): String {
        val def = all.getValue(type)
        return def.text(def.effect(upgraded)) + if (upgraded) tr(" Counts +1.") else ""
    }
}

/** [value] is the relic's strength, [upgraded] the strength after an upgrade. */
data class RelicDef(
    val title: String,
    val tier: Tier,
    val value: Int,
    val upgraded: Int,
    val text: (Int) -> String,
) {
    fun value(isUpgraded: Boolean) = if (isUpgraded) upgraded else value
    fun description(isUpgraded: Boolean) = text(value(isUpgraded))
}

object AnvilConfig {
    fun title(work: Work) = if (work == Work.REFORGE) tr("REFORGE") else tr("STAMP: %s", tr(work.name))

    fun description(work: Work) = when (work) {
        Work.REFORGE -> tr("Turn a low face into a %s, or raise a high one by 1.", Rules.REFORGE_TO)
        Work.EMBER -> tr("Placing this face adds %s Burn.", Rules.STAMP_BURN)
        Work.COIN -> tr("Placing this face earns %s gold.", Rules.STAMP_GOLD)
        Work.WARD -> tr("Placing this face gives %s Shield.", Rules.STAMP_SHIELD)
        Work.MEND -> tr("Placing this face heals %s.", Rules.STAMP_HEAL)
        Work.SPARK -> tr("Placing this face adds %s Charge.", Rules.STAMP_CHARGE)
        Work.ECHO -> tr("This face counts twice in its slot.")
    }
}

object RelicConfig {
    val price: Map<Tier, Int> = mapOf(Tier.COMMON to 35, Tier.RARE to 55, Tier.EPIC to 85, Tier.LEGENDARY to 120)
    /** How often each tier is offered. */
    val weight: Map<Tier, Int> = mapOf(Tier.COMMON to 60, Tier.RARE to 30, Tier.EPIC to 10, Tier.LEGENDARY to 0)
    /** Legendaries are never in the ordinary draw: each chance to find one is rolled on its own, in percent. */
    const val LEGEND_FIGHT = 2
    const val LEGEND_ELITE = 8
    const val LEGEND_BOSS = 25
    const val LEGEND_SHOP = 5
    const val LEGEND_REROLL = 2
    /**
     * Relics that only light up the map. They do nothing in a fight, so they are never a fight
     * reward; each shop sells one on an extra shelf.
     */
    val mapRelics: Set<RelicId> = setOf(RelicId.LANTERN, RelicId.TREASURE_MAP)

    private fun common(title: String, value: Int, up: Int, text: (Int) -> String) = RelicDef(title, Tier.COMMON, value, up, text)
    private fun rare(title: String, value: Int, up: Int, text: (Int) -> String) = RelicDef(title, Tier.RARE, value, up, text)
    private fun epic(title: String, value: Int, up: Int, text: (Int) -> String) = RelicDef(title, Tier.EPIC, value, up, text)

    private fun legendary(title: String, value: Int, up: Int, text: (Int) -> String) =
        RelicDef(title, Tier.LEGENDARY, value, up, text)

    val all: Map<RelicId, RelicDef> = mapOf(
        RelicId.LOADED_EDGE to common("Loaded Edge", 2, 3) { tr("Your lowest die gets +%s each roll.", it) },
        RelicId.MOMENTUM to common("Momentum", 5, 10) { tr("Unused Shield carries over (max %s).", it) },
        RelicId.DOUBLE_DOWN to epic("Double Down", 3, 6) {
            tr("A pair in one slot gets +%s.", it)
        },
        RelicId.QUICK_HAND to rare("Quick Hand", 1, 2) { tr("+%s Reroll per combat.", it) },
        RelicId.SPIKED_SHIELD to rare("Spiked Shield", 130, 200) { tr("Parry reflects %s%% instead of 50%%.", it) },
        RelicId.HEAVY_METAL to rare("Heavy Metal", 2, 4) { tr("Attack dice of 5+ deal +%s.", it) },
        RelicId.RIPOSTE to common("Riposte", 8, 12) { tr("A Parry adds %s Charge.", it) },
        RelicId.EMBERS to rare("Embers", 3, 5) { tr("An Attack pair sets %s Burn, which stacks.", it) },
        RelicId.TRICKSTER to common("Trickster", 5, 8) { tr("Each Flip deals %s damage.", it) },
        RelicId.LEECH to common("Leech Blade", 3, 6) { tr("An Attack run heals %s.", it) },
        RelicId.SHIELD_BASH to epic("Shield Bash", 50, 100) { tr("Guard also deals %s%% of its total as damage.", it) },
        RelicId.ACROBAT to common("Acrobat", 12, 18) { tr("A successful dodge deals %s damage.", it) },
        RelicId.CAPACITOR to common("Capacitor", 10, 18) { tr("Heavy Strike deals +%s.", it) },
        RelicId.LUCKY_SIX to common("Lucky Six", 2, 4) { tr("Each placed 6 or higher adds %s Charge.", it) },
        RelicId.SNAKE_EYES to common("Snake Eyes", 6, 10) { tr("Each placed die showing 1 deals %s damage.", it) },
        RelicId.VITALITY to rare("Vitality", 10, 18) { tr("+%s max HP.", it) },
        RelicId.GOLD_TOOTH to rare("Gold Tooth", 12, 20) { tr("+%s gold for every fight won.", it) },
        RelicId.OPENING_MOVE to common("Opening Move", 12, 18) { tr("Attack +%s on the first turn.", it) },
        RelicId.BLOOD_PACT to rare("Blood Pact", 6, 9) { tr("Attack +%s below half HP.", it) },
        RelicId.IRON_WILL to common("Iron Will", 6, 10) { tr("A Guard pair adds %s Charge.", it) },
        RelicId.TWINS to common("Twin Fangs", 5, 9) { tr("Every pair also deals %s damage.", it) },
        RelicId.GEMINI to epic("Gemini Charm", 0, 1) {
            if (it > 0) tr("A roll with no pair: your lowest die copies another, with +%s.", it)
            else tr("A roll with no pair: your lowest die copies another.")
        },
        RelicId.MAKERS_MARK to rare("Maker's Mark", 2, 3) { tr("Stamped faces count +%s.", it) },
        RelicId.SOUL_ANVIL to common("Soul Anvil", 6, 9) { tr("Each placed stamped face deals %s damage.", it) },
        RelicId.SECOND_NATURE to common("Second Nature", 2, 3) { tr("A flipped die gets +%s.", it) },
        RelicId.FULL_HOUSE to rare("Full House", 14, 24) { tr("Two combos in one turn deal %s damage.", it) },
        RelicId.MISER to rare("Miser's Edge", 5, 9) { tr("Attack +1 per 25 gold held, up to +%s.", it) },
        RelicId.LANTERN to common("Lantern", 2, 4) { tr("The map shows %s more floors.", it) },
        RelicId.TREASURE_MAP to common("Treasure Map", 0, 1) {
            if (it > 0) tr("Shops, loot, forges and campfires always show on the map.")
            else tr("Shops and loot always show on the map.")
        },
        RelicId.TEMPERED_STEEL to rare("Tempered Steel", 2, 3) { tr("Upgraded dice in Attack deal +%s.", it) },
        RelicId.ANVIL_WARD to common("Anvil Ward", 3, 5) { tr("Each placed stamped face gives %s Shield.", it) },
        RelicId.LUCKY_COIN to common("Lucky Coin", 4, 7) { tr("Each bone die you place earns %s gold.", it) },
        RelicId.RABBIT_FOOT to rare("Rabbit's Foot", 40, 70) { tr("A skull bite costs %s%% less HP.", it) },
        RelicId.LONE_WOLF to common("Lone Wolf", 5, 8) { tr("A single die in Attack deals +%s.", it) },
        RelicId.SMOKE_CLOAK to common("Smoke Cloak", 6, 10) { tr("A successful dodge adds %s Charge.", it) },
        RelicId.KINDLING to rare("Kindling", 2, 4) { tr("Your Burn deals +%s each turn.", it) },
        RelicId.TOWER_SHIELD to common("Tower Shield", 4, 7) { tr("Two dice in Guard give %s extra Shield.", it) },
        RelicId.GLASS_CANNON to rare("Glass Cannon", 10, 14) { tr("Attack +%s, but every hit on you deals 3 more.", it) },
        RelicId.TURTLE_SHELL to common("Turtle Shell", 8, 12) { tr("With no die in Attack, gain %s Shield.", it) },
        RelicId.FIRST_STRIKE to common("First Strike", 10, 15) { tr("Attack +%s on the first turn of a fight.", it) },
        RelicId.LAST_WALL to rare("Last Wall", 9, 14) { tr("Below a third of HP, gain %s Shield each turn.", it) },
        RelicId.SPARK_PLUG to common("Spark Plug", 5, 8) { tr("Each placed 1 adds %s Charge.", it) },
        RelicId.HEADSMAN to common("Headsman", 3, 5) { tr("Each placed 6 or more deals %s damage.", it) },
        RelicId.HAGGLER to common("Haggler", 20, 35) { tr("Shop relics cost %s%% less.", it) },
        RelicId.MEDITATION to common("Meditation", 4, 6) { tr("With no die in Attack, heal %s.", it) },
        RelicId.DRAGON_HEART to legendary("Dragon Heart", 100, 150) { tr("Your Attack deals %s%% more.", it) },
        RelicId.AEGIS to legendary("Aegis of Dawn", 12, 18) { tr("Gain %s Shield every turn.", it) },
        RelicId.PHOENIX_CROWN to legendary("Phoenix Crown", 6, 9) { tr("Heal %s every turn.", it) },
        RelicId.MIDAS_DIE to legendary("Midas Touch", 4, 5) { tr("No die ever rolls below %s.", it) },
        RelicId.HOURGLASS to legendary("Loop Hourglass", 2, 3) { tr("+%s Rerolls each turn and +%s Flips each fight.", it, it) },
        RelicId.THUNDERSTONE to legendary("Thunderstone", 12, 18) { tr("Lightning hits the enemy for %s every turn.", it) },
        RelicId.PHANTOM_VEIL to legendary("Phantom Veil", 40, 55) { tr("Dodge chance +%s%% while a die is in Evade.", it) },
        RelicId.STORM_CROWN to legendary("Storm Crown", 9, 13) { tr("Gain %s Charge every turn.", it) },
        RelicId.SMALL_FRY to common("Small Fry", 3, 4) { tr("Each placed 2 or 3 gives %s Shield.", it) },
        RelicId.EVEN_KEEL to common("Even Keel", 2, 3) { tr("Even dice in Attack deal +%s.", it) },
        RelicId.ODD_SOCK to common("Odd Sock", 12, 18) { tr("Each odd die in Evade adds +%s%% dodge.", it) },
        RelicId.WAR_HORN to rare("War Horn", 16, 24) { tr("Attack +%s on every third turn.", it) },
        RelicId.PIGGY_BANK to common("Piggy Bank", 8, 12) { tr("A Parry earns %s gold.", it) },
        RelicId.THORN_MAIL to rare("Thorn Mail", 9, 14) { tr("A hit that hurts you deals %s damage back.", it) },
        RelicId.BANDAGES to common("Bandages", 5, 7) { tr("Heal %s after each fight won.", it) },
        RelicId.BATTERY to common("Battery", 7, 10) { tr("Every fight starts with %s Charge.", it) },
        RelicId.EXECUTIONER to rare("Executioner", 8, 12) { tr("Attack +%s against an enemy below half HP.", it) },
        RelicId.LUCKY_SEVEN to common("Lucky Seven", 12, 18) { tr("Two dice in a slot that add to 7 deal %s damage.", it) },
        RelicId.TRINITY to epic("Trinity", 12, 20) { tr("Using three slots in one turn deals %s damage.", it) },
        RelicId.RED_FANG to epic("Red Fang", 30, 45) { tr("Heal %s%% of the damage your Attack deals.", it) },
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
    /** The two special dice a run starts with, and the second pair the camp sells. */
    val dice: List<DieType>,
    val secondDice: List<DieType>,
)

object HeroConfig {
    val all: Map<HeroId, HeroDef> = mapOf(
        HeroId.KNIGHT to HeroDef(
            "Knight", "Balanced. No weakness.", hp = 33,
            dice = listOf(DieType.STONE, DieType.HEAVY), secondDice = listOf(DieType.PRISM, DieType.SPARK),
        ),
        HeroId.ROGUE to HeroDef(
            "Rogue", "+2 Flips, +25% dodge, dodges strike back. One Guard slot.",
            hp = 40, bonusFlips = 2, dodgeBonus = 25, guardSlots = 1, dodgeDamage = 10,
            dice = listOf(DieType.SWINGY, DieType.GALE), secondDice = listOf(DieType.PRISM, DieType.GILDED),
        ),
        HeroId.BERSERKER to HeroDef(
            "Berserker", "Attack grows as HP drops. One Evade slot.",
            hp = 39, evadeSlots = 1, ragePerHp = 4,
            dice = listOf(DieType.VAMPIRE, DieType.EMBER), secondDice = listOf(DieType.HEAVY, DieType.FROST),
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
    /** A boss rule that changes how the fight has to be played. */
    val rule: String = "",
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
            rule = "Roots lock a slot you filled last turn.",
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
            rule = "Every 2nd turn he takes your best die.",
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
        EnemyId.MIMIC to EnemyDef(
            "Mimic",
            listOf(
                Intent("CHOMP", speed = 2, damage = 14),
                Intent("TONGUE LASH", speed = 5, damage = 10),
                Intent("PLAY DEAD", damage = 0, interrupt = 12),
                Intent("LID SLAM", speed = 1, damage = 21),
            ),
            hpPercent = 95,
            trait = "Its bites steal your gold.",
        ),
        EnemyId.SOUL_EATER to EnemyDef(
            "Soul Eater",
            listOf(
                Intent("GNAW", speed = 3, damage = 13),
                Intent("WAIL", damage = 12, undodgeable = true),
                Intent("FEAST", damage = 0, interrupt = 13, heal = 14),
                Intent("REND", speed = 2, damage = 22),
            ),
            hpPercent = 85,
            trait = "Heals for each die of 6 or more you place.",
        ),
        EnemyId.LAVA_MAW to EnemyDef(
            "Lava Maw",
            listOf(
                Intent("SPIT", speed = 3, damage = 15),
                Intent("CRUSH", speed = 1, damage = 24),
                Intent("SWELL", damage = 0, interrupt = 17),
                Intent("ERUPTION", damage = 18, undodgeable = true),
            ),
            hpPercent = 90,
            trait = "Heals if your Guard is empty.",
        ),
        EnemyId.BAT to EnemyDef(
            "Blood Bat",
            listOf(
                Intent("SWOOP", speed = 6, damage = 12),
                Intent("DRAIN", speed = 4, damage = 10, heal = 8),
                Intent("HANG BACK", damage = 0, interrupt = 10),
                Intent("FRENZY", speed = 5, damage = 20),
            ),
            hpPercent = 78,
            trait = "Fast, and drinks to heal.",
        ),
        EnemyId.ICE_KNIGHT to EnemyDef(
            "Rime Knight",
            listOf(
                Intent("FROST EDGE", speed = 2, damage = 14, hex = Hex.CHILL),
                Intent("ICE WALL", speed = 1, damage = 9, shield = 12),
                Intent("RAISE SWORD", damage = 0, interrupt = 15),
                Intent("SHATTER", speed = 2, damage = 25, unblockable = true),
            ),
            hpPercent = 90,
            trait = "Walls up and chills your dice.",
        ),
        EnemyId.SALAMANDER to EnemyDef(
            "Salamander",
            listOf(
                Intent("TAIL FLICK", speed = 5, damage = 14, hex = Hex.FLIP_DIE),
                Intent("BURROW", speed = 2, damage = 11, shield = 13),
                Intent("GLOW", damage = 0, interrupt = 16, heal = 18),
                Intent("FLAME JET", damage = 21, undodgeable = true),
            ),
            hpPercent = 92,
            trait = "Curses dice and hides in the ash.",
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
        EnemyId.SKELETON to EnemyDef(
            "Bone Archer",
            listOf(
                Intent("LOOSE", speed = 6, damage = 12),
                Intent("BONE SHIELD", speed = 3, damage = 9, shield = 8),
                Intent("TAKE AIM", damage = 0, interrupt = 13),
                Intent("PIERCING SHOT", speed = 5, damage = 23, unblockable = true),
            ),
            hpPercent = 85,
            trait = "Fast arrows, hard to dodge.",
        ),
        EnemyId.WRAITH to EnemyDef(
            "Frost Wraith",
            listOf(
                Intent("CHILL TOUCH", speed = 3, damage = 12, hex = Hex.CHILL),
                Intent("HOWL", damage = 14, undodgeable = true),
                Intent("GATHER COLD", damage = 0, interrupt = 14),
                Intent("BLIZZARD", speed = 2, damage = 22, hex = Hex.CHILL),
            ),
            hpPercent = 90,
            trait = "Chills your best die by 2.",
        ),
        EnemyId.REVENANT to EnemyDef(
            "Crypt Revenant",
            listOf(
                Intent("RUSTED BLADE", speed = 2, damage = 14, shield = 6),
                Intent("BULWARK", speed = 1, damage = 8, shield = 14),
                Intent("WIND BACK", damage = 0, interrupt = 16),
                Intent("GRAVE CLEAVE", speed = 1, damage = 26),
            ),
            hpPercent = 90,
            trait = "Hides behind heavy shields.",
        ),
        EnemyId.IMP to EnemyDef(
            "Flame Imp",
            listOf(
                Intent("SCRATCH", speed = 6, damage = 12),
                Intent("SNATCH", speed = 5, damage = 9, hex = Hex.STEAL_DIE),
                Intent("CACKLE", speed = 4, damage = 10, hex = Hex.FLIP_DIE),
                Intent("FIREBALL", speed = 3, damage = 19, unblockable = true),
            ),
            hpPercent = 80,
            trait = "Steals and curses dice.",
        ),
        EnemyId.HOUND to EnemyDef(
            "Cinder Hound",
            listOf(
                Intent("BITE", speed = 4, damage = 15),
                Intent("LUNGE", speed = 5, damage = 18),
                Intent("CIRCLE", damage = 0, interrupt = 15),
                Intent("MAUL", speed = 2, damage = 28),
                Intent("HEAT WAVE", damage = 12, undodgeable = true),
            ),
            hpPercent = 100,
            trait = "Attacks hard and often.",
        ),
        EnemyId.PRIEST to EnemyDef(
            "Ash Priest",
            listOf(
                Intent("SMITE", speed = 2, damage = 16, unblockable = true),
                Intent("DARK RITE", damage = 0, interrupt = 16, heal = 30),
                Intent("BINDING", speed = 3, damage = 12, hex = Hex.LOCK_SLOT),
                Intent("IMMOLATE", damage = 20, undodgeable = true),
            ),
            hpPercent = 95,
            trait = "Heals a lot unless interrupted.",
        ),
        EnemyId.DRAKE to EnemyDef(
            "Ember Drake",
            listOf(
                Intent("TALON", speed = 3, damage = 20),
                Intent("SCALES UP", speed = 2, damage = 12, shield = 14),
                Intent("INHALE", damage = 0, interrupt = 22),
                Intent("DRAGONFIRE", damage = 30, undodgeable = true, unblockable = true),
                Intent("TAIL SWEEP", speed = 4, damage = 18, hex = Hex.LOCK_SLOT),
            ),
            hpPercent = 100,
            trait = "Its breath ignores guard and dodge.",
            rule = "Each slot with two dice scorches you for ${Rules.SCORCH_DAMAGE}.",
        ),
    )
}

/** One map of ten steps with its own enemies. HP and damage grow with each step. */
data class ZoneDef(
    val title: String,
    val enemies: List<EnemyId>,
    val boss: EnemyId,
    val hp: Int,
    val hpPerStep: Int,
    val damageBonus: Int,
    val bossHp: Int,
    val gold: Int,
    val bossGold: Int,
)

object ZoneConfig {
    val all = listOf(
        ZoneDef(
            "THE DUNGEON", listOf(EnemyId.GOBLIN, EnemyId.JINX, EnemyId.CUTPURSE, EnemyId.OOZE, EnemyId.MIMIC, EnemyId.BAT), EnemyId.THORNBACK,
            hp = 50, hpPerStep = 4, damageBonus = 0, bossHp = 120, gold = 18, bossGold = 60,
        ),
        ZoneDef(
            "FROZEN CRYPT", listOf(EnemyId.GARGOYLE, EnemyId.SKELETON, EnemyId.WRAITH, EnemyId.REVENANT, EnemyId.SOUL_EATER, EnemyId.ICE_KNIGHT), EnemyId.WARDEN,
            hp = 115, hpPerStep = 10, damageBonus = 6, bossHp = 295, gold = 22, bossGold = 80,
        ),
        ZoneDef(
            "EMBER DEPTHS", listOf(EnemyId.IMP, EnemyId.HOUND, EnemyId.PRIEST, EnemyId.LAVA_MAW, EnemyId.SALAMANDER), EnemyId.DRAKE,
            hp = 185, hpPerStep = 16, damageBonus = 12, bossHp = 475, gold = 26, bossGold = 120,
        ),
    )

    /** Endless zones reuse the three themes with ever larger numbers. */
    fun of(zone: Int): ZoneDef {
        val theme = all[zone % all.size]
        if (zone < all.size) return theme
        val past = zone - all.size
        return theme.copy(
            title = theme.title + " " + "I".repeat(1 + (zone / all.size).coerceAtMost(3)),
            hp = 290 + 90 * past, hpPerStep = 22 + 6 * past, damageBonus = 18 + 4 * past + past * past / 3,
            bossHp = 850 + 280 * past, gold = 28, bossGold = 130,
        )
    }
}

object MapConfig {
    /** Bottom to top: ten steps, ending in the zone's boss. */
    val rows = listOf(
        RowType.START, RowType.MIXED, RowType.MIXED, RowType.CAMP, RowType.MIXED,
        RowType.MIXED, RowType.CAMP, RowType.MIXED, RowType.CAMP, RowType.BOSS,
    )

    const val ELITE_PERCENT = 30
    const val TREASURE_PERCENT = 15
    const val SHOP_PERCENT = 8
    const val EVENT_PERCENT = 18
}
