package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.BlockBox
import io.github.arteltroyard.novaaudio.api.DisplayInfo
import io.github.arteltroyard.novaaudio.api.NovaAudio
import io.github.arteltroyard.novaaudio.api.NovaAudioClient
import io.github.arteltroyard.novaaudio.api.SoundPoint
import io.github.arteltroyard.novaaudio.api.SpeakerChannel
import io.github.arteltroyard.novaaudio.api.SpeakerSide
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The whole way from a speaker on the server to what Nova Display reads in a player's game. */
class SoundPointSyncTest {
    private val folder: Path = Files.createTempDirectory("novaaudio")
    private val platform = FakePlatform()
    private val settings = AudioSettings(folder.resolve("config.toml")).also { check(it.reload()) }
    private val displays = FakeDisplays()
    private val owner = FakePlayer("owner").also { platform.players[it.playerId] = it }
    private val server = AudioServer(platform, settings, folder.resolve("world")).also { it.start() }
    private val connection = NovaAudio.connectDisplays(displays)
    private val cinema = displays.add(owner.playerId, "cinema")
    private val near = BlockPoint(WORLD, 0, 64, 10)

    @AfterTest
    fun stop() {
        connection.close()
        server.stop()
        ClientSpeakers.clear()
        folder.toFile().deleteRecursively()
    }

    private fun addSpeaker(display: DisplayInfo, x: Int, side: SpeakerSide): UUID {
        displays.remote += owner.playerId
        listOf(64, 65).forEach { platform.blocks[BlockPoint(WORLD, x, it, 5)] = CONCRETE }
        server.selections.setFirst(owner.playerId, BlockPoint(WORLD, x, 64, 5))
        server.selections.setSecond(owner.playerId, BlockPoint(WORLD, x, 65, 5))
        check(server.commands.create(owner, display.name, side)) { owner.received.last() }
        return server.speakers.ofDisplay(display.id).single { it.side == side }.id
    }

    /** Runs one update. Returns the number of packets, after the owner's game took its own. */
    private fun update(): Int {
        platform.sent.clear()
        server.sync.update()
        platform.sent.filter { it.first == owner.playerId }.forEach { ClientSpeakers.receive(it.second) }
        return platform.sent.size
    }

    private fun heard(display: DisplayInfo = cinema) = NovaAudioClient.soundPoints(display.id)

    @Test
    fun `a nearby player learns about speakers, and only once`() {
        platform.listening[owner.playerId] = near
        assertEquals(0, update())
        val left = addSpeaker(cinema, -3, SpeakerSide.LEFT)
        assertEquals(1, update())
        assertEquals(listOf(SoundPoint(left, BlockBox(WORLD, -3, 64, 5, -3, 65, 5), SpeakerChannel.LEFT)), heard())
        assertEquals(0, update())

        addSpeaker(cinema, 7, SpeakerSide.RIGHT)
        update()
        assertEquals(server.speakers.soundPoints(cinema.id), heard())
        server.speakers.setChannel(owner.playerId, left, SpeakerChannel.BOTH)
        assertEquals(1, update())
        assertEquals(SpeakerChannel.BOTH, heard().single { it.speakerId == left }.channel)
    }

    @Test
    fun `far away players and other worlds learn nothing`() {
        addSpeaker(cinema, -3, SpeakerSide.LEFT)
        platform.listening[owner.playerId] = near.copy(world = "minecraft:the_nether")
        assertEquals(0, update())
        // The screen is at z = 0: 64 blocks of loading distance, 16 extra.
        platform.listening[owner.playerId] = near.copy(z = 82)
        assertEquals(0, update())
        platform.listening[owner.playerId] = near.copy(z = 81)
        assertEquals(1, update())
        assertEquals(1, heard().size)
        platform.listening[owner.playerId] = near.copy(z = 82)
        assertEquals(1, update())
        assertEquals(emptyList(), heard())
        assertEquals(0, update())
    }

    @Test
    fun `one display changing leaves the others alone`() {
        platform.listening[owner.playerId] = near
        val hall = displays.add(owner.playerId, "hall", x = 20)
        val left = addSpeaker(cinema, -3, SpeakerSide.LEFT)
        addSpeaker(hall, 18, SpeakerSide.LEFT)
        update()
        server.commands.delete(owner, left.toString())
        assertEquals(1, update())
        assertEquals(emptyList(), heard())
        assertEquals(1, heard(hall).size)
    }

    @Test
    fun `a linked, deleted or disconnected display goes back to normal`() {
        platform.listening[owner.playerId] = near
        addSpeaker(cinema, -3, SpeakerSide.LEFT)
        update()
        assertEquals(1, heard().size)
        displays.displays[cinema.id] = cinema.copy(linked = true)
        update()
        assertEquals(emptyList(), heard())
        displays.displays[cinema.id] = cinema
        update()
        assertEquals(1, heard().size)
        connection.close()
        update()
        assertEquals(emptyList(), heard())
    }

    @Test
    fun `a player who comes back gets everything again`() {
        platform.listening[owner.playerId] = near
        addSpeaker(cinema, -3, SpeakerSide.LEFT)
        update()
        ClientSpeakers.clear()
        server.sync.forget(owner.playerId)
        assertEquals(1, update())
        assertEquals(1, heard().size)
    }

    @Test
    fun `rear speakers reach new games, and older ones only get the front`() {
        platform.listening[owner.playerId] = near
        addSpeaker(cinema, -3, SpeakerSide.LEFT)
        val rear = addSpeaker(cinema, 7, SpeakerSide.REAR_LEFT)
        update()
        assertEquals(setOf(SpeakerSide.LEFT, SpeakerSide.REAR_LEFT), heard().map { it.side }.toSet())
        // A rear speaker stays one whatever it plays.
        server.speakers.setChannel(owner.playerId, rear, SpeakerChannel.BOTH)
        update()
        assertEquals(SpeakerSide.REAR_LEFT, heard().single { it.speakerId == rear }.side)

        server.sync.forget(owner.playerId)
        platform.format = SoundPointCodec.FRONT_ONLY
        update()
        assertEquals(1, platform.sent.last().second[0].toInt())
        assertEquals(listOf(SpeakerSide.LEFT), heard().map { it.side })
    }

    @Test
    fun `a speaker this version doesn't know is left out, not the whole message`() {
        val point = SoundPoint(UUID.randomUUID(), BlockBox(WORLD, 1, 2, 3, 1, 3, 3), SpeakerChannel.LEFT)
        val data = SoundPointCodec.encode(mapOf(cinema.id to listOf(point, point.copy(speakerId = UUID.randomUUID()))))
        // Version, count, display id, count, speaker id: then the channel.
        data[1 + 4 + 16 + 1 + 16] = 99
        assertEquals(1, SoundPointCodec.decode(data).getValue(cinema.id).size)
    }

    @Test
    fun `damaged data changes nothing`() {
        platform.listening[owner.playerId] = near
        addSpeaker(cinema, -3, SpeakerSide.LEFT)
        update()
        val before = heard()
        val good = SoundPointCodec.encode(mapOf(cinema.id to before))
        assertEquals(mapOf(cinema.id to before), SoundPointCodec.decode(good))

        val damaged = good.indices.map { good.copyOf(it) } +
            listOf(good + 0, good.copyOf().also { it[0] = 9 }, good.copyOf().also { it[1] = 0x7F })
        damaged.forEach {
            assertFailsWith<IOException> { SoundPointCodec.decode(it) }
            ClientSpeakers.receive(it)
        }
        assertEquals(before, heard())
    }
}
