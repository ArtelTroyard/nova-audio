package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.ChangeResult
import io.github.arteltroyard.novaaudio.api.NovaAudio
import io.github.arteltroyard.novaaudio.api.Speaker
import io.github.arteltroyard.novaaudio.api.SpeakerChange
import io.github.arteltroyard.novaaudio.api.SpeakerChannel
import io.github.arteltroyard.novaaudio.api.SpeakerSide
import io.github.arteltroyard.novaaudio.api.SpeakerSide.LEFT
import io.github.arteltroyard.novaaudio.api.SpeakerSide.REAR_LEFT
import io.github.arteltroyard.novaaudio.api.SpeakerSide.REAR_RIGHT
import io.github.arteltroyard.novaaudio.api.SpeakerSide.RIGHT
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Runs whole commands against a pretend server and a pretend Nova Display. */
class AudioServerTest {
    private val folder: Path = Files.createTempDirectory("novaaudio")
    private val platform = FakePlatform()
    private val settings = AudioSettings(folder.resolve("config.toml")).also { check(it.reload()) }
    private val displays = FakeDisplays()
    private val owner = player("owner")
    private val stranger = player("stranger")
    private val operator = player("operator", operator = true)
    private val text = settings.messages
    private var connection: AutoCloseable? = null
    private lateinit var server: AudioServer

    @BeforeTest
    fun start() {
        server = AudioServer(platform, settings, folder.resolve("world")).also { it.start() }
    }

    @AfterTest
    fun stop() {
        connection?.close()
        server.stop()
        folder.toFile().deleteRecursively()
    }

    private fun player(name: String, operator: Boolean = false) =
        FakePlayer(name, operator).also { platform.players[it.playerId] = it }

    private fun connect() { connection = NovaAudio.connectDisplays(displays) }

    /** Builds a concrete stack at [x] and selects it with real clicks. */
    private fun select(actor: FakePlayer, x: Int, z: Int = 5) {
        val bottom = BlockPoint(WORLD, x, 64, z)
        val top = bottom.copy(y = 65)
        platform.blocks[bottom] = CONCRETE
        platform.blocks[top] = CONCRETE
        assertTrue(server.clicks.leftClick(actor, AXE, bottom, CONCRETE))
        assertTrue(server.clicks.rightClick(actor, AXE, false, top, CONCRETE))
    }

    private fun fails(actor: FakePlayer, message: Message, vararg args: Any, command: () -> Boolean) {
        val before = server.speakers.all()
        assertFalse(command())
        assertEquals(text.format(message, *args), actor.received.last())
        assertEquals(before, server.speakers.all())
    }

    private fun only(): Speaker = server.speakers.all().single()

    // Without Nova Display's side

    @Test
    fun `a speaker without a display can be made and deleted`() {
        select(owner, 10)
        assertTrue(server.commands.create(owner, null, LEFT))
        assertEquals(LEFT, only().side)
        assertEquals(SpeakerChannel.LEFT, only().channel)
        assertNull(only().displayId)

        owner.target = BlockPoint(WORLD, 10, 65, 5)
        assertTrue(server.commands.info(owner, "this"))
        assertTrue(server.commands.delete(owner, "this"))
        assertEquals(emptyList(), server.speakers.all())
    }

    @Test
    fun `each player gets one left and one right speaker without a display`() {
        select(owner, 10); assertTrue(server.commands.create(owner, null, LEFT))
        select(owner, 12); fails(owner, Message.SIDE_TAKEN_UNLINKED, "front left") { server.commands.create(owner, null, LEFT) }
        assertTrue(server.commands.create(owner, null, RIGHT))
        select(stranger, 14); assertTrue(server.commands.create(stranger, null, LEFT))
    }

    @Test
    fun `naming a display needs a connection`() {
        select(owner, 5)
        fails(owner, Message.DISPLAY_NOT_CONNECTED) { server.commands.create(owner, "this", LEFT) }
    }

    @Test
    fun `without a connection Nova Display's nodes decide`() {
        select(owner, 10)
        owner.decided["novadisplay.lock"] = false
        fails(owner, Message.NO_PERMISSION) { server.commands.create(owner, null, LEFT) }
        owner.decided.clear()
        assertTrue(server.commands.create(owner, null, LEFT))
        owner.decided["novadisplay.lock"] = false
        owner.target = BlockPoint(WORLD, 10, 64, 5)
        fails(owner, Message.SPEAKER_NOT_ALLOWED) { server.commands.delete(owner, "this") }
        assertTrue(server.commands.delete(operator, only().id.toString()))
    }

    // Selecting

    @Test
    fun `only a complete stack of the right block works`() {
        fails(owner, Message.NO_SELECTION, AXE, CONCRETE) { server.commands.create(owner, null, LEFT) }
        val point = BlockPoint(WORLD, 1, 64, 1)
        assertTrue(server.clicks.rightClick(owner, AXE, false, point, CONCRETE))
        assertEquals(text.format(Message.NO_SELECTION, AXE, CONCRETE), owner.received.last())

        server.selections.setFirst(owner.playerId, point)
        server.selections.setSecond(owner.playerId, point.copy(x = 2))
        fails(owner, Message.WRONG_SHAPE) { server.commands.create(owner, null, LEFT) }

        select(owner, 10)
        platform.blocks[BlockPoint(WORLD, 10, 65, 5)] = "minecraft:stone"
        fails(owner, Message.WRONG_MATERIAL, CONCRETE) { server.commands.create(owner, null, LEFT) }
    }

    @Test
    fun `other clicks are left alone`() {
        val point = BlockPoint(WORLD, 1, 64, 1)
        assertFalse(server.clicks.leftClick(owner, "minecraft:shears", point, CONCRETE))
        assertFalse(server.clicks.leftClick(owner, AXE, point, "minecraft:black_concrete"))
        owner.decided["novaaudio.create"] = false
        assertFalse(server.clicks.leftClick(owner, AXE, point, CONCRETE))
        assertEquals(emptyList(), owner.received)
    }

    @Test
    fun `clearing a selection still lets Nova Display see the click`() {
        select(owner, 10)
        assertFalse(server.clicks.rightClick(owner, AXE, true, BlockPoint(WORLD, 0, 0, 0), "minecraft:dirt"))
        assertEquals(text.format(Message.SELECTION_CLEARED), owner.received.last())
        assertNull(server.selections.box(owner.playerId))
    }

    @Test
    fun `a selection doesn't reach across worlds`() {
        server.selections.setFirst(owner.playerId, BlockPoint(WORLD, 1, 64, 1))
        assertEquals(Message.NO_SELECTION, server.selections.setSecond(owner.playerId, BlockPoint("minecraft:the_nether", 1, 65, 1)))
    }

    // With Nova Display's side

    @Test
    fun `a display gets one left and one right speaker`() {
        connect()
        val display = displays.add(owner.playerId, "cinema")
        owner.target = BlockPoint(WORLD, 1, 65, 0)
        select(owner, -3); assertTrue(server.commands.create(owner, "this", LEFT))
        select(owner, 7); fails(owner, Message.SIDE_TAKEN, "front left") { server.commands.create(owner, "this", LEFT) }
        assertTrue(server.commands.create(owner, "this", RIGHT))

        val points = server.speakers.soundPoints(display.id).associateBy { it.channel }
        assertEquals(setOf(SpeakerChannel.LEFT, SpeakerChannel.RIGHT), points.keys)
        val left = points.getValue(SpeakerChannel.LEFT)
        assertEquals(listOf(-2.5, 65.0, 5.5), listOf(left.x, left.y, left.z))
    }

    @Test
    fun `a speaker can't be made without its display`() {
        connect()
        select(owner, 5)
        fails(owner, Message.DISPLAY_NEEDED, "left") { server.commands.create(owner, null, LEFT) }
        fails(owner, Message.NO_DISPLAY) { server.commands.create(owner, "this", LEFT) }
    }

    @Test
    fun `the display's own rules apply`() {
        connect()
        displays.add(owner.playerId, "cinema")
        stranger.target = BlockPoint(WORLD, 1, 65, 0)
        select(stranger, 5)
        fails(stranger, Message.DISPLAY_NOT_ALLOWED) { server.commands.create(stranger, "this", LEFT) }
        fails(stranger, Message.NO_DISPLAY) { server.commands.create(stranger, "cinema", LEFT) }
        displays.staff += stranger.playerId
        displays.remote += stranger.playerId
        assertTrue(server.commands.create(stranger, "cinema", LEFT))
        // The owner of the display may delete it, though somebody else made it.
        owner.target = BlockPoint(WORLD, 5, 64, 5)
        assertTrue(server.commands.delete(owner, "this"))
    }

    @Test
    fun `distance, linked displays and a shared block are refused`() {
        connect()
        displays.add(owner.playerId, "cinema")
        displays.add(owner.playerId, "pair", x = 200, linked = true)
        displays.remote += owner.playerId
        // The screen ends at x = 3, so x = 54 leaves 50 blocks between and x = 55 leaves 51.
        select(owner, 55, z = 0); fails(owner, Message.TOO_FAR, "50") { server.commands.create(owner, "cinema", LEFT) }
        select(owner, 54, z = 0); assertTrue(server.commands.create(owner, "cinema", LEFT))
        select(owner, 205); fails(owner, Message.DISPLAY_LINKED) { server.commands.create(owner, "pair", LEFT) }
        select(owner, 54, z = 0); fails(owner, Message.OVERLAP) { server.commands.create(owner, "cinema", RIGHT) }
    }

    @Test
    fun `clicks on a block that displays are built from are left to Nova Display`() {
        connect()
        displays.add(owner.playerId, "cinema")
        owner.target = BlockPoint(WORLD, 1, 65, 0)
        displays.material = CONCRETE
        val point = BlockPoint(WORLD, 5, 64, 5)
        assertFalse(server.clicks.leftClick(owner, AXE, point, CONCRETE))
        assertFalse(server.clicks.rightClick(owner, AXE, false, point.copy(y = 65), CONCRETE))
        assertEquals(emptyList(), owner.received)
        // Nothing can be selected then, so the command has to say why.
        fails(owner, Message.MATERIAL_CONFLICT, CONCRETE) { server.commands.create(owner, "this", LEFT) }
    }

    @Test
    fun `speakers go silent while linked and go away with their display`() {
        connect()
        val display = displays.add(owner.playerId, "cinema")
        owner.target = BlockPoint(WORLD, 1, 65, 0)
        select(owner, 5); assertTrue(server.commands.create(owner, "this", LEFT))
        displays.displays[display.id] = display.copy(linked = true)
        assertEquals(emptyList(), server.speakers.soundPoints(display.id))
        assertEquals(1, server.speakers.ofDisplay(display.id).size)
        displays.displays[display.id] = display
        assertEquals(1, server.speakers.soundPoints(display.id).size)

        displays.displays.clear()
        NovaAudio.displayRemoved(display.id)
        assertEquals(emptyList(), server.speakers.all())
        assertEquals(emptyList(), server.speakers.soundPoints(display.id))
    }

    @Test
    fun `unlink removes both speakers of a display`() {
        connect()
        val display = displays.add(owner.playerId, "cinema")
        displays.add(owner.playerId, "lobby", x = 50)
        displays.remote += owner.playerId
        select(owner, 5); assertTrue(server.commands.create(owner, "cinema", LEFT))
        select(owner, 7); assertTrue(server.commands.create(owner, "cinema", RIGHT))
        select(owner, 55); assertTrue(server.commands.create(owner, "lobby", LEFT))
        displays.remote -= owner.playerId

        stranger.target = BlockPoint(WORLD, 1, 65, 0)
        fails(stranger, Message.DISPLAY_NOT_ALLOWED) { server.commands.unlink(stranger, "this") }
        fails(stranger, Message.NO_DISPLAY) { server.commands.unlink(stranger, display.id.toString()) }
        owner.decided["novaaudio.delete"] = false
        fails(owner, Message.NO_PERMISSION) { server.commands.unlink(owner, "cinema") }
        owner.decided["novaaudio.delete"] = true

        // By id without the remote permission, also while the display is linked: that's what the chat button does.
        displays.displays[display.id] = display.copy(linked = true)
        assertTrue(server.commands.unlink(owner, display.id.toString()))
        assertEquals(text.format(Message.UNLINKED), owner.received.last())
        assertEquals(1, server.speakers.all().size)
        fails(owner, Message.NO_SPEAKERS) { server.commands.unlink(owner, "cinema") }

        // Looking at a speaker works too.
        owner.target = BlockPoint(WORLD, 55, 64, 5)
        assertTrue(server.commands.unlink(owner, "this"))
        assertEquals(emptyList(), server.speakers.all())
    }

    @Test
    fun `the menu can change the channel for a player who may`() {
        connect()
        val display = displays.add(owner.playerId, "cinema")
        owner.target = BlockPoint(WORLD, 1, 65, 0)
        select(owner, 5); assertTrue(server.commands.create(owner, "this", LEFT))
        val id = only().id
        val seen = ArrayList<SpeakerChange>()
        server.speakers.onChange { seen += it }.use {
            assertEquals(ChangeResult.NOT_ALLOWED, server.speakers.setChannel(stranger.playerId, id, SpeakerChannel.BOTH))
            owner.decided["novaaudio.settings"] = false
            assertEquals(ChangeResult.NOT_ALLOWED, server.speakers.setChannel(owner.playerId, id, SpeakerChannel.BOTH))
            owner.decided.clear()
            assertEquals(ChangeResult.NOT_FOUND, server.speakers.setChannel(UUID.randomUUID(), id, SpeakerChannel.BOTH))
            assertEquals(ChangeResult.NOT_FOUND, server.speakers.setChannel(owner.playerId, UUID.randomUUID(), SpeakerChannel.BOTH))
            assertEquals(ChangeResult.OK, server.speakers.setChannel(owner.playerId, id, SpeakerChannel.BOTH))
        }
        assertEquals(listOf(SpeakerChange.Type.CHANGED), seen.map { it.type })
        assertEquals(SpeakerChannel.BOTH, server.speakers.soundPoints(display.id).single().channel)
    }

    // The chat buttons

    /** Clicks a button that chat showed, the way the game does: by running its command. */
    private fun press(actor: FakePlayer, label: String): Boolean {
        val words = actor.buttons.getValue(label).removePrefix("/audio create ").split(" ")
        return server.commands.create(actor, words[0], SpeakerSide.entries.single { it.word == words[1] })
    }

    @Test
    fun `a finished selection offers every free place of the only display in range`() {
        connect()
        val display = displays.add(owner.playerId, "cinema")
        displays.add(owner.playerId, "far", x = 60)
        select(owner, -3, z = 0)
        assertEquals(text.format(Message.OFFER, "cinema", 2), owner.received.last())
        assertEquals(listOf("Front left", "Front right", "Rear left", "Rear right"), owner.buttons.keys.toList())
        assertEquals(mapOf(owner.playerId to listOf(display.box)), server.selections.highlighted())

        assertTrue(press(owner, "Rear left"))
        assertEquals(text.format(Message.CREATED_REAR, "rear left", "cinema"), owner.received.last())
        assertEquals(REAR_LEFT to SpeakerChannel.REAR_LEFT, only().side to only().channel)
        assertEquals(display.id, only().displayId)
        assertTrue(server.selections.highlighted().isEmpty())
        assertFalse(press(owner, "Rear left"))

        owner.buttons.clear()
        select(owner, 5)
        assertEquals(listOf("Front left", "Front right", "Rear right"), owner.buttons.keys.toList())
        assertTrue(press(owner, "Front left"))
        select(owner, 6); assertTrue(server.commands.create(owner, null, RIGHT))
        select(owner, 7); assertTrue(server.commands.create(owner, null, REAR_RIGHT))
        select(owner, 8)
        assertEquals(text.format(Message.OFFER_FULL, "cinema"), owner.received.last())
        fails(owner, Message.SIDE_TAKEN, "front right") { server.commands.create(owner, null, RIGHT) }
    }

    @Test
    fun `every display in range is offered, closest first`() {
        connect()
        val a = displays.add(owner.playerId, "a")
        val b = displays.add(owner.playerId, null, x = 40)
        select(owner, 6, z = 0)
        val unnamed = text.format(Message.DISPLAY_AT, 40, 64, 0)
        assertEquals(
            listOf(text.format(Message.OFFER_CHOICE), text.format(Message.OFFER, "a", 2), text.format(Message.OFFER, unnamed, 33)),
            owner.received.takeLast(3),
        )
        assertFalse(server.commands.create(owner, null, LEFT))
        assertEquals(emptyList(), server.speakers.all())
        // Looking at one of them settles it.
        owner.target = BlockPoint(WORLD, 41, 65, 0)
        assertTrue(server.commands.create(owner, null, LEFT))
        assertEquals(b.id, only().displayId)
        assertTrue(a.id != b.id)
    }

    @Test
    fun `with many displays the closest six are offered, and the rest is mentioned`() {
        connect()
        repeat(8) { displays.add(owner.playerId, "d$it", x = it * 5) }
        select(owner, -3, z = 0)
        assertEquals(text.format(Message.OFFER_MORE, 2), owner.received.last())
        val offers = owner.received.takeLast(7).dropLast(1)
        assertEquals((0..5).map { text.format(Message.OFFER, "d$it", 2 + it * 5) }, offers)
        assertEquals(6, server.selections.highlighted().getValue(owner.playerId).size)
        // A full one makes room for the next.
        SpeakerSide.entries.forEachIndexed { i, side ->
            select(owner, -3 - i, z = 0)
            assertTrue(server.commands.create(owner, "d0", side))
        }
        select(owner, -8, z = 0)
        assertEquals(text.format(Message.OFFER_MORE, 1), owner.received.last())
    }

    @Test
    fun `nobody is offered a display they can't change or that is linked`() {
        connect()
        val cinema = displays.add(owner.playerId, "cinema")
        displays.add(owner.playerId, "pair", x = 10, linked = true)
        select(stranger, 6)
        assertEquals(text.format(Message.NO_DISPLAY_NEAR, "50"), stranger.received.last())
        assertTrue(stranger.buttons.isEmpty())
        fails(stranger, Message.NO_DISPLAY_NEAR, "50") { server.commands.create(stranger, null, LEFT) }
        fails(stranger, Message.NO_DISPLAY) { server.commands.create(stranger, cinema.id.toString(), LEFT) }

        select(owner, 7, z = 0)
        assertEquals(text.format(Message.OFFER, "cinema", 3), owner.received.last())
    }

    @Test
    fun `staff are offered other players' displays too, and told whose they are`() {
        connect()
        displays.staff += operator.playerId
        val foreign = displays.add(owner.playerId, "cinema")
        select(operator, 5, z = 0)
        assertEquals(text.format(Message.OFFER, text.format(Message.DISPLAY_OF, "cinema", "owner"), 1), operator.received.last())
        platform.players -= owner.playerId
        select(operator, 5, z = 0)
        assertEquals(text.format(Message.OFFER, text.format(Message.DISPLAY_OF_OTHER, "cinema"), 1), operator.received.last())

        displays.add(operator.playerId, "mine", x = 15)
        select(operator, 5, z = 0)
        assertEquals(
            listOf(text.format(Message.OFFER, text.format(Message.DISPLAY_OF_OTHER, "cinema"), 1), text.format(Message.OFFER, "mine", 9)),
            operator.received.takeLast(2),
        )
        operator.target = BlockPoint(WORLD, 1, 65, 0)
        assertTrue(server.commands.create(operator, null, LEFT))
        assertEquals(foreign.id, only().displayId)
    }

    @Test
    fun `an older Nova Display gets the typed command instead`() {
        connect()
        displays.lists = false
        displays.add(owner.playerId, "cinema")
        select(owner, 5)
        assertEquals(text.format(Message.SECOND_POINT), owner.received.last())
        fails(owner, Message.DISPLAY_NEEDED, "rear-left") { server.commands.create(owner, null, REAR_LEFT) }
    }

    @Test
    fun `whoever may change a display's audio may remove its speakers by id`() {
        connect()
        displays.staff += operator.playerId
        displays.add(owner.playerId, "cinema")
        select(operator, 5); assertTrue(server.commands.create(operator, null, LEFT))
        fails(stranger, Message.NO_SPEAKER) { server.commands.delete(stranger, only().id.toString()) }
        assertTrue(server.commands.delete(owner, only().id.toString()))
    }

    // Permissions

    @Test
    fun `every command checks its permission`() {
        select(owner, 10); assertTrue(server.commands.create(owner, null, LEFT))
        owner.target = BlockPoint(WORLD, 10, 64, 5)
        fails(owner, Message.NO_PERMISSION) { server.commands.list(owner, 1) }
        fails(owner, Message.NO_PERMISSION) { server.commands.reload(owner) }
        listOf("create", "delete", "info").forEach { owner.decided["novaaudio.$it"] = false }
        fails(owner, Message.NO_PERMISSION) { server.commands.create(owner, null, RIGHT) }
        fails(owner, Message.NO_PERMISSION) { server.commands.delete(owner, "this") }
        fails(owner, Message.NO_PERMISSION) { server.commands.info(owner, "this") }
        assertTrue(server.commands.list(operator, 1))
        assertTrue(server.commands.reload(operator))
    }

    @Test
    fun `another player's speaker id tells a player nothing`() {
        select(owner, 10); assertTrue(server.commands.create(owner, null, LEFT))
        val id = only().id.toString()
        fails(stranger, Message.NO_SPEAKER) { server.commands.info(stranger, id) }
        fails(stranger, Message.NO_SPEAKER) { server.commands.delete(stranger, id) }
        fails(stranger, Message.NO_SPEAKER) { server.commands.delete(stranger, "nonsense") }
        assertEquals(emptyList(), server.commands.suggestSpeakers(stranger))
        assertEquals(listOf(id), server.commands.suggestSpeakers(owner))
        stranger.target = BlockPoint(WORLD, 10, 64, 5)
        fails(stranger, Message.SPEAKER_NOT_ALLOWED) { server.commands.delete(stranger, "this") }
    }

    @Test
    fun `the console can do everything but create`() {
        select(owner, 10); assertTrue(server.commands.create(owner, null, LEFT))
        val console = FakeConsole()
        assertFalse(server.commands.create(console, null, LEFT))
        assertTrue(server.commands.list(console, 99))
        assertTrue(server.commands.info(console, only().id.toString()))
        assertTrue(server.commands.delete(console, only().id.toString()))
        assertTrue(server.commands.list(console, 1))
        assertEquals(text.format(Message.LIST_EMPTY), console.received.last())
    }

    // Keeping and cleaning up

    @Test
    fun `speakers survive a restart`() {
        select(owner, 10); server.commands.create(owner, null, LEFT)
        select(owner, 12); server.commands.create(owner, null, RIGHT)
        val before = server.speakers.all().toSet()
        server.stop()
        start()
        assertEquals(before, server.speakers.all().toSet())
        assertEquals(2, before.size)
    }

    @Test
    fun `a broken file is kept, not overwritten`() {
        server.stop()
        val world = Files.createDirectories(folder.resolve("world"))
        world.resolve("speakers.json").writeText("{ \"format\": 1, \"speakers\": [ {")
        start()
        assertEquals(emptyList(), server.speakers.all())
        val kept = Files.list(world).use { files -> files.filter { ".broken-" in it.fileName.toString() }.toList() }
        assertEquals("{ \"format\": 1, \"speakers\": [ {", kept.single().readText())
    }

    @Test
    fun `a speaker goes away only when all its blocks are known to be gone`() {
        select(owner, 10); server.commands.create(owner, null, LEFT)
        val bottom = BlockPoint(WORLD, 10, 64, 5)
        val top = BlockPoint(WORLD, 10, 65, 5)
        platform.blocks[bottom] = "minecraft:air"
        server.removeMissing()
        assertEquals(1, server.speakers.all().size)
        platform.blocks[top] = null
        server.removeMissing()
        assertEquals(1, server.speakers.all().size)
        platform.blocks[top] = "minecraft:air"
        server.removeMissing()
        assertEquals(0, server.speakers.all().size)
    }

    @Test
    fun `only the speaker's own blocks are protected, not what fills a gap`() {
        select(owner, 10); server.commands.create(owner, null, LEFT)
        val top = BlockPoint(WORLD, 10, 65, 5)
        assertTrue(server.protects(top, CONCRETE))
        assertFalse(server.protects(top, "minecraft:stone"))
        assertFalse(server.protects(top.copy(y = 66), CONCRETE))
        server.commands.delete(owner.also { it.target = top }, "this")
        assertFalse(server.protects(top, CONCRETE))
    }

    @Test
    fun `changing the block in the config keeps existing speakers`() {
        select(owner, 10); server.commands.create(owner, null, LEFT)
        val file = folder.resolve("config.toml")
        file.writeText(file.readText().replace("base_material = \"$CONCRETE\"", "base_material = \"minecraft:red_wool\""))
        assertTrue(server.commands.reload(operator))
        assertEquals("minecraft:red_wool", settings.config.speakerMaterial)
        server.removeMissing()
        assertEquals(1, server.speakers.all().size)
    }
}
