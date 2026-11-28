package org.skysongdev.skysongwardrobe.stats;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.skysongdev.skysongstats.api.CharacterId;
import org.skysongdev.skysongstats.api.event.ProfileDeleteEvent;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinEditor;
import org.skysongdev.skysongwardrobe.baseskin.CharacterKey;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Deletes the base skin of a SkysongStats profile when the profile is deleted. Its own class, so
 * a SkysongStats older than API 1.6.0, which has no {@link ProfileDeleteEvent}, only loses this.
 */
public final class ProfileDeleteListener implements Listener {
    private final BaseSkinEditor baseSkins;
    private final Logger logger;

    public ProfileDeleteListener(BaseSkinEditor baseSkins, Logger logger) {
        this.baseSkins = baseSkins;
        this.logger = logger;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDelete(ProfileDeleteEvent event) {
        CharacterId deleted = event.getCharacter();
        CharacterKey character = new CharacterKey(deleted.player(), deleted.profile());
        if (baseSkins.find(character).isEmpty()) {
            return;
        }
        baseSkins.clear(character).exceptionally(failed -> {
            logger.log(Level.WARNING, "Could not delete the base skin of deleted profile " + character, failed);
            return null;
        });
    }
}
