# FragStealers 26.4.1-1.2.1 runtime and upgrade verification (#57, #63)

## Automated upgrade coverage

The released baseline is [26.3-1.2.0](https://github.com/mccreeper1318/fragstealers/tree/26.3-1.2.0). Its lock, shop, mailbox, trust, audit and config fields were compared with the current persistence loaders. The existing schemas are retained; no automatic data migration is introduced.

The new 26.3-format fixture exercises actual YAML manager load/save/reload with two connected halves for each protection type, a 26.3 Poplar sale material, a plain boat currency, a balance above the 32-bit integer range, a preserved unsupported legacy tipped-arrow balance, per-protection trust isolation, audit records and the actual released config keys. It uses fresh manager instances across three passes. The existing 26.2 fixture remains enabled. A separate AtomicYaml test simulates a runtime serialization error after writing a temporary file, verifies the previous file is intact and the temporary file is cleaned up, and verifies a subsequent successful save.

CI #186 passed the full build and automated regression suite, including the new upgrade and atomic-save tests, against Paper 26.4 build 71 alpha at commit `135ce988a6f1b73fb6a8c5d198092bfa40c54ed6`. These headless checks do not serialize native Minecraft items or load a real server/world. They do not establish actual live compatibility.

The target for Beta 1 is Paper 26.4.1 build 88 beta, Java 25, and `FragStealers-26.4.1-1.2.1-beta.1.jar`. Verify the tagged JAR checksum and current CI results before deploying; the alpha CI results above are historical evidence only. [Beta publication and pre-test instructions](paper-26.4.1-beta-readiness.md).

## Live-server checklist

Use the owner's live server testing process, not a required separate staging server. Only perform the upgrade when the owner is ready for a maintenance window. Stop the server and take a restorable backup of all worlds, player data, Paper and plugin configs, the previous plugin/server JARs, and the complete plugins/FragStealers directory. Verify that the backup is readable before changing anything. Minecraft world upgrades are not safely reversed by swapping the old JAR back in; restore the full pre-upgrade backup if rollback is needed. Do not deliberately corrupt live persistence files or run destructive tests on player-owned inventories. Use disposable test containers/items on the live server; use the automated suite for simulated write failures.

Before installing, verify all protected chest locations (including unloaded chunks and both halves) are free of jukeboxes directly below them. Remove or relocate conflicting jukeboxes before proceeding; if the inspection is incomplete, postpone beta deployment. Confirm inventory-move events are enabled in Paper configuration and no other plugin bypasses the supported event paths. Stop and restore the backup if a protected transfer or item-loss regression is observed.

Record the previous and new Minecraft/Paper builds, Java version, plugin version and commit/JAR checksum, backup location, date, tester, and result for each case. Mark untested cases NOT RUN and failures with reproduction steps. Retest the relevant paths after the final stable API pin.

| Case | Expected result | Live status |
| --- | --- | --- |
| Startup and restart | No plugin/API errors, data loads, no unexpected configuration changes | NOT RUN |
| Existing ordinary locks | Owner, access/manage trust and permitted Master Key access work; unauthorized access/break is denied; sign/container coordinates unchanged | NOT RUN |
| Connected containers | Single/double chest and barrel records remain correct; new attachments cannot bypass authorization | NOT RUN |
| Existing shops | Stock and metadata, sale/price settings and stored balances survive; owner collects correctly; legacy unsupported balances remain intact | NOT RUN |
| Existing mailboxes | Exact slots/counts and item components survive upgrade and restart, including second-half slots; pickup/deposit and notifications work | NOT RUN |
| Trust/audit/Master Keys | UUIDs, levels and recent audit entries preserved; pre-upgrade Master Keys still recognized; revocation and key removal revalidate open views | NOT RUN |
| Inventory inputs | Mouse and keyboard button activation, click/shift/drag/double-click, hotbar/offhand, drops, creative and bundle actions obey intended permissions | NOT RUN |
| Automation | Hopper flags apply to locks; shops/mailboxes reject transfers; test dropper, crafter, hopper/minecart and dispenser insertion/placement/transformation, single/double/copper chest and barrel, checking source/destination counts and unprotected controls | NOT RUN |
| Jukeboxes | Unprotected playlists work; conflicting new layouts and manual interactions blocked; actual automatic-swap protection requires upstream hook (#52) | BLOCKED for automatic swap |
| Environmental protection | Piston, explosion and fire protections prevent damage to disposable protected fixtures | NOT RUN |
| New catalog | All 28 new item types accessible with correct categories/stack limits; no prohibited entries in sale or payment pickers | NOT RUN |
| Item integrity | Compare full metadata/components for normal/custom boats and minecarts, freezing variants, dispense behavior, names, enchantments and custom stack sizes in stock/mail before and after upgrade | NOT RUN |
| Full inventories | Purchase/collection returns correct items and balances without loss, overflow drops or duplication; retry after freeing space | NOT RUN |
| Final restart | Reopen representative protections and reconcile before/after records, items, balances and permissions | NOT RUN |

## Release blockers

- No live runtime test was performed for this change. Do not close #57 as fully verified until the owner reports actual results.
- #52 remains a separate blocker: the pinned beta API has no cancellable playlist swap event. Remove existing jukeboxes beneath protected storage before any live upgrade; do not test automatic transfer on valuable stock.
- #53 depends on real Paper event delivery, with inventory-move events enabled. Native item serialization and actual keyboard input remain live-only checks.
- #59 requires the stable Paper 26.4.1 API before stable plugin release. No stable release is authorized by this checklist.
