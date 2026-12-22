package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * How Tear Cubes find each other and drink (Rowen 2026-12-22: "work more like slimes where they can also combine or absorb
 * liquid"). In {@link EndOverhaulConfig}'s STARTUP spec under {@code tearCube}; the sizes and waits of joining stay in
 * {@code tearPond}. Its own class so the big config file only gains a line.
 */
public final class TearCubeConfig {
    private TearCubeConfig() {}

    private static ModConfigSpec.IntValue GROUP_MIN, GROUP_MAX, GROUP_SIZE, SEEK_RANGE, SEEK_TICKS, SEEK_REST, DRINK_CAP, DRINK_FIRST, DRINK_TICKS, DRINK_RANGE, CLOSES_OVER, BUD_TICKS;
    private static ModConfigSpec.BooleanValue DRINKS, SPILLS;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Tear Cubes together: they spawn in small groups, hop to each other to join, and drink Void Tears and water to grow.").push("tearCube");
        GROUP_MIN = b.comment("Fewest Tear Cubes that spawn together on a pool.").defineInRange("groupMin", 2, 1, 8);
        GROUP_MAX = b.comment("Most Tear Cubes that spawn together on a pool.").defineInRange("groupMax", 3, 1, 8);
        GROUP_SIZE = b.comment("Largest size a cube of such a group starts at (one that spawns alone may be any slime size).").defineInRange("groupSize", 2, 1, 4);
        SEEK_RANGE = b.comment("Blocks within which a cube that is ready to join hops to another (0: they only join when they happen to touch).").defineInRange("seekRange", 12, 0, 32);
        SEEK_TICKS = b.comment("Most ticks a cube keeps heading for one other cube, or one spot of liquid, before it gives up.").defineInRange("seekTicks", 240, 20, 2400);
        SEEK_REST = b.comment("Ticks between two looks for another cube or for liquid.").defineInRange("seekRest", 40, 1, 2400);
        DRINKS = b.comment("Whether Tear Cubes drink source blocks of Void Tears and water they touch, growing a size each (never with the mobGriefing rule off).").define("drinks", true);
        DRINK_CAP = b.comment("Largest size a cube grows to by drinking (joining goes on to tearPond.mergeCap).").defineInRange("drinkCap", 4, 1, 8);
        DRINK_FIRST = b.comment("Ticks a new cube waits before its first drink. One that spawns by itself on a pool waits drinkTicks and up to as long again.").defineInRange("firstDrinkTicks", 100, 0, 72000);
        DRINK_TICKS = b.comment("Ticks between two drinks.").defineInRange("drinkTicks", 400, 1, 72000);
        DRINK_RANGE = b.comment("Blocks within which a cube that is ready to drink, and hunts nobody, hops to liquid (0: it only drinks what it touches).").defineInRange("drinkRange", 8, 0, 16);
        CLOSES_OVER = b.comment("A drunk block of Void Tears with this many source blocks beside it closes over again, as water does (5: never), so big pools don't end up full of holes.").defineInRange("closesOver", 3, 1, 5);
        BUD_TICKS = b.comment("Ticks a cube budded in a brood pool (Weeping Stone over a grown cube's pool) stays its own before it can join another.").defineInRange("budJoinTicks", 6000, 0, 72000);
        SPILLS = b.comment("Whether a burst cube gives back the liquid it drank: where it drank it, or, if that spot is taken, where it bursts if the liquid can rest there.").define("givesBack", true);
        b.pop();
    }

    private static int i(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static boolean b(ModConfigSpec.BooleanValue v) {
        try {
            return v == null || v.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    public static int groupMin() { return i(GROUP_MIN, 2); }
    public static int groupMax() { return Math.max(groupMin(), i(GROUP_MAX, 3)); }
    public static int groupSize() { return i(GROUP_SIZE, 2); }
    public static int seekRange() { return i(SEEK_RANGE, 12); }
    public static int seekTicks() { return i(SEEK_TICKS, 240); }
    public static int seekRest() { return i(SEEK_REST, 40); }
    public static boolean drinks() { return b(DRINKS); }
    public static int drinkCap() { return i(DRINK_CAP, 4); }
    public static int firstDrinkTicks() { return i(DRINK_FIRST, 100); }
    public static int drinkTicks() { return i(DRINK_TICKS, 400); }
    public static int drinkRange() { return i(DRINK_RANGE, 8); }
    public static int closesOver() { return i(CLOSES_OVER, 3); }
    public static int budJoinTicks() { return i(BUD_TICKS, 6000); }
    public static boolean givesBack() { return b(SPILLS); }
}
