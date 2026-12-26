package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The underground track's numbers (plan "Deep layer", "Small cave biomes", Dec 21), in {@link EndOverhaulConfig}'s
 * STARTUP spec: {@code deepLayer} (the slabs, Tearspouts, Abyss Moss, the veil). Kept in their own class so the big
 * config file only gains a line. World gen reads the settings record, built once the spec has loaded.
 */
public final class UnderConfig {
    private UnderConfig() {}

    private static ModConfigSpec.BooleanValue ON, VEIL;
    private static ModConfigSpec.IntValue F_LOBES_MIN, F_LOBES_MAX, F_STACK_CELL, F_NEEDLES_MAX, F_NEEDLE_MIN, F_NEEDLE_MAX, F_VINE_MIN, F_VINE_MAX, D_TIDE_HEIGHT, D_KEEL_CLIMB, D_CROWN_LIGHT, D_CROWN_DOME, D_MOSS_LIGHT, FOG_HIGH, FOG_SEA, LIGHT_COLOR,
            D_MOSS_LIGHT_QUIET;
    private static ModConfigSpec.DoubleValue D_KEEL_COVER, CATCH_FALL, F_SPREAD, F_STEP, F_TOP_NOISE, F_TOP_SCALE, F_TILT, F_KEEL_MIN, F_KEEL_MAX, F_DRIP_LEN, F_DRIP_SHARE, F_GREAT_CHANCE,
            F_GREAT_SCALE, F_STACK_CHANCE, F_STACK_RMIN, F_STACK_RMAX, F_STACK_TOP_MIN, F_STACK_TOP_MAX, F_TETHER, F_SHARD_CHANCE, F_SHARD_RMIN,
            F_SHARD_RMAX, F_SHARD_TOP_MIN, F_SHARD_TOP_MAX, D_MOSS_COVER, D_MOSS_SCALE, D_SPRAY_REACH, D_NEEDLE_CHANCE, D_CLUSTER_CHANCE, D_VINE_CHANCE,
            D_ROD_CHANCE, D_BLEND, D_CLOUDS, D_LIGHT, D_FOG_NEAR, D_SPRAY_COVER, D_VINE_LIFE, F_STACK_GAP, F_TETHER_BODY, F_TETHER_ROOT, F_TETHER_FLARE, F_STACK_UNDER,
            F_SHARD_CLEAR, F_CEIL_SOFT, D_TIDE_SPRAY, F_SPAN_CHANCE, F_SPAN_GAP_MIN, F_SPAN_GAP_MAX, F_SPAN_SLOPE, F_SPAN_WIDTH, F_SPAN_THICK, F_SPAN_SAG, F_SPAN_BROKEN,
            F_SPAN_BREAK, F_HOLLOW, F_HOLLOW_MIN, F_HOLLOW_MAX, F_HOLLOW_SLOPE, F_HOLLOW_HOARD, D_SCREE, F_ARCH, F_ARCH_MOST, F_ARCH_RISE;
    private static ModConfigSpec.IntValue CELL, WIDTH_MIN, WIDTH_MAX, SPOUT_MIN_WIDTH, SPOUT_RADIUS, CROWN_MIN, CROWN_MAX, GREAT_CELL, GREAT_SEARCH,
            BIOME_TOP, BIOME_BOTTOM, CLEARANCE, HOARD_TRIES, POOL_MIN, POOL_MAX, VEIL_BOTTOM, VEIL_TOP, VEIL_SAMPLES, DEEP_FOG, GREAT_REACH;
    private static ModConfigSpec.DoubleValue COVER, COVER_DENSE, COVER_INNER, THICK_MIN, THICK_MAX, TOP_MIN, TOP_MAX, BOTTOM_MIN, SPOUT_CHANCE,
            GREAT_CHANCE, WOBBLE, MOSS_FALL_CUT, ALIVE_LIFE, RISE, RISE_QUIET, SINK, ACCEL, POOL_CHANCE, VEIL_OPACITY, VEIL_FROM_BELOW,
            HOARD_CHANCE;

    static void define(ModConfigSpec.Builder b) {
        DeepLayer.Settings d = DeepLayer.Settings.DEFAULT;
        b.comment("The deep layer (plan Dec 21, new worlds only): floating Void Slate slabs between the islands' keels and the void-tear sea,",
                "Tearspouts that lift you and catch falls, rare Great Spouts up to the islands, Abyss Moss, and a fog veil that hides it all from",
                "the surface. Its biome is endoverhaul:deep_shelf, chosen by height (docs/21). World gen reads it at startup.").push("deepLayer");
        ON = b.comment("Whether the slabs generate at all (off: the band under the keels is open void, as before).").define("enabled", d.enabled());
        CELL = b.comment("Grid that may hold one slab per cell, blocks.").defineInRange("cellSize", d.cell(), 16, 512);
        COVER = b.comment("Share of cells holding a slab.").defineInRange("slabCover", 0.18, 0.0, 1.0);
        COVER_DENSE = b.comment("Share of cells holding a slab under the Void Kelp Forest and the Inverted Shelf.").defineInRange("slabCoverDense", 0.25, 0.0, 1.0);
        COVER_INNER = b.comment("Share of cells holding a slab under a domain's inner half.").defineInRange("slabCoverInner", 0.10, 0.0, 1.0);
        WIDTH_MIN = b.comment("Narrowest slab, blocks across.").defineInRange("slabWidthMin", d.widthMin(), 4, 120);
        WIDTH_MAX = b.comment("Widest slab, blocks across.").defineInRange("slabWidthMax", d.widthMax(), 4, 120);
        THICK_MIN = b.comment("Thinnest slab middle, blocks (a lens: thinner toward the rim).").defineInRange("slabThicknessMin", d.thickMin(), 1.0, 30.0);
        THICK_MAX = b.comment("Thickest slab middle, blocks.").defineInRange("slabThicknessMax", d.thickMax(), 1.0, 30.0);
        TOP_MIN = b.comment("Lowest slab top, y.").defineInRange("slabTopMin", d.topMin(), -54.0, 0.0);
        TOP_MAX = b.comment("Highest slab top, y.").defineInRange("slabTopMax", d.topMax(), -54.0, 0.0);
        BOTTOM_MIN = b.comment("No slab reaches below this y (the tear sea lies at -56).").defineInRange("slabBottomMin", d.bottomMin(), -55.0, 0.0);
        CLEARANCE = b.comment("Blocks a slab keeps under the deepest keel (terrain keelFloor): under an island a slab sits this far below it.")
                .defineInRange("keelClearance", 6, 0, 40);
        WOBBLE = b.comment("How ragged a slab's rim is, share of its radius.").defineInRange("rimWobble", d.rimWobble(), 0.0, 0.6);
        SPOUT_CHANCE = b.comment("Chance a wide slab carries a Tearspout.").defineInRange("spoutChance", d.spoutChance(), 0.0, 1.0);
        SPOUT_MIN_WIDTH = b.comment("Slabs at least this wide may carry a Tearspout, blocks.").defineInRange("spoutMinWidth", d.spoutMinWidth(), 4, 120);
        SPOUT_RADIUS = b.comment("Radius of a Tearspout column (2: five wide), blocks.").defineInRange("spoutRadius", d.spoutRadius(), 0, 2);
        CROWN_MIN = b.comment("Least height a spout's spray crown stands over its slab's top, blocks.").defineInRange("crownMin", d.crownMin(), 0, 16);
        CROWN_MAX = b.comment("Greatest height a spout's spray crown stands over its slab's top, blocks.").defineInRange("crownMax", d.crownMax(), 0, 16);
        GREAT_CELL = b.comment("Region that may hold one Great Spout (sea to a big island's top, beside its rim), blocks.").defineInRange("greatSpoutCell", d.greatCell(), 64, 8192);
        GREAT_CHANCE = b.comment("Chance a region holds a Great Spout (0: none).").defineInRange("greatSpoutChance", d.greatChance(), 0.0, 1.0);
        GREAT_SEARCH = b.comment("Blocks from a region's centre searched for an island rim to stand a Great Spout beside.").defineInRange("greatSpoutSearch", d.greatSearch(), 16, 2048);
        GREAT_REACH = b.comment("Blocks round a Great Spout read for the island top it rises to.").defineInRange("greatSpoutReach", 12, 2, 16);
        RISE = b.comment("Speed a Tearspout lifts you where life is at least aliveLife, blocks a tick.").defineInRange("spoutRise", 0.6, 0.05, 2.0);
        RISE_QUIET = b.comment("Speed a Tearspout lifts you where the dragons above are gone (it never stops).").defineInRange("spoutRiseQuiet", 0.3, 0.05, 2.0);
        CATCH_FALL = b.comment("Blocks fallen before a Tearspout's catch is heard.").defineInRange("spoutCatchSoundFall", 3.0, 0.0, 64.0);
        SINK = b.comment("Speed you sink in a Tearspout while crouching, blocks a tick.").defineInRange("spoutSink", 0.15, 0.01, 1.0);
        ACCEL = b.comment("How fast a Tearspout brings you up to speed, blocks a tick per tick (a fall in is caught at once).").defineInRange("spoutAcceleration", 0.1, 0.01, 1.0);
        ALIVE_LIFE = b.comment("Life (from the dragons above, same x, z) at or above which the layer is alive: moss glows at 4, spouts run at spoutRise.")
                .defineInRange("aliveLife", 0.25, 0.0, 1.0);
        MOSS_FALL_CUT = b.comment("Share of fall damage Abyss Moss takes away when you land on it.").defineInRange("abyssMossFallCut", 0.8, 0.0, 1.0);
        HOARD_TRIES = b.comment("Spots per chunk tried for a Hoard Crystal vein on a slab's rim.").defineInRange("hoardVeinTries", 6, 0, 64);
        HOARD_CHANCE = b.comment("Chance a tried rim spot gets a vein (3x the island cores' rate).").defineInRange("hoardVeinChance", 0.3, 0.0, 1.0);
        POOL_CHANCE = b.comment("Chance a chunk with slab tops in it gets one small tear pool (one block deep, sealed slate floor).").defineInRange("poolChance", 0.35, 0.0, 1.0);
        POOL_MIN = b.comment("Narrowest slab-top tear pool, blocks.").defineInRange("poolWidthMin", 3, 1, 8);
        POOL_MAX = b.comment("Widest slab-top tear pool, blocks.").defineInRange("poolWidthMax", 5, 1, 8);
        D_MOSS_COVER = b.comment("Share of shoal tops Abyss Moss covers, in patches (End Stone and Void Slate stay the ground).").defineInRange("abyssMossCover", 0.22, 0.0, 1.0);
        D_MOSS_SCALE = b.comment("Size of the moss patches, blocks.").defineInRange("abyssMossPatchScale", 9.0, 1.0, 64.0);
        D_SPRAY_REACH = b.comment("Blocks round a spout's hole its spray keeps the moss thick (moss grows where the spray falls).").defineInRange("sprayMossReach", 6.0, 0.0, 16.0);
        D_SPRAY_COVER = b.comment("Share of slate the moss covers where a spout's spray falls thickest.").defineInRange("sprayMossCover", 0.75, 0.0, 1.0);
        D_TIDE_HEIGHT = b.comment("How high above the sea a sea stack's mossy tide line reaches, blocks (0: none).").defineInRange("tideMossHeight", 3, 0, 12);
        D_TIDE_SPRAY = b.comment("How far the tide line's moss leans from abyssMossCover toward sprayMossCover at the waterline (0: plain patches, 1: spray-thick); it thins upward.").defineInRange("tideMossSpray", 0.8, 0.0, 1.0);
        D_KEEL_COVER = b.comment("Share of a shoal's underside Abyss Moss creeps over, in patches: the glow that shows a keel's shape from below.").defineInRange("keelMossCover", 0.2, 0.0, 1.0);
        D_SCREE = b.comment("Share of the shoals' tops that lies broken, in patches of Cobbled Void Slate.").defineInRange("screeCover", 0.16, 0.0, 1.0);
        D_KEEL_CLIMB = b.comment("Most blocks up a drip spike the moss of a mossed keel climbs from its tip.").defineInRange("keelMossClimb", 4, 1, 16);
        D_CROWN_LIGHT = b.comment("Light a Tearspout's spray crown gives while the dragons above live (its column gives 7).").defineInRange("spoutCrownLight", 12, 1, 15);
        D_CROWN_DOME = b.comment("Blocks the middle of a spout's crown stands over its edge.").defineInRange("spoutCrownDome", 2, 0, 8);
        D_MOSS_LIGHT = b.comment("Light Abyss Moss gives while the dragons above live.").defineInRange("abyssMossLight", 6, 1, 15);
        D_MOSS_LIGHT_QUIET = b.comment("Light Abyss Moss gives once they are gone.").defineInRange("abyssMossLightQuiet", 2, 1, 15);
        D_NEEDLE_CHANCE = b.comment("Chance per chunk with shoal tops of each slate needle try (up to needlesPerChunk).").defineInRange("needleChance", 0.35, 0.0, 1.0);
        F_NEEDLES_MAX = b.comment("Most slate needles a chunk tries for.").defineInRange("needlesPerChunk", 2, 0, 8);
        F_NEEDLE_MIN = b.comment("Shortest slate needle, blocks.").defineInRange("needleHeightMin", 3, 1, 24);
        F_NEEDLE_MAX = b.comment("Tallest slate needle, blocks.").defineInRange("needleHeightMax", 9, 1, 24);
        D_CLUSTER_CHANCE = b.comment("Chance an open underside block of a shoal grows an Upfall Cluster (its field flips you up to walk the underside).")
                .defineInRange("upfallCrystalChance", 0.0008, 0.0, 0.1);
        D_VINE_CHANCE = b.comment("Chance an open underside block hangs Driftvine (at full seeded life; half of it where the dragons above are gone).")
                .defineInRange("driftvineChance", 0.012, 0.0, 0.5);
        F_VINE_MIN = b.comment("Shortest Driftvine under a shoal, blocks.").defineInRange("driftvineMin", 2, 1, 32);
        F_VINE_MAX = b.comment("Longest Driftvine under a shoal, blocks.").defineInRange("driftvineMax", 7, 1, 32);
        D_ROD_CHANCE = b.comment("Chance a drip spike's tip carries a downward End Rod (the deep's lights).").defineInRange("dripRodChance", 0.2, 0.0, 1.0);
        D_VINE_LIFE = b.comment("Share of the Driftvine chance that follows life (the rest hangs everywhere): 0.5 halves vines in a dead place.").defineInRange("driftvineLifeShare", 0.5, 0.0, 1.0);
        DeepLayer.Forms fd = DeepLayer.Forms.DEFAULT;
        b.comment("The deep layer's forms (reshaped 2026-12-21): shoals of overlapping lobes with terraced tops and an inverted mountain under them,",
                "sea stacks out of the tear sea (tethers where they reach a shoal), and small shards floating higher.").push("forms");
        F_LOBES_MIN = b.comment("Fewest lobes a shoal has (its body counts as one).").defineInRange("lobesMin", fd.lobesMin(), 1, 8);
        F_LOBES_MAX = b.comment("Most lobes a shoal has.").defineInRange("lobesMax", fd.lobesMax(), 1, 8);
        F_SPREAD = b.comment("How far a lobe's centre may stand from the body's, share of the body's radius.").defineInRange("lobeSpread", fd.lobeSpread(), 0.0, 1.5);
        F_STEP = b.comment("Greatest height a lobe's top steps down from the body's (up by half of it), blocks: the terraces.").defineInRange("lobeStep", fd.lobeStep(), 0.0, 16.0);
        F_TOP_NOISE = b.comment("How much a shoal's top rolls, blocks either way.").defineInRange("topNoise", fd.topNoise(), 0.0, 8.0);
        F_TOP_SCALE = b.comment("Size of the top's rolls, blocks.").defineInRange("topNoiseScale", fd.topNoiseScale(), 2.0, 128.0);
        F_TILT = b.comment("Steepest a shoal's top leans, blocks up per block across (an old shelf that broke and tipped).").defineInRange("tiltMax", fd.tiltMax(), 0.0, 1.0);
        F_KEEL_MIN = b.comment("Least depth of the inverted mountain under a shoal's middle, blocks under its body.").defineInRange("keelMin", fd.keelMin(), 0.0, 40.0);
        F_KEEL_MAX = b.comment("Greatest such depth.").defineInRange("keelMax", fd.keelMax(), 0.0, 40.0);
        F_DRIP_LEN = b.comment("Longest drip spike under a keel, blocks.").defineInRange("dripLength", fd.dripLength(), 0.0, 24.0);
        F_DRIP_SHARE = b.comment("Share of a keel's underside carrying drip spikes (0: none).").defineInRange("dripShare", fd.dripShare(), 0.0, 0.6);
        F_GREAT_CHANCE = b.comment("Chance a shoal is a great shoal.").defineInRange("greatShoalChance", fd.greatShoalChance(), 0.0, 1.0);
        F_GREAT_SCALE = b.comment("How much bigger a great shoal is (width, thickness and keel).").defineInRange("greatShoalScale", fd.greatShoalScale(), 1.0, 3.0);
        F_STACK_CELL = b.comment("Grid that may hold one sea stack per cell, blocks.").defineInRange("stackCell", fd.stackCell(), 8, 512);
        F_STACK_CHANCE = b.comment("Chance a stack cell holds a sea stack.").defineInRange("stackChance", fd.stackChance(), 0.0, 1.0);
        F_STACK_RMIN = b.comment("Least radius of a sea stack at the sea, blocks.").defineInRange("stackRadiusMin", fd.stackRadiusMin(), 1.0, 16.0);
        F_STACK_RMAX = b.comment("Greatest radius of a sea stack at the sea, blocks.").defineInRange("stackRadiusMax", fd.stackRadiusMax(), 1.0, 16.0);
        F_STACK_TOP_MIN = b.comment("Lowest top of a free sea stack, y.").defineInRange("stackTopMin", fd.stackTopMin(), -55.0, 0.0);
        F_STACK_TOP_MAX = b.comment("Highest top of a free sea stack, y (under a shoal it stops stackGap short of it).").defineInRange("stackTopMax", fd.stackTopMax(), -55.0, 0.0);
        F_STACK_GAP = b.comment("How far a free stack under a shoal stops short of its underside, blocks.").defineInRange("stackGap", fd.stackGap(), 0.0, 32.0);
        F_TETHER_BODY = b.comment("Least depth of shoal over a stack for it to become a tether (thin rims never get one), blocks.").defineInRange("tetherBody", fd.tetherBody(), 1.0, 32.0);
        F_TETHER_ROOT = b.comment("How far a tether climbs into its shoal's underside, blocks.").defineInRange("tetherRoot", fd.tetherRoot(), 0.0, 16.0);
        F_TETHER_FLARE = b.comment("How wide a tether flares into its shoal, as a share of its radius.").defineInRange("tetherFlare", fd.tetherFlare(), 0.0, 4.0);
        F_STACK_UNDER = b.comment("How far a stack under an island stays below the shoals' cap there, blocks.").defineInRange("stackUnderClear", fd.stackUnderClear(), 0.0, 32.0);
        F_TETHER = b.comment("Chance a stack under a shoal climbs into it as a tether, flaring into its keel.").defineInRange("tetherChance", fd.tetherChance(), 0.0, 1.0);
        F_SHARD_CHANCE = b.comment("Chance a shoal cell also holds a small floating shard (open void only).").defineInRange("shardChance", fd.shardChance(), 0.0, 1.0);
        F_SHARD_RMIN = b.comment("Smallest shard radius, blocks.").defineInRange("shardRadiusMin", fd.shardRadiusMin(), 1.0, 24.0);
        F_SHARD_RMAX = b.comment("Greatest shard radius, blocks.").defineInRange("shardRadiusMax", fd.shardRadiusMax(), 1.0, 24.0);
        F_SHARD_TOP_MIN = b.comment("Lowest shard top, y.").defineInRange("shardTopMin", fd.shardTopMin(), -54.0, -8.0);
        F_SHARD_TOP_MAX = b.comment("Highest shard top, y (keep it under the deep_shelf biome's top).").defineInRange("shardTopMax", fd.shardTopMax(), -54.0, -8.0);
        F_SHARD_CLEAR = b.comment("How far a shard floats clear above any shoal under it, blocks.").defineInRange("shardClear", fd.shardClear(), 0.0, 32.0);
        F_SPAN_CHANCE = b.comment("Chance two shoals near enough to each other are joined by a span: a slim bridge of rock, most of them broken in the middle (0: none).").defineInRange("spanChance", fd.spanChance(), 0.0, 1.0);
        F_SPAN_GAP_MIN = b.comment("Least gap between two shoals' rims for a span, blocks.").defineInRange("spanGapMin", fd.spanGapMin(), 1.0, 128.0);
        F_SPAN_GAP_MAX = b.comment("Greatest gap between two shoals' rims for a span, blocks.").defineInRange("spanGapMax", fd.spanGapMax(), 1.0, 128.0);
        F_SPAN_SLOPE = b.comment("Steepest a span climbs from one rim to the other, blocks up per block across.").defineInRange("spanSlope", fd.spanSlope(), 0.0, 1.0);
        F_SPAN_WIDTH = b.comment("Half the width of a span where it leaves a shoal, blocks (about half that in the middle).").defineInRange("spanWidth", fd.spanWidth(), 1.0, 12.0);
        F_SPAN_THICK = b.comment("Depth of a span where it leaves a shoal, blocks.").defineInRange("spanThick", fd.spanThick(), 1.0, 16.0);
        F_SPAN_SAG = b.comment("How far a span sags in the middle, share of its length.").defineInRange("spanSag", fd.spanSag(), 0.0, 0.3);
        F_SPAN_BROKEN = b.comment("Chance a span is broken in the middle, with a few pieces left to jump across on.").defineInRange("spanBroken", fd.spanBroken(), 0.0, 1.0);
        F_SPAN_BREAK = b.comment("Widest break in a span, share of its length.").defineInRange("spanBreakMax", fd.spanBreakMax(), 0.0, 0.7);
        F_HOLLOW = b.comment("Chance a shoal deep enough for one holds a hollow: a chamber in its middle, with a cleft running down into it from the shoal's top (0: none).").defineInRange("hollowChance", fd.hollowChance(), 0.0, 1.0);
        F_HOLLOW_MIN = b.comment("Least height of such a chamber, blocks (a shoal with less room holds none).").defineInRange("hollowHeightMin", fd.hollowHeightMin(), 3.0, 24.0);
        F_HOLLOW_MAX = b.comment("Greatest height of such a chamber, blocks.").defineInRange("hollowHeightMax", fd.hollowHeightMax(), 3.0, 24.0);
        F_HOLLOW_SLOPE = b.comment("How steeply the cleft climbs out of the chamber, blocks up per block across.").defineInRange("hollowSlope", fd.hollowSlope(), 0.2, 1.0);
        F_HOLLOW_HOARD = b.comment("Share of Hoard Crystal in the heap of broken slate in such a chamber's middle (0: no heap).").defineInRange("hollowHoardShare", 0.4, 0.0, 1.0);
        F_ARCH = b.comment("Chance two free sea stacks near enough to each other are joined by a stone arch (0: none).").defineInRange("archChance", fd.archChance(), 0.0, 1.0);
        F_ARCH_MOST = b.comment("Farthest two such stacks may stand apart, blocks (an arch only reaches the next stack cell).").defineInRange("archMost", fd.archMost(), 8.0, 128.0);
        F_ARCH_RISE = b.comment("How high an arch climbs over its stacks' tops, share of its length.").defineInRange("archRise", fd.archRise(), 0.0, 0.5);
        F_CEIL_SOFT = b.comment("Depth over which a shoal's top eases into its cap instead of being cut flat there, blocks (0: cut flat).").defineInRange("ceilingSoftness", fd.ceilingSoftness(), 0.0, 16.0);
        b.pop();
        BIOME_TOP = b.comment("Highest y the deep_shelf biome claims (it lies under every surface biome below this).").defineInRange("biomeTop", -8, -60, 40);
        BIOME_BOTTOM = b.comment("Lowest y the deep_shelf biome claims. Keep it above -61: the quart at the world's floor keeps the surface biome,",
                "since world gen asks a chunk's biome there for features placed without a height.").defineInRange("biomeBottom", -60, -60, 40);
        VEIL = b.comment("Client: draw the fog veil that hides the deep layer from the surface.").define("veil", true);
        VEIL_BOTTOM = b.comment("Client: the veil's lower face, y.").defineInRange("veilBottom", -6, -56, 60);
        VEIL_TOP = b.comment("Client: the veil's upper face, y.").defineInRange("veilTop", 8, -56, 60);
        VEIL_SAMPLES = b.comment("Client: points a pixel's view through the veil is worked out at (more: smoother into the distance, dearer).").defineInRange("veilSamples", 8, 1, 32);
        VEIL_OPACITY = b.comment("Client: how much of the layer the veil hides seen from above (1: all; a little less leaves a faint hint).").defineInRange("veilOpacity", 0.93, 0.0, 1.0);
        VEIL_FROM_BELOW = b.comment("Client: the veil's opacity looking up from inside the layer, as a share of veilOpacity (the islands show dim).")
                .defineInRange("veilFromBelow", 0.55, 0.0, 1.0);
        DEEP_FOG = b.comment("Client: how far you see inside the deep layer (below veilBottom), blocks.").defineInRange("deepFogEnd", 128, 8, 1024);
        D_FOG_NEAR = b.comment("Client: where the fog starts inside the deep layer, share of deepFogEnd.").defineInRange("deepFogStart", 0.3, 0.0, 0.95);
        FOG_HIGH = b.comment("Client: the deep layer's fog colour just under the veil, as 0xRRGGBB (default 0x14324A, deep blue).")
                .defineInRange("deepFogColor", 0x14324A, 0, 0xFFFFFF);
        FOG_SEA = b.comment("Client: the fog colour down at the tear sea, as 0xRRGGBB (default 0x1B4A57, a deep teal); it blends between the two by height.")
                .defineInRange("deepFogColorSea", 0x1B4A57, 0, 0xFFFFFF);
        D_CLOUDS = b.comment("Client: how much of a domain's storm clouds, far over the islands, still shows from inside the deep layer (0 none, 1 all).").defineInRange("deepCloudShow", 0.0, 0.0, 1.0);
        D_BLEND = b.comment("Client: blocks under veilBottom over which the deep layer's fog, sky and light ease in.").defineInRange("deepBlend", 6.0, 0.1, 64.0);
        D_LIGHT = b.comment("Client: a faint glow on dark rock while you are in the deep layer (0: none). Lit places barely change.").defineInRange("deepLight", 0.4, 0.0, 1.0);
        LIGHT_COLOR = b.comment("Client: the colour of that glow, as 0xRRGGBB (default 0x8FD6E2).").defineInRange("deepLightColor", 0x8FD6E2, 0, 0xFFFFFF);
        HangingWatersConfig.define(b);
        WaterKinConfig.define(b);
        HushedConfig.define(b);
        CragConfig.define(b);
        BoneShoalsConfig.define(b);
        b.pop();
        b.comment("The small cave biomes (plan Dec 21): chambers carved in big host islands, chosen by height as their own biome (docs/21),",
                "each with a way in from the surface. caves.minIslandHeight decides which islands are big enough. To make them commoner or rarer, change the",
                "chances in each kind's own section below.").push("caveBiomes");
        MIN_ISLAND_EXTRA = b.comment("Island height value a cave biome's host needs over caves.minIslandHeight, at the chamber's centre.")
                .defineInRange("hostHeightExtra", -4.0, -24.0, 80.0);
        RIM_ISLAND_EXTRA = b.comment("Island height value the host needs over caves.minIslandHeight all round the chamber's wall.")
                .defineInRange("hostRimHeightExtra", -12.0, -24.0, 80.0);
        EYRIE_CLEAR = b.comment("End blocks a cave biome keeps from an Eyrie (the dragon's nest and its pillars).").defineInRange("eyrieClearance", 480, 0, 8000);
        SATELLITE_CLEAR = b.comment("End blocks a cave biome keeps from a satellite's point (its arrival room and court).").defineInRange("satelliteClearance", 96, 0, 2048);
        WILD_CLEAR = b.comment("End blocks a chamber's wall keeps from a wild dragon's nest.").defineInRange("wildNestClearance", 64, 0, 2048);
        SITE_CLEAR = b.comment("Blocks a chamber's wall keeps from End cities, relays, Keeper dungeons, rift outposts, First wells and Big Spires (a Deep Breach has its own structureClearance).").defineInRange("structureClearance", 12, 0, 256);
        TREE_CLEAR = b.comment("Blocks between a cave biome's mouth and the farthest a chorus tree's or giant Duskcap's crown may reach, so the way in and its landmark stand in a glade.").defineInRange("mouthTreeClearance", 8, 0, 64);
        GEODE_CLEAR = b.comment("Blocks between a cave biome\'s room or way in, or a Keeper\'s dungeon, and the middle of the nearest End geode (one is about 9 blocks to its rim).").defineInRange("geodeClearance", 10, 0, 64);
        CRAGS_MIN = b.comment("Fewest crags standing round the mouth of a Weeping Grotto (Weeping Stone) or a Crystal Hollow (amethyst), so the way in shows from afar.").defineInRange("mouthCragsMin", 4, 0, 16);
        CRAGS_MAX = b.comment("Most crags round such a mouth.").defineInRange("mouthCragsMax", 6, 0, 16);
        CRAG_H_MIN = b.comment("Lowest crag, blocks.").defineInRange("mouthCragHeightMin", 2, 1, 16);
        CRAG_H_MAX = b.comment("Tallest crag, blocks.").defineInRange("mouthCragHeightMax", 6, 1, 16);
        MARK_H_MIN = b.comment("Lowest a cave biome's landmark stands over its way in (slate horn, giant amethyst, root arch, ring of fangs, Heartvein cage): what shows it from across an island, blocks.").defineInRange("landmarkHeightMin", 12, 1, 40);
        MARK_H_MAX = b.comment("Tallest such landmark, blocks (0: none stand, but for a Heart Hollow's cage).").defineInRange("landmarkHeightMax", 17, 0, 40);
        MARK_THICK = b.comment("A landmark's radius at its foot, blocks.").defineInRange("landmarkThickness", 2.2, 0.5, 6.0);
        FLOOR_THICK = b.comment("Solid island a cave biome's chamber keeps under its floor (where the island's underside comes nearer, the floor rises with it).").defineInRange("floorThickness", 4, 1, 20);
        SITE_TRIES = b.comment("Spots tried in each grid cell for one that fits a cave biome (big islands cover about 1% of the End, so few tries miss most of them); the cell's chance is kept.").defineInRange("siteTries", 100, 1, 1024);
        ROOF_THICK = b.comment("Solid island a chamber keeps over its roof (where the ground dips the roof sinks with it); the shaft is the one opening.").defineInRange("roofThickness", 6, 2, 30);
        FLOOR_SLACK = b.comment("Blocks more than floorThickness a room's floor is planned over the island's underside, for what bumps lie between the points looked at. With roofSlack: a room that finds no height between them inside its kind's floorY and chamberHeight ranges does not stand.").defineInRange("floorSlack", 1, 0, 20);
        ROOF_SLACK = b.comment("Blocks more than roofThickness its roof is planned under the island's top.").defineInRange("roofSlack", 1, 0, 20);
        b.pop();
        heart(b); // the rarest first: an earlier kind keeps its island where two would share one
        breach(b);
        lantern(b);
        crystal(b);
        grotto(b);
        air(b);
    }

    // ---- small cave biomes ----
    private static ModConfigSpec.DoubleValue MIN_ISLAND_EXTRA, RIM_ISLAND_EXTRA, MARK_THICK;
    private static ModConfigSpec.IntValue FLOOR_THICK, ROOF_THICK, FLOOR_SLACK, ROOF_SLACK, SITE_TRIES, EYRIE_CLEAR, SATELLITE_CLEAR, WILD_CLEAR, SITE_CLEAR, TREE_CLEAR, GEODE_CLEAR, CRAGS_MIN, CRAGS_MAX, CRAG_H_MIN, CRAG_H_MAX, MARK_H_MIN, MARK_H_MAX;

    /** One kind's shape keys, defined in its own section. */
    private record KindSpec(ModConfigSpec.IntValue cell, ModConfigSpec.IntValue rMin, ModConfigSpec.IntValue rMax, ModConfigSpec.DoubleValue zScale,
            ModConfigSpec.IntValue hMin, ModConfigSpec.IntValue hMax, ModConfigSpec.IntValue floorMin, ModConfigSpec.IntValue floorMax,
            ModConfigSpec.DoubleValue shaftR, ModConfigSpec.DoubleValue flare, ModConfigSpec.DoubleValue mouthR, ModConfigSpec.IntValue ledgeStep,
            Map<EndZones.Zone, ModConfigSpec.DoubleValue> chance, CaveSites.Kind dflt, Map<EndZones.Zone, Double> dfltChance,
            java.util.function.Supplier<CaveSites.Breach> breach) {
        CaveSites.Kind kind() {
            int a = get(rMin, dflt.rMin()), hl = get(hMin, dflt.hMin()), fl = get(floorMin, dflt.floorMin());
            return new CaveSites.Kind(dflt.id(), dflt.salt(), get(cell, dflt.cell()), a, Math.max(a, get(rMax, dflt.rMax())), get(zScale, dflt.zScale()), hl,
                    Math.max(hl, get(hMax, dflt.hMax())), fl, Math.max(fl, get(floorMax, dflt.floorMax())), get(shaftR, dflt.shaftR()), get(flare, dflt.flare()),
                    get(mouthR, dflt.mouthR()), get(ledgeStep, dflt.ledgeStep()), breach == null ? dflt.breach() : breach.get());
        }

        double chance(EndZones.Zone z) {
            var v = chance.get(z);
            return v == null ? 0 : get(v, dfltChance.getOrDefault(z, 0.0));
        }
    }

    private static final List<KindSpec> KINDS = new ArrayList<>();
    private static final Map<String, ModConfigSpec.DoubleValue> WALL_COVER = new java.util.HashMap<>();
    private static final Map<String, KindSpec> BY_ID = new java.util.HashMap<>();

    private static KindSpec kind(ModConfigSpec.Builder b, CaveSites.Kind d, Map<EndZones.Zone, Double> chances, String what) {
        return kind(b, d, chances, what, null);
    }

    private static KindSpec kind(ModConfigSpec.Builder b, CaveSites.Kind d, Map<EndZones.Zone, Double> chances, String what,
            java.util.function.Supplier<CaveSites.Breach> breach) {
        var cell = b.comment("Grid that may hold one " + what + " per cell, blocks (about one per island that fits).").defineInRange("cellSize", d.cell(), 64, 4096);
        var rMin = b.comment("Least chamber half-width, blocks.").defineInRange("chamberRadiusMin", d.rMin(), 4, 40);
        var rMax = b.comment("Greatest chamber half-width, blocks.").defineInRange("chamberRadiusMax", d.rMax(), 4, 40);
        var zs = b.comment("The chamber's depth as a share of its width (an oval).").defineInRange("chamberDepthShare", d.zScale(), 0.3, 1.0);
        var hMin = b.comment("Least chamber height, floor to roof, blocks.").defineInRange("chamberHeightMin", d.hMin(), 4, 60);
        var hMax = b.comment("Greatest chamber height, blocks.").defineInRange("chamberHeightMax", d.hMax(), 4, 60);
        var fMin = b.comment("Lowest chamber floor, y.").defineInRange("floorYMin", d.floorMin(), -40, 120);
        var fMax = b.comment("Highest chamber floor, y.").defineInRange("floorYMax", d.floorMax(), -40, 120);
        var sr = b.comment("The way in's shaft radius at the chamber, blocks.").defineInRange("shaftRadius", d.shaftR(), 1.0, 12.0);
        var fl = b.comment("How fast the shaft widens per block above the chamber's roof (0: straight).").defineInRange("shaftFlare", d.flare(), 0.0, 2.0);
        var mr = b.comment("The widest the shaft flares to at the surface, blocks.").defineInRange("mouthRadius", d.mouthR(), 1.0, 16.0);
        var ls = b.comment("Blocks between ledges in the shaft (0: none).").defineInRange("ledgeStep", d.ledgeStep(), 0, 16);
        Map<EndZones.Zone, ModConfigSpec.DoubleValue> ch = new EnumMap<>(EndZones.Zone.class);
        for (var e : chances.entrySet())
            ch.put(e.getKey(), b.comment("Chance per cell of one where the host is " + e.getKey().name().toLowerCase(java.util.Locale.ROOT) + ".")
                    .defineInRange("chance" + cap(e.getKey().name()), e.getValue(), 0.0, 1.0));
        if (d.breach() == null) WALL_COVER.put(d.id(), b.comment("How much of the chamber's walls, floor and roof is faced with the hollow's own stone and growth, as a share of its full dressing (0: bare End Stone and Void Slate).")
                .defineInRange("wallCover", 1.0, 0.0, 1.5));
        KindSpec k = new KindSpec(cell, rMin, rMax, zs, hMin, hMax, fMin, fMax, sr, fl, mr, ls, ch, d, chances, breach);
        KINDS.add(k);
        BY_ID.put(d.id(), k);
        return k;
    }

    private static String cap(String s) {
        return s.charAt(0) + s.substring(1).toLowerCase(java.util.Locale.ROOT);
    }

    /** Every cave biome kind, in priority order (earlier wins an island). */
    public static List<CaveSites.Kind> caveKinds() {
        List<CaveSites.Kind> out = new ArrayList<>();
        for (KindSpec k : KINDS) out.add(k.kind());
        if (out.isEmpty()) out.addAll(DEFAULT_KINDS);
        return out;
    }

    /** Kinds before the spec is built (unit tests, early world gen). */
    public static final List<CaveSites.Kind> DEFAULT_KINDS = new ArrayList<>();

    /** The chance a site of kind {@code id} stands where the host zone is {@code zone} (0: not a host). */
    public static double caveChance(String id, EndZones.Zone zone) {
        KindSpec k = BY_ID.get(id);
        if (k == null) return DEFAULT_CHANCES.getOrDefault(id, Map.of()).getOrDefault(zone, 0.0);
        return k.chance(zone);
    }

    private static final Map<String, Map<EndZones.Zone, Double>> DEFAULT_CHANCES = new java.util.HashMap<>();

    /** How much of its dressing the chamber of kind {@code id} wears ({@link io.github.rowena151.endoverhaul.under} CaveWalls). */
    public static double wallCover(String id) { return get(WALL_COVER.get(id), 1.0); }
    public static double caveHostHeightExtra() { return get(MIN_ISLAND_EXTRA, -4.0); }
    public static double caveHostRimHeightExtra() { return get(RIM_ISLAND_EXTRA, -12.0); }
    public static int caveEyrieClearance() { return get(EYRIE_CLEAR, 480); }
    public static int caveSatelliteClearance() { return get(SATELLITE_CLEAR, 96); }
    public static int caveWildNestClearance() { return get(WILD_CLEAR, 64); }
    public static int caveStructureClearance() { return get(SITE_CLEAR, 12); }
    public static int mouthTreeClearance() { return get(TREE_CLEAR, 8); }
    public static int caveGeodeClearance() { return get(GEODE_CLEAR, 10); }
    public static int landmarkHeightMin() { return get(MARK_H_MIN, 12); }
    public static int landmarkHeightMax() { int hi = get(MARK_H_MAX, 17); return hi <= 0 ? 0 : Math.max(landmarkHeightMin(), hi); }
    public static double landmarkThickness() { return get(MARK_THICK, 2.2); }
    public static int mouthCragsMin() { return get(CRAGS_MIN, 4); }
    public static int mouthCragsMax() { return Math.max(mouthCragsMin(), get(CRAGS_MAX, 6)); }
    public static int mouthCragHeightMin() { return get(CRAG_H_MIN, 2); }
    public static int mouthCragHeightMax() { return Math.max(mouthCragHeightMin(), get(CRAG_H_MAX, 6)); }
    public static int caveFloorThickness() { return get(FLOOR_THICK, 4); }
    public static int caveSiteTries() { return get(SITE_TRIES, 100); }
    public static int caveFloorSlack() { return get(FLOOR_SLACK, 1); }
    public static int caveRoofSlack() { return get(ROOF_SLACK, 1); }
    public static int caveRoofThickness() { return get(ROOF_THICK, 6); }

    // ---- Weeping Grotto ----
    public static final CaveSites.Kind GROTTO = new CaveSites.Kind("endoverhaul:weeping_grotto", 0x7E3A91C2D45B0E17L, 192, 15, 22, 0.8, 14, 20, 20, 24,
            2.0, 0.35, 4.5, 4);
    static final Map<EndZones.Zone, Double> GROTTO_CHANCE = Map.of(EndZones.Zone.WASTES, 0.36, EndZones.Zone.FEN, 0.85, EndZones.Zone.DEEP, 0.85, EndZones.Zone.SHELF, 0.45, EndZones.Zone.MARGIN, 0.6);
    private static ModConfigSpec.IntValue G_TERRACES_MIN, G_TERRACES_MAX, G_STALACTITES_MIN, G_STALACTITES_MAX, G_STALACTITE_LEN, G_FROGS_MIN, G_FROGS_MAX,
            G_DRIP_REACH, G_BROOD_CAP, G_BROOD_RANGE, G_SEALED_DEPTH;
    private static ModConfigSpec.IntValue G_DRIP_GAP;
    private static ModConfigSpec.DoubleValue G_POOL_GLOW, G_POOL_GLOW_QUIET, G_RIM_WEEPING, G_FROGLIGHT_ALIVE, G_FROGLIGHT_QUIET, G_DRIP, G_DRIP_SOUND, G_DRIP_QUIET, G_BROOD, G_ALIVE_POTENTIAL;

    private static ModConfigSpec.IntValue G_PILLARS_MIN, G_PILLARS_MAX;
    private static ModConfigSpec.DoubleValue G_STAL_R;
    private static ModConfigSpec.BooleanValue G_WEEP;
    private static ModConfigSpec.IntValue G_CASCADES, G_CUBES, G_CUBE_SIZE, G_SPAWN_MIN, G_SPAWN_MAX;
    private static ModConfigSpec.DoubleValue G_CASCADE_WIDTH, G_TENDRILS;

    private static void grotto(ModConfigSpec.Builder b) {
        b.comment("Weeping Grotto (plan Dec 21): a cave of still tear pools stepped like rimstone under the End Wastes, Breath Fen and Void Kelp",
                "Forest, a dripping Weeping Stone ceiling, frogs and cubes. Every pool floor is sealed stone: grotto tears never carry you home.").push("weepingGrotto");
        kind(b, GROTTO, GROTTO_CHANCE, "grotto");
        G_PILLARS_MIN = b.comment("Fewest pillars of dripstone standing from the stair to the roof.").defineInRange("pillarsMin", 2, 0, 12);
        G_PILLARS_MAX = b.comment("Most pillars.").defineInRange("pillarsMax", 4, 0, 12);
        G_STAL_R = b.comment("Radius of the thickest stalactites at the roof, blocks.").defineInRange("stalactiteRadius", 2.4, 0.5, 6.0);
        G_TERRACES_MIN = b.comment("Fewest terraces of the Weeping Stair, each 2 blocks below the last.").defineInRange("terracesMin", 5, 2, 10);
        G_TERRACES_MAX = b.comment("Most terraces.").defineInRange("terracesMax", 7, 2, 10);
        G_WEEP = b.comment("Whether tears pour from the horn's tip over a grotto's way in, down the shaft and into its pools: a tear-fall that carries you up and lets you down softly. (No horn, landmarkHeightMax 0: no fall.)").define("weepFalls", true);
        G_CASCADES = b.comment("Places on each terrace where the tears run over its lip into the pool below (0: every pool stands still). The Cistern lies behind the lowest.").defineInRange("cascades", 2, 0, 8);
        G_CASCADE_WIDTH = b.comment("Width of such a place, blocks.").defineInRange("cascadeWidth", 2.2, 0.5, 8.0);
        G_CUBES = b.comment("Tear Cubes that come up in a grotto's pools while a player is near (0: none). The drip buds small ones off them, which its frogs eat.").defineInRange("cubesMost", 2, 0, 16);
        G_CUBE_SIZE = b.comment("The size those cubes come up at (2 or more buds small ones).").defineInRange("cubeSize", 2, 1, 6);
        G_SPAWN_MIN = b.comment("Nearest a frog or cube comes up to a player in a grotto, blocks (a grotto is one room, some 40 across).").defineInRange("spawnNearest", 8, 0, 48);
        G_SPAWN_TRIES = b.comment("Columns looked at for a pool each time something may come up in a grotto: its pools cover little of the ground.").defineInRange("spawnTries", 40, 1, 512);
        G_SPAWN_MAX = b.comment("Farthest, blocks.").defineInRange("spawnFarthest", 24, 1, 64);
        G_TENDRILS = b.comment("Share of the Void Kelp Forest's tendrils over a cave's room that hang into it; the rest hang under the island.").defineInRange("roomTendrils", 0.2, 0.0, 1.0);
        G_STALACTITES_MIN = b.comment("Fewest stalactites, most of them round the shaft's foot.").defineInRange("stalactitesMin", 12, 0, 64);
        G_STALACTITES_MAX = b.comment("Most stalactites.").defineInRange("stalactitesMax", 20, 0, 64);
        G_STALACTITE_LEN = b.comment("Longest stalactite, blocks.").defineInRange("stalactiteLength", 8, 1, 20);
        G_FROGLIGHT_ALIVE = b.comment("Share of pool rims set with Void Froglights where the dragons round the grotto would give life (world gen).").defineInRange("rimFroglightsAlive", 0.0, 0.0, 1.0);
        G_FROGLIGHT_QUIET = b.comment("Share of pool rims set with froglights elsewhere.").defineInRange("rimFroglightsQuiet", 0.0, 0.0, 1.0);
        G_POOL_GLOW = b.comment("Share of pool floor set with Void Froglights, their light coming up through the tears, where the grotto is alive.").defineInRange("poolGlowAlive", 0.16, 0.0, 1.0);
        G_POOL_GLOW_QUIET = b.comment("Share of pool floor set with froglights elsewhere.").defineInRange("poolGlowQuiet", 0.07, 0.0, 1.0);
        G_RIM_WEEPING = b.comment("Share of pool rims that are Weeping Stone, wet through (the rest is Void Slate).").defineInRange("rimWeepingShare", 0.35, 0.0, 1.0);
        G_ALIVE_POTENTIAL = b.comment("The world-gen life potential (from the dragons' domains) at or above which a grotto is dressed alive.").defineInRange("alivePotential", 0.25, 0.0, 1.0);
        G_FROGS_MIN = b.comment("Fewest Tear Frogs set in a grotto at world gen (they stay: grotto frogs never fade). With fewer left, one comes back at a time while a player is near.").defineInRange("frogsMin", 2, 0, 16);
        G_FROGS_MAX = b.comment("Most Tear Frogs set in a grotto at world gen.").defineInRange("frogsMax", 4, 0, 16);
        G_DRIP = b.comment("Chance per random tick a Weeping Stone drips a level of Void Tears into a cauldron below (about one bottle per 7-8 minutes).").defineInRange("dripChance", 0.15, 0.0, 1.0);
        G_DRIP_SOUND = b.comment("Share of the Void Tears falling close by that are heard to land.").defineInRange("dripSoundShare", 0.33, 0.0, 1.0);
        G_DRIP_GAP = b.comment("Longest wait between one heard drip and the next, ticks: each wait is drawn anew, from a sixth of it up. 0: no wait.").defineInRange("dripSoundGap", 18, 0, 200);
        G_DRIP_QUIET = b.comment("The drip chance where the dragons above are gone, as a share of dripChance.").defineInRange("dripQuietShare", 0.25, 0.0, 1.0);
        G_DRIP_REACH = b.comment("Blocks under a Weeping Stone a cauldron or a brood pool may be.").defineInRange("dripReach", 10, 1, 32);
        G_BROOD = b.comment("Chance per random tick a drip into a one-deep tear pool with a size-2-or-bigger Tear Cube in it buds a tiny cube (brood pool).").defineInRange("broodChance", 0.25, 0.0, 1.0);
        G_BROOD_CAP = b.comment("A brood pool buds no cube while this many Tear Cubes are within broodRange.").defineInRange("broodCap", 4, 0, 32);
        G_BROOD_RANGE = b.comment("Blocks round a brood pool its cube cap counts.").defineInRange("broodRange", 8, 1, 32);
        G_SEALED_DEPTH = b.comment("Tears up to this deep on a sealing floor (Void Slate, Weeping Stone: tag endoverhaul:seals_tears), above the sea, are a sealed pool:",
                "you swim in them and are never carried home. Deeper or on any other floor, tears carry you home as before.").defineInRange("sealedPoolDepth", 4, 1, 16);
        b.pop();
    }

    public static boolean grottoWeepFalls() { return get(G_WEEP, true); }
    public static int grottoCascades() { return get(G_CASCADES, 2); }
    public static double grottoCascadeWidth() { return get(G_CASCADE_WIDTH, 2.2); }
    public static int grottoCubes() { return get(G_CUBES, 2); }
    public static int grottoCubeSize() { return get(G_CUBE_SIZE, 2); }
    public static int grottoSpawnMin() { return get(G_SPAWN_MIN, 8); }
    public static int grottoSpawnTries() { return get(G_SPAWN_TRIES, 40); }
    public static int grottoSpawnMax() { return Math.max(grottoSpawnMin() + 1, get(G_SPAWN_MAX, 24)); }
    public static double roomTendrils() { return get(G_TENDRILS, 0.2); }
    public static int grottoTerracesMin() { return get(G_TERRACES_MIN, 5); }
    public static int grottoTerracesMax() { return Math.max(grottoTerracesMin(), get(G_TERRACES_MAX, 7)); }
    public static int grottoPillarsMin() { return get(G_PILLARS_MIN, 2); }
    public static int grottoPillarsMax() { return Math.max(grottoPillarsMin(), get(G_PILLARS_MAX, 4)); }
    public static double grottoStalactiteRadius() { return get(G_STAL_R, 2.4); }
    public static int grottoStalactitesMin() { return get(G_STALACTITES_MIN, 12); }
    public static int grottoStalactitesMax() { return Math.max(grottoStalactitesMin(), get(G_STALACTITES_MAX, 20)); }
    public static int grottoStalactiteLength() { return get(G_STALACTITE_LEN, 8); }
    public static double grottoFroglightAlive() { return get(G_FROGLIGHT_ALIVE, 0.0); }
    public static double grottoFroglightQuiet() { return get(G_FROGLIGHT_QUIET, 0.0); }
    public static double grottoPoolGlow(boolean alive) { return alive ? get(G_POOL_GLOW, 0.16) : get(G_POOL_GLOW_QUIET, 0.07); }
    public static double grottoRimWeeping() { return get(G_RIM_WEEPING, 0.35); }
    public static double grottoAlivePotential() { return get(G_ALIVE_POTENTIAL, 0.25); }
    public static int grottoFrogsMin() { return get(G_FROGS_MIN, 2); }
    public static int grottoFrogsMax() { return Math.max(grottoFrogsMin(), get(G_FROGS_MAX, 4)); }
    public static double weepingDripChance() { return get(G_DRIP, 0.15); }
    public static double tearDripSoundShare() { return get(G_DRIP_SOUND, 0.33); }
    public static int tearDripSoundGap() { return get(G_DRIP_GAP, 18); }
    public static double weepingDripQuietShare() { return get(G_DRIP_QUIET, 0.25); }
    public static int weepingDripReach() { return get(G_DRIP_REACH, 10); }
    public static double broodChance() { return get(G_BROOD, 0.25); }
    public static int broodCap() { return get(G_BROOD_CAP, 4); }
    public static int broodRange() { return get(G_BROOD_RANGE, 8); }
    public static int sealedPoolDepth() { return get(G_SEALED_DEPTH, 4); }

    // ---- Lantern Hollow ----
    public static final CaveSites.Kind LANTERN = new CaveSites.Kind("endoverhaul:lantern_hollow", 0x3B9E5D17C40A6F21L, 192, 16, 20, 0.85, 20, 26, 18, 25,
            1.5, 0.45, 6.0, 4);
    static final Map<EndZones.Zone, Double> LANTERN_CHANCE = Map.of(EndZones.Zone.GROVE, 0.95, EndZones.Zone.MUSHROOM, 0.95, EndZones.Zone.MARGIN, 0.35);
    private static ModConfigSpec.IntValue L_SCATTER, L_ROOST_DROP, L_ROOSTS_MIN, L_ROOSTS_MAX, L_CAPACITY, L_BASE_LIGHT, L_LIGHT_PER_MOTH, L_SHEAR_DUST, L_CALM_LIGHT, L_CALM_REACH,
            L_HATCH_FLOWER, L_MOTH_CAP, L_MOTH_CAP_RANGE, L_ROOST_SEARCH, L_ROOST_TICK, L_GARDEN_MIN, L_GARDEN_MAX, L_PLANTS_MIN, L_PLANTS_MAX,
            L_GARDEN_PATCHES_MIN, L_GARDEN_PATCHES_MAX, L_PLANT_SPACING, L_ROOST_SPACING, L_ROOST_PULL,
            L_MOUTH_RANGE, L_MOUTH_PLANTS, L_CRAWLERS_QUIET, L_VINE_MAX, L_OUT_ALIVE, L_OUT_QUIET, L_STAY, L_COMPANY_RANGE, L_RESTOCK, L_STALL, L_SACS_QUIET, L_SACS_ALIVE, L_SAC_HEIGHT,
            L_LEAD_MOTHS, L_LEAD_MOST, L_LEAD_AFTER, L_LEAD_REST, L_LEAD_RANGE, G_SPAWN_TRIES;
    private static ModConfigSpec.DoubleValue L_LEAD_AHEAD, L_LEAD_SPEED, L_LEAD_THERE;
    private static ModConfigSpec.DoubleValue L_FLUE_SPEED, L_CAPS, L_FLUTTER, L_ALIVE_POTENTIAL, L_QUIET_SHARE, L_MOUTH_LITTER, L_GARDEN_SHARE, L_GARDEN_LEAVES;

    private static ModConfigSpec.BooleanValue L_OPEN_FLOWERS, L_FLUE_VINE;

    private static ModConfigSpec.IntValue L_ROOTS_MIN, L_ROOTS_MAX, L_ROOTLETS;
    private static ModConfigSpec.DoubleValue L_ROOT_THICK;

    private static void lantern(ModConfigSpec.Builder b) {
        b.comment("Lantern Hollow (plan Dec 21): a domed moth cavern under the Chorus Grove and Duskcap Forest, lit by Moth Roosts, a chorus garden",
                "under a flue that flares, ragged and overgrown, into the island top. At night the moths fly up the flue; by day they come home.").push("lanternHollow");
        kind(b, LANTERN, LANTERN_CHANCE, "hollow");
        L_ROOTS_MIN = b.comment("Fewest great chorus roots arching from the roof down along the dome to the floor.").defineInRange("rootsMin", 5, 0, 16);
        L_ROOTS_MAX = b.comment("Most great roots.").defineInRange("rootsMax", 8, 0, 16);
        L_ROOT_THICK = b.comment("How thick a great root is where it breaks through the roof, radius in blocks.").defineInRange("rootThickness", 1.3, 0.5, 5.0);
        L_ROOTLETS = b.comment("Thin rootlets tried for hanging from the roof.").defineInRange("rootlets", 24, 0, 128);
        L_ROOSTS_MIN = b.comment("Fewest Moth Roosts hung from a hollow's ceiling.").defineInRange("roostsMin", 10, 0, 32);
        L_ROOSTS_MAX = b.comment("Most Moth Roosts.").defineInRange("roostsMax", 14, 0, 32);
        L_CAPACITY = b.comment("Chorus Moths a roost holds (at most 3).").defineInRange("roostCapacity", 3, 1, 3);
        L_BASE_LIGHT = b.comment("Light of an empty roost.").defineInRange("roostBaseLight", 5, 0, 15);
        L_LIGHT_PER_MOTH = b.comment("Light each moth inside adds (a full roost: 5 + 3 x 3 = 14, which Seam Crawlers never step into).").defineInRange("roostLightPerMoth", 3, 0, 5);
        L_SHEAR_DUST = b.comment("Moth Dust a full roost (5 dust) gives to shears when calmed.").defineInRange("roostShearDust", 3, 0, 16);
        L_CALM_LIGHT = b.comment("Block light under a roost that calms it (End Rod, Void Froglight, a lit Duskcap).").defineInRange("calmLight", 10, 1, 15);
        L_CALM_REACH = b.comment("Blocks under a roost the calming light may be.").defineInRange("calmReach", 3, 1, 8);
        L_HATCH_FLOWER = b.comment("Blocks round a roost a chorus flower must be for it to hatch.").defineInRange("hatchFlowerRange", 8, 1, 32);
        L_MOTH_CAP = b.comment("A roost hatches nothing while this many Chorus Moths are within mothCapRange.").defineInRange("mothCap", 8, 0, 64);
        L_MOTH_CAP_RANGE = b.comment("Blocks round a roost the moth cap counts.").defineInRange("mothCapRange", 16, 1, 64);
        L_ROOST_SEARCH = b.comment("Blocks a moth looks for a roost with room, to go home to by day or to settle a new hatchling in.").defineInRange("roostSearch", 24, 1, 64);
        L_ROOST_TICK = b.comment("Ticks between a roost's checks (night release, hatching).").defineInRange("roostTickInterval", 200, 20, 6000);
        L_GARDEN_MIN = b.comment("Least radius of the chorus garden under the flue.").defineInRange("gardenRadiusMin", 5, 1, 16);
        L_GARDEN_MAX = b.comment("Greatest radius of the chorus garden.").defineInRange("gardenRadiusMax", 7, 1, 16);
        L_PLANTS_MIN = b.comment("Fewest chorus plants in the garden.").defineInRange("gardenPlantsMin", 8, 0, 32);
        L_PLANTS_MAX = b.comment("Most chorus plants in the garden.").defineInRange("gardenPlantsMax", 12, 0, 32);
        L_GARDEN_SHARE = b.comment("The garden's radius as a share of the dome's (at least gardenRadiusMin..Max): it spreads over the floor.")
                .defineInRange("gardenFloorShare", 0.55, 0.0, 1.0);
        L_GARDEN_PATCHES_MIN = b.comment("Fewest small litter patches, each with a chorus plant, out on the floor beyond the garden.").defineInRange("gardenPatchesMin", 3, 0, 16);
        L_GARDEN_PATCHES_MAX = b.comment("Most such patches.").defineInRange("gardenPatchesMax", 5, 0, 16);
        L_GARDEN_LEAVES = b.comment("Share of the garden's floor strewn with fallen Chorus Litter (twice this when quiet).").defineInRange("gardenLitterShare", 0.22, 0.0, 1.0);
        L_PLANT_SPACING = b.comment("Least blocks between two of the garden's chorus plants.").defineInRange("gardenPlantSpacing", 3, 1, 16);
        L_ROOST_SPACING = b.comment("Least blocks between two Moth Roosts on the ceiling.").defineInRange("roostSpacing", 4, 1, 16);
        L_ROOST_PULL = b.comment("Where a roost's planned spot lies under an uncut part of the dome (the island's underside rises there), it moves this many times toward the hollow's middle, a quarter of the way each time, looking for the cut ceiling.").defineInRange("roostPullSteps", 3, 0, 3);
        L_ROOST_DROP = b.comment("Longest twig (Chorus Fence) a Moth Roost hangs on under the ceiling, blocks: the lanterns hang at every height (0: all against the roof).").defineInRange("roostDropMax", 13, 0, 24);
        L_CAPS = b.comment("Share of the garden's litter that carries a lit Duskcap (twice this in the Duskcap Forest).").defineInRange("gardenDuskcapShare", 0.05, 0.0, 1.0);
        L_FLUTTER = b.comment("Chance each roost with moths also has one flying about it when the hollow is made; it stays (a full roost has no room for it).").defineInRange("flutterShare", 0.7, 0.0, 1.0);
        L_OPEN_FLOWERS = b.comment("Whether the garden's chorus flowers stay in bloom: set open, and a flower at its last bloom inside a Lantern Hollow neither grows nor withers.").define("openFlowers", true);
        L_MOUTH_RANGE = b.comment("Blocks round the flue's mouth the moths' extra chorus grows.").defineInRange("mouthChorusRange", 10, 0, 32);
        L_MOUTH_PLANTS = b.comment("Extra chorus plants round the mouth (the moths' work by day).").defineInRange("mouthChorusPlants", 5, 0, 32);
        L_MOUTH_LITTER = b.comment("Share of the mouth's lip edged with Chorus Litter (or Duskcaps in the Duskcap Forest): a ragged, overgrown rim.").defineInRange("mouthLitterShare", 0.7, 0.0, 1.0);
        L_FLUE_VINE = b.comment("Whether a Driftvine hangs down the flue to the garden, from a chorus root over the mouth: the way out on foot.").define("flueVine", true);
        L_VINE_MAX = b.comment("Longest vine hanging down the flue's walls from the lip.").defineInRange("flueVineLength", 6, 0, 24);
        L_ALIVE_POTENTIAL = b.comment("The life at or above which a hollow is alive: by the world-gen potential when it is dressed (full lit roosts, a flowering garden), by the life there now when its roosts fill up again.").defineInRange("alivePotential", 0.25, 0.0, 1.0);
        L_QUIET_SHARE = b.comment("Share of roosts in a quiet hollow that hold a single moth; the rest are empty and dark.").defineInRange("quietRoostShare", 0.33, 0.0, 1.0);
        L_CRAWLERS_QUIET = b.comment("Seam Crawlers set under the dark roosts of a quiet hollow at world gen.").defineInRange("quietCrawlers", 2, 0, 16);
        L_SACS_QUIET = b.comment("Crawler Sacs in the walls of a quiet hollow: its Seam Crawlers hatch from them.").defineInRange("quietSacs", 5, 0, 32);
        L_SACS_ALIVE = b.comment("Crawler Sacs in the walls of a hollow with life (its lit roosts keep most of them shut).").defineInRange("aliveSacs", 2, 0, 32);
        L_SAC_HEIGHT = b.comment("A hollow's Crawler Sacs sit from 2 blocks over the floor up to this many higher.").defineInRange("sacHeight", 6, 1, 16);
        L_FLUE_SPEED = b.comment("Blocks a tick a moth flies up or down a hollow's flue.").defineInRange("mothFlueSpeed", 0.22, 0.05, 1.0);
        L_STALL = b.comment("Ticks a moth on its way in or out may get no nearer before it gives up and tries again later.").defineInRange("mothStallTicks", 60, 10, 1200);
        L_OUT_ALIVE = b.comment("Moths kept fluttering in a hollow with life, day and night, while a player is near (its roosts let them out one at a time).").defineInRange("mothsOutAlive", 18, 0, 64);
        L_OUT_QUIET = b.comment("The same in a quiet hollow.").defineInRange("mothsOutQuiet", 5, 0, 64);
        L_STAY = b.comment("Least ticks such a moth stays out before it goes home by day (at most twice this).").defineInRange("mothStayTicks", 2400, 20, 72000);
        L_SCATTER = b.comment("Ticks moths scattered from a roost by shears or fire stay out before they look for a way home.").defineInRange("roostScatterTicks", 600, 0, 72000);
        L_COMPANY_RANGE = b.comment("Blocks from a roost a player must be for it to let a moth out to flutter.").defineInRange("mothCompanyRange", 64, 1, 256);
        L_LEAD_MOTHS = b.comment("Moths circling a light in a player's hand before they fly ahead and lead the way: to a hollow's niche, then to the nearest kind of cave the player has not been in (0: they only circle).").defineInRange("leadMoths", 3, 0, 32);
        L_LEAD_MOST = b.comment("Most moths that join in while they lead.").defineInRange("leadMost", 9, 1, 64);
        L_LEAD_AFTER = b.comment("Ticks they circle first.").defineInRange("leadAfter", 100, 0, 72000);
        L_LEAD_REST = b.comment("Ticks after they have led someone to a cave before they lead them on.").defineInRange("leadRest", 1200, 0, 72000);
        L_LEAD_RANGE = b.comment("Farthest cave they know the way to, blocks.").defineInRange("leadRange", 1600, 64, 10000);
        L_LEAD_AHEAD = b.comment("Blocks ahead of the light they fly.").defineInRange("leadAhead", 8.0, 2.0, 16.0);
        L_LEAD_SPEED = b.comment("Fastest they fly while they lead, blocks a tick (a sprint is 0.28).").defineInRange("leadSpeed", 0.45, 0.05, 2.0);
        L_LEAD_THERE = b.comment("Blocks from the edge of a cave's way in at which they have led you there.").defineInRange("leadThere", 5.0, 0.0, 32.0);
        L_RESTOCK = b.comment("Average ticks a hollow's roost takes by day to make up for one lost moth: up to its full count where there is life now, one moth in quietRoostShare of the roosts where there is not.")
                .defineInRange("roostRestockTicks", 600, 20, 1000000);
        b.pop();
    }

    public static int roostDropMax() { return get(L_ROOST_DROP, 13); }
    public static double gardenDuskcapShare() { return get(L_CAPS, 0.05); }
    public static double roostFlutterShare() { return get(L_FLUTTER, 0.7); }
    public static int lanternRootsMin() { return get(L_ROOTS_MIN, 5); }
    public static int lanternRootsMax() { return Math.max(lanternRootsMin(), get(L_ROOTS_MAX, 8)); }
    public static double lanternRootThickness() { return get(L_ROOT_THICK, 1.3); }
    public static int lanternRootlets() { return get(L_ROOTLETS, 24); }
    public static boolean gardenOpenFlowers() { return get(L_OPEN_FLOWERS, true); }
    public static int roostsMin() { return get(L_ROOSTS_MIN, 10); }
    public static int roostsMax() { return Math.max(roostsMin(), get(L_ROOSTS_MAX, 14)); }
    public static int roostCapacity() { return get(L_CAPACITY, 3); }
    public static int roostBaseLight() { return get(L_BASE_LIGHT, 5); }
    public static int roostLightPerMoth() { return get(L_LIGHT_PER_MOTH, 3); }
    public static int roostShearDust() { return get(L_SHEAR_DUST, 3); }
    public static int roostCalmLight() { return get(L_CALM_LIGHT, 10); }
    public static int roostCalmReach() { return get(L_CALM_REACH, 3); }
    public static int roostHatchFlowerRange() { return get(L_HATCH_FLOWER, 8); }
    public static int roostMothCap() { return get(L_MOTH_CAP, 8); }
    public static int roostMothCapRange() { return get(L_MOTH_CAP_RANGE, 16); }
    public static int roostSearch() { return get(L_ROOST_SEARCH, 24); }
    public static int roostTickInterval() { return get(L_ROOST_TICK, 200); }
    public static int gardenRadiusMin() { return get(L_GARDEN_MIN, 5); }
    public static int gardenRadiusMax() { return Math.max(gardenRadiusMin(), get(L_GARDEN_MAX, 7)); }
    public static int gardenPlantsMin() { return get(L_PLANTS_MIN, 8); }
    public static int gardenPlantsMax() { return Math.max(gardenPlantsMin(), get(L_PLANTS_MAX, 12)); }
    public static double gardenFloorShare() { return get(L_GARDEN_SHARE, 0.55); }
    public static int gardenPatchesMin() { return get(L_GARDEN_PATCHES_MIN, 3); }
    public static int gardenPatchesMax() { return Math.max(gardenPatchesMin(), get(L_GARDEN_PATCHES_MAX, 5)); }
    public static double gardenLitterShare() { return get(L_GARDEN_LEAVES, 0.22); }
    public static int gardenPlantSpacing() { return get(L_PLANT_SPACING, 3); }
    public static int roostSpacing() { return get(L_ROOST_SPACING, 4); }
    public static int roostPullSteps() { return get(L_ROOST_PULL, 3); }
    public static int mouthChorusRange() { return get(L_MOUTH_RANGE, 10); }
    public static int mouthChorusPlants() { return get(L_MOUTH_PLANTS, 5); }
    public static double mouthLitterShare() { return get(L_MOUTH_LITTER, 0.7); }
    public static boolean flueVine() { return get(L_FLUE_VINE, true); }
    public static int flueVineLength() { return get(L_VINE_MAX, 6); }
    public static double lanternAlivePotential() { return get(L_ALIVE_POTENTIAL, 0.25); }
    public static double lanternQuietShare() { return get(L_QUIET_SHARE, 0.33); }
    public static int lanternQuietSacs() { return get(L_SACS_QUIET, 5); }
    public static int lanternAliveSacs() { return get(L_SACS_ALIVE, 2); }
    public static int lanternSacHeight() { return get(L_SAC_HEIGHT, 6); }
    public static int mothStallTicks() { return get(L_STALL, 60); }
    public static double mothFlueSpeed() { return get(L_FLUE_SPEED, 0.22); }
    public static int mothsOutAlive() { return get(L_OUT_ALIVE, 18); }
    public static int mothsOutQuiet() { return get(L_OUT_QUIET, 5); }
    public static int mothStayTicks() { return get(L_STAY, 2400); }
    public static int roostScatterTicks() { return get(L_SCATTER, 600); }
    public static int roostCompanyRange() { return get(L_COMPANY_RANGE, 64); }
    public static int leadMoths() { return get(L_LEAD_MOTHS, 3); }
    public static int leadMost() { return get(L_LEAD_MOST, 9); }
    public static int leadAfter() { return get(L_LEAD_AFTER, 100); }
    public static int leadRest() { return get(L_LEAD_REST, 1200); }
    public static int leadRange() { return get(L_LEAD_RANGE, 1600); }
    public static double leadAhead() { return get(L_LEAD_AHEAD, 8.0); }
    public static double leadSpeed() { return get(L_LEAD_SPEED, 0.45); }
    public static double leadThere() { return get(L_LEAD_THERE, 5.0); }
    public static int roostRestockTicks() { return get(L_RESTOCK, 600); }
    public static int lanternQuietCrawlers() { return get(L_CRAWLERS_QUIET, 2); }

    // ---- Crystal Hollow ----
    public static final CaveSites.Kind CRYSTAL = new CaveSites.Kind("endoverhaul:crystal_hollow", 0x6C1F0B93AE5D2741L, 192, 15, 21, 0.75, 17, 24, 20, 25,
            1.5, 0.35, 4.0, 0);
    static final Map<EndZones.Zone, Double> CRYSTAL_CHANCE = Map.of(EndZones.Zone.WASTES, 0.42, EndZones.Zone.OBSIDIAN, 0.85, EndZones.Zone.SHELF, 0.7);
    private static ModConfigSpec.IntValue C_NESTS_MIN, C_NESTS_MAX, C_DWELLERS_MIN, C_DWELLERS_MAX, C_BRANCHES, C_BRANCH_MIN, C_BRANCH_MAX,
            C_LIP_MIN, C_LIP_MAX, C_VENT_WEBS_MIN, C_VENT_WEBS_MAX, C_HUSH_RANGE, C_HUSH_TICKS, C_DULL_TICKS, C_CHOIR_RANGE, C_CHOIR_COOLDOWN, C_CHOIR_MIN,
            C_CHIME_RANGE, C_TEND_INTERVAL, C_NEST_CROWD, C_NEST_CAP, C_NEST_RANGE, C_BREED_COUNT, C_BREED_COOLDOWN, C_EGG_HATCH, C_NEST_STRING_MIN, C_NEST_STRING_MAX,
            C_NEST_SHARD_MAX, C_XP;
    private static ModConfigSpec.DoubleValue C_WALL_CLUSTERS, C_ALIVE, C_CALCITE, C_POOL, C_QUIET_WEBS, C_HEALTH, C_DAMAGE, C_ARMOR, C_SPEED, C_NEST_HATCH, C_QUIET_HATCH;

    private static ModConfigSpec.IntValue C_BIG_MIN, C_BIG_MAX, C_LEAN_MIN, C_LEAN_MAX;
    private static ModConfigSpec.DoubleValue C_BIG_LMIN, C_BIG_LMAX, C_BIG_RMIN, C_BIG_RMAX, C_BIG_HANG, C_BIG_FACES;

    private static ModConfigSpec.IntValue CH_LEAST_BLOCKS, CH_OPENING, CH_ANSWER, CH_SEEN, CH_FADE, CH_LEAST, CH_HOLD, CH_BEAT, CH_REST, CH_SLEEP, CH_BUDS;
    private static ModConfigSpec.DoubleValue CH_SONG_GLOW, CH_SHARE, CH_MURMUR, CH_MURMUR_GLOW, CH_WAVE_SPEED, CH_WAVE_LENGTH, CH_FRONT, CH_STAY;

    private static void crystal(ModConfigSpec.Builder b) {
        b.comment("Crystal Hollow (plan Dec 21): an amethyst crawler forest under big End Wastes and Obsidian Wastes islands: the Choir Tree, giant",
                "leaning crystals, Chime Nests in calcite pods and the Chime Crawlers that tend the amethyst. Crystals ignore dragon life.").push("crystalHollow");
        kind(b, CRYSTAL, CRYSTAL_CHANCE, "hollow");
        C_BIG_MIN = b.comment("Fewest giant crystals: six-sided Amethyst prisms leaning out of the floor and roof.").defineInRange("crystalsMin", 6, 0, 48);
        C_BIG_MAX = b.comment("Most giant crystals.").defineInRange("crystalsMax", 9, 0, 48);
        C_BIG_LMIN = b.comment("Shortest giant crystal, blocks.").defineInRange("crystalLengthMin", 7.0, 1.0, 40.0);
        C_BIG_LMAX = b.comment("Longest giant crystal, blocks (it may cross the room).").defineInRange("crystalLengthMax", 20.0, 1.0, 40.0);
        C_BIG_RMIN = b.comment("Thinnest giant crystal's radius, blocks (the longest are the thickest).").defineInRange("crystalRadiusMin", 0.7, 0.5, 5.0);
        C_BIG_RMAX = b.comment("Thickest giant crystal's radius, blocks.").defineInRange("crystalRadiusMax", 1.6, 0.5, 5.0);
        C_LEAN_MIN = b.comment("Least a giant crystal leans off upright, degrees.").defineInRange("crystalLeanMin", 18, 0, 85);
        C_LEAN_MAX = b.comment("Most a giant crystal leans off upright, degrees.").defineInRange("crystalLeanMax", 50, 0, 85);
        C_BIG_HANG = b.comment("Share of the giant crystals that hang from the roof.").defineInRange("crystalHangShare", 0.3, 0.0, 1.0);
        C_BIG_FACES = b.comment("Chance an open block against a giant crystal holds a cluster or bud growing from its face.").defineInRange("crystalFaceClusters", 0.05, 0.0, 1.0);
        C_BRANCHES = b.comment("Boughs of the Choir Tree's crown, arching from its trunk to the roof.").defineInRange("choirBranches", 8, 0, 16);
        C_BRANCH_MIN = b.comment("Shortest Choir Tree branch.").defineInRange("choirBranchMin", 6, 1, 16);
        C_BRANCH_MAX = b.comment("Longest Choir Tree branch.").defineInRange("choirBranchMax", 10, 1, 16);
        C_ALIVE = b.comment("The world-gen life potential at or above which a hollow is dressed alive (frogs at the pool; quiet: cobwebs by the Choir Tree).").defineInRange("alivePotential", 0.25, 0.0, 1.0);
        C_CALCITE = b.comment("Share of the floor that is Calcite (the rest stays End Stone).").defineInRange("calciteCover", 0.3, 0.0, 1.0);
        C_WALL_CLUSTERS = b.comment("Chance an open block beside the hollow's wall holds an amethyst cluster or bud growing from it (they light the walls).").defineInRange("wallClusters", 0.05, 0.0, 1.0);
        C_NESTS_MIN = b.comment("Fewest nest pods (Calcite and amethyst shells, 2 Chime Nests and cobwebs inside).").defineInRange("nestsMin", 2, 0, 8);
        C_NESTS_MAX = b.comment("Most nest pods.").defineInRange("nestsMax", 4, 0, 8);
        C_DWELLERS_MIN = b.comment("Fewest grown Chime Crawlers living by each nest pod from the start (world gen; they stay, and the nests make up slowly for those that die).").defineInRange("podCrawlersMin", 1, 0, 8);
        C_DWELLERS_MAX = b.comment("Most grown Chime Crawlers living by each nest pod from the start.").defineInRange("podCrawlersMax", 2, 0, 8);
        C_POOL = b.comment("Chance of one small tear pool on the floor (Tear Frogs come to it when the hollow is alive).").defineInRange("poolChance", 0.5, 0.0, 1.0);
        C_LIP_MIN = b.comment("Fewest amethyst clusters on the Chime Vent's lip.").defineInRange("ventClustersMin", 6, 0, 32);
        C_LIP_MAX = b.comment("Most amethyst clusters on the lip.").defineInRange("ventClustersMax", 10, 0, 32);
        C_VENT_WEBS_MIN = b.comment("Fewest cobwebs at the foot of the vent, to catch the drop.").defineInRange("ventCobwebsMin", 2, 0, 9);
        C_VENT_WEBS_MAX = b.comment("Most cobwebs at the vent's foot.").defineInRange("ventCobwebsMax", 3, 0, 9);
        C_QUIET_WEBS = b.comment("Where the dragons round it are gone: chance per open block within 3 of a trunk of a cobweb (world gen).").defineInRange("quietCobwebs", 0.02, 0.0, 1.0);
        C_HUSH_RANGE = b.comment("Ringing an Amethyst Block or cluster (right-click) freezes every Chime Crawler within this many blocks.").defineInRange("hushRange", 8, 0, 32);
        C_HUSH_TICKS = b.comment("Ticks a ring freezes them.").defineInRange("hushTicks", 60, 0, 1200);
        C_DULL_TICKS = b.comment("Ticks a rung block stays dull and silent.").defineInRange("dullTicks", 200, 0, 12000);
        C_CHOIR_RANGE = b.comment("The Choir Tree's trunk rings this far.").defineInRange("choirHushRange", 16, 0, 64);
        C_CHOIR_COOLDOWN = b.comment("Ticks before the Choir Tree's trunk rings again.").defineInRange("choirHushCooldown", 1200, 0, 72000);
        C_CHOIR_MIN = b.comment("An Amethyst Block column at least this tall rings as the Choir Tree's trunk.").defineInRange("choirTrunkMin", 8, 2, 64);
        CH_SHARE = b.comment("Share of a hollow's giant crystals that must ring at once to wake the Choir Tree.").defineInRange("choirShare", 0.75, 0.0, 1.0);
        CH_LEAST = b.comment("A hollow with fewer giant crystals left than this never wakes its Choir Tree.").defineInRange("choirLeast", 3, 1, 48);
        CH_HOLD = b.comment("Ticks a giant crystal goes on ringing (and glowing) once touched or shot.").defineInRange("choirHold", 1200, 20, 72000);
        CH_BEAT = b.comment("Ticks from one crystal's note to the next in the Choir Tree's song.").defineInRange("choirBeat", 9, 1, 200);
        CH_REST = b.comment("Ticks the Choir Tree rests after a song.").defineInRange("choirRest", 24000, 0, 1000000);
        CH_SLEEP = b.comment("Ticks the song puts the hollow's Chime Crawlers to sleep (a blow wakes one), and its nests let a broken cache go by.").defineInRange("choirSleep", 1200, 0, 72000);
        CH_BUDS = b.comment("New amethyst buds a song grows on bare crystal (every bud already on the crystals and the tree opens into a cluster).").defineInRange("choirBuds", 32, 0, 512);
        CH_MURMUR = b.comment("Chance a second, with a player in the hollow, that a crystal hums by itself and its neighbour answers.").defineInRange("choirMurmur", 0.06, 0.0, 1.0);
        CH_MURMUR_GLOW = b.comment("How bright the light of such a hum is, as a share of a crystal that was touched.").defineInRange("choirMurmurGlow", 0.55, 0.0, 1.0);
        CH_WAVE_SPEED = b.comment("Blocks a tick the light runs through a crystal.").defineInRange("choirWaveSpeed", 0.7, 0.05, 10.0);
        CH_WAVE_LENGTH = b.comment("Length of the bright front, blocks.").defineInRange("choirWaveLength", 6.0, 0.5, 32.0);
        CH_FRONT = b.comment("Brightness of the front.").defineInRange("choirFrontGlow", 0.8, 0.0, 1.0);
        CH_STAY = b.comment("Brightness of a crystal while it rings.").defineInRange("choirHoldGlow", 0.42, 0.0, 1.0);
        CH_LEAST_BLOCKS = b.comment("A giant crystal dug down to fewer blocks than this has lost its voice.").defineInRange("choirLeastBlocks", 4, 1, 1000);
        CH_OPENING = b.comment("Ticks the buds take to open after a song (the crystals glow on for twice as long).").defineInRange("choirOpening", 60, 1, 1200);
        CH_ANSWER = b.comment("Ticks before a crystal's neighbour answers its hum (up to twice as many).").defineInRange("choirAnswer", 13, 1, 200);
        CH_SEEN = b.comment("Blocks away a ringing crystal's light is seen.").defineInRange("choirSeenFrom", 72, 8, 256);
        CH_FADE = b.comment("Ticks a ringing crystal's glow takes to fade at the end.").defineInRange("choirFade", 40, 1, 1200);
        CH_SONG_GLOW = b.comment("How bright the crystals and the tree are in the song, as a multiple of a crystal that was touched.").defineInRange("choirSongGlow", 1.5, 0.0, 4.0);
        C_CHIME_RANGE = b.comment("A hurt Chime Crawler wakes every Chime Crawler within this many blocks against its attacker.").defineInRange("chimeRange", 12, 0, 48);
        C_TEND_INTERVAL = b.comment("Ticks between a crawler growing a bud on the same Amethyst Block it stands on or climbs.").defineInRange("tendInterval", 1200, 20, 72000);
        C_NEST_CAP = b.comment("Chime Crawlers a nest keeps (those within nestRange count).").defineInRange("nestCap", 4, 0, 16);
        C_NEST_CROWD = b.comment("The same where a nest was fed, or its hollow's cache was broken: these hatch beside the ones that already live there.").defineInRange("nestCrowd", 8, 0, 32);
        C_NEST_RANGE = b.comment("Blocks round a nest its crawlers count.").defineInRange("nestRange", 24, 1, 64);
        C_BREED_COUNT = b.comment("Amethyst Shards fed to a nest to breed it.").defineInRange("breedCount", 2, 1, 64);
        C_BREED_COOLDOWN = b.comment("Ticks from feeding to the egg.").defineInRange("breedCooldown", 6000, 1, 1000000);
        C_EGG_HATCH = b.comment("Ticks from the egg to a hatchling (only onto a face darker than the crawlers' light limit, under the cap).").defineInRange("eggHatchTicks", 2400, 1, 1000000);
        C_NEST_HATCH = b.comment("Chance per random tick a nest hatches a crawler on its own (a player near, a dark face, under the caps).").defineInRange("nestHatchChance", 0.02, 0.0, 1.0);
        C_QUIET_HATCH = b.comment("The nest hatch chance where the dragons round it are gone, as a multiple.").defineInRange("quietHatchMultiplier", 1.5, 0.0, 10.0);
        C_NEST_STRING_MIN = b.comment("String from a nest broken without Silk Touch: fewest.").defineInRange("nestStringMin", 1, 0, 16);
        C_NEST_STRING_MAX = b.comment("Most string from a broken nest.").defineInRange("nestStringMax", 3, 0, 16);
        C_NEST_SHARD_MAX = b.comment("Most Amethyst Shards from a broken nest (0 or more).").defineInRange("nestShardMax", 2, 0, 16);
        C_HEALTH = b.comment("Chime Crawler health (Seam Crawler 16).").defineInRange("crawlerHealth", 20.0, 1.0, 200.0);
        C_DAMAGE = b.comment("Chime Crawler bite.").defineInRange("crawlerDamage", 3.0, 0.0, 50.0);
        C_ARMOR = b.comment("Chime Crawler armour (amethyst plating).").defineInRange("crawlerArmor", 4.0, 0.0, 30.0);
        C_SPEED = b.comment("Chime Crawler speed.").defineInRange("crawlerSpeed", 0.28, 0.05, 1.0);
        C_XP = b.comment("Chime Crawler XP.").defineInRange("crawlerXp", 5, 0, 100);
        b.pop();
    }

    public static double crystalWallClusters() { return get(C_WALL_CLUSTERS, 0.05); }
    public static int crystalsMin() { return get(C_BIG_MIN, 6); }
    public static int crystalsMax() { return Math.max(crystalsMin(), get(C_BIG_MAX, 9)); }
    public static double crystalLengthMin() { return get(C_BIG_LMIN, 7.0); }
    public static double crystalLengthMax() { return Math.max(crystalLengthMin(), get(C_BIG_LMAX, 20.0)); }
    public static double crystalRadiusMin() { return get(C_BIG_RMIN, 0.7); }
    public static double crystalRadiusMax() { return Math.max(crystalRadiusMin(), get(C_BIG_RMAX, 1.6)); }
    public static int crystalLeanMin() { return get(C_LEAN_MIN, 18); }
    public static int crystalLeanMax() { return Math.max(crystalLeanMin(), get(C_LEAN_MAX, 50)); }
    public static double crystalHangShare() { return get(C_BIG_HANG, 0.3); }
    public static double crystalFaceClusters() { return get(C_BIG_FACES, 0.05); }
    public static int choirBranches() { return get(C_BRANCHES, 8); }
    public static int choirBranchMin() { return get(C_BRANCH_MIN, 6); }
    public static int choirBranchMax() { return Math.max(choirBranchMin(), get(C_BRANCH_MAX, 10)); }
    public static double crystalAlivePotential() { return get(C_ALIVE, 0.25); }
    public static double calciteCover() { return get(C_CALCITE, 0.3); }
    public static int crystalDwellersMin() { return get(C_DWELLERS_MIN, 1); }
    public static int crystalDwellersMax() { return Math.max(crystalDwellersMin(), get(C_DWELLERS_MAX, 2)); }
    public static int crystalNestsMin() { return get(C_NESTS_MIN, 2); }
    public static int crystalNestsMax() { return Math.max(crystalNestsMin(), get(C_NESTS_MAX, 4)); }
    public static double crystalPoolChance() { return get(C_POOL, 0.5); }
    public static int ventClustersMin() { return get(C_LIP_MIN, 6); }
    public static int ventClustersMax() { return Math.max(ventClustersMin(), get(C_LIP_MAX, 10)); }
    public static int ventCobwebsMin() { return get(C_VENT_WEBS_MIN, 2); }
    public static int ventCobwebsMax() { return Math.max(ventCobwebsMin(), get(C_VENT_WEBS_MAX, 3)); }
    public static double crystalQuietCobwebs() { return get(C_QUIET_WEBS, 0.02); }
    public static int hushRange() { return get(C_HUSH_RANGE, 8); }
    public static int hushTicks() { return get(C_HUSH_TICKS, 60); }
    public static int dullTicks() { return get(C_DULL_TICKS, 200); }
    public static int choirHushRange() { return get(C_CHOIR_RANGE, 16); }
    public static int choirHushCooldown() { return get(C_CHOIR_COOLDOWN, 1200); }
    public static int choirTrunkMin() { return get(C_CHOIR_MIN, 8); }
    public static double choirShare() { return get(CH_SHARE, 0.75); }
    public static int choirLeast() { return get(CH_LEAST, 3); }
    public static int choirHold() { return get(CH_HOLD, 1200); }
    public static int choirBeat() { return get(CH_BEAT, 9); }
    public static int choirRest() { return get(CH_REST, 24000); }
    public static int choirSleep() { return get(CH_SLEEP, 1200); }
    public static int choirBuds() { return get(CH_BUDS, 32); }
    public static double choirMurmur() { return get(CH_MURMUR, 0.06); }
    public static double choirMurmurGlow() { return get(CH_MURMUR_GLOW, 0.55); }
    public static double choirWaveSpeed() { return get(CH_WAVE_SPEED, 0.7); }
    public static double choirWaveLength() { return get(CH_WAVE_LENGTH, 6.0); }
    public static double choirFrontGlow() { return get(CH_FRONT, 0.8); }
    public static double choirHoldGlow() { return get(CH_STAY, 0.42); }
    public static int choirLeastBlocks() { return get(CH_LEAST_BLOCKS, 4); }
    public static int choirOpening() { return get(CH_OPENING, 60); }
    public static int choirAnswer() { return get(CH_ANSWER, 13); }
    public static int choirSeenFrom() { return get(CH_SEEN, 72); }
    public static int choirFade() { return get(CH_FADE, 40); }
    public static double choirSongGlow() { return get(CH_SONG_GLOW, 1.5); }
    public static int chimeRange() { return get(C_CHIME_RANGE, 12); }
    public static int tendInterval() { return get(C_TEND_INTERVAL, 1200); }
    public static int nestCrowd() { return Math.max(nestCap(), get(C_NEST_CROWD, 8)); }
    public static int nestCap() { return get(C_NEST_CAP, 4); }
    public static int nestRange() { return get(C_NEST_RANGE, 24); }
    public static int breedCount() { return get(C_BREED_COUNT, 2); }
    public static int breedCooldown() { return get(C_BREED_COOLDOWN, 6000); }
    public static int eggHatchTicks() { return get(C_EGG_HATCH, 2400); }
    public static double nestHatchChance() { return get(C_NEST_HATCH, 0.02); }
    public static double quietHatchMultiplier() { return get(C_QUIET_HATCH, 1.5); }
    public static int nestStringMin() { return get(C_NEST_STRING_MIN, 1); }
    public static int nestStringMax() { return Math.max(nestStringMin(), get(C_NEST_STRING_MAX, 3)); }
    public static int nestShardMax() { return get(C_NEST_SHARD_MAX, 2); }
    public static double chimeHealth() { return get(C_HEALTH, 20.0); }
    public static double chimeDamage() { return get(C_DAMAGE, 3.0); }
    public static double chimeArmor() { return get(C_ARMOR, 4.0); }
    public static double chimeSpeed() { return get(C_SPEED, 0.28); }
    public static int chimeXp() { return get(C_XP, 5); }

    // ---- Deep Breach ----
    public static final CaveSites.Breach BREACH_SHAPE = new CaveSites.Breach(3.0, 150, 2.0, 50, 5.0, 0.45, 6, -25, -15, 12, 20, 8.0);
    public static final CaveSites.Kind BREACH = new CaveSites.Kind("endoverhaul:deep_breach", 0x2D7BE5A1C9F04E63L, 576, 10, 14, 1.0, 20, 28, 0, 6,
            4.5, 0.6, 9.5, 8, BREACH_SHAPE);
    /** A breach in about every third 576-block cell with an island that fits: rarer than the hollows (Rowen, Dec 22: commoner than it was, still a find). */
    static final Map<EndZones.Zone, Double> BREACH_CHANCE = Map.of(EndZones.Zone.WASTES, 0.35, EndZones.Zone.OBSIDIAN, 0.35, EndZones.Zone.MUSHROOM, 0.35, EndZones.Zone.FEN, 0.35, EndZones.Zone.SHELF, 0.35);
    private static ModConfigSpec.IntValue B_MOUTH_FROM, B_KEEL_UP, B_SLAB_TOP_MIN, B_SLAB_TOP_MAX, B_SLAB_R_MIN, B_SLAB_R_MAX, B_CLEAR, B_RIM, B_SHARDS,
            B_FANGS_MIN, B_FANGS_MAX, B_FANG_MIN, B_FANG_MAX, B_HOARD_TRIES, B_VINES, B_VINE_MIN, B_VINE_MAX, B_MOSS_BELOW, B_POOL_R, B_POOL_DEPTH,
            B_SLATE_STRATA, B_SLATE_SOLID, B_QUIET_SACS, B_FROGS, B_VENT_REACH, B_PLACED_REACH;
    private static ModConfigSpec.DoubleValue B_FALLEN_W, B_WANDER, B_LEDGE_ARC, B_LEDGE_WIDTH, B_KEEL_WALL, B_KEEL_SLOPE, B_SLAB_THICK, B_HOARD_MULT, B_THROAT_MOSS,
            B_ALIVE, B_LIFT, B_LIFT_QUIET, B_SINK, B_DRIFT, B_ACCEL, B_RIB, B_RIB_MOSS, B_VENT_MOSS, BR_HEARD, BR_LIFT, BR_HARDER, BR_SPENT, BL_SPEED, BL_OVER;
    private static ModConfigSpec.IntValue BR_EVERY, BR_IN, BR_OUT, BR_FLECKS, BL_LEAST, BL_STRAIN, BL_TICKS, BL_SLOW, BL_REST;

    private static ModConfigSpec.IntValue B_FALLEN_MIN, B_FALLEN_MAX, B_FALLEN_H;
    private static ModConfigSpec.DoubleValue B_SLAB_MOSS;

    private static void breach(ModConfigSpec.Builder b) {
        b.comment("Deep Breach (plan Dec 21): the way down from big keeled islands of the End Wastes, Obsidian Wastes, Duskcap Forest and Breath Fen to",
                "the deep layer: a ragged mouth open to the sky, a winding shaft with spiral rest ledges and Breathing Slate drafts, the Throat (a bell",
                "hung with Void Slate fangs) and a landing slab with a Void Tears catch pool. Chamber keys here size the Throat (radius at its lip,",
                "height, the lip's y).").push("deepBreach");
        kind(b, BREACH, BREACH_CHANCE, "breach", UnderConfig::breachShape);
        B_FALLEN_MIN = b.comment("Fewest fangs fallen from the lip and standing in the landing slab.").defineInRange("fallenFangsMin", 6, 0, 32);
        B_FALLEN_MAX = b.comment("Most fallen fangs.").defineInRange("fallenFangsMax", 10, 0, 32);
        B_FALLEN_W = b.comment("Widest a fallen fang may be at its foot, blocks from its middle.").defineInRange("fallenFangWidth", 2.4, 1.1, 5.0);
        B_FALLEN_H = b.comment("How much taller than two blocks a fallen fang may stand.").defineInRange("fallenFangHeight", 6, 1, 16);
        B_SLAB_MOSS = b.comment("How much of the landing slab under the Throat Abyss Moss covers, in patches thinning toward the lip (0: none).").defineInRange("slabMossCover", 0.6, 0.0, 1.0);
        B_WANDER = b.comment("How far the shaft wanders off its axis, blocks (a sine with height).").defineInRange("wander", BREACH_SHAPE.wander(), 0.0, 8.0);
        B_LEDGE_ARC = b.comment("Degrees of the shaft's wall each rest ledge covers.").defineInRange("ledgeArc", BREACH_SHAPE.ledgeArc(), 30.0, 360.0);
        B_LEDGE_WIDTH = b.comment("How far a rest ledge stands out of the wall, blocks.").defineInRange("ledgeWidth", BREACH_SHAPE.ledgeWidth(), 1.0, 4.0);
        B_MOUTH_FROM = b.comment("The shaft flares into its mouth (shaftFlare a block, up to mouthRadius) above this y.").defineInRange("mouthFromY", BREACH_SHAPE.mouthFromY(), 0, 200);
        B_KEEL_WALL = b.comment("The forced keel's wall round the Throat's lip, blocks.").defineInRange("keelWall", BREACH_SHAPE.keelWall(), 1.0, 16.0);
        B_KEEL_SLOPE = b.comment("How much thicker the forced keel grows each block up from the lip.").defineInRange("keelSlope", BREACH_SHAPE.keelSlope(), 0.0, 2.0);
        B_KEEL_UP = b.comment("Blocks the forced keel reaches over the Throat's top into the island.").defineInRange("keelUp", BREACH_SHAPE.keelUp(), 0, 40);
        B_SLAB_TOP_MIN = b.comment("Lowest top of the landing slab, y.").defineInRange("slabTopMin", BREACH_SHAPE.slabTopMin(), -40, 0);
        B_SLAB_TOP_MAX = b.comment("Highest top of the landing slab, y.").defineInRange("slabTopMax", BREACH_SHAPE.slabTopMax(), -40, 0);
        B_SLAB_R_MIN = b.comment("Least landing slab radius (24-40 across).").defineInRange("slabRadiusMin", BREACH_SHAPE.slabRMin(), 4, 40);
        B_SLAB_R_MAX = b.comment("Greatest landing slab radius.").defineInRange("slabRadiusMax", BREACH_SHAPE.slabRMax(), 4, 40);
        B_SLAB_THICK = b.comment("The landing slab's depth at its middle, blocks.").defineInRange("slabThickness", BREACH_SHAPE.slabThick(), 3.0, 20.0);
        B_CLEAR = b.comment("Blocks a breach keeps from any structure (cities, relays, Keeper dungeons, rift outposts).").defineInRange("structureClearance", 24, 0, 256);
        B_RIM = b.comment("Longest crack of Void Slate that runs out from the mouth over the pale ground, blocks (0: none).").defineInRange("rimCrackLength", 7, 0, 12);
        B_SHARDS = b.comment("Breathing Slate shards set in the mouth's rim.").defineInRange("rimShards", 4, 0, 16);
        B_FANGS_MIN = b.comment("Fewest Void Slate fangs hanging round the Throat's lip.").defineInRange("fangsMin", 12, 0, 48);
        B_FANGS_MAX = b.comment("Most fangs.").defineInRange("fangsMax", 16, 0, 48);
        B_FANG_MIN = b.comment("Shortest fang, blocks (its tip is Abyss Moss).").defineInRange("fangLengthMin", 2, 1, 12);
        B_FANG_MAX = b.comment("Longest fang.").defineInRange("fangLengthMax", 5, 1, 12);
        B_HOARD_MULT = b.comment("Hoard Crystal veins in the shaft walls, as a multiple of the island cores' hoardCrystalChance.").defineInRange("hoardVeinMultiplier", 2.0, 0.0, 10.0);
        B_HOARD_TRIES = b.comment("Spots per chunk of shaft wall tried for a Hoard Crystal vein.").defineInRange("hoardVeinTries", 4, 0, 64);
        B_VINES = b.comment("Driftvines hanging from each ledge's lip.").defineInRange("vinesPerLedge", 2, 0, 8);
        B_VINE_MIN = b.comment("Shortest ledge Driftvine.").defineInRange("vineLengthMin", 4, 1, 24);
        B_VINE_MAX = b.comment("Longest ledge Driftvine.").defineInRange("vineLengthMax", 8, 1, 24);
        B_MOSS_BELOW = b.comment("Abyss Moss carpets the ledges below this y.").defineInRange("mossBelowY", 0, -64, 200);
        B_THROAT_MOSS = b.comment("Share of the Throat's open wall faces grown with Abyss Moss (it lights the bell cyan).").defineInRange("throatMoss", 0.25, 0.0, 1.0);
        B_SLATE_STRATA = b.comment("Beds of Void Slate run through the shaft's walls below this y, thicker the deeper.").defineInRange("slateStrataBelowY", 80, -64, 200);
        B_SLATE_SOLID = b.comment("The shaft's and the Throat's walls are solid Void Slate below this y.").defineInRange("slateSolidBelowY", 58, -64, 200);
        B_POOL_R = b.comment("The catch pool's radius on the landing slab (2: five across).").defineInRange("catchPoolRadius", 2, 1, 6);
        B_POOL_DEPTH = b.comment("The catch pool's depth of Void Tears (keep it within weepingGrotto.sealedPoolDepth: a sealed pool never carries you home).")
                .defineInRange("catchPoolDepth", 3, 1, 8);
        B_QUIET_SACS = b.comment("Crawler Sacs set beside the midway cache of a quiet breach.").defineInRange("quietSacs", 2, 0, 8);
        B_FROGS = b.comment("Most Tear Frogs at the catch pool of an alive breach.").defineInRange("aliveFrogs", 2, 0, 8);
        B_ALIVE = b.comment("The world-gen life potential at or above which a breach is dressed alive.").defineInRange("alivePotential", 0.25, 0.0, 1.0);
        B_VENT_REACH = b.comment("Breathing Slate: how high a natural vent's draft reaches, blocks (the next ledge up + 2).").defineInRange("ventReach", 12, 1, 32);
        B_PLACED_REACH = b.comment("Breathing Slate: how high a placed vent's draft reaches (anywhere in the End;",
                "slate stacked on slate adds nothing).").defineInRange("placedReach", 10, 1, 32);
        B_LIFT = b.comment("Breathing Slate: speed a draft lifts you while you hold jump, blocks a tick (players, mounts, items and Drifters).").defineInRange("ventLift", 0.35, 0.05, 2.0);
        B_LIFT_QUIET = b.comment("The lift where the dragons above are gone (the drafts never stop).").defineInRange("ventLiftQuiet", 0.25, 0.05, 2.0);
        B_SINK = b.comment("Speed you sink in a draft while crouching.").defineInRange("ventSink", 0.15, 0.01, 1.0);
        B_DRIFT = b.comment("Speed you drift down in a draft holding neither jump nor crouch (no fall damage inside).").defineInRange("ventDrift", 0.06, 0.0, 1.0);
        B_RIB = b.comment("Width of the Void Slate rib that winds up the shaft's wall from ledge to ledge, blocks (0: none).").defineInRange("ribWidth", 2.5, 0.0, 12.0);
        B_RIB_MOSS = b.comment("Share of that rib grown with tufts of Abyss Moss.").defineInRange("ribMoss", 0.22, 0.0, 1.0);
        B_VENT_MOSS = b.comment("How far round each ledge's vent Abyss Moss grows on the walls, blocks: lights to find the next ledge by (0: none).").defineInRange("ventMossRadius", 3.6, 0.0, 12.0);
        BR_EVERY = b.comment("A breach breathes: ticks of stillness between two breaths (0: it never breathes, and never blows).").defineInRange("breathEvery", 700, 0, 72000);
        BR_IN = b.comment("Ticks it draws breath, dust running down the shaft.").defineInRange("breathInTicks", 50, 1, 1200);
        BR_OUT = b.comment("Ticks it lets the breath go, carrying up whoever is in the air in the shaft and doesn't crouch.").defineInRange("breathOutTicks", 80, 1, 1200);
        BR_HEARD = b.comment("Blocks round the shaft its breath is heard and seen.").defineInRange("breathHeard", 64.0, 8.0, 160.0);
        BR_LIFT = b.comment("Speed a breath carries you up, blocks a tick.").defineInRange("breathLift", 0.5, 0.0, 3.0);
        BR_HARDER = b.comment("How much harder it breathes with all but its last vent stopped by a block (1: twice as hard).").defineInRange("breathHarder", 0.8, 0.0, 4.0);
        BR_SPENT = b.comment("How hard it breathes while it is spent after a blow, as a share of an ordinary breath.").defineInRange("breathSpent", 0.5, 0.0, 1.0);
        BR_FLECKS = b.comment("Flecks a breath carries past you a tick (looks only).").defineInRange("breathFlecks", 7, 0, 64);
        BL_LEAST = b.comment("With a block on every natural vent of a breach, and at least this many of them, it holds its breath and then blows.").defineInRange("blowLeastVents", 3, 1, 32);
        BL_STRAIN = b.comment("Ticks it holds its breath, shuddering, before it blows.").defineInRange("blowStrainTicks", 110, 1, 1200);
        BL_TICKS = b.comment("Ticks a blow lasts.").defineInRange("blowTicks", 60, 1, 1200);
        BL_SPEED = b.comment("Speed a blow throws you up at, blocks a tick.").defineInRange("blowSpeed", 1.7, 0.0, 3.9);
        BL_OVER = b.comment("Blocks over the mouth a blow still carries you.").defineInRange("blowOver", 36.0, 0.0, 160.0);
        BL_SLOW = b.comment("Ticks of Slow Falling a blow leaves you with (none if you glide).").defineInRange("blowSlowFall", 300, 0, 6000);
        BL_REST = b.comment("Ticks a breach is spent after a blow, before it can blow again.").defineInRange("blowRest", 24000, 0, 1000000);
        B_ACCEL = b.comment("How fast a draft brings you up to speed, blocks a tick per tick.").defineInRange("ventAcceleration", 0.08, 0.01, 1.0);
        ReliquaryConfig.define(b);
        b.pop();
    }

    /** The breach's shape keys as the pure maths takes them. */
    public static CaveSites.Breach breachShape() {
        CaveSites.Breach d = BREACH_SHAPE;
        int tMin = get(B_SLAB_TOP_MIN, d.slabTopMin()), rMin = get(B_SLAB_R_MIN, d.slabRMin());
        return new CaveSites.Breach(get(B_WANDER, d.wander()), get(B_LEDGE_ARC, d.ledgeArc()), get(B_LEDGE_WIDTH, d.ledgeWidth()), get(B_MOUTH_FROM, d.mouthFromY()),
                get(B_KEEL_WALL, d.keelWall()), get(B_KEEL_SLOPE, d.keelSlope()), get(B_KEEL_UP, d.keelUp()), tMin, Math.max(tMin, get(B_SLAB_TOP_MAX, d.slabTopMax())),
                rMin, Math.max(rMin, get(B_SLAB_R_MAX, d.slabRMax())), get(B_SLAB_THICK, d.slabThick()));
    }

    public static int breachStructureClearance() { return get(B_CLEAR, 24); }
    public static int breachRimCracks() { return get(B_RIM, 7); }
    public static int breachRimShards() { return get(B_SHARDS, 4); }
    public static int breachFallenMin() { return get(B_FALLEN_MIN, 6); }
    public static int breachFallenMax() { return Math.max(breachFallenMin(), get(B_FALLEN_MAX, 10)); }
    public static double breachFallenWidth() { return get(B_FALLEN_W, 2.4); }
    public static int breachFallenHeight() { return get(B_FALLEN_H, 6); }
    public static double breachSlabMoss() { return get(B_SLAB_MOSS, 0.6); }
    public static int breachFangsMin() { return get(B_FANGS_MIN, 12); }
    public static int breachFangsMax() { return Math.max(breachFangsMin(), get(B_FANGS_MAX, 16)); }
    public static int breachFangLengthMin() { return get(B_FANG_MIN, 2); }
    public static int breachFangLengthMax() { return Math.max(breachFangLengthMin(), get(B_FANG_MAX, 5)); }
    public static double breachHoardMultiplier() { return get(B_HOARD_MULT, 2.0); }
    public static int breachHoardTries() { return get(B_HOARD_TRIES, 4); }
    public static int breachVinesPerLedge() { return get(B_VINES, 2); }
    public static int breachVineMin() { return get(B_VINE_MIN, 4); }
    public static int breachVineMax() { return Math.max(breachVineMin(), get(B_VINE_MAX, 8)); }
    public static int breachMossBelowY() { return get(B_MOSS_BELOW, 0); }
    public static double breachThroatMoss() { return get(B_THROAT_MOSS, 0.25); }
    public static int breachStrataBelowY() { return get(B_SLATE_STRATA, 80); }
    public static int breachSolidBelowY() { return get(B_SLATE_SOLID, 58); }
    public static int breachPoolRadius() { return get(B_POOL_R, 2); }
    public static int breachPoolDepth() { return get(B_POOL_DEPTH, 3); }
    public static int breachQuietSacs() { return get(B_QUIET_SACS, 2); }
    public static int breachAliveFrogs() { return get(B_FROGS, 2); }
    public static double breachAlivePotential() { return get(B_ALIVE, 0.25); }
    public static int ventReach() { return get(B_VENT_REACH, 12); }
    public static int placedVentReach() { return get(B_PLACED_REACH, 10); }
    public static double ventLift() { return get(B_LIFT, 0.35); }
    public static double ventLiftQuiet() { return get(B_LIFT_QUIET, 0.25); }
    public static double ventSink() { return get(B_SINK, 0.15); }
    public static double ventDrift() { return get(B_DRIFT, 0.06); }
    public static double breachRibWidth() { return get(B_RIB, 2.5); }
    public static double breachRibMoss() { return get(B_RIB_MOSS, 0.22); }
    public static double breachVentMoss() { return get(B_VENT_MOSS, 3.6); }
    public static int breathEvery() { return get(BR_EVERY, 700); }
    public static int breathInTicks() { return get(BR_IN, 50); }
    public static int breathOutTicks() { return get(BR_OUT, 80); }
    public static double breathHeard() { return get(BR_HEARD, 64.0); }
    public static double breathLift() { return get(BR_LIFT, 0.5); }
    public static double breathHarder() { return get(BR_HARDER, 0.8); }
    public static double breathSpent() { return get(BR_SPENT, 0.5); }
    public static int breathFlecks() { return get(BR_FLECKS, 7); }
    public static int blowLeastVents() { return get(BL_LEAST, 3); }
    public static int blowStrainTicks() { return get(BL_STRAIN, 110); }
    public static int blowTicks() { return get(BL_TICKS, 60); }
    public static double blowSpeed() { return get(BL_SPEED, 1.7); }
    public static double blowOver() { return get(BL_OVER, 36.0); }
    public static int blowSlowFall() { return get(BL_SLOW, 300); }
    public static int blowRest() { return get(BL_REST, 24000); }
    public static double ventAcceleration() { return get(B_ACCEL, 0.08); }

    // ---- Heart Hollow ----
    public static final CaveSites.Kind HEART = new CaveSites.Kind("endoverhaul:heart_hollow", 0x4B8D2E6F19A3C705L, 512, 16, 19, 0.9, 22, 26, 22, 28,
            2.0, 0.35, 4.5, 3);
    static final Map<EndZones.Zone, Double> HEART_CHANCE = Map.of(EndZones.Zone.WASTES, 0.7, EndZones.Zone.GROVE, 0.6, EndZones.Zone.FEN, 0.6, EndZones.Zone.MUSHROOM, 0.6, EndZones.Zone.OBSIDIAN, 0.6);
    private static ModConfigSpec.IntValue H_LIFE_R, H_CRADLE_R, H_WELL_CLEAR, H_VEIN_REACH, H_DIE_TICKS, H_BEAT, H_BEAT_LEN, H_VEIN_LIGHT, H_BEAT_LIGHT,
            H_ROOTS, H_ROOT_MIN, H_ROOT_MAX, H_BRANCHES, H_POOL, H_FROGS_MIN, H_FROGS_MAX, H_BLOOMS_MIN, H_BLOOMS_MAX, H_VINES_MIN, H_VINES_MAX, H_ARCHES,
            H_CRADLE_REFRESH, H_CRADLE_HEIGHT, H_PODS_MIN, H_PODS_MAX, H_POD_SPACING, H_POD_LIGHT, H_POD_YOUNG_LIGHT, H_POD_REGEN_TICKS, H_POD_REGEN_LEVEL, H_BEAT_MOTES, H_WAVE_MOTES, H_BEAT_RANGE, H_WAVE_REACH;
    private static ModConfigSpec.BooleanValue H_CRADLE_LAMPS;
    private static ModConfigSpec.DoubleValue H_POD_GROW, H_POD_SPROUT, H_POD_MIN_LIFE, H_CRADLE_SPARKS;
    private static ModConfigSpec.DoubleValue H_LIFE, H_CRADLE_LIFE, H_FADE_DAYS, H_RETURN_DAYS, H_RIM_WEIGHT, H_RIM_FROM, H_RIM_TO, H_BEAT_VOLUME, H_TRUNK;

    private static ModConfigSpec.DoubleValue H_GLOW_SIZE;
    private static ModConfigSpec.IntValue H_LIGHT;

    private static ModConfigSpec.DoubleValue AIR_MOTES, AIR_GLINTS, AIR_DRAFT;

    private static void air(ModConfigSpec.Builder b) {
        b.comment("The cave biomes' air: particles round the player, visual only.").push("caveAir");
        AIR_MOTES = b.comment("Light motes tried a tick round Moth Roosts with moths in them, at full life.").defineInRange("lanternMotes", 1.2, 0.0, 32.0);
        AIR_GLINTS = b.comment("Glints tried a tick on Amethyst Blocks near you in the End, at full life.").defineInRange("crystalGlints", 3.0, 0.0, 64.0);
        AIR_DRAFT = b.comment("Pale flecks a tick that the draft of Breathing Slate near you carries up.").defineInRange("breachDraft", 1.5, 0.0, 32.0);
        b.pop();
    }

    private static ModConfigSpec.DoubleValue H_ROOT_THICK, H_LIMB_THICK, H_WAVE_SPEED, H_WAVE_GLOW, H_WAVE_LENGTH;

    private static void heart(ModConfigSpec.Builder b) {
        b.comment("Heart Hollow (plan Dec 21): a chamber in a big island holding the Heart Tree of Heartvein and a natural Dragon Heart in its",
                "cradle. A cradled Heart is a life source (fixed radius, no spread); take the Heart and the hollow fades, set any Heart back and it",
                "relights. Player-built cradles: a Heart on a 3x3 plate of living Heartvein (spent veins woken with a Dragon Scale each).").push("heartHollow");
        kind(b, HEART, HEART_CHANCE, "hollow");
        H_ROOT_THICK = b.comment("How thick a root of the Heart Tree is where it leaves the trunk, radius in blocks.").defineInRange("rootThickness", 1.5, 0.5, 5.0);
        H_LIMB_THICK = b.comment("How thick a limb of the Heart Tree is where it leaves the trunk, radius in blocks.").defineInRange("limbThickness", 1.35, 0.5, 5.0);
        H_RIM_WEIGHT = b.comment("A hollow's chance inside a domain's outer rim, as a share (none further in than domainRimFrom: a living domain needs no Heart).").defineInRange("domainRimWeight", 0.3, 0.0, 1.0);
        H_RIM_FROM = b.comment("The outer rim starts at this share of a domain's radius.").defineInRange("domainRimFrom", 0.5, 0.0, 2.0);
        H_RIM_TO = b.comment("The outer rim ends at this share of a domain's radius (beyond it: full chance).").defineInRange("domainRimTo", 1.05, 0.0, 2.0);
        H_WELL_CLEAR = b.comment("Blocks a hollow keeps from a First well.").defineInRange("wellClearance", 64, 0, 512);
        H_LIFE = b.comment("Life a natural cradled Heart gives (life sums cap at 1).").defineInRange("lifeStrength", 0.5, 0.0, 1.0);
        H_LIFE_R = b.comment("Radius of a natural cradled Heart's life, blocks, flat in x and z (the domain shape: full to 70%, halving every 5%, none past 105%).")
                .defineInRange("lifeRadius", 40, 1, 256);
        H_CRADLE_LIFE = b.comment("Life a player-built cradle gives.").defineInRange("cradleLifeStrength", 0.5, 0.0, 1.0);
        H_CRADLE_R = b.comment("Radius of a player-built cradle's life, blocks.").defineInRange("cradleLifeRadius", 24, 1, 256);
        H_FADE_DAYS = b.comment("Days a hollow's life takes to fade once its Heart is taken (as a killed dragon's).").defineInRange("fadeDays", 3.0, 0.0, 100.0);
        H_RETURN_DAYS = b.comment("Days a hollow's life takes to come back once any Heart is set in its cradle.").defineInRange("returnDays", 2.0, 0.0, 100.0);
        H_VEIN_REACH = b.comment("Heartvein lives within this many blocks of a Dragon Heart.").defineInRange("veinReach", 8, 1, 48);
        H_DIE_TICKS = b.comment("Ticks (about) a living Heartvein lasts out of a Heart's reach before it goes spent.").defineInRange("veinDieTicks", 24000, 1, 10000000);
        H_VEIN_LIGHT = b.comment("Light of living Heartvein.").defineInRange("veinLight", 4, 0, 15);
        H_BEAT_LIGHT = b.comment("Light of a cradle's veins on the beat.").defineInRange("beatLight", 9, 0, 15);
        H_BEAT = b.comment("Ticks between a cradled Heart's beats (a light pulse and a low thump).").defineInRange("beatTicks", 40, 10, 12000);
        H_BEAT_LEN = b.comment("Ticks the beat's light lasts.").defineInRange("beatLength", 6, 1, 100);
        H_BEAT_VOLUME = b.comment("Volume of the beat (1.5 is heard about 24 blocks out).").defineInRange("beatVolume", 1.5, 0.0, 8.0);
        H_CRADLE_REFRESH = b.comment("Ticks between checks of which placed Hearts are cradled.").defineInRange("cradleRefreshTicks", 100, 1, 12000);
        H_TRUNK = b.comment("The Heart Tree's trunk radius at its middle (thicker at foot and crown).").defineInRange("trunkRadius", 2.0, 1.0, 4.0);
        H_ROOTS = b.comment("Roots fanning over the floor.").defineInRange("roots", 6, 0, 16);
        H_ROOT_MIN = b.comment("Shortest root.").defineInRange("rootLengthMin", 8, 1, 24);
        H_ROOT_MAX = b.comment("Longest root.").defineInRange("rootLengthMax", 14, 1, 24);
        H_BRANCHES = b.comment("Limbs arching from the trunk up and out to the roof, each with a fork.").defineInRange("branches", 6, 0, 16);
        H_POOL = b.comment("Width of the tear pool on the floor (sealed, one deep).").defineInRange("poolWidth", 8, 0, 16);
        H_FROGS_MIN = b.comment("Fewest Tear Frogs at the pool.").defineInRange("frogsMin", 2, 0, 8);
        H_FROGS_MAX = b.comment("Most Tear Frogs at the pool.").defineInRange("frogsMax", 3, 0, 8);
        H_BLOOMS_MIN = b.comment("Fewest Breathblooms on the floor.").defineInRange("bloomsMin", 6, 0, 32);
        H_BLOOMS_MAX = b.comment("Most Breathblooms on the floor.").defineInRange("bloomsMax", 10, 0, 32);
        H_VINES_MIN = b.comment("Fewest Driftvine strands from the roof.").defineInRange("vinesMin", 4, 0, 32);
        H_VINES_MAX = b.comment("Most Driftvine strands from the roof.").defineInRange("vinesMax", 6, 0, 32);
        H_ARCHES = b.comment("Heartvein arches round the vent's mouth on the island top.").defineInRange("crownArches", 5, 0, 16);
        H_CRADLE_HEIGHT = b.comment("Blocks the natural cradle's Heart sits over the chamber floor (at most the chamber's height less 6): low enough",
                "that the Heart shows over its plate from most of the floor.").defineInRange("cradleHeight", 5, 3, 20);
        H_CRADLE_LAMPS = b.comment("The natural cradle's frame: Violet Void Froglights at its lintel's corners and its ribs' feet and a Pale one hung over the Heart, lighting it in its",
                "basket so it reads from the chamber floor (off: the Heart itself is the brightest thing in its cave).").define("cradleLamps", false);
        H_CRADLE_SPARKS = b.comment("Chance each client display tick that a cradled Heart sheds a pale spark rising out of its basket (0: none).")
                .defineInRange("cradleSparkChance", 0.35, 0.0, 1.0);
        H_GLOW_SIZE = b.comment("How big a cradled Dragon Heart shows: half of how many times its block's size (1.2 = 2.4 times; a Heart set down anywhere else keeps its block's size).").defineInRange("heartSize", 1.2, 0.3, 2.0);
        H_LIGHT = b.comment("Light a Dragon Heart gives.").defineInRange("heartLight", 15, 0, 15);
        H_WAVE_MOTES = b.comment("Most sparks a tick off the ring of light each beat sends out through the living Heartvein (0: none).").defineInRange("beatWaveMotes", 3, 0, 128);
        H_BEAT_RANGE = b.comment("How near a player must be for a cradled Heart to beat for them and its ring of light to be drawn, blocks.").defineInRange("beatRange", 64, 8, 128);
        H_WAVE_REACH = b.comment("How far from the Heart that ring runs, blocks.").defineInRange("beatWaveReach", 28, 1, 64);
        H_WAVE_SPEED = b.comment("Blocks of wood that ring runs along each tick.").defineInRange("beatWaveSpeed", 1.0, 0.1, 8.0);
        H_WAVE_GLOW = b.comment("How bright that ring lights the wood (0: not at all).").defineInRange("beatWaveGlow", 0.8, 0.0, 1.0);
        H_WAVE_LENGTH = b.comment("How long the ring is from its front to the end of its tail, blocks of wood.").defineInRange("beatWaveLength", 7.0, 1.0, 32.0);
        H_BEAT_MOTES = b.comment("Motes a cradled Heart gives off on each beat (seen from the chamber floor; 0: none).").defineInRange("beatMotes", 14, 0, 64);
        H_PODS_MIN = b.comment("Fewest Pulse Pods a natural Heart Tree holds when it is made.").defineInRange("pulsePodsMin", 10, 0, 64);
        H_PODS_MAX = b.comment("Most Pulse Pods a natural Heart Tree holds when it is made.").defineInRange("pulsePodsMax", 14, 0, 64);
        H_POD_GROW = b.comment("Chance a random tick ripens a Pulse Pod one stage (two stages: about a day from picked to ripe at 0.11).")
                .defineInRange("pulsePodGrowChance", 0.11, 0.0, 1.0);
        H_POD_SPROUT = b.comment("Chance a random tick of a living Heartvein near a Heart sprouts a new Pulse Pod on one of its sides.")
                .defineInRange("pulsePodSproutChance", 0.002, 0.0, 1.0);
        H_POD_MIN_LIFE = b.comment("Life a Pulse Pod needs where it hangs to ripen or sprout (a cradled Heart gives 0.5).").defineInRange("pulsePodMinLife", 0.25, 0.0, 1.0);
        H_POD_SPACING = b.comment("A new Pulse Pod sprouts only with no other pod within this many blocks.").defineInRange("pulsePodSpacing", 2, 0, 8);
        H_POD_LIGHT = b.comment("Light of a ripe Pulse Pod.").defineInRange("pulsePodLight", 6, 0, 15);
        H_POD_YOUNG_LIGHT = b.comment("Light of an unripe Pulse Pod.").defineInRange("pulsePodYoungLight", 2, 0, 15);
        H_POD_REGEN_TICKS = b.comment("Ticks of Regeneration an eaten Pulse Pod gives (0: none).").defineInRange("pulsePodRegenerationTicks", 100, 0, 12000);
        H_POD_REGEN_LEVEL = b.comment("Level of that Regeneration, from 0 (Regeneration I).").defineInRange("pulsePodRegenerationLevel", 0, 0, 4);
        b.pop();
    }

    public static double heartRimWeight() { return get(H_RIM_WEIGHT, 0.3); }
    public static double heartRimFrom() { return get(H_RIM_FROM, 0.5); }
    public static double heartRimTo() { return get(H_RIM_TO, 1.05); }
    public static int heartWellClearance() { return get(H_WELL_CLEAR, 64); }
    public static double hollowLife() { return get(H_LIFE, 0.5); }
    public static int hollowLifeRadius() { return get(H_LIFE_R, 40); }
    public static double cradleLife() { return get(H_CRADLE_LIFE, 0.5); }
    public static int cradleLifeRadius() { return get(H_CRADLE_R, 24); }
    public static double hollowFadeDays() { return get(H_FADE_DAYS, 3.0); }
    public static double hollowReturnDays() { return get(H_RETURN_DAYS, 2.0); }
    public static int veinReach() { return get(H_VEIN_REACH, 8); }
    public static int veinDieTicks() { return get(H_DIE_TICKS, 24000); }
    public static int veinLight() { return get(H_VEIN_LIGHT, 4); }
    public static int beatLight() { return get(H_BEAT_LIGHT, 9); }
    public static int beatTicks() { return get(H_BEAT, 40); }
    public static int beatLength() { return get(H_BEAT_LEN, 6); }
    public static double beatVolume() { return get(H_BEAT_VOLUME, 1.5); }
    public static int cradleRefreshTicks() { return get(H_CRADLE_REFRESH, 100); }
    public static int beatWaveMotes() { return get(H_WAVE_MOTES, 3); }
    public static int beatRange() { return get(H_BEAT_RANGE, 64); }
    public static int beatWaveReach() { return get(H_WAVE_REACH, 28); }
    public static double beatWaveGlow() { return get(H_WAVE_GLOW, 0.8); }
    public static double beatWaveLength() { return get(H_WAVE_LENGTH, 7.0); }
    public static double beatWaveSpeed() { return get(H_WAVE_SPEED, 1.0); }
    public static double airMotes() { return get(AIR_MOTES, 1.2); }
    public static double airGlints() { return get(AIR_GLINTS, 3.0); }
    public static double airDraft() { return get(AIR_DRAFT, 1.5); }
    public static double heartRootThickness() { return get(H_ROOT_THICK, 1.5); }
    public static double heartLimbThickness() { return get(H_LIMB_THICK, 1.35); }
    public static double heartTrunkRadius() { return get(H_TRUNK, 2.0); }
    public static int cradleHeight() { return get(H_CRADLE_HEIGHT, 5); }
    public static double heartSize() { return get(H_GLOW_SIZE, 1.2); }
    public static int heartLight() { return get(H_LIGHT, 15); }
    public static boolean cradleLamps() { return get(H_CRADLE_LAMPS, false); }
    public static double cradleSparkChance() { return get(H_CRADLE_SPARKS, 0.35); }
    public static int beatMotes() { return get(H_BEAT_MOTES, 14); }
    public static int pulsePodsMin() { return get(H_PODS_MIN, 10); }
    public static int pulsePodsMax() { return Math.max(pulsePodsMin(), get(H_PODS_MAX, 14)); }
    public static double pulsePodGrowChance() { return get(H_POD_GROW, 0.11); }
    public static double pulsePodSproutChance() { return get(H_POD_SPROUT, 0.002); }
    public static double pulsePodMinLife() { return get(H_POD_MIN_LIFE, 0.25); }
    public static int pulsePodSpacing() { return get(H_POD_SPACING, 2); }
    public static int pulsePodLight() { return get(H_POD_LIGHT, 6); }
    public static int pulsePodYoungLight() { return get(H_POD_YOUNG_LIGHT, 2); }
    public static int pulsePodRegenTicks() { return get(H_POD_REGEN_TICKS, 100); }
    public static int pulsePodRegenLevel() { return get(H_POD_REGEN_LEVEL, 0); }
    public static int heartRoots() { return get(H_ROOTS, 6); }
    public static int heartRootMin() { return get(H_ROOT_MIN, 8); }
    public static int heartRootMax() { return Math.max(heartRootMin(), get(H_ROOT_MAX, 14)); }
    public static int heartBranches() { return get(H_BRANCHES, 6); }
    public static int heartPoolWidth() { return get(H_POOL, 8); }
    public static int heartFrogsMin() { return get(H_FROGS_MIN, 2); }
    public static int heartFrogsMax() { return Math.max(heartFrogsMin(), get(H_FROGS_MAX, 3)); }
    public static int heartBloomsMin() { return get(H_BLOOMS_MIN, 6); }
    public static int heartBloomsMax() { return Math.max(heartBloomsMin(), get(H_BLOOMS_MAX, 10)); }
    public static int heartVinesMin() { return get(H_VINES_MIN, 4); }
    public static int heartVinesMax() { return Math.max(heartVinesMin(), get(H_VINES_MAX, 6)); }
    public static int heartArches() { return get(H_ARCHES, 5); }

    /** A cave kind's chance inside a domain's outer rim, as a share of its own (1: no change; the Heart Hollow's domainRimWeight). */
    public static double caveRimWeight(String id, double share) {
        if (!HEART.id().equals(id)) return 1;
        return share < heartRimFrom() ? 0 : share < heartRimTo() ? heartRimWeight() : 1;
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static volatile DeepLayer.Settings deepCache;

    /** The slab shape (keel numbers come from the terrain and Inverted Shelf sections). */
    public static DeepLayer.Settings deepLayer() {
        var c = deepCache;
        if (c != null) return c;
        DeepLayer.Settings d = DeepLayer.Settings.DEFAULT;
        var tt = TerrainShapeConfig.tallTerrain();
        double keelFloor = Math.min(tt.keelFloor(), InvertedShelfConfig.shape().floor());
        int wMin = get(WIDTH_MIN, d.widthMin());
        double tMin = get(THICK_MIN, d.thickMin()), topMin = get(TOP_MIN, d.topMin());
        int cMin = get(CROWN_MIN, d.crownMin());
        c = new DeepLayer.Settings(get(ON, d.enabled()), get(CELL, d.cell()), wMin, Math.max(wMin, get(WIDTH_MAX, d.widthMax())), tMin,
                Math.max(tMin, get(THICK_MAX, d.thickMax())), topMin, Math.max(topMin, get(TOP_MAX, d.topMax())), get(BOTTOM_MIN, d.bottomMin()),
                keelFloor - get(CLEARANCE, 6), tt.keelF() - 8, get(SPOUT_CHANCE, d.spoutChance()), get(SPOUT_MIN_WIDTH, d.spoutMinWidth()),
                get(SPOUT_RADIUS, d.spoutRadius()), cMin, Math.max(cMin, get(CROWN_MAX, d.crownMax())), get(GREAT_CELL, d.greatCell()),
                get(GREAT_CHANCE, d.greatChance()), get(GREAT_SEARCH, d.greatSearch()), get(WOBBLE, d.rimWobble()));
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) deepCache = c;
        return c;
    }

    /** The highest shoal top under an ordinary island (its keels stop at terrain keelFloor). */
    public static double underTopPlain() {
        return TerrainShapeConfig.tallTerrain().keelFloor() - get(CLEARANCE, 6);
    }

    public static double slabCover() { return get(COVER, 0.18); }
    public static double slabCoverDense() { return get(COVER_DENSE, 0.25); }
    public static double slabCoverInner() { return get(COVER_INNER, 0.10); }
    public static int greatSpoutReach() { return get(GREAT_REACH, 12); }
    public static double spoutRise() { return get(RISE, 0.6); }
    public static double spoutRiseQuiet() { return get(RISE_QUIET, 0.3); }
    public static double spoutCatchSoundFall() { return get(CATCH_FALL, 3.0); }
    public static double spoutSink() { return get(SINK, 0.15); }
    public static double spoutAcceleration() { return get(ACCEL, 0.1); }
    public static double aliveLife() { return get(ALIVE_LIFE, 0.25); }
    public static double abyssMossFallCut() { return get(MOSS_FALL_CUT, 0.8); }
    public static int hoardVeinTries() { return get(HOARD_TRIES, 6); }
    public static double hoardVeinChance() { return get(HOARD_CHANCE, 0.3); }
    public static double poolChance() { return get(POOL_CHANCE, 0.35); }
    public static int poolWidthMin() { return get(POOL_MIN, 3); }
    public static int poolWidthMax() { return Math.max(poolWidthMin(), get(POOL_MAX, 5)); }
    public static int biomeTop() { return get(BIOME_TOP, -8); }
    public static int biomeBottom() { return get(BIOME_BOTTOM, -60); }
    public static boolean veil() { return get(VEIL, true); }
    public static int veilBottom() { return get(VEIL_BOTTOM, -6); }
    public static int veilTop() { return Math.max(veilBottom() + 1, get(VEIL_TOP, 8)); }
    public static int veilSamples() { return get(VEIL_SAMPLES, 8); }
    public static double veilOpacity() { return get(VEIL_OPACITY, 0.93); }
    public static double veilFromBelow() { return get(VEIL_FROM_BELOW, 0.55); }
    public static int deepFogEnd() { return get(DEEP_FOG, 128); }
    public static double deepFogStart() { return get(D_FOG_NEAR, 0.3); }
    public static double abyssMossCover() { return get(D_MOSS_COVER, 0.22); }
    public static double abyssMossPatchScale() { return get(D_MOSS_SCALE, 9.0); }
    public static double sprayMossReach() { return get(D_SPRAY_REACH, 6.0); }
    public static double sprayMossCover() { return get(D_SPRAY_COVER, 0.75); }
    public static int tideMossHeight() { return get(D_TIDE_HEIGHT, 3); }
    public static double tideMossSpray() { return get(D_TIDE_SPRAY, 0.8); }
    public static int deepFogColor() { return get(FOG_HIGH, 0x14324A); }
    public static double deepCloudShow() { return get(D_CLOUDS, 0.0); }
    public static double deepBlend() { return get(D_BLEND, 6.0); }
    public static double deepLight() { return get(D_LIGHT, 0.4); }
    public static int deepLightColor() { return get(LIGHT_COLOR, 0x8FD6E2); }
    /** Whether the deep layer is on at all: off, the band under the keels keeps the End's own look too. */
    public static boolean deepOn() { return get(ON, true); }
    public static int deepFogColorSea() { return get(FOG_SEA, 0x1B4A57); }
    public static double keelMossCover() { return get(D_KEEL_COVER, 0.2); }
    public static int keelMossClimb() { return get(D_KEEL_CLIMB, 4); }
    public static int spoutCrownLight() { return get(D_CROWN_LIGHT, 12); }
    public static int spoutCrownDome() { return get(D_CROWN_DOME, 2); }
    public static int abyssMossLight() { return get(D_MOSS_LIGHT, 6); }
    public static int abyssMossLightQuiet() { return Math.min(abyssMossLight(), get(D_MOSS_LIGHT_QUIET, 2)); }
    public static double needleChance() { return get(D_NEEDLE_CHANCE, 0.35); }
    public static int needlesPerChunk() { return get(F_NEEDLES_MAX, 2); }
    public static int needleHeightMin() { return get(F_NEEDLE_MIN, 3); }
    public static int needleHeightMax() { return Math.max(needleHeightMin(), get(F_NEEDLE_MAX, 9)); }
    public static double upfallClusterChance() { return get(D_CLUSTER_CHANCE, 0.0008); }
    public static double driftvineChance() { return get(D_VINE_CHANCE, 0.012); }
    public static int driftvineMin() { return get(F_VINE_MIN, 2); }
    public static int driftvineMax() { return Math.max(driftvineMin(), get(F_VINE_MAX, 7)); }
    public static double dripRodChance() { return get(D_ROD_CHANCE, 0.2); }
    public static double driftvineLifeShare() { return get(D_VINE_LIFE, 0.5); }

    public static double screeCover() { return get(D_SCREE, 0.16); }

    public static double hollowHoardShare() { return get(F_HOLLOW_HOARD, 0.4); }

    private static volatile DeepLayer.Forms formsCache;

    /** The deep layer's forms: shoal lobes and keels, sea stacks, shards. */
    public static DeepLayer.Forms deepForms() {
        var c = formsCache;
        if (c != null) return c;
        DeepLayer.Forms d = DeepLayer.Forms.DEFAULT;
        int lMin = get(F_LOBES_MIN, d.lobesMin());
        double kMin = get(F_KEEL_MIN, d.keelMin()), srMin = get(F_STACK_RMIN, d.stackRadiusMin()), stMin = get(F_STACK_TOP_MIN, d.stackTopMin());
        double shMin = get(F_SHARD_RMIN, d.shardRadiusMin()), shTop = get(F_SHARD_TOP_MIN, d.shardTopMin());
        c = new DeepLayer.Forms(lMin, Math.max(lMin, get(F_LOBES_MAX, d.lobesMax())), get(F_SPREAD, d.lobeSpread()), get(F_STEP, d.lobeStep()),
                get(F_TOP_NOISE, d.topNoise()), get(F_TOP_SCALE, d.topNoiseScale()), get(F_TILT, d.tiltMax()), kMin, Math.max(kMin, get(F_KEEL_MAX, d.keelMax())),
                get(F_DRIP_LEN, d.dripLength()), get(F_DRIP_SHARE, d.dripShare()), get(F_GREAT_CHANCE, d.greatShoalChance()),
                get(F_GREAT_SCALE, d.greatShoalScale()), get(F_STACK_CELL, d.stackCell()), get(F_STACK_CHANCE, d.stackChance()), srMin,
                Math.max(srMin, get(F_STACK_RMAX, d.stackRadiusMax())), stMin, Math.max(stMin, get(F_STACK_TOP_MAX, d.stackTopMax())),
                get(F_TETHER, d.tetherChance()), get(F_SHARD_CHANCE, d.shardChance()), shMin, Math.max(shMin, get(F_SHARD_RMAX, d.shardRadiusMax())),
                shTop, Math.max(shTop, get(F_SHARD_TOP_MAX, d.shardTopMax())), io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL,
                get(F_STACK_GAP, d.stackGap()), get(F_TETHER_BODY, d.tetherBody()), get(F_TETHER_ROOT, d.tetherRoot()), get(F_TETHER_FLARE, d.tetherFlare()),
                get(F_STACK_UNDER, d.stackUnderClear()), get(F_SHARD_CLEAR, d.shardClear()), get(F_SPAN_CHANCE, d.spanChance()),
                get(F_SPAN_GAP_MIN, d.spanGapMin()), get(F_SPAN_GAP_MAX, d.spanGapMax()), get(F_SPAN_SLOPE, d.spanSlope()), get(F_SPAN_WIDTH, d.spanWidth()),
                get(F_SPAN_THICK, d.spanThick()), get(F_SPAN_SAG, d.spanSag()), get(F_SPAN_BROKEN, d.spanBroken()), get(F_SPAN_BREAK, d.spanBreakMax()),
                get(F_HOLLOW, d.hollowChance()), get(F_HOLLOW_MIN, d.hollowHeightMin()), get(F_HOLLOW_MAX, d.hollowHeightMax()), get(F_HOLLOW_SLOPE, d.hollowSlope()),
                get(F_ARCH, d.archChance()), get(F_ARCH_MOST, d.archMost()), get(F_ARCH_RISE, d.archRise()), get(F_CEIL_SOFT, d.ceilingSoftness()));
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) formsCache = c;
        return c;
    }

    // last, so every kind's default above is set (static initialisers run in order)
    static {
        DEFAULT_KINDS.add(HEART);
        DEFAULT_CHANCES.put(HEART.id(), HEART_CHANCE);
        DEFAULT_KINDS.add(BREACH);
        DEFAULT_CHANCES.put(BREACH.id(), BREACH_CHANCE);
        DEFAULT_KINDS.add(LANTERN);
        DEFAULT_CHANCES.put(LANTERN.id(), LANTERN_CHANCE);
        DEFAULT_KINDS.add(CRYSTAL);
        DEFAULT_CHANCES.put(CRYSTAL.id(), CRYSTAL_CHANCE);
        DEFAULT_KINDS.add(GROTTO);
        DEFAULT_CHANCES.put(GROTTO.id(), GROTTO_CHANCE);
    }
}
