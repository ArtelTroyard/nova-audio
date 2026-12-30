package io.github.arteltroyard.novaaudio.platform.paper

import io.github.arteltroyard.novaaudio.core.Actor
import io.github.arteltroyard.novaaudio.core.BlockPoint
import io.github.arteltroyard.novaaudio.core.ChatButton
import io.github.arteltroyard.novaaudio.core.Fallback
import io.github.arteltroyard.novaaudio.core.Listener
import io.github.arteltroyard.novaaudio.core.Platform
import io.github.arteltroyard.novaaudio.core.SoundPointCodec
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.FluidCollisionMode
import org.bukkit.NamespacedKey
import org.bukkit.World
import org.bukkit.block.Block
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.util.UUID

/** Reads blocks and players from the running server. */
class PaperPlatform(private val plugin: Plugin) : Platform {
    override fun blockAt(point: BlockPoint): String? {
        val world = NamespacedKey.fromString(point.world)?.let(Bukkit::getWorld) ?: return null
        if (!world.isChunkLoaded(point.x shr 4, point.z shr 4)) return null
        return world.getBlockAt(point.x, point.y, point.z).id
    }

    override fun player(playerId: UUID): Actor? = Bukkit.getPlayer(playerId)?.let(::PlayerActor)

    override fun playerName(playerId: UUID): String? = Bukkit.getPlayer(playerId)?.name

    /** The distance up to which Nova Display tells players about a display. */
    override val loadDistance: Double get() = minOf(Bukkit.getViewDistance(), Bukkit.getSimulationDistance()) * 16.0

    override fun listeners(): List<Listener> = Bukkit.getOnlinePlayers().mapNotNull { player ->
        val channels = player.listeningPluginChannels
        SoundPointCodec.newestFormat { "novaaudio:$it" in channels }
            ?.let { Listener(player.uniqueId, player.location.block.point, it) }
    }

    override fun sendSoundPoints(playerId: UUID, data: ByteArray, format: Int) {
        Bukkit.getPlayer(playerId)?.sendPluginMessage(plugin, channel(format), data)
    }

    companion object {
        /** The channel for [format]. */
        fun channel(format: Int): String = "novaaudio:" + SoundPointCodec.CHANNELS.getValue(format)
    }
}

/** A player on this server. */
class PlayerActor(private val player: Player) : Actor {
    override val playerId: UUID get() = player.uniqueId

    override val target: BlockPoint?
        get() = player.rayTraceBlocks(Actor.TARGET_DISTANCE, FluidCollisionMode.NEVER)?.hitBlock?.point

    override fun hasPermission(node: String, fallback: Fallback): Boolean = when {
        player.isPermissionSet(node) -> player.hasPermission(node)
        fallback == Fallback.EVERYONE -> true
        else -> player.isOp
    }

    override fun send(text: String) = player.sendMessage(Component.text(text))

    override fun send(text: String, buttons: List<ChatButton>) {
        val message = Component.text().content(text)
        buttons.forEachIndexed { index, button ->
            // A line of their own keeps four buttons from breaking in the middle of a name.
            message.append(Component.text(if (index == 0) "\n" else " ")).append(
                Component.text("[${button.label}]", NamedTextColor.AQUA)
                    .clickEvent(ClickEvent.runCommand(button.command))
                    .hoverEvent(HoverEvent.showText(Component.text(button.hint))),
            )
        }
        player.sendMessage(message.build())
    }
}

/** The console, a command block or anything else that runs a command without being a player. */
class ConsoleActor(private val sender: CommandSender) : Actor {
    override val playerId: UUID? get() = null
    override val target: BlockPoint? get() = null
    override fun hasPermission(node: String, fallback: Fallback): Boolean = true
    override fun send(text: String) = sender.sendMessage(Component.text(text))
    override fun send(text: String, buttons: List<ChatButton>) = send(text)
}

internal val CommandSender.actor: Actor get() = if (this is Player) PlayerActor(this) else ConsoleActor(this)

/** The dimension id, such as `minecraft:overworld`. */
internal val World.id: String get() = key.toString()

internal val Block.id: String get() = type.key.toString()

internal val Block.point: BlockPoint get() = BlockPoint(world.id, x, y, z)
