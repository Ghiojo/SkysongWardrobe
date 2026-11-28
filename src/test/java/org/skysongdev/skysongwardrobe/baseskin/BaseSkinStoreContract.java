package org.skysongdev.skysongwardrobe.baseskin;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongwardrobe.render.ArmModel;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What every {@link BaseSkinStore} must do. Public, so the SQL store's tests extend it too. */
public abstract class BaseSkinStoreContract {
    protected static final Instant SET = Instant.parse("2026-11-28T18:00:00Z");

    private BaseSkinStore store;

    protected abstract BaseSkinStore emptyStore() throws Exception;

    @BeforeEach
    public void createStore() throws Exception {
        store = emptyStore();
    }

    protected static ProfileBaseSkin skin(int seed, ArmModel arms) {
        return new ProfileBaseSkin(new byte[]{(byte) seed, 2, 3, 4}, arms, SET.plusSeconds(seed));
    }

    @Test
    public void anUnknownCharacterHasNoBaseSkin() throws IOException {
        assertTrue(store.read(new CharacterKey(UUID.randomUUID(), "Mage")).isEmpty());
        assertTrue(store.readAll(UUID.randomUUID()).isEmpty());
    }

    @Test
    public void aWrittenBaseSkinReadsBack() throws IOException {
        CharacterKey mage = new CharacterKey(UUID.randomUUID(), "Mage");
        store.write(mage, skin(1, ArmModel.SLIM));

        assertEquals(Optional.of(skin(1, ArmModel.SLIM)), store.read(mage));
    }

    @Test
    public void writingAgainReplacesIt() throws IOException {
        CharacterKey mage = new CharacterKey(UUID.randomUUID(), "Mage");
        store.write(mage, skin(1, ArmModel.SLIM));
        store.write(mage, skin(2, ArmModel.CLASSIC));

        assertEquals(Optional.of(skin(2, ArmModel.CLASSIC)), store.read(mage));
        assertEquals(1, store.readAll(mage.player()).size());
    }

    @Test
    public void eachProfileHasItsOwn() throws IOException {
        UUID player = UUID.randomUUID();
        store.write(new CharacterKey(player, "Mage"), skin(1, ArmModel.SLIM));
        store.write(new CharacterKey(player, "mage"), skin(2, ArmModel.CLASSIC));
        store.write(new CharacterKey(player, "Sir. Knight"), skin(3, ArmModel.CLASSIC));
        store.write(CharacterKey.personal(player), skin(4, ArmModel.SLIM));
        store.write(new CharacterKey(UUID.randomUUID(), "Mage"), skin(5, ArmModel.SLIM));

        assertEquals(Map.of("Mage", skin(1, ArmModel.SLIM), "mage", skin(2, ArmModel.CLASSIC),
                "Sir. Knight", skin(3, ArmModel.CLASSIC), "", skin(4, ArmModel.SLIM)), store.readAll(player));
    }

    @Test
    public void deleteRemovesOnlyThatProfile() throws IOException {
        UUID player = UUID.randomUUID();
        store.write(new CharacterKey(player, "Mage"), skin(1, ArmModel.SLIM));
        store.write(new CharacterKey(player, "Rogue"), skin(2, ArmModel.CLASSIC));

        store.delete(new CharacterKey(player, "Mage"));
        store.delete(new CharacterKey(player, "Missing"));
        store.delete(new CharacterKey(UUID.randomUUID(), "Rogue"));

        assertEquals(Map.of("Rogue", skin(2, ArmModel.CLASSIC)), store.readAll(player));
    }
}
