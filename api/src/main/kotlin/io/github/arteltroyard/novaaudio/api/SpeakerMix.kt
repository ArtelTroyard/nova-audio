package io.github.arteltroyard.novaaudio.api

/**
 * How a screen and its speakers share a display's sound for one listener. These gains come on top of
 * the player's volume and of anything the display does with a position, such as walls or echo.
 *
 * Don't use a mix for sound without a place in the world, such as picture-in-picture or fullscreen.
 *
 * @property screenGain what to multiply the screen's normal loudness by: 1 when no speaker is in range,
 * lower the closer the listener is to one.
 * @property screenMono how far to blend the screen's left and right channels into one, from 0 (normal
 * stereo) to 1 (both channels the same).
 * @property speakers every speaker in range.
 */
data class SpeakerMix(
    val screenGain: Double,
    val screenMono: Double,
    val speakers: List<SpeakerLevel>,
) {
    /**
     * The gain of the loudest speaker, or 0. With 3D audio off there are no positions, so play the
     * normal stereo sound at this gain or the screen's own range gain, whichever is higher.
     */
    val loudestSpeaker: Double get() = speakers.maxOfOrNull { it.gain } ?: 0.0

    companion object {
        /** The display sounds the way it does without Nova Audio. */
        @JvmField
        val NO_SPEAKERS = SpeakerMix(1.0, 0.0, emptyList())
    }
}

/** One speaker in range, and its gain: above 0, up to 1. */
data class SpeakerLevel(val point: SoundPoint, val gain: Double)
