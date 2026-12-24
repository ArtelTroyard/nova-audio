package io.github.arteltroyard.novaaudio.api.internal

import io.github.arteltroyard.novaaudio.api.SoundPoint
import java.util.UUID

/** The sound points this game knows, by display. Not for other mods. */
object ClientHolder {
    /** Never changed in place, so any thread can read it. */
    @Volatile
    var points: Map<UUID, List<SoundPoint>> = emptyMap()
}
