package org.skysongdev.skysongwardrobe.baseskin;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Reads and writes the base skins of characters. Implementations may block on disk or a
 * database, so call them off the main thread.
 */
public interface BaseSkinStore {

    /** The character's base skin, empty when it has none. */
    Optional<ProfileBaseSkin> read(CharacterKey character) throws IOException;

    /** Every base skin of the player's characters, by profile name; empty when they have none. */
    Map<String, ProfileBaseSkin> readAll(UUID player) throws IOException;

    /** Sets the character's base skin, replacing the one it had. */
    void write(CharacterKey character, ProfileBaseSkin skin) throws IOException;

    /** Removes the character's base skin, if it has one. */
    void delete(CharacterKey character) throws IOException;
}
