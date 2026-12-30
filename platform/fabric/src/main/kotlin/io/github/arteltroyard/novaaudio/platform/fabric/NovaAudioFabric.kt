package io.github.arteltroyard.novaaudio.platform.fabric

import io.github.arteltroyard.novaaudio.core.AudioServer
import io.github.arteltroyard.novaaudio.core.AudioSettings
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.storage.LevelResource
import org.slf4j.LoggerFactory

/** Starts Nova Audio on Fabric, on a dedicated server and in a singleplayer world. */
class NovaAudioFabric : ModInitializer {
    private val logger = LoggerFactory.getLogger("Nova Audio")
    private val settings = AudioSettings(FabricLoader.getInstance().configDir.resolve("novaaudio").resolve("config.toml"))

    /** `null` while no world runs, or when its speakers couldn't be read. */
    @Volatile
    private var running: AudioServer? = null

    override fun onInitialize() {
        settings.reload()

        PayloadTypeRegistry.clientboundPlay().register(SoundPointsPayload.TYPE, SoundPointsPayload.CODEC)
        PayloadTypeRegistry.clientboundPlay().register(SoundPointsPayload.FRONT_ONLY_TYPE, SoundPointsPayload.FRONT_ONLY_CODEC)
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ ->
            dispatcher.register(AudioCommandTree.build(settings) { running?.commands })
        }
        FabricBlockEvents.register(settings) { running }

        ServerLifecycleEvents.SERVER_STARTED.register(::start)
        ServerLifecycleEvents.SERVER_STOPPING.register { stop() }
        ServerPlayConnectionEvents.DISCONNECT.register { handler, _ ->
            running?.selections?.clear(handler.player.uuid)
            running?.sync?.forget(handler.player.uuid)
        }
        ServerTickEvents.END_SERVER_TICK.register(::tick)
    }

    private fun start(server: MinecraftServer) {
        val folder = server.getWorldPath(LevelResource.LEVEL_DATA_FILE).toAbsolutePath().normalize().parent.resolve("novaaudio")
        try {
            running = AudioServer(FabricPlatform(server), settings, folder).also { it.start() }
        } catch (e: Exception) {
            logger.error("Nova Audio couldn't start for this world, so its commands are off. Nothing was changed.", e)
            return
        }
        logger.info("Nova Audio started with {} speaker(s).", running?.speakers?.all()?.size)
    }

    private fun stop() {
        running?.stop()
        running = null
    }

    private fun tick(server: MinecraftServer) {
        val audio = running ?: return
        if (server.tickCount % CLEANUP_TICKS == 0) audio.removeMissing()
        if (server.tickCount % SYNC_TICKS == 0) audio.sync.update()
        if (settings.config.particles && server.tickCount % PARTICLE_TICKS == 0) {
            SelectionParticles.show(server, audio.selections, settings.config.particleColor)
        }
    }

    private companion object {
        const val CLEANUP_TICKS = 40
        const val SYNC_TICKS = 20
        const val PARTICLE_TICKS = 5
    }
}
