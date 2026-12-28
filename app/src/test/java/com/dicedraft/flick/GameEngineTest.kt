package com.dicedraft.flick

import com.dicedraft.flick.config.EnemyConfig
import com.dicedraft.flick.config.MapConfig
import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.engine.Combat
import com.dicedraft.flick.engine.GameEngine
import com.dicedraft.flick.engine.MapGen
import com.dicedraft.flick.engine.RunOutcome
import com.dicedraft.flick.engine.Progress
import com.dicedraft.flick.engine.ProgressCodec
import com.dicedraft.flick.engine.RunRecord
import com.dicedraft.flick.engine.Settings
import com.dicedraft.flick.engine.Tracker
import com.dicedraft.flick.engine.SaveCodec
import com.dicedraft.flick.engine.Seeds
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

    private fun atPath(seed: String): GameState {
        val base = drafting(6).copy(seed = seed)
        val won = base.copy(enemy = base.enemy.copy(hp = 1)).put(0, SlotType.ATTACK).end()
        val reward = GameEngine.reduce(won, Action.Advance).state
        return GameEngine.reduce(reward, Action.PickReward(0)).state
    }

    @Test fun sameSeedSameMapAndDifferentSeedsDiffer() {
        assertEquals(MapGen.map("ABC"), MapGen.map("ABC"))
        assertTrue((1..20).map { MapGen.map("S$it") }.distinct().size > 15)
    }

    @Test fun mapsHaveNoDeadEndsAndNoCrossings() {
        for (n in 1..300) {
            val map = MapGen.map("M$n")
            assertEquals(6, MapConfig.rows.count { it != RowType.CAMP })
            for (row in 0 until map.lastIndex) {
                assertTrue(map[row].all { it.next.isNotEmpty() })
                assertEquals(map[row + 1].indices.toSet(), map[row].flatMap { it.next }.toSet())
                map[row].zipWithNext { left, right -> assertTrue(left.next.max() <= right.next.min()) }
            }
        }
    }

    @Test fun pickingAFightNodeStartsThatFight() {
        val s = atPath("PATHS")
        assertEquals(Phase.PATH, s.phase)
        val index = GameEngine.choices(s).indexOfFirst { it.kind.isFight }
        val node = GameEngine.choices(s)[index]
        val next = GameEngine.reduce(s, Action.PickPath(index)).state
        assertEquals(node.enemy, next.enemy.id)
        assertEquals(node.kind == NodeKind.ELITE, next.elite)
        assertEquals(1, next.fightIndex)
        assertEquals(1, next.row)
    }

    @Test fun rerollsDoNotChangeLaterTurns() {
        fun drafted(): GameState {
            var s = GameEngine.newRun("SAME")
            repeat(2) { s = GameEngine.reduce(s, Action.Advance).state }
            return s
        }
        fun nextRoll(start: GameState): List<Int> {
            var s = start.end()
            repeat(4) { s = GameEngine.reduce(s, Action.Advance).state }
            return s.dice.map { it.face }
        }
        assertEquals(nextRoll(drafted()), nextRoll(GameEngine.reduce(drafted(), Action.Reroll).state))
    }

    @Test fun skippingAFightForLootStillEndsOnTheFinalBoss() {
        assertEquals(EnemyConfig.run.lastIndex, MapConfig.fightNumber(MapConfig.rows.lastIndex))
    }

    @Test fun typedSeedsAreCleaned() {
        assertEquals("ABC123", Seeds.clean(" abc-123 "))
    }

    private fun GameState.with(vararg relics: RelicId) = copy(relics = relics.toSet())

    @Test fun parryFeedsChargeWithRiposte() {
        val s = drafting(5, 3).with(RelicId.RIPOSTE).both(SlotType.GUARD).end()
        assertEquals(Rules.RIPOSTE_CHARGE, s.charge)
    }

    @Test fun embersBurnEveryTurnAndStack() {
        val s = drafting(3, 3, intent = Intent("HIT", 0)).with(RelicId.EMBERS).both(SlotType.ATTACK).end()
        assertEquals(3, s.enemy.burn)
        assertEquals(100 - 6 - 3, s.enemy.hp)
    }

    @Test fun tricksterFlipHurtsButNeverKills() {
        val s = drafting(2).with(RelicId.TRICKSTER)
        assertEquals(97, GameEngine.reduce(s, Action.Flip(0)).state.enemy.hp)
        val weak = s.copy(enemy = s.enemy.copy(hp = 2))
        assertEquals(1, GameEngine.reduce(weak, Action.Flip(0)).state.enemy.hp)
    }

    @Test fun rogueHasOneGuardSlotAndBetterDodge() {
        val s = drafting(4, 3).copy(hero = HeroId.ROGUE)
        assertFalse(GameEngine.canAssign(s.put(0, SlotType.GUARD), 1, SlotType.GUARD))
        assertEquals(65, Combat.dodgeChance(s.put(0, SlotType.EVADE)))
    }

    @Test fun berserkerHitsHarderWhenHurt() {
        val s = drafting(4).copy(hero = HeroId.BERSERKER, playerHp = 24, playerMaxHp = 44)
        assertEquals(9, Combat.slotPower(s.put(0, SlotType.ATTACK), SlotType.ATTACK))
    }

    @Test fun higherLevelsAreTougher() {
        val normal = GameEngine.newRun("LVL")
        val hard = GameEngine.newRun("LVL", level = 3)
        assertTrue(hard.enemy.maxHp > normal.enemy.maxHp)
        assertEquals(normal.enemy.intent.damage + Rules.LEVEL_DAMAGE_BONUS, hard.enemy.intent.damage)
        assertEquals(normal.flips - 1, hard.flips)
    }

    @Test fun vitalityRaisesMaxHpWhenPicked() {
        val s = drafting(6).copy(phase = Phase.REWARD, rewards = listOf(Reward.NewRelic(RelicId.VITALITY)))
        val after = GameEngine.reduce(s, Action.PickReward(0)).state
        assertEquals(Rules.PLAYER_HP + Rules.VITALITY_HP, after.playerMaxHp)
    }

    private fun endTurnTracked(s: GameState, progress: Progress = Progress()): Progress {
        val result = GameEngine.reduce(s, Action.EndTurn)
        return Tracker.observe(progress, s, result.state, result.steps, now = 5)
    }

    @Test fun killsAndParriesAreCounted() {
        val s = drafting(5).put(0, SlotType.ATTACK)
        val killed = endTurnTracked(s.copy(enemy = s.enemy.copy(hp = 1)))
        assertEquals(1, killed.kills[EnemyId.GOBLIN])
        assertTrue(killed.history.isEmpty())
        assertEquals(1, endTurnTracked(drafting(5, 3).both(SlotType.GUARD)).parries)
    }

    @Test fun deathIsRecordedOnce() {
        val s = drafting(1).copy(playerHp = 1)
        val p = endTurnTracked(s)
        assertEquals(RunOutcome.DIED, p.history.single().outcome)
        assertEquals(1, p.runs)
        val over = GameEngine.reduce(s, Action.EndTurn).state
        assertEquals(p, Tracker.abandon(p, over, 9))
    }

    @Test fun winningTheRunOpensTheNextLevel() {
        val base = drafting(6).copy(fightIndex = EnemyConfig.run.lastIndex, level = 1)
        val s = base.copy(enemy = base.enemy.copy(hp = 1)).put(0, SlotType.ATTACK)
        val p = endTurnTracked(s)
        assertEquals(1, p.wins)
        assertEquals(2, p.unlockedLevel)
    }

    @Test fun onlyAStartedRunCountsAsAbandoned() {
        val fresh = GameEngine.newRun("ABC")
        assertEquals(0, Tracker.abandon(Progress(), fresh, 1).runs)
        assertEquals(RunOutcome.ABANDONED, Tracker.abandon(Progress(), fresh.copy(turn = 3), 1).history.single().outcome)
    }

    @Test fun unlocksFollowProgress() {
        val none = Progress()
        assertFalse(none.isOpen(HeroId.ROGUE))
        assertTrue(none.isOpen(HeroId.KNIGHT))
        assertTrue(RelicId.EMBERS in none.lockedRelics)
        val some = none.copy(kills = mapOf(EnemyId.THORNBACK to 1, EnemyId.GOBLIN to 4))
        assertTrue(some.isOpen(HeroId.ROGUE))
        assertFalse(RelicId.EMBERS in some.lockedRelics)
        assertTrue(none.copy(settings = Settings(unlockAll = true)).lockedRelics.isEmpty())
    }

    @Test fun lockedRelicsAreNeverOffered() {
        val locked = RelicId.entries.drop(1).toSet()
        for (seed in 1..60) {
            var s = GameEngine.newRun("R$seed", lockedRelics = locked)
            s = s.copy(phase = Phase.DRAFTING, enemy = s.enemy.copy(hp = 1), dice = listOf(Die(0, DieType.STANDARD, 6)))
            val after = s.put(0, SlotType.ATTACK).end()
            after.rewards.filterIsInstance<Reward.NewRelic>().forEach { assertEquals(RelicId.entries.first(), it.id) }
        }
    }

    @Test fun progressSurvivesSaving() {
        val run = RunRecord(7, "ABC", HeroId.ROGUE, 2, RunOutcome.WON, 6, EnemyId.WARDEN, setOf(RelicId.MOMENTUM))
        val p = Progress(
            unlockedLevel = 2, runs = 3, wins = 1, kills = mapOf(EnemyId.OOZE to 2),
            seenEnemies = setOf(EnemyId.OOZE), seenRelics = setOf(RelicId.EMBERS), parries = 4, dodges = 5,
            heavyStrikes = 6, bestFight = 6, history = listOf(run), settings = Settings(sound = false, fast = true),
        )
        assertEquals(p, ProgressCodec.decode(ProgressCodec.encode(p)))
        assertEquals(Progress(), ProgressCodec.decode("garbage"))
    }

    @Test fun aSaveWithoutLockedRelicsStillLoads() {
        val s = GameEngine.newRun("OLD")
        val old = SaveCodec.encode(s).lines().filterNot { it.startsWith("lockedRelics") }.joinToString("\n")
        assertEquals(s, SaveCodec.decode(old))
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
        var s = GameEngine.newRun(seed.toString(), HeroId.entries[(seed % 3).toInt()], (seed % 4).toInt())
        repeat(5000) {
            assertEquals(s, SaveCodec.decode(SaveCodec.encode(s)))
            val action = when (s.phase) {
                Phase.DRAFTING -> { s = draft(s); Action.EndTurn }
                Phase.REWARD -> Action.PickReward(0)
                Phase.PATH -> Action.PickPath(
                    GameEngine.choices(s).indexOfFirst { GameEngine.canTake(s, it) },
                )
                Phase.GAME_OVER -> return s
                else -> Action.Advance
            }
            s = GameEngine.reduce(s, action).state
        }
        fail("run did not finish, seed $seed ${s.phase} row=${s.row} col=${s.col} turn=${s.turn} hp=${s.playerHp} ${s.enemy} rewards=${s.rewards} dice=${s.dice}")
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
