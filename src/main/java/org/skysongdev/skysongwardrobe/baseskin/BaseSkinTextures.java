package org.skysongdev.skysongwardrobe.baseskin;

import org.skysongdev.skysongwardrobe.render.RenderJob;
import org.skysongdev.skysongwardrobe.render.RenderListener;
import org.skysongdev.skysongwardrobe.render.RenderQueue;
import org.skysongdev.skysongwardrobe.render.SignedTexture;
import org.skysongdev.skysongwardrobe.render.TextureCache;
import org.skysongdev.skysongwardrobe.render.WearerKind;
import org.skysongdev.skysongwardrobe.scheduling.TaskRunner;
import org.skysongdev.skysongwardrobe.storage.StorageException;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Signs base skins on their own, so other plugins can show them on player heads, which only
 * take textures Mojang hosts. A base skin is signed through the render queue like an outfit,
 * after every wearer's look, and its texture is kept in the {@link TextureCache} under the hash
 * of its pixels. So a player wearing nothing over that base skin and a head share one upload.
 *
 * <p>Futures complete on the main thread. Register this as the render router's listener for
 * {@link WearerKind#BASE_SKIN}.
 */
public final class BaseSkinTextures implements RenderListener {
    private static final String NO_KEY = "config.yml has no MineSkin API key";

    private final RenderQueue queue;
    private final TextureCache cache;
    private final BooleanSupplier hasApiKey;
    private final TaskRunner tasks;
    private final Logger logger;
    private final Map<String, SignedTexture> known = new ConcurrentHashMap<>();
    private final Map<UUID, Pending> pending = new HashMap<>();
    private final List<BiConsumer<CharacterKey, SignedTexture>> observers = new CopyOnWriteArrayList<>();

    /** A base skin waiting in the queue, and who waits for it. */
    private record Pending(CharacterKey character, String hash, List<CompletableFuture<SignedTexture>> waiters) {
    }

    public BaseSkinTextures(RenderQueue queue, TextureCache cache, BooleanSupplier hasApiKey, TaskRunner tasks,
                            Logger logger) {
        this.queue = queue;
        this.cache = cache;
        this.hasApiKey = hasApiKey;
        this.tasks = tasks;
        this.logger = logger;
    }

    /** Also tells {@code observer}, on the main thread, each time a character's base skin gets signed. */
    public void observe(BiConsumer<CharacterKey, SignedTexture> observer) {
        observers.add(observer);
    }

    /** The render queue key of a character's base skin, the same across restarts. */
    public static UUID jobId(CharacterKey character) {
        return UUID.nameUUIDFromBytes(("skysongwardrobe:base-skin:" + character.player() + ":" + character.profile())
                .getBytes(StandardCharsets.UTF_8));
    }

    /**
     * The base skin's signed texture if it is known here without asking storage, which is the
     * case once it was signed, looked up or {@link #warm}ed since the server started.
     */
    public Optional<SignedTexture> known(ProfileBaseSkin skin) {
        return skin.image().map(TextureCache::hash).map(known::get);
    }

    /** Off the main thread: reads the base skin's signed texture from storage, so {@link #known} has it. */
    public void warm(ProfileBaseSkin skin) {
        skin.image().map(TextureCache::hash).ifPresent(this::stored);
    }

    /**
     * The base skin's signed texture: at once if it was signed before, otherwise once MineSkin
     * signs it. Fails if it isn't a skin, there is no API key, MineSkin refuses it, or the
     * character gets another base skin or none before then.
     */
    public CompletableFuture<SignedTexture> sign(CharacterKey character, ProfileBaseSkin skin) {
        CompletableFuture<SignedTexture> signed = new CompletableFuture<>();
        Optional<BufferedImage> image = skin.image();
        if (image.isEmpty()) {
            signed.completeExceptionally(new IllegalArgumentException("The base skin of " + character
                    + " is not a skin"));
            return signed;
        }
        String hash = TextureCache.hash(image.get());
        SignedTexture memo = known.get(hash);
        if (memo != null) {
            signed.complete(memo);
            return signed;
        }
        tasks.async(() -> {
            Optional<SignedTexture> stored = stored(hash);
            if (stored.isPresent()) {
                tasks.sync(() -> {
                    tell(character, stored.get());
                    signed.complete(stored.get());
                });
            } else if (!hasApiKey.getAsBoolean()) {
                tasks.sync(() -> signed.completeExceptionally(new IllegalStateException(NO_KEY)));
            } else {
                queue(character, image.get(), skin, hash, signed);
            }
        });
        return signed;
    }

    /** Stops signing the character's base skin, for one that was cleared. Whoever waits is told. */
    public void cancel(CharacterKey character) {
        UUID id = jobId(character);
        queue.cancel(id);
        Pending dropped;
        synchronized (this) {
            dropped = pending.remove(id);
        }
        if (dropped != null) {
            fail(dropped, "the base skin of " + character + " was cleared");
        }
    }

    @Override
    public void signed(UUID wearer, WearerKind kind, SignedTexture texture) {
        Pending done;
        synchronized (this) {
            Pending waiting = pending.get(wearer);
            // A newer base skin may have replaced the job while the older one was uploading.
            if (waiting == null || stored(waiting.hash()).isEmpty()) {
                return;
            }
            done = pending.remove(wearer);
        }
        SignedTexture current = known.get(done.hash());
        tasks.sync(() -> {
            tell(done.character(), current);
            done.waiters().forEach(waiter -> waiter.complete(current));
        });
    }

    @Override
    public void failed(UUID wearer, WearerKind kind, String reason) {
        Pending dropped;
        synchronized (this) {
            dropped = pending.remove(wearer);
        }
        if (dropped != null) {
            fail(dropped, reason);
        }
    }

    private void queue(CharacterKey character, BufferedImage image, ProfileBaseSkin skin, String hash,
                       CompletableFuture<SignedTexture> signed) {
        UUID id = jobId(character);
        Pending replaced = null;
        synchronized (this) {
            Pending waiting = pending.get(id);
            if (waiting == null || !waiting.hash().equals(hash)) {
                replaced = waiting;
                waiting = new Pending(character, hash, new ArrayList<>());
                pending.put(id, waiting);
            }
            waiting.waiters().add(signed);
            queue.submit(new RenderJob(id, WearerKind.BASE_SKIN, image, skin.armModel(), hash));
        }
        if (replaced != null) {
            fail(replaced, "the base skin of " + character + " changed before it was signed");
        }
    }

    private Optional<SignedTexture> stored(String hash) {
        SignedTexture memo = known.get(hash);
        if (memo != null) {
            return Optional.of(memo);
        }
        try {
            Optional<SignedTexture> stored = cache.find(hash);
            stored.ifPresent(texture -> known.put(hash, texture));
            return stored;
        } catch (StorageException failed) {
            logger.log(Level.WARNING, "Could not look up a signed base skin", failed);
            return Optional.empty();
        }
    }

    private void tell(CharacterKey character, SignedTexture texture) {
        observers.forEach(observer -> observer.accept(character, texture));
    }

    private void fail(Pending dropped, String reason) {
        tasks.sync(() -> dropped.waiters().forEach(waiter -> waiter.completeExceptionally(
                new IllegalStateException(reason))));
    }
}
