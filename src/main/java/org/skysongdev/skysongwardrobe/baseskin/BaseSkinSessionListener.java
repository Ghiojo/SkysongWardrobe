package org.skysongdev.skysongwardrobe.baseskin;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.skysongdev.skysongwardrobe.storage.StorageException;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Reads a player's base skins while they log in, on Paper's login thread, so the join render
 * finds them loaded, and the signed textures they already have, so player heads can show them at
 * once; forgets the base skins when the player leaves.
 */
public final class BaseSkinSessionListener implements Listener {
    private final BaseSkinRepository baseSkins;
    private final BaseSkinTextures textures;
    private final Logger logger;

    public BaseSkinSessionListener(BaseSkinRepository baseSkins, BaseSkinTextures textures, Logger logger) {
        this.baseSkins = baseSkins;
        this.textures = textures;
        this.logger = logger;
    }

    /** Monitor, so a login another plugin refused is skipped. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        try {
            baseSkins.load(event.getUniqueId()).values().forEach(textures::warm);
        } catch (StorageException failed) {
            logger.log(Level.SEVERE, "Could not read the base skins of " + event.getName() + " at login.", failed);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        baseSkins.unload(event.getPlayer().getUniqueId());
    }
}
