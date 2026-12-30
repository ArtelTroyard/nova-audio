package io.github.arteltroyard.novaaudio.platform.fabric.client

import io.github.arteltroyard.novaaudio.core.ClientSpeakers
import io.github.arteltroyard.novaaudio.core.SoundPointCodec
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
//? if >=1.20.5 {
import io.github.arteltroyard.novaaudio.platform.minecraft.SoundPointsPayload
//?} else
/*import io.github.arteltroyard.novaaudio.platform.minecraft.Network
import io.github.arteltroyard.novaaudio.platform.minecraft.audioId*/

/** Starts Nova Audio in a player's game, where Nova Display reads what the server sent. */
class NovaAudioFabricClient : ClientModInitializer {
    override fun onInitializeClient() {
        // Servers with Nova Audio 1.0.0-beta.1 only send the second one.
        //? if >=1.20.5 {
        listOf(SoundPointsPayload.TYPE, SoundPointsPayload.FRONT_ONLY_TYPE).forEach { type ->
            ClientPlayNetworking.registerGlobalReceiver(type) { payload, _ -> ClientSpeakers.receive(payload.data) }
        }
        //?} else
        /*SoundPointCodec.CHANNELS.values.forEach { channel ->
            ClientPlayNetworking.registerGlobalReceiver(audioId(channel)) { client, _, buf, _ ->
                val data = ByteArray(buf.readableBytes()).also { buf.readBytes(it) }
                // This runs on the network thread. On the game's own, it can't get ahead of the clear on joining.
                client.execute { ClientSpeakers.receive(data) }
            }
        }*/
        ClientPlayConnectionEvents.JOIN.register { _, _, _ -> ClientSpeakers.clear() }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> ClientSpeakers.clear() }
    }
}
