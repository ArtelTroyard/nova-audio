package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.BlockBox
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** The two blocks each player picked with the selection tool, like the ones for a new display. */
class SelectionManager {
    private class Selection(val first: BlockPoint, val second: BlockPoint?)

    private val selections = ConcurrentHashMap<UUID, Selection>()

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
    fun clear(playerId: UUID): Boolean = selections.remove(playerId) != null

    /** Every finished selection. */
    fun ready(): Map<UUID, BlockBox> =
        selections.keys.mapNotNull { id -> box(id)?.let { id to it } }.toMap()
}
