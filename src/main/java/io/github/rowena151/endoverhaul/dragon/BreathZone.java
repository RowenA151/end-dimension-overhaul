package io.github.rowena151.endoverhaul.dragon;

/**
 * The breath zone round a perch: the dragon's breath hangs so thick there that nothing lives, in any biome, so the
 * ground about a fight is bare. Its radius is the Eyrie's own (luck puts it anywhere from {@code min} to {@code max},
 * near {@code avg} most often), wandering round the perch with low-frequency noise so it reads as a natural clearing
 * and not a circle, and its edge is a loose fringe {@code edge} blocks wide where life thins back in.
 *
 * <p>Every nest has one: the Eyrie's perch and each wild dragon's nest (V1-A) alike; where two overlap the deeper
 * counts ({@link #depth(long, java.util.List, double, double, double, double, double, double)}).
 *
 * <p>Pure (no Minecraft types) and deterministic per (seed, perch): safe on any world-gen thread.
 */
public final class BreathZone {
    private BreathZone() {}

    /** Harmonics of the radius round the perch: 1 shifts the clearing off centre, the rest give it lobes and bays. */
    private static final int HARMONICS = 4;

    /** The shape of one Eyrie's zone: its luck and its harmonics, from the seed and the perch. */
    public record Shape(long key, double luck, double[] amp, double[] phase) {}

    public static Shape shape(long seed, int px, int pz) {
        long k = mix(seed ^ mix(px * 0x9E3779B97F4A7C15L + pz * 0xC2B2AE3D27D4EB4FL));
        // Luck: a triangular draw in [-1, 1], so the usual Eyrie sits near the average and a few run small or wide.
        double luck = (unit(k, 1) + unit(k, 2)) - 1.0;
        double[] amp = new double[HARMONICS], phase = new double[HARMONICS];
        double sum = 0;
        for (int i = 0; i < HARMONICS; i++) {
            amp[i] = (0.35 + unit(k, 10 + i)) / (1 + i * 0.6);
            phase[i] = unit(k, 20 + i) * Math.PI * 2;
            sum += amp[i];
        }
        for (int i = 0; i < HARMONICS; i++) amp[i] /= sum;
        return new Shape(k, luck, amp, phase);
    }

    /**
     * The zone's radius toward angle {@code a} (radians) round the perch: luck and the harmonics in [-1, 1] mapped so
     * that 0 is {@code avg}, -1 is {@code min} and 1 is {@code max}.
     */
    public static double radius(Shape s, double a, double min, double avg, double max) {
        double h = 0;
        for (int i = 0; i < HARMONICS; i++) h += s.amp[i] * Math.sin((i + 1) * a + s.phase[i]);
        double u = Math.max(-1, Math.min(1, 0.55 * s.luck + 0.6 * h));
        return u >= 0 ? avg + u * (max - avg) : avg + u * (avg - min);
    }

    /**
     * How deep (x, z) lies in the zone round the perch at (px, pz): 1 well inside, falling to 0 across the loose fringe
     * at the edge, 0 outside. The fringe itself wanders with a finer noise so the edge is ragged, never a clean line.
     */
    public static double depth(Shape s, double x, double z, double px, double pz, double min, double avg, double max, double edge) {
        if (max <= 0) return 0;
        double dx = x - px, dz = z - pz, d = Math.sqrt(dx * dx + dz * dz);
        if (d > max + edge) return 0;
        double r = radius(s, Math.atan2(dz, dx), min, avg, max);
        if (edge <= 0) return d <= r ? 1 : 0;
        // A ragged edge: the fringe's midline wanders half the fringe in and out on a ~7-block noise.
        double rag = (noise(s.key, x / 7.0, z / 7.0) - 0.5) * edge;
        double t = (r + rag - d) / edge + 0.5;
        return Math.max(0, Math.min(1, t));
    }

    /**
     * Whether (x, z) is lifeless: inside the zone, or in its fringe where a per-block draw against its depth says so,
     * so stray plants and patches thin out across the edge instead of stopping at a line.
     */
    public static boolean lifeless(Shape s, double x, double z, double px, double pz, double min, double avg, double max, double edge) {
        double t = depth(s, x, z, px, pz, min, avg, max, edge);
        if (t >= 1) return true;
        if (t <= 0) return false;
        return unit(s.key ^ mix((long) Math.floor(x) * 0x632BE59BD9B4E019L + (long) Math.floor(z)), 3) < t;
    }

    /**
     * {@link #depth(Shape, double, double, double, double, double, double, double, double)} over several nests (each
     * {@code {x, z}}, its own shape from the seed): the deepest of their zones at (x, z).
     */
    public static double depth(long seed, java.util.List<int[]> nests, double x, double z, double min, double avg, double max, double edge) {
        if (max <= 0) return 0;
        double best = 0, reach = max + edge;
        for (int[] p : nests) {
            double dx = x - p[0], dz = z - p[1];
            if (dx * dx + dz * dz > reach * reach) continue;
            best = Math.max(best, depth(shape(seed, p[0], p[1]), x, z, p[0], p[1], min, avg, max, edge));
            if (best >= 1) return 1;
        }
        return best;
    }

    /** {@link #lifeless(Shape, double, double, double, double, double, double, double, double)} in any of the nests' zones. */
    public static boolean lifeless(long seed, java.util.List<int[]> nests, double x, double z, double min, double avg, double max, double edge) {
        if (max <= 0) return false;
        double reach = max + edge;
        for (int[] p : nests) {
            double dx = x - p[0], dz = z - p[1];
            if (dx * dx + dz * dz > reach * reach) continue;
            if (lifeless(shape(seed, p[0], p[1]), x, z, p[0], p[1], min, avg, max, edge)) return true;
        }
        return false;
    }

    /** A smooth value noise in [0, 1] (bilinear over a hashed lattice, smoothstepped). */
    public static double noise(long key, double x, double z) {
        long ix = (long) Math.floor(x), iz = (long) Math.floor(z);
        double fx = x - ix, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = cell(key, ix, iz), b = cell(key, ix + 1, iz), c = cell(key, ix, iz + 1), d = cell(key, ix + 1, iz + 1);
        return (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz;
    }

    private static double cell(long key, long x, long z) {
        return unit(key ^ mix(x * 0x9E3779B97F4A7C15L ^ z * 0xD1B54A32D192ED03L), 7);
    }

    private static double unit(long key, int salt) {
        return (mix(key + salt * 0x9E3779B97F4A7C15L) >>> 11) * 0x1.0p-53;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
