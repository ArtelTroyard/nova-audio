package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.BlockBox
import io.github.arteltroyard.novaaudio.api.SoundPoint
import io.github.arteltroyard.novaaudio.api.SpeakerChannel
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
    private const val FORMAT = 1

    fun encode(displays: Map<UUID, List<SoundPoint>>): ByteArray {
        val bytes = ByteArrayOutputStream()
        val out = DataOutputStream(bytes)
        out.writeByte(FORMAT)
        out.writeInt(displays.size)
        displays.forEach { (displayId, points) ->
            out.writeId(displayId)
            out.writeByte(points.size)
            points.forEach { point ->
                out.writeId(point.speakerId)
                out.writeByte(point.channel.ordinal)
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
        if (format != FORMAT) throw IOException("Format $format is not supported. Both sides need the same Nova Audio version.")
        val displays = HashMap<UUID, List<SoundPoint>>()
        // Nothing is reserved up front, so a wrong count only runs into the end of the data.
        repeat(input.readInt()) {
            val displayId = input.readId()
            val points = ArrayList<SoundPoint>()
            repeat(input.readUnsignedByte()) { points += input.readPoint() }
            displays[displayId] = points
        }
        if (input.available() > 0) throw IOException("${input.available()} bytes are left over.")
        return displays
    }

    private fun DataInputStream.readPoint(): SoundPoint {
        val id = readId()
        val number = readUnsignedByte()
        val channel = SpeakerChannel.entries.getOrNull(number) ?: throw IOException("Unknown channel $number.")
        val world = readUTF()
        val (minX, minY, minZ) = IntArray(3) { readInt() }
        val (maxX, maxY, maxZ) = IntArray(3) { readInt() }
        if (minX > maxX || minY > maxY || minZ > maxZ) throw IOException("A speaker's corners are the wrong way around.")
        return SoundPoint(id, BlockBox(world, minX, minY, minZ, maxX, maxY, maxZ), channel)
    }

    private fun DataOutputStream.writeId(id: UUID) {
        writeLong(id.mostSignificantBits)
        writeLong(id.leastSignificantBits)
    }

    private fun DataInputStream.readId() = UUID(readLong(), readLong())
}
