package io.github.arteltroyard.novaaudio.api;

/**
 * Which speakers of a display play for a player.
 *
 * <p>Written in Java on purpose: a Kotlin enum has an {@code entries} that returns a type from the Kotlin
 * library, and other mods can't use that type because every mod ships its own renamed copy.
 */
public enum SpeakerLayout {
    /** The screen and the speakers in front. */
    FRONT,

    /** The screen, the speakers in front and the rear ones. */
    SURROUND,
}
