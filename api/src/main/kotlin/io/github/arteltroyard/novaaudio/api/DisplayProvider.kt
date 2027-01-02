package io.github.arteltroyard.novaaudio.api

import java.util.UUID

/**
 * What Nova Audio needs to know about displays. Nova Display implements this, so the rules about
 * displays stay in one place. Called on the server thread.
 */
interface DisplayProvider {
    /** The display with [id], or `null`. */
    fun byId(id: UUID): DisplayInfo?

    /**
     * Every display on the server. Nova Audio uses it to find the ones in range of a new speaker. An older
     * Nova Display answers with none, so players then have to look at the display.
     */
    fun all(): List<DisplayInfo> = emptyList()

    /** The display that [token], a name or an id, stands for in `/display` commands, or `null`. */
    fun byToken(token: String): DisplayInfo?

    /** The display that covers the block at [x], [y], [z] in [world], or `null`. */
    fun atBlock(world: String, x: Int, y: Int, z: Int): DisplayInfo?

    /**
     * Whether [playerId] may change what everyone hears from [displayId] right now: the rule for a
     * display's Audio range, including staff rights, locks, broadcasts, watch parties and lockouts.
     */
    fun mayEditAudio(playerId: UUID, displayId: UUID): Boolean

    /** Whether [playerId] is staff, so may change displays of other players. */
    fun isStaff(playerId: UUID): Boolean

    /** Whether [playerId] may name a display by [byToken] instead of looking at it. */
    fun mayUseRemote(playerId: UUID): Boolean

    /** Whether displays can be built from [blockId], such as `minecraft:black_concrete`. */
    fun isDisplayMaterial(blockId: String): Boolean
}
