package io.github.arteltroyard.novaaudio.api

import io.github.arteltroyard.novaaudio.api.internal.AudioHolder
import java.util.UUID

/**
 * Entry point of the Nova Audio API, on the server. [NovaAudioClient] is the one for a player's game.
 *
 * Nova Display connects itself with [connectDisplays]. From then on, Nova Audio tells the games of
 * nearby players where each display's sound should come from:
 * ```
 * NovaAudio.connectDisplays(myDisplayProvider)
 * ```
 *
 * Call everything here on the server thread. No signature uses a Kotlin library type, because both
 * mods ship their own renamed copy of the Kotlin library.
 */
object NovaAudio {
    /** `true` while a world is running and [speakers] can be used. */
    @JvmStatic
    val isAvailable: Boolean get() = AudioHolder.backend != null

    /**
     * Every speaker on this server.
     *
     * @throws IllegalStateException while [isAvailable] is `false`.
     */
    @JvmStatic
    val speakers: Speakers
        get() = AudioHolder.backend?.speakers
            ?: throw IllegalStateException("Nova Audio is not running yet. Use NovaAudio.onReady.")

    /** Runs [action] now if Nova Audio is running, otherwise once, when the next world has started. */
    @JvmStatic
    fun onReady(action: Runnable): Unit = AudioHolder.whenReady(action)

    /**
     * Tells Nova Audio about the displays on this server. Can be called before a world runs, and
     * stays connected until the returned handle is closed.
     *
     * @throws IllegalStateException when a provider is connected already.
     */
    @JvmStatic
    fun connectDisplays(provider: DisplayProvider): AutoCloseable = AudioHolder.connect(provider)

    /** Call this after a display was deleted, so its speakers are deleted too. */
    @JvmStatic
    fun displayRemoved(displayId: UUID) {
        AudioHolder.backend?.displayRemoved(displayId)
    }
}
