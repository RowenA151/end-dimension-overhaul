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

    private static ModConfigSpec.BooleanValue ENABLED;
    private static ModConfigSpec.IntValue SCALE, JAG_SCALE, CELL, SHELF_EVERY, VINE_MAX, MOTE_RANGE;
    private static ModConfigSpec.DoubleValue COVER_INNER, COVER_OUTER, COVER_RAMP, INNER_LIMIT, EDGE_RAMP, MIN_R, FULL_R, RIM_F, BASE_MAX, BASE_STEP,
            SPIRE_CHANCE, SPIRE_MIN_R, SPIRE_MAX_R, SPIRE_MIN_LEN, SPIRE_MAX_LEN, TIER_H, SHELF_CHANCE, SHELF_OUT, SHELF_THICK, FLOOR,
            VINE_QUIET, VINE_ALIVE, BERRY, ROD_QUIET, ROD_ALIVE, BUD_CHANCE, MOTES, DUST;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        EndZones.Inverted p = EndZones.Inverted.DEFAULT;
        InvertedShelf.Settings t = InvertedShelf.Settings.DEFAULT;
        b.comment("Inverted Shelf (docs/11, 1.0.0): rare noise patches from a domain's outer rim out into the deep Wastes. The big islands there",
                "keep a plain End Stone top, but their undersides hang far down in flat, downward-facing terraces with a range of stepped spires",
                "and jutting shelves under them. Alive (living dragons near), Driftvine and End Rod lanterns hang thick and motes fall upward",
                "toward the rock; quiet, the stone is bare and a slow dust drifts up. Placement changes seam existing worlds.").push("invertedShelf");
        SCALE = b.comment("Rough size of an Inverted Shelf patch, End blocks (the patch noise's grid).").defineInRange("patchScale", p.scale(), 16, 4096);
        COVER_INNER = b.comment("Share of the eligible land in patches at a domain's edge.").defineInRange("coverInner", p.coverInner(), 0.0, 0.95);
        COVER_OUTER = b.comment("Share of the land in patches coverRamp Overworld blocks past every domain's edge and beyond (the deep Wastes).")
                .defineInRange("coverOuter", p.coverOuter(), 0.0, 0.95);
        COVER_RAMP = b.comment("Overworld blocks past the nearest domain's edge over which the cover grows from coverInner to coverOuter.")
                .defineInRange("coverRamp", p.coverRamp(), 1.0, 10000.0);
        INNER_LIMIT = b.comment("Share of a domain's radius inside which no patch lies (its outer rim and the Wastes beyond are eligible).")
                .defineInRange("innerLimit", p.innerLimit(), 0.0, 2.0);
        ENABLED = b.comment("The hanging range under the patches' big islands (off: the biome stays, the undersides are as elsewhere).").define("hangingRange", t.enabled());
        EDGE_RAMP = b.comment("How softly the range grows in from a patch's edge (patch-rank units; smaller is sharper).").defineInRange("edgeRamp", t.edgeRamp(), 0.001, 1.0);
        MIN_R = b.comment("Islands smaller than this (radius, blocks) hang nothing.").defineInRange("minIslandRadius", t.minRadius(), 0.0, 500.0);
        FULL_R = b.comment("Islands this big or bigger (radius, blocks) hang fully; between, the range grows with the island.").defineInRange("fullIslandRadius", t.fullRadius(), 1.0, 500.0);
        RIM_F = b.comment("Island height (vanilla island-height units, 80 a full plateau) where hanging starts; the thin rim hangs nothing.").defineInRange("rimHeight", t.rimF(), 8.5, 79.0);
        BASE_MAX = b.comment("Deepest the terraced underside hangs below the vanilla bottom, blocks.").defineInRange("undersideDepth", t.baseMax(), 0.0, 60.0);
        BASE_STEP = b.comment("Height of one downward terrace of the underside, blocks.").defineInRange("terraceHeight", t.baseStep(), 1.0, 16.0);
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
        FLOOR = b.comment("Nothing hangs below this y (the void-tear sea lies at -40).").defineInRange("floor", t.floor(), -38.0, 20.0);
        VINE_QUIET = b.comment("Chance an underside block grows a Driftvine where no dragon gives life (world gen reads the seeded life).").defineInRange("vineQuiet", 0.003, 0.0, 1.0);
        VINE_ALIVE = b.comment("Chance an underside block grows a Driftvine where a dragon's life is full.").defineInRange("vineAlive", 0.012, 0.0, 1.0);
        VINE_MAX = b.comment("Longest Driftvine grown on the undersides, blocks.").defineInRange("vineMaxLength", 9, 1, 32);
        BERRY = b.comment("Share of Driftvine segments grown ripe (with Driftberries) where life is full; none where it is 0.").defineInRange("berryShare", 0.3, 0.0, 1.0);
        ROD_QUIET = b.comment("Chance a spire's needle tip hangs an End Rod lantern where no dragon gives life.").defineInRange("lanternQuiet", 0.1, 0.0, 1.0);
        ROD_ALIVE = b.comment("Chance a spire's needle tip hangs an End Rod lantern where a dragon's life is full.").defineInRange("lanternAlive", 0.6, 0.0, 1.0);
        BUD_CHANCE = b.comment("Chance an underside block carries a small Shelf Crystal Bud pointing down (rare accents).").defineInRange("crystalChance", 0.004, 0.0, 1.0);
        MOTES = b.comment("Glowing motes falling upward toward the undersides made round you per tick at full live life in the biome (client).").defineInRange("upfallMotes", 3.0, 0.0, 50.0);
        DUST = b.comment("Grey dust drifting slowly up toward the undersides round you per tick where life is 0 (client); it gives way to motes as life rises.")
                .defineInRange("upfallDust", 1.5, 0.0, 50.0);
        MOTE_RANGE = b.comment("Blocks round you (sideways) the upfall particles appear in (client).").defineInRange("upfallRange", 24, 4, 64);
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
                v(INNER_LIMIT, d.innerLimit()));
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
                v(SHELF_THICK, d.shelfThick()), v(FLOOR, d.floor()));
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) shapeCache = c;
        return c;
    }

    public static double vineQuiet() { return v(VINE_QUIET, 0.003); }
    public static double vineAlive() { return v(VINE_ALIVE, 0.012); }
    public static int vineMaxLength() { return i(VINE_MAX, 9); }
    public static double berryShare() { return v(BERRY, 0.3); }
    public static double lanternQuiet() { return v(ROD_QUIET, 0.1); }
    public static double lanternAlive() { return v(ROD_ALIVE, 0.6); }
    public static double crystalChance() { return v(BUD_CHANCE, 0.004); }
    public static double upfallMotes() { return v(MOTES, 3.0); }
    public static double upfallDust() { return v(DUST, 1.5); }
    public static int upfallRange() { return i(MOTE_RANGE, 24); }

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
