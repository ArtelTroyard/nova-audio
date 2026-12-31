package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.BlockBox
import java.util.UUID

/** Where the particles go that outline a selection, and the displays its speaker can go to. */
object SelectionOutline {
    const val PARTICLE_SIZE = 0.5f
    private const val MIN_STEPS = 4
    private const val MAX_STEPS = 32

    /** Calls [outline] for every player with something to see, and each box that they see. */
    fun forEach(selections: SelectionManager, outline: (UUID, BlockBox) -> Unit) {
        selections.ready().forEach { (playerId, box) -> if (SpeakerRules.hasSpeakerShape(box)) outline(playerId, box) }
        selections.highlighted().forEach { (playerId, boxes) -> boxes.forEach { outline(playerId, it) } }
    }

    /** Calls [point] for places along every edge of [box]. */
    fun along(box: BlockBox, point: (Double, Double, Double) -> Unit) {
        val xs = listOf(box.minX.toDouble(), box.maxX + 1.0)
        val ys = listOf(box.minY.toDouble(), box.maxY + 1.0)
        val zs = listOf(box.minZ.toDouble(), box.maxZ + 1.0)
        fun along(ends: List<Double>): List<Double> {
            val length = ends[1] - ends[0]
            val steps = (length * 2).toInt().coerceIn(MIN_STEPS, MAX_STEPS)
            return (0..steps).map { ends[0] + length * it / steps }
        }
        for (x in along(xs)) for (y in ys) for (z in zs) point(x, y, z)
        for (x in xs) for (y in along(ys)) for (z in zs) point(x, y, z)
        for (x in xs) for (y in ys) for (z in along(zs)) point(x, y, z)
    }
}
