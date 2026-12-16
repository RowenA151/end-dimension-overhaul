package io.github.rowena151.endoverhaul.weather;

/**
 * The Mote Swarm's slow glowing rivers, pure maths: a flow field whose streamlines are the level lines of
 * {@code phase(x, z) = x·k + bend·sin(z·k2 + t·w)}. The rivers are the bands where {@code cos(phase)} is near 1; a mote
 * drifts along its level line, so it stays in its river as the river winds.
 */
public final class MoteRiver {
    private MoteRiver() {}

    static final double K = 0.11, K2 = 0.07, BEND = 3.2, W = 0.0015;

    public static double phase(double x, double z, double t) {
        return x * K + BEND * Math.sin(z * K2 + t * W);
    }

    /** 0..1: how near the middle of a river (x, z) is at time t (1 in the middle, 0 between rivers). */
    public static double inRiver(double x, double z, double t) {
        return Math.max(0.0, Math.cos(phase(x, z, t)));
    }

    /** The unit direction (dx, dz) a mote at (x, z) drifts, along its river. */
    public static double[] flow(double x, double z, double t) {
        double gx = K, gz = BEND * K2 * Math.cos(z * K2 + t * W);
        double tx = -gz, tz = gx, len = Math.hypot(tx, tz);
        return new double[] {tx / len, tz / len};
    }
}
