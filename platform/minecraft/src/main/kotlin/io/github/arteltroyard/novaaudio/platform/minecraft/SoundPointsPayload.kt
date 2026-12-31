//? if >=1.20.5 {
package io.github.arteltroyard.novaaudio.platform.minecraft

import io.github.arteltroyard.novaaudio.core.SoundPointCodec
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/** Sound points on their way to a player. What is in [data] is up to the core. */
class SoundPointsPayload(val data: ByteArray, private val format: Int) : CustomPacketPayload {
    override fun type(): CustomPacketPayload.Type<SoundPointsPayload> = typeOf(format)

    companion object {
        val FRONT_ONLY_TYPE = CustomPacketPayload.Type<SoundPointsPayload>(audioId(SoundPointCodec.CHANNELS.getValue(SoundPointCodec.FRONT_ONLY)))
        val TYPE = CustomPacketPayload.Type<SoundPointsPayload>(audioId(SoundPointCodec.CHANNELS.getValue(SoundPointCodec.CURRENT)))

        val FRONT_ONLY_CODEC = codec(SoundPointCodec.FRONT_ONLY)
        val CODEC = codec(SoundPointCodec.CURRENT)

        private fun typeOf(format: Int) = if (format == SoundPointCodec.FRONT_ONLY) FRONT_ONLY_TYPE else TYPE

        private fun codec(format: Int): StreamCodec<RegistryFriendlyByteBuf, SoundPointsPayload> = StreamCodec.of(
            { buf, payload -> buf.writeBytes(payload.data) },
            { buf -> SoundPointsPayload(ByteArray(buf.readableBytes()).also { buf.readBytes(it) }, format) },
        )
    }
}
//?}
