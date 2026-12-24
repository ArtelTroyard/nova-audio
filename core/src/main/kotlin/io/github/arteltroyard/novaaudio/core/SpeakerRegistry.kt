package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.Speaker
import io.github.arteltroyard.novaaudio.api.SpeakerChange
import org.slf4j.LoggerFactory
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.function.Consumer

/** The speakers of the running world. Changed on the server thread only; safe to read from any thread. */
class SpeakerRegistry(initial: List<Speaker>) {
    private val logger = LoggerFactory.getLogger("Nova Audio")
    private val listeners = CopyOnWriteArrayList<Consumer<SpeakerChange>>()

    @Volatile
    private var speakers: Map<UUID, Speaker> = initial.associateBy { it.id }

    @Volatile
    private var byBlock: Map<BlockPoint, Speaker> = index(speakers)

    fun all(): List<Speaker> = speakers.values.toList()

    fun byId(id: UUID): Speaker? = speakers[id]

    fun ofDisplay(displayId: UUID): List<Speaker> = speakers.values.filter { it.displayId == displayId }

    fun at(point: BlockPoint): Speaker? = byBlock[point]

    /** Adds [speaker], or replaces the one with the same id. */
    fun put(speaker: Speaker) {
        val isNew = speaker.id !in speakers
        update(speakers + (speaker.id to speaker))
        publish(SpeakerChange(if (isNew) SpeakerChange.Type.CREATED else SpeakerChange.Type.CHANGED, speaker))
    }

    fun remove(id: UUID): Boolean {
        val removed = speakers[id] ?: return false
        update(speakers - id)
        publish(SpeakerChange(SpeakerChange.Type.REMOVED, removed))
        return true
    }

    fun onChange(listener: Consumer<SpeakerChange>): AutoCloseable {
        listeners += listener
        return AutoCloseable { listeners -= listener }
    }

    private fun update(next: Map<UUID, Speaker>) {
        speakers = next
        byBlock = index(next)
    }

    private fun publish(change: SpeakerChange) = listeners.forEach { listener ->
        try {
            listener.accept(change)
        } catch (e: Exception) {
            logger.error("A speaker listener failed.", e)
        }
    }

    private fun index(speakers: Map<UUID, Speaker>): Map<BlockPoint, Speaker> =
        speakers.values.flatMap { speaker -> speaker.blocks().map { it to speaker } }.toMap()
}

/** Every block of the speaker. */
fun Speaker.blocks(): List<BlockPoint> = box.points()
