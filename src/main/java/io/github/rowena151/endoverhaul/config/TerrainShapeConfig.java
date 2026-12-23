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
    private static ModConfigSpec.DoubleValue WAYMARK_CHANCE, WAYMARK_LAND, WAYMARK_FOOT_LAND;
    private static ModConfigSpec.IntValue WAYMARK_RISE_MIN, WAYMARK_RISE_MAX, WAYMARK_RANGE, WAYMARK_TRIES, WAYMARK_PAVING, WORN_SCALE;
    private static ModConfigSpec.DoubleValue WORN_BAND, WORN_COVER;
    private static ModConfigSpec.DoubleValue LIFT_MAX, LIFT_COVER, CLIFF_F, TIER_F, TIER_SHARE, OVERHANG, FLARE, KEEL_MAX, KEEL_COVER, KEEL_F,
            KEEL_FLOOR, DOMAIN_SHARE, EYRIE_CLEAR, SAT_CLEAR, PATH_CLEAR, CLEAR_RAMP, STACK_CHANCE, ARCH_CHANCE, LIFT_MIN_R, LIFT_FULL_R, ORIGIN_CLEAR;
    private static ModConfigSpec.IntValue LIFT_SCALE, WOBBLE_SCALE, KEEL_SCALE, STRUCT_CLEAR, FEATURE_CELL, STACK_MIN_R, STACK_MAX_R, STACK_MIN_GAP,
            STACK_MAX_GAP, ARCH_MIN_HALF, ARCH_MAX_HALF, ARCH_MIN_RISE, ARCH_MAX_RISE, VARIETY_SCALE, TIER_SCALE, BUMP_SCALE, JAG_SCALE, JAG_FINE,
            WELL_CLEAR, WELL_RAMP, SPIRE_CLEAR, SPIRE_RAMP, F_EDGE, F_STEP;
    private static ModConfigSpec.DoubleValue HEIGHT_CAP, STACK_CAP, STACK_MIN_FIT, ARCH_CAP, ARCH_THICK, ARCH_THICK_VAR, ARCH_WIDTH, ARCH_WIDTH_VAR,
            STACK_LAND, ARCH_LAND, ARCH_FOOT_LAND, F_MIN_MASK;
    private static ModConfigSpec.DoubleValue R_START, R_FADE, R_END, R_COVER, R_WMIN, R_WMAX, R_BASE, R_RISE, R_CROWN, R_KEEL, R_STACK, R_STACK_LIFT, R_MARGIN,
            R_TOP_CAP, R_REGION_RAMP, R_STACK_RAMP, R_MERGE, R_CROWN_SHAPE, R_KEEL_SHAPE, R_CRUMBLE, R_CRUMBLE_FULL, R_NOTCH_DEPTH, R_NOTCH_ABOVE, R_OVERHANG_ABOVE, R_OVERHANG_REACH,
            R_OVERHANG_THICK, R_CHUNK_CHANCE, R_CHUNK_MIN_R, R_CHUNK_MAX_R, R_CHUNK_GAP_MIN, R_CHUNK_GAP_MAX, R_CHUNK_DROP, R_CHUNK_FLAT, R_CHUNK_STRENGTH,
            R_KEEL_EDGE_SLOPE, R_MIN_HALF_WIDTH, R_CHUNK_JAG, R_CHUNK_TILT, R_CHUNK_DEPTH, R_CHUNK_TAPER, R_CHUNK_ROUGH, R_CHUNK_TOP_SHAPE;
    private static ModConfigSpec.DoubleValue R_CORE_SHARE, R_CORE_EXTENT;
    private static ModConfigSpec.IntValue R_CORE_MIN, R_CORE_MAX;
    private static ModConfigSpec.IntValue R_REGION, R_RIDGE, R_WSCALE, R_RISE_SCALE, R_CRUMBLE_SCALE, R_NOTCH_SCALE, R_OVERHANG_SCALE, R_CHUNK_CELL, R_CHUNK_LOBES;

    /** Defines the two sections; called inside {@code terrain} while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        TallTerrain.Settings t = TallTerrain.Settings.DEFAULT;
        TallTerrain.Features ft = TallTerrain.Features.DEFAULT;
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
        KEEL_FLOOR = b.comment("No keel hangs below this y (the void-tear sea lies at -56).").defineInRange("keelFloor", t.keelFloor(), -54.0, 20.0);
        DOMAIN_SHARE = b.comment("The lift's strength inside a dragon's domain, as a share of the Wastes' (dragons hold space together).").defineInRange("domainShare", t.domainShare(), 0.0, 1.0);
        EYRIE_CLEAR = b.comment("Blocks past the Eyrie's radius kept at today's profile.").defineInRange("eyrieClear", t.eyrieClear(), 0.0, 2000.0);
        SAT_CLEAR = b.comment("Share of a satellite's or wild nest's island radius kept at today's profile.").defineInRange("satelliteClear", t.satClear(), 0.0, 5.0);
        PATH_CLEAR = b.comment("Blocks either side of the stepping-stone path from an Eyrie to each satellite kept at today's profile.").defineInRange("pathClear", t.pathClear(), 0.0, 1000.0);
        ORIGIN_CLEAR = b.comment("Blocks round the End's origin (where vanilla and other mods expect vanilla's ground) kept at today's profile.").defineInRange("originClear", t.originClear(), 0.0, 2000.0);
        CLEAR_RAMP = b.comment("Blocks over which the lift grows in past any of those.").defineInRange("clearRamp", t.clearRamp(), 1.0, 1000.0);
        HEIGHT_CAP = b.comment("No lifted island's top rises above this y.").defineInRange("heightCap", t.heightCap(), 64.0, 126.0);
        VARIETY_SCALE = b.comment("Size of the patches where neighbouring lifted islands differ in height, End blocks.").defineInRange("varietyScale", t.varietyScale(), 8, 4096);
        TIER_SCALE = b.comment("Size of the patches whose lifted islands have a second tier, End blocks.").defineInRange("tierScale", t.tierScale(), 8, 4096);
        BUMP_SCALE = b.comment("Size of the bumps on a lifted island's top, blocks.").defineInRange("topBumpScale", t.topBumpScale(), 2, 256);
        JAG_SCALE = b.comment("Size of a keel's big jags (how deep it hangs, place to place), blocks.").defineInRange("keelJagScale", t.keelJagScale(), 2, 1024);
        JAG_FINE = b.comment("Size of a keel's fine jags, blocks.").defineInRange("keelJagFine", t.keelJagFine(), 1, 256);
        STRUCT_CLEAR = b.comment("Blocks round any spot where a city, relay, Keeper dungeon (its planned footprint) or rift outpost could stand,",
                "kept at today's profile (and that the Ribbons taper away from).").defineInRange("structureClearance", ft.structureClearance(), 0, 512);
        WELL_CLEAR = b.comment("Blocks round a First well's grounds kept at today's profile (and clear of Ribbons).").defineInRange("wellClearance", ft.wellClearance(), 0, 512);
        WELL_RAMP = b.comment("Blocks over which the lift grows in past a well's clearance.").defineInRange("wellRamp", ft.wellRamp(), 1, 512);
        SPIRE_CLEAR = b.comment("Blocks past a Big Spire's rock kept at today's profile: lifted land never buries a spire.").defineInRange("spireClearance", ft.spireClearance(), 0, 512);
        SPIRE_RAMP = b.comment("Blocks over which the lift grows in past a spire's clearance.").defineInRange("spireRamp", ft.spireRamp(), 1, 512);
        FEATURE_CELL = b.comment("Grid cell, End blocks, that may hold one stacked island or arch on its thick land.").defineInRange("featureCell", ft.cell(), 128, 2048);
        F_EDGE = b.comment("Blocks a stacked island's or arch's spot keeps from its cell's edges.").defineInRange("featureEdge", ft.edge(), 0, 512);
        F_STEP = b.comment("Grid, blocks, on which a cell is searched for a stacked island's or arch's spot.").defineInRange("featureStep", ft.step(), 1, 256);
        F_MIN_MASK = b.comment("Least clearance (0..1) at a stacked island's or arch's spot and feet (1: clear of everything kept at today's profile).")
                .defineInRange("featureMinMask", ft.minMask(), 0.0, 1.0);
        STACK_CHANCE = b.comment("Chance per cell of a floating island stacked over the land.").defineInRange("stackedIslandChance", ft.stackChance(), 0.0, 1.0);
        STACK_LAND = b.comment("Island height a stacked island's spot needs under it.").defineInRange("stackedIslandLand", ft.stackLand(), 0.0, 80.0);
        STACK_MIN_R = b.comment("Least radius of a stacked island.").defineInRange("stackedIslandMinRadius", ft.stackMinR(), 4, 40);
        STACK_MAX_R = b.comment("Greatest radius of a stacked island.").defineInRange("stackedIslandMaxRadius", ft.stackMaxR(), 4, 40);
        STACK_MIN_GAP = b.comment("Least air between the land and a stacked island's lowest point.").defineInRange("stackedIslandMinGap", ft.stackMinGap(), 2, 60);
        STACK_MAX_GAP = b.comment("Most air between the land and a stacked island's lowest point.").defineInRange("stackedIslandMaxGap", ft.stackMaxGap(), 2, 60);
        STACK_CAP = b.comment("No stacked island's crown stands above this y (a big one shrinks to fit).").defineInRange("stackedIslandCap", ft.stackCap(), 64.0, 124.0);
        STACK_MIN_FIT = b.comment("A stacked island shrunk under the cap to less than this radius is dropped.").defineInRange("stackedIslandMinFit", ft.stackMinFit(), 1.0, 40.0);
        ARCH_CHANCE = b.comment("Chance per cell (without a stacked island) of a stone arch standing on the land.").defineInRange("archChance", ft.archChance(), 0.0, 1.0);
        WAYMARK_CHANCE = b.comment("Waymark Arches (Dec 21): chance per cell of an arch where the cell's middle is End Wastes (archChance elsewhere).",
                "Its opening faces the nearest First well within waymarkWellRange, with a lamp and an arrow on its crown.").defineInRange("waymarkChance", 0.8, 0.0, 1.0);
        WAYMARK_RISE_MIN = b.comment("Least rise of a Waymark Arch over its feet.").defineInRange("waymarkRiseMin", 18, 6, 60);
        WAYMARK_RISE_MAX = b.comment("Greatest rise of a Waymark Arch over its feet.").defineInRange("waymarkRiseMax", 26, 6, 60);
        WAYMARK_LAND = b.comment("Island height a Waymark Arch's middle needs (as archLand; lower, so the Wastes' smaller islands carry them).").defineInRange("waymarkLand", 12.0, 0.0, 256.0);
        WAYMARK_FOOT_LAND = b.comment("Island height each of a Waymark Arch's feet needs.").defineInRange("waymarkFootLand", 10.0, 0.0, 256.0);
        WAYMARK_TRIES = b.comment("Spots a Waymark Arch cell tries before it gives up (the Wastes' islands are small, so one spot's feet often miss).",
                "More tries, more arches: about one per 1,000-1,300 blocks of End Wastes at the defaults (one try: one per 4,000).").defineInRange("waymarkTries", 24, 1, 64);
        WAYMARK_PAVING = b.comment("Blocks the worn paving under a Waymark Arch runs out to either side of its opening.").defineInRange("waymarkPaving", 14, 7, 32);
        WAYMARK_RANGE = b.comment("End blocks within which a Waymark Arch faces the nearest standing First well (farther: a random way, no arrow).")
                .defineInRange("waymarkWellRange", 600, 0, 4096);
        WORN_SCALE = b.comment("End Wastes worn crests (Dec 21): rough size of the ridge noise whose crests are Worn End Stone, where fed Scutters dig best.")
                .defineInRange("wornCrestScale", 48, 8, 1024);
        WORN_BAND = b.comment("How near a ridge line counts as its crest (0..1 of the noise; 0 turns worn crests off).").defineInRange("wornCrestBand", 0.08, 0.0, 1.0);
        WORN_COVER = b.comment("Share of the ridges that are worn.").defineInRange("wornCrestCover", 0.5, 0.0, 1.0);
        ARCH_LAND = b.comment("Island height an arch's middle needs under it.").defineInRange("archLand", ft.archLand(), 0.0, 80.0);
        ARCH_FOOT_LAND = b.comment("Island height each of an arch's feet needs under it.").defineInRange("archFootLand", ft.archFootLand(), 0.0, 80.0);
        ARCH_MIN_HALF = b.comment("Least half-span of an arch (foot to middle).").defineInRange("archMinHalfSpan", ft.archMinHalf(), 6, 60);
        ARCH_MAX_HALF = b.comment("Greatest half-span of an arch.").defineInRange("archMaxHalfSpan", ft.archMaxHalf(), 6, 60);
        ARCH_MIN_RISE = b.comment("Least rise of an arch over its feet.").defineInRange("archMinRise", ft.archMinRise(), 6, 60);
        ARCH_MAX_RISE = b.comment("Greatest rise of an arch over its feet.").defineInRange("archMaxRise", ft.archMaxRise(), 6, 60);
        ARCH_CAP = b.comment("No arch's crown stands above this y.").defineInRange("archCap", ft.archCap(), 64.0, 125.0);
        ARCH_THICK = b.comment("Least depth of an arch's rib, blocks.").defineInRange("archThickness", ft.archThick(), 1.0, 20.0);
        ARCH_THICK_VAR = b.comment("Extra depth an arch's rib may have, at most.").defineInRange("archThicknessVariation", ft.archThickVar(), 0.0, 20.0);
        ARCH_WIDTH = b.comment("Least breadth of an arch's rib, blocks.").defineInRange("archWidth", ft.archWidth(), 1.0, 20.0);
        ARCH_WIDTH_VAR = b.comment("Extra breadth an arch's rib may have, at most.").defineInRange("archWidthVariation", ft.archWidthVar(), 0.0, 20.0);
        b.pop();

        Ribbons.Settings r = Ribbons.Settings.DEFAULT;
        b.comment("The Ribbons (V1-J): long, snaking strips of End Stone a few to ~30 blocks wide, hundreds of blocks long, gently rising and",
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
        R_TOP_CAP = b.comment("No ribbon's crown rises above this y.").defineInRange("topCap", r.topCap(), 40.0, 126.0);
        R_REGION_RAMP = b.comment("How softly a Ribbon region's edge fades in (patch-rank units; smaller is sharper).").defineInRange("regionRamp", r.regionRamp(), 0.001, 1.0);
        R_STACK_RAMP = b.comment("How softly the second layer fades in (patch-rank units).").defineInRange("stackRamp", r.stackRamp(), 0.001, 1.0);
        R_MERGE = b.comment("A ribbon whose underside would hang less than this many blocks over an island's top reaches down into it instead.")
                .defineInRange("islandMerge", r.islandMerge(), 0.0, 32.0);
        R_CROWN_SHAPE = b.comment("How a ribbon's crown falls from its centre line to its edge: its height is crown x (1 - (d/w)^2)^this, so the strip",
                "thins continuously to nothing at its edge (no lip). 0.5 is an ellipse (a sloping crown, more terraces); smaller is a flatter walk with a rounded shoulder.")
                .defineInRange("crownShape", r.crownShape(), 0.05, 4.0);
        R_KEEL_SHAPE = b.comment("How a ribbon's keel thins toward its edge: its depth is keel x (1 - (d/w)^2)^this. Over 1 keeps the underside",
                "under the middle and the edge a thin rounded lip instead of a ragged wall.").defineInRange("keelShape", r.keelShape(), 0.05, 4.0);
        // 2026-12-19, the stepped edges: crumbled edges (notches, loose chunks just off the edge, short overhangs)
        R_CRUMBLE = b.comment("Blocks a ribbon's crumbled edge wanders in and out of its smooth edge (an outline that reads as erosion, not a staircase).")
                .defineInRange("crumble", r.crumble(), 0.0, 8.0);
        R_CRUMBLE_SCALE = b.comment("How far along the edge the crumble changes, blocks.").defineInRange("crumbleScale", r.crumbleScale(), 2, 256);
        R_CRUMBLE_FULL = b.comment("Half width (blocks) from which a ribbon's edge is fully crumbled; narrower stretches crumble less and hold no loose chunks.")
                .defineInRange("crumbleFull", r.crumbleFull(), 0.5, 32.0);
        R_NOTCH_DEPTH = b.comment("Blocks a notch bites into a ribbon's edge.").defineInRange("notchDepth", r.notchDepth(), 0.0, 8.0);
        R_NOTCH_SCALE = b.comment("Rough size of the notch noise, blocks.").defineInRange("notchScale", r.notchScale(), 2, 128);
        R_NOTCH_ABOVE = b.comment("Notches bite where their noise (-1..1) tops this (higher: fewer notches).").defineInRange("notchAbove", r.notchAbove(), -1.0, 1.0);
        R_OVERHANG_ABOVE = b.comment("Short overhangs run where their noise (-1..1) tops this (higher: fewer).").defineInRange("overhangAbove", r.overhangAbove(), -1.0, 1.0);
        R_OVERHANG_SCALE = b.comment("Rough length of a stretch of overhang along the edge, blocks.").defineInRange("overhangScale", r.overhangScale(), 2, 256);
        R_OVERHANG_REACH = b.comment("Blocks the rock under an overhang is cut back from the edge (0: no overhangs).").defineInRange("overhangReach", r.overhangReach(), 0.0, 8.0);
        R_OVERHANG_THICK = b.comment("Thickness of an overhanging shelf, blocks.").defineInRange("overhangThickness", r.overhangThickness(), 1.0, 8.0);
        R_CHUNK_CELL = b.comment("Loose chunks' grid: at most one chunk in a cell this many blocks across.").defineInRange("chunkCell", r.chunkCell(), 2, 64);
        R_CHUNK_CHANCE = b.comment("Share of cells that may hold a loose chunk (only those just off a ribbon's edge keep one; 0: none).")
                .defineInRange("chunkChance", r.chunkChance(), 0.0, 1.0);
        R_CHUNK_MIN_R = b.comment("Smallest loose chunk's radius, blocks: from 1.6 every chunk holds at least 10 blocks (no dust specks).")
                .defineInRange("chunkMinRadius", r.chunkMinRadius(), 1.6, 8.0);
        R_CHUNK_MAX_R = b.comment("Largest loose chunk's radius, blocks.").defineInRange("chunkMaxRadius", r.chunkMaxRadius(), 1.6, 8.0);
        R_CHUNK_GAP_MIN = b.comment("Least air between a loose chunk and the ribbon's edge, blocks.").defineInRange("chunkGapMin", r.chunkGapMin(), 1.0, 16.0);
        R_CHUNK_GAP_MAX = b.comment("Most air between a loose chunk and the ribbon's edge, blocks.").defineInRange("chunkGapMax", r.chunkGapMax(), 1.0, 16.0);
        R_CHUNK_DROP = b.comment("Most blocks a loose chunk sits below the ribbon's mid-crown height.").defineInRange("chunkDrop", r.chunkDrop(), 0.0, 16.0);
        R_CHUNK_FLAT = b.comment("A loose chunk's rounded top's height over its radius (at least a block).").defineInRange("chunkFlatness", r.chunkFlatness(), 0.1, 2.0);
        // 2026-12-19, the chunks: rubble, not boxes (terrain/Rubble)
        R_CHUNK_LOBES = b.comment("Most overlapping lobes in a loose chunk (1: single blobs; 2-3: clusters that read as broken rubble).")
                .defineInRange("chunkLobes", r.chunkLobes(), 1, 3);
        R_CHUNK_JAG = b.comment("How far a loose chunk's outline juts out past its radius, as a share of it (0: round; never inside the radius),",
                "and how far its high point sits off its middle (the same share), so it is lopsided like a broken-off lump.")
                .defineInRange("chunkJag", r.chunkJag(), 0.0, 1.0);
        R_CHUNK_TILT = b.comment("Steepest a loose chunk tilts, blocks up per block across.").defineInRange("chunkTilt", r.chunkTilt(), 0.0, 1.0);
        R_CHUNK_DEPTH = b.comment("Depth of a loose chunk's tapered underside over its radius (at least a block).").defineInRange("chunkDepth", r.chunkDepth(), 0.1, 3.0);
        R_CHUNK_TAPER = b.comment("How sharply a loose chunk's underside narrows to its point: 1 a cone, over 1 a pointier keel, under 1 a blunter bowl.")
                .defineInRange("chunkTaper", r.chunkTaper(), 0.3, 4.0);
        R_CHUNK_ROUGH = b.comment("Blocks each column of a loose chunk's top and underside may stand proud of its smooth shape (0: smooth).")
                .defineInRange("chunkRough", r.chunkRough(), 0.0, 4.0);
        R_CHUNK_TOP_SHAPE = b.comment("How a loose chunk's top falls from its middle to its rim: its height goes as (1 - t)^this. Under 1 a rounded mound",
                "that slopes all the way across; 1 or more a pointed heap.").defineInRange("chunkTopShape", r.chunkTopShape(), 0.2, 3.0);
        R_CHUNK_STRENGTH = b.comment("Least ribbon strength (0..1: region, second layer and structure clearance) where loose chunks lie.")
                .defineInRange("chunkStrength", r.chunkStrength(), 0.0, 1.0);
        R_KEEL_EDGE_SLOPE = b.comment("Steepest a ribbon's keel deepens in from its edge, blocks down per block in: a notch or a narrow stretch shows",
                "a face about the crown's thickness, not a cut through the whole keel.").defineInRange("keelEdgeSlope", r.keelEdgeSlope(), 0.1, 10.0);
        R_MIN_HALF_WIDTH = b.comment("Narrowest half width a ribbon keeps, blocks: where a ribbon breaks it ends bluntly here instead of trailing off",
                "in a dotted line of single blocks.").defineInRange("minHalfWidth", r.minHalfWidth(), 0.0, 8.0);
        R_CORE_SHARE = b.comment("Share of the big loose lumps beside a ribbon that hold a core of Fragment Rubble (Dec 21: a reason to hop out to them).")
                .defineInRange("fragmentCoreShare", 0.1, 0.0, 1.0);
        R_CORE_EXTENT = b.comment("Least reach of a lump's rock from its middle, blocks, for it to count as big (about the larger half of them) (and maybe hold a Fragment core).")
                .defineInRange("fragmentCoreMinExtent", 5.5, 0.0, 16.0);
        R_CORE_MIN = b.comment("Fewest Fragment Rubble blocks in a core.").defineInRange("fragmentCoreMin", 2, 1, 27);
        R_CORE_MAX = b.comment("Most Fragment Rubble blocks in a core.").defineInRange("fragmentCoreMax", 5, 1, 27);
        b.pop();
    }

    private static volatile TallTerrain.Settings tallCache;
    private static volatile Ribbons.Settings ribbonCache;
    private static volatile TallTerrain.Features featureCache;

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
                Math.max(v(LIFT_MIN_R, d.liftMinRadius()) + 1, v(LIFT_FULL_R, d.liftFullRadius())), v(ORIGIN_CLEAR, d.originClear()),
                v(HEIGHT_CAP, d.heightCap()), i(VARIETY_SCALE, d.varietyScale()), i(TIER_SCALE, d.tierScale()), i(BUMP_SCALE, d.topBumpScale()),
                i(JAG_SCALE, d.keelJagScale()), i(JAG_FINE, d.keelJagFine()));
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) tallCache = c;
        return c;
    }

    /** The Ribbons' settings (read once the STARTUP spec has loaded; defaults before). */
    public static double ribbonCoreShare() { return v(R_CORE_SHARE, 0.1); }
    public static double ribbonCoreMinExtent() { return v(R_CORE_EXTENT, 5.5); }
    public static int ribbonCoreMin() { return Math.min(i(R_CORE_MIN, 2), i(R_CORE_MAX, 5)); }
    public static int ribbonCoreMax() { return i(R_CORE_MAX, 5); }

    public static Ribbons.Settings ribbons() {
        var c = ribbonCache;
        if (c != null) return c;
        Ribbons.Settings d = Ribbons.Settings.DEFAULT;
        c = new Ribbons.Settings(b(RIBBONS, d.enabled()), v(R_START, d.start()), v(R_FADE, d.fade()), v(R_END, d.end()), i(R_REGION, d.regionScale()), v(R_COVER, d.regionCover()),
                i(R_RIDGE, d.ridgeScale()), v(R_WMIN, d.widthMin()), Math.max(v(R_WMIN, d.widthMin()), v(R_WMAX, d.widthMax())), i(R_WSCALE, d.widthScale()),
                v(R_BASE, d.baseY()), v(R_RISE, d.rise()), i(R_RISE_SCALE, d.riseScale()), v(R_CROWN, d.crown()), v(R_KEEL, d.keel()), v(R_STACK, d.stackShare()),
                v(R_STACK_LIFT, d.stackLift()), v(R_MARGIN, d.biomeMargin()), v(R_TOP_CAP, d.topCap()), v(R_REGION_RAMP, d.regionRamp()),
                v(R_STACK_RAMP, d.stackRamp()), v(R_MERGE, d.islandMerge()),
                v(R_CROWN_SHAPE, d.crownShape()), v(R_KEEL_SHAPE, d.keelShape()),
                v(R_CRUMBLE, d.crumble()), i(R_CRUMBLE_SCALE, d.crumbleScale()), v(R_CRUMBLE_FULL, d.crumbleFull()), v(R_NOTCH_DEPTH, d.notchDepth()),
                i(R_NOTCH_SCALE, d.notchScale()), v(R_NOTCH_ABOVE, d.notchAbove()), v(R_OVERHANG_ABOVE, d.overhangAbove()), i(R_OVERHANG_SCALE, d.overhangScale()),
                v(R_OVERHANG_REACH, d.overhangReach()), v(R_OVERHANG_THICK, d.overhangThickness()), i(R_CHUNK_CELL, d.chunkCell()), v(R_CHUNK_CHANCE, d.chunkChance()),
                v(R_CHUNK_MIN_R, d.chunkMinRadius()), Math.max(v(R_CHUNK_MIN_R, d.chunkMinRadius()), v(R_CHUNK_MAX_R, d.chunkMaxRadius())),
                v(R_CHUNK_GAP_MIN, d.chunkGapMin()), Math.max(v(R_CHUNK_GAP_MIN, d.chunkGapMin()), v(R_CHUNK_GAP_MAX, d.chunkGapMax())),
                v(R_CHUNK_DROP, d.chunkDrop()), v(R_CHUNK_FLAT, d.chunkFlatness()), v(R_CHUNK_STRENGTH, d.chunkStrength()),
                v(R_KEEL_EDGE_SLOPE, d.keelEdgeSlope()), v(R_MIN_HALF_WIDTH, d.minHalfWidth()), i(R_CHUNK_LOBES, d.chunkLobes()), v(R_CHUNK_JAG, d.chunkJag()),
                v(R_CHUNK_TILT, d.chunkTilt()), v(R_CHUNK_DEPTH, d.chunkDepth()), v(R_CHUNK_TAPER, d.chunkTaper()), v(R_CHUNK_ROUGH, d.chunkRough()),
                v(R_CHUNK_TOP_SHAPE, d.chunkTopShape()));
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) ribbonCache = c;
        return c;
    }

    /** The End Wastes' Waymark Arches and worn crests (Dec 21). */
    public static double waymarkChance() { return v(WAYMARK_CHANCE, 0.8); }
    public static int waymarkRiseMin() { return Math.min(i(WAYMARK_RISE_MIN, 18), i(WAYMARK_RISE_MAX, 26)); }
    public static int waymarkRiseMax() { return i(WAYMARK_RISE_MAX, 26); }
    public static int waymarkTries() { return i(WAYMARK_TRIES, 24); }
    public static int waymarkPaving() { return i(WAYMARK_PAVING, 14); }
    public static int waymarkWellRange() { return i(WAYMARK_RANGE, 600); }
    public static double waymarkLand() { return v(WAYMARK_LAND, 12.0); }
    public static double waymarkFootLand() { return v(WAYMARK_FOOT_LAND, 10.0); }
    public static int wornCrestScale() { return i(WORN_SCALE, 48); }
    public static double wornCrestBand() { return v(WORN_BAND, 0.08); }
    public static double wornCrestCover() { return v(WORN_COVER, 0.5); }

    /** The stacked islands', arches' and structure clearance's settings (read once the STARTUP spec has loaded; defaults before). */

    public static TallTerrain.Features features() {
        var c = featureCache;
        if (c != null) return c;
        TallTerrain.Features d = TallTerrain.Features.DEFAULT;
        int minR = i(STACK_MIN_R, d.stackMinR()), minGap = i(STACK_MIN_GAP, d.stackMinGap()), minHalf = i(ARCH_MIN_HALF, d.archMinHalf()),
                minRise = i(ARCH_MIN_RISE, d.archMinRise());
        c = new TallTerrain.Features(i(STRUCT_CLEAR, d.structureClearance()), i(WELL_CLEAR, d.wellClearance()), i(WELL_RAMP, d.wellRamp()),
                i(SPIRE_CLEAR, d.spireClearance()), i(SPIRE_RAMP, d.spireRamp()), i(FEATURE_CELL, d.cell()), v(STACK_CHANCE, d.stackChance()), minR,
                Math.max(minR, i(STACK_MAX_R, d.stackMaxR())), minGap, Math.max(minGap, i(STACK_MAX_GAP, d.stackMaxGap())), v(STACK_CAP, d.stackCap()),
                v(STACK_MIN_FIT, d.stackMinFit()), v(ARCH_CHANCE, d.archChance()), minHalf, Math.max(minHalf, i(ARCH_MAX_HALF, d.archMaxHalf())), minRise,
                Math.max(minRise, i(ARCH_MAX_RISE, d.archMaxRise())), v(ARCH_CAP, d.archCap()), v(ARCH_THICK, d.archThick()), v(ARCH_THICK_VAR, d.archThickVar()),
                v(ARCH_WIDTH, d.archWidth()), v(ARCH_WIDTH_VAR, d.archWidthVar()), v(STACK_LAND, d.stackLand()), v(ARCH_LAND, d.archLand()),
                v(ARCH_FOOT_LAND, d.archFootLand()), v(F_MIN_MASK, d.minMask()), i(F_EDGE, d.edge()), i(F_STEP, d.step()));
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) featureCache = c;
        return c;
    }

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
