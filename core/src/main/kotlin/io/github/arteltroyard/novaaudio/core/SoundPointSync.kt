package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.BlockBox
import io.github.arteltroyard.novaaudio.api.SoundPoint
import java.util.UUID

/** A display that has speakers to play on. */
class DisplaySound(val displayId: UUID, val box: BlockBox, val points: List<SoundPoint>)

/**
 * Tells players' games about the sound points of the displays near them, and only when something is
 * new. Speakers further away aren't sent, so their places stay unknown. Used on the server thread.
 */
class SoundPointSync(private val platform: Platform, private val displays: () -> List<DisplaySound>) {
    private val sent = HashMap<UUID, Map<UUID, List<SoundPoint>>>()

    /** Sends every player what changed for them since the last call. */
    fun update() {
        val playing = displays()
        if (playing.isEmpty() && sent.isEmpty()) return
        val reach = platform.loadDistance + MARGIN
        platform.listeners().forEach { listener ->
            val at = listener.position
            val block = BlockBox(at.world, at.x, at.y, at.z, at.x, at.y, at.z)
            val now = playing.filter { it.box.distanceTo(block) <= reach }.associate { it.displayId to it.points }
            val before = sent[listener.playerId].orEmpty()
            val changes = now.filter { (id, points) -> before[id] != points } +
                (before.keys - now.keys).associateWith { emptyList() }
            changes.entries.chunked(MAX_DISPLAYS).forEach { part ->
                platform.sendSoundPoints(listener.playerId, SoundPointCodec.encode(part.associate { it.toPair() }, listener.format), listener.format)
            }
            if (now.isEmpty()) sent -= listener.playerId else sent[listener.playerId] = now
        }
    }

    /** Call this when a player leaves: their game forgets everything too. */
    fun forget(playerId: UUID) {
        sent -= playerId
    }

    private companion object {
        /** Extra blocks, so a display's points are there before the display is. */
        const val MARGIN = 16.0

        /** Displays in one packet, which keeps it far below Minecraft's limit of 1 MiB. */
        const val MAX_DISPLAYS = 1000
    }
}
