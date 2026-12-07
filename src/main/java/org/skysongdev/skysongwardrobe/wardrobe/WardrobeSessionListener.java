package org.skysongdev.skysongwardrobe.wardrobe;

import io.papermc.paper.event.player.PlayerClientLoadedWorldEvent;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import org.skysongdev.skysongwardrobe.storage.StorageException;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Minecraft gives every player their own skin back when they log in, so once a joining
 * player's client has loaded the world, {@link WardrobeUpdateEvent} fires to draw the outfit
 * again. A skin put on before that is lost: the client is still on the loading screen and never
 * shows it, while the server already counts it as worn. A quit drops the cached wardrobe,
 * unless staff still have it open.
 */
public final class WardrobeSessionListener implements Listener {
    private final WardrobeRepository wardrobes;
    private final Server server;

    private final Logger logger;
    private final Set<UUID> joining = ConcurrentHashMap.newKeySet();

    public WardrobeSessionListener(WardrobeRepository wardrobes, Server server, Logger logger) {
        this.wardrobes = wardrobes;
        this.server = server;
        this.logger = logger;
    }

    /**
     * Reads the wardrobe while the player is still logging in, on Paper's login thread, so the
     * main thread finds it loaded and never waits on disk or the database. Monitor, so a login
     * another plugin refused is skipped.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        try {
            wardrobes.load(event.getUniqueId());
        } catch (StorageException failed) {
            logger.log(Level.SEVERE, "Could not read the wardrobe of " + event.getName() + " at login.", failed);
        }
    }

    /** The outfit waits for the client to load the world; see {@link #onLoaded}. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        joining.add(event.getPlayer().getUniqueId());
    }

    /**
     * Draws the outfit once the client of a player who just joined has loaded the world. Later
     * loads, such as after a respawn, keep the skin and draw nothing. Monitor, so skin plugins such
     * as SkinsRestorer have set the base skin first.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onLoaded(PlayerClientLoadedWorldEvent event) {
        if (joining.remove(event.getPlayer().getUniqueId())) {
            server.getPluginManager().callEvent(new WardrobeUpdateEvent(event.getPlayer()));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID owner = event.getPlayer().getUniqueId();
        joining.remove(owner);
        boolean stillOpen = server.getOnlinePlayers().stream()
                .filter(online -> !online.equals(event.getPlayer()))
                .map(Player::getOpenInventory)
                .anyMatch(view -> WardrobeMenu.of(view).filter(menu -> menu.wardrobe().owner().equals(owner)).isPresent());
        if (!stillOpen) {
            wardrobes.unload(owner);
        }
    }
}
