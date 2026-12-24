package io.github.arteltroyard.novaaudio.core

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.github.arteltroyard.novaaudio.api.BlockBox
import io.github.arteltroyard.novaaudio.api.Speaker
import io.github.arteltroyard.novaaudio.api.SpeakerChannel
import io.github.arteltroyard.novaaudio.api.SpeakerSide
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Keeps a world's speakers in one JSON file. Writes happen on a thread of their own, in order, and
 * replace the file in one step, so a crash can't leave half a file.
 */
class SpeakerStore(private val file: Path) : AutoCloseable {
    private val logger = LoggerFactory.getLogger("Nova Audio")
    private val writer = Executors.newSingleThreadExecutor { task ->
        Thread(task, "Nova Audio saving").apply { isDaemon = true }
    }

    /**
     * Reads the saved speakers. A file that can't be understood is set aside under another name, never
     * overwritten. A file that can't be read or set aside throws, so nothing gets lost.
     */
    fun load(): List<Speaker> {
        if (!Files.exists(file)) return emptyList()
        val text = Files.readString(file)
        return try {
            decode(text)
        } catch (e: RuntimeException) {
            val aside = file.resolveSibling("${file.fileName}.broken-${System.currentTimeMillis()}")
            Files.move(file, aside)
            logger.error("The saved speakers can't be read, so this world starts without them. The file is kept as {}.", aside.fileName, e)
            emptyList()
        }
    }

    /** Saves [speakers] soon, without holding up the server. */
    fun save(speakers: List<Speaker>) {
        writer.execute {
            try {
                write(encode(speakers))
            } catch (e: Exception) {
                logger.error("The speakers couldn't be saved. They will be saved again after the next change.", e)
            }
        }
    }

    /** Waits for the last save. */
    override fun close() {
        writer.shutdown()
        if (!writer.awaitTermination(10, TimeUnit.SECONDS)) logger.error("Saving the speakers took too long, so the last changes may be lost.")
    }

    private fun write(text: String) {
        Files.createDirectories(file.parent)
        val temporary = file.resolveSibling("${file.fileName}.tmp")
        Files.writeString(temporary, text)
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    internal companion object {
        private const val FORMAT = 1
        private val gson = GsonBuilder().setPrettyPrinting().create()

        fun encode(speakers: List<Speaker>): String {
            val root = JsonObject()
            root.addProperty("format", FORMAT)
            val list = JsonArray()
            speakers.forEach { speaker ->
                val box = speaker.box
                list.add(JsonObject().apply {
                    addProperty("id", speaker.id.toString())
                    addProperty("owner", speaker.ownerId.toString())
                    speaker.displayId?.let { addProperty("display", it.toString()) }
                    addProperty("world", box.world)
                    add("min", corner(box.minX, box.minY, box.minZ))
                    add("max", corner(box.maxX, box.maxY, box.maxZ))
                    addProperty("side", speaker.side.name)
                    addProperty("channel", speaker.channel.name)
                    addProperty("material", speaker.material)
                })
            }
            root.add("speakers", list)
            return gson.toJson(root)
        }

        fun decode(text: String): List<Speaker> {
            val root = JsonParser.parseString(text).asJsonObject
            val format = root.field("format").asInt
            require(format == FORMAT) { "Unknown file format $format." }
            return root.field("speakers").asJsonArray.map { element ->
                val json = element.asJsonObject
                val min = json.field("min").asJsonArray.map { it.asInt }
                val max = json.field("max").asJsonArray.map { it.asInt }
                val box = BlockBox(json.text("world"), min[0], min[1], min[2], max[0], max[1], max[2])
                require(SpeakerRules.hasSpeakerShape(box)) { "A speaker has the wrong size." }
                Speaker(
                    id = UUID.fromString(json.text("id")),
                    ownerId = UUID.fromString(json.text("owner")),
                    displayId = json.get("display")?.let { UUID.fromString(it.asString) },
                    box = box,
                    side = SpeakerSide.valueOf(json.text("side")),
                    channel = SpeakerChannel.valueOf(json.text("channel")),
                    material = json.text("material"),
                )
            }
        }

        private fun corner(x: Int, y: Int, z: Int) = JsonArray().apply { add(x); add(y); add(z) }
        private fun JsonObject.field(name: String) = requireNotNull(get(name)) { "$name is missing." }
        private fun JsonObject.text(name: String): String = field(name).asString
    }
}
