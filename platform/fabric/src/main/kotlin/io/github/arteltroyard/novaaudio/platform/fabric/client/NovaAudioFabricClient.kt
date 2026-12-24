package io.github.arteltroyard.novaaudio.platform.fabric.client

import io.github.arteltroyard.novaaudio.core.ClientSpeakers
import io.github.arteltroyard.novaaudio.platform.fabric.SoundPointsPayload
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking

/** Starts Nova Audio in a player's game, where Nova Display reads what the server sent. */
class NovaAudioFabricClient : ClientModInitializer {
    override fun onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SoundPointsPayload.TYPE) { payload, _ -> ClientSpeakers.receive(payload.data) }
        ClientPlayConnectionEvents.JOIN.register { _, _, _ -> ClientSpeakers.clear() }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> ClientSpeakers.clear() }
    }
}
