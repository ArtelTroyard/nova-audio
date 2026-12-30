package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.DisplayProvider
import io.github.arteltroyard.novaaudio.api.Speaker

/**
 * Who may do what. A player needs the `novaaudio.*` permission for the action, and the right to change
 * the display's audio. Nova Display answers the second part once it is connected; until then, its
 * permission nodes are checked directly.
 */
class AccessRules(private val nodes: () -> PermissionNodes, private val displays: () -> DisplayProvider?) {
    fun mayCreate(actor: Actor): Boolean = actor.has({ create }, Fallback.EVERYONE)
    fun mayDelete(actor: Actor): Boolean = actor.has({ delete }, Fallback.EVERYONE)
    fun maySeeInfo(actor: Actor): Boolean = actor.has({ info }, Fallback.EVERYONE)
    fun mayChangeSettings(actor: Actor): Boolean = actor.has({ settings }, Fallback.EVERYONE)
    fun mayList(actor: Actor): Boolean = actor.has({ list }, Fallback.OPERATORS)
    fun mayReload(actor: Actor): Boolean = actor.has({ reload }, Fallback.OPERATORS)

    fun isStaff(actor: Actor): Boolean {
        val id = actor.playerId ?: return true
        return displays()?.isStaff(id) ?: actor.has({ displayStaff }, Fallback.OPERATORS)
    }

    /** Whether [actor] may create speakers that have no display. */
    fun mayBuildUnlinked(actor: Actor): Boolean =
        isStaff(actor) || actor.has({ displayLock }, Fallback.EVERYONE)

    /** Whether [actor] may delete or change [speaker], next to the permission for that action. */
    fun mayEdit(actor: Actor, speaker: Speaker): Boolean {
        val id = actor.playerId ?: return true
        val provider = displays()
        val display = speaker.displayId?.let { provider?.byId(it) }
        if (provider != null && display != null) return provider.mayEditAudio(id, display.id)
        return isStaff(actor) || (speaker.ownerId == id && actor.has({ displayLock }, Fallback.EVERYONE))
    }

    /**
     * Whether [actor] may name a speaker by its id. Players can always name their own, and the ones of displays
     * they can change: the remove buttons in Nova Display's menu do that.
     */
    fun mayNameById(actor: Actor, speaker: Speaker): Boolean {
        val id = actor.playerId ?: return true
        val provider = displays()
        return speaker.ownerId == id || isStaff(actor) || provider?.mayUseRemote(id) == true ||
            speaker.displayId?.let { provider?.mayEditAudio(id, it) } == true
    }

    private fun Actor.has(node: PermissionNodes.() -> String, fallback: Fallback): Boolean =
        playerId == null || hasPermission(nodes().node(), fallback)
}
