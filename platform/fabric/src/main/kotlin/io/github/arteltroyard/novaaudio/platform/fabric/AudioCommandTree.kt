package io.github.arteltroyard.novaaudio.platform.fabric

import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.builder.RequiredArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import io.github.arteltroyard.novaaudio.api.SpeakerSide
import io.github.arteltroyard.novaaudio.core.Actor
import io.github.arteltroyard.novaaudio.core.AudioCommands
import io.github.arteltroyard.novaaudio.core.AudioSettings
import io.github.arteltroyard.novaaudio.core.Message
import io.github.arteltroyard.novaaudio.core.word
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.SharedSuggestionProvider
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer

private typealias Source = CommandSourceStack

/** The `/audio` command tree. What the commands do is in [AudioCommands]. */
object AudioCommandTree {
    /** [commands] gives the commands of the running world, or `null` when Nova Audio couldn't start. */
    fun build(settings: AudioSettings, commands: () -> AudioCommands?): LiteralArgumentBuilder<Source> {
        val access = settings.access
        val run = Runner(settings, commands)

        val create = literal("create").requires { access.mayCreate(it.actor()) }
        val display = argument("display").suggests { _, builder ->
            SharedSuggestionProvider.suggest(listOf(AudioCommands.THIS), builder)
        }
        SpeakerSide.entries.forEach { side ->
            create.then(literal(side.word).executes(run { create(it.source.actor(), null, side) }))
            display.then(
                literal(side.word).executes(run { create(it.source.actor(), StringArgumentType.getString(it, "display"), side) }),
            )
        }

        return literal("audio")
            .executes(run { help(it.source.actor()) })
            .then(literal("help").executes(run { help(it.source.actor()) }))
            .then(create.then(display))
            .then(
                literal("delete").requires { access.mayDelete(it.actor()) }.then(
                    speaker(commands).executes(run { delete(it.source.actor(), StringArgumentType.getString(it, "speaker")) }),
                ),
            )
            .then(
                literal("unlink").requires { access.mayDelete(it.actor()) }.then(
                    argument("display").suggests { _, builder ->
                        SharedSuggestionProvider.suggest(listOf(AudioCommands.THIS), builder)
                    }.executes(run { unlink(it.source.actor(), StringArgumentType.getString(it, "display")) }),
                ),
            )
            .then(
                literal("info").requires { access.maySeeInfo(it.actor()) }.then(
                    speaker(commands).executes(run { info(it.source.actor(), StringArgumentType.getString(it, "speaker")) }),
                ),
            )
            .then(
                literal("list").requires { access.mayList(it.actor()) }
                    .executes(run { list(it.source.actor(), 1) })
                    .then(
                        RequiredArgumentBuilder.argument<Source, Int>("page", IntegerArgumentType.integer(1))
                            .executes(run { list(it.source.actor(), IntegerArgumentType.getInteger(it, "page")) }),
                    ),
            )
            .then(literal("reload").requires { access.mayReload(it.actor()) }.executes(run { reload(it.source.actor()) }))
    }

    private class Runner(private val settings: AudioSettings, private val commands: () -> AudioCommands?) {
        operator fun invoke(action: AudioCommands.(CommandContext<Source>) -> Boolean): (CommandContext<Source>) -> Int = { ctx ->
            val current = commands()
            if (current == null) {
                ctx.source.sendFailure(Component.literal(settings.messages.format(Message.NOT_RUNNING)))
                0
            } else if (current.action(ctx)) 1 else 0
        }
    }

    private fun literal(name: String): LiteralArgumentBuilder<Source> = LiteralArgumentBuilder.literal(name)

    private fun argument(name: String): RequiredArgumentBuilder<Source, String> =
        RequiredArgumentBuilder.argument(name, StringArgumentType.word())

    private fun speaker(commands: () -> AudioCommands?): RequiredArgumentBuilder<Source, String> =
        argument("speaker").suggests { ctx, builder ->
            val ids = commands()?.suggestSpeakers(ctx.source.actor()).orEmpty()
            SharedSuggestionProvider.suggest(listOf(AudioCommands.THIS) + ids, builder)
        }

    private fun Source.actor(): Actor = (entity as? ServerPlayer)?.let(::PlayerActor) ?: ConsoleActor(this)
}
