package io.github.rowena151.endoverhaul.terrain;

/**
 * Seeded 2D and 3D simplex noise in about [-1, 1] (Gustavson's public-domain formulation). Pure Java, no Minecraft
 * types, immutable after construction, so one instance serves every world-gen thread.
 */
public final class Simplex {
    private static final int[][] GRAD3 = {{1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0}, {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
            {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}};
    private static final double F2 = 0.5 * (Math.sqrt(3) - 1), G2 = (3 - Math.sqrt(3)) / 6, F3 = 1.0 / 3, G3 = 1.0 / 6;

    private final short[] perm = new short[512];
    private final short[] perm12 = new short[512];

    public Simplex(long seed) {
        short[] p = new short[256];
        for (short i = 0; i < 256; i++) p[i] = i;
        long s = seed;
        for (int i = 255; i > 0; i--) {
            s = mix(s + 0x9E3779B97F4A7C15L);
            int j = (int) Long.remainderUnsigned(s, i + 1);
            short t = p[i];
            p[i] = p[j];
            p[j] = t;
        }
        for (int i = 0; i < 512; i++) {
            perm[i] = p[i & 255];
            perm12[i] = (short) (perm[i] % 12);
        }
    }

    static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static int floor(double x) {
        int i = (int) x;
        return x < i ? i - 1 : i;
    }

    /** 2D simplex noise at (x, y). */
    public double noise(double xin, double yin) {
        double s = (xin + yin) * F2;
        int i = floor(xin + s), j = floor(yin + s);
        double t = (i + j) * G2;
        double x0 = xin - (i - t), y0 = yin - (j - t);
        int i1 = x0 > y0 ? 1 : 0, j1 = 1 - i1;
        double x1 = x0 - i1 + G2, y1 = y0 - j1 + G2, x2 = x0 - 1 + 2 * G2, y2 = y0 - 1 + 2 * G2;
        int ii = i & 255, jj = j & 255;
        double n = 0;
        double t0 = 0.5 - x0 * x0 - y0 * y0;
        if (t0 > 0) {
            int[] g = GRAD3[perm12[ii + perm[jj]]];
            t0 *= t0;
            n += t0 * t0 * (g[0] * x0 + g[1] * y0);
        }
        double t1 = 0.5 - x1 * x1 - y1 * y1;
        if (t1 > 0) {
            int[] g = GRAD3[perm12[ii + i1 + perm[jj + j1]]];
            t1 *= t1;
            n += t1 * t1 * (g[0] * x1 + g[1] * y1);
        }
        double t2 = 0.5 - x2 * x2 - y2 * y2;
        if (t2 > 0) {
            int[] g = GRAD3[perm12[ii + 1 + perm[jj + 1]]];
            t2 *= t2;
            n += t2 * t2 * (g[0] * x2 + g[1] * y2);
        }
        return 70 * n;
    }

    /** 3D simplex noise at (x, y, z). */
    public double noise(double xin, double yin, double zin) {
        double s = (xin + yin + zin) * F3;
        int i = floor(xin + s), j = floor(yin + s), k = floor(zin + s);
        double t = (i + j + k) * G3;
        double x0 = xin - (i - t), y0 = yin - (j - t), z0 = zin - (k - t);
        int i1, j1, k1, i2, j2, k2;
        if (x0 >= y0) {
            if (y0 >= z0) { i1 = 1; j1 = 0; k1 = 0; i2 = 1; j2 = 1; k2 = 0; }
            else if (x0 >= z0) { i1 = 1; j1 = 0; k1 = 0; i2 = 1; j2 = 0; k2 = 1; }
            else { i1 = 0; j1 = 0; k1 = 1; i2 = 1; j2 = 0; k2 = 1; }
        } else {
            if (y0 < z0) { i1 = 0; j1 = 0; k1 = 1; i2 = 0; j2 = 1; k2 = 1; }
            else if (x0 < z0) { i1 = 0; j1 = 1; k1 = 0; i2 = 0; j2 = 1; k2 = 1; }
            else { i1 = 0; j1 = 1; k1 = 0; i2 = 1; j2 = 1; k2 = 0; }
        }
        double x1 = x0 - i1 + G3, y1 = y0 - j1 + G3, z1 = z0 - k1 + G3;
        double x2 = x0 - i2 + 2 * G3, y2 = y0 - j2 + 2 * G3, z2 = z0 - k2 + 2 * G3;
        double x3 = x0 - 1 + 3 * G3, y3 = y0 - 1 + 3 * G3, z3 = z0 - 1 + 3 * G3;
        int ii = i & 255, jj = j & 255, kk = k & 255;
        double n = 0;
        n += corner(x0, y0, z0, perm12[ii + perm[jj + perm[kk]]]);
        n += corner(x1, y1, z1, perm12[ii + i1 + perm[jj + j1 + perm[kk + k1]]]);
        n += corner(x2, y2, z2, perm12[ii + i2 + perm[jj + j2 + perm[kk + k2]]]);
        n += corner(x3, y3, z3, perm12[ii + 1 + perm[jj + 1 + perm[kk + 1]]]);
        return 32 * n;
    }

    private static double corner(double x, double y, double z, int gi) {
        double t = 0.6 - x * x - y * y - z * z;
        if (t < 0) return 0;
        int[] g = GRAD3[gi];
        t *= t;
        return t * t * (g[0] * x + g[1] * y + g[2] * z);
    }
}
