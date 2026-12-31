package io.github.arteltroyard.novaaudio.platform.paper

import com.destroystokyo.paper.event.brigadier.AsyncPlayerSendCommandsEvent
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.tree.ArgumentCommandNode
import com.mojang.brigadier.tree.CommandNode
import io.github.arteltroyard.novaaudio.api.SpeakerSide
import io.github.arteltroyard.novaaudio.core.Actor
import io.github.arteltroyard.novaaudio.core.AudioCommands
import io.github.arteltroyard.novaaudio.core.AudioSettings
import io.github.arteltroyard.novaaudio.core.Message
import io.github.arteltroyard.novaaudio.core.word
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.TabExecutor
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener

/** The subcommands that [actor] may use. */
private fun AudioSettings.subcommands(actor: Actor): List<String> = buildList {
    add("help")
    if (access.mayCreate(actor)) add("create")
    if (access.mayDelete(actor)) addAll(listOf("delete", "unlink"))
    if (access.maySeeInfo(actor)) add("info")
    if (access.mayList(actor)) add("list")
    if (access.mayReload(actor)) add("reload")
}

private val sides = SpeakerSide.entries.map { it.word }

/** The `/audio` command. What the commands do is in [AudioCommands]. */
class AudioCommand(private val settings: AudioSettings, private val commands: () -> AudioCommands?) : TabExecutor {
    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<String>): Boolean {
        val actor = sender.actor
        val audio = commands()
        val name = args.firstOrNull()?.lowercase() ?: "help"
        when {
            audio == null -> actor.send(settings.messages.format(Message.NOT_RUNNING))
            name in ALL && name !in settings.subcommands(actor) -> actor.send(settings.messages.format(Message.NO_PERMISSION))
            else -> if (!audio.run(actor, name, args.drop(1))) audio.help(actor)
        }
        return true
    }

    /** Returns `false` when the command isn't written the right way. */
    private fun AudioCommands.run(actor: Actor, name: String, args: List<String>): Boolean {
        when (name) {
            "help" -> help(actor)
            "create" -> {
                val side = SpeakerSide.entries.firstOrNull { it.word == args.lastOrNull()?.lowercase() }
                if (side == null || args.size > 2) return false
                create(actor, if (args.size == 2) args[0] else null, side)
            }
            "delete" -> delete(actor, args.singleOrNull() ?: return false)
            "unlink" -> unlink(actor, args.singleOrNull() ?: return false)
            "info" -> info(actor, args.singleOrNull() ?: return false)
            "list" -> {
                val page = if (args.isEmpty()) 1 else args.singleOrNull()?.toIntOrNull()?.takeIf { it >= 1 }
                list(actor, page ?: return false)
            }
            "reload" -> reload(actor)
            else -> return false
        }
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, label: String, args: Array<String>): List<String> {
        val actor = sender.actor
        val allowed = settings.subcommands(actor)
        val name = args[0].lowercase()
        val words = when {
            args.size == 1 -> allowed
            name !in allowed -> emptyList()
            name == "create" && args.size == 2 -> sides + AudioCommands.THIS
            name == "create" && args.size == 3 && args[1].lowercase() !in sides -> sides
            name == "unlink" && args.size == 2 -> listOf(AudioCommands.THIS)
            (name == "delete" || name == "info") && args.size == 2 ->
                listOf(AudioCommands.THIS) + commands()?.suggestSpeakers(actor).orEmpty()
            else -> emptyList()
        }
        return words.filter { it.startsWith(args.last(), ignoreCase = true) }
    }

    private companion object {
        val ALL = setOf("help", "create", "delete", "unlink", "info", "list", "reload")
    }
}

/**
 * Tells players' games which subcommands they may use. A plugin command is just free text to them otherwise,
 * and Nova Display's menu only offers a speaker button when the command for it is there.
 */
class CommandSuggestions(private val settings: AudioSettings) : Listener {
    @Suppress("DEPRECATION", "UnstableApiUsage", "UNCHECKED_CAST")
    @EventHandler
    fun onSend(event: AsyncPlayerSendCommandsEvent<*>) {
        // Fires a second time on the server thread, where permissions can be read.
        if (event.isAsynchronous) return
        val audio = (event.commandNode as CommandNode<Any>).getChild("audio") ?: return
        // The free text, which asks the server for suggestions. Each subcommand keeps it for its arguments.
        val text = audio.children.firstOrNull { it is ArgumentCommandNode<*, *> }
        settings.subcommands(PlayerActor(event.player)).forEach { name ->
            val node = LiteralArgumentBuilder.literal<Any>(name).executes { 1 }
            if (name == "create") sides.forEach { node.then(LiteralArgumentBuilder.literal<Any>(it).executes { 1 }) }
            if (text != null && name !in WITHOUT_ARGUMENTS) node.then(text)
            audio.addChild(node.build())
        }
    }

    private companion object {
        val WITHOUT_ARGUMENTS = setOf("help", "reload")
    }
}
