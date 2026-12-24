package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.terrain.Rubble;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The open biomes' land forms (Dec 22): the floating islets, the wind-worn stacks, the
 * Ribbons' curled edges, the First Margin's cairns, the Obsidian Wastes' shard fans and cracks, and the Crystal
 * Shelf's crystal clusters. In {@link EndOverhaulConfig}'s STARTUP spec under {@code openLand} (world gen reads it); kept
 * in its own class so the big config file only gains a line.
 */
public final class OpenLandConfig {
    private OpenLandConfig() {}

    private static ModConfigSpec.DoubleValue RING_VOLUME, ISLET_MIN, ISLET_MAX, ISLET_SHARD, ISLET_ROOT, ISLET_ROOT_DEPTH, ISLET_SWARM, ISLET_PEBBLE, ISLET_LONG, ISLET_TIP,
            FAN_LEAN, CRACK_COVER, CRACK_WIDTH, CRACK_GLOW, CLUSTER_LEAN, STACK_COVER, STACK_BEDS, STACK_SCOUR, RIDGE_COVER, RIDGE_CHANCE, RIDGE_MIN, RIDGE_MAX,
            FIN_EYES, RELIEF, RELIEF_SCALE, RELIEF_RADIUS, RELIEF_FROM, RELIEF_OVER, ROLL, ROLL_SCALE, SHORE, SHORE_SCALE, SHORE_RADIUS, SHORE_INLAND, DRIFT_LITTER, ISLET_COVER, ISLET_DENSE, ISLET_LONE, ISLET_LENGTH, CHORUS_COVER, CHORUS_LONE, RIBBON_SCUTTERS, CURL_H, CURL_COVER, TRACK_W, TRACK_COVER, CAIRN, CAIRN_FALLEN, CAIRN_LIT, GUST_DUST, GUST_SPEED, GUST_VOLUME, GUST_WASTES, GUST_OBSIDIAN, GUST_MARGIN, GUST_FRONT, GUST_BED, STACK_FIELD, STACK_LONE,
            LIFT_PUSH, LIFT_CLIMB, LIFT_REACH, LIFT_CARRY, LIFT_CARRY_PUSH, FIN, SPLIT, SPLIT_MIN, SPLIT_MAX, SPLIT_GAP, SPLIT_GLOW, SPLIT_HOARD, TRAIL, CAIRN_GREAT, PULSE_SPEED, THICKET_COVER, THICKET_LONE, THICKET_DENSITY;
    private static ModConfigSpec.IntValue ISLET_MANY, ISLET_SCALE, ISLET_LOW, ISLET_HIGH, ISLET_STRAY, RING, RING_GAP, TRAIL_MOST, FAN_MIN_H, FAN_MAX_H, FAN_MIN, FAN_MAX, FAN_FLOW, CRACK_SCALE, CLUSTER_MIN_H, CLUSTER_MAX_H, CLUSTER_MIN, CLUSTER_MAX, WIND, STACK_SCALE, RIDGE_SCALE,
            CHORUS_STAND, CURL_LEN, CAIRN_RANGE, CAIRN_H, GUST_RANGE, GLINTS, ASH_REACH, GUST_PERIOD, FIN_MIN_H, FIN_MAX_H, PULSE_RANGE, CAIRN_GREAT_H, PULSE_PERIOD, PULSE_MOTES, THICKET_SCALE;
    private static ModConfigSpec.BooleanValue FIN_DRIFTS;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The open biomes' land forms (Dec 22, docs/11).").push("openLand");
        b.comment("Floating islets, in every biome that has them: lumps of one to three lobes, no two alike.").push("islets");
        ISLET_MIN = b.comment("Smallest islet's (first lobe's) radius, blocks.").defineInRange("minRadius", 2.5, 1.6, 5.5);
        ISLET_MAX = b.comment("Largest islet's (first lobe's) radius, blocks.").defineInRange("maxRadius", 5.5, 1.6, 5.5);
        ISLET_SHARD = b.comment("Share of islets that are thin, tilted shards.").defineInRange("shardShare", 0.25, 0.0, 1.0);
        ISLET_ROOT = b.comment("Share of islets that trail a long root underneath.").defineInRange("rootShare", 0.25, 0.0, 1.0);
        ISLET_ROOT_DEPTH = b.comment("Depth of that root over the islet's radius.").defineInRange("rootDepth", 2.3, 1.0, 5.0);
        ISLET_SWARM = b.comment("Share of islets that are a swarm of small ones, strung out down the wind.").defineInRange("swarmShare", 0.28, 0.0, 1.0);
        ISLET_PEBBLE = b.comment("Largest radius of one in a swarm, blocks (the smallest: 1.6).").defineInRange("swarmMaxRadius", 2.7, 1.6, 4.0);
        ISLET_MANY = b.comment("Most islets in a swarm (at least four are tried; one that would lie too far out is left away).").defineInRange("swarmMost", 7, 4, 12);
        ISLET_LONG = b.comment("Share of islets that are a long, broken slab lying down the wind.").defineInRange("longShare", 0.2, 0.0, 1.0);
        ISLET_TIP = b.comment("Share of an islet's depth, from the bottom, that is Void Slate (obsidian over the Obsidian Wastes).").defineInRange("darkTip", 0.45, 0.0, 1.0);
        ISLET_COVER = b.comment("Share of the End in drifts of islets, long and lying down the wind; the rest is nearly open.").defineInRange("driftCover", 0.35, 0.0, 1.0);
        ISLET_SCALE = b.comment("Rough width of a drift, blocks.").defineInRange("driftScale", 70, 8, 2048);
        ISLET_LENGTH = b.comment("How many times longer than wide a drift is.").defineInRange("driftLength", 3.0, 1.0, 16.0);
        ISLET_DENSE = b.comment("Share of the islets rolled (one try in two chunks) that stand inside a drift.").defineInRange("driftDensity", 0.85, 0.0, 1.0);
        ISLET_LONE = b.comment("The same outside the drifts.").defineInRange("loneDensity", 0.05, 0.0, 1.0);
        ISLET_LOW = b.comment("Lowest a drift of islets hangs over open void, y.").defineInRange("driftLow", 44, 20, 110);
        ISLET_HIGH = b.comment("Highest it hangs, y.").defineInRange("driftHigh", 86, 20, 110);
        ISLET_STRAY = b.comment("Blocks an islet strays up or down from its drift's height.").defineInRange("driftStray", 5, 0, 32);
        SPLIT = b.comment("Share of the Obsidian Wastes' islets that have burst in two, glowing glass on the broken faces.").defineInRange("splitShare", 0.35, 0.0, 1.0);
        SPLIT_MIN = b.comment("Smallest burst islet's radius, blocks.").defineInRange("splitMinRadius", 4.5, 2.5, 6.5);
        SPLIT_MAX = b.comment("Largest burst islet's radius, blocks.").defineInRange("splitMaxRadius", 6.5, 2.5, 6.5);
        SPLIT_GAP = b.comment("Blocks between a burst islet's halves at its middle; wider above, narrower below.").defineInRange("splitGap", 4.5, 1.0, 5.0);
        SPLIT_GLOW = b.comment("Crying obsidian's share of the middle of the broken faces (a third of it elsewhere, and in splinters).").defineInRange("splitGlow", 0.75, 0.0, 1.0);
        SPLIT_HOARD = b.comment("Share of the middle of the broken faces that is Hoard Crystal.").defineInRange("splitHoard", 0.03, 0.0, 1.0);
        TRAIL = b.comment("Share of the Obsidian Wastes' other islets with a trail of glass splinters flung off them, a jump apart.").defineInRange("trailShare", 0.6, 0.0, 1.0);
        TRAIL_MOST = b.comment("Most splinters in a trail.").defineInRange("trailMost", 4, 0, 8);
        b.pop();
        b.comment("Wind-worn stacks of End Stone (terrain.rough.spire* sets how many and how tall), and the wind that cut them.").push("stacks");
        WIND = b.comment("The way the End's wind blows, degrees (0: +x, 90: +z). The stacks' caps and the worn ground behind them point downwind.").defineInRange("windDegrees", 25, 0, 359);
        STACK_COVER = b.comment("Share of the land in stack fields, where stacks stand thick.").defineInRange("fieldCover", 0.3, 0.0, 1.0);
        STACK_SCALE = b.comment("Rough size of a stack field, blocks.").defineInRange("fieldScale", 170, 16, 4096);
        STACK_FIELD = b.comment("How much commoner than roughTerrain's spireChance stacks are inside a field.").defineInRange("fieldDensity", 2.4, 0.0, 10.0);
        STACK_LONE = b.comment("The same outside the fields.").defineInRange("loneDensity", 0.4, 0.0, 10.0);
        STACK_BEDS = b.comment("Share of a stack's beds that are Worn End Stone.").defineInRange("wornBeds", 0.28, 0.0, 1.0);
        STACK_SCOUR = b.comment("Length of the worn ground downwind of a stack, blocks (0: none).").defineInRange("scourLength", 6.0, 0.0, 12.0);
        b.pop();
        b.comment("Dells worn into the larger islands' tops and undersides, so a hill is no longer a stack of even rings. Never on an Eyrie's, a nest's or a well's island.").push("relief");
        RELIEF = b.comment("How deep a dell cuts, in the island field's units (80: a whole plateau; about 14 to a block). 0: none.").defineInRange("depth", 26.0, 0.0, 40.0);
        RELIEF_FROM = b.comment("The island field's height at which a dell starts to cut (0: the shore).").defineInRange("from", 22.0, 0.0, 79.0);
        RELIEF_OVER = b.comment("How much further in, in the same units, it cuts its full depth.").defineInRange("over", 40.0, 1.0, 80.0);
        RELIEF_SCALE = b.comment("Rough size of a dell, blocks.").defineInRange("scale", 46.0, 8.0, 512.0);
        RELIEF_RADIUS = b.comment("Least radius of an island that has them, blocks.").defineInRange("minRadius", 28.0, 16.0, 200.0);
        ROLL = b.comment("The most the ground of those islands dips as it rolls, in the same units (0: not at all; 14 is about a block).").defineInRange("roll", 14.0, 0.0, io.github.rowena151.endoverhaul.worldgen.WornShoreDensity.MOST);
        ROLL_SCALE = b.comment("Rough size of a roll, blocks.").defineInRange("rollScale", 24.0, 4.0, 256.0);
        b.pop();
        b.comment("The islands' shores, worn back by a noise block by block: without it they run straight on a grid of 8 blocks.").push("shore");
        SHORE = b.comment("The most the shore is worn, in the island field's units (0: not at all; 20 takes it back by up to about 8 blocks).").defineInRange("wear", 20.0, 0.0, io.github.rowena151.endoverhaul.worldgen.WornShoreDensity.MOST);
        SHORE_SCALE = b.comment("Rough size of a bay, blocks.").defineInRange("scale", 13.0, 2.0, 128.0);
        SHORE_RADIUS = b.comment("Least radius of an island whose shore is worn, blocks (a well's island counts as 12): only the causeways' stones keep theirs.").defineInRange("minRadius", 12.0, 0.0, 200.0);
        SHORE_INLAND = b.comment("The island field's height from which the ground is left alone (0: the shore, 80: a plateau).").defineInRange("inland", 44.0, 1.0, 80.0);
        b.pop();
        b.comment("Low ridges that wind has carved out of the End Wastes' ground: a blunt nose into it, a back running out downwind, a scoop round the nose.").push("ridges");
        RIDGE_COVER = b.comment("Share of the land in ridge fields (0: no ridges); the rest lies open.").defineInRange("cover", 0.6, 0.0, 1.0);
        RIDGE_SCALE = b.comment("Rough size of a ridge field, blocks.").defineInRange("scale", 120, 16, 4096);
        RIDGE_CHANCE = b.comment("Chance of a ridge in each 30 by 15 blocks of a field.").defineInRange("chance", 0.75, 0.0, 1.0);
        RIDGE_MIN = b.comment("Height of the smallest ridges' nose, blocks.").defineInRange("minHeight", 1.5, 0.5, 8.0);
        RIDGE_MAX = b.comment("Height of the greatest ridges' nose, blocks.").defineInRange("maxHeight", 4.0, 0.5, 8.0);
        b.pop();
        b.comment("Gusts of that wind, seen as dust streaming over the ground and off the edges, and heard (client; looks and sound only).").push("gusts");
        GUST_DUST = b.comment("Specks of dust a tick round the player at the height of a gust on the Ribbons (0: none).").defineInRange("dust", 22.0, 0.0, 64.0);
        GUST_RANGE = b.comment("How far round the player the dust rises, blocks.").defineInRange("range", 26, 4, 32);
        GUST_SPEED = b.comment("Speed of the dust at the height of a gust, blocks a tick.").defineInRange("speed", 0.55, 0.05, 2.0);
        GUST_VOLUME = b.comment("Loudness of the wind at the height of a full gust off the Ribbons, whose own ambience is the wind there (0: silent).").defineInRange("volume", 1.0, 0.0, 1.0);
        GUST_FRONT = b.comment("Blocks a gust's front moves downwind in a tick.").defineInRange("frontSpeed", 1.1, 0.05, 10.0);
        GUST_PERIOD = b.comment("Ticks from one gust to the next, roughly.").defineInRange("period", 420, 100, 12000);
        GUST_BED = b.comment("How loud the Ribbons' own wind stays in a lull, a share of its loudness at a gust's height.").defineInRange("ribbonsLull", 0.45, 0.0, 1.0);
        GUST_WASTES = b.comment("How hard it blows over the End Wastes, a share of the Ribbons'.").defineInRange("wastes", 0.6, 0.0, 1.0);
        GUST_OBSIDIAN = b.comment("The same over the Obsidian Wastes (its dust is dark ash).").defineInRange("obsidian", 0.4, 0.0, 1.0);
        GUST_MARGIN = b.comment("The same over the First Margin.").defineInRange("margin", 0.35, 0.0, 1.0);
        GLINTS = b.comment("Tries a tick for a glint of light on a Shelf Crystal near the player (0: none).").defineInRange("shelfGlints", 24, 0, 256);
        ASH_REACH = b.comment("Blocks upwind within which obsidian or scorched stone (tag sheds_ash) makes the wind's dust dark ash.").defineInRange("gustAshReach", 24, 0, 64);
        RING = b.comment("Tries a tick to find a standing Shelf Crystal near the player for a gust to ring (0: none ring).").defineInRange("ringTries", 40, 0, 512);
        RING_GAP = b.comment("Fewest ticks from one crystal's note to the next.").defineInRange("ringGap", 7, 1, 200);
        RING_VOLUME = b.comment("Loudness of a ringing crystal (0: it only flares).").defineInRange("ringVolume", 0.35, 0.0, 1.0);
        b.pop();
        b.comment("Wind lift: where that wind meets a wall of rock it is turned upward, and carries an Elytra gliding along the wall.").push("lift");
        LIFT_PUSH = b.comment("Speed upward it gives a glider each tick at a gust's height, blocks a tick (0: no wind lift).").defineInRange("push", 0.05, 0.0, 1.0);
        LIFT_CLIMB = b.comment("Fastest it makes a glider climb, blocks a tick.").defineInRange("climb", 0.35, 0.0, 2.0);
        LIFT_REACH = b.comment("Farthest over the wall's top it is felt, blocks.").defineInRange("reach", 28.0, 7.0, 128.0);
        LIFT_CARRY = b.comment("Speed over the ground it keeps a glider up to, the way they look, blocks a tick (0: it only lifts, and a glider it holds up slows to a stop).").defineInRange("carry", 0.7, 0.0, 2.0);
        LIFT_CARRY_PUSH = b.comment("Speed the way they look it gives such a glider each tick at a gust's height, blocks a tick.").defineInRange("carryPush", 0.03, 0.0, 1.0);
        b.pop();
        b.comment("What the wind has done to the Ribbons.").push("ribbons");
        FIN = b.comment("Chance that a chunk tries a wind fin, a tall blade of rock edge-on to the wind (one stands only where its spot lies on a strip).").defineInRange("finChance", 0.17, 0.0, 1.0);
        FIN_MIN_H = b.comment("Shortest a fin stands on a wide strip, blocks.").defineInRange("finMinHeight", 9, 4, 18);
        FIN_MAX_H = b.comment("Tallest a fin stands, blocks.").defineInRange("finMaxHeight", 17, 4, 18);
        FIN_EYES = b.comment("Share of the fins 10 blocks tall and over that the wind has bored an eye through.").defineInRange("finEyes", 0.65, 0.0, 1.0);
        FIN_DRIFTS = b.comment("Whether a drift of dropped stone lies in the lee of each fin.").define("finDrifts", true);
        DRIFT_LITTER = b.comment("Share of a drift's open ground that chorus litter has blown onto.").defineInRange("driftLitter", 0.3, 0.0, 1.0);
        CHORUS_COVER = b.comment("Share of the Ribbons that lies in a stand of chorus, every plant of it combed over downwind.").defineInRange("chorusCover", 0.45, 0.0, 1.0);
        CHORUS_STAND = b.comment("Chorus plants a chunk tries inside a stand (one stands only where its spot lies on a strip).").defineInRange("chorusStand", 3, 0, 32);
        CHORUS_LONE = b.comment("Chance that a chunk between the stands tries one.").defineInRange("chorusLone", 0.25, 0.0, 1.0);
        RIBBON_SCUTTERS = b.comment("How often Scutters turn up on the Ribbons, a share of the End Wastes' rate; they dig best in the worn track.").defineInRange("scutterShare", 0.5, 0.0, 1.0);
        CURL_H = b.comment("Tallest the windward edge curls up, blocks (0: none).").defineInRange("curlHeight", 8.0, 0.0, 14.0);
        CURL_LEN = b.comment("Rough length of a stretch of curled edge, blocks.").defineInRange("curlLength", 55, 8, 512);
        CURL_COVER = b.comment("Share of the windward edge that curls.").defineInRange("curlCover", 0.5, 0.0, 1.0);
        TRACK_W = b.comment("Half width of the scoured track of Worn End Stone down a Ribbon's middle, blocks (0: none).").defineInRange("trackWidth", 1.4, 0.0, 8.0);
        TRACK_COVER = b.comment("Share of a Ribbon's length that shows the track.").defineInRange("trackCover", 0.55, 0.0, 1.0);
        b.pop();
        b.comment("Wild Unstable Chorus gathers in thickets, so the land between them lies open (how many plants: chorus.unstablePlants).").push("unstableThickets");
        THICKET_COVER = b.comment("Share of the land at a domain's edge that lies in a thicket.").defineInRange("cover", 0.22, 0.0, 1.0);
        THICKET_SCALE = b.comment("Rough size of a thicket, blocks.").defineInRange("scale", 44, 16, 1024);
        THICKET_DENSITY = b.comment("How much thicker it grows inside one.").defineInRange("density", 2.0, 0.0, 10.0);
        THICKET_LONE = b.comment("The same between them.").defineInRange("loneDensity", 0.06, 0.0, 10.0);
        b.pop();
        b.comment("A First well's pulse: a beat of light that runs out from it over the First Margin's land and lights each way cairn it passes.").push("pulse");
        PULSE_PERIOD = b.comment("Ticks from one pulse of a well to the next.").defineInRange("period", 400, 40, 72000);
        PULSE_SPEED = b.comment("Blocks a pulse runs outward in a tick.").defineInRange("speed", 0.7, 0.05, 10.0);
        PULSE_RANGE = b.comment("How far from the well it runs, blocks.").defineInRange("range", 150, 16, 1024);
        PULSE_MOTES = b.comment("Spots of ground round each player that light up in a tick as it passes (0: no pulse).").defineInRange("motes", 5, 0, 64);
        b.pop();
        b.comment("The First Margin's way cairns, whose capstones point to the nearest well.").push("cairns");
        CAIRN = b.comment("Chance per chunk of a cairn right by a well, if it has ground for one; it falls to about a third of this at cairnRange.").defineInRange("chance", 0.7, 0.0, 1.0);
        CAIRN_RANGE = b.comment("Farthest from its well a cairn stands, blocks.").defineInRange("range", 240, 16, 1024);
        CAIRN_H = b.comment("Tallest a cairn's pillar stands, by its well, blocks.").defineInRange("maxHeight", 6, 3, 10);
        CAIRN_GREAT = b.comment("Share of standing cairns that are great ones: three blocks wide at the foot, with a long pointing arm.").defineInRange("greatShare", 0.3, 0.0, 1.0);
        CAIRN_GREAT_H = b.comment("Tallest a great cairn stands, blocks.").defineInRange("greatHeight", 13, 7, 24);
        CAIRN_FALLEN = b.comment("Share of cairns that have fallen and point nowhere.").defineInRange("fallenShare", 0.25, 0.0, 1.0);
        CAIRN_LIT = b.comment("Share of standing cairns topped with an End Rod.").defineInRange("litShare", 0.4, 0.0, 1.0);
        b.pop();
        b.comment("The Obsidian Wastes' shards and cracks (how many shards a chunk tries is obsidian.shards).").push("obsidian");
        FAN_MIN_H = b.comment("Shortest a shard fan's tallest blade stands, blocks.").defineInRange("fanMinHeight", 5, 2, 16);
        FAN_MAX_H = b.comment("Tallest a shard fan's tallest blade stands, blocks.").defineInRange("fanMaxHeight", 13, 2, 16);
        FAN_MIN = b.comment("Fewest blades in a shard fan.").defineInRange("fanMinBlades", 2, 1, 7);
        FAN_MAX = b.comment("Most blades in a shard fan.").defineInRange("fanMaxBlades", 5, 1, 7);
        FAN_LEAN = b.comment("Blocks a shard leans per block up; neighbouring fans lean the same way.").defineInRange("fanLean", 0.4, 0.0, 0.5);
        FAN_FLOW = b.comment("Blocks over which the way the shards lean turns.").defineInRange("flowScale", 260, 16, 4096);
        CRACK_COVER = b.comment("Share of the ground where cracks run, floored with obsidian and crying obsidian (0: none).").defineInRange("crackCover", 0.4, 0.0, 1.0);
        CRACK_SCALE = b.comment("Rough distance between neighbouring cracks, blocks.").defineInRange("crackScale", 26, 8, 256);
        CRACK_WIDTH = b.comment("Width of a crack, blocks, roughly.").defineInRange("crackWidth", 1.3, 0.2, 4.0);
        CRACK_GLOW = b.comment("Crying obsidian's share of a crack's floor, over its share of the rest of the ground.").defineInRange("crackGlow", 2.0, 0.0, 10.0);
        b.pop();
        b.comment("The Crystal Shelf's crystal clusters (how many a chunk tries is shelf.spiresPerChunk).").push("shelf");
        CLUSTER_MIN_H = b.comment("Shortest a cluster's main crystal stands, blocks.").defineInRange("clusterMinHeight", 4, 2, 18);
        CLUSTER_MAX_H = b.comment("Tallest a cluster's main crystal stands, blocks (tall ones are rare).").defineInRange("clusterMaxHeight", 15, 2, 18);
        CLUSTER_MIN = b.comment("Fewest crystals splayed round the main one.").defineInRange("clusterMinSides", 1, 0, 7);
        CLUSTER_MAX = b.comment("Most crystals splayed round the main one.").defineInRange("clusterMaxSides", 4, 0, 7);
        CLUSTER_LEAN = b.comment("Most blocks a splayed crystal leans out per block up.").defineInRange("clusterLean", 0.6, 0.0, 0.8);
        b.pop();
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double isletShardShare() { return get(ISLET_SHARD, 0.25); }
    public static double isletRootShare() { return get(ISLET_ROOT, 0.25); }
    public static double isletDarkTip() { return get(ISLET_TIP, 0.45); }

    /** An ordinary islet: a rounded top over a tapered underside. */
    public static Rubble.Shape islet() { return new Rubble.Shape(get(ISLET_MIN, 2.5), get(ISLET_MAX, 5.5), 3, 0.5, 0.12, 0.3, 1.1, 1.2, 1.3, 0.7); }
    /** A thin, tilted shard of an islet. */
    public static Rubble.Shape isletShard() { return new Rubble.Shape(get(ISLET_MIN, 2.5), get(ISLET_MAX, 5.5), 2, 0.5, 0.45, 0.2, 0.45, 1.0, 1.0, 0.7); }
    public static double isletSwarmShare() { return get(ISLET_SWARM, 0.28); }
    public static int isletSwarmMost() { return get(ISLET_MANY, 7); }
    public static double isletLongShare() { return get(ISLET_LONG, 0.2); }
    /** One of a swarm of small islets. */
    public static Rubble.Shape isletPebble() { return new Rubble.Shape(1.6, get(ISLET_PEBBLE, 2.7), 2, 0.4, 0.2, 0.35, 1.2, 1.2, 1.0, 0.7); }
    /** A piece of a long slab. */
    public static Rubble.Shape isletLong() { return new Rubble.Shape(get(ISLET_MIN, 2.5), Math.min(4.2, get(ISLET_MAX, 5.5)), 2, 0.4, 0.1, 0.25, 0.8, 1.1, 1.2, 0.7); }
    /** An islet trailing a long root. */
    public static Rubble.Shape isletRoot() { return new Rubble.Shape(get(ISLET_MIN, 2.5), get(ISLET_MAX, 5.5), 2, 0.4, 0.08, 0.35, get(ISLET_ROOT_DEPTH, 2.3), 1.3, 1.5, 0.7); }

    /** An islet of the Obsidian Wastes before it burst: chunkier than the others. */
    public static Rubble.Shape isletSplit() { return new Rubble.Shape(get(SPLIT_MIN, 4.5), get(SPLIT_MAX, 6.5), 1, 0.35, 0.1, 0.45, 1.2, 1.1, 1.3, 0.7); }
    public static double isletSplitShare() { return get(SPLIT, 0.35); }
    public static double isletSplitGap() { return get(SPLIT_GAP, 4.5); }
    public static double isletSplitGlow() { return get(SPLIT_GLOW, 0.75); }
    public static double isletSplitHoard() { return get(SPLIT_HOARD, 0.03); }
    public static double isletTrailShare() { return get(TRAIL, 0.6); }
    public static int isletTrailMost() { return get(TRAIL_MOST, 4); }

    public static int windDegrees() { return get(WIND, 25); }
    public static double stackFieldCover() { return get(STACK_COVER, 0.3); }
    public static int stackFieldScale() { return get(STACK_SCALE, 170); }
    public static double stackFieldDensity() { return get(STACK_FIELD, 2.4); }
    public static double stackLoneDensity() { return get(STACK_LONE, 0.4); }
    public static double stackBedShare() { return get(STACK_BEDS, 0.28); }
    public static io.github.rowena151.endoverhaul.terrain.WindRidge.Settings ridges() { return new io.github.rowena151.endoverhaul.terrain.WindRidge.Settings(get(RIDGE_COVER, 0.6), get(RIDGE_SCALE, 120), get(RIDGE_CHANCE, 0.75), get(RIDGE_MIN, 1.5), get(RIDGE_MAX, 4.0), windDegrees()); }
    public static double stackScour() { return get(STACK_SCOUR, 6.0); }

    public static double gustDust() { return get(GUST_DUST, 22.0); }
    public static int gustRange() { return get(GUST_RANGE, 26); }
    public static double gustSpeed() { return get(GUST_SPEED, 0.55); }
    public static double gustFront() { return get(GUST_FRONT, 1.1); }
    public static int gustPeriod() { return get(GUST_PERIOD, 420); }
    public static double gustBedFloor() { return get(GUST_BED, 0.45); }
    public static double gustVolume() { return get(GUST_VOLUME, 1.0); }
    public static double gustWastes() { return get(GUST_WASTES, 0.6); }
    public static double gustObsidian() { return get(GUST_OBSIDIAN, 0.4); }
    public static double gustMargin() { return get(GUST_MARGIN, 0.35); }
    public static int shelfGlints() { return get(GLINTS, 24); }
    public static int gustAshReach() { return get(ASH_REACH, 24); }

    public static int ringTries() { return get(RING, 40); }
    public static int ringGap() { return get(RING_GAP, 7); }
    public static double ringVolume() { return get(RING_VOLUME, 0.35); }

    public static double curlHeight() { return get(CURL_H, 8.0); }
    public static int curlLength() { return get(CURL_LEN, 55); }
    public static double curlCover() { return get(CURL_COVER, 0.5); }
    public static double trackWidth() { return get(TRACK_W, 1.4); }
    public static double trackCover() { return get(TRACK_COVER, 0.55); }

    public static double liftPush() { return get(LIFT_PUSH, 0.05); }
    public static double liftClimb() { return get(LIFT_CLIMB, 0.35); }
    public static double liftCarry() { return get(LIFT_CARRY, 0.7); }
    public static double liftCarryPush() { return get(LIFT_CARRY_PUSH, 0.03); }
    public static double liftReach() { return get(LIFT_REACH, 28.0); }
    public static double finEyes() { return get(FIN_EYES, 0.65); }
    public static boolean finDrifts() { return get(FIN_DRIFTS, true); }
    public static double driftLitter() { return get(DRIFT_LITTER, 0.3); }
    public static double chorusCover() { return get(CHORUS_COVER, 0.45); }
    public static int chorusStand() { return get(CHORUS_STAND, 3); }
    public static double chorusLone() { return get(CHORUS_LONE, 0.25); }
    public static double ribbonScutters() { return get(RIBBON_SCUTTERS, 0.5); }
    public static double finChance() { return get(FIN, 0.17); }
    public static int finMinHeight() { return Math.min(get(FIN_MIN_H, 9), get(FIN_MAX_H, 17)); }
    public static int finMaxHeight() { return get(FIN_MAX_H, 17); }

    public static double thicketCover() { return get(THICKET_COVER, 0.22); }
    public static int thicketScale() { return get(THICKET_SCALE, 44); }
    public static double thicketDensity() { return get(THICKET_DENSITY, 2.0); }
    public static double thicketLone() { return get(THICKET_LONE, 0.06); }

    public static int pulseRange() { return get(PULSE_RANGE, 150); }
    public static int pulsePeriod() { return get(PULSE_PERIOD, 400); }
    public static double pulseSpeed() { return get(PULSE_SPEED, 0.7); }
    public static int pulseMotes() { return get(PULSE_MOTES, 5); }

    public static double reliefDepth() { return get(RELIEF, 26.0); }
    public static double reliefFrom() { return get(RELIEF_FROM, 22.0); }
    public static double reliefOver() { return get(RELIEF_OVER, 40.0); }
    public static double reliefScale() { return get(RELIEF_SCALE, 46.0); }
    public static double reliefMinRadius() { return get(RELIEF_RADIUS, 28.0); }
    public static double roll() { return get(ROLL, 14.0); }
    public static double rollScale() { return get(ROLL_SCALE, 24.0); }
    public static double shoreWear() { return get(SHORE, 20.0); }
    public static double shoreScale() { return get(SHORE_SCALE, 13.0); }
    public static double shoreMinRadius() { return get(SHORE_RADIUS, 12.0); }
    public static double shoreInland() { return get(SHORE_INLAND, 44.0); }

    public static double isletDriftCover() { return get(ISLET_COVER, 0.35); }
    public static int isletDriftLow() { return get(ISLET_LOW, 44); }
    public static int isletDriftHigh() { return Math.max(isletDriftLow(), get(ISLET_HIGH, 86)); }
    public static int isletDriftStray() { return get(ISLET_STRAY, 5); }
    public static int isletDriftScale() { return get(ISLET_SCALE, 70); }
    public static double isletDriftLength() { return get(ISLET_LENGTH, 3.0); }
    public static double isletDriftDense() { return get(ISLET_DENSE, 0.85); }
    public static double isletDriftLone() { return get(ISLET_LONE, 0.05); }

    public static double cairnChance() { return get(CAIRN, 0.7); }
    public static int cairnRange() { return get(CAIRN_RANGE, 240); }
    public static int cairnHeight() { return get(CAIRN_H, 6); }
    public static double cairnGreat() { return get(CAIRN_GREAT, 0.3); }
    public static int cairnGreatHeight() { return get(CAIRN_GREAT_H, 13); }
    public static double cairnFallen() { return get(CAIRN_FALLEN, 0.25); }
    public static double cairnLit() { return get(CAIRN_LIT, 0.4); }

    public static int fanMinHeight() { return Math.min(get(FAN_MIN_H, 5), get(FAN_MAX_H, 13)); }
    public static int fanMaxHeight() { return get(FAN_MAX_H, 13); }
    public static int fanMinBlades() { return Math.min(get(FAN_MIN, 2), get(FAN_MAX, 5)); }
    public static int fanMaxBlades() { return get(FAN_MAX, 5); }
    public static double fanLean() { return get(FAN_LEAN, 0.4); }
    public static int flowScale() { return get(FAN_FLOW, 260); }
    public static double crackCover() { return get(CRACK_COVER, 0.4); }
    public static int crackScale() { return get(CRACK_SCALE, 26); }
    public static double crackWidth() { return get(CRACK_WIDTH, 1.3); }
    public static double crackGlow() { return get(CRACK_GLOW, 2.0); }

    public static int clusterMinHeight() { return Math.min(get(CLUSTER_MIN_H, 4), get(CLUSTER_MAX_H, 15)); }
    public static int clusterMaxHeight() { return get(CLUSTER_MAX_H, 15); }
    public static int clusterMinSides() { return Math.min(get(CLUSTER_MIN, 1), get(CLUSTER_MAX, 4)); }
    public static int clusterMaxSides() { return get(CLUSTER_MAX, 4); }
    public static double clusterLean() { return get(CLUSTER_LEAN, 0.6); }
}
