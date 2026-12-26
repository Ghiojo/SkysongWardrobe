package org.skysongdev.skysongwardrobe.wardrobe;

import org.bukkit.Material;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongwardrobe.SkysongWardrobe;
import org.skysongdev.skysongwardrobe.config.MannequinEquipment;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.skysongdev.skysongwardrobe.wardrobe.WardrobeMenuTest.BOOTS;
import static org.skysongdev.skysongwardrobe.wardrobe.WardrobeMenuTest.COAT;

class WardrobeMenuListenerTest {
    @TempDir
    Path folder;
    private ServerMock server;
    private PlayerMock player;
    private WardrobeRepository wardrobes;
    private WardrobeRepository mannequinWardrobes;
    private WardrobeMenu menu;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        SkysongWardrobe plugin = MockBukkit.load(SkysongWardrobe.class);
        player = server.addPlayer();
        wardrobes = new WardrobeRepository(folder, Logger.getAnonymousLogger());
        mannequinWardrobes = new WardrobeRepository(folder.resolve("mannequins"), Logger.getAnonymousLogger());
        // Only the listener under test may handle the menu, not the plugin's own one.
        HandlerList.unregisterAll(plugin);
        server.getPluginManager().registerEvents(
                new WardrobeMenuListener(WardrobeKinds.of(wardrobes, mannequinWardrobes, server), plugin.configuration(),
                        server, Logger.getAnonymousLogger()), plugin);
        menu = new WardrobeMenu(wardrobes.load(player.getUniqueId()), WardrobeMenuTest.layout(), WardrobeMenuTest.tags());
        player.openInventory(menu.getInventory());
        server.getPluginManager().clearEvents();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void aClickOnAKindsOwnButtonGoesToItAndMovesNoItem() {
        int[] clicks = {0};
        menu.addon(new MenuAddon() {
            @Override
            public java.util.Optional<ItemStack> itemAt(int position) {
                return position == 53 ? java.util.Optional.of(new ItemStack(Material.PAPER, 1 + clicks[0])) : java.util.Optional.empty();
            }

            @Override
            public boolean click(int position) {
                clicks[0] += position == 53 ? 1 : 0;
                return position == 53;
            }
        });
        view().setCursor(new ItemStack(Material.LEATHER_CHESTPLATE));

        assertTrue(click(53, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());

        assertEquals(1, clicks[0]);
        assertEquals(Material.LEATHER_CHESTPLATE, view().getCursor().getType());
        // Redrawn after the click, so the button shows its new state.
        assertEquals(2, menu.getInventory().getItem(53).getAmount());
        assertEquals(Material.GRAY_STAINED_GLASS_PANE, menu.getInventory().getItem(52).getType());
    }

    @Test
    void cursorItemGoesInOneAtATimeAndSaves() {
        view().setCursor(new ItemStack(Material.LEATHER_CHESTPLATE, 2));

        assertTrue(click(COAT, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());

        assertEquals(1, view().getCursor().getAmount());
        assertEquals(Material.LEATHER_CHESTPLATE, menu.getInventory().getItem(COAT).getType());
        assertTrue(Files.isRegularFile(folder.resolve(player.getUniqueId() + ".yml")));
    }

    @Test
    void refusedItemStaysOnTheCursorWithAMessage() {
        view().setCursor(new ItemStack(Material.DIAMOND));

        click(COAT, ClickType.LEFT, InventoryAction.PLACE_ALL);

        assertEquals(Material.DIAMOND, view().getCursor().getType());
        assertNotNull(player.nextActionBar());
    }

    @Test
    void clickingAStoredItemReturnsItToTheInventory() {
        menu.placeInto(BOOTS, new ItemStack(Material.LEATHER_BOOTS));

        click(BOOTS, ClickType.LEFT, InventoryAction.PICKUP_ALL);

        assertTrue(player.getInventory().contains(Material.LEATHER_BOOTS));
        assertNull(menu.getInventory().getItem(BOOTS));
    }

    @Test
    void shiftClickFromTheInventoryUsesTheSlotRules() {
        // Set and read the item through the view, which maps the raw slot to the player's inventory.
        int raw = rawSlotOfHotbar(0);
        view().setItem(raw, new ItemStack(Material.LEATHER_BOOTS, 2));
        InventoryClickEvent event = new InventoryClickEvent(view(), InventoryType.SlotType.QUICKBAR, raw,
                ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY);
        server.getPluginManager().callEvent(event);

        assertTrue(event.isCancelled());
        assertEquals(1, view().getItem(raw).getAmount());
        assertEquals(Material.LEATHER_BOOTS, menu.getInventory().getItem(BOOTS).getType());
    }

    @Test
    void fillerAndNumberKeysAndDragsAreRefused() {
        assertTrue(click(0, ClickType.LEFT, InventoryAction.PICKUP_ALL).isCancelled());
        assertEquals(Material.GRAY_STAINED_GLASS_PANE, menu.getInventory().getItem(0).getType());

        player.getInventory().setItem(0, new ItemStack(Material.LEATHER_CHESTPLATE));
        assertTrue(click(COAT, ClickType.NUMBER_KEY, InventoryAction.HOTBAR_SWAP).isCancelled());
        assertNull(menu.getInventory().getItem(COAT));

        InventoryDragEvent drag = new InventoryDragEvent(view(), null, new ItemStack(Material.LEATHER_CHESTPLATE),
                false, Map.of(COAT, new ItemStack(Material.LEATHER_CHESTPLATE)));
        server.getPluginManager().callEvent(drag);
        assertEquals(Event.Result.DENY, drag.getResult());
    }

    @Test
    void closingAChangedMenuFiresTheUpdateEventForTheOwner() {
        player.closeInventory();
        server.getPluginManager().assertEventNotFired(WardrobeUpdateEvent.class);

        player.openInventory(menu.getInventory());
        menu.placeInto(COAT, new ItemStack(Material.LEATHER_CHESTPLATE));
        player.closeInventory();

        server.getPluginManager().assertEventFired(WardrobeUpdateEvent.class, event -> event.getPlayer() == player);
    }

    @Test
    void aMannequinsMenuSavesToItsOwnFolderAndAsksForARender() {
        UUID mannequin = UUID.randomUUID();
        WardrobeMenu dressing = WardrobeMenu.forMannequin(mannequinWardrobes.load(mannequin), WardrobeMenuTest.layout(),
                WardrobeMenuTest.tags());
        player.openInventory(dressing.getInventory());
        view().setCursor(new ItemStack(Material.IRON_HELMET));

        click(MannequinEquipment.HEAD.position(), ClickType.LEFT, InventoryAction.PLACE_ALL);
        player.closeInventory();

        assertTrue(Files.isRegularFile(folder.resolve("mannequins").resolve(mannequin + ".yml")));
        server.getPluginManager().assertEventFired(MannequinUpdateEvent.class, event -> event.getMannequin().equals(mannequin));
        server.getPluginManager().assertEventNotFired(WardrobeUpdateEvent.class);
    }

    private InventoryClickEvent click(int slot, ClickType type, InventoryAction action) {
        InventoryClickEvent event = new InventoryClickEvent(view(), InventoryType.SlotType.CONTAINER, slot, type, action,
                type == ClickType.NUMBER_KEY ? 0 : -1);
        server.getPluginManager().callEvent(event);
        return event;
    }

    /** Raw slots run through the menu, then the 27 storage slots, then the hotbar. */
    private int rawSlotOfHotbar(int hotbar) {
        return view().getTopInventory().getSize() + 27 + hotbar;
    }

    private InventoryView view() {
        return player.getOpenInventory();
    }
}
