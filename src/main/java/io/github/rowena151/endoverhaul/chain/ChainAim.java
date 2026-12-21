package io.github.rowena151.endoverhaul.chain;

/**
 * The chain shot's aim, as pure maths (unit tested): it turns after its target at most a few degrees a tick, so a flier
 * who turns hard enough slips it, and a player who stands still is caught.
 */
public final class ChainAim {
    private ChainAim() {}

    /**
     * The new heading (unit length) turned from {@code current} toward {@code want} by at most {@code maxDeg}. A zero
     * {@code current} takes {@code want} straight away.
     */
    public static double[] turn(double[] current, double[] want, double maxDeg) {
        double[] w = unit(want);
        double cl = len(current);
        if (cl < 1.0E-9) return w;
        double[] c = {current[0] / cl, current[1] / cl, current[2] / cl};
        double dot = Math.max(-1.0, Math.min(1.0, c[0] * w[0] + c[1] * w[1] + c[2] * w[2]));
        double angle = Math.acos(dot), max = Math.toRadians(maxDeg);
        if (angle <= max || angle < 1.0E-9) return w;
        // slerp from c toward w by max
        double t = max / angle, s = Math.sin(angle);
        double a = Math.sin((1 - t) * angle) / s, b = Math.sin(t * angle) / s;
        return unit(new double[] {c[0] * a + w[0] * b, c[1] * a + w[1] * b, c[2] * a + w[2] * b});
    }

    private static double len(double[] v) {
        return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    }

    private static double[] unit(double[] v) {
        double l = len(v);
        return l < 1.0E-9 ? new double[] {0, -1, 0} : new double[] {v[0] / l, v[1] / l, v[2] / l};
    }
}
