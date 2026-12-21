package io.github.rowena151.endoverhaul.patchbiome;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The Obsidian Wastes' landmark (Dec 21): the Shard Crown, a few leaning obsidian blades round a taller one on a shared
 * mound, the tallest capped (18 by default, so the dragons' pillars stay the tallest dark spikes) and topped with a grown
 * Drift Crystal. Pure (seed and position only, no Minecraft types), so every world-gen thread draws the same crown.
 */
public final class ShardCrown {
    private ShardCrown() {}

    private static final long CELL_SALT = 0x3C6EF372FE94F82BL, SHAPE_SALT = 0xA54FF53A5F1D36F1L;

    /** Radius of the shared obsidian mound the blades rise from. */
    public static final double MOUND_RADIUS = 4;

    /**
     * One blade: its foot's offset from the crown's middle, its height, how far it leans per block up, and its foot's
     * half width (it narrows to a needle).
     */
    public record Blade(double footX, double footZ, int height, double leanX, double leanZ, double foot) {
        /** The blade's centre line at {@code k} blocks up, offset from the crown's middle. */
        public double x(int k) {
            return footX + leanX * k;
        }

        public double z(int k) {
            return footZ + leanZ * k;
        }

        /** Half width at {@code k} blocks up: from the foot's down to under half a block at the tip. */
        public double halfWidth(int k) {
            double t = Math.max(0, Math.min(1, k / (double) height));
            return 0.45 + (foot - 0.45) * Math.pow(1 - t, 1.2);
        }
    }

    private static long mix(long h) {
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        return h ^ h >>> 33;
    }

    /**
     * Whether chunk (cx, cz) is the one chunk of its {@code spacing}-block square that may raise a crown, and its roll
     * against {@code chance} came up.
     */
    public static boolean chosen(long seed, int cx, int cz, int spacing, double chance) {
        int per = Math.max(1, spacing >> 4);
        int gx = Math.floorDiv(cx, per), gz = Math.floorDiv(cz, per);
        long h = mix(seed ^ CELL_SALT ^ gx * 0x9E3779B97F4A7C15L ^ gz * 0xC2B2AE3D27D4EB4FL);
        int px = (int) Math.floorMod(h, (long) per), pz = (int) Math.floorMod(h >>> 20, (long) per);
        if (gx * per + px != cx || gz * per + pz != cz) return false;
        return ((mix(h) >>> 11) * 0x1.0p-53) < chance;
    }

    /**
     * The crown standing at End (x, z): the tallest blade first (nearly upright, {@code minH..maxH} high), then
     * {@code bladesMin..bladesMax} more round it at 0.5-0.8 of its height, leaning out up to {@code lean} per block.
     */
    public static List<Blade> blades(long seed, int x, int z, int minH, int maxH, int bladesMin, int bladesMax, double lean) {
        SplittableRandom r = new SplittableRandom(mix(seed ^ SHAPE_SALT ^ x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL));
        List<Blade> out = new ArrayList<>();
        int tall = minH + r.nextInt(Math.max(1, maxH - minH + 1));
        double a0 = r.nextDouble() * Math.PI * 2, l0 = lean * 0.25 * r.nextDouble();
        out.add(new Blade(0, 0, tall, Math.cos(a0) * l0, Math.sin(a0) * l0, 1.9 + r.nextDouble() * 0.3));
        int n = bladesMin + r.nextInt(Math.max(1, bladesMax - bladesMin + 1));
        double start = r.nextDouble() * Math.PI * 2;
        for (int i = 0; i < n; i++) {
            double a = start + i * Math.PI * 2 / n + (r.nextDouble() - 0.5) * 0.6;
            double off = 1.5 + r.nextDouble() * 1.2;
            double ln = lean * (0.5 + 0.5 * r.nextDouble());
            int h = Math.max(3, (int) Math.round(tall * (0.5 + 0.3 * r.nextDouble())));
            out.add(new Blade(Math.cos(a) * off, Math.sin(a) * off, h, Math.cos(a) * ln, Math.sin(a) * ln, 1.6 + r.nextDouble() * 0.6));
        }
        return out;
    }

    /** Farthest any block of the crown lies from its middle, sideways (the mound included). */
    public static double reach(List<Blade> blades) {
        double m = MOUND_RADIUS + 1;
        for (Blade b : blades)
            for (int k = 0; k <= b.height(); k++) m = Math.max(m, Math.hypot(b.x(k), b.z(k)) + b.halfWidth(k) + 1);
        return m;
    }
}
