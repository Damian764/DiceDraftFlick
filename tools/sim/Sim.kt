/*
 * Balance simulator. Plays whole runs with a bot and reports win rates and the effect of each choice.
 * Choices (rewards, events, elites, bone throwing) are randomised per run, so comparing
 * "picked" with "offered but passed over" measures what the pick itself does.
 *
 *     tools/sim/run.sh <games> [out.tsv]
 */
import com.dicedraft.flick.config.*
import com.dicedraft.flick.engine.*
import com.dicedraft.flick.model.*
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/** [width] partial placements are kept per die; 1 is a greedy player. */
class Bot(val width: Int, val rerolls: Boolean, val flips: Boolean)

val GOOD = Bot(width = 5, rerolls = true, flips = true)
val CASUAL = Bot(width = 2, rerolls = true, flips = true)

private fun value(s: GameState, dodged: Boolean): Double {
    val o = Combat.resolve(s, dodged)
    if (o.playerHp <= 0) return -1000.0
    if (o.enemyHp == 0) return 1000.0 + o.playerHp
    val urgency = if (s.playerHp < 15) 2.0 else 1.3
    val prevented = if (o.interrupted) 0.8 * GameEngine.nextIntent(s).damage else 0.0
    return prevented + 0.5 * (o.flips - s.flips) + (s.enemy.hp - o.enemyHp) - urgency * (s.playerHp - o.playerHp) +
        1.0 * (o.burn - s.enemy.burn) + 0.3 * o.gold +
        (if (s.enemyStunned) 0.1 else 0.6) * Combat.slotPower(s, SlotType.CHARGE) + (if (o.heavyStrikeReady) 6 else 0)
}

private fun score(s: GameState): Double {
    val p = Combat.dodgeChance(s) / 100.0
    return if (p > 0) (1 - p) * value(s, false) + p * value(s, true) else value(s, false)
}

private class Scored(val state: GameState, val score: Double)

/** Places dice one at a time, biggest first, keeping the best few boards. */
private fun best(start: GameState, width: Int): Scored {
    var beam = listOf(Scored(start, score(start)))
    val free = start.dice.filter { it.slot == null && !it.stolen }.sortedByDescending { it.value }
    for (die in free) {
        val next = ArrayList<Scored>(beam.size * 5)
        for (board in beam) {
            next.add(board)
            for (slot in SlotType.entries) {
                val s = GameEngine.hypothetical(board.state, die.id, slot) ?: continue
                next.add(Scored(s, score(s)))
            }
        }
        next.sortByDescending { it.score }
        beam = if (next.size > width) next.subList(0, width).toList() else next
    }
    return beam.first()
}

private fun GameState.act(a: Action) = GameEngine.reduce(this, a).state

private fun draft(start: GameState, bot: Bot, hungerLimit: Int): GameState {
    var s = start
    while (hungerLimit > 0 && s.hunger <= hungerLimit && s.playerHp > GameEngine.bite(s) + 8 && GameEngine.canThrow(s)) {
        s = s.act(Action.ThrowBone)
    }
    var plan = best(s, bot.width)
    if (bot.rerolls) while (s.rerollsLeft > 0) {
        // Hold the good dice the plan uses and roll the rest.
        var kept = s
        plan.state.dice.filter { it.slot != null && it.value >= 4 }.forEach { kept = kept.act(Action.Assign(it.id, it.slot!!)) }
        val after = kept.act(Action.Reroll)
        if (after === kept) break
        s = after.copy(dice = after.dice.map { it.copy(slot = null) })
        plan = best(s, bot.width)
    }
    if (bot.flips) while (s.flips > 0) {
        var top = plan.score + 5.0
        var chosen: GameState? = null
        var chosenPlan = plan
        for (d in s.dice) {
            if (d.slot != null || d.stolen || Faces.turned(d).face <= d.face) continue
            val f = s.act(Action.Flip(d.id))
            if (f === s) continue
            val p = best(f, bot.width)
            if (p.score > top) { top = p.score; chosen = f; chosenPlan = p }
        }
        s = chosen ?: break
        plan = chosenPlan
    }
    return plan.state
}

/** What one run offered and took, for the A/B tallies. */
class Run(
    val hero: HeroId, val level: Int, val bot: Bot, val hunger: Int, val elites: Boolean,
) {
    val offered = HashSet<String>()
    val picked = HashSet<String>()
    /** Held from the first fight, for measuring one relic on its own. */
    var start: RelicId? = null
    lateinit var end: GameState
}

private fun name(r: Reward) = when (r) {
    is Reward.NewDie -> "die:${r.type}"
    is Reward.NewRelic -> "relic:${r.id}"
    is Reward.UpgradeDie -> "upgradeDie:${r.type}"
    is Reward.UpgradeRelic -> "upgradeRelic:${r.id}"
    is Reward.Anvil -> "anvil:${r.work}"
}

/** Only the first time something is offered counts, taken or not. */
private fun Run.note(options: List<String>, choice: Int) {
    options.forEachIndexed { i, o -> if (offered.add(o) && i == choice) picked.add(o) }
}

fun play(seed: Long, run: Run): Run {
    var s = GameEngine.newRun(seed.toString(), run.hero, run.level, secondDice = System.getenv("SECOND") != null)
    run.start?.let { s = s.copy(relics = s.relics + it) }
    val pick = Rng(seed * 31 + 7)
    var guard = 0
    // Endless is not simulated: a run stops at the dungeon's end.
    while (s.phase != Phase.GAME_OVER && guard++ < 20000) {
        val action = when (s.phase) {
            Phase.DRAFTING -> {
                s = draft(s, run.bot, run.hunger)
                Action.EndTurn
            }
            Phase.REWARD, Phase.FORGE -> {
                val i = pick.nextInt(s.rewards.size)
                run.note(s.rewards.map(::name), i)
                Action.PickReward(i)
            }
            // The bot reads the whole map, so it never pays to light it.
            Phase.SHOP -> s.shop.indexOfFirst { it != null && it !in RelicConfig.mapRelics && GameEngine.price(s, it) <= s.gold }
                .let { if (it >= 0) Action.BuyRelic(it) else Action.LeaveShop }
            Phase.EVENT -> if (s.eventResult != null) Action.LeaveEvent else {
                val open = (0..2).filter { GameEngine.canChoose(s, it) }
                val i = open[pick.nextInt(open.size)]
                val key = "event:${s.event}:$i"
                if (run.offered.add(key)) run.picked.add(key)
                Action.ChooseEvent(i)
            }
            Phase.ANVIL -> {
                val work = s.anvil!!
                val spots = s.dice.flatMap { die -> Faces.of(die).mapIndexed { i, f -> Triple(die.id, i, f) } }
                    .filter { Faces.canWork(it.third, work) }
                val spot = if (work == Work.REFORGE) spots.minByOrNull { it.third.value }
                else spots.filter { it.third.stamp == null }.maxByOrNull { it.third.value }
                if (spot == null) Action.LeaveAnvil else Action.Strike(spot.first, spot.second)
            }
            Phase.PATH -> {
                val options = GameEngine.choices(s)
                val hurt = s.playerHp < s.playerMaxHp * 0.6
                fun rank(n: MapNode) = when (n.kind) {
                    NodeKind.REST -> if (hurt) 10 else 2
                    NodeKind.SHOP -> if (s.gold >= 55) 8 else 1
                    NodeKind.FORGE -> 7
                    NodeKind.TRAIN -> 4
                    NodeKind.TREASURE -> 6
                    NodeKind.ELITE -> if (hurt || !run.elites) 0 else 9
                    else -> 5
                }
                Action.PickPath(options.indices.maxBy { rank(options[it]) })
            }
            else -> Action.Advance
        }
        s = s.act(action)
    }
    run.end = s
    return run
}

class Tally {
    val games = AtomicLong()
    val wins = AtomicLong()
    fun add(won: Boolean) {
        games.incrementAndGet()
        if (won) wins.incrementAndGet()
    }
}

/** Win rates of bot strengths with every other choice held still. */
private fun probe(games: Int) {
    for (width in listOf(2, 5, 16)) for (tricks in listOf(false, true)) for (hunger in listOf(0, 1, 3)) {
        if (!tricks && hunger != 1) continue
        val bot = Bot(width, tricks, tricks)
        val started = System.currentTimeMillis()
        val line = HeroId.entries.joinToString(" ") { hero ->
            val wins = (1L..games).toList().parallelStream()
                .filter { play(it, Run(hero, 0, bot, hunger, true)).end.victory }.count()
            "$hero=${100 * wins / games}%"
        }
        println("width=$width tricks=$tricks hunger=$hunger $line ${(System.currentTimeMillis() - started) / 1000}s")
    }
}

/** Quick A/B check after a tuning change: careful good bot, level [level], each hero and bone habit. */
private fun check(games: Int, level: Int) {
    for (hero in HeroId.entries) {
        val line = (0..3).joinToString(" ") { hunger ->
            val wins = (1L..games).toList().parallelStream()
                .filter { play(it, Run(hero, level, GOOD, hunger, it % 2 == 0L)).end.victory }.count()
            "h$hunger=%.1f".format(100.0 * wins / games)
        }
        val held = (1L..games).toList().parallelStream()
            .filter { play(it, Run(hero, level, GOOD, 1, it % 2 == 0L)).end.relics.any(GameEngine::isLegendary) }.count()
        println("L$level $hero $line legendary=%.1f".format(100.0 * held / games))
    }
}

/** Win rate of runs that start holding one relic, over the same seeds, against none. */
private fun relics(games: Int, names: List<String>) {
    for (id in listOf(null) + names.map { RelicId.valueOf(it) }) {
        val wins = (1L..games).toList().parallelStream().filter {
            val run = Run(HeroId.entries[(it % 3).toInt()], 0, GOOD, 1, it % 2 == 0L)
            run.start = id
            play(it, run).end.victory
        }.count()
        println("start=${id ?: "none"} %.1f".format(100.0 * wins / games))
    }
}

fun main(args: Array<String>) {
    if (args[0] == "relics") return relics(args[1].toInt(), args.drop(2))
    if (args[0] == "probe") return probe(args[1].toInt())
    if (args[0] == "check") return check(args[1].toInt(), args.getOrElse(2) { "0" }.toInt())
    val total = args[0].toInt()
    val out = File(args.getOrElse(1) { "sim.tsv" })
    val tallies = java.util.concurrent.ConcurrentHashMap<String, Tally>()
    fun tally(key: String, won: Boolean) = tallies.computeIfAbsent(key) { Tally() }.add(won)
    val next = AtomicInteger()
    val started = System.currentTimeMillis()

    fun save(done: Int) {
        out.writeText(
            "games\t$done\tseconds\t${(System.currentTimeMillis() - started) / 1000}\n" +
                tallies.entries.sortedBy { it.key }.joinToString("\n") { "${it.key}\t${it.value.games}\t${it.value.wins}" } + "\n",
        )
    }

    val workers = List(Runtime.getRuntime().availableProcessors()) {
        Thread {
            while (true) {
                val n = next.getAndIncrement()
                if (n >= total) break
                // Half the games at level 0, where picks are compared; the rest spread over levels 1-8.
                val level = if (n % 2 == 0) 0 else 1 + (n / 2) % Rules.MAX_LEVEL
                val dice = Rng(n * 977L + 5)
                val hero = HeroId.entries[dice.nextInt(3)]
                val bot = if (dice.nextInt(4) == 0) CASUAL else GOOD
                val run = play(n + 1L, Run(hero, level, bot, hunger = dice.nextInt(5), elites = dice.nextInt(2) == 0))
                val end = run.end
                val won = end.victory
                val skill = if (bot === GOOD) "good" else "casual"
                tally("rate:$level:${run.hero}:$skill", won)
                tally("rateBone:$level:${run.hero}:$skill:${run.hunger}", won)
                if (!won) {
                    tally("death:$level:$skill:${end.zone}:${end.row}", false)
                    tally("killer:$level:$skill:${end.enemy.id}", false)
                }
                if (level == 0) {
                    val split = "$skill:${run.hero}"
                    tally("bone:$skill:${run.hunger}", won)
                    tally("boneHero:${run.hero}:${run.hunger}", won)
                    tally("elite:$skill:${run.elites}", won)
                    run.offered.forEach { o -> tally("${if (o in run.picked) "took" else "passed"}:$o:$split", won) }
                }
                if ((n + 1) % 2000 == 0) synchronized(out) { save(n + 1) }
            }
        }.apply { start() }
    }
    workers.forEach { it.join() }
    save(total)
    println("done in ${(System.currentTimeMillis() - started) / 1000}s")
}
