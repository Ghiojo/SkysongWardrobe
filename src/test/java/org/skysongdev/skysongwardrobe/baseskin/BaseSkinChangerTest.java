package org.skysongdev.skysongwardrobe.baseskin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongwardrobe.SkysongWardrobe;
import org.skysongdev.skysongwardrobe.download.DownloadFailure;
import org.skysongdev.skysongwardrobe.download.DownloadResult;
import org.skysongdev.skysongwardrobe.prompt.ConfirmationPrompt;
import org.skysongdev.skysongwardrobe.prompt.PromptText;
import org.skysongdev.skysongwardrobe.render.ArmModel;
import org.skysongdev.skysongwardrobe.scheduling.ImmediateTaskRunner;
import org.skysongdev.skysongwardrobe.storage.AsyncWriter;

import java.net.URI;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaseSkinChangerTest {
    private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");
    private static final byte[] PNG = {1, 2, 3};
    private static final URI LINK = URI.create("https://example.com/mage.png");

    @TempDir
    Path folder;

    private ServerMock server;
    private PlayerMock alice;
    private CharacterKey mage;
    private BaseSkinRepository baseSkins;
    private BaseSkinChanger changer;
    private final List<Player> rendered = new ArrayList<>();
    private final List<String> links = new ArrayList<>();
    private DownloadResult nextDownload = new DownloadResult.Success(PNG);
    private boolean agree = true;
    private PromptText shown;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        SkysongWardrobe plugin = MockBukkit.load(SkysongWardrobe.class);
        alice = server.addPlayer("Alice");
        server.getScheduler().waitAsyncTasksFinished();
        while (alice.nextComponentMessage() != null) {
            // Drop whatever joining sent.
        }
        mage = new CharacterKey(alice.getUniqueId(), "Mage");
        baseSkins = new BaseSkinRepository(new YamlBaseSkinStore(folder, Logger.getAnonymousLogger()), AsyncWriter.direct());
        ConfirmationPrompt prompt = (target, text, onAgree, onDecline) -> {
            shown = text;
            (agree ? onAgree : onDecline).run();
        };
        BaseSkinEditor editor = new BaseSkinEditor(baseSkins, () -> player -> mage, server,
                new ImmediateTaskRunner(), rendered::add, Optional::empty);
        changer = new BaseSkinChanger(baseSkins, editor, plugin.configuration(), new BaseSkinChanger.Parts(
                () -> player -> mage, () -> link -> {
                    links.add(link);
                    return nextDownload;
                }, prompt, new ImmediateTaskRunner(), Clock.fixed(NOW, ZoneOffset.UTC), Logger.getAnonymousLogger()));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void agreeingDownloadsSavesAndRendersThePlayedCharacter() {
        changer.set(alice, alice, mage, LINK, ArmModel.SLIM);

        assertTrue(plain(shown.body()).contains("slim"));
        assertEquals(List.of(LINK.toString()), links);
        ProfileBaseSkin saved = baseSkins.find(mage).orElseThrow();
        assertArrayEquals(PNG, saved.png());
        assertEquals(ArmModel.SLIM, saved.armModel());
        assertEquals(NOW, saved.setAt());
        assertEquals("[Wardrobe] Downloading the base skin...", next(alice));
        assertEquals("[Wardrobe] The Mage profile of Alice now wears that skin under its outfit.", next(alice));
        assertEquals(List.of(alice), rendered);
    }

    @Test
    void decliningChangesNothing() {
        agree = false;

        changer.set(alice, alice, mage, LINK, ArmModel.SLIM);

        assertEquals(List.of(), links);
        assertEquals(Optional.empty(), baseSkins.find(mage));
        assertEquals("[Wardrobe] The base skin was not changed.", next(alice));
    }

    @Test
    void aFailedDownloadSaysWhy() {
        nextDownload = new DownloadResult.Failure(DownloadFailure.WRONG_SIZE);

        changer.set(alice, alice, mage, LINK, ArmModel.CLASSIC);

        next(alice);
        assertEquals("[Wardrobe] Skins must be 64x64 pixels.", next(alice));
        assertEquals(Optional.empty(), baseSkins.find(mage));
        assertEquals(List.of(), rendered);
    }

    @Test
    void anotherProfileIsSavedButNotRendered() {
        CharacterKey rogue = new CharacterKey(alice.getUniqueId(), "Rogue");

        changer.set(alice, alice, rogue, LINK, ArmModel.CLASSIC);

        assertTrue(baseSkins.find(rogue).isPresent());
        assertEquals(List.of(), rendered);
    }

    @Test
    void theConsoleIsNotAsked() {
        ConsoleCommandSenderMock console = server.getConsoleSender();

        changer.set(console, alice, mage, LINK, ArmModel.CLASSIC);

        assertNull(shown);
        assertTrue(baseSkins.find(mage).isPresent());
    }

    @Test
    void clearingGoesBackToTheOwnSkin() {
        baseSkins.set(mage, new ProfileBaseSkin(PNG, ArmModel.SLIM, NOW)).join();

        changer.clear(alice, alice, mage);

        assertEquals(Optional.empty(), baseSkins.find(mage));
        assertEquals("[Wardrobe] The Mage profile of Alice wears the player's own skin again.", next(alice));
        assertEquals(List.of(alice), rendered);
    }

    @Test
    void clearingWithoutABaseSkinSaysSo() {
        changer.clear(alice, alice, mage);

        assertEquals("[Wardrobe] The Mage profile of Alice already wears the player's own skin.", next(alice));
        assertEquals(List.of(), rendered);
    }

    @Test
    void describeTellsWhatTheCharacterWears() {
        changer.describe(alice, alice, mage);
        assertEquals("[Wardrobe] The Mage profile of Alice wears the player's own skin.", next(alice));

        baseSkins.set(mage, new ProfileBaseSkin(PNG, ArmModel.SLIM, NOW)).join();
        changer.describe(alice, alice, CharacterKey.personal(alice.getUniqueId()));
        assertEquals("[Wardrobe] The personal profile of Alice wears the player's own skin.", next(alice));
        changer.describe(alice, alice, mage);
        assertEquals("[Wardrobe] The Mage profile of Alice wears a base skin with slim arms, set on 2026-11-28.",
                next(alice));
    }

    private static String next(PlayerMock player) {
        Component message = player.nextComponentMessage();
        return message == null ? null : plain(message);
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }
}
