package io.github.arteltroyard.novaaudio.platform.neoforge

import io.github.arteltroyard.novaaudio.core.ClientSpeakers
import io.github.arteltroyard.novaaudio.core.SoundPointCodec
import io.github.arteltroyard.novaaudio.platform.minecraft.AudioMod
import io.github.arteltroyard.novaaudio.platform.minecraft.Network
import io.github.arteltroyard.novaaudio.platform.minecraft.SoundPointsPayload
import io.github.arteltroyard.novaaudio.platform.minecraft.audioId
import net.minecraft.server.level.ServerPlayer
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.Event
import net.neoforged.bus.api.EventPriority
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.common.Mod
import net.neoforged.fml.loading.FMLPaths
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.RegisterCommandsEvent
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.event.server.ServerStartedEvent
import net.neoforged.neoforge.event.server.ServerStoppingEvent
import net.neoforged.neoforge.event.tick.ServerTickEvent
import net.neoforged.neoforge.network.PacketDistributor
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent

/** Starts Nova Audio on NeoForge, on a dedicated server and in a singleplayer world. */
@Mod("novaaudio")
class NovaAudioNeoForge(modBus: IEventBus) {
    init {
        val audio = AudioMod(FMLPaths.CONFIGDIR.get(), NeoForgeNetwork)
        modBus.on<RegisterPayloadHandlersEvent> { NeoForgeNetwork.registerTypes(it) }

        val events = NeoForge.EVENT_BUS
        events.on<RegisterCommandsEvent> { it.dispatcher.register(audio.command()) }
        events.on<ServerStartedEvent> { audio.started(it.server) }
        events.on<ServerStoppingEvent> { audio.stopping() }
        events.on<PlayerEvent.PlayerLoggedOutEvent> { audio.left(it.entity.uuid) }
        events.on<ServerTickEvent.Post> { audio.tick(it.server) }
        NeoForgeBlockEvents.register(events, audio.blocks)
    }
}

/** Forgets the speakers of the last server. Nova Display reads the ones that the server sent. */
@Mod(value = "novaaudio", dist = [Dist.CLIENT])
class NovaAudioNeoForgeClient {
    init {
        NeoForge.EVENT_BUS.on<ClientPlayerNetworkEvent.LoggingIn> { ClientSpeakers.clear() }
        NeoForge.EVENT_BUS.on<ClientPlayerNetworkEvent.LoggingOut> { ClientSpeakers.clear() }
    }
}

object NeoForgeNetwork : Network {
    /** Optional, so players and servers without Nova Audio can still connect. */
    fun registerTypes(event: RegisterPayloadHandlersEvent) {
        val types = event.registrar("1").optional()
        types.playToClient(SoundPointsPayload.TYPE, SoundPointsPayload.CODEC) { payload, _ ->
            ClientSpeakers.receive(payload.data)
        }
        // Servers with Nova Audio 1.0.0-beta.1 only send this one.
        types.playToClient(SoundPointsPayload.FRONT_ONLY_TYPE, SoundPointsPayload.FRONT_ONLY_CODEC) { payload, _ ->
            ClientSpeakers.receive(payload.data)
        }
    }

    override fun format(player: ServerPlayer): Int? = SoundPointCodec.newestFormat { player.connection.hasChannel(audioId(it)) }

    override fun send(player: ServerPlayer, data: ByteArray, format: Int) =
        PacketDistributor.sendToPlayer(player, SoundPointsPayload(data, format))
}

/** Names the event's class, because NeoForge can't read it from a Kotlin function. */
internal inline fun <reified T : Event> IEventBus.on(
    priority: EventPriority = EventPriority.NORMAL, crossinline listener: (T) -> Unit,
) = addListener(priority, false, T::class.java) { listener(it) }
