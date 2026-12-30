package io.github.arteltroyard.novaaudio.api.internal

import io.github.arteltroyard.novaaudio.api.SoundPoint
import io.github.arteltroyard.novaaudio.api.SpeakerLevel
import io.github.arteltroyard.novaaudio.api.SpeakerMix
import java.util.function.DoubleUnaryOperator
import kotlin.math.sqrt

/** The balance between a screen and its speakers. Not for other mods. */
object Mixer {
    /** The screen's gain next to a speaker at full gain. A first guess, still to be tuned by ear. */
    const val LOWERED_SCREEN = 0.5

    fun mix(points: List<SoundPoint>, x: Double, y: Double, z: Double, rangeGain: DoubleUnaryOperator): SpeakerMix {
        val inRange = points.mapNotNull { point ->
            val dx = point.x - x
            val dy = point.y - y
            val dz = point.z - z
            val gain = rangeGain.applyAsDouble(sqrt(dx * dx + dy * dy + dz * dz))
            if (gain > 0.0) SpeakerLevel(point, gain.coerceAtMost(1.0)) else null
        }
        if (inRange.isEmpty()) return SpeakerMix.NO_SPEAKERS
        // The loudest speaker decides, so the screen fades down smoothly on the way to the first one.
        // Rear speakers only play room sound, so next to one of those the screen stays as loud as it is.
        val near = inRange.filterNot { it.point.side.isRear }.maxOfOrNull { it.gain } ?: 0.0
        return SpeakerMix(1.0 - (1.0 - LOWERED_SCREEN) * near, near, inRange)
    }
}
