package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.BlockBox
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** The two blocks each player picked with the selection tool, like the ones for a new display. */
class SelectionManager {
    private class Selection(val first: BlockPoint, val second: BlockPoint?)

    private class Highlight(val boxes: List<BlockBox>, val until: Long)

    private val selections = ConcurrentHashMap<UUID, Selection>()
    private val highlights = ConcurrentHashMap<UUID, Highlight>()

    fun setFirst(playerId: UUID, point: BlockPoint): Message {
        selections[playerId] = Selection(point, null)
        return Message.FIRST_POINT
    }

    fun setSecond(playerId: UUID, point: BlockPoint): Message {
        val first = selections[playerId]?.first?.takeIf { it.world == point.world } ?: return Message.NO_SELECTION
        selections[playerId] = Selection(first, point)
        return Message.SECOND_POINT
    }

    /** Both picked blocks as a box, or `null` while one is missing. */
    fun box(playerId: UUID): BlockBox? {
        val selection = selections[playerId] ?: return null
        val a = selection.first
        val b = selection.second ?: return null
        return BlockBox.between(a.world, a.x, a.y, a.z, b.x, b.y, b.z)
    }

    /** Returns `true` when there was something to clear. */
    fun clear(playerId: UUID): Boolean {
        highlights.remove(playerId)
        return selections.remove(playerId) != null
    }

    /** Outlines [boxes], the displays a new speaker can go to, for a few seconds. */
    fun highlight(playerId: UUID, boxes: List<BlockBox>) {
        highlights[playerId] = Highlight(boxes, System.nanoTime() + HIGHLIGHT_NANOS)
    }

    /** What to outline for each player besides their selection. */
    fun highlighted(): Map<UUID, List<BlockBox>> {
        val now = System.nanoTime()
        highlights.values.removeIf { it.until - now < 0 }
        return highlights.mapValues { it.value.boxes }
    }

    /** Every finished selection. */
    fun ready(): Map<UUID, BlockBox> =
        selections.keys.mapNotNull { id -> box(id)?.let { id to it } }.toMap()

    private companion object {
        const val HIGHLIGHT_NANOS = 8_000_000_000L
    }
}
