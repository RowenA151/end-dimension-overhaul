package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Void Kelp Forest's Bell and deep tendrils (Dec 21). In {@link EndOverhaulConfig}'s STARTUP spec under
 * {@code kelpBell} (world gen reads it); kept in its own class so the big config file only gains a line.
 */
public final class KelpBellConfig {
    private KelpBellConfig() {}

    private static ModConfigSpec.DoubleValue MIN_H;
    private static ModConfigSpec.IntValue CELL, MIN_R, LEN_MIN, LEN_MAX, INNER_MIN, INNER_MAX, DEEP_MIN, DEEP_MAX, CROWN_MIN, CROWN_MAX, FRINGE_MIN, FRINGE_MAX, FRINGE_DROP, FRINGE_SKIRT, STRAY_STRANDS, STRAY_MIN, STRAY_MAX, GROVE_SCALE, TOWER_MIN, TOWER_MAX;
    private static ModConfigSpec.DoubleValue RING_IN, RING_OUT, SHARE, INNER_SHARE, POD, PULL, DEEP_COVER, DEEP_CHANCE, CROWNS, FRINGE, MAT, STRAY, GROVES, TOWERS, CLEARING, RUNNERS, YOUNG;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The Void Kelp Forest's Bell (Dec 21): on the biggest island of each square, a hollow ring of long tendrils hangs from",
                "the underside, every one a ladder to the top; the forest's Drifters gather in the hollow. And deep tendrils: in the",
                "deepest Kelp patches a few tendrils run on down toward the deep layer. The forest is always alive (no quiet look).").push("kelpBell");
        CELL = b.comment("One Bell at most per square of this many blocks.").defineInRange("cell", 256, 64, 4096);
        MIN_R = b.comment("Least radius of an island that carries a Bell.").defineInRange("minRadius", 16, 4, 128);
        MIN_H = b.comment("Island height value a Bell's middle is looked for from (80: a whole plateau; dells and the rolling ground take some off it).").defineInRange("minIslandHeight", 52.0, 0.0, 80.0);
        RING_IN = b.comment("Inner edge of the ring, as a share of the island's radius.").defineInRange("ringInner", 0.72, 0.0, 1.0);
        RING_OUT = b.comment("Outer edge of the ring, as a share of the island's radius.").defineInRange("ringOuter", 0.97, 0.0, 1.5);
        SHARE = b.comment("Share of the ring's columns that carry a tendril.").defineInRange("ringShare", 0.32, 0.0, 1.0);
        LEN_MIN = b.comment("Shortest ring tendril.").defineInRange("ringMin", 22, 1, 96);
        LEN_MAX = b.comment("Longest ring tendril.").defineInRange("ringMax", 30, 1, 96);
        INNER_SHARE = b.comment("Share of the columns inside the ring that carry a short tendril (the hollow stays open).").defineInRange("innerShare", 0.1, 0.0, 1.0);
        INNER_MIN = b.comment("Shortest tendril inside the ring.").defineInRange("innerMin", 3, 1, 32);
        INNER_MAX = b.comment("Longest tendril inside the ring.").defineInRange("innerMax", 7, 1, 32);
        POD = b.comment("Chance each Bell tendril block carries Tendril Pods (higher than the forest's podChance).").defineInRange("podChance", 0.10, 0.0, 1.0);
        PULL = b.comment("Chance a Drifter spawn try near a Bell (in the Kelp Forest) is made in the Bell's hollow instead of at random.").defineInRange("drifterPull", 0.5, 0.0, 1.0);
        DEEP_COVER = b.comment("Share of the Kelp Forest in deep-tendril patches (anywhere, Dec 21).").defineInRange("deepCover", 0.2, 0.0, 1.0);
        DEEP_CHANCE = b.comment("Chance a tendril in a deep patch runs long, toward the deep layer.").defineInRange("deepChance", 0.3, 0.0, 1.0);
        DEEP_MIN = b.comment("Shortest deep tendril.").defineInRange("deepMin", 28, 1, 128);
        DEEP_MAX = b.comment("Longest deep tendril.").defineInRange("deepMax", 40, 1, 128);
        CROWNS = b.comment("Kelp Crowns on an island's top (2026-12-22: the forest was bare from above): the average in a chunk of forest. Each is a stalk of",
                "Tendril Mat with a ragged crown, tendrils weeping off it.").defineInRange("crownsPerChunk", 1.3, 0.0, 4.0);
        CROWN_MIN = b.comment("Shortest Kelp Crown, ground to crown.").defineInRange("crownMin", 4, 3, 24);
        CROWN_MAX = b.comment("Tallest Kelp Crown.").defineInRange("crownMax", 9, 3, 24);
        GROVES = b.comment("The forest grows in groves with open ground between them (Dec 23): the groves' share of it.").defineInRange("groveShare", 0.55, 0.0, 1.0);
        GROVE_SCALE = b.comment("Size of a grove and of the clearings, blocks.").defineInRange("groveScale", 56, 8, 512);
        TOWERS = b.comment("Tall kelp in a grove: the average tries in a chunk (one with no clear room is left out). Each is a stalk bent the way the wind blows (openLand.windDegrees), with blades",
                "and a trailing crown, and a tendril to climb it by.").defineInRange("towersPerChunk", 5.0, 0.0, 16.0);
        TOWER_MIN = b.comment("Shortest tall kelp, ground to crown.").defineInRange("towerMin", 12, 10, 48);
        TOWER_MAX = b.comment("Tallest tall kelp.").defineInRange("towerMax", 26, 10, 48);
        CLEARING = b.comment("How many of crownsPerChunk still stand between the groves, as a share.").defineInRange("clearingCrowns", 0.3, 0.0, 1.0);
        RUNNERS = b.comment("Runners tried in a chunk of forest, on average: stems of Tendril Mat that arch over the ground downwind (one with no clear room is left out).").defineInRange("runnersPerChunk", 0.6, 0.0, 8.0);
        YOUNG = b.comment("Clumps of young kelp in a chunk of forest, on average (more in the clearings, fewer in the groves).").defineInRange("youngPerChunk", 0.6, 0.0, 8.0);
        MAT = b.comment("Share of the ground within three blocks of a Crown that is Tendril Mat (plain End Stone stays the ground everywhere else).")
                .defineInRange("crownMat", 0.45, 0.0, 1.0);
        FRINGE = b.comment("Share of an island's rim where kelp grows over the edge and hangs down its side, in runs.").defineInRange("fringeShare", 0.5, 0.0, 1.0);
        FRINGE_MIN = b.comment("Shortest strand over the edge.").defineInRange("fringeMin", 4, 1, 64);
        FRINGE_MAX = b.comment("Longest strand over the edge.").defineInRange("fringeMax", 15, 1, 64);
        FRINGE_DROP = b.comment("Least drop at a rim, blocks, for kelp to hang over it.").defineInRange("fringeDrop", 7, 3, 64);
        FRINGE_SKIRT = b.comment("Blocks of Tendril Mat that hang down over the edge in the middle of a clump, above the strands (0: strands only).").defineInRange("fringeSkirt", 5, 0, 16);
        STRAY = b.comment("Chance a chunk of an ordinary End island (biome tag endoverhaul:stray_tendrils) hangs one small clump of Void Tendrils from its underside (0: none).")
                .defineInRange("strayChance", 0.2, 0.0, 1.0);
        STRAY_STRANDS = b.comment("Most strands in such a clump.").defineInRange("strayStrands", 4, 1, 16);
        STRAY_MIN = b.comment("Shortest of its strands.").defineInRange("strayMin", 3, 1, 32);
        STRAY_MAX = b.comment("Longest of its strands.").defineInRange("strayMax", 11, 1, 32);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double minIslandHeight() { return get(MIN_H, 52.0); }
    public static int cell() { return get(CELL, 256); }
    public static int minRadius() { return get(MIN_R, 16); }
    public static double ringInner() { return get(RING_IN, 0.72); }
    public static double ringOuter() { return Math.max(ringInner(), get(RING_OUT, 0.97)); }
    public static double ringShare() { return get(SHARE, 0.32); }
    public static int ringMin() { return Math.min(get(LEN_MIN, 22), get(LEN_MAX, 30)); }
    public static int ringMax() { return get(LEN_MAX, 30); }
    public static double innerShare() { return get(INNER_SHARE, 0.1); }
    public static int innerMin() { return Math.min(get(INNER_MIN, 3), get(INNER_MAX, 7)); }
    public static int innerMax() { return get(INNER_MAX, 7); }
    public static double podChance() { return get(POD, 0.10); }
    public static double drifterPull() { return get(PULL, 0.5); }
    public static double deepCover() { return get(DEEP_COVER, 0.2); }
    public static double deepChance() { return get(DEEP_CHANCE, 0.3); }
    public static int deepMin() { return Math.min(get(DEEP_MIN, 28), get(DEEP_MAX, 40)); }
    public static double crownsPerChunk() { return get(CROWNS, 1.3); }
    public static int crownMin() { return Math.min(get(CROWN_MIN, 4), get(CROWN_MAX, 9)); }
    public static int crownMax() { return get(CROWN_MAX, 9); }
    public static double groveShare() { return get(GROVES, 0.55); }
    public static int groveScale() { return get(GROVE_SCALE, 56); }
    public static double towersPerChunk() { return get(TOWERS, 5.0); }
    public static int towerMin() { return Math.min(get(TOWER_MIN, 12), get(TOWER_MAX, 26)); }
    public static int towerMax() { return get(TOWER_MAX, 26); }
    public static double clearingCrowns() { return get(CLEARING, 0.3); }
    public static double runnersPerChunk() { return get(RUNNERS, 0.6); }
    public static double youngPerChunk() { return get(YOUNG, 0.6); }
    public static double crownMat() { return get(MAT, 0.45); }
    public static double fringeShare() { return get(FRINGE, 0.5); }
    public static int fringeMin() { return Math.min(get(FRINGE_MIN, 4), get(FRINGE_MAX, 15)); }
    public static int fringeMax() { return get(FRINGE_MAX, 15); }
    public static int fringeSkirt() { return get(FRINGE_SKIRT, 5); }
    public static int fringeDrop() { return get(FRINGE_DROP, 7); }
    public static double strayChance() { return get(STRAY, 0.2); }
    public static int strayStrands() { return get(STRAY_STRANDS, 4); }
    public static int strayMin() { return Math.min(get(STRAY_MIN, 3), get(STRAY_MAX, 11)); }
    public static int strayMax() { return get(STRAY_MAX, 11); }
    public static int deepMax() { return get(DEEP_MAX, 40); }
}
