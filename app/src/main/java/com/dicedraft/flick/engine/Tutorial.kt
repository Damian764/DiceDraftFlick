package com.dicedraft.flick.engine

import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.model.*

/** One turn of the guided fight: a set position, what to do with it, and when it counts as done. */
class Lesson(
    val title: String,
    val text: String,
    /** Shown if END TURN is pressed before [done]. */
    val nudge: String,
    val state: GameState,
    val done: (GameState) -> Boolean,
)

/**
 * A scripted fight against a training goblin. It runs on the real rules, but its
 * states are never saved and count towards nothing.
 */
object Tutorial {

    private fun position(
        step: Int, faces: List<Int>, intent: Intent, enemyHp: Int = 40, enemyShield: Int = 0,
        flips: Int = 0, rerolls: Int = 0, charge: Int = 0, stunned: Boolean = false,
    ): GameState = GameEngine.newRun("tutorial").copy(
        phase = Phase.DRAFTING, fightIndex = step, turn = 2,
        dice = faces.mapIndexed { i, face -> Die(i, DieType.STANDARD, face) },
        enemy = EnemyState(EnemyId.GOBLIN, "Training Goblin", enemyHp, 40, enemyShield, intent),
        flips = flips, turnRerolls = rerolls, combatRerolls = 0, charge = charge, enemyStunned = stunned,
    )

    private fun GameState.count(slot: SlotType) = diceIn(slot).size

    val lessons: List<Lesson> by lazy {
        listOf(
            Lesson(
                "ATTACK",
                "Drag or flick both dice into ATTACK, then press END TURN. The number on the card is your damage.",
                "Put both dice into ATTACK first.",
                position(0, listOf(5, 3), Intent("POKE", damage = 4, speed = 3)),
            ) { it.count(SlotType.ATTACK) == 2 },
            Lesson(
                "GUARD",
                "The enemy shows its next hit at the top: 9. GUARD soaks damage. Put both dice there.",
                "Put both dice into GUARD.",
                position(1, listOf(5, 2), Intent("BASH", damage = 9, speed = 3), enemyHp = 32),
            ) { it.count(SlotType.GUARD) == 2 },
            Lesson(
                "PARRY",
                "Make GUARD exactly 7, the same as the hit. You take nothing and throw half of it back.",
                "GUARD has to add up to exactly 7. Tap a die in a slot to take it back.",
                position(2, listOf(4, 3, 6), Intent("SLASH", damage = 7, speed = 3), enemyHp = 32),
            ) { Combat.isParry(it) },
            Lesson(
                "PAIR",
                "It raised a shield. Two equal dice in ATTACK are a PAIR and go straight through it.",
                "Put the two matching dice into ATTACK.",
                position(3, listOf(4, 2, 4), Intent("POKE", damage = 4, speed = 3), enemyHp = 29, enemyShield = 10),
            ) { Combat.combo(it, SlotType.ATTACK) == Combo.PAIR },
            Lesson(
                "EVADE",
                "A slow, heavy hit. Each EVADE point above its SPEED is a 10% chance to dodge. Put the 6 there.",
                "Put the 6 into EVADE.",
                position(4, listOf(6, 2), Intent("SMASH", damage = 12, speed = 1), enemyHp = 21),
            ) { state -> state.diceIn(SlotType.EVADE).any { it.value == 6 } },
            Lesson(
                "FLIP AND REROLL",
                "Tap the 1, then FLIP: it turns to the opposite face, a 6. REROLL throws every die left in the tray.",
                "Tap a die, then press FLIP.",
                position(5, listOf(1, 2), Intent("POKE", damage = 4, speed = 3), enemyHp = 21, flips = 1, rerolls = 1),
            ) { it.flips == 0 },
            Lesson(
                "CHARGE",
                "CHARGE fills a meter. At ${Rules.CHARGE_MAX} the enemy is stunned for a turn. Fill it now.",
                "Put dice into CHARGE until the meter reaches ${Rules.CHARGE_MAX}.",
                position(6, listOf(6, 3), Intent("BASH", damage = 6, speed = 3), enemyHp = 18, charge = 14),
            ) { it.charge + Combat.preview(it).charge >= Rules.CHARGE_MAX },
            Lesson(
                "HEAVY STRIKE",
                "Stunned! It cannot act, and a free heavy strike lands. Finish it off.",
                "Put enough into ATTACK to kill it.",
                position(7, listOf(5, 5, 2), Intent("BASH", damage = 6, speed = 3), enemyHp = 18, stunned = true),
            ) { Combat.preview(it).damageDealt >= it.enemy.hp },
        )
    }
}
