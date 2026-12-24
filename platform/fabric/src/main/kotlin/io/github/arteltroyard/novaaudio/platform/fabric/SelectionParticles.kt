package io.github.arteltroyard.novaaudio.platform.fabric

import io.github.arteltroyard.novaaudio.api.BlockBox
import io.github.arteltroyard.novaaudio.core.SpeakerRules
import net.minecraft.core.particles.DustParticleOptions
import net.minecraft.server.MinecraftServer
import java.util.UUID

/** Outlines a selection for the player who made it, once it has the shape of a speaker. */
object SelectionParticles {
    private const val SIZE = 0.5f
    private const val STEPS = 4

    fun show(server: MinecraftServer, selections: Map<UUID, BlockBox>, color: Int) {
        if (selections.isEmpty()) return
        val dust = DustParticleOptions(color, SIZE)
        selections.forEach { (playerId, box) ->
            val player = server.playerList.getPlayer(playerId) ?: return@forEach
            val level = player.level()
            if (level.id() != box.world || !SpeakerRules.hasSpeakerShape(box)) return@forEach
            outline(box) { x, y, z -> level.sendParticles(player, dust, false, false, x, y, z, 1, 0.0, 0.0, 0.0, 0.0) }
        }
    }

    private fun outline(box: BlockBox, point: (Double, Double, Double) -> Unit) {
        val xs = listOf(box.minX.toDouble(), box.maxX + 1.0)
        val ys = listOf(box.minY.toDouble(), box.maxY + 1.0)
        val zs = listOf(box.minZ.toDouble(), box.maxZ + 1.0)
        fun along(ends: List<Double>) = (0..STEPS).map { ends[0] + (ends[1] - ends[0]) * it / STEPS }
        for (x in along(xs)) for (y in ys) for (z in zs) point(x, y, z)
        for (x in xs) for (y in along(ys)) for (z in zs) point(x, y, z)
        for (x in xs) for (y in ys) for (z in along(zs)) point(x, y, z)
    }
}
