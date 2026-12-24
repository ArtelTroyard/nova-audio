package io.github.arteltroyard.novaaudio.platform.fabric

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

/** Sound points on their way to a player. What is in [data] is up to the core. */
class SoundPointsPayload(val data: ByteArray) : CustomPacketPayload {
    override fun type(): CustomPacketPayload.Type<SoundPointsPayload> = TYPE

    companion object {
        val TYPE = CustomPacketPayload.Type<SoundPointsPayload>(Identifier.fromNamespaceAndPath("novaaudio", "sound_points"))

        val CODEC: StreamCodec<RegistryFriendlyByteBuf, SoundPointsPayload> = StreamCodec.of(
            { buf, payload -> buf.writeBytes(payload.data) },
            { buf -> SoundPointsPayload(ByteArray(buf.readableBytes()).also { buf.readBytes(it) }) },
        )
    }
}
