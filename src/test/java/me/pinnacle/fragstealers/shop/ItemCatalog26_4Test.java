package me.pinnacle.fragstealers.shop;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ItemCatalog26_4Test {
    // All 28 additions in Paper's 26.4 Material and ItemType registries.
    private static Map<ItemCatalog.Group, List<Material>> expected() {
        Map<ItemCatalog.Group, List<Material>> result = new EnumMap<>(ItemCatalog.Group.class);
        result.put(ItemCatalog.Group.ICE_SNOW, materials(
            "BRITTLE_ICE", "CHISELED_PACKED_ICE", "ICE_CRYSTAL", "ICICLE",
            "PACKED_ICE_BRICK_SLAB", "PACKED_ICE_BRICK_STAIRS", "PACKED_ICE_BRICK_WALL", "PACKED_ICE_BRICKS",
            "SNOW_BRICK_SLAB", "SNOW_BRICK_STAIRS", "SNOW_BRICK_WALL", "SNOW_BRICKS"));
        result.put(ItemCatalog.Group.STONE_DEEPSLATE, materials(
            "CALCITE_PILLAR", "CALCITE_SLAB", "CALCITE_STAIRS", "CALCITE_WALL",
            "POLISHED_CALCITE", "POLISHED_CALCITE_SLAB", "POLISHED_CALCITE_STAIRS", "POLISHED_CALCITE_WALL",
            "CHISELED_SOULSHALE"));
        result.put(ItemCatalog.Group.BRICKS_MASONRY, materials(
            "POLISHED_CALCITE_BRICK_SLAB", "POLISHED_CALCITE_BRICK_STAIRS",
            "POLISHED_CALCITE_BRICK_WALL", "POLISHED_CALCITE_BRICKS"));
        result.put(ItemCatalog.Group.HOSTILE_DROPS, materials("ICE_BALL"));
        result.put(ItemCatalog.Group.ANIMAL_PRODUCTS, materials("FROSTBITE_SPAWN_EGG"));
        result.put(ItemCatalog.Group.MUSIC_COLLECTIBLES, materials("MUSIC_DISC_FLURRY"));
        return result;
    }

    @Test
    void classifiesAllNew26_4Items() {
        Map<ItemCatalog.Group, List<Material>> expected = expected();
        assertEquals(28, expected.values().stream().mapToInt(List::size).sum());
        expected.forEach((group, items) -> items.forEach(material ->
            assertEquals(group, ItemCatalog.classify(material, ignored -> false), material.name())));
    }

    @Test
    void existingIceAndSnowBlocksJoinNewGroupWithoutCatchingMaps() {
        for (Material material : materials("ICE", "BLUE_ICE", "PACKED_ICE", "SNOW", "SNOW_BLOCK")) {
            assertEquals(ItemCatalog.Group.ICE_SNOW, ItemCatalog.classify(material, ignored -> false));
        }
        assertEquals(ItemCatalog.Group.BOOKS_MAPS,
            ItemCatalog.classify(Material.SNOWY_VILLAGE_MAP, ignored -> false));
    }

    @Test
    void allNewItemsAreReachableThroughCatalogMenuGroups() {
        Map<ItemCatalog.Group, List<Material>> expected = expected();
        Set<Material> knownItems = new HashSet<>();
        expected.values().forEach(knownItems::addAll);
        // Simulate the runtime item registry in headless tests. Production still
        // uses Material.isItem/isAir and the same eligibility and grouping code.
        knownItems.add(Material.BARRIER);
        knownItems.add(Material.AIR);
        knownItems.add(Material.FROSTED_ICE); // explicit non-item fixture below
        List<Material> items = ItemCatalog.build(material -> ItemCatalog.isAllowed(material,
            candidate -> knownItems.contains(candidate) && candidate != Material.FROSTED_ICE,
            candidate -> candidate == Material.AIR));
        assertEquals(28, items.size());
        assertFalse(items.contains(Material.BARRIER));
        assertFalse(items.contains(Material.AIR));
        assertFalse(items.contains(Material.FROSTED_ICE));

        Map<ItemCatalog.Group, List<Material>> grouped = ItemCatalog.buildGroups(items, ignored -> false);
        Map<ItemCatalog.Category, List<ItemCatalog.Group>> categories = ItemCatalog.buildCategories(grouped);
        List<Material> visited = new ArrayList<>();
        for (ItemCatalog.Category category : ItemCatalog.Category.values()) {
            List<ItemCatalog.Group> visibleGroups = categories.get(category);
            assertTrue(visibleGroups.size() <= ShopMenuService.PAGE_SIZE);
            for (ItemCatalog.Group group : visibleGroups) {
                List<Material> visible = grouped.get(group);
                assertFalse(visible.isEmpty());
                // Mirror the existing item picker's page and slot traversal.
                for (int start = 0; start < visible.size(); start += ShopMenuService.PAGE_SIZE) {
                    int end = Math.min(start + ShopMenuService.PAGE_SIZE, visible.size());
                    visited.addAll(visible.subList(start, end));
                }
            }
        }
        assertEquals(28, visited.size());
        assertEquals(new HashSet<>(items), new HashSet<>(visited));
        expected.forEach((group, materials) -> {
            assertTrue(categories.get(group.category()).contains(group));
            assertEquals(new HashSet<>(materials), new HashSet<>(grouped.get(group)));
        });
        assertTrue(ItemCatalog.Category.values().length <= ShopMenuService.PAGE_SIZE);
    }

    @Test
    void existingCatalogGroupsRemainReachable() {
        assertEquals(ItemCatalog.Group.POPLAR, ItemCatalog.classify(Material.POPLAR_LOG, ignored -> false));
        assertEquals(ItemCatalog.Group.CAMPING_COMFORT, ItemCatalog.classify(Material.STRAW_BED, ignored -> false));
        assertEquals(ItemCatalog.Group.CONCRETE, ItemCatalog.classify(Material.WHITE_CONCRETE, ignored -> false));
        assertEquals(ItemCatalog.Group.WOOL_CARPETS, ItemCatalog.classify(Material.WHITE_WOOL, ignored -> false));
    }

    private static List<Material> materials(String... names) {
        return java.util.Arrays.stream(names).map(Material::valueOf).toList();
    }
}
