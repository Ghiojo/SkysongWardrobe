package org.skysongdev.skysongwardrobe.baseskin;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.skysongdev.skysongwardrobe.render.ArmModel;
import org.skysongdev.skysongwardrobe.storage.AsyncWriter;
import org.skysongdev.skysongwardrobe.storage.StorageException;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BaseSkinRepositoryTest {
    private static final ProfileBaseSkin SKIN = new ProfileBaseSkin(new byte[]{1}, ArmModel.SLIM, Instant.EPOCH);
    private static final UUID PLAYER = UUID.randomUUID();
    private static final CharacterKey MAGE = new CharacterKey(PLAYER, "Mage");

    @TempDir
    Path folder;

    private YamlBaseSkinStore store() {
        return new YamlBaseSkinStore(folder, Logger.getAnonymousLogger());
    }

    private BaseSkinRepository repository() {
        return new BaseSkinRepository(store(), AsyncWriter.direct());
    }

    @Test
    void readsWhatTheStoreHasOnce() throws IOException {
        store().write(MAGE, SKIN);
        BaseSkinRepository repository = repository();

        assertEquals(Optional.of(SKIN), repository.find(MAGE));
        store().delete(MAGE);
        assertEquals(Optional.of(SKIN), repository.find(MAGE));
    }

    @Test
    void setAndClearShowAtOnceAndAreSaved() throws IOException {
        BaseSkinRepository repository = repository();

        repository.set(MAGE, SKIN).join();
        assertEquals(Optional.of(SKIN), repository.find(MAGE));
        assertEquals(Optional.of(SKIN), store().read(MAGE));

        repository.clear(MAGE).join();
        assertTrue(repository.find(MAGE).isEmpty());
        assertTrue(store().read(MAGE).isEmpty());
    }

    @Test
    void unloadReadsTheStoreAgain() throws IOException {
        BaseSkinRepository repository = repository();
        repository.find(MAGE);
        store().write(MAGE, SKIN);

        repository.unload(PLAYER);

        assertEquals(Map.of("Mage", SKIN), repository.load(PLAYER));
    }

    @Test
    void aStoreThatCantBeReadThrows() throws IOException {
        BaseSkinStore broken = mock(BaseSkinStore.class);
        when(broken.readAll(any())).thenThrow(new IOException("down"));

        assertThrows(StorageException.class, () -> new BaseSkinRepository(broken, AsyncWriter.direct()).find(MAGE));
    }
}
