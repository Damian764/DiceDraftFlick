package com.dicedraft.flick.engine

import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.model.*
import kotlin.math.max
import kotlin.math.min

data class Outcome(
    val steps: List<ResolveStep>,
    val playerHp: Int,
    val playerShield: Int,
    val enemyHp: Int,
    val enemyShield: Int,
    val charge: Int,
    val heavyStrikeReady: Boolean,
)

/** What the current draft would do, assuming any dodge fails. Used by the live preview. */
data class Preview(
    val attack: Int,
    val guard: Int,
    /** Percent, 0 when no dice are in Evade or the enemy cannot act. */
    val dodgeChance: Int,
    val charge: Int,
    val incoming: Int,
    val parry: Boolean,
    val damageTaken: Int,
)

/** Pure turn maths. END TURN and the live preview both use it, so they always agree. */
object Combat {

    /** Total a slot produces, including Heavy Metal and Double Down. */
    fun slotPower(state: GameState, slot: SlotType): Int {
        val dice = state.diceIn(slot)
        fun power(d: Die): Int {
            val metal = slot == SlotType.ATTACK &&
                RelicId.HEAVY_METAL in state.relics && d.value >= Rules.HEAVY_METAL_MIN
            return d.value + if (metal) Rules.HEAVY_METAL_BONUS else 0
        }
        val base = dice.sumOf(::power)
        val pair = dice.size == 2 && dice[0].value == dice[1].value
        return if (pair && RelicId.DOUBLE_DOWN in state.relics) base * 2 else base
    }

    fun incomingDamage(state: GameState): Int {
        if (state.enemyStunned) return 0
        val frost = state.dice.filter { it.slot != null && it.type == DieType.FROST }.sumOf { it.value }
        return max(0, state.enemy.intent.damage - frost)
    }

    fun dodgeChance(state: GameState): Int {
        if (state.enemyStunned || state.diceIn(SlotType.EVADE).isEmpty()) return 0
        val margin = slotPower(state, SlotType.EVADE) - state.enemy.intent.speed
        return (margin * Rules.EVADE_PERCENT_PER_PIP).coerceIn(0, Rules.EVADE_MAX_PERCENT)
    }

    /** Parry compares the printed values of the Guard dice with the incoming hit. */
    fun isParry(state: GameState): Boolean {
        val incoming = incomingDamage(state)
        return incoming > 0 && state.diceIn(SlotType.GUARD).sumOf { it.value } == incoming
    }

    /** [dodged] is the result of the dodge roll, which the engine makes. */
    fun resolve(state: GameState, dodged: Boolean = false): Outcome {
        var hp = state.playerHp
        var shield = state.playerShield
        var enemyHp = state.enemy.hp
        var enemyShield = state.enemy.shield
        var charge = state.charge
        var ready = false
        val steps = mutableListOf<ResolveStep>()

        fun step(kind: StepKind, text: String, onEnemy: Boolean) {
            steps += ResolveStep(kind, text, onEnemy, hp, shield, enemyHp, enemyShield, charge)
        }

        fun hitEnemy(amount: Int) {
            val blocked = min(enemyShield, amount)
            enemyShield -= blocked
            enemyHp = max(0, enemyHp - (amount - blocked))
        }

        val attack = slotPower(state, SlotType.ATTACK)
        if (attack > 0) {
            hitEnemy(attack)
            step(StepKind.ATTACK, "-$attack", onEnemy = true)
            if (state.enemy.id == EnemyId.THORNBACK) {
                val low = state.diceIn(SlotType.ATTACK).count { it.value <= Rules.THORNS_MAX_FACE }
                if (low > 0) {
                    val thorns = low * Rules.THORNS_DAMAGE
                    hp = max(0, hp - thorns)
                    step(StepKind.THORNS, "THORNS -$thorns", onEnemy = false)
                }
            }
        }

        val guard = slotPower(state, SlotType.GUARD)
        if (guard > 0) {
            shield += guard
            step(StepKind.GUARD, "+$guard SHIELD", onEnemy = false)
        }

        val gained = slotPower(state, SlotType.CHARGE)
        if (gained > 0) {
            charge += gained
            if (charge >= Rules.CHARGE_MAX) {
                charge = min(charge - Rules.CHARGE_MAX, Rules.CHARGE_MAX - 1)
                ready = true
                step(StepKind.CHARGE, "CHARGED!", onEnemy = false)
            } else {
                step(StepKind.CHARGE, "+$gained CHARGE", onEnemy = false)
            }
        }

        if (state.enemyStunned) {
            hitEnemy(Rules.HEAVY_STRIKE_DAMAGE)
            step(StepKind.HEAVY_STRIKE, "HEAVY STRIKE -${Rules.HEAVY_STRIKE_DAMAGE}", onEnemy = true)
        }

        // The enemy only acts if both sides are still standing.
        if (enemyHp > 0 && hp > 0) {
            val incoming = incomingDamage(state)
            // Enemy shield lasts until its next action, then is replaced.
            enemyShield = if (state.enemyStunned) 0 else state.enemy.intent.shield
            when {
                state.enemyStunned -> step(StepKind.STUNNED, "STUNNED", onEnemy = true)
                isParry(state) -> {
                    val reflect =
                        if (RelicId.SPIKED_SHIELD in state.relics) incoming else incoming / 2
                    // Reflected damage goes through shield.
                    enemyHp = max(0, enemyHp - reflect)
                    step(StepKind.PARRY, "PARRY! -$reflect", onEnemy = true)
                }
                dodged -> step(StepKind.DODGE, "DODGED", onEnemy = false)
                else -> {
                    if (state.diceIn(SlotType.EVADE).isNotEmpty()) {
                        step(StepKind.EVADE, "TOO SLOW!", onEnemy = false)
                    }
                    val blocked = min(shield, incoming)
                    shield -= blocked
                    hp = max(0, hp - (incoming - blocked))
                    val text = if (incoming - blocked > 0) "-${incoming - blocked}" else "BLOCKED"
                    step(StepKind.ENEMY_HIT, text, onEnemy = false)
                }
            }
        }

        shield = if (RelicId.MOMENTUM in state.relics) min(shield, Rules.MOMENTUM_CAP) else 0
        return Outcome(steps, hp, shield, enemyHp, enemyShield, charge, ready)
    }

    fun preview(state: GameState): Preview {
        val outcome = resolve(state)
        return Preview(
            attack = slotPower(state, SlotType.ATTACK),
            guard = slotPower(state, SlotType.GUARD),
            dodgeChance = dodgeChance(state),
            charge = slotPower(state, SlotType.CHARGE),
            incoming = incomingDamage(state),
            parry = isParry(state),
            damageTaken = state.playerHp - outcome.playerHp,
        )
    }
}
