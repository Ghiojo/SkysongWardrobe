package org.skysongdev.skysongwardrobe.commands;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongwardrobe.SkysongWardrobe;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinChanger;
import org.skysongdev.skysongwardrobe.baseskin.CharacterKey;
import org.skysongdev.skysongwardrobe.render.ArmModel;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BaseSkinCommandTest {
    private static final String LINK = "https://example.com/mage.png";

    private ServerMock server;
    private SkysongWardrobe plugin;
    private PlayerMock alice;
    private PlayerMock bob;
    private CharacterKey aliceMage;
    private CharacterKey bobKnight;
    private final BaseSkinChanger changer = mock(BaseSkinChanger.class);
    private CommandRunner commands;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(SkysongWardrobe.class);
        alice = server.addPlayer("Alice");
        bob = server.addPlayer("Bob");
        server.getScheduler().waitAsyncTasksFinished();
        drain(alice);
        aliceMage = new CharacterKey(alice.getUniqueId(), "Mage");
        bobKnight = new CharacterKey(bob.getUniqueId(), "Knight");
        when(changer.active(alice)).thenReturn(aliceMage);
        when(changer.active(bob)).thenReturn(bobKnight);
        when(changer.named(any(), any())).thenReturn(Optional.empty());
        commands = new CommandRunner(new BaseSkinCommand(changer, plugin.configuration(), server));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void aloneItShowsTheProfileBeingPlayed() throws CommandSyntaxException {
        commands.run(alice, "skin");

        verify(changer).describe(alice, alice, aliceMage);
    }

    @Test
    void setTakesTheLinkAndTheArmsForTheProfileBeingPlayed() throws CommandSyntaxException {
        commands.run(alice, "skin set " + LINK + " Slim");

        verify(changer).set(alice, alice, aliceMage, URI.create(LINK), ArmModel.SLIM);
    }

    @Test
    void setNeedsTheArms() throws CommandSyntaxException {
        commands.run(alice, "skin set " + LINK);
        commands.run(alice, "skin set " + LINK + " wide");

        verify(changer, never()).set(any(), any(), any(), any(), any());
        assertEquals("[Wardrobe] The arms must be classic or slim, not .", next(alice));
        assertEquals("[Wardrobe] The arms must be classic or slim, not wide.", next(alice));
    }

    @Test
    void setRefusesALinkThatIsntHttp() throws CommandSyntaxException {
        commands.run(alice, "skin set file:///etc/passwd classic");

        assertEquals("[Wardrobe] file:///etc/passwd is not an http or https link.", next(alice));
    }

    @Test
    void anOwnerMayNameTheirOtherProfiles() throws CommandSyntaxException {
        CharacterKey rogue = new CharacterKey(alice.getUniqueId(), "Rogue");
        when(changer.named(alice, "Rogue")).thenReturn(Optional.of(rogue));

        commands.run(alice, "skin set " + LINK + " classic Alice Rogue");
        commands.run(alice, "skin clear Alice Rogue");

        verify(changer).set(alice, alice, rogue, URI.create(LINK), ArmModel.CLASSIC);
        verify(changer).clear(alice, alice, rogue);
    }

    @Test
    void anUnknownProfileIsRefused() throws CommandSyntaxException {
        commands.run(alice, "skin show Alice Bard");

        verify(changer, never()).describe(any(), any(), any());
        assertEquals("[Wardrobe] Alice has no profile called Bard.", next(alice));
    }

    @Test
    void anotherPlayersProfilesNeedTheOtherPermission() throws CommandSyntaxException {
        commands.run(alice, "skin clear Bob");
        verify(changer, never()).clear(any(), any(), any());
        assertEquals("[Wardrobe] You can only change the base skins of your own profiles.", next(alice));

        alice.addAttachment(plugin, BaseSkinCommand.OTHER, true);
        commands.run(alice, "skin clear Bob");
        verify(changer).clear(alice, bob, bobKnight);
    }

    @Test
    void theConsoleNeedsTheOtherPermissionAndAPlayer() throws CommandSyntaxException {
        commands.run(server.getConsoleSender(), "skin show Bob");
        verify(changer).describe(server.getConsoleSender(), bob, bobKnight);

        commands.run(server.getConsoleSender(), "skin");
        verify(changer, never()).describe(server.getConsoleSender(), alice, aliceMage);
    }

    @Test
    void anOfflinePlayerIsRefused() throws CommandSyntaxException {
        alice.addAttachment(plugin, BaseSkinCommand.OTHER, true);

        commands.run(alice, "skin show Carol");

        assertEquals("[Wardrobe] Carol is not online.",
                PlainTextComponentSerializer.plainText().serialize(alice.nextActionBar()));
    }

    @Test
    void suggestsTheArmsAfterTheLink() {
        assertEquals(List.of("classic", "slim"), commands.suggest(alice, "skin set " + LINK + " "));
        assertEquals(List.of("slim"), commands.suggest(alice, "skin set " + LINK + " s"));
    }

    @Test
    void playersWithoutTheOtherPermissionStillReachTheCommand() {
        assertThrows(CommandSyntaxException.class, () -> commands.run(alice, "skin nonsense"));
    }

    private static String next(PlayerMock player) {
        return PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage());
    }

    private static void drain(PlayerMock player) {
        while (player.nextComponentMessage() != null) {
            // Drop whatever joining sent.
        }
    }
}
