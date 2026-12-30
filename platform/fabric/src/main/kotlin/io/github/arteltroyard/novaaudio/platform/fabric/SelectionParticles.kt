package io.github.arteltroyard.novaaudio.platform.fabric

import io.github.arteltroyard.novaaudio.api.BlockBox
import io.github.arteltroyard.novaaudio.core.SelectionManager
import io.github.arteltroyard.novaaudio.core.SpeakerRules
import net.minecraft.core.particles.DustParticleOptions
import net.minecraft.server.MinecraftServer
import java.util.UUID

/** Outlines a selection for the player who made it, and the displays its speaker can go to. */
object SelectionParticles {
    private const val SIZE = 0.5f
    private const val MIN_STEPS = 4
    private const val MAX_STEPS = 32

    fun show(server: MinecraftServer, selections: SelectionManager, color: Int) {
        val dust = DustParticleOptions(color, SIZE)
        selections.ready().forEach { (playerId, box) ->
            if (SpeakerRules.hasSpeakerShape(box)) outline(server, playerId, box, dust)
        }
        selections.highlighted().forEach { (playerId, boxes) -> boxes.forEach { outline(server, playerId, it, dust) } }
    }

    private fun outline(server: MinecraftServer, playerId: UUID, box: BlockBox, dust: DustParticleOptions) {
        val player = server.playerList.getPlayer(playerId) ?: return
        val level = player.level()
        if (level.id() != box.world) return
        outline(box) { x, y, z -> level.sendParticles(player, dust, false, false, x, y, z, 1, 0.0, 0.0, 0.0, 0.0) }
    }

    private fun outline(box: BlockBox, point: (Double, Double, Double) -> Unit) {
        val xs = listOf(box.minX.toDouble(), box.maxX + 1.0)
        val ys = listOf(box.minY.toDouble(), box.maxY + 1.0)
        val zs = listOf(box.minZ.toDouble(), box.maxZ + 1.0)
        fun along(ends: List<Double>): List<Double> {
            val length = ends[1] - ends[0]
            val steps = (length * 2).toInt().coerceIn(MIN_STEPS, MAX_STEPS)
            return (0..steps).map { ends[0] + length * it / steps }
        }
        for (x in along(xs)) for (y in ys) for (z in zs) point(x, y, z)
        for (x in xs) for (y in along(ys)) for (z in zs) point(x, y, z)
        for (x in xs) for (y in ys) for (z in along(zs)) point(x, y, z)
    }
}
