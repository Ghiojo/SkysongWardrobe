package org.skysongdev.skysongwardrobe.render;

import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Reads the armour a body wears, for its layers. Main thread only. */
public final class ArmorItems {
    /** The four armour slots, top to bottom. */
    public static final List<EquipmentSlot> SLOTS =
            List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private ArmorItems() {
    }

    /** The body's armour by slot, copied; empty slots are left out. */
    public static Map<EquipmentSlot, ItemStack> of(LivingEntity body) {
        Map<EquipmentSlot, ItemStack> armor = new EnumMap<>(EquipmentSlot.class);
        EntityEquipment equipment = body.getEquipment();
        if (equipment == null) {
            return armor;
        }
        for (EquipmentSlot slot : SLOTS) {
            ItemStack item = equipment.getItem(slot);
            if (item != null && !item.isEmpty()) {
                armor.put(slot, item.clone());
            }
        }
        return armor;
    }
}
