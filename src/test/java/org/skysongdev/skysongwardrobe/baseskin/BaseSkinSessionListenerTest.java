package org.skysongdev.skysongwardrobe.baseskin;

import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.net.InetAddress;
import java.util.UUID;
import java.util.logging.Logger;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class BaseSkinSessionListenerTest {
    private final BaseSkinRepository baseSkins = mock(BaseSkinRepository.class);
    private final BaseSkinSessionListener listener = new BaseSkinSessionListener(baseSkins, Logger.getAnonymousLogger());

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void anAllowedLoginReadsTheBaseSkins() {
        UUID id = UUID.randomUUID();

        listener.onPreLogin(new AsyncPlayerPreLoginEvent("Alice", InetAddress.getLoopbackAddress(), id));

        verify(baseSkins).load(id);
    }

    @Test
    void aRefusedLoginReadsNothing() {
        AsyncPlayerPreLoginEvent event = new AsyncPlayerPreLoginEvent("Alice", InetAddress.getLoopbackAddress(),
                UUID.randomUUID());
        event.setLoginResult(AsyncPlayerPreLoginEvent.Result.KICK_BANNED);

        listener.onPreLogin(event);

        verify(baseSkins, never()).load(any());
    }
}
