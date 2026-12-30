package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.BlockBox
import io.github.arteltroyard.novaaudio.api.SoundPoint
import io.github.arteltroyard.novaaudio.api.SpeakerChannel
import io.github.arteltroyard.novaaudio.api.SpeakerSide
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.util.UUID

/**
 * Turns the sound points of some displays into bytes and back. The same for every loader, so a player
 * and a server can use different ones.
 */
object SoundPointCodec {
    /** What Nova Audio 1.0.0-beta.1 reads. It has no rear channels, and one it doesn't know spoils the message. */
    const val FRONT_ONLY = 1

    /** Has every speaker and its side. A reader skips speakers it doesn't know, so later versions can add more. */
    const val CURRENT = 2

    /**
     * The network channel of each format, newest first, in the namespace `novaaudio`. Each format has its own,
     * so the server can see which ones a player's game reads.
     */
    val CHANNELS: Map<Int, String> = linkedMapOf(CURRENT to "speaker_points", FRONT_ONLY to "sound_points")

    /** The newest format in reach, when [hasChannel] says which channels a player's game listens to. */
    inline fun newestFormat(hasChannel: (String) -> Boolean): Int? =
        CHANNELS.entries.firstOrNull { hasChannel(it.value) }?.key

    fun encode(displays: Map<UUID, List<SoundPoint>>, format: Int = CURRENT): ByteArray {
        val bytes = ByteArrayOutputStream()
        val out = DataOutputStream(bytes)
        out.writeByte(format)
        out.writeInt(displays.size)
        displays.forEach { (displayId, all) ->
            val points = if (format == FRONT_ONLY) all.filterNot { it.side.isRear || it.channel.isRear } else all
            out.writeId(displayId)
            out.writeByte(points.size)
            points.forEach { point ->
                out.writeId(point.speakerId)
                out.writeByte(point.channel.ordinal)
                if (format != FRONT_ONLY) out.writeByte(point.side.ordinal)
                val box = point.box
                out.writeUTF(box.world)
                intArrayOf(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ).forEach(out::writeInt)
            }
        }
        return bytes.toByteArray()
    }

    /** @throws IOException when [data] isn't something [encode] makes. */
    fun decode(data: ByteArray): Map<UUID, List<SoundPoint>> {
        val input = DataInputStream(ByteArrayInputStream(data))
        val format = input.readUnsignedByte()
        if (format != FRONT_ONLY && format != CURRENT) throw IOException("Format $format is not supported. Both sides need the same Nova Audio version.")
        val displays = HashMap<UUID, List<SoundPoint>>()
        // Nothing is reserved up front, so a wrong count only runs into the end of the data.
        repeat(input.readInt()) {
            val displayId = input.readId()
            val points = ArrayList<SoundPoint>()
            repeat(input.readUnsignedByte()) { input.readPoint(format)?.let(points::add) }
            displays[displayId] = points
        }
        if (input.available() > 0) throw IOException("${input.available()} bytes are left over.")
        return displays
    }

    private fun DataInputStream.readPoint(format: Int): SoundPoint? {
        val id = readId()
        val number = readUnsignedByte()
        val channel = SpeakerChannel.entries.getOrNull(number)
        if (channel == null && format == FRONT_ONLY) throw IOException("Unknown channel $number.")
        val side = if (format == FRONT_ONLY) null else SpeakerSide.entries.getOrNull(readUnsignedByte())
        val world = readUTF()
        val (minX, minY, minZ) = IntArray(3) { readInt() }
        val (maxX, maxY, maxZ) = IntArray(3) { readInt() }
        if (minX > maxX || minY > maxY || minZ > maxZ) throw IOException("A speaker's corners are the wrong way around.")
        val box = BlockBox(world, minX, minY, minZ, maxX, maxY, maxZ)
        return when {
            channel == null -> null
            format == FRONT_ONLY -> SoundPoint(id, box, channel)
            else -> side?.let { SoundPoint(id, box, channel, it) }
        }
    }

    private fun DataOutputStream.writeId(id: UUID) {
        writeLong(id.mostSignificantBits)
        writeLong(id.leastSignificantBits)
    }

    private fun DataInputStream.readId() = UUID(readLong(), readLong())
}
