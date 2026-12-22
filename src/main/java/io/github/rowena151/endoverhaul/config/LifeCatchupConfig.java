package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Life catch-up (Rowen, 2026-12-21: "make sure that it's not lazy and that the life works"): already generated land
 * follows the live life value when it changes (a dragon slain or resummoned, a Heart set down or taken, a clutch lost, a
 * domain coming back). In {@link EndOverhaulConfig}'s STARTUP spec under {@code lifeCatchup}; kept in its own class so
 * the big config file only gains a line. See {@link io.github.rowena151.endoverhaul.life.LifeCatchup}.
 */
public final class LifeCatchupConfig {
    private LifeCatchupConfig() {}

    private static ModConfigSpec.BooleanValue ENABLED, MOSS_EVERYWHERE, GROVE_REVIVE, PARTICLES;
    private static ModConfigSpec.IntValue BUDGET_MICROS, BLOCKS_PER_TICK, READS_PER_TICK, CHECKS_PER_TICK, SWEEP_PER_TICK, SPOT_RECHECK, PARTICLE_COUNT;
    private static ModConfigSpec.DoubleValue DIE_MINUTES, REVIVE_MINUTES, NEW_MINUTES, REVIVE_LIFE, PARTICLE_CHANCE, PARTICLE_RANGE, STRENGTH_STEP, FRONT_SPEED, FRONT_SPAN;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Life catch-up: when the life over already generated land changes (a dragon slain or back, a Dragon Heart set down or",
                "taken, a Wyrm Clutch lost, a Heart Hollow's Heart taken), the loaded chunks there slowly change to match: moss greys or",
                "greens, fen pools dry or fill, Grove chorus withers or recovers, coral bleaches or wakes, deep moss and spouts go quiet",
                "or wake, Breathblooms re-read their domain. Each chunk remembers the life it shows (saved with the chunk); a chunk that",
                "shows another life is worked through a few columns at a time, spread over the chunk, within a small per-tick budget.",
                "Server thread only; unloaded chunks are never loaded or touched. Newly generated chunks take the life of the moment at",
                "once (world gen decorates for the dragons alive).").push("lifeCatchup");
        ENABLED = b.comment("Whether generated land follows the live life at all (off: only random ticks change it, as before).").define("enabled", true);
        BUDGET_MICROS = b.comment("Most server time a tick spends on catch-up, microseconds (checks and conversions together).")
                .defineInRange("budgetMicros", 500, 10, 50000);
        BLOCKS_PER_TICK = b.comment("Most blocks changed a tick (a whole chorus plant or tear pool counts every block it changes).")
                .defineInRange("blocksPerTick", 64, 1, 4096);
        READS_PER_TICK = b.comment("Most blocks looked at a tick while converting (only chunk sections whose palette holds a block that",
                "follows life are read at all).").defineInRange("readsPerTick", 8192, 16, 262144);
        CHECKS_PER_TICK = b.comment("Most chunks a tick whose life is sampled (9 points) to see whether they still match it.")
                .defineInRange("checksPerTick", 8, 1, 1024);
        SWEEP_PER_TICK = b.comment("Loaded chunks a tick whose life key (the domains round them and the life-spot epoch) is compared with the one they",
                "were last checked at; a changed key queues a life check.").defineInRange("sweepPerTick", 32, 1, 4096);
        SPOT_RECHECK = b.comment("Ticks after which a loaded chunk is checked again even with no event (Heart Hollows and other life spots that",
                "fade with time).").defineInRange("spotRecheckTicks", 2400, 20, 1728000);
        STRENGTH_STEP = b.comment("A fading domain's strength is followed in steps of this size (smaller: more checks while it fades).")
                .defineInRange("strengthStep", 0.0625, 0.001, 1.0);
        DIE_MINUTES = b.comment("Minutes for a whole loaded chunk to die (alive to quiet) once the front reaches it.")
                .defineInRange("dieMinutes", 1.5, 0.0, 600.0);
        REVIVE_MINUTES = b.comment("Minutes for a whole loaded chunk to come back to life once the front reaches it.").defineInRange("reviveMinutes", 2.0, 0.0, 600.0);
        FRONT_SPEED = b.comment("Blocks a second a change of life crosses the land at: out from the Eyrie (or a placed Heart) when life comes back, in",
                "toward it when life goes. 0: no front, every loaded chunk changes at once, scattered.").defineInRange("frontSpeed", 0.6, 0.0, 64.0);
        FRONT_SPAN = b.comment("Blocks between one front and the next in a wide domain (at frontSpeed this is the longest a loaded chunk waits).")
                .defineInRange("frontSpan", 160.0, 16.0, 4096.0);
        NEW_MINUTES = b.comment("Minutes for a newly generated chunk to take the life of the moment (0: as fast as the budget allows, so it is",
                "done before it is seen).").defineInRange("newChunkMinutes", 0.0, 0.0, 600.0);
        MOSS_EVERYWHERE = b.comment("Whether Breath Moss outside a Breath Fen (Groves, clutches, domain floors) greys to Ashen Moss with no life and",
                "greens again with life, as the fen's does (it does not crumble or gather ash outside a fen). End only.").define("mossGreysEverywhere", true);
        GROVE_REVIVE = b.comment("Whether a Chorus Grove's Unstable chorus, litter and sprouts turn plain again where life comes back (reviveLife).")
                .define("groveRevives", true);
        REVIVE_LIFE = b.comment("Live life at or above which a Grove's withered chorus turns plain again (keep it above chorusGrove.witherLife).")
                .defineInRange("groveReviveLife", 0.3, 0.0, 1.0);
        PARTICLES = b.comment("Whether a block that changes under open air gives off a wisp (flakes of ash dying, violet motes reviving).").define("particles", true);
        PARTICLE_CHANCE = b.comment("Chance a converted block gives off its wisp.").defineInRange("particleChance", 0.6, 0.0, 1.0);
        PARTICLE_COUNT = b.comment("Particles in one wisp.").defineInRange("particleCount", 3, 0, 32);
        PARTICLE_RANGE = b.comment("Blocks from which a player sees the wisps.").defineInRange("particleRange", 80.0, 0.0, 256.0);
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

    public static boolean enabled() { return safeB(ENABLED, true); }
    public static int budgetMicros() { return safe(BUDGET_MICROS, 500); }
    public static int blocksPerTick() { return safe(BLOCKS_PER_TICK, 64); }
    public static int readsPerTick() { return safe(READS_PER_TICK, 8192); }
    public static int checksPerTick() { return safe(CHECKS_PER_TICK, 8); }
    public static int sweepPerTick() { return safe(SWEEP_PER_TICK, 32); }
    public static int spotRecheckTicks() { return safe(SPOT_RECHECK, 2400); }
    public static double strengthStep() { return safeD(STRENGTH_STEP, 0.0625); }
    public static double dieMinutes() { return safeD(DIE_MINUTES, 1.5); }
    public static double reviveMinutes() { return safeD(REVIVE_MINUTES, 2.0); }
    public static double newChunkMinutes() { return safeD(NEW_MINUTES, 0.0); }
    public static boolean mossGreysEverywhere() { return safeB(MOSS_EVERYWHERE, true); }
    public static boolean groveRevives() { return safeB(GROVE_REVIVE, true); }
    public static double groveReviveLife() { return safeD(REVIVE_LIFE, 0.3); }
    public static boolean particles() { return safeB(PARTICLES, true); }
    public static double particleChance() { return safeD(PARTICLE_CHANCE, 0.6); }
    public static double particleRange() { return safeD(PARTICLE_RANGE, 80); }
    public static double frontSpeed() { return safeD(FRONT_SPEED, 0.6); }
    public static double frontSpan() { return safeD(FRONT_SPAN, 160); }
    public static int particleCount() { return safe(PARTICLE_COUNT, 3); }
}
