package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Config (STARTUP) for the Overfull End Brewer: too much gunpowder in one, and it runs up and bursts with its potion (Rowen 2026-12-22). */
public final class OverfullConfig {
    private OverfullConfig() {}

    private static ModConfigSpec.IntValue GUNPOWDER, FUSE;
    private static ModConfigSpec.DoubleValue SPEED, RANGE, SWELL_AT, CALL_OFF, RADIUS, SHOVE, WILD;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Gunpowder in an End Brewer that brews or holds a potion: the first makes its clumps splash ones, and one too many makes it",
                "Overfull. It runs at monsters (a wild one at players), swells and bursts: the potion lands on all near it, the blast only shoves.").push("overfull");
        GUNPOWDER = b.comment("Gunpowder that makes a Brewer Overfull (the ones before the last only fill it).").defineInRange("gunpowder", 4, 2, 64);
        WILD = b.comment("Chance a wild or Decaying City's Brewer is Overfull, holding a harmful potion.").defineInRange("wildChance", 0.12, 0.0, 1.0);
        RANGE = b.comment("Blocks at which it sees whom to run at.").defineInRange("range", 16.0, 1.0, 64.0);
        SPEED = b.comment("How fast it runs, times a Brewer's own speed (2.1 is about a player's walk; you can sprint away from it).").defineInRange("speed", 2.1, 0.1, 8.0);
        SWELL_AT = b.comment("Blocks away at which it stops and swells...").defineInRange("swellDistance", 3.0, 0.5, 16.0);
        CALL_OFF = b.comment("...and past which it lets go again and runs on (one a player filled: past what its burst reaches, if that is less).").defineInRange("callOffDistance", 6.0, 0.5, 32.0);
        FUSE = b.comment("Ticks it swells before it bursts.").defineInRange("fuseTicks", 30, 1, 400);
        RADIUS = b.comment("Blocks its potion and its shove reach; both are weaker further out, and a wall stops them.").defineInRange("radius", 4.0, 0.5, 16.0);
        SHOVE = b.comment("How hard the burst shoves (0.4 is a plain blow). Players are not thrown off an edge.").defineInRange("shove", 1.1, 0.0, 8.0);
        b.pop();
    }

    private static int i(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static double d(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int gunpowder() { return i(GUNPOWDER, 4); }
    public static double wildChance() { return d(WILD, 0.12); }
    public static double range() { return d(RANGE, 16.0); }
    public static double speed() { return d(SPEED, 2.1); }
    public static double swellDistance() { return d(SWELL_AT, 3.0); }
    public static double callOffDistance() { return Math.max(d(CALL_OFF, 6.0), swellDistance()); }
    public static int fuseTicks() { return i(FUSE, 30); }
    public static double radius() { return d(RADIUS, 4.0); }
    public static double shove() { return d(SHOVE, 1.1); }
}
