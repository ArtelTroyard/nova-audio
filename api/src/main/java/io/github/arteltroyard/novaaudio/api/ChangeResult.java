package io.github.arteltroyard.novaaudio.api;

/**
 * The answer to a change request.
 *
 * <p>Written in Java on purpose: a Kotlin enum has an {@code entries} that returns a type from the Kotlin
 * library, and other mods can't use that type because every mod ships its own renamed copy.
 */
public enum ChangeResult {
    OK,

    /** The speaker or the player isn't there. */
    NOT_FOUND,

    /** The player may not do this. */
    NOT_ALLOWED,
}
