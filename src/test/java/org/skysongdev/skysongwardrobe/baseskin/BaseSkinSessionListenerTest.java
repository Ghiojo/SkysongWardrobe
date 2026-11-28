package org.skysongdev.skysongwardrobe.baseskin;

import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import org.skysongdev.skysongwardrobe.render.ArmModel;

import java.net.InetAddress;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BaseSkinSessionListenerTest {
    private static final ProfileBaseSkin SKIN = new ProfileBaseSkin(new byte[]{1}, ArmModel.CLASSIC, Instant.EPOCH);

    private final BaseSkinRepository baseSkins = mock(BaseSkinRepository.class);
    private final BaseSkinTextures textures = mock(BaseSkinTextures.class);
    private final BaseSkinSessionListener listener = new BaseSkinSessionListener(baseSkins, textures,
            Logger.getAnonymousLogger());

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void anAllowedLoginReadsTheBaseSkinsAndTheirSignedTextures() {
        UUID id = UUID.randomUUID();
        when(baseSkins.load(id)).thenReturn(Map.of("Mage", SKIN));

        listener.onPreLogin(new AsyncPlayerPreLoginEvent("Alice", InetAddress.getLoopbackAddress(), id));

        verify(baseSkins).load(id);
        verify(textures).warm(SKIN);
    }

    @Test
    void aRefusedLoginReadsNothing() {
        AsyncPlayerPreLoginEvent event = new AsyncPlayerPreLoginEvent("Alice", InetAddress.getLoopbackAddress(),
                UUID.randomUUID());
        event.setLoginResult(AsyncPlayerPreLoginEvent.Result.KICK_BANNED);

        listener.onPreLogin(event);

        verify(baseSkins, never()).load(any());
        verify(textures, never()).warm(any());
    }
}
