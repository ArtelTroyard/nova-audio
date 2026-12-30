package io.github.arteltroyard.novaaudio.api;

/**
 * Which part of the display's sound a speaker plays.
 *
 * <p>Written in Java on purpose: a Kotlin enum has an {@code entries} that returns a type from the Kotlin
 * library, and other mods can't use that type because every mod ships its own renamed copy.
 */
public enum SpeakerChannel {
    LEFT,
    RIGHT,

    /** Left and right mixed together. */
    BOTH,

    /** The room sound of the video, for behind the listener on the left. */
    REAR_LEFT,

    /** The room sound of the video, for behind the listener on the right. */
    REAR_RIGHT;

    /** Whether this is one of the rear channels, which only {@link SpeakerLayout#SURROUND} plays. */
    public boolean isRear() {
        return this == REAR_LEFT || this == REAR_RIGHT;
    }
}
