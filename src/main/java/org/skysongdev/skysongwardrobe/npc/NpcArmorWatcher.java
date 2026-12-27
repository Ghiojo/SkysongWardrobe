package org.skysongdev.skysongwardrobe.npc;

import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.skysongdev.skysongwardrobe.config.ArmorLayer;
import org.skysongdev.skysongwardrobe.config.WardrobeLayout;
import org.skysongdev.skysongwardrobe.render.ItemLayers;
import org.skysongdev.skysongwardrobe.render.OutfitRenderer;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Renders an NPC again when the layers of its armour change. Citizens fires no event for every
 * way armour reaches an NPC, so this runs every {@link #PERIOD_TICKS} on the main thread and
 * compares each spawned NPC's armour layers with the last ones it saw. Armour changed while an
 * NPC was despawned shows once it spawns again. An NPC seen for the first time since the start
 * renders if its armour draws anything, which the skin cache usually answers at once.
 */
public final class NpcArmorWatcher implements Runnable {
    /** How often the armour is compared: once a second. */
    public static final long PERIOD_TICKS = 20;

    private final NpcSkins skins;
    private final Supplier<Optional<WardrobeLayout>> layout;
    private final OutfitRenderer outfits;
    private final Consumer<UUID> render;
    private final Map<UUID, Map<EquipmentSlot, ItemLayers>> seen = new HashMap<>();

    public NpcArmorWatcher(NpcSkins skins, Supplier<Optional<WardrobeLayout>> layout, OutfitRenderer outfits,
                           Consumer<UUID> render) {
        this.skins = skins;
        this.layout = layout;
        this.outfits = outfits;
        this.render = render;
    }

    @Override
    public void run() {
        Optional<WardrobeLayout> current = layout.get();
        if (current.isEmpty() || current.get().armor().isEmpty()) {
            return;
        }
        List<UUID> spawned = skins.spawned();
        for (UUID npc : spawned) {
            Map<EquipmentSlot, ItemLayers> now = drawn(current.get(), skins.armor(npc));
            if (!now.equals(seen.getOrDefault(npc, Map.of()))) {
                seen.put(npc, now);
                render.accept(npc);
            }
        }
        Set<UUID> spawnedNow = Set.copyOf(spawned);
        seen.keySet().removeIf(npc -> !spawnedNow.contains(npc) && !skins.isDressable(npc));
    }

    private Map<EquipmentSlot, ItemLayers> drawn(WardrobeLayout layout, Map<EquipmentSlot, ItemStack> armor) {
        Map<EquipmentSlot, ItemLayers> drawn = new EnumMap<>(EquipmentSlot.class);
        for (ArmorLayer layer : layout.armor()) {
            ItemStack item = armor.get(layer.slot());
            if (item != null) {
                outfits.read(List.of(item)).stream()
                        .filter(layers -> !layers.drawsNothing())
                        .findFirst()
                        .ifPresent(layers -> drawn.put(layer.slot(), layers));
            }
        }
        return drawn;
    }
}
