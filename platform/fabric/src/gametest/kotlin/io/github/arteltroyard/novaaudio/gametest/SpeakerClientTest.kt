package io.github.arteltroyard.novaaudio.gametest

import io.github.arteltroyard.novaaudio.api.BlockBox
import io.github.arteltroyard.novaaudio.api.ChangeResult
import io.github.arteltroyard.novaaudio.api.DisplayInfo
import io.github.arteltroyard.novaaudio.api.DisplayProvider
import io.github.arteltroyard.novaaudio.api.NovaAudio
import io.github.arteltroyard.novaaudio.api.NovaAudioClient
import io.github.arteltroyard.novaaudio.api.SpeakerChannel
import io.github.arteltroyard.novaaudio.api.SpeakerMix
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext
import net.fabricmc.fabric.api.event.player.AttackBlockCallback
import net.fabricmc.fabric.api.event.player.UseBlockCallback
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.InteractionHand
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import java.util.UUID

/** Follows a speaker from the server into a real game, up to the answer Nova Display will get there. */
class SpeakerClientTest : FabricClientGameTest {
    private val display = DisplayInfo(
        UUID.randomUUID(), "cinema", BlockBox("minecraft:overworld", -2, -60, -6, 2, -58, -6), linked = false,
    )

    override fun runTest(context: ClientGameTestContext) {
        NovaAudio.connectDisplays(OneDisplay(display)).use {
            context.worldBuilder().create().use { world -> play(context, world) }
            context.waitFor { NovaAudioClient.soundPoints(display.id).isEmpty() }
        }
    }

    private fun play(context: ClientGameTestContext, world: TestSingleplayerContext) {
        context.waitTicks(40)
        val server = world.server
        val bottom = BlockPos(4, -60, -4)
        server.runCommand("gamemode creative @a")
        server.runCommand("tp @a 4.5 -60 0.5")
        server.runCommand("fill 4 -60 -4 4 -59 -4 minecraft:gray_concrete")
        server.runCommand("item replace entity @a weapon.mainhand with minecraft:diamond_axe")
        context.waitTicks(5)
        check(mix() == SpeakerMix.NO_SPEAKERS) { "There is a speaker already: ${mix()}" }

        server.runOnServer<RuntimeException> { running ->
            val player = running.playerList.players.single()
            val hit = BlockHitResult(Vec3.atCenterOf(bottom.above()), Direction.SOUTH, bottom.above(), false)
            AttackBlockCallback.EVENT.invoker().interact(player, player.level(), InteractionHand.MAIN_HAND, bottom, Direction.SOUTH)
            UseBlockCallback.EVENT.invoker().interact(player, player.level(), InteractionHand.MAIN_HAND, hit)
            running.commands.performPrefixedCommand(player.createCommandSourceStack(), "audio create cinema right")
        }
        context.waitFor { NovaAudioClient.soundPoints(display.id).size == 1 }
        val point = NovaAudioClient.soundPoints(display.id).single()
        check(point.channel == SpeakerChannel.RIGHT) { "Wrong channel: $point" }
        check(point.x == 4.5 && point.y == -59.0 && point.z == -3.5) { "Wrong place: $point" }
        check(mix().screenGain == 0.5 && mix().speakers.single().gain == 1.0) { "Wrong mix: ${mix()}" }

        server.runOnServer<RuntimeException> { running ->
            val player = running.playerList.players.single().uuid
            val result = NovaAudio.speakers.setChannel(player, point.speakerId, SpeakerChannel.BOTH)
            check(result == ChangeResult.OK) { "The channel wasn't changed: $result" }
        }
        context.waitFor { NovaAudioClient.soundPoints(display.id).single().channel == SpeakerChannel.BOTH }

        server.runCommand("tp @a 2000 -60 0")
        context.waitFor { NovaAudioClient.soundPoints(display.id).isEmpty() }
        server.runCommand("tp @a 4.5 -60 0.5")
        // The speaker is still there when the world closes, so leaving has to clear it.
        context.waitFor { NovaAudioClient.soundPoints(display.id).size == 1 }
    }

    private fun mix() = NovaAudioClient.mix(display.id, 4.5, -59.0, -2.5) { distance -> if (distance < 32) 1.0 else 0.0 }

    /** Stands in for Nova Display, which doesn't connect itself yet. */
    private class OneDisplay(private val display: DisplayInfo) : DisplayProvider {
        override fun byId(id: UUID) = display.takeIf { it.id == id }
        override fun byToken(token: String) = display.takeIf { it.name == token }
        override fun atBlock(world: String, x: Int, y: Int, z: Int) = display.takeIf { it.box.contains(world, x, y, z) }
        override fun mayEditAudio(playerId: UUID, displayId: UUID) = true
        override fun isStaff(playerId: UUID) = true
        override fun mayUseRemote(playerId: UUID) = true
        override fun isDisplayMaterial(blockId: String) = false
    }
}
