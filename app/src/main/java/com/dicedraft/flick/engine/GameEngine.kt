package com.dicedraft.flick.engine

import com.dicedraft.flick.config.*
import com.dicedraft.flick.model.*
import kotlin.math.min

/**
 * Deterministic reducer: (state, action) -> state.
 * TELEGRAPH -> ROLLING -> DRAFTING -> RESOLVING -> (NEXT_TURN | REWARD | GAME_OVER)
 * Illegal actions return the state unchanged.
 */
object GameEngine {

    fun newRun(seed: Long): GameState = newRun(seed.toString())

    fun newRun(
        seed: String, hero: HeroId = HeroId.KNIGHT, level: Int = 0, lockedRelics: Set<RelicId> = emptySet(),
        daily: String = "", lockedDice: Set<DieType> = emptySet(), secondDice: Boolean = false,
    ): GameState {
        val def = HeroConfig.all.getValue(hero)
        val hp = def.hp - if (level >= 6) Rules.LEVEL_HP_LOSS else 0
        val own = if (secondDice) def.secondDice else def.dice
        val dice = List(Rules.STARTING_DICE) { Die(it, own.getOrElse(it) { DieType.STANDARD }) }
        val placeholder = EnemyState(EnemyId.GOBLIN, "", 1, 1, 0, Intent("", 0))
        val blank = GameState(
            rngState = 0, seed = seed, phase = Phase.TELEGRAPH, fightIndex = 0, turn = 1, gold = 0,
            playerHp = hp, playerMaxHp = hp, hero = hero, level = level, lockedRelics = lockedRelics, lockedDice = lockedDice, daily = daily, playerShield = 0,
            charge = 0, heavyStrikeReady = false, enemyStunned = false, enemy = placeholder,
            dice = dice, relics = emptySet(), turnRerolls = 0, combatRerolls = 0, lockedSlot = null,
        )
        return startFight(blank, ZoneConfig.of(0).enemies.first(), NodeKind.FIGHT)
    }

    fun reduce(state: GameState, action: Action): Transition = when (action) {
        Action.Advance -> Transition(advance(state))
        is Action.Assign -> Transition(assign(state, action.dieId, action.slot))
        is Action.Unassign -> Transition(unassign(state, action.dieId))
        Action.Reroll -> Transition(reroll(state))
        is Action.Flip -> Transition(flip(state, action.dieId))
        Action.EndTurn -> endTurn(state)
        is Action.PickReward -> Transition(pickReward(state, action.index))
        is Action.Strike -> Transition(strike(state, action.dieId, action.side))
        Action.LeaveAnvil -> Transition(
            if (state.phase == Phase.ANVIL) state.copy(phase = state.anvilFrom, anvil = null) else state,
        )
        Action.KeepGoing -> Transition(keepGoing(state))
        Action.ThrowBone -> Transition(throwBone(state))
        is Action.PickPath -> Transition(pickPath(state, action.index))
        is Action.BuyRelic -> Transition(buy(state, action.slot))
        Action.RerollShop -> Transition(rerollShop(state))
        is Action.ChooseEvent -> Transition(chooseEvent(state, action.index))
        Action.LeaveEvent -> Transition(
            if (state.phase == Phase.EVENT && state.eventResult != null) {
                state.copy(phase = Phase.PATH, event = null, eventResult = null)
            } else state,
        )
        Action.LeaveShop -> Transition(if (state.phase == Phase.SHOP) state.copy(phase = Phase.PATH, shop = emptyList()) else state)
    }

    fun canAssign(state: GameState, dieId: Int, slot: SlotType): Boolean {
        if (state.phase != Phase.DRAFTING || slot == state.lockedSlot) return false
        val die = state.dice.find { it.id == dieId } ?: return false
        if (die.slot == slot || die.stolen) return false
        if (slot == SlotType.EVADE && !Combat.canDodge(state)) return false
        return state.diceIn(slot).size < Combat.capacity(state, slot)
    }

    /** The state as it would be with this die in this slot, or null if not allowed. */
    fun hypothetical(state: GameState, dieId: Int, slot: SlotType): GameState? =
        if (canAssign(state, dieId, slot)) assign(state, dieId, slot) else null

    private fun assign(state: GameState, dieId: Int, slot: SlotType): GameState {
        if (!canAssign(state, dieId, slot)) return state
        return state.copy(dice = state.dice.map { if (it.id == dieId) it.copy(slot = slot) else it })
    }

    private fun unassign(state: GameState, dieId: Int): GameState {
        if (state.phase != Phase.DRAFTING) return state
        return state.copy(dice = state.dice.map { if (it.id == dieId) it.copy(slot = null) else it })
    }

    private fun advance(state: GameState): GameState = when (state.phase) {
        Phase.TELEGRAPH -> roll(state)
        Phase.ROLLING -> state.copy(phase = Phase.DRAFTING)
        Phase.RESOLVING -> state.copy(phase = state.afterResolve ?: Phase.NEXT_TURN, afterResolve = null)
        Phase.NEXT_TURN -> telegraph(state.copy(turn = state.turn + 1))
        else -> state
    }

    /** 1-based number of the fight being played is [GameState.fightIndex] + 1. */
    private fun startFight(state: GameState, id: EnemyId, kind: NodeKind): GameState {
        val zone = ZoneConfig.of(state.zone)
        val def = EnemyConfig.all.getValue(id)
        val elite = kind == NodeKind.ELITE
        val base = if (kind == NodeKind.BOSS) zone.bossHp else zone.hp + state.row * zone.hpPerStep
        var hp = base * def.hpPercent / 100
        if (state.level >= 1) hp = hp * Rules.LEVEL_HP_PERCENT / 100
        if (elite) hp = hp * Rules.ELITE_HP_PERCENT / 100
        if (state.level >= 5 && kind == NodeKind.BOSS) hp = hp * Rules.LEVEL_BOSS_HP_PERCENT / 100
        val index = if (state.enemy.name.isEmpty()) 0 else state.fightIndex + 1
        val fresh = state.copy(
            fightIndex = index, turn = 1, playerShield = 0, charge = Combat.relic(state, RelicId.BATTERY), elite = elite,
            heavyStrikeReady = false, enemyStunned = false, rewards = emptyList(), shop = emptyList(),
            combatRerolls = Combat.relic(state, RelicId.QUICK_HAND),
            enemy = EnemyState(id, def.name, hp, hp, 0, def.pattern.first()),
            // Nothing placed yet, so the roots have nothing to remember.
            dice = state.dice.filter { it.type != DieType.BONE }.map { it.copy(slot = null) },
            hunger = 1,
            flips = Rules.FLIPS_PER_FIGHT + state.flipBonus + HeroConfig.all.getValue(state.hero).bonusFlips +
                Combat.relic(state, RelicId.HOURGLASS) -
                if (state.level >= 3) 1 else 0,
        )
        return telegraph(fresh)
    }

    /** The enemy locks in its action and last turn's dice are cleared. */
    private fun telegraph(state: GameState): GameState {
        val rng = Rng(Seeds.mix(state.seed, place(state, state.row), state.col, state.turn))
        val def = EnemyConfig.all.getValue(state.enemy.id)
        val stunned = state.heavyStrikeReady
        val intent = if (stunned) {
            Intent("STUNNED", 0)
        } else {
            scaled(def.pattern[state.enemy.patternStep % def.pattern.size], state)
        }
        val locked = if (intent.hex == Hex.LOCK_SLOT) rng.pick(SlotType.entries) else rooted(state, intent)
        return state.copy(
            rngState = rng.state,
            phase = Phase.TELEGRAPH,
            enemy = state.enemy.copy(intent = intent),
            enemyStunned = stunned,
            heavyStrikeReady = false,
            lockedSlot = locked,
            turnRerolls = Rules.REROLLS_PER_TURN + Combat.relic(state, RelicId.HOURGLASS),
            dice = state.dice.filter { it.type != DieType.BONE }
                .map { it.copy(slot = null, bonus = 0, hexed = false, stolen = false) },
            bitten = false,
        )
    }

    /** The Thornback's roots: the fullest slot of last turn, never the one needed to interrupt. */
    private fun rooted(state: GameState, intent: Intent): SlotType? {
        if (state.enemy.id != EnemyId.THORNBACK || state.heavyStrikeReady) return null
        return SlotType.entries
            .filter { state.diceIn(it).size >= Combat.capacity(state, it) }
            .filter { it != SlotType.ATTACK || intent.interrupt == 0 }
            .maxByOrNull { slot -> state.diceIn(slot).sumOf { it.value } }
    }

    /** Keeps each zone's random numbers apart. */
    private fun place(state: GameState, row: Int) = state.zone * 100 + row

    private fun scaled(intent: Intent, state: GameState): Intent {
        val shield = intent.shield + if (state.level >= 7) Rules.LEVEL_SHIELD else 0
        if (intent.damage == 0) return intent.copy(shield = shield)
        var damage = intent.damage + ZoneConfig.of(state.zone).damageBonus + state.row / 4 +
            (if (state.level >= 2) Rules.LEVEL_DAMAGE_BONUS else 0) +
            (if (state.level >= 8) Rules.LEVEL_DAMAGE_BONUS else 0)
        if (state.elite) damage = damage * Rules.ELITE_DAMAGE_PERCENT / 100
        return intent.copy(damage = damage, shield = shield)
    }

    /** The move that follows the current one if it is not interrupted. */
    fun nextIntent(state: GameState): Intent {
        val pattern = EnemyConfig.all.getValue(state.enemy.id).pattern
        val ahead = if (state.enemyStunned) 0 else 1
        val next = pattern[(state.enemy.patternStep + ahead) % pattern.size]
        return scaled(next, state)
    }

    /** HP a bite would cost right now. */
    fun bite(state: GameState): Int =
        maxOf(1, state.hunger * Rules.BITE_PER_SKULL * (100 - Combat.relic(state, RelicId.RABBIT_FOOT)) / 100)

    /** A bite can never kill, so a throw needs the blood to pay for it. */
    fun canThrow(state: GameState): Boolean = state.phase == Phase.DRAFTING && !state.bitten &&
        state.playerHp > bite(state) &&
        state.dice.count { it.type == DieType.BONE } < Rules.BONES_PER_TURN

    /**
     * The gamble. A number becomes an extra die for this turn, larger the hungrier the bone is,
     * and adds a skull. A skull bites, takes back this turn's bones and calms it down.
     */
    private fun throwBone(state: GameState): GameState {
        if (!canThrow(state)) return state
        val rng = Rng(state.rngState)
        if (rng.nextInt(6) < state.hunger) {
            return state.copy(
                rngState = rng.state,
                playerHp = state.playerHp - bite(state),
                dice = state.dice.filter { it.type != DieType.BONE },
                hunger = 1, bitten = true, bites = state.bites + 1,
            )
        }
        val face = min(Rules.FACE_MAX, rng.nextInt(6) + 1 + state.hunger - 1)
        val id = maxOf(100, state.dice.maxOf { it.id } + 1)
        return state.copy(
            rngState = rng.state,
            dice = state.dice + Die(id, DieType.BONE, face),
            hunger = min(Rules.HUNGER_MAX, state.hunger + 1),
            throws = state.throws + 1,
        )
    }

    /** Turns a tray die to its opposite face (a 2 becomes a 5). */
    private fun flip(state: GameState, dieId: Int): GameState {
        if (state.phase != Phase.DRAFTING || state.flips <= 0) return state
        val die = state.dice.find { it.id == dieId && it.slot == null && !it.stolen && it.type != DieType.BONE }
            ?: return state
        val lift = Combat.relic(state, RelicId.SECOND_NATURE)
        var turned = Faces.turned(die).copy(hexed = false)
        if (lift > 0) turned = turned.copy(bonus = maxOf(turned.bonus, (if (die.upgraded) 1 else 0) + lift))
        val zap = Combat.relic(state, RelicId.TRICKSTER)
        return state.copy(
            flips = state.flips - 1,
            // Never lethal: a fight ends only when the turn resolves.
            enemy = state.enemy.copy(hp = maxOf(1, state.enemy.hp - zap)),
            dice = state.dice.map { if (it.id == dieId) turned else it },
        )
    }

    private fun roll(state: GameState): GameState {
        val rng = Rng(state.rngState)
        var dice = state.dice.map { rolled(it, rng) }
        val hex = state.enemy.intent.hex
        if (hex == Hex.FLIP_DIE) {
            val target = rng.nextInt(dice.size)
            dice = dice.mapIndexed { i, d -> if (i == target) Faces.turned(d).copy(hexed = true) else d }
        }
        dice = midas(state, loadedEdge(state, gemini(state, dice)))
        // The Warden confiscates on even turns.
        val seized = state.enemy.id == EnemyId.WARDEN && state.turn % 2 == 0 && !state.enemyStunned
        if (hex == Hex.STEAL_DIE || seized) {
            val best = dice.maxBy { it.value }.id
            dice = dice.map { if (it.id == best) it.copy(stolen = true) else it }
        }
        if (hex == Hex.CHILL) {
            val best = dice.maxBy { it.value }.id
            dice = dice.map {
                if (it.id == best) it.copy(face = maxOf(1, it.face - Rules.CHILL_AMOUNT), hexed = true) else it
            }
        }
        return state.copy(rngState = rng.state, phase = Phase.ROLLING, dice = dice)
    }

    private fun rolled(die: Die, rng: Rng) =
        Faces.roll(die, rng).copy(bonus = if (die.upgraded) 1 else 0, hexed = false)

    /** With no pair among the free dice, the lowest copies the highest of the others. */
    private fun gemini(state: GameState, dice: List<Die>): List<Die> {
        if (RelicId.GEMINI !in state.relics) return dice
        val free = dice.filter { it.slot == null && !it.stolen && it.type != DieType.BONE }
        if (free.size < 2 || free.map { it.value }.distinct().size < free.size) return dice
        val low = free.minBy { it.value }
        val high = free.filter { it.id != low.id }.maxBy { it.value }
        val bonus = high.bonus + Combat.relic(state, RelicId.GEMINI)
        return dice.map { if (it.id == low.id) it.copy(face = high.face, bonus = bonus) else it }
    }

    /** Rerolls every die still in the tray. Slotted dice are kept. */
    private fun reroll(state: GameState): GameState {
        if (state.phase != Phase.DRAFTING || state.rerollsLeft <= 0) return state
        if (state.dice.none { it.slot == null && !it.stolen && it.type != DieType.BONE }) return state
        val rng = Rng(state.rngState)
        val dice = state.dice.map {
            if (it.slot != null || it.stolen || it.type == DieType.BONE) it else rolled(it, rng)
        }
        val useTurn = state.turnRerolls > 0
        return state.copy(
            rngState = rng.state,
            dice = midas(state, loadedEdge(state, gemini(state, dice))),
            turnRerolls = if (useTurn) state.turnRerolls - 1 else 0,
            combatRerolls = if (useTurn) state.combatRerolls else state.combatRerolls - 1,
        )
    }

    /** The Midas Touch lifts every free die to at least its floor. */
    private fun midas(state: GameState, dice: List<Die>): List<Die> {
        val floor = Combat.relic(state, RelicId.MIDAS_DIE)
        if (floor == 0) return dice
        return dice.map {
            if (it.slot != null || it.stolen || it.type == DieType.BONE || it.value >= floor) it
            else it.copy(bonus = floor - it.face)
        }
    }

    private fun loadedEdge(state: GameState, dice: List<Die>): List<Die> {
        val extra = Combat.relic(state, RelicId.LOADED_EDGE)
        fun base(d: Die) = if (d.upgraded) 1 else 0
        if (extra == 0 || dice.any { it.bonus > base(it) }) return dice
        val lowest = dice.filter { it.slot == null && !it.stolen && it.type != DieType.BONE }.minByOrNull { it.face } ?: return dice
        return dice.map { if (it.id == lowest.id) it.copy(bonus = base(it) + extra) else it }
    }

    private fun endTurn(state: GameState): Transition {
        if (state.phase != Phase.DRAFTING) return Transition(state)
        // Rolled from the saved seed, so reloading cannot change the result.
        val rng = Rng(state.rngState)
        val chance = Combat.dodgeChance(state)
        val dodged = chance > 0 && rng.nextInt(100) < chance
        val o = Combat.resolve(state, dodged)
        var next = state.copy(
            rngState = rng.state,
            phase = Phase.RESOLVING,
            playerHp = o.playerHp,
            playerShield = o.playerShield,
            charge = o.charge,
            heavyStrikeReady = o.heavyStrikeReady,
            flips = o.flips,
            gold = state.gold + o.gold,
            damageDealt = state.damageDealt + o.dealt,
            bestTurn = maxOf(state.bestTurn, o.dealt),
            turnsPlayed = state.turnsPlayed + 1,
            kills = state.kills + if (o.enemyHp <= 0 && o.playerHp > 0) 1 else 0,
            enemy = state.enemy.copy(
                burn = o.burn,
                hp = o.enemyHp,
                shield = o.enemyShield,
                // A stun delays the pattern; an interrupt skips the move being wound up.
                patternStep = state.enemy.patternStep +
                    if (state.enemyStunned) 0 else if (o.interrupted) 2 else 1,
            ),
        )
        next = when {
            o.playerHp <= 0 -> next.copy(afterResolve = Phase.GAME_OVER)
            o.enemyHp <= 0 -> winFight(next)
            else -> next.copy(afterResolve = Phase.NEXT_TURN)
        }
        return Transition(next, o.steps)
    }

    private fun winFight(state: GameState): GameState {
        val zone = ZoneConfig.of(state.zone)
        val boss = state.enemy.id == zone.boss
        val eliteHp = if (state.elite) Rules.ELITE_MAX_HP_REWARD else 0
        val prize = when {
            boss -> zone.bossGold
            state.elite -> zone.gold * Rules.ELITE_GOLD_PERCENT / 100
            else -> zone.gold
        }
        val paid = state.copy(
            // Borrowed bones go back before anything is counted or forged.
            dice = state.dice.filter { it.type != DieType.BONE },
            gold = state.gold + prize + Combat.relic(state, RelicId.GOLD_TOOTH),
            playerMaxHp = state.playerMaxHp + eliteHp,
            playerHp = minOf(
                state.playerHp + eliteHp + Combat.relic(state, RelicId.BANDAGES),
                state.playerMaxHp + eliteHp,
            ),
        )
        if (boss && !state.endless && state.zone == ZoneConfig.all.lastIndex) {
            return paid.copy(afterResolve = Phase.GAME_OVER, victory = true)
        }
        var dice = paid.dice
        if (state.fightIndex + 1 >= Rules.EXTRA_DIE_AFTER && dice.size < Rules.MAX_DICE) {
            dice = dice + Die(dice.maxOf { it.id } + 1, DieType.STANDARD)
        }
        val rng = Rng(Seeds.mix(paid.seed, place(paid, paid.row), paid.col, -1))
        val ready = paid.copy(dice = dice)
        return ready.copy(
            rewards = rewards(ready, rng, rich = boss || state.elite),
            rngState = rng.state,
            afterResolve = Phase.REWARD,
        )
    }

    /** One new die, one relic, one improvement and one job for the anvil. [rich] fights offer a rare relic. */
    private fun rewards(state: GameState, rng: Rng, rich: Boolean): List<Reward> {
        val dieTypes = if (state.dice.any { it.type == DieType.STANDARD }) {
            rng.shuffled(specialDice(state))
        } else {
            emptyList()
        }
        val pool = relicPool(state)
        val better = pool.filter { RelicConfig.all.getValue(it).tier != Tier.COMMON }
        val chance = when {
            state.enemy.id == ZoneConfig.of(state.zone).boss -> RelicConfig.LEGEND_BOSS
            state.elite -> RelicConfig.LEGEND_ELITE
            else -> RelicConfig.LEGEND_FIGHT
        }
        val relics = legend(rng, state, chance)?.let { listOf(it) }
            ?: draw(rng, if (rich && better.isNotEmpty()) better else pool, 1)
        val extras = buildList<Reward> {
            dieTypes.getOrNull(1)?.let { add(Reward.NewDie(it)) }
            draw(rng, pool - relics.toSet(), 1).forEach { add(Reward.NewRelic(it)) }
            upgradeableDice(state).let { if (it.isNotEmpty()) add(upgrade(rng.pick(it))) }
            upgradeableRelics(state).let { if (it.isNotEmpty()) add(Reward.UpgradeRelic(rng.pick(it))) }
        }
        val picks = listOfNotNull(dieTypes.firstOrNull()?.let { Reward.NewDie(it) }) +
            relics.map { Reward.NewRelic(it) }
        return (picks + rng.shuffled(extras)).take(3) + Reward.Anvil(rng.pick(Work.entries))
    }

    private fun specialDice(state: GameState): List<DieType> =
        DieType.entries - DieType.STANDARD - DieType.BONE - state.lockedDice

    private fun upgrade(die: Die) = Reward.UpgradeDie(die.id, die.type)
    private fun upgradeableDice(state: GameState) = state.dice.filter { !it.upgraded }
    private fun upgradeableRelics(state: GameState) =
        RelicId.entries.filter { it in state.relics && it !in state.upgradedRelics }

    /** Picks up to [count] different relics, rarer tiers less often. */
    private fun draw(rng: Rng, from: List<RelicId>, count: Int): List<RelicId> {
        val left = from.toMutableList()
        val picked = mutableListOf<RelicId>()
        fun weight(id: RelicId) = RelicConfig.weight.getValue(RelicConfig.all.getValue(id).tier)
        while (picked.size < count && left.isNotEmpty()) {
            var roll = rng.nextInt(left.sumOf(::weight))
            val next = left.first { roll -= weight(it); roll < 0 }
            picked += next
            left -= next
        }
        return picked
    }

    private fun relicPool(state: GameState): List<RelicId> = RelicId.entries.filter {
        it !in state.relics && it !in state.lockedRelics && it !in RelicConfig.mapRelics && !isLegendary(it)
    }

    fun isLegendary(id: RelicId) = RelicConfig.all.getValue(id).tier == Tier.LEGENDARY

    /** A legendary, [percent] of the time. A run only ever holds one. */
    private fun legend(rng: Rng, state: GameState, percent: Int): RelicId? {
        if (state.relics.any(::isLegendary) || rng.nextInt(100) >= percent) return null
        val open = RelicId.entries.filter { isLegendary(it) && it !in state.lockedRelics }
        return if (open.isEmpty()) null else rng.pick(open)
    }

    private fun gain(state: GameState, relic: RelicId): GameState {
        val hp = if (relic == RelicId.VITALITY) RelicConfig.all.getValue(relic).value else 0
        return state.copy(
            relics = state.relics + relic,
            playerMaxHp = state.playerMaxHp + hp,
            playerHp = state.playerHp + hp,
        )
    }

    private fun upgradeRelic(state: GameState, id: RelicId): GameState {
        val def = RelicConfig.all.getValue(id)
        val hp = if (id == RelicId.VITALITY) def.upgraded - def.value else 0
        return state.copy(
            upgradedRelics = state.upgradedRelics + id,
            playerMaxHp = state.playerMaxHp + hp,
            playerHp = state.playerHp + hp,
        )
    }

    private fun apply(state: GameState, reward: Reward): GameState = when (reward) {
        is Reward.NewRelic -> gain(state, reward.id)
        is Reward.Anvil -> state.copy(anvil = reward.work)
        is Reward.UpgradeRelic -> upgradeRelic(state, reward.id)
        is Reward.UpgradeDie -> state.copy(
            dice = state.dice.map { if (it.id == reward.dieId) it.copy(upgraded = true, bonus = 1) else it },
        )
        is Reward.NewDie -> {
            // Replace a plain die, keeping an upgraded or forged one if there is a choice.
            val target = state.dice.filter { it.type == DieType.STANDARD }
                .minBy { (if (it.upgraded) 2 else 0) + (if (it.sides != null) 1 else 0) }.id
            val faces = DiceConfig.faces.getValue(reward.type)
            state.copy(
                dice = state.dice.map { die ->
                    if (die.id != target) die
                    // Stamps stay on their faces; reforged numbers give way to the new die's.
                    else die.copy(
                        type = reward.type, stamp = null,
                        sides = die.sides?.mapIndexed { i, side -> side.copy(value = faces[i]) },
                    )
                },
            )
        }
    }

    /** Takes a reward after a fight, or an upgrade at the forge. */
    private fun pickReward(state: GameState, index: Int): GameState {
        if (state.phase != Phase.REWARD && state.phase != Phase.FORGE) return state
        val reward = state.rewards.getOrNull(index) ?: return state
        // Anvil work waits for a face; the rewards stay in case the player steps back.
        if (reward is Reward.Anvil) return state.copy(phase = Phase.ANVIL, anvil = reward.work, anvilFrom = state.phase)
        return moveOn(apply(state, reward), state.phase)
    }

    private fun strike(state: GameState, dieId: Int, side: Int): GameState {
        val work = state.anvil ?: return state
        if (state.phase != Phase.ANVIL) return state
        val die = state.dice.find { it.id == dieId } ?: return state
        val face = Faces.of(die).getOrNull(side) ?: return state
        if (!Faces.canWork(face, work)) return state
        val dice = state.dice.map { if (it.id == dieId) Faces.forge(it, side, work) else it }
        return moveOn(state.copy(dice = dice, anvil = null), state.anvilFrom)
    }

    /** What happens once the reward or forge screen is done with. */
    private fun moveOn(state: GameState, from: Phase): GameState {
        val chosen = state.copy(rewards = emptyList())
        if (from == Phase.FORGE) return chosen.copy(phase = Phase.PATH)
        val heal = if (state.level >= 3) 0 else Rules.HEAL_BETWEEN_FIGHTS
        val healed = chosen.copy(playerHp = min(chosen.playerMaxHp, chosen.playerHp + heal))
        // Beating a boss leads straight into the next zone.
        if (state.enemy.id != ZoneConfig.of(state.zone).boss) return healed.copy(phase = Phase.PATH)
        val missing = healed.playerMaxHp - healed.playerHp
        val next = healed.copy(
            zone = state.zone + 1, row = 0, col = 0,
            playerHp = healed.playerHp + missing * Rules.ZONE_HEAL_PERCENT / 100,
        )
        return startFight(next, ZoneConfig.of(next.zone).enemies.first(), NodeKind.FIGHT)
    }

    /** After clearing the dungeon: take the last boss's reward and carry on for score. */
    private fun keepGoing(state: GameState): GameState {
        if (state.phase != Phase.GAME_OVER || !state.victory) return state
        val rng = Rng(Seeds.mix(state.seed, place(state, state.row), state.col, -1))
        return state.copy(
            victory = false, endless = true, phase = Phase.REWARD,
            rewards = rewards(state, rng, rich = true), rngState = rng.state,
        )
    }

    /** The map nodes that can be entered next. */
    fun choices(state: GameState): List<MapNode> {
        val map = MapGen.map(state.seed, state.zone)
        val next = map.getOrNull(state.row + 1) ?: return emptyList()
        return map[state.row][state.col].next.map { next[it] }
    }

    /** Whether this option can be paid for and would do something. */
    fun canChoose(state: GameState, index: Int): Boolean {
        val choice = state.event?.let { EventConfig.all.getValue(it).choices.getOrNull(index) } ?: return false
        if (state.phase != Phase.EVENT || state.eventResult != null) return false
        // The worst outcome must be survivable and affordable.
        return listOf(choice.win, choice.lose).all { e ->
            state.gold + e.gold >= 0 && state.playerHp + e.hp > 0 && state.playerMaxHp + e.maxHp > 0 &&
                (!e.relic || relicPool(state).isNotEmpty()) &&
                (!e.upgradeDie || upgradeableDice(state).isNotEmpty()) &&
                (!e.upgradeRelic || upgradeableRelics(state).isNotEmpty()) &&
                (!e.newDie || state.dice.any { it.type == DieType.STANDARD })
        }
    }

    private fun chooseEvent(state: GameState, index: Int): GameState {
        if (!canChoose(state, index)) return state
        val choice = EventConfig.all.getValue(state.event!!).choices[index]
        val rng = Rng(state.rngState)
        val won = choice.chance >= 100 || rng.nextInt(100) < choice.chance
        val e = if (won) choice.win else choice.lose
        val gains = mutableListOf<String>()
        fun signed(n: Int) = if (n > 0) "+$n" else "$n"
        val maxHp = state.playerMaxHp + e.maxHp
        var next = state.copy(
            gold = state.gold + e.gold,
            playerMaxHp = maxHp,
            playerHp = (state.playerHp + e.hp + maxOf(0, e.maxHp)).coerceIn(1, maxHp),
            flipBonus = state.flipBonus + e.flips,
        )
        if (e.gold != 0) gains += tr("%s gold", signed(e.gold))
        if (e.hp != 0) gains += tr("%s HP", signed(e.hp))
        if (e.maxHp != 0) gains += tr("%s max HP", signed(e.maxHp))
        if (e.flips != 0) gains += tr("+%s Flip per fight", e.flips)
        if (e.relic) {
            val pool = relicPool(next)
            val better = pool.filter { RelicConfig.all.getValue(it).tier != Tier.COMMON }
            val id = legend(rng, next, e.legend)
                ?: draw(rng, if (e.rare && better.isNotEmpty()) better else pool, 1).single()
            next = gain(next, id)
            gains += RelicConfig.all.getValue(id).title
        }
        if (e.upgradeDie) {
            val die = rng.pick(upgradeableDice(next))
            next = apply(next, upgrade(die))
            gains += tr("%s die upgraded", tr(die.type.name).lowercase())
        }
        if (e.upgradeRelic) {
            val id = rng.pick(upgradeableRelics(next))
            next = upgradeRelic(next, id)
            gains += tr("%s upgraded", tr(RelicConfig.all.getValue(id).title))
        }
        if (e.newDie) {
            val type = rng.pick(specialDice(next))
            next = apply(next, Reward.NewDie(type))
            gains += tr("%s die", tr(type.name).lowercase())
        }
        val verdict = if (choice.chance >= 100) "" else if (won) tr("Luck holds. ") else tr("Bad throw. ")
        val summary = verdict + gains.joinToString(", ").ifEmpty { tr("You move on.") }
        return next.copy(eventResult = summary, rngState = rng.state)
    }

    fun price(id: RelicId): Int = RelicConfig.price.getValue(RelicConfig.all.getValue(id).tier)

    /** Shops charge more on the higher levels. */
    fun price(state: GameState, id: RelicId): Int {
        val list = if (state.level >= 4) price(id) * Rules.LEVEL_PRICE_PERCENT / 100 else price(id)
        return list * (100 - Combat.relic(state, RelicId.HAGGLER)) / 100
    }

    fun rerollCost(state: GameState): Int = min(
        Rules.SHOP_REROLL_BASE + state.shopRerolls * Rules.SHOP_REROLL_STEP, Rules.SHOP_REROLL_MAX,
    )

    fun canRerollShop(state: GameState): Boolean =
        state.phase == Phase.SHOP && state.gold >= rerollCost(state) && state.shop.take(Rules.SHOP_SLOTS).any { it != null }

    private fun buy(state: GameState, slot: Int): GameState {
        if (state.phase != Phase.SHOP) return state
        val relic = state.shop.getOrNull(slot) ?: return state
        if (state.gold < price(state, relic)) return state
        val shop = state.shop.mapIndexed { i, r -> if (i == slot) null else r }
        return gain(state.copy(gold = state.gold - price(state, relic), shop = shop), relic)
    }

    /** New stock for the slots not yet bought from. */
    private fun rerollShop(state: GameState): GameState {
        if (!canRerollShop(state)) return state
        val rng = Rng(state.rngState)
        val pool = relicPool(state)
        // The map shelf keeps its item; only the relic slots are restocked.
        val slots = state.shop.take(Rules.SHOP_SLOTS)
        val shown = slots.filterNotNull().toSet()
        val wanted = slots.count { it != null }
        // Fresh relics first; repeat old ones only if the pool runs dry.
        val fresh = draw(rng, pool - shown, wanted)
        val again = draw(rng, shown.filterNot(::isLegendary), wanted - fresh.size)
        // A legendary left on the shelf is gone after a reroll, unless it turns up again.
        val prize = if (wanted > 0) legend(rng, state, RelicConfig.LEGEND_REROLL) else null
        val rolled = fresh + again
        val stock = (if (prize == null) rolled else listOf(prize) + rolled.drop(1)).iterator()
        return state.copy(
            gold = state.gold - rerollCost(state),
            shopRerolls = state.shopRerolls + 1,
            shop = slots.map { if (it == null || !stock.hasNext()) null else stock.next() } + state.shop.drop(Rules.SHOP_SLOTS),
            rngState = rng.state,
        )
    }

    private fun pickPath(state: GameState, index: Int): GameState {
        if (state.phase != Phase.PATH) return state
        val node = choices(state).getOrNull(index) ?: return state
        val moved = state.copy(row = node.row, col = node.col)
        return when (node.kind) {
            NodeKind.FIGHT, NodeKind.ELITE, NodeKind.BOSS -> startFight(moved, node.enemy, node.kind)
            NodeKind.REST -> moved.copy(playerHp = min(state.playerMaxHp, state.playerHp + Rules.REST_HEAL))
            NodeKind.TRAIN -> moved.copy(flipBonus = state.flipBonus + 1)
            NodeKind.TREASURE -> moved.copy(
                gold = state.gold + Rules.TREASURE_GOLD,
                playerHp = min(state.playerMaxHp, state.playerHp + Rules.TREASURE_HEAL),
            )
            NodeKind.SHOP -> {
                val rng = Rng(Seeds.mix(state.seed, place(state, node.row), node.col, -2))
                val stock = draw(rng, relicPool(state), Rules.SHOP_SLOTS)
                val prize = legend(rng, state, RelicConfig.LEGEND_SHOP)
                val wares = if (prize == null) stock else listOf(prize) + stock.drop(1)
                val tool = draw(rng, RelicConfig.mapRelics.filter { it !in state.relics }, 1)
                moved.copy(
                    phase = Phase.SHOP, shopRerolls = 0, rngState = rng.state,
                    shop = List(Rules.SHOP_SLOTS) { wares.getOrNull(it) } + tool,
                )
            }
            NodeKind.EVENT -> {
                val rng = Rng(Seeds.mix(state.seed, place(state, node.row), node.col, -3))
                // People the camp needs turn up twice as often as other rooms.
                val event = rng.pick(EventId.entries + Npc.entries.map { it.event })
                moved.copy(phase = Phase.EVENT, event = event, eventResult = null, rngState = rng.state)
            }
            NodeKind.FORGE -> {
                val rng = Rng(Seeds.mix(state.seed, place(state, node.row), node.col, -4))
                val stamps = rng.shuffled(Work.entries - Work.REFORGE).take(2)
                val anvil = (listOf(Work.REFORGE) + stamps).map { Reward.Anvil(it) }
                val options = anvil + upgradeableDice(state).map(::upgrade) +
                    upgradeableRelics(state).map { Reward.UpgradeRelic(it) }
                moved.copy(phase = Phase.FORGE, rewards = options, rngState = rng.state)
            }
        }
    }
}
