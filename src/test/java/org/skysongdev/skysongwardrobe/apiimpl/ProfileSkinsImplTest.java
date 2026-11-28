package org.skysongdev.skysongwardrobe.apiimpl;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongwardrobe.SkysongWardrobe;
import org.skysongdev.skysongwardrobe.api.ProfileSkin;
import org.skysongdev.skysongwardrobe.api.ProfileSkins;
import org.skysongdev.skysongwardrobe.api.SignedSkin;
import org.skysongdev.skysongwardrobe.api.SkinChangeResult;
import org.skysongdev.skysongwardrobe.api.SkysongWardrobeApi;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinEditor;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinRepository;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinTextures;
import org.skysongdev.skysongwardrobe.baseskin.CharacterKey;
import org.skysongdev.skysongwardrobe.baseskin.YamlBaseSkinStore;
import org.skysongdev.skysongwardrobe.render.SignedTexture;
import org.skysongdev.skysongwardrobe.scheduling.ImmediateTaskRunner;
import org.skysongdev.skysongwardrobe.storage.AsyncWriter;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProfileSkinsImplTest {
    private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");

    @TempDir
    Path folder;

    private ServerMock server;
    private PlayerMock alice;
    private ProfileSkins skins;
    private final List<Player> rendered = new ArrayList<>();
    private final BaseSkinTextures textures = mock(BaseSkinTextures.class);
    private static final SignedTexture SIGNED = new SignedTexture(Base64.getEncoder().encodeToString(
            "{\"textures\":{\"SKIN\":{\"url\":\"https://textures.minecraft.net/texture/abc\",\"metadata\":{\"model\":\"slim\"}}}}"
                    .getBytes(StandardCharsets.UTF_8)), "signature");
    private static final SignedSkin SIGNED_SKIN = new SignedSkin(SIGNED.value(), "signature",
            URI.create("https://textures.minecraft.net/texture/abc"), true);

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        alice = server.addPlayer("Alice");
        skins = profileSkins(true);
    }

    private ProfileSkins profileSkins(boolean mainThread) {
        CharacterKey mage = new CharacterKey(alice.getUniqueId(), "Mage");
        BaseSkinRepository repository = new BaseSkinRepository(new YamlBaseSkinStore(folder, Logger.getAnonymousLogger()),
                AsyncWriter.direct());
        BaseSkinEditor editor = new BaseSkinEditor(repository, () -> player -> mage, server, new ImmediateTaskRunner(),
                rendered::add, Optional::empty);
        return new ProfileSkinsImpl(new MainThread(() -> mainThread), editor, textures, () -> player -> mage, server,
                Clock.fixed(NOW, ZoneOffset.UTC), Logger.getAnonymousLogger());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private static byte[] skin() throws IOException {
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB), "png", png);
        return png.toByteArray();
    }

    @Test
    void aSetSkinCanBeReadBackAndRendersThePlayedProfile() throws IOException {
        byte[] png = skin();

        assertEquals(SkinChangeResult.CHANGED, skins.set(alice.getUniqueId(), "Mage", png, true));

        ProfileSkin read = skins.get(alice.getUniqueId(), "Mage").orElseThrow();
        assertArrayEquals(png, read.png());
        assertTrue(read.slim());
        assertEquals(NOW, read.setAt());
        assertEquals(List.of(alice), rendered);
    }

    @Test
    void somethingThatIsNotASkinChangesNothing() {
        assertEquals(SkinChangeResult.NOT_A_SKIN, skins.set(alice.getUniqueId(), "Mage", new byte[]{1, 2}, false));
        assertEquals(Optional.empty(), skins.get(alice.getUniqueId(), "Mage"));
        assertEquals(List.of(), rendered);
    }

    @Test
    void clearingTakesTheProfileBackToTheOwnSkin() throws IOException {
        skins.set(alice.getUniqueId(), "Mage", skin(), false);

        assertEquals(SkinChangeResult.CHANGED, skins.clear(alice.getUniqueId(), "Mage"));
        assertEquals(SkinChangeResult.NOTHING_TO_CLEAR, skins.clear(alice.getUniqueId(), "Mage"));
        assertEquals(Optional.empty(), skins.get(alice.getUniqueId(), "Mage"));
    }

    @Test
    void aSignedBaseSkinIsReadyForPlayerHeads() throws IOException {
        skins.set(alice.getUniqueId(), "Mage", skin(), true);
        when(textures.known(any())).thenReturn(Optional.of(SIGNED));

        assertEquals(Optional.of(SIGNED_SKIN), skins.signedTexture(alice.getUniqueId(), "Mage"));
    }

    @Test
    void notSignedYetOrNoBaseSkinIsEmpty() throws IOException {
        when(textures.known(any())).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), skins.signedTexture(alice.getUniqueId(), "Mage"));
        skins.set(alice.getUniqueId(), "Mage", skin(), true);
        assertEquals(Optional.empty(), skins.signedTexture(alice.getUniqueId(), "Mage"));
    }

    @Test
    void requestingSignsTheBaseSkin() throws IOException {
        skins.set(alice.getUniqueId(), "Mage", skin(), true);
        CharacterKey mage = new CharacterKey(alice.getUniqueId(), "Mage");
        when(textures.sign(eq(mage), any())).thenReturn(CompletableFuture.completedFuture(SIGNED));

        assertEquals(SIGNED_SKIN, skins.requestSignedTexture(alice.getUniqueId(), "Mage").join());
    }

    @Test
    void requestingWithoutABaseSkinFails() {
        assertTrue(skins.requestSignedTexture(alice.getUniqueId(), "Mage").isCompletedExceptionally());
        verify(textures, never()).sign(any(), any());
    }

    @Test
    void aValueWithoutASkinIsNotASignedSkin() {
        assertEquals(Optional.empty(), ProfileSkinsImpl.signedSkin(new SignedTexture("e30=", "signature")));
    }

    @Test
    void theActiveProfileIsOnlyKnownWhileOnline() {
        assertEquals(Optional.of("Mage"), skins.activeProfile(alice.getUniqueId()));
        assertEquals(Optional.empty(), skins.activeProfile(UUID.randomUUID()));
    }

    @Test
    void offTheMainThreadIsRefused() {
        ProfileSkins async = profileSkins(false);
        assertThrows(IllegalStateException.class, () -> async.get(alice.getUniqueId(), "Mage"));
        assertThrows(IllegalStateException.class, () -> async.clear(alice.getUniqueId(), "Mage"));
    }

    @Test
    void thePluginOffersItThroughTheApi() {
        MockBukkit.load(SkysongWardrobe.class);
        assertEquals("1.2.0", SkysongWardrobeApi.get().apiVersion());
        assertEquals(Optional.of(ProfileSkins.PERSONAL), SkysongWardrobeApi.get().profileSkins()
                .activeProfile(alice.getUniqueId()));
    }
}
