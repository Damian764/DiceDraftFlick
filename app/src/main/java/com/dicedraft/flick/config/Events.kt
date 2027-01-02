package com.dicedraft.flick.config

/** What one choice does. Costs are negative numbers. */
data class Effect(
    val hp: Int = 0,
    val maxHp: Int = 0,
    val gold: Int = 0,
    val flips: Int = 0,
    /** A random relic; [rare] skips the common ones. */
    val relic: Boolean = false,
    val rare: Boolean = false,
    val upgradeDie: Boolean = false,
    val upgradeRelic: Boolean = false,
    val newDie: Boolean = false,
    /** Percent chance that the relic is a legendary one. */
    val legend: Int = 0,
)

/** [chance] under 100 makes it a gamble: [win] happens or [lose] does. */
data class EventChoice(
    val label: String,
    val detail: String,
    val win: Effect,
    val lose: Effect = Effect(),
    val chance: Int = 100,
)

data class EventDef(val title: String, val text: String, val choices: List<EventChoice>)

enum class EventId { ALTAR, SMITH, GAMBLER, SPRING, CHEST, COLLECTOR, SLEEPER, DUMMY, WELL, PRISONER, ORB, LIBRARY, ARMOURY, MUSHROOMS, SHRINE, VAULT }

object EventConfig {
    private val leave = EventChoice("Walk on", "Nothing happens.", Effect())

    val all: Map<EventId, EventDef> = mapOf(
        EventId.ALTAR to EventDef(
            "Blood Altar", "The stone is still warm. It wants something from you.",
            listOf(
                EventChoice("Bleed on it", "Lose 9 HP. Gain a rare relic.", Effect(hp = -9, relic = true, rare = true)),
                leave,
            ),
        ),
        EventId.SMITH to EventDef(
            "Wandering Smith", "A dwarf with a portable anvil and no patience.",
            listOf(
                EventChoice("Sharpen a die", "Pay 30 gold.", Effect(gold = -30, upgradeDie = true)),
                EventChoice("Temper a relic", "Pay 30 gold.", Effect(gold = -30, upgradeRelic = true)),
                leave,
            ),
        ),
        EventId.GAMBLER to EventDef(
            "The Gambler", "\"One throw. Double or nothing, more or less.\"",
            listOf(
                EventChoice("Bet 25 gold", "50%: win 60. 50%: lose the bet.", Effect(gold = 35), Effect(gold = -25), 50),
                EventChoice("Bet your blood", "50%: a relic. 50%: lose 12 HP.", Effect(relic = true), Effect(hp = -12), 50),
                leave,
            ),
        ),
        EventId.SPRING to EventDef(
            "Glowing Spring", "Clear water in a place that has none.",
            listOf(
                EventChoice("Drink", "Heal 18 HP.", Effect(hp = 18)),
                EventChoice("Bathe", "+5 max HP.", Effect(maxHp = 5)),
            ),
        ),
        EventId.CHEST to EventDef(
            "Cursed Chest", "It breathes, very slowly.",
            listOf(
                EventChoice("Force it open", "A relic, but -3 max HP.", Effect(maxHp = -3, relic = true)),
                EventChoice("Shake it", "Take 20 loose coins.", Effect(gold = 20)),
            ),
        ),
        EventId.COLLECTOR to EventDef(
            "Dice Collector", "Her coat rattles when she moves.",
            listOf(
                EventChoice("Trade a finger bone", "-6 max HP. Get a special die.", Effect(maxHp = -6, newDie = true)),
                EventChoice("Buy from the coat", "Pay 40 gold for a special die.", Effect(gold = -40, newDie = true)),
                leave,
            ),
        ),
        EventId.SLEEPER to EventDef(
            "Sleeping Ogre", "He is lying on a very full sack.",
            listOf(
                EventChoice("Cut the sack", "70%: 45 gold. 30%: lose 14 HP.", Effect(gold = 45), Effect(hp = -14), 70),
                leave,
            ),
        ),
        EventId.DUMMY to EventDef(
            "Old Training Yard", "A splintered dummy and a rack of blunt blades.",
            listOf(
                EventChoice("Train hard", "Lose 7 HP. +1 Flip in every fight.", Effect(hp = -7, flips = 1)),
                EventChoice("Rest instead", "Heal 8 HP.", Effect(hp = 8)),
            ),
        ),
        EventId.WELL to EventDef(
            "Wishing Well", "Far below, something glitters and something splashes.",
            listOf(
                EventChoice("Toss a wish", "Pay 25 gold. +6 max HP.", Effect(gold = -25, maxHp = 6)),
                EventChoice("Climb down", "50%: 50 gold. 50%: lose 10 HP.", Effect(gold = 50), Effect(hp = -10), 50),
                leave,
            ),
        ),
        EventId.PRISONER to EventDef(
            "Chained Stranger", "\"This loop or the next. Somebody has to break it.\"",
            listOf(
                EventChoice("Break the chain", "Lose 9 HP. Upgrade a relic.", Effect(hp = -9, upgradeRelic = true)),
                EventChoice("Take his purse", "+30 gold, but -3 max HP.", Effect(gold = 30, maxHp = -3)),
                leave,
            ),
        ),
        EventId.ORB to EventDef(
            "Humming Orb", "It is warm, and it knows your name.",
            listOf(
                EventChoice("Touch it", "50%: a rare relic. 50%: -6 max HP.", Effect(relic = true, rare = true), Effect(maxHp = -6), 50),
                EventChoice("Smash it", "+30 gold, lose 6 HP.", Effect(gold = 30, hp = -6)),
                leave,
            ),
        ),
        EventId.LIBRARY to EventDef(
            "Burnt Library", "One shelf survived. Your own handwriting is on a spine.",
            listOf(
                EventChoice("Read all night", "Lose 8 HP. +1 Flip in every fight.", Effect(hp = -8, flips = 1)),
                EventChoice("Sell the books", "+25 gold.", Effect(gold = 25)),
                leave,
            ),
        ),
        EventId.ARMOURY to EventDef(
            "Rusted Armoury", "Most of it crumbles. Not all.",
            listOf(
                EventChoice("Dig through it", "60%: a relic. 40%: lose 8 HP.", Effect(relic = true), Effect(hp = -8), 60),
                EventChoice("Hone a die", "Lose 6 HP. Upgrade a die.", Effect(hp = -6, upgradeDie = true)),
                leave,
            ),
        ),
        EventId.MUSHROOMS to EventDef(
            "Pale Mushrooms", "They glow. They smell like breakfast.",
            listOf(
                EventChoice("Eat one", "60%: heal 20 HP. 40%: lose 8 HP.", Effect(hp = 20), Effect(hp = -8), 60),
                EventChoice("Dry them and sell", "+18 gold.", Effect(gold = 18)),
                leave,
            ),
        ),
        EventId.SHRINE to EventDef(
            "Forgotten Shrine", "Whoever was worshipped here still takes coin.",
            listOf(
                EventChoice("Pay tribute", "Pay 45 gold. A rare relic.", Effect(gold = -45, relic = true, rare = true)),
                EventChoice("Pray", "Heal 10 HP.", Effect(hp = 10)),
            ),
        ),
        EventId.VAULT to EventDef(
            "Sealed Vault", "The lock is shaped like a hand. It is warm.",
            listOf(
                EventChoice(
                    "Open it with blood", "Lose 10 max HP. A rare relic, 25% legendary.",
                    Effect(maxHp = -10, relic = true, rare = true, legend = 25),
                ),
                leave,
            ),
        ),
    )
}
