package io.github.arteltroyard.novaaudio.api

import java.util.UUID
import java.util.function.Consumer

/** The speakers on this server. Lists are snapshots. */
interface Speakers {
    /** Every speaker. */
    fun all(): List<Speaker>

    /** The speaker with [id], or `null`. */
    fun byId(id: UUID): Speaker?

    /** The speakers that belong to [displayId], also while they are silent. */
    fun ofDisplay(displayId: UUID): List<Speaker>

    /** The speaker that covers the block at [x], [y], [z] in [world], or `null`. */
    fun atBlock(world: String, x: Int, y: Int, z: Int): Speaker?

    /**
     * Where the sound of [displayId] should come from, besides the screen. Empty when the display has
     * no speakers, is in a Sync Group or doesn't exist: it must then sound the way it does without
     * Nova Audio.
     */
    fun soundPoints(displayId: UUID): List<SoundPoint>

    /**
     * Changes what a speaker plays, for [playerId]. Checks that player's permissions, so a menu can
     * pass a request on as it is. The player must be online.
     */
    fun setChannel(playerId: UUID, speakerId: UUID, channel: SpeakerChannel): ChangeResult

    /** Calls [listener] after every change. Close the returned handle to stop. */
    fun onChange(listener: Consumer<SpeakerChange>): AutoCloseable
}

/** The answer to a change request. */
enum class ChangeResult {
    OK,

    /** The speaker or the player isn't there. */
    NOT_FOUND,

    /** The player may not do this. */
    NOT_ALLOWED,
}

/** Something that happened to a speaker. [speaker] is its new state, or its last one when it was removed. */
data class SpeakerChange(val type: Type, val speaker: Speaker) {
    enum class Type { CREATED, CHANGED, REMOVED }
}
