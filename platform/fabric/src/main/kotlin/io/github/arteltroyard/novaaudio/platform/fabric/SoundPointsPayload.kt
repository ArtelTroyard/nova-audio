package io.github.arteltroyard.novaaudio.platform.fabric

import io.github.arteltroyard.novaaudio.core.SoundPointCodec
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

/**
 * Sound points on their way to a player. What is in [data] is up to the core. Each [format] has a name of
 * its own, so the server can see which ones a player's game reads.
 */
class SoundPointsPayload(val data: ByteArray, private val format: Int) : CustomPacketPayload {
    override fun type(): CustomPacketPayload.Type<SoundPointsPayload> =
        if (format == SoundPointCodec.FRONT_ONLY) FRONT_ONLY_TYPE else TYPE

    companion object {
        /** The only one Nova Audio 1.0.0-beta.1 knows. */
        val FRONT_ONLY_TYPE = typeOf("sound_points")
        val TYPE = typeOf("speaker_points")

        val FRONT_ONLY_CODEC = codec(SoundPointCodec.FRONT_ONLY)
        val CODEC = codec(SoundPointCodec.CURRENT)

        private fun typeOf(name: String) =
            CustomPacketPayload.Type<SoundPointsPayload>(Identifier.fromNamespaceAndPath("novaaudio", name))

        private fun codec(format: Int): StreamCodec<RegistryFriendlyByteBuf, SoundPointsPayload> = StreamCodec.of(
            { buf, payload -> buf.writeBytes(payload.data) },
            { buf -> SoundPointsPayload(ByteArray(buf.readableBytes()).also { buf.readBytes(it) }, format) },
        )
    }
}
