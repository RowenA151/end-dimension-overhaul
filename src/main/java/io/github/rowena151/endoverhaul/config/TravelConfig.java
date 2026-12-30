package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Teleports go only where you have been (Rowen, 2026-12-30: "going to the end feels a bit like being spoonfed ... dungeons at
 * a very high pace"; docs/06). In {@link EndOverhaulConfig}'s spec under {@code travel}; kept in its own class so the big
 * config file only gains a line.
 */
public final class TravelConfig {
    private TravelConfig() {}

    private static ModConfigSpec.BooleanValue ONLY_KNOWN;
    private static ModConfigSpec.IntValue WELL_RADIUS, WELL_HEIGHT, WAKE_RADIUS;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Teleports go only where somebody has been: an arrival room's gates to a dungeon, a Keeper or a well sleep until woken from their",
                "far end (then they work both ways for everyone), a First well leads to wells you have stood at, First-sight to places you have",
                "been, and the Lattice stops at Fixed Stars you have touched. A Sealed First Liquid still goes to a well you have never seen.").push("travel");
        ONLY_KNOWN = b.comment("Whether that rule holds. Off: they go to places nobody has seen yet, as they did before (a gate that still sleeps wakes as it is used).").define("onlyKnown", true);
        WELL_RADIUS = b.comment("Blocks from a First well's Heart at which you count as having been there.").defineInRange("wellRadius", 16, 2, 128);
        WELL_HEIGHT = b.comment("Most blocks above or below its ground for that: gliding high over a well is not standing at it.").defineInRange("wellHeight", 16, 2, 256);
        WAKE_RADIUS = b.comment("Blocks from a well at which the far halves of arrival rooms' gates that lead there are set on its rim,",
                "for gates whose near half somebody has been to.").defineInRange("gateRadius", 64, 8, 128);
        b.pop();
    }

    private static int safe(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean onlyKnown() {
        try {
            return ONLY_KNOWN == null || ONLY_KNOWN.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    public static int wellRadius() { return safe(WELL_RADIUS, 16); }
    public static int wellHeight() { return safe(WELL_HEIGHT, 16); }
    public static int gateRadius() { return safe(WAKE_RADIUS, 64); }
}
