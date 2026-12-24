package io.github.arteltroyard.novaaudio.api;

/**
 * Which side of its display a speaker belongs to, seen by someone facing the screen.
 *
 * <p>Written in Java on purpose: a Kotlin enum has an {@code entries} that returns a type from the Kotlin
 * library, and other mods can't use that type because every mod ships its own renamed copy.
 */
public enum SpeakerSide {
    LEFT,
    RIGHT;

    /** The channel a new speaker on this side plays. */
    public SpeakerChannel getDefaultChannel() {
        return this == LEFT ? SpeakerChannel.LEFT : SpeakerChannel.RIGHT;
    }
}
