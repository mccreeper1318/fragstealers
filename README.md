# FragStealers 26.4.1-1.2.1

FragStealers is a Paper plugin for protecting player storage, operating secure container shops, sending items through virtual mailboxes, sharing controlled access with trusted players, and giving administrators a logged recovery tool.

## Requirements

- Paper 26.4.1 build 88 beta (prerelease testing only)
- Java 25

The current development build targets `paper-api:26.4.1.build.88-beta`. The previous alpha build passed automated checks; see the beta CI results and [beta readiness notes](docs/paper-26.4.1-beta-readiness.md) for current verification. Live Paper 26.4.1 verification is still outstanding. This is not a stable release or a claim of complete 26.4.1 compatibility. For the previous stable release, see [26.3-1.2.0](https://github.com/mccreeper1318/fragstealers/tree/26.3-1.2.0).

**Important:** Automatic jukebox playlist swaps in existing or externally created protected chest layouts cannot yet be reliably intercepted. Remove or relocate jukeboxes below protected chests before upgrading. Stable publication requires the stable Paper 26.4.1 API and resolution of outstanding protection and compatibility checks.

## Installation

1. Stop the server.
2. Replace the previous FragStealers JAR with the appropriate 26.4.1 development or prerelease JAR, such as `FragStealers-26.4.1-1.2.1-beta.1.jar`, in the server's `plugins` folder. The filename is an example, not an announcement that this prerelease has been published.
3. Start the server.
4. Review `plugins/FragStealers/config.yml`.

When upgrading from `26.3-1.2.0`, stop the server and back up worlds, player data, server and plugin configuration, the previous JARs, and the complete `plugins/FragStealers/` directory. Keep the existing plugin data directory when installing the new version. No automatic storage-format migration is introduced. If rollback is necessary, restore the full pre-upgrade backup rather than downgrading an upgraded Minecraft world. See the [runtime and upgrade checklist](docs/paper-26.4-runtime-upgrade-checklist.md).

## Supported containers

FragStealers supports:

- Chests
- Trapped chests
- Double chests
- Barrels

Ordinary `[fs]` locks can protect containers that already hold items. Shops and mailboxes must still be empty when they are created. A container cannot be registered as more than one FragStealers type.

## Ordinary storage locks

To protect a container:

1. Attach a sign directly to the side of the container, or place a standing sign directly above it.
2. Enter `[fs]` on the first line.
3. Finish editing the sign.

The sign changes to:

```text
[protected]
PlayerName
```

The owner can open the container and remove the protection sign. Trusted players can open the container according to the trust system. Authorized Master Key holders can open the container and remove its sign for administrative recovery.

The protected container cannot be broken until its protection sign is removed.

When a new lock is created, existing viewers of the backing inventory are closed so they must pass the new authorization rules before interacting again. Every click and drag in an ordinary locked inventory rechecks the current lock, including a newly connected chest half. Non-owners need a matching authorized viewing session; missing or stale sessions are denied. Owners retain normal access.

### Creating a lock for another player

An administrator with `fragstealers.masterkey.use` can hold a genuine Master Key in either hand and create a storage lock for a known player:

```text
Line 1: [fs]
Line 2: PlayerName
```

The container can already contain items. Ownership is stored under the target player's UUID as though that player created the lock, and the delegated action is recorded in `audit-log.yml`.

If you enter another player's name on line 2 of an ordinary `[fs]` sign without a usable Master Key and its permission, the lock is still created for you. The sign shows your name, and chat confirms that the requested owner was ignored and explains the delegation requirement. Blank line 2 or your own name retains the normal success message. Mailbox delegation rules are unchanged.

### Hopper settings

The following settings apply only to ordinary `[fs]` locks:

```yaml
hopper-take-item: false
hopper-put-item: true
```

- `hopper-take-item` controls extraction by hoppers and hopper minecarts.
- `hopper-put-item` controls insertion by hoppers and hopper minecarts.
- Ordinary dropper inventory transfers retain the corresponding ordinary-lock transfer rules.
- Shops and mailboxes block automated inventory transfers when the required Paper events are delivered.

### Dispensers and jukeboxes

Dispenser activations aimed at protected containers, protected signs, or immediate chest-attachment and below-chest playlist positions are blocked. Dispenser-initiated inventory transfers touching protected storage are also denied. This is intentionally conservative for those immediate positions; unrelated automation remains available. Hopper settings are unchanged and do not authorize dispenser transformations. Keep Paper inventory-move events enabled. Custom plugins or commands that bypass the supported events are not covered.

Creating protection on a chest above a jukebox, or placing a jukebox or chest attachment that would create a protected playlist layout, is blocked in normal player placement. Manual jukebox interactions in existing conflicts are blocked and warnings identify unsafe layouts during startup and chunk loading. Automatic playlist swaps in pre-existing or externally created layouts remain an upstream limitation; see [issue #52](https://github.com/mccreeper1318/fragstealers/issues/52) and [Paper PR #14577](https://github.com/PaperMC/Paper/pull/14577). Unprotected playlists remain available. Remove or relocate existing jukeboxes below protected chests before use.

## Trusted player access

Protection owners can grant access to individual players while looking directly at their protected sign or container within six blocks.

```text
/fs trust <player> [access|manage]
/fs untrust <player>
/fs trusted
```

The target player must already be known to the server. FragStealers checks the server's player history rather than requiring the player to be currently cached or online. Trust is stored by UUID in `trusted-players.yml`, so name changes do not transfer access to another account.

### Access levels

| Protection | `access` | `manage` |
|---|---|---|
| Ordinary lock | Open and use the container | Same as `access` |
| Shop | Add valid stock only | Add or remove stock, collect payments, and configure an unconfigured shop |
| Mailbox | Deposit and collect mail through a restricted pickup view | Fully manage mailbox contents |

Trusted players cannot:

- Remove or edit the protection sign
- Break the protected container
- Add another chest half to the protection
- Change the protection's trust list

Only the protection owner can change trusted players. Master Key administrators cannot change another player's trust list. Removing a protection automatically deletes its trust entries.

Authorization is checked while protected inventories are in use rather than only when they are opened. Revoking or reducing trust therefore takes effect on the active session. A shop stock session that was opened with a Master Key also falls back to the player's independent trust after the key is removed: `manage` keeps full stock access, `access` becomes restock-only, and a player with neither permission is closed out.

## Player shops

To create a shop:

1. Attach a sign to an empty supported container.
2. Enter `[fs shop]` on the first line.
3. Right-click the completed shop sign.
4. Select the item being sold and its quantity.
5. Select the payment item and its quantity.
6. Confirm the setup.

Shop stock remains in the physical container. Collected payments are stored in `shops.yml` until the owner, a manage-level trusted player, or an authorized Master Key holder collects them.

The physical shop inventory is protected independently from the sign/menu path. Existing viewers are closed or revalidated when a container becomes a shop, and unexpected physical stock interactions without a valid stock session fail closed. Connected double-chest stock is resolved as part of the protected shop so an attached half cannot provide a temporary unrestricted path while container mappings refresh.

### Item selection

Shop setup uses organized inventory menus instead of text or anvil search. Choose a main category, then a subcategory, then the exact item. Large subcategories use Previous and Next page controls, and Back buttons return to the previous level without cancelling setup.

The catalog includes all 28 new Minecraft 26.4 item types identified in the Material and item registries. The new **Ice & Snow** subcategory contains packed-ice and snow brick variants, brittle ice, ice crystals, icicles, and existing ice/snow blocks. Calcite variants, polished calcite bricks, Chiseled Soulshale, Ice Ball, Frostbite spawn eggs, and the Flurry music disc are assigned to appropriate groups. Earlier 26.3 items and groups, including Poplar and Camping & Comfort, are retained. Runtime item eligibility and stack limits still apply.

Main categories are:

- Building Blocks
- Wood & Natural
- Ores & Minerals
- Redstone
- Farming & Food
- Mob Drops
- Tools & Equipment
- Decoration
- Brewing & Enchanting
- Transportation
- Nether
- End
- Storage & Utility
- Miscellaneous

The catalog grouping and page traversal are covered by automated tests. Live menu verification remains outstanding. Use ordinary left/right clicks to activate shop and mailbox menu buttons. Other click types are cancelled without triggering menu actions. Bundle operations targeting physical shop stock, unknown inventory actions and creative cloning of stock are blocked.

### Payments

Payment selection is restricted to safe catalog materials. Master Keys and internal or otherwise unsafe items are excluded from valid shop payment choices.

Payment currency is stored as a material and count, not as individual item stacks. A payment must match a freshly constructed default item of the configured material, including its effective components. Unmodified boats and minecarts remain eligible; modified payment items are rejected. Specialized maps, freezing potions and tipped arrows, and other unsafe stateful items cannot be used as currency, although eligible items can still be sold as stock. Legacy unsupported balances are preserved rather than silently reconstructed or converted; contact an administrator to resolve them safely.

Purchases preserve the exact sale stock item stacks and require complete payment removal and successful delivery. Purchase and collection capacity checks respect item and inventory stack limits, and a balance cannot overflow the stored earnings counter. If insertion or saving fails, the affected inventory and balance are restored. Payment collection does not drop overflow items before saving; free inventory space and try again.

### Shop signs

Configured shop signs display:

- The sale item in green
- The payment item in red
- Colored text without a glow effect

### Disabling shops

```yaml
fs-shops: false
```

Disabling shops prevents new shop creation and customer purchases. Existing shop records remain saved, and owners or administrators can still manage, collect, or dismantle them.

## Virtual mailboxes

### Creating your own mailbox

1. Attach a sign to an empty supported container.
2. Enter `[fs mail]` on the first line.
3. Leave the second line blank.
4. Finish editing the sign.

The sign changes to:

```text
[mail]
PlayerName
```

### Creating a mailbox for another player

An administrator with `fragstealers.masterkey.use` can hold a genuine Master Key in either hand and create a mailbox for a known player:

```text
Line 1: [fs mail]
Line 2: PlayerName
```

The mailbox is stored under the target player's UUID as though that player created it. Delegated creation is recorded in `audit-log.yml`.

### Depositing and collecting mail

- Other players can deposit items without seeing existing mailbox contents.
- Occupied slots appear as locked red panes during deposit mode.
- A single chest or barrel mailbox has 27 virtual slots.
- A double chest mailbox has 54 virtual slots.
- Master Keys and internal menu items cannot be mailed.
- The owner receives **You've Got Mail!** after a successful online deposit and once after joining while mail remains waiting.

Access-level trusted players can collect mail but cannot insert or rearrange items through pickup mode. Manage-level trusted players receive broader mailbox-content controls. Creative cloning, direct pickup-slot drops, and unknown actions are blocked. Bundle actions are blocked during pickup (including in the player's inventory) and on deposit-view slots to protect pending transactions. Close the pickup view to finish saving before using bundles or dropping collected mail.

Mailbox backing containers are not a supported direct interface. Direct physical open attempts are cancelled, and unexpected physical click/drag views fail closed. Existing backing-container viewers are closed when a mailbox is created, and a newly attached double-chest half is immediately treated as part of the protected mailbox instead of waiting for a deferred refresh.

If mailbox pickup persistence fails, recovery is limited to items associated with that pickup transaction rather than restoring an old snapshot of the player's entire inventory. This prevents unrelated inventory changes from being overwritten; stale pickup recovery markers are also cleaned up when the player joins again.

### Disabling mailboxes

```yaml
fs-mail: false
```

Disabling mailboxes prevents new mailbox creation and new deposits. Existing mailbox data remains saved and can still be collected or recovered.

## Master Key

The Master Key is an unbreakable custom wooden axe identified through persistent item data. A renamed ordinary wooden axe does not work as a Master Key.

```text
/fs give masterkey
/fs give masterkey <player>
```

Requirements:

- Giving keys requires `fragstealers.masterkey.give`.
- Using keys requires `fragstealers.masterkey.use`.
- The key normally must remain in the main hand while accessing or managing another player's protection.
- Delegated lock and mailbox creation accept the key in either hand so the sign can be placed normally.

A Master Key cannot directly break a protected container. The administrator must remove the protection sign first.

## Commands

| Command | Description |
|---|---|
| `/fs trust <player> [access\|manage]` | Adds or updates a trusted player on the protection being targeted |
| `/fs untrust <player>` | Removes a trusted player from the targeted protection |
| `/fs trusted` | Lists trusted players and access levels for the targeted protection |
| `/fs give masterkey` | Gives the sender a Master Key |
| `/fs give masterkey <player>` | Gives an online player a Master Key |
| `/fs reload` | Reloads `config.yml` and merges missing defaults |

## Permissions

| Permission | Default | Purpose |
|---|---:|---|
| `fragstealers.lock.create` | `true` | Create ordinary storage locks |
| `fragstealers.shop.create` | `true` | Create player shops |
| `fragstealers.mail.create` | `true` | Create mailboxes |
| `fragstealers.trust.manage` | `true` | Manage trusted players on protections the player owns |
| `fragstealers.masterkey.give` | `op` | Give Master Keys |
| `fragstealers.masterkey.use` | `op` | Use Master Key administrative access |
| `fragstealers.admin.reload` | `op` | Reload the plugin configuration |

## Data files and persistence

FragStealers stores its data in:

```text
plugins/FragStealers/
├── config.yml
├── locks.yml
├── shops.yml
├── mailboxes.yml
├── trusted-players.yml
└── audit-log.yml
```

Do not edit data files while the server is running. FragStealers uses atomic YAML writes to reduce the risk of partial or corrupted saves.

Player-facing protection, trust, shop, and mailbox mutations that require persistence are guarded so failed durable writes can roll back the associated in-memory or inventory change instead of silently leaving memory and disk out of sync. Container-refresh persistence also restores the prior mapping when a save fails.

### Upgrading from 26.3

The 26.4 development update retains the existing YAML storage formats. Automated load/save/reload tests cover 26.3-format locks and connected container mappings, shop configurations and large or unsupported legacy balances, mailbox registrations, per-protection trust, audit history, and unchanged configuration. Existing 26.2-format regression tests remain enabled. Native item serialization and live world upgrades still require verification; do not treat the headless tests as a guarantee that every existing item or world will upgrade successfully.

Atomic saves also handle runtime serialization failures so rollback can run without replacing the previous saved file. Back up before upgrading and follow the [live verification checklist](docs/paper-26.4-runtime-upgrade-checklist.md).

## Administrative audit log

`audit-log.yml` records administrative actions performed through Master Key access, including:

- Creating a storage lock for another player
- Creating a mailbox for another player
- Removing another player's protection sign
- Withdrawing items from another player's protected lock
- Withdrawing stock from another player's shop
- Withdrawing items from another player's mailbox

Audit entries older than 30 days are purged automatically.

## Paper 26.4.1 compatibility

FragStealers `26.4.1-1.2.1` is under development for Paper 26.4.1. Highlights:

- Reviewed Paper API compatibility and retained strict removed-API compiler checks.
- Added provisional jukebox layout protection and dispenser/automation safeguards.
- Expanded the catalog for all 28 new items and reviewed component-sensitive payment eligibility.
- Improved shop transaction rollback, stack limits, and serialization-failure recovery.
- Strengthened lock/session authorization and stock/mailbox inventory input checks.
- Expanded regression and upgrade persistence testing without a storage-format migration.

Automated checks passed through [CI #186](https://github.com/mccreeper1318/fragstealers/actions/runs/50071140123), including the 26.3-format upgrade fixture. Actual keyboard controls, native item serialization, server event delivery, and live upgrade behavior still require verification. Automatic jukebox swap protection remains blocked by the missing upstream event. Review the [changelog](CHANGELOG.md) and [runtime checklist](docs/paper-26.4-runtime-upgrade-checklist.md) for details.

## Build, test, and release verification

FragStealers `26.4.1-1.2.1` currently builds with Java 25 against `paper-api:26.4.1.build.88-beta`. Paper dependency updates remain manually pinned. Run `./gradlew clean build` to compile the patched sources and run the regression suite.

GitHub Actions validates pull requests and pushes to `main`, `dev`, `agent/**`, and `dev/**`, with manual build dispatch also supported. Normal pull requests and branch CI also produce a beta-package preview artifact without creating or publishing a release.

The automatic development prerelease upload flow is restricted to `agent/**` pushes containing an authorized commit marker for an existing GitHub prerelease. Published GitHub releases or manual dispatch can also trigger the release-package workflow. Both workflows accept two- and three-component Minecraft version prefixes with tags such as `26.4.1-1.2.1-beta.1` and `26.4.1-1.2.1-rc.1`, retaining older supported tag formats.

Packaging checks the JAR filename, required `plugin.yml` and `config.yml`, embedded plugin version and current API metadata, then produces a SHA-256 checksum. See the [beta publication instructions](docs/paper-26.4.1-beta-readiness.md). The ordinary development artifact is `FragStealers-26.4.1-1.2.1.jar`; tagged prerelease artifacts include the prerelease suffix. An unsuffixed development filename is not evidence of stable release status.

**Stable release requirement:** Do not publish stable `26.4.1-1.2.1` until the stable Paper 26.4.1 API is available and pinned, all required security blockers are resolved, and final validation is complete. The release gate is tracked in [issue #59](https://github.com/mccreeper1318/fragstealers/issues/59).
