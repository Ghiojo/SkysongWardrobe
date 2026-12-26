package org.skysongdev.skysongwardrobe.wardrobe;

import org.bukkit.inventory.ItemStack;

import java.util.Optional;

/**
 * Buttons one kind of wardrobe adds to its menu, such as a mannequin's pose buttons. They sit on
 * positions no slot uses; the menu draws them in place of the filler and passes clicks on.
 */
public interface MenuAddon {
    /** The button to show at a menu position; empty where this add-on has none. */
    Optional<ItemStack> itemAt(int position);

    /** Handles a click at a menu position; false when this add-on has no button there. */
    boolean click(int position);
}
