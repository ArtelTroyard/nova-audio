package io.github.arteltroyard.novaaudio.api

import io.github.arteltroyard.novaaudio.api.internal.ClientHolder
import java.util.UUID
import java.util.function.DoubleUnaryOperator
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Each case is a row of the "What players hear" table in the speaker design. */
class SpeakerMixTest {
    private val display = UUID.randomUUID()
    private val left = point(0, SpeakerChannel.LEFT)
    private val right = point(20, SpeakerChannel.RIGHT)

    /** Full up to 5 blocks, silent from 10 on. */
    private val range = DoubleUnaryOperator { ((10 - it) / 5).coerceIn(0.0, 1.0) }

    @AfterTest
    fun forget() {
        ClientHolder.points = emptyMap()
    }

    private fun point(x: Int, channel: SpeakerChannel) =
        SoundPoint(UUID.randomUUID(), BlockBox("w", x, 64, 0, x, 65, 0), channel)

    private fun mixAt(x: Double) = NovaAudioClient.mix(display, x, 65.0, 0.5, range)

    @Test
    fun `a display without speakers sounds as it always did`() {
        assertEquals(SpeakerMix(1.0, 0.0, emptyList()), mixAt(0.5))
        assertEquals(0.0, mixAt(0.5).loudestSpeaker)
    }

    @Test
    fun `far from the speakers only the screen plays`() {
        ClientHolder.points = mapOf(display to listOf(left, right))
        assertEquals(SpeakerMix.NO_SPEAKERS, mixAt(60.0))
        assertEquals(SpeakerMix.NO_SPEAKERS, mixAt(10.5))
    }

    @Test
    fun `next to a speaker the screen is lowered and mono`() {
        ClientHolder.points = mapOf(display to listOf(left, right))
        assertEquals(SpeakerMix(0.5, 1.0, listOf(SpeakerLevel(left, 1.0))), mixAt(0.5))
        assertEquals(SpeakerMix(0.5, 1.0, listOf(SpeakerLevel(right, 1.0))), mixAt(20.5))
    }

    @Test
    fun `the screen fades down on the way to a speaker`() {
        ClientHolder.points = mapOf(display to listOf(left, right))
        val mix = mixAt(8.0)
        assertEquals(listOf(SpeakerLevel(left, 0.5)), mix.speakers)
        assertEquals(0.75, mix.screenGain)
        assertEquals(0.5, mix.screenMono)
        assertEquals(0.5, mix.loudestSpeaker)
    }

    @Test
    fun `rear speakers only play in the surround layout and leave the screen alone`() {
        val rear = point(20, SpeakerChannel.REAR_RIGHT)
        ClientHolder.points = mapOf(display to listOf(left, rear))
        assertEquals(SpeakerMix.NO_SPEAKERS, mixAt(20.5))
        assertEquals(
            SpeakerMix(1.0, 0.0, listOf(SpeakerLevel(rear, 1.0))),
            NovaAudioClient.mix(display, 20.5, 65.0, 0.5, SpeakerLayout.SURROUND, range),
        )
        assertEquals(mixAt(0.5), NovaAudioClient.mix(display, 0.5, 65.0, 0.5, SpeakerLayout.SURROUND, range))
    }

    @Test
    fun `a range rule can't make a speaker louder than full or break the mix`() {
        ClientHolder.points = mapOf(display to listOf(left, right))
        assertEquals(1.0, NovaAudioClient.mix(display, 0.5, 65.0, 0.5) { 7.0 }.loudestSpeaker)
        assertEquals(SpeakerMix.NO_SPEAKERS, NovaAudioClient.mix(display, 0.5, 65.0, 0.5) { Double.NaN })
        assertEquals(SpeakerMix.NO_SPEAKERS, NovaAudioClient.mix(display, 0.5, 65.0, 0.5) { -1.0 })
    }
}
