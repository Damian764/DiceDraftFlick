package com.dicedraft.flick.engine

import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.model.*
import java.io.StringReader
import java.io.StringWriter
import java.util.Properties

enum class RunOutcome { WON, DIED, ABANDONED }

/** One finished run, as shown in the history. */
data class RunRecord(
    val endedAt: Long,
    val seed: String,
    val hero: HeroId,
    val level: Int,
    val outcome: RunOutcome,
    /** 1-based number of the last fight reached. */
    val fight: Int,
    val enemy: EnemyId,
    val relics: Set<RelicId>,
    val score: Int = 0,
    val daily: String = "",
)

data class Settings(
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val shake: Boolean = true,
    val fast: Boolean = false,
    val music: Boolean = true,
    /** Knucklebones comments on the run. */
    val chatter: Boolean = true,
    /** Opens all heroes, relics and levels, for testing. */
    val unlockAll: Boolean = false,
    /** "en", "pl", or "auto" to follow the phone. */
    val language: String = "auto",
)

/** Everything that outlives a run. */
data class Progress(
    val unlockedLevel: Int = 0,
    val runs: Int = 0,
    val wins: Int = 0,
    val kills: Map<EnemyId, Int> = emptyMap(),
    val seenEnemies: Set<EnemyId> = emptySet(),
    val seenRelics: Set<RelicId> = emptySet(),
    val parries: Int = 0,
    val dodges: Int = 0,
    val heavyStrikes: Int = 0,
    val bestFight: Int = 0,
    /** 1-based. */
    val bestZone: Int = 0,
    val bestScore: Int = 0,
    val bestTurn: Int = 0,
    /** Date and score of the best attempt at the latest daily run played. */
    val dailyDate: String = "",
    val dailyScore: Int = 0,
    /** Newest first. */
    val history: List<RunRecord> = emptyList(),
    val settings: Settings = Settings(),
    /** The guided fight has been opened, so the menu stops pushing it. */
    val tutorialSeen: Boolean = false,
    /** The opening story has been read. */
    val storySeen: Boolean = false,
    /** Who has been brought to the camp, what was bought there, and the Echoes left to spend. */
    val rescued: Set<Npc> = emptySet(),
    val bought: Set<CampItem> = emptySet(),
    /** Heroes set to start with their second dice. */
    val secondSets: Set<HeroId> = emptySet(),
    val echoes: Int = 0,
) {
    val totalKills: Int get() = kills.values.sum()

    fun isOpen(unlock: Unlock) = settings.unlockAll || unlock.current(this) >= unlock.target
    fun isOpen(hero: HeroId) = Unlock.entries.filter { it.hero == hero }.all { isOpen(it) }
    val maxLevel: Int get() = if (settings.unlockAll) Rules.MAX_LEVEL else unlockedLevel
    val lockedRelics: Set<RelicId>
        get() = Unlock.entries.filter { !isOpen(it) }.mapNotNull { it.relic }.toSet() +
            Camp.locked(this).mapNotNull { it.relic }
    val lockedDice: Set<DieType> get() = Camp.locked(this).mapNotNull { it.die }.toSet()
}

enum class Unlock(
    val requirement: String,
    val target: Int,
    val current: (Progress) -> Int,
    val hero: HeroId? = null,
    val relic: RelicId? = null,
) {
    ROGUE("Beat the first zone boss", 1, { it.kills[EnemyId.THORNBACK] ?: 0 }, hero = HeroId.ROGUE),
    BERSERKER("Defeat 15 enemies", 15, { it.totalKills }, hero = HeroId.BERSERKER),
    EMBERS("Defeat 5 enemies", 5, { it.totalKills }, relic = RelicId.EMBERS),
    TRICKSTER("Reach zone 2", 2, { it.bestZone }, relic = RelicId.TRICKSTER),
    RIPOSTE("Parry 5 times", 5, { it.parries }, relic = RelicId.RIPOSTE),
    ACROBAT("Dodge 10 times", 10, { it.dodges }, relic = RelicId.ACROBAT),
    CAPACITOR("Land 3 Heavy Strikes", 3, { it.heavyStrikes }, relic = RelicId.CAPACITOR),
    BLOOD_PACT("Defeat 30 enemies", 30, { it.totalKills }, relic = RelicId.BLOOD_PACT),
}

/** Pure bookkeeping: what a move in a run adds to the player's progress. */
object Tracker {
    const val HISTORY_LIMIT = 50

    /** Call after every accepted action. [steps] is the resolve log of an end of turn. */
    fun observe(
        progress: Progress, before: GameState, after: GameState,
        steps: List<ResolveStep> = emptyList(), now: Long = 0,
    ): Progress {
        val offered = after.rewards.filterIsInstance<Reward.NewRelic>().map { it.id }
        var p = progress.copy(
            seenEnemies = progress.seenEnemies + after.enemy.id,
            seenRelics = progress.seenRelics + after.relics + offered,
            bestFight = maxOf(progress.bestFight, after.fightIndex + 1),
            bestZone = maxOf(progress.bestZone, after.zone + 1),
            parries = progress.parries + steps.count { it.kind == StepKind.PARRY },
            dodges = progress.dodges + steps.count { it.kind == StepKind.DODGE },
            heavyStrikes = progress.heavyStrikes + steps.count { it.kind == StepKind.HEAVY_STRIKE },
            bestTurn = maxOf(progress.bestTurn, after.bestTurn),
        )
        Camp.rescue(before, after)?.let { p = p.copy(rescued = p.rescued + it) }
        // Only an end of turn can end a fight or a run.
        if (before.phase != Phase.DRAFTING || after.phase != Phase.RESOLVING) return p
        if (after.enemy.hp <= 0 && after.playerHp > 0) {
            val id = after.enemy.id
            p = p.copy(kills = p.kills + (id to (p.kills[id] ?: 0) + 1))
        }
        if (after.afterResolve != Phase.GAME_OVER) return p
        val won = after.victory
        // The win was recorded already; playing on only raises its score.
        if (after.endless) return amend(p, after)
        return record(p, after, if (won) RunOutcome.WON else RunOutcome.DIED, now).copy(
            wins = p.wins + if (won) 1 else 0,
            unlockedLevel = if (won) {
                maxOf(p.unlockedLevel, minOf(after.level + 1, Rules.MAX_LEVEL))
            } else {
                p.unlockedLevel
            },
        )
    }

    /** A run replaced by a new one counts if anything had happened in it. */
    fun abandon(progress: Progress, game: GameState, now: Long): Progress {
        val over = game.phase == Phase.GAME_OVER || game.afterResolve == Phase.GAME_OVER
        val untouched = game.zone == 0 && game.row == 0 && game.turn == 1
        return when {
            over || untouched -> progress
            game.endless -> amend(progress, game)
            else -> record(progress, game, RunOutcome.ABANDONED, now)
        }
    }

    private fun amend(p: Progress, game: GameState): Progress {
        val score = Score.of(game)
        val index = p.history.indexOfFirst { it.seed == game.seed && it.outcome == RunOutcome.WON }
        val history = p.history.mapIndexed { i, run ->
            if (i != index) run
            else run.copy(score = score, fight = game.fightIndex + 1, enemy = game.enemy.id, relics = game.relics)
        }
        val daily = game.daily.isNotEmpty() && game.daily == p.dailyDate
        return p.copy(
            history = history,
            bestScore = maxOf(p.bestScore, score),
            dailyScore = if (daily) maxOf(p.dailyScore, score) else p.dailyScore,
        )
    }

    private fun record(p: Progress, game: GameState, outcome: RunOutcome, now: Long): Progress {
        val score = Score.of(game)
        val run = RunRecord(
            now, game.seed, game.hero, game.level, outcome, game.fightIndex + 1, game.enemy.id, game.relics,
            score, game.daily,
        )
        val daily = game.daily.isNotEmpty() && (game.daily != p.dailyDate || score > p.dailyScore)
        return p.copy(
            runs = p.runs + 1,
            echoes = p.echoes + Camp.echoes(game),
            history = (listOf(run) + p.history).take(HISTORY_LIMIT),
            // Walking away from a run sets no record.
            bestScore = if (outcome == RunOutcome.ABANDONED) p.bestScore else maxOf(p.bestScore, score),
            dailyDate = if (daily) game.daily else p.dailyDate,
            dailyScore = if (daily) score else p.dailyScore,
        )
    }
}

private inline fun <reified E : Enum<E>> named(name: String): E? = enumValues<E>().find { it.name == name }

/** Progress <-> text. Unknown or missing entries fall back, so updates never wipe it. */
object ProgressCodec {
    fun encode(progress: Progress): String {
        val p = Properties()
        fun put(key: String, value: Any) {
            p.setProperty(key, value.toString())
        }
        with(progress) {
            put("level", unlockedLevel); put("runs", runs); put("wins", wins)
            put("kills", kills.entries.joinToString(",") { "${it.key}:${it.value}" })
            put("seenEnemies", seenEnemies.joinToString(",")); put("seenRelics", seenRelics.joinToString(","))
            put("parries", parries); put("dodges", dodges); put("heavy", heavyStrikes); put("best", bestFight); put("bestZone", bestZone)
            history.forEachIndexed { i, r ->
                put(
                    "run$i",
                    listOf(
                        r.endedAt, r.seed, r.hero, r.level, r.outcome, r.fight, r.enemy,
                        r.relics.joinToString(","), r.score, r.daily,
                    ).joinToString("|"),
                )
            }
            put("sound", settings.sound); put("haptics", settings.haptics); put("shake", settings.shake)
            put("fast", settings.fast); put("music", settings.music); put("chatter", settings.chatter)
            put("language", settings.language)
            put("bestScore", bestScore); put("bestTurn", bestTurn); put("dailyDate", dailyDate); put("dailyScore", dailyScore); put("unlockAll", settings.unlockAll); put("tutorialSeen", tutorialSeen); put("storySeen", storySeen); put("echoes", echoes)
            put("rescued", rescued.joinToString(",")); put("bought", bought.joinToString(",")); put("secondSets", secondSets.joinToString(","))
        }
        return StringWriter().also { p.store(it, null) }.toString()
    }

    fun decode(text: String): Progress {
        val p = Properties().apply { runCatching { load(StringReader(text)) } }
        fun int(k: String) = p.getProperty(k)?.toIntOrNull() ?: 0
        fun bool(k: String, fallback: Boolean) = p.getProperty(k)?.toBoolean() ?: fallback
        fun list(k: String) = p.getProperty(k).orEmpty().split(',').filter { it.isNotEmpty() }
        val history = (0 until Tracker.HISTORY_LIMIT).mapNotNull { i ->
            runCatching {
                val f = p.getProperty("run$i")!!.split('|')
                RunRecord(
                    f[0].toLong(), f[1], HeroId.valueOf(f[2]), f[3].toInt(), RunOutcome.valueOf(f[4]),
                    f[5].toInt(), EnemyId.valueOf(f[6]),
                    f[7].split(',').mapNotNull { named<RelicId>(it) }.toSet(),
                    f.getOrNull(8)?.toInt() ?: 0, f.getOrNull(9).orEmpty(),
                )
            }.getOrNull()
        }
        val defaults = Settings()
        return Progress(
            unlockedLevel = int("level"), runs = int("runs"), wins = int("wins"),
            kills = list("kills").mapNotNull {
                val id = named<EnemyId>(it.substringBefore(':')) ?: return@mapNotNull null
                id to (it.substringAfter(':').toIntOrNull() ?: 0)
            }.toMap(),
            seenEnemies = list("seenEnemies").mapNotNull { named<EnemyId>(it) }.toSet(),
            seenRelics = list("seenRelics").mapNotNull { named<RelicId>(it) }.toSet(),
            parries = int("parries"), dodges = int("dodges"), heavyStrikes = int("heavy"),
            bestScore = int("bestScore"), bestTurn = int("bestTurn"),
            dailyDate = p.getProperty("dailyDate").orEmpty(), dailyScore = int("dailyScore"),
            bestFight = int("best"), bestZone = int("bestZone"), history = history,
            tutorialSeen = bool("tutorialSeen", false),
            storySeen = bool("storySeen", false), echoes = int("echoes"),
            rescued = list("rescued").mapNotNull { named<Npc>(it) }.toSet(),
            bought = list("bought").mapNotNull { named<CampItem>(it) }.toSet(),
            secondSets = list("secondSets").mapNotNull { named<HeroId>(it) }.toSet(),
            settings = Settings(
                sound = bool("sound", defaults.sound), haptics = bool("haptics", defaults.haptics),
                shake = bool("shake", defaults.shake), fast = bool("fast", defaults.fast), music = bool("music", defaults.music),
                chatter = bool("chatter", defaults.chatter),
                language = p.getProperty("language") ?: defaults.language,
                unlockAll = bool("unlockAll", defaults.unlockAll),
            ),
        )
    }
}
