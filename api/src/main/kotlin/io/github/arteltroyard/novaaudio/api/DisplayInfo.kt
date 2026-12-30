package io.github.arteltroyard.novaaudio.api

import java.util.UUID

/**
 * A display as Nova Audio sees it.
 *
 * @property name the display's short name, or `null` when it has none.
 * @property box the blocks the display covers.
 * @property linked whether the display is in a Sync Group. Speakers of a linked display stay saved
 * but silent.
 * @property ownerId the player who made the display, or `null` when it isn't known.
 */
data class DisplayInfo(
    val id: UUID,
    val name: String?,
    val box: BlockBox,
    val linked: Boolean,
    val ownerId: UUID?,
) {
    /**
     * The constructor of 1.0.0-beta.1. It is written out instead of using a default value, because a default
     * value would call a constructor that beta.1 doesn't have.
     */
    constructor(id: UUID, name: String?, box: BlockBox, linked: Boolean) : this(id, name, box, linked, null)
}
