package io.github.rowena151.endoverhaul.under;

import java.util.function.DoubleUnaryOperator;

/**
 * The bent, tapering and leaning shapes the cave biomes' dressing is built from, as pure maths over one chunk's columns:
 * a limb (a curved, tapering branch or root) and a crystal (a straight six-sided prism with a point). Each is planned
 * whole from its site's seed; every chunk visits only its own blocks of it, so shapes cross chunk edges without a seam.
 * No Minecraft types, thread safe.
 */
public final class CaveShapes {
    private CaveShapes() {}

    /** A block of a shape: {@code t} is how far along it lies (0 its foot, 1 its end), {@code d} how far off its middle line. */
    @FunctionalInterface
    public interface Visitor {
        void at(int x, int y, int z, double t, double d);
    }

    /** The point {@code t} along the bend from {@code a} by way of {@code b} to {@code c}. */
    public static double[] bend(double[] a, double[] b, double[] c, double t) {
        double u = 1 - t, p = u * u, q = 2 * u * t, r = t * t;
        return new double[] {p * a[0] + q * b[0] + r * c[0], p * a[1] + q * b[1] + r * c[1], p * a[2] + q * b[2] + r * c[2]};
    }

    /**
     * Visits every block of the limb bending from {@code a} by {@code b} to {@code c}, {@code radius} blocks thick at each
     * {@code t}, that lies in the chunk at ({@code x0}, {@code z0}). Never thinner than one block; a block may be visited twice.
     */
    public static void limb(double[] a, double[] b, double[] c, DoubleUnaryOperator radius, int x0, int z0, Visitor v) {
        double len = dist(a, b) + dist(b, c);
        int n = Math.max(1, (int) Math.ceil(len * 3));
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, r = radius.applyAsDouble(t);
            double[] p = bend(a, b, c, t);
            int cx = (int) Math.floor(p[0]), cy = (int) Math.floor(p[1]), cz = (int) Math.floor(p[2]), k = (int) Math.ceil(r);
            if (cx + k < x0 || cx - k > x0 + 15 || cz + k < z0 || cz - k > z0 + 15) continue;
            for (int x = Math.max(x0, cx - k); x <= Math.min(x0 + 15, cx + k); x++)
                for (int z = Math.max(z0, cz - k); z <= Math.min(z0 + 15, cz + k); z++)
                    for (int y = cy - k; y <= cy + k; y++) {
                        double dx = x + 0.5 - p[0], dy = y + 0.5 - p[1], dz = z + 0.5 - p[2], d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (d <= r || x == cx && y == cy && z == cz) v.at(x, y, z, t, d);
                    }
        }
    }

    /** A six-sided crystal: its foot, the unit direction it grows in, its length and radius, turned by {@code spin}. */
    public record Crystal(double x, double y, double z, double ux, double uy, double uz, double length, double radius, double spin) {
        /** Share of the crystal, at its end, that comes to a point. */
        static final double POINT = 0.28;

        /** The crystal's radius {@code s} blocks along it. */
        public double radiusAt(double s) {
            double t = s / length;
            return t < 1 - POINT ? radius : radius * Math.max(0, (1 - t) / POINT);
        }

        /** How far (px, py, pz) lies from the crystal's middle line, measured to its flat faces, and how far along it: {d, s}. */
        public double[] measure(double px, double py, double pz) {
            double dx = px - x, dy = py - y, dz = pz - z, s = dx * ux + dy * uy + dz * uz;
            dx -= s * ux;
            dy -= s * uy;
            dz -= s * uz;
            // two directions square to the crystal
            double ax = Math.abs(uy) < 0.95 ? uz : 0, ay = Math.abs(uy) < 0.95 ? 0 : -uz, az = Math.abs(uy) < 0.95 ? -ux : uy;
            double al = Math.sqrt(ax * ax + ay * ay + az * az);
            ax /= al;
            ay /= al;
            az /= al;
            double bx = uy * az - uz * ay, by = uz * ax - ux * az, bz = ux * ay - uy * ax;
            double p = dx * ax + dy * ay + dz * az, q = dx * bx + dy * by + dz * bz, d = 0;
            for (int k = 0; k < 3; k++) d = Math.max(d, Math.abs(p * Math.cos(spin + k * Math.PI / 3) + q * Math.sin(spin + k * Math.PI / 3)));
            return new double[] {d, s};
        }

        /** The least distance, in x and z alone, between the crystal's middle line and column (cx, cz). */
        public double clearOf(double cx, double cz) {
            double best = Double.MAX_VALUE;
            for (double s = 0; s <= length; s += 0.5) best = Math.min(best, Math.hypot(x + ux * s - cx, z + uz * s - cz));
            return best;
        }

        /** Whether the crystal's middle line runs through block (bx, by, bz). */
        private boolean threads(int bx, int by, int bz) {
            double from = 0, to = length;
            double[] at = {x - bx, y - by, z - bz}, way = {ux, uy, uz};
            for (int i = 0; i < 3; i++) {
                if (Math.abs(way[i]) < 1e-9) {
                    if (at[i] < 0 || at[i] >= 1) return false;
                    continue;
                }
                double a = -at[i] / way[i], b = (1 - at[i]) / way[i];
                from = Math.max(from, Math.min(a, b));
                to = Math.min(to, Math.max(a, b));
            }
            return from <= to;
        }

        /** Visits the blocks of the crystal, and of a skin {@code grow} thick round it, in the chunk at ({@code x0}, {@code z0}). {@code d} is past the radius where a block is skin. */
        public void visit(double grow, int x0, int z0, Visitor v) {
            double r = radius + grow + 1, ex = x + ux * length, ey = y + uy * length, ez = z + uz * length;
            int xa = Math.max(x0, (int) Math.floor(Math.min(x, ex) - r)), xb = Math.min(x0 + 15, (int) Math.ceil(Math.max(x, ex) + r));
            int za = Math.max(z0, (int) Math.floor(Math.min(z, ez) - r)), zb = Math.min(z0 + 15, (int) Math.ceil(Math.max(z, ez) + r));
            for (int bx = xa; bx <= xb; bx++)
                for (int bz = za; bz <= zb; bz++)
                    for (int by = (int) Math.floor(Math.min(y, ey) - r); by <= Math.ceil(Math.max(y, ey) + r); by++) {
                        double[] m = measure(bx + 0.5, by + 0.5, bz + 0.5);
                        double past = m[0] - Math.max(0.5, radiusAt(m[1]));
                        if (threads(bx, by, bz)) past = Math.min(past, 0); // a slim leaning crystal never breaks up
                        else if (m[1] < 0 || m[1] > length || past > grow) continue;
                        v.at(bx, by, bz, Math.max(0, Math.min(1, m[1] / length)), past);
                    }
        }
    }

    /**
     * How far a cone of rock {@code r} wide at its root and {@code length} long hangs (or stands) in a column {@code d}
     * from its middle: 0 outside it. Broad at the root and drawn out to a tip, as dripstone grows.
     */
    public static int cone(double d, double r, int length) {
        if (d >= r) return 0;
        double t = 1 - d / r;
        return Math.max(1, (int) Math.round(length * t * t * (d < 0.6 ? 1 : 0.85)));
    }

    /** A pillar's radius at {@code u} of its height (0 foot, 1 roof): waisted in the middle, flaring into floor and roof. */
    public static double pillar(double r, double u) {
        double w = 2 * u - 1;
        return r * (0.55 + 0.75 * w * w * w * w + 0.2 * w * w);
    }

    private static double dist(double[] a, double[] b) {
        return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
    }
}
