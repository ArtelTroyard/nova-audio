package io.github.arteltroyard.novaaudio.platform.paper

import io.github.arteltroyard.novaaudio.core.AudioServer
import io.github.arteltroyard.novaaudio.core.AudioSettings
import io.github.arteltroyard.novaaudio.core.SelectionManager
import io.github.arteltroyard.novaaudio.core.SelectionOutline
import io.github.arteltroyard.novaaudio.core.SoundPointCodec
import org.bukkit.Bukkit
import org.bukkit.Color
import org.bukkit.Particle
import org.bukkit.plugin.java.JavaPlugin
import java.util.logging.Level

/** Nova Audio as a plugin for Paper servers. Players need the mod to hear speakers. */
class NovaAudioPlugin : JavaPlugin() {
    private var running: AudioServer? = null

    override fun onEnable() {
        val folder = dataFolder.toPath()
        val settings = AudioSettings(folder.resolve("config.toml"))
        settings.reload()

        val audio = try {
            AudioServer(PaperPlatform(this), settings, folder).also { it.start() }
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "Nova Audio couldn't start, so its commands are off. Nothing was changed.", e)
            null
        }
        running = audio

        val command = AudioCommand(settings) { running?.commands }
        getCommand("audio")?.apply {
            setExecutor(command)
            tabCompleter = command
        }
        if (audio == null) return

        SoundPointCodec.CHANNELS.keys.forEach { server.messenger.registerOutgoingPluginChannel(this, PaperPlatform.channel(it)) }
        server.pluginManager.registerEvents(SpeakerListener(audio, settings), this)
        server.pluginManager.registerEvents(CommandSuggestions(settings), this)

        every(CLEANUP_TICKS) { audio.removeMissing() }
        every(SYNC_TICKS) { audio.sync.update() }
        every(PARTICLE_TICKS) {
            if (settings.config.particles) showSelections(audio.selections, settings.config.particleColor)
        }
        logger.info("Nova Audio started with ${audio.speakers.all().size} speaker(s).")
    }

    override fun onDisable() {
        running?.stop()
        running = null
    }

    private fun every(ticks: Long, task: () -> Unit) {
        server.scheduler.runTaskTimer(this, Runnable(task), ticks, ticks)
    }

    private fun showSelections(selections: SelectionManager, color: Int) {
        val dust = Particle.DustOptions(Color.fromRGB(color), SelectionOutline.PARTICLE_SIZE)
        SelectionOutline.forEach(selections) { playerId, box ->
            val player = Bukkit.getPlayer(playerId) ?: return@forEach
            if (player.world.id == box.world) {
                SelectionOutline.along(box) { x, y, z -> player.spawnParticle(DUST, x, y, z, 1, 0.0, 0.0, 0.0, 0.0, dust) }
            }
        }
    }

    private companion object {
        const val CLEANUP_TICKS = 40L
        const val SYNC_TICKS = 20L
        const val PARTICLE_TICKS = 5L

        /** Named `REDSTONE` before Minecraft 1.20.5. */
        val DUST: Particle = Particle.values().first { it.name == "DUST" || it.name == "REDSTONE" }
    }
}
