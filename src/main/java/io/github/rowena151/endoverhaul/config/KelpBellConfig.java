package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Void Kelp Forest's Bell and deep tendrils (Dec 21). In {@link EndOverhaulConfig}'s STARTUP spec under
 * {@code kelpBell} (world gen reads it); kept in its own class so the big config file only gains a line.
 */
public final class KelpBellConfig {
    private KelpBellConfig() {}

    private static ModConfigSpec.IntValue CELL, MIN_R, LEN_MIN, LEN_MAX, INNER_MIN, INNER_MAX, DEEP_MIN, DEEP_MAX;
    private static ModConfigSpec.DoubleValue RING_IN, RING_OUT, SHARE, INNER_SHARE, POD, PULL, DEEP_PAST, DEEP_COVER, DEEP_CHANCE;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The Void Kelp Forest's Bell (Dec 21): on the biggest island of each square, a hollow ring of long tendrils hangs from",
                "the underside, every one a ladder to the top; the forest's Drifters gather in the hollow. And deep tendrils: in the",
                "deepest Kelp patches a few tendrils run on down toward the deep layer. The forest is always alive (no quiet look).").push("kelpBell");
        CELL = b.comment("One Bell at most per square of this many blocks.").defineInRange("cell", 256, 64, 4096);
        MIN_R = b.comment("Least radius of an island that carries a Bell.").defineInRange("minRadius", 16, 4, 128);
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
        DEEP_PAST = b.comment("Overworld blocks past every domain's edge where deep tendrils may begin.").defineInRange("deepPast", 1800.0, 0.0, 100000.0);
        DEEP_COVER = b.comment("Share of the Kelp Forest past deepPast in deep-tendril patches.").defineInRange("deepCover", 0.2, 0.0, 1.0);
        DEEP_CHANCE = b.comment("Chance a tendril in a deep patch runs long, toward the deep layer.").defineInRange("deepChance", 0.3, 0.0, 1.0);
        DEEP_MIN = b.comment("Shortest deep tendril.").defineInRange("deepMin", 28, 1, 128);
        DEEP_MAX = b.comment("Longest deep tendril.").defineInRange("deepMax", 40, 1, 128);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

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
    public static double deepPast() { return get(DEEP_PAST, 1800.0); }
    public static double deepCover() { return get(DEEP_COVER, 0.2); }
    public static double deepChance() { return get(DEEP_CHANCE, 0.3); }
    public static int deepMin() { return Math.min(get(DEEP_MIN, 28), get(DEEP_MAX, 40)); }
    public static int deepMax() { return get(DEEP_MAX, 40); }
}
