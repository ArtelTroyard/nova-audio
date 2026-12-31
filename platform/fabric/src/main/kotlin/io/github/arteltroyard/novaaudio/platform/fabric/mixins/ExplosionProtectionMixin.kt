package io.github.arteltroyard.novaaudio.platform.fabric.mixins

import io.github.arteltroyard.novaaudio.platform.minecraft.SpeakerBlocks
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
//? if >=1.21.11 {
import net.minecraft.world.level.ServerExplosion
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
//?} else
/*import net.minecraft.world.level.Explosion
import net.minecraft.world.level.Level
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo*/
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.Shadow
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject

// Explosions leave the blocks of speakers standing.
// Adapted from Nova Display (LGPL-3.0), which is based on Dream Displays by arnodoelinger.
@Suppress("NonJavaMixin")
//? if >=1.21.11 {
@Mixin(ServerExplosion::class)
open class ExplosionProtectionMixin {
    @Shadow
    open fun level(): ServerLevel = throw AssertionError()

    @Inject(method = ["calculateExplodedPositions"], at = [At("RETURN")], require = 1)
    open fun novaaudio_keepSpeakers(cir: CallbackInfoReturnable<MutableList<BlockPos>>) {
        val blocks = SpeakerBlocks.current ?: return
        cir.returnValue.removeIf { pos -> blocks.isSpeaker(level(), pos) }
    }
}
//?} else
/*@Mixin(Explosion::class)
open class ExplosionProtectionMixin {
    @Shadow
    @JvmField
    var level: Level? = null

    @Shadow
    open fun getToBlow(): MutableList<BlockPos> = throw AssertionError()

    @Inject(method = ["finalizeExplosion"], at = [At("HEAD")], require = 1)
    open fun novaaudio_keepSpeakers(spawnParticles: Boolean, ci: CallbackInfo) {
        val serverLevel = level as? ServerLevel ?: return
        val blocks = SpeakerBlocks.current ?: return
        getToBlow().removeIf { pos -> blocks.isSpeaker(serverLevel, pos) }
    }
}*/
