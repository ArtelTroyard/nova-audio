package io.github.arteltroyard.novaaudio.platform.minecraft

import com.mojang.brigadier.builder.LiteralArgumentBuilder
import io.github.arteltroyard.novaaudio.core.AudioServer
import io.github.arteltroyard.novaaudio.core.AudioSettings
import net.minecraft.commands.CommandSourceStack
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.storage.LevelResource
import org.slf4j.LoggerFactory
import java.nio.file.Path
import java.util.UUID

/**
 * Nova Audio on a mod loader, on a dedicated server and in a singleplayer world. The loader passes its events
 * on to the functions here, all on the server thread.
 */
class AudioMod(configDir: Path, private val network: Network) {
    private val logger = LoggerFactory.getLogger("Nova Audio")
    private val settings = AudioSettings(configDir.resolve("novaaudio").resolve("config.toml"))

    /** `null` while no world runs, or when its speakers couldn't be read. */
    @Volatile
    private var running: AudioServer? = null

    val blocks = SpeakerBlocks(settings) { running }

    init {
        settings.reload()
        SpeakerBlocks.current = blocks
    }

    /** A new `/audio` command, for every time the server builds its commands. */
    fun command(): LiteralArgumentBuilder<CommandSourceStack> = AudioCommandTree.build(settings) { running?.commands }

    fun started(server: MinecraftServer) {
        val folder = server.getWorldPath(LevelResource.LEVEL_DATA_FILE).toAbsolutePath().normalize().parent.resolve("novaaudio")
        try {
            running = AudioServer(MinecraftPlatform(server, network), settings, folder).also { it.start() }
        } catch (e: Exception) {
            logger.error("Nova Audio couldn't start for this world, so its commands are off. Nothing was changed.", e)
            return
        }
        logger.info("Nova Audio started with {} speaker(s).", running?.speakers?.all()?.size)
    }

    fun stopping() {
        running?.stop()
        running = null
    }

    fun left(playerId: UUID) {
        running?.selections?.clear(playerId)
        running?.sync?.forget(playerId)
    }

    fun tick(server: MinecraftServer) {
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
