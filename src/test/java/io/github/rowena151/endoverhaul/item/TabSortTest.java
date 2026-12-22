package io.github.rowena151.endoverhaul.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.rowena151.endoverhaul.item.TabSort.Kind;
import io.github.rowena151.endoverhaul.item.TabSort.Tab;
import org.junit.jupiter.api.Test;

class TabSortTest {
    @Test
    void blocksSplitIntoBuildingNaturalAndFunctional() {
        assertEquals(Tab.BUILDING, TabSort.of("void_slate_brick_stairs", Kind.BLOCK));
        assertEquals(Tab.BUILDING, TabSort.of("chorus_ladder", Kind.BLOCK));
        assertEquals(Tab.BUILDING, TabSort.of("polished_void_slate", Kind.BLOCK));
        assertEquals(Tab.BUILDING, TabSort.of("chorus_planks", Kind.BLOCK));
        assertEquals(Tab.BUILDING, TabSort.of("chorus_door", Kind.BLOCK));
        assertEquals(Tab.BUILDING, TabSort.of("worn_end_stone", Kind.BLOCK));
        assertEquals(Tab.NATURAL, TabSort.of("breath_moss", Kind.BLOCK));
        assertEquals(Tab.NATURAL, TabSort.of("chorus_pith", Kind.BLOCK));
        assertEquals(Tab.NATURAL, TabSort.of("small_shelf_crystal_bud", Kind.BLOCK));
        assertEquals(Tab.FUNCTIONAL, TabSort.of("void_altar", Kind.BLOCK));
        assertEquals(Tab.FUNCTIONAL, TabSort.of("end_furnace", Kind.BLOCK));
        assertEquals(Tab.FOOD, TabSort.of("breath_glazed_grazer_block", Kind.BLOCK));
    }

    @Test
    void itemsGoToToolsFoodMagicOrCreatures() {
        assertEquals(Tab.TOOLS, TabSort.of("end_guide", Kind.OTHER));
        assertEquals(Tab.TOOLS, TabSort.of("rift_gate", Kind.BLOCK));
        assertEquals(Tab.CREATURES, TabSort.of("wyrm_spawn_egg", Kind.SPAWN_EGG));
        assertEquals(Tab.CREATURES, TabSort.of("void_drifter_bucket", Kind.OTHER));
        assertEquals(Tab.CREATURES, TabSort.of("wyrm_egg", Kind.BLOCK));
        assertEquals(Tab.MAGIC, TabSort.of("first_liquid", Kind.OTHER));
        assertEquals(Tab.FOOD, TabSort.of("grazer_stew", Kind.FOOD));
        assertEquals(Tab.FOOD, TabSort.of("dragon_scale", Kind.OTHER));
    }

    @Test
    void variantsKeepToTheirFamily() {
        assertEquals("void_slate_brick", TabSort.family("void_slate_bricks"));
        assertEquals("void_slate_brick", TabSort.family("void_slate_brick_wall"));
        assertEquals("chorus", TabSort.family("chorus_fence_gate"));
        assertEquals("chorus", TabSort.family("chorus_planks"));
        assertEquals("crumbled_purpur", TabSort.family("crumbled_purpur_pillar"));
        assertEquals("breath_moss", TabSort.family("breath_moss"));
    }
}
