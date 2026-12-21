package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Swingline grapple (change plan 2026-12-21), in {@link EndOverhaulConfig}'s STARTUP spec under {@code swingline}.
 * Kept in its own class so the big config file only gains a line.
 */
public final class SwinglineConfig {
    private SwinglineConfig() {}

    private static ModConfigSpec.IntValue MISS_COOLDOWN, RECAST, FLING_TICKS, DURABILITY, WEAR, CATCH_WEAR, ANCHOR_CHECK;
    private static ModConfigSpec.DoubleValue RANGE, SPEED, MIN_ROPE, MAX_ROPE, REEL_IN, REEL_OUT, PUMP, DRAG, MAX_SPEED, FLING_DRAG,
            SLOW_FALL, EXHAUSTION, VAULT_CHANCE, TOLERANCE;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The Swingline (change plan 2026-12-21): a hook and rope that holds, never pulls. Cast at a block, swing on the rope,",
                "jump to climb, crouch to lower, use again aiming at nothing to let go.").push("swingline");
        RANGE = b.comment("Blocks the hook flies in a straight line before it reels back as a miss.").defineInRange("castRange", 24.0, 2.0, 128.0);
        SPEED = b.comment("Blocks a tick the hook flies.").defineInRange("castSpeed", 2.4, 0.2, 16.0);
        MISS_COOLDOWN = b.comment("Ticks before the next cast after a miss (a miss costs no wear).").defineInRange("missCooldownTicks", 10, 0, 200);
        RECAST = b.comment("Shortest ticks between casts (hand over hand).").defineInRange("recastTicks", 8, 0, 200);
        MIN_ROPE = b.comment("Shortest the rope gets when climbed.").defineInRange("minRope", 2.0, 0.5, 64.0);
        MAX_ROPE = b.comment("Longest the rope lets out to.").defineInRange("maxRope", 32.0, 1.0, 128.0);
        REEL_IN = b.comment("Blocks a tick holding jump climbs the rope (0.12: ladder speed).").defineInRange("reelInSpeed", 0.12, 0.0, 2.0);
        REEL_OUT = b.comment("Blocks a tick holding crouch lowers you.").defineInRange("reelOutSpeed", 0.25, 0.0, 2.0);
        PUMP = b.comment("Blocks a tick per tick W/A/S/D push along the swing while the rope is taut.").defineInRange("pumpAccel", 0.006, 0.0, 0.2);
        DRAG = b.comment("Drag a tick while hanging off the ground, in place of vanilla air drag (0.91 would kill a swing).").defineInRange("swingDrag", 0.998, 0.5, 1.0);
        MAX_SPEED = b.comment("Fastest a swing goes, blocks a tick.").defineInRange("maxSwingSpeed", 1.4, 0.1, 4.0);
        FLING_TICKS = b.comment("Ticks after letting go in the air that horizontal speed is kept (flingDrag in place of air drag).").defineInRange("flingTicks", 30, 0, 200);
        FLING_DRAG = b.comment("Horizontal drag a tick during a fling.").defineInRange("flingDrag", 0.985, 0.5, 1.0);
        SLOW_FALL = b.comment("With Slow Falling, a hanging player's gravity is this share of their own (vanilla only caps falling).")
                .defineInRange("slowFallSwingGravity", 0.25, 0.0, 1.0);
        DURABILITY = b.comment("Durability (repaired with String at an anvil).").defineInRange("durability", 192, 1, 100000);
        WEAR = b.comment("Durability a hook biting a block costs (Driftvine is always free).").defineInRange("wearPerBite", 1, 0, 64);
        CATCH_WEAR = b.comment("Extra durability a catch costs for each 0.5 blocks a tick of fall speed it stops.").defineInRange("catchWearPerHalfBt", 1, 0, 64);
        EXHAUSTION = b.comment("Hunger exhaustion per block climbed, as on a ladder.").defineInRange("reelExhaustion", 0.05, 0.0, 4.0);
        ANCHOR_CHECK = b.comment("Ticks between checks that the hooked block is still there.").defineInRange("anchorCheckTicks", 10, 1, 200);
        TOLERANCE = b.comment("Blocks past the rope's length a player may be (lag) before the server lets the rope go.").defineInRange("ropeTolerance", 4.0, 0.5, 64.0);
        VAULT_CHANCE = b.comment("Chance an End vault (city, top, decaying city, Rift crypt, Eyrie, Keeper dungeon) also gives a Swingline.")
                .defineInRange("vaultChance", 0.04, 0.0, 1.0);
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

    public static double castRange() { return d(RANGE, 24.0); }
    public static double castSpeed() { return d(SPEED, 2.4); }
    public static int missCooldownTicks() { return i(MISS_COOLDOWN, 10); }
    public static int recastTicks() { return i(RECAST, 8); }
    public static double minRope() { return d(MIN_ROPE, 2.0); }
    public static double maxRope() { return Math.max(minRope(), d(MAX_ROPE, 32.0)); }
    public static double reelInSpeed() { return d(REEL_IN, 0.12); }
    public static double reelOutSpeed() { return d(REEL_OUT, 0.25); }
    public static double pumpAccel() { return d(PUMP, 0.006); }
    public static double swingDrag() { return d(DRAG, 0.998); }
    public static double maxSwingSpeed() { return d(MAX_SPEED, 1.4); }
    public static int flingTicks() { return i(FLING_TICKS, 30); }
    public static double flingDrag() { return d(FLING_DRAG, 0.985); }
    public static double slowFallSwingGravity() { return d(SLOW_FALL, 0.25); }
    public static int durability() { return i(DURABILITY, 192); }
    public static int wearPerBite() { return i(WEAR, 1); }
    public static int catchWearPerHalfBt() { return i(CATCH_WEAR, 1); }
    public static double reelExhaustion() { return d(EXHAUSTION, 0.05); }
    public static int anchorCheckTicks() { return i(ANCHOR_CHECK, 10); }
    public static double ropeTolerance() { return d(TOLERANCE, 4.0); }
    public static double vaultChance() { return d(VAULT_CHANCE, 0.04); }
}
