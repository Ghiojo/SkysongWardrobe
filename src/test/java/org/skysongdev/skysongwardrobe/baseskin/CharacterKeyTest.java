package org.skysongdev.skysongwardrobe.baseskin;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CharacterKeyTest {
    private static final UUID PLAYER = UUID.randomUUID();

    @Test
    void thePersonalCharacterHasNoProfileName() {
        CharacterKey personal = CharacterKey.personal(PLAYER);

        assertEquals("", personal.profile());
        assertTrue(personal.isPersonal());
        assertFalse(new CharacterKey(PLAYER, "Default").isPersonal());
    }

    @Test
    void profileNamesKeepTheirCase() {
        assertFalse(new CharacterKey(PLAYER, "Mage").equals(new CharacterKey(PLAYER, "mage")));
    }

    @Test
    void neitherPartMayBeMissing() {
        assertThrows(NullPointerException.class, () -> new CharacterKey(null, "Mage"));
        assertThrows(NullPointerException.class, () -> new CharacterKey(PLAYER, null));
    }
}
