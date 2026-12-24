package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The fallen crags on the deep layer's shoals, in the STARTUP spec under {@code deepLayer.crags}. */
public final class CragConfig {
    private CragConfig() {}

    private static ModConfigSpec.IntValue GREAT, APART;
    private static ModConfigSpec.DoubleValue CHANCE, SHOAL, MIN, MAX, UNDER, RUIN, SPLIT;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Fallen crags (2026-12-23): pieces of the islands above that broke off and ploughed into a shoal's top, with what they carried.").push("crags");
        CHANCE = b.comment("Chance of each crag a shoal wide enough may have (0: none).").defineInRange("chance", 0.6, 0.0, 1.0);
        GREAT = b.comment("Most crags on a great shoal (any other has one at most).").defineInRange("greatShoalMost", 3, 0, 8);
        APART = b.comment("Least distance between two crags on one shoal, blocks.").defineInRange("apart", 28, 8, 128);
        SHOAL = b.comment("Least radius of a shoal with a crag, blocks.").defineInRange("shoalMin", 12.0, 4.0, 64.0);
        MIN = b.comment("Smallest crag's radius, blocks.").defineInRange("radiusMin", 4.4, 2.0, 7.0);
        MAX = b.comment("Greatest crag's radius, blocks.").defineInRange("radiusMax", 6.4, 2.0, 7.0);
        UNDER = b.comment("Greatest radius right under an island, where its keel hangs low, blocks.").defineInRange("radiusMaxUnderIsland", 4.6, 2.0, 7.0);
        RUIN = b.comment("Share of crags that carry the corner of a hall of the First, with urns.").defineInRange("ruinShare", 0.3, 0.0, 1.0);
        SPLIT = b.comment("Share of crags split open on a heart of Hoard Crystal (the rest carry chorus).").defineInRange("splitShare", 0.3, 0.0, 1.0);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double chance() { return get(CHANCE, 0.6); }
    public static int greatMost() { return get(GREAT, 3); }
    public static int apart() { return get(APART, 28); }
    public static double shoalMin() { return get(SHOAL, 12.0); }
    public static double radiusMin() { return get(MIN, 4.4); }
    public static double radiusMax() { return Math.max(radiusMin(), get(MAX, 6.4)); }
    public static double radiusMaxUnder() { return Math.max(radiusMin(), get(UNDER, 4.6)); }
    public static double ruinShare() { return get(RUIN, 0.3); }
    public static double splitShare() { return get(SPLIT, 0.3); }
}
