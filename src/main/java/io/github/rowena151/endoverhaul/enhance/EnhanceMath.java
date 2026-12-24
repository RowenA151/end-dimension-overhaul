package io.github.rowena151.endoverhaul.enhance;

/** The sums behind the enhancements, free of Minecraft types. */
public final class EnhanceMath {
    private EnhanceMath() {}

    /** What a falling creature keeps of its speed each tick. */
    private static final double DRAG = 0.98;

    /** How high something thrown up at {@code speed} rises, losing {@code gravity} a tick. */
    public static double rise(double speed, double gravity) {
        double y = 0;
        for (int i = 0; i < 2000 && speed > 0; i++) {
            y += speed;
            speed = (speed - gravity) * DRAG;
        }
        return y;
    }

    /** How fast something must leave the ground to rise {@code blocks}. */
    public static double speedFor(double blocks, double gravity) {
        double lo = 0, hi = 1;
        while (hi < 64 && rise(hi, gravity) < blocks) hi *= 2;
        for (int i = 0; i < 30; i++) {
            double mid = (lo + hi) / 2;
            if (rise(mid, gravity) < blocks) lo = mid;
            else hi = mid;
        }
        return hi;
    }

    /** {@code (vx, vy, vz)} turned off a body whose middle lies at {@code (nx, ny, nz)} from it, to the side and not back; speed kept. */
    public static double[] glance(double vx, double vy, double vz, double nx, double ny, double nz) {
        double n = Math.sqrt(nx * nx + ny * ny + nz * nz), v = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (n < 1.0E-6 || v < 1.0E-6) return new double[] {vx, vy, vz};
        double into = (vx * nx + vy * ny + vz * nz) / n;
        double ox = vx - into * nx / n, oy = vy - into * ny / n, oz = vz - into * nz / n; // only what runs along the body
        double side = Math.sqrt(ox * ox + oy * oy + oz * oz);
        if (side < 0.15 * v) { // dead centre: off to the left, and up
            ox = vz;
            oz = -vx;
            oy = 0.4 * v;
            side = Math.sqrt(ox * ox + oy * oy + oz * oz);
        }
        return new double[] {ox / side * v, oy / side * v, oz / side * v};
    }
}
