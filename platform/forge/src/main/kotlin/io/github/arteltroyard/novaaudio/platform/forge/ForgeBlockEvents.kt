package io.github.arteltroyard.novaaudio.platform.forge

import io.github.arteltroyard.novaaudio.platform.minecraft.SpeakerBlocks
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraftforge.event.entity.player.PlayerInteractEvent
import net.minecraftforge.eventbus.api.Event
import net.minecraftforge.eventbus.api.EventPriority
import net.minecraftforge.eventbus.api.IEventBus
//? if >=1.19 {
import net.minecraftforge.event.level.BlockEvent
import net.minecraftforge.event.level.ExplosionEvent
import net.minecraftforge.event.level.PistonEvent
//?} else
/*import net.minecraftforge.event.world.BlockEvent
import net.minecraftforge.event.world.ExplosionEvent
import net.minecraftforge.event.world.PistonEvent*/

/** Passes block clicks and changes to blocks on to Nova Audio. */
object ForgeBlockEvents {
    fun register(events: IEventBus, blocks: SpeakerBlocks) {
        // Runs after other mods, so a click on a block that displays are built from goes to Nova Display.
        events.on<PlayerInteractEvent.LeftClickBlock>(EventPriority.LOW) { event ->
            val player = event.entity as? ServerPlayer
            val level = event.level as? ServerLevel
            if (player != null && level != null && isStart(event) &&
                event.hand == InteractionHand.MAIN_HAND && blocks.leftClick(player, level, event.pos)
            ) event.isCanceled = true
        }
        // Runs before other mods: Nova Display uses up every sneak + right-click with the selection tool.
        events.on<PlayerInteractEvent.RightClickBlock>(EventPriority.HIGH) { rightClick(it, blocks, sneaking = true) }
        events.on<PlayerInteractEvent.RightClickBlock>(EventPriority.LOW) { rightClick(it, blocks, sneaking = false) }

        events.on<BlockEvent.BreakEvent> { event ->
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

    /** Forge before 1.20 also sends this event when a player stops hitting a block, without saying so. */
    private fun isStart(event: PlayerInteractEvent.LeftClickBlock): Boolean =
        //? if >=1.20 {
        event.action == PlayerInteractEvent.LeftClickBlock.Action.START
        //?} else
        /*true*/
}

//? if <1.19 {
private val BlockEvent.level get() = world
private val ExplosionEvent.level get() = world
private val PistonEvent.level get() = world
private val PlayerInteractEvent.level get() = world
//?}

/** Names the event's class, because Forge can't read it from a Kotlin function. */
internal inline fun <reified T : Event> IEventBus.on(
    priority: EventPriority = EventPriority.NORMAL, crossinline listener: (T) -> Unit,
) = addListener(priority, false, T::class.java) { listener(it) }
