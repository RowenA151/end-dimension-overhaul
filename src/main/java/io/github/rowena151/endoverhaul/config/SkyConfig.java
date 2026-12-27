package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkyStairs;
import io.github.rowena151.endoverhaul.skylayer.SkyWays;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The sky layer (docs/22, Rowen 2026-12-21: "build the air / sky biomes"): the End's top raised to y 447, the sky
 * biomes chosen by height (High Roost, the Halo, the Wyrm Cradle, the Moult, the Starward Shoals), their islands, the Starveil that
 * hides them from below, and the runtime rules (Breath Thermals, the veil catch, the sky chain, Stormglass, the Fixed
 * Star, the Elder Perch's scale offering). In {@link EndOverhaulConfig}'s STARTUP spec under {@code skyLayer}; its own
 * class so the big config file only gains a line.
 */
public final class SkyConfig {
    private SkyConfig() {}

    private static ModConfigSpec.BooleanValue ISLANDS, VEIL, CULL, THERMALS, CATCH, CHAIN, NEST;
    private static ModConfigSpec.IntValue BIOME_BOTTOM, GROUND_CEILING, VEIL_BOTTOM, VEIL_Y, VEIL_TOP, BAND_FOG, VEIL_FALLBACK_FOG,
            ROOST_MAX, ROOST_CLEAR, CRAGS_MIN, CRAGS_MAX, CRAG_Y_MIN, CRAG_Y_MAX, GLASS_MIN, GLASS_MAX,
            HALO_CELL, HALO_Y, HALO_RADIUS, CRADLE_BOTTOM, CRADLE_CELL, STAIR_REST, WAY_BREAKS, WAY_RIBS, SHOAL_CELL, SHOAL_Y_MIN, SHOAL_Y_MAX,
            LIFT_REACH, THERMALS_MIN, THERMALS_MAX, THERMAL_BOTTOM, THERMAL_FIGHT, CATCH_TICKS, CHAIN_FLOOR,
            NEST_SCALES, NEST_RIDE, NEST_REACH, CRAG_GAP_MIN, CRAG_GAP_MAX, NEST_PILES, CHAIN_MIN, CHAIN_MAX, SHOAL_GAP_MIN, SHOAL_GAP_MAX,
            VEIL_REACH, VEIL_CLOUD_CLEAR, THERMAL_VIEW, THERMAL_PUFFS, THERMAL_PUFF_TICKS, THERMAL_SOFT;
    private static ModConfigSpec.DoubleValue ROOST_SHARE, HALO_CHANCE, HALO_CLEAR, CRADLE_CHANCE, WAY_CHANCE, WAY_BLOOMS, SHOAL_CHANCE, SHOAL_DRIFT, STAIR_CHANCE, SHOAL_CRYSTAL,
            GLASS_GROW, THERMAL_RISE, THERMAL_DOWN, CATCH_SPEED, CATCH_FALL, VEIL_ABOVE, VEIL_BELOW,
            CRAG_STEP, CRAG_LINKS, VEIL_SWELL, VEIL_AIR, VEIL_STORM, THERMAL_PUFF_SIZE;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The sky layer (docs/22): biomes high over the islands, y biomeBottom up to the top (447), hidden from below by the",
                "Starveil. Islands there are features from pure shape maths (the terrain noise is not raised).").push("skyLayer");
        ISLANDS = b.comment("Whether sky islands generate (crags, rings, brood rocks, shoals). The biomes stand either way.").define("islands", true);
        BIOME_BOTTOM = b.comment("Lowest block y of the sky biomes (a quart whose centre is at or above it).").defineInRange("biomeBottom", 304, 192, 440);
        GROUND_CEILING = b.comment("Highest y the ground under the sky is looked for at (spawns, landings, wyrm and dragon heights see",
                "the ground below this, never a sky island).").defineInRange("groundCeiling", 255, 128, 440);
        VEIL = b.comment("Client: draw the Starveil and its band fog.").define("veil", true);
        CULL = b.comment("Client: from under the veil, skip drawing chunk sections at or above biomeBottom (cheap, and hides the sky",
                "fully on the vanilla renderer and Sodium; with another renderer, or with this off, the fog turns round under the veil instead).").define("veilCull", true);
        VEIL_FALLBACK_FOG = b.comment("Client: where the sky cannot be left out (veilCull off, another renderer), from under the veil the terrain fog is round and ends before",
                "biomeBottom, so the sky islands fade out; it never closes nearer than this many blocks.").defineInRange("veilFallbackFogMin", 96, 16, 512);
        VEIL_BOTTOM = b.comment("Client: the veil band's lower face, y.").defineInRange("veilBottom", 256, 160, 440);
        VEIL_Y = b.comment("Client: the Starveil sheet's height, y; also where a fall is caught.").defineInRange("veilY", 288, 160, 440);
        VEIL_TOP = b.comment("Client: the veil band's upper face, y.").defineInRange("veilTop", 304, 160, 440);
        BAND_FOG = b.comment("Client: how far you see inside the veil band, blocks.").defineInRange("bandFogEnd", 32, 8, 512);
        VEIL_ABOVE = b.comment("Client: how much the sheet hides the world below, seen from above it (0 none, 1 all).").defineInRange("veilOpacityAbove", 0.7, 0.0, 1.0);
        VEIL_REACH = b.comment("Client: from above, the sheet runs this far out (or to the far plane), rising to meet the horizon, so it has no rim, blocks.")
                .defineInRange("veilReach", 720, 64, 2048);
        VEIL_SWELL = b.comment("Client: from above, how high the sheet's cloud swells stand, blocks.").defineInRange("veilSwell", 5.0, 0.0, 16.0);
        VEIL_AIR = b.comment("Client: over the veil, how much the air and the horizon take the veil's own haze colour (0: the biome's fog).")
                .defineInRange("veilAirHaze", 0.8, 0.0, 1.0);
        VEIL_STORM = b.comment("Client: over the veil, how strongly the storm below shows through it (1: as strongly as from below).")
                .defineInRange("veilStormShow", 0.55, 0.0, 1.0);
        VEIL_CLOUD_CLEAR = b.comment("Client: over the veil, the storm deck's clouds thin out over this many blocks under the sheet, so none poke through;",
                "deeper ones glow violet through it. From below the storm is drawn as ever.").defineInRange("veilCloudClear", 40, 1, 256);
        VEIL_BELOW = b.comment("Client: how much the sheet tints the sky seen from below it (0 none, 1 all).").defineInRange("veilOpacityBelow", 0.18, 0.0, 1.0);

        ROOST_SHARE = b.comment("High Roost: its footprint's radius over each Eyrie, as a share of the domain's radius (End blocks).")
                .defineInRange("roostRadiusShare", 0.45, 0.05, 1.0);
        ROOST_MAX = b.comment("High Roost: the footprint's radius is never more than this, End blocks.").defineInRange("roostRadiusMax", 320, 64, 2048);
        ROOST_CLEAR = b.comment("High Roost: no crag stands within this many blocks of the Eyrie's centre (the dragon's sky stays clear).")
                .defineInRange("roostPerchClear", 64, 0, 512);
        CRAGS_MIN = b.comment("High Roost: fewest crags.").defineInRange("roostCragsMin", 6, 1, 40);
        CRAGS_MAX = b.comment("High Roost: most crags.").defineInRange("roostCragsMax", 14, 1, 40);
        CRAG_Y_MIN = b.comment("High Roost: lowest crag top, y.").defineInRange("cragTopMin", 352, 200, 440);
        CRAG_Y_MAX = b.comment("High Roost: highest crag top, y (the Elder Perch rises 30 over the main crag's).").defineInRange("cragTopMax", 392, 200, 440);
        CRAG_GAP_MIN = b.comment("High Roost: least open air between a crag and the one it stands beside, blocks.").defineInRange("cragGapMin", 10, 4, 128);
        CRAG_GAP_MAX = b.comment("High Roost: most open air between a crag and the one it stands beside, blocks.").defineInRange("cragGapMax", 20, 4, 128);
        CRAG_STEP = b.comment("High Roost: most a crag's top may stand over or under that neighbour's, as a share of the gap.").defineInRange("cragStep", 0.6, 0.0, 2.0);
        CRAG_LINKS = b.comment("High Roost: chance a broken End Stone causeway joins a crag to that neighbour.").defineInRange("cragCauseways", 0.8, 0.0, 1.0);
        NEST_PILES = b.comment("The Elder Perch: Scale Piles lying in the nest (each gives a Dragon Scale).").defineInRange("nestScalePiles", 4, 0, 6);
        GLASS_MIN = b.comment("High Roost: fewest Stormglass clusters on a crag's windward rim, before its causeways wear any away.").defineInRange("stormglassPerCragMin", 4, 0, 64);
        GLASS_MAX = b.comment("High Roost: most Stormglass clusters on a crag.").defineInRange("stormglassPerCragMax", 12, 0, 64);
        GLASS_GROW = b.comment("Stormglass: chance a natural cluster grows a block on a random tick while the domain below lives (about",
                "a block every two in-game days at 0.03).").defineInRange("stormglassGrowChance", 0.03, 0.0, 1.0);
        LIFT_REACH = b.comment("Sky Lift: a Lift Pad set on Stormglass reaches this far (the End Rod cap no longer holds).").defineInRange("skyLiftReach", 320, 16, 512);

        HALO_CELL = b.comment("The Halo: at most one per square of this many End blocks.").defineInRange("haloCell", 1536, 256, 16384);
        HALO_CHANCE = b.comment("The Halo: chance a square holds one.").defineInRange("haloChance", 0.35, 0.0, 1.0);
        HALO_CLEAR = b.comment("The Halo: only out past this many times a domain's radius from its centre (the wild Wastes).")
                .defineInRange("haloDomainClear", 1.15, 1.0, 4.0);
        HALO_Y = b.comment("The Halo: the rings' mean height, y.").defineInRange("haloY", 364, 200, 430);
        HALO_RADIUS = b.comment("The Halo: its biome's radius round the Fixed Star, End blocks (the rings reach 57).").defineInRange("haloRadius", 64, 52, 256);

        CRADLE_BOTTOM = b.comment("The Wyrm Cradle: lowest y of the band it holds over every dragon domain (the Roost aside).")
                .defineInRange("cradleBottom", 392, 200, 440);
        CRADLE_CELL = b.comment("The Wyrm Cradle: at most one brood rock per square of this many End blocks.").defineInRange("cradleCell", 112, 32, 2048);
        CRADLE_CHANCE = b.comment("The Wyrm Cradle: chance a square holds a brood rock.").defineInRange("cradleChance", 0.45, 0.0, 1.0);
        SkyWays.Params w = SkyWays.Params.DEFAULT;
        WAY_CHANCE = b.comment("The Wyrm Cradle: chance that two neighbouring brood rocks are joined by a way, a ridge winding from nest to nest.").defineInRange("wayChance", w.chance(), 0.0, 1.0);
        WAY_BREAKS = b.comment("Most breaks in a way, a leap of about three blocks each.").defineInRange("wayBreaks", w.breaks(), 0, 8);
        WAY_RIBS = b.comment("Blocks between two pairs of ribs along a way (0: no ribs).").defineInRange("wayRibSpacing", w.ribs(), 0, 64);
        WAY_BLOOMS = b.comment("Chance a Breathbloom stands on a block of a way's moss.").defineInRange("wayBreathbloomChance", w.blooms(), 0.0, 1.0);

        STAIR_CHANCE = b.comment("The Wyrm Cradle: chance that broken stones coil up from an islet of the Shoals to a brood rock, where one lies near enough.")
                .defineInRange("stairChance", SkyStairs.Params.DEFAULT.chance(), 0.0, 1.0);
        STAIR_REST = b.comment("Every how many stones of a stair a wide one lies (0: none).").defineInRange("stairRest", SkyStairs.Params.DEFAULT.rest(), 0, 64);

        SHOAL_CELL = b.comment("The Starward Shoals: at most one chain of islets per square of this many End blocks.").defineInRange("shoalCell", 144, 32, 2048);
        SHOAL_CHANCE = b.comment("The Starward Shoals: chance a square holds a chain.").defineInRange("shoalChance", 0.6, 0.0, 1.0);
        SHOAL_DRIFT = b.comment("The Starward Shoals: how unevenly the chains lie: 0 the same everywhere, 1 crowded stretches (up to twice shoalChance) and empty ones.",
                        "With shoalChance far over 0.6 the crowded stretches are full already, so this only thins the rest.")
                .defineInRange("shoalDrift", SkyLayout.Params.DEFAULT.shoalDrift(), 0.0, 1.0);
        SHOAL_CRYSTAL = b.comment("The Starward Shoals: chance an islet carries a natural Drift Crystal (a chain's first and largest always do; none over",
                "a dragon domain, where the crystals are still).").defineInRange("shoalCrystalChance", 0.35, 0.0, 1.0);
        CHAIN_MIN = b.comment("The Starward Shoals: fewest islets in a chain.").defineInRange("shoalChainMin", 5, 1, 16);
        CHAIN_MAX = b.comment("The Starward Shoals: most islets in a chain.").defineInRange("shoalChainMax", 9, 1, 16);
        SHOAL_GAP_MIN = b.comment("The Starward Shoals: least open air between one islet of a chain and the next, blocks.").defineInRange("shoalGapMin", 4, 1, 32);
        SHOAL_GAP_MAX = b.comment("The Starward Shoals: most open air between one islet of a chain and the next, blocks.").defineInRange("shoalGapMax", 9, 1, 32);
        SHOAL_Y_MIN = b.comment("The Starward Shoals: lowest islet top, y.").defineInRange("shoalTopMin", 324, 200, 440);
        SHOAL_Y_MAX = b.comment("The Starward Shoals: highest islet top, y.").defineInRange("shoalTopMax", 380, 200, 440);

        THERMALS = b.comment("Breath Thermals: rising columns from the storm deck to the Roost while the domain's dragon lives (downdrafts",
                "while it fights).").define("thermals", true);
        THERMALS_MIN = b.comment("Breath Thermals per Roost, fewest.").defineInRange("thermalsMin", 3, 0, 16);
        THERMALS_MAX = b.comment("Breath Thermals per Roost, most.").defineInRange("thermalsMax", 6, 0, 16);
        THERMAL_BOTTOM = b.comment("Breath Thermals: lowest y (the storm deck's top).").defineInRange("thermalBottom", 176, 0, 440);
        THERMAL_RISE = b.comment("Breath Thermals: rising speed, blocks a tick.").defineInRange("thermalRise", 0.5, 0.05, 4.0);
        THERMAL_DOWN = b.comment("Breath Thermals: how fast a glider or a mount is pushed down while the dragon fights, blocks a tick (anyone else gets Slow Falling).").defineInRange("thermalDowndraft", 0.6, 0.0, 4.0);
        THERMAL_VIEW = b.comment("Breath Thermals are drawn within this many blocks (0: never). The server tells players this near a Roost where they stand.").defineInRange("thermalViewDistance", 288, 0, 1024);
        THERMAL_PUFFS = b.comment("Client: puffs of smoke in one Breath Thermal (0: none).").defineInRange("thermalPuffs", 360, 0, 1024);
        THERMAL_PUFF_TICKS = b.comment("Client: how long one puff of a Breath Thermal lasts, ticks.").defineInRange("thermalPuffTicks", 100, 20, 1200);
        THERMAL_PUFF_SIZE = b.comment("Client: size of a Breath Thermal's puffs (1: a campfire's).").defineInRange("thermalPuffSize", 2.4, 0.1, 8.0);
        THERMAL_SOFT = b.comment("Breath Thermals: ticks of Slow Falling given to whoever is in one, renewed until they land or glide (0: none).").defineInRange("thermalSoftTicks", 600, 0, 24000);
        THERMAL_FIGHT = b.comment("Breath Thermals: ticks after the dragon was last hurt that it counts as fighting.").defineInRange("thermalFightTicks", 600, 0, 24000);

        CATCH = b.comment("Veil catch: a fall through the Starveil is slowed and lands soft (no effect is given).").define("veilCatch", true);
        CATCH_SPEED = b.comment("Veil catch: falling faster than this (blocks a tick) through veilY is caught.").defineInRange("veilCatchSpeed", 0.8, 0.0, 4.0);
        CATCH_FALL = b.comment("Veil catch: a caught fall is held to this speed, blocks a tick.").defineInRange("veilCatchFall", 1.0, 0.1, 4.0);
        CATCH_TICKS = b.comment("Veil catch: ticks a catch lasts at most.").defineInRange("veilCatchTicks", 600, 20, 12000);

        CHAIN = b.comment("The sky chain (the journey: the dragon's death opens the sky): a player who has not yet slain a cluster dragon",
                "(advancement minecraft:end/kill_dragon) is chained down when they glide or ride a thermal above chainFloor, unless they wear a Dragonwing Elytra.").define("skyChain", true);
        CHAIN_FLOOR = b.comment("The sky chain: the height it holds such players under, y.").defineInRange("chainFloor", 256, 128, 440);

        NEST = b.comment("The Elder Perch: Dragon Scales offered at its nest call an Elder Wyrm to carry the offerer.").define("nestOffering", true);
        NEST_SCALES = b.comment("The Elder Perch: Dragon Scales one offering takes.").defineInRange("nestScales", 3, 1, 64);
        NEST_RIDE = b.comment("The Elder Perch: ticks the called Elder Wyrm stays the offerer's (one in-game day).").defineInRange("nestRideTicks", 24000, 20, 240000);
        NEST_REACH = b.comment("The Elder Perch: blocks from the nest's middle an offering counts.").defineInRange("nestReach", 6, 1, 32);
        SkyDressingConfig.define(b);
        SkyAerieConfig.define(b);
        SkyMoultConfig.define(b);
        SkyRuinsConfig.define(b);
        SkyObservatoryConfig.define(b);
        SkyGreatConfig.define(b);
        SkyStormConfig.define(b);
        b.pop();
    }

    private static int i(ModConfigSpec.IntValue v, int d) {
        try {
            return v == null ? d : v.get();
        } catch (IllegalStateException e) {
            return d;
        }
    }

    private static double d(ModConfigSpec.DoubleValue v, double d) {
        try {
            return v == null ? d : v.get();
        } catch (IllegalStateException e) {
            return d;
        }
    }

    private static boolean b(ModConfigSpec.BooleanValue v, boolean d) {
        try {
            return v == null ? d : v.get();
        } catch (IllegalStateException e) {
            return d;
        }
    }

    public static boolean islands() { return b(ISLANDS, true); }
    public static int starChartScale() { return SkyObservatoryConfig.chartScale(); }
    public static int starChartAmong() { return SkyObservatoryConfig.chartAmong(); }
    public static int biomeBottom() { return i(BIOME_BOTTOM, 304); }
    public static int groundCeiling() { return i(GROUND_CEILING, 255); }
    public static boolean veil() { return b(VEIL, true); }
    public static boolean veilCull() { return b(CULL, true); }
    public static int veilBottom() { return i(VEIL_BOTTOM, 256); }
    /** Within the band whatever is set: outside it no fog would stand at the sheet. */
    public static int veilY() { return Math.clamp(i(VEIL_Y, 288), veilBottom() + 1, veilTop()); }
    public static int veilTop() { return Math.max(veilBottom() + 1, i(VEIL_TOP, 304)); }
    public static int bandFogEnd() { return i(BAND_FOG, 32); }
    public static int veilFallbackFogMin() { return i(VEIL_FALLBACK_FOG, 96); }
    public static double veilOpacityAbove() { return d(VEIL_ABOVE, 0.7); }
    public static int veilReach() { return i(VEIL_REACH, 720); }
    public static double veilSwell() { return d(VEIL_SWELL, 5.0); }
    public static double veilAirHaze() { return d(VEIL_AIR, 0.8); }
    public static double veilStormShow() { return d(VEIL_STORM, 0.55); }
    public static int veilCloudClear() { return i(VEIL_CLOUD_CLEAR, 40); }
    public static int thermalViewDistance() { return i(THERMAL_VIEW, 288); }
    public static int thermalPuffs() { return i(THERMAL_PUFFS, 360); }
    public static int thermalPuffTicks() { return i(THERMAL_PUFF_TICKS, 100); }
    public static double thermalPuffSize() { return d(THERMAL_PUFF_SIZE, 2.4); }
    public static int thermalSoftTicks() { return i(THERMAL_SOFT, 600); }
    public static double veilOpacityBelow() { return d(VEIL_BELOW, 0.18); }
    public static double stormglassGrowChance() { return d(GLASS_GROW, 0.03); }
    public static int skyLiftReach() { return i(LIFT_REACH, 320); }
    public static boolean thermals() { return b(THERMALS, true); }
    public static int thermalBottom() { return i(THERMAL_BOTTOM, 176); }
    public static double thermalRise() { return d(THERMAL_RISE, 0.5); }
    public static double thermalDowndraft() { return d(THERMAL_DOWN, 0.6); }
    public static int thermalFightTicks() { return i(THERMAL_FIGHT, 600); }
    public static boolean veilCatch() { return b(CATCH, true); }
    public static double veilCatchSpeed() { return d(CATCH_SPEED, 0.8); }
    public static double veilCatchFall() { return d(CATCH_FALL, 1.0); }
    public static int veilCatchTicks() { return i(CATCH_TICKS, 600); }
    public static boolean skyChain() { return b(CHAIN, true); }
    public static int chainFloor() { return i(CHAIN_FLOOR, 256); }
    public static boolean nestOffering() { return b(NEST, true); }
    public static int nestScales() { return i(NEST_SCALES, 3); }
    public static int nestRideTicks() { return i(NEST_RIDE, 24000); }
    public static int nestReach() { return i(NEST_REACH, 6); }

    private static volatile SkyLayout.Params cache;

    /** The layout's numbers (pure record, cached once the spec is loaded). */
    public static SkyLayout.Params layout() {
        SkyLayout.Params p = cache;
        if (p != null) return p;
        SkyWays.Params w = SkyWays.Params.DEFAULT;
        int cMin = i(CRAGS_MIN, 6), gMin = i(GLASS_MIN, 4), tMin = i(THERMALS_MIN, 3);
        int cyMin = i(CRAG_Y_MIN, 352), syMin = i(SHOAL_Y_MIN, 324);
        int gapMin = i(CRAG_GAP_MIN, 10), chMin = i(CHAIN_MIN, 5), sgMin = i(SHOAL_GAP_MIN, 4);
        p = new SkyLayout.Params(biomeBottom(), d(ROOST_SHARE, 0.45), i(ROOST_MAX, 320), i(ROOST_CLEAR, 64), cMin, Math.max(cMin, i(CRAGS_MAX, 14)),
                cyMin, Math.max(cyMin, i(CRAG_Y_MAX, 392)), gMin, Math.max(gMin, i(GLASS_MAX, 12)),
                i(HALO_CELL, 1536), d(HALO_CHANCE, 0.35), d(HALO_CLEAR, 1.15), i(HALO_Y, 364), i(HALO_RADIUS, 64),
                i(CRADLE_BOTTOM, 392), i(CRADLE_CELL, 112), d(CRADLE_CHANCE, 0.45),
                i(SHOAL_CELL, 144), d(SHOAL_CHANCE, 0.6), d(SHOAL_CRYSTAL, 0.35), syMin, Math.max(syMin, i(SHOAL_Y_MAX, 380)),
                tMin, Math.max(tMin, i(THERMALS_MAX, 6)), gapMin, Math.max(gapMin, i(CRAG_GAP_MAX, 20)), d(CRAG_STEP, 0.6), d(CRAG_LINKS, 0.8),
                i(NEST_PILES, 4), chMin, Math.max(chMin, i(CHAIN_MAX, 9)), sgMin, Math.max(sgMin, i(SHOAL_GAP_MAX, 9)), SkyDressingConfig.params(biomeBottom()), SkyAerieConfig.params(), SkyMoultConfig.params(), SkyRuinsConfig.params(), SkyObservatoryConfig.params(),
                new SkyWays.Params(d(WAY_CHANCE, w.chance()), i(WAY_BREAKS, w.breaks()), i(WAY_RIBS, w.ribs()), d(WAY_BLOOMS, w.blooms())), SkyGreatConfig.params(), d(SHOAL_DRIFT, SkyLayout.Params.DEFAULT.shoalDrift()),
                new SkyStairs.Params(d(STAIR_CHANCE, SkyStairs.Params.DEFAULT.chance()), i(STAIR_REST, SkyStairs.Params.DEFAULT.rest())));
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) cache = p;
        return p;
    }
}
