package org.skysongdev.skysongwardrobe.baseskin;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongwardrobe.render.ArmModel;
import org.skysongdev.skysongwardrobe.storage.AsyncWriter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CharacterBaseSkinsTest {
    private static final ProfileBaseSkin SKIN = new ProfileBaseSkin(new byte[]{1}, ArmModel.SLIM, Instant.EPOCH);
    private final UUID id = UUID.randomUUID();
    private final Player player = mock(Player.class);

    CharacterBaseSkinsTest() {
        when(player.getUniqueId()).thenReturn(id);
    }

    private static BaseSkinRepository holding(Map<CharacterKey, ProfileBaseSkin> skins) throws IOException {
        BaseSkinStore store = mock(BaseSkinStore.class);
        when(store.readAll(any())).thenAnswer(call -> {
            Map<String, ProfileBaseSkin> found = new java.util.HashMap<>();
            skins.forEach((key, skin) -> {
                if (key.player().equals(call.getArgument(0))) {
                    found.put(key.profile(), skin);
                }
            });
            return found;
        });
        return new BaseSkinRepository(store, AsyncWriter.direct());
    }

    @Test
    void picksTheActiveCharactersBaseSkin() throws IOException {
        CharacterKey mage = new CharacterKey(id, "Mage");
        CharacterBaseSkins skins = new CharacterBaseSkins(() -> p -> mage,
                holding(Map.of(mage, SKIN)), Logger.getAnonymousLogger());

        assertEquals(new CharacterBaseSkins.Selection(mage, Optional.of(SKIN)), skins.select(player));
    }

    @Test
    void aCharacterWithoutOneUsesTheOwnSkin() throws IOException {
        CharacterKey rogue = new CharacterKey(id, "Rogue");
        CharacterBaseSkins skins = new CharacterBaseSkins(() -> p -> rogue,
                holding(Map.of(new CharacterKey(id, "Mage"), SKIN)), Logger.getAnonymousLogger());

        assertEquals(new CharacterBaseSkins.Selection(rogue, Optional.empty()), skins.select(player));
    }

    @Test
    void theActiveCharactersAreLookedUpEachTime() throws IOException {
        ActiveCharacters[] current = {ActiveCharacters.PERSONAL};
        CharacterKey mage = new CharacterKey(id, "Mage");
        CharacterBaseSkins skins = new CharacterBaseSkins(() -> current[0], holding(Map.of()), Logger.getAnonymousLogger());

        assertEquals(CharacterKey.personal(id), skins.select(player).character());
        current[0] = p -> mage;
        assertEquals(mage, skins.select(player).character());
    }

    @Test
    void aStoreThatCantBeReadUsesTheOwnSkin() throws IOException {
        BaseSkinStore broken = mock(BaseSkinStore.class);
        when(broken.readAll(any())).thenThrow(new IOException("down"));
        CharacterBaseSkins skins = new CharacterBaseSkins(() -> ActiveCharacters.PERSONAL,
                new BaseSkinRepository(broken, AsyncWriter.direct()), Logger.getAnonymousLogger());

        assertEquals(Optional.empty(), skins.select(player).baseSkin());
    }
}
