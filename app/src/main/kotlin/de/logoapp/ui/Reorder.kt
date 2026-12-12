package de.logoapp.ui

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reordering tiles of a lazy grid by holding one and dragging it: while the finger moves, the
 * tile under it makes room, and [onDrop] receives the new order when the finger is lifted.
 * Only the ids in [order] take part; other grid items (headings, other tiles) stay put.
 */
internal class GridReorder(
    private val grid: LazyGridState,
    private val order: SnapshotStateList<String>,
    private val scope: CoroutineScope,
    private val onDrop: (List<String>) -> Unit,
) {
    /** The id being dragged, or null. */
    var dragged by mutableStateOf<String?>(null)
        private set

    /** Finger position, in the grid's viewport coordinates. */
    private var pointer by mutableStateOf(Offset.Zero)

    /** Where in the tile the finger took hold. */
    private var grab = Offset.Zero

    private fun info(id: Any): LazyGridItemInfo? = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }

    fun start(id: String, inTile: Offset) {
        val info = info(id) ?: return
        dragged = id
        grab = inTile
        pointer = info.offset.toOffset() + inTile
    }

    fun drag(by: Offset) {
        pointer += by
        follow()
    }

    fun end() {
        if (dragged == null) return
        dragged = null
        onDrop(order.toList())
    }

    /** Moves the dragged id to the place of the tile under the finger. */
    fun follow() {
        val id = dragged ?: return
        val target = grid.layoutInfo.visibleItemsInfo.firstOrNull { info ->
            info.key in order && info.key != id &&
                pointer.x >= info.offset.x && pointer.x < info.offset.x + info.size.width &&
                pointer.y >= info.offset.y && pointer.y < info.offset.y + info.size.height
        } ?: return
        val to = order.indexOf(target.key as String)
        // The grid keeps its first visible item in place; without this it would jump when
        // that item is moved.
        val first = grid.firstVisibleItemIndex
        val firstOffset = grid.firstVisibleItemScrollOffset
        order.remove(id)
        order.add(to, id)
        scope.launch { grid.scrollToItem(first, firstOffset) }
    }

    /** Scroll speed while the finger rests near the top or bottom edge (pixels per frame). */
    fun edgeSpeed(edge: Float): Float {
        if (dragged == null) return 0f
        val height = grid.layoutInfo.viewportSize.height
        return when {
            pointer.y < edge -> -(edge - pointer.y) / 4
            pointer.y > height - edge -> (pointer.y - (height - edge)) / 4
            else -> 0f
        }
    }

    /**
     * Lifts the dragged tile above the others and keeps it under the finger. The modifier chain
     * keeps the same shape whether or not the tile is dragged: a changed chain would restart the
     * gesture detection in the middle of the drag.
     */
    fun Modifier.dragged(id: String): Modifier =
        zIndex(if (id == dragged) 1f else 0f).graphicsLayer {
            if (id != dragged) {
                translationX = 0f
                translationY = 0f
                scaleX = 1f
                scaleY = 1f
                return@graphicsLayer
            }
            val at = info(id)?.offset?.toOffset() ?: Offset.Zero
            val shift = pointer - grab - at
            translationX = shift.x
            translationY = shift.y
            scaleX = 1.06f
            scaleY = 1.06f
        }

    /** Hold, then drag. */
    fun Modifier.reorderable(id: String): Modifier = pointerInput(id) {
        detectDragGesturesAfterLongPress(
            onDragStart = { start(id, it) },
            onDrag = { change, amount ->
                change.consume()
                drag(amount)
            },
            onDragEnd = { end() },
            onDragCancel = { end() },
        )
    }
}

@Composable
internal fun rememberGridReorder(
    grid: LazyGridState,
    order: SnapshotStateList<String>,
    onDrop: (List<String>) -> Unit,
): GridReorder {
    val scope = rememberCoroutineScope()
    val reorder = remember(grid, order) { GridReorder(grid, order, scope, onDrop) }
    // Scroll on while the finger rests near the edge, so the whole list can be reached.
    LaunchedEffect(reorder.dragged) {
        if (reorder.dragged == null) return@LaunchedEffect
        while (true) {
            val speed = reorder.edgeSpeed(EDGE_PX)
            if (speed != 0f) {
                grid.scrollBy(speed)
                reorder.follow()
            }
            delay(16)
        }
    }
    return reorder
}

private const val EDGE_PX = 160f
