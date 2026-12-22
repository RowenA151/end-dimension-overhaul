package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Config (STARTUP) for provoked Breath Grazers: they pack up and breathe a player in (Rowen 2026-12-22). */
public final class GrazerPackConfig {
    private GrazerPackConfig() {}

    private static ModConfigSpec.IntValue MIN, MAX, ANGER, SWELL, WARN, INHALE, WINDED, CHOKE, GATHER;
    private static ModConfigSpec.DoubleValue CALL, FLY, STAND, REACH, WIDTH, PULL, PULL_MAX, PULL_AIR, GULP_REACH, DAMAGE, THROW;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Breath Grazers a player has struck: the herd bunches up and breathes that player in. Step out of the rush of air, put a block",
                "between, or strike one of them to break it. One you have fed never turns on you.").push("grazerPack");
        MIN = b.comment("Fewest Grazers that dare it; fewer only flee.").defineInRange("packMin", 2, 1, 16);
        MAX = b.comment("Most in one pack (0: they never fight back).").defineInRange("packMax", 6, 0, 16);
        CALL = b.comment("Blocks within which the herd hears one that was struck.").defineInRange("callRange", 24.0, 0.0, 64.0);
        ANGER = b.comment("Ticks they stay angry after the last blow.").defineInRange("angerTicks", 600, 0, 72000);
        FLY = b.comment("How fast they fly into place, blocks per tick.").defineInRange("flySpeed", 0.42, 0.05, 2.0);
        GATHER = b.comment("Ticks at least between two breaths, while they close up.").defineInRange("gatherTicks", 40, 0, 1200);
        STAND = b.comment("Blocks from you they bunch up at.").defineInRange("distance", 7.0, 2.0, 24.0);
        SWELL = b.comment("Ticks they swell, still following you, before the dust stirs.").defineInRange("swellTicks", 12, 0, 60);
        WARN = b.comment("Ticks the dust stirs toward them, mouths opening, before the breath begins.").defineInRange("warnTicks", 20, 1, 60);
        INHALE = b.comment("Ticks they breathe in.").defineInRange("inhaleTicks", 60, 1, 400);
        REACH = b.comment("How far the breath reaches, blocks.").defineInRange("reach", 11.0, 2.0, 32.0);
        WIDTH = b.comment("How wide it is, blocks.").defineInRange("width", 5.0, 1.0, 16.0);
        PULL = b.comment("How hard each mouth pulls, blocks per tick each tick (on the ground you slide about twice that a tick)...").defineInRange("pull", 0.032, 0.0, 1.0);
        PULL_MAX = b.comment("...and all of them together at most.").defineInRange("pullMax", 0.11, 0.0, 1.0);
        PULL_AIR = b.comment("Share of the pull that reaches you off the ground, where nothing slows you.").defineInRange("pullInAir", 0.3, 0.0, 1.0);
        GULP_REACH = b.comment("Blocks from a mouth at which it has you.").defineInRange("gulpReach", 1.4, 0.0, 8.0);
        DAMAGE = b.comment("Damage of the gulp, before it spits you out.").defineInRange("damage", 5.0, 0.0, 1000.0);
        THROW = b.comment("How hard it spits you out.").defineInRange("spit", 1.1, 0.0, 8.0);
        WINDED = b.comment("Ticks they hang winded after a breath, open to a blow.").defineInRange("windedTicks", 45, 0, 400);
        CHOKE = b.comment("Ticks one struck in mid-breath chokes.").defineInRange("chokeTicks", 40, 0, 400);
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

    public static int min() { return i(MIN, 2); }
    public static int max() { return i(MAX, 6); }
    public static double callRange() { return d(CALL, 24.0); }
    public static int angerTicks() { return i(ANGER, 600); }
    public static double flySpeed() { return d(FLY, 0.42); }
    public static int gatherTicks() { return i(GATHER, 40); }
    public static double distance() { return d(STAND, 7.0); }
    public static int swellTicks() { return i(SWELL, 12); }
    public static int warnTicks() { return i(WARN, 20); }
    public static int inhaleTicks() { return i(INHALE, 60); }
    public static double reach() { return d(REACH, 11.0); }
    public static double width() { return d(WIDTH, 5.0); }
    public static double pull() { return d(PULL, 0.032); }
    public static double pullMax() { return d(PULL_MAX, 0.11); }
    public static double pullInAir() { return d(PULL_AIR, 0.3); }
    public static double gulpReach() { return d(GULP_REACH, 1.4); }
    public static double damage() { return d(DAMAGE, 5.0); }
    public static double spit() { return d(THROW, 1.1); }
    public static int windedTicks() { return i(WINDED, 45); }
    public static int chokeTicks() { return i(CHOKE, 40); }
}
