package io.github.arteltroyard.novaaudio.api.internal

import io.github.arteltroyard.novaaudio.api.DisplayProvider
import io.github.arteltroyard.novaaudio.api.Speakers
import java.util.UUID

/** The running side of the API. Not for other mods. */
interface AudioBackend {
    val speakers: Speakers
    fun displayRemoved(displayId: UUID)
}

/** Holds the running backend and the connected display provider. Not for other mods. */
object AudioHolder {
    @Volatile
    var backend: AudioBackend? = null
        private set

    /** Survives a world change, because a game client can start several worlds in a row. */
    @Volatile
    var displays: DisplayProvider? = null
        private set

    private val waiting = ArrayList<Runnable>()

    fun attach(backend: AudioBackend) {
        val ready = synchronized(this) {
            this.backend = backend
            waiting.toList().also { waiting.clear() }
        }
        ready.forEach(Runnable::run)
    }

    fun detach() {
        backend = null
    }

    fun whenReady(action: Runnable) {
        val runNow = synchronized(this) {
            if (backend == null) waiting += action
            backend != null
        }
        if (runNow) action.run()
    }

    fun connect(provider: DisplayProvider): AutoCloseable = synchronized(this) {
        if (displays != null) throw IllegalStateException("A display provider is connected already.")
        displays = provider
        AutoCloseable { synchronized(this) { if (displays === provider) displays = null } }
    }
}
