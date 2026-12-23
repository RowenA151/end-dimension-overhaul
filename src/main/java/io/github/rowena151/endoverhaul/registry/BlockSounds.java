package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.mixin.BlockSoundAccessor;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * Which family of sounds each block has (docs/16; the sounds are made by scripts/block-sounds.py). Kept in one table and
 * set once every block exists, because most of these blocks copy a vanilla block's properties, its sounds with them, and
 * because End Stone itself is one of them. A block that names a {@link ModSounds} type in its own properties needs no
 * line here. The game test {@code everyBlockSoundsLikeTheEnd} fails for a block left with a vanilla block's sounds.
 */
public final class BlockSounds {
    private BlockSounds() {}

    /** Block id to its sounds. An id ending in * is every block whose id starts with the rest; the first match counts. */
    private static final Map<String, SoundType> TABLE = new LinkedHashMap<>();

    private static void set(SoundType type, String... ids) {
        for (String id : ids) TABLE.put(id, type);
    }

    static {
        set(ModSounds.END_STONE_BRICKS, "cracked_end_stone_bricks", "chiseled_end_stone_bricks", "mossy_end_stone_brick*", "end_furnace");
        set(ModSounds.END_STONE, "worn_end_stone", "suspended_end_stone", "crusted_end_stone", "steeped_end_stone", "veined_end_stone", "end_stone_*", "end_cobblestone*",
                "mossy_end_cobblestone*", "weeping_stone", "tearspout");
        set(ModSounds.PINSTONE, "pinstone");
        set(ModSounds.CRUMBLED_PURPUR, "crumbled_purpur*", "fragment_rubble");
        set(ModSounds.FEN_SILT, "fen_silt");
        set(ModSounds.FEN_ASH, "fen_ash", "dust_cake");
        set(ModSounds.VOID_MOSS, "breath_moss", "breath_moss_carpet", "abyss_moss", "ashen_moss", "tendril_mat");
        set(ModSounds.SMALL_SHELF_CRYSTAL_BUD, "small_shelf_crystal_bud");
        set(ModSounds.MEDIUM_SHELF_CRYSTAL_BUD, "medium_shelf_crystal_bud");
        set(ModSounds.LARGE_SHELF_CRYSTAL_BUD, "large_shelf_crystal_bud");
        set(ModSounds.SHELF_CRYSTAL, "shelf_crystal", "shelf_crystal_cluster");
        set(ModSounds.GRAVITY_CRYSTAL, "drift_crystal", "upfall_crystal", "upfall_cluster");
        set(ModSounds.HOARD_CRYSTAL, "hoard_crystal");
        set(ModSounds.DRAGON_SLOUGH, "dragon_slough", "slough_tatters");
        set(ModSounds.STORMGLASS, "stormglass", "fixed_star");
        set(ModSounds.LATTICE_GLASS, "threshold_frame", "threshold_portal", "dead_portal", "stray_door");
        set(ModSounds.DIMENSIONAL_TEAR, "dimensional_tear");
        set(ModSounds.VOID_FROGLIGHT, "violet_void_froglight", "teal_void_froglight", "pale_void_froglight");
        set(ModSounds.CHORUS_LITTER_BRICKS, "chorus_litter_brick*", "stable_chorus_litter_brick*", "unstable_chorus_litter_brick*");
        set(ModSounds.CHORUS_LITTER_BLOCK, "chorus_litter_block", "stable_chorus_litter_block", "unstable_chorus_litter_block", "chorus_bale");
        set(ModSounds.CHORUS_FRONDS, "chorus_fronds");
        set(ModSounds.CHORUS_NEST, "chorus_nest", "chorus_hive");
        set(ModSounds.CHORUS_WOOD, "stripped_chorus_pith", "chorus_pith", "pith_limb", "chorus_wood", "chorus_planks", "chorus_stairs", "chorus_slab", "chorus_fence",
                "chorus_fence_gate", "chorus_door", "chorus_trapdoor", "chorus_button", "chorus_pressure_plate", "chorus_ladder", "stabilised_chorus_*");
        set(ModSounds.GROVE_SPROUT, "grove_sprout", "stable_grove_sprout", "unstable_grove_sprout");
        set(ModSounds.DRIFTVINE, "void_tendril");
        set(ModSounds.BREWER_CAGE, "culture_cauldron");
        set(ModSounds.DUSKCAP, "duskcap", "duskcap_stem", "duskcap_sprouts", "spore_puff");
        set(ModSounds.HEARTVEIN, "heartvein", "pulse_pod", "dragon_heart", "breath_glazed_grazer_block");
        set(ModSounds.BREATHBLOOM, "culture_bloom", "breathbloom");
        set(ModSounds.BLEACHED_CORAL, "bleached_domain_coral*");
        set(ModSounds.DOMAIN_CORAL, "domain_coral*");
        set(ModSounds.SILK, "crawler_sac", "chime_nest", "moth_roost", "moth_cocoon", "moth_husk", "bound_cocoon");
        set(ModSounds.END_CHAIN, "chain_post", "chain_anchor");
        set(ModSounds.TRIAL_VAULT, "trial_core", "trial_vault", "cracked_vault", "guarded_vault", "top_vault", "eyrie_vault", "ruin_vault");
        set(ModSounds.RIFT_GATE, "rift_gate", "ender_relay", "crafted_ender_relay");
        set(ModSounds.WELL_SCULK, "seeped_sculk", "void_well", "well_heart");
        set(ModSounds.ALTAR, "xp_altar", "void_altar", "end_respawn_anchor");
        set(ModSounds.WYRM_EGG, "wyrm_egg");
        set(ModSounds.MARROW_BONE, "marrow_bone", "breath_bone");
        set(ModSounds.BONE_PLUME, "bone_plume");
    }

    static void register(IEventBus bus) {
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(BlockSounds::apply));
    }

    private static void apply() {
        for (Block b : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b);
            if (id.getNamespace().equals(EndOverhaul.MODID)) TABLE.entrySet().stream().filter(t -> matches(t.getKey(), id.getPath())).findFirst().ifPresent(t -> give(b, t.getValue()));
        }
        // The ground and the stems of the End are vanilla's, and sound like the rest of it.
        give(Blocks.END_STONE, ModSounds.END_STONE);
        for (Block b : new Block[] {Blocks.END_STONE_BRICKS, Blocks.END_STONE_BRICK_STAIRS, Blocks.END_STONE_BRICK_SLAB, Blocks.END_STONE_BRICK_WALL}) give(b, ModSounds.END_STONE_BRICKS);
        give(Blocks.CHORUS_PLANT, ModSounds.CHORUS_WOOD);
        give(Blocks.CHORUS_FLOWER, ModSounds.CHORUS_WOOD);
    }

    private static boolean matches(String key, String id) {
        return key.endsWith("*") ? id.startsWith(key.substring(0, key.length() - 1)) : id.equals(key);
    }

    private static void give(Block b, SoundType type) {
        ((BlockSoundAccessor) b).endoverhaul$setSoundType(type);
    }
}
