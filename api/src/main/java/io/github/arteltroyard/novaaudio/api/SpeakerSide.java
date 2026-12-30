package io.github.arteltroyard.novaaudio.api;

/**
 * Which place around its display a speaker has, seen by someone facing the screen.
 *
 * <p>Written in Java on purpose: a Kotlin enum has an {@code entries} that returns a type from the Kotlin
 * library, and other mods can't use that type because every mod ships its own renamed copy.
 */
public enum SpeakerSide {
    /** In front, on the left. */
    LEFT,

    /** In front, on the right. */
    RIGHT,

    /** Behind the viewers, on the left. */
    REAR_LEFT,

    /** Behind the viewers, on the right. */
    REAR_RIGHT;

    /** Whether this is behind the viewers. Only {@link SpeakerLayout#SURROUND} plays these. */
    public boolean isRear() {
        return this == REAR_LEFT || this == REAR_RIGHT;
    }

    /** The channel a new speaker in this place plays. */
    public SpeakerChannel getDefaultChannel() {
        return switch (this) {
            case LEFT -> SpeakerChannel.LEFT;
            case RIGHT -> SpeakerChannel.RIGHT;
            case REAR_LEFT -> SpeakerChannel.REAR_LEFT;
            case REAR_RIGHT -> SpeakerChannel.REAR_RIGHT;
        };
    }
}
