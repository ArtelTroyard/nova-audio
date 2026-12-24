package io.github.arteltroyard.novaaudio.platform.fabric.mixins

import io.github.arteltroyard.novaaudio.platform.fabric.FabricBlockEvents
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.ServerExplosion
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.Shadow
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

/**
 * Explosions leave the blocks of speakers standing.
 *
 * Adapted from Nova Display (LGPL-3.0), which is based on Dream Displays by arnodoelinger.
 */
@Suppress("NonJavaMixin")
@Mixin(ServerExplosion::class)
open class ExplosionProtectionMixin {
    @Shadow
    open fun level(): ServerLevel = throw AssertionError()

    @Inject(method = ["calculateExplodedPositions"], at = [At("RETURN")], require = 1)
    open fun novaaudio_keepSpeakers(cir: CallbackInfoReturnable<MutableList<BlockPos>>) {
        cir.returnValue.removeIf { pos -> FabricBlockEvents.isSpeakerBlock(level(), pos) }
    }
}
