package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The houses round a First well (2026-12-22: "the First village does not read as a village"): how many shells, how far
 * gone, their light, and the ground raised to carry them. In {@link EndOverhaulConfig}'s STARTUP spec under
 * {@code firstWells} (world gen reads it); kept in its own class so the big config file only gains a line.
 */
public final class VillageConfig {
    private VillageConfig() {}

    private static ModConfigSpec.IntValue HOUSES, HOUSES_BORDER, RADIUS, YARD, KEEL, LAMPS;
    private static ModConfigSpec.DoubleValue RUIN, RUIN_BORDER, LIT, CRAWL;

    /** Defines the keys; called inside the {@code firstWells} section while the spec is built. */
    static void define(ModConfigSpec.Builder b) {
        HOUSES = b.comment("House shells round a new well (0: a lone well). Fewer where the ground will not hold them all.").defineInRange("houses", 4, 0, 6);
        HOUSES_BORDER = b.comment("House shells round a border well, the oldest ruins of the three ages.").defineInRange("housesBorder", 3, 0, 6);
        RADIUS = b.comment("Farthest a house may stand from the well's Heart, blocks.").defineInRange("villageRadius", 20, 16, 22);
        YARD = b.comment("Blocks of ground a house has round it: where the land falls short of the houses, End Stone is raised to carry them.")
                .defineInRange("houseYard", 3, 1, 4);
        KEEL = b.comment("How deep that raised ground hangs under its middle, blocks.").defineInRange("villageKeel", 13, 3, 20);
        RUIN = b.comment("How far gone the houses are: 0 whole, 1 fallen in to the last wall.").defineInRange("houseRuin", 0.35, 0.0, 1.0);
        RUIN_BORDER = b.comment("How far gone a border well's houses are.").defineInRange("houseRuinBorder", 0.6, 0.0, 1.0);
        LIT = b.comment("Share of the houses that still have a light in them (the first always does).").defineInRange("houseLitShare", 0.7, 0.0, 1.0);
        LAMPS = b.comment("Lamp posts along the way from the well to each house.").defineInRange("streetLamps", 1, 0, 3);
        CRAWL = b.comment("Share of a house's floor by its hearth that is sculk: where the First spent their XP.").defineInRange("houseSculk", 0.35, 0.0, 1.0);
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int houses() { return get(HOUSES, 4); }
    public static int housesBorder() { return get(HOUSES_BORDER, 3); }
    public static int radius() { return get(RADIUS, 20); }
    public static int yard() { return get(YARD, 3); }
    public static int keel() { return get(KEEL, 13); }
    public static double ruin() { return get(RUIN, 0.35); }
    public static double ruinBorder() { return get(RUIN_BORDER, 0.6); }
    public static double litShare() { return get(LIT, 0.7); }
    public static int streetLamps() { return get(LAMPS, 1); }
    public static double sculk() { return get(CRAWL, 0.35); }
}
