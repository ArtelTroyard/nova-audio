package io.github.arteltroyard.novaaudio.platform.fabric

import io.github.arteltroyard.novaaudio.core.AudioServer
import io.github.arteltroyard.novaaudio.core.AudioSettings
import io.github.arteltroyard.novaaudio.core.Message
import net.fabricmc.fabric.api.event.Event
import net.fabricmc.fabric.api.event.player.AttackBlockCallback
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents
import net.fabricmc.fabric.api.event.player.UseBlockCallback
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult

/** Passes block clicks and block breaking on to Nova Audio. */
object FabricBlockEvents {
    /** Runs before other mods: Nova Display uses up every sneak + right-click with the selection tool. */
    private val EARLY = Identifier.fromNamespaceAndPath("novaaudio", "early")

    /** Runs after other mods, so a click on a block that displays are built from goes to Nova Display. */
    private val LATE = Identifier.fromNamespaceAndPath("novaaudio", "late")

    private var running: () -> AudioServer? = { null }

    fun register(settings: AudioSettings, running: () -> AudioServer?) {
        this.running = running
        AttackBlockCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, LATE)
        AttackBlockCallback.EVENT.register(LATE, AttackBlockCallback { player, world, hand, pos, _ ->
            val audio = running()
            if (audio == null || hand != InteractionHand.MAIN_HAND || player !is ServerPlayer || world !is ServerLevel) {
                InteractionResult.PASS
            } else {
                used(audio.clicks.leftClick(PlayerActor(player), player.heldItem(), world.point(pos), world.blockId(pos)))
            }
        })

        UseBlockCallback.EVENT.addPhaseOrdering(EARLY, Event.DEFAULT_PHASE)
        UseBlockCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, LATE)
        UseBlockCallback.EVENT.register(EARLY, rightClicks(sneaking = true))
        UseBlockCallback.EVENT.register(LATE, rightClicks(sneaking = false))

        PlayerBlockBreakEvents.BEFORE.register { world, player, pos, _, _ ->
            val isSpeaker = world is ServerLevel && isSpeakerBlock(world, pos)
            if (isSpeaker && player is ServerPlayer) PlayerActor(player).send(settings.messages.format(Message.PROTECTED))
            !isSpeaker
        }
    }

    /** Whether the block at [pos] is a part of a speaker, so nothing may break or move it. */
    fun isSpeakerBlock(level: ServerLevel, pos: BlockPos): Boolean =
        running()?.protects(level.point(pos), level.blockId(pos)) == true

    private fun rightClicks(sneaking: Boolean) = UseBlockCallback { player, world, hand, hit ->
        val audio = running()
        if (audio == null || hand != InteractionHand.MAIN_HAND || player !is ServerPlayer || world !is ServerLevel ||
            player.isShiftKeyDown != sneaking
        ) {
            InteractionResult.PASS
        } else {
            val pos = hit.blockPos
            used(audio.clicks.rightClick(PlayerActor(player), player.heldItem(), sneaking, world.point(pos), world.blockId(pos)))
        }
    }

    private fun used(wasUsed: Boolean): InteractionResult = if (wasUsed) InteractionResult.SUCCESS else InteractionResult.PASS

    private fun ServerPlayer.heldItem(): String = BuiltInRegistries.ITEM.getKey(mainHandItem.item).toString()
}
