package io.github.rowena151.endoverhaul.item;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Which of the mod's creative tabs an item goes in (Rowen, 2026-12-19: "improve the creative tabs"). Pure: it works from
 * the item's id path and what kind of item it is, so it unit tests without Minecraft. Every item lands in exactly one
 * tab, and never in a vanilla one (Rowen, 2026-12-16: "only in the mod's own tab and never counted twice").
 */
public final class TabSort {
    private TabSort() {}

    /** The mod's tabs, in the order they sit in the creative screen (vanilla's own order where they overlap). */
    public enum Tab {
        BUILDING("building"),
        NATURAL("natural"),
        FUNCTIONAL("functional"),
        TOOLS("tools"),
        FOOD("food"),
        MAGIC("magic"),
        CREATURES("creatures");

        public final String id;

        Tab(String id) {
            this.id = id;
        }
    }

    /** What the registry knows about an item that the sort needs. */
    public enum Kind { BLOCK, SPAWN_EGG, FOOD, OTHER }

    /** Items, block or not, that go in a set tab whatever their kind. */
    static final Set<String> CREATURES = Set.of("void_drifter_bucket", "tideray_bucket", "bellfish_bucket", "reedlance_bucket", "deepwisp_bucket", "bottled_void_mote", "wyrm_egg", "crawler_sac", "chime_nest", "bound_cocoon", "chorus_nest", "chorus_hive", "brewer_cage");
    static final Set<String> TOOLS = Set.of("end_guide", "rift_gate", "rift_tether", "broken_rift_gate", "severed_tether", "tuning_fork",
            "draconic_compass", "drifting_ender_eye", "amethyst_spyglass", "swingline", "slingshot", "pith_slingshot", "shulker_bullet", "chained_arrow", "breath_horn", "dragonwing_elytra", "ender_bundle", "chorus_fruit_on_a_stick",
            "breathbloom_on_a_stick", "gravity_crystal", "chorus_saddle", "tether_lead", "trial_key", "second_skin", "music_disc_lattice", "void_tears_bucket");
    static final Set<String> MAGIC = Set.of("void_enchantment", "potion_clump", "bottled_culture", "first_liquid",
            "sealed_first_liquid", "void_tears_bottle", "first_trinket", "golden_chorus_fruit");
    static final Set<String> FUNCTIONAL = Set.of("xp_altar", "chain_post", "dragon_heart", "brood_heart", "void_well", "well_heart", "cracked_vault",
            "guarded_vault", "top_vault", "eyrie_vault", "ruin_vault", "void_altar", "ender_relay", "crafted_ender_relay", "end_respawn_anchor",
            "lift_pad", "shell_lift", "end_furnace", "pinstone", "void_anchor", "ward_lantern", "great_shell", "gathered_heart", "wyrm_star", "drift_crystal", "hoard_crystal", "scale_pile",
            "violet_void_froglight", "teal_void_froglight", "pale_void_froglight", "tendril_mat", "dust_cake");
    static final Set<String> FOOD_BLOCKS = Set.of("breath_glazed_grazer_block", "breath_gel_block");
    /** Blocks that are building blocks though no suffix says so. */
    static final Set<String> BUILDING_BLOCKS = Set.of("worn_end_stone", "scorched_end_stone", "chorus_bale", "crumbled_purpur",
            "end_cobblestone", "mossy_end_cobblestone", "chorus_wood", "pith_limb", "stripped_chorus_pith", "void_slate");

    private static final Pattern BUILDING = Pattern.compile(
            ".*(_stairs|_slab|_wall|_bricks|_planks|_fence|_fence_gate|_ladder|_door|_trapdoor|_button|_pressure_plate|_tiles|_pillar|_litter_block)$"
                    + "|^(polished|cobbled|chiseled|cracked|stripped)_.*");

    /** Endings a building block's variants add to their base block's id, longest first. */
    private static final List<String> VARIANTS = List.of("_pressure_plate", "_fence_gate", "_trapdoor", "_button", "_stairs", "_slab",
            "_wall", "_fence", "_ladder", "_door", "_pillar");

    public static Tab of(String path, Kind kind) {
        if (CREATURES.contains(path) || kind == Kind.SPAWN_EGG) return Tab.CREATURES;
        if (TOOLS.contains(path)) return Tab.TOOLS;
        if (MAGIC.contains(path)) return Tab.MAGIC;
        if (FUNCTIONAL.contains(path)) return Tab.FUNCTIONAL;
        if (FOOD_BLOCKS.contains(path)) return Tab.FOOD;
        if (kind == Kind.BLOCK) return BUILDING_BLOCKS.contains(path) || BUILDING.matcher(path).matches() ? Tab.BUILDING : Tab.NATURAL;
        // Food, and every other loose item (scales, dust, shells, fragments): vanilla's "Food & Drinks" and "Ingredients" in one.
        return Tab.FOOD;
    }

    /**
     * The block a building block's variant belongs to, so a family (bricks, their stairs, slab and wall) sits together in
     * the tab: {@code void_slate_brick_stairs} and {@code void_slate_bricks} both give {@code void_slate_brick}.
     */
    public static String family(String path) {
        for (String v : VARIANTS) if (path.endsWith(v)) return singular(path.substring(0, path.length() - v.length()));
        return singular(path);
    }

    private static String singular(String s) {
        if (s.endsWith("_planks")) return s.substring(0, s.length() - "_planks".length()); // chorus_stairs go with chorus_planks
        if (s.endsWith("_bricks") || s.endsWith("_tiles")) return s.substring(0, s.length() - 1);
        return s;
    }
}
