package io.github.arteltroyard.novaaudio.api

import io.github.arteltroyard.novaaudio.api.internal.ClientHolder
import io.github.arteltroyard.novaaudio.api.internal.Mixer
import java.util.UUID
import java.util.function.DoubleUnaryOperator

/**
 * Entry point of the Nova Audio API in a player's game, where a display's sound is made.
 *
 * Ask for the [mix] of a playing display every tick, then play each speaker's channel from its point:
 * ```
 * val mix = NovaAudioClient.mix(displayId, ear.x, ear.y, ear.z) { distance -> rangeGain(distance) }
 * ```
 * Works from any thread, and at any time: without speakers, or on a server without Nova Audio, the
 * answer is always [SpeakerMix.NO_SPEAKERS]. Changes on the server arrive within about a second.
 */
object NovaAudioClient {
    /**
     * Where the sound of [displayId] should come from, besides the screen. Empty when the display must
     * sound the way it does without Nova Audio.
     */
    @JvmStatic
    fun soundPoints(displayId: UUID): List<SoundPoint> = ClientHolder.points[displayId].orEmpty()

    /**
     * How loud the screen and the speakers of [displayId] are for a listener at [x], [y], [z] in the
     * world the player is in. Rear speakers stay out of it.
     *
     * [rangeGain] is the display's own Audio range rule: it turns a distance in blocks into a gain from
     * 0 (out of range) to 1. It is asked for each speaker, with the distance to that speaker.
     */
    @JvmStatic
    fun mix(displayId: UUID, x: Double, y: Double, z: Double, rangeGain: DoubleUnaryOperator): SpeakerMix =
        mix(displayId, x, y, z, SpeakerLayout.FRONT, rangeGain)

    /** The same with a choice of speakers: [layout] says whether the rear ones play too. */
    @JvmStatic
    fun mix(
        displayId: UUID, x: Double, y: Double, z: Double, layout: SpeakerLayout, rangeGain: DoubleUnaryOperator,
    ): SpeakerMix {
        val points = soundPoints(displayId)
        return Mixer.mix(
            if (layout == SpeakerLayout.SURROUND) points else points.filterNot { it.side.isRear },
            x, y, z, rangeGain,
        )
    }
}
