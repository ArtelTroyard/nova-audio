package io.github.arteltroyard.novaaudio.api;

/**
 * Which part of the display's stereo sound a speaker plays.
 *
 * <p>Written in Java on purpose: a Kotlin enum has an {@code entries} that returns a type from the Kotlin
 * library, and other mods can't use that type because every mod ships its own renamed copy.
 */
public enum SpeakerChannel { LEFT, RIGHT, BOTH }
