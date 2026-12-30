package io.github.arteltroyard.novaaudio.platform.minecraft

import io.github.arteltroyard.novaaudio.core.AudioServer
import io.github.arteltroyard.novaaudio.core.AudioSettings
import io.github.arteltroyard.novaaudio.core.Message
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer

/** What clicks on blocks and changes to blocks mean for speakers. Every loader passes its own events on. */
class SpeakerBlocks(private val settings: AudioSettings, private val running: () -> AudioServer?) {
    /** Returns `true` when the click was used, so the block must not be hit. */
    fun leftClick(player: ServerPlayer, level: ServerLevel, pos: BlockPos): Boolean =
        running()?.clicks?.leftClick(PlayerActor(player), player.heldItem(), level.point(pos), level.blockId(pos)) == true

    /** Returns `true` when the click was used, so nothing else must happen. */
    fun rightClick(player: ServerPlayer, level: ServerLevel, pos: BlockPos): Boolean = running()?.clicks
        ?.rightClick(PlayerActor(player), player.heldItem(), player.isShiftKeyDown, level.point(pos), level.blockId(pos)) == true

    /** Returns `false` when the block is a part of a speaker, after telling [player] why it stays. */
    fun mayBreak(player: ServerPlayer?, level: ServerLevel, pos: BlockPos): Boolean {
        if (!isSpeaker(level, pos)) return true
        player?.let(::PlayerActor)?.send(settings.messages.format(Message.PROTECTED))
        return false
    }

    /** Whether the block at [pos] is a part of a speaker, so nothing may break or move it. */
    fun isSpeaker(level: ServerLevel, pos: BlockPos): Boolean =
        running()?.protects(level.point(pos), level.blockId(pos)) == true

    companion object {
        /** For mixins, which nothing can be passed to. */
        @Volatile
        var current: SpeakerBlocks? = null
            internal set
    }
}
