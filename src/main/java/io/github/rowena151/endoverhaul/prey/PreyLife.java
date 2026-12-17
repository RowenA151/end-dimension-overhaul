package io.github.rowena151.endoverhaul.prey;

/**
 * How alive a spot is for the prey (pure: no Minecraft types). The plan for the dragon's life value (2026-12-17): full
 * from a living domain's centre out to {@code full} of its radius, then halving every {@code halfStep} of the radius,
 * and nothing past {@code cutoff}. Prey spawn at {@link #share} of their chance: their wild share where there is no life,
 * all of it at full life.
 */
public final class PreyLife {
    private PreyLife() {}

    /** Life at {@code fraction} of a living domain's radius from its centre (0 at its centre, 1 at its edge): 0..1. */
    public static double life(double fraction, double full, double halfStep, double cutoff) {
        if (Double.isNaN(fraction) || fraction > cutoff) return 0;
        if (fraction <= full) return 1;
        return Math.pow(0.5, (fraction - full) / Math.max(1e-6, halfStep));
    }

    /** The share of a kind's spawn chance at a spot with {@code life}: {@code wild} with none, 1 at full life. */
    public static double share(double life, double wild) {
        double l = Math.max(0, Math.min(1, life)), w = Math.max(0, Math.min(1, wild));
        return w + (1 - w) * l;
    }
}
