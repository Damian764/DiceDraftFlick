package com.dicedraft.flick.engine

import com.dicedraft.flick.config.EnemyConfig
import com.dicedraft.flick.config.MapConfig
import com.dicedraft.flick.model.*

/** Builds the run map. It depends only on the seed, so it is never saved. */
object MapGen {
    private val cache = HashMap<String, List<List<MapNode>>>()

    fun map(seed: String): List<List<MapNode>> =
        synchronized(cache) { cache.getOrPut(seed) { build(seed) } }

    private fun build(seed: String): List<List<MapNode>> {
        val rng = Rng(Seeds.mix(seed, -7))
        var fight = 0
        val rows = MapConfig.rows.mapIndexed { row, type ->
            val nodes = when (type) {
                RowType.START -> listOf(MapNode(row, 0, NodeKind.FIGHT, EnemyConfig.run[0].enemy))
                RowType.BOSS -> listOf(MapNode(row, 0, NodeKind.BOSS, EnemyConfig.run[fight].enemy))
                RowType.MIXED -> mixed(rng, row)
                RowType.CAMP -> rng.shuffled(listOf(NodeKind.REST, NodeKind.TRAIN, NodeKind.SHOP))
                    .take(2 + rng.nextInt(2))
                    // A camp shows the enemy waiting behind it.
                    .mapIndexed { col, kind -> MapNode(row, col, kind, EnemyConfig.run[fight].enemy) }
            }
            if (type != RowType.CAMP) fight++
            nodes
        }
        return rows.mapIndexed { row, nodes ->
            if (row == rows.lastIndex) return@mapIndexed nodes
            val links = connect(rng, nodes.size, rows[row + 1].size)
            nodes.map { node -> node.copy(next = links.filter { it.first == node.col }.map { it.second }) }
        }
    }

    private fun mixed(rng: Rng, row: Int): List<MapNode> {
        val size = 2 + rng.nextInt(2)
        // At least one plain fight per row.
        val kinds = listOf(NodeKind.FIGHT) + List(size - 1) {
            val roll = rng.nextInt(100)
            when {
                roll < MapConfig.ELITE_PERCENT -> NodeKind.ELITE
                roll < MapConfig.ELITE_PERCENT + MapConfig.TREASURE_PERCENT -> NodeKind.TREASURE
                else -> NodeKind.FIGHT
            }
        }
        val enemies = rng.shuffled(EnemyConfig.roaming)
        return rng.shuffled(kinds).mapIndexed { col, kind -> MapNode(row, col, kind, enemies[col]) }
    }

    /** Links two rows without crossing lines; every node gets a way in and a way out. */
    private fun connect(rng: Rng, from: Int, to: Int): List<Pair<Int, Int>> {
        var i = 0
        var j = 0
        val links = mutableListOf(0 to 0)
        while (i < from - 1 || j < to - 1) {
            val moves = buildList {
                if (i < from - 1) add(1 to 0)
                if (j < to - 1) add(0 to 1)
                if (i < from - 1 && j < to - 1) { add(1 to 1); add(1 to 1) }
            }
            val (di, dj) = rng.pick(moves)
            i += di
            j += dj
            links += i to j
        }
        return links
    }
}
