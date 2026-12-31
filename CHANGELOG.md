# FragStealers Changelog

## 26.4.1-1.2.1 (unreleased changes after Beta 1)

### Fixed
- Ordinary `[fs]` locks now confirm self-ownership and explain the Master Key requirement when a requested owner on line 2 is ignored. Normal self-locks, authorized delegation and mailbox rules are unchanged (#65).

### Testing
- Added chest and barrel sign-registration regressions with saved owner checks, main-hand/offhand Master Key permissions, known/unknown player validation and unchanged mailbox rejection behavior.

## 26.4.1-1.2.1 (Beta 1 preparation)

### Added
- Added an Ice & Snow shop catalog group and categorized all 28 new Minecraft 26.4 item types.

### Changed
- Updated from Paper 26.4 build 71 alpha to Paper 26.4.1 build 88 beta, with API version 26.4.1; Java 25 remains required.
- Retained existing storage formats, payment eligibility rules and earlier catalog groups.
- Updated documentation, version metadata and release preparation for the 26.4.1 beta.

### Fixed
- Prevented partial purchases, unchecked delivery overflow and payment collection drops before persistence; improved transaction rollback.
- Respected inventory and item stack limits and prevented earnings-counter overflow.
- Handled runtime serialization failures as failed atomic saves so rollback can run.

### Security
- Added provisional jukebox layout safeguards, manual interaction restrictions and existing-conflict warnings. Automatic playlist interception remains blocked by Paper PR #14577.
- Blocked dispenser behaviors targeting protected storage, signs and immediate attachment or playlist positions; rechecked connected chest halves during automated transfers without changing ordinary hopper/dropper rules.
- Revalidated ordinary lock clicks and drags even when viewing sessions or connected-container mappings are stale.
- Blocked unchecked bundle operations, creative clones, direct mailbox pickup-slot drops and unintended menu activation through non-standard clicks.

### Testing
- Expanded inventory, automation, catalog, payment, rollback and 26.3-format persistence regression tests.
- The previous full automated build and regression suite passed on build 71 alpha through CI #187. Added beta automation regression coverage using actual inventory move events and mocked server holders, including crafters, droppers, dispensers, hoppers and minecarts.
- Added a live-server upgrade checklist. Actual runtime and native item-codec verification remain outstanding.

### Build and Release
- Accept patch-version Minecraft release tags such as `26.4.1-1.2.1-beta.1`, retain historical formats and validate release type and source version through shared release tooling.
- Build and validate a prerelease preview JAR and SHA-256 checksum in ordinary CI without publishing a release. Stable packaging for current targets requires matching stable compile/test API pins.

### Release status
- Beta preparation only; no release or live test has been performed. Stable release requires the stable Paper 26.4.1 API and resolution of outstanding security and compatibility checks.

## 26.3-1.2.0

### Added

- Added Paper 26.3 item-catalog coverage for the new Poplar wood family, red shrubs, shelf mushrooms, straw beds, all cushion colors, concrete slab/stair variants, wool slab/stair variants, and explorer-map variants.
- Added dedicated `Poplar` and `Camping & Comfort` shop catalog groups for the new 26.3 materials where existing groups were not appropriate.
- Added automated 26.2-to-26.3 upgrade compatibility coverage for existing locks, shops and stored earnings, mailbox registrations, trusted-player mappings, audit data, and configuration.

### Changed

- Updated FragStealers from the Paper 26.2 release line to Paper 26.3 while continuing to require Java 25.
- Advanced the pinned Paper 26.3 beta API baseline from `26.3.build.134-beta` to `26.3.build.159-beta`.
- Advanced the pinned Paper 26.3 API from `26.3.build.159-beta` to stable `26.3.build.178-stable`.
- Updated `plugin.yml` to declare Paper API version `26.3` and advanced the plugin version to `26.3-1.2.0`.
- Updated the shop catalog classifier for Paper 26.3 materials while preserving the existing dynamic `Material`-based catalog behavior and runtime stack-size handling.
- Classified all 26.3 explorer-map variants under Books & Maps before wood-family prefix matching so maps such as the Jungle Pyramid map cannot fall into a wood category.
- Kept specialized `*_MAP` items available as sale stock while excluding them from payment selection because their state cannot be represented safely as material-and-count currency.
- Kept the existing FragStealers YAML persistence formats unchanged for the 26.3 update; no migration format was introduced for locks, shops, mailboxes, trust, audit data, or configuration.

### Fixed

- Replaced Paper's removed `InventoryAction.HOTBAR_MOVE_AND_READD` handling with `HOTBAR_SWAP` for protected shop and mailbox inventory interactions.
- Fixed 26.3 explorer maps being vulnerable to incorrect wood-family classification when their names begin with prefixes such as `JUNGLE_`.
- Kept direct physical shop backing inventories fail-closed when a click occurs without a valid stock session.

### Security

- Preserved shop and mailbox hotbar/offhand protections under Paper 26.3's consolidated `HOTBAR_SWAP` inventory action.
- Preserved hopper restrictions for ordinary locks and continued blocking hopper transfers that touch protected shops.
- Continued rejecting unsafe/stateful specialized maps as shop payment materials while allowing legitimate use as sale items.

### Testing

- Added focused Paper 26.3 regression tests for shop number-key swaps, mailbox offhand swaps, direct physical shop backing-inventory access, and hopper insertion/extraction restrictions.
- Added Paper 26.3 catalog regression coverage for Poplar materials, cushions, straw beds, red shrubs, shelf mushrooms, concrete slabs/stairs, wool slabs/stairs, and all explorer-map variants.
- Added a 26.2-format persistence round-trip test confirming that existing lock records, configured shops and earnings, mailbox registrations, trust mappings, audit entries, and configuration load, save, and reload under the 26.3 code without an unnecessary migration.
- Reviewed the existing authorization, stale-view, trust-revocation, Master Key, double-chest, shop, mailbox, transaction rollback, persistence-failure, hopper, and backing-inventory regression coverage against Paper 26.3.
- Completed live Paper 26.3 runtime and 26.2-upgrade compatibility testing with no observed authorization bypass, stale-access, duplication, item-loss, or persistence regression.
- Continued running the full automated suite and verified `clean build`, JAR validation, and artifact generation against the current pinned Paper 26.3 API.

### Build and Release

- Added `-Xlint:removal -Werror` to the main Java compile so APIs marked for removal by Paper fail CI instead of silently remaining in the codebase.
- Kept the Paper API excluded from Dependabot so Paper version changes remain explicitly reviewed and pinned.
- Updated prerelease version parsing to support multi-part release bases and tags such as `26.3-1.2.0-beta.1` while retaining older formats such as `26.2-7-rc.1`.
- Prerelease builds continue to require an existing GitHub prerelease and verify that the prerelease base version matches `build.gradle.kts` before uploading JAR and checksum assets.

## 26.2-1.1.6

### Added

- Added Dependabot version-update configuration for Gradle dependencies and GitHub Actions, with update pull requests targeting the `dev` branch.

### Fixed

- Fixed the GitHub Actions build workflow so direct pushes to the `dev` branch trigger validation builds in addition to `dev/**` branches.

### Build and Release

- Configured weekly Dependabot checks for supported Gradle and GitHub Actions dependencies.
- Explicitly excluded `io.papermc.paper:paper-api` from Dependabot updates so Paper API upgrades remain manually managed and pinned.
- Advanced the development project version to `26.2-1.1.6`.

## 26.2-1.1.5

### Added

- Added delegated `[fs]` storage-lock creation for authorized administrators holding a genuine Master Key, with ownership stored under a known target player's UUID and delegated actions recorded in `audit-log.yml`.
- Replaced the shop anvil search with a categorized sale/payment picker with category, subcategory, pagination, Back, and Cancel controls.
- Added automated behavioral regression tests for protected inventories, live authorization changes, shop stock rules, mailbox read-only behavior, stale inventory views, double-chest edge cases, and persistence failures.

### Changed

- Changed ordinary `[fs]` locks so supported containers can be protected even when they already contain items; shops and mailboxes still require empty containers at creation.
- Changed known-player lookup for delegated lock/mailbox creation and `/fs trust` to use actual server play history instead of requiring a live profile-cache hit.
- Changed shop payment handling to preserve exact withdrawn `ItemStack` metadata instead of reducing payments to material and count.
- Changed Master Key-origin shop stock sessions to recompute independent trust after the key is removed: `manage` keeps full stock access, `access` falls back to restock-only, and no remaining permission closes the view.
- Continued live authorization revalidation for lock, shop, and mailbox sessions so trust revocation and downgrades take effect without a reconnect.
- Renamed the current release line from `26.2-7` to `26.2-1.1.5`; the normal artifact is now `FragStealers-26.2-1.1.5.jar`.

### Fixed

- Fixed issue #11 where valid offline or uncached players could be rejected for delegated ownership or trust.
- Fixed issue #12 where failed lock creation persistence could leave a lock registered only in memory.
- Fixed issue #13 by removing the unreliable anvil search holder and refresh listener and replacing them with organized category, subcategory, and item menus.
- Fixed issue #14 so pushes to `dev/**` branches receive automatic validation builds before release work is promoted.
- Fixed issue #15 so ordinary players can still put text on the second line of an `[fs]` sign without it being misinterpreted as delegated ownership.
- Fixed issue #16 by updating the compile dependency from the Paper 26.2 beta API to `paper-api:26.2.build.117-stable`.
- Fixed unsafe shop payment-material handling and preserved exact item metadata for collected payments.
- Fixed stale or pre-opened physical shop inventory views and missing stock sessions bypassing shop stock authorization.
- Fixed protection and transaction mutations leaving inconsistent in-memory or player-facing state when YAML persistence fails.
- Fixed mailbox pickup rollback overwriting unrelated player inventory changes by recovering only transaction-specific items.
- Fixed stale physical mailbox viewers remaining open when a container is converted into a mailbox.
- Fixed newly attached mailbox chest halves having a temporary protection gap before deferred refresh.
- Fixed direct physical mailbox backing inventories being openable through plugin/API paths outside normal block interaction.
- Fixed shop stock sessions opened with a Master Key closing unnecessarily when the player still has independent `access` or `manage` trust.
- Fixed shop setup navigation after item selection by adding Back controls while preserving the active setup state.

### Security

- Existing viewers of newly protected lock, shop, and mailbox containers are closed or revalidated so stale vanilla inventories cannot bypass authorization.
- Physical shop and mailbox backing inventories fail closed on unauthorized or unexpected click/drag interactions.
- Newly connected protected double-chest halves are resolved without leaving an unprotected interaction window before deferred container refresh.
- Delegated ownership is limited to known players and administrators who have the Master Key permission and a genuine key in the permitted hand.
- Shop payment selection rejects unsafe or internal items, and Master Keys remain excluded from shop stock/payment and mailbox contents.

### Persistence and Recovery

- Added transactional rollback for trust, protection, shop, and mailbox mutations when durable YAML writes fail.
- Added rollback for failed container-refresh persistence so in-memory container mappings do not drift from disk.
- Hardened mailbox pickup recovery with transaction-specific item identity, armor-slot coverage, and stale recovery-marker cleanup on join.
- Continued using atomic YAML writes for FragStealers data files.

### Testing

- Added JUnit and Mockito behavioral coverage to the Gradle build and GitHub Actions.
- Added failure-injection coverage for locks, shops, mailboxes, trust, audit logs, and transaction-level persistence flows.
- Made the shop catalog and item checks safe to initialize in headless behavioral tests.
- Behavioral test failures now fail CI with full failure output.

### Documentation

- Updated the README for delegated locks, categorized shop setup, server-history player lookup, current protection safeguards, persistence recovery, and release automation.

### Build and Release

- Added `dev/**` push validation while keeping automatic prerelease publishing restricted to authorized `agent/**` prerelease commits.
- Updated the pinned Paper API to `paper-api:26.2.build.117-stable`.
- Updated build/release validation for `26.2-1.1.5` and semantic prerelease suffixes such as `-beta.1` and `-rc.1`, while retaining legacy 26.2 update-number tags for historical rebuilds.
- Release builds validate the JAR filename, required resources, embedded `plugin.yml` version, and upload a SHA-256 checksum.

## 26.2-6-rc.2

### Changed

- Changed active shop and mailbox sessions opened with a Master Key to fall back to the player's current independent trust level when the key is removed.
- Changed shop fallback authorization to require access-level trust for the main restocking menu and manage-level trust for setup, payment collection, and full stock management.
- Changed mailbox fallback authorization to preserve access-level collection while dynamically enforcing read-only restrictions whenever manage-level authorization is absent.

### Fixed

- Fixed issue #8 where an access-level trusted player in Creative mode could duplicate mailbox items by using middle-click clone-stack actions in a read-only pickup view.
- Fixed issue #9 where independently trusted players were disconnected from shop or mailbox sessions after putting away a Master Key, even when their trust level still authorized the current action.

### Security

- Blocked `CLONE_STACK` actions against read-only mailbox pickup inventories while continuing to allow legitimate mail collection.
- Continued closing Master Key sessions when the player has neither the key nor the trust level required by the active shop or mailbox view.

## 26.2-6-rc.1

### Fixed

- Fixed issue #6 where a player who opened mailbox pickup with manage-level trust could keep adding or rearranging mail after being downgraded to access-level trust.
- Fixed issue #7 where a `[prerelease VERSION]` marker on a `main` branch commit could publish or replace prerelease assets.

### Security

- Changed active mailbox pickup sessions to recheck manage-level authorization on every inventory click and drag, immediately enforcing read-only access after a trust downgrade.

### Build and Release

- Restricted commit-message prerelease publishing to push events whose branch ref matches `agent/**`; pushes to `main`, pull requests, and manual workflow runs remain build-only.

## 26.2-6-beta.2

### Added

- Added UUID-based trusted-player access stored in `trusted-players.yml`.
- Added `/fs trust <player> [access|manage]` for granting or updating access on the protection the owner is targeting.
- Added `/fs untrust <player>` for removing access from the targeted protection.
- Added `/fs trusted` for listing trusted players and their access levels.
- Added the `fragstealers.trust.manage` permission with a default of `true`.
- Added `access` and `manage` trust levels.
- Added trusted access to ordinary protected locks.
- Added access-level shop restocking without stock withdrawal or payment collection.
- Added manage-level shop stock withdrawal, restocking, payment collection, and unconfigured-shop setup.
- Added access-level mailbox collection through a restricted pickup view.
- Added manage-level mailbox-content controls.
- Added automatic trust-entry cleanup when a lock, shop, or mailbox protection is removed.

### Changed

- Changed trust commands to operate on the FragStealers sign or protected container the owner is looking at within six blocks.
- Changed shop management menus to distinguish owner, manage-level, access-level, customer, and Master Key access.
- Changed access-level trusted shop sessions to accept only the configured sale material.
- Changed access-level trusted mailbox pickup sessions to allow collection while blocking insertion and rearrangement.
- Changed active lock, shop, and mailbox sessions to recheck authorization so revoked trust is enforced without waiting for a reconnect.
- Changed the Gradle build to prepare the trusted-access source overlay before Java compilation.

### Fixed

- Fixed hotbar move-and-readd actions not being included in protected shop and mailbox inventory safeguards.
- Fixed the `26.2-6-beta.2` build failing because `MailboxMenuService` was missing a closing parenthesis when reading the active mailbox viewer.

### Security

- Restricted trust-list changes to the protection owner; Master Key administrators cannot alter another player's trust list.
- Prevented trusted players from editing or removing protection signs.
- Prevented trusted players from breaking protected containers.
- Prevented trusted players from attaching an additional chest half to another player's protection.
- Prevented access-level shop users from removing stock through clicks, shift-clicks, number keys, offhand swaps, drops, cloning, or collect-to-cursor actions.
- Prevented access-level mailbox users from inserting or rearranging items through clicks, shift-clicks, hotbar swaps, offhand swaps, or inventory drags.
- Preserved Master Key-in-hand validation for active administrative inventory sessions.
- Continued rejecting Master Keys from shop stock and mailbox contents.

### Documentation

- Rewrote the README as a server-owner and player usage guide.
- Added installation, configuration, commands, permissions, data-file, trust-level, shop, mailbox, Master Key, and audit-log documentation.
- Removed repository-development and automated-build instructions from the public-facing README.
- Reorganized the changelog into Added, Changed, Fixed, Security, Documentation, and Build and Release categories.
- Split the `26.2-6` prerelease history into separate `26.2-6-beta.1` and `26.2-6-beta.2` sections.

### Build and Release

- Builds continue to use Java 25 and the pinned Paper API `26.2.build.62-beta`.
- Added build-time preparation of the trusted-access source overlay before `compileJava`.
- Kept the project source version at the stable base version `26.2-6`, allowing prerelease workflows to apply the full beta version only inside the build workspace.

## 26.2-6-beta.1

### Added

- Added a dedicated shop-search refresh listener that reads the active anvil rename text while the search is open.
- Added GitHub Actions validation builds for `main`, `agent/**` branches, pull requests, and manual runs.
- Added automated GitHub Release packaging with the compiled JAR and a SHA-256 checksum.
- Added stable and prerelease tag support, including tags such as `26.2-6-beta.1`, `26.2-6-alpha.2`, and `26.2-6-rc.1`.
- Added push-triggered prerelease publishing from `agent/**` branches through a `[prerelease VERSION]` commit-message marker.

### Changed

- Changed shop-search confirmation to use the exact query stored on the result compass instead of rereading a potentially stale anvil field.
- Changed the anvil search input item to use a visually blank name with instructions in its lore.
- Changed release validation to compare prerelease tags against the base version in `build.gradle.kts`.
- Changed prerelease builds to apply the full prerelease version only inside the Actions workspace, leaving the source version at its stable base value.
- Changed release validation to verify the JAR filename, embedded `plugin.yml` version, and required resource files before upload.

### Fixed

- Fixed issue #1 where the shop anvil search could open without producing a clickable result.
- Fixed synthetic anvil searches not reliably firing `PrepareAnvilEvent` by actively restoring the result compass when the rename query changes or vanilla clears the result slot.
- Fixed search results becoming inconsistent when the clicked compass and current rename text briefly differed.
- Fixed prerelease builds failing when a tag such as `26.2-6-beta.1` was used while the project source remained at `26.2-6`.

### Build and Release

- Development builds verify that exactly one FragStealers JAR is produced and that it contains `plugin.yml` and `config.yml`.
- Release builds generate `FragStealers-<version>.jar` and `FragStealers-<version>.jar.sha256`.
- Release automation accepts `26.2-6`, `v26.2-6`, `v.26.2-6`, and supported prerelease equivalents.
- Release automation verifies that prerelease-suffixed tags are published as GitHub prereleases and stable tags are published as normal releases.

## 26.2-5

### Added

- Added delegated mailbox creation for authorized administrators holding a Master Key in either hand.
- Added support for `[fs mail]` on line 1 and a known player's name on line 2 to create a mailbox under that player's UUID.
- Added an audit-log entry whenever an administrator creates a mailbox for another player.

### Changed

- Changed the shop anvil search input to start visually blank.
- Changed search results to store the exact query on the result item.
- Changed search confirmation so it no longer depends on a potentially stale rename field.
- Changed shop signs to retain green sale-item text and red payment-item text without glowing.
- Changed plugin startup to refresh existing shop signs and remove their previous glow effect.

### Fixed

- Fixed anvil search results being cleared by configuring repair limits before setting the custom result.

## 26.2-4

### Added

- Added Minecraft-aligned versioning using `<Minecraft version>-<plugin update number>`.
- Added independently configurable hopper insertion and extraction for ordinary `[fs]` locks.
- Added hopper minecart support to the ordinary-lock hopper settings.
- Integrated PinnacleShop functionality directly into FragStealers.
- Added shops created with `[fs shop]`.
- Added an anvil-based material search supporting partial friendly names and Minecraft-style names.
- Added colored shop signs with green sale-item text and red payment-item text.
- Added full Master Key access to shop owner controls and shop-sign removal.
- Added payment return when a shop sign is removed, with overflow safely dropped.
- Added `shops.yml` for shop records and stored payments.
- Added configurable shop enablement with `fs-shops`.
- Added virtual mailboxes created with `[fs mail]`.
- Added secure mailbox deposit mode with red placeholder panes for occupied slots.
- Added owner and Master Key mailbox pickup access with exact-slot persistence.
- Added online deposit notifications and join reminders while mail remains waiting.
- Added safe single-chest to double-chest expansion for locks, shops, and mailboxes.
- Added `mailboxes.yml` for mailbox records and virtual inventory contents.
- Added configurable mailbox enablement with `fs-mail`.
- Added `/fs reload` and dedicated creation and administration permissions.
- Added atomic YAML writes to reduce corruption risk.
- Added `audit-log.yml` for Master Key administrative actions with automatic 30-day retention.
- Added upgrade-safe configuration merging.

### Changed

- Changed the project to Paper API `26.2.build.62-beta` and Java 25.
- Changed protection creation to require an empty container.
- Changed registration rules so a container can only be one FragStealers type.
- Changed creation-sign validation so wall signs must be directly attached and standing signs must be directly above the container.

### Fixed

- Fixed Java compilation on Paper 26.2 by replacing ambiguous scheduler method references with explicit `Runnable` lambdas.

### Security

- Hardened Master Key GUI access and inventory transitions.
- Added mailbox and shop concurrency checks.
- Prevented Master Keys from being used as shop stock or mailed as ordinary items.

## 1.1.1

### Fixed

- Fixed the Adventure `TextDecoration` import used by Master Key formatting.
- Changed the import from `net.kyori.adventure.text.TextDecoration` to `net.kyori.adventure.text.format.TextDecoration`.
- Fixed the `compileJava` failure introduced in 1.1.0.

## 1.1.0

### Added

- Added the custom unbreakable Master Key wooden axe.
- Added `/fs give masterkey` for giving the command sender a Master Key.
- Added `/fs give masterkey <player>` for giving an online administrator a Master Key.
- Added Master Key access to protected storage.
- Added Master Key removal of protected signs.
- Added operator-default permissions for giving and using Master Keys.
- Added console logging for Master Key overrides.

### Security

- Prevented ordinary or renamed wooden axes from acting as Master Keys.
- Prevented Master Keys from directly breaking protected containers; the sign must be removed first.

## 1.0.1

### Added

- Added barrel protection.

### Security

- Restricted editing of protected signs to their owners.

## 1.0.0

### Added

- Added sign-based chest protection.
- Added double-chest protection.
- Added owner-only protected-container access.
- Added common interaction and breaking bypass prevention.