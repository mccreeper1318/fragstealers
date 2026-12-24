# FragStealers 26.4.1-1.2.1 Beta 1 preparation (#63)

## API review

Compared [Paper 26.4 build 71 alpha (9e5b47f) through 26.4.1 build 88 beta (9268682)](https://github.com/PaperMC/Paper/compare/9e5b47f41b94350675f18514f93cd76ac643ee52...92686827661e206af72e2691c02797f087807988), 28 commits. The build pins `26.4.1.build.88-beta` for main and test dependencies; Java 25 and the generated trusted-access source overlay remain unchanged. The base version and plugin API metadata are `26.4.1-1.2.1` and `26.4.1`.

- No Material/ItemType catalog or inventory action enum changes were found in that upstream comparison. Existing 26.4 catalog, component-based plain-payment checks and exact stock/mail item handling remain in use.
- Paper's BlockDispenseEvent#setItem now rejects null; FragStealers cancels the pre-dispense event rather than mutating the item.
- Paper's [inventory transfer changes](https://github.com/PaperMC/Paper/commit/4756ad9e6f) still fire InventoryMoveItemEvent and honor cancellation inside both crafter insertion branches and dispenser/dropper insertion. The common helper preserves double-chest handling. No production API replacement is identified. Added a parameterized matrix exercising real event initiator semantics and the actual ContainerResolver with mocked server holders, including connected copper chests and a stale single-half mapping, each protection type, directional lock flags, and unprotected controls. It checks cancellation and that the listener does not mutate payloads or inventories; it cannot prove native transfer restoration.
- Paper changed oversized-item network resends and component hashing. These are server internals rather than changes to the plugin's item or YAML APIs. Verify client item display, intact data components, item counts and restart on the real server, especially nested containers/bundles and customized/freeze-related items.
- No commands, permissions, scheduler or persistence schema migration is introduced. Existing keyboard/input, payment, rollback, trust, upgrade and catalog regression suites remain enabled.
- [Paper #14577](https://github.com/PaperMC/Paper/pull/14577) is still open and no cancellable playlist advance API is present in build 88. The current layout safeguards are unchanged. This is a known protection limitation, not a completed fix.

## Publishing Beta 1 (owner only)

1. Review and merge the approved PR into **dev**. Ensure the exact dev commit has passing CI; check that the ordinary artifact and the beta preview artifact are available and the preview contains the suffixed JAR and matching SHA-256. Do not use main for a beta release.
2. In GitHub Releases, draft a new release using tag `26.4.1-1.2.1-beta.1` targeting the approved `dev` commit. Verify the tag points to that commit. Mark **Set as a pre-release**, then publish when ready.
3. The **Build Release Package** workflow (`release.yml`) listens for published releases, including prereleases. It checks out the release tag, validates tag/base version and prerelease status, builds/tests with Java 25, verifies packaged metadata and resources, and attaches `FragStealers-26.4.1-1.2.1-beta.1.jar` plus `FragStealers-26.4.1-1.2.1-beta.1.jar.sha256` to that existing release.
4. If assets are missing, first inspect the release workflow run. After fixing the underlying cause, use Actions → Build Release Package → Run workflow (from the updated dev workflow) with the exact existing tag. Do not create an unrelated tag or merge to main merely to trigger packaging. The manual workflow rebuilds the tagged source and attaches assets to that tag.
5. Confirm the checksum matches the downloaded JAR before using it. CI's beta preview proves the packaging path without creating a tag or calling the release upload API; actual published-event/asset upload must be confirmed after the owner publishes.

Both workflows share the tag, version and package checks. Legacy tag formats and the explicit agent-branch prerelease marker remain supported. Ordinary CI builds only upload workflow artifacts. Modern stable releases (26.4+) require matching explicit stable Paper API pins for compile and tests; older tagged source remains rebuildable. This guard does not replace the final stable release authorization in #59.

## Beta 1 notes (draft, not a release announcement)

- Updated compatibility to Paper 26.4.1 Beta build 88.
- Added Ice & Snow and categorized the new Minecraft 26.4 items.
- Strengthened dispenser, connected-container, stale-view and inventory interaction safeguards.
- Improved shop payment, inventory capacity and transactional rollback behavior; retained existing storage files.
- Added regression coverage for automation and upgrades, and verified prerelease packaging rules.
- Known limitation: automatic jukebox playlist swaps in conflicting layouts are not intercepted.

## Live beta preflight

Use the owner's live-server verification process after approved publication. Stop the server and verify a restorable full backup before upgrading. Inspect all registered protected chests (both connected halves, including unloaded areas) for a jukebox directly below and remove/relocate conflicts **before installing the beta**. If this cannot be done, postpone deployment. Inventory-move events must be enabled. Use disposable protected fixtures and ordinary test items, never valuable player stock, and follow the [runtime and upgrade checklist](paper-26.4-runtime-upgrade-checklist.md). Stop if there is an unexpected transfer, lost item, duplicated item or startup/data error; restore the full pre-upgrade backup as necessary.

No live verification or release publication was performed with this preparation. Review CI on the PR for automated build, regression and beta preview evidence. Actual server behavior is reported by the owner after testing; #59 continues to gate stable publication.
