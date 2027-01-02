package com.dicedraft.flick

import com.dicedraft.flick.config.HeroConfig
import com.dicedraft.flick.config.EventConfig
import com.dicedraft.flick.config.EventId
import com.dicedraft.flick.config.ZoneConfig
import com.dicedraft.flick.engine.Camp
import com.dicedraft.flick.engine.CampItem
import com.dicedraft.flick.engine.Npc
import com.dicedraft.flick.engine.Daily
import com.dicedraft.flick.engine.Score
import com.dicedraft.flick.config.RelicConfig
import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.engine.Combat
import com.dicedraft.flick.engine.GameEngine
import com.dicedraft.flick.engine.Tutorial
import com.dicedraft.flick.engine.MapGen
import com.dicedraft.flick.engine.RunOutcome
import com.dicedraft.flick.engine.Progress
import com.dicedraft.flick.engine.ProgressCodec
import com.dicedraft.flick.engine.RunRecord
import com.dicedraft.flick.engine.Settings
import com.dicedraft.flick.engine.Tracker
import com.dicedraft.flick.engine.SaveCodec
import com.dicedraft.flick.engine.Seeds
import com.dicedraft.flick.engine.Faces
import com.dicedraft.flick.engine.Fog
import com.dicedraft.flick.engine.Banter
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
        assertEquals(90, s.put(0, SlotType.GUARD).put(1, SlotType.GUARD).end().enemy.hp)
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
        assertEquals(MapGen.map("ABC", 1), MapGen.map("ABC", 1))
        assertNotEquals(MapGen.map("ABC", 0), MapGen.map("ABC", 1))
        assertTrue((1..20).map { MapGen.map("S$it", 0) }.distinct().size > 15)
    }

    @Test fun mapsHaveNoDeadEndsAndNoCrossings() {
        for (n in 1..300) {
            val map = MapGen.map("M$n", n % 3)
            assertEquals(10, map.size)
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

    private fun GameState.killed(): GameState {
        val ready = copy(phase = Phase.DRAFTING, enemy = enemy.copy(hp = 1), dice = dice.map { it.copy(face = 6, slot = null) })
        return GameEngine.reduce(ready.put(ready.dice.first().id, SlotType.ATTACK).end(), Action.Advance).state
    }

    private fun bossFight(zone: Int): GameState {
        val base = drafting(6)
        return base.copy(zone = zone, row = 9, enemy = base.enemy.copy(id = ZoneConfig.all[zone].boss))
    }

    @Test fun beatingABossOpensTheNextZone() {
        val reward = bossFight(0).copy(playerHp = 10).killed()
        val next = GameEngine.reduce(reward, Action.PickReward(0)).state
        assertEquals(1, next.zone)
        assertEquals(0, next.row)
        assertEquals(Phase.TELEGRAPH, next.phase)
        assertTrue(next.enemy.id in ZoneConfig.all[1].enemies)
        assertTrue(next.playerHp > 20)
    }

    @Test fun onlyTheLastBossWinsTheRun() {
        assertEquals(Phase.REWARD, bossFight(1).killed().phase)
        val won = bossFight(2).killed()
        assertEquals(Phase.GAME_OVER, won.phase)
        assertTrue(won.victory)
    }

    private fun one(type: DieType, face: Int, slot: SlotType, upgraded: Boolean = false): GameState {
        val base = drafting(face, intent = Intent("HIT", 0))
        return base.copy(dice = listOf(Die(0, type, face, upgraded = upgraded))).put(0, slot)
    }

    @Test fun specialDiceHaveEffects() {
        assertEquals(3, one(DieType.EMBER, 4, SlotType.ATTACK).end().enemy.burn)
        assertEquals(12, one(DieType.VAMPIRE, 4, SlotType.ATTACK, upgraded = false).copy(playerHp = 10).end().playerHp)
        assertEquals(7, Combat.slotPower(one(DieType.STONE, 3, SlotType.GUARD), SlotType.GUARD))
        assertEquals(7, Combat.resolve(one(DieType.STONE, 3, SlotType.GUARD)).let { o ->
            o.steps.first { it.kind == StepKind.GUARD }.playerShield
        })
        assertEquals(8, one(DieType.SPARK, 4, SlotType.CHARGE).end().charge)
        assertEquals(2, one(DieType.GILDED, 4, SlotType.ATTACK).end().gold)
        val gale = drafting(4).copy(dice = listOf(Die(0, DieType.GALE, 4))).put(0, SlotType.EVADE)
        assertEquals(60, Combat.dodgeChance(gale))
    }

    @Test fun stoneCountsTowardsTheParry() {
        val base = drafting(4, 6, intent = Intent("HIT", 14))
        val s = base.copy(dice = listOf(Die(0, DieType.STONE, 4), base.dice[1])).both(SlotType.GUARD)
        assertEquals(14, Combat.preview(s).guard)
        assertTrue(Combat.preview(s).parry)
        assertEquals(100 - 7, s.end().enemy.hp)
    }

    /** Each lesson can be finished with its own dice, is not finished already, and kills only at the end. */
    @Test fun everyTutorialLessonCanBeFinished() {
        for ((index, lesson) in Tutorial.lessons.withIndex()) {
            assertFalse(lesson.title, lesson.done(lesson.state))
            var frontier = listOf(lesson.state)
            var solved: GameState? = null
            repeat(4) {
                frontier = frontier.flatMap { s ->
                    s.dice.flatMap { die ->
                        SlotType.entries.mapNotNull { GameEngine.hypothetical(s, die.id, it) } +
                            listOf(GameEngine.reduce(s, Action.Flip(die.id)).state).filter { it != s }
                    }
                }.distinct()
                solved = solved ?: frontier.firstOrNull { lesson.done(it) }
            }
            val end = GameEngine.reduce(solved!!, Action.EndTurn).state
            assertTrue(lesson.title, end.playerHp > 0)
            assertEquals(lesson.title, index == Tutorial.lessons.lastIndex, end.enemy.hp <= 0)
        }
    }

    @Test fun prismPairsWithAnything() {
        val base = drafting(2, 6)
        val s = base.copy(dice = listOf(Die(0, DieType.PRISM, 2), base.dice[1])).both(SlotType.ATTACK)
        assertEquals(Combo.PAIR, Combat.combo(s, SlotType.ATTACK))
    }

    @Test fun upgradedDiceCountOneMore() {
        val base = drafting(6)
        val forge = base.copy(phase = Phase.FORGE, rewards = listOf(Reward.UpgradeDie(0, DieType.STANDARD)))
        val after = GameEngine.reduce(forge, Action.PickReward(0)).state
        assertEquals(Phase.PATH, after.phase)
        assertTrue(after.dice[0].upgraded)
        assertEquals(after.dice[0].face + 1, after.dice[0].value)
    }

    @Test fun upgradedRelicsAreStronger() {
        val s = drafting(5).with(RelicId.HEAVY_METAL).put(0, SlotType.ATTACK)
        assertEquals(7, Combat.slotPower(s, SlotType.ATTACK))
        assertEquals(9, Combat.slotPower(s.copy(upgradedRelics = setOf(RelicId.HEAVY_METAL)), SlotType.ATTACK))
    }

    private fun shop(gold: Int): GameState {
        for (n in 1..200) {
            val start = atPath("SHOP$n").copy(gold = gold)
            var path = start
            // Walk towards a shop on the camp row.
            repeat(9) {
                val options = GameEngine.choices(path)
                val index = options.indexOfFirst { it.kind == NodeKind.SHOP }
                if (index >= 0) return GameEngine.reduce(path, Action.PickPath(index)).state
                path = path.copy(row = options.first().row, col = options.first().col)
            }
        }
        error("no shop found")
    }

    @Test fun aBoughtShopSlotStaysEmpty() {
        val open = shop(1000)
        assertEquals(Phase.SHOP, open.phase)
        assertEquals(Rules.SHOP_SLOTS + 1, open.shop.filterNotNull().distinct().size)
        assertTrue(open.shop.last() in RelicConfig.mapRelics)
        val relic = open.shop[2]!!
        var s = GameEngine.reduce(open, Action.BuyRelic(2)).state
        assertTrue(relic in s.relics)
        assertEquals(1000 - GameEngine.price(relic), s.gold)
        assertNull(s.shop[2])
        repeat(3) { s = GameEngine.reduce(s, Action.RerollShop).state }
        assertNull(s.shop[2])
        assertEquals(5, s.shop.filterNotNull().size)
        assertFalse(relic in s.shop)
        assertEquals(Phase.PATH, GameEngine.reduce(s, Action.LeaveShop).state.phase)
    }

    @Test fun rerollGetsDearerUpToAMaximum() {
        var s = shop(1000)
        val costs = List(5) {
            val cost = GameEngine.rerollCost(s)
            s = GameEngine.reduce(s, Action.RerollShop).state
            cost
        }
        assertEquals(listOf(10, 20, 30, 40, 40), costs)
        assertEquals(1000 - costs.sum(), s.gold)
    }

    @Test fun youCannotBuyWithoutGold() {
        val s = shop(0)
        assertEquals(s, GameEngine.reduce(s, Action.BuyRelic(0)).state)
        assertEquals(s, GameEngine.reduce(s, Action.RerollShop).state)
    }

    @Test fun chillWeakensTheBestDie() {
        var s = GameEngine.newRun("COLD")
        s = s.copy(enemy = s.enemy.copy(intent = Intent("TOUCH", 8, hex = Hex.CHILL)))
        s = GameEngine.reduce(s, Action.Advance).state
        val cold = s.dice.single { it.hexed }
        assertTrue(cold.face <= 4)
    }

    @Test fun typedSeedsAreCleaned() {
        assertEquals("ABC123", Seeds.clean(" abc-123 "))
    }

    private fun GameState.with(vararg relics: RelicId) = copy(relics = relics.toSet())

    @Test fun parryFeedsChargeWithRiposte() {
        val s = drafting(5, 3).with(RelicId.RIPOSTE).both(SlotType.GUARD).end()
        assertEquals(8, s.charge)
    }

    @Test fun embersBurnEveryTurnAndStack() {
        val s = drafting(3, 3, intent = Intent("HIT", 0)).with(RelicId.EMBERS).both(SlotType.ATTACK).end()
        assertEquals(3, s.enemy.burn)
        assertEquals(100 - 6 - 3, s.enemy.hp)
    }

    @Test fun tricksterFlipHurtsButNeverKills() {
        val s = drafting(2).with(RelicId.TRICKSTER)
        assertEquals(95, GameEngine.reduce(s, Action.Flip(0)).state.enemy.hp)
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
        assertEquals(Rules.PLAYER_HP + 10, after.playerMaxHp)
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
        val base = bossFight(2).copy(level = 1)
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

    @Test fun overkillPaysGold() {
        val s = drafting(6, 6).let { it.copy(enemy = it.enemy.copy(hp = 2)) }.both(SlotType.ATTACK).end()
        // 10 damage past zero is 5 gold, on top of the fight's own.
        assertEquals(ZoneConfig.all[0].gold + 5, s.gold)
        assertEquals(2, s.damageDealt)
        assertEquals(1, s.kills)
    }

    @Test fun scoreGrowsWithTheRun() {
        val start = drafting(6)
        val after = start.put(0, SlotType.ATTACK).end()
        assertEquals(6, after.bestTurn)
        assertTrue(Score.of(after) > Score.of(start))
        assertTrue(Score.of(after.copy(level = 2)) > Score.of(after))
    }

    private fun event(id: EventId, gold: Int = 100) =
        drafting(1).copy(phase = Phase.EVENT, event = id, gold = gold)

    @Test fun eventsApplyOnceThenReturnToTheMap() {
        val s = GameEngine.reduce(event(EventId.ALTAR), Action.ChooseEvent(0)).state
        // The altar's gift may itself be Vitality, which hands some of the blood back.
        assertEquals(Rules.PLAYER_HP - 9 + s.playerMaxHp - Rules.PLAYER_HP, s.playerHp)
        assertEquals(1, s.relics.size)
        assertNotNull(s.eventResult)
        assertEquals(s, GameEngine.reduce(s, Action.ChooseEvent(0)).state)
        assertEquals(Phase.PATH, GameEngine.reduce(s, Action.LeaveEvent).state.phase)
    }

    @Test fun eventsNeverKillOrOverdraw() {
        assertFalse(GameEngine.canChoose(event(EventId.GAMBLER, gold = 10), 0))
        assertFalse(GameEngine.canChoose(event(EventId.ALTAR).copy(playerHp = 9), 0))
        for (id in EventId.entries) {
            for (i in EventConfig.all.getValue(id).choices.indices) {
                for (seed in 1L..20L) {
                    val s = event(id).copy(rngState = seed)
                    if (!GameEngine.canChoose(s, i)) continue
                    val after = GameEngine.reduce(s, Action.ChooseEvent(i)).state
                    assertTrue(after.playerHp > 0 && after.gold >= 0 && after.playerHp <= after.playerMaxHp)
                    assertEquals(after, SaveCodec.decode(SaveCodec.encode(after)))
                }
            }
        }
    }

    @Test fun savesWithoutTalliesStillLoad() {
        val s = GameEngine.newRun("OLD")
        val added = listOf("kills=", "damage=", "bestTurn=", "turns=", "daily=")
        val old = SaveCodec.encode(s).lines().filterNot { line -> added.any { line.startsWith(it) } }
        assertEquals(s, SaveCodec.decode(old.joinToString("\n")))
    }

    @Test fun theDailyRunIsTheSameForADate() {
        assertEquals(Daily.hero("2026-12-28"), Daily.hero("2026-12-28"))
        assertEquals("DAY20261228", Daily.seed("2026-12-28"))
    }

    @Test fun dieCanBePulledBack() {
        val s = drafting(6).put(0, SlotType.ATTACK)
        assertNull(GameEngine.reduce(s, Action.Unassign(0)).state.dice[0].slot)
    }

    @Test fun doubleDownAddsToAPair() {
        val s = drafting(3, 3).copy(relics = setOf(RelicId.DOUBLE_DOWN))
        assertEquals(9, Combat.slotPower(s.put(0, SlotType.ATTACK).put(1, SlotType.ATTACK), SlotType.ATTACK))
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
        assertEquals(6, Combat.incomingDamage(s))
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
        var longest = 0
        var furthest = 0
        val deaths = IntArray(ZoneConfig.all.size)
        for (seed in 1L..500L) {
            val end = playBot(seed)
            assertEquals(Phase.GAME_OVER, end.phase)
            if (end.victory) wins++ else deaths[minOf(end.zone, deaths.lastIndex)]++
            if (end.endless) longest = maxOf(longest, end.zone)
            furthest = maxOf(furthest, end.zone)
        }
        println("longest endless zone: $longest")
        println("bot wins: $wins/500, deaths per zone: ${deaths.toList()}")
        assertTrue(furthest > 0)
    }

    private fun playBot(seed: Long): GameState {
        var s = GameEngine.newRun(seed.toString(), HeroId.entries[(seed % 3).toInt()], (seed % (Rules.MAX_LEVEL + 1)).toInt())
        repeat(40000) {
            assertEquals(s, SaveCodec.decode(SaveCodec.encode(s)))
            val action = when (s.phase) {
                Phase.DRAFTING -> {
                    if (seed % 2 == 0L) while (s.hunger <= 2 && GameEngine.canThrow(s)) {
                        s = GameEngine.reduce(s, Action.ThrowBone).state
                    }
                    s = draft(s)
                    Action.EndTurn
                }
                Phase.REWARD, Phase.FORGE -> Action.PickReward(seed.toInt() % s.rewards.size)
                Phase.ANVIL -> weakest(s)
                Phase.PATH -> Action.PickPath(seed.toInt() % GameEngine.choices(s).size)
                Phase.EVENT -> if (s.eventResult != null) Action.LeaveEvent else Action.ChooseEvent(
                    EventConfig.all.getValue(s.event!!).choices.indices.first { GameEngine.canChoose(s, it) },
                )
                Phase.SHOP -> s.shop.indexOfFirst { it != null && GameEngine.price(s, it) <= s.gold }
                    .let { if (it >= 0) Action.BuyRelic(it) else Action.LeaveShop }
                Phase.GAME_OVER -> if (s.victory) Action.KeepGoing else return s
                else -> Action.Advance
            }
            s = GameEngine.reduce(s, action).state
        }
        fail("run did not finish, seed $seed ${s.phase} zone=${s.zone} row=${s.row} turn=${s.turn} ${s.enemy}")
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

    /** Works the lowest face that the job can change. */
    private fun weakest(s: GameState): Action {
        val work = s.anvil!!
        return s.dice.flatMap { die -> Faces.of(die).mapIndexed { i, side -> Triple(die.id, i, side) } }
            .filter { Faces.canWork(it.third, work) }
            .minByOrNull { it.third.value }
            ?.let { Action.Strike(it.first, it.second) } ?: Action.LeaveAnvil
    }

    private fun anvil(work: Work) = drafting(1).copy(
        phase = Phase.REWARD, rewards = listOf(Reward.Anvil(work)),
    ).let { GameEngine.reduce(it, Action.PickReward(0)).state }

    @Test fun reforgeTurnsAOneIntoAnEight() {
        val at = anvil(Work.REFORGE)
        assertEquals(Phase.ANVIL, at.phase)
        val done = GameEngine.reduce(at, Action.Strike(0, 0)).state
        assertEquals(Phase.PATH, done.phase)
        assertEquals(listOf(8, 2, 3, 4, 5, 6), Faces.of(done.dice[0]).map { it.value })
        assertEquals(done, SaveCodec.decode(SaveCodec.encode(done)))
    }

    @Test fun leavingTheAnvilKeepsTheRewards() {
        val back = GameEngine.reduce(anvil(Work.EMBER), Action.LeaveAnvil).state
        assertEquals(Phase.REWARD, back.phase)
        assertEquals(listOf(Reward.Anvil(Work.EMBER)), back.rewards)
    }

    @Test fun forgedDieRollsAndFlipsItsOwnFaces() {
        val die = Faces.forge(Die(0, DieType.STANDARD), 0, Work.ECHO)
        assertEquals(Work.ECHO, Faces.turned(Faces.turned(die)).stamp)
        assertEquals(6, Faces.turned(die).face)
    }

    @Test fun echoCountsTwiceAndStampsFire() {
        val base = drafting(4, 4, intent = Intent("HIT", 0))
        val echo = base.copy(dice = listOf(base.dice[0].copy(stamp = Work.ECHO), base.dice[1].copy(stamp = Work.COIN)))
            .put(0, SlotType.ATTACK).put(1, SlotType.GUARD)
        assertEquals(8, Combat.slotPower(echo, SlotType.ATTACK))
        assertEquals(Rules.STAMP_GOLD, echo.end().gold)
    }

    @Test fun pairRelicsDealDamage() {
        val s = drafting(3, 3, intent = Intent("HIT", 0)).with(RelicId.TWINS).both(SlotType.CHARGE).end()
        assertEquals(95, s.enemy.hp)
    }

    @Test fun geminiMakesAPairFromNothing() {
        repeat(40) { seed ->
            var s = GameEngine.newRun("G$seed").with(RelicId.GEMINI)
            while (s.phase != Phase.DRAFTING) s = GameEngine.reduce(s, Action.Advance).state
            assertTrue(s.dice.map { it.value }.distinct().size < s.dice.size)
        }
    }

    @Test fun drakeScorchesFullSlots() {
        val base = drafting(2, 3, intent = Intent("HIT", 0))
        val drake = base.copy(enemy = base.enemy.copy(id = EnemyId.DRAKE)).both(SlotType.ATTACK)
        assertEquals(drake.playerHp - Rules.SCORCH_DAMAGE, drake.end().playerHp)
    }

    @Test fun rootsLockTheSlotFilledLastTurn() {
        val base = drafting(2, 3, intent = Intent("HIT", 0))
        var s = base.copy(enemy = base.enemy.copy(id = EnemyId.THORNBACK)).both(SlotType.ATTACK).end()
        while (s.phase != Phase.DRAFTING) s = GameEngine.reduce(s, Action.Advance).state
        val free = s.enemy.intent.interrupt > 0
        assertEquals(if (free) null else SlotType.ATTACK, s.lockedSlot)
    }

    @Test fun clearingTheDungeonCanBePlayedOn() {
        val won = drafting(6).copy(phase = Phase.GAME_OVER, victory = true, zone = 2, row = 9)
        val on = GameEngine.reduce(won.copy(enemy = won.enemy.copy(id = EnemyId.DRAKE, hp = 0)), Action.KeepGoing).state
        assertEquals(Phase.REWARD, on.phase)
        assertTrue(on.endless)
        val next = GameEngine.reduce(on.copy(rewards = listOf(Reward.NewRelic(RelicId.TWINS))), Action.PickReward(0)).state
        assertEquals(3, next.zone)
        assertTrue(next.enemy.maxHp > ZoneConfig.all[2].hp)
    }

    private fun thrown(hunger: Int, want: (GameState) -> Boolean): Pair<GameState, GameState> =
        (1L..200L).asSequence()
            .map { drafting(2, 3).copy(rngState = it, hunger = hunger) }
            .map { it to GameEngine.reduce(it, Action.ThrowBone).state }
            .first { want(it.second) }

    @Test fun aPaidThrowAddsABoneDieAndASkull() {
        val (_, after) = thrown(2) { !it.bitten }
        val bone = after.dice.single { it.type == DieType.BONE }
        assertTrue(bone.face in 2..7)
        assertEquals(3, after.hunger)
        assertEquals(1, after.throws)
        assertEquals(after, SaveCodec.decode(SaveCodec.encode(after)))
    }

    @Test fun aBiteCostsBloodAndTakesTheBonesBack() {
        val (before, after) = thrown(3) { it.bitten }
        assertEquals(before.playerHp - 3 * Rules.BITE_PER_SKULL, after.playerHp)
        assertTrue(after.dice.none { it.type == DieType.BONE })
        assertEquals(1, after.hunger)
        assertFalse(GameEngine.canThrow(after))
    }

    @Test fun boneDiceVanishWithTheTurn() {
        var s = thrown(1) { !it.bitten }.second
        val bone = s.dice.last().id
        s = GameEngine.reduce(s, Action.Assign(bone, SlotType.ATTACK)).state.end()
        while (s.phase != Phase.DRAFTING) s = GameEngine.reduce(s, Action.Advance).state
        assertTrue(s.dice.none { it.type == DieType.BONE })
    }

    @Test fun aBiteCannotKill() {
        assertFalse(GameEngine.canThrow(drafting(2).copy(playerHp = 2, hunger = 1)))
    }

    @Test fun noStunStraightAfterAStun() {
        val s = drafting(9, 9).copy(enemyStunned = true, charge = 15).both(SlotType.CHARGE).end()
        assertFalse(s.heavyStrikeReady)
        assertEquals(Rules.CHARGE_MAX - 1, s.charge)
    }

    @Test fun knucklebonesRemembersTheGolem() {
        val run = RunRecord(0, "A", HeroId.KNIGHT, 0, RunOutcome.DIED, 9, EnemyId.THORNBACK, emptySet())
        val said = Banter.greeting(Progress(history = listOf(run)), GameEngine.newRun("x"))
        assertTrue("Golem" in said)
    }

    @Test fun theMapIsLitTwoFloorsAheadAndTheBossAlwaysShows() {
        val s = GameEngine.newRun(7)
        val map = MapGen.map(s.seed, s.zone)
        fun rows(state: GameState) = map.flatten().filter { Fog.visible(state, it) }.map { it.row }.toSet()
        assertEquals(setOf(0, 1, 2, map.lastIndex), rows(s))
        assertEquals((0..4).toSet() + map.lastIndex, rows(s.copy(relics = setOf(RelicId.LANTERN))))
        assertEquals(
            (0..6).toSet() + map.lastIndex,
            rows(s.copy(relics = setOf(RelicId.LANTERN), upgradedRelics = setOf(RelicId.LANTERN))),
        )
        assertEquals((0..5).toSet() + map.lastIndex, rows(s.copy(row = 3)))
    }

    @Test fun theTreasureMapMarksShopsThroughTheDark() {
        val s = GameEngine.newRun(7).copy(relics = setOf(RelicId.TREASURE_MAP))
        val far = MapGen.map(s.seed, s.zone).flatten().filter { it.row > 2 && it.kind != NodeKind.BOSS }
        far.forEach {
            assertEquals(it.kind == NodeKind.SHOP || it.kind == NodeKind.TREASURE, Fog.visible(s, it))
        }
    }

    @Test fun takingAnOfferBringsSomeoneToTheCampAndWalkingPastDoesNot() {
        val s = GameEngine.newRun(7).copy(phase = Phase.EVENT, event = EventId.GAMBLER, gold = 50)
        val bet = GameEngine.reduce(s, Action.ChooseEvent(0)).state
        assertEquals(Npc.GAMBLER, Camp.rescue(s, bet))
        assertEquals(null, Camp.rescue(s, GameEngine.reduce(s, Action.ChooseEvent(2)).state))
    }

    @Test fun theCampSellsOnlyWhatARescuedFriendHasAndOnlyForEchoes() {
        val poor = Progress(echoes = 100)
        assertEquals(poor, Camp.buy(poor, CampItem.BLADE_DIE))
        val saved = poor.copy(rescued = setOf(Npc.COLLECTOR))
        assertTrue(DieType.BLADE in saved.lockedDice)
        val bought = Camp.buy(saved, CampItem.BLADE_DIE)
        assertEquals(75, bought.echoes)
        assertFalse(DieType.BLADE in bought.lockedDice)
        assertEquals(bought, ProgressCodec.decode(ProgressCodec.encode(bought)))
    }

    @Test fun unboughtCampGoodsStayOutOfARun() {
        val fresh = Progress()
        assertTrue(CampItem.entries.mapNotNull { it.relic }.all { it in fresh.lockedRelics })
        val s = GameEngine.newRun("7", lockedDice = fresh.lockedDice)
        assertEquals(setOf(DieType.BLADE, DieType.HEART), SaveCodec.decode(SaveCodec.encode(s))!!.lockedDice)
    }

    @Test fun everyHeroStartsWithTheirOwnDice() {
        for (hero in HeroId.entries) {
            val def = HeroConfig.all.getValue(hero)
            val first = GameEngine.newRun("DICE", hero).dice.map { it.type }
            assertEquals(def.dice + List(2) { DieType.STANDARD }, first)
            val second = GameEngine.newRun("DICE", hero, secondDice = true).dice.map { it.type }
            assertEquals(def.secondDice + List(2) { DieType.STANDARD }, second)
        }
    }

    @Test fun aSecondSetIsBoughtThenSwappedFreely() {
        val rich = Progress(echoes = 40, rescued = setOf(Npc.COLLECTOR))
        assertFalse(Camp.usesSecond(rich, HeroId.ROGUE))
        val bought = Camp.buy(rich, CampItem.ROGUE_SET)
        assertEquals(10, bought.echoes)
        assertTrue(Camp.usesSecond(bought, HeroId.ROGUE))
        assertFalse(Camp.usesSecond(bought, HeroId.KNIGHT))
        val back = Camp.swap(bought, CampItem.ROGUE_SET)
        assertFalse(Camp.usesSecond(back, HeroId.ROGUE))
        assertEquals(10, back.echoes)
        assertEquals(bought, ProgressCodec.decode(ProgressCodec.encode(bought)))
        assertEquals(rich, Camp.swap(rich, CampItem.ROGUE_SET))
    }

    @Test fun aMimicStealsGoldOnlyWhenItHurtsYou() {
        val base = drafting(1, intent = Intent("CHOMP", 9))
        val s = base.copy(gold = 20, enemy = base.enemy.copy(id = EnemyId.MIMIC))
        assertEquals(20 - Rules.MIMIC_GOLD, s.end().gold)
        val blocked = drafting(6, 5, intent = Intent("CHOMP", 9)).copy(gold = 20, enemy = s.enemy.copy(intent = Intent("CHOMP", 9)))
        assertEquals(20, blocked.both(SlotType.GUARD).end().gold)
    }

    @Test fun theNewHealersFeedOnYourPlacement() {
        val base = drafting(6, 2)
        val eater = base.copy(enemy = base.enemy.copy(id = EnemyId.SOUL_EATER, hp = 50))
        assertEquals(50 - 6 + Rules.SOUL_HEAL, eater.put(0, SlotType.ATTACK).end().enemy.hp)
        val maw = base.copy(enemy = base.enemy.copy(id = EnemyId.LAVA_MAW, hp = 50))
        assertEquals(50 - 6 + Rules.MAW_HEAL, maw.put(0, SlotType.ATTACK).end().enemy.hp)
        assertEquals(50 - 6, maw.put(0, SlotType.ATTACK).put(1, SlotType.GUARD).end().enemy.hp)
    }

    @Test fun theDozenRelicsPullTheirWeight() {
        fun with(relic: RelicId, vararg faces: Int) = drafting(*faces).copy(relics = setOf(relic))
        assertEquals(100 - 6, with(RelicId.EVEN_KEEL, 4).put(0, SlotType.ATTACK).end().enemy.hp)
        assertEquals(100 - 7 - 12, with(RelicId.LUCKY_SEVEN, 5, 2).both(SlotType.ATTACK).end().enemy.hp)
        val three = with(RelicId.TRINITY, 5, 3, 1).put(0, SlotType.ATTACK).put(1, SlotType.GUARD).put(2, SlotType.CHARGE)
        assertEquals(100 - 5 - 12, three.end().enemy.hp)
        val hurt = with(RelicId.RED_FANG, 5).copy(playerHp = 10).put(0, SlotType.ATTACK)
        assertEquals(11, Combat.preview(hurt.copy(enemy = hurt.enemy.copy(intent = Intent("WAIT", 0)))).let { hurt.playerHp + it.healed })
        assertEquals(100 - 9, with(RelicId.THORN_MAIL, 1).end().enemy.hp)
    }

    @Test fun theNewDiceWork() {
        val base = drafting(4, 4)
        val bramble = base.copy(dice = listOf(Die(0, DieType.BRAMBLE, 4))).put(0, SlotType.GUARD)
        assertEquals(96, bramble.end().enemy.hp)
        val cinder = base.copy(dice = listOf(Die(0, DieType.CINDER, 4))).put(0, SlotType.CHARGE)
        assertEquals(98, cinder.end().enemy.hp)
    }

    @Test fun legendariesChangeTheFight() {
        fun with(relic: RelicId, vararg faces: Int) = drafting(*faces).copy(relics = setOf(relic))
        assertEquals(100 - 10, with(RelicId.DRAGON_HEART, 5).put(0, SlotType.ATTACK).end().enemy.hp)
        assertEquals(100 - 12, with(RelicId.THUNDERSTONE, 5).end().enemy.hp)
    }

    @Test fun legendariesAreRareAndNeverInTheOrdinaryPool() {
        val legends = RelicId.entries.filter(GameEngine::isLegendary)
        assertEquals(8, legends.size)
        var offered = 0
        var fights = 0
        for (seed in 1..600) {
            val base = drafting(6).copy(seed = "L$seed")
            val won = base.copy(enemy = base.enemy.copy(hp = 1)).put(0, SlotType.ATTACK).end()
            val found = won.rewards.filterIsInstance<Reward.NewRelic>().count { GameEngine.isLegendary(it.id) }
            assertTrue(found <= 1)
            offered += found
            fights++
        }
        assertTrue("legendary in $offered of $fights fights", offered in 1..fights / 20)
    }
}
