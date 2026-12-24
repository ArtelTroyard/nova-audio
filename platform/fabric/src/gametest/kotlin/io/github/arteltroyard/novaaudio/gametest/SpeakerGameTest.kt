package io.github.arteltroyard.novaaudio.gametest

import io.github.arteltroyard.novaaudio.api.NovaAudio
import io.github.arteltroyard.novaaudio.api.SpeakerSide
import net.fabricmc.fabric.api.event.player.AttackBlockCallback
import net.fabricmc.fabric.api.event.player.UseBlockCallback
import net.fabricmc.fabric.api.gametest.v1.GameTest
import net.minecraft.commands.arguments.EntityAnchorArgument
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.gametest.framework.GameTestHelper
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3

/** Plays the whole way of a speaker with a player in a real world, on a server that also runs Nova Display. */
class SpeakerGameTest {
    private val wool by lazy { BuiltInRegistries.BLOCK.getValue(Identifier.parse("minecraft:black_wool")) }

    @GameTest
    fun selectCreateProtectDelete(helper: GameTestHelper) {
        val level = helper.level
        val bottom = helper.absolutePos(BlockPos(2, 1, 2))
        val top = bottom.above()
        listOf(bottom, top).forEach { level.setBlockAndUpdate(it, wool.defaultBlockState()) }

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
        check(level.getBlockState(top).`is`(wool)) { "A speaker block could be broken." }

        // This player isn't an operator.
        run(player, "audio reload")
        run(player, "audio info this")
        run(player, "audio delete this")
        check(NovaAudio.speakers.byId(speaker.id) == null) { "The speaker is still there after /audio delete this." }

        player.gameMode.destroyBlock(top)
        check(level.getBlockState(top).isAir) { "The wool stayed protected after the speaker was deleted." }
        helper.succeed()
    }

    @GameTest(maxTicks = 100)
    fun speakerGoesAwayWithItsBlocks(helper: GameTestHelper) {
        val level = helper.level
        val bottom = helper.absolutePos(BlockPos(2, 1, 2))
        val top = bottom.above()
        listOf(bottom, top).forEach { level.setBlockAndUpdate(it, wool.defaultBlockState()) }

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

    private fun run(player: ServerPlayer, command: String) =
        player.level().server.commands.performPrefixedCommand(player.createCommandSourceStack(), command)
}
