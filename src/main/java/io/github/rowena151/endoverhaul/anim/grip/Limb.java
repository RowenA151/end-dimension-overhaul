package io.github.rowena151.endoverhaul.anim.grip;

import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Moves the end of a jointed leg to another spot from wherever its clip has it: the knee opens or closes in the plane it is
 * already bent in, then the whole leg swings at the hip. Any leg, any pose; a foot that stays where it is changes nothing. Pure.
 */
public final class Limb {
    /** The turns to lay on, in the space the points are in: the knee's about the knee (first), the hip's about the hip. */
    public final Quaterniond knee = new Quaterniond(), hip = new Quaterniond();

    private final Vector3d u = new Vector3d(), v = new Vector3d(), n = new Vector3d(), t = new Vector3d();

    /** {@code hinge}: the unit axis the knee closes about when the leg is straight and doesn't show it (knee forward: +x on a model that looks to -z). */
    public void solve(Vector3d hipAt, Vector3d kneeAt, Vector3d end, Vector3d to, Vector3d hinge) {
        u.set(hipAt).sub(kneeAt);
        v.set(end).sub(kneeAt);
        double a = u.length(), b = v.length(), d = Math.max(Math.abs(a - b) + 0.05 * (a + b), Math.min(0.998 * (a + b), hipAt.distance(to)));
        u.cross(v, n).div(a * b).fma(0.1, hinge).normalize();
        double now = Math.acos(clamp(u.dot(v) / (a * b))), then = Math.acos(clamp((a * a + b * b - d * d) / (2 * a * b)));
        knee.setAngleAxis(then - now, n.x, n.y, n.z);
        knee.transform(t.set(v)).add(kneeAt).sub(hipAt);
        u.set(to).sub(hipAt);
        hip.rotationTo(t, u);
    }

    private static double clamp(double v) {
        return Math.max(-1, Math.min(1, v));
    }
}
