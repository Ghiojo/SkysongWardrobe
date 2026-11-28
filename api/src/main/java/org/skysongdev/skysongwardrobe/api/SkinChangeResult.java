package org.skysongdev.skysongwardrobe.api;

/**
 * How a change to a base skin went.
 *
 * @since 1.1.0
 */
public enum SkinChangeResult {
    /** Saved; the player renders again if they are playing that profile. */
    CHANGED,
    /** The bytes are not a 64x64 or 64x32 PNG, so nothing changed. */
    NOT_A_SKIN,
    /** The profile already wears the player's own skin, so there was nothing to clear. */
    NOTHING_TO_CLEAR
}
