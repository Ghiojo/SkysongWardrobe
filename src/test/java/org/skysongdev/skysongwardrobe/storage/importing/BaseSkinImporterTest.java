package org.skysongdev.skysongwardrobe.storage.importing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinStore;
import org.skysongdev.skysongwardrobe.baseskin.CharacterKey;
import org.skysongdev.skysongwardrobe.baseskin.ProfileBaseSkin;
import org.skysongdev.skysongwardrobe.baseskin.YamlBaseSkinStore;
import org.skysongdev.skysongwardrobe.render.ArmModel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BaseSkinImporterTest {
    @TempDir
    Path folder;

    private static ProfileBaseSkin skin(int seed) {
        return new ProfileBaseSkin(new byte[]{(byte) seed}, ArmModel.SLIM, Instant.ofEpochSecond(seed));
    }

    private BaseSkinStore yaml(String name) {
        return new YamlBaseSkinStore(folder.resolve(name), Logger.getAnonymousLogger());
    }

    private BaseSkinImporter importer(String source, BaseSkinStore target) {
        return new BaseSkinImporter(folder.resolve(source), target, Logger.getAnonymousLogger());
    }

    @Test
    void copiesEveryCharacterTheTargetLacksAndRunsTwiceSafely() throws IOException {
        BaseSkinStore source = yaml("base-skins");
        BaseSkinStore target = yaml("target");
        UUID player = UUID.randomUUID();
        CharacterKey mage = new CharacterKey(player, "Mage");
        source.write(mage, skin(1));
        source.write(new CharacterKey(player, "Rogue"), skin(2));
        source.write(CharacterKey.personal(UUID.randomUUID()), skin(3));
        target.write(mage, skin(9));

        assertEquals(new ImportResult("base skins", 2, 1), importer("base-skins", target).run());
        assertEquals(new ImportResult("base skins", 0, 3), importer("base-skins", target).run());
        assertEquals(Optional.of(skin(9)), target.read(mage));
    }

    @Test
    void otherFilesAreNotPlayersAndAMissingFolderImportsNothing() throws IOException {
        Files.createDirectories(folder.resolve("base-skins"));
        Files.writeString(folder.resolve("base-skins").resolve("notes.yml"), "hello: world\n");

        assertEquals(new ImportResult("base skins", 0, 0), importer("base-skins", yaml("target")).run());
        assertEquals(new ImportResult("base skins", 0, 0), importer("absent", yaml("target")).run());
    }
}
