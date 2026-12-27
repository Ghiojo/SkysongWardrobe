package org.skysongdev.skysongwardrobe.render;

import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongwardrobe.SkysongWardrobe;
import org.skysongdev.skysongwardrobe.config.ArmorLayer;
import org.skysongdev.skysongwardrobe.config.WardrobeLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ArmorRenderTriggerTest {
    private ItemStack plain;
    private ItemStack layered;

    private ServerMock server;
    private SkysongWardrobe plugin;
    private PlayerMock player;
    private final OutfitRenderer outfits = mock(OutfitRenderer.class);
    private final List<PlayerMock> rendered = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(SkysongWardrobe.class);
        player = server.addPlayer();
        plain = new ItemStack(Material.IRON_HELMET);
        layered = new ItemStack(Material.LEATHER_HELMET);
        WardrobeLayout layout = new WardrobeLayout("t", Material.GLASS_PANE, " ", List.of(),
                List.of(new ArmorLayer(EquipmentSlot.HEAD, 40)));
        when(outfits.read(anyList())).thenAnswer(call -> {
            List<ItemStack> worn = call.getArgument(0);
            return worn.stream().map(item -> new ItemLayers(Optional.empty(), Color.WHITE,
                    item.getType() == layered.getType() ? Optional.of("owner:hat") : Optional.empty())).toList();
        });
        // The plugin's own trigger reads tags through SkysongItems, which tests don't have.
        HandlerList.unregisterAll(plugin);
        server.getPluginManager().registerEvents(new ArmorRenderTrigger(plugin, () -> Optional.of(layout), outfits,
                changed -> rendered.add((PlayerMock) changed)), plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void changesWithinOneSecondRenderOnce() {
        change(EquipmentSlot.HEAD, null, layered);
        change(EquipmentSlot.HEAD, layered, plain);
        server.getScheduler().performTicks(ArmorRenderTrigger.BATCH_TICKS - 1);
        assertTrue(rendered.isEmpty());

        server.getScheduler().performTicks(1);

        assertEquals(List.of(player), rendered);
    }

    @Test
    void aChangeAfterTheRenderRendersAgain() {
        change(EquipmentSlot.HEAD, null, layered);
        server.getScheduler().performTicks(ArmorRenderTrigger.BATCH_TICKS);
        change(EquipmentSlot.HEAD, layered, null);
        server.getScheduler().performTicks(ArmorRenderTrigger.BATCH_TICKS);

        assertEquals(List.of(player, player), rendered);
    }

    @Test
    void changesThatKeepTheSameLayersRenderNothing() {
        ItemStack renamed = layered.clone();
        renamed.editMeta(meta -> meta.displayName(Component.text("Worn")));
        change(EquipmentSlot.HEAD, layered, renamed);
        change(EquipmentSlot.HEAD, null, plain);
        server.getScheduler().performTicks(ArmorRenderTrigger.BATCH_TICKS);

        assertTrue(rendered.isEmpty());
    }

    @Test
    void slotsThatDrawNoLayersAndNpcBodiesAreIgnored() {
        change(EquipmentSlot.FEET, null, layered);
        player.setMetadata("NPC", new FixedMetadataValue(plugin, true));
        change(EquipmentSlot.HEAD, null, layered);
        server.getScheduler().performTicks(ArmorRenderTrigger.BATCH_TICKS);

        assertTrue(rendered.isEmpty());
    }

    private void change(EquipmentSlot slot, ItemStack before, ItemStack after) {
        server.getPluginManager().callEvent(new PlayerArmorChangeEvent(player,
                PlayerArmorChangeEvent.SlotType.valueOf(slot.name()),
                before == null ? ItemStack.empty() : before, after == null ? ItemStack.empty() : after));
    }
}
