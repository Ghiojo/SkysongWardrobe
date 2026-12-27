package org.skysongdev.skysongwardrobe.config;

import org.bukkit.inventory.EquipmentSlot;

/**
 * One vanilla armour slot that draws the skin layers of the item worn in it, from the
 * {@code armor} section of wardrobe.yml. Its priority shares the wardrobe slots' numbering, so
 * armour is drawn in between the clothes.
 *
 * @param slot     the armour slot: head, chest, legs or feet
 * @param priority the draw order of the item's layers; higher is drawn over lower
 */
public record ArmorLayer(EquipmentSlot slot, int priority) {
}
