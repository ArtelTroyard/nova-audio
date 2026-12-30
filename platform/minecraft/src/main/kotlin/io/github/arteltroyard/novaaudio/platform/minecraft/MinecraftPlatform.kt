package io.github.arteltroyard.novaaudio.platform.minecraft

import io.github.arteltroyard.novaaudio.core.Actor
import io.github.arteltroyard.novaaudio.core.BlockPoint
import io.github.arteltroyard.novaaudio.core.ChatButton
import io.github.arteltroyard.novaaudio.core.Fallback
import io.github.arteltroyard.novaaudio.core.Listener
import io.github.arteltroyard.novaaudio.core.Platform
import io.github.arteltroyard.novaaudio.core.SoundPointCodec
import net.minecraft.commands.CommandSourceStack
import net.minecraft.core.BlockPos
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.level.ClipContext
import net.minecraft.world.phys.HitResult
import java.util.UUID

/** Reads blocks and players from the running server. [network] is what the loader does its own way. */
class MinecraftPlatform(private val server: MinecraftServer, private val network: Network) : Platform {
    override fun blockAt(point: BlockPoint): String? {
        val level = server.allLevels.firstOrNull { it.id() == point.world } ?: return null
        val pos = BlockPos(point.x, point.y, point.z)
        return if (level.isLoaded(pos)) level.blockId(pos) else null
    }

    override fun player(playerId: UUID): Actor? = server.playerList.getPlayer(playerId)?.let(::PlayerActor)

    override fun playerName(playerId: UUID): String? = server.playerList.getPlayer(playerId)?.name?.string

    /** The distance up to which Nova Display tells players about a display. */
    override val loadDistance: Double
        get() = minOf(server.playerList.viewDistance, server.playerList.simulationDistance) * 16.0

    override fun listeners(): List<Listener> = server.playerList.players.mapNotNull { player ->
        network.format(player)?.let { Listener(player.uuid, player.world().point(player.blockPosition()), it) }
    }

    override fun sendSoundPoints(playerId: UUID, data: ByteArray, format: Int) {
        server.playerList.getPlayer(playerId)?.let { network.send(it, data, format) }
    }
}

/** How a loader sends sound points to a player's game. */
interface Network {
    /** The newest [SoundPointCodec] format that the game of [player] reads, or `null` without Nova Audio. */
    fun format(player: ServerPlayer): Int?

    fun send(player: ServerPlayer, data: ByteArray, format: Int)

    companion object {
        /** Each format has a channel of its own, so the server can see which ones a player's game reads. */
        const val CHANNEL = "speaker_points"

        /** The only one Nova Audio 1.0.0-beta.1 knows. */
        const val FRONT_ONLY_CHANNEL = "sound_points"

        fun channelOf(format: Int): String = if (format == SoundPointCodec.FRONT_ONLY) FRONT_ONLY_CHANNEL else CHANNEL

        /** The newest format in reach, when [hasChannel] says which channels a player's game listens to. */
        inline fun newestFormat(hasChannel: (String) -> Boolean): Int? = when {
            hasChannel(CHANNEL) -> SoundPointCodec.CURRENT
            hasChannel(FRONT_ONLY_CHANNEL) -> SoundPointCodec.FRONT_ONLY
            else -> null
        }
    }
}

/** A player on this server. */
class PlayerActor(private val player: ServerPlayer) : Actor {
    override val playerId: UUID get() = player.uuid

    override val target: BlockPoint?
        get() {
            val eye = player.eyePosition
            val hit = player.world().clip(
                ClipContext(
                    eye, eye.add(player.lookAngle.scale(Actor.TARGET_DISTANCE)),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player,
                ),
            )
            return if (hit.type == HitResult.Type.BLOCK) player.world().point(hit.blockPos) else null
        }

    override fun hasPermission(node: String, fallback: Fallback): Boolean = Permissions.has(player, node, fallback)

    override fun send(text: String) = player.tell(text(text))

    override fun send(text: String, buttons: List<ChatButton>) {
        val message = text(text)
        buttons.forEachIndexed { index, button ->
            // A line of their own keeps four buttons from breaking in the middle of a name.
            message.append(if (index == 0) "\n" else " ").append(
                button(button.label, button.command, button.hint),
            )
        }
        player.tell(message)
    }
}

/** The console, a command block or anything else that runs a command without being a player. */
class ConsoleActor(private val source: CommandSourceStack) : Actor {
    override val playerId: UUID? get() = null
    override val target: BlockPoint? get() = null
    override fun hasPermission(node: String, fallback: Fallback): Boolean = true
    override fun send(text: String) = source.tell(text(text))
    override fun send(text: String, buttons: List<ChatButton>) = send(text)
}

internal fun ServerLevel.point(pos: BlockPos): BlockPoint = BlockPoint(id(), pos.x, pos.y, pos.z)
