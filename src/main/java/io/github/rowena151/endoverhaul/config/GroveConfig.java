package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Chorus Grove's rework numbers (change plan Dec 20, "Biome decisions: Chorus Grove"), in {@link EndOverhaulConfig}'s
 * STARTUP spec under {@code chorusGrove}: the Parasol pith trees and their spacing, the Elder Pith in every pocket, Wyrm
 * Eggs favouring the Elder's crown, a slain dragon's grove turning to Unstable chorus, and Wyrm Clutches (seeded egg
 * nests that keep a patch of a domain alive on their own). Kept in their own class so the big config file only gains a line.
 */
public final class GroveConfig {
    private GroveConfig() {}

    private static ModConfigSpec.BooleanValue CANOPY, ELDER, WITHER, CLUTCH;
    private static ModConfigSpec.IntValue SPACING, JITTER, SLIM_MIN, SLIM_MAX, LIMBS_MIN, LIMBS_MAX, LIMB_MIN, LIMB_MAX, CROWN_MIN, CROWN_MAX, ELDER_SPACING, ELDER_MIN_H, ELDER_MAX_H,
            ELDER_LIMBS, ELDER_LIMB_MIN, ELDER_LIMB_MAX, ELDER_CROWN_MIN, ELDER_CROWN_MAX, ELDER_TOP, ELDER_CLEAR, WITHER_INTERVAL, WITHER_TRIES, WITHER_RADIUS,
            WITHER_MAX, CLUTCH_SPACING, CLUTCH_EGGS_MIN, CLUTCH_EGGS_MAX, CLUTCH_RADIUS, CLUTCH_RECHECK, CLUTCH_TRAIL;
    private static ModConfigSpec.DoubleValue CANOPY_DEPTH, GAP, YOUNG, FALLEN, SLIM_SHARE, LEAN, BLOOM, TOP_BLOOM, RIM, VINE, ELDER_DEPTH, ELDER_ISLAND, ELDER_PREFERENCE, WITHER_LIFE,
            CLUTCH_CHANCE, CLUTCH_INNER, CLUTCH_OUTER, CLUTCH_LIFE, CLUTCH_BANK;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Chorus Grove rework (change plan, Dec 20): spaced pith trees under flat crowns, one Elder Pith landmark",
                "per pocket, Wyrm Eggs that favour the Elder's crown, slain groves turning to Unstable chorus, and Wyrm Clutches that keep a",
                "patch of a domain alive on their own. World gen reads the canopy, Elder and clutch placement (new chunks only).").push("chorusGrove");
        CANOPY = b.comment("Whether deep pocket ground grows a pith tree in every cell (off: sparse single trees only).").define("canopy", true);
        CANOPY_DEPTH = b.comment("Blocks into a Grove pocket where that starts (nearer the edge only sparse single trees stand).")
                .defineInRange("canopyMinDepth", 10.0, 0.0, 2048.0);
        SPACING = b.comment("Blocks between pith trees: one tree per square cell this wide.").defineInRange("treeSpacing", 14, 6, 48);
        JITTER = b.comment("Farthest a tree stands from its cell's middle, blocks each way.").defineInRange("treeJitter", 3, 0, 16);
        GAP = b.comment("Share of tree cells left open.").defineInRange("treeGapShare", 0.12, 0.0, 1.0);
        YOUNG = b.comment("Young pith trees tried per chunk of grove, on average (more round a fallen one).").defineInRange("youngPerChunk", 1.6, 0.0, 16.0);
        FALLEN = b.comment("Chance a chunk deep in a grove holds an old pith tree that has come down, its geode open, where the ground is level and clear.")
                .defineInRange("fallenChance", 0.35, 0.0, 1.0);
        SLIM_SHARE = b.comment("Share of pith trees grown slim (the rest are great trees, round an amethyst geode).").defineInRange("slimShare", 0.65, 0.0, 1.0);
        SLIM_MIN = b.comment("Shortest trunk of a slim pith tree, blocks (its crowns stand about 7 higher).").defineInRange("slimTrunkMin", 10, 5, 30);
        SLIM_MAX = b.comment("Tallest trunk of a slim pith tree, blocks.").defineInRange("slimTrunkMax", 14, 5, 30);
        LEAN = b.comment("How far a slim trunk leans over by its top, blocks.").defineInRange("slimLean", 1.6, 0.0, 2.0);
        LIMBS_MIN = b.comment("Fewest limbs a pith tree spreads, each with a crown of its own.").defineInRange("limbsMin", 2, 1, 5);
        LIMBS_MAX = b.comment("Most limbs a pith tree spreads.").defineInRange("limbsMax", 3, 1, 5);
        LIMB_MIN = b.comment("Shortest reach of a pith tree's limb, blocks.").defineInRange("limbReachMin", 3, 2, 6);
        LIMB_MAX = b.comment("Longest reach of a pith tree's limb, blocks.").defineInRange("limbReachMax", 5, 2, 6);
        CROWN_MIN = b.comment("Smallest radius of a pith tree's crowns, blocks.").defineInRange("crownRadiusMin", 3, 1, 5);
        CROWN_MAX = b.comment("Largest radius of a pith tree's crowns, blocks.").defineInRange("crownRadiusMax", 4, 1, 5);
        BLOOM = b.comment("Share of a crown's lower fronds in bloom.").defineInRange("crownBloomShare", 0.1, 0.0, 1.0);
        TOP_BLOOM = b.comment("Share of a crown's top fronds in bloom.").defineInRange("crownTopBloomShare", 0.3, 0.0, 1.0);
        RIM = b.comment("Share of a crown's rim that hangs a frond lower.").defineInRange("crownRimShare", 0.42, 0.0, 1.0);
        VINE = b.comment("Chance a hanging rim frond trails a Driftvine.").defineInRange("crownVineChance", 0.3, 0.0, 1.0);
        ELDER = b.comment("Whether each Grove pocket grows an Elder Pith: a giant pith tree over the rest, its geode hollow always there.").define("elderPith", true);
        ELDER_SPACING = b.comment("An Elder stands in a chunk whose pocket depth is the deepest of every chunk this many chunks round it (one per pocket).")
                .defineInRange("elderSpacingChunks", 4, 1, 16);
        ELDER_DEPTH = b.comment("Least pocket depth (blocks) for an Elder: pockets shallower than this get none.").defineInRange("elderMinDepth", 20.0, 0.0, 2048.0);
        ELDER_ISLAND = b.comment("Least island height (the island maths, blocks) under a chunk's middle for it to hold its pocket's Elder: a pocket over",
                "the sea grows its Elder on the pocket's deepest land, not over the void.").defineInRange("elderMinIsland", 8.0, -100.0, 256.0);
        ELDER_MIN_H = b.comment("Shortest Elder Pith, ground to its topmost Pith, blocks.").defineInRange("elderTreeHeightMin", 30, 20, 60);
        ELDER_MAX_H = b.comment("Tallest Elder Pith, blocks.").defineInRange("elderTreeHeightMax", 33, 20, 60);
        ELDER_LIMBS = b.comment("Limbs an Elder spreads under its top crown, each with a crown of its own.").defineInRange("elderLimbs", 5, 0, 8);
        ELDER_LIMB_MIN = b.comment("Shortest reach of an Elder's limb, blocks.").defineInRange("elderLimbReachMin", 5, 2, 9);
        ELDER_LIMB_MAX = b.comment("Longest reach of an Elder's limb, blocks.").defineInRange("elderLimbReachMax", 8, 2, 9);
        ELDER_CROWN_MIN = b.comment("Smallest radius of the crowns on an Elder's limbs, blocks.").defineInRange("elderCrownRadiusMin", 4, 1, 6);
        ELDER_CROWN_MAX = b.comment("Largest radius of the crowns on an Elder's limbs, blocks.").defineInRange("elderCrownRadiusMax", 5, 1, 6);
        ELDER_TOP = b.comment("Radius of an Elder's top crown, blocks.").defineInRange("elderTopRadius", 6, 1, 9);
        ELDER_CLEAR = b.comment("Blocks round an Elder's trunk kept free of other pith trees.").defineInRange("elderClearing", 15, 0, 24);
        ELDER_PREFERENCE = b.comment("How strongly a nesting Wyrm favours an Elder's crown: it counts as this many times nearer than a plain tree's.")
                .defineInRange("elderEggPreference", 4.0, 1.0, 100.0);
        WITHER = b.comment("Whether a slain dragon's Grove turns to Unstable chorus while players are about (a Wyrm Clutch's life keeps its patch).")
                .define("witherOnKill", true);
        WITHER_LIFE = b.comment("Live life below which Grove chorus turns Unstable.").defineInRange("witherLife", 0.1, 0.0, 1.0);
        WITHER_INTERVAL = b.comment("Ticks between withering passes.").defineInRange("witherInterval", 20, 1, 72000);
        WITHER_TRIES = b.comment("Columns tried round each player in the End per pass.").defineInRange("witherTries", 6, 0, 256);
        WITHER_RADIUS = b.comment("Farthest a tried column lies from the player, blocks.").defineInRange("witherRadius", 64, 1, 256);
        WITHER_MAX = b.comment("Most chorus blocks one withering turns at once (a whole plant, up to this).").defineInRange("witherMaxBlocks", 1024, 1, 4096);
        CLUTCH = b.comment("Whether Wyrm Clutches generate: a nest of brood Wyrm Eggs that gives life round it while its eggs lie there.").define("clutches", true);
        CLUTCH_SPACING = b.comment("Clutch grid, End blocks: at most one clutch per cell this wide.").defineInRange("clutchSpacing", 320, 64, 8192);
        CLUTCH_CHANCE = b.comment("Chance a grid cell holds a clutch (where it falls in a domain's rim band).").defineInRange("clutchChance", 0.8, 0.0, 1.0);
        CLUTCH_INNER = b.comment("Clutches lie at least this far from a domain's centre, as a share of its radius (the dragon covers the core).")
                .defineInRange("clutchInner", 0.45, 0.0, 4.0);
        CLUTCH_OUTER = b.comment("Clutches lie at most this far from a domain's centre, as a share of its radius (a little past the edge is allowed).")
                .defineInRange("clutchOuter", 1.2, 0.0, 4.0);
        CLUTCH_EGGS_MIN = b.comment("Fewest brood eggs in a clutch.").defineInRange("clutchEggsMin", 3, 1, 9);
        CLUTCH_EGGS_MAX = b.comment("Most brood eggs in a clutch.").defineInRange("clutchEggsMax", 5, 1, 9);
        CLUTCH_TRAIL = b.comment("How far the trail a brood Wyrm left runs from the coil she wore round her clutch, blocks. 0: no trail.").defineInRange("clutchTrail", 13, 0, 13);
        CLUTCH_BANK = b.comment("How much of the bank she shouldered up round that coil still stands.").defineInRange("clutchBank", 0.75, 0.0, 1.0);
        CLUTCH_LIFE = b.comment("Life a clutch gives round it while at least one brood egg lies in it (the dragons' life counts where it is more).")
                .defineInRange("clutchLife", 0.5, 0.0, 1.0);
        CLUTCH_RADIUS = b.comment("Blocks round a clutch its life reaches (fixed, no creeping).").defineInRange("clutchRadius", 40, 1, 256);
        CLUTCH_RECHECK = b.comment("Ticks a clutch's egg count is trusted before it is looked at again (taking an egg rechecks at once).")
                .defineInRange("clutchRecheckTicks", 600, 1, 72000);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean canopy() { return get(CANOPY, true); }
    public static double canopyMinDepth() { return get(CANOPY_DEPTH, 10.0); }
    public static int treeSpacing() { return get(SPACING, 14); }
    public static int treeJitter() { return get(JITTER, 3); }
    public static double treeGapShare() { return get(GAP, 0.12); }
    public static double youngPerChunk() { return get(YOUNG, 1.6); }
    public static double fallenChance() { return get(FALLEN, 0.35); }
    public static double slimShare() { return get(SLIM_SHARE, 0.65); }
    public static int slimTrunkMin() { return Math.min(get(SLIM_MIN, 10), get(SLIM_MAX, 14)); }
    public static int slimTrunkMax() { return Math.max(get(SLIM_MIN, 10), get(SLIM_MAX, 14)); }
    public static double slimLean() { return get(LEAN, 1.6); }
    public static int limbsMin() { return Math.min(get(LIMBS_MIN, 2), get(LIMBS_MAX, 3)); }
    public static int limbsMax() { return Math.max(get(LIMBS_MIN, 2), get(LIMBS_MAX, 3)); }
    public static int limbReachMin() { return Math.min(get(LIMB_MIN, 3), get(LIMB_MAX, 5)); }
    public static int limbReachMax() { return Math.max(get(LIMB_MIN, 3), get(LIMB_MAX, 5)); }
    public static int crownRadiusMin() { return Math.min(get(CROWN_MIN, 3), get(CROWN_MAX, 4)); }
    public static int crownRadiusMax() { return Math.max(get(CROWN_MIN, 3), get(CROWN_MAX, 4)); }
    public static double crownBloom() { return get(BLOOM, 0.1); }
    public static double crownTopBloom() { return get(TOP_BLOOM, 0.3); }
    public static double crownRim() { return get(RIM, 0.42); }
    public static double crownVine() { return get(VINE, 0.3); }
    public static boolean elder() { return get(ELDER, true); }
    public static int elderSpacing() { return get(ELDER_SPACING, 4); }
    public static double elderMinDepth() { return get(ELDER_DEPTH, 20.0); }
    public static double elderMinIsland() { return get(ELDER_ISLAND, 8.0); }
    public static int elderHeightMin() { return Math.min(get(ELDER_MIN_H, 30), get(ELDER_MAX_H, 33)); }
    public static int elderHeightMax() { return Math.max(get(ELDER_MIN_H, 30), get(ELDER_MAX_H, 33)); }
    public static int elderLimbs() { return get(ELDER_LIMBS, 5); }
    public static int elderLimbReachMin() { return Math.min(get(ELDER_LIMB_MIN, 5), get(ELDER_LIMB_MAX, 8)); }
    public static int elderLimbReachMax() { return Math.max(get(ELDER_LIMB_MIN, 5), get(ELDER_LIMB_MAX, 8)); }
    public static int elderCrownRadiusMin() { return Math.min(get(ELDER_CROWN_MIN, 4), get(ELDER_CROWN_MAX, 5)); }
    public static int elderCrownRadiusMax() { return Math.max(get(ELDER_CROWN_MIN, 4), get(ELDER_CROWN_MAX, 5)); }
    public static int elderTopRadius() { return get(ELDER_TOP, 6); }
    public static int elderClearing() { return get(ELDER_CLEAR, 15); }
    public static double elderEggPreference() { return get(ELDER_PREFERENCE, 4.0); }
    public static boolean wither() { return get(WITHER, true); }
    public static double witherLife() { return get(WITHER_LIFE, 0.1); }
    public static int witherInterval() { return get(WITHER_INTERVAL, 20); }
    public static int witherTries() { return get(WITHER_TRIES, 6); }
    public static int witherRadius() { return get(WITHER_RADIUS, 64); }
    public static int witherMaxBlocks() { return get(WITHER_MAX, 1024); }
    public static boolean clutches() { return get(CLUTCH, true); }

    /** The clutch placement for {@link io.github.rowena151.endoverhaul.lattice.ClutchSites}. */
    public static io.github.rowena151.endoverhaul.lattice.ClutchSites.Settings clutchSites() {
        return new io.github.rowena151.endoverhaul.lattice.ClutchSites.Settings(clutches(), get(CLUTCH_SPACING, 320), get(CLUTCH_CHANCE, 0.8),
                get(CLUTCH_INNER, 0.45), get(CLUTCH_OUTER, 1.2));
    }

    public static int clutchEggsMin() { return Math.min(get(CLUTCH_EGGS_MIN, 3), get(CLUTCH_EGGS_MAX, 5)); }
    public static int clutchEggsMax() { return Math.max(get(CLUTCH_EGGS_MIN, 3), get(CLUTCH_EGGS_MAX, 5)); }
    public static int clutchTrail() { return get(CLUTCH_TRAIL, 13); }
    public static double clutchBank() { return get(CLUTCH_BANK, 0.75); }
    public static double clutchLife() { return get(CLUTCH_LIFE, 0.5); }
    public static int clutchRadius() { return get(CLUTCH_RADIUS, 40); }
    public static int clutchRecheckTicks() { return get(CLUTCH_RECHECK, 600); }
}
