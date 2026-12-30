package io.github.arteltroyard.novaaudio.core

import java.util.UUID

/** One block in a world. [world] is the dimension id, such as `minecraft:overworld`. */
data class BlockPoint(val world: String, val x: Int, val y: Int, val z: Int)

/** Who has a permission when no permissions plugin decides it. */
enum class Fallback { EVERYONE, OPERATORS }

/** Someone who runs commands: a player, or the console. Each platform wraps its own type. */
interface Actor {
    /** `null` for the console and command blocks, which may do everything. */
    val playerId: UUID?

    /** The block the player looks at, up to [TARGET_DISTANCE] blocks away. */
    val target: BlockPoint?

    fun hasPermission(node: String, fallback: Fallback): Boolean

    fun send(text: String)

    /** Sends [text] with [buttons] on the line below. */
    fun send(text: String, buttons: List<ChatButton>)

    companion object {
        /** The same reach as `this` in `/display` commands. */
        const val TARGET_DISTANCE = 32.0
    }
}

/** A player who can hear speakers, the block they are in, and the newest [SoundPointCodec] format their game reads. */
data class Listener(val playerId: UUID, val position: BlockPoint, val format: Int = SoundPointCodec.CURRENT)

/** A word in a chat message that runs [command] when clicked. [hint] shows while pointing at it. */
data class ChatButton(val label: String, val command: String, val hint: String)

/** What the core needs from the server it runs on. Used on the server thread. */
interface Platform {
    /** The block id at [point], such as `minecraft:gray_concrete`, or `null` when that place isn't loaded. */
    fun blockAt(point: BlockPoint): String?

    /** The online player with [playerId], or `null`. */
    fun player(playerId: UUID): Actor?

    /** The name of the online player with [playerId], or `null`. */
    fun playerName(playerId: UUID): String?

    /** How many blocks away a display can be while a player's game still loads it. */
    val loadDistance: Double

    /** Every online player whose game has Nova Audio, so can use sound points. */
    fun listeners(): List<Listener>

    /** Sends [data], written in [format], to [ClientSpeakers.receive] in the game of the player with [playerId]. */
    fun sendSoundPoints(playerId: UUID, data: ByteArray, format: Int)
}
