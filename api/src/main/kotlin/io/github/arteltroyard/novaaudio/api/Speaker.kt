package io.github.arteltroyard.novaaudio.api

import java.util.UUID

/**
 * One speaker. This is a snapshot: a change makes a new one, so read it again from [Speakers].
 *
 * @property ownerId the player who created it.
 * @property displayId the display it plays, or `null` when it was made before Nova Display was connected.
 * @property material the block the speaker was built from, such as `minecraft:gray_concrete`.
 */
data class Speaker(
    val id: UUID,
    val ownerId: UUID,
    val displayId: UUID?,
    val box: BlockBox,
    val side: SpeakerSide,
    val channel: SpeakerChannel,
    val material: String,
)

/**
 * A place a display's sound comes from: the middle of a speaker, and the channel it plays.
 *
 * @property side the place of the speaker around its display.
 * @property box the speaker's own blocks. The point is inside them, so a check for walls between the
 * listener and the point must skip these.
 */
data class SoundPoint(
    val speakerId: UUID,
    val box: BlockBox,
    val channel: SpeakerChannel,
    val side: SpeakerSide = sideOf(channel),
) {
    val x: Double get() = box.centerX
    val y: Double get() = box.centerY
    val z: Double get() = box.centerZ

    private companion object {
        /** Nova Audio 1.0.0-beta.1 servers don't send the side. */
        fun sideOf(channel: SpeakerChannel): SpeakerSide = when (channel) {
            SpeakerChannel.LEFT, SpeakerChannel.BOTH -> SpeakerSide.LEFT
            SpeakerChannel.RIGHT -> SpeakerSide.RIGHT
            SpeakerChannel.REAR_LEFT -> SpeakerSide.REAR_LEFT
            SpeakerChannel.REAR_RIGHT -> SpeakerSide.REAR_RIGHT
        }
    }
}
