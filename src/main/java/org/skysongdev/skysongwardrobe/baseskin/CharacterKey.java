package org.skysongdev.skysongwardrobe.baseskin;

import java.util.Objects;
import java.util.UUID;

/**
 * One character of a player: the player and one of their SkysongStats profiles. Without
 * SkysongStats every player has one character, their {@link #personal personal} one.
 *
 * @param player  the player's UUID
 * @param profile the SkysongStats profile name, matched exactly with its case; empty for the
 *                personal character, a name SkysongStats never gives a profile
 */
public record CharacterKey(UUID player, String profile) {
    /** The profile name of a player's personal character. */
    public static final String PERSONAL = "";

    public CharacterKey {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(profile, "profile");
    }

    /** The player's only character when SkysongStats isn't installed. */
    public static CharacterKey personal(UUID player) {
        return new CharacterKey(player, PERSONAL);
    }

    /** Whether this is a personal character rather than a SkysongStats profile. */
    public boolean isPersonal() {
        return profile.isEmpty();
    }
}
