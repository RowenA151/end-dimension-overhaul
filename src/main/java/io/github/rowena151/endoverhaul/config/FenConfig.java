package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.terrain.BreathFen;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Breath Fen's numbers (docs/20, 2026-12-19), in {@link EndOverhaulConfig}'s STARTUP spec under {@code breathFen}:
 * where its patches lie, its hollows, what world gen lays on their floors, how the floor greys and recovers with the
 * live life value, its spawns and its air on the client. Kept in their own class so the big config file only gains a line.
 */
public final class FenConfig {
    private FenConfig() {}

    private static ModConfigSpec.IntValue ISLET_MOSS_SCALE, SCALE, BASIN_SCALE, SOLID_BELOW, MOSS_NOISE, POOL_MIN_HOLLOW, POOL_DEPTH, POOL_TRIES, POOL_LEVEL, BLOOM_SPACING, PARTICLE_RANGE,
            HAZE_DISTANCE, ASH_DISTANCE, HAZE_CLEAR, POOL_MAX, POOL_CELLS;
    private static ModConfigSpec.DoubleValue COVER, COVER_DOMAIN, DOMAIN_BAND, CLEAR_RAMP, MAX_DEPTH, EDGE_RAMP, MIN_R, FULL_R, RIM_F, FULL_F, BASIN_SHARE,
            MOSS_SHARE, ALIVE_POTENTIAL, CRUMBLE_SHARE, ASH_SHARE, CARPET_SHARE, BLOOM_GEN, POOL_CHANCE, SEEP, SEEP_FROM, FLAT, MOSS_RAMP, ISLET_MOSS, TRUNK, POOL_RADIUS_MIN, POOL_RADIUS_MAX, POOL_ISLET, SHORE_MOSS, SHORE_BLOOM,
            DEAD_LIFE, ALIVE_LIFE, GREY_CHANCE, RECOVER_CHANCE, CRUMBLE_CHANCE, ASH_SETTLE, ASH_CLEAR, POOL_TICK, BLOOM_GROW, HEART_LIFE,
            SPAWN_LIFE, GRAZER_FACTOR, HAZE_MOTES, ASH_FALL, SOUND_CHANCE, TEAR_LIFT, HOME_REFILL, PEELED_CHANCE;
    private static ModConfigSpec.BooleanValue ROOKERY;
    private static ModConfigSpec.IntValue TERRACE_STEPS, TERRACE_HEIGHT, TERRACE_POOLS, ROOKERY_SPACING, ROOKERY_MIN_HOLLOW, ROOKERY_MIN_H, ROOKERY_MAX_H, LEDGES_MIN,
            LEDGES_MAX, LEDGE_MIN, LEDGE_MAX, TEAR_LIFT_COLUMN, HOME_MIN, PEELED_CAP, PEELED_GROUP;

    private static ModConfigSpec.DoubleValue WILLOW, WILLOW_STRAY, WILLOW_VINES, WILLOW_BLOOM;
    private static ModConfigSpec.IntValue WILLOW_MIN, WILLOW_MAX, HUMMOCKS;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        EndZones.Fen p = EndZones.Fen.DEFAULT;
        BreathFen.Settings t = BreathFen.Settings.DEFAULT;
        b.comment("Breath Fen (docs/20): low, misty hollows in big islands with Breath Moss floors and tear pools, in noise patches anywhere in the End.",
                "The biome decides what is there; the live life value decides how alive it looks. Where living dragons give life it is the lushest",
                "place in the End (Breathblooms, Grazers, thick haze); with none the moss greys and crumbles, the pools dry and crack, grey ash",
                "falls, nothing spawns and nothing sounds. A dragon arriving or dying changes a fen over time (random ticks).",
                "Placement changes seam existing worlds.").push("breathFen");
        SCALE = b.comment("Rough size of a Fen patch, End blocks (the patch noise's grid).").defineInRange("patchScale", p.scale(), 16, 4096);
        COVER = b.comment("Share of the eligible land in Fen patches outside every domain (most fens are out here, and dead).").defineInRange("cover", p.cover(), 0.0, 0.95);
        COVER_DOMAIN = b.comment("Share of the eligible land in Fen patches deep inside a domain (the alive ones); the Eyrie's clearing, Margins and Grove pockets stay theirs.")
                .defineInRange("coverDomain", p.coverDomain(), 0.0, 0.95);
        DOMAIN_BAND = b.comment("Share of a domain's radius in from its edge over which the cover grows from cover to coverDomain.").defineInRange("domainBand", p.domainBand(), 0.0, 1.0);
        CLEAR_RAMP = b.comment("End blocks past the Eyrie's clearing and a First Margin's farthest edge over which the cover fades in from nothing.")
                .defineInRange("clearRamp", p.clearRamp(), 0.0, 2000.0);
        MAX_DEPTH = b.comment("Deepest a hollow sinks below an island's top, blocks.").defineInRange("hollowDepth", t.maxDepth(), 0.0, 32.0);
        EDGE_RAMP = b.comment("How softly a hollow deepens in from a patch's edge (patch-rank units; larger is gentler).").defineInRange("edgeRamp", t.edgeRamp(), 0.001, 1.0);
        MIN_R = b.comment("Islands smaller than this (radius, blocks) get no hollow (the fen lies in big islands).").defineInRange("minIslandRadius", t.minRadius(), 0.0, 500.0);
        FULL_R = b.comment("Islands this big or bigger (radius, blocks) get the full depth.").defineInRange("fullIslandRadius", t.fullRadius(), 1.0, 500.0);
        RIM_F = b.comment("Island height (vanilla island-height units, 80 a plateau) where hollowing starts; an island's rim stays whole.").defineInRange("rimHeight", t.rimF(), 0.0, 79.0);
        FULL_F = b.comment("Island height from which a hollow is full depth.").defineInRange("fullHeight", t.fullF(), 1.0, 80.0);
        BASIN_SCALE = b.comment("Rough size of one hollow inside a patch, blocks (a patch holds several).").defineInRange("basinScale", t.basinScale(), 4, 512);
        BASIN_SHARE = b.comment("Share of a hollow's depth the basin noise decides (0: one even bowl per patch).").defineInRange("basinShare", t.basinShare(), 0.0, 1.0);
        SOLID_BELOW = b.comment("Least solid rock left under a hollow's floor; thinner rock (a ribbon, an arch, a stacked island) is not hollowed.")
                .defineInRange("solidBelow", t.solidBelow(), 1, 32);
        MOSS_SHARE = b.comment("How much of a fen's floor is moss deep in a patch, in whole patches; thinner toward",
                "the edge. Plain End Stone stays the dominant ground, so keep it low.").defineInRange("mossShare", 0.31, 0.0, 1.0);
        MOSS_NOISE = b.comment("Size of the moss's ragged patches, blocks.").defineInRange("mossNoiseScale", 11, 1, 128);
        ALIVE_POTENTIAL = b.comment("Seeded life (dragons alive, as world gen sees them) at or above which a fen is generated alive (green moss, wet pools, blooms);",
                "below it grey moss, dry pools and ash. The live life value then greys or revives it either way.").defineInRange("aliveGenLife", 0.2, 0.0, 1.0);
        CRUMBLE_SHARE = b.comment("Share of a dead fen's grey moss spots that crumble to bare End Stone (the rest stays grey). The spots are remembered: all of it comes back with the life.")
                .defineInRange("crumbleShare", 0.35, 0.0, 1.0);
        ASH_SHARE = b.comment("Share of a dead fen's grey moss that carries a layer of Fen Ash when generated.").defineInRange("ashShare", 0.3, 0.0, 1.0);
        CARPET_SHARE = b.comment("Share of an alive fen's moss that carries a Breath Moss Carpet when generated.").defineInRange("carpetShare", 0.1, 0.0, 1.0);
        BLOOM_GEN = b.comment("Chance an alive fen's moss block grows a Breathbloom bud when generated.").defineInRange("bloomChance", 0.025, 0.0, 1.0);
        POOL_CHANCE = b.comment("Chance a chunk of fen with a deep enough hollow holds a tear pool.").defineInRange("poolChance", 0.7, 0.0, 1.0);
        SEEP = b.comment("Chance (times poolChance) of a tear pool in a chunk of fen that lies flat, where the island is too small or a building too near for a hollow.").defineInRange("seepShare", 0.35, 0.0, 1.0);
        SEEP_FROM = b.comment("(Goes by mossRamp.) How strongly a spot belongs to the fen before such a pool opens on it (0: anywhere, 1: only in its heart).").defineInRange("seepFrom", 0.5, 0.0, 1.0);
        MOSS_RAMP = b.comment("How far in from a patch's edge the moss reaches its full share (patch-rank units). Much less than edgeRamp: a fen that is",
                "narrow or lies along a coast never gets deep, and was bare End Stone.").defineInRange("mossRamp", 0.012, 0.001, 1.0);
        ISLET_MOSS = b.comment("Share of a floating islet's top in a fen that is moss (or the dead fen's floor).").defineInRange("isletMossShare", 0.45, 0.0, 1.0);
        ISLET_MOSS_SCALE = b.comment("Size of the moss patches on islets, blocks.").defineInRange("isletMossScale", 7, 2, 64);
        FLAT = b.comment("How much of its moss a fen keeps on such flat ground.").defineInRange("flatStrength", 0.75, 0.0, 1.0);
        HUMMOCKS = b.comment("Most hummocks tried on a chunk of fen's hollow floor: mounds of moss a block or two high.").defineInRange("hummocks", 4, 0, 16);
        TRUNK = b.comment("Chance an old willow trunk lies across a pool, bank to bank, where two banks lie level.").defineInRange("trunkChance", 0.35, 0.0, 1.0);
        POOL_MIN_HOLLOW = b.comment("Least hollow depth (blocks) at a spot for a tear pool there.").defineInRange("poolMinHollow", 2, 0, 16);
        POOL_DEPTH = b.comment("Deepest a fen's tear pool is, blocks (its middle; the shore is one deep).").defineInRange("poolDepth", 3, 1, 3);
        POOL_LEVEL = b.comment("Most the ground may stand over a pool's tears and still be dug away for it; a higher terrace becomes its bank.").defineInRange("poolLevel", 1, 0, 4);
        POOL_RADIUS_MIN = b.comment("Smallest mean radius of a tear pool, blocks (it follows its terrace, and keeps inside its chunk).").defineInRange("poolRadiusMin", 3.5, 1.5, 8.0);
        POOL_RADIUS_MAX = b.comment("Largest mean radius of a tear pool, blocks.").defineInRange("poolRadiusMax", 6.5, 1.5, 8.0);
        POOL_CELLS = b.comment("Fewest columns of tears that make a pool; a spot with less room gets none.").defineInRange("poolMinColumns", 14, 1, 196);
        POOL_ISLET = b.comment("Chance that a pool wide enough for one has an islet.").defineInRange("poolIsletChance", 0.45, 0.0, 1.0);
        SHORE_MOSS = b.comment("Share of a pool's shore that is moss.").defineInRange("poolShoreMoss", 0.75, 0.0, 1.0);
        SHORE_BLOOM = b.comment("Share of a living pool's mossy shore with a Breathbloom bud.").defineInRange("poolShoreBloom", 0.1, 0.0, 1.0);
        POOL_TRIES = b.comment("Spots tried per chunk for a pool.").defineInRange("poolTries", 6, 1, 32);
        POOL_MAX = b.comment("Most silt blocks one pool switches between wet and dry at once.").defineInRange("poolMaxBlocks", 256, 16, 4096);
        DEAD_LIFE = b.comment("Live life below which a fen is dead: moss greys, pools dry, ash falls, nothing spawns, no sound.").defineInRange("deadLife", 0.1, 0.0, 1.0);
        ALIVE_LIFE = b.comment("Live life at or above which a fen comes back: grey moss turns green, ash blows away, pools refill.").defineInRange("aliveLife", 0.3, 0.0, 1.0);
        GREY_CHANCE = b.comment("Chance per random tick that Breath Moss in a dead fen greys.").defineInRange("greyChance", 0.25, 0.0, 1.0);
        RECOVER_CHANCE = b.comment("Chance per random tick (times the life) that grey moss in a living spot turns green again.").defineInRange("recoverChance", 0.25, 0.0, 1.0);
        CRUMBLE_CHANCE = b.comment("Chance per random tick that dead grey moss in a crumbling spot (crumbleShare) breaks down to End Stone.").defineInRange("crumbleChance", 0.08, 0.0, 1.0);
        ASH_SETTLE = b.comment("Chance per random tick that dead grey moss gathers a layer of Fen Ash (only on ashShare of spots).").defineInRange("ashSettleChance", 0.05, 0.0, 1.0);
        ASH_CLEAR = b.comment("Chance per random tick that Fen Ash in a living spot blows away.").defineInRange("ashClearChance", 0.3, 0.0, 1.0);
        POOL_TICK = b.comment("Chance per random tick of a pool's silt that the whole pool dries (dead) or refills (alive).").defineInRange("poolChangeChance", 0.2, 0.0, 1.0);
        BLOOM_GROW = b.comment("Chance per random tick that Breath Moss in a living fen grows a Breathbloom bud (none within bloomSpacing).").defineInRange("bloomGrowChance", 0.01, 0.0, 1.0);
        BLOOM_SPACING = b.comment("Blocks round a new fen bloom that must hold no other bloom.").defineInRange("bloomSpacing", 3, 0, 8);
        HEART_LIFE = b.comment("Life a placed Dragon Heart's zone gives a fen (any dimension), besides the dragons' own.").defineInRange("heartLife", 1.0, 0.0, 1.0);
        SPAWN_LIFE = b.comment("Live life below which nothing spawns naturally in a Breath Fen.").defineInRange("spawnLife", 0.1, 0.0, 1.0);
        GRAZER_FACTOR = b.comment("How many more Breath Grazers an alive fen holds than the domain round it (they nest there).").defineInRange("grazerFactor", 1.6, 1.0, 10.0);
        HAZE_DISTANCE = b.comment("How far you can see through an alive fen's haze down in its hollows, blocks (client).").defineInRange("hazeDistance", 36, 8, 1024);
        ASH_DISTANCE = b.comment("How far you can see through a dead fen's grey ash, blocks (client).").defineInRange("ashDistance", 64, 8, 1024);
        HAZE_CLEAR = b.comment("Blocks above the ground beneath you at which a fen's haze or ash air is gone (client).").defineInRange("hazeClear", 14, 1, 64);
        HAZE_MOTES = b.comment("Drifting breath motes and spores lifting off the moss and pools round you per tick in an alive fen at full life (client).").defineInRange("hazeMotes", 4.0, 0.0, 50.0);
        ASH_FALL = b.comment("Grey ash flakes falling round you per tick in a dead fen (client).").defineInRange("ashFall", 3.0, 0.0, 50.0);
        PARTICLE_RANGE = b.comment("Blocks round you within which moss, pools and ash let them go (client).").defineInRange("particleRange", 20, 4, 40);
        SOUND_CHANCE = b.comment("Chance per tick of a soft fen sound (pools, far wings) at full life (client); a dead fen is silent.").defineInRange("soundChance", 0.02, 0.0, 1.0);
        // The fen rework (change plan Dec 20, Biome decisions: Breath Fen).
        TERRACE_STEPS = b.comment("Terraced rings a hollow steps down in (0: the old smooth dip). The hollow is cut to whole steps of terraceHeight.")
                .defineInRange("terraceSteps", 4, 0, 8);
        TERRACE_HEIGHT = b.comment("Height of each terrace step, blocks; a hollow is at most terraceSteps x terraceHeight deep (hollowDepth still scales it).")
                .defineInRange("terraceHeight", 2, 1, 4);
        TERRACE_POOLS = b.comment("Most tear pools per chunk of fen, on different terraces.").defineInRange("terracePools", 2, 1, 4);
        ROOKERY = b.comment("Whether each fen grows a Rookery Stack: an End Stone pillar in its deepest hollow with mossy ledges, a tear pool on top and a",
                "tear-fall down one side you can ride up.").define("rookery", true);
        ROOKERY_SPACING = b.comment("A Stack stands in the chunk whose fen depth is the deepest of every chunk this many chunks round it (one per fen).")
                .defineInRange("rookerySpacingChunks", 4, 1, 16);
        ROOKERY_MIN_HOLLOW = b.comment("Least hollow depth (blocks) at the chunk's middle for a Stack.").defineInRange("rookeryMinHollow", 2, 1, 32);
        ROOKERY_MIN_H = b.comment("Shortest Stack, from the hollow's floor, blocks.").defineInRange("rookeryHeightMin", 18, 6, 48);
        ROOKERY_MAX_H = b.comment("Tallest Stack, blocks.").defineInRange("rookeryHeightMax", 24, 6, 48);
        LEDGES_MIN = b.comment("Fewest mossy ledges up a Stack (where Grazers nest).").defineInRange("rookeryLedgesMin", 3, 0, 8);
        LEDGES_MAX = b.comment("Most mossy ledges up a Stack.").defineInRange("rookeryLedgesMax", 5, 0, 8);
        LEDGE_MIN = b.comment("Least a ledge juts out of the Stack, blocks.").defineInRange("rookeryLedgeMin", 2, 1, 4);
        LEDGE_MAX = b.comment("Most a ledge juts out, blocks.").defineInRange("rookeryLedgeMax", 3, 1, 4);
        TEAR_LIFT = b.comment("Upward speed a tear-fall (a column of sealed Void Tears) gives what is in it, blocks a tick; crouch to sink. A fall out of a spring shut in by rock lifts only players and their mounts.")
                .defineInRange("tearLiftSpeed", 0.3, 0.0, 2.0);
        TEAR_LIFT_COLUMN = b.comment("Least height of a one-wide fall of sealed tears that lifts (pools never do: you swim in them).").defineInRange("tearLiftColumn", 3, 2, 64);
        HOME_MIN = b.comment("Least joined Fen Silt set down by hand that makes a home tear pond (it works only in a living domain or a Heart's zone).")
                .defineInRange("homePondMin", 4, 1, 64);
        HOME_REFILL = b.comment("Chance per random tick that a home pond's silt with no tears over it fills one (needs tears already over some of the pond).")
                .defineInRange("homePondRefillChance", 0.12, 0.0, 1.0);
        PEELED_CHANCE = b.comment("Chance per spawn round (biomeLife.spawnInterval) per player that a dead fen near them spawns Peeled.")
                .defineInRange("deadPeeledChance", 0.08, 0.0, 1.0);
        PEELED_CAP = b.comment("Most Peeled round a player before a dead fen spawns more.").defineInRange("deadPeeledCap", 3, 0, 32);
        PEELED_GROUP = b.comment("Most Peeled a dead fen spawns at once.").defineInRange("deadPeeledGroup", 2, 1, 8);
        // Willows (2026-12-22): the fen's height and cover.
        WILLOW = b.comment("Chance a fen's tear pool is given room for a willow stooping over it: a low Pith tree with pale Stabilised fronds and long Driftvines (withered in a dead fen).")
                .defineInRange("willowChance", 0.75, 0.0, 1.0);
        WILLOW_STRAY = b.comment("Chance a chunk of hollow also has a willow away from any pool.").defineInRange("willowStrayChance", 0.2, 0.0, 1.0);
        WILLOW_MIN = b.comment("Shortest willow trunk, blocks.").defineInRange("willowHeightMin", 5, 4, 12);
        WILLOW_MAX = b.comment("Tallest willow trunk, blocks.").defineInRange("willowHeightMax", 7, 4, 12);
        WILLOW_VINES = b.comment("Share of a living willow's rim that trails a Driftvine.").defineInRange("willowVines", 0.55, 0.0, 1.0);
        WILLOW_BLOOM = b.comment("Share of a living willow's fronds in bloom.").defineInRange("willowBloom", 0.12, 0.0, 1.0);
        b.pop();
    }

    private static volatile EndZones.Fen placementCache;
    private static volatile BreathFen.Settings shapeCache;

    /** Where the patches lie (read once the STARTUP spec has loaded; defaults before). */
    public static EndZones.Fen placement() {
        var c = placementCache;
        if (c != null) return c;
        EndZones.Fen d = EndZones.Fen.DEFAULT;
        c = new EndZones.Fen(i(SCALE, d.scale()), v(COVER, d.cover()), v(COVER_DOMAIN, d.coverDomain()), v(DOMAIN_BAND, d.domainBand()), v(CLEAR_RAMP, d.clearRamp()));
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) placementCache = c;
        return c;
    }

    /** The hollows' shape (read once the STARTUP spec has loaded; defaults before). */
    public static BreathFen.Settings shape() {
        var c = shapeCache;
        if (c != null) return c;
        BreathFen.Settings d = BreathFen.Settings.DEFAULT;
        double minR = v(MIN_R, d.minRadius()), rim = v(RIM_F, d.rimF());
        c = new BreathFen.Settings(v(MAX_DEPTH, d.maxDepth()), v(EDGE_RAMP, d.edgeRamp()), minR, Math.max(minR + 1, v(FULL_R, d.fullRadius())), rim,
                Math.max(rim + 1, v(FULL_F, d.fullF())), i(BASIN_SCALE, d.basinScale()), v(BASIN_SHARE, d.basinShare()), i(SOLID_BELOW, d.solidBelow()));
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) shapeCache = c;
        return c;
    }

    public static double mossShare() { return v(MOSS_SHARE, 0.31); }
    public static int mossNoiseScale() { return i(MOSS_NOISE, 11); }
    public static double aliveGenLife() { return v(ALIVE_POTENTIAL, 0.2); }
    public static double crumbleShare() { return v(CRUMBLE_SHARE, 0.35); }
    public static double ashShare() { return v(ASH_SHARE, 0.3); }
    public static double carpetShare() { return v(CARPET_SHARE, 0.1); }
    public static double bloomChance() { return v(BLOOM_GEN, 0.025); }
    public static double poolChance() { return v(POOL_CHANCE, 0.7); }
    public static double seepFrom() { return v(SEEP_FROM, 0.5); }
    public static double seepShare() { return v(SEEP, 0.35); }
    public static double mossRamp() { return v(MOSS_RAMP, 0.012); }
    public static double isletMossShare() { return v(ISLET_MOSS, 0.45); }
    public static int isletMossScale() { return i(ISLET_MOSS_SCALE, 7); }
    public static double flatStrength() { return v(FLAT, 0.75); }
    public static int hummocks() { return i(HUMMOCKS, 4); }
    public static double trunkChance() { return v(TRUNK, 0.35); }
    public static int poolMinHollow() { return i(POOL_MIN_HOLLOW, 2); }
    /** What a tear pool may be; the largest radius is never under the smallest. */
    public static io.github.rowena151.endoverhaul.terrain.FenPool.Settings pools() {
        double min = v(POOL_RADIUS_MIN, 3.5);
        return new io.github.rowena151.endoverhaul.terrain.FenPool.Settings(min, Math.max(min, v(POOL_RADIUS_MAX, 6.5)), i(POOL_DEPTH, 3), i(POOL_LEVEL, 1),
                i(POOL_CELLS, 14), v(POOL_ISLET, 0.45));
    }

    public static double poolShoreMoss() { return v(SHORE_MOSS, 0.75); }
    public static double poolShoreBloom() { return v(SHORE_BLOOM, 0.1); }
    public static int poolTries() { return i(POOL_TRIES, 6); }
    public static int poolMaxBlocks() { return i(POOL_MAX, 256); }
    public static double deadLife() { return v(DEAD_LIFE, 0.1); }
    public static double aliveLife() { return Math.max(deadLife(), v(ALIVE_LIFE, 0.3)); }
    public static double greyChance() { return v(GREY_CHANCE, 0.25); }
    public static double recoverChance() { return v(RECOVER_CHANCE, 0.25); }
    public static double crumbleChance() { return v(CRUMBLE_CHANCE, 0.08); }
    public static double ashSettleChance() { return v(ASH_SETTLE, 0.05); }
    public static double ashClearChance() { return v(ASH_CLEAR, 0.3); }
    public static double poolChangeChance() { return v(POOL_TICK, 0.2); }
    public static double bloomGrowChance() { return v(BLOOM_GROW, 0.01); }
    public static int bloomSpacing() { return i(BLOOM_SPACING, 3); }
    public static double heartLife() { return v(HEART_LIFE, 1.0); }
    public static double spawnLife() { return v(SPAWN_LIFE, 0.1); }
    public static double grazerFactor() { return v(GRAZER_FACTOR, 1.6); }
    public static int hazeDistance() { return i(HAZE_DISTANCE, 36); }
    public static int ashDistance() { return i(ASH_DISTANCE, 64); }
    public static int hazeClear() { return i(HAZE_CLEAR, 14); }
    public static double hazeMotes() { return v(HAZE_MOTES, 4.0); }
    public static double ashFall() { return v(ASH_FALL, 3.0); }
    public static int particleRange() { return i(PARTICLE_RANGE, 20); }
    public static double soundChance() { return v(SOUND_CHANCE, 0.02); }
    public static int terraceSteps() { return i(TERRACE_STEPS, 4); }
    public static int terraceHeight() { return i(TERRACE_HEIGHT, 2); }
    public static int terracePools() { return i(TERRACE_POOLS, 2); }
    public static boolean rookery() {
        try {
            return ROOKERY == null || ROOKERY.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }
    public static int rookerySpacing() { return i(ROOKERY_SPACING, 4); }
    public static int rookeryMinHollow() { return i(ROOKERY_MIN_HOLLOW, 2); }
    public static int rookeryHeightMin() { return Math.min(i(ROOKERY_MIN_H, 18), i(ROOKERY_MAX_H, 24)); }
    public static int rookeryHeightMax() { return Math.max(i(ROOKERY_MIN_H, 18), i(ROOKERY_MAX_H, 24)); }
    public static int rookeryLedgesMin() { return Math.min(i(LEDGES_MIN, 3), i(LEDGES_MAX, 5)); }
    public static int rookeryLedgesMax() { return Math.max(i(LEDGES_MIN, 3), i(LEDGES_MAX, 5)); }
    public static int rookeryLedgeMin() { return Math.min(i(LEDGE_MIN, 2), i(LEDGE_MAX, 3)); }
    public static int rookeryLedgeMax() { return Math.max(i(LEDGE_MIN, 2), i(LEDGE_MAX, 3)); }
    public static double tearLiftSpeed() { return v(TEAR_LIFT, 0.3); }
    public static int tearLiftColumn() { return i(TEAR_LIFT_COLUMN, 3); }
    public static double willowChance() { return v(WILLOW, 0.75); }
    public static double willowStray() { return v(WILLOW_STRAY, 0.2); }
    public static int willowMin() { return Math.min(i(WILLOW_MIN, 5), i(WILLOW_MAX, 7)); }
    public static int willowMax() { return Math.max(i(WILLOW_MIN, 5), i(WILLOW_MAX, 7)); }
    public static double willowVines() { return v(WILLOW_VINES, 0.55); }
    public static double willowBloom() { return v(WILLOW_BLOOM, 0.12); }
    public static int homePondMin() { return i(HOME_MIN, 4); }
    public static double homePondRefillChance() { return v(HOME_REFILL, 0.12); }
    public static double deadPeeledChance() { return v(PEELED_CHANCE, 0.08); }
    public static int deadPeeledCap() { return i(PEELED_CAP, 3); }
    public static int deadPeeledGroup() { return i(PEELED_GROUP, 2); }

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
