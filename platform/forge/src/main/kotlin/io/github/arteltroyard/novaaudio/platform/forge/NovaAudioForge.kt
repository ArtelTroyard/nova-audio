package io.github.arteltroyard.novaaudio.platform.forge

import io.github.arteltroyard.novaaudio.core.ClientSpeakers
import io.github.arteltroyard.novaaudio.core.SoundPointCodec
import io.github.arteltroyard.novaaudio.platform.minecraft.AudioMod
import io.github.arteltroyard.novaaudio.platform.minecraft.Network
import io.github.arteltroyard.novaaudio.platform.minecraft.audioId
import io.netty.buffer.Unpooled
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket
import net.minecraft.server.level.ServerPlayer
import net.minecraftforge.client.event.ClientPlayerNetworkEvent
import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.event.RegisterCommandsEvent
import net.minecraftforge.event.TickEvent
import net.minecraftforge.event.entity.player.PlayerEvent
import net.minecraftforge.event.server.ServerStartedEvent
import net.minecraftforge.event.server.ServerStoppingEvent
import net.minecraftforge.fml.common.Mod
import net.minecraftforge.fml.loading.FMLEnvironment
import net.minecraftforge.fml.loading.FMLPaths
import net.minecraftforge.network.NetworkEvent
import net.minecraftforge.network.NetworkRegistry
import net.minecraftforge.network.event.EventNetworkChannel
import net.minecraftforge.server.ServerLifecycleHooks

/** Starts Nova Audio on Forge, on a dedicated server and in a singleplayer world. */
@Mod("novaaudio")
class NovaAudioForge {
    init {
        ForgeNetwork.registerChannels()
        val audio = AudioMod(FMLPaths.CONFIGDIR.get(), ForgeNetwork)

        val events = MinecraftForge.EVENT_BUS
        events.on<RegisterCommandsEvent> { it.dispatcher.register(audio.command()) }
        events.on<ServerStartedEvent> { audio.started(it.server) }
        events.on<ServerStoppingEvent> { audio.stopping() }
        events.on<PlayerEvent.PlayerLoggedOutEvent> { audio.left(it.entity.uuid) }
        events.on<TickEvent.ServerTickEvent> { event ->
            val server = ServerLifecycleHooks.getCurrentServer()
            if (event.phase == TickEvent.Phase.END && server != null) audio.tick(server)
        }
        ForgeBlockEvents.register(events, audio.blocks)

        if (FMLEnvironment.dist.isClient) ForgeClient.register()
    }
}

/** On its own, so a server never loads the client's classes. */
private object ForgeClient {
    /** Forgets the speakers of the last server. Nova Display reads the ones that the server sent. */
    fun register() {
        //? if >=1.19 {
        MinecraftForge.EVENT_BUS.on<ClientPlayerNetworkEvent.LoggingIn> { ClientSpeakers.clear() }
        MinecraftForge.EVENT_BUS.on<ClientPlayerNetworkEvent.LoggingOut> { ClientSpeakers.clear() }
        //?} else
        /*MinecraftForge.EVENT_BUS.on<ClientPlayerNetworkEvent.LoggedInEvent> { ClientSpeakers.clear() }
        MinecraftForge.EVENT_BUS.on<ClientPlayerNetworkEvent.LoggedOutEvent> { ClientSpeakers.clear() }*/
    }
}

object ForgeNetwork : Network {
    private const val PROTOCOL = "1"
    private val channels = HashMap<String, EventNetworkChannel>()

    /** Optional, so players and servers without Nova Audio can still connect. */
    fun registerChannels() = SoundPointCodec.CHANNELS.values.forEach { name ->
        val accepts = NetworkRegistry.acceptMissingOr(PROTOCOL)
        channels[name] = NetworkRegistry.newEventChannel(audioId(name), { PROTOCOL }, accepts, accepts).also {
            it.addListener<NetworkEvent.ServerCustomPayloadEvent> { event ->
                val payload = event.payload ?: return@addListener
                val data = ByteArray(payload.readableBytes()).also { payload.readBytes(it) }
                val context = event.source.get()
                // This runs on the network thread. On the game's own, it can't get ahead of the clear on joining.
                context.enqueueWork { ClientSpeakers.receive(data) }
                context.packetHandled = true
            }
        }
    }

    override fun format(player: ServerPlayer): Int? =
        SoundPointCodec.newestFormat { channels.getValue(it).isRemotePresent(player.connection.connection) }

    override fun send(player: ServerPlayer, data: ByteArray, format: Int) = player.connection.send(
        ClientboundCustomPayloadPacket(audioId(SoundPointCodec.CHANNELS.getValue(format)), FriendlyByteBuf(Unpooled.wrappedBuffer(data))),
    )
}
