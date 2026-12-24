package io.github.arteltroyard.novaaudio.platform.fabric

import io.github.arteltroyard.novaaudio.core.Fallback
import net.fabricmc.loader.api.FabricLoader
import net.luckperms.api.LuckPermsProvider
import net.luckperms.api.util.Tristate
import net.minecraft.server.level.ServerPlayer
import net.minecraft.server.players.NameAndId
import java.util.UUID

/**
 * Answers permission checks from LuckPerms when it is installed, the way Nova Display does. A node that
 * LuckPerms doesn't decide falls back to everyone or operators.
 */
object FabricPermissions {
    private val hasLuckPerms by lazy { FabricLoader.getInstance().isModLoaded("luckperms") }

    fun has(player: ServerPlayer, node: String, fallback: Fallback): Boolean =
        fromLuckPerms(player.uuid, node) ?: oldDisplayName(node)?.let { fromLuckPerms(player.uuid, it) } ?: when (fallback) {
            Fallback.EVERYONE -> true
            Fallback.OPERATORS -> player.level().server.playerList.isOp(NameAndId(player.gameProfile))
        }

    /** Nova Display still accepts grants on its old `dreamdisplays.*` names, so they count here too. */
    private fun oldDisplayName(node: String): String? =
        if (node.startsWith("novadisplay.")) "dreamdisplays." + node.removePrefix("novadisplay.") else null

    private fun fromLuckPerms(playerId: UUID, node: String): Boolean? =
        if (hasLuckPerms) LuckPermsCheck.check(playerId, node) else null
}

/** On its own, so the LuckPerms classes only load when the mod is there. */
private object LuckPermsCheck {
    fun check(playerId: UUID, node: String): Boolean? {
        val user = LuckPermsProvider.get().userManager.getUser(playerId) ?: return null
        return when (user.cachedData.permissionData.checkPermission(node)) {
            Tristate.TRUE -> true
            Tristate.FALSE -> false
            Tristate.UNDEFINED -> null
        }
    }
}
