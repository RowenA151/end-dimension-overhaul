package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Chorus Grove's rework numbers (change plan Dec 20, "Biome decisions: Chorus Grove"), in {@link EndOverhaulConfig}'s
 * STARTUP spec under {@code chorusGrove}: the joined Pith Canopy with leap gaps, the Elder Pith in every pocket, Wyrm
 * Eggs favouring the Elder's crown, a slain dragon's grove turning to Unstable chorus, and Wyrm Clutches (seeded egg
 * nests that keep a patch of a domain alive on their own). Kept in their own class so the big config file only gains a line.
 */
public final class GroveConfig {
    private GroveConfig() {}

    private static ModConfigSpec.BooleanValue CANOPY, ELDER, WITHER, CLUTCH;
    private static ModConfigSpec.IntValue CANOPY_CELL, CANOPY_MIN_H, CANOPY_MAX_H, ELDER_SPACING, ELDER_MIN_H, ELDER_MAX_H, ELDER_ARMS, ELDER_ARM_MIN, ELDER_ARM_MAX,
            ELDER_RISE_MIN, ELDER_RISE_MAX, ELDER_SPREAD, ELDER_CLEAR, WITHER_INTERVAL, WITHER_TRIES, WITHER_RADIUS, WITHER_MAX, CLUTCH_SPACING, CLUTCH_EGGS_MIN,
            CLUTCH_EGGS_MAX, CLUTCH_RADIUS, CLUTCH_RECHECK;
    private static ModConfigSpec.DoubleValue CANOPY_DEPTH, CANOPY_GAP, CANOPY_STALK, ELDER_DEPTH, ELDER_ISLAND, ELDER_PREFERENCE, WITHER_LIFE, CLUTCH_CHANCE, CLUTCH_INNER,
            CLUTCH_OUTER, CLUTCH_LIFE;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Chorus Grove rework (change plan, Dec 20): a joined Pith Canopy with gaps a Vaulter can leap through, one Elder Pith landmark",
                "per pocket, Wyrm Eggs that favour the Elder's crown, slain groves turning to Unstable chorus, and Wyrm Clutches that keep a",
                "patch of a domain alive on their own. World gen reads the canopy, Elder and clutch placement (new chunks only).").push("chorusGrove");
        CANOPY = b.comment("Whether deep pocket ground grows the joined Pith Canopy (off: the old sparse trees only).").define("canopy", true);
        CANOPY_DEPTH = b.comment("Blocks into a Grove pocket where the joined canopy starts (nearer the edge the old sparse trees stand).")
                .defineInRange("canopyMinDepth", 10.0, 0.0, 2048.0);
        CANOPY_CELL = b.comment("Canopy grid cell, blocks: one pith tree per cell, so crowns this far apart touch. Must divide 16.").defineInRange("canopyCell", 8, 4, 16);
        CANOPY_GAP = b.comment("Share of canopy cells left open: the leap gaps a Vaulter jumps through and where light reaches the moss.")
                .defineInRange("canopyGapShare", 0.22, 0.0, 1.0);
        CANOPY_MIN_H = b.comment("Shortest canopy tree (a candelabra, ground to its centre leader's top), blocks.").defineInRange("canopyHeightMin", 12, 10, 40);
        CANOPY_MAX_H = b.comment("Tallest canopy tree, blocks.").defineInRange("canopyHeightMax", 16, 10, 40);
        CANOPY_STALK = b.comment("Share of canopy trees grown as the slim Pith stalk.").defineInRange("canopyStalkShare", 0.25, 0.0, 1.0);
        ELDER = b.comment("Whether each Grove pocket grows an Elder Pith: a giant candelabra over the canopy, its geode hollow always there.").define("elderPith", true);
        ELDER_SPACING = b.comment("An Elder stands in a chunk whose pocket depth is the deepest of every chunk this many chunks round it (one per pocket).")
                .defineInRange("elderSpacingChunks", 4, 1, 16);
        ELDER_DEPTH = b.comment("Least pocket depth (blocks) for an Elder: pockets shallower than this get none.").defineInRange("elderMinDepth", 20.0, 0.0, 2048.0);
        ELDER_ISLAND = b.comment("Least island height (the island maths, blocks) under a chunk's middle for it to hold its pocket's Elder: a pocket over",
                "the sea grows its Elder on the pocket's deepest land, not over the void.").defineInRange("elderMinIsland", 8.0, -100.0, 256.0);
        ELDER_MIN_H = b.comment("Shortest Elder Pith, ground to its centre leader's top, blocks.").defineInRange("elderHeightMin", 26, 16, 60);
        ELDER_MAX_H = b.comment("Tallest Elder Pith, blocks.").defineInRange("elderHeightMax", 30, 16, 60);
        ELDER_ARMS = b.comment("Arms an Elder splits into at the top of its 3x3 trunk (each turns up into a crown).").defineInRange("elderArms", 4, 0, 4);
        ELDER_ARM_MIN = b.comment("Shortest reach of an Elder's arm from the trunk's centre, blocks.").defineInRange("elderArmMin", 4, 2, 6);
        ELDER_ARM_MAX = b.comment("Longest reach of an Elder's arm, blocks.").defineInRange("elderArmMax", 5, 2, 6);
        ELDER_RISE_MIN = b.comment("Least an Elder's arm rises after turning up, blocks.").defineInRange("elderArmRiseMin", 10, 2, 30);
        ELDER_RISE_MAX = b.comment("Most an Elder's arm rises after turning up, blocks.").defineInRange("elderArmRiseMax", 12, 2, 30);
        ELDER_SPREAD = b.comment("How far each Elder crown's chorus branches sideways, blocks.").defineInRange("elderCrownSpread", 3, 0, 4);
        ELDER_CLEAR = b.comment("Blocks round an Elder's trunk kept free of canopy trees.").defineInRange("elderClear", 13, 0, 24);
        ELDER_PREFERENCE = b.comment("How strongly a nesting Wyrm favours an Elder's crown: it counts as this many times nearer than a plain tree's.")
                .defineInRange("elderEggPreference", 4.0, 1.0, 100.0);
        WITHER = b.comment("Whether a slain dragon's Grove turns to Unstable chorus while players are about (a Wyrm Clutch's life keeps its patch).")
                .define("witherOnKill", true);
        WITHER_LIFE = b.comment("Live life below which Grove chorus turns Unstable.").defineInRange("witherLife", 0.1, 0.0, 1.0);
        WITHER_INTERVAL = b.comment("Ticks between withering passes.").defineInRange("witherInterval", 20, 1, 72000);
        WITHER_TRIES = b.comment("Columns tried round each player in the End per pass.").defineInRange("witherTries", 6, 0, 256);
        WITHER_RADIUS = b.comment("Farthest a tried column lies from the player, blocks.").defineInRange("witherRadius", 64, 1, 256);
        WITHER_MAX = b.comment("Most chorus blocks one withering turns at once (a whole plant, up to this).").defineInRange("witherMaxBlocks", 256, 1, 4096);
        CLUTCH = b.comment("Whether Wyrm Clutches generate: a nest of brood Wyrm Eggs that gives life round it while its eggs lie there.").define("clutches", true);
        CLUTCH_SPACING = b.comment("Clutch grid, End blocks: at most one clutch per cell this wide.").defineInRange("clutchSpacing", 320, 64, 8192);
        CLUTCH_CHANCE = b.comment("Chance a grid cell holds a clutch (where it falls in a domain's rim band).").defineInRange("clutchChance", 0.8, 0.0, 1.0);
        CLUTCH_INNER = b.comment("Clutches lie at least this far from a domain's centre, as a share of its radius (the dragon covers the core).")
                .defineInRange("clutchInner", 0.45, 0.0, 4.0);
        CLUTCH_OUTER = b.comment("Clutches lie at most this far from a domain's centre, as a share of its radius (a little past the edge is allowed).")
                .defineInRange("clutchOuter", 1.2, 0.0, 4.0);
        CLUTCH_EGGS_MIN = b.comment("Fewest brood eggs in a clutch.").defineInRange("clutchEggsMin", 3, 1, 9);
        CLUTCH_EGGS_MAX = b.comment("Most brood eggs in a clutch.").defineInRange("clutchEggsMax", 5, 1, 9);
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
    /** The canopy cell, always a divisor of 16 (4, 8 or 16). */
    public static int canopyCell() {
        int c = get(CANOPY_CELL, 8);
        return c >= 16 ? 16 : c >= 8 ? 8 : 4;
    }
    public static double canopyGapShare() { return get(CANOPY_GAP, 0.22); }
    public static int canopyHeightMin() { return Math.min(get(CANOPY_MIN_H, 12), get(CANOPY_MAX_H, 16)); }
    public static int canopyHeightMax() { return Math.max(get(CANOPY_MIN_H, 12), get(CANOPY_MAX_H, 16)); }
    public static double canopyStalkShare() { return get(CANOPY_STALK, 0.25); }
    public static boolean elder() { return get(ELDER, true); }
    public static int elderSpacing() { return get(ELDER_SPACING, 4); }
    public static double elderMinDepth() { return get(ELDER_DEPTH, 20.0); }
    public static double elderMinIsland() { return get(ELDER_ISLAND, 8.0); }
    public static int elderHeightMin() { return Math.min(get(ELDER_MIN_H, 26), get(ELDER_MAX_H, 30)); }
    public static int elderHeightMax() { return Math.max(get(ELDER_MIN_H, 26), get(ELDER_MAX_H, 30)); }
    public static int elderArms() { return get(ELDER_ARMS, 4); }
    public static int elderArmMin() { return Math.min(get(ELDER_ARM_MIN, 4), get(ELDER_ARM_MAX, 5)); }
    public static int elderArmMax() { return Math.max(get(ELDER_ARM_MIN, 4), get(ELDER_ARM_MAX, 5)); }
    public static int elderRiseMin() { return Math.min(get(ELDER_RISE_MIN, 10), get(ELDER_RISE_MAX, 12)); }
    public static int elderRiseMax() { return Math.max(get(ELDER_RISE_MIN, 10), get(ELDER_RISE_MAX, 12)); }
    public static int elderCrownSpread() { return get(ELDER_SPREAD, 3); }
    public static int elderClear() { return get(ELDER_CLEAR, 13); }
    public static double elderEggPreference() { return get(ELDER_PREFERENCE, 4.0); }
    public static boolean wither() { return get(WITHER, true); }
    public static double witherLife() { return get(WITHER_LIFE, 0.1); }
    public static int witherInterval() { return get(WITHER_INTERVAL, 20); }
    public static int witherTries() { return get(WITHER_TRIES, 6); }
    public static int witherRadius() { return get(WITHER_RADIUS, 64); }
    public static int witherMaxBlocks() { return get(WITHER_MAX, 256); }
    public static boolean clutches() { return get(CLUTCH, true); }

    /** The clutch placement for {@link io.github.rowena151.endoverhaul.lattice.ClutchSites}. */
    public static io.github.rowena151.endoverhaul.lattice.ClutchSites.Settings clutchSites() {
        return new io.github.rowena151.endoverhaul.lattice.ClutchSites.Settings(clutches(), get(CLUTCH_SPACING, 320), get(CLUTCH_CHANCE, 0.8),
                get(CLUTCH_INNER, 0.45), get(CLUTCH_OUTER, 1.2));
    }

    public static int clutchEggsMin() { return Math.min(get(CLUTCH_EGGS_MIN, 3), get(CLUTCH_EGGS_MAX, 5)); }
    public static int clutchEggsMax() { return Math.max(get(CLUTCH_EGGS_MIN, 3), get(CLUTCH_EGGS_MAX, 5)); }
    public static double clutchLife() { return get(CLUTCH_LIFE, 0.5); }
    public static int clutchRadius() { return get(CLUTCH_RADIUS, 40); }
    public static int clutchRecheckTicks() { return get(CLUTCH_RECHECK, 600); }
}
