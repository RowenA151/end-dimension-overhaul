package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Onlooker's numbers (docs/19), in {@link EndOverhaulConfig}'s STARTUP spec under {@code onlooker}. Kept in their
 * own class so the big config file only gains a line.
 */
public final class OnlookerConfig {
    private OnlookerConfig() {}

    private static ModConfigSpec.IntValue CAP, DEEP_CAP, GAZE_TICKS, GAZE_RANGE, TRANSFER_TICKS, LEDGER_CAP, DEATH_RANGE, WARN_RANGE, LINGER_TICKS,
            LINGER_RANGE, STRAY_RANGE, STRAY_CLEAR, STRAY_MAX, STRAY_CHECK, BLINK_RANGE, WATCH_RANGE, HOLLOW_RANGE, KEEP_MIN, KEEP_MAX, CRUISE_MIN,
            CRUISE_MAX, SPAWN_INTERVAL, SPAWN_RANGE, SPAWN_MIN, SPAWN_MAX, WELL_DISTANCE, DEEP_GROUP_MIN, DEEP_GROUP_MAX, ENDERMAN_RANGE,
            ENDERMAN_CHECK, DESPAWN_RANGE;
    private static ModConfigSpec.DoubleValue SPILL, SPAWN_CHANCE, HEALTH, SPEED;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The Onlooker (docs/19): a great drifting eye, common in the Wastes. All of them share one sight, so a player's XP ledger",
                "can be paid into and drawn from any of them; dying in sight of one banks the whole XP bar.").push("onlooker");
        CAP = b.comment("Most Onlookers near one player (within spawnRange) outside the deep Wastes.").defineInRange("cap", 2, 0, 16);
        DEEP_CAP = b.comment("Most Onlookers near one player in the deep Wastes, where they drift in twos and threes.").defineInRange("deepCap", 4, 0, 16);
        GAZE_TICKS = b.comment("Ticks a player must hold an Onlooker's gaze (sneaking to pay in, standing to draw out) before XP moves; a glance does nothing.")
                .defineInRange("gazeTicks", 60, 1, 1200);
        GAZE_RANGE = b.comment("Blocks from an Onlooker within which a player's gaze counts.").defineInRange("gazeRange", 32, 1, 128);
        TRANSFER_TICKS = b.comment("Ticks between levels moved while the gaze is held (10: about two levels a second).").defineInRange("transferTicks", 10, 1, 200);
        LEDGER_CAP = b.comment("Most a player's ledger holds, in levels' worth of XP (kept in points, so it is exact).").defineInRange("ledgerCap", 50, 0, 1000);
        DEATH_RANGE = b.comment("Blocks from an Onlooker (with a clear line to it) within which a death banks the whole XP bar.").defineInRange("deathRange", 48, 0, 256);
        WARN_RANGE = b.comment("Blocks from the player it watches within which a hostile creature draws an Onlooker's eye (the warning).").defineInRange("warnRange", 16, 0, 64);
        LINGER_TICKS = b.comment("Ticks an Onlooker stays near the last place a player paid into it (each payment starts it again).").defineInRange("lingerTicks", 24000, 0, 2400000);
        LINGER_RANGE = b.comment("Blocks from that place a lingering Onlooker keeps within.").defineInRange("lingerRange", 32, 4, 256);
        STRAY_RANGE = b.comment("Blocks round an Onlooker within which stray XP orbs (in its view) drift up into the eye.").defineInRange("strayRange", 24, 0, 64);
        STRAY_CLEAR = b.comment("Orbs with a player this close are left alone, so farms and fights are unaffected.").defineInRange("strayPlayerClear", 8, 0, 64);
        STRAY_MAX = b.comment("Most stray XP (points) one Onlooker holds.").defineInRange("strayMax", 1395, 0, 100000);
        STRAY_CHECK = b.comment("Ticks between an Onlooker's looks for stray orbs.").defineInRange("strayCheckTicks", 10, 1, 200);
        SPILL = b.comment("Share of its stray XP an Onlooker spills when hit (it then blinks away).").defineInRange("spillShare", 0.25, 0.0, 1.0);
        BLINK_RANGE = b.comment("Blocks an Onlooker blinks away when hit.").defineInRange("blinkRange", 16, 0, 64);
        WATCH_RANGE = b.comment("Blocks within which an Onlooker watches the nearest player.").defineInRange("watchRange", 48, 4, 128);
        HOLLOW_RANGE = b.comment("Blocks within which an Onlooker shadows a Hollow, ahead of watching any player.").defineInRange("hollowRange", 64, 0, 128);
        KEEP_MIN = b.comment("Nearest an Onlooker drifts to the player or Hollow it watches.").defineInRange("keepMin", 12, 2, 64);
        KEEP_MAX = b.comment("Farthest an Onlooker lets the player or Hollow it watches get before it follows.").defineInRange("keepMax", 24, 4, 96);
        CRUISE_MIN = b.comment("Lowest height over the ground under it an Onlooker drifts at.").defineInRange("cruiseMin", 14, 2, 96);
        CRUISE_MAX = b.comment("Highest height over the ground under it an Onlooker drifts at.").defineInRange("cruiseMax", 30, 2, 128);
        SPAWN_INTERVAL = b.comment("Ticks between spawn tries near each player in the End.").defineInRange("spawnInterval", 200, 1, 24000);
        SPAWN_CHANCE = b.comment("Chance per try that an Onlooker drifts in, when there is room under the cap (0: none spawn).").defineInRange("spawnChance", 0.6, 0.0, 1.0);
        SPAWN_RANGE = b.comment("Blocks round a player within which Onlookers count toward the cap.").defineInRange("spawnRange", 128, 16, 256);
        SPAWN_MIN = b.comment("Nearest (sideways) to a player an Onlooker spawns.").defineInRange("spawnMin", 48, 8, 200);
        SPAWN_MAX = b.comment("Farthest (sideways) from a player an Onlooker spawns.").defineInRange("spawnMax", 112, 8, 240);
        WELL_DISTANCE = b.comment("Blocks from a First village's Void Well an Onlooker keeps away (it never spawns or drifts nearer).").defineInRange("wellDistance", 96, 0, 512);
        DEEP_GROUP_MIN = b.comment("Fewest Onlookers that drift in together in the deep Wastes.").defineInRange("deepGroupMin", 2, 1, 8);
        DEEP_GROUP_MAX = b.comment("Most Onlookers that drift in together in the deep Wastes.").defineInRange("deepGroupMax", 3, 1, 8);
        ENDERMAN_RANGE = b.comment("Blocks round an Onlooker within which an Enderman it sees turns and walks away (0: off).").defineInRange("endermanRange", 16, 0, 64);
        ENDERMAN_CHECK = b.comment("Ticks between an Onlooker's looks for Endermen.").defineInRange("endermanCheckTicks", 20, 1, 400);
        DESPAWN_RANGE = b.comment("A wild Onlooker (not lingering, not named) farther than this from every player fades away.").defineInRange("despawnRange", 160, 32, 512);
        HEALTH = b.comment("An Onlooker's health.").defineInRange("health", 20.0, 1.0, 1024.0);
        SPEED = b.comment("An Onlooker's cruising speed, blocks a tick (twice this when far behind what it watches).").defineInRange("flyingSpeed", 0.12, 0.005, 1.0);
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

    public static int cap() { return safe(CAP, 2); }
    public static int deepCap() { return safe(DEEP_CAP, 4); }
    public static int gazeTicks() { return safe(GAZE_TICKS, 60); }
    public static int gazeRange() { return safe(GAZE_RANGE, 32); }
    public static int transferTicks() { return safe(TRANSFER_TICKS, 10); }
    public static int ledgerCapLevels() { return safe(LEDGER_CAP, 50); }
    public static int deathRange() { return safe(DEATH_RANGE, 48); }
    public static int warnRange() { return safe(WARN_RANGE, 16); }
    public static int lingerTicks() { return safe(LINGER_TICKS, 24000); }
    public static int lingerRange() { return safe(LINGER_RANGE, 32); }
    public static int strayRange() { return safe(STRAY_RANGE, 24); }
    public static int strayPlayerClear() { return safe(STRAY_CLEAR, 8); }
    public static int strayMax() { return safe(STRAY_MAX, 1395); }
    public static int strayCheckTicks() { return safe(STRAY_CHECK, 10); }
    public static double spillShare() { return safeD(SPILL, 0.25); }
    public static int blinkRange() { return safe(BLINK_RANGE, 16); }
    public static int watchRange() { return safe(WATCH_RANGE, 48); }
    public static int hollowRange() { return safe(HOLLOW_RANGE, 64); }
    public static int keepMin() { return safe(KEEP_MIN, 12); }
    public static int keepMax() { return Math.max(keepMin() + 2, safe(KEEP_MAX, 24)); }
    public static int cruiseMin() { return safe(CRUISE_MIN, 14); }
    public static int cruiseMax() { return Math.max(cruiseMin(), safe(CRUISE_MAX, 30)); }
    public static int spawnInterval() { return safe(SPAWN_INTERVAL, 200); }
    public static double spawnChance() { return safeD(SPAWN_CHANCE, 0.6); }
    public static int spawnRange() { return safe(SPAWN_RANGE, 128); }
    public static int spawnMin() { return safe(SPAWN_MIN, 48); }
    public static int spawnMax() { return Math.max(spawnMin(), safe(SPAWN_MAX, 112)); }
    public static int wellDistance() { return safe(WELL_DISTANCE, 96); }
    public static int deepGroupMin() { return safe(DEEP_GROUP_MIN, 2); }
    public static int deepGroupMax() { return Math.max(deepGroupMin(), safe(DEEP_GROUP_MAX, 3)); }
    public static int endermanRange() { return safe(ENDERMAN_RANGE, 16); }
    public static int endermanCheckTicks() { return safe(ENDERMAN_CHECK, 20); }
    public static int despawnRange() { return safe(DESPAWN_RANGE, 160); }
    public static double health() { return safeD(HEALTH, 20.0); }
    public static double flyingSpeed() { return safeD(SPEED, 0.12); }
}
