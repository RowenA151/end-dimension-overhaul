package io.github.rowena151.endoverhaul.lattice;

/**
 * How alive a spot of a living domain is, as a function of its horizontal distance from the domain's centre. Pure
 * maths (no Minecraft types): Breathblooms read their power from it and the Grove's world gen its lushness.
 */
public final class DomainLife {
    private DomainLife() {}

    /**
     * A Breathbloom's power {@code dist} from the centre of a domain of {@code radius} (same unit): 15 at the centre,
     * falling evenly to 1 at the edge, 0 outside (or for a domain with no radius).
     */
    public static int bloomPower(double dist, double radius) {
        if (radius <= 0 || dist < 0 || dist > radius) return 0;
        return Math.max(1, Math.min(15, 1 + (int) Math.floor(14 * (1 - dist / radius) + 1.0e-9)));
    }

    /**
     * Power with the Breath Tide's lift: {@code tide} is the tide's height as a fraction (0 at new moon, 1 at full
     * moon) and adds up to {@code maxBonus}, capped at 15. A bloom with no power (outside a domain) gets none.
     */
    public static int withTide(int power, double tide, int maxBonus) {
        if (power <= 0) return 0;
        double t = Math.max(0, Math.min(1, tide));
        return Math.min(15, power + (int) Math.round(Math.max(0, maxBonus) * t));
    }

    /**
     * Lushness of the Grove {@code dist} from the centre of a domain of {@code radius}: 1 at the centre, falling
     * evenly to {@code edge} at the domain's edge, 0 outside. World gen scales its counts and chances by it.
     */
    public static double lushness(double dist, double radius, double edge) {
        if (radius <= 0 || dist < 0 || dist > radius) return 0;
        double e = Math.max(0, Math.min(1, edge));
        return 1 - (1 - e) * (dist / radius);
    }

    /**
     * The share of a creature's natural spawns kept at a spot of life {@code life} (0..1): {@code quiet} where nothing
     * lives, all of them at full life, a straight line between (Enderman Overhaul's End variants lean to living domains).
     */
    public static double spawnShare(double life, double quiet) {
        double l = Math.max(0, Math.min(1, life)), q = Math.max(0, Math.min(1, quiet));
        return q + (1 - q) * l;
    }
}
