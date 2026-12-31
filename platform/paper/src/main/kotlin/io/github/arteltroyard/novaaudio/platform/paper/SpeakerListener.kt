package io.github.arteltroyard.novaaudio.platform.paper

import io.github.arteltroyard.novaaudio.core.AudioServer
import io.github.arteltroyard.novaaudio.core.AudioSettings
import io.github.arteltroyard.novaaudio.core.Message
import org.bukkit.block.Block
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockBurnEvent
import org.bukkit.event.block.BlockExplodeEvent
import org.bukkit.event.block.BlockPistonExtendEvent
import org.bukkit.event.block.BlockPistonRetractEvent
import org.bukkit.event.entity.EntityChangeBlockEvent
import org.bukkit.event.entity.EntityExplodeEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.inventory.EquipmentSlot

/** Turns clicks into selections, and keeps speakers from being broken or moved. */
class SpeakerListener(private val audio: AudioServer, private val settings: AudioSettings) : Listener {
    // Runs after other plugins, so a click that Nova Display or a protection plugin took stays theirs.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onClick(event: PlayerInteractEvent) {
        val block = event.clickedBlock ?: return
        if (event.hand != EquipmentSlot.HAND) return
        val player = event.player
        val actor = PlayerActor(player)
        val held = player.inventory.itemInMainHand.type.key.toString()
        val used = when (event.action) {
            Action.LEFT_CLICK_BLOCK -> audio.clicks.leftClick(actor, held, block.point, block.id)
            Action.RIGHT_CLICK_BLOCK -> audio.clicks.rightClick(actor, held, player.isSneaking, block.point, block.id)
            else -> false
        }
        if (used) event.isCancelled = true
    }

    @EventHandler(ignoreCancelled = true)
    fun onBreak(event: BlockBreakEvent) {
        if (!isSpeaker(event.block)) return
        event.isCancelled = true
        PlayerActor(event.player).send(settings.messages.format(Message.PROTECTED))
    }

    @EventHandler(ignoreCancelled = true)
    fun onExplosion(event: EntityExplodeEvent) {
        event.blockList().removeIf(::isSpeaker)
    }

    @EventHandler(ignoreCancelled = true)
    fun onExplosion(event: BlockExplodeEvent) {
        event.blockList().removeIf(::isSpeaker)
    }

    @EventHandler(ignoreCancelled = true)
    fun onPiston(event: BlockPistonExtendEvent) {
        if (event.blocks.any(::isSpeaker)) event.isCancelled = true
    }

    @EventHandler(ignoreCancelled = true)
    fun onPiston(event: BlockPistonRetractEvent) {
        if (event.blocks.any(::isSpeaker)) event.isCancelled = true
    }

    @EventHandler(ignoreCancelled = true)
    fun onBurn(event: BlockBurnEvent) {
        if (isSpeaker(event.block)) event.isCancelled = true
    }

    /** Endermen, withers and falling blocks. */
    @EventHandler(ignoreCancelled = true)
    fun onEntityChange(event: EntityChangeBlockEvent) {
        if (isSpeaker(event.block)) event.isCancelled = true
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        audio.selections.clear(event.player.uniqueId)
        audio.sync.forget(event.player.uniqueId)
    }

    private fun isSpeaker(block: Block): Boolean = audio.protects(block.point, block.id)
}
