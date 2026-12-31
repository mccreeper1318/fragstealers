package me.pinnacle.fragstealers;

import me.pinnacle.fragstealers.data.AuditLogManager;
import me.pinnacle.fragstealers.data.ChestLock;
import me.pinnacle.fragstealers.data.LockManager;
import me.pinnacle.fragstealers.data.MailboxManager;
import me.pinnacle.fragstealers.data.ShopManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class LockOwnerSignNoticeTest {
    private static final UUID CREATOR = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final String NOTICE = "Container protected for you (Creator). Line 2 was ignored. "
        + "To assign a lock to someone else, you need permission and a Master Key in either hand.";
    private static final String UNKNOWN = "Player 'Other' is not known to this server. Check the spelling and make sure they have joined before.";
    private static final String MAIL_DENIED = "Only an authorized administrator holding a Master Key in either hand can create a mailbox for another player.";

    @TempDir
    Path dataFolder;

    enum Storage {
        CHEST, BARREL
    }

    enum KeyHand {
        NONE, MAIN, OFF
    }

    @ParameterizedTest
    @EnumSource(Storage.class)
    void unauthorizedOtherOwnerCreatesSelfLockWithNoticeAndNoLookup(Storage storage) {
        for (KeyHand hand : KeyHand.values()) {
            // With no key, even a user with delegation permission falls back.
            // A genuine key without the use permission falls back in either hand.
            Fixture f = fixture(storage, "  Other  ", hand, hand == KeyHand.NONE);
            f.listener.onSignChange(f.event);
            f.assertSavedLock(CREATOR, "Creator", NOTICE);
            verify(f.server, never()).getPlayerExact(anyString());
            verify(f.server, never()).getOfflinePlayers();
            verifyNoInteractions(f.audit);
        }
    }

    @ParameterizedTest
    @EnumSource(Storage.class)
    void blankAndOwnNameKeepNormalSuccess(Storage storage) {
        for (String requested : List.of("", "  ", "Creator", "  cReAtOr  ")) {
            Fixture f = fixture(storage, requested, KeyHand.NONE, false);
            f.listener.onSignChange(f.event);
            f.assertSavedLock(CREATOR, "Creator", "Container protected.");
            verify(f.server, never()).getPlayerExact(anyString());
            verify(f.server, never()).getOfflinePlayers();
            verifyNoInteractions(f.audit);
        }
    }

    @ParameterizedTest
    @EnumSource(Storage.class)
    void authorizedDelegationWorksInEitherHand(Storage storage) {
        for (KeyHand hand : List.of(KeyHand.MAIN, KeyHand.OFF)) {
            Fixture f = fixture(storage, " Other ", hand, true);
            OfflinePlayer known = mock(OfflinePlayer.class);
            when(known.getName()).thenReturn("Other");
            when(known.getUniqueId()).thenReturn(OTHER);
            when(known.hasPlayedBefore()).thenReturn(true);
            when(f.server.getOfflinePlayers()).thenReturn(new OfflinePlayer[] {known});

            f.listener.onSignChange(f.event);

            f.assertSavedLock(OTHER, "Other", "Container protected for Other.");
            verify(f.server).getPlayerExact("Other");
            verify(f.audit).log(f.creator, "CREATED_LOCK_FOR_PLAYER", ProtectionType.LOCK,
                OTHER, "Other", BlockKey.from(f.sign), "Created a lock on behalf of Other.");
        }
    }

    @ParameterizedTest
    @EnumSource(Storage.class)
    void authorizedUnknownOwnerStillRejectedInEitherHand(Storage storage) {
        for (KeyHand hand : List.of(KeyHand.MAIN, KeyHand.OFF)) {
            Fixture f = fixture(storage, "Other", hand, true);
            f.listener.onSignChange(f.event);
            f.assertRejected(UNKNOWN);
            verify(f.server).getPlayerExact("Other");
            verifyNoInteractions(f.audit);
        }
    }

    @ParameterizedTest
    @EnumSource(Storage.class)
    void mailboxStillRejectsUnauthorizedDelegation(Storage storage) {
        for (KeyHand hand : KeyHand.values()) {
            Fixture f = fixture(storage, "Other", hand, hand == KeyHand.NONE);
            when(f.event.line(0)).thenReturn(Component.text("[fs mail]"));
            f.listener.onSignChange(f.event);
            f.assertRejected(MAIL_DENIED);
            verify(f.mailboxes, never()).add(any());
            verify(f.server, never()).getPlayerExact(anyString());
        }
    }

    @Test
    void mailboxStillRejectsUnknownOwnerWithAuthorizedOffhandKey() {
        Fixture f = fixture(Storage.BARREL, "Other", KeyHand.OFF, true);
        when(f.event.line(0)).thenReturn(Component.text("[fs mail]"));
        f.listener.onSignChange(f.event);
        f.assertRejected(UNKNOWN);
        verify(f.mailboxes, never()).add(any());
        verify(f.server).getPlayerExact("Other");
    }

    @Test
    void noSuccessNoticeWhenLockCreationFails() {
        Fixture f = fixture(Storage.CHEST, "Other", KeyHand.NONE, true);
        LockManager failingLocks = mock(LockManager.class);
        when(failingLocks.create(any(), eq(f.sign), eq(CREATOR), eq("Creator"))).thenReturn(false);
        when(f.plugin.locks()).thenReturn(failingLocks);

        f.listener.onSignChange(f.event);

        f.assertRejected("Could not create this protection.");
        verify(failingLocks).create(any(), eq(f.sign), eq(CREATOR), eq("Creator"));
    }

    @Test
    void missingLockCreationPermissionStillRejects() {
        Fixture f = fixture(Storage.BARREL, "Other", KeyHand.OFF, true);
        when(f.creator.hasPermission("fragstealers.lock.create")).thenReturn(false);
        f.listener.onSignChange(f.event);
        f.assertRejected("You do not have permission to create locks.");
    }

    private Fixture fixture(Storage storage, String requested, KeyHand hand, boolean usePermission) {
        // Each scenario has independent persisted data and real lock/attachment logic.
        return new Fixture(storage, requested, hand, usePermission,
            dataFolder.resolve(UUID.randomUUID().toString()));
    }

    private static final class Fixture {
        final FragStealers plugin = mock(FragStealers.class);
        final Server server = mock(Server.class);
        final World world = mock(World.class);
        final Player creator = mock(Player.class);
        final PlayerInventory hands = mock(PlayerInventory.class);
        final SignChangeEvent event = mock(SignChangeEvent.class);
        final Block sign = mock(Block.class);
        final Block container = mock(Block.class);
        final Inventory inventory = mock(Inventory.class);
        final TrustManager trust = mock(TrustManager.class);
        final AuditLogManager audit = mock(AuditLogManager.class);
        final MailboxManager mailboxes = mock(MailboxManager.class);
        final ContainerResolver resolver = new ContainerResolver();
        final LockManager locks;
        final ProtectionListener listener;

        Fixture(Storage storage, String requested, KeyHand hand, boolean usePermission, Path folder) {
            when(plugin.getDataFolder()).thenReturn(folder.toFile());
            when(plugin.getName()).thenReturn("FragStealers");
            when(plugin.namespace()).thenReturn("fragstealers");
            when(plugin.getLogger()).thenReturn(Logger.getLogger("LockOwnerSignNoticeTest"));
            when(plugin.getServer()).thenReturn(server);
            when(plugin.resolver()).thenReturn(resolver);
            ShopManager shops = mock(ShopManager.class);
            when(plugin.shops()).thenReturn(shops);
            when(plugin.mailboxes()).thenReturn(mailboxes);
            when(plugin.trust()).thenReturn(trust);
            when(plugin.audit()).thenReturn(audit);
            when(plugin.mailEnabled()).thenReturn(true);
            when(plugin.success(anyString())).thenAnswer(invocation -> Component.text(invocation.<String>getArgument(0)));
            when(plugin.error(anyString())).thenAnswer(invocation -> Component.text(invocation.<String>getArgument(0)));
            when(server.getOfflinePlayers()).thenReturn(new OfflinePlayer[0]);

            locks = new LockManager(plugin, resolver);
            when(plugin.locks()).thenReturn(locks);
            MasterKeyManager keys = new MasterKeyManager(plugin);
            when(plugin.masterKeys()).thenReturn(keys);
            when(creator.getUniqueId()).thenReturn(CREATOR);
            when(creator.getName()).thenReturn("Creator");
            when(creator.hasPermission("fragstealers.lock.create")).thenReturn(true);
            when(creator.hasPermission("fragstealers.mail.create")).thenReturn(true);
            when(creator.hasPermission(MasterKeyManager.USE_PERMISSION)).thenReturn(usePermission);
            when(creator.getInventory()).thenReturn(hands);
            if (hand != KeyHand.NONE) {
                ItemStack key = masterKey();
                if (hand == KeyHand.MAIN) when(hands.getItemInMainHand()).thenReturn(key);
                else when(hands.getItemInOffHand()).thenReturn(key);
            }

            when(world.getName()).thenReturn("world");
            when(sign.getWorld()).thenReturn(world);
            when(sign.getY()).thenReturn(65);
            when(container.getWorld()).thenReturn(world);
            when(container.getY()).thenReturn(64);
            Sign signState = mock(Sign.class);
            when(sign.getState()).thenReturn(signState);
            when(sign.getRelative(BlockFace.DOWN)).thenReturn(container);
            if (storage == Storage.CHEST) {
                Chest chest = mock(Chest.class);
                when(container.getType()).thenReturn(Material.CHEST);
                when(container.getState()).thenReturn(chest);
                when(chest.getInventory()).thenReturn(inventory);
                when(inventory.getHolder()).thenReturn(chest);
            } else {
                Barrel barrel = mock(Barrel.class);
                when(container.getType()).thenReturn(Material.BARREL);
                when(container.getState()).thenReturn(barrel);
                when(barrel.getInventory()).thenReturn(inventory);
                when(inventory.getHolder()).thenReturn(barrel);
            }
            when(inventory.getContents()).thenReturn(new ItemStack[0]);
            when(inventory.getViewers()).thenReturn(List.of());
            when(trust.clear(eq(ProtectionType.LOCK), any(BlockKey.class))).thenReturn(true);
            when(event.getPlayer()).thenReturn(creator);
            when(event.getBlock()).thenReturn(sign);
            when(event.line(0)).thenReturn(Component.text("[fs]"));
            when(event.line(1)).thenReturn(Component.text(requested));

            listener = new ProtectionListener(plugin);
        }

        void assertSavedLock(UUID ownerUuid, String ownerName, String message) {
            verify(event, never()).setCancelled(true);
            verify(event).line(0, Component.text("[protected]"));
            verify(event).line(1, Component.text(ownerName));
            verify(creator).sendMessage(Component.text(message));
            verify(plugin).success(message);
            verify(plugin, never()).error(anyString());
            assertEquals(1, locks.count());
            LockManager reloaded = new LockManager(plugin, resolver);
            reloaded.load();
            ChestLock saved = reloaded.bySign(sign).orElseThrow();
            assertEquals(ownerUuid, saved.ownerUuid());
            assertEquals(ownerName, saved.ownerName());
            assertSame(saved, reloaded.byContainer(container).orElseThrow());
        }

        void assertRejected(String message) {
            verify(event).setCancelled(true);
            verify(creator).sendMessage(Component.text(message));
            verify(plugin).error(message);
            verify(plugin, never()).success(anyString());
            verify(event, never()).line(eq(0), any(Component.class));
            verify(event, never()).line(eq(1), any(Component.class));
            assertEquals(0, locks.count());
        }

        private static ItemStack masterKey() {
            ItemStack key = mock(ItemStack.class);
            ItemMeta meta = mock(ItemMeta.class);
            PersistentDataContainer data = mock(PersistentDataContainer.class);
            when(key.getType()).thenReturn(Material.WOODEN_AXE);
            when(key.hasItemMeta()).thenReturn(true);
            when(key.getItemMeta()).thenReturn(meta);
            when(meta.getPersistentDataContainer()).thenReturn(data);
            when(data.get(eq(new NamespacedKey("fragstealers", "master_key")), eq(PersistentDataType.BYTE)))
                .thenReturn((byte) 1);
            return key;
        }
    }
}
