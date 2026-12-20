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

    /** Defines the keys; called inside the {@code firstWells} section while the spec is built. */
    static void define(ModConfigSpec.Builder b) {
        ON = b.comment("Whether a player who steps into a well's First Liquid sinks into it and is carried through the Lattice to the next well",
                "(their aimed star if one is locked, else the nearest standing well at least first.sealedDrinkIgnoreWithin away).").define("entry", true);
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
    }

    private static boolean safe(ModConfigSpec.BooleanValue v, boolean fallback) {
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
}
