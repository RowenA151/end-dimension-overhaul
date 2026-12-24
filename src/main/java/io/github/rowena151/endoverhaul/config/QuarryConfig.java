package io.github.rowena151.endoverhaul.config;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The First's quarries (w4 audit, ticket C): old terraced obsidian pits in the Obsidian Wastes with a Cracked Vault,
 * held by the Peeled. In {@link EndOverhaulConfig}'s STARTUP spec under {@code quarry} (world gen reads it); kept in its
 * own class so the big config file only gains a line. What the vault rolls is in its loot table.
 */
public final class QuarryConfig {
    private QuarryConfig() {}

    private static ModConfigSpec.BooleanValue ON, GUARD;
    private static ModConfigSpec.IntValue SPACING, SEPARATION, SEARCH, TRIES, MAX_STEP, WELL_CLEAR, SATELLITE_CLEAR, DUNGEON_CLEAR, EYRIE_CLEAR, CITY_CLEAR, RADIUS, TIERS_MIN, TIERS_MAX, STEP,
            MAST, BOOM, LEFT, STACKS, RUBBLE, SCULK, PEELED_RANGE;
    private static ModConfigSpec.DoubleValue PEELED_FACTOR, SPOIL, LIFT_PAD;
    private static ModConfigSpec.ConfigValue<String> LOOT;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The First's quarries (w4 ticket C): terraced pits the First cut into the Obsidian Wastes' rock for their cut blocks, a fallen",
                "lift frame on the rim, cut-block stacks, a sculk scar where they worked and a Cracked Vault in the bottom face. World gen;",
                "the biomes they may stand in are the biome tag endoverhaul:has_structure/obsidian_quarry.").push("quarry");
        ON = b.comment("Whether quarries generate at all.").define("enabled", true);
        SPACING = b.comment("At most one quarry per square of this many chunks (a random spread, so /locate finds them).")
                .defineInRange("spacing", 32, 8, 512);
        SEPARATION = b.comment("Chunks kept between two quarries' start chunks (less than spacing).").defineInRange("separation", 12, 1, 511);
        SEARCH = b.comment("Chunks out from its start chunk a quarry looks for Obsidian Wastes ground to cut into (the patches are small).")
                .defineInRange("searchChunks", 3, 0, 6);
        TRIES = b.comment("Most spots in the Obsidian Wastes a quarry start tests for level, thick ground before it gives up.")
                .defineInRange("maxTries", 6, 1, 49);
        MAX_STEP = b.comment("Most the ground may rise or fall, in blocks, between the quarry's middle and any point of its footprint.")
                .defineInRange("maxStep", 3, 0, 16);
        WELL_CLEAR = b.comment("Blocks kept between a quarry's middle and any First well (the Peeled keep this far from wells: peeled.wellDistance).")
                .defineInRange("wellClearance", 128, 0, 1024);
        CITY_CLEAR = b.comment("Chunks kept between a quarry and any chunk an End City could start in: a city reaches several chunks from its start.").defineInRange("cityClearance", 5, 0, 16);
        SATELLITE_CLEAR = b.comment("Blocks kept between a quarry's middle and any satellite's centre: its arrival room and the waystones round it stand there.")
                .defineInRange("satelliteClearance", 96, 0, 1024);
        DUNGEON_CLEAR = b.comment("Blocks kept between a quarry's middle and a free-standing dungeon's: an arena reaches some 24 blocks out, the pit and its rim 15.",
                "Never less than keeps the two apart.")
                .defineInRange("dungeonClearance", 64, 0, 1024);
        EYRIE_CLEAR = b.comment("Blocks kept between a quarry's middle and the nearest Eyrie's centre.").defineInRange("eyrieClearance", 320, 0, 4096);
        RADIUS = b.comment("Half the width of the pit, in blocks (its footprint is twice this plus one across, the long way).")
                .defineInRange("radius", 10, 6, 14);
        TIERS_MIN = b.comment("Fewest terraces a pit is cut in.").defineInRange("tiersMin", 2, 1, 4);
        TIERS_MAX = b.comment("Most terraces a pit is cut in.").defineInRange("tiersMax", 3, 1, 4);
        STEP = b.comment("Height of each terrace's face, in blocks.").defineInRange("stepHeight", 3, 2, 5);
        MAST = b.comment("Height of the lift frame's mast on the rim, in blocks.").defineInRange("mastHeight", 8, 4, 12);
        BOOM = b.comment("How far the lift frame's boom reaches in over the pit, in blocks.").defineInRange("boomReach", 5, 3, 8);
        LEFT = b.comment("Length of the finished pillar left on its rollers on the rim, in blocks (0 to 3: none; an even length builds one longer).").defineInRange("leftStoneLength", 9, 0, 13);
        STACKS = b.comment("Most stacks of cut obsidian left on the terraces and the rim.").defineInRange("stacks", 5, 0, 12);
        RUBBLE = b.comment("Most heaps of Fragment Rubble (breaks into what the First left: fragments, a bottle of XP) on the terraces.")
                .defineInRange("rubble", 2, 0, 8);
        SCULK = b.comment("Radius of the sculk scar on the pit's floor where the First worked, in blocks (0: none).").defineInRange("sculkRadius", 3, 0, 6);
        SPOIL = b.comment("Share of the rim's ground strewn with spoil (loose obsidian and void slate chips) round the pit.")
                .defineInRange("spoilShare", 0.18, 0.0, 1.0);
        LIFT_PAD = b.comment("Chance a quarry has a dormant Lift Pad set in its floor beside the lift's slung block (feed it XP to ride out, or mine it and take it home).")
                .defineInRange("liftPadChance", 0.25, 0.0, 1.0);
        GUARD = b.comment("Whether one Peeled (persistent) stands in each quarry when it generates.").define("guard", true);
        PEELED_RANGE = b.comment("Blocks round a quarry within which natural Peeled spawns roll at peeledFactor times their usual chance.")
                .defineInRange("peeledRange", 32, 0, 256);
        PEELED_FACTOR = b.comment("How much likelier a natural Peeled spawn is near a quarry (the Peeled hold them).")
                .defineInRange("peeledFactor", 3.0, 0.0, 50.0);
        LOOT = b.comment("Loot table of the quarry's Cracked Vault (opens once for each player; empty: no vault).")
                .define("vaultLoot", "endoverhaul:vault/obsidian_quarry", o -> o instanceof String s && (s.isEmpty() || ResourceLocation.tryParse(s) != null));
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean enabled() { return get(ON, true); }
    public static int spacing() { return get(SPACING, 32); }
    /** The separation, kept below the spacing whatever the file says. */
    public static int separation() { return Math.max(0, Math.min(get(SEPARATION, 12), spacing() - 1)); }
    public static int searchChunks() { return get(SEARCH, 3); }
    public static int maxTries() { return get(TRIES, 6); }
    public static int maxStep() { return get(MAX_STEP, 3); }
    public static int wellClearance() { return get(WELL_CLEAR, 128); }
    public static int cityClearance() { return get(CITY_CLEAR, 5); }
    public static int satelliteClearance() { return get(SATELLITE_CLEAR, 96); }
    public static int dungeonClearance() { return get(DUNGEON_CLEAR, 64); }
    public static int eyrieClearance() { return get(EYRIE_CLEAR, 320); }
    public static int radius() { return get(RADIUS, 10); }
    public static int tiersMin() { return Math.min(get(TIERS_MIN, 2), get(TIERS_MAX, 3)); }
    public static int tiersMax() { return Math.max(get(TIERS_MIN, 2), get(TIERS_MAX, 3)); }
    public static int stepHeight() { return get(STEP, 3); }
    public static int mastHeight() { return get(MAST, 8); }
    public static int boomReach() { return get(BOOM, 5); }
    public static int leftStoneLength() { return get(LEFT, 9); }
    public static int stacks() { return get(STACKS, 5); }
    public static int rubble() { return get(RUBBLE, 2); }
    public static int sculkRadius() { return get(SCULK, 3); }
    public static double spoilShare() { return get(SPOIL, 0.18); }
    public static double liftPadChance() { return get(LIFT_PAD, 0.25); }
    public static boolean guard() { return get(GUARD, true); }
    public static int peeledRange() { return get(PEELED_RANGE, 32); }
    public static double peeledFactor() { return get(PEELED_FACTOR, 3.0); }

    /** The vault's loot table, or null for no vault. */
    public static ResourceKey<LootTable> vaultLoot() {
        String s = get(LOOT, "endoverhaul:vault/obsidian_quarry");
        ResourceLocation id = s.isEmpty() ? null : ResourceLocation.tryParse(s);
        return id == null ? null : ResourceKey.create(Registries.LOOT_TABLE, id);
    }
}
