package org.skysongdev.skysongwardrobe.npc;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.skysongdev.skysongwardrobe.config.ArmorLayer;
import org.skysongdev.skysongwardrobe.config.WardrobeLayout;
import org.skysongdev.skysongwardrobe.render.ItemLayers;
import org.skysongdev.skysongwardrobe.render.OutfitRenderer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NpcArmorWatcherTest {
    private static final UUID NPC = UUID.randomUUID();

    private final FakeNpcSkins skins = new FakeNpcSkins();
    private final OutfitRenderer outfits = mock(OutfitRenderer.class);
    private final List<UUID> rendered = new ArrayList<>();
    private WardrobeLayout layout;
    private NpcArmorWatcher watcher;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        layout = new WardrobeLayout("t", Material.GLASS_PANE, " ", List.of(),
                List.of(new ArmorLayer(EquipmentSlot.HEAD, 40)));
        // Leather draws a layer named after the item's amount, so tests can change the layer.
        when(outfits.read(anyList())).thenAnswer(call -> {
            List<ItemStack> worn = call.getArgument(0);
            return worn.stream().map(item -> new ItemLayers(Optional.empty(), Color.WHITE,
                    item.getType() == Material.LEATHER_HELMET ? Optional.of("owner:" + item.getAmount())
                            : Optional.empty())).toList();
        });
        watcher = new NpcArmorWatcher(skins, () -> Optional.of(layout), outfits, rendered::add);
        skins.dressable.add(NPC);
        skins.spawned.add(NPC);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void layeredArmorRendersOnceUntilItsLayersChange() {
        wear(EquipmentSlot.HEAD, new ItemStack(Material.LEATHER_HELMET));
        watcher.run();
        watcher.run();
        assertEquals(List.of(NPC), rendered);

        wear(EquipmentSlot.HEAD, new ItemStack(Material.LEATHER_HELMET, 2));
        watcher.run();

        assertEquals(List.of(NPC, NPC), rendered);
    }

    @Test
    void takingLayeredArmorOffRenders() {
        wear(EquipmentSlot.HEAD, new ItemStack(Material.LEATHER_HELMET));
        watcher.run();
        skins.armor.remove(NPC);

        watcher.run();

        assertEquals(List.of(NPC, NPC), rendered);
    }

    @Test
    void plainArmorAndSlotsThatDrawNoLayersRenderNothing() {
        skins.armor.put(NPC, Map.of(EquipmentSlot.HEAD, new ItemStack(Material.IRON_HELMET),
                EquipmentSlot.FEET, new ItemStack(Material.LEATHER_HELMET)));

        watcher.run();

        assertTrue(rendered.isEmpty());
    }

    @Test
    void armorChangedWhileDespawnedRendersOnceItSpawns() {
        wear(EquipmentSlot.HEAD, new ItemStack(Material.LEATHER_HELMET));
        watcher.run();
        skins.spawned.clear();
        wear(EquipmentSlot.HEAD, new ItemStack(Material.LEATHER_HELMET, 3));
        watcher.run();
        assertEquals(List.of(NPC), rendered);

        skins.spawned.add(NPC);
        watcher.run();

        assertEquals(List.of(NPC, NPC), rendered);
    }

    @Test
    void aLayoutWithoutArmorWatchesNothing() {
        layout = new WardrobeLayout("t", Material.GLASS_PANE, " ", List.of());
        wear(EquipmentSlot.HEAD, new ItemStack(Material.LEATHER_HELMET));

        watcher.run();

        assertTrue(rendered.isEmpty());
    }

    private void wear(EquipmentSlot slot, ItemStack item) {
        skins.armor.put(NPC, Map.of(slot, item));
    }
}
