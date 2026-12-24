package io.github.arteltroyard.novaaudio.core

/** Turns clicks with the selection tool into selections. */
class SelectionClicks(private val settings: AudioSettings, private val selections: SelectionManager) {
    /** Returns `true` when the click was used, so the block must not be hit. */
    fun leftClick(actor: Actor, heldItem: String, point: BlockPoint, block: String): Boolean {
        val playerId = actor.playerId ?: return false
        if (!isSelecting(actor, heldItem, block)) return false
        tell(actor, selections.setFirst(playerId, point))
        return true
    }

    /**
     * Returns `true` when the click was used. Clearing a selection answers `false`, because Nova Display
     * has to see that click too, to clear its own.
     */
    fun rightClick(actor: Actor, heldItem: String, sneaking: Boolean, point: BlockPoint, block: String): Boolean {
        val playerId = actor.playerId ?: return false
        if (sneaking) {
            if (heldItem == settings.config.selectionMaterial && selections.clear(playerId)) {
                tell(actor, Message.SELECTION_CLEARED)
            }
            return false
        }
        if (!isSelecting(actor, heldItem, block)) return false
        tell(actor, selections.setSecond(playerId, point))
        return true
    }

    private fun isSelecting(actor: Actor, heldItem: String, block: String): Boolean =
        heldItem == settings.config.selectionMaterial && block == settings.config.speakerMaterial &&
            settings.access.mayCreate(actor)

    private fun tell(actor: Actor, message: Message) = actor.send(
        settings.messages.format(message, settings.config.selectionMaterial, settings.config.speakerMaterial),
    )
}
