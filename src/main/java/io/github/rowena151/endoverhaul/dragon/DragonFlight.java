package io.github.rowena151.endoverhaul.dragon;

/**
 * Pure rules for how a cluster dragon flies (no Minecraft types): when it banks into a turn, when its perch cycle
 * brings it down, and the ring of waypoints its patrol flies over its domain.
 */
public final class DragonFlight {
    private DragonFlight() {}

    /** Heading swing (degrees over five ticks) that tips the dragon into a bank, and the swing it levels out below.
     *  A steady circle over the Eyrie swings about 5 degrees, so it stays level; a sharp turn banks. */
    public static final float BANK_IN = 12.0F, BANK_OUT = 6.0F;

    /**
     * The bank to play: -1 left, 0 level, 1 right. {@code turn} is the heading swing in degrees (positive = turning
     * right, as Minecraft's yaw grows clockwise). Hysteresis keeps it from flickering at the edge.
     */
    public static int bank(int current, float turn) {
        float a = Math.abs(turn);
        int side = turn > 0 ? 1 : -1;
        if (current != 0 && current == side && a >= BANK_OUT) return current;
        return a >= BANK_IN ? side : 0;
    }

    /** Ticks until the next perch: uniform in [min, max] from a roll in [0, 1). */
    public static int perchDelay(int min, int max, double roll) {
        int lo = Math.min(min, max), hi = Math.max(min, max);
        return lo + (int) Math.floor(roll * (hi - lo + 1));
    }

    /** A patrol loop's radius: uniform in [min, max] from a roll in [0, 1). */
    public static double patrolRadius(int min, int max, double roll) {
        int lo = Math.min(min, max), hi = Math.max(min, max);
        return lo + roll * (hi - lo);
    }

    /**
     * The point (x, z) pulled straight toward the domain's centre (dx, dz) until it lies {@code margin} inside the
     * domain's edge ({@code domainRadius}); unchanged when it already does. Returns {x, z}.
     */
    public static double[] clampInside(double x, double z, double dx, double dz, double domainRadius, double margin) {
        double r = Math.max(0.0, domainRadius - margin);
        double ox = x - dx, oz = z - dz, d = Math.sqrt(ox * ox + oz * oz);
        if (d <= r) return new double[] {x, z};
        return new double[] {dx + ox / d * r, dz + oz / d * r};
    }

    /**
     * A patrol loop: {@code count} waypoints {x, z} on a circle of {@code radius} around the perch (px, pz), starting at
     * {@code start} radians (0 = +x, growing toward +z) and going round once, each kept {@code margin} inside the domain
     * circle (dx, dz, domainRadius). {@code clockwise} as seen from above (Minecraft's +z is south, so it is the angle
     * growing).
     */
    public static double[][] patrolRing(double px, double pz, double radius, int count, double start, boolean clockwise,
                                        double dx, double dz, double domainRadius, double margin) {
        int n = Math.max(1, count);
        double[][] ring = new double[n][];
        for (int i = 0; i < n; i++) {
            double a = start + (clockwise ? 1 : -1) * 2.0 * Math.PI * (i + 1) / n;
            ring[i] = clampInside(px + Math.cos(a) * radius, pz + Math.sin(a) * radius, dx, dz, domainRadius, margin);
        }
        return ring;
    }
    /**
     * The waypoints a patrol may keep, as one run round the ring: {start, length} of the single (cyclic) run of
     * {@code kept}, or null when none is kept or the kept ones fall in more than one run (a gap between runs would be
     * a leg across land it may not fly over).
     */
    public static int[] contiguousRun(boolean[] kept) {
        int n = kept.length, count = 0, starts = 0, start = -1;
        for (int i = 0; i < n; i++) {
            if (!kept[i]) continue;
            count++;
            if (!kept[(i - 1 + n) % n]) {
                starts++;
                start = i;
            }
        }
        if (count == 0) return null;
        if (count == n) return new int[] {0, n};
        return starts == 1 ? new int[] {start, count} : null;
    }

    /** Points {x, z} along the leg from (x0, z0) to (x1, z1), both ends included, at most {@code step} apart. */
    public static double[][] legSamples(double x0, double z0, double x1, double z1, double step) {
        double len = Math.hypot(x1 - x0, z1 - z0);
        int n = Math.max(1, (int) Math.ceil(len / Math.max(1.0E-3, step)));
        double[][] out = new double[n + 1][];
        for (int i = 0; i <= n; i++) out[i] = new double[] {x0 + (x1 - x0) * i / n, z0 + (z1 - z0) * i / n};
        return out;
    }
}
