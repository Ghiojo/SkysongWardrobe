package org.skysongdev.skysongwardrobe.render;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LatestLooksTest {
    private static final SignedTexture NEWEST = new SignedTexture("newest", "sig");
    private static final SignedTexture OLDER = new SignedTexture("older", "sig");
    private static final UUID PLAYER = UUID.randomUUID();

    @TempDir
    Path folder;

    private LatestLooks looks() throws IOException {
        TextureCache cache = YamlTextureCache.load(folder.resolve("cache.yml"));
        cache.put("newest-hash", NEWEST);
        cache.put("older-hash", OLDER);
        return new LatestLooks(cache);
    }

    @Test
    void onlyTheNewestQueuedLookIsTakenAndOnlyOnce() throws IOException {
        LatestLooks looks = looks();
        looks.queued(PLAYER, "older-hash");
        looks.queued(PLAYER, "newest-hash");

        assertFalse(looks.takeIfLatest(PLAYER, OLDER));
        assertTrue(looks.takeIfLatest(PLAYER, NEWEST));
        assertFalse(looks.takeIfLatest(PLAYER, NEWEST));
    }

    @Test
    void aLookShownAtOnceOrAPlayerWhoLeftWaitsForNothing() throws IOException {
        LatestLooks looks = looks();
        looks.queued(PLAYER, "newest-hash");
        looks.shown(PLAYER);
        assertFalse(looks.takeIfLatest(PLAYER, NEWEST));

        looks.queued(PLAYER, "newest-hash");
        looks.forget(PLAYER);
        assertFalse(looks.takeIfLatest(PLAYER, NEWEST));
    }

    @Test
    void aLookNotYetInTheCacheIsNotTaken() throws IOException {
        LatestLooks looks = looks();
        looks.queued(PLAYER, "unsigned-hash");

        assertFalse(looks.takeIfLatest(PLAYER, NEWEST));
    }
}
