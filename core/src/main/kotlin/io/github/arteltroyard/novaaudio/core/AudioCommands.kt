package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.BlockBox
import io.github.arteltroyard.novaaudio.api.DisplayInfo
import io.github.arteltroyard.novaaudio.api.Speaker
import io.github.arteltroyard.novaaudio.api.SpeakerChannel
import io.github.arteltroyard.novaaudio.api.SpeakerSide
import io.github.arteltroyard.novaaudio.api.internal.AudioHolder
import java.util.UUID

/**
 * What the `/audio` commands do. Each platform only builds the command tree and passes the call on, so
 * every loader behaves the same. A command returns `true` when it worked.
 */
class AudioCommands(
    private val platform: Platform,
    private val settings: AudioSettings,
    private val registry: SpeakerRegistry,
    private val selections: SelectionManager,
) {
    private val access = settings.access

    fun help(actor: Actor): Boolean = actor.ok(Message.HELP)

    /**
     * Asks where the selected speaker goes, with a button for every free place around the closest display.
     */
    fun offer(actor: Actor): Boolean {
        val playerId = actor.playerId ?: return false
        val box = selections.box(playerId) ?: return false
        if (!SpeakerRules.hasSpeakerShape(box)) return actor.fail(Message.WRONG_SHAPE)
        if (registry.all().any { it.box.overlaps(box) }) return actor.fail(Message.OVERLAP)
        // Without a list of displays there is nothing to offer, so say what to type.
        if (AudioHolder.displays?.all().isNullOrEmpty()) return actor.ok(Message.SECOND_POINT)
        val near = displaysNear(actor, playerId, box)
        if (near.isEmpty()) return actor.fail(Message.NO_DISPLAY_NEAR, number(settings.config.maxDistance))
        return offer(actor, playerId, near, SpeakerSide.entries)
    }

    private fun offer(actor: Actor, playerId: UUID, displays: List<DisplayInfo>, sides: List<SpeakerSide>): Boolean {
        val free = displays.map { display ->
            val taken = registry.ofDisplay(display.id).map { it.side }
            display to sides.filter { it !in taken }
        }.filter { it.second.isNotEmpty() }
        if (free.isEmpty()) return actor.fail(Message.OFFER_FULL, displays.joinToString { describe(it, playerId) })
        if (free.size > 1) actor.send(text(Message.OFFER_CHOICE))
        free.forEach { (display, places) ->
            val name = describe(display, playerId)
            actor.send(
                text(Message.OFFER, name),
                places.map { side ->
                    ChatButton(
                        name(side).replaceFirstChar(Char::uppercase),
                        "/audio create ${display.id} ${side.word}",
                        text(Message.OFFER_HINT, name(side), name),
                    )
                },
            )
        }
        selections.highlight(playerId, free.map { it.first.box })
        return true
    }

    /**
     * The displays a speaker at [box] can go to: the one the player looks at, or else the closest one they may
     * change. Their own come first, so staff don't get somebody else's by accident. More than one means they
     * are about equally close, so the player has to choose.
     */
    private fun displaysNear(actor: Actor, playerId: UUID, box: BlockBox): List<DisplayInfo> {
        val provider = AudioHolder.displays ?: return emptyList()
        val usable = provider.all().filter {
            !it.linked && it.box.distanceTo(box) <= settings.config.maxDistance && provider.mayEditAudio(playerId, it.id)
        }
        val looking = actor.target?.let { provider.atBlock(it.world, it.x, it.y, it.z) }
        usable.firstOrNull { it.id == looking?.id }?.let { return listOf(it) }
        val sorted = usable.filter { it.ownerId == playerId }.ifEmpty { usable }.sortedBy { it.box.distanceTo(box) }
        val closest = sorted.firstOrNull()?.box?.distanceTo(box) ?: return emptyList()
        return sorted.takeWhile { it.box.distanceTo(box) - closest < ABOUT_EQUAL }.take(MAX_CHOICES)
    }

    /** What to call [display] in a message to [playerId]. Says whose it is when it isn't their own. */
    private fun describe(display: DisplayInfo, playerId: UUID): String {
        val name = display.name ?: with(display.box) { text(Message.DISPLAY_AT, minX, minY, minZ) }
        val owner = display.ownerId ?: return name
        if (owner == playerId) return name
        return platform.playerName(owner)?.let { text(Message.DISPLAY_OF, name, it) } ?: text(Message.DISPLAY_OF_OTHER, name)
    }

    /**
     * Creates a speaker from the player's selection. [displayToken] is `this`, or a display's name or id.
     * Without one, the speaker goes to the display the player looks at or the closest one they may change.
     */
    fun create(actor: Actor, displayToken: String?, side: SpeakerSide): Boolean {
        val playerId = actor.playerId ?: return actor.fail(Message.PLAYERS_ONLY)
        if (!access.mayCreate(actor)) return actor.fail(Message.NO_PERMISSION)

        val config = settings.config
        val provider = AudioHolder.displays
        if (provider?.isDisplayMaterial(config.speakerMaterial) == true) {
            return actor.fail(Message.MATERIAL_CONFLICT, config.speakerMaterial)
        }
        val box = selections.box(playerId)
            ?: return actor.fail(Message.NO_SELECTION, config.selectionMaterial, config.speakerMaterial)
        if (!SpeakerRules.hasSpeakerShape(box)) return actor.fail(Message.WRONG_SHAPE)
        if (box.points().any { platform.blockAt(it) != config.speakerMaterial }) {
            return actor.fail(Message.WRONG_MATERIAL, config.speakerMaterial)
        }
        if (registry.all().any { it.box.overlaps(box) }) return actor.fail(Message.OVERLAP)

        val display = if (displayToken == null && provider != null) {
            if (provider.all().isEmpty()) return actor.fail(Message.DISPLAY_NEEDED, side.word)
            val near = displaysNear(actor, playerId, box)
            if (near.isEmpty()) return actor.fail(Message.NO_DISPLAY_NEAR, number(config.maxDistance))
            if (near.size > 1) {
                offer(actor, playerId, near, listOf(side))
                return false
            }
            near.single().also {
                if (isTaken(it, side)) return actor.fail(Message.SIDE_TAKEN, name(side))
            }
        } else if (displayToken == null) {
            if (!access.mayBuildUnlinked(actor)) return actor.fail(Message.NO_PERMISSION)
            if (registry.all().any { it.displayId == null && it.ownerId == playerId && it.side == side }) {
                return actor.fail(Message.SIDE_TAKEN_UNLINKED, name(side))
            }
            null
        } else {
            if (provider == null) return actor.fail(Message.DISPLAY_NOT_CONNECTED)
            val found = findDisplay(actor, playerId, displayToken) ?: return actor.fail(Message.NO_DISPLAY)
            if (!provider.mayEditAudio(playerId, found.id)) return actor.fail(Message.DISPLAY_NOT_ALLOWED)
            if (found.linked) return actor.fail(Message.DISPLAY_LINKED)
            if (found.box.distanceTo(box) > config.maxDistance) {
                return actor.fail(Message.TOO_FAR, number(config.maxDistance))
            }
            if (isTaken(found, side)) return actor.fail(Message.SIDE_TAKEN, name(side))
            found
        }

        registry.put(
            Speaker(UUID.randomUUID(), playerId, display?.id, box, side, side.defaultChannel, config.speakerMaterial),
        )
        selections.clear(playerId)
        return when {
            display == null -> actor.ok(Message.CREATED_UNLINKED, name(side))
            side.isRear -> actor.ok(Message.CREATED_REAR, name(side), describe(display, playerId))
            else -> actor.ok(Message.CREATED, name(side), describe(display, playerId))
        }
    }

    private fun isTaken(display: DisplayInfo, side: SpeakerSide) = registry.ofDisplay(display.id).any { it.side == side }

    fun delete(actor: Actor, token: String): Boolean {
        if (!access.mayDelete(actor)) return actor.fail(Message.NO_PERMISSION)
        val speaker = findSpeaker(actor, token) ?: return actor.fail(Message.NO_SPEAKER)
        if (!access.mayEdit(actor, speaker)) return actor.fail(Message.SPEAKER_NOT_ALLOWED)
        registry.remove(speaker.id)
        return actor.ok(Message.DELETED)
    }

    /**
     * Deletes every speaker of one display. `this` is the display the player looks at, or the display of the
     * speaker they look at. Players may name a display they can change by its id, which is what the button in
     * Nova Display's chat message does.
     */
    fun unlink(actor: Actor, displayToken: String): Boolean {
        if (!access.mayDelete(actor)) return actor.fail(Message.NO_PERMISSION)
        val provider = AudioHolder.displays ?: return actor.fail(Message.DISPLAY_NOT_CONNECTED)
        val looking = displayToken.equals(THIS, ignoreCase = true)
        val display = if (looking) {
            actor.target?.let { at ->
                provider.atBlock(at.world, at.x, at.y, at.z) ?: registry.at(at)?.displayId?.let(provider::byId)
            }
        } else {
            provider.byToken(displayToken)
        } ?: return actor.fail(Message.NO_DISPLAY)

        val playerId = actor.playerId
        if (playerId != null && !provider.mayEditAudio(playerId, display.id)) {
            // Don't tell a player whether an id they can't use exists.
            return actor.fail(if (looking || provider.mayUseRemote(playerId)) Message.DISPLAY_NOT_ALLOWED else Message.NO_DISPLAY)
        }
        val speakers = registry.ofDisplay(display.id)
        if (speakers.isEmpty()) return actor.fail(Message.NO_SPEAKERS)
        speakers.forEach { registry.remove(it.id) }
        return actor.ok(Message.UNLINKED)
    }

    fun info(actor: Actor, token: String): Boolean {
        if (!access.maySeeInfo(actor)) return actor.fail(Message.NO_PERMISSION)
        val speaker = findSpeaker(actor, token) ?: return actor.fail(Message.NO_SPEAKER)
        val display = speaker.displayId?.let { AudioHolder.displays?.byId(it)?.name ?: it.toString() }
        return actor.ok(
            Message.INFO,
            speaker.id,
            name(speaker.side),
            name(speaker.channel),
            display ?: text(Message.INFO_NO_DISPLAY),
            platform.playerName(speaker.ownerId) ?: speaker.ownerId,
        )
    }

    /** Lists every speaker. A [page] past the end shows the last one. */
    fun list(actor: Actor, page: Int): Boolean {
        if (!access.mayList(actor)) return actor.fail(Message.NO_PERMISSION)
        val pages = registry.all().sortedBy { it.id }.chunked(PAGE_SIZE)
        if (pages.isEmpty()) return actor.ok(Message.LIST_EMPTY)
        val shown = page.coerceIn(1, pages.size)
        actor.send(text(Message.LIST_HEADER, shown, pages.size, pages.sumOf { it.size }))
        pages[shown - 1].forEach { speaker ->
            val box = speaker.box
            actor.send(text(Message.LIST_ENTRY, speaker.id, name(speaker.side), box.minX, box.minY, box.minZ, box.world))
        }
        return true
    }

    fun reload(actor: Actor): Boolean {
        if (!access.mayReload(actor)) return actor.fail(Message.NO_PERMISSION)
        return if (settings.reload()) actor.ok(Message.RELOADED) else actor.fail(Message.RELOAD_FAILED)
    }

    /** The ids that tab completion offers: only speakers that [actor] may name. */
    fun suggestSpeakers(actor: Actor): List<String> =
        registry.all().filter { access.mayNameById(actor, it) }.map { it.id.toString() }

    private fun findDisplay(actor: Actor, playerId: UUID, token: String): DisplayInfo? {
        val provider = AudioHolder.displays ?: return null
        if (token.equals(THIS, ignoreCase = true)) {
            return actor.target?.let { provider.atBlock(it.world, it.x, it.y, it.z) }
        }
        // The buttons in chat name a display by its id. Others can't find out this way whether it exists.
        return provider.byToken(token)?.takeIf { provider.mayUseRemote(playerId) || provider.mayEditAudio(playerId, it.id) }
    }

    /** Someone else's speaker gives the same answer as one that doesn't exist. */
    private fun findSpeaker(actor: Actor, token: String): Speaker? {
        if (token.equals(THIS, ignoreCase = true)) return actor.target?.let(registry::at)
        val id = try {
            UUID.fromString(token)
        } catch (_: IllegalArgumentException) {
            return null
        }
        return registry.byId(id)?.takeIf { access.mayNameById(actor, it) }
    }

    private fun name(side: SpeakerSide) = text(
        when (side) {
            SpeakerSide.LEFT -> Message.SIDE_LEFT
            SpeakerSide.RIGHT -> Message.SIDE_RIGHT
            SpeakerSide.REAR_LEFT -> Message.SIDE_REAR_LEFT
            SpeakerSide.REAR_RIGHT -> Message.SIDE_REAR_RIGHT
        },
    )

    private fun name(channel: SpeakerChannel) = text(
        when (channel) {
            SpeakerChannel.LEFT -> Message.CHANNEL_LEFT
            SpeakerChannel.RIGHT -> Message.CHANNEL_RIGHT
            SpeakerChannel.REAR_LEFT -> Message.CHANNEL_REAR_LEFT
            SpeakerChannel.REAR_RIGHT -> Message.CHANNEL_REAR_RIGHT
            SpeakerChannel.BOTH -> Message.CHANNEL_BOTH
        },
    )

    private fun number(value: Double): String = if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

    private fun text(message: Message, vararg args: Any): String = settings.messages.format(message, *args)

    private fun Actor.ok(message: Message, vararg args: Any): Boolean = true.also { send(text(message, *args)) }

    private fun Actor.fail(message: Message, vararg args: Any): Boolean = false.also { send(text(message, *args)) }

    companion object {
        const val THIS = "this"
        const val PAGE_SIZE = 8

        /** Displays closer together than this, in blocks, are both offered. */
        private const val ABOUT_EQUAL = 3.0
        private const val MAX_CHOICES = 3
    }
}
