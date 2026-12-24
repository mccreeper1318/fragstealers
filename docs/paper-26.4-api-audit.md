# Paper 26.4 API compatibility audit

Target: FragStealers 26.4-1.2.1, Java 25, Paper API `26.4.build.71-alpha`.

## Baseline

The released 26.3 line used `26.3.build.178-stable`. Issue #50 advanced both compile and test dependencies to the same 26.4 alpha. The build compiles the generated trusted-access source overlay rather than the unpatched Java sources. The existing `-Xlint:removal -Werror` main compiler safeguard remains enabled.

[PR #60 CI run #175](https://github.com/mccreeper1318/fragstealers/actions/runs/50060814876) completed successfully: patch preparation, Java compilation, test compilation, full existing test suite, JAR verification and artifact upload. No Java removal warnings or API compilation errors were reported. This is build/test evidence, not a live server compatibility claim.

## Reviewed surfaces

| Surface | Finding |
| --- | --- |
| Material / registry / stack sizes | Existing dynamic catalog, lazy initialization, 26.3 material classification and stack-size handling compile. Audit new materials separately in #54; new component/currency behavior in #55. |
| Inventory actions and holders | Effective shop/mailbox code already uses HOTBAR_SWAP through patch 12; the obsolete HOTBAR_MOVE_AND_READD reference in the unpatched source is removed before compilation. Existing chest/barrel/double-chest holder and inventory event APIs compile. New input and automation semantics need separate verification (#52, #53, #56). |
| Signs and protection | PlayerOpenSignEvent, SignChangeEvent, component-based sign sides, block events and existing authorization paths remain compilable. |
| Scheduler | Existing Bukkit scheduler and delayed recovery operations compile; no scheduler migration is required for this Paper target. |
| Persistent data and items | ItemMeta, NamespacedKey, typed persistent data, ItemStack operations and YAML configuration APIs remain compilable. Preserve the current storage format; actual serialized item round trips and upgrade behavior remain in #55 and #57. |
| Adventure text | Component-based inventory titles, sign text and player messages remain compilable. |
| Commands | Existing Bukkit command executor/tab completer and plugin.yml registration still compile. Keep /fs and its permissions unchanged; a command-system migration is not required for this update. |

Reference: [Paper 26.4 API documentation](https://jd.papermc.io/paper/26.4/) and [deprecated API list](https://jd.papermc.io/paper/26.4/deprecated-list.html) (published documentation was build 67 alpha at review time; the actual build/test pin is 71 alpha).

## Outcome

No required source-level API replacements were identified in the reviewed surfaces or by the pinned API build. No speculative refactoring, persistence migration, or patch overlay changes are introduced by this issue.

The baseline CI reports separate GitHub Actions/Node deprecation notices. These are tooling maintenance, not Paper API incompatibilities.

A passing compile and mocked regression suite does not establish live protection safety. Jukebox playlist interception (#52), dispenser automation (#53), new catalog entries (#54), item integrity (#55), regression expansion (#56), and live upgrade verification (#57) remain outstanding. Recheck against the final stable API before stable publication (#59).

## Paper 26.4.1 beta follow-up (#63)

The current target is `26.4.1-1.2.1` on Paper `26.4.1.build.88-beta`, Java 25. The original findings above describe the alpha baseline; see the [beta readiness audit](paper-26.4.1-beta-readiness.md) for the exact upstream comparison, release changes and current verification limits.
