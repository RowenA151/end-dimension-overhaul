package io.github.rowena151.endoverhaul.compat;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Information pages for recipe viewers (JEI, REI): what an End item is for, where it comes from. One page per item,
 * text in the lang file under {@code info.endoverhaul.<item>}. Items not registered (yet) are skipped.
 */
public final class EndInfo {
    private EndInfo() {}

    /** One page: the stack it is on, its text, and its key (the item id, or {@code enchantment/<id>} for a Void book). */
    public record Page(ItemStack item, Component text, String key) {}

    private static final String[] IDS = {
            "void_tears_bottle",
            "end_guide",
            "trial_key",
            "rift_gate",
            "broken_rift_gate",
            "xp_altar",
            "tuning_fork",
            "dragon_scale",
            "wing_membrane",
            "music_disc_lattice",
            "dragon_heart",
            "draconic_compass",
            "drifting_ender_eye",
            "first_liquid",
            "void_well",
            "amethyst_spyglass",
            "swingline",
            "chained_arrow",
            "chain_crossbow",
            "shell_shield",
            "slingshot",
            "pith_slingshot",
            "void_enchantment",
            "void_altar",
            "golden_chorus_fruit",
            "guarded_vault",
            "cracked_vault",
            "top_vault",
            "eyrie_vault",
            "ruin_vault",
            "ender_relay",
            "crafted_ender_relay",
            "ender_bundle",
            "end_respawn_anchor",
            "void_tears_bucket",
            "chorus_fruit_on_a_stick",
            "domain_coral",
            "coral_dust",
            "domain_coral_fan",
            "bleached_domain_coral_fan",
            "stabilised_chorus_fruit",
            "potion_clump",
            "bottled_culture",
            "shelf_crystal",
            "drift_crystal",
            "upfall_cluster",
            "upfall_crystal",
            "veined_end_stone",
            "upfall_shard",
            "gravity_crystal",
            "small_shelf_crystal_bud",
            "medium_shelf_crystal_bud",
            "large_shelf_crystal_bud",
            "shelf_crystal_cluster",
            "suspended_end_stone",
            "bottled_void_mote",
            "anchored_upgrade_smithing_template",
            "dragonwing_elytra",
            "end_brewer_spawn_egg",
            "ingestor_spawn_egg",
            "puffwisp_spawn_egg",
            "onlooker_spawn_egg",
            "young_dragon_spawn_egg",
            "skyray_spawn_egg",
            "moonfish_spawn_egg",
            "skylance_spawn_egg",
            "gloamfish_spawn_egg",
            "tideray_spawn_egg",
            "bellfish_spawn_egg",
            "deepwisp_spawn_egg",
            "reedlance_spawn_egg",
            "sky_dragon_spawn_egg",
            "rasp_spawn_egg",
            "scutter_spawn_egg",
            "gale_scutter_spawn_egg",
            "hushed_scutter_spawn_egg",
            "chorus_moth_spawn_egg",
            "shardmole_spawn_egg",
            "storm_shardmole_spawn_egg",
            "chainbound_crawler_spawn_egg",
            "shellward_spawn_egg",
            "chain_post",
            "tear_frog_spawn_egg",
            "tear_cube_spawn_egg",
            "violet_void_froglight",
            "teal_void_froglight",
            "pale_void_froglight",
            "chorus_pith",
            "chorus_litter",
            "chorus_bale",
            "tendril_pods",
            "tendril_mat",
            "duskcap",
            "duskcap_stem",
            "duskcap_sprouts",
            "spore_puff",
            "breathbloom",
            "breath_moss",
            "ashen_moss",
            "fen_ash",
            "fen_silt",
            "grove_sprout",
            "aberrant_enderman_spawn_egg",
            "architectural_fragment",
            "first_trinket",
            "bleached_domain_coral",
            "breath_grazer_spawn_egg",
            "breath_gel",
            "breath_gel_block",
            "grazer_flank",
            "cooked_grazer_flank",
            "drifter_fillet",
            "cooked_drifter_fillet",
            "voidfish",
            "cooked_voidfish",
            "shellmeat",
            "cooked_shellmeat",
            "knucklebone_claw",
            "cooked_knucklebone_claw",
            "skyfin",
            "cooked_skyfin",
            "shellmeat_skewer",
            "claw_boil",
            "skyfin_roll",
            "voidfish_soup",
            "smoked_fillet",
            "moth_dust",
            "dust_cake",
            "grazer_stew",
            "duskcap_stew",
            "driftberry_jelly",
            "seared_grazer_flank",
            "breath_glazed_grazer",
            "breath_glazed_grazer_block",
            "wyrm_scale",
            "brewer_cage",
            "chorus_button",
            "chorus_door",
            "chorus_fence",
            "chorus_fence_gate",
            "chorus_ladder",
            "chorus_planks",
            "chorus_pressure_plate",
            "chorus_slab",
            "chorus_stairs",
            "chorus_trapdoor",
            "chorus_wood",
            "crumbled_purpur",
            "crumbled_purpur_stairs",
            "crumbled_purpur_slab",
            "crumbled_purpur_pillar",
            "domain_coral_block",
            "fragment_rubble",
            "peeled_spawn_egg",
            "hushed_peeled_spawn_egg",
            "custodian_spawn_egg",
            "stilled_spawn_egg",
            "wick_spawn_egg",
            "knucklebone_spawn_egg",
            "eggshell_knucklebone_spawn_egg",
            "yoked_spawn_egg",
            "rift_tether",
            "sealed_first_liquid",
            "severed_tether",
            "shellless_shulker_spawn_egg",
            "stabilised_chorus_flower",
            "stabilised_chorus_plant",
            "stripped_chorus_pith",
            "the_first_spawn_egg",
            "void_drifter_bucket",
            "tideray_bucket",
            "bellfish_bucket",
            "reedlance_bucket",
            "deepwisp_bucket",
            "void_drifter_spawn_egg",
            "void_tendril",
            "well_heart",
            "worn_end_stone",
            "chorus_loam",
            "pebbled_loam",
            "crusted_end_stone",
            "breath_moss_carpet",
            "void_slate",
            "hoard_crystal",
            "pinstone",
            "void_anchor",
            "ward_lantern",
            "living_loam",
            "cobbled_void_slate",
            "polished_void_slate",
            "void_slate_bricks",
            "void_slate_tiles",
            "cobbled_void_slate_stairs",
            "cobbled_void_slate_slab",
            "cobbled_void_slate_wall",
            "polished_void_slate_stairs",
            "polished_void_slate_slab",
            "polished_void_slate_wall",
            "void_slate_brick_stairs",
            "void_slate_brick_slab",
            "void_slate_brick_wall",
            "void_slate_tile_stairs",
            "void_slate_tile_slab",
            "void_slate_tile_wall",
            "scorched_end_stone",
            "scorched_end_stone_bricks",
            "scorched_end_stone_brick_stairs",
            "scorched_end_stone_brick_slab",
            "scorched_end_stone_brick_wall",
            "lith_spawn_egg",
            "wyrm_spawn_egg",
            "chorus_nest",
            "chorus_hive",
            "chorus_crawler_spawn_egg",
            "seam_crawler_spawn_egg",
            "crawler_sac",
            "abyss_moss",
            "weeping_stone",
            "moth_roost",
            "moth_cocoon",
            "chime_nest",
            "bound_cocoon",
            "breathing_slate",
            "heartvein",
            "pulse_pod",
            "marrow_bone",
            "breath_bone",
            "bone_plume",
            "dragon_marrow",
            "chime_crawler_spawn_egg",
            "wyrm_egg",
            "unstable_chorus_plant",
            "unstable_chorus_flower",
            "unstable_chorus_fruit",
            "charged_stabilised_chorus_fruit",
            "charged_unstable_chorus_fruit",
            "stable_grove_sprout",
            "unstable_grove_sprout",
            "stable_chorus_litter",
            "unstable_chorus_litter",
            "chorus_litter_block",
            "chorus_litter_bricks",
            "chorus_litter_brick_stairs",
            "chorus_litter_brick_slab",
            "chorus_litter_brick_wall",
            "stable_chorus_litter_block",
            "stable_chorus_litter_bricks",
            "stable_chorus_litter_brick_stairs",
            "stable_chorus_litter_brick_slab",
            "stable_chorus_litter_brick_wall",
            "unstable_chorus_litter_block",
            "unstable_chorus_litter_bricks",
            "unstable_chorus_litter_brick_stairs",
            "unstable_chorus_litter_brick_slab",
            "unstable_chorus_litter_brick_wall",
            "pith_joint",
            "chorus_fronds",
            "pith_limb",
            "driftberries",
            "lift_pad",
            "scale_pile",
            "vaulter_spawn_egg",
            "wyrm_shadow_spawn_egg",
            "elder_wyrm_spawn_egg",
            "breathbloom_on_a_stick",
            "vaulter_husk",
            "chorus_saddle",
            "tether_lead",
            "end_stone_stairs",
            "end_stone_slab",
            "end_cobblestone",
            "end_cobblestone_stairs",
            "end_cobblestone_slab",
            "end_cobblestone_wall",
            "mossy_end_cobblestone",
            "mossy_end_cobblestone_stairs",
            "mossy_end_cobblestone_slab",
            "mossy_end_cobblestone_wall",
            "cracked_end_stone_bricks",
            "chiseled_end_stone_bricks",
            "mossy_end_stone_bricks",
            "mossy_end_stone_brick_stairs",
            "mossy_end_stone_brick_slab",
            "mossy_end_stone_brick_wall",
            "end_furnace",
            "first_urn",
            "stormglass",
            "fixed_star",
            "dragon_slough",
            "slough_tatters",
            "second_skin"
    };

    /** Every item id with a page (for tests). */
    public static List<String> ids() {
        return List.of(IDS);
    }

    /**
     * Pages about something that is not an item of its own, shown on the item that leads to it (key, item id): the
     * Hollow (no spawn egg; a freed mote saves it) on the Bottled Void Mote, and the places (caves, landmarks, dungeons, the
     * dragon fight's towers) on the item they are known by. A host without a namespace is this mod's. Text under
     * {@code info.endoverhaul.<key>}.
     */
    private static final String[][] ON_OTHER_ITEMS = {
            {"hollow", "bottled_void_mote"},
            {"trial_core", "minecraft:trial_spawner"},
            {"trial_vault", "minecraft:vault"},
            {"dungeon_themes", "trial_key"},
            {"drowned_reliquary", "void_slate_tiles"},
            {"elder_aerie", "minecraft:bone_block"},
            {"strayed_halls", "minecraft:ender_pearl"},
            {"end_endermen", "minecraft:ender_pearl"},
            {"end_shulkers", "minecraft:shulker_shell"},
            {"starward_observatory", "minecraft:spyglass"},
            {"gravity_set", "drift_crystal"},
            {"crystal_towers", "minecraft:end_crystal"},
            {"chain_anchor", "minecraft:chain"},
            {"deep_layer", "abyss_moss"},
            {"hanging_waters", "minecraft:glow_ink_sac"},
            {"hushed_shoals", "minecraft:sculk"},
            {"bone_shoals", "marrow_bone"},
            {"weeping_grotto", "weeping_stone"},
            {"lantern_hollow", "moth_roost"},
            {"crystal_hollow", "minecraft:amethyst_cluster"},
            {"deep_breach", "breathing_slate"},
            {"heart_hollow", "dragon_heart"},
            {"inverted_shelf", "upfall_crystal"},
            {"upfall_chandelier", "upfall_cluster"},
            {"elder_pith", "chorus_pith"},
            {"rookery_stack", "fen_silt"},
            {"elder_duskcap", "duskcap"},
            {"waymark_arches", "pale_void_froglight"},
            {"shard_crown", "minecraft:obsidian"},
            {"crystal_cathedral", "shelf_crystal"},
            {"kelp_bell", "void_tendril"},
            {"waymast", "well_heart"},
            {"waypost", "end_respawn_anchor"},
            {"sky_layer", "stormglass"},
            {"the_moult", "dragon_slough"},
            {"elder_perch", "dragon_scale"},
            {"starfall", "minecraft:end_rod"}
    };

    /** The keys of the pages that sit on another item's stack (for tests). */
    public static List<String> extraKeys() {
        List<String> out = new ArrayList<>();
        for (String[] e : ON_OTHER_ITEMS) out.add(e[0]);
        out.add("cluster_chart");
        out.add("keeper_survey");
        return out;
    }

    public static List<Page> pages() {
        List<Page> out = new ArrayList<>();
        for (String id : IDS) {
            Item item = BuiltInRegistries.ITEM.get(EndOverhaul.id(id));
            if (item == Items.AIR) continue;
            if (id.equals("bottled_culture")) {
                // The viewers tell each liquid apart and a bottle of none can't be had, so its page sits on every one they list.
                for (ItemStack bottle : io.github.rowena151.endoverhaul.brewer.Cultures.examples())
                    out.add(new Page(bottle, Component.translatable("info.endoverhaul." + id),
                            id + "/" + bottle.get(io.github.rowena151.endoverhaul.registry.ModBrewer.CULTURE.get()).unwrapKey().orElseThrow().location().getPath()));
                continue;
            }
            if (id.equals("potion_clump")) { // told apart by potion likewise
                for (ItemStack clump : io.github.rowena151.endoverhaul.brewer.PotionClumpItem.examples())
                    out.add(new Page(clump, Component.translatable("info.endoverhaul." + id), id + (io.github.rowena151.endoverhaul.brewer.PotionClumpItem.splash(clump) ? "/splash/" : "/") + clump.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS)
                            .potion().orElseThrow().unwrapKey().orElseThrow().location().toString().replace(':', '/')));
                continue;
            }
            out.add(new Page(new ItemStack(item), Component.translatable("info.endoverhaul." + id), id));
        }
        for (String[] e : ON_OTHER_ITEMS) {
            Item item = BuiltInRegistries.ITEM.get(e[1].contains(":") ? net.minecraft.resources.ResourceLocation.parse(e[1]) : EndOverhaul.id(e[1]));
            if (item != Items.AIR) out.add(new Page(new ItemStack(item), Component.translatable("info.endoverhaul." + e[0]), e[0]));
        }
        // The Cluster Chart is a Filled Map made by loot (loot/ClusterChartFunction): its page sits on a map with its name.
        ItemStack chart = new ItemStack(Items.FILLED_MAP);
        chart.set(net.minecraft.core.component.DataComponents.ITEM_NAME, Component.translatable("item.endoverhaul.cluster_chart"));
        out.add(new Page(chart, Component.translatable("info.endoverhaul.cluster_chart"), "cluster_chart"));
        // The Keeper's Survey likewise (loot/KeeperSurveyFunction).
        ItemStack survey = new ItemStack(Items.FILLED_MAP);
        survey.set(net.minecraft.core.component.DataComponents.ITEM_NAME, Component.translatable("item.endoverhaul.keeper_survey"));
        out.add(new Page(survey, Component.translatable("info.endoverhaul.keeper_survey"), "keeper_survey"));
        return out;
    }

    /**
     * Every item page, plus one per Void enchantment (T18) on its book at its top level, text under
     * {@code info.endoverhaul.enchantment.<id>} (Void enchantments are data, so they need the world's registries).
     */
    public static List<Page> pages(@javax.annotation.Nullable net.minecraft.core.HolderLookup.Provider registries) {
        List<Page> out = pages();
        if (registries == null) return out;
        // The viewers tell Void Enchantments apart too, and one of nothing can't be had: its page sits on every kind.
        Item voided = io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ENCHANTMENT_ITEM.get();
        out.removeIf(p -> p.item().is(voided));
        registries.lookup(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .flatMap(r -> r.get(io.github.rowena151.endoverhaul.enchant.VoidEnchanting.ALLOWED))
                .ifPresent(tag -> tag.forEach(h -> h.unwrapKey().ifPresent(k -> {
                    ItemStack one = new ItemStack(voided);
                    one.set(io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ENCHANTMENT.get(), h);
                    out.add(new Page(one, Component.translatable("info.endoverhaul.void_enchantment"), "void_enchantment/" + k.location().toString().replace(':', '/')));
                })));
        registries.lookup(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .flatMap(r -> r.get(io.github.rowena151.endoverhaul.enchant.VoidBinding.VOID))
                .ifPresent(tag -> tag.forEach(h -> h.unwrapKey().ifPresent(k -> {
                    if (!k.location().getNamespace().equals(EndOverhaul.MODID)) return;
                    ItemStack book = net.minecraft.world.item.EnchantedBookItem.createForEnchantment(
                            new net.minecraft.world.item.enchantment.EnchantmentInstance(h, h.value().getMaxLevel()));
                    out.add(new Page(book, Component.translatable("info.endoverhaul.enchantment." + k.location().getPath()), "enchantment/" + k.location().getPath()));
                })));
        return out;
    }

    /** The Void enchantments with info pages (for tests). */
    public static final List<String> ENCHANTMENTS = List.of("voidstep", "first_sight", "voidbane", "homing", "pinning", "rebound");
}
