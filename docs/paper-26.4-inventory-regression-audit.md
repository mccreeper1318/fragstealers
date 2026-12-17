# Paper 26.4 inventory regression audit (#56)

## Scope

The 26.4 keyboard inventory navigation feature exposes existing server click and drag paths. The tests exercise Paper's server-side InventoryAction and ClickType decisions; they do not simulate a Minecraft client or prove which packet/event sequence a keyboard input produces.

Prior CI #184 passed the full build, tests and JAR checks on build 71 alpha. Existing tests for trust, Master Keys, persistence, upgrade, jukebox, automation, catalog and payment integrity remain enabled.

## Additional safeguards and tests

- Ordinary locks previously returned early for missing or mismatched viewing sessions. Resolve the current top inventory first, including live connected chest halves, and cancel non-owner actions without a matching authorized session. Owners still need no separate session.
- Test restock-only extraction, shift-click, double-click collection from the player inventory, hotbar/offhand swaps, drops, clone and unknown actions, and direct physical stock drags. Bundle operations targeting shop stock are conservatively blocked until their contents can be validated; normal stock transfers remain available.
- Block bundle operations in pickup views (including the player inventory) to prevent hiding transaction-tagged mail inside nested contents that the rollback path does not inspect. Block top-slot bundle actions in deposit views, creative cloning of virtual mail and direct pickup-slot drops; preserve normal collecting and authorized deposits.
- Test read-only and downgraded mailbox permissions, revoked-access drags, blocked deposit slots, and custom-menu non-button clicks. Only ordinary left/right clicks activate shop/mailbox navigation buttons; non-button inputs are cancelled without activation. Keyboard navigation remains supported when it emits these ordinary clicks.

## Remaining live verification

Use the owner's live test process, with backups and representative fixtures, on a 26.4 prerelease and again on stable. Confirm actual keyboard navigation, standard button selection, shift-click and drag behavior, number-key/offhand and drop input, creative actions, bundle actions, trust changes while views are open, owner and Master Key access, stale/pre-opened views, connected storage and hopper permissions. Verify item counts and metadata before and after failed/accepted operations and after restart. The existing #52 automatic jukebox swap blocker and #53 event-delivery limitations remain. No live server was available for these tests. Track remaining runtime verification in #57 and stable gating in #59.
