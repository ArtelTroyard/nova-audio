package io.github.arteltroyard.novaaudio.api

import kotlin.math.max
import kotlin.math.sqrt

/**
 * A box of whole blocks in one world, both corners included.
 *
 * @property world the dimension id, such as `minecraft:overworld`.
 */
data class BlockBox(
    val world: String,
    val minX: Int,
    val minY: Int,
    val minZ: Int,
    val maxX: Int,
    val maxY: Int,
    val maxZ: Int,
) {
    init {
        require(minX <= maxX && minY <= maxY && minZ <= maxZ) { "The box corners are the wrong way around." }
    }

    val sizeX: Int get() = maxX - minX + 1
    val sizeY: Int get() = maxY - minY + 1
    val sizeZ: Int get() = maxZ - minZ + 1
    val centerX: Double get() = (minX + maxX + 1) / 2.0
    val centerY: Double get() = (minY + maxY + 1) / 2.0
    val centerZ: Double get() = (minZ + maxZ + 1) / 2.0

    /** Whether the block at [x], [y], [z] in [world] is part of this box. */
    fun contains(world: String, x: Int, y: Int, z: Int): Boolean =
        world == this.world && x in minX..maxX && y in minY..maxY && z in minZ..maxZ

    /** Whether the two boxes share a block. */
    fun overlaps(other: BlockBox): Boolean =
        world == other.world && minX <= other.maxX && maxX >= other.minX &&
            minY <= other.maxY && maxY >= other.minY && minZ <= other.maxZ && maxZ >= other.minZ

    /** Blocks between the nearest faces of the two boxes; infinite across worlds. */
    fun distanceTo(other: BlockBox): Double {
        if (world != other.world) return Double.POSITIVE_INFINITY
        val x = gap(minX, maxX, other.minX, other.maxX)
        val y = gap(minY, maxY, other.minY, other.maxY)
        val z = gap(minZ, maxZ, other.minZ, other.maxZ)
        return sqrt(x * x + y * y + z * z)
    }

    private fun gap(minA: Int, maxA: Int, minB: Int, maxB: Int): Double =
        max(0.0, max(minB.toDouble() - maxA - 1, minA.toDouble() - maxB - 1))

    companion object {
        /** The box between two corner blocks, given in any order. */
        @JvmStatic
        fun between(world: String, x1: Int, y1: Int, z1: Int, x2: Int, y2: Int, z2: Int): BlockBox = BlockBox(
            world, minOf(x1, x2), minOf(y1, y2), minOf(z1, z2), maxOf(x1, x2), maxOf(y1, y2), maxOf(z1, z2),
        )
    }
}
