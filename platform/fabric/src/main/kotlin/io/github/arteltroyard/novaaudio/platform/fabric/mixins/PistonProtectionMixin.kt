package io.github.arteltroyard.novaaudio.platform.fabric.mixins

import io.github.arteltroyard.novaaudio.platform.minecraft.SpeakerBlocks
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.piston.PistonStructureResolver
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.Shadow
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

/**
 * Pistons can't push or pull the blocks of speakers.
 *
 * Adapted from Nova Display (LGPL-3.0), which is based on Dream Displays by arnodoelinger.
 */
@Suppress("NonJavaMixin")
@Mixin(PistonStructureResolver::class)
open class PistonProtectionMixin {
    @Shadow
    @JvmField
    var level: Level? = null

    @Shadow
    open fun getToPush(): MutableList<BlockPos> = throw AssertionError()

    @Shadow
    open fun getToDestroy(): MutableList<BlockPos> = throw AssertionError()

    @Inject(method = ["resolve"], at = [At("RETURN")], cancellable = true, require = 1)
    open fun novaaudio_keepSpeakers(cir: CallbackInfoReturnable<Boolean>) {
        if (cir.returnValue != true) return
        val serverLevel = level as? ServerLevel ?: return
        val blocks = SpeakerBlocks.current ?: return
        val moved = getToPush() + getToDestroy()
        if (moved.any { blocks.isSpeaker(serverLevel, it) }) cir.returnValue = false
    }
}
