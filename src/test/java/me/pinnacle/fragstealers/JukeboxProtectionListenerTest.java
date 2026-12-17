package me.pinnacle.fragstealers;

import net.kyori.adventure.text.Component;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class JukeboxProtectionListenerTest {
    private FragStealers plugin;
    private ContainerResolver resolver;
    private Player player;
    private JukeboxProtectionListener listener;

    @BeforeEach
    void setUp() {
        plugin = mock(FragStealers.class);
        resolver = mock(ContainerResolver.class);
        player = mock(Player.class);
        when(plugin.resolver()).thenReturn(resolver);
        when(plugin.error(anyString())).thenReturn(Component.text("blocked"));
        listener = new JukeboxProtectionListener(plugin);
    }

    @ParameterizedTest
    @ValueSource(strings = {"[fs]", "[fs shop]", "[fs mail]", " [FS  SHOP] "})
    void deniesProtectionCreationOverJukebox(String tag) {
        Block sign = block(Material.OAK_WALL_SIGN);
        Block chest = chestAboveJukebox(Material.CHEST);
        when(resolver.findAttachedContainer(sign)).thenReturn(Optional.of(chest));
        when(resolver.connectedBlocks(chest)).thenReturn(Set.of(chest));
        SignChangeEvent event = signEvent(sign, tag);
        listener.onSignChange(event);
        verify(event).setCancelled(true);
    }

    @Test
    void deniesProtectionWhenOtherChestHalfIsAboveJukebox() {
        Block sign = block(Material.OAK_WALL_SIGN);
        Block first = block(Material.CHEST);
        Block second = chestAboveJukebox(Material.CHEST);
        when(resolver.findAttachedContainer(sign)).thenReturn(Optional.of(first));
        when(resolver.connectedBlocks(first)).thenReturn(Set.of(first, second));
        SignChangeEvent event = signEvent(sign, "[fs]");
        listener.onSignChange(event);
        verify(event).setCancelled(true);
    }

    @Test
    void leavesNormalProtectionAndBarrelsAlone() {
        Block sign = block(Material.OAK_WALL_SIGN);
        Block barrel = block(Material.BARREL);
        Block jukebox = block(Material.JUKEBOX);
        when(barrel.getRelative(BlockFace.DOWN)).thenReturn(jukebox);
        when(resolver.findAttachedContainer(sign)).thenReturn(Optional.of(barrel));
        when(resolver.connectedBlocks(barrel)).thenReturn(Set.of(barrel));
        SignChangeEvent event = signEvent(sign, "[fs]");
        listener.onSignChange(event);
        verify(event, never()).setCancelled(true);
    }

    @Test
    void deniesJukeboxUnderProtectedChestRegardlessOfHopperSettings() {
        Block jukebox = block(Material.JUKEBOX);
        Block chest = block(Material.TRAPPED_CHEST);
        when(jukebox.getRelative(BlockFace.UP)).thenReturn(chest);
        when(resolver.connectedBlocks(chest)).thenReturn(Set.of(chest));
        when(plugin.anyContainerProtected(chest)).thenReturn(true);
        when(plugin.hopperTakeEnabled()).thenReturn(true);
        when(plugin.hopperPutEnabled()).thenReturn(true);
        BlockPlaceEvent event = placeEvent(jukebox);
        listener.onBlockPlace(event);
        verify(event).setCancelled(true);
    }

    @Test
    void leavesUnprotectedPlaylistsAlone() {
        Block jukebox = block(Material.JUKEBOX);
        Block chest = block(Material.CHEST);
        when(jukebox.getRelative(BlockFace.UP)).thenReturn(chest);
        when(resolver.connectedBlocks(chest)).thenReturn(Set.of(chest));
        BlockPlaceEvent event = placeEvent(jukebox);
        listener.onBlockPlace(event);
        verify(event, never()).setCancelled(true);

        PlayerInteractEvent interaction = mock(PlayerInteractEvent.class);
        when(interaction.getAction()).thenReturn(Action.RIGHT_CLICK_BLOCK);
        when(interaction.getClickedBlock()).thenReturn(jukebox);
        listener.onJukeboxInteract(interaction);
        verify(interaction, never()).setCancelled(true);
    }

    @Test
    void deniesPlacementUnderConnectedProtectedHalf() {
        Block jukebox = block(Material.JUKEBOX);
        Block chest = block(Material.CHEST);
        Block other = block(Material.CHEST);
        when(jukebox.getRelative(BlockFace.UP)).thenReturn(chest);
        when(resolver.connectedBlocks(chest)).thenReturn(Set.of(chest, other));
        when(plugin.anyContainerProtected(other)).thenReturn(true);
        BlockPlaceEvent event = placeEvent(jukebox);
        listener.onBlockPlace(event);
        verify(event).setCancelled(true);
    }

    @Test
    void deniesAttachmentEvenWhenMappingHasNotRefreshed() {
        Block placed = chestAboveJukebox(Material.CHEST);
        Block neighbor = block(Material.CHEST);
        when(placed.getRelative(BlockFace.EAST)).thenReturn(neighbor);
        when(resolver.connectedBlocks(placed)).thenReturn(Set.of(placed));
        when(resolver.connectedBlocks(neighbor)).thenReturn(Set.of(neighbor));
        when(plugin.anyContainerProtected(neighbor)).thenReturn(true);
        BlockPlaceEvent event = placeEvent(placed);
        listener.onBlockPlace(event);
        verify(event).setCancelled(true);
    }

    @Test
    void blocksManualInteractionWithExistingConflict() {
        Block jukebox = block(Material.JUKEBOX);
        Block chest = block(Material.CHEST);
        when(jukebox.getRelative(BlockFace.UP)).thenReturn(chest);
        when(resolver.connectedBlocks(chest)).thenReturn(Set.of(chest));
        when(plugin.anyContainerProtected(chest)).thenReturn(true);
        PlayerInteractEvent event = mock(PlayerInteractEvent.class);
        when(event.getAction()).thenReturn(Action.RIGHT_CLICK_BLOCK);
        when(event.getClickedBlock()).thenReturn(jukebox);
        when(event.getPlayer()).thenReturn(player);
        listener.onJukeboxInteract(event);
        verify(event).setCancelled(true);
    }

    @Test
    void warnsOnlyOnceAboutExistingLoadedConflict() {
        Block chest = chestAboveJukebox(Material.CHEST);
        World world = mock(World.class);
        when(chest.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");
        when(resolver.connectedBlocks(chest)).thenReturn(Set.of(chest));
        when(plugin.anyContainerProtected(chest)).thenReturn(true);
        BlockState state = mock(BlockState.class);
        when(state.getBlock()).thenReturn(chest);
        Chunk chunk = mock(Chunk.class);
        when(chunk.getTileEntities()).thenReturn(new BlockState[]{state});
        Logger logger = mock(Logger.class);
        when(plugin.getLogger()).thenReturn(logger);
        listener.warnExistingConflicts(chunk);
        listener.warnExistingConflicts(chunk);
        verify(logger, times(1)).warning(anyString());
    }

    private Block block(Material type) {
        Block block = mock(Block.class);
        when(block.getType()).thenReturn(type);
        return block;
    }

    private Block chestAboveJukebox(Material type) {
        Block chest = block(type);
        Block jukebox = block(Material.JUKEBOX);
        when(chest.getRelative(BlockFace.DOWN)).thenReturn(jukebox);
        return chest;
    }

    private SignChangeEvent signEvent(Block sign, String tag) {
        SignChangeEvent event = mock(SignChangeEvent.class);
        when(event.getBlock()).thenReturn(sign);
        when(event.getPlayer()).thenReturn(player);
        when(event.line(0)).thenReturn(Component.text(tag));
        return event;
    }

    private BlockPlaceEvent placeEvent(Block block) {
        BlockPlaceEvent event = mock(BlockPlaceEvent.class);
        when(event.getBlockPlaced()).thenReturn(block);
        when(event.getPlayer()).thenReturn(player);
        return event;
    }
}
