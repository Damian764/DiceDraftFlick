package com.dicedraft.flick.engine

import com.dicedraft.flick.model.GameState

/** One number for a run, so there is always something to beat. */
object Score {
    data class Line(val label: String, val points: Int)

    fun lines(s: GameState): List<Line> = buildList {
        add(Line("Enemies defeated x100", s.kills * 100))
        add(Line("Zones cleared x500", (s.zone + if (s.victory) 1 else 0) * 500))
        add(Line("Damage dealt", s.damageDealt))
        add(Line("Best turn x10", s.bestTurn * 10))
        add(Line("Gold held", s.gold))
        add(Line("Bones risked x15", s.throws * 15))
        if (s.victory) add(Line("Victory and HP left", 2000 + s.playerHp * 20))
        if (s.endless) add(Line("Dungeon cleared", 2000))
        val base = sumOf { it.points }
        if (s.level > 0) add(Line("Level ${s.level} bonus", base * s.level / 4))
    }

    fun of(s: GameState): Int = lines(s).sumOf { it.points }
}
