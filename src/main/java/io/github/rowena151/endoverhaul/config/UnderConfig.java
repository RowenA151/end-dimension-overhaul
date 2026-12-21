package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The underground track's numbers (plan "Deep layer", "Small cave biomes", Dec 21), in {@link EndOverhaulConfig}'s
 * STARTUP spec: {@code deepLayer} (the slabs, Tearspouts, Abyss Moss, the veil). Kept in their own class so the big
 * config file only gains a line. World gen reads the settings record, built once the spec has loaded.
 */
public final class UnderConfig {
    private UnderConfig() {}

    private static ModConfigSpec.BooleanValue ON, VEIL;
    private static ModConfigSpec.IntValue CELL, WIDTH_MIN, WIDTH_MAX, SPOUT_MIN_WIDTH, SPOUT_RADIUS, CROWN_MIN, CROWN_MAX, GREAT_CELL, GREAT_SEARCH,
            BIOME_TOP, BIOME_BOTTOM, CLEARANCE, HOARD_TRIES, POOL_MIN, POOL_MAX, VEIL_BOTTOM, VEIL_TOP, VEIL_LAYERS, DEEP_FOG, GREAT_REACH;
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
        SINK = b.comment("Speed you sink in a Tearspout while crouching, blocks a tick.").defineInRange("spoutSink", 0.15, 0.01, 1.0);
        ACCEL = b.comment("How fast a Tearspout brings you up to speed, blocks a tick per tick (a fall in is caught at once).").defineInRange("spoutAcceleration", 0.1, 0.01, 1.0);
        ALIVE_LIFE = b.comment("Life (from the dragons above, same x, z) at or above which the layer is alive: moss glows at 4, spouts run at spoutRise.")
                .defineInRange("aliveLife", 0.25, 0.0, 1.0);
        MOSS_FALL_CUT = b.comment("Share of fall damage Abyss Moss takes away when you land on it.").defineInRange("abyssMossFallCut", 0.8, 0.0, 1.0);
        HOARD_TRIES = b.comment("Spots per chunk tried for a Hoard Crystal vein on a slab's rim.").defineInRange("hoardVeinTries", 6, 0, 64);
        HOARD_CHANCE = b.comment("Chance a tried rim spot gets a vein (3x the island cores' rate).").defineInRange("hoardVeinChance", 0.3, 0.0, 1.0);
        POOL_CHANCE = b.comment("Chance a chunk with slab tops in it gets one small tear pool (one block deep, sealed slate floor).").defineInRange("poolChance", 0.1, 0.0, 1.0);
        POOL_MIN = b.comment("Narrowest slab-top tear pool, blocks.").defineInRange("poolWidthMin", 3, 1, 8);
        POOL_MAX = b.comment("Widest slab-top tear pool, blocks.").defineInRange("poolWidthMax", 5, 1, 8);
        BIOME_TOP = b.comment("Highest y the deep_shelf biome claims (it lies under every surface biome below this).").defineInRange("biomeTop", -8, -60, 40);
        BIOME_BOTTOM = b.comment("Lowest y the deep_shelf biome claims. Keep it above -61: the quart at the world's floor keeps the surface biome,",
                "since world gen asks a chunk's biome there for features placed without a height.").defineInRange("biomeBottom", -60, -60, 40);
        VEIL = b.comment("Client: draw the fog veil that hides the deep layer from the surface.").define("veil", true);
        VEIL_BOTTOM = b.comment("Client: the veil's lower face, y.").defineInRange("veilBottom", -6, -56, 60);
        VEIL_TOP = b.comment("Client: the veil's upper face, y.").defineInRange("veilTop", 8, -56, 60);
        VEIL_LAYERS = b.comment("Client: sheets the veil is drawn as.").defineInRange("veilLayers", 4, 1, 12);
        VEIL_OPACITY = b.comment("Client: how much of the layer the veil hides seen from above (1: all; a little less leaves a faint hint).").defineInRange("veilOpacity", 0.93, 0.0, 1.0);
        VEIL_FROM_BELOW = b.comment("Client: the veil's opacity looking up from inside the layer, as a share of veilOpacity (the islands show dim).")
                .defineInRange("veilFromBelow", 0.55, 0.0, 1.0);
        DEEP_FOG = b.comment("Client: how far you see inside the deep layer (below veilBottom), blocks.").defineInRange("deepFogEnd", 64, 8, 1024);
        b.pop();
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

    public static double slabCover() { return get(COVER, 0.18); }
    public static double slabCoverDense() { return get(COVER_DENSE, 0.25); }
    public static double slabCoverInner() { return get(COVER_INNER, 0.10); }
    public static int greatSpoutReach() { return get(GREAT_REACH, 12); }
    public static double spoutRise() { return get(RISE, 0.6); }
    public static double spoutRiseQuiet() { return get(RISE_QUIET, 0.3); }
    public static double spoutSink() { return get(SINK, 0.15); }
    public static double spoutAcceleration() { return get(ACCEL, 0.1); }
    public static double aliveLife() { return get(ALIVE_LIFE, 0.25); }
    public static double abyssMossFallCut() { return get(MOSS_FALL_CUT, 0.8); }
    public static int hoardVeinTries() { return get(HOARD_TRIES, 6); }
    public static double hoardVeinChance() { return get(HOARD_CHANCE, 0.3); }
    public static double poolChance() { return get(POOL_CHANCE, 0.1); }
    public static int poolWidthMin() { return get(POOL_MIN, 3); }
    public static int poolWidthMax() { return Math.max(poolWidthMin(), get(POOL_MAX, 5)); }
    public static int biomeTop() { return get(BIOME_TOP, -8); }
    public static int biomeBottom() { return get(BIOME_BOTTOM, -60); }
    public static boolean veil() { return get(VEIL, true); }
    public static int veilBottom() { return get(VEIL_BOTTOM, -6); }
    public static int veilTop() { return Math.max(veilBottom() + 1, get(VEIL_TOP, 8)); }
    public static int veilLayers() { return get(VEIL_LAYERS, 4); }
    public static double veilOpacity() { return get(VEIL_OPACITY, 0.93); }
    public static double veilFromBelow() { return get(VEIL_FROM_BELOW, 0.55); }
    public static int deepFogEnd() { return get(DEEP_FOG, 64); }
}
