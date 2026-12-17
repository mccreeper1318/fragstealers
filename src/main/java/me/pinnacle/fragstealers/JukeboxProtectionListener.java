package me.pinnacle.fragstealers;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Temporary layout safeguards until Paper provides a cancellable playlist-swap
 * event. These prevent ordinary player-created conflicts, but cannot cancel
 * automatic vanilla swaps in a pre-existing or externally created layout.
 */
public final class JukeboxProtectionListener implements Listener {
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final BlockFace[] HORIZONTAL = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};
    private static final String MESSAGE = "FragStealers-protected chests cannot be used as jukebox playlists. Remove or relocate the jukebox first.";
    private final FragStealers plugin;
    private final Set<BlockKey> warned = new HashSet<>();

    public JukeboxProtectionListener(FragStealers plugin) {
        this.plugin = plugin;
    }

    // Run before ProtectionListener registers the protection at HIGHEST.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSignChange(SignChangeEvent event) {
        Component line = event.line(0);
        if (line == null) return;
        String tag = PLAIN.serialize(line).trim().toLowerCase(Locale.ROOT);
        if (tag.startsWith("[") && tag.endsWith("]") && tag.length() > 2) {
            tag = tag.substring(1, tag.length() - 1).trim();
        }
        tag = tag.replaceAll("\\s+", " ");
        if (!tag.equals("fs") && !tag.equals("fs shop") && !tag.equals("fs mail")) return;
        if (plugin.anyProtectedBlock(event.getBlock())) return; // Existing protection, not creation.
        Block container = plugin.resolver().findAttachedContainer(event.getBlock()).orElse(null);
        if (container != null && connected(container).stream().anyMatch(this::hasJukeboxBelow)) {
            event.setCancelled(true);
            deny(event.getPlayer());
        }
    }

    // Run before existing chest attachment handling schedules a mapping refresh.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Block placed = event.getBlockPlaced();
        boolean conflict = false;
        if (placed.getType() == Material.JUKEBOX) {
            conflict = isProtectedPlaylistChest(placed.getRelative(BlockFace.UP));
        } else if (isPlaylistChest(placed)) {
            Set<Block> connected = connected(placed);
            conflict = connected.stream().anyMatch(plugin::anyContainerProtected)
                && connected.stream().anyMatch(this::hasJukeboxBelow);

            // Neighbor state can lag a placement event. Conservatively prevent a
            // same-type attachment beside protected storage when either half
            // sits over a jukebox. Ordinary unprotected chests are unaffected.
            if (!conflict) {
                for (BlockFace face : HORIZONTAL) {
                    Block neighbor = placed.getRelative(face);
                    if (neighbor == null || neighbor.getType() != placed.getType()) continue;
                    if (isProtectedPlaylistChest(neighbor)
                        && (hasJukeboxBelow(placed) || hasJukeboxBelow(neighbor))) {
                        conflict = true;
                        break;
                    }
                }
            }
        }
        if (conflict) {
            event.setCancelled(true);
            deny(event.getPlayer());
        }
    }

    // Reduce manual skipping/ejection risk in existing conflicts while the
    // administrator removes the jukebox. This is not an automatic-swap hook.
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onJukeboxInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && block != null
            && block.getType() == Material.JUKEBOX
            && isProtectedPlaylistChest(block.getRelative(BlockFace.UP))) {
            event.setCancelled(true);
            deny(event.getPlayer());
        }
    }

    public void warnOnEnable() {
        plugin.getLogger().warning("Paper 26.4 playlist swap cancellation is not yet available in this build. "
            + "Layout safeguards are active, but existing or externally created jukebox/chest conflicts "
            + "can still transfer records automatically. Remove jukeboxes below protected chests before use.");
        for (World world : plugin.getServer().getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) warnExistingConflicts(chunk);
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        warnExistingConflicts(event.getChunk());
    }

    void warnExistingConflicts(Chunk chunk) {
        for (BlockState state : chunk.getTileEntities()) {
            Block block = state.getBlock();
            if (hasJukeboxBelow(block) && isProtectedPlaylistChest(block)
                && warned.add(BlockKey.from(block))) {
                plugin.getLogger().warning("Unsafe jukebox layout at protected chest "
                    + BlockKey.from(block).serialize()
                    + ". Remove or relocate the jukebox; automatic playlist swaps are not intercepted.");
            }
        }
    }

    private boolean isProtectedPlaylistChest(Block block) {
        return isPlaylistChest(block) && connected(block).stream().anyMatch(plugin::anyContainerProtected);
    }

    private Set<Block> connected(Block block) {
        Set<Block> result = new LinkedHashSet<>(plugin.resolver().connectedBlocks(block));
        result.add(block);
        return result;
    }

    private boolean hasJukeboxBelow(Block block) {
        if (!isPlaylistChest(block)) return false;
        Block below = block.getRelative(BlockFace.DOWN);
        return below != null && below.getType() == Material.JUKEBOX;
    }

    private boolean isPlaylistChest(Block block) {
        if (block == null) return false;
        Material type = block.getType();
        if (type == null) return false;
        // Vanilla playlist container families, including all waxed/oxidized copper variants.
        return type == Material.CHEST || type == Material.TRAPPED_CHEST
            || type.name().endsWith("COPPER_CHEST");
    }

    private void deny(Player player) {
        player.sendMessage(plugin.error(MESSAGE));
    }
}
