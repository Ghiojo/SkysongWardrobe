package org.skysongdev.skysongwardrobe.render;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.skysongdev.skysongwardrobe.items.FakeItemTags;
import org.skysongdev.skysongwardrobe.items.ItemTagGateway;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ItemLayersTest {
    private static final Color LEATHER_DYE = Color.fromRGB(0x11, 0x22, 0x33);

    @BeforeEach
    void startServer() {
        MockBukkit.mock();
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void theDyeColorTagWinsOverTheLeatherDye() {
        ItemStack boots = dyedLeather();
        ItemTagGateway tags = mock(ItemTagGateway.class);
        when(tags.dyeColor(boots)).thenReturn(Optional.of(Color.RED));

        assertEquals(Color.RED, ItemLayers.tint(tags, boots));
    }

    @Test
    void dyedLeatherWithoutTheTagUsesItsOwnColour() {
        assertEquals(LEATHER_DYE, ItemLayers.tint(new FakeItemTags(), dyedLeather()));
    }

    @Test
    void undyedLeatherAndOtherItemsAreNotTinted() {
        assertEquals(Color.WHITE, ItemLayers.tint(new FakeItemTags(), new ItemStack(Material.LEATHER_BOOTS)));
        assertEquals(Color.WHITE, ItemLayers.tint(new FakeItemTags(), new ItemStack(Material.IRON_BOOTS)));
    }

    private static ItemStack dyedLeather() {
        ItemStack boots = new ItemStack(Material.LEATHER_BOOTS);
        boots.editMeta(LeatherArmorMeta.class, meta -> meta.setColor(LEATHER_DYE));
        return boots;
    }

    @Test
    void anItemWithoutLayerTagsDrawsNothing() {
        assertTrue(new ItemLayers(Optional.empty(), Color.RED, Optional.empty()).drawsNothing());
        assertFalse(new ItemLayers(Optional.empty(), Color.WHITE, Optional.of("owner:hat")).drawsNothing());
    }
}
