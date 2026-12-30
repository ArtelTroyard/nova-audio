package io.github.arteltroyard.novaaudio.platform.minecraft

import io.github.arteltroyard.novaaudio.core.SelectionManager
import io.github.arteltroyard.novaaudio.core.SelectionOutline
import net.minecraft.server.MinecraftServer

/** Outlines a selection for the player who made it, and the displays its speaker can go to. */
object SelectionParticles {
    fun show(server: MinecraftServer, selections: SelectionManager, color: Int) {
        val dust = dust(color, SelectionOutline.PARTICLE_SIZE)
        SelectionOutline.forEach(selections) { playerId, box ->
            val player = server.playerList.getPlayer(playerId) ?: return@forEach
            val level = player.world()
            if (level.id() == box.world) SelectionOutline.along(box) { x, y, z -> level.showParticle(player, dust, x, y, z) }
        }
    }
}
