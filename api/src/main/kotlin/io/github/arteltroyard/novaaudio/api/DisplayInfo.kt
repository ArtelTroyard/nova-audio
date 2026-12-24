package io.github.arteltroyard.novaaudio.api

import java.util.UUID

/**
 * A display as Nova Audio sees it.
 *
 * @property name the display's short name, or `null` when it has none.
 * @property box the blocks the display covers.
 * @property linked whether the display is in a Sync Group. Speakers of a linked display stay saved
 * but silent.
 */
data class DisplayInfo(
    val id: UUID,
    val name: String?,
    val box: BlockBox,
    val linked: Boolean,
)
