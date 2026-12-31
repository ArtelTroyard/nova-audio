package io.github.arteltroyard.novaaudio.platform.fabric

import io.github.arteltroyard.novaaudio.platform.minecraft.AudioMod
import net.fabricmc.api.ModInitializer
//? if >=1.19 {
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
//?} else
/*import net.fabricmc.fabric.api.command.v1.CommandRegistrationCallback*/
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
import net.fabricmc.loader.api.FabricLoader

/** Starts Nova Audio on Fabric, on a dedicated server and in a singleplayer world. */
class NovaAudioFabric : ModInitializer {
    override fun onInitialize() {
        FabricNetwork.registerTypes()
        val audio = AudioMod(FabricLoader.getInstance().configDir, FabricNetwork)

        //? if >=1.19 {
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ -> dispatcher.register(audio.command()) }
        //?} else
        /*CommandRegistrationCallback.EVENT.register { dispatcher, _ -> dispatcher.register(audio.command()) }*/
        FabricBlockEvents.register(audio.blocks)

        ServerLifecycleEvents.SERVER_STARTED.register(audio::started)
        ServerLifecycleEvents.SERVER_STOPPING.register { audio.stopping() }
        ServerPlayConnectionEvents.DISCONNECT.register { handler, _ -> audio.left(handler.player.uuid) }
        ServerTickEvents.END_SERVER_TICK.register(audio::tick)
    }
}
