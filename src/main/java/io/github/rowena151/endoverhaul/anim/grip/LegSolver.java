package io.github.rowena151.endoverhaul.anim.grip;

import org.joml.Matrix3d;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Bends one leg to put its foot on a spot: a hip that turns any way and a knee that hinges on Z, the leg lying along X as
 * our Crawlers' are made. Everything past the knee counts as one piece. Pure.
 */
public final class LegSolver {
    /** The hip's turn, and the knee's angle (radians about Z), once {@link #solve} has run. */
    public final Quaterniond hip = new Quaterniond();
    public double knee;

    private final Vector3d d = new Vector3d(), u = new Vector3d(), k = new Vector3d(), s = new Vector3d(), y = new Vector3d(), z = new Vector3d();
    private final Matrix3d m = new Matrix3d();

    /**
     * @param thigh from the hip to the knee along X, signed
     * @param shinX from the knee to the foot with the knee straight, along X (signed) ...
     * @param shinY ... and Y (an ankle bends it)
     * @param foot where the foot goes, from the hip; out of reach, the leg stretches toward it
     * @param pole which way the knee points
     */
    public void solve(double thigh, double shinX, double shinY, Vector3d foot, Vector3d pole) {
        double a = Math.abs(thigh), b = Math.hypot(shinX, shinY), far = Math.max(1.0E-6, foot.length());
        d.set(foot).div(far);
        double dist = Math.max(Math.abs(a - b) + 0.02 * (a + b), Math.min(0.995 * (a + b), far));
        u.set(pole).fma(-pole.dot(d), d);
        if (u.lengthSquared() < 1.0E-8) u.set(Math.abs(d.y) < 0.9 ? 0 : 1, Math.abs(d.y) < 0.9 ? 1 : 0, 0).fma(-(Math.abs(d.y) < 0.9 ? d.y : d.x), d);
        u.normalize();
        double cos = Math.max(-1, Math.min(1, (a * a + dist * dist - b * b) / (2 * a * dist)));
        k.set(d).mul(cos).fma(Math.sqrt(1 - cos * cos), u);
        s.set(d).mul(dist).fma(-a, k).div(b);
        y.set(u).fma(-u.dot(k), k);
        if (y.lengthSquared() < 1.0E-10) y.set(d).fma(-d.dot(k), k);
        y.normalize();
        k.mul(Math.signum(thigh)); // now the hip's X axis
        k.cross(y, z);
        m.setColumn(0, k).setColumn(1, y).setColumn(2, z);
        m.getNormalizedRotation(hip);
        knee = Math.atan2(s.dot(y), s.dot(k)) - Math.atan2(shinY, shinX);
    }

    /** {@code angle} moved by whole turns to within half a turn of {@code by}. */
    public static double near(double angle, double by) {
        return by + Math.IEEEremainder(angle - by, Math.PI * 2);
    }
}
