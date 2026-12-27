package com.dicedraft.flick.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.dicedraft.flick.model.SlotType

/** Where the dragged die is and where the slots are, all in root coordinates. */
class DragState {
    var dieId by mutableStateOf<Int?>(null)
        private set
    var position by mutableStateOf(Offset.Zero)
        private set
    val slotBounds = mutableStateMapOf<SlotType, Rect>()

    fun start(id: Int, at: Offset) {
        dieId = id
        position = at
    }

    fun move(delta: Offset) {
        position += delta
    }

    fun stop() {
        dieId = null
    }

    /** Magnetic target: the nearest slot whose enlarged bounds contain the point. */
    fun slotAt(point: Offset, magnet: Float): SlotType? =
        slotBounds.entries
            .filter { it.value.inflate(magnet).contains(point) }
            .minByOrNull { (it.value.center - point).getDistanceSquared() }
            ?.key

    /** For a flick: follow the throw a short way and take the first slot it reaches. */
    fun flickTarget(velocity: Offset, magnet: Float): SlotType? =
        (1..6).firstNotNullOfOrNull { slotAt(position + velocity * (it * 0.04f), magnet) }
}
