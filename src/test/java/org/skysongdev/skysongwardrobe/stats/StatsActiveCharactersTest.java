package org.skysongdev.skysongwardrobe.stats;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.skysongdev.skysongstats.api.CharacterId;
import org.skysongdev.skysongstats.api.Profiles;
import org.skysongdev.skysongwardrobe.baseskin.ActiveCharacters;
import org.skysongdev.skysongwardrobe.baseskin.CharacterKey;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StatsActiveCharactersTest {
    private final UUID id = UUID.randomUUID();
    private final Player player = mock(Player.class);
    private final Profiles profiles = mock(Profiles.class);

    StatsActiveCharactersTest() {
        when(player.getUniqueId()).thenReturn(id);
    }

    @Test
    void theActiveProfileIsTheCharacter() {
        when(profiles.active(id)).thenReturn(Optional.of(new CharacterId(id, "Mage")));

        assertEquals(new CharacterKey(id, "Mage"), new StatsActiveCharacters(profiles).active(player));
    }

    @Test
    void noActiveProfileIsThePersonalCharacter() {
        when(profiles.active(id)).thenReturn(Optional.empty());

        assertEquals(CharacterKey.personal(id), new StatsActiveCharacters(profiles).active(player));
    }

    @Test
    void aNamedProfileIsACharacterOnlyIfItExists() {
        when(profiles.exists(new CharacterId(id, "Mage"))).thenReturn(true);

        assertEquals(Optional.of(new CharacterKey(id, "Mage")), new StatsActiveCharacters(profiles).named(player, "Mage"));
        assertEquals(Optional.empty(), new StatsActiveCharacters(profiles).named(player, "Rogue"));
    }

    @Test
    void withoutSkysongStatsNoProfileHasAName() {
        assertEquals(Optional.empty(), ActiveCharacters.PERSONAL.named(player, "Mage"));
    }
}
