package com.dicedraft.flick.engine

import com.dicedraft.flick.config.EventId
import com.dicedraft.flick.model.*

/** People met in the dungeon who can be brought back to the camp. */
enum class Npc(val event: EventId, val title: String, val line: String) {
    SMITH(EventId.SMITH, "Wandering Smith", "Steel remembers, even when you do not. Bring me Echoes."),
    GAMBLER(EventId.GAMBLER, "The Gambler", "Same day, new odds. Care to buy some luck?"),
    COLLECTOR(EventId.COLLECTOR, "Dice Collector", "I have dice nobody has rolled yet. Not in this loop."),
}

/** What the camp sells. Buying one puts it into every later run. */
enum class CampItem(val npc: Npc, val price: Int, val relic: RelicId? = null, val die: DieType? = null, val set: HeroId? = null) {
    TEMPERED_STEEL(Npc.SMITH, 20, relic = RelicId.TEMPERED_STEEL),
    ANVIL_WARD(Npc.SMITH, 15, relic = RelicId.ANVIL_WARD),
    LUCKY_COIN(Npc.GAMBLER, 15, relic = RelicId.LUCKY_COIN),
    RABBIT_FOOT(Npc.GAMBLER, 20, relic = RelicId.RABBIT_FOOT),
    BLADE_DIE(Npc.COLLECTOR, 25, die = DieType.BLADE),
    HEART_DIE(Npc.COLLECTOR, 25, die = DieType.HEART),
    KNIGHT_SET(Npc.COLLECTOR, 30, set = HeroId.KNIGHT),
    ROGUE_SET(Npc.COLLECTOR, 30, set = HeroId.ROGUE),
    BERSERKER_SET(Npc.COLLECTOR, 30, set = HeroId.BERSERKER),
}

object Camp {
    /** Echoes are what a run leaves behind when time turns back. */
    fun echoes(game: GameState): Int = game.kills + game.zone * 5 + if (game.victory) 10 else 0

    /** Whoever this step brought home: taking any offer counts, walking past does not. */
    fun rescue(before: GameState, after: GameState): Npc? {
        if (before.phase != Phase.EVENT || before.eventResult != null || after.eventResult == null) return null
        val took = before.gold != after.gold || before.playerHp != after.playerHp ||
            before.playerMaxHp != after.playerMaxHp || before.dice != after.dice ||
            before.relics != after.relics || before.upgradedRelics != after.upgradedRelics
        return Npc.entries.find { it.event == before.event }?.takeIf { took }
    }

    fun isRescued(progress: Progress, npc: Npc) = progress.settings.unlockAll || npc in progress.rescued

    fun owns(progress: Progress, item: CampItem) = progress.settings.unlockAll || item in progress.bought

    fun locked(progress: Progress): List<CampItem> = CampItem.entries.filter { !owns(progress, it) }

    fun canBuy(progress: Progress, item: CampItem) =
        isRescued(progress, item.npc) && !owns(progress, item) && progress.echoes >= item.price

    fun usesSecond(progress: Progress, hero: HeroId) =
        hero in progress.secondSets && CampItem.entries.any { it.set == hero && owns(progress, it) }

    /** Swaps a hero between their two starting sets, once the second is owned. */
    fun swap(progress: Progress, item: CampItem): Progress {
        val hero = item.set ?: return progress
        if (!owns(progress, item)) return progress
        return progress.copy(
            secondSets = if (hero in progress.secondSets) progress.secondSets - hero else progress.secondSets + hero,
        )
    }

    fun buy(progress: Progress, item: CampItem): Progress =
        if (canBuy(progress, item)) progress.copy(
            bought = progress.bought + item, echoes = progress.echoes - item.price,
            secondSets = item.set?.let { progress.secondSets + it } ?: progress.secondSets,
        )
        else progress
}
