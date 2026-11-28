package org.skysongdev.skysongwardrobe.baseskin;

import org.bukkit.entity.Player;
import org.skysongdev.skysongwardrobe.storage.StorageException;

import java.util.Optional;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Finds the character a player is playing and the base skin it wears, if it has one. */
public final class CharacterBaseSkins {
    /** The character being played, and its base skin; empty when the player's own skin is used. */
    public record Selection(CharacterKey character, Optional<ProfileBaseSkin> baseSkin) {
    }

    private final Supplier<ActiveCharacters> characters;
    private final BaseSkinRepository baseSkins;
    private final Logger logger;

    /** @param characters looked up each time, since the SkysongStats hook comes in after rendering starts */
    public CharacterBaseSkins(Supplier<ActiveCharacters> characters, BaseSkinRepository baseSkins, Logger logger) {
        this.characters = characters;
        this.baseSkins = baseSkins;
        this.logger = logger;
    }

    /** Main thread only. A store that can't be read leaves the player on their own skin. */
    public Selection select(Player player) {
        CharacterKey character = characters.get().active(player);
        try {
            return new Selection(character, baseSkins.find(character));
        } catch (StorageException failed) {
            logger.log(Level.WARNING, "Could not read the base skin of " + character + "; using the player's own skin.",
                    failed);
            return new Selection(character, Optional.empty());
        }
    }
}
