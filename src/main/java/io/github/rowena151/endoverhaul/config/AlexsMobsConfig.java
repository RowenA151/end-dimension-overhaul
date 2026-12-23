package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Alex's Mobs (optional) in our End ({@link io.github.rowena151.endoverhaul.compat.AlexsMobsCompat}), in
 * {@link EndOverhaulConfig}'s STARTUP spec under {@code alexsMobs}. Which biomes its creatures live in is data
 * (tags {@code endoverhaul:alexs_mobs/no_*}); how many come, and what of it is overridden, is here.
 */
public final class AlexsMobsConfig {
    private AlexsMobsConfig() {}

    private static ModConfigSpec.DoubleValue QUIET_SHARE, LAND_SHARE;
    private static ModConfigSpec.IntValue CATCH_Y, WORM_GROUND, WORM_OPEN;
    private static ModConfigSpec.BooleanValue WORM_SPARES_DRAGONS, SPARE_FIRST, TEARS_TAKE, GROUND, LISTS;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Alex's Mobs (optional): how its End creatures and items fit this End. Nothing here does anything without it.").push("alexsMobs");
        QUIET_SHARE = b.comment("Share of its End creatures' natural spawns kept where there is no life (the Wastes, a slain domain); full life keeps them all,",
                "and between the two it scales with how alive the spot is.").defineInRange("quietSpawnShare", 0.25, 0.0, 1.0);
        LAND_SHARE = b.comment("Share of its End creatures kept of those that come with newly made land.").defineInRange("newLandSpawnShare", 0.35, 0.0, 1.0);
        WORM_SPARES_DRAGONS = b.comment("Whether its Void Worm leaves the dragon of a domain alone, so it can't kill it for you.").define("voidWormSparesDragons", true);
        SPARE_FIRST = b.comment("Whether none of its creatures hurt or hunt the First.").define("spareTheFirst", true);
        TEARS_TAKE = b.comment("Whether a Mysterious Worm that falls into the open tear sea calls the Void Worm, though the sea floor may hold it above y -60.").define("tearsTakeMysteriousWorm", true);
        GROUND = b.comment("Whether its Spectres, Void Worm portals and Dimensional Carver trips take the islands for the ground, never a sky island above them.")
                .define("groundBelowSky", true);
        CATCH_Y = b.comment("Height (y) under which a tamed Cosmaw catches its owner at once when they fall towards the open tear sea (-56) without wings (-64: its own -50).")
                .defineInRange("cosmawCatchHeight", -24, -64, 64);
        WORM_GROUND = b.comment("Its Void Worm takes no ground under this height (y) for its own: it flies and opens its portals over the islands, not down by",
                "the tear sea, unless whom it hunts is down there (-64: as it comes).").defineInRange("voidWormGroundFrom", 0, -64, 64);
        WORM_OPEN = b.comment("The height (y) its Void Worm takes for the ground where only the tear sea lies below.").defineInRange("voidWormOpenHeight", 58, 0, 200);
        LISTS = b.comment("Whether its Transmutation Table refuses our hard-won items and its Mimicream can't copy a Dragonwing Elytra",
                "(item tags endoverhaul:alexs_mobs/not_transmuted and not_copied).").define("protectItems", true);
        b.pop();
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

    private static boolean safe(ModConfigSpec.BooleanValue v) {
        try {
            return v == null || v.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    public static double quietSpawnShare() { return safe(QUIET_SHARE, 0.25); }
    public static double newLandSpawnShare() { return safe(LAND_SHARE, 0.35); }
    public static boolean voidWormSparesDragons() { return safe(WORM_SPARES_DRAGONS); }
    public static boolean spareTheFirst() { return safe(SPARE_FIRST); }
    public static boolean tearsTakeMysteriousWorm() { return safe(TEARS_TAKE); }
    public static boolean groundBelowSky() { return safe(GROUND); }
    public static boolean protectItems() { return safe(LISTS); }

    public static int cosmawCatchHeight() { return safe(CATCH_Y, -24); }
    public static int voidWormGroundFrom() { return safe(WORM_GROUND, 0); }
    public static int voidWormOpenHeight() { return safe(WORM_OPEN, 58); }
}
