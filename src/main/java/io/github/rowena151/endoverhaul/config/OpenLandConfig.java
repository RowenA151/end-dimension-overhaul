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

    private static ModConfigSpec.DoubleValue ISLET_MIN, ISLET_MAX, ISLET_SHARD, ISLET_ROOT, ISLET_ROOT_DEPTH, ISLET_TIP,
            FAN_LEAN, CRACK_COVER, CRACK_WIDTH, CRACK_GLOW, CLUSTER_LEAN, STACK_COVER, STACK_BEDS, STACK_SCOUR,
            CURL_H, CURL_COVER, TRACK_W, TRACK_COVER, CAIRN, CAIRN_FALLEN, CAIRN_LIT, GUST_DUST, GUST_SPEED, GUST_VOLUME, GUST_WASTES, GUST_OBSIDIAN, GUST_MARGIN, GUST_FRONT, GUST_BED, STACK_FIELD, STACK_LONE;
    private static ModConfigSpec.IntValue FAN_MIN_H, FAN_MAX_H, FAN_MIN, FAN_MAX, FAN_FLOW, CRACK_SCALE, CLUSTER_MIN_H, CLUSTER_MAX_H, CLUSTER_MIN, CLUSTER_MAX, WIND, STACK_SCALE,
            CURL_LEN, CAIRN_RANGE, CAIRN_H, GUST_RANGE, GLINTS, GUST_PERIOD;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The open biomes' land forms (Dec 22, docs/11).").push("openLand");
        b.comment("Floating islets, in every biome that has them: lumps of one to three lobes, no two alike.").push("islets");
        ISLET_MIN = b.comment("Smallest islet's (first lobe's) radius, blocks.").defineInRange("minRadius", 2.5, 1.6, 5.5);
        ISLET_MAX = b.comment("Largest islet's (first lobe's) radius, blocks.").defineInRange("maxRadius", 5.5, 1.6, 5.5);
        ISLET_SHARD = b.comment("Share of islets that are thin, tilted shards.").defineInRange("shardShare", 0.25, 0.0, 1.0);
        ISLET_ROOT = b.comment("Share of islets that trail a long root underneath.").defineInRange("rootShare", 0.25, 0.0, 1.0);
        ISLET_ROOT_DEPTH = b.comment("Depth of that root over the islet's radius.").defineInRange("rootDepth", 2.3, 1.0, 5.0);
        ISLET_TIP = b.comment("Share of an islet's depth, from the bottom, that is Void Slate (obsidian over the Obsidian Wastes).").defineInRange("darkTip", 0.45, 0.0, 1.0);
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
        b.comment("Gusts of that wind, seen as dust streaming over the ground and off the edges, and heard (client; looks and sound only).").push("gusts");
        GUST_DUST = b.comment("Specks of dust a tick round the player at the height of a gust on the Ribbons (0: none).").defineInRange("dust", 22.0, 0.0, 64.0);
        GUST_RANGE = b.comment("How far round the player the dust rises, blocks.").defineInRange("range", 26, 4, 32);
        GUST_SPEED = b.comment("Speed of the dust at the height of a gust, blocks a tick.").defineInRange("speed", 0.55, 0.05, 2.0);
        GUST_VOLUME = b.comment("Loudness of the wind at the height of a full gust off the Ribbons, whose own ambience is the wind there (0: silent).").defineInRange("volume", 0.35, 0.0, 1.0);
        GUST_FRONT = b.comment("Blocks a gust's front moves downwind in a tick.").defineInRange("frontSpeed", 1.1, 0.05, 10.0);
        GUST_PERIOD = b.comment("Ticks from one gust to the next, roughly.").defineInRange("period", 420, 100, 12000);
        GUST_BED = b.comment("How loud the Ribbons' own wind stays in a lull, a share of its loudness at a gust's height.").defineInRange("ribbonsLull", 0.45, 0.0, 1.0);
        GUST_WASTES = b.comment("How hard it blows over the End Wastes, a share of the Ribbons'.").defineInRange("wastes", 0.6, 0.0, 1.0);
        GUST_OBSIDIAN = b.comment("The same over the Obsidian Wastes (its dust is dark ash).").defineInRange("obsidian", 0.4, 0.0, 1.0);
        GUST_MARGIN = b.comment("The same over the First Margin.").defineInRange("margin", 0.35, 0.0, 1.0);
        GLINTS = b.comment("Tries a tick for a glint of light on a Shelf Crystal near the player on the Crystal Shelf (0: none).").defineInRange("shelfGlints", 24, 0, 256);
        b.pop();
        b.comment("What the wind has done to the Ribbons.").push("ribbons");
        CURL_H = b.comment("Tallest the windward edge curls up, blocks (0: none).").defineInRange("curlHeight", 8.0, 0.0, 14.0);
        CURL_LEN = b.comment("Rough length of a stretch of curled edge, blocks.").defineInRange("curlLength", 55, 8, 512);
        CURL_COVER = b.comment("Share of the windward edge that curls.").defineInRange("curlCover", 0.5, 0.0, 1.0);
        TRACK_W = b.comment("Half width of the scoured track of Worn End Stone down a Ribbon's middle, blocks (0: none).").defineInRange("trackWidth", 1.4, 0.0, 8.0);
        TRACK_COVER = b.comment("Share of a Ribbon's length that shows the track.").defineInRange("trackCover", 0.55, 0.0, 1.0);
        b.pop();
        b.comment("The First Margin's way cairns, whose capstones point to the nearest well.").push("cairns");
        CAIRN = b.comment("Chance per chunk of a cairn right by a well; it falls to about a third of this at cairnRange.").defineInRange("chance", 0.3, 0.0, 1.0);
        CAIRN_RANGE = b.comment("Farthest from its well a cairn stands, blocks.").defineInRange("range", 240, 16, 1024);
        CAIRN_H = b.comment("Tallest a cairn's pillar stands, by its well, blocks.").defineInRange("maxHeight", 6, 3, 10);
        CAIRN_FALLEN = b.comment("Share of cairns that have fallen and point nowhere.").defineInRange("fallenShare", 0.25, 0.0, 1.0);
        CAIRN_LIT = b.comment("Share of standing cairns topped with an End Rod.").defineInRange("litShare", 0.2, 0.0, 1.0);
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
    /** An islet trailing a long root. */
    public static Rubble.Shape isletRoot() { return new Rubble.Shape(get(ISLET_MIN, 2.5), get(ISLET_MAX, 5.5), 2, 0.4, 0.08, 0.35, get(ISLET_ROOT_DEPTH, 2.3), 1.3, 1.5, 0.7); }

    public static int windDegrees() { return get(WIND, 25); }
    public static double stackFieldCover() { return get(STACK_COVER, 0.3); }
    public static int stackFieldScale() { return get(STACK_SCALE, 170); }
    public static double stackFieldDensity() { return get(STACK_FIELD, 2.4); }
    public static double stackLoneDensity() { return get(STACK_LONE, 0.4); }
    public static double stackBedShare() { return get(STACK_BEDS, 0.28); }
    public static double stackScour() { return get(STACK_SCOUR, 6.0); }

    public static double gustDust() { return get(GUST_DUST, 22.0); }
    public static int gustRange() { return get(GUST_RANGE, 26); }
    public static double gustSpeed() { return get(GUST_SPEED, 0.55); }
    public static double gustFront() { return get(GUST_FRONT, 1.1); }
    public static int gustPeriod() { return get(GUST_PERIOD, 420); }
    public static double gustBedFloor() { return get(GUST_BED, 0.45); }
    public static double gustVolume() { return get(GUST_VOLUME, 0.35); }
    public static double gustWastes() { return get(GUST_WASTES, 0.6); }
    public static double gustObsidian() { return get(GUST_OBSIDIAN, 0.4); }
    public static double gustMargin() { return get(GUST_MARGIN, 0.35); }
    public static int shelfGlints() { return get(GLINTS, 24); }

    public static double curlHeight() { return get(CURL_H, 8.0); }
    public static int curlLength() { return get(CURL_LEN, 55); }
    public static double curlCover() { return get(CURL_COVER, 0.5); }
    public static double trackWidth() { return get(TRACK_W, 1.4); }
    public static double trackCover() { return get(TRACK_COVER, 0.55); }

    public static double cairnChance() { return get(CAIRN, 0.3); }
    public static int cairnRange() { return get(CAIRN_RANGE, 240); }
    public static int cairnHeight() { return get(CAIRN_H, 6); }
    public static double cairnFallen() { return get(CAIRN_FALLEN, 0.25); }
    public static double cairnLit() { return get(CAIRN_LIT, 0.2); }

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
