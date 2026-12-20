package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Walking into a well (Rowen, 2026-12-20: "it was supposed to be walking into the first liquid"): a player who steps into
 * a First well's First Liquid sinks into it and is carried through the Lattice to the next well, the way the First
 * travel ({@code first.WellSink}). In {@link EndOverhaulConfig}'s spec under {@code firstWells}; kept in its own class
 * so the big config file only gains a line.
 */
public final class WellEntryConfig {
    private WellEntryConfig() {}

    private static ModConfigSpec.BooleanValue ON, EMPTIES, COUNTS;
    private static ModConfigSpec.IntValue SINK, COOLDOWN, LAND, SLOW;
    private static ModConfigSpec.BooleanValue ROAD, ROAD_SKIP_LAST, ROAD_SEALED;
    private static ModConfigSpec.DoubleValue ROAD_MIN, ROAD_MAX, ROAD_CONE, ROAD_LEAN;

    /** Defines the keys; called inside the {@code firstWells} section while the spec is built. */
    static void define(ModConfigSpec.Builder b) {
        ON = b.comment("Whether a player who steps into a well's First Liquid sinks into it and is carried through the Lattice to the next well",
                "(their aimed star if one is locked, else the well road they face: see road*).").define("entry", true);
        SINK = b.comment("Ticks a player stands in the liquid, sinking, before the Lattice takes them (crouching or stepping out cancels).")
                .defineInRange("entrySinkTicks", 30, 1, 1200);
        COOLDOWN = b.comment("Ticks after a well entry (or arriving out of the Lattice) before any well takes that player again.")
                .defineInRange("entryCooldownTicks", 200, 0, 72000);
        EMPTIES = b.comment("Whether the liquid goes with the traveller: the well is left dry, refilling over first.wellRefillTicks, like a bottle",
                "(a well that cannot sustain them twice in a day).").define("entryEmpties", true);
        COUNTS = b.comment("Whether emptying a well by entering it also counts as a draining (the First grow insistent, and fewer, as for bottles).")
                .define("entryCountsAsDrain", false);
        LAND = b.comment("A Lattice trip that ends at a well sets the traveller down this many blocks out from its Heart, on the rim (not in the liquid).")
                .defineInRange("entryLandDistance", 4, 2, 12);
        SLOW = b.comment("Slowness level while sinking (0: none).").defineInRange("entrySinkSlowness", 2, 0, 10);
        ROAD = b.comment("Well roads (lattice.WellRoute): unaimed, the way out of a well leads the way the traveller faces when the sinking begins,",
                "to a far well (roadMinHop..roadMaxHop), not the nearest. Off: the nearest standing well past first.sealedDrinkIgnoreWithin, as before.").define("road", true);
        ROAD_MIN = b.comment("A well road leads at least this many End blocks (a well nearer than this is taken only when no farther one is in reach).")
                .defineInRange("roadMinHop", 768.0, 0.0, 100000.0);
        ROAD_MAX = b.comment("A well road leads at most this many End blocks (also how far the wells are looked for).")
                .defineInRange("roadMaxHop", 3072.0, 16.0, 100000.0);
        ROAD_CONE = b.comment("Degrees either side of the traveller's facing in which a well road looks first; with no well in it, the nearest far well in any direction.")
                .defineInRange("roadConeDegrees", 35.0, 1.0, 180.0);
        ROAD_SKIP_LAST = b.comment("Whether a well road never leads back to the well the traveller last entered (unless it is the only one), so trips do not ping-pong.")
                .define("roadSkipLast", true);
        ROAD_LEAN = b.comment("How strongly the sculk souls rising off a sinking traveller drift toward where the road leads (0: straight up).")
                .defineInRange("roadParticleLean", 0.6, 0.0, 4.0);
        ROAD_SEALED = b.comment("Whether an unaimed Sealed First Liquid follows the same road rule from where it is drunk (off: the nearest well).")
                .define("roadForSealed", true);
    }

    private static boolean safe(ModConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static double safe(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static int safe(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean entry() { return safe(ON, true); }
    public static int sinkTicks() { return safe(SINK, 30); }
    public static int cooldownTicks() { return safe(COOLDOWN, 200); }
    public static boolean empties() { return safe(EMPTIES, true); }
    public static boolean countsAsDrain() { return safe(COUNTS, false); }
    public static int landDistance() { return safe(LAND, 4); }
    public static int sinkSlowness() { return safe(SLOW, 2); }
    public static boolean road() { return safe(ROAD, true); }
    public static double roadMinHop() { return safe(ROAD_MIN, 768.0); }
    public static double roadMaxHop() { return safe(ROAD_MAX, 3072.0); }
    public static double roadConeDegrees() { return safe(ROAD_CONE, 35.0); }
    public static boolean roadSkipLast() { return safe(ROAD_SKIP_LAST, true); }
    public static double roadParticleLean() { return safe(ROAD_LEAN, 0.6); }
    public static boolean roadForSealed() { return safe(ROAD_SEALED, true); }
}
