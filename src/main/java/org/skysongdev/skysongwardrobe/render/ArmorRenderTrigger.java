package org.skysongdev.skysongwardrobe.render;

import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.skysongdev.skysongwardrobe.config.WardrobeLayout;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Renders a player's skin again when the armour in a slot that draws layers changes: equipping,
 * taking off, breaking, a dispenser. Changes within {@link #BATCH_TICKS} are rendered once, so
 * putting on a whole set uploads once. A change that keeps the same layers, such as the item
 * taking damage, renders nothing. Citizens NPC bodies are players too, and are left out.
 */
public final class ArmorRenderTrigger implements Listener {
    /** How long a render waits for more armour changes: one second. */
    static final long BATCH_TICKS = 20;

    private final Plugin plugin;
    private final Supplier<Optional<WardrobeLayout>> layout;
    private final OutfitRenderer outfits;
    private final Consumer<Player> render;
    private final Set<UUID> waiting = new HashSet<>();

    public ArmorRenderTrigger(Plugin plugin, Supplier<Optional<WardrobeLayout>> layout, OutfitRenderer outfits,
                              Consumer<Player> render) {
        this.plugin = plugin;
        this.layout = layout;
        this.outfits = outfits;
        this.render = render;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onArmorChange(PlayerArmorChangeEvent event) {
        Player player = event.getPlayer();
        if (player.hasMetadata("NPC") || !drawsLayers(event) || sameLayers(event.getOldItem(), event.getNewItem())) {
            return;
        }
        UUID id = player.getUniqueId();
        if (waiting.add(id)) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                waiting.remove(id);
                if (player.isOnline()) {
                    render.accept(player);
                }
            }, BATCH_TICKS);
        }
    }

    private boolean drawsLayers(PlayerArmorChangeEvent event) {
        return layout.get().map(found -> found.armorSlots().contains(event.getSlot())).orElse(false);
    }

    private boolean sameLayers(ItemStack before, ItemStack after) {
        return layers(before).equals(layers(after));
    }

    private List<ItemLayers> layers(ItemStack item) {
        if (item == null || item.isEmpty()) {
            return List.of();
        }
        return outfits.read(List.of(item)).stream().filter(layers -> !layers.drawsNothing()).toList();
    }
}
