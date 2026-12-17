package me.pinnacle.fragstealers;

import io.papermc.paper.event.block.BlockPreDispenseEvent;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Dispenser;
import org.bukkit.block.data.Directional;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.inventory.Inventory;

import java.util.EnumSet;

/**
 * Guards Paper 26.4's data-driven dispense behaviors before they execute.
 * Hopper settings continue to govern ordinary inventory transfers, not
 * arbitrary dispenser transformations or placement.
 */
public final class AutomationProtectionListener implements Listener {
    private static final BlockFace[] HORIZONTAL = {
        BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST
    };
    private final FragStealers plugin;

    public AutomationProtectionListener(FragStealers plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPreDispense(BlockPreDispenseEvent event) {
        Block source = event.getBlock();
        // Droppers retain their normal inventory-move policy.
        if (source.getType() != Material.DISPENSER
            || !(source.getBlockData() instanceof Directional directional)) {
            return;
        }
        Block target = source.getRelative(directional.getFacing());
        if (target == null) return;

        // A custom behavior can insert, transform, or place regardless of the
        // item's material. Cancel before any of those behaviors execute.
        if (plugin.anyProtectedBlock(target) || protectedChest(target)) {
            event.setCancelled(true);
            return;
        }

        // A placement/transform at the target may join a protected chest, or
        // create a jukebox beneath it. The API does not expose a reliable
        // classification of every custom behavior. Reserve only these
        // immediate attachment/playlist positions, not a radius around storage.
        if (protectedChest(target.getRelative(BlockFace.UP))) {
            event.setCancelled(true);
            return;
        }
        for (BlockFace face : HORIZONTAL) {
            if (protectedChest(target.getRelative(face))) {
                event.setCancelled(true);
                return;
            }
        }
    }

    // Run ahead of the existing HIGHEST inventory move listener. Resolve
    // the live chest connection even if the persistence mapping is stale.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryMove(InventoryMoveItemEvent event) {
        EnumSet<ProtectionType> source = protectionTypes(event.getSource());
        EnumSet<ProtectionType> destination = protectionTypes(event.getDestination());

        if (source.isEmpty() && destination.isEmpty()) return;

        // Do not infer the initiator from the source: a hopper pulling out
        // of a dispenser is still a hopper operation.
        Inventory initiator = event.getInitiator();
        boolean dispenserInitiated = initiator != null
            && initiator.getHolder() instanceof Dispenser;
        if (dispenserInitiated
            || source.contains(ProtectionType.SHOP) || destination.contains(ProtectionType.SHOP)
            || source.contains(ProtectionType.MAILBOX) || destination.contains(ProtectionType.MAILBOX)
            || (source.contains(ProtectionType.LOCK) && !plugin.hopperTakeEnabled())
            || (destination.contains(ProtectionType.LOCK) && !plugin.hopperPutEnabled())) {
            event.setCancelled(true);
        }
    }

    private EnumSet<ProtectionType> protectionTypes(Inventory inventory) {
        EnumSet<ProtectionType> types = EnumSet.noneOf(ProtectionType.class);
        for (Block block : plugin.resolver().inventoryBlocks(inventory)) {
            addType(types, block);
            if (isChest(block)) {
                for (Block connected : plugin.resolver().connectedBlocks(block)) {
                    if (!connected.equals(block)) addType(types, connected);
                }
            }
        }
        return types;
    }

    private void addType(EnumSet<ProtectionType> types, Block block) {
        ProtectionType type = plugin.containerType(block);
        if (type != null) types.add(type);
    }

    private boolean protectedChest(Block block) {
        if (!isChest(block)) return false;
        return plugin.anyContainerProtected(block)
            || plugin.resolver().connectedBlocks(block).stream().anyMatch(plugin::anyContainerProtected);
    }

    private static boolean isChest(Block block) {
        if (block == null) return false;
        Material type = block.getType();
        return type != null && (type == Material.CHEST || type == Material.TRAPPED_CHEST
            || type.name().endsWith("COPPER_CHEST"));
    }
}
