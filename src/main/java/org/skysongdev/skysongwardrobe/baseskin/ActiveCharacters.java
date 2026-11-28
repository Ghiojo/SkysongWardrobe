package org.skysongdev.skysongwardrobe.baseskin;

import org.bukkit.entity.Player;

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
}
