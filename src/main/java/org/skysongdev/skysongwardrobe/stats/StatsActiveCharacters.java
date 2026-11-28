package org.skysongdev.skysongwardrobe.stats;

import org.bukkit.entity.Player;
import org.skysongdev.skysongstats.api.Profiles;
import org.skysongdev.skysongwardrobe.baseskin.ActiveCharacters;
import org.skysongdev.skysongwardrobe.baseskin.CharacterKey;

/**
 * The SkysongStats profile a player is playing is their character. A player with no active
 * profile plays their personal character, which never has a base skin while SkysongStats runs.
 */
public final class StatsActiveCharacters implements ActiveCharacters {
    private final Profiles profiles;

    public StatsActiveCharacters(Profiles profiles) {
        this.profiles = profiles;
    }

    @Override
    public CharacterKey active(Player player) {
        return profiles.active(player.getUniqueId())
                .map(character -> new CharacterKey(character.player(), character.profile()))
                .orElseGet(() -> CharacterKey.personal(player.getUniqueId()));
    }
}
