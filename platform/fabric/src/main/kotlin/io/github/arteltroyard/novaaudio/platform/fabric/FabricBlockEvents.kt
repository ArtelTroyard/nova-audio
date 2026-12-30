package io.github.arteltroyard.novaaudio.platform.fabric

import io.github.arteltroyard.novaaudio.platform.minecraft.SpeakerBlocks
import io.github.arteltroyard.novaaudio.platform.minecraft.audioId
import net.fabricmc.fabric.api.event.Event
import net.fabricmc.fabric.api.event.player.AttackBlockCallback
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents
import net.fabricmc.fabric.api.event.player.UseBlockCallback
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult

/** Passes block clicks and block breaking on to Nova Audio. */
object FabricBlockEvents {
    /** Runs before other mods: Nova Display uses up every sneak + right-click with the selection tool. */
    private val EARLY = audioId("early")

    /** Runs after other mods, so a click on a block that displays are built from goes to Nova Display. */
    private val LATE = audioId("late")

    fun register(blocks: SpeakerBlocks) {
        AttackBlockCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, LATE)
        AttackBlockCallback.EVENT.register(LATE, AttackBlockCallback { player, world, hand, pos, _ ->
            if (hand != InteractionHand.MAIN_HAND || player !is ServerPlayer || world !is ServerLevel) InteractionResult.PASS
            else used(blocks.leftClick(player, world, pos))
        })

        UseBlockCallback.EVENT.addPhaseOrdering(EARLY, Event.DEFAULT_PHASE)
        UseBlockCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, LATE)
        UseBlockCallback.EVENT.register(EARLY, rightClicks(blocks, sneaking = true))
        UseBlockCallback.EVENT.register(LATE, rightClicks(blocks, sneaking = false))

        PlayerBlockBreakEvents.BEFORE.register { world, player, pos, _, _ ->
            world !is ServerLevel || blocks.mayBreak(player as? ServerPlayer, world, pos)
        }
    }

    private fun rightClicks(blocks: SpeakerBlocks, sneaking: Boolean) = UseBlockCallback { player, world, hand, hit ->
        if (hand != InteractionHand.MAIN_HAND || player !is ServerPlayer || world !is ServerLevel ||
            player.isShiftKeyDown != sneaking
        ) InteractionResult.PASS
        else used(blocks.rightClick(player, world, hit.blockPos))
    }

    private fun used(wasUsed: Boolean): InteractionResult = if (wasUsed) InteractionResult.SUCCESS else InteractionResult.PASS
}
