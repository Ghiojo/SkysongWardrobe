package org.skysongdev.skysongwardrobe.render;

import org.bukkit.Color;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.skysongdev.skysongwardrobe.items.ItemTagGateway;
import org.skysongdev.skysongwardrobe.items.LayerKind;

import java.util.List;
import java.util.Optional;

/**
 * What one worn item asks to draw: its layer tags and dye colour, read from the item. SkysongItems
 * only lets its tags be read on the main thread, so renders read these first and hand them to
 * the off-thread work, which never touches an item.
 *
 * @param dyable  the {@code wardrobe_dyable_layer} value, if any
 * @param dye     the tint for the dyable layer: the {@code dye_color} tag, else the leather dye, else white
 * @param regular the {@code wardrobe_layer} value, if any
 */
public record ItemLayers(Optional<String> dyable, Color dye, Optional<String> regular) {
    /** Whether the item has no layer to draw, such as plain armour. */
    public boolean drawsNothing() {
        return dyable.isEmpty() && regular.isEmpty();
    }

    /** Reads every worn item's layers, in order. Main thread only. */
    public static List<ItemLayers> read(ItemTagGateway tags, List<ItemStack> worn) {
        return worn.stream()
                .map(item -> new ItemLayers(tags.layer(item, LayerKind.DYABLE), tint(tags, item),
                        tags.layer(item, LayerKind.REGULAR)))
                .toList();
    }

    /** The {@code dye_color} tag wins; dyed leather falls back to its own colour; else no tint. */
    static Color tint(ItemTagGateway tags, ItemStack item) {
        return tags.dyeColor(item).orElseGet(() -> item.getItemMeta() instanceof LeatherArmorMeta leather
                && leather.isDyed() ? leather.getColor() : Color.WHITE);
    }
}
