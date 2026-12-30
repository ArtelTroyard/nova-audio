package io.github.arteltroyard.novaaudio.platform.fabric

import io.github.arteltroyard.novaaudio.core.Actor
import io.github.arteltroyard.novaaudio.core.BlockPoint
import io.github.arteltroyard.novaaudio.core.ChatButton
import io.github.arteltroyard.novaaudio.core.Fallback
import io.github.arteltroyard.novaaudio.core.Listener
import io.github.arteltroyard.novaaudio.core.Platform
import io.github.arteltroyard.novaaudio.core.SoundPointCodec
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.commands.CommandSourceStack
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.ClickEvent
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.HoverEvent
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.level.ClipContext
import net.minecraft.world.phys.HitResult
import java.util.UUID

/** Reads blocks and players from a Fabric server. */
class FabricPlatform(private val server: MinecraftServer) : Platform {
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

    override fun listeners(): List<Listener> = server.playerList.players
        .mapNotNull { player ->
            val format = when {
                ServerPlayNetworking.canSend(player, SoundPointsPayload.TYPE) -> SoundPointCodec.CURRENT
                ServerPlayNetworking.canSend(player, SoundPointsPayload.FRONT_ONLY_TYPE) -> SoundPointCodec.FRONT_ONLY
                else -> return@mapNotNull null
            }
            Listener(player.uuid, player.level().point(player.blockPosition()), format)
        }

    override fun sendSoundPoints(playerId: UUID, data: ByteArray, format: Int) {
        server.playerList.getPlayer(playerId)?.let { ServerPlayNetworking.send(it, SoundPointsPayload(data, format)) }
    }
}

/** A player on a Fabric server. */
class PlayerActor(private val player: ServerPlayer) : Actor {
    override val playerId: UUID get() = player.uuid

    override val target: BlockPoint?
        get() {
            val eye = player.eyePosition
            val hit = player.level().clip(
                ClipContext(
                    eye, eye.add(player.lookAngle.scale(Actor.TARGET_DISTANCE)),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player,
                ),
            )
            return if (hit.type == HitResult.Type.BLOCK) player.level().point(hit.blockPos) else null
        }

    override fun hasPermission(node: String, fallback: Fallback): Boolean = FabricPermissions.has(player, node, fallback)

    override fun send(text: String) = player.sendSystemMessage(Component.literal(text))

    override fun send(text: String, buttons: List<ChatButton>) {
        val message = Component.literal(text)
        buttons.forEachIndexed { index, button ->
            // A line of their own keeps four buttons from breaking in the middle of a name.
            message.append(if (index == 0) "\n" else " ").append(
                Component.literal("[${button.label}]").withStyle { style ->
                    style.withColor(ChatFormatting.AQUA)
                        .withClickEvent(ClickEvent.RunCommand(button.command))
                        .withHoverEvent(HoverEvent.ShowText(Component.literal(button.hint)))
                },
            )
        }
        player.sendSystemMessage(message)
    }
}

/** The console, a command block or anything else that runs a command without being a player. */
class ConsoleActor(private val source: CommandSourceStack) : Actor {
    override val playerId: UUID? get() = null
    override val target: BlockPoint? get() = null
    override fun hasPermission(node: String, fallback: Fallback): Boolean = true
    override fun send(text: String) = source.sendSystemMessage(Component.literal(text))
    override fun send(text: String, buttons: List<ChatButton>) = send(text)
}

internal fun ServerLevel.id(): String = dimension().identifier().toString()

internal fun ServerLevel.point(pos: BlockPos): BlockPoint = BlockPoint(id(), pos.x, pos.y, pos.z)

internal fun ServerLevel.blockId(pos: BlockPos): String = BuiltInRegistries.BLOCK.getKey(getBlockState(pos).block).toString()
