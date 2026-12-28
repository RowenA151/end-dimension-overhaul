package io.github.rowena151.endoverhaul.shell;

/** How a seeking shot turns. Pure. */
public final class Seek {
    private Seek() {}

    /** The angle between two ways, in radians; 0 if either has no length. */
    public static double angle(double ax, double ay, double az, double bx, double by, double bz) {
        double l = Math.sqrt((ax * ax + ay * ay + az * az) * (bx * bx + by * by + bz * bz));
        return l < 1e-12 ? 0 : Math.acos(Math.max(-1, Math.min(1, (ax * bx + ay * by + az * bz) / l)));
    }

    /**
     * The speed (vx, vy, vz) turned toward (dx, dy, dz) by at most {@code most} radians, {@code speed} long; in a sharp turn
     * it slows to half, and further for what is close by its side, so that its circle never closes round it for good.
     */
    public static double[] turn(double vx, double vy, double vz, double dx, double dy, double dz, double most, double speed) {
        double v = Math.sqrt(vx * vx + vy * vy + vz * vz), d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (v < 1e-9 || d < 1e-9) return new double[] {vx, vy, vz};
        double a = angle(vx, vy, vz, dx, dy, dz);
        double ux = vx / v, uy = vy / v, uz = vz / v, wx = dx / d, wy = dy / d, wz = dz / d;
        double go = speed * Math.max(0.5, Math.cos(a));
        if (a <= most) return new double[] {wx * go, wy * go, wz * go};
        // at this speed its circle just reaches the target: chord = 2 r sin(a), r = go / most
        go = Math.max(speed * 0.1, Math.min(go, 0.9 * most * d / (2 * Math.max(1e-6, Math.sin(a)))));
        // the part of the new way across the old one
        double dot = Math.cos(a), px = wx - ux * dot, py = wy - uy * dot, pz = wz - uz * dot, p = Math.sqrt(px * px + py * py + pz * pz);
        if (p < 1e-6) { // straight behind: any way round will do
            boolean up = Math.abs(uy) < 0.9;
            px = up ? -ux * uy : 1 - ux * ux;
            py = up ? 1 - uy * uy : -uy * ux;
            pz = up ? -uz * uy : -uz * ux;
            p = Math.sqrt(px * px + py * py + pz * pz);
        }
        double c = Math.cos(most) * go, s = Math.sin(most) * go / p;
        return new double[] {ux * c + px * s, uy * c + py * s, uz * c + pz * s};
    }
}
