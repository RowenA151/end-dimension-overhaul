package io.github.rowena151.endoverhaul.dragon;

/**
 * Where the Eyrie's parts stand, relative to the Eyrie centre (End blocks; +z toward the perch), and how its island
 * is dressed: the nest kept clear round the perch, the Spire between the portal and the perch, and the Enhanced Grove
 * on the Eyrie's own island. Pure, so it unit tests and is safe on any world-gen thread.
 */
public final class EyrieLayout {
    private EyrieLayout() {}

    /** A vault this close to the Spire's centre is its Eyrie Vault (the pod hangs about 11 blocks off the tower). */
    public static final int SPIRE_REACH = 24;

    /** Whether (x, z) lies within {@code radius} of the perch at (px, pz): the nest, kept clear of trees and chorus. */
    public static boolean inNest(double x, double z, double px, double pz, double radius) {
        double dx = x - px, dz = z - pz;
        return radius > 0 && dx * dx + dz * dz <= radius * radius;
    }

    /** The Spire's centre (x, z) for an Eyrie centred at (cx, cz): {@code offset} blocks toward the perch. */
    public static int[] spire(int cx, int cz, int offset) {
        return new int[] {cx, cz + offset};
    }

    /**
     * How many times denser grove flora grows at (x, z): {@code factor} on the Grove nearest the Eyrie, from the edge
     * of its vanilla Wastes clearing ({@code clear} from the centre, where no Grove grows and the island stays plain)
     * out {@code radius} blocks further; 1 inside the clearing and beyond.
     */
    public static double decorationFactor(double x, double z, double cx, double cz, double clear, double radius, double factor) {
        double dx = x - cx, dz = z - cz, d2 = dx * dx + dz * dz;
        if (clear > 0 && d2 < clear * clear) return 1.0;
        return groveFactor(x, z, cx, cz, Math.max(0, clear) + radius, factor);
    }

    /** {@code factor} within {@code radius} of the Eyrie centre, else 1: the Enhanced Grove's whole area (spawns, sound, weather). */
    public static double groveFactor(double x, double z, double cx, double cz, double radius, double factor) {
        double dx = x - cx, dz = z - cz;
        return radius > 0 && dx * dx + dz * dz <= radius * radius ? Math.max(1.0, factor) : 1.0;
    }

    /** A per-chunk chance multiplied by the Enhanced Grove's factor, never above 1. */
    public static double boost(double chance, double factor) {
        return Math.min(1.0, chance * Math.max(1.0, factor));
    }

    /**
     * How much more often a weather of the given kind ({@code WeatherKind} id) comes to the Enhanced Grove: Ember Fall
     * is {@code emberFactor} times as likely there ({@code weather.enhancedEmberWeight}); every other kind, and
     * anywhere else, 1.
     */
    public static double weatherWeight(String kind, boolean enhanced, double emberFactor) {
        return enhanced && "ember_fall".equals(kind) ? Math.max(0.0, emberFactor) : 1.0;
    }
}
