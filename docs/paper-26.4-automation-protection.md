# Paper 26.4 dispenser and automated container protection (issue #53)

## Upstream review

Minecraft 26.4 introduces data-driven dispense behaviors, including container insertion, placement and block transformation. Source review used [Minecraft 26.4 release notes](https://www.minecraft.net/en-us/article/minecraft-java-edition-26-4) and Paper source snapshot [9e5b47f](https://github.com/PaperMC/Paper/tree/9e5b47f41b94350675f18514f93cd76ac643ee52). The development dependency remains build 71 alpha; upstream main may be newer than that artifact.

| Path | Source-level event finding |
| --- | --- |
| Dispenser activation | DispenserBlock calls cancellable BlockPreDispenseEvent before executing its list of behaviors. |
| Container insertion / droppers | InsertIntoContainerDispenseBehavior raises InventoryMoveItemEvent before insertion; cancellation stops that behavior. |
| Placement | PlaceBlockDispenseBehavior raises BlockDispenseEvent before block placement. |
| Transformation | TransformBlockDispenseBehavior and BlockTransformer invoke a dispense-event callback before applying the changed block state. |
| Hopper / hopper minecart | Existing InventoryMoveItemEvent logic remains required. Paper settings and other plugins can affect whether transfer events are delivered. |

Relevant upstream paths: paper-server/patches/sources/net/minecraft/world/level/block/DispenserBlock.java.patch, core/dispenser/InsertIntoContainerDispenseBehavior.java.patch, PlaceBlockDispenseBehavior.java.patch, TransformBlockDispenseBehavior.java.patch, core/component/BlockTransformer.java.patch and world/level/block/entity/HopperBlockEntity.java.patch (under the same patches/sources/net/minecraft root).

## Implementation

The new listener cancels real dispenser activations before the behavior executes when the target is a registered protected block, a live connected half of protected storage, or an immediate horizontal attachment / below-chest playlist position. The position guard is deliberately conservative for these immediate spaces: the selected item's material alone cannot determine a custom behavior. It does not ban dispensers throughout a region or affect unrelated targets. Droppers are excluded from this pre-dispense rule.

A second inventory-move listener resolves the actual connected chest sides, including newly attached halves not yet present in the saved mapping. Shops and mailboxes reject all such transfers; locks retain the existing directional hopper settings, including the existing dropper insertion policy. Dispenser-initiated transfers touching protection are denied regardless of hopper settings. The initiator is checked separately from the source so a hopper pulling from a dispenser is not classified as dispenser activity. Existing inventory move protection remains active.

No blocks, inventory stacks, persistence records, or hopper settings are mutated by the guards. Cancellation occurs before the supported operations; no per-tick tasks or repeated log messages are introduced.

## Outstanding live verification and limitations

- Test the actual pinned build, then the stable build, with ordinary dispenser/dropper/hopper/minecart transfers, representative custom behaviors for insertion/placement/transformation, protected signs, ordinary locks with both hopper flags, shops/mailboxes, connected copper/trapped/normal chest halves, and unprotected controls.
- Confirm cancellation timing and inventory contents before and after attempts. Unit tests assert listener decisions, not server event emission or runtime item integrity.
- Keep Paper's inventory-move events enabled. A server or plugin that suppresses the events cannot be secured by the inventory-move handler. Verify the server configuration on live deployment.
- Custom server code, commands, world-editing tools, or plugins that mutate inventories/blocks without the supported events are not covered by this listener.
- Issue #52's automatic jukebox swap blocker remains separate. These guards reduce dispenser-created conflicting layouts, but do not intercept an already-existing playlist swap.

No live server was used for this implementation; keep #53 open pending its remaining verification and track any confirmed event gaps as release blockers under #59.

## Paper 26.4.1 beta follow-up (#63)

[Paper commit 4756ad9](https://github.com/PaperMC/Paper/commit/4756ad9e6f) switches dropper/dispenser insertion and crafter transfers to the shared hopper inventory helper. It still calls `InventoryMoveItemEvent` before insertion and observes cancellation. The helper preserves compound chest wrappers and falls back to a generic inventory if no owner exists. The existing resolver recognizes chest, double chest and barrel holders; the real-event regression matrix exercises these holders and stale connected copper halves with mocked server objects. Ordinary lock hopper policy is unchanged. Live event delivery, holder identity and actual item restoration remain to be verified on build 88; include permitted and denied crafter/dropper/hopper/minecart insertion, disposable inventory counts, and unprotected controls.
