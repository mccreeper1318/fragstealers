# Paper 26.4 shop material audit (#54)

Compared the upstream [26.3 Material](https://github.com/PaperMC/Paper/blob/ver/26.3/paper-api/src/main/java/org/bukkit/Material.java), [26.4 Material](https://github.com/PaperMC/Paper/blob/9e5b47f41b94350675f18514f93cd76ac643ee52/paper-api/src/main/java/org/bukkit/Material.java) and their corresponding ItemType and generated ItemTypeKeys declarations. The source comparison found 28 new Material entries, all with corresponding item types, and no removed or renamed entries. Upstream main is a source snapshot; the plugin's pinned development API is still build 71 alpha. See [official Minecraft 26.4 notes](https://feedback.minecraft.net/hc/en-us/articles/51002078163085-Minecraft-Java-Edition-26-4).

| Group | New item names |
| --- | --- |
| Building Blocks / Ice & Snow (12) | BRITTLE_ICE, CHISELED_PACKED_ICE, ICE_CRYSTAL, ICICLE, PACKED_ICE_BRICK_SLAB, PACKED_ICE_BRICK_STAIRS, PACKED_ICE_BRICK_WALL, PACKED_ICE_BRICKS, SNOW_BRICK_SLAB, SNOW_BRICK_STAIRS, SNOW_BRICK_WALL, SNOW_BRICKS |
| Building Blocks / Stone & Deepslate (9) | CALCITE_PILLAR, CALCITE_SLAB, CALCITE_STAIRS, CALCITE_WALL, POLISHED_CALCITE, POLISHED_CALCITE_SLAB, POLISHED_CALCITE_STAIRS, POLISHED_CALCITE_WALL, CHISELED_SOULSHALE |
| Building Blocks / Bricks & Masonry (4) | POLISHED_CALCITE_BRICK_SLAB, POLISHED_CALCITE_BRICK_STAIRS, POLISHED_CALCITE_BRICK_WALL, POLISHED_CALCITE_BRICKS |
| Mob Drops / Hostile Mob Drops (1) | ICE_BALL |
| Farming & Food / Animal Products (1) | FROSTBITE_SPAWN_EGG (existing spawn egg classification) |
| Miscellaneous / Music & Collectibles (1) | MUSIC_DISC_FLURRY |

Existing ice, packed ice, blue ice, snow and snow blocks also use Ice & Snow. Non-item blocks (including frosted ice and powder snow) remain subject to runtime item eligibility; no spawn-egg policy or payment safety rule changes are introduced here. Freezing potions and arrows use existing item types with components; payment/data integrity is tracked in #55.

Dynamic discovery and runtime stack limits remain unchanged. The new tests use the shared eligibility, group-building and category-building logic with a simulated item registry to check all 28 additions, exclusion rules, and menu group/page reachability without a live Paper registry. Actual runtime registry and GUI interactions still require live verification. Existing catalog categories, group icons, pagination and Back navigation are retained.
