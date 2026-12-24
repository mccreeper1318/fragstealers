# Jukebox playlist safeguards (issue #52)

Minecraft 26.4 automatically swaps records between a jukebox and a single chest, trapped chest or copper chest above it. This is not a normal hopper transfer. As of December 17, 2026, [Paper PR #14577](https://github.com/PaperMC/Paper/pull/14577) proposing a cancellable playlist advance event is open and unmerged. Its proposed implementation places the event before the two inventory mutations; the existing Paper API build 71 alpha does not provide this interception hook. See [Minecraft 26.4 release notes](https://feedback.minecraft.net/hc/en-us/articles/51002078163085-Minecraft-Java-Edition-26-4).

## Temporary safeguards

- Reject new FragStealers protection on a chest above a jukebox, including a connected half.
- Reject placement of a jukebox below protected playlist-capable storage, or a chest attachment that may create such a layout.
- Cancel ordinary right-clicks on a jukebox in an existing protected layout.
- Warn about existing conflicts in loaded chunks at enable and as chunks load, without changing blocks, stored items or protection data. Warn once per conflicting chest position during a plugin session.
- Preserve unprotected playlists and normal barrel protection. Hopper settings do not authorize playlist swaps.

## Remaining release blocker

These guards are not a complete replacement for a cancellable swap event. A pre-existing or externally created layout (including custom dispenser placement or world-editing tools) can still perform automatic playlist swaps. Changing the playlist block-data flag is not a reliable permanent authorization mechanism because vanilla controls it through block updates. Do not claim automatic swaps are protected. Administrators should back up and remove/relocate jukeboxes underneath protected chests before using the development build on 26.4.

Keep #52 open and #59 blocked until an available supported API intercepts the actual swap, protected and unprotected cases are verified on the final server, and the new event is wired to live protection lookup. Do not publish a stable release on an alpha or beta Paper API. Live verification remains outstanding; tests in this branch cover only the supported layout/interaction guards.

## Paper 26.4.1 beta follow-up (#63)

As of December 23, 2026, PR #14577 is still open and the beta source has no supported cancellable playlist swap event. The temporary safeguards and warning remain necessary. Before installing Beta 1, inspect **all** protected chest layouts, including unloaded areas and connected halves, and remove or relocate any jukebox directly below them using the existing server's authorized administration process. If the inspection cannot be completed, postpone live deployment. Verify the backup first, use only disposable items for testing, and stop testing if any unanticipated protected transfer occurs. This is not a complete fix for automatic swaps; stable release remains blocked in #59.
