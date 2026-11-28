package org.skysongdev.skysongwardrobe.stats;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.skysongdev.skysongstats.api.event.ProfileUpdateEvent;

import java.util.function.Consumer;

/**
 * A profile switch is a new character, so the player's skin is rendered again at once over the
 * new character's base skin (or their own skin), not when they next close their wardrobe.
 */
public final class ProfileSwitchListener implements Listener {
    private final Consumer<Player> render;

    public ProfileSwitchListener(Consumer<Player> render) {
        this.render = render;
    }

    /** Monitor, so SkysongStats and other plugins are done with the switch. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onSwitch(ProfileUpdateEvent event) {
        render.accept(event.getPlayer());
    }
}
