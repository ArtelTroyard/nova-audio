package io.github.arteltroyard.novaaudio.core

import io.github.arteltroyard.novaaudio.api.BlockBox
import io.github.arteltroyard.novaaudio.api.DisplayInfo
import io.github.arteltroyard.novaaudio.api.DisplayProvider
import java.util.UUID

const val WORLD = "minecraft:overworld"
const val CONCRETE = "minecraft:gray_concrete"
const val AXE = "minecraft:diamond_axe"

class FakePlayer(val name: String, val operator: Boolean = false) : Actor {
    override val playerId: UUID = UUID.randomUUID()
    override var target: BlockPoint? = null
    val decided = HashMap<String, Boolean>()
    val received = ArrayList<String>()
    override fun hasPermission(node: String, fallback: Fallback) =
        decided[node] ?: (fallback == Fallback.EVERYONE || operator)
    /** The commands of the buttons in the messages, by their label. */
    val buttons = LinkedHashMap<String, String>()
    override fun send(text: String) { received += text }
    override fun send(text: String, buttons: List<ChatButton>) {
        received += text
        buttons.forEach { this.buttons[it.label] = it.command }
    }
}

class FakeConsole : Actor {
    override val playerId: UUID? = null
    override val target: BlockPoint? = null
    val received = ArrayList<String>()
    override fun hasPermission(node: String, fallback: Fallback) = true
    override fun send(text: String) { received += text }
    override fun send(text: String, buttons: List<ChatButton>) = send(text)
}

class FakePlatform : Platform {
    val blocks = HashMap<BlockPoint, String?>()
    val players = HashMap<UUID, FakePlayer>()
    override fun blockAt(point: BlockPoint): String? = if (point in blocks) blocks[point] else "minecraft:air"
    override fun player(playerId: UUID): Actor? = players[playerId]
    override fun playerName(playerId: UUID): String? = players[playerId]?.name

    /** The players whose game has Nova Audio, and where they are. */
    val listening = HashMap<UUID, BlockPoint>()
    val sent = ArrayList<Pair<UUID, ByteArray>>()
    override val loadDistance = 64.0
    var format = SoundPointCodec.CURRENT
    override fun listeners() = listening.map { (id, position) -> Listener(id, position, format) }
    override fun sendSoundPoints(playerId: UUID, data: ByteArray, format: Int) { sent += playerId to data }
}

/** Stands in for Nova Display. */
class FakeDisplays : DisplayProvider {
    val displays = HashMap<UUID, DisplayInfo>()
    val owners = HashMap<UUID, UUID>()
    val staff = HashSet<UUID>()
    val remote = HashSet<UUID>()
    var material = "minecraft:black_concrete"

    /** Nova Display before 1.0.2-beta.3 doesn't list its displays. */
    var lists = true

    fun add(owner: UUID, name: String?, x: Int = 0, linked: Boolean = false): DisplayInfo {
        val display = DisplayInfo(UUID.randomUUID(), name, BlockBox.between(WORLD, x, 64, 0, x + 3, 66, 0), linked, owner)
        displays[display.id] = display
        owners[display.id] = owner
        return display
    }

    override fun byId(id: UUID) = displays[id]
    override fun all() = if (lists) displays.values.toList() else super.all()
    override fun byToken(token: String) = displays.values.firstOrNull { it.name == token || it.id.toString() == token }
    override fun atBlock(world: String, x: Int, y: Int, z: Int) = displays.values.firstOrNull { it.box.contains(world, x, y, z) }
    override fun mayEditAudio(playerId: UUID, displayId: UUID) = playerId in staff || owners[displayId] == playerId
    override fun isStaff(playerId: UUID) = playerId in staff
    override fun mayUseRemote(playerId: UUID) = playerId in remote
    override fun isDisplayMaterial(blockId: String) = blockId == material
}
