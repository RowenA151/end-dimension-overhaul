package io.github.rowena151.endoverhaul.chorus;

/**
 * Which chorus type world gen grows where (pure maths, no Minecraft types). Plain chorus everywhere by default;
 * unstable chorus at a domain's edge (ramping in over its outer part) and in dying or dead domains; stable chorus a
 * rare find anywhere else in a living domain.
 */
public final class ChorusMix {
    private ChorusMix() {}

    public static final int PLAIN = 0, STABLE = 1, UNSTABLE = 2;

    /**
     * The share of unstable chorus at {@code frac} (distance from the domain's centre over its radius): 0 inside
     * {@code edgeStart}, rising evenly to {@code edgeShare} at the edge and beyond; at least {@code deadShare} anywhere
     * in a domain that is not alive.
     */
    public static double unstableShare(double frac, boolean dead, double edgeStart, double edgeShare, double deadShare) {
        double edge = 0;
        if (frac > edgeStart) edge = edgeStart >= 1 ? edgeShare : Math.min(1, (frac - edgeStart) / (1 - edgeStart)) * edgeShare;
        return Math.max(0, Math.min(1, dead ? Math.max(edge, deadShare) : edge));
    }

    /** Picks a type for a {@code roll} in [0, 1): unstable first by its share, then stable by its share of the rest. */
    public static int pick(double roll, double unstableShare, double stableShare) {
        if (roll < unstableShare) return UNSTABLE;
        double rest = (roll - unstableShare) / Math.max(1e-9, 1 - unstableShare);
        return rest < stableShare ? STABLE : PLAIN;
    }
}
