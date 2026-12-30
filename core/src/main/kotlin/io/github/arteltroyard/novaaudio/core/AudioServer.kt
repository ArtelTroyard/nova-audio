package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.ChangeResult
import io.github.arteltroyard.novaaudio.api.SoundPoint
import io.github.arteltroyard.novaaudio.api.Speaker
import io.github.arteltroyard.novaaudio.api.SpeakerChange
import io.github.arteltroyard.novaaudio.api.SpeakerChannel
import io.github.arteltroyard.novaaudio.api.Speakers
import io.github.arteltroyard.novaaudio.api.internal.AudioBackend
import io.github.arteltroyard.novaaudio.api.internal.AudioHolder
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import java.util.function.Consumer

/** Nova Audio for one running world. Every platform makes one when its server has started. */
class AudioServer(
    private val platform: Platform,
    private val settings: AudioSettings,
    dataFolder: Path,
) : AudioBackend {
    private val store = SpeakerStore(dataFolder.resolve("speakers.json"))
    private val registry = SpeakerRegistry(store.load())
    private val access = settings.access

    val selections = SelectionManager()
    val commands = AudioCommands(platform, settings, registry, selections)
    val clicks = SelectionClicks(settings, selections) { commands.offer(it) }

    override val speakers: Speakers = object : Speakers {
        override fun all(): List<Speaker> = registry.all()
        override fun byId(id: UUID): Speaker? = registry.byId(id)
        override fun ofDisplay(displayId: UUID): List<Speaker> = registry.ofDisplay(displayId)
        override fun atBlock(world: String, x: Int, y: Int, z: Int): Speaker? = registry.at(BlockPoint(world, x, y, z))
        override fun onChange(listener: Consumer<SpeakerChange>): AutoCloseable = registry.onChange(listener)

        override fun soundPoints(displayId: UUID): List<SoundPoint> {
            val display = AudioHolder.displays?.byId(displayId)
            if (display == null || display.linked) return emptyList()
            return registry.ofDisplay(displayId).map { SoundPoint(it.id, it.box, it.channel, it.side) }
        }

        override fun setChannel(playerId: UUID, speakerId: UUID, channel: SpeakerChannel): ChangeResult {
            val speaker = registry.byId(speakerId) ?: return ChangeResult.NOT_FOUND
            val actor = platform.player(playerId) ?: return ChangeResult.NOT_FOUND
            if (!access.mayChangeSettings(actor) || !access.mayEdit(actor, speaker)) return ChangeResult.NOT_ALLOWED
            if (speaker.channel != channel) registry.put(speaker.copy(channel = channel))
            return ChangeResult.OK
        }
    }

    /** Keeps the games of nearby players up to date. */
    val sync = SoundPointSync(platform) {
        val provider = AudioHolder.displays
        registry.all().mapNotNull { it.displayId }.distinct().mapNotNull { id ->
            val points = speakers.soundPoints(id)
            if (points.isEmpty()) null else provider?.byId(id)?.let { DisplaySound(id, it.box, points) }
        }
    }

    fun start() {
        registry.onChange { store.save(registry.all()) }
        AudioHolder.attach(this)
    }

    fun stop() {
        AudioHolder.detach()
        store.close()
    }

    override fun displayRemoved(displayId: UUID) = registry.ofDisplay(displayId).forEach { registry.remove(it.id) }

    /**
     * Whether [block] at [point] is a part of a speaker, so nothing may break or move it, like the blocks
     * of a display. Another block that fills a gap in a speaker isn't.
     */
    fun protects(point: BlockPoint, block: String): Boolean = registry.at(point)?.material == block

    /**
     * Deletes speakers whose blocks are all gone, for example after a fire or `/setblock`. A
     * speaker in a part of the world that isn't loaded is left alone.
     */
    fun removeMissing() {
        registry.all().filter { speaker ->
            speaker.blocks().all { point -> platform.blockAt(point).let { it != null && it != speaker.material } }
        }.forEach { registry.remove(it.id) }
    }
}

/** The config, messages and rules. Lives as long as the game does, so it can be used before a world runs. */
class AudioSettings(private val configFile: Path) {
    private val logger = LoggerFactory.getLogger("Nova Audio")

    val messages = Messages.bundled()
    val access = AccessRules({ config.permissions }, { AudioHolder.displays })

    @Volatile
    var config = AudioConfig()
        private set

    /** Reads the config file, after creating it when it doesn't exist. Keeps the old settings on a mistake. */
    fun reload(): Boolean = try {
        if (!Files.exists(configFile)) {
            Files.createDirectories(configFile.parent)
            checkNotNull(AudioSettings::class.java.getResourceAsStream(BUNDLED)) { "$BUNDLED is missing." }
                .use { Files.copy(it, configFile) }
        }
        val parsed = AudioConfig.parse(Files.readString(configFile))
        parsed.problems.forEach { logger.warn("config.toml: {}. The default is used.", it) }
        config = parsed.config
        true
    } catch (e: Exception) {
        logger.error("config.toml couldn't be read, so the settings stay as they were.", e)
        false
    }

    private companion object {
        const val BUNDLED = "/assets/novaaudio/config.toml"
    }
}
