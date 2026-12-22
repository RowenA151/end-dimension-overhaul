package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Moth Cocoon ({@code moth/}, Rowen 2026-12-22): a fed Chorus Moth hangs itself on a wall and turns into an Elytra. In
 * {@link EndOverhaulConfig}'s STARTUP spec under {@code cocoon}.
 */
public final class CocoonConfig {
    private CocoonConfig() {}

    private static ModConfigSpec.IntValue MEALS, MEAL_REST, GROWTH_TICKS, WALL_SEARCH, SPIN_TICKS, GLOW, OPEN_GLOW;
    private static ModConfigSpec.DoubleValue QUIET_SLOW, LIFE, FED_SIZE, HOLLOW_CHANCE;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The Moth Cocoon: a Chorus Moth fed Stabilised Chorus Fruit hangs itself on a wall and turns into an Elytra.").push("cocoon");
        MEALS = b.comment("Meals (item tag endoverhaul:moth_food) a Chorus Moth takes before it looks for a wall to hang from (0: moths take no food).").defineInRange("meals", 8, 0, 64);
        MEAL_REST = b.comment("Ticks between two meals of the same moth.").defineInRange("mealRest", 60, 0, 72000);
        FED_SIZE = b.comment("How much larger a full moth is drawn than a hungry one, as a share of its size.").defineInRange("fedSize", 0.6, 0.0, 3.0);
        WALL_SEARCH = b.comment("Blocks a full moth looks for a wall.").defineInRange("wallSearch", 10, 1, 24);
        SPIN_TICKS = b.comment("Ticks it hangs on the wall spinning before the cocoon is there.").defineInRange("spinTicks", 80, 1, 1200);
        GROWTH_TICKS = b.comment("Average ticks from a new cocoon to an open one where there is life (30 minutes). It grows by random ticks, so only with a player within about 128 blocks, and at most a stage per random tick.")
                .defineInRange("growthTicks", 36000, 4096, 10000000);
        LIFE = b.comment("Least life (0 to 1, from a living dragon's domain or another source of life) for a cocoon to glow and grow at full speed.").defineInRange("lifeNeeded", 0.3, 0.0, 1.0);
        QUIET_SLOW = b.comment("How many times slower it grows where there is less.").defineInRange("quietSlow", 3.0, 1.0, 100.0);
        GLOW = b.comment("Light of a cocoon growing where there is life.").defineInRange("glow", 7, 0, 15);
        OPEN_GLOW = b.comment("Light of an open one.").defineInRange("openGlow", 3, 0, 15);
        HOLLOW_CHANCE = b.comment("Chance each of a Lantern Hollow's four sides has a cocoon, lately spun, on its wall.").defineInRange("hollowChance", 0.05, 0.0, 1.0);
        b.pop();
    }

    private static int i(ModConfigSpec.IntValue v, int def) {
        try {
            return v == null ? def : v.get();
        } catch (IllegalStateException e) {
            return def;
        }
    }

    private static double d(ModConfigSpec.DoubleValue v, double def) {
        try {
            return v == null ? def : v.get();
        } catch (IllegalStateException e) {
            return def;
        }
    }

    public static int meals() { return i(MEALS, 8); }
    public static int mealRest() { return i(MEAL_REST, 60); }
    public static double fedSize() { return d(FED_SIZE, 0.6); }
    public static int wallSearch() { return i(WALL_SEARCH, 10); }
    public static int spinTicks() { return i(SPIN_TICKS, 80); }
    public static int growthTicks() { return i(GROWTH_TICKS, 36000); }
    public static double lifeNeeded() { return d(LIFE, 0.3); }
    public static double quietSlow() { return d(QUIET_SLOW, 3.0); }
    public static int glow() { return i(GLOW, 7); }
    public static int openGlow() { return i(OPEN_GLOW, 3); }
    public static double hollowChance() { return d(HOLLOW_CHANCE, 0.05); }
}
