package me.pinnacle.fragstealers.shop;

import me.pinnacle.fragstealers.BlockKey;
import me.pinnacle.fragstealers.FragStealers;
import me.pinnacle.fragstealers.MasterKeyManager;
import me.pinnacle.fragstealers.data.ShopData;
import me.pinnacle.fragstealers.data.ShopManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ShopPayment26_4Test {
    @Test
    void safeDefaultNewAndExistingCurrenciesRemainAllowed() {
        for (String name : List.of("ICE_BALL", "PACKED_ICE_BRICKS", "MUSIC_DISC_FLURRY",
                "OAK_BOAT", "CHEST_MINECART", "EMERALD")) {
            assertTrue(ItemCatalog.isSafePaymentMaterial(Material.valueOf(name), ignored -> true), name);
        }
    }

    @Test
    void statefulPaymentsAndNonItemsStayExcluded() {
        for (String name : List.of("POTION", "SPLASH_POTION", "LINGERING_POTION", "TIPPED_ARROW",
                "FILLED_MAP", "SNOWY_VILLAGE_MAP", "AXOLOTL_BUCKET", "ENCHANTED_BOOK", "FIREWORK_ROCKET")) {
            assertFalse(ItemCatalog.isSafePaymentMaterial(Material.valueOf(name), ignored -> true), name);
        }
        assertFalse(ItemCatalog.isSafePaymentMaterial(Material.BARRIER, ignored -> false));
        assertFalse(ItemCatalog.isSafePaymentMaterial(null, ignored -> true));
    }

    @Test
    void completePaymentRemovalRejectsModifiedItemsAndNeverWritesPartialPayment() {
        PlayerInventory inventory = mock(PlayerInventory.class);
        ItemStack plain = stack(Material.OAK_BOAT, 1);
        ItemStack modified = stack(Material.OAK_BOAT, 1);
        ItemStack template = stack(Material.OAK_BOAT, 1);
        when(plain.isSimilar(template)).thenReturn(true);
        when(modified.isSimilar(template)).thenReturn(false);
        when(inventory.getStorageContents()).thenReturn(new ItemStack[]{plain, modified});
        assertFalse(ItemUtil.tryRemovePayment(inventory, Material.OAK_BOAT, 2, item -> item.isSimilar(template)));
        verify(inventory, never()).setStorageContents(any(ItemStack[].class));
        assertTrue(ItemUtil.tryRemovePayment(inventory, Material.OAK_BOAT, 1, item -> item.isSimilar(template)));
        verify(inventory).setStorageContents(argThat(items -> items[0] == null && items[1] == modified));
    }

    @Test
    void inventoryCapacityRespectsItemAndInventoryStackLimits() {
        PlayerInventory inventory = mock(PlayerInventory.class);
        when(inventory.getMaxStackSize()).thenReturn(16);
        when(inventory.getStorageContents()).thenReturn(new ItemStack[]{null});
        ItemStack incoming = stack(Material.ICE_BALL, 17);
        when(incoming.getMaxStackSize()).thenReturn(64);
        assertFalse(ItemUtil.canFitAfterPayment(inventory, Material.EMERALD, 0, List.of(incoming)));
        when(incoming.getAmount()).thenReturn(16);
        assertTrue(ItemUtil.canFitAfterPayment(inventory, Material.EMERALD, 0, List.of(incoming)));
    }

    @Test
    void collectionOverflowRestoresStorageWithoutDroppingOrDebiting() {
        FragStealers plugin = mock(FragStealers.class);
        ShopManager manager = mock(ShopManager.class);
        Player player = mock(Player.class);
        PlayerInventory inventory = mock(PlayerInventory.class);
        ItemStack[] before = new ItemStack[]{null};
        ItemStack payment = stack(Material.ICE_BALL, 1);
        HashMap<Integer, ItemStack> overflow = new HashMap<>();
        overflow.put(0, payment);
        when(plugin.error(anyString())).thenReturn(Component.text("error"));
        when(player.getInventory()).thenReturn(inventory);
        when(inventory.getStorageContents()).thenReturn(before);
        when(inventory.addItem(any(ItemStack.class))).thenReturn(overflow);
        ShopData shop = shop(Material.ICE_BALL, 1, 7L);
        try (MockedStatic<ItemCatalog> catalog = mockStatic(ItemCatalog.class);
             MockedStatic<ItemUtil> util = mockStatic(ItemUtil.class, CALLS_REAL_METHODS)) {
            catalog.when(() -> ItemCatalog.isSafePaymentMaterial(Material.ICE_BALL)).thenReturn(true);
            util.when(() -> ItemUtil.fitAmount(inventory, Material.ICE_BALL, 7L)).thenReturn(1);
            util.when(() -> ItemUtil.split(Material.ICE_BALL, 1L)).thenReturn(List.of(payment));
            new ShopMenuService(plugin, manager).collectPayments(player, shop);
        }
        assertEquals(7L, shop.earnings());
        verify(inventory).setStorageContents(argThat(items -> items.length == 1 && items[0] == null));
        verify(manager, never()).save();
        verify(player, never()).getWorld();
    }

    @Test
    void purchaseOverflowRestoresStockPaymentAndBalance() {
        FragStealers plugin = mock(FragStealers.class);
        ShopManager manager = mock(ShopManager.class);
        MasterKeyManager keys = mock(MasterKeyManager.class);
        Player player = mock(Player.class);
        PlayerInventory inventory = mock(PlayerInventory.class);
        Inventory stock = mock(Inventory.class);
        ItemStack sold = stack(Material.DIAMOND, 1);
        ItemStack payment = stack(Material.EMERALD, 1);
        when(payment.isSimilar(any(ItemStack.class))).thenReturn(true);
        when(plugin.masterKeys()).thenReturn(keys);
        when(plugin.shopsEnabled()).thenReturn(true);
        when(plugin.error(anyString())).thenReturn(Component.text("error"));
        when(player.getInventory()).thenReturn(inventory);
        when(inventory.getMaxStackSize()).thenReturn(64);
        when(inventory.getStorageContents()).thenReturn(new ItemStack[]{payment, null});
        when(stock.getSize()).thenReturn(1);
        when(stock.getItem(0)).thenReturn(sold);
        when(stock.getContents()).thenReturn(new ItemStack[]{sold});
        ShopData shop = shop(Material.EMERALD, 1, 7L);
        when(manager.inventory(shop)).thenReturn(stock);
        HashMap<Integer, ItemStack> overflow = new HashMap<>();
        overflow.put(0, sold);
        when(inventory.addItem(any(ItemStack.class))).thenReturn(overflow);
        try (MockedStatic<ItemCatalog> catalog = mockStatic(ItemCatalog.class);
             MockedConstruction<ItemStack> construction = mockConstruction(ItemStack.class)) {
            catalog.when(() -> ItemCatalog.isSafePaymentMaterial(Material.EMERALD)).thenReturn(true);
            new ShopMenuService(plugin, manager).buy(player, shop);
        }
        assertEquals(7L, shop.earnings());
        verify(stock).setContents(argThat(items -> items[0] == sold));
        verify(inventory).setStorageContents(argThat(items -> items[0] == payment));
        verify(manager, never()).save();
        verify(player, never()).getWorld();
    }

    @Test
    void unsupportedLegacyCurrencyIsNotReconstructedOrDebited() {
        FragStealers plugin = mock(FragStealers.class);
        ShopManager manager = mock(ShopManager.class);
        Player player = mock(Player.class);
        when(plugin.error(anyString())).thenReturn(Component.text("error"));
        ShopData shop = shop(Material.TIPPED_ARROW, 1, 27L);
        try (MockedStatic<ItemCatalog> catalog = mockStatic(ItemCatalog.class)) {
            catalog.when(() -> ItemCatalog.isSafePaymentMaterial(Material.TIPPED_ARROW)).thenReturn(false);
            new ShopMenuService(plugin, manager).collectPayments(player, shop);
        }
        assertEquals(27L, shop.earnings());
        verify(player, never()).getInventory();
        verify(manager, never()).save();
    }

    @Test
    void fullEarningsCounterRefusesNewPurchasesBeforeMovingItems() {
        FragStealers plugin = mock(FragStealers.class);
        ShopManager manager = mock(ShopManager.class);
        Player player = mock(Player.class);
        Inventory stock = mock(Inventory.class);
        when(plugin.shopsEnabled()).thenReturn(true);
        when(plugin.error(anyString())).thenReturn(Component.text("error"));
        ShopData shop = shop(Material.EMERALD, 1, Long.MAX_VALUE);
        when(manager.inventory(shop)).thenReturn(stock);
        try (MockedStatic<ItemCatalog> catalog = mockStatic(ItemCatalog.class)) {
            catalog.when(() -> ItemCatalog.isSafePaymentMaterial(Material.EMERALD)).thenReturn(true);
            new ShopMenuService(plugin, manager).buy(player, shop);
        }
        assertEquals(Long.MAX_VALUE, shop.earnings());
        verifyNoInteractions(stock);
        verify(player, never()).getInventory();
        verify(manager, never()).save();
    }

    private static ShopData shop(Material price, int quantity, long earnings) {
        return new ShopData(new BlockKey("world", 0, 64, 0), Set.of(new BlockKey("world", 0, 64, 1)),
            UUID.randomUUID(), "Owner", Material.DIAMOND, 1, price, quantity, earnings);
    }

    private static ItemStack stack(Material type, int amount) {
        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(type);
        when(item.getAmount()).thenReturn(amount);
        when(item.getMaxStackSize()).thenReturn(64);
        when(item.clone()).thenReturn(item);
        return item;
    }
}
