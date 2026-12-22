package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The gravity set (change plan 2026-12-20, Inverted Shelf "sent all the way"), in {@link EndOverhaulConfig}'s STARTUP spec
 * under {@code gravity}: Upfall flip fields (each Upfall Cluster holds its own field; the biome never flips anything), the
 * held Gravity Crystal, and turned Lift Pads. Kept in their own class so the big config file only gains a line.
 */
public final class GravityConfig {
    private GravityConfig() {}

    private static ModConfigSpec.DoubleValue PRISM_R, PRISM_D, NATURAL_R, NATURAL_D, PLACED_R, PLACED_D, FLIP_FALL_CAP, RIPEN, QUIET_SCALE;
    private static ModConfigSpec.IntValue EASE, ROLL, BREAK_SLOW, LEAVE_SLOW, CHECK, SHARD_MIN, SHARD_MAX, HARVEST_MIN, HARVEST_MAX,
            CRYSTAL_CEILING, CRYSTAL_LEVELS, CRYSTAL_DRAIN, CRYSTAL_SLOW, CRYSTAL_COOLDOWN;
    private static ModConfigSpec.BooleanValue PLACED_ANYWHERE, TURN_COSTS;
    private static ModConfigSpec.IntValue FED_MAX, GRAZE_TICKS, DRY_OUT, EDGE_SEARCH;
    private static ModConfigSpec.DoubleValue GRAZE_REACH, FED_LEAP, LAND_LEAP, LAND_FORWARD, GLIDE_BLOCKS, GLIDE_RATIO, GLIDE_SPEED, PLAIN_RATIO, DIVE_SPEED, CREEP;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The gravity set: Upfall Clusters hanging from a ceiling flip gravity in a field under them (players, their mounts and what they",
                "ride; never mobs, never Void Drifters). The biome never flips anything. The held Gravity Crystal flips you for XP; Upfall Shards",
                "turn Lift Pads to face any way.").push("gravity");
        PRISM_R = b.comment("Field radius under a grown Upfall Cluster at the tip of an Upfall Crystal prism (a chandelier), blocks.").defineInRange("prismFieldRadius", 12.0, 0.0, 64.0);
        PRISM_D = b.comment("Field depth under a grown chandelier cluster, blocks.").defineInRange("prismFieldDepth", 24.0, 0.0, 96.0);
        NATURAL_R = b.comment("Field radius under any other grown Upfall Cluster, blocks.").defineInRange("clusterFieldRadius", 5.0, 0.0, 64.0);
        NATURAL_D = b.comment("Field depth under any other grown Upfall Cluster, blocks.").defineInRange("clusterFieldDepth", 10.0, 0.0, 96.0);
        PLACED_R = b.comment("Field radius under a placed Upfall Cluster (a home field), blocks.").defineInRange("placedFieldRadius", 3.0, 0.0, 64.0);
        PLACED_D = b.comment("Field depth under a placed Upfall Cluster, blocks.").defineInRange("placedFieldDepth", 6.0, 0.0, 96.0);
        PLACED_ANYWHERE = b.comment("Whether a placed Upfall Cluster's field works outside the End (grown ones work only in the End).").define("placedWorksAnywhere", true);
        QUIET_SCALE = b.comment("Share of a grown cluster's field size where no dragon gives life (quiet).").defineInRange("quietFieldScale", 0.66, 0.0, 1.0);
        EASE = b.comment("Ticks gravity takes to turn over at a field's edge (no snap).").defineInRange("easeTicks", 8, 1, 200);
        ROLL = b.comment("Ticks the camera takes to roll over when your gravity flips (client).").defineInRange("cameraRollTicks", 6, 1, 200);
        CHECK = b.comment("Ticks between field checks for each player and ridden mount.").defineInRange("checkTicks", 5, 1, 100);
        BREAK_SLOW = b.comment("Ticks of Slow Falling given to everything in a field when the cluster holding it breaks.").defineInRange("breakSlowFallTicks", 160, 0, 6000);
        LEAVE_SLOW = b.comment("Ticks of Slow Falling given when you leave a field (off a spire tip, or jumping out past its edge).").defineInRange("leaveSlowFallTicks", 40, 0, 6000);
        FLIP_FALL_CAP = b.comment("Most fall distance counted while gravity is flipped, blocks (a slip upward never kills).").defineInRange("flipFallCap", 6.0, 0.0, 256.0);
        SHARD_MIN = b.comment("Fewest Upfall Shards a mined cluster drops (Fortune adds one a level; Silk Touch keeps the cluster).").defineInRange("shardDropMin", 2, 0, 64);
        SHARD_MAX = b.comment("Most Upfall Shards a mined cluster drops before Fortune.").defineInRange("shardDropMax", 4, 0, 64);
        RIPEN = b.comment("Chance per random tick that an Upfall Cluster in a working field grows fresh shards (it glows brighter; use it to pick them).")
                .defineInRange("ripenChance", 0.05, 0.0, 1.0);
        HARVEST_MIN = b.comment("Fewest Upfall Shards picked from a ripe cluster.").defineInRange("harvestMin", 1, 0, 64);
        HARVEST_MAX = b.comment("Most Upfall Shards picked from a ripe cluster.").defineInRange("harvestMax", 2, 0, 64);
        CRYSTAL_CEILING = b.comment("The held Gravity Crystal flips you only with a ceiling within this many blocks above.").defineInRange("crystalCeiling", 24, 1, 256);
        CRYSTAL_LEVELS = b.comment("Levels the Gravity Crystal takes to flip you.").defineInRange("crystalLevels", 1, 0, 100);
        CRYSTAL_DRAIN = b.comment("Ticks between the XP points a flipped Gravity Crystal keeps taking (0: none).").defineInRange("crystalDrainTicks", 40, 0, 72000);
        CRYSTAL_SLOW = b.comment("Ticks of Slow Falling when the Gravity Crystal lets you go (used again, or out of XP).").defineInRange("crystalSlowFallTicks", 60, 0, 6000);
        CRYSTAL_COOLDOWN = b.comment("Ticks before the Gravity Crystal can be used again.").defineInRange("crystalCooldown", 20, 0, 1200);
        TURN_COSTS = b.comment("Whether turning a Lift Pad with an Upfall Shard uses the shard up.").define("turnUsesShard", true);
        FED_MAX = b.comment("Fed pips a Void Drifter holds (Driftberries or Tendril Pods hand-fed, or grazed off ripe Driftvine); its core sparkles as it fills.")
                .defineInRange("drifterMaxFed", 3, 0, 16);
        GRAZE_TICKS = b.comment("Least ticks between two Driftvine berries a Void Drifter grazes.").defineInRange("drifterGrazeTicks", 200, 1, 72000);
        GRAZE_REACH = b.comment("Blocks round a Void Drifter's body within which it grazes ripe Driftvine.").defineInRange("drifterGrazeReach", 2.0, 0.0, 16.0);
        FED_LEAP = b.comment("A full-charge breach that spends a Fed pip launches this much harder (1.1 is about 25 blocks higher), and glides at its top.")
                .defineInRange("drifterFedLeapScale", 1.1, 1.0, 3.0);
        LAND_LEAP = b.comment("Upward speed of a fed Drifter's leap off dry ground (spends a pip; 1.3 clears about 21 blocks at leapGravity 0.04).")
                .defineInRange("drifterLandLeapPower", 1.3, 0.0, 6.0);
        LAND_FORWARD = b.comment("Forward speed of a fed Drifter's leap off dry ground.").defineInRange("drifterLandLeapForward", 0.6, 0.0, 3.0);
        GLIDE_BLOCKS = b.comment("Blocks of flatter glide after the top of a pip leap, before it sinks at drifterPlainGlideRatio like any other fall.").defineInRange("drifterGlideBlocks", 40.0, 0.0, 400.0);
        GLIDE_RATIO = b.comment("Blocks forward per block down in the flatter glide of a pip leap.").defineInRange("drifterGlideRatio", 4.0, 1.0, 20.0);
        GLIDE_SPEED = b.comment("Forward speed a level glide settles to, blocks a tick (one that was going faster keeps its speed, up to its own top speed).").defineInRange("drifterGlideSpeed", 0.5, 0.05, 3.0);
        PLAIN_RATIO = b.comment("Every fall of a Void Drifter is a small glide, steered like an elytra (look down to dive, up to hold it): blocks forward per block down when level.")
                .defineInRange("drifterPlainGlideRatio", 2.0, 1.0, 20.0);
        DIVE_SPEED = b.comment("How many times its level speed a gliding Drifter reaches in a full dive.").defineInRange("drifterGlideDiveSpeed", 1.8, 1.0, 4.0);
        CREEP = b.comment("Speed a Drifter creeps over blocks at, blocks a tick (0.04 is 0.8 blocks a second; 0: it lies where it is).").defineInRange("drifterCreepSpeed", 0.04, 0.0, 1.0);
        EDGE_SEARCH = b.comment("Blocks round a Drifter left on blocks that it looks for an edge to creep off.").defineInRange("drifterEdgeSearch", 32, 0, 64);
        DRY_OUT = b.comment("Ticks a Drifter left on blocks with no rider lasts before it starts to dry out.").defineInRange("drifterDryOutTicks", 1200, 0, 72000);
        b.pop();
    }

    public static double prismFieldRadius() { return d(PRISM_R, 12.0); }
    public static double prismFieldDepth() { return d(PRISM_D, 24.0); }
    public static double clusterFieldRadius() { return d(NATURAL_R, 5.0); }
    public static double clusterFieldDepth() { return d(NATURAL_D, 10.0); }
    public static double placedFieldRadius() { return d(PLACED_R, 3.0); }
    public static double placedFieldDepth() { return d(PLACED_D, 6.0); }
    public static boolean placedWorksAnywhere() { return bool(PLACED_ANYWHERE, true); }
    public static double quietFieldScale() { return d(QUIET_SCALE, 0.66); }
    public static int easeTicks() { return i(EASE, 8); }
    public static int cameraRollTicks() { return i(ROLL, 6); }
    public static int checkTicks() { return i(CHECK, 5); }
    public static int breakSlowFallTicks() { return i(BREAK_SLOW, 160); }
    public static int leaveSlowFallTicks() { return i(LEAVE_SLOW, 40); }
    public static double flipFallCap() { return d(FLIP_FALL_CAP, 6.0); }
    public static int shardDropMin() { return i(SHARD_MIN, 2); }
    public static int shardDropMax() { return Math.max(shardDropMin(), i(SHARD_MAX, 4)); }
    public static double ripenChance() { return d(RIPEN, 0.05); }
    public static int harvestMin() { return i(HARVEST_MIN, 1); }
    public static int harvestMax() { return Math.max(harvestMin(), i(HARVEST_MAX, 2)); }
    public static int crystalCeiling() { return i(CRYSTAL_CEILING, 24); }
    public static int crystalLevels() { return i(CRYSTAL_LEVELS, 1); }
    public static int crystalDrainTicks() { return i(CRYSTAL_DRAIN, 40); }
    public static int crystalSlowFallTicks() { return i(CRYSTAL_SLOW, 60); }
    public static int crystalCooldown() { return i(CRYSTAL_COOLDOWN, 20); }
    public static boolean turnUsesShard() { return bool(TURN_COSTS, true); }

    public static int drifterMaxFed() { return i(FED_MAX, 3); }
    public static int drifterGrazeTicks() { return i(GRAZE_TICKS, 200); }
    public static double drifterGrazeReach() { return d(GRAZE_REACH, 2.0); }
    public static double drifterFedLeapScale() { return d(FED_LEAP, 1.1); }
    public static double drifterLandLeapPower() { return d(LAND_LEAP, 1.3); }
    public static double drifterLandLeapForward() { return d(LAND_FORWARD, 0.6); }
    public static double drifterGlideBlocks() { return d(GLIDE_BLOCKS, 40.0); }
    public static double drifterGlideRatio() { return d(GLIDE_RATIO, 4.0); }
    public static double drifterGlideSpeed() { return d(GLIDE_SPEED, 0.5); }
    public static double drifterPlainGlideRatio() { return d(PLAIN_RATIO, 2.0); }
    public static double drifterGlideDiveSpeed() { return d(DIVE_SPEED, 1.8); }
    public static double drifterCreepSpeed() { return d(CREEP, 0.04); }
    public static int drifterEdgeSearch() { return i(EDGE_SEARCH, 32); }
    public static int drifterDryOutTicks() { return i(DRY_OUT, 1200); }

    /** The widest any field reaches from its cluster (the POI search radius). */
    public static int maxReach() {
        double r = Math.max(prismFieldRadius(), Math.max(clusterFieldRadius(), placedFieldRadius()));
        double dd = Math.max(prismFieldDepth(), Math.max(clusterFieldDepth(), placedFieldDepth()));
        return (int) Math.ceil(Math.sqrt(r * r + dd * dd)) + 1;
    }

    private static double d(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static int i(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static boolean bool(ModConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }
}
