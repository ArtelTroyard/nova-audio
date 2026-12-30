package io.github.arteltroyard.novaaudio.platform.minecraft

//? if >=26.4 {
import net.minecraft.commands.arguments.IntegerArgument as IntegerArgumentType
import net.minecraft.commands.arguments.StringArgument as StringArgumentType
//?} else
/*import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.arguments.StringArgumentType*/
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.builder.RequiredArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import com.mojang.brigadier.suggestion.Suggestions
import com.mojang.brigadier.suggestion.SuggestionsBuilder
import io.github.arteltroyard.novaaudio.api.SpeakerSide
import io.github.arteltroyard.novaaudio.core.Actor
import io.github.arteltroyard.novaaudio.core.AudioCommands
import io.github.arteltroyard.novaaudio.core.AudioSettings
import io.github.arteltroyard.novaaudio.core.Message
import io.github.arteltroyard.novaaudio.core.word
import net.minecraft.commands.CommandSourceStack
//? if >=26.4 {
import com.mojang.brigadier.suggestion.SuggestionProvider
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion
//?}
import net.minecraft.server.level.ServerPlayer
import java.util.concurrent.CompletableFuture

private typealias Source = CommandSourceStack

/** The `/audio` command tree. What the commands do is in [AudioCommands]. */
object AudioCommandTree {
    /** [commands] gives the commands of the running world, or `null` when Nova Audio couldn't start. */
    fun build(settings: AudioSettings, commands: () -> AudioCommands?): LiteralArgumentBuilder<Source> {
        val access = settings.access
        val run = Runner(settings, commands)

        val create = literal("create").shownTo { access.mayCreate(it) }
        val display = argument("display").suggesting { listOf(AudioCommands.THIS) }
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
                literal("delete").shownTo { access.mayDelete(it) }.then(
                    speaker(commands).executes(run { delete(it.source.actor(), StringArgumentType.getString(it, "speaker")) }),
                ),
            )
            .then(
                literal("unlink").shownTo { access.mayDelete(it) }.then(
                    argument("display").suggesting { listOf(AudioCommands.THIS) }
                        .executes(run { unlink(it.source.actor(), StringArgumentType.getString(it, "display")) }),
                ),
            )
            .then(
                literal("info").shownTo { access.maySeeInfo(it) }.then(
                    speaker(commands).executes(run { info(it.source.actor(), StringArgumentType.getString(it, "speaker")) }),
                ),
            )
            .then(
                literal("list").shownTo { access.mayList(it) }
                    .executes(run { list(it.source.actor(), 1) })
                    .then(
                        RequiredArgumentBuilder.argument<Source, Int>("page", IntegerArgumentType.integer(1))
                            .executes(run { list(it.source.actor(), IntegerArgumentType.getInteger(it, "page")) }),
                    ),
            )
            .then(literal("reload").shownTo { access.mayReload(it) }.executes(run { reload(it.source.actor()) }))
    }

    private class Runner(private val settings: AudioSettings, private val commands: () -> AudioCommands?) {
        operator fun invoke(action: AudioCommands.(CommandContext<Source>) -> Boolean): (CommandContext<Source>) -> Int = { ctx ->
            val current = commands()
            if (current == null) {
                ctx.source.sendFailure(text(settings.messages.format(Message.NOT_RUNNING)))
                0
            } else if (current.action(ctx)) 1 else 0
        }
    }

    private fun literal(name: String): LiteralArgumentBuilder<Source> = LiteralArgumentBuilder.literal(name)

    /**
     * Hides a subcommand from players who may not use it. Minecraft 26.4 only takes its own permission checks here,
     * so there everyone sees it, and [AudioCommands] still refuses it.
     */
    private fun LiteralArgumentBuilder<Source>.shownTo(may: (Actor) -> Boolean): LiteralArgumentBuilder<Source> =
        //? if >=26.4 {
        this
        //?} else
        /*requires { may(it.actor()) }*/

    private fun argument(name: String): RequiredArgumentBuilder<Source, String> =
        RequiredArgumentBuilder.argument(name, StringArgumentType.word())

    private fun speaker(commands: () -> AudioCommands?): RequiredArgumentBuilder<Source, String> =
        argument("speaker").suggesting { actor -> listOf(AudioCommands.THIS) + commands()?.suggestSpeakers(actor).orEmpty() }

    /** Offers [words] that start with what the player typed so far. */
    @Suppress("UNCHECKED_CAST")
    private fun RequiredArgumentBuilder<Source, String>.suggesting(
        words: (Actor) -> List<String>,
    ): RequiredArgumentBuilder<Source, String> = suggests(
        //? if >=26.4 {
        ServerOnlyCustomSuggestion { server, ctx, builder ->
            val player = ctx.source.entity() as? ServerPlayer
            offer(words(player?.let(::PlayerActor) ?: ConsoleActor(server.createCommandSourceStack(server.overworld()))), builder)
        }.toBrigadier<Any>() as SuggestionProvider<Source>,
        //?} else
        /*{ ctx, builder -> offer(words(ctx.source.actor()), builder) },*/
    )

    private fun offer(words: List<String>, builder: SuggestionsBuilder): CompletableFuture<Suggestions> {
        words.filter { it.startsWith(builder.remaining, ignoreCase = true) }.forEach(builder::suggest)
        return builder.buildFuture()
    }

    private fun Source.actor(): Actor = (entity as? ServerPlayer)?.let(::PlayerActor) ?: ConsoleActor(this)
}
