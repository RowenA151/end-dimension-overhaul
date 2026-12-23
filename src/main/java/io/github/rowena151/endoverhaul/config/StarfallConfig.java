package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.starfall.StarfallMath;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Starfall, the End's rare weather (docs/11, {@code starfall/}), in {@link EndOverhaulConfig}'s STARTUP spec under {@code starfall}. */
public final class StarfallConfig {
    private StarfallConfig() {}

    private static ModConfigSpec.BooleanValue ON;
    private static ModConfigSpec.IntValue SLOT, MIN, MAX, GAP_MIN, GAP_MAX, NEAR, FAR, TOP, DEEP, BURN, LIGHT, XP, CATCH_ROLLS, STREAKS, FARS, FADE, WAKE, HEARD;
    private static ModConfigSpec.DoubleValue CHANCE, SPEED, STRAY, REACH, SCORCH, BRIGHT, SONG;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Starfall: now and then, all over the End at once, stars streak across the sky, and some come down near each player, through",
                "the sky's islands and past the ground into the deep void. Reach one before it burns out, or catch it as it falls.").push("starfall");
        ON = b.comment("Whether it ever happens by itself (the command /endoverhaul starfall works either way).").define("enabled", true);
        SLOT = b.comment("World time is cut into stretches this many ticks long; each holds one Starfall at most (24000: a day).").defineInRange("everyTicks", 24000, 1200, 2400000);
        CHANCE = b.comment("Chance that such a stretch holds one: 0.15 of a day is one about every seven days.").defineInRange("chance", 0.15, 0.0, 1.0);
        MIN = b.comment("Shortest Starfall, ticks.").defineInRange("minTicks", 2400, 200, 240000);
        MAX = b.comment("Longest Starfall, ticks.").defineInRange("maxTicks", 4800, 200, 240000);
        GAP_MIN = b.comment("Fewest ticks between two stars that come down near a player.").defineInRange("starGapMin", 200, 10, 24000);
        GAP_MAX = b.comment("Most ticks between two stars that come down near a player.").defineInRange("starGapMax", 440, 10, 24000);
        NEAR = b.comment("Nearest to a player (blocks, sideways) that a star passes their height.").defineInRange("starNear", 28, 0, 256);
        FAR = b.comment("Farthest from a player (blocks, sideways) that a star passes their height; only ever through chunks that tick.").defineInRange("starFar", 88, 8, 256);
        TOP = b.comment("Height (y) the stars come from.").defineInRange("starTop", 440, 128, 640);
        SPEED = b.comment("Blocks a tick a star falls.").defineInRange("starSpeed", 1.6, 0.2, 3.5);
        STRAY = b.comment("Chance a star comes down anywhere at all, often past the island's edge into the deep void; the others make for ground at the player's own height.").defineInRange("strayChance", 0.35, 0.0, 1.0);
        DEEP = b.comment("A star that lies or is caught under this y gives what the deep void's stars give.").defineInRange("deepBelow", 20, -64, 128);
        BURN = b.comment("Ticks a fallen star burns before it is gone.").defineInRange("burnTicks", 1200, 20, 72000);
        LIGHT = b.comment("Light a fallen star gives off (0: none).").defineInRange("starLight", 13, 0, 15);
        SCORCH = b.comment("End Stone within this many blocks of where a star lands is scorched (0: none; never with mobGriefing off).").defineInRange("scorchRadius", 1.6, 0.0, 6.0);
        HEARD = b.comment("Blocks within which creatures hear a star land, start and turn to it (0: none do).").defineInRange("heardRange", 32, 0, 64);
        SONG = b.comment("How loud a falling star sings: heard for 16 blocks times this.").defineInRange("songVolume", 9.0, 0.0, 32.0);
        REACH = b.comment("How near (blocks) a player must come to a star to take it, lying or falling.").defineInRange("takeReach", 1.25, 0.25, 8.0);
        XP = b.comment("Experience a star gives.").defineInRange("starXp", 25, 0, 10000);
        CATCH_ROLLS = b.comment("Times its loot is rolled if it is caught before it lands (a fallen one: once).").defineInRange("caughtRolls", 2, 1, 16);
        STREAKS = b.comment("Client: streaks far off in the sky, about this many at once at its height (0: none).").defineInRange("skyStreaks", 5, 0, 64);
        FARS = b.comment("Client: stars far off that fall before the clouds and past the islands, about this many at once at its height (0: none). They are only to be seen.").defineInRange("farStars", 12, 0, 64);
        BRIGHT = b.comment("Client: how bright the streaks and trails are.").defineInRange("brightness", 1.0, 0.0, 2.0);
        FADE = b.comment("Client: ticks the sky's streaks take to come and to go.").defineInRange("fadeTicks", 300, 1, 2400);
        WAKE = b.comment("Client: ticks a star's trail hangs in the air after it has landed, showing where it came down.").defineInRange("trailTicks", 160, 0, 2400);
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
    public static StarfallMath.Params params() { return new StarfallMath.Params(get(SLOT, 24000), get(CHANCE, 0.15), minTicks(), Math.max(minTicks(), get(MAX, 4800))); }
    public static int minTicks() { return get(MIN, 2400); }
    public static int gapMin() { return get(GAP_MIN, 200); }
    public static int gapMax() { return Math.max(gapMin(), get(GAP_MAX, 440)); }
    public static int near() { return get(NEAR, 28); }
    public static int far() { return Math.max(near() + 1, get(FAR, 88)); }
    public static int top() { return get(TOP, 440); }
    public static double speed() { return get(SPEED, 1.6); }
    public static double stray() { return get(STRAY, 0.35); }
    public static int deepBelow() { return get(DEEP, 20); }
    public static int burnTicks() { return get(BURN, 1200); }
    public static int light() { return get(LIGHT, 13); }
    public static double scorch() { return get(SCORCH, 1.6); }
    public static int heardRange() { return get(HEARD, 32); }
    public static float songVolume() { return get(SONG, 9.0).floatValue(); }
    public static double reach() { return get(REACH, 1.25); }
    public static int xp() { return get(XP, 25); }
    public static int caughtRolls() { return get(CATCH_ROLLS, 2); }
    public static int streaks() { return get(STREAKS, 5); }
    public static int farStars() { return get(FARS, 12); }
    public static float brightness() { return get(BRIGHT, 1.0).floatValue(); }
    public static int fadeTicks() { return get(FADE, 300); }
    public static int trailTicks() { return get(WAKE, 160); }
}
