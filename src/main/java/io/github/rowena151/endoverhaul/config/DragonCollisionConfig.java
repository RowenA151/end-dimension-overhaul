package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The dragon's solid body (change plan Dec 21, dragon attacks: "one solid body that never breaks blocks, pulls up before
 * walls, staggers 3 s on a wall hit"). In {@link EndOverhaulConfig}'s STARTUP spec under {@code dragonCollision}; its own
 * class so the big config file only gains a line. Applies to Eyrie and wild dragons; young dragons are unchanged.
 */
public final class DragonCollisionConfig {
    private DragonCollisionConfig() {}

    private static ModConfigSpec.BooleanValue ENABLED, BREAK_BLOCKS;
    private static ModConfigSpec.IntValue PROBE_RAYS, STAGGER_TICKS, UNSTICK_TICKS, BACK_OFF_AFTER, BACK_OFF_REACH, BACK_OFF_TRIES;
    private static ModConfigSpec.DoubleValue LENGTH, NOSE, WIDTH, HEIGHT, PROBE_LENGTH, CLIMB_CHECK, PULL_UP, BRAKE, TURN_RATE, SPAN,
            TUCK_SPAN, STAGGER_SPEED, STAGGER_DROP, STAGGER_MULT, BACK_OFF_SPEED;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The dragon's solid body: one hull over its neck and body moves with block collision, so it can no longer fly through",
                "walls, towers or obsidian. Vanilla's 8 part boxes stay as where it can be hit. Eyrie and wild dragons; young dragons are unchanged.")
                .push("dragonCollision");
        ENABLED = b.comment("Whether dragons have a solid body. Off: vanilla's ghost flight (it flies through blocks, breaking those it can).")
                .define("enabled", true);
        BREAK_BLOCKS = b.comment("Whether a solid dragon still breaks the blocks vanilla's dragon breaks (not dragon_immune, mobGriefing on).",
                "Off (default): it never breaks a block, so towers and the arena survive the fight; on, it ploughs through what it can break",
                "and only the rest stops it.").define("breakBlocks", false);
        LENGTH = b.comment("Hull length along its spine, neck and body (blocks, at full size; wild and aged dragons scale it).")
                .defineInRange("hullLength", 12.5, 1.0, 32.0);
        NOSE = b.comment("How much of the hull lies ahead of the dragon's centre (blocks, at full size): the head end.")
                .defineInRange("hullNose", 7.5, 0.0, 32.0);
        WIDTH = b.comment("Hull width (blocks, at full size). The wings are not in it: they tuck instead.").defineInRange("hullWidth", 4.6, 0.5, 16.0);
        HEIGHT = b.comment("Hull height up from its feet (blocks, at full size).").defineInRange("hullHeight", 3.6, 0.5, 16.0);
        PROBE_RAYS = b.comment("Look-ahead probes each tick: 3 = nose and both wing tips, 1 = nose only, 0 = none (it just bumps).")
                .defineInRange("probeRays", 3, 0, 3);
        PROBE_LENGTH = b.comment("How far ahead the probes look (blocks, at full size).").defineInRange("probeLength", 16.0, 1.0, 64.0);
        CLIMB_CHECK = b.comment("A second nose probe this much higher tells a wall it can climb over from one it must turn from (blocks).")
                .defineInRange("climbCheck", 8.0, 0.0, 64.0);
        PULL_UP = b.comment("Climb added per tick when a probe hits right in front of it (less the farther the wall), blocks/tick.")
                .defineInRange("pullUp", 0.12, 0.0, 2.0);
        BRAKE = b.comment("Share of its speed across shed per tick when a probe hits right in front of it.").defineInRange("brake", 0.25, 0.0, 1.0);
        TURN_RATE = b.comment("Most heading swing per tick (degrees) when a wall too tall to climb is ahead.").defineInRange("turnRate", 6.0, 0.0, 45.0);
        SPAN = b.comment("Full wingspan (blocks, at full size): where the wing probes start.").defineInRange("wingSpan", 14.0, 0.0, 32.0);
        TUCK_SPAN = b.comment("Wingspan with its wings tucked, after a wing probe hit (blocks, at full size).").defineInRange("wingTuckSpan", 6.0, 0.0, 32.0);
        STAGGER_SPEED = b.comment("A charge or dive that hits a wall faster than this (blocks/tick across) staggers it.")
                .defineInRange("staggerSpeed", 0.6, 0.0, 10.0);
        STAGGER_TICKS = b.comment("How long a stagger lasts (ticks): it sinks, dazed, and takes extra damage.").defineInRange("staggerTicks", 60, 0, 1200);
        STAGGER_DROP = b.comment("How far it sinks while staggered (blocks).").defineInRange("staggerDrop", 4.0, 0.0, 32.0);
        STAGGER_MULT = b.comment("Damage it takes while staggered, as a multiple.").defineInRange("staggerDamageMultiplier", 1.5, 1.0, 10.0);
        UNSTICK_TICKS = b.comment("Ticks wedged (wanting to fly on but barely moving) before it climbs out; twice this and it slips free",
                "of the blocks for a moment, so a dragon is never trapped for good.").defineInRange("unstickTicks", 40, 1, 1200);
        BACK_OFF_AFTER = b.comment("Ticks wedged before it backs off into open air, whichever way has the most of it, or shut in every way back along its own path.")
                .defineInRange("backOffAfter", 20, 1, 1200);
        BACK_OFF_REACH = b.comment("How far it backs off at most (blocks), straight or back the way it came. 0: never, it only climbs.").defineInRange("backOffReach", 12, 0, 48);
        BACK_OFF_TRIES = b.comment("How often in a row it backs off the same corner before it climbs or slips free of it instead.")
                .defineInRange("backOffTries", 3, 0, 100);
        BACK_OFF_SPEED = b.comment("How fast it backs off (blocks/tick).").defineInRange("backOffSpeed", 0.5, 0.1, 3.0);
        b.pop();
    }

    private static int safe(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static double safeD(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static boolean safeB(ModConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    /** Tests: forces the switches for one test (null: the config's own). Not saved. */
    public static Boolean enabledOverride, breakBlocksOverride;

    public static boolean enabled() { return enabledOverride != null ? enabledOverride : safeB(ENABLED, true); }
    public static boolean breakBlocks() { return breakBlocksOverride != null ? breakBlocksOverride : safeB(BREAK_BLOCKS, false); }
    public static double hullLength() { return safeD(LENGTH, 12.5); }
    public static double hullNose() { return safeD(NOSE, 7.5); }
    public static double hullWidth() { return safeD(WIDTH, 4.6); }
    public static double hullHeight() { return safeD(HEIGHT, 3.6); }
    public static int probeRays() { return safe(PROBE_RAYS, 3); }
    public static double probeLength() { return safeD(PROBE_LENGTH, 16.0); }
    public static double climbCheck() { return safeD(CLIMB_CHECK, 8.0); }
    public static double pullUp() { return safeD(PULL_UP, 0.12); }
    public static double brake() { return safeD(BRAKE, 0.25); }
    public static double turnRate() { return safeD(TURN_RATE, 6.0); }
    public static double wingSpan() { return safeD(SPAN, 14.0); }
    public static double wingTuckSpan() { return safeD(TUCK_SPAN, 6.0); }
    public static double staggerSpeed() { return safeD(STAGGER_SPEED, 0.6); }
    public static int staggerTicks() { return safe(STAGGER_TICKS, 60); }
    public static double staggerDrop() { return safeD(STAGGER_DROP, 4.0); }
    public static double staggerDamageMultiplier() { return safeD(STAGGER_MULT, 1.5); }
    public static int unstickTicks() { return safe(UNSTICK_TICKS, 40); }
    public static int backOffAfter() { return safe(BACK_OFF_AFTER, 20); }
    public static int backOffReach() { return safe(BACK_OFF_REACH, 12); }
    public static int backOffTries() { return safe(BACK_OFF_TRIES, 3); }
    public static double backOffSpeed() { return safeD(BACK_OFF_SPEED, 0.5); }
}
