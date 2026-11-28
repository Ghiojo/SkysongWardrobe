package org.skysongdev.skysongwardrobe.render;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers the newest look asked for each player, so a skin MineSkin signs late is only put on
 * them while it is still what they should wear. A look signed for a profile the player has since
 * left, or for an outfit they have since changed, is kept in the cache but not applied. A job
 * left from before a restart has no look here and is never applied either: the join render
 * already chose the player's skin.
 */
final class LatestLooks {
    private final TextureCache cache;
    private final Map<UUID, String> waitingFor = new ConcurrentHashMap<>();

    LatestLooks(TextureCache cache) {
        this.cache = cache;
    }

    /** The player's newest look is the one with this hash, waiting in the render queue. */
    void queued(UUID player, String hash) {
        waitingFor.put(player, hash);
    }

    /** The player's newest look was shown at once, so any look still being signed is older. */
    void shown(UUID player) {
        waitingFor.remove(player);
    }

    /** Whether {@code texture} is the player's newest look; once it is, it stops waiting. */
    boolean takeIfLatest(UUID player, SignedTexture texture) {
        String hash = waitingFor.get(player);
        if (hash == null || !cache.find(hash).equals(Optional.of(texture))) {
            return false;
        }
        return waitingFor.remove(player, hash);
    }

    /** Forgets the player, who left. */
    void forget(UUID player) {
        waitingFor.remove(player);
    }
}
