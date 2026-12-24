package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.internal.ClientHolder
import org.slf4j.LoggerFactory
import java.io.IOException

/** What a player's game knows about speakers. Every platform passes on what [SoundPointSync] sends. */
object ClientSpeakers {
    private val logger = LoggerFactory.getLogger("Nova Audio")

    /** Takes over the sound points in [data]. A display without any is forgotten. */
    @Synchronized
    fun receive(data: ByteArray) {
        val changes = try {
            SoundPointCodec.decode(data)
        } catch (e: IOException) {
            logger.warn("The speakers that the server sent couldn't be read, so they stay as they were.", e)
            return
        }
        ClientHolder.points = (ClientHolder.points + changes).filterValues { it.isNotEmpty() }
    }

    /** Call this when the player joins or leaves a server. */
    @Synchronized
    fun clear() {
        ClientHolder.points = emptyMap()
    }
}
