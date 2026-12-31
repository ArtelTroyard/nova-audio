package io.github.arteltroyard.novaaudio.platform.fabric

import io.github.arteltroyard.novaaudio.core.SoundPointCodec
import io.github.arteltroyard.novaaudio.platform.minecraft.Network
//? if >=1.20.5 {
import io.github.arteltroyard.novaaudio.platform.minecraft.SoundPointsPayload
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
//?} else
/*import net.fabricmc.fabric.api.networking.v1.PacketByteBufs*/
import io.github.arteltroyard.novaaudio.platform.minecraft.audioId
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.server.level.ServerPlayer

object FabricNetwork : Network {
    fun registerTypes() {
        //? if >=1.20.5 {
        //? if >=26 {
        val types = PayloadTypeRegistry.clientboundPlay()
        //?} else
        /*val types = PayloadTypeRegistry.playS2C()*/
        types.register(SoundPointsPayload.TYPE, SoundPointsPayload.CODEC)
        types.register(SoundPointsPayload.FRONT_ONLY_TYPE, SoundPointsPayload.FRONT_ONLY_CODEC)
        //?}
    }

    override fun format(player: ServerPlayer): Int? =
        SoundPointCodec.newestFormat { ServerPlayNetworking.canSend(player, audioId(it)) }

    override fun send(player: ServerPlayer, data: ByteArray, format: Int) {
        //? if >=1.20.5 {
        ServerPlayNetworking.send(player, SoundPointsPayload(data, format))
        //?} else
        /*ServerPlayNetworking.send(player, audioId(SoundPointCodec.CHANNELS.getValue(format)), PacketByteBufs.create().also { it.writeBytes(data) })*/
    }
}
