package org.skysongdev.skysongwardrobe.baseskin;

import org.skysongdev.skysongwardrobe.storage.AsyncWriter;
import org.skysongdev.skysongwardrobe.storage.StorageException;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every base skin of a player's characters, read once from a {@link BaseSkinStore} and kept
 * until {@link #unload}. Writes go to an {@link AsyncWriter}, so the main thread never waits on
 * disk or a database, and reads go through the same writer, so they see the writes before them.
 */
public final class BaseSkinRepository {
    private final BaseSkinStore store;
    private final AsyncWriter writer;
    private final Map<UUID, Map<String, ProfileBaseSkin>> loaded = new ConcurrentHashMap<>();

    public BaseSkinRepository(BaseSkinStore store, AsyncWriter writer) {
        this.store = store;
        this.writer = writer;
    }

    /**
     * The player's base skins by profile name, read from the store the first time. A first read
     * waits for the store, so players' base skins are read at login and are here before the main
     * thread asks. Throws {@link StorageException} when the store can't be read.
     */
    public Map<String, ProfileBaseSkin> load(UUID player) {
        Map<String, ProfileBaseSkin> cached = loaded.get(player);
        if (cached != null) {
            return Map.copyOf(cached);
        }
        Map<String, ProfileBaseSkin> read;
        try {
            read = writer.submit(() -> store.readAll(player)).join();
        } catch (CompletionException failed) {
            throw new StorageException("Could not read the base skins of " + player, failed.getCause());
        }
        Map<String, ProfileBaseSkin> raced = loaded.putIfAbsent(player, new ConcurrentHashMap<>(read));
        return Map.copyOf(raced != null ? raced : read);
    }

    /** The character's base skin, empty when it has none and the player's own skin is used. */
    public Optional<ProfileBaseSkin> find(CharacterKey character) {
        return Optional.ofNullable(load(character.player()).get(character.profile()));
    }

    /** Sets the character's base skin now and queues saving it. The future fails if the save did. */
    public CompletableFuture<Void> set(CharacterKey character, ProfileBaseSkin skin) {
        cached(character.player()).put(character.profile(), skin);
        return writer.submit(() -> {
            store.write(character, skin);
            return null;
        });
    }

    /** Removes the character's base skin now and queues deleting it. The future fails if the delete did. */
    public CompletableFuture<Void> clear(CharacterKey character) {
        cached(character.player()).remove(character.profile());
        return writer.submit(() -> {
            store.delete(character);
            return null;
        });
    }

    /** Forgets the cached copy, for a player who left; the next load reads the store again. */
    public void unload(UUID player) {
        loaded.remove(player);
    }

    private Map<String, ProfileBaseSkin> cached(UUID player) {
        load(player);
        return loaded.computeIfAbsent(player, key -> new ConcurrentHashMap<>());
    }
}
