package io.github.arteltroyard.novaaudio.gametest

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.exceptions.CommandSyntaxException
import io.github.arteltroyard.novaaudio.api.NovaAudio
import io.github.arteltroyard.novaaudio.api.SpeakerSide
import io.github.arteltroyard.novaaudio.core.AudioSettings
import io.github.arteltroyard.novaaudio.core.Message
import io.github.arteltroyard.novaaudio.platform.minecraft.AudioCommandTree
import net.fabricmc.fabric.api.event.player.AttackBlockCallback
import net.fabricmc.fabric.api.event.player.UseBlockCallback
import net.fabricmc.fabric.api.gametest.v1.GameTest
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.commands.CommandSource
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.arguments.EntityAnchorArgument
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.gametest.framework.GameTestHelper
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import java.util.UUID
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** Plays the whole way of a speaker with a player in a real world, on a server that also runs Nova Display. */
class SpeakerGameTest {
    private val concrete by lazy { BuiltInRegistries.BLOCK.getValue(Identifier.parse("minecraft:gray_concrete")) }

    @GameTest
    fun selectCreateProtectDelete(helper: GameTestHelper) {
        val level = helper.level
        val bottom = helper.absolutePos(BlockPos(2, 1, 2))
        val top = bottom.above()
        listOf(bottom, top).forEach { level.setBlockAndUpdate(it, concrete.defaultBlockState()) }

        @Suppress("DEPRECATION", "removal")
        val player = helper.makeMockServerPlayerInLevel()
        player.setPos(bottom.x + 0.5, bottom.y.toDouble(), bottom.z + 3.5)
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack(Items.DIAMOND_AXE))
        player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(top))

        val left = AttackBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, bottom, Direction.SOUTH)
        check(left == InteractionResult.SUCCESS) { "Left-click was not used: $left" }
        val hit = BlockHitResult(Vec3.atCenterOf(top), Direction.SOUTH, top, false)
        val right = UseBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, hit)
        check(right == InteractionResult.SUCCESS) { "Right-click was not used: $right" }

        run(player, "audio create left")
        val speaker = NovaAudio.speakers.all().single { it.ownerId == player.uuid }
        check(speaker.side == SpeakerSide.LEFT && speaker.box.minY == bottom.y && speaker.box.maxY == top.y) { "Wrong speaker: $speaker" }

        player.gameMode.destroyBlock(top)
        check(level.getBlockState(top).`is`(concrete)) { "A speaker block could be broken." }

        check(run(player, "audio info this") == 1) { "/audio info this found no speaker." }
        val (found, info) = runFromConsole(level, "audio info ${speaker.id}")
        check(found == 1) { "/audio info failed: $info" }
        listOf("Speaker ${speaker.id}", "Side: front left", "Plays: left channel", "Display: none", "Owner: ${player.name.string}")
            .forEach { check(it in info.lines()) { "/audio info doesn't say '$it': $info" } }

        check(run(player, "audio delete this") == 1) { "/audio delete this failed." }
        check(NovaAudio.speakers.byId(speaker.id) == null) { "The speaker is still there after /audio delete this." }

        player.gameMode.destroyBlock(top)
        check(level.getBlockState(top).isAir) { "The concrete stayed protected after the speaker was deleted." }
        helper.succeed()
    }

    @GameTest(maxTicks = 100)
    fun speakerGoesAwayWithItsBlocks(helper: GameTestHelper) {
        val level = helper.level
        val bottom = helper.absolutePos(BlockPos(2, 1, 2))
        val top = bottom.above()
        listOf(bottom, top).forEach { level.setBlockAndUpdate(it, concrete.defaultBlockState()) }

        @Suppress("DEPRECATION", "removal")
        val player = helper.makeMockServerPlayerInLevel()
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack(Items.DIAMOND_AXE))
        AttackBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, bottom, Direction.SOUTH)
        UseBlockCallback.EVENT.invoker()
            .interact(player, level, InteractionHand.MAIN_HAND, BlockHitResult(Vec3.atCenterOf(top), Direction.SOUTH, top, false))
        run(player, "audio create right")
        val id = NovaAudio.speakers.all().single { it.ownerId == player.uuid }.id

        listOf(bottom, top).forEach { level.setBlockAndUpdate(it, Blocks.AIR.defaultBlockState()) }
        helper.succeedWhen { helper.assertTrue(NovaAudio.speakers.byId(id) == null, "The speaker is still there.") }
    }

    @GameTest
    fun reloadReadsTheConfigAndIsForOperators(helper: GameTestHelper) {
        val level = helper.level
        val block = helper.absolutePos(BlockPos(2, 1, 2))
        level.setBlockAndUpdate(block, concrete.defaultBlockState())
        val player = player(helper)
        val file = FabricLoader.getInstance().configDir.resolve("novaaudio").resolve("config.toml")
        val original = file.readText()
        try {
            val changed = original.replace("base_material = \"minecraft:gray_concrete\"", "base_material = \"minecraft:red_concrete\"")
            check(changed != original) { "The config has no base_material to change." }
            file.writeText(changed)

            // This player isn't an operator, so the command isn't even there.
            check(refuses(player, "audio reload")) { "A player who isn't an operator could use /audio reload." }
            check(leftClick(player, block) == InteractionResult.SUCCESS) { "The config changed without /audio reload." }

            check(runFromConsole(level, "audio reload") == 1 to "Nova Audio's config was reloaded.") { "/audio reload failed." }
            check(leftClick(player, block) == InteractionResult.PASS) { "/audio reload didn't read the new base_material." }

            file.writeText("[speaker")
            val (worked, answer) = runFromConsole(level, "audio reload")
            check(worked == 0 && "The config has a mistake" in answer) { "A broken config was accepted: $answer" }
        } finally {
            file.writeText(original)
            runFromConsole(level, "audio reload")
        }
        check(leftClick(player, block) == InteractionResult.SUCCESS) { "The first config didn't come back." }
        helper.succeed()
    }

    @GameTest
    fun explosionsLeaveSpeakersWhole(helper: GameTestHelper) {
        val level = helper.level
        val bottom = helper.absolutePos(BlockPos(2, 1, 2))
        val id = speaker(helper, bottom)
        val loose = bottom.east(2)
        level.setBlockAndUpdate(loose, concrete.defaultBlockState())

        level.explode(null, bottom.x + 1.5, bottom.y + 0.5, bottom.z + 0.5, 3f, Level.ExplosionInteraction.TNT)
        check(level.getBlockState(loose).isAir) { "The explosion was too weak to prove anything." }
        listOf(bottom, bottom.above()).forEach {
            check(level.getBlockState(it).`is`(concrete)) { "An explosion broke a speaker block." }
        }

        check(NovaAudio.speakers.byId(id) != null) { "The speaker is gone." }
        runFromConsole(level, "audio delete $id")
        level.explode(null, bottom.x + 1.5, bottom.y + 0.5, bottom.z + 0.5, 3f, Level.ExplosionInteraction.TNT)
        check(level.getBlockState(bottom).isAir) { "The concrete stayed protected after the speaker was deleted." }
        helper.succeed()
    }

    /** One piston pushes, a sticky one pulls. Two more do the same to loose concrete, to show that they work. */
    @GameTest(maxTicks = 100)
    fun pistonsLeaveSpeakersWhole(helper: GameTestHelper) {
        val level = helper.level
        val pushed = BlockPos(3, 1, 1)
        val pulled = BlockPos(4, 1, 3)
        speaker(helper, helper.absolutePos(pushed), "left")
        speaker(helper, helper.absolutePos(pulled), "right")
        val loosePushed = BlockPos(3, 1, 5)
        val loosePulled = BlockPos(4, 1, 7)
        listOf(loosePushed, loosePulled).forEach { helper.setBlock(it, concrete) }

        val east = BlockStateProperties.FACING to Direction.EAST
        listOf(pushed, loosePushed).forEach {
            helper.setBlock(it.west(), Blocks.PISTON.defaultBlockState().setValue(east.first, east.second))
            helper.setBlock(it.west(2), Blocks.REDSTONE_BLOCK)
        }
        listOf(pulled, loosePulled).forEach {
            helper.setBlock(it.west(2), Blocks.STICKY_PISTON.defaultBlockState().setValue(east.first, east.second))
            helper.setBlock(it.west(3), Blocks.REDSTONE_BLOCK)
        }
        helper.runAfterDelay(15) {
            listOf(pulled, loosePulled).forEach { helper.setBlock(it.west(3), Blocks.AIR) }
        }
        helper.runAfterDelay(35) {
            helper.assertBlockPresent(concrete, loosePushed.east())
            helper.assertBlockPresent(concrete, loosePulled.west())
            listOf(pushed, pulled).forEach {
                helper.assertBlockPresent(concrete, it)
                helper.assertBlockPresent(concrete, it.above())
            }
            check(level.getBlockState(helper.absolutePos(pulled.west())).isAir) { "The sticky piston didn't pull back." }
            helper.succeed()
        }
    }

    @GameTest
    fun aBlockInTheGapOfASpeakerCanBeBroken(helper: GameTestHelper) {
        val level = helper.level
        val bottom = helper.absolutePos(BlockPos(2, 1, 2))
        speaker(helper, bottom)
        level.setBlockAndUpdate(bottom.above(), Blocks.STONE.defaultBlockState())
        val player = player(helper)
        player.gameMode.destroyBlock(bottom.above())
        check(level.getBlockState(bottom.above()).isAir) { "A block that isn't part of the speaker couldn't be broken." }
        player.gameMode.destroyBlock(bottom)
        check(level.getBlockState(bottom).`is`(concrete)) { "The rest of the speaker could be broken." }
        helper.succeed()
    }

    /** Nova Display listens the same way. When displays are built from gray concrete, those clicks are for it. */
    @GameTest
    fun otherModsGetTheirSelectionClicksFirst(helper: GameTestHelper) {
        val level = helper.level
        val bottom = helper.absolutePos(BlockPos(2, 1, 2))
        listOf(bottom, bottom.above()).forEach { level.setBlockAndUpdate(it, concrete.defaultBlockState()) }
        val player = player(helper)
        var clicks = 0
        AttackBlockCallback.EVENT.register(
            AttackBlockCallback { who, _, _, _, _ -> if (who === player) InteractionResult.SUCCESS.also { clicks++ } else InteractionResult.PASS },
        )
        UseBlockCallback.EVENT.register(
            UseBlockCallback { who, _, _, _ -> if (who === player) InteractionResult.SUCCESS.also { clicks++ } else InteractionResult.PASS },
        )
        leftClick(player, bottom)
        rightClick(player, bottom.above())
        check(clicks == 2) { "Nova Audio took clicks that another mod uses: only $clicks of 2 arrived." }
        check(run(player, "audio create left") == 0) { "The clicks also selected a speaker." }
        helper.succeed()
    }

    /** What the commands answer when the speakers of a world couldn't be read. */
    @GameTest
    fun commandsSayThatNovaAudioIsNotRunning(helper: GameTestHelper) {
        val settings = AudioSettings(FabricLoader.getInstance().configDir.resolve("novaaudio").resolve("config.toml"))
        val dispatcher = CommandDispatcher<CommandSourceStack>()
        dispatcher.register(AudioCommandTree.build(settings) { null })
        val answers = Answers()
        val result = dispatcher.execute("audio help", helper.level.server.createCommandSourceStack().withSource(answers))
        check(result == 0 && answers.text == settings.messages.format(Message.NOT_RUNNING)) { "Wrong answer: $result, ${answers.text}" }
        helper.succeed()
    }

    private fun player(helper: GameTestHelper): ServerPlayer {
        @Suppress("DEPRECATION", "removal")
        val player = helper.makeMockServerPlayerInLevel()
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack(Items.DIAMOND_AXE))
        return player
    }

    /** Builds a speaker on [bottom] the way a player does, and returns its id. */
    private fun speaker(helper: GameTestHelper, bottom: BlockPos, side: String = "left"): UUID {
        listOf(bottom, bottom.above()).forEach { helper.level.setBlockAndUpdate(it, concrete.defaultBlockState()) }
        val player = player(helper)
        leftClick(player, bottom)
        rightClick(player, bottom.above())
        check(run(player, "audio create $side") == 1) { "The speaker wasn't created." }
        return NovaAudio.speakers.all().single { it.ownerId == player.uuid }.id
    }

    private fun leftClick(player: ServerPlayer, pos: BlockPos): InteractionResult =
        AttackBlockCallback.EVENT.invoker().interact(player, player.level(), InteractionHand.MAIN_HAND, pos, Direction.SOUTH)

    private fun rightClick(player: ServerPlayer, pos: BlockPos): InteractionResult = UseBlockCallback.EVENT.invoker()
        .interact(player, player.level(), InteractionHand.MAIN_HAND, BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false))

    /** Runs a command and returns its result: 1 when it worked, 0 when it answered with a mistake. */
    private fun run(player: ServerPlayer, command: String): Int =
        player.level().server.commands.dispatcher.execute(command, player.createCommandSourceStack())

    private fun refuses(player: ServerPlayer, command: String): Boolean = try {
        run(player, command)
        false
    } catch (_: CommandSyntaxException) {
        true
    }

    private fun runFromConsole(level: ServerLevel, command: String): Pair<Int, String> {
        val answers = Answers()
        val result = level.server.commands.dispatcher.execute(command, level.server.createCommandSourceStack().withSource(answers))
        return result to answers.text
    }

    /** Collects what a command says to the console. */
    private class Answers : CommandSource {
        private val lines = ArrayList<String>()
        val text: String get() = lines.joinToString("\n")
        override fun sendSystemMessage(message: Component) { lines += message.string }
        override fun acceptsSuccess() = true
        override fun acceptsFailure() = true
        override fun shouldInformAdmins() = false
    }
}
