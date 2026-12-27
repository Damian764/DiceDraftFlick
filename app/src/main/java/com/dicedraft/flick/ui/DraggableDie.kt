package com.dicedraft.flick.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.dicedraft.flick.model.Die

/**
 * A die that can be tapped or dragged. While dragged it stays in place but
 * invisible (so the gesture survives) and a copy follows the finger.
 */
@Composable
fun DraggableDie(
    die: Die,
    size: Dp,
    drag: DragState,
    enabled: Boolean,
    selected: Boolean,
    onTap: () -> Unit,
    onDrop: (velocity: Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val tap by rememberUpdatedState(onTap)
    val drop by rememberUpdatedState(onDrop)

    Box(
        modifier
            .onGloballyPositioned { coordinates = it }
            .alpha(if (drag.dieId == die.id) 0f else 1f)
            .semantics { contentDescription = "${die.type.name.lowercase()} die showing ${die.value}" }
            .pointerInput(die.id, enabled) {
                if (enabled) detectTapGestures(onTap = { tap() })
            }
            .pointerInput(die.id, enabled) {
                if (!enabled) return@pointerInput
                val tracker = VelocityTracker()
                detectDragGestures(
                    onDragStart = { local ->
                        tracker.resetTracking()
                        coordinates?.let { drag.start(die.id, it.localToRoot(local)) }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        tracker.addPointerInputChange(change)
                        drag.move(amount)
                    },
                    onDragEnd = {
                        val v = tracker.calculateVelocity()
                        drop(Offset(v.x, v.y))
                        drag.stop()
                    },
                    onDragCancel = { drag.stop() },
                )
            },
    ) {
        DieFace(die, size, selected = selected)
    }
}
