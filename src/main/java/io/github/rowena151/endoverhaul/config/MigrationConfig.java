package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.migration.MigrationMap;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The skyfish's migration routes (docs/22, {@code migration/}), in {@link EndOverhaulConfig}'s STARTUP spec under {@code migration}. */
public final class MigrationConfig {
    private MigrationConfig() {}

    /** One kind of route: how its schools travel and how it carries a glider. */
    public static final class Lane {
        private ModConfigSpec.IntValue schools, countMin, countMax, radius;
        private ModConfigSpec.DoubleValue pace, push, pushMax;
        private final int[] d;
        private final double[] f;

        private Lane(int[] d, double... f) {
            this.d = d;
            this.f = f;
        }

        private void define(ModConfigSpec.Builder b) {
            schools = b.comment("Schools spread evenly along it (a flyway: along each stretch between two waypoints; 0: none, the current stays).").defineInRange("schools", d[0], 0, 32);
            countMin = b.comment("Fewest fish in a migrating school.").defineInRange("schoolMin", d[1], 1, 64);
            countMax = b.comment("Most fish in a migrating school.").defineInRange("schoolMax", d[2], 1, 64);
            radius = b.comment("Blocks from its middle within which its current carries a glider (0: none). This and the two below move the player, so each player's own config file sets theirs.").defineInRange("currentRadius", d[3], 0, 32);
            pace = b.comment("Blocks a tick its schools travel at, about.").defineInRange("pace", f[0], 0.01, 2.0);
            push = b.comment("The current: blocks a tick of speed gained each tick along it.").defineInRange("currentPush", f[1], 0.0, 1.0);
            pushMax = b.comment("The speed (blocks a tick) past which the current no longer pushes.").defineInRange("currentMax", f[2], 0.0, 4.0);
        }

        public int schools() { return safe(schools, d[0]); }
        public int countMin() { return safe(countMin, d[1]); }
        public int countMax() { return Math.max(countMin(), safe(countMax, d[2])); }
        public int radius() { return safe(radius, d[3]); }
        public double pace() { return safeD(pace, f[0]); }
        public double push() { return safeD(push, f[1]); }
        public double pushMax() { return safeD(pushMax, f[2]); }
    }

    // schools, countMin, countMax, radius; pace, push, pushMax
    private static final Lane FLYWAY = new Lane(new int[] {5, 18, 27, 9}, 0.4, 0.04, 1.0), ROUND = new Lane(new int[] {1, 9, 14, 7}, 0.15, 0.03, 0.75),
            CLIMB = new Lane(new int[] {1, 9, 13, 8}, 0.3, 0.06, 1.0), UNDERTOW = new Lane(new int[] {1, 12, 18, 9}, 0.2, 0.25, 0.5);
    private static final MigrationMap.Params D = MigrationMap.Params.DEFAULT;
    private static ModConfigSpec.BooleanValue ON;
    private static ModConfigSpec.IntValue CELL, HEIGHT, BEND, DIP, ROUND_CELL, ROUND_MIN, ROUND_MAX, CLIMBS, CLIMB_WIDE, UNDER_CELL, UNDER_MIN, UNDER_MAX, UNDER_LOW, UNDER_HIGH, UNDER_HANG, DEEP_TOP, WAKE, VIEW, PUFFS, SPAWN_MIN, SPAWN_MAX, REGROUP, AWARD;
    private static ModConfigSpec.DoubleValue ROUND_CHANCE, UNDER_CHANCE, EASE, CATCH, CATCH_PUSH, UNDER_PULL, LIFT, PULL, STEEP, ACROSS, BLOWS, SHOWN;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Migration routes of the skyfish (docs/22), fixed by the world's seed: the Skyrays' flyways, long one-way lines across the whole sky,",
                "the Moonfish's rounds, short loops among the Shoals islets, the Skylances' climbs, loops from an islet up to a flyway, and in the deep",
                "void the Gloamfish's undertows. A current runs along each and carries a gliding player; an undertow also catches one who falls.").push("migration");
        ON = b.comment("Whether there are any (off: every school keeps to its own patch of air).").define("enabled", true);
        CELL = b.comment("The sky is cut into squares this many blocks wide; one flyway crosses each east-west and one north-south, and they meet at a waypoint in it.").defineInRange("flywayCell", D.flywayCell(), 1536, 16384);
        HEIGHT = b.comment("Height (y) of a flyway at its waypoints; between them it dips toward the islets.").defineInRange("flywayY", D.flywayY(), 330, 428);
        BEND = b.comment("Most blocks a flyway swings aside between two waypoints.").defineInRange("flywayBend", D.flywayBend(), 0, 400);
        DIP = b.comment("Most blocks a flyway dips toward the islets between two waypoints.").defineInRange("flywayDip", D.flywayDip(), 0, 90);
        ROUND_CELL = b.comment("Squares this many blocks wide hold at most one Moonfish round.").defineInRange("roundCell", D.roundCell(), 384, 8192);
        ROUND_CHANCE = b.comment("Chance that such a square with islets in it has a round (0: none).").defineInRange("roundChance", D.roundChance(), 0.0, 1.0);
        ROUND_MIN = b.comment("Smallest radius of a round.").defineInRange("roundRadiusMin", D.roundMin(), 32, 150);
        ROUND_MAX = b.comment("Largest radius of a round.").defineInRange("roundRadiusMax", D.roundMax(), 32, 150);
        CLIMBS = b.comment("Most Skylance climbs that join each stretch of a flyway (0: none).").defineInRange("climbs", D.climbs(), 0, MigrationMap.SLOTS);
        CLIMB_WIDE = b.comment("Farthest a climb's islet may be from the flyway.").defineInRange("climbWidth", D.climbWide(), 110, 480);
        UNDER_CELL = b.comment("Squares this many blocks wide hold at most one Gloamfish undertow.").defineInRange("undertowCell", D.undertowCell(), 256, 8192);
        UNDER_CHANCE = b.comment("Chance that such a square with an open shoal in it has an undertow (0: none).").defineInRange("undertowChance", D.undertowChance(), 0.0, 1.0);
        UNDER_MIN = b.comment("Smallest radius of an undertow.").defineInRange("undertowRadiusMin", D.undertowMin(), 40, 160);
        UNDER_MAX = b.comment("Largest radius of an undertow.").defineInRange("undertowRadiusMax", D.undertowMax(), 40, 160);
        UNDER_LOW = b.comment("Height (y) at which an undertow runs away from its shoal.").defineInRange("undertowLow", D.undertowLow(), -52, 0);
        UNDER_HIGH = b.comment("Highest an undertow may rise to pass over a shoal.").defineInRange("undertowHigh", D.undertowHigh(), 0, 100);
        UNDER_HANG = b.comment("Blocks an undertow keeps clear under a shoal, for the vines and drips there.").defineInRange("undertowUnderShoals", 8, 0, 32);
        CATCH = b.comment("The fall (blocks a tick) from which an undertow takes hold of a player; a jump lands at about 0.45. The player's own config file.").defineInRange("catchFall", 0.65, 0.0, 4.0);
        CATCH_PUSH = b.comment("Share of a hard fall an undertow stops each tick. The player's own config file.").defineInRange("catchPush", 0.35, 0.0, 1.0);
        UNDER_PULL = b.comment("How strongly an undertow draws a player to its middle. The player's own config file.").defineInRange("undertowPull", 0.08, 0.0, 0.5);
        DEEP_TOP = b.comment("Players under this height (y) see the undertows and meet their Gloamfish.").defineInRange("deepBelow", 40, -56, 256);
        WAKE = b.comment("Blocks under an undertow's middle within which a falling player is let down gently. The player's own config file; the server's spares the fall.").defineInRange("wakeDepth", 26, 0, 96);
        EASE = b.comment("The fall (blocks a tick) a player is slowed to there, and among Gloamfish. The player's own config file.").defineInRange("easedFall", 0.22, 0.05, 4.0);
        VIEW = b.comment("Blocks from which a player looking through a First-sight spyglass sees a route's current.").defineInRange("viewDistance", 176, 32, 512);
        PUFFS = b.comment("Client: blocks within which the bare eye sees a small puff of wind now and then where a current runs (0: none).").defineInRange("puffRange", 22, 0, 64);
        BLOWS = b.comment("Client: the share of the 9-block pieces of a current that have a puff of wind at any one time.").defineInRange("puffShare", 0.4, 0.0, 1.0);
        SPAWN_MIN = b.comment("A migrating school never appears nearer to a player than this.").defineInRange("appearMin", 48, 0, 128);
        SPAWN_MAX = b.comment("Farthest from a player a migrating school is brought into the world.").defineInRange("appearMax", 128, 32, 240);
        REGROUP = b.comment("Ticks before a school that was mostly killed comes by again.").defineInRange("regroupTicks", 12000, 0, 1000000);
        AWARD = b.comment("Blocks a player must be carried along a flyway for the advancement.").defineInRange("advancementBlocks", 1000, 1, 100000);
        LIFT = b.comment("The current: most blocks a tick of climb it gives each tick to hold a glider at its height. The player's own config file.").defineInRange("currentLift", 0.08, 0.0, 1.0);
        PULL = b.comment("The current: how strongly it draws a glider to its middle, share of the way each tick. The player's own config file.").defineInRange("currentPull", 0.006, 0.0, 0.2);
        ACROSS = b.comment("Looking farther aside from the current than this (degrees), a glider is let go. The player's own config file.").defineInRange("letGoTurn", 60.0, 5.0, 180.0);
        STEEP = b.comment("Looking up or down more steeply than this (degrees) or against the current, a glider is let go. The player's own config file.").defineInRange("letGoPitch", 35.0, 0.0, 90.0);
        SHOWN = b.comment("Client: how strongly the current's pale streaks and puffs show (0: not drawn).").defineInRange("streaks", 0.55, 0.0, 1.0);
        b.comment("The Skyrays' flyways.").push("flyway");
        FLYWAY.define(b);
        b.pop().comment("The Moonfish's rounds.").push("round");
        ROUND.define(b);
        b.pop().comment("The Skylances' climbs.").push("climb");
        CLIMB.define(b);
        b.pop().comment("The Gloamfish's undertows. These carry a player who isn't gliding too.").push("undertow");
        UNDERTOW.define(b);
        b.pop(2);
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

    public static boolean on() {
        try {
            return ON == null || ON.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    public static Lane lane(MigrationMap.Kind k) {
        return switch (k) {
            case FLYWAY -> FLYWAY;
            case ROUND -> ROUND;
            case CLIMB -> CLIMB;
            case UNDERTOW -> UNDERTOW;
        };
    }

    /** The numbers the routes are made from, {@code top} the highest a fish may go. */
    public static MigrationMap.Params params(int top) {
        int lo = safe(ROUND_MIN, D.roundMin()), under = safe(UNDER_MIN, D.undertowMin());
        return new MigrationMap.Params(safe(CELL, D.flywayCell()), Math.min(top - 16, safe(HEIGHT, D.flywayY())), safe(BEND, D.flywayBend()), safe(DIP, D.flywayDip()), safe(ROUND_CELL, D.roundCell()),
                safeD(ROUND_CHANCE, D.roundChance()), lo, Math.max(lo, safe(ROUND_MAX, D.roundMax())), safe(CLIMBS, D.climbs()), safe(CLIMB_WIDE, D.climbWide()),
                safe(UNDER_CELL, D.undertowCell()), safeD(UNDER_CHANCE, D.undertowChance()), under, Math.max(under, safe(UNDER_MAX, D.undertowMax())), safe(UNDER_LOW, D.undertowLow()), safe(UNDER_HIGH, D.undertowHigh()), SkyConfig.biomeBottom(), top, SkySpawnConfig.perchClear());
    }

    public static int deepBelow() { return safe(DEEP_TOP, 40); }
    public static int undertowUnderShoals() { return safe(UNDER_HANG, 8); }
    public static double catchFall() { return safeD(CATCH, 0.65); }
    public static double catchPush() { return safeD(CATCH_PUSH, 0.35); }
    public static double undertowPull() { return safeD(UNDER_PULL, 0.08); }
    public static int wakeDepth() { return safe(WAKE, 26); }
    public static double easedFall() { return safeD(EASE, 0.22); }
    public static int puffRange() { return safe(PUFFS, 22); }
    public static int view() { return safe(VIEW, 176); }
    public static int appearMin() { return safe(SPAWN_MIN, 48); }
    public static int appearMax() { return safe(SPAWN_MAX, 128); }
    public static int regroupTicks() { return safe(REGROUP, 12000); }
    public static int advancementBlocks() { return safe(AWARD, 1000); }
    public static double lift() { return safeD(LIFT, 0.08); }
    public static double pull() { return safeD(PULL, 0.006); }
    public static double letGoTurn() { return safeD(ACROSS, 60.0); }
    public static double puffShare() { return safeD(BLOWS, 0.4); }
    public static double letGoPitch() { return safeD(STEEP, 35.0); }
    public static double streaks() { return safeD(SHOWN, 0.55); }
}
