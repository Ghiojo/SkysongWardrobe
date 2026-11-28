package org.skysongdev.skysongwardrobe.baseskin;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongwardrobe.api.event.ProfileSkinChangeEvent;
import org.skysongdev.skysongwardrobe.render.ArmModel;
import org.skysongdev.skysongwardrobe.scheduling.ImmediateTaskRunner;
import org.skysongdev.skysongwardrobe.storage.AsyncWriter;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BaseSkinEditorTest {
    private static final ProfileBaseSkin SKIN = new ProfileBaseSkin(new byte[]{1}, ArmModel.CLASSIC, Instant.EPOCH);

    @TempDir
    Path folder;

    private ServerMock server;
    private PlayerMock alice;
    private CharacterKey mage;
    private BaseSkinRepository baseSkins;
    private BaseSkinEditor editor;
    private final List<Player> rendered = new ArrayList<>();
    private final BaseSkinTextures textures = mock(BaseSkinTextures.class);

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        alice = server.addPlayer("Alice");
        mage = new CharacterKey(alice.getUniqueId(), "Mage");
        baseSkins = new BaseSkinRepository(new YamlBaseSkinStore(folder, Logger.getAnonymousLogger()), AsyncWriter.direct());
        editor = new BaseSkinEditor(baseSkins, () -> player -> mage, server, new ImmediateTaskRunner(), rendered::add,
                () -> Optional.of(textures));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void settingThePlayedCharacterSavesTellsPluginsAndRenders() {
        editor.set(mage, SKIN).join();

        assertEquals(Optional.of(SKIN), editor.find(mage));
        assertEquals(List.of(alice), rendered);
        server.getPluginManager().assertEventFired(ProfileSkinChangeEvent.class,
                event -> event.getPlayer().equals(alice.getUniqueId()) && event.getProfile().equals("Mage")
                        && !event.isCleared());
    }

    @Test
    void aNewBaseSkinIsSignedForPlayerHeadsOnceSaved() {
        when(textures.sign(mage, SKIN)).thenReturn(new CompletableFuture<>());

        editor.set(mage, SKIN).join();

        verify(textures).sign(mage, SKIN);
    }

    @Test
    void clearingStopsSigningIt() {
        editor.clear(mage).join();

        verify(textures).cancel(mage);
    }

    @Test
    void anotherCharacterRendersWhenTheyPlayIt() {
        editor.set(new CharacterKey(alice.getUniqueId(), "Rogue"), SKIN).join();

        assertEquals(List.of(), rendered);
        server.getPluginManager().assertEventFired(ProfileSkinChangeEvent.class, event -> event.getProfile().equals("Rogue"));
    }

    @Test
    void clearingSaysItWasCleared() {
        editor.set(mage, SKIN).join();
        editor.clear(mage).join();

        assertEquals(Optional.empty(), editor.find(mage));
        server.getPluginManager().assertEventFired(ProfileSkinChangeEvent.class, ProfileSkinChangeEvent::isCleared);
    }

    @Test
    void anOfflinePlayersSkinsAreSavedButNotKept() {
        CharacterKey offline = new CharacterKey(UUID.randomUUID(), "Mage");
        editor.set(offline, SKIN).join();

        assertEquals(Optional.of(SKIN), new BaseSkinRepository(new YamlBaseSkinStore(folder, Logger.getAnonymousLogger()),
                AsyncWriter.direct()).find(offline));
        assertEquals(Optional.of(SKIN), editor.find(offline));
        assertEquals(List.of(), rendered);
    }
}
