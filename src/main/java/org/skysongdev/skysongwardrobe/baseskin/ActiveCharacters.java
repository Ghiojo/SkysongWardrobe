package org.skysongdev.skysongwardrobe.baseskin;

import org.bukkit.entity.Player;

import java.util.Optional;

/**
 * Which character a player is playing now. With SkysongStats it is their active profile;
 * without it, {@link #PERSONAL} gives every player their personal character.
 */
@FunctionalInterface
public interface ActiveCharacters {
    /** Every player plays their personal character, for servers without SkysongStats. */
    ActiveCharacters PERSONAL = player -> CharacterKey.personal(player.getUniqueId());

    /** The character the player is playing now. Main thread only. */
    CharacterKey active(Player player);

    /**
     * The player's character called {@code profile}, empty when they have no such profile.
     * Without SkysongStats there are no profiles, so it is always empty. Main thread only.
     */
    default Optional<CharacterKey> named(Player player, String profile) {
        return Optional.empty();
    }
}
