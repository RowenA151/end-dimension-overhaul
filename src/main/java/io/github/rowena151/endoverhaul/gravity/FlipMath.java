package io.github.rowena151.endoverhaul.gravity;

/**
 * The Upfall flip's numbers, free of Minecraft types: what a field holds, how the gravity modifier eases over, and how far
 * the camera has rolled.
 */
public final class FlipMath {
    private FlipMath() {}

    /** The gravity modifier (ADD_MULTIPLIED_TOTAL) at full flip: gravity times (1 + this) = gravity reversed. */
    public static final double FULL = -2.0;

    /**
     * Whether a point (dx, dy, dz from the cluster's block centre) lies in a field hanging under the cluster: within
     * {@code radius} sideways and from the cluster down to {@code depth} below it.
     */
    public static boolean inField(double dx, double dy, double dz, double radius, double depth) {
        if (radius <= 0 || depth <= 0) return false;
        return dy <= 0.5 && dy >= -depth && dx * dx + dz * dz <= radius * radius;
    }

    /** One tick of easing the modifier toward its target (0 or {@link #FULL}) over {@code easeTicks}. */
    public static double ease(double now, boolean flipped, int easeTicks) {
        double target = flipped ? FULL : 0.0;
        double step = Math.abs(FULL) / Math.max(1, easeTicks);
        double d = target - now;
        if (Math.abs(d) <= step) return target;
        return now + Math.copySign(step, d);
    }

    /** The camera's roll in degrees toward 180 (flipped) or 0, one tick at a time over {@code rollTicks}. */
    public static float roll(float now, boolean flipped, int rollTicks) {
        float target = flipped ? 180F : 0F;
        float step = 180F / Math.max(1, rollTicks);
        float d = target - now;
        if (Math.abs(d) <= step) return target;
        return now + Math.copySign(step, d);
    }

    /** A flipped entity's eye height: as far from its box's bottom as its eye normally is from the top. */
    public static float flippedEye(float height, float eye) {
        return Math.max(0F, height - eye);
    }

    /** Field size scaled by the dragon's life: full where life is 1, {@code quietScale} where it is 0. */
    public static double lifeScale(double life, double quietScale) {
        double l = Math.max(0, Math.min(1, life));
        return quietScale + (1 - quietScale) * l;
    }
}
