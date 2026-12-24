package io.github.arteltroyard.novaaudio.api

import java.util.UUID

/** Which side of its display a speaker belongs to, seen by someone facing the screen. */
enum class SpeakerSide {
    LEFT,
    RIGHT;

    /** The channel a new speaker on this side plays. */
    val defaultChannel: SpeakerChannel get() = if (this == LEFT) SpeakerChannel.LEFT else SpeakerChannel.RIGHT
}

/** Which part of the display's stereo sound a speaker plays. */
enum class SpeakerChannel { LEFT, RIGHT, BOTH }

/**
 * One speaker. This is a snapshot: a change makes a new one, so read it again from [Speakers].
 *
 * @property ownerId the player who created it.
 * @property displayId the display it plays, or `null` when it was made before Nova Display was connected.
 * @property material the block the speaker was built from, such as `minecraft:black_wool`.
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

/** A place a display's sound comes from: the middle of a speaker, and the channel it plays. */
data class SoundPoint(
    val speakerId: UUID,
    val x: Double,
    val y: Double,
    val z: Double,
    val channel: SpeakerChannel,
)
