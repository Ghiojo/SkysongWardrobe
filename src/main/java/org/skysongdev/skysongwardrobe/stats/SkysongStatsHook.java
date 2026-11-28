package org.skysongdev.skysongwardrobe.stats;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.skysongdev.skysongstats.api.ItemSources;
import org.skysongdev.skysongstats.api.SkysongStatsApi;
import org.skysongdev.skysongwardrobe.baseskin.ActiveCharacters;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinRepository;
import org.skysongdev.skysongwardrobe.config.PluginConfiguration;
import org.skysongdev.skysongwardrobe.wardrobe.WardrobeRepository;

import java.util.function.Consumer;

/**
 * Makes worn wardrobe items count towards SkysongStats, and makes base skins follow profiles.
 * Only this package touches the SkysongStats API, and the plugin calls it only when SkysongStats
 * is enabled. SkysongStats removes the source itself when this plugin disables.
 */
public final class SkysongStatsHook {
    /** The source's name in SkysongStats. */
    public static final String SOURCE_ID = "wardrobe";

    private SkysongStatsHook() {
    }

    /** Registers the worn items as an item source and recounts after each wardrobe change. */
    public static void register(Plugin plugin, WardrobeRepository wardrobes, PluginConfiguration configuration) {
        register(plugin, SkysongStatsApi.get().itemSources(), wardrobes, configuration);
    }

    /** The SkysongStats profile each player is playing, as their character for base skins. */
    public static ActiveCharacters activeCharacters() {
        return new StatsActiveCharacters(SkysongStatsApi.get().profiles());
    }

    /**
     * Renders a player again when they switch profile, and deletes a deleted profile's base skin.
     * Returns false when the installed SkysongStats is older than API 1.6.0 and can't tell about
     * deletes; switches are followed either way.
     */
    public static boolean followProfiles(Plugin plugin, Consumer<Player> render, BaseSkinRepository baseSkins) {
        plugin.getServer().getPluginManager().registerEvents(new ProfileSwitchListener(render), plugin);
        try {
            plugin.getServer().getPluginManager().registerEvents(
                    new ProfileDeleteListener(baseSkins, plugin.getLogger()), plugin);
            return true;
        } catch (LinkageError olderSkysongStats) {
            return false;
        }
    }

    static void register(Plugin plugin, ItemSources itemSources, WardrobeRepository wardrobes,
                         PluginConfiguration configuration) {
        itemSources.register(plugin, SOURCE_ID, new WornItemSource(wardrobes, configuration::layout));
        plugin.getServer().getPluginManager().registerEvents(new StatsRecountListener(itemSources), plugin);
    }
}
