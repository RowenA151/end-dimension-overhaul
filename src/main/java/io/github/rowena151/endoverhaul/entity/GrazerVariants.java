package io.github.rowena151.endoverhaul.entity;

/**
 * The Breath Grazer's cosmetic colours and how they are rolled (pure; no Minecraft types). Chorus Grove (and anywhere
 * else): violet 80%, pale lavender 15%, rose-gold 5%; near the Roost rose-gold rises to 25%; in the First Margin most
 * are pale lavender. The shares are config values; this only does the sums.
 */
public final class GrazerVariants {
    private GrazerVariants() {}

    public static final int VIOLET = 0, LAVENDER = 1, ROSE_GOLD = 2, COUNT = 3;
    public static final String[] NAMES = {"violet", "lavender", "rose_gold"};

    /** Where a Grazer is rolled. */
    public enum Place { GROVE, ROOST, MARGIN }

    /** The variant for a roll {@code r} in [0, 1) with the given shares of lavender and rose-gold (violet takes the rest). */
    public static int roll(double r, double lavender, double roseGold) {
        if (r < roseGold) return ROSE_GOLD;
        if (r < roseGold + lavender) return LAVENDER;
        return VIOLET;
    }

    /** A variant id read from a save or the network, clamped to a known one. */
    public static int clamp(int v) {
        return v < 0 || v >= COUNT ? VIOLET : v;
    }

    /** Near the Roost first (in any biome), then the First Margin; everywhere else rolls as the Grove. */
    public static Place place(boolean nearRoost, boolean margin) {
        return nearRoost ? Place.ROOST : margin ? Place.MARGIN : Place.GROVE;
    }
}
