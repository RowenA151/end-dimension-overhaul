package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.terrain.Ribbons;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The vertical terrain's and the Ribbons' numbers (V1-J), in {@link EndOverhaulConfig}'s STARTUP spec under
 * {@code terrain.vertical} and {@code terrain.ribbons}. Kept in their own class so the big config file only gains a
 * line. World gen reads the settings records, built once the spec has loaded.
 */
public final class TerrainShapeConfig {
    private TerrainShapeConfig() {}

    private static ModConfigSpec.BooleanValue TALL, RIBBONS;
    private static ModConfigSpec.DoubleValue LIFT_MAX, LIFT_COVER, CLIFF_F, TIER_F, TIER_SHARE, OVERHANG, FLARE, KEEL_MAX, KEEL_COVER, KEEL_F,
            KEEL_FLOOR, DOMAIN_SHARE, EYRIE_CLEAR, SAT_CLEAR, PATH_CLEAR, CLEAR_RAMP, STACK_CHANCE, ARCH_CHANCE, LIFT_MIN_R, LIFT_FULL_R, ORIGIN_CLEAR;
    private static ModConfigSpec.IntValue LIFT_SCALE, WOBBLE_SCALE, KEEL_SCALE, STRUCT_CLEAR, FEATURE_CELL, STACK_MIN_R, STACK_MAX_R, STACK_MIN_GAP,
            STACK_MAX_GAP, ARCH_MIN_HALF, ARCH_MAX_HALF, ARCH_MIN_RISE, ARCH_MAX_RISE;
    private static ModConfigSpec.DoubleValue R_START, R_FADE, R_END, R_COVER, R_WMIN, R_WMAX, R_BASE, R_RISE, R_CROWN, R_KEEL, R_STACK, R_STACK_LIFT, R_MARGIN;
    private static ModConfigSpec.IntValue R_REGION, R_RIDGE, R_WSCALE, R_RISE_SCALE;

    /** Defines the two sections; called inside {@code terrain} while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        TallTerrain.Settings t = TallTerrain.Settings.DEFAULT;
        b.comment("More vertical terrain (V1-J): taller islands with cliffs, ledges and overhangs, deep-hanging undersides, and now and then",
                "a floating island stacked over the land or a stone arch. Island heights are vanilla's island-height units (80 = a full plateau,",
                "0 = an island's rim). The Eyrie, satellites, wild nests, the stepping-stone paths and spots where structures start keep today's profile.")
                .push("vertical");
        TALL = b.comment("Taller islands, keels, stacked islands and arches (off: today's profiles).").define("enabled", t.enabled());
        LIFT_MAX = b.comment("Tallest a lifted island's cliffs rise over its vanilla top, blocks.").defineInRange("liftMax", t.liftMax(), 0.0, 60.0);
        LIFT_SCALE = b.comment("Rough size of the patches of lifted islands, End blocks (neighbouring islands differ in height).").defineInRange("liftScale", t.liftScale(), 32, 4096);
        LIFT_COVER = b.comment("Share of the land in lifted patches.").defineInRange("liftCover", t.liftCover(), 0.0, 1.0);
        LIFT_MIN_R = b.comment("Islands smaller than this (radius, blocks) are never lifted (no needles).").defineInRange("liftMinRadius", t.liftMinRadius(), 0.0, 500.0);
        LIFT_FULL_R = b.comment("Islands this big or bigger (radius, blocks) lift fully; between, the lift grows with the island.").defineInRange("liftFullRadius", t.liftFullRadius(), 1.0, 500.0);
        CLIFF_F = b.comment("Island height at a cliff's foot: the lift covers the land thicker than this.").defineInRange("cliffHeight", t.cliffF(), 10.0, 79.0);
        TIER_F = b.comment("Island height where a second, higher tier stands (on islands that have one).").defineInRange("tierHeight", t.tierF(), 10.0, 80.0);
        TIER_SHARE = b.comment("The second tier's rise as a share of the first's.").defineInRange("tierShare", t.tierShare(), 0.0, 1.0);
        OVERHANG = b.comment("How far a cliff face wanders in and out with height (island-height units): ledges and overhangs.").defineInRange("overhang", t.overhang(), 0.0, 40.0);
        WOBBLE_SCALE = b.comment("Size of the bulges, ledges and overhangs on a cliff face, blocks.").defineInRange("overhangScale", t.wobbleScale(), 4, 64);
        FLARE = b.comment("How much wider a lifted island grows toward its top (island-height units per block of rise).").defineInRange("flare", t.flare(), 0.0, 1.0);
        KEEL_MAX = b.comment("Deepest an island's underside hangs below its vanilla bottom, blocks.").defineInRange("keelMax", t.keelMax(), 0.0, 70.0);
        KEEL_SCALE = b.comment("Rough size of the patches of deep-hanging islands, End blocks.").defineInRange("keelScale", t.keelScale(), 32, 4096);
        KEEL_COVER = b.comment("Share of the land with deep undersides.").defineInRange("keelCover", t.keelCover(), 0.0, 1.0);
        KEEL_F = b.comment("Island height where a keel starts (thinner rims hang nothing).").defineInRange("keelHeight", t.keelF(), 1.0, 79.0);
        KEEL_FLOOR = b.comment("No keel hangs below this y (the void-tear sea lies at -40).").defineInRange("keelFloor", t.keelFloor(), -38.0, 20.0);
        DOMAIN_SHARE = b.comment("The lift's strength inside a dragon's domain, as a share of the Wastes' (dragons hold space together).").defineInRange("domainShare", t.domainShare(), 0.0, 1.0);
        EYRIE_CLEAR = b.comment("Blocks past the Eyrie's radius kept at today's profile.").defineInRange("eyrieClear", t.eyrieClear(), 0.0, 2000.0);
        SAT_CLEAR = b.comment("Share of a satellite's or wild nest's island radius kept at today's profile.").defineInRange("satelliteClear", t.satClear(), 0.0, 5.0);
        PATH_CLEAR = b.comment("Blocks either side of the stepping-stone path from an Eyrie to each satellite kept at today's profile.").defineInRange("pathClear", t.pathClear(), 0.0, 1000.0);
        ORIGIN_CLEAR = b.comment("Blocks round the End's origin (where vanilla and other mods expect vanilla's ground) kept at today's profile.").defineInRange("originClear", t.originClear(), 0.0, 2000.0);
        CLEAR_RAMP = b.comment("Blocks over which the lift grows in past any of those.").defineInRange("clearRamp", t.clearRamp(), 1.0, 1000.0);
        STRUCT_CLEAR = b.comment("Blocks round any spot where a city, First village, relay or Keeper dungeon could start, or a Lattice Gate, kept at today's profile.")
                .defineInRange("structureClearance", 72, 0, 512);
        FEATURE_CELL = b.comment("Grid cell, End blocks, that may hold one stacked island or arch on its thick land.").defineInRange("featureCell", 320, 128, 2048);
        STACK_CHANCE = b.comment("Chance per cell of a floating island stacked over the land.").defineInRange("stackedIslandChance", 0.2, 0.0, 1.0);
        STACK_MIN_R = b.comment("Least radius of a stacked island.").defineInRange("stackedIslandMinRadius", 9, 4, 40);
        STACK_MAX_R = b.comment("Greatest radius of a stacked island.").defineInRange("stackedIslandMaxRadius", 20, 4, 40);
        STACK_MIN_GAP = b.comment("Least air between the land and a stacked island's lowest point.").defineInRange("stackedIslandMinGap", 8, 2, 60);
        STACK_MAX_GAP = b.comment("Most air between the land and a stacked island's lowest point.").defineInRange("stackedIslandMaxGap", 18, 2, 60);
        ARCH_CHANCE = b.comment("Chance per cell (without a stacked island) of a stone arch standing on the land.").defineInRange("archChance", 0.15, 0.0, 1.0);
        ARCH_MIN_HALF = b.comment("Least half-span of an arch (foot to middle).").defineInRange("archMinHalfSpan", 12, 6, 60);
        ARCH_MAX_HALF = b.comment("Greatest half-span of an arch.").defineInRange("archMaxHalfSpan", 24, 6, 60);
        ARCH_MIN_RISE = b.comment("Least rise of an arch over its feet.").defineInRange("archMinRise", 14, 6, 60);
        ARCH_MAX_RISE = b.comment("Greatest rise of an arch over its feet.").defineInRange("archMaxRise", 28, 6, 60);
        b.pop();

        Ribbons.Settings r = Ribbons.Settings.DEFAULT;
        b.comment("The Ribbons (V1-J): long, snaking strips of End Stone a few to ~20 blocks wide, hundreds of blocks long, gently rising and",
                "falling, sometimes stacked or crossing, in noise-chosen regions of the outer Wastes. Their biome follows them.").push("ribbons");
        RIBBONS = b.comment("Ribbons and the Ribbon biome.").define("enabled", r.enabled());
        R_START = b.comment("Overworld blocks past the nearest domain's edge (main or wild) where Ribbon regions may begin.").defineInRange("start", r.start(), 0.0, 10000.0);
        R_FADE = b.comment("Overworld blocks over which they grow in from the start.").defineInRange("fade", r.fade(), 1.0, 10000.0);
        R_END = b.comment("Overworld blocks past the nearest domain's edge where they have died away (over the same fade), short of the deep Wastes.")
                .defineInRange("end", r.end(), 0.0, 10000.0);
        R_REGION = b.comment("Rough size of a Ribbon region, End blocks.").defineInRange("regionScale", r.regionScale(), 64, 16384);
        R_COVER = b.comment("Share of the outer Wastes in Ribbon regions.").defineInRange("regionCover", r.regionCover(), 0.0, 1.0);
        R_RIDGE = b.comment("Wavelength of the ribbon field, End blocks: ribbons in a region lie roughly half this apart.").defineInRange("ridgeScale", r.ridgeScale(), 32, 8192);
        R_WMIN = b.comment("Narrowest a ribbon gets, blocks (a little narrower still where it breaks).").defineInRange("widthMin", r.widthMin(), 1.0, 64.0);
        R_WMAX = b.comment("Widest a ribbon gets, blocks.").defineInRange("widthMax", r.widthMax(), 1.0, 64.0);
        R_WSCALE = b.comment("How far along a ribbon its width changes, blocks.").defineInRange("widthScale", r.widthScale(), 16, 4096);
        R_BASE = b.comment("Mean height of the lower ribbons' crowns.").defineInRange("baseY", r.baseY(), 0.0, 110.0);
        R_RISE = b.comment("Blocks a ribbon rises and falls either side of its mean height.").defineInRange("rise", r.rise(), 0.0, 50.0);
        R_RISE_SCALE = b.comment("How far along a ribbon it takes to rise and fall, blocks.").defineInRange("riseScale", r.riseScale(), 32, 8192);
        R_CROWN = b.comment("Thickness of rock over a ribbon's centre line.").defineInRange("crown", r.crown(), 1.0, 16.0);
        R_KEEL = b.comment("Deepest a ribbon's underside hangs under its centre line.").defineInRange("keel", r.keel(), 0.0, 40.0);
        R_STACK = b.comment("Share of a region where a second, higher layer of ribbons runs (stacking and crossing the first).").defineInRange("stackShare", r.stackShare(), 0.0, 1.0);
        R_STACK_LIFT = b.comment("Blocks the second layer runs above the first.").defineInRange("stackLift", r.stackLift(), 0.0, 60.0);
        R_MARGIN = b.comment("Blocks either side of a ribbon that still count as the Ribbon biome.").defineInRange("biomeMargin", r.biomeMargin(), 0.0, 64.0);
        b.pop();
    }

    private static volatile TallTerrain.Settings tallCache;
    private static volatile Ribbons.Settings ribbonCache;

    /** The vertical terrain's settings (read once the STARTUP spec has loaded; defaults before). */
    public static TallTerrain.Settings tallTerrain() {
        var c = tallCache;
        if (c != null) return c;
        TallTerrain.Settings d = TallTerrain.Settings.DEFAULT;
        c = new TallTerrain.Settings(b(TALL, d.enabled()), v(LIFT_MAX, d.liftMax()), i(LIFT_SCALE, d.liftScale()), v(LIFT_COVER, d.liftCover()),
                v(CLIFF_F, d.cliffF()), Math.max(v(CLIFF_F, d.cliffF()), v(TIER_F, d.tierF())), v(TIER_SHARE, d.tierShare()), v(OVERHANG, d.overhang()),
                i(WOBBLE_SCALE, d.wobbleScale()), v(FLARE, d.flare()), v(KEEL_MAX, d.keelMax()), i(KEEL_SCALE, d.keelScale()), v(KEEL_COVER, d.keelCover()),
                v(KEEL_F, d.keelF()), v(KEEL_FLOOR, d.keelFloor()), v(DOMAIN_SHARE, d.domainShare()), v(EYRIE_CLEAR, d.eyrieClear()), v(SAT_CLEAR, d.satClear()),
                v(PATH_CLEAR, d.pathClear()), v(CLEAR_RAMP, d.clearRamp()), v(LIFT_MIN_R, d.liftMinRadius()),
                Math.max(v(LIFT_MIN_R, d.liftMinRadius()) + 1, v(LIFT_FULL_R, d.liftFullRadius())), v(ORIGIN_CLEAR, d.originClear()));
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) tallCache = c;
        return c;
    }

    /** The Ribbons' settings (read once the STARTUP spec has loaded; defaults before). */
    public static Ribbons.Settings ribbons() {
        var c = ribbonCache;
        if (c != null) return c;
        Ribbons.Settings d = Ribbons.Settings.DEFAULT;
        c = new Ribbons.Settings(b(RIBBONS, d.enabled()), v(R_START, d.start()), v(R_FADE, d.fade()), v(R_END, d.end()), i(R_REGION, d.regionScale()), v(R_COVER, d.regionCover()),
                i(R_RIDGE, d.ridgeScale()), v(R_WMIN, d.widthMin()), Math.max(v(R_WMIN, d.widthMin()), v(R_WMAX, d.widthMax())), i(R_WSCALE, d.widthScale()),
                v(R_BASE, d.baseY()), v(R_RISE, d.rise()), i(R_RISE_SCALE, d.riseScale()), v(R_CROWN, d.crown()), v(R_KEEL, d.keel()), v(R_STACK, d.stackShare()),
                v(R_STACK_LIFT, d.stackLift()), v(R_MARGIN, d.biomeMargin()));
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) ribbonCache = c;
        return c;
    }

    public static int structureClearance() { return i(STRUCT_CLEAR, 72); }
    public static int featureCell() { return i(FEATURE_CELL, 320); }
    public static double stackedIslandChance() { return v(STACK_CHANCE, 0.2); }
    public static int stackedIslandMinRadius() { return i(STACK_MIN_R, 9); }
    public static int stackedIslandMaxRadius() { return Math.max(stackedIslandMinRadius(), i(STACK_MAX_R, 20)); }
    public static int stackedIslandMinGap() { return i(STACK_MIN_GAP, 8); }
    public static int stackedIslandMaxGap() { return Math.max(stackedIslandMinGap(), i(STACK_MAX_GAP, 18)); }
    public static double archChance() { return v(ARCH_CHANCE, 0.15); }
    public static int archMinHalfSpan() { return i(ARCH_MIN_HALF, 12); }
    public static int archMaxHalfSpan() { return Math.max(archMinHalfSpan(), i(ARCH_MAX_HALF, 24)); }
    public static int archMinRise() { return i(ARCH_MIN_RISE, 14); }
    public static int archMaxRise() { return Math.max(archMinRise(), i(ARCH_MAX_RISE, 28)); }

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
