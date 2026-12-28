package com.dicedraft.flick.engine

import com.dicedraft.flick.config.HeroConfig
import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.model.*
import kotlin.math.abs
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
    val interrupted: Boolean,
    val flips: Int,
    val burn: Int,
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
    /** HP the enemy loses this turn, if any dodge fails. */
    val damageDealt: Int,
)

/** Pure turn maths. END TURN and the live preview both use it, so they always agree. */
object Combat {

    fun combo(state: GameState, slot: SlotType): Combo? {
        val dice = state.diceIn(slot)
        if (dice.size != 2) return null
        return when (abs(dice[0].value - dice[1].value)) {
            0 -> Combo.PAIR
            1 -> Combo.RUN
            else -> null
        }
    }

    /** Total a slot produces, including relics and combo bonuses. */
    fun slotPower(state: GameState, slot: SlotType): Int {
        val dice = state.diceIn(slot)
        fun power(d: Die): Int {
            val metal = slot == SlotType.ATTACK &&
                RelicId.HEAVY_METAL in state.relics && d.value >= Rules.HEAVY_METAL_MIN
            val bounced = slot == SlotType.ATTACK &&
                state.enemy.id == EnemyId.GARGOYLE && d.value < Rules.STONE_SKIN_MIN
            if (bounced) return 0
            return d.value + if (metal) Rules.HEAVY_METAL_BONUS else 0
        }
        val combo = combo(state, slot)
        var total = dice.sumOf(::power)
        if (combo == Combo.PAIR && RelicId.DOUBLE_DOWN in state.relics) total *= 2
        if (slot == SlotType.ATTACK && dice.isNotEmpty()) total += attackBonus(state)
        return total + when {
            slot == SlotType.ATTACK && combo == Combo.RUN -> Rules.ATTACK_RUN_BONUS
            slot == SlotType.CHARGE && combo == Combo.PAIR -> Rules.CHARGE_PAIR_BONUS
            slot == SlotType.CHARGE && combo == Combo.RUN -> Rules.CHARGE_RUN_BONUS
            else -> 0
        }
    }

    /** Flat bonus from hero and relics, only when something is in Attack. */
    private fun attackBonus(state: GameState): Int {
        var bonus = 0
        val rage = HeroConfig.all.getValue(state.hero).ragePerHp
        if (rage > 0) bonus += (state.playerMaxHp - state.playerHp) / rage
        if (RelicId.OPENING_MOVE in state.relics && state.turn == 1) bonus += Rules.OPENING_BONUS
        if (RelicId.BLOOD_PACT in state.relics && state.playerHp * 2 < state.playerMaxHp) {
            bonus += Rules.BLOOD_PACT_BONUS
        }
        return bonus
    }

    fun capacity(state: GameState, slot: SlotType): Int {
        val hero = HeroConfig.all.getValue(state.hero)
        return when (slot) {
            SlotType.GUARD -> hero.guardSlots
            SlotType.EVADE -> hero.evadeSlots
            else -> slot.capacity
        }
    }

    fun canDodge(state: GameState): Boolean =
        !state.enemyStunned && !state.enemy.intent.undodgeable && state.enemy.intent.damage > 0

    fun incomingDamage(state: GameState): Int {
        if (state.enemyStunned) return 0
        val frost = state.dice.filter { it.slot != null && it.type == DieType.FROST }.sumOf { it.value }
        return max(0, state.enemy.intent.damage - frost)
    }

    fun dodgeChance(state: GameState): Int {
        if (!canDodge(state) || state.diceIn(SlotType.EVADE).isEmpty()) return 0
        val margin = slotPower(state, SlotType.EVADE) - state.enemy.intent.speed
        val pair = if (combo(state, SlotType.EVADE) == Combo.PAIR) Rules.EVADE_PAIR_BONUS else 0
        val hero = HeroConfig.all.getValue(state.hero).dodgeBonus
        return (margin * Rules.EVADE_PERCENT_PER_PIP + pair + hero).coerceIn(0, Rules.EVADE_MAX_PERCENT)
    }

    /** Parry compares the printed values of the Guard dice with the incoming hit. */
    fun isParry(state: GameState): Boolean {
        val incoming = incomingDamage(state)
        return !state.enemy.intent.unblockable && incoming > 0 && state.diceIn(SlotType.GUARD).sumOf { it.value } == incoming
    }

    /** [dodged] is the result of the dodge roll, which the engine makes. */
    fun resolve(state: GameState, dodged: Boolean = false): Outcome {
        var hp = state.playerHp
        var shield = state.playerShield
        var enemyHp = state.enemy.hp
        var enemyShield = state.enemy.shield
        var charge = state.charge
        var ready = false
        var interrupted = false
        var flips = state.flips
        var burn = state.enemy.burn
        fun has(relic: RelicId) = relic in state.relics
        val steps = mutableListOf<ResolveStep>()

        fun step(kind: StepKind, text: String, onEnemy: Boolean) {
            steps += ResolveStep(kind, text, onEnemy, hp, shield, enemyHp, enemyShield, charge)
        }

        fun hitEnemy(amount: Int) {
            val blocked = min(enemyShield, amount)
            enemyShield -= blocked
            enemyHp = max(0, enemyHp - (amount - blocked))
        }

        fun heal(amount: Int) {
            val gained = min(amount, state.playerMaxHp - hp)
            if (hp > 0 && gained > 0) {
                hp += gained
                step(StepKind.HEAL, "+$gained HP", onEnemy = false)
            }
        }

        fun addCharge(amount: Int) {
            if (amount <= 0) return
            charge += amount
            if (charge >= Rules.CHARGE_MAX) {
                charge = min(charge - Rules.CHARGE_MAX, Rules.CHARGE_MAX - 1)
                ready = true
                step(StepKind.CHARGE, "CHARGED!", onEnemy = false)
            } else {
                step(StepKind.CHARGE, "+$amount CHARGE", onEnemy = false)
            }
        }

        /** Relic damage: ignores shield. */
        fun zap(amount: Int, text: String) {
            if (amount <= 0 || enemyHp <= 0) return
            enemyHp = max(0, enemyHp - amount)
            step(StepKind.ATTACK, "$text -$amount", onEnemy = true)
        }

        val intent = state.enemy.intent
        val attack = slotPower(state, SlotType.ATTACK)
        if (attack > 0) {
            val before = enemyHp
            // A pair in Attack goes straight through shield.
            if (combo(state, SlotType.ATTACK) == Combo.PAIR) {
                enemyHp = max(0, enemyHp - attack)
                step(StepKind.ATTACK, "PIERCE -$attack", onEnemy = true)
            } else {
                hitEnemy(attack)
                step(StepKind.ATTACK, "-$attack", onEnemy = true)
            }
            if (intent.interrupt > 0 && enemyHp > 0 && before - enemyHp >= intent.interrupt) {
                interrupted = true
                step(StepKind.INTERRUPT, "INTERRUPTED!", onEnemy = true)
            }
            if (state.enemy.id == EnemyId.THORNBACK) {
                val low = state.diceIn(SlotType.ATTACK).count { it.value <= Rules.THORNS_MAX_FACE }
                if (low > 0) {
                    val thorns = low * Rules.THORNS_DAMAGE
                    hp = max(0, hp - thorns)
                    step(StepKind.THORNS, "THORNS -$thorns", onEnemy = false)
                }
            }
        }

        if (combo(state, SlotType.ATTACK) == Combo.RUN && has(RelicId.LEECH)) heal(Rules.LEECH_HEAL)
        if (combo(state, SlotType.ATTACK) == Combo.PAIR && has(RelicId.EMBERS)) {
            burn += Rules.EMBERS_BURN
            step(StepKind.ATTACK, "BURN $burn", onEnemy = true)
        }

        val guard = slotPower(state, SlotType.GUARD)
        if (guard > 0) {
            shield += guard
            step(StepKind.GUARD, "+$guard SHIELD", onEnemy = false)
            if (has(RelicId.SHIELD_BASH)) zap(guard / 2, "BASH")
        }
        var guardCharge = 0
        when (combo(state, SlotType.GUARD)) {
            Combo.PAIR -> {
                heal(Rules.GUARD_PAIR_HEAL)
                if (has(RelicId.IRON_WILL)) guardCharge = Rules.IRON_WILL_CHARGE
            }
            Combo.RUN -> if (flips < Rules.FLIPS_MAX) {
                flips++
                step(StepKind.HEAL, "+1 FLIP", onEnemy = false)
            }
            null -> Unit
        }

        val placed = state.dice.filter { it.slot != null }
        if (has(RelicId.SNAKE_EYES)) {
            zap(placed.count { it.value == 1 } * Rules.SNAKE_EYES_DAMAGE, "SNAKE EYES")
        }
        val lucky = if (has(RelicId.LUCKY_SIX)) placed.count { it.value == 6 } else 0
        addCharge(slotPower(state, SlotType.CHARGE) + guardCharge + lucky)

        if (state.enemyStunned) {
            val strike = Rules.HEAVY_STRIKE_DAMAGE +
                if (has(RelicId.CAPACITOR)) Rules.CAPACITOR_BONUS else 0
            hitEnemy(strike)
            step(StepKind.HEAVY_STRIKE, "HEAVY STRIKE -$strike", onEnemy = true)
        }

        // The enemy only acts if both sides are still standing.
        if (enemyHp > 0 && hp > 0) {
            if (!state.enemyStunned && !interrupted && intent.heal > 0) {
                val gained = min(intent.heal, state.enemy.maxHp - enemyHp)
                if (gained > 0) {
                    enemyHp += gained
                    step(StepKind.WIND_UP, "ENEMY +$gained HP", onEnemy = true)
                }
            }
            val incoming = incomingDamage(state)
            // Enemy shield lasts until its next action, then is replaced.
            enemyShield = if (state.enemyStunned) 0 else state.enemy.intent.shield
            when {
                state.enemyStunned -> step(StepKind.STUNNED, "STUNNED", onEnemy = true)
                intent.damage == 0 ->
                    if (!interrupted) step(StepKind.WIND_UP, "${intent.name}...", onEnemy = true)
                isParry(state) -> {
                    val reflect =
                        if (RelicId.SPIKED_SHIELD in state.relics) incoming else incoming / 2
                    // Reflected damage goes through shield.
                    enemyHp = max(0, enemyHp - reflect)
                    step(StepKind.PARRY, "PARRY! -$reflect", onEnemy = true)
                    if (has(RelicId.RIPOSTE)) addCharge(Rules.RIPOSTE_CHARGE)
                }
                dodged -> {
                    step(StepKind.DODGE, "DODGED", onEnemy = false)
                    zap(HeroConfig.all.getValue(state.hero).dodgeDamage, "COUNTER")
                    if (has(RelicId.ACROBAT)) zap(Rules.ACROBAT_DAMAGE, "ACROBAT")
                }
                else -> {
                    if (state.diceIn(SlotType.EVADE).isNotEmpty()) {
                        step(StepKind.EVADE, "TOO SLOW!", onEnemy = false)
                    }
                    val blocked = if (intent.unblockable) 0 else min(shield, incoming)
                    shield -= blocked
                    hp = max(0, hp - (incoming - blocked))
                    val text = if (incoming - blocked > 0) "-${incoming - blocked}" else "BLOCKED"
                    step(StepKind.ENEMY_HIT, text, onEnemy = false)
                }
            }
        }

        if (hp > 0) zap(burn, "BURN")

        shield = if (RelicId.MOMENTUM in state.relics) min(shield, Rules.MOMENTUM_CAP) else 0
        return Outcome(steps, hp, shield, enemyHp, enemyShield, charge, ready, interrupted, flips, burn)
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
            damageDealt = max(0, state.enemy.hp - outcome.enemyHp),
        )
    }
}
