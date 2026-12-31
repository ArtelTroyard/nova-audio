package io.github.arteltroyard.novaaudio.platform.neoforge

import io.github.arteltroyard.novaaudio.platform.minecraft.SpeakerBlocks
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.neoforged.bus.api.EventPriority
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
//? if >=26 {
import net.neoforged.neoforge.event.level.block.BreakBlockEvent
//?} else
/*import net.neoforged.neoforge.event.level.BlockEvent.BreakEvent as BreakBlockEvent*/
import net.neoforged.neoforge.event.level.ExplosionEvent
import net.neoforged.neoforge.event.level.PistonEvent

/** Passes block clicks and changes to blocks on to Nova Audio. */
object NeoForgeBlockEvents {
    fun register(events: IEventBus, blocks: SpeakerBlocks) {
        // Runs after other mods, so a click on a block that displays are built from goes to Nova Display.
        events.on<PlayerInteractEvent.LeftClickBlock>(EventPriority.LOW) { event ->
            val player = event.entity as? ServerPlayer
            val level = event.level as? ServerLevel
            if (player != null && level != null && event.action == PlayerInteractEvent.LeftClickBlock.Action.START &&
                event.hand == InteractionHand.MAIN_HAND && blocks.leftClick(player, level, event.pos)
            ) event.isCanceled = true
        }
        // Runs before other mods: Nova Display uses up every sneak + right-click with the selection tool.
        events.on<PlayerInteractEvent.RightClickBlock>(EventPriority.HIGH) { rightClick(it, blocks, sneaking = true) }
        events.on<PlayerInteractEvent.RightClickBlock>(EventPriority.LOW) { rightClick(it, blocks, sneaking = false) }

        events.on<BreakBlockEvent> { event ->
            val level = event.level as? ServerLevel ?: return@on
            if (!blocks.mayBreak(event.player as? ServerPlayer, level, event.pos)) event.isCanceled = true
        }
        events.on<ExplosionEvent.Detonate> { event ->
            val level = event.level as? ServerLevel ?: return@on
            event.affectedBlocks.removeIf { blocks.isSpeaker(level, it) }
        }
        events.on<PistonEvent.Pre> { event ->
            val level = event.level as? ServerLevel ?: return@on
            val moved = event.structureHelper?.takeIf { it.resolve() } ?: return@on
            if ((moved.toPush + moved.toDestroy).any { blocks.isSpeaker(level, it) }) event.isCanceled = true
        }
    }

    private fun rightClick(event: PlayerInteractEvent.RightClickBlock, blocks: SpeakerBlocks, sneaking: Boolean) {
        val player = event.entity as? ServerPlayer ?: return
        val level = event.level as? ServerLevel ?: return
        if (event.hand != InteractionHand.MAIN_HAND || player.isShiftKeyDown != sneaking) return
        if (!blocks.rightClick(player, level, event.pos)) return
        event.isCanceled = true
        event.cancellationResult = InteractionResult.SUCCESS
    }
}
