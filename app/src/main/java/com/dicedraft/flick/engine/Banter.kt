package com.dicedraft.flick.engine

import com.dicedraft.flick.model.*

/**
 * Knucklebones: the best gambler the dungeon ever saw, now a die. He remembers how the last
 * run ended. [pick] is any number; it chooses among the lines so tests can pin it down.
 */
object Banter {

    enum class Moment { PAID, GREEDY, BITTEN, BIG_HIT, PARRY, KILL, LOW_HP, ELITE, ZONE2, ZONE3 }

    private val lines = mapOf(
        Moment.PAID to listOf(
            "There's my luck.", "See? Perfectly safe. This time.", "Put it somewhere nasty.",
            "Another? No pressure.", "I still have it. Had it. Whatever.",
        ),
        Moment.GREEDY to listOf(
            "Oh, you're my kind of fool.", "I'm getting hungry in here...", "Skulls are piling up. Again?",
            "This is how I lost my body.", "Bigger numbers. Bigger teeth.",
        ),
        Moment.BITTEN to listOf(
            "CHOMP. Sorry. Reflex.", "House wins. I'm the house.", "You knew the odds.",
            "Delicious. I mean: tragic.", "That one was on you.",
        ),
        Moment.BIG_HIT to listOf(
            "NOW we're gambling!", "Did you see its face?", "I felt that from in here.", "Save some for the Drake.",
        ),
        Moment.PARRY to listOf("Exact change. Lovely.", "Right on the number!", "Counted it out. I approve."),
        Moment.KILL to listOf(
            "Next.", "He owed me money anyway.", "Check his pockets.", "Clean table.",
        ),
        Moment.LOW_HP to listOf(
            "You look terrible. Guard something.", "Long odds. I've seen longer.", "Don't you dare die holding me.",
        ),
        Moment.ELITE to listOf("Big one. Bigger purse.", "This one cheats. Watch it."),
        Moment.ZONE2 to listOf("The crypt. Mind your fingers, the cold takes them."),
        Moment.ZONE3 to listOf("I can smell him. The Drake has my hands. All ten."),
    )

    private val bosses = mapOf(
        EnemyId.THORNBACK to "The Golem. His roots remember what you did last. Don't repeat yourself.",
        EnemyId.WARDEN to "The Warden confiscated my loaded dice. Watch yours, every other turn.",
        EnemyId.DRAKE to "That's him. He swallowed the rest of me. Don't crowd your slots, they burn.",
    )

    fun line(moment: Moment, pick: Int): String {
        val set = lines.getValue(moment)
        return tr(set[Math.floorMod(pick, set.size)])
    }

    fun boss(id: EnemyId): String? = bosses[id]?.let { tr(it) }

    private val MILESTONES = setOf(10, 25, 50, 100)

    /** The first thing he says in a run, shaped by how the last one went. */
    fun greeting(progress: Progress, game: GameState): String {
        val last = progress.history.firstOrNull()
        return when {
            game.daily.isNotEmpty() -> tr("Daily table. Everyone gets the same cards. Well, dice.")
            last == null ->
                tr("Psst. I'm Knucklebones. Flick my die: numbers join your hand. The skull bites.")
            progress.runs + 1 in MILESTONES -> tr("Loop %s. You won't remember them all. I do.", progress.runs + 1)
            last.outcome == RunOutcome.WON -> tr("You again, champion? Let's make it interesting.")
            last.outcome == RunOutcome.ABANDONED -> tr("Walked away from the last table, did we?")
            last.enemy == EnemyId.THORNBACK -> tr("Back already? The Golem sends his regards.")
            last.enemy == EnemyId.WARDEN -> tr("The Warden got you. He gets everyone once.")
            last.enemy == EnemyId.DRAKE -> tr("So close last time. I could taste my own thumbs.")
            last.fight <= 3 -> tr("That was quick. New rule: try not dying.")
            else -> tr("Dead, and then not. Welcome to my world.")
        }
    }

    /** His verdict when the run ends. */
    fun farewell(game: GameState): String = when {
        game.victory -> tr("You did it. I'm owed a body. We'll discuss it next run.")
        game.bites >= 4 -> tr("For the record, I only bit you because you kept asking.")
        game.throws == 0 -> tr("You never once threw me. And look how that went.")
        game.enemy.hp * 4 <= game.enemy.maxHp -> tr("One more throw would have done it. Probably.")
        else -> tr("Again. The odds owe you one.")
    }
}
