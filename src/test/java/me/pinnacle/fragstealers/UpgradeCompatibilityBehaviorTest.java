package me.pinnacle.fragstealers;

import me.pinnacle.fragstealers.data.AuditLogManager;
import me.pinnacle.fragstealers.data.ChestLock;
import me.pinnacle.fragstealers.data.LockManager;
import me.pinnacle.fragstealers.data.MailboxData;
import me.pinnacle.fragstealers.data.MailboxManager;
import me.pinnacle.fragstealers.data.ShopData;
import me.pinnacle.fragstealers.data.ShopManager;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UpgradeCompatibilityBehaviorTest {
    private static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID TRUSTED = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final BlockKey LOCK_SIGN = new BlockKey("world", 10, 64, 10);
    private static final BlockKey LOCK_CONTAINER = new BlockKey("world", 10, 64, 11);
    private static final BlockKey SHOP_SIGN = new BlockKey("world", 20, 64, 20);
    private static final BlockKey SHOP_CONTAINER = new BlockKey("world", 20, 64, 21);
    private static final BlockKey MAIL_SIGN = new BlockKey("world", 30, 64, 30);
    private static final BlockKey MAIL_CONTAINER = new BlockKey("world", 30, 64, 31);

    @TempDir
    Path tempDir;

    @Test
    void released26_2DataLoadsSavesAndReloadsWithoutMigration() throws Exception {
        FragStealers plugin = mock(FragStealers.class);
        ContainerResolver resolver = mock(ContainerResolver.class);
        when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
        when(plugin.getLogger()).thenReturn(Logger.getLogger("UpgradeCompatibilityBehaviorTest"));

        writeReleased26_2Fixtures();
        String originalConfig = Files.readString(tempDir.resolve("config.yml"));

        LockManager locks = new LockManager(plugin, resolver);
        ShopManager shops = new ShopManager(plugin, resolver);
        MailboxManager mailboxes = new MailboxManager(plugin, resolver);
        TrustManager trust = new TrustManager(plugin);
        AuditLogManager audit = new AuditLogManager(plugin);

        locks.load();
        shops.load();
        mailboxes.load();
        trust.load();
        audit.loadAndPurge();

        assertLoadedState(locks, shops, mailboxes, trust);
        assertAuditEntryPresent();

        locks.save();
        shops.save();
        mailboxes.save();
        trust.save();
        audit.save();

        assertEquals(originalConfig, Files.readString(tempDir.resolve("config.yml")),
            "Existing 26.2 configuration must not be rewritten by persistence loading/saving");

        LockManager reloadedLocks = new LockManager(plugin, resolver);
        ShopManager reloadedShops = new ShopManager(plugin, resolver);
        MailboxManager reloadedMailboxes = new MailboxManager(plugin, resolver);
        TrustManager reloadedTrust = new TrustManager(plugin);
        AuditLogManager reloadedAudit = new AuditLogManager(plugin);

        reloadedLocks.load();
        reloadedShops.load();
        reloadedMailboxes.load();
        reloadedTrust.load();
        reloadedAudit.loadAndPurge();

        assertLoadedState(reloadedLocks, reloadedShops, reloadedMailboxes, reloadedTrust);
        assertAuditEntryPresent();
    }

    @Test
    void released26_3DataPreservesConnectedContainersBalancesAndTrustAcrossRestarts() throws Exception {
        FragStealers plugin = mock(FragStealers.class);
        ContainerResolver resolver = mock(ContainerResolver.class);
        when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
        when(plugin.getLogger()).thenReturn(Logger.getLogger("UpgradeCompatibilityBehaviorTest"));
        // Start from the shared persisted schema, then construct a 26.3-specific
        // fixture using the fields written by the released 26.3-1.2.0 managers.
        writeReleased26_2Fixtures();
        BlockKey lockHalf = new BlockKey("world", 11, 64, 11);
        BlockKey shopHalf = new BlockKey("world", 21, 64, 21);
        BlockKey mailHalf = new BlockKey("world", 31, 64, 31);
        BlockKey legacySign = new BlockKey("world", 40, 64, 40);
        BlockKey legacyContainer = new BlockKey("world", 40, 64, 41);
        UUID otherTrusted = UUID.fromString("00000000-0000-0000-0000-000000000003");
        long storedBalance = 3_000_000_000L;

        Path locksPath = tempDir.resolve("locks.yml");
        YamlConfiguration locksYaml = YamlConfiguration.loadConfiguration(locksPath.toFile());
        locksYaml.set("locks.lock-0.containers", List.of(LOCK_CONTAINER.serialize(), lockHalf.serialize()));
        locksYaml.save(locksPath.toFile());

        Path shopsPath = tempDir.resolve("shops.yml");
        YamlConfiguration shopsYaml = YamlConfiguration.loadConfiguration(shopsPath.toFile());
        String shopPath = "shops." + SHOP_SIGN.encoded();
        shopsYaml.set(shopPath + ".sell-material", "POPLAR_LOG");
        shopsYaml.set(shopPath + ".price-material", "OAK_BOAT");
        shopsYaml.set(shopPath + ".price-amount", 1);
        shopsYaml.set(shopPath + ".earnings", storedBalance);
        shopsYaml.set(shopPath + ".containers", List.of(SHOP_CONTAINER.serialize(), shopHalf.serialize()));
        String legacyPath = "shops." + legacySign.encoded();
        shopsYaml.set(legacyPath + ".sign", legacySign.serialize());
        shopsYaml.set(legacyPath + ".owner-uuid", OWNER.toString());
        shopsYaml.set(legacyPath + ".owner-name", "Owner");
        shopsYaml.set(legacyPath + ".configured", true);
        shopsYaml.set(legacyPath + ".sell-material", "DIAMOND");
        shopsYaml.set(legacyPath + ".sell-amount", 1);
        shopsYaml.set(legacyPath + ".price-material", "TIPPED_ARROW");
        shopsYaml.set(legacyPath + ".price-amount", 2);
        shopsYaml.set(legacyPath + ".earnings", 27L);
        shopsYaml.set(legacyPath + ".containers", List.of(legacyContainer.serialize()));
        shopsYaml.save(shopsPath.toFile());

        Path mailPath = tempDir.resolve("mailboxes.yml");
        YamlConfiguration mailYaml = YamlConfiguration.loadConfiguration(mailPath.toFile());
        mailYaml.set("mailboxes." + MAIL_SIGN.encoded() + ".containers",
            List.of(MAIL_CONTAINER.serialize(), mailHalf.serialize()));
        mailYaml.save(mailPath.toFile());

        Path trustPath = tempDir.resolve("trusted-players.yml");
        YamlConfiguration trustYaml = YamlConfiguration.loadConfiguration(trustPath.toFile());
        String shopTrust = "protections.shop." + SHOP_SIGN.encoded();
        trustYaml.set(shopTrust + ".sign", SHOP_SIGN.serialize());
        trustYaml.set(shopTrust + ".players." + TRUSTED + ".name", "TrustedPlayer");
        trustYaml.set(shopTrust + ".players." + TRUSTED + ".level", "ACCESS");
        String mailTrust = "protections.mailbox." + MAIL_SIGN.encoded();
        trustYaml.set(mailTrust + ".sign", MAIL_SIGN.serialize());
        trustYaml.set(mailTrust + ".players." + otherTrusted + ".name", "MailManager");
        trustYaml.set(mailTrust + ".players." + otherTrusted + ".level", "MANAGE");
        trustYaml.save(trustPath.toFile());

        Path auditPath = tempDir.resolve("audit-log.yml");
        YamlConfiguration auditYaml = YamlConfiguration.loadConfiguration(auditPath.toFile());
        auditYaml.set("entries.runtime-upgrade-fixture.details", "26.3 compatibility fixture");
        auditYaml.save(auditPath.toFile());

        String config = "hopper-take-item: false\nhopper-put-item: true\nfs-shops: true\nfs-mail: false\n";
        Files.writeString(tempDir.resolve("config.yml"), config);

        // Fresh managers on each pass model the persisted data boundary of a
        // restart. No live world, native item registry or client is mocked as
        // having successfully completed an actual server upgrade.
        for (int restart = 0; restart < 3; restart++) {
            LockManager locks = new LockManager(plugin, resolver);
            ShopManager shops = new ShopManager(plugin, resolver);
            MailboxManager mailboxes = new MailboxManager(plugin, resolver);
            TrustManager trust = new TrustManager(plugin);
            AuditLogManager audit = new AuditLogManager(plugin);
            locks.load();
            shops.load();
            mailboxes.load();
            trust.load();
            audit.loadAndPurge();

            assertEquals(1, locks.count());
            ChestLock lock = locks.bySign(LOCK_SIGN).orElseThrow();
            assertEquals(OWNER, lock.ownerUuid());
            assertEquals(Set.of(LOCK_CONTAINER, lockHalf), lock.containerKeys());

            assertEquals(2, shops.count());
            ShopData shop = shops.bySign(SHOP_SIGN);
            assertNotNull(shop);
            assertEquals(OWNER, shop.ownerUuid());
            assertEquals(Set.of(SHOP_CONTAINER, shopHalf), shop.containerKeys());
            assertEquals(Material.POPLAR_LOG, shop.sellMaterial());
            assertEquals(2, shop.sellAmount());
            assertEquals(Material.OAK_BOAT, shop.priceMaterial());
            assertEquals(1, shop.priceAmount());
            assertEquals(storedBalance, shop.earnings());
            ShopData legacy = shops.bySign(legacySign);
            assertNotNull(legacy);
            assertEquals(Material.TIPPED_ARROW, legacy.priceMaterial());
            assertEquals(2, legacy.priceAmount());
            assertEquals(27L, legacy.earnings());
            assertEquals(Set.of(legacyContainer), legacy.containerKeys());

            assertEquals(1, mailboxes.count());
            MailboxData mailbox = mailboxes.bySign(MAIL_SIGN);
            assertNotNull(mailbox);
            assertEquals(OWNER, mailbox.ownerUuid());
            assertEquals(Set.of(MAIL_CONTAINER, mailHalf), mailbox.containerKeys());
            assertEquals(54, mailbox.capacity());
            assertEquals(mailbox, mailboxes.byContainer(mailHalf));
            assertFalse(mailbox.hasMail());

            assertEquals(TrustLevel.MANAGE, trust.level(ProtectionType.LOCK, LOCK_SIGN, TRUSTED));
            assertTrue(trust.has(ProtectionType.SHOP, SHOP_SIGN, TRUSTED, TrustLevel.ACCESS));
            assertFalse(trust.has(ProtectionType.SHOP, SHOP_SIGN, TRUSTED, TrustLevel.MANAGE));
            assertEquals(TrustLevel.MANAGE, trust.level(ProtectionType.MAILBOX, MAIL_SIGN, otherTrusted));
            assertNull(trust.level(ProtectionType.MAILBOX, MAIL_SIGN, TRUSTED));
            assertNull(trust.level(ProtectionType.SHOP, legacySign, TRUSTED));
            assertEquals("26.3 compatibility fixture", YamlConfiguration.loadConfiguration(auditPath.toFile())
                .getString("entries.runtime-upgrade-fixture.details"));

            assertTrue(locks.save());
            assertTrue(shops.save());
            assertTrue(mailboxes.save());
            trust.save();
            audit.save();
            assertEquals(config, Files.readString(tempDir.resolve("config.yml")));
        }
    }

    private void writeReleased26_2Fixtures() throws Exception {
        YamlConfiguration locks = new YamlConfiguration();
        locks.set("locks.lock-0.sign", LOCK_SIGN.serialize());
        locks.set("locks.lock-0.owner-uuid", OWNER.toString());
        locks.set("locks.lock-0.owner-name", "Owner");
        locks.set("locks.lock-0.containers", List.of(LOCK_CONTAINER.serialize()));
        locks.save(tempDir.resolve("locks.yml").toFile());

        YamlConfiguration shops = new YamlConfiguration();
        String shopPath = "shops." + SHOP_SIGN.encoded();
        shops.set(shopPath + ".sign", SHOP_SIGN.serialize());
        shops.set(shopPath + ".owner-uuid", OWNER.toString());
        shops.set(shopPath + ".owner-name", "Owner");
        shops.set(shopPath + ".configured", true);
        shops.set(shopPath + ".sell-material", Material.DIAMOND.name());
        shops.set(shopPath + ".sell-amount", 2);
        shops.set(shopPath + ".price-material", Material.EMERALD.name());
        shops.set(shopPath + ".price-amount", 3);
        shops.set(shopPath + ".earnings", 12L);
        shops.set(shopPath + ".containers", List.of(SHOP_CONTAINER.serialize()));
        shops.save(tempDir.resolve("shops.yml").toFile());

        YamlConfiguration mailboxes = new YamlConfiguration();
        String mailPath = "mailboxes." + MAIL_SIGN.encoded();
        mailboxes.set(mailPath + ".sign", MAIL_SIGN.serialize());
        mailboxes.set(mailPath + ".owner-uuid", OWNER.toString());
        mailboxes.set(mailPath + ".owner-name", "Owner");
        mailboxes.set(mailPath + ".containers", List.of(MAIL_CONTAINER.serialize()));
        mailboxes.save(tempDir.resolve("mailboxes.yml").toFile());

        YamlConfiguration trusted = new YamlConfiguration();
        String trustPath = "protections.lock." + LOCK_SIGN.encoded() + ".players." + TRUSTED;
        trusted.set("protections.lock." + LOCK_SIGN.encoded() + ".sign", LOCK_SIGN.serialize());
        trusted.set(trustPath + ".name", "TrustedPlayer");
        trusted.set(trustPath + ".level", TrustLevel.MANAGE.name());
        trusted.save(tempDir.resolve("trusted-players.yml").toFile());

        YamlConfiguration audit = new YamlConfiguration();
        String auditPath = "entries.runtime-upgrade-fixture";
        audit.set(auditPath + ".epoch-millis", System.currentTimeMillis());
        audit.set(auditPath + ".timestamp", "2026-09-28T20:00:00Z");
        audit.set(auditPath + ".administrator-uuid", TRUSTED.toString());
        audit.set(auditPath + ".administrator-name", "Administrator");
        audit.set(auditPath + ".action", "REMOVED_LOCK");
        audit.set(auditPath + ".container-type", ProtectionType.LOCK.name());
        audit.set(auditPath + ".owner-uuid", OWNER.toString());
        audit.set(auditPath + ".owner-name", "Owner");
        audit.set(auditPath + ".location", LOCK_SIGN.serialize());
        audit.set(auditPath + ".details", "26.2 compatibility fixture");
        audit.save(tempDir.resolve("audit-log.yml").toFile());

        Files.writeString(tempDir.resolve("config.yml"), "shops-enabled: true\nmail-enabled: true\nhoppers:\n  take-from-locked: false\n  put-into-locked: true\n");
    }

    private void assertLoadedState(LockManager locks, ShopManager shops, MailboxManager mailboxes, TrustManager trust) {
        assertEquals(1, locks.count());
        ChestLock lock = locks.bySign(LOCK_SIGN).orElseThrow();
        assertEquals(OWNER, lock.ownerUuid());
        assertTrue(lock.containerKeys().contains(LOCK_CONTAINER));

        assertEquals(1, shops.count());
        ShopData shop = shops.bySign(SHOP_SIGN);
        assertNotNull(shop);
        assertEquals(Material.DIAMOND, shop.sellMaterial());
        assertEquals(2, shop.sellAmount());
        assertEquals(Material.EMERALD, shop.priceMaterial());
        assertEquals(3, shop.priceAmount());
        assertEquals(12L, shop.earnings());
        assertTrue(shop.containerKeys().contains(SHOP_CONTAINER));

        assertEquals(1, mailboxes.count());
        MailboxData mailbox = mailboxes.bySign(MAIL_SIGN);
        assertNotNull(mailbox);
        assertTrue(mailbox.containerKeys().contains(MAIL_CONTAINER));

        assertEquals(TrustLevel.MANAGE, trust.level(ProtectionType.LOCK, LOCK_SIGN, TRUSTED));
    }

    private void assertAuditEntryPresent() {
        YamlConfiguration audit = YamlConfiguration.loadConfiguration(tempDir.resolve("audit-log.yml").toFile());
        assertEquals("REMOVED_LOCK", audit.getString("entries.runtime-upgrade-fixture.action"));
        assertEquals("26.2 compatibility fixture", audit.getString("entries.runtime-upgrade-fixture.details"));
    }
}
