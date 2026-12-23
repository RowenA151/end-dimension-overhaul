package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Wayposts (Ribbons landmark, change plan Dec 21): stair towers where a lower and an upper Ribbon strip cross, an
 * End Respawn Anchor of its own in the lantern on top, a First-sight star. In {@link EndOverhaulConfig}'s STARTUP spec
 * under {@code waypost} (world gen reads it); kept in its own class so the big config file only gains a line.
 */
public final class WaypostConfig {
    private WaypostConfig() {}

    private static ModConfigSpec.BooleanValue ON, FIXED;
    private static ModConfigSpec.IntValue LAMP_EVERY, SPACING, STEP, MIN_GAP, MIN_RISE, MAX_GAP, MAX_STEP, LIFT, STAR_RANGE, WELL_RANGE, TRACK;
    private static ModConfigSpec.DoubleValue CHANCE, WINDOW, DARK, UNFINISHED, URN;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Wayposts (Ribbons landmark, Dec 21): stair towers where a lower and an upper Ribbon strip cross, so you change layers without",
                "pearls. The lantern on top holds an End Respawn Anchor that is the tower's own: mined, it drops nothing (charge it with Sealed First Liquid), a rod",
                "on it points to the nearest First well, and every Waypost is a First-sight star. World gen; the biomes they may stand in are",
                "the biome tag endoverhaul:has_structure/waypost.").push("waypost");
        ON = b.comment("Whether Wayposts generate at all.").define("enabled", true);
        SPACING = b.comment("At most one Waypost per square of this many End blocks (a whole number of chunks; /locate finds them).")
                .defineInRange("spacing", 384, 128, 4096);
        WINDOW = b.comment("Share of each square, round its middle, searched for a crossing (under 1 keeps two Wayposts apart).")
                .defineInRange("searchShare", 0.6, 0.1, 1.0);
        STEP = b.comment("Blocks between the points of the crossing search's grid.").defineInRange("searchStep", 6, 2, 32);
        CHANCE = b.comment("Chance a square that holds a crossing gets its Waypost.").defineInRange("chance", 0.6, 0.0, 1.0);
        MIN_GAP = b.comment("Fewest blocks of air between the lower strip's walk and the upper strip's underside at a Waypost.")
                .defineInRange("minGap", 4, 3, 64);
        MIN_RISE = b.comment("Fewest blocks from the lower strip's walk to the upper strip's walk at a Waypost (a lower crossing gets none).")
                .defineInRange("minRise", 10, 6, 64);
        MAX_GAP = b.comment("Most blocks from the lower strip's walk to the upper strip's walk at a Waypost (a taller tower is not built).")
                .defineInRange("maxRise", 44, 8, 96);
        MAX_STEP = b.comment("Most either strip's walk may rise or fall across the tower's footprint, in blocks.").defineInRange("maxStep", 3, 0, 8);
        LIFT = b.comment("Blocks the lantern's floor stands over the upper strip's walk.").defineInRange("lanternLift", 5, 4, 12);
        LAMP_EVERY = b.comment("Stair steps between the Teal Void Froglights set in the tower's walls, lighting the stair and glowing outside (an even number;",
                "6 puts one in each wall in turn; 0: none).").defineInRange("lampEvery", 6, 0, 32);
        DARK = b.comment("Share of Wayposts whose light has gone out and whose roof has fallen in.").defineInRange("darkShare", 0.35, 0.0, 1.0);
        UNFINISHED = b.comment("Share of Wayposts whose roof was never built (with darkShare at most 1; the rest are still lit).").defineInRange("unfinishedShare", 0.25, 0.0, 1.0);
        TRACK = b.comment("Blocks the way out from each door runs, steps and worn track together.").defineInRange("trackLength", 12, 2, 24);
        URN = b.comment("Chance of a First's Urn left by the bench at a Waypost's foot.").defineInRange("urnChance", 0.5, 0.0, 1.0);
        FIXED = b.comment("Whether the Waypost's End Respawn Anchor drops nothing when mined and is blast proof.").define("anchorFixed", true);
        STAR_RANGE = b.comment("Most End blocks off a Waypost can be locked through a First-sight spyglass as a trip target (0: never).")
                .defineInRange("starRange", 2000, 0, 20000);
        WELL_RANGE = b.comment("End blocks a Waypost looks for the First well its lantern's rod points to (0: no rod).")
                .defineInRange("wellRange", 3000, 0, 20000);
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
    /** The spacing in whole chunks (at least 8). */
    public static int spacingChunks() { return Math.max(8, get(SPACING, 384) / 16); }
    public static double searchShare() { return get(WINDOW, 0.6); }
    public static int searchStep() { return get(STEP, 6); }
    public static double chance() { return get(CHANCE, 0.6); }
    public static int minGap() { return get(MIN_GAP, 4); }
    public static int minRise() { return get(MIN_RISE, 10); }
    public static int maxRise() { return get(MAX_GAP, 44); }
    public static int maxStep() { return get(MAX_STEP, 3); }
    public static int lanternLift() { return get(LIFT, 5); }
    public static int lampEvery() { return get(LAMP_EVERY, 6) / 2 * 2; }
    public static double darkShare() { return get(DARK, 0.35); }
    public static double unfinishedShare() { return get(UNFINISHED, 0.25); }
    public static int trackLength() { return get(TRACK, 12); }
    public static double urnChance() { return get(URN, 0.5); }
    public static boolean anchorFixed() { return get(FIXED, true); }
    public static int starRange() { return get(STAR_RANGE, 2000); }
    public static int wellRange() { return get(WELL_RANGE, 3000); }
}
