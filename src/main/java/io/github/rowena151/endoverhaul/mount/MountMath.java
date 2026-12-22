package io.github.rowena151.endoverhaul.mount;

/** Pure handling maths for ridden mounts (no Minecraft types, so it unit tests and ports cheaply). */
public final class MountMath {
    private MountMath() {}

    /** {@code degrees} wrapped into [-180, 180). */
    public static float wrap(float degrees) {
        float d = degrees % 360.0F;
        if (d >= 180.0F) d -= 360.0F;
        if (d < -180.0F) d += 360.0F;
        return d;
    }

    /**
     * One tick of a mount turning toward its rider's heading: a share {@code ease} of the angle left, but never more than
     * {@code maxStep} degrees, so a long turn runs at the mount's turn rate and eases out at the end rather than stopping
     * dead. Within a hundredth of a degree it snaps on.
     */
    public static float turn(float current, float target, float maxStep, float ease) {
        float left = wrap(target - current);
        if (Math.abs(left) < 0.01F) return target;
        float step = Math.max(-maxStep, Math.min(maxStep, left * ease));
        return current + step;
    }

    /** How far {@code v} is from {@code from} (0) to {@code full} (1), held within them. */
    public static double share(double v, double from, double full) {
        if (full <= from) return v >= full ? 1.0 : 0.0;
        return Math.max(0.0, Math.min(1.0, (v - from) / (full - from)));
    }

    /** One tick of easing {@code current} toward {@code target} by the share {@code ease} (pitch and the like). */
    public static float ease(float current, float target, float ease) {
        return current + (target - current) * ease;
    }
}
