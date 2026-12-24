package me.pinnacle.fragstealers;

import org.bukkit.Material;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.Crafter;
import org.bukkit.block.Dispenser;
import org.bukkit.block.DoubleChest;
import org.bukkit.block.Dropper;
import org.bukkit.block.Hopper;
import org.bukkit.entity.minecart.HopperMinecart;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

/**
 * The beta still delivers InventoryMoveItemEvent for these automation paths.
 * Use actual event initiator semantics and the real ContainerResolver with
 * mocked server holders; native event delivery and item restoration are live checks.
 */
class AutomationBeta26_4_1Test {
    enum Machine {
        CRAFTER(Crafter.class),
        DROPPER(Dropper.class),
        DISPENSER(Dispenser.class),
        HOPPER(Hopper.class),
        HOPPER_MINECART(HopperMinecart.class);

        private final Class<? extends InventoryHolder> holderType;

        Machine(Class<? extends InventoryHolder> holderType) {
            this.holderType = holderType;
        }

        Inventory inventory() {
            Inventory inventory = mock(Inventory.class);
            InventoryHolder holder = mock(holderType);
            when(inventory.getHolder()).thenReturn(holder);
            return inventory;
        }
    }

    enum Storage {
        SINGLE_CHEST, BARREL, DOUBLE_CHEST, COPPER_DOUBLE_CHEST, STALE_COPPER_HALF
    }

    static Stream<Arguments> protectedTransfers() {
        return Arrays.stream(Machine.values()).flatMap(machine ->
            Arrays.stream(Storage.values()).flatMap(storage ->
                Arrays.stream(ProtectionType.values()).map(type ->
                    Arguments.of(machine, storage, type))));
    }

    @ParameterizedTest(name = "{0}: {1} / {2}")
    @MethodSource("protectedTransfers")
    void realHolderResolutionRetainsDirectionalRules(Machine machine, Storage storage, ProtectionType type) {
        FragStealers plugin = mock(FragStealers.class);
        when(plugin.resolver()).thenReturn(new ContainerResolver());
        AutomationProtectionListener listener = new AutomationProtectionListener(plugin);
        Inventory protectedInventory = protectedStorage(plugin, storage, type);
        Inventory automatedInventory = machine.inventory();

        // A transfer out is initiated by the receiving automation (hopper pull);
        // a transfer in is initiated by the source automation. The latter includes
        // the changed dropper/crafter event paths.
        for (boolean hopperPut : new boolean[] {false, true}) {
            for (boolean hopperTake : new boolean[] {false, true}) {
                when(plugin.hopperPutEnabled()).thenReturn(hopperPut);
                when(plugin.hopperTakeEnabled()).thenReturn(hopperTake);
                boolean alwaysDeny = type != ProtectionType.LOCK || machine == Machine.DISPENSER;
                checkMove(listener, automatedInventory, protectedInventory, true,
                    alwaysDeny || !hopperPut);
                checkMove(listener, protectedInventory, automatedInventory, false,
                    alwaysDeny || !hopperTake);
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Machine.class)
    void unprotectedTransfersAreNotRestricted(Machine machine) {
        FragStealers plugin = mock(FragStealers.class);
        when(plugin.resolver()).thenReturn(new ContainerResolver());
        Inventory automated = machine.inventory();
        Inventory unprotected = protectedStorage(plugin, Storage.DOUBLE_CHEST, null);
        AutomationProtectionListener listener = new AutomationProtectionListener(plugin);
        checkMove(listener, automated, unprotected, true, false);
        checkMove(listener, unprotected, automated, false, false);
    }

    private static void checkMove(AutomationProtectionListener listener, Inventory source,
                                  Inventory destination, boolean sourceInitiates, boolean denied) {
        ItemStack payload = mock(ItemStack.class);
        InventoryMoveItemEvent event = new InventoryMoveItemEvent(source, payload, destination, sourceInitiates);
        listener.onInventoryMove(event);

        assertEquals(denied, event.isCancelled());
        assertSame(payload, event.getItem());
        verifyNoInteractions(payload);
        // Holder lookup is the only direct inventory interaction. In particular,
        // neither the move payload nor the source or destination slots are edited.
        verify(source, atLeastOnce()).getHolder();
        verify(destination, atLeastOnce()).getHolder();
        verifyNoMoreInteractions(source, destination);
    }

    private static Inventory protectedStorage(FragStealers plugin, Storage storage, ProtectionType type) {
        if (storage == Storage.BARREL) {
            Block block = mock(Block.class);
            Barrel barrel = mock(Barrel.class);
            Inventory inventory = mock(Inventory.class);
            when(block.getType()).thenReturn(Material.BARREL);
            when(block.getState()).thenReturn(barrel);
            when(barrel.getBlock()).thenReturn(block);
            when(inventory.getHolder()).thenReturn(barrel);
            when(plugin.containerType(block)).thenReturn(type);
            return inventory;
        }

        Material material = storage == Storage.COPPER_DOUBLE_CHEST || storage == Storage.STALE_COPPER_HALF
            ? Material.COPPER_CHEST : Material.CHEST;
        Chest first = chest(material);
        Inventory inventory = mock(Inventory.class);
        if (storage == Storage.SINGLE_CHEST) {
            when(first.getInventory()).thenReturn(inventory);
            when(inventory.getHolder()).thenReturn(first);
            when(plugin.containerType(first.getBlock())).thenReturn(type);
            return inventory;
        }

        Chest second = chest(material);
        DoubleChest combined = mock(DoubleChest.class);
        when(combined.getLeftSide()).thenReturn(first);
        when(combined.getRightSide()).thenReturn(second);
        when(inventory.getHolder()).thenReturn(combined);
        when(first.getInventory()).thenReturn(inventory);
        when(second.getInventory()).thenReturn(inventory);
        // Only the second half is registered in the saved mapping.
        when(plugin.containerType(second.getBlock())).thenReturn(type);
        if (storage == Storage.STALE_COPPER_HALF) {
            Inventory visibleHalf = mock(Inventory.class);
            when(visibleHalf.getHolder()).thenReturn(first);
            return visibleHalf;
        }
        return inventory;
    }

    private static Chest chest(Material material) {
        Block block = mock(Block.class);
        Chest chest = mock(Chest.class);
        when(block.getType()).thenReturn(material);
        when(block.getState()).thenReturn(chest);
        when(chest.getBlock()).thenReturn(block);
        return chest;
    }
}
