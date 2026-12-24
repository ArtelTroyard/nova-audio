package io.github.arteltroyard.novaaudio.api;

/**
 * Something that happened to a speaker.
 *
 * <p>Written in Java on purpose: a Kotlin enum has an {@code entries} that returns a type from the Kotlin
 * library, and other mods can't use that type because every mod ships its own renamed copy.
 *
 * @param speaker its new state, or its last one when it was removed.
 */
public record SpeakerChange(Type type, Speaker speaker) {
    public enum Type { CREATED, CHANGED, REMOVED }
}
