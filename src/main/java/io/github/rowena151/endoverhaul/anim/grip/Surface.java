package io.github.rowena151.endoverhaul.anim.grip;

import org.joml.Vector3d;

/**
 * The solid boxes round a creature, and what a leg needs to ask of them: how far a line goes before it meets one, the
 * nearest spot on them, and which way is out. Pure; blocks and units are the caller's (blocks).
 */
public final class Surface {
    private double[] box = new double[6 * 32];
    private int n;

    public void clear() {
        n = 0;
    }

    public boolean isEmpty() {
        return n == 0;
    }

    public void add(double x0, double y0, double z0, double x1, double y1, double z1) {
        if (n * 6 == box.length) box = java.util.Arrays.copyOf(box, box.length * 2);
        int i = n++ * 6;
        box[i] = x0;
        box[i + 1] = y0;
        box[i + 2] = z0;
        box[i + 3] = x1;
        box[i + 4] = y1;
        box[i + 5] = z1;
    }

    /** How far from {@code from} along the unit vector {@code dir} the first box is met, or -1 within {@code max}. A box that holds {@code from} is passed through. */
    public double ray(Vector3d from, Vector3d dir, double max) {
        double best = -1;
        for (int b = 0; b < n; b++) {
            double in = Double.NEGATIVE_INFINITY, out = Double.POSITIVE_INFINITY;
            for (int a = 0; a < 3; a++) {
                double o = from.get(a), d = dir.get(a), lo = box[b * 6 + a], hi = box[b * 6 + a + 3];
                if (Math.abs(d) < 1.0E-9) {
                    if (o <= lo || o >= hi) out = Double.NEGATIVE_INFINITY;
                    continue;
                }
                double t0 = (lo - o) / d, t1 = (hi - o) / d;
                in = Math.max(in, Math.min(t0, t1));
                out = Math.min(out, Math.max(t0, t1));
            }
            if (in < 0 || in > out || in > max) continue;
            if (best < 0 || in < best) best = in;
        }
        return best;
    }

    /** The nearest spot on (or in) the boxes to {@code p}, into {@code to}; false if there are none. */
    public boolean nearest(Vector3d p, Vector3d to) {
        double best = Double.MAX_VALUE;
        for (int b = 0; b < n; b++) {
            int i = b * 6;
            double x = clamp(p.x, box[i], box[i + 3]), y = clamp(p.y, box[i + 1], box[i + 4]), z = clamp(p.z, box[i + 2], box[i + 5]);
            double d = p.distanceSquared(x, y, z);
            if (d >= best) continue;
            best = d;
            to.set(x, y, z);
        }
        return n > 0;
    }

    /**
     * Which way is out of the solid round {@code c}: away from the middle of all that lies within {@code r} of it on each
     * axis. Exactly the face's own direction on a flat floor or wall, and it turns smoothly past an edge or into a corner.
     * {@code sideways}: how much what stands beside it counts (a crawler on the ground minds the floor more than a wall it
     * passes). False, and {@code to} untouched, with nothing in reach.
     */
    public boolean out(Vector3d c, double r, double sideways, Vector3d to) {
        double sx = 0, sy = 0, sz = 0;
        for (int b = 0; b < n; b++) {
            int i = b * 6;
            double x0 = Math.max(box[i] - c.x, -r), x1 = Math.min(box[i + 3] - c.x, r);
            double y0 = Math.max(box[i + 1] - c.y, -r), y1 = Math.min(box[i + 4] - c.y, r);
            double z0 = Math.max(box[i + 2] - c.z, -r), z1 = Math.min(box[i + 5] - c.z, r);
            if (x1 <= x0 || y1 <= y0 || z1 <= z0) continue;
            double v = (x1 - x0) * (y1 - y0) * (z1 - z0);
            sx += v * (x0 + x1) / 2;
            sz += v * (z0 + z1) / 2;
            sy += v * (y0 + y1) / 2;
        }
        double x = -sx * sideways, y = -sy, z = -sz * sideways, l = Math.sqrt(x * x + y * y + z * z);
        if (l < 1.0E-5 * r * r * r * r) return false;
        to.set(x / l, y / l, z / l);
        return true;
    }

    /**
     * How high the ground is under the spot ({@code x}, {@code z}): the highest face between {@code to} and {@code from}, or
     * -infinity if there is none. NaN where something solid stands higher than {@code from}: a wall, no ground to go by.
     */
    public double floor(double x, double z, double from, double to) {
        double best = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < n * 6; i += 6) {
            if (x < box[i] || x > box[i + 3] || z < box[i + 2] || z > box[i + 5] || box[i + 1] >= from) continue;
            if (box[i + 4] > from) return Double.NaN;
            if (box[i + 4] >= to) best = Math.max(best, box[i + 4]);
        }
        return best;
    }

    /** The nearest spot to {@code p} on a top face between {@code to} and {@code from}, {@code in} inside its edge, that nothing stands on; false if there is none within {@code reach} sideways. */
    public boolean ledge(Vector3d p, double from, double to, double in, double reach, Vector3d at) {
        double best = reach * reach;
        boolean any = false;
        for (int i = 0; i < n * 6; i += 6) {
            double top = box[i + 4];
            if (top > from || top < to) continue;
            double mx = Math.min(in, (box[i + 3] - box[i]) / 2), mz = Math.min(in, (box[i + 5] - box[i + 2]) / 2);
            double x = clamp(p.x, box[i] + mx, box[i + 3] - mx), z = clamp(p.z, box[i + 2] + mz, box[i + 5] - mz);
            double d = (x - p.x) * (x - p.x) + (z - p.z) * (z - p.z);
            if (d >= best || floor(x, z, from, to) != top) continue;
            best = d;
            any = true;
            at.set(x, top, z);
        }
        return any;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
