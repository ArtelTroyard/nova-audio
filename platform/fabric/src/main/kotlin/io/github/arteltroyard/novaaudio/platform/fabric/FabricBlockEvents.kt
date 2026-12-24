package io.github.arteltroyard.novaaudio.platform.fabric

import io.github.arteltroyard.novaaudio.core.AudioServer
import io.github.arteltroyard.novaaudio.core.AudioSettings
import io.github.arteltroyard.novaaudio.core.Message
import net.fabricmc.fabric.api.event.Event
import net.fabricmc.fabric.api.event.player.AttackBlockCallback
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents
import net.fabricmc.fabric.api.event.player.UseBlockCallback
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

    fun register(settings: AudioSettings, running: () -> AudioServer?) {
        AttackBlockCallback.EVENT.addPhaseOrdering(EARLY, Event.DEFAULT_PHASE)
        AttackBlockCallback.EVENT.register(EARLY, AttackBlockCallback { player, world, hand, pos, _ ->
            val audio = running()
            if (audio == null || hand != InteractionHand.MAIN_HAND || player !is ServerPlayer || world !is ServerLevel) {
                InteractionResult.PASS
            } else {
                used(audio.clicks.leftClick(PlayerActor(player), player.heldItem(), world.point(pos), world.blockId(pos)))
            }
        })

        UseBlockCallback.EVENT.addPhaseOrdering(EARLY, Event.DEFAULT_PHASE)
        UseBlockCallback.EVENT.register(EARLY, UseBlockCallback { player, world, hand, hit ->
            val audio = running()
            if (audio == null || hand != InteractionHand.MAIN_HAND || player !is ServerPlayer || world !is ServerLevel) {
                InteractionResult.PASS
            } else {
                val pos = hit.blockPos
                used(
                    audio.clicks.rightClick(
                        PlayerActor(player), player.heldItem(), player.isShiftKeyDown, world.point(pos), world.blockId(pos),
                    ),
                )
            }
        })

        PlayerBlockBreakEvents.BEFORE.register { world, player, pos, _, _ ->
            val isSpeaker = world is ServerLevel && running()?.speakerAt(world.point(pos)) != null
            if (isSpeaker && player is ServerPlayer) PlayerActor(player).send(settings.messages.format(Message.PROTECTED))
            !isSpeaker
        }
    }

    private fun used(wasUsed: Boolean): InteractionResult = if (wasUsed) InteractionResult.SUCCESS else InteractionResult.PASS

    private fun ServerPlayer.heldItem(): String = BuiltInRegistries.ITEM.getKey(mainHandItem.item).toString()
}
