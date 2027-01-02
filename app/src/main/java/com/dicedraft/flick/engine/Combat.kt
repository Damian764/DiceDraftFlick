package com.dicedraft.flick.engine

import com.dicedraft.flick.config.DiceConfig
import com.dicedraft.flick.config.HeroConfig
import com.dicedraft.flick.config.RelicConfig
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
    val gold: Int,
    /** HP the enemy lost to you this turn. */
    val dealt: Int,
    val overkill: Int,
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
    val healed: Int = 0,
    val gold: Int = 0,
    val burn: Int = 0,
)

/** Pure turn maths. END TURN and the live preview both use it, so they always agree. */
object Combat {

    fun combo(state: GameState, slot: SlotType): Combo? {
        val dice = state.diceIn(slot)
        if (dice.size != 2) return null
        if (dice.any { it.type == DieType.PRISM }) return Combo.PAIR
        return when (abs(dice[0].value - dice[1].value)) {
            0 -> Combo.PAIR
            1 -> Combo.RUN
            else -> null
        }
    }

    /** Strength of an owned relic, or 0. */
    fun relic(state: GameState, id: RelicId): Int =
        if (id !in state.relics) 0 else RelicConfig.all.getValue(id).value(id in state.upgradedRelics)

    /** Summed special strength of the dice of one type among [dice]. */
    private fun effect(dice: List<Die>, type: DieType): Int =
        dice.filter { it.type == type }.sumOf { DiceConfig.all.getValue(type).effect(it.upgraded) }

    /** Total a slot produces, including dice effects, relics and combo bonuses. */
    fun slotPower(state: GameState, slot: SlotType): Int {
        val dice = state.diceIn(slot)
        fun power(d: Die): Int {
            val mark = if (d.stamp != null) relic(state, RelicId.MAKERS_MARK) else 0
            val times = if (d.stamp == Work.ECHO) 2 else 1
            val metal = if (slot == SlotType.ATTACK && d.value >= Rules.HEAVY_METAL_MIN) {
                relic(state, RelicId.HEAVY_METAL)
            } else 0
            val bounced = slot == SlotType.ATTACK &&
                state.enemy.id == EnemyId.GARGOYLE && d.value < Rules.STONE_SKIN_MIN
            val steel = if (slot == SlotType.ATTACK && d.upgraded) relic(state, RelicId.TEMPERED_STEEL) else 0
            val keel = if (slot == SlotType.ATTACK && d.value % 2 == 0) relic(state, RelicId.EVEN_KEEL) else 0
            return if (bounced) 0 else (d.value + mark) * times + metal + steel + keel
        }
        val combo = combo(state, slot)
        var total = dice.sumOf(::power)
        if (combo == Combo.PAIR && RelicId.DOUBLE_DOWN in state.relics) {
            total += relic(state, RelicId.DOUBLE_DOWN)
        }
        if (slot == SlotType.ATTACK && dice.isNotEmpty()) total += attackBonus(state)
        if (slot == SlotType.ATTACK) total += effect(dice, DieType.BLADE)
        if (slot == SlotType.CHARGE) total += effect(dice, DieType.SPARK)
        if (slot == SlotType.GUARD) total += effect(dice, DieType.STONE)
        if (slot == SlotType.ATTACK && combo == Combo.RUN) total += Rules.ATTACK_RUN_BONUS
        if (slot == SlotType.ATTACK) total += total * relic(state, RelicId.DRAGON_HEART) / 100
        return total + when {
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
        if (state.turn == 1) bonus += relic(state, RelicId.OPENING_MOVE)
        if (state.playerHp * 2 < state.playerMaxHp) bonus += relic(state, RelicId.BLOOD_PACT)
        bonus += min(relic(state, RelicId.MISER), state.gold / 25)
        if (state.diceIn(SlotType.ATTACK).size == 1) bonus += relic(state, RelicId.LONE_WOLF)
        if (state.turn % 3 == 0) bonus += relic(state, RelicId.WAR_HORN)
        if (state.turn == 1) bonus += relic(state, RelicId.FIRST_STRIKE)
        bonus += relic(state, RelicId.GLASS_CANNON)
        if (state.enemy.hp * 2 < state.enemy.maxHp) bonus += relic(state, RelicId.EXECUTIONER)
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
        val frost = state.dice.filter { it.slot != null && it.type == DieType.FROST }.sumOf { (it.value + 1) / 2 }
        val glass = if (RelicId.GLASS_CANNON in state.relics && state.enemy.intent.damage > 0) 3 else 0
        return max(0, state.enemy.intent.damage + glass - frost)
    }

    fun dodgeChance(state: GameState): Int {
        if (!canDodge(state) || state.diceIn(SlotType.EVADE).isEmpty()) return 0
        val margin = slotPower(state, SlotType.EVADE) - state.enemy.intent.speed
        val pair = if (combo(state, SlotType.EVADE) == Combo.PAIR) Rules.EVADE_PAIR_BONUS else 0
        val hero = HeroConfig.all.getValue(state.hero).dodgeBonus
        val gale = effect(state.diceIn(SlotType.EVADE), DieType.GALE)
        val sock = state.diceIn(SlotType.EVADE).count { it.value % 2 == 1 } * relic(state, RelicId.ODD_SOCK)
        val base = (margin * Rules.EVADE_PERCENT_PER_PIP + pair + hero + gale + sock).coerceIn(0, Rules.EVADE_MAX_PERCENT)
        // The veil may go past the usual ceiling, though never to certainty.
        val veil = relic(state, RelicId.PHANTOM_VEIL)
        return if (veil == 0) base else min(95, base + veil)
    }

    /** Parry compares the Guard dice, plus the Stone die bonus, with the incoming hit. */
    fun isParry(state: GameState): Boolean {
        val incoming = incomingDamage(state)
        return !state.enemy.intent.unblockable && incoming > 0 && state.diceIn(SlotType.GUARD).let { dice -> dice.sumOf { it.value } + effect(dice, DieType.STONE) } == incoming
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
        var gold = 0
        var dealt = 0
        var overkill = 0
        fun has(relic: RelicId) = relic in state.relics
        val steps = mutableListOf<ResolveStep>()

        fun step(kind: StepKind, text: String, onEnemy: Boolean) {
            steps += ResolveStep(kind, text, onEnemy, hp, shield, enemyHp, enemyShield, charge)
        }

        /** All damage to the enemy goes through here, so it can be tallied. */
        fun damage(amount: Int) {
            val taken = min(amount, enemyHp)
            dealt += taken
            overkill += amount - taken
            enemyHp -= taken
        }

        fun hitEnemy(amount: Int) {
            val blocked = min(enemyShield, amount)
            enemyShield -= blocked
            damage(amount - blocked)
        }

        fun heal(amount: Int) {
            val gained = min(amount, state.playerMaxHp - hp)
            if (hp > 0 && gained > 0) {
                hp += gained
                step(StepKind.HEAL, tr("+%s HP", gained), onEnemy = false)
            }
        }

        fun addCharge(amount: Int) {
            if (amount <= 0) return
            charge += amount
            // No stun straight after a stun, or a big enough build would never be hit again.
            if (state.enemyStunned) {
                charge = min(charge, Rules.CHARGE_MAX - 1)
                step(StepKind.CHARGE, tr("+%s CHARGE", amount), onEnemy = false)
            } else if (charge >= Rules.CHARGE_MAX) {
                charge = min(charge - Rules.CHARGE_MAX, Rules.CHARGE_MAX - 1)
                ready = true
                step(StepKind.CHARGE, tr("CHARGED!"), onEnemy = false)
            } else {
                step(StepKind.CHARGE, tr("+%s CHARGE", amount), onEnemy = false)
            }
        }

        /** Relic damage: ignores shield. */
        fun zap(amount: Int, text: String) {
            if (amount <= 0 || enemyHp <= 0) return
            damage(amount)
            step(StepKind.ATTACK, "$text -$amount", onEnemy = true)
        }

        val intent = state.enemy.intent
        val attack = slotPower(state, SlotType.ATTACK)
        if (attack > 0) {
            val before = enemyHp
            // A pair in Attack goes straight through shield.
            if (combo(state, SlotType.ATTACK) == Combo.PAIR) {
                damage(attack)
                step(StepKind.ATTACK, tr("PIERCE -%s", attack), onEnemy = true)
            } else {
                hitEnemy(attack)
                step(StepKind.ATTACK, "-$attack", onEnemy = true)
            }
            if (intent.interrupt > 0 && enemyHp > 0 && before - enemyHp >= intent.interrupt) {
                interrupted = true
                step(StepKind.INTERRUPT, tr("INTERRUPTED!"), onEnemy = true)
            }
            if (state.enemy.id == EnemyId.THORNBACK) {
                val low = state.diceIn(SlotType.ATTACK).count { it.value <= Rules.THORNS_MAX_FACE }
                if (low > 0) {
                    val thorns = low * Rules.THORNS_DAMAGE
                    hp = max(0, hp - thorns)
                    step(StepKind.THORNS, tr("THORNS -%s", thorns), onEnemy = false)
                }
            }
        }

        if (attack > 0) heal((state.enemy.hp - enemyHp) * relic(state, RelicId.RED_FANG) / 100)
        if (combo(state, SlotType.ATTACK) == Combo.RUN) heal(relic(state, RelicId.LEECH))
        heal(effect(state.diceIn(SlotType.ATTACK), DieType.VAMPIRE))
        val kindled = effect(state.diceIn(SlotType.ATTACK), DieType.EMBER) +
            if (combo(state, SlotType.ATTACK) == Combo.PAIR) relic(state, RelicId.EMBERS) else 0
        if (kindled > 0) {
            burn += kindled
            step(StepKind.ATTACK, tr("BURN %s", burn), onEnemy = true)
        }

        val guard = slotPower(state, SlotType.GUARD)
        if (guard > 0) {
            shield += guard
            step(StepKind.GUARD, tr("+%s SHIELD", guard), onEnemy = false)
            zap(guard * relic(state, RelicId.SHIELD_BASH) / 100, tr("BASH"))
        }
        var guardCharge = 0
        when (combo(state, SlotType.GUARD)) {
            Combo.PAIR -> {
                heal(Rules.GUARD_PAIR_HEAL)
                guardCharge = relic(state, RelicId.IRON_WILL)
            }
            Combo.RUN -> if (flips < Rules.FLIPS_MAX) {
                flips++
                step(StepKind.HEAL, tr("+1 FLIP"), onEnemy = false)
            }
            null -> Unit
        }

        heal(effect(state.diceIn(SlotType.GUARD), DieType.HEART))
        zap(effect(state.diceIn(SlotType.GUARD), DieType.BRAMBLE), tr("BRAMBLE"))
        val smoulder = effect(state.diceIn(SlotType.CHARGE), DieType.CINDER)
        if (smoulder > 0) {
            burn += smoulder
            step(StepKind.ATTACK, tr("BURN %s", burn), onEnemy = true)
        }
        val placed = state.dice.filter { it.slot != null }
        val anvilShield = placed.count { it.stamp != null } * relic(state, RelicId.ANVIL_WARD)
        if (anvilShield > 0) {
            shield += anvilShield
            step(StepKind.GUARD, tr("+%s SHIELD", anvilShield), onEnemy = false)
        }
        if (state.diceIn(SlotType.GUARD).size >= 2 && has(RelicId.TOWER_SHIELD)) {
            val tower = relic(state, RelicId.TOWER_SHIELD)
            shield += tower
            step(StepKind.GUARD, tr("+%s SHIELD", tower), onEnemy = false)
        }
        val small = placed.count { it.value in 2..3 } * relic(state, RelicId.SMALL_FRY)
        if (small > 0) {
            shield += small
            step(StepKind.GUARD, tr("+%s SHIELD", small), onEnemy = false)
        }
        val sevens = SlotType.entries.count { slot ->
            state.diceIn(slot).let { it.size == 2 && it.sumOf { d -> d.value } == 7 }
        }
        zap(sevens * relic(state, RelicId.LUCKY_SEVEN), tr("SEVEN"))
        zap(placed.count { it.value >= 6 } * relic(state, RelicId.HEADSMAN), tr("HEADSMAN"))
        zap(relic(state, RelicId.THUNDERSTONE), tr("LIGHTNING"))
        val idle = state.diceIn(SlotType.ATTACK).isEmpty()
        var aegis = relic(state, RelicId.AEGIS)
        if (idle) aegis += relic(state, RelicId.TURTLE_SHELL)
        if (state.playerHp * 3 < state.playerMaxHp) aegis += relic(state, RelicId.LAST_WALL)
        if (aegis > 0) {
            shield += aegis
            step(StepKind.GUARD, tr("+%s SHIELD", aegis), onEnemy = false)
        }
        heal(relic(state, RelicId.PHOENIX_CROWN))
        if (idle) heal(relic(state, RelicId.MEDITATION))
        addCharge(placed.count { it.value == 1 } * relic(state, RelicId.SPARK_PLUG) + relic(state, RelicId.STORM_CROWN))
        if (SlotType.entries.count { state.diceIn(it).isNotEmpty() } >= 3) {
            zap(relic(state, RelicId.TRINITY), tr("TRINITY"))
        }
        zap(placed.count { it.face == 1 } * relic(state, RelicId.SNAKE_EYES), tr("SNAKE EYES"))
        val lucky = placed.count { it.value >= 6 } * relic(state, RelicId.LUCKY_SIX)
        val earned = effect(placed, DieType.GILDED) +
            placed.count { it.type == DieType.BONE } * relic(state, RelicId.LUCKY_COIN)
        if (earned > 0) {
            gold += earned
            step(StepKind.HEAL, tr("+%s GOLD", earned), onEnemy = false)
        }
        // Stamps fire for their face wherever it was placed.
        fun stamped(work: Work) = placed.count { it.stamp == work }
        val flames = stamped(Work.EMBER) * Rules.STAMP_BURN
        if (flames > 0) {
            burn += flames
            step(StepKind.ATTACK, tr("BURN %s", burn), onEnemy = true)
        }
        val coins = stamped(Work.COIN) * Rules.STAMP_GOLD
        if (coins > 0) {
            gold += coins
            step(StepKind.HEAL, tr("+%s GOLD", coins), onEnemy = false)
        }
        val ward = stamped(Work.WARD) * Rules.STAMP_SHIELD
        if (ward > 0) {
            shield += ward
            step(StepKind.GUARD, tr("+%s SHIELD", ward), onEnemy = false)
        }
        heal(stamped(Work.MEND) * Rules.STAMP_HEAL)
        zap(placed.count { it.stamp != null } * relic(state, RelicId.SOUL_ANVIL), tr("ANVIL"))
        val combos = SlotType.entries.mapNotNull { combo(state, it) }
        zap(combos.count { it == Combo.PAIR } * relic(state, RelicId.TWINS), tr("TWIN FANGS"))
        if (combos.size >= 2) zap(relic(state, RelicId.FULL_HOUSE), tr("FULL HOUSE"))
        addCharge(slotPower(state, SlotType.CHARGE) + guardCharge + lucky + stamped(Work.SPARK) * Rules.STAMP_CHARGE)

        if (state.enemy.id == EnemyId.DRAKE) {
            val full = SlotType.entries.count { state.diceIn(it).size >= 2 }
            if (full > 0) {
                val scorch = full * Rules.SCORCH_DAMAGE
                hp = max(0, hp - scorch)
                step(StepKind.THORNS, tr("SCORCH -%s", scorch), onEnemy = false)
            }
        }

        if (state.enemyStunned) {
            val strike = Rules.HEAVY_STRIKE_DAMAGE + relic(state, RelicId.CAPACITOR)
            hitEnemy(strike)
            step(StepKind.HEAVY_STRIKE, tr("HEAVY STRIKE -%s", strike), onEnemy = true)
        }

        // The enemy only acts if both sides are still standing.
        if (enemyHp > 0 && hp > 0) {
            // What the new enemies feed on, read from the dice just placed.
            val fed = when {
                state.enemyStunned -> 0
                state.enemy.id == EnemyId.SOUL_EATER -> placed.count { it.value >= 6 } * Rules.SOUL_HEAL
                state.enemy.id == EnemyId.LAVA_MAW && state.diceIn(SlotType.GUARD).isEmpty() -> Rules.MAW_HEAL
                else -> 0
            }
            val back = min(fed, state.enemy.maxHp - enemyHp)
            if (back > 0) {
                enemyHp += back
                step(StepKind.WIND_UP, tr("ENEMY +%s HP", back), onEnemy = true)
            }
            if (!state.enemyStunned && !interrupted && intent.heal > 0) {
                val gained = min(intent.heal, state.enemy.maxHp - enemyHp)
                if (gained > 0) {
                    enemyHp += gained
                    step(StepKind.WIND_UP, tr("ENEMY +%s HP", gained), onEnemy = true)
                }
            }
            val incoming = incomingDamage(state)
            // Enemy shield lasts until its next action, then is replaced.
            enemyShield = if (state.enemyStunned) 0 else state.enemy.intent.shield
            when {
                state.enemyStunned -> step(StepKind.STUNNED, tr("STUNNED"), onEnemy = true)
                intent.damage == 0 ->
                    if (!interrupted) step(StepKind.WIND_UP, tr(intent.name) + "...", onEnemy = true)
                isParry(state) -> {
                    val percent = if (has(RelicId.SPIKED_SHIELD)) relic(state, RelicId.SPIKED_SHIELD) else 50
                    val reflect = incoming * percent / 100
                    // Reflected damage goes through shield.
                    damage(reflect)
                    step(StepKind.PARRY, tr("PARRY! -%s", reflect), onEnemy = true)
                    addCharge(relic(state, RelicId.RIPOSTE))
                    val saved = relic(state, RelicId.PIGGY_BANK)
                    if (saved > 0) {
                        gold += saved
                        step(StepKind.HEAL, tr("+%s GOLD", saved), onEnemy = false)
                    }
                }
                dodged -> {
                    step(StepKind.DODGE, tr("DODGED"), onEnemy = false)
                    zap(HeroConfig.all.getValue(state.hero).dodgeDamage, tr("COUNTER"))
                    zap(relic(state, RelicId.ACROBAT), tr("ACROBAT"))
                    addCharge(relic(state, RelicId.SMOKE_CLOAK))
                }
                else -> {
                    if (state.diceIn(SlotType.EVADE).isNotEmpty()) {
                        step(StepKind.EVADE, tr("TOO SLOW!"), onEnemy = false)
                    }
                    val blocked = if (intent.unblockable) 0 else min(shield, incoming)
                    shield -= blocked
                    hp = max(0, hp - (incoming - blocked))
                    val text = if (incoming - blocked > 0) "-${incoming - blocked}" else tr("BLOCKED")
                    step(StepKind.ENEMY_HIT, text, onEnemy = false)
                    if (incoming > blocked && hp > 0) zap(relic(state, RelicId.THORN_MAIL), tr("THORNS"))
                    if (state.enemy.id == EnemyId.MIMIC && incoming > blocked) {
                        val stolen = min(Rules.MIMIC_GOLD, state.gold + gold)
                        if (stolen > 0) {
                            gold -= stolen
                            step(StepKind.THORNS, tr("STOLEN -%s GOLD", stolen), onEnemy = false)
                        }
                    }
                }
            }
        }

        if (hp > 0 && burn > 0) zap(burn + relic(state, RelicId.KINDLING), tr("BURN"))

        val bounty = min(overkill / Rules.OVERKILL_PER_GOLD, Rules.OVERKILL_GOLD_MAX)
        if (enemyHp == 0 && hp > 0 && bounty > 0) {
            gold += bounty
            step(StepKind.OVERKILL, tr("OVERKILL +%s GOLD", bounty), onEnemy = true)
        }

        shield = min(shield, relic(state, RelicId.MOMENTUM))
        return Outcome(steps, hp, shield, enemyHp, enemyShield, charge, ready, interrupted, flips, burn, gold, dealt, overkill)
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
            healed = outcome.steps.zipWithNext().sumOf { (a, b) ->
                if (b.kind == StepKind.HEAL) max(0, b.playerHp - a.playerHp) else 0
            } + (outcome.steps.firstOrNull()?.takeIf { it.kind == StepKind.HEAL }?.let { it.playerHp - state.playerHp } ?: 0),
            gold = outcome.gold,
            burn = outcome.burn,
        )
    }
}
