package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Duskcap Forest's rework numbers (change plan Dec 20, "Biome decisions: Duskcap Forest"), in {@link EndOverhaulConfig}'s
 * STARTUP spec under {@code duskcapForest}: bouncy caps, one Elder Duskcap per patch, dense staggered groves and the
 * Spore Puff. Kept in their own class so the big config file only gains a line.
 */
public final class DuskcapConfig {
    private DuskcapConfig() {}

    private static ModConfigSpec.BooleanValue BOUNCE, ELDER;
    private static ModConfigSpec.IntValue ELDER_SPACING, ELDER_MIN_H, ELDER_MAX_H, ELDER_CAP, ELDER_BRACKETS, BRACKET_MIN, BRACKET_MAX, GROVE_GIANTS, GROVE_SPACING,
            GROVE_MIN_H, GROVE_MAX_H, PUFFS_MIN, PUFFS_MAX, PUFF_LIFT_AMP, PUFF_LIFT_TICKS, PUFF_FALL_TICKS, PUFF_REGROW, PUFF_GEL;
    private static ModConfigSpec.DoubleValue BOUNCE_FACTOR, DIM_FACTOR, DIM_DAMAGE, GLIDE_LIFT, GLIDE_MIN, GLIDE_BACK, BOUNCE_MIN, ELDER_DEPTH, ELDER_LAND, GROVE_DEPTH, GROVE_CHANCE, PUFF_REACH;

    private static ModConfigSpec.IntValue GIANT_BRACKETS, CLUSTER, SPROUT_PATCHES, SPROUT_PATCH, SPROUT_MIN_H, SPROUT_MAX_H;
    private static ModConfigSpec.DoubleValue FALLEN, FAIRY_RING, BELL, CUP, VEIL, RING, RING_GROWN, SPROUT_GROW;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Duskcap Forest rework (change plan, Dec 20): caps bounce, one Elder Duskcap per patch, dense staggered groves you",
                "bounce through cap to cap, and Spore Puffs that lift you. World gen reads the Elder, grove and puff numbers (new chunks only).")
                .push("duskcapForest");
        BOUNCE = b.comment("Whether a Duskcap cap bounces what falls on it: a lit cap high, with no fall damage; a dim one lower (crouch to land).")
                .define("capBounce", true);
        BOUNCE_FACTOR = b.comment("Share of the falling speed a lit cap gives back upward (slime blocks give 1.0).").defineInRange("capBounceFactor", 0.85, 0.0, 1.0);
        DIM_FACTOR = b.comment("The same for a dim cap, in a forest with no living dragon (0: a dim cap is a plain block).").defineInRange("dimCapBounceFactor", 0.55, 0.0, 1.0);
        DIM_DAMAGE = b.comment("Share of the fall damage a dim cap that bounces still lets through (a lit cap lets none).").defineInRange("dimCapFallDamage", 0.5, 0.0, 1.0);
        GLIDE_LIFT = b.comment("Gliding into a cap on an Elytra throws you up, still gliding: by at least this share of your whole speed, times the cap's bounce factor.")
                .defineInRange("glideBounceLift", 0.8, 0.0, 1.0);
        GLIDE_MIN = b.comment("Least upward speed (blocks a tick, times the cap's bounce factor) a glider is thrown with.").defineInRange("glideBounceMin", 0.9, 0.0, 2.0);
        GLIDE_BACK = b.comment("Share of a glider's way it is turned back with off a wall of cap; over a cap's low steps it skips on instead.").defineInRange("glideBounceBack", 0.5, 0.0, 1.0);
        BOUNCE_MIN = b.comment("Least falling speed (blocks a tick) a cap bounces back; slower landings just land.").defineInRange("capBounceMinSpeed", 0.2, 0.0, 4.0);
        ELDER = b.comment("Whether each Duskcap patch grows an Elder Duskcap: a giant with a radius-10 cap, bracket caps up its stem and an urn on top.")
                .define("elder", true);
        ELDER_SPACING = b.comment("An Elder stands in a chunk whose patch depth is the deepest of every chunk this many chunks round it (one per patch).")
                .defineInRange("elderSpacingChunks", 4, 1, 16);
        ELDER_DEPTH = b.comment("Least patch depth for an Elder, in patch-rank units (mushroom.edgeRamp 0.025 is about 30 blocks): patches shallower get none.")
                .defineInRange("elderMinDepth", 0.015, 0.0, 1.0);
        ELDER_LAND = b.comment("Least island height value (vanilla's units: positive is land, 80 a full plateau) under a chunk's middle for it to hold the",
                "Elder: a chunk over the void or a thin rim doesn't, so the deepest chunk with land takes it.").defineInRange("elderMinLand", 20.0, 0.0, 128.0);
        ELDER_MIN_H = b.comment("Shortest Elder Duskcap stem, ground to the cap's underside, blocks.").defineInRange("elderHeightMin", 26, 16, 40);
        ELDER_MAX_H = b.comment("Tallest Elder Duskcap stem, blocks.").defineInRange("elderHeightMax", 30, 16, 40);
        ELDER_CAP = b.comment("Radius of an Elder's cap, blocks.").defineInRange("elderCapRadius", 10, 5, 12);
        ELDER_BRACKETS = b.comment("Bracket caps up an Elder's stem (lit, they are the bounce steps up to its cap).").defineInRange("elderBrackets", 2, 0, 4);
        BRACKET_MIN = b.comment("Smallest bracket cap radius, blocks.").defineInRange("bracketRadiusMin", 3, 2, 5);
        BRACKET_MAX = b.comment("Largest bracket cap radius, blocks.").defineInRange("bracketRadiusMax", 4, 2, 5);
        GROVE_DEPTH = b.comment("Patch depth where the dense groves start, in patch-rank units (0.005 is about 6 blocks in; nearer the edge the old scattered giants stand).")
                .defineInRange("groveMinDepth", 0.005, 0.0, 1.0);
        GROVE_GIANTS = b.comment("Extra giants tried per grove chunk (over the old single roll).").defineInRange("groveGiants", 2, 0, 6);
        GROVE_CHANCE = b.comment("Chance each extra grove giant grows.").defineInRange("groveGiantChance", 0.6, 0.0, 1.0);
        GROVE_SPACING = b.comment("Least distance between two giants' feet in one chunk, blocks.").defineInRange("groveSpacing", 7, 2, 16);
        GROVE_MIN_H = b.comment("Shortest grove giant, blocks: grove heights are staggered so caps make steps.").defineInRange("groveHeightMin", 10, 6, 30);
        GROVE_MAX_H = b.comment("Tallest grove giant, blocks.").defineInRange("groveHeightMax", 22, 6, 30);
        GIANT_BRACKETS = b.comment("Most small bracket caps up a tall giant's stem (2026-12-22; steps to climb, lit like the cap).").defineInRange("giantBrackets", 2, 0, 4);
        VEIL = b.comment("Chance a tall giant wears a veil: a pale ring round its stem under the cap.").defineInRange("giantVeilChance", 0.6, 0.0, 1.0);
        BELL = b.comment("Share of the wild giants whose cap hangs down as a bell.").defineInRange("bellShare", 0.25, 0.0, 1.0);
        CUP = b.comment("Share of the wild giants whose cap has turned up into a cup.").defineInRange("cupShare", 0.2, 0.0, 1.0);
        FALLEN = b.comment("Chance a chunk inside the groves holds a fallen giant instead of standing ones, its hollow stem open to walk through (level ground only).").defineInRange("fallenChance", 0.14, 0.0, 1.0);
        FAIRY_RING = b.comment("The same for a fairy ring of Duskcap Sprouts round a few Spore Puffs.").defineInRange("fairyRingChance", 0.14, 0.0, 1.0);
        CLUSTER = b.comment("Most young Duskcaps, waist high, round a giant's foot.").defineInRange("giantCluster", 2, 0, 16);
        RING = b.comment("How closed the ring of Duskcap Sprouts round a giant's foot is (0: none, 1: no gap).").defineInRange("sproutRing", 0.7, 0.0, 1.0);
        RING_GROWN = b.comment("The same for a Duskcap grown with Bone Meal (0.15 gives back about the three sprouts it took, now and then more).").defineInRange("sproutRingGrown", 0.15, 0.0, 1.0);
        SPROUT_PATCHES = b.comment("Clumps of Duskcap Sprouts tried on a Duskcap chunk's floor.").defineInRange("sproutPatches", 4, 0, 16);
        SPROUT_PATCH = b.comment("Most sprouts in one clump.").defineInRange("sproutPatchSize", 7, 1, 32);
        SPROUT_GROW = b.comment("Chance a Bone Meal grows a full clump of sprouts into a Duskcap.").defineInRange("sproutGrowChance", 0.4, 0.0, 1.0);
        SPROUT_MIN_H = b.comment("Shortest stalk of a Duskcap grown from sprouts, blocks: with less room it does not grow.").defineInRange("sproutHeightMin", 5, 3, 30);
        SPROUT_MAX_H = b.comment("Tallest stalk of a Duskcap grown from sprouts, blocks.").defineInRange("sproutHeightMax", 13, 3, 30);
        PUFFS_MIN = b.comment("Fewest Spore Puffs tried on a Duskcap chunk's mycelium.").defineInRange("puffsMin", 2, 0, 16);
        PUFFS_MAX = b.comment("Most Spore Puffs tried on a Duskcap chunk's mycelium.").defineInRange("puffsMax", 4, 0, 16);
        PUFF_LIFT_AMP = b.comment("Levitation amplifier a bursting Spore Puff gives (7 with 17 ticks lifts about 9 blocks).").defineInRange("puffLiftAmplifier", 7, 0, 30);
        PUFF_LIFT_TICKS = b.comment("Ticks of Levitation a bursting Spore Puff gives.").defineInRange("puffLiftTicks", 17, 1, 200);
        PUFF_FALL_TICKS = b.comment("Ticks of Slow Falling after the lift.").defineInRange("puffSlowFallTicks", 60, 0, 1200);
        PUFF_REACH = b.comment("Blocks round a bursting puff that it lifts.").defineInRange("puffReach", 1.0, 0.0, 4.0);
        PUFF_REGROW = b.comment("Ticks a burst Spore Puff takes to regrow (in a living domain or a Heart's zone, or on a Breath Gel charge).")
                .defineInRange("puffRegrowTicks", 600, 1, 72000);
        PUFF_GEL = b.comment("Regrowths one Breath Gel gives a Spore Puff anywhere (the home puff).").defineInRange("puffGelCharges", 8, 1, 15);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double sproutRing() { return get(RING, 0.7); }
    public static double sproutRingGrown() { return get(RING_GROWN, 0.15); }
    public static int sproutPatches() { return get(SPROUT_PATCHES, 4); }
    public static int sproutPatchSize() { return get(SPROUT_PATCH, 7); }
    public static double sproutGrowChance() { return get(SPROUT_GROW, 0.4); }
    public static int sproutHeightMin() { return get(SPROUT_MIN_H, 5); }
    public static int sproutHeightMax() { return get(SPROUT_MAX_H, 13); }
    public static boolean capBounce() { return get(BOUNCE, true); }
    public static double capBounceFactor() { return get(BOUNCE_FACTOR, 0.85); }
    public static double dimCapBounceFactor() { return get(DIM_FACTOR, 0.55); }
    public static double dimCapFallDamage() { return get(DIM_DAMAGE, 0.5); }
    public static double glideBounceLift() { return get(GLIDE_LIFT, 0.8); }
    public static double glideBounceMin() { return get(GLIDE_MIN, 0.9); }
    public static double glideBounceBack() { return get(GLIDE_BACK, 0.5); }
    public static double capBounceMinSpeed() { return get(BOUNCE_MIN, 0.2); }
    public static boolean elder() { return get(ELDER, true); }
    public static int elderSpacing() { return get(ELDER_SPACING, 4); }
    public static double elderMinDepth() { return get(ELDER_DEPTH, 0.015); }
    public static double elderMinLand() { return get(ELDER_LAND, 20.0); }
    public static int elderHeightMin() { return Math.min(get(ELDER_MIN_H, 26), get(ELDER_MAX_H, 30)); }
    public static int elderHeightMax() { return Math.max(get(ELDER_MIN_H, 26), get(ELDER_MAX_H, 30)); }
    public static int elderCapRadius() { return get(ELDER_CAP, 10); }
    public static int elderBrackets() { return get(ELDER_BRACKETS, 2); }
    public static int bracketRadiusMin() { return Math.min(get(BRACKET_MIN, 3), get(BRACKET_MAX, 4)); }
    public static int bracketRadiusMax() { return Math.max(get(BRACKET_MIN, 3), get(BRACKET_MAX, 4)); }
    public static double groveMinDepth() { return get(GROVE_DEPTH, 0.005); }
    public static int groveGiants() { return get(GROVE_GIANTS, 2); }
    public static double groveGiantChance() { return get(GROVE_CHANCE, 0.6); }
    public static int groveSpacing() { return get(GROVE_SPACING, 7); }
    public static int groveHeightMin() { return Math.min(get(GROVE_MIN_H, 10), get(GROVE_MAX_H, 22)); }
    public static int groveHeightMax() { return Math.max(get(GROVE_MIN_H, 10), get(GROVE_MAX_H, 22)); }
    public static int giantBrackets() { return get(GIANT_BRACKETS, 2); }
    public static double bellShare() { return get(BELL, 0.25); }
    public static double cupShare() { return get(CUP, 0.2); }
    public static double fallenChance() { return get(FALLEN, 0.14); }
    public static double fairyRingChance() { return get(FAIRY_RING, 0.14); }
    public static double giantVeil() { return get(VEIL, 0.6); }
    public static int giantCluster() { return get(CLUSTER, 2); }
    public static int puffsMin() { return Math.min(get(PUFFS_MIN, 2), get(PUFFS_MAX, 4)); }
    public static int puffsMax() { return Math.max(get(PUFFS_MIN, 2), get(PUFFS_MAX, 4)); }
    public static int puffLiftAmplifier() { return get(PUFF_LIFT_AMP, 7); }
    public static int puffLiftTicks() { return get(PUFF_LIFT_TICKS, 17); }
    public static int puffSlowFallTicks() { return get(PUFF_FALL_TICKS, 60); }
    public static double puffReach() { return get(PUFF_REACH, 1.0); }
    public static int puffRegrowTicks() { return get(PUFF_REGROW, 600); }
    public static int puffGelCharges() { return get(PUFF_GEL, 8); }
}
