package io.github.rowena151.endoverhaul.gravity;

/**
 * The Upfall flip's numbers, free of Minecraft types: what a field holds, how the gravity modifier eases over, and how far
 * the camera has rolled.
 */
public final class FlipMath {
    private FlipMath() {}

    /** The gravity modifier (ADD_MULTIPLIED_TOTAL) at full flip: gravity times (1 + this) = gravity reversed. */
    public static final double FULL = -2.0;

    /** The modifier while an entity rises as fast as a field lets it: next to no gravity, still turned over. */
    public static final double COAST = -1.1;

    /**
     * How far along a field a point lies: (dx, dy, dz) from the crystal's block centre, (fx, fy, fz) the unit way the
     * crystal points. 0 at the crystal, positive in front of it, negative behind it.
     */
    public static double along(double dx, double dy, double dz, int fx, int fy, int fz) {
        return dx * fx + dy * fy + dz * fz;
    }

    /**
     * Whether a point lies in the field of a crystal pointing (fx, fy, fz): a round column {@code radius} wide that starts
     * at the crystal and runs {@code length} blocks the way it points, reaching {@code behind} blocks back past it.
     */
    public static boolean inField(double dx, double dy, double dz, int fx, int fy, int fz, double radius, double length, double behind) {
        if (radius <= 0 || length <= 0) return false;
        double a = along(dx, dy, dz, fx, fy, fz);
        return a >= -0.5 - Math.max(0, behind) && a <= length && dx * dx + dy * dy + dz * dz - a * a <= radius * radius;
    }

    /**
     * What the modifier aims for: 0 out of a field, {@link #FULL} in one, {@link #COAST} once rising at {@code cap} blocks a
     * tick (0: no cap). Someone falling in half as fast again as that is pulled up {@code brake} times as hard, so that a
     * field catches a long drop before they run out of its far end, and a mere bob at its top is left alone.
     */
    public static double aim(boolean flipped, double rise, double cap, double brake) {
        if (!flipped) return 0.0;
        if (cap > 0 && rise > cap) return COAST;
        return cap > 0 && rise < -1.5 * cap ? -1.0 - Math.max(1.0, brake) : FULL;
    }

    /** One tick of easing the modifier toward {@code target} (see {@link #aim}); a full turn, or a full brake, takes {@code easeTicks}. */
    public static double ease(double now, double target, int easeTicks) {
        double step = Math.max(Math.abs(FULL), Math.max(Math.abs(now), Math.abs(target))) / Math.max(1, easeTicks);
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
