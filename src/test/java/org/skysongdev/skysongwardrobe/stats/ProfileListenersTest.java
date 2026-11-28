package org.skysongdev.skysongwardrobe.stats;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongstats.api.CharacterId;
import org.skysongdev.skysongstats.api.event.ProfileDeleteEvent;
import org.skysongdev.skysongstats.api.event.ProfileUpdateEvent;
import org.skysongdev.skysongwardrobe.SkysongWardrobe;
import org.skysongdev.skysongwardrobe.api.event.ProfileSkinChangeEvent;
import org.skysongdev.skysongwardrobe.baseskin.ActiveCharacters;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinEditor;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinRepository;
import org.skysongdev.skysongwardrobe.scheduling.ImmediateTaskRunner;
import org.skysongdev.skysongwardrobe.baseskin.CharacterKey;
import org.skysongdev.skysongwardrobe.baseskin.ProfileBaseSkin;
import org.skysongdev.skysongwardrobe.baseskin.YamlBaseSkinStore;
import org.skysongdev.skysongwardrobe.render.ArmModel;
import org.skysongdev.skysongwardrobe.storage.AsyncWriter;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileListenersTest {
    private static final ProfileBaseSkin SKIN = new ProfileBaseSkin(new byte[]{1}, ArmModel.SLIM, Instant.EPOCH);

    @TempDir
    Path folder;

    private ServerMock server;
    private SkysongWardrobe plugin;
    private PlayerMock player;
    private BaseSkinRepository baseSkins;
    private final List<Player> rendered = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(SkysongWardrobe.class);
        player = server.addPlayer();
        baseSkins = new BaseSkinRepository(new YamlBaseSkinStore(folder, Logger.getAnonymousLogger()), AsyncWriter.direct());
        BaseSkinEditor editor = new BaseSkinEditor(baseSkins, () -> ActiveCharacters.PERSONAL, server,
                new ImmediateTaskRunner(), rendered::add, Optional::empty);
        assertTrue(SkysongStatsHook.followProfiles(plugin, rendered::add, editor));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void aProfileSwitchRendersThePlayerAtOnce() {
        server.getPluginManager().callEvent(new ProfileUpdateEvent(player,
                new CharacterId(player.getUniqueId(), "Default"), new CharacterId(player.getUniqueId(), "Mage")));

        assertEquals(List.of(player), rendered);
    }

    @Test
    void aDeletedProfileLosesItsBaseSkinOnly() {
        CharacterKey mage = new CharacterKey(player.getUniqueId(), "Mage");
        CharacterKey rogue = new CharacterKey(player.getUniqueId(), "Rogue");
        baseSkins.set(mage, SKIN).join();
        baseSkins.set(rogue, SKIN).join();

        server.getPluginManager().callEvent(new ProfileDeleteEvent(player, new CharacterId(player.getUniqueId(), "Mage")));

        assertEquals(Optional.empty(), baseSkins.find(mage));
        assertEquals(Optional.of(SKIN), baseSkins.find(rogue));
        assertEquals(List.of(), rendered);
        server.getPluginManager().assertEventFired(ProfileSkinChangeEvent.class,
                event -> event.getProfile().equals("Mage") && event.isCleared());
    }

    @Test
    void deletingAProfileWithoutABaseSkinChangesNothing() {
        server.getPluginManager().callEvent(new ProfileDeleteEvent(player, new CharacterId(player.getUniqueId(), "Mage")));

        server.getPluginManager().assertEventNotFired(ProfileSkinChangeEvent.class);
    }
}
