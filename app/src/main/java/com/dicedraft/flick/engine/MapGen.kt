package com.dicedraft.flick.engine

import com.dicedraft.flick.config.MapConfig
import com.dicedraft.flick.config.ZoneConfig
import com.dicedraft.flick.config.ZoneDef
import com.dicedraft.flick.model.*

/** Builds the run map. It depends only on the seed, so it is never saved. */
object MapGen {
    private val cache = HashMap<String, List<List<MapNode>>>()

    fun map(seed: String, zone: Int): List<List<MapNode>> =
        synchronized(cache) { cache.getOrPut("$seed/$zone") { build(seed, zone) } }

    private fun build(seed: String, zone: Int): List<List<MapNode>> {
        val rng = Rng(Seeds.mix(seed, -7 - zone * 100))
        val def = ZoneConfig.all[zone]
        val rows = MapConfig.rows.mapIndexed { row, type ->
            when (type) {
                RowType.START -> listOf(MapNode(row, 0, NodeKind.FIGHT, def.enemies.first()))
                RowType.BOSS -> listOf(MapNode(row, 0, NodeKind.BOSS, def.boss))
                RowType.MIXED -> mixed(rng, row, def)
                RowType.CAMP -> rng.shuffled(listOf(NodeKind.REST, NodeKind.TRAIN, NodeKind.SHOP, NodeKind.FORGE))
                    .take(2 + rng.nextInt(2))
                    .mapIndexed { col, kind -> MapNode(row, col, kind, def.boss) }
            }
        }
        return rows.mapIndexed { row, nodes ->
            if (row == rows.lastIndex) return@mapIndexed nodes
            val links = connect(rng, nodes.size, rows[row + 1].size)
            nodes.map { node -> node.copy(next = links.filter { it.first == node.col }.map { it.second }) }
        }
    }

    private fun mixed(rng: Rng, row: Int, zone: ZoneDef): List<MapNode> {
        val size = 2 + rng.nextInt(2)
        // At least one plain fight per row.
        val kinds = listOf(NodeKind.FIGHT) + List(size - 1) {
            val roll = rng.nextInt(100)
            val elite = MapConfig.ELITE_PERCENT
            val treasure = elite + MapConfig.TREASURE_PERCENT
            when {
                // No elites on the first steps.
                roll < elite -> if (row > 1) NodeKind.ELITE else NodeKind.FIGHT
                roll < treasure -> NodeKind.TREASURE
                roll < treasure + MapConfig.SHOP_PERCENT -> NodeKind.SHOP
                roll < treasure + MapConfig.SHOP_PERCENT + MapConfig.EVENT_PERCENT -> NodeKind.EVENT
                else -> NodeKind.FIGHT
            }
        }
        val enemies = rng.shuffled(zone.enemies)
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
