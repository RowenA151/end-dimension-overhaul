package io.github.rowena151.endoverhaul.anim.grip;

import org.joml.Vector3d;

/**
 * How a soft body slumps over an edge (pure): what lies on the ground stays, what hangs past it sinks, more the farther out,
 * and takes its time about it. Worked out on a grid over the underside; lengths are the body's own ({@code -half} to {@code half}).
 */
public final class Sag {
    private static final int N = 6;

    private final double[] low = new double[(N + 1) * (N + 1)];
    private final Vector3d p = new Vector3d(), at = new Vector3d();
    private double half = 1;
    private boolean fresh = true, any;

    /** {@code half}: half its width; {@code scale}: blocks to one of its own lengths; {@code out}: how far out (its lengths) it hangs its whole way down. */
    public void update(Surface ground, double x, double y, double z, double facing, double scale, double half, double out, boolean held, double dt) {
        double yaw = Math.toRadians(180 - facing), sin = Math.sin(yaw), cos = Math.cos(yaw), ease = fresh ? 1 : 1 - Math.exp(-(held ? 5 : 9) * Math.min(dt, 0.1)), step = 0.3 * scale;
        any = false;
        for (int i = 0; i <= N; i++)
            for (int j = 0; j <= N; j++) {
                double mx = half * (2.0 * i / N - 1), mz = half * (2.0 * j / N - 1), want = 0;
                p.set(x + scale * (mx * cos + mz * sin), y, z + scale * (mz * cos - mx * sin));
                if (held && ground.floor(p.x, p.z, y + step, y - step) == Double.NEGATIVE_INFINITY) {
                    double far = ground.ledge(p, y + step, y - step, 0, 2 * half * scale, at) ? Math.hypot(at.x - p.x, at.z - p.z) / scale : out;
                    want = Math.min(1, far / out);
                    want *= 2 - want;
                }
                int k = i * (N + 1) + j;
                low[k] += (want - low[k]) * ease;
                any |= low[k] > 0.004;
            }
        this.half = half;
        fresh = false;
    }

    /** Whether any of it hangs. */
    public boolean any() {
        return any;
    }

    /** How low it hangs at a spot of its underside, 0 to 1. */
    public double at(double x, double z) {
        double u = Math.max(0, Math.min(N - 1.0E-6, (x / half + 1) / 2 * N)), v = Math.max(0, Math.min(N - 1.0E-6, (z / half + 1) / 2 * N));
        int i = (int) u, j = (int) v, k = i * (N + 1) + j;
        u -= i;
        v -= j;
        return (low[k] * (1 - v) + low[k + 1] * v) * (1 - u) + (low[k + N + 1] * (1 - v) + low[k + N + 2] * v) * u;
    }
}
