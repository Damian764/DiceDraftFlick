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
    ): GameState {
        val hp = HeroConfig.all.getValue(hero).hp
        val dice = List(Rules.STARTING_DICE) { Die(it, DieType.STANDARD) }
        val placeholder = EnemyState(EnemyId.GOBLIN, "", 1, 1, 0, Intent("", 0))
        val blank = GameState(
            rngState = 0, seed = seed, phase = Phase.TELEGRAPH, fightIndex = 0, turn = 1, gold = 0,
            playerHp = hp, playerMaxHp = hp, hero = hero, level = level, lockedRelics = lockedRelics, playerShield = 0,
            charge = 0, heavyStrikeReady = false, enemyStunned = false, enemy = placeholder,
            dice = dice, relics = emptySet(), turnRerolls = 0, combatRerolls = 0, lockedSlot = null,
        )
        return startFight(blank, 0)
    }

    fun reduce(state: GameState, action: Action): Transition = when (action) {
        Action.Advance -> Transition(advance(state))
        is Action.Assign -> Transition(assign(state, action.dieId, action.slot))
        is Action.Unassign -> Transition(unassign(state, action.dieId))
        Action.Reroll -> Transition(reroll(state))
        is Action.Flip -> Transition(flip(state, action.dieId))
        Action.EndTurn -> endTurn(state)
        is Action.PickReward -> Transition(pickReward(state, action.index))
        is Action.PickPath -> Transition(pickPath(state, action.index))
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

    private fun startFight(
        state: GameState, index: Int,
        id: EnemyId = EnemyConfig.run[index].enemy, elite: Boolean = false,
    ): GameState {
        val fight = EnemyConfig.run[index]
        val def = EnemyConfig.all.getValue(id)
        var hp = fight.hp * def.hpPercent / 100
        if (state.level >= 1) hp = hp * Rules.LEVEL_HP_PERCENT / 100
        if (elite) hp = hp * Rules.ELITE_HP_PERCENT / 100
        val fresh = state.copy(
            fightIndex = index, turn = 1, playerShield = 0, charge = 0, elite = elite,
            heavyStrikeReady = false, enemyStunned = false, rewards = emptyList(),
            combatRerolls = if (RelicId.QUICK_HAND in state.relics) Rules.QUICK_HAND_REROLLS else 0,
            enemy = EnemyState(id, def.name, hp, hp, 0, def.pattern.first()),
            flips = Rules.FLIPS_PER_FIGHT + state.flipBonus + HeroConfig.all.getValue(state.hero).bonusFlips -
                if (state.level >= 3) 1 else 0,
        )
        return telegraph(fresh)
    }

    /** The enemy locks in its action and last turn's dice are cleared. */
    private fun telegraph(state: GameState): GameState {
        val rng = Rng(Seeds.mix(state.seed, state.row, state.col, state.turn))
        val def = EnemyConfig.all.getValue(state.enemy.id)
        val stunned = state.heavyStrikeReady
        val intent = if (stunned) {
            Intent("STUNNED", 0)
        } else {
            scaled(def.pattern[state.enemy.patternStep % def.pattern.size], state)
        }
        val locked = if (intent.hex == Hex.LOCK_SLOT) rng.pick(SlotType.entries) else null
        return state.copy(
            rngState = rng.state,
            phase = Phase.TELEGRAPH,
            enemy = state.enemy.copy(intent = intent),
            enemyStunned = stunned,
            heavyStrikeReady = false,
            lockedSlot = locked,
            turnRerolls = Rules.REROLLS_PER_TURN,
            dice = state.dice.map { it.copy(slot = null, bonus = 0, hexed = false, stolen = false) },
        )
    }

    private fun scaled(intent: Intent, state: GameState): Intent {
        val bonus = EnemyConfig.run[state.fightIndex].damageBonus +
            (if (state.elite) Rules.ELITE_DAMAGE_BONUS else 0) +
            (if (state.level >= 2) Rules.LEVEL_DAMAGE_BONUS else 0)
        return if (intent.damage == 0) intent else intent.copy(damage = intent.damage + bonus)
    }

    /** The move that follows the current one if it is not interrupted. */
    fun nextIntent(state: GameState): Intent {
        val pattern = EnemyConfig.all.getValue(state.enemy.id).pattern
        val ahead = if (state.enemyStunned) 0 else 1
        val next = pattern[(state.enemy.patternStep + ahead) % pattern.size]
        return scaled(next, state)
    }

    /** Turns a tray die to its opposite face (a 2 becomes a 5). */
    private fun flip(state: GameState, dieId: Int): GameState {
        if (state.phase != Phase.DRAFTING || state.flips <= 0) return state
        val die = state.dice.find { it.id == dieId && it.slot == null && !it.stolen } ?: return state
        val turned = die.copy(face = 7 - die.face, hexed = false)
        val zap = if (RelicId.TRICKSTER in state.relics) Rules.TRICKSTER_DAMAGE else 0
        return state.copy(
            flips = state.flips - 1,
            // Never lethal: a fight ends only when the turn resolves.
            enemy = state.enemy.copy(hp = maxOf(1, state.enemy.hp - zap)),
            dice = state.dice.map { if (it.id == dieId) turned else it },
        )
    }

    private fun roll(state: GameState): GameState {
        val rng = Rng(state.rngState)
        var dice = state.dice.map { it.copy(face = rng.pick(DiceConfig.faces.getValue(it.type)), bonus = 0) }
        if (state.enemy.intent.hex == Hex.FLIP_DIE) {
            val target = rng.nextInt(dice.size)
            dice = dice.mapIndexed { i, d -> if (i == target) d.copy(face = 7 - d.face, hexed = true) else d }
        }
        dice = loadedEdge(state.relics, dice)
        if (state.enemy.intent.hex == Hex.STEAL_DIE) {
            val best = dice.maxBy { it.value }.id
            dice = dice.map { if (it.id == best) it.copy(stolen = true) else it }
        }
        return state.copy(rngState = rng.state, phase = Phase.ROLLING, dice = dice)
    }

    /** Rerolls every die still in the tray. Slotted dice are kept. */
    private fun reroll(state: GameState): GameState {
        if (state.phase != Phase.DRAFTING || state.rerollsLeft <= 0) return state
        if (state.dice.none { it.slot == null && !it.stolen }) return state
        val rng = Rng(state.rngState)
        val dice = state.dice.map {
            if (it.slot != null || it.stolen) it
            else it.copy(face = rng.pick(DiceConfig.faces.getValue(it.type)), bonus = 0, hexed = false)
        }
        val useTurn = state.turnRerolls > 0
        return state.copy(
            rngState = rng.state,
            dice = loadedEdge(state.relics, dice),
            turnRerolls = if (useTurn) state.turnRerolls - 1 else 0,
            combatRerolls = if (useTurn) state.combatRerolls else state.combatRerolls - 1,
        )
    }

    private fun loadedEdge(relics: Set<RelicId>, dice: List<Die>): List<Die> {
        if (RelicId.LOADED_EDGE !in relics || dice.any { it.bonus > 0 }) return dice
        val lowest = dice.filter { it.slot == null && !it.stolen }.minByOrNull { it.face } ?: return dice
        return dice.map { if (it.id == lowest.id) it.copy(bonus = 1) else it }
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
        val fight = EnemyConfig.run[state.fightIndex]
        val eliteHp = if (state.elite) Rules.ELITE_MAX_HP_REWARD else 0
        val paid = state.copy(
            gold = state.gold + fight.gold * (if (state.elite) 2 else 1) +
                if (RelicId.GOLD_TOOTH in state.relics) Rules.GOLD_TOOTH_GOLD else 0,
            playerMaxHp = state.playerMaxHp + eliteHp,
            playerHp = state.playerHp + eliteHp,
        )
        if (state.fightIndex == EnemyConfig.run.lastIndex) {
            return paid.copy(afterResolve = Phase.GAME_OVER, victory = true)
        }
        var dice = paid.dice
        if (fight.grantsExtraDie && dice.size < Rules.MAX_DICE) {
            dice = dice + Die(dice.maxOf { it.id } + 1, DieType.STANDARD)
        }
        val pool = buildList<Reward> {
            if (dice.any { it.type == DieType.STANDARD }) {
                add(Reward.NewDie(DieType.HEAVY))
                add(Reward.NewDie(DieType.SWINGY))
                add(Reward.NewDie(DieType.FROST))
            }
            relicPool(paid).forEach { add(Reward.NewRelic(it)) }
        }
        val rng = Rng(Seeds.mix(paid.seed, paid.row, paid.col, -1))
        return paid.copy(
            dice = dice,
            rewards = rng.shuffled(pool).take(3),
            rngState = rng.state,
            afterResolve = Phase.REWARD,
        )
    }

    private fun gain(state: GameState, relic: RelicId): GameState {
        val hp = if (relic == RelicId.VITALITY) Rules.VITALITY_HP else 0
        return state.copy(
            relics = state.relics + relic,
            playerMaxHp = state.playerMaxHp + hp,
            playerHp = state.playerHp + hp,
        )
    }

    private fun pickReward(state: GameState, index: Int): GameState {
        if (state.phase != Phase.REWARD) return state
        val reward = state.rewards.getOrNull(index) ?: return state
        val chosen = when (reward) {
            is Reward.NewRelic -> gain(state, reward.id)
            is Reward.NewDie -> {
                val target = state.dice.first { it.type == DieType.STANDARD }.id
                state.copy(dice = state.dice.map { if (it.id == target) it.copy(type = reward.type) else it })
            }
        }
        val healed = chosen.copy(
            playerHp = min(chosen.playerMaxHp, chosen.playerHp + if (state.level >= 3) 0 else Rules.HEAL_BETWEEN_FIGHTS),
        )
        return healed.copy(phase = Phase.PATH, rewards = emptyList())
    }

    /** The map nodes that can be entered next. */
    fun choices(state: GameState): List<MapNode> {
        val map = MapGen.map(state.seed)
        val next = map.getOrNull(state.row + 1) ?: return emptyList()
        return map[state.row][state.col].next.map { next[it] }
    }

    private fun relicPool(state: GameState): List<RelicId> =
        RelicId.entries.filter { it !in state.relics && it !in state.lockedRelics }

    fun canAfford(state: GameState): Boolean =
        state.gold >= Rules.RELIC_PRICE && relicPool(state).isNotEmpty()

    /** A shop you cannot use is closed, unless there is no other way forward. */
    fun canTake(state: GameState, node: MapNode): Boolean =
        node.kind != NodeKind.SHOP || canAfford(state) || choices(state).all { it.kind == NodeKind.SHOP }

    private fun pickPath(state: GameState, index: Int): GameState {
        if (state.phase != Phase.PATH) return state
        val node = choices(state).getOrNull(index) ?: return state
        if (!canTake(state, node)) return state
        val moved = state.copy(row = node.row, col = node.col)
        return when (node.kind) {
            NodeKind.FIGHT, NodeKind.ELITE, NodeKind.BOSS ->
                startFight(moved, MapConfig.fightNumber(node.row), node.enemy, node.kind == NodeKind.ELITE)
            NodeKind.REST -> moved.copy(playerHp = min(state.playerMaxHp, state.playerHp + Rules.REST_HEAL))
            NodeKind.TRAIN -> moved.copy(flipBonus = state.flipBonus + 1)
            NodeKind.TREASURE -> moved.copy(
                gold = state.gold + Rules.TREASURE_GOLD,
                playerHp = min(state.playerMaxHp, state.playerHp + Rules.TREASURE_HEAL),
            )
            NodeKind.SHOP -> if (!canAfford(state)) moved else {
                val rng = Rng(Seeds.mix(state.seed, node.row, node.col, -2))
                val relic = rng.pick(relicPool(state))
                gain(moved.copy(gold = state.gold - Rules.RELIC_PRICE), relic)
            }
        }
    }
}
