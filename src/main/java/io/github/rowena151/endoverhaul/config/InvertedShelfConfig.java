package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.terrain.InvertedShelf;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Inverted Shelf's numbers (1.0.0), in {@link EndOverhaulConfig}'s STARTUP spec under {@code invertedShelf}: where
 * its patches lie, the hanging range's shape, what hangs from it and its air on the client. Kept in their own class so
 * the big config file only gains a line. World gen reads the settings records, built once the spec has loaded.
 */
public final class InvertedShelfConfig {
    private InvertedShelfConfig() {}

    // defaults of the values outside the settings records (each used by the spec and by its getter's fallback)
    static final double VINE_QUIET_DEFAULT = 0.003, VINE_ALIVE_DEFAULT = 0.012, BERRY_DEFAULT = 0.3, ROD_QUIET_DEFAULT = 0.1, ROD_ALIVE_DEFAULT = 0.6,
            MOTES_DEFAULT = 3.0, DUST_DEFAULT = 1.5, SLATE_GAP_DEFAULT = 2.0;
    static final int VINE_MAX_DEFAULT = 9, VINE_MIN_DEFAULT = 2, VINE_AGE_MIN_DEFAULT = 14, VINE_AGE_MAX_DEFAULT = 21, MOTE_RANGE_DEFAULT = 24;

    private static ModConfigSpec.BooleanValue ENABLED;
    private static ModConfigSpec.IntValue BIOME_FLOOR, BIOME_ABOVE, CRYSTAL_CELL, VEINS_MIN, VEINS_MAX, STUBS, STUB_LEN, GUARD_VINE, CLUSTER_MIN_RADIUS, PRISMS_MIN, PRISMS_MAX, PRISM_MIN_LEN, PRISM_MAX_LEN, PRISM_CORE_STEP, VINES_PER, VINE_REACH, CHANDELIER_CELL, SCALE, JAG_SCALE, CELL, SHELF_EVERY, VINE_MAX, VINE_MIN, VINE_AGE_MIN, VINE_AGE_MAX, MOTE_RANGE;
    private static ModConfigSpec.DoubleValue COVER_INNER, COVER_OUTER, COVER_RAMP, INNER_LIMIT, INNER_RAMP, CLEAR_RAMP, COVER_DOMAIN, DOMAIN_BAND, EDGE_RAMP, MIN_R, FULL_R, RIM_F, BASE_MAX, BASE_STEP,
            SPIRE_CHANCE, SPIRE_MIN_R, SPIRE_MAX_R, SPIRE_MIN_LEN, SPIRE_MAX_LEN, TIER_H, SHELF_CHANCE, SHELF_OUT, SHELF_THICK, FLOOR,
            THICK_EXP, THIN_DEPTH, JAG_SHARE, THIN_SPIRE, FADE_RADIUS, REACH_UP, SHELF_TAPER, INNER_F,
            VINE_QUIET, VINE_ALIVE, BERRY, ROD_QUIET, ROD_ALIVE, MOTES, DUST, SLATE_GAP;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        EndZones.Inverted p = EndZones.Inverted.DEFAULT;
        InvertedShelf.Settings t = InvertedShelf.Settings.DEFAULT;
        b.comment("Inverted Shelf (docs/11, 1.0.0): rare noise patches from a domain's outer rim out into the deep Wastes. The islands there",
                "keep a plain End Stone top, but their undersides are a second land upside down: rolling ground with stepped spires and jutting",
                "shelves, thinning to a bare lip at the island's edge, under Upfall Clusters set close enough that you can walk all of it. Alive (living dragons near), Driftvine and End Rod lanterns hang thick and motes fall upward",
                "toward the rock; quiet, the stone is bare and a slow dust drifts up. Placement changes seam existing worlds.").push("invertedShelf");
        SCALE = b.comment("Rough size of an Inverted Shelf patch, End blocks (the patch noise's grid).").defineInRange("patchScale", p.scale(), 16, 4096);
        COVER_INNER = b.comment("Share of the eligible land in patches at a domain's edge.").defineInRange("coverInner", p.coverInner(), 0.0, 0.95);
        COVER_OUTER = b.comment("Share of the land in patches coverRamp Overworld blocks past every domain's edge and beyond (the deep Wastes).")
                .defineInRange("coverOuter", p.coverOuter(), 0.0, 0.95);
        COVER_RAMP = b.comment("Overworld blocks past the nearest domain's edge over which the cover grows from coverInner to coverOuter.")
                .defineInRange("coverRamp", p.coverRamp(), 1.0, 10000.0);
        INNER_LIMIT = b.comment("Share of a domain's radius inside which no patch lies (0: anywhere past the Eyrie's clearing, Dec 21).")
                .defineInRange("innerLimit", p.innerLimit(), 0.0, 2.0);
        INNER_RAMP = b.comment("Share of a domain's radius past innerLimit over which the cover fades in from nothing, so the patches thin out toward",
                "a domain's inner part instead of ending in a straight cut.").defineInRange("innerRamp", p.innerRamp(), 0.0, 1.0);
        CLEAR_RAMP = b.comment("End blocks past the Eyrie's clearing and a First Margin's farthest edge over which the cover fades in from nothing.")
                .defineInRange("clearRamp", p.clearRamp(), 0.0, 2000.0);
        COVER_DOMAIN = b.comment("Share of the eligible land in patches inside a living domain's rim, past innerLimit, where its dragon's life is full",
                "(so the range is seen alive: Driftvine, lanterns, motes); the Eyrie's clearing, Margins, Grove pockets and the structures' clearance stay theirs.")
                .defineInRange("coverDomain", p.coverDomain(), 0.0, 0.95);
        DOMAIN_BAND = b.comment("Share of a domain's radius in from its edge over which the cover grows from coverInner (at the edge) to coverDomain.")
                .defineInRange("domainBand", p.domainBand(), 0.0, 1.0);
        ENABLED = b.comment("The hanging range under the patches' big islands (off: the biome stays, the undersides are as elsewhere).").define("hangingRange", t.enabled());
        EDGE_RAMP = b.comment("How softly the range grows in from a patch's edge (patch-rank units; smaller is sharper).").defineInRange("edgeRamp", t.edgeRamp(), 0.001, 1.0);
        MIN_R = b.comment("Islands smaller than this (radius, blocks) hang nothing.").defineInRange("minIslandRadius", t.minRadius(), 0.0, 500.0);
        FULL_R = b.comment("Islands this big or bigger (radius, blocks) hang fully; between, the range grows with the island.").defineInRange("fullIslandRadius", t.fullRadius(), 1.0, 500.0);
        RIM_F = b.comment("Island height (vanilla island-height units, 80 a full plateau) where hanging starts; the thin rim hangs nothing.").defineInRange("rimHeight", t.rimF(), 8.5, 79.0);
        INNER_F = b.comment("Island height past which the range hangs fully; from rimHeight in to here it grows from nothing, so the spires shrink and go",
                "toward an island's edge and leave a bare lip to walk (and flip) round.").defineInRange("fullHeight", t.innerF(), 9.0, 80.0);
        BASE_MAX = b.comment("Deepest the rolling underside hangs below the vanilla bottom, blocks.").defineInRange("undersideDepth", t.baseMax(), 0.0, 60.0);
        BASE_STEP = b.comment("Height of one downward step of the underside, blocks (1: a flipped player can walk it).").defineInRange("terraceHeight", t.baseStep(), 1.0, 16.0);
        JAG_SCALE = b.comment("Size of the patches where the underside hangs deeper or shallower, blocks.").defineInRange("undersideJagScale", t.baseJagScale(), 2, 1024);
        CELL = b.comment("Grid, blocks, that may hold one hanging spire per cell.").defineInRange("spireCell", t.spireCell(), 4, 128);
        SPIRE_CHANCE = b.comment("Chance per cell of a spire.").defineInRange("spireChance", t.spireChance(), 0.0, 1.0);
        SPIRE_MIN_R = b.comment("Least radius of a spire's top tier, blocks.").defineInRange("spireMinRadius", t.spireMinR(), 1.0, 16.0);
        SPIRE_MAX_R = b.comment("Greatest radius of a spire's top tier, blocks.").defineInRange("spireMaxRadius", t.spireMaxR(), 1.0, 16.0);
        SPIRE_MIN_LEN = b.comment("Shortest spire under the underside (thick island, deep in a patch), blocks.").defineInRange("spireMinLength", t.spireMinLen(), 2.0, 80.0);
        SPIRE_MAX_LEN = b.comment("Longest spire under the underside, blocks.").defineInRange("spireMaxLength", t.spireMaxLen(), 2.0, 80.0);
        TIER_H = b.comment("Height of one tier of a spire (it narrows tier by tier to a needle), blocks.").defineInRange("tierHeight", t.tierHeight(), 1.0, 16.0);
        SHELF_CHANCE = b.comment("Chance a spire carries shelves (thin plates jutting out past their tier: ledges to stand on).").defineInRange("shelfChance", t.shelfChance(), 0.0, 1.0);
        SHELF_EVERY = b.comment("Tiers between a spire's shelves.").defineInRange("shelfEvery", t.shelfEvery(), 1, 32);
        SHELF_OUT = b.comment("How far a shelf juts out past its tier, blocks.").defineInRange("shelfOut", t.shelfOut(), 0.0, 12.0);
        SHELF_THICK = b.comment("Thickness of a shelf, blocks.").defineInRange("shelfThickness", t.shelfThick(), 1.0, 6.0);
        FLOOR = b.comment("Nothing hangs below this y (the void-tear sea lies at -56).").defineInRange("floor", t.floor(), -54.0, 20.0);
        THICK_EXP = b.comment("Exponent of the island's thickness curve from rim to plateau that deepens the range (under 1: thick soon after the rim).")
                .defineInRange("thicknessExponent", t.thickExp(), 0.1, 4.0);
        THIN_DEPTH = b.comment("Share of the underside's depth a thin island (just past rimHeight) still hangs; the rest grows with thickness.")
                .defineInRange("thinUndersideShare", t.thinDepth(), 0.0, 1.0);
        JAG_SHARE = b.comment("Share of the underside's depth the jag noise takes away where it hangs shallowest.").defineInRange("undersideJagShare", t.jagShare(), 0.0, 1.0);
        THIN_SPIRE = b.comment("Share of the spires' length a thin island still hangs; the rest grows with thickness.").defineInRange("thinSpireShare", t.thinSpire(), 0.0, 1.0);
        FADE_RADIUS = b.comment("Share of a spire's radius left where the range fades out at a patch's edge; the rest grows with its strength.")
                .defineInRange("fadeSpireRadiusShare", t.fadeRadius(), 0.1, 1.0);
        REACH_UP = b.comment("Blocks the hanging rock reaches up into the island past its vanilla bottom (so they are one piece of rock).")
                .defineInRange("reachIntoIsland", t.reachUp(), 0.0, 16.0);
        SHELF_TAPER = b.comment("Share of shelfOut a spire's deepest shelf loses (shelves narrow down the spire).").defineInRange("shelfTaper", t.shelfTaper(), 0.0, 1.0);
        SLATE_GAP = b.comment("Blocks above the island's vanilla bottom below which the hanging range stays End Stone (no Void Slate): pale rock under a dark core.")
                .defineInRange("slateGap", SLATE_GAP_DEFAULT, -8.0, 16.0);
        VINE_QUIET = b.comment("Chance an underside block grows a Driftvine where no dragon gives life (world gen reads the seeded life).").defineInRange("vineQuiet", VINE_QUIET_DEFAULT, 0.0, 1.0);
        VINE_ALIVE = b.comment("Chance an underside block grows a Driftvine where a dragon's life is full.").defineInRange("vineAlive", VINE_ALIVE_DEFAULT, 0.0, 1.0);
        VINE_MIN = b.comment("Shortest Driftvine grown on the undersides, blocks.").defineInRange("vineMinLength", VINE_MIN_DEFAULT, 1, 32);
        VINE_MAX = b.comment("Longest Driftvine grown on the undersides, blocks.").defineInRange("vineMaxLength", VINE_MAX_DEFAULT, 1, 32);
        VINE_AGE_MIN = b.comment("Least age of a grown Driftvine's tip (0-25; older tips grow less).").defineInRange("vineTipAgeMin", VINE_AGE_MIN_DEFAULT, 0, 25);
        VINE_AGE_MAX = b.comment("Greatest age of a grown Driftvine's tip (0-25).").defineInRange("vineTipAgeMax", VINE_AGE_MAX_DEFAULT, 0, 25);
        BERRY = b.comment("Share of Driftvine segments grown ripe (with Driftberries) where life is full; none where it is 0.").defineInRange("berryShare", BERRY_DEFAULT, 0.0, 1.0);
        ROD_QUIET = b.comment("Chance a spire's needle tip hangs an End Rod lantern where no dragon gives life.").defineInRange("lanternQuiet", ROD_QUIET_DEFAULT, 0.0, 1.0);
        ROD_ALIVE = b.comment("Chance a spire's needle tip hangs an End Rod lantern where a dragon's life is full.").defineInRange("lanternAlive", ROD_ALIVE_DEFAULT, 0.0, 1.0);
        BIOME_FLOOR = b.comment("Change plan 2026-12-20: the Shelf is a vertical biome under other biomes' islands (VerticalBiomeRule endoverhaul:inverted_shelf).",
                "Lowest block y it claims under a hanging range (the deep layer's biomes own what lies below).").defineInRange("biomeFloor", -14, -64, 120);
        BIOME_ABOVE = b.comment("Blocks below the island's underside top (where the hanging rock meets the island) the biome starts, so the island's own top keeps its biome.")
                .defineInRange("biomeBelowIsland", 2, 0, 64);
        CRYSTAL_CELL = b.comment("Grid, blocks, that holds one Upfall Cluster per cell on the undersides (a flip field; gravity.clusterField*), so the fields join",
                "and the whole ceiling can be walked, out past the island's edge.").defineInRange("crystalCell", 9, 4, 256);
        VEINS_MIN = b.comment("Fewest veined blocks a wild Upfall Cluster starts with round its foot (gravity.vein*; it grows more in time).").defineInRange("crystalVeinsMin", 4, 0, 64);
        VEINS_MAX = b.comment("Most veined blocks a wild Upfall Cluster starts with.").defineInRange("crystalVeinsMax", 9, 0, 64);
        STUBS = b.comment("Most short Upfall Crystal prisms grown round each Upfall Cluster, so every one stands in a small crystal patch.").defineInRange("crystalStubs", 4, 0, 16);
        STUB_LEN = b.comment("Longest of those short prisms, blocks.").defineInRange("crystalStubLength", 4, 1, 16);
        GUARD_VINE = b.comment("Blocks below an Upfall Cluster its guaranteed Driftvine reach.").defineInRange("guardVineLength", 8, 1, 31);
        VINES_PER = b.comment("Driftvine grown within vineReach of every Upfall Cluster and chandelier (a break never leaves you without one to grab).").defineInRange("vinesPerCluster", 2, 0, 16);
        VINE_REACH = b.comment("Blocks round a cluster its guaranteed Driftvine hang within.").defineInRange("vineReach", 4, 1, 8);
        CHANDELIER_CELL = b.comment("Grid, blocks, that may hold one Upfall Chandelier (its centre is the deepest underside near the cell's pick).").defineInRange("chandelierCell", 96, 32, 1024);
        CLUSTER_MIN_RADIUS = b.comment("Islands smaller than this (radius, blocks) hang no Upfall Chandelier.").defineInRange("chandelierMinIslandRadius", 40, 0, 500);
        PRISMS_MIN = b.comment("Fewest pearl prisms in an Upfall Chandelier (the four core prisms count as one).").defineInRange("chandelierPrismsMin", 6, 1, 16);
        PRISMS_MAX = b.comment("Most pearl prisms in an Upfall Chandelier.").defineInRange("chandelierPrismsMax", 9, 1, 16);
        PRISM_MIN_LEN = b.comment("Shortest chandelier prism, blocks.").defineInRange("prismMinLength", 10, 1, 48);
        PRISM_MAX_LEN = b.comment("Longest chandelier prism (the core), blocks.").defineInRange("prismMaxLength", 24, 1, 48);
        PRISM_CORE_STEP = b.comment("Blocks each of the four core prisms is shorter than the one before it (0: all as long as the core).").defineInRange("prismCoreStep", 3, 0, 16);
        MOTES = b.comment("Glowing motes falling upward to the Upfall Crystals hanging over you per tick at full live life (client).").defineInRange("upfallMotes", MOTES_DEFAULT, 0.0, 50.0);
        DUST = b.comment("Grey dust drifting slowly up to them per tick where life is 0 (client); it gives way to motes as life rises.")
                .defineInRange("upfallDust", DUST_DEFAULT, 0.0, 50.0);
        MOTE_RANGE = b.comment("Blocks from you to the farthest crystal that draws them (client).").defineInRange("upfallRange", MOTE_RANGE_DEFAULT, 4, 40);
        b.pop();
    }

    private static volatile EndZones.Inverted placementCache;
    private static volatile InvertedShelf.Settings shapeCache;

    /** Where the patches lie (read once the STARTUP spec has loaded; defaults before). */
    public static EndZones.Inverted placement() {
        var c = placementCache;
        if (c != null) return c;
        EndZones.Inverted d = EndZones.Inverted.DEFAULT;
        c = new EndZones.Inverted(i(SCALE, d.scale()), v(COVER_INNER, d.coverInner()), v(COVER_OUTER, d.coverOuter()), v(COVER_RAMP, d.coverRamp()),
                v(INNER_LIMIT, d.innerLimit()), v(INNER_RAMP, d.innerRamp()), v(CLEAR_RAMP, d.clearRamp()), v(COVER_DOMAIN, d.coverDomain()), v(DOMAIN_BAND, d.domainBand()));
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) placementCache = c;
        return c;
    }

    /** The hanging range's shape (read once the STARTUP spec has loaded; defaults before). */
    public static InvertedShelf.Settings shape() {
        var c = shapeCache;
        if (c != null) return c;
        InvertedShelf.Settings d = InvertedShelf.Settings.DEFAULT;
        double minR = v(MIN_R, d.minRadius()), sMin = v(SPIRE_MIN_R, d.spireMinR()), lMin = v(SPIRE_MIN_LEN, d.spireMinLen());
        c = new InvertedShelf.Settings(b(ENABLED, d.enabled()), v(EDGE_RAMP, d.edgeRamp()), minR, Math.max(minR + 1, v(FULL_R, d.fullRadius())),
                v(RIM_F, d.rimF()), v(BASE_MAX, d.baseMax()), v(BASE_STEP, d.baseStep()), i(JAG_SCALE, d.baseJagScale()), i(CELL, d.spireCell()),
                v(SPIRE_CHANCE, d.spireChance()), sMin, Math.max(sMin, v(SPIRE_MAX_R, d.spireMaxR())), lMin, Math.max(lMin, v(SPIRE_MAX_LEN, d.spireMaxLen())),
                v(TIER_H, d.tierHeight()), v(SHELF_CHANCE, d.shelfChance()), i(SHELF_EVERY, d.shelfEvery()), v(SHELF_OUT, d.shelfOut()),
                v(SHELF_THICK, d.shelfThick()), v(FLOOR, d.floor()), v(THICK_EXP, d.thickExp()), v(THIN_DEPTH, d.thinDepth()), v(JAG_SHARE, d.jagShare()),
                v(THIN_SPIRE, d.thinSpire()), v(FADE_RADIUS, d.fadeRadius()), v(REACH_UP, d.reachUp()), v(SHELF_TAPER, d.shelfTaper()), v(INNER_F, d.innerF()));
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) shapeCache = c;
        return c;
    }

    public static int biomeFloor() { return i(BIOME_FLOOR, -14); }
    public static int biomeBelowIsland() { return i(BIOME_ABOVE, 2); }
    public static int crystalCell() { return i(CRYSTAL_CELL, 9); }
    public static int crystalVeinsMin() { return i(VEINS_MIN, 4); }
    public static int crystalVeinsMax() { return Math.max(crystalVeinsMin(), i(VEINS_MAX, 9)); }
    public static int crystalStubs() { return i(STUBS, 4); }
    public static int crystalStubLength() { return i(STUB_LEN, 4); }
    public static int guardVineLength() { return i(GUARD_VINE, 8); }
    public static int vinesPerCluster() { return i(VINES_PER, 2); }
    public static int vineReach() { return i(VINE_REACH, 4); }
    public static int chandelierCell() { return i(CHANDELIER_CELL, 96); }
    public static int chandelierMinIslandRadius() { return i(CLUSTER_MIN_RADIUS, 40); }
    public static int chandelierPrismsMin() { return i(PRISMS_MIN, 6); }
    public static int chandelierPrismsMax() { return Math.max(chandelierPrismsMin(), i(PRISMS_MAX, 9)); }
    public static int prismMinLength() { return i(PRISM_MIN_LEN, 10); }
    public static int prismMaxLength() { return Math.max(prismMinLength(), i(PRISM_MAX_LEN, 24)); }
    public static int prismCoreStep() { return i(PRISM_CORE_STEP, 3); }

    public static double vineQuiet() { return v(VINE_QUIET, VINE_QUIET_DEFAULT); }
    public static double vineAlive() { return v(VINE_ALIVE, VINE_ALIVE_DEFAULT); }
    public static int vineMaxLength() { return i(VINE_MAX, VINE_MAX_DEFAULT); }
    public static int vineMinLength() { return Math.min(vineMaxLength(), i(VINE_MIN, VINE_MIN_DEFAULT)); }
    public static int vineTipAgeMin() { return i(VINE_AGE_MIN, VINE_AGE_MIN_DEFAULT); }
    public static int vineTipAgeMax() { return Math.max(vineTipAgeMin(), i(VINE_AGE_MAX, VINE_AGE_MAX_DEFAULT)); }
    public static double berryShare() { return v(BERRY, BERRY_DEFAULT); }
    public static double lanternQuiet() { return v(ROD_QUIET, ROD_QUIET_DEFAULT); }
    public static double lanternAlive() { return v(ROD_ALIVE, ROD_ALIVE_DEFAULT); }
    public static double slateGap() { return v(SLATE_GAP, SLATE_GAP_DEFAULT); }
    public static double upfallMotes() { return v(MOTES, MOTES_DEFAULT); }
    public static double upfallDust() { return v(DUST, DUST_DEFAULT); }
    public static int upfallRange() { return i(MOTE_RANGE, MOTE_RANGE_DEFAULT); }

    private static boolean b(ModConfigSpec.BooleanValue x, boolean fallback) {
        try {
            return x == null ? fallback : x.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static int i(ModConfigSpec.IntValue x, int fallback) {
        try {
            return x == null ? fallback : x.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static double v(ModConfigSpec.DoubleValue x, double fallback) {
        try {
            return x == null ? fallback : x.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }
}
