package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.BlockBox
import io.github.arteltroyard.novaaudio.api.SpeakerSide

/** The shape of a speaker: a stack of two blocks. */
object SpeakerRules {
    const val HEIGHT = 2

    fun hasSpeakerShape(box: BlockBox): Boolean = box.sizeX == 1 && box.sizeZ == 1 && box.sizeY == HEIGHT
}

/** The word for this place in `/audio` commands, such as `rear-left`. */
val SpeakerSide.word: String get() = name.lowercase().replace('_', '-')

/** Every block of the box. Only call this on a box with a known, small size. */
fun BlockBox.points(): List<BlockPoint> =
    (minX..maxX).flatMap { x -> (minY..maxY).flatMap { y -> (minZ..maxZ).map { z -> BlockPoint(world, x, y, z) } } }
