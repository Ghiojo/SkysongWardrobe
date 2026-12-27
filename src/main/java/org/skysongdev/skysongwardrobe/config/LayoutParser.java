package org.skysongdev.skysongwardrobe.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.EquipmentSlot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Turns wardrobe.yml into a {@link WardrobeLayout}. Unlike config.yml, a broken layout is not
 * patched up: two slots on one position, a slot in the last two columns (kept for mannequin
 * equipment), or two slots (armour included) with the same priority, have no sensible
 * fallback. The parse then gives no layout and {@link #errors()} says why, so the menu stays
 * closed until the file is fixed.
 */
public final class LayoutParser {
    static final String DEFAULT_TITLE = "<dark_gray>Wardrobe";
    static final Material DEFAULT_FILLER = Material.GRAY_STAINED_GLASS_PANE;
    /** The armour slots wardrobe.yml's {@code armor} section can list, by key. */
    static final Map<String, EquipmentSlot> ARMOR_KEYS = Map.of(
            "head", EquipmentSlot.HEAD, "chest", EquipmentSlot.CHEST,
            "legs", EquipmentSlot.LEGS, "feet", EquipmentSlot.FEET);

    private final List<String> errors = new ArrayList<>();

    /** The layout, or empty when wardrobe.yml has any error. */
    public Optional<WardrobeLayout> parse(ConfigurationSection config) {
        errors.clear();
        String title = config.getString("title", DEFAULT_TITLE);
        Material filler = filler(config.getString("filler.material"));
        String fillerName = config.getString("filler.name", " ");
        Map<Integer, String> priorities = new HashMap<>();
        List<SlotDefinition> slots = slots(config.getConfigurationSection("slots"), priorities);
        List<ArmorLayer> armor = armor(config.getConfigurationSection("armor"), priorities);
        if (!errors.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new WardrobeLayout(title, filler, fillerName, slots, armor));
    }

    /** Why the last {@link #parse} gave no layout, one line each; empty when it gave one. */
    public List<String> errors() {
        return List.copyOf(errors);
    }

    private Material filler(String name) {
        if (name == null) {
            return DEFAULT_FILLER;
        }
        Material material = Material.matchMaterial(name);
        if (material == null || !material.isItem() || material.isAir()) {
            errors.add("filler.material " + name + " is not an item.");
            return DEFAULT_FILLER;
        }
        return material;
    }

    private List<SlotDefinition> slots(ConfigurationSection section, Map<Integer, String> priorities) {
        List<SlotDefinition> slots = new ArrayList<>();
        if (section == null || section.getKeys(false).isEmpty()) {
            errors.add("slots lists no slots.");
            return slots;
        }
        Map<Integer, String> positions = new HashMap<>();
        for (String id : section.getKeys(false)) {
            ConfigurationSection slot = section.getConfigurationSection(id);
            if (id.startsWith(MannequinEquipment.ID_PREFIX)) {
                errors.add("slots." + id + ": slot ids can't start with " + MannequinEquipment.ID_PREFIX
                        + ", which is kept for mannequin equipment.");
                continue;
            }
            if (slot == null) {
                errors.add("slots." + id + " is not a section.");
                continue;
            }
            int position = slot.getInt("position", -1);
            if (!slot.isInt("position") || position < 0 || position >= WardrobeLayout.SIZE) {
                errors.add("slots." + id + ".position must be a whole number from 0 to 53.");
            } else if (MannequinEquipment.isReserved(position)) {
                errors.add("slots." + id + ".position " + position
                        + " is in the last two columns, which are kept for mannequin equipment.");
            } else if (positions.containsKey(position)) {
                errors.add("slots." + id + " and slots." + positions.get(position) + " share position " + position + ".");
            } else {
                positions.put(position, id);
            }

            int priority = priority(slot, "slots." + id, priorities);

            Set<String> accepts = accepts(slot.getStringList("accepts"));
            if (accepts.isEmpty()) {
                errors.add("slots." + id + ".accepts lists no wardrobe_type values.");
            }
            slots.add(new SlotDefinition(id, position, accepts, priority));
        }
        return slots;
    }

    /** No section means armour draws nothing, as in a wardrobe.yml from before armour layers. */
    private List<ArmorLayer> armor(ConfigurationSection section, Map<Integer, String> priorities) {
        List<ArmorLayer> armor = new ArrayList<>();
        if (section == null) {
            return armor;
        }
        for (String key : section.getKeys(false)) {
            String path = "armor." + key;
            EquipmentSlot slot = ARMOR_KEYS.get(key.toLowerCase(Locale.ROOT));
            ConfigurationSection entry = section.getConfigurationSection(key);
            if (slot == null) {
                errors.add(path + " is not an armour slot; use head, chest, legs or feet.");
            } else if (entry == null) {
                errors.add(path + " is not a section.");
            } else if (entry.getBoolean("enabled", true)) {
                armor.add(new ArmorLayer(slot, priority(entry, path, priorities)));
            }
        }
        return armor;
    }

    /** Reads a priority, which no other slot or armour slot may share. */
    private int priority(ConfigurationSection section, String path, Map<Integer, String> priorities) {
        int priority = section.getInt("priority");
        if (!section.isInt("priority")) {
            errors.add(path + ".priority must be a whole number.");
        } else if (priorities.containsKey(priority)) {
            errors.add(path + " and " + priorities.get(priority)
                    + " share priority " + priority + ", so their draw order is undefined.");
        } else {
            priorities.put(priority, path);
        }
        return priority;
    }

    private static Set<String> accepts(List<String> values) {
        Set<String> accepts = new HashSet<>();
        for (String value : values) {
            if (!value.isBlank()) {
                accepts.add(value.trim().toLowerCase(Locale.ROOT));
            }
        }
        return accepts;
    }
}
