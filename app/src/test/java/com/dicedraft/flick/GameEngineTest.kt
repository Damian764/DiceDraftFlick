package com.dicedraft.flick

import com.dicedraft.flick.config.EnemyConfig
import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.engine.Combat
import com.dicedraft.flick.engine.GameEngine
import com.dicedraft.flick.engine.SaveCodec
import com.dicedraft.flick.model.*
import org.junit.Assert.*
import org.junit.Test

class GameEngineTest {

    private fun drafting(vararg faces: Int, intent: Intent = Intent("HIT", 8)): GameState {
        val base = GameEngine.newRun(1)
        return base.copy(
            phase = Phase.DRAFTING,
            enemy = base.enemy.copy(intent = intent, hp = 100, maxHp = 100),
            dice = faces.mapIndexed { i, f -> Die(i, DieType.STANDARD, f) },
        )
    }

    private fun GameState.put(id: Int, slot: SlotType) =
        GameEngine.reduce(this, Action.Assign(id, slot)).state

    private fun GameState.end() = GameEngine.reduce(this, Action.EndTurn).state

    @Test fun attackDealsDieValue() {
        assertEquals(95, drafting(5).put(0, SlotType.ATTACK).end().enemy.hp)
    }

    @Test fun exactGuardParriesAndReflectsHalf() {
        val s = drafting(5, 3).put(0, SlotType.GUARD).put(1, SlotType.GUARD)
        assertTrue(Combat.preview(s).parry)
        val after = s.end()
        assertEquals(Rules.PLAYER_HP, after.playerHp)
        assertEquals(96, after.enemy.hp)
    }

    @Test fun spikedShieldReflectsEverything() {
        val s = drafting(5, 3).copy(relics = setOf(RelicId.SPIKED_SHIELD))
        assertEquals(92, s.put(0, SlotType.GUARD).put(1, SlotType.GUARD).end().enemy.hp)
    }

    @Test fun dodgeChanceUsesDiceSumAndSpeed() {
        val s = drafting(4, 3, intent = Intent("HIT", 8, speed = 2))
            .put(0, SlotType.EVADE).put(1, SlotType.EVADE)
        assertEquals(50, Combat.dodgeChance(s))
        assertEquals(8, Combat.preview(s).damageTaken)
    }

    @Test fun dodgeChanceIsCapped() {
        val s = drafting(6, 6).put(0, SlotType.EVADE).put(1, SlotType.EVADE)
        assertEquals(Rules.EVADE_MAX_PERCENT, Combat.dodgeChance(s))
    }

    @Test fun dodgeRollMatchesTheShownChance() {
        var dodges = 0
        for (seed in 1L..2000L) {
            val s = drafting(5).copy(rngState = seed).put(0, SlotType.EVADE)
            val after = s.end()
            assertEquals(after, s.end())
            if (after.playerHp == Rules.PLAYER_HP) dodges++
        }
        assertTrue("dodges: $dodges", dodges in 900..1100)
    }

    private fun GameState.both(slot: SlotType) = put(0, slot).put(1, slot)

    @Test fun attackPairPiercesShield() {
        val base = drafting(3, 3)
        val s = base.copy(enemy = base.enemy.copy(shield = 5))
        assertEquals(94, s.both(SlotType.ATTACK).end().enemy.hp)
    }

    @Test fun attackRunHitsHarder() {
        assertEquals(11, Combat.slotPower(drafting(3, 4).both(SlotType.ATTACK), SlotType.ATTACK))
    }

    @Test fun guardPairHealsAndRunGivesFlip() {
        val hurt = drafting(2, 2, intent = Intent("HIT", 0)).copy(playerHp = 20)
        assertEquals(23, hurt.both(SlotType.GUARD).end().playerHp)
        val s = drafting(2, 3)
        assertEquals(s.flips + 1, s.both(SlotType.GUARD).end().flips)
    }

    @Test fun flipTurnsDieOverAndCostsACharge() {
        val s = drafting(2)
        val after = GameEngine.reduce(s, Action.Flip(0)).state
        assertEquals(5, after.dice[0].face)
        assertEquals(s.flips - 1, after.flips)
    }

    @Test fun enoughDamageInterruptsAndSkipsTheBigHit() {
        val windUp = Intent("CROUCH", 0, interrupt = 11)
        assertEquals(2, drafting(6, 5, intent = windUp).both(SlotType.ATTACK).end().enemy.patternStep)
        assertEquals(1, drafting(6, 2, intent = windUp).both(SlotType.ATTACK).end().enemy.patternStep)
    }

    @Test fun unblockableIgnoresShield() {
        val s = drafting(6, 4, intent = Intent("BOLT", 9, unblockable = true)).both(SlotType.GUARD)
        assertEquals(Rules.PLAYER_HP - 9, s.end().playerHp)
    }

    @Test fun undodgeableRefusesEvade() {
        val s = drafting(6, intent = Intent("QUAKE", 9, undodgeable = true))
        assertFalse(GameEngine.canAssign(s, 0, SlotType.EVADE))
    }

    private fun GameState.facing(id: EnemyId) = copy(enemy = enemy.copy(id = id))

    @Test fun gargoyleShrugsOffLowDice() {
        val s = drafting(3, 6).facing(EnemyId.GARGOYLE).both(SlotType.ATTACK)
        assertEquals(6, Combat.slotPower(s, SlotType.ATTACK))
    }

    @Test fun cutpurseStealsTheBestDie() {
        var s = GameEngine.newRun(3)
        s = s.copy(enemy = s.enemy.copy(intent = Intent("PICKPOCKET", 8, hex = Hex.STEAL_DIE)))
        s = GameEngine.reduce(GameEngine.reduce(s, Action.Advance).state, Action.Advance).state
        val stolen = s.dice.single { it.stolen }
        assertEquals(s.dice.maxOf { it.value }, stolen.value)
        assertFalse(GameEngine.canAssign(s, stolen.id, SlotType.ATTACK))
    }

    @Test fun oozeHealsUnlessInterrupted() {
        val bubbling = Intent("BUBBLING", 0, interrupt = 10, heal = 16)
        val base = drafting(6, 5, intent = bubbling)
        val s = base.copy(enemy = base.enemy.copy(hp = 50))
        assertEquals(66, s.end().enemy.hp)
        assertEquals(35, s.both(SlotType.ATTACK).end().enemy.hp)
    }

    private fun atPath(fight: Int): GameState {
        val base = drafting(6).copy(fightIndex = fight)
        val won = base.copy(enemy = base.enemy.copy(hp = 1)).put(0, SlotType.ATTACK).end()
        val reward = GameEngine.reduce(won, Action.Advance).state
        return GameEngine.reduce(reward, Action.PickReward(0)).state
    }

    @Test fun pathOffersAnEliteThatIsTougher() {
        val s = atPath(0)
        assertEquals(listOf(PathKind.FIGHT, PathKind.ELITE), s.paths.map { it.kind })
        val elite = GameEngine.reduce(s, Action.PickPath(1)).state
        assertTrue(elite.elite)
        assertEquals(s.paths[1].enemy, elite.enemy.id)
        assertEquals(1, elite.fightIndex)
    }

    @Test fun campBeforeMiniBossAndRelicNeedsGold() {
        val s = atPath(1)
        assertEquals(listOf(PathKind.REST, PathKind.TRAIN, PathKind.BUY), s.paths.map { it.kind })
        val poor = s.copy(gold = 0)
        assertEquals(poor, GameEngine.reduce(poor, Action.PickPath(2)).state)
        val rich = GameEngine.reduce(s.copy(gold = 100), Action.PickPath(2)).state
        assertEquals(40, rich.gold)
        assertEquals(EnemyId.THORNBACK, rich.enemy.id)
        assertEquals(Rules.FLIPS_PER_FIGHT + 1, GameEngine.reduce(s, Action.PickPath(1)).state.flips)
    }

    @Test fun dieCanBePulledBack() {
        val s = drafting(6).put(0, SlotType.ATTACK)
        assertNull(GameEngine.reduce(s, Action.Unassign(0)).state.dice[0].slot)
    }

    @Test fun doubleDownTriggersPairTwice() {
        val s = drafting(3, 3).copy(relics = setOf(RelicId.DOUBLE_DOWN))
        assertEquals(12, Combat.slotPower(s.put(0, SlotType.ATTACK).put(1, SlotType.ATTACK), SlotType.ATTACK))
    }

    @Test fun momentumKeepsAtMostFive() {
        val s = drafting(6, 6, intent = Intent("HIT", 2)).copy(relics = setOf(RelicId.MOMENTUM))
        assertEquals(5, s.put(0, SlotType.GUARD).put(1, SlotType.GUARD).end().playerShield)
    }

    @Test fun thornsPunishLowAttackDice() {
        val base = drafting(2, intent = Intent("HIT", 0))
        val s = base.copy(enemy = base.enemy.copy(id = EnemyId.THORNBACK))
        assertEquals(Rules.PLAYER_HP - Rules.THORNS_DAMAGE, s.put(0, SlotType.ATTACK).end().playerHp)
    }

    @Test fun frostReducesIncoming() {
        val base = drafting(3)
        val s = base.copy(dice = listOf(Die(0, DieType.FROST, 3))).put(0, SlotType.ATTACK)
        assertEquals(5, Combat.incomingDamage(s))
    }

    @Test fun fullChargeStunsAndStrikesNextTurn() {
        var s = drafting(6, 4).copy(charge = Rules.CHARGE_MAX - 10)
            .put(0, SlotType.CHARGE).put(1, SlotType.CHARGE).end()
        assertTrue(s.heavyStrikeReady)
        assertEquals(0, s.charge)
        s = GameEngine.reduce(s, Action.Advance).state // NEXT_TURN
        s = GameEngine.reduce(s, Action.Advance).state // TELEGRAPH
        assertTrue(s.enemyStunned)
        assertEquals(0, s.enemy.intent.damage)
        s = GameEngine.reduce(s, Action.Advance).state // ROLLING
        s = GameEngine.reduce(s, Action.Advance).state // DRAFTING
        val hp = s.enemy.hp
        assertEquals(hp - Rules.HEAVY_STRIKE_DAMAGE, s.end().enemy.hp)
    }

    @Test fun sameSeedSameRolls() {
        val a = GameEngine.reduce(GameEngine.newRun(42), Action.Advance).state
        val b = GameEngine.reduce(GameEngine.newRun(42), Action.Advance).state
        assertEquals(a, b)
    }

    @Test fun rerollKeepsSlottedDice() {
        val s = drafting(6, 1).put(0, SlotType.ATTACK)
        val r = GameEngine.reduce(s, Action.Reroll).state
        assertEquals(6, r.dice[0].face)
        assertEquals(0, r.rerollsLeft)
        assertEquals(r, GameEngine.reduce(r, Action.Reroll).state)
    }

    /** Plays many runs with a simple bot, checking save round-trips and that every run ends. */
    @Test fun botRunsSurviveSaveAndReload() {
        var wins = 0
        var furthest = 0
        val deaths = IntArray(EnemyConfig.run.size)
        for (seed in 1L..500L) {
            val end = playBot(seed)
            assertEquals(Phase.GAME_OVER, end.phase)
            if (end.victory) wins++ else deaths[end.fightIndex]++
            furthest = maxOf(furthest, end.fightIndex)
        }
        println("bot wins: $wins/500, deaths per fight: ${deaths.toList()}")
        assertEquals(EnemyConfig.run.lastIndex, furthest)
    }

    private fun playBot(seed: Long): GameState {
        var s = GameEngine.newRun(seed)
        repeat(5000) {
            assertEquals(s, SaveCodec.decode(SaveCodec.encode(s)))
            val action = when (s.phase) {
                Phase.DRAFTING -> { s = draft(s); Action.EndTurn }
                Phase.REWARD -> Action.PickReward(0)
                Phase.PATH -> Action.PickPath(0)
                Phase.GAME_OVER -> return s
                else -> Action.Advance
            }
            s = GameEngine.reduce(s, action).state
        }
        fail("run did not finish, seed $seed")
        return s
    }

    /** Greedy: place each die where it improves the position most. */
    private fun draft(start: GameState): GameState {
        fun score(s: GameState): Double {
            val o = Combat.resolve(s)
            val dealt = s.enemy.hp - o.enemyHp
            val taken = (s.playerHp - o.playerHp) * (1 - Combat.dodgeChance(s) / 100.0)
            return dealt - 1.3 * taken + 0.5 * Combat.slotPower(s, SlotType.CHARGE) +
                (if (o.enemyHp == 0) 100 else 0)
        }
        var s = start
        while (true) {
            val best = s.dice.filter { it.slot == null }
                .flatMap { d -> SlotType.entries.mapNotNull { GameEngine.hypothetical(s, d.id, it) } }
                .maxByOrNull { score(it) } ?: return s
            if (score(best) <= score(s)) return s
            s = best
        }
    }
}
