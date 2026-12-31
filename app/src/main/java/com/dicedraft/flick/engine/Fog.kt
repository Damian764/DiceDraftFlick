package com.dicedraft.flick.engine

import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.model.*

/** Fog of war: the map is only lit a few floors ahead. */
object Fog {
    /** How many floors above the hero can be made out. */
    fun sight(state: GameState): Int = Rules.MAP_SIGHT + Combat.relic(state, RelicId.LANTERN)

    /** Floors left behind stay known, and the boss always looms at the top. */
    fun visible(state: GameState, node: MapNode): Boolean {
        if (node.kind == NodeKind.BOSS || node.row <= state.row + sight(state)) return true
        if (RelicId.TREASURE_MAP !in state.relics) return false
        return when (node.kind) {
            NodeKind.SHOP, NodeKind.TREASURE -> true
            NodeKind.FORGE, NodeKind.REST -> RelicId.TREASURE_MAP in state.upgradedRelics
            else -> false
        }
    }
}
