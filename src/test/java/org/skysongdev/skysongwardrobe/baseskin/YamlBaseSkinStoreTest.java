package org.skysongdev.skysongwardrobe.baseskin;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.skysongdev.skysongwardrobe.render.ArmModel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class YamlBaseSkinStoreTest extends BaseSkinStoreContract {
    @TempDir
    Path folder;

    @Override
    protected BaseSkinStore emptyStore() {
        return store();
    }

    private YamlBaseSkinStore store() {
        return new YamlBaseSkinStore(folder, Logger.getAnonymousLogger());
    }

    @Test
    void eachPlayerHasOneFileGoneWithTheirLastBaseSkin() throws IOException {
        UUID player = UUID.randomUUID();
        CharacterKey mage = new CharacterKey(player, "Mage");
        store().write(mage, skin(1, ArmModel.SLIM));
        assertTrue(Files.isRegularFile(folder.resolve(player + ".yml")));

        store().delete(mage);

        assertFalse(Files.exists(folder.resolve(player + ".yml")));
    }

    @Test
    void aBrokenEntryIsSkippedAndKeptWhenOthersAreSaved() throws IOException {
        UUID player = UUID.randomUUID();
        Path file = folder.resolve(player + ".yml");
        Files.writeString(file, "skins:\n- profile: Broken\n  arms: wide\n  set-at: x\n  png: AQID\n");

        store().write(new CharacterKey(player, "Mage"), skin(1, ArmModel.SLIM));

        assertEquals(Map.of("Mage", skin(1, ArmModel.SLIM)), store().readAll(player));
        assertTrue(Files.readString(file).contains("profile: Broken"));
    }
}
