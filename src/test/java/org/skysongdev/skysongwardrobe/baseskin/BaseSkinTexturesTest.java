package org.skysongdev.skysongwardrobe.baseskin;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.skysongdev.skysongwardrobe.render.ArmModel;
import org.skysongdev.skysongwardrobe.render.RenderJob;
import org.skysongdev.skysongwardrobe.render.RenderQueue;
import org.skysongdev.skysongwardrobe.render.RenderRouter;
import org.skysongdev.skysongwardrobe.render.SignResult;
import org.skysongdev.skysongwardrobe.render.SignedTexture;
import org.skysongdev.skysongwardrobe.render.TextureCache;
import org.skysongdev.skysongwardrobe.render.WearerKind;
import org.skysongdev.skysongwardrobe.render.YamlTextureCache;
import org.skysongdev.skysongwardrobe.scheduling.ImmediateTaskRunner;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaseSkinTexturesTest {
    private static final SignedTexture SIGNED = new SignedTexture("value", "signature");
    private static final CharacterKey MAGE = new CharacterKey(UUID.fromString("00000000-0000-0000-0000-00000000000a"),
            "Mage");

    @TempDir
    Path folder;

    private final Deque<SignResult> answers = new ArrayDeque<>();
    private final List<ArmModel> uploads = new ArrayList<>();
    private TextureCache cache;
    private RenderQueue queue;
    private BaseSkinTextures textures;
    private boolean hasKey = true;

    @BeforeEach
    void setUp() {
        cache = YamlTextureCache.load(folder.resolve("texture-cache.yml"));
        RenderRouter router = new RenderRouter();
        queue = RenderQueue.load(folder.resolve("render-queue.yml"), (skin, armModel) -> {
            uploads.add(armModel);
            return answers.removeFirst();
        }, cache, () -> Duration.ZERO, Clock.systemUTC(), router, Logger.getAnonymousLogger());
        textures = new BaseSkinTextures(queue, cache, () -> hasKey, new ImmediateTaskRunner(),
                Logger.getAnonymousLogger());
        router.route(WearerKind.BASE_SKIN, textures);
    }

    private static ProfileBaseSkin skin(int pixel) throws IOException {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, 0xFF000000 | pixel);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(image, "png", png);
        return new ProfileBaseSkin(png.toByteArray(), ArmModel.SLIM, Instant.EPOCH);
    }

    private static String hash(ProfileBaseSkin skin) {
        return TextureCache.hash(skin.image().orElseThrow());
    }

    @Test
    void signsThroughTheQueueWithItsArmModelAndRemembersIt() throws IOException {
        ProfileBaseSkin mage = skin(1);
        CompletableFuture<SignedTexture> signed = textures.sign(MAGE, mage);
        assertTrue(queue.isWaiting(BaseSkinTextures.jobId(MAGE)));
        assertEquals(WearerKind.BASE_SKIN, queue.waiting().getFirst().kind());

        answers.add(new SignResult.Signed(SIGNED));
        queue.runNext();

        assertEquals(SIGNED, signed.join());
        assertEquals(List.of(ArmModel.SLIM), uploads);
        assertEquals(Optional.of(SIGNED), textures.known(mage));
        assertEquals(Optional.of(SIGNED), cache.find(hash(mage)));
    }

    @Test
    void observersHearEachNewlySignedBaseSkinOnce() throws IOException {
        List<String> heard = new ArrayList<>();
        textures.observe((character, texture) -> heard.add(character.profile() + " " + texture.value()));
        ProfileBaseSkin mage = skin(1);
        textures.sign(MAGE, mage);
        textures.sign(MAGE, mage);
        answers.add(new SignResult.Signed(SIGNED));

        queue.runNext();
        textures.sign(MAGE, mage);

        assertEquals(List.of("Mage value"), heard);
    }

    @Test
    void aSkinAlreadyInTheCacheNeedsNoUpload() throws IOException {
        ProfileBaseSkin mage = skin(1);
        cache.put(hash(mage), SIGNED);

        assertEquals(SIGNED, textures.sign(MAGE, mage).join());
        assertFalse(queue.isWaiting(BaseSkinTextures.jobId(MAGE)));
        assertTrue(uploads.isEmpty());
    }

    @Test
    void warmingReadsTheCacheSoItIsKnown() throws IOException {
        ProfileBaseSkin mage = skin(1);
        assertEquals(Optional.empty(), textures.known(mage));
        cache.put(hash(mage), SIGNED);

        textures.warm(mage);

        assertEquals(Optional.of(SIGNED), textures.known(mage));
    }

    @Test
    void withoutAnApiKeyItFailsAtOnce() throws IOException {
        hasKey = false;

        CompletableFuture<SignedTexture> signed = textures.sign(MAGE, skin(1));

        assertTrue(signed.isCompletedExceptionally());
        assertFalse(queue.isWaiting(BaseSkinTextures.jobId(MAGE)));
    }

    @Test
    void somethingThatIsNotASkinFails() {
        ProfileBaseSkin broken = new ProfileBaseSkin(new byte[]{1, 2}, ArmModel.CLASSIC, Instant.EPOCH);

        assertThrows(CompletionException.class, () -> textures.sign(MAGE, broken).join());
    }

    @Test
    void clearingStopsTheUploadAndTellsWhoWaits() throws IOException {
        CompletableFuture<SignedTexture> signed = textures.sign(MAGE, skin(1));

        textures.cancel(MAGE);

        assertTrue(signed.isCompletedExceptionally());
        assertFalse(queue.isWaiting(BaseSkinTextures.jobId(MAGE)));
    }

    @Test
    void aNewerBaseSkinReplacesTheWaitingOne() throws IOException {
        CompletableFuture<SignedTexture> older = textures.sign(MAGE, skin(1));
        ProfileBaseSkin newer = skin(2);
        CompletableFuture<SignedTexture> current = textures.sign(MAGE, newer);

        assertTrue(older.isCompletedExceptionally());
        assertEquals(1, queue.waiting().size());
        answers.add(new SignResult.Signed(SIGNED));
        queue.runNext();
        assertEquals(SIGNED, current.join());
        assertEquals(Optional.of(SIGNED), cache.find(hash(newer)));
    }

    @Test
    void aRefusedUploadFailsWhoWaits() throws IOException {
        CompletableFuture<SignedTexture> signed = textures.sign(MAGE, skin(1));
        answers.add(new SignResult.Failed("bad skin"));

        queue.runNext();

        assertTrue(signed.isCompletedExceptionally());
    }

    @Test
    void wearersGoFirst() throws IOException {
        textures.sign(MAGE, skin(1));
        BufferedImage look = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        UUID mannequin = UUID.randomUUID();
        queue.submit(RenderJob.of(mannequin, WearerKind.MANNEQUIN, look, ArmModel.CLASSIC));
        answers.add(new SignResult.Signed(new SignedTexture("look", "signature")));

        queue.runNext();

        assertFalse(queue.isWaiting(mannequin));
        assertTrue(queue.isWaiting(BaseSkinTextures.jobId(MAGE)));
    }

    @Test
    void eachCharacterHasItsOwnStableQueueKey() {
        assertEquals(BaseSkinTextures.jobId(MAGE), BaseSkinTextures.jobId(new CharacterKey(MAGE.player(), "Mage")));
        assertNotEquals(BaseSkinTextures.jobId(MAGE), BaseSkinTextures.jobId(new CharacterKey(MAGE.player(), "mage")));
        assertNotEquals(MAGE.player(), BaseSkinTextures.jobId(CharacterKey.personal(MAGE.player())));
    }
}
