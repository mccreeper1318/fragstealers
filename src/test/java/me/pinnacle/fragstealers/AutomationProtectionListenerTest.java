package me.pinnacle.fragstealers;

import io.papermc.paper.event.block.BlockPreDispenseEvent;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Dispenser;
import org.bukkit.block.Dropper;
import org.bukkit.block.data.Directional;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Set;

import static org.mockito.Mockito.*;

class AutomationProtectionListenerTest {
    private FragStealers plugin;
    private ContainerResolver resolver;
    private AutomationProtectionListener listener;

    @BeforeEach
    void setUp() {
        plugin = mock(FragStealers.class);
        resolver = mock(ContainerResolver.class);
        when(plugin.resolver()).thenReturn(resolver);
        listener = new AutomationProtectionListener(plugin);
    }

    @Test
    void blocksDispenserBeforeBehaviorCanModifyProtectedSignOrContainer() {
        Block target = block(Material.OAK_WALL_SIGN);
        when(plugin.anyProtectedBlock(target)).thenReturn(true);
        BlockPreDispenseEvent event = preDispense(Material.DISPENSER, target);
        listener.onPreDispense(event);
        verify(event).setCancelled(true);
    }

    @Test
    void blocksDirectProtectedChestEvenWithHopperInsertionEnabled() {
        Block target = block(Material.CHEST);
        when(plugin.anyProtectedBlock(target)).thenReturn(true);
        when(plugin.hopperPutEnabled()).thenReturn(true);
        BlockPreDispenseEvent event = preDispense(Material.DISPENSER, target);
        listener.onPreDispense(event);
        verify(event).setCancelled(true);
    }

    @Test
    void blocksDispenserTargetingNewHalfOfProtectedChest() {
        Block target = block(Material.TRAPPED_CHEST);
        Block registered = block(Material.TRAPPED_CHEST);
        when(resolver.connectedBlocks(target)).thenReturn(Set.of(target, registered));
        when(plugin.anyContainerProtected(registered)).thenReturn(true);
        BlockPreDispenseEvent event = preDispense(Material.DISPENSER, target);
        listener.onPreDispense(event);
        verify(event).setCancelled(true);
    }

    @Test
    void blocksAutomatedPlacementOrTransformationAtChestAttachmentPosition() {
        Block target = block(Material.AIR);
        Block chest = block(Material.CHEST);
        when(target.getRelative(BlockFace.NORTH)).thenReturn(chest);
        when(plugin.anyContainerProtected(chest)).thenReturn(true);
        BlockPreDispenseEvent event = preDispense(Material.DISPENSER, target);
        listener.onPreDispense(event);
        verify(event).setCancelled(true);
    }

    @Test
    void blocksAutomatedPlacementUnderProtectedPlaylistChest() {
        Block target = block(Material.AIR);
        Block chest = block(Material.CHEST);
        when(target.getRelative(BlockFace.UP)).thenReturn(chest);
        when(plugin.anyContainerProtected(chest)).thenReturn(true);
        BlockPreDispenseEvent event = preDispense(Material.DISPENSER, target);
        listener.onPreDispense(event);
        verify(event).setCancelled(true);
    }

    @Test
    void leavesUnprotectedDispenserTargetAlone() {
        Block target = block(Material.CHEST);
        when(resolver.connectedBlocks(target)).thenReturn(Set.of(target));
        BlockPreDispenseEvent event = preDispense(Material.DISPENSER, target);
        listener.onPreDispense(event);
        verify(event, never()).setCancelled(true);
    }

    @Test
    void doesNotApplyDispenserLayoutPolicyToDropper() {
        Block target = block(Material.CHEST);
        when(plugin.anyProtectedBlock(target)).thenReturn(true);
        BlockPreDispenseEvent event = preDispense(Material.DROPPER, target);
        listener.onPreDispense(event);
        verify(event, never()).setCancelled(true);
    }

    @ParameterizedTest
    @EnumSource(ProtectionType.class)
    void rejectsDispenserInitiatedInsertionIntoAllProtectionTypes(ProtectionType type) {
        Inventory source = mock(Inventory.class);
        Dispenser dispenser = mock(Dispenser.class);
        when(source.getHolder()).thenReturn(dispenser);
        Inventory destination = inventoryFor(type, false);
        when(plugin.hopperTakeEnabled()).thenReturn(true);
        when(plugin.hopperPutEnabled()).thenReturn(true);
        InventoryMoveItemEvent event = move(source, destination, source);
        listener.onInventoryMove(event);
        verify(event).setCancelled(true);
    }

    @ParameterizedTest
    @EnumSource(value = ProtectionType.class, names = {"SHOP", "MAILBOX"})
    void blocksTransfersBothDirectionsForShopOrMailboxEvenWithStaleHalf(ProtectionType type) {
        Inventory protectedInventory = inventoryFor(type, true);
        Inventory unprotected = mock(Inventory.class);
        when(plugin.hopperTakeEnabled()).thenReturn(true);
        when(plugin.hopperPutEnabled()).thenReturn(true);
        InventoryMoveItemEvent extraction = move(protectedInventory, unprotected, unprotected);
        InventoryMoveItemEvent insertion = move(unprotected, protectedInventory, unprotected);
        listener.onInventoryMove(extraction);
        listener.onInventoryMove(insertion);
        verify(extraction).setCancelled(true);
        verify(insertion).setCancelled(true);
    }

    @Test
    void staleHalfOfLockStillHonorsBothHopperSettings() {
        Inventory locked = inventoryFor(ProtectionType.LOCK, true);
        Inventory hopper = mock(Inventory.class);
        InventoryMoveItemEvent extraction = move(locked, hopper, hopper);
        InventoryMoveItemEvent insertion = move(hopper, locked, hopper);
        when(plugin.hopperTakeEnabled()).thenReturn(false);
        when(plugin.hopperPutEnabled()).thenReturn(true);
        listener.onInventoryMove(extraction);
        listener.onInventoryMove(insertion);
        verify(extraction).setCancelled(true);
        verify(insertion, never()).setCancelled(true);

        InventoryMoveItemEvent reverseExtraction = move(locked, hopper, hopper);
        InventoryMoveItemEvent reverseInsertion = move(hopper, locked, hopper);
        when(plugin.hopperTakeEnabled()).thenReturn(true);
        when(plugin.hopperPutEnabled()).thenReturn(false);
        listener.onInventoryMove(reverseExtraction);
        listener.onInventoryMove(reverseInsertion);
        verify(reverseExtraction, never()).setCancelled(true);
        verify(reverseInsertion).setCancelled(true);
    }

    @Test
    void dropperInsertionRemainsAllowedWhenLockAllowsInsertion() {
        Inventory dropper = mock(Inventory.class);
        Dropper holder = mock(Dropper.class);
        when(dropper.getHolder()).thenReturn(holder);
        Inventory locked = inventoryFor(ProtectionType.LOCK, false);
        when(plugin.hopperPutEnabled()).thenReturn(true);
        InventoryMoveItemEvent event = move(dropper, locked, dropper);
        listener.onInventoryMove(event);
        verify(event, never()).setCancelled(true);
    }

    @Test
    void hopperPullFromDispenserIsNotMistakenForDispenserInitiatedTransfer() {
        Inventory source = mock(Inventory.class);
        Dispenser holder = mock(Dispenser.class);
        when(source.getHolder()).thenReturn(holder);
        // Simulate the initiator being the destination rather than the source.
        Inventory destination = inventoryFor(ProtectionType.LOCK, false);
        when(plugin.hopperPutEnabled()).thenReturn(true);
        InventoryMoveItemEvent event = move(source, destination, destination);
        listener.onInventoryMove(event);
        verify(event, never()).setCancelled(true);
    }

    @Test
    void unrelatedTransfersRemainAllowed() {
        Inventory source = mock(Inventory.class);
        Inventory destination = mock(Inventory.class);
        InventoryMoveItemEvent event = move(source, destination, source);
        listener.onInventoryMove(event);
        verify(event, never()).setCancelled(true);
    }

    private Block block(Material material) {
        Block block = mock(Block.class);
        when(block.getType()).thenReturn(material);
        return block;
    }

    private BlockPreDispenseEvent preDispense(Material material, Block target) {
        Block source = block(material);
        Directional data = mock(Directional.class);
        when(source.getBlockData()).thenReturn(data);
        when(data.getFacing()).thenReturn(BlockFace.EAST);
        when(source.getRelative(BlockFace.EAST)).thenReturn(target);
        BlockPreDispenseEvent event = mock(BlockPreDispenseEvent.class);
        when(event.getBlock()).thenReturn(source);
        return event;
    }

    private Inventory inventoryFor(ProtectionType type, boolean staleHalf) {
        Inventory inventory = mock(Inventory.class);
        Block visible = block(Material.CHEST);
        Block registered = staleHalf ? block(Material.CHEST) : visible;
        when(resolver.inventoryBlocks(inventory)).thenReturn(Set.of(visible));
        when(resolver.connectedBlocks(visible)).thenReturn(staleHalf
            ? Set.of(visible, registered) : Set.of(visible));
        when(plugin.containerType(registered)).thenReturn(type);
        return inventory;
    }

    private InventoryMoveItemEvent move(Inventory source, Inventory destination, Inventory initiator) {
        InventoryMoveItemEvent event = mock(InventoryMoveItemEvent.class);
        when(event.getSource()).thenReturn(source);
        when(event.getDestination()).thenReturn(destination);
        when(event.getInitiator()).thenReturn(initiator);
        return event;
    }
}
