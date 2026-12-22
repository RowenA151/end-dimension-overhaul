package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * {@code /endoverhaul locate} (admin): how far its near and far searches reach for each kind of thing, and how much of a
 * server tick a search may take. In {@link EndOverhaulConfig}'s STARTUP spec under {@code locateCommand}; kept in its own
 * class so the big config file only gains a line.
 */
public final class LocateConfig {
    private LocateConfig() {}

    private static ModConfigSpec.IntValue STRUCT_NEAR, STRUCT_FAR, STRUCT_CHECKS, OVERVIEW_CHECKS, STRUCT_RINGS;
    private static ModConfigSpec.IntValue BIOME_NEAR, BIOME_FAR, BIOME_STEP_NEAR, BIOME_STEP_FAR, BIOME_STEP_Y;
    private static ModConfigSpec.IntValue POI_NEAR, POI_FAR, BLOCK_NEAR, BLOCK_FAR, ENTITY_NEAR, ENTITY_FAR, DOMAIN_NEAR, DOMAIN_FAR, DOORWAY;
    private static ModConfigSpec.IntValue BIOME_THREADS, MAX_COUNT, UNKNOWN_REACH, SLOW_FALL_S, FLOAT_Y;
    private static ModConfigSpec.IntValue TICK_MS, TIMEOUT_S, PROGRESS_S, DEFAULT_COUNT, BLOCK_HITS, GROUND_RADIUS, STAND_REACH;
    private static ModConfigSpec.IntValue LAND_RADIUS, LAND_STEP, LAND_INSIDE, LAND_TRIES, LAND_SETTLE, LAND_BESIDE, LAND_DROP;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("/endoverhaul locate: finds structures, biomes, points of interest, blocks, mobs and dragon domains. Every kind has a",
                "near search (the default) and a far one ('near' / 'far' after the target, or a number of blocks). Distances are in blocks",
                "of the dimension searched. Big searches run a slice per server tick, so they never stall the server.").push("locateCommand");
        STRUCT_NEAR = b.comment("How far a near structure search looks.").defineInRange("structureNear", 3000, 16, 1_000_000);
        STRUCT_FAR = b.comment("How far a far structure search looks.").defineInRange("structureFar", 30000, 16, 1_000_000);
        STRUCT_CHECKS = b.comment("Most possible structure spots one structure's search tests (each may need biome and terrain work).")
                .defineInRange("structureChecks", 30000, 100, 10_000_000);
        OVERVIEW_CHECKS = b.comment("Most spots each structure gets when listing the nearest of every structure (or of a tag); a structure",
                "that runs out is listed as not searched to the end, never as not there.").defineInRange("overviewChecks", 4000, 100, 10_000_000);
        UNKNOWN_REACH = b.comment("Farthest a structure with an unusual placement (one that is not a random spread or rings, such as the",
                "Eyrie's pillars) is searched for: such a search walks every chunk out to here.").defineInRange("unusualPlacementReach", 4096, 16, 100_000);
        STRUCT_RINGS = b.comment("Most rings of placement cells a structure search walks out (vanilla /locate walks 100).")
                .defineInRange("structureMaxRings", 200, 1, 10_000);
        BIOME_NEAR = b.comment("How far a near biome search looks.").defineInRange("biomeNear", 3000, 16, 1_000_000);
        BIOME_FAR = b.comment("How far a far biome search looks.").defineInRange("biomeFar", 25000, 16, 1_000_000);
        BIOME_STEP_NEAR = b.comment("Blocks between the columns a near biome search samples.").defineInRange("biomeStepNear", 32, 4, 1024);
        BIOME_STEP_FAR = b.comment("Blocks between the columns a far biome search samples (coarser, so it covers more).").defineInRange("biomeStepFar", 64, 4, 1024);
        BIOME_THREADS = b.comment("Threads a biome search samples on (its own pool, so world generation's workers are left alone).")
                .defineInRange("biomeThreads", 2, 1, 64);
        BIOME_STEP_Y = b.comment("Blocks between the heights sampled in each column (cave and deep biomes are found this way).")
                .defineInRange("biomeStepY", 32, 4, 512);
        POI_NEAR = b.comment("How far a near point-of-interest search looks (only chunks already generated hold any).").defineInRange("poiNear", 128, 16, 100_000);
        POI_FAR = b.comment("How far a far point-of-interest search looks. Every chunk in reach has its stored points read (a disk read for",
                "unloaded ones, kept in memory until restart for chunks never generated), so keep it modest.").defineInRange("poiFar", 512, 16, 100_000);
        BLOCK_NEAR = b.comment("How far a near block search looks (loaded chunks only).").defineInRange("blockNear", 64, 8, 100_000);
        BLOCK_FAR = b.comment("How far a far block search looks (loaded chunks only).").defineInRange("blockFar", 320, 8, 100_000);
        ENTITY_NEAR = b.comment("How far a near mob search looks (loaded mobs only).").defineInRange("entityNear", 256, 8, 1_000_000);
        ENTITY_FAR = b.comment("How far a far mob search looks (loaded mobs only).").defineInRange("entityFar", 100_000, 8, 10_000_000);
        DOMAIN_NEAR = b.comment("How far a near dragon-domain search looks (End blocks).").defineInRange("domainNear", 40000, 100, 10_000_000);
        DOMAIN_FAR = b.comment("How far a far dragon-domain search looks (End blocks).").defineInRange("domainFar", 200000, 100, 10_000_000);
        DOORWAY = b.comment("How far the search for stray doorways looks (End blocks; worked out from the seed, no chunk is loaded).").defineInRange("doorwayRange", 12000, 256, 60_000);
        TICK_MS = b.comment("Milliseconds of each server tick that running searches may use between them.").defineInRange("tickBudgetMs", 15, 1, 1000);
        TIMEOUT_S = b.comment("Seconds after which a search stops and reports what it found so far.").defineInRange("timeoutSeconds", 120, 5, 3600);
        PROGRESS_S = b.comment("Seconds between progress notes on the action bar while a search runs.").defineInRange("progressSeconds", 2, 1, 60);
        MAX_COUNT = b.comment("Most results one search may be asked to list.").defineInRange("maxCount", 50, 1, 1000);
        DEFAULT_COUNT = b.comment("How many results a search for one thing lists when no count is given.").defineInRange("defaultCount", 5, 1, 20);
        BLOCK_HITS = b.comment("Most matching blocks a block search keeps per chunk section before moving on.").defineInRange("blockHitsPerSection", 64, 1, 4096);
        GROUND_RADIUS = b.comment("How far the [Teleport] button looks round a spot for safe ground.").defineInRange("groundRadius", 32, 0, 256);
        SLOW_FALL_S = b.comment("Seconds of Slow Falling given when the [Teleport] button finds no ground and drops you in the air.")
                .defineInRange("slowFallSeconds", 30, 0, 3600);
        FLOAT_Y = b.comment("Height the [Teleport] button puts you at in the Overworld when it finds no ground (never under sea level).")
                .defineInRange("noGroundY", 100, -64, 320);
        STAND_REACH = b.comment("How far up and down the [Teleport] button looks for room to stand at an underground find.")
                .defineInRange("standReach", 24, 0, 256);
        LAND_RADIUS = b.comment("How far from a found biome's spot the [Teleport] button looks for ground inside that biome.")
                .defineInRange("landingRadius", 1024, 16, 8192);
        LAND_STEP = b.comment("Blocks between the columns it looks at close by (twice and four times that farther out).").defineInRange("landingStep", 8, 2, 64);
        LAND_INSIDE = b.comment("Blocks from the biome's edge that count as well inside it: it lands you this deep where the biome is big enough.")
                .defineInRange("landingInside", 48, 4, 256);
        LAND_TRIES = b.comment("Most planned spots it generates and looks at before taking the best of them.").defineInRange("landingTries", 6, 1, 64);
        LAND_SETTLE = b.comment("Blocks round a planned spot in which it picks the most level ground.").defineInRange("landingSettle", 6, 0, 16);
        LAND_BESIDE = b.comment("Farthest from a structure it lands you when it stands in the open.").defineInRange("landingBeside", 16, 3, 16);
        LAND_DROP = b.comment("A fall this deep a step or two away gives you Slow Falling as you land.").defineInRange("landingDrop", 12, 4, 256);
        b.pop();
    }

    private static int get(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int doorwayRange() { return get(DOORWAY, 12000); }
    public static int structureNear() { return get(STRUCT_NEAR, 3000); }
    public static int structureFar() { return get(STRUCT_FAR, 30000); }
    public static int structureChecks() { return get(STRUCT_CHECKS, 30000); }
    public static int overviewChecks() { return get(OVERVIEW_CHECKS, 4000); }
    public static int unusualPlacementReach() { return get(UNKNOWN_REACH, 4096); }
    public static int biomeThreads() { return get(BIOME_THREADS, 2); }
    public static int maxCount() { return get(MAX_COUNT, 50); }
    public static int slowFallSeconds() { return get(SLOW_FALL_S, 30); }
    public static int noGroundY() { return get(FLOAT_Y, 100); }
    public static int structureMaxRings() { return get(STRUCT_RINGS, 200); }
    public static int biomeNear() { return get(BIOME_NEAR, 3000); }
    public static int biomeFar() { return get(BIOME_FAR, 25000); }
    public static int biomeStepNear() { return get(BIOME_STEP_NEAR, 32); }
    public static int biomeStepFar() { return get(BIOME_STEP_FAR, 64); }
    public static int biomeStepY() { return get(BIOME_STEP_Y, 32); }
    public static int poiNear() { return get(POI_NEAR, 128); }
    public static int poiFar() { return get(POI_FAR, 512); }
    public static int blockNear() { return get(BLOCK_NEAR, 64); }
    public static int blockFar() { return get(BLOCK_FAR, 320); }
    public static int entityNear() { return get(ENTITY_NEAR, 256); }
    public static int entityFar() { return get(ENTITY_FAR, 100_000); }
    public static int domainNear() { return get(DOMAIN_NEAR, 40000); }
    public static int domainFar() { return get(DOMAIN_FAR, 200000); }
    public static int tickBudgetMs() { return get(TICK_MS, 15); }
    public static int timeoutSeconds() { return get(TIMEOUT_S, 120); }
    public static int progressSeconds() { return get(PROGRESS_S, 2); }
    public static int defaultCount() { return get(DEFAULT_COUNT, 5); }
    public static int blockHitsPerSection() { return get(BLOCK_HITS, 64); }
    public static int groundRadius() { return get(GROUND_RADIUS, 32); }
    public static int landingRadius() { return get(LAND_RADIUS, 1024); }
    public static int landingStep() { return get(LAND_STEP, 8); }
    public static int landingInside() { return get(LAND_INSIDE, 48); }
    public static int landingTries() { return get(LAND_TRIES, 6); }
    public static int landingSettle() { return get(LAND_SETTLE, 6); }
    public static int landingBeside() { return get(LAND_BESIDE, 16); }
    public static int landingDrop() { return get(LAND_DROP, 12); }
    public static int standReach() { return get(STAND_REACH, 24); }
}
