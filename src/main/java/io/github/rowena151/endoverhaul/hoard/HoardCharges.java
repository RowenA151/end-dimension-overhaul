package io.github.rowena151.endoverhaul.hoard;

import java.util.function.DoubleSupplier;

/**
 * The charges of a Hoard Crystal (Rowen 2026-12-28: "needs to be able to have 16 charges"): how many a natural one has,
 * what they are worth mined, how brightly they shine. Pure: no Minecraft types, so it unit tests. Whatever the numbers in
 * the config and however much Fortune, a charge is never worth more than pouring one in costs.
 */
public final class HoardCharges {
    private HoardCharges() {}

    /** The most a crystal holds: a full one. */
    public static final int MAX = 16;

    /**
     * The charges of a natural crystal, for a {@code roll} in [0, 1): {@code mid} is the share with 5 to 8, {@code high}
     * with 9 to 15 and {@code full} with all 16; the rest have 1 to 4. Evenly spread within each.
     */
    public static int natural(double roll, double mid, double high, double full) {
        if (roll < full) return MAX;
        roll -= full;
        if (roll < high) return 9 + (int) (roll / high * 7);
        roll -= high;
        if (roll < mid) return 5 + (int) (roll / mid * 4);
        roll -= mid;
        double rest = 1 - mid - high - full;
        return rest <= 0 ? 1 : Math.min(4, 1 + (int) (roll / rest * 4));
    }

    /** What pouring one into End Stone costs: never less than a charge does. */
    public static int steepCost(int steepXp, int chargeXp) {
        return Math.max(Math.max(1, steepXp), chargeXp);
    }

    /** The charges a crystal made for {@link #steepCost} starts with: as many as were paid for. */
    public static int steeped(int steepXp, int chargeXp) {
        return Math.clamp(steepCost(steepXp, chargeXp) / Math.max(1, chargeXp), 1, MAX);
    }

    /** The least a charge gives with {@code fortune}: {@code min} without, up to {@code max} at {@code fortuneFull} levels, and no more past that. */
    public static int least(int fortune, int fortuneFull, int min, int max) {
        int f = Math.clamp(fortune, 0, Math.max(1, fortuneFull));
        return min + (max - min) * f / Math.max(1, fortuneFull);
    }

    /** XP of {@code charges} mined with {@code fortune}: each gives {@code min} to {@code max}, but never more than {@code cost}, what pouring one in takes. */
    public static int mined(int charges, int fortune, int fortuneFull, int min, int max, int cost, DoubleSupplier random) {
        int hi = Math.max(0, Math.min(max, cost)), lo = least(fortune, fortuneFull, Math.clamp(min, 0, hi), hi), sum = 0;
        for (int i = 0; i < charges; i++) sum += Math.min(hi, lo + (int) (random.getAsDouble() * (hi - lo + 1)));
        return sum;
    }

    /** The light of a crystal: {@code one} with a single charge, {@code full} with all of them. */
    public static int light(int charges, int one, int full) {
        return Math.clamp(Math.round(one + (full - one) * (charges - 1) / (MAX - 1F)), 0, 15);
    }
}
