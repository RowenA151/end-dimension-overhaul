package io.github.rowena151.endoverhaul.lift;

/**
 * The Gravity Lift's numbers, free of Minecraft types: how far a pad's column reaches, what speed carries an entity at
 * each height in it, and how its speed eases toward that. Also the End Rod light column's slow fall.
 */
public final class LiftMath {
    private LiftMath() {}

    /** Blocks a pad's column can reach: its base reach, plus some per End Rod set on its sides, never past the cap. */
    public static int reach(int base, int perRod, int rods, int max) {
        return Math.max(0, Math.min(max, base + perRod * Math.max(0, rods)));
    }

    /**
     * The free height of a column: {@code reach} blocks, cut at the first blocked one. {@code blockedAt} is the first
     * blocked offset above the pad (1 = the block right on top), or a value past {@code reach} for none.
     */
    public static int height(int reach, int blockedAt) {
        return Math.max(0, Math.min(reach, blockedAt - 1));
    }

    /**
     * Where an entity hovers in a column: its head just under the top. {@code top} is the column's top as a world y
     * (the bottom of the first blocked block, or the reach), {@code entityHeight} the entity's height.
     */
    public static double hoverFeet(double top, double entityHeight, double clearance) {
        return top - entityHeight - clearance;
    }

    /**
     * The vertical speed the lift aims for: down at {@code sink} while crouching; otherwise up at {@code rise}, easing to
     * nothing over the last {@code ease} blocks below the hover height, and gently back down if above it.
     */
    public static double targetSpeed(double feet, double hover, double rise, double sink, double ease, boolean crouching) {
        if (crouching) return -sink;
        double gap = hover - feet;
        if (ease <= 0) return gap > 0 ? rise : 0.0;
        double t = gap / ease;
        return rise * Math.max(-0.5, Math.min(1.0, t));
    }

    /** Last tick's speed before gravity and drag took their share: what the lift set, roughly. */
    public static double undoGravity(double vy, double gravity, double drag) {
        return drag <= 0 ? vy : vy / drag + gravity;
    }

    /** One tick of easing toward the target: at most {@code accel} blocks/tick closer. */
    public static double step(double vy, double target, double accel) {
        double d = target - vy;
        if (Math.abs(d) <= accel) return target;
        return vy + Math.copySign(accel, d);
    }

    /** True when a pad's stored XP pays one more drain: one point every {@code drainTicks} ticks of carrying. */
    public static boolean drains(long carriedTicks, int drainTicks) {
        return drainTicks > 0 && carriedTicks > 0 && carriedTicks % drainTicks == 0;
    }

    /** An End Rod line counts as a light column at this many rods or more. */
    public static boolean isLightColumn(int rods, int min) {
        return min > 0 && rods >= min;
    }

    /** A fall slowed by a light column: never faster down than {@code maxFall}; rising is left alone. */
    public static double slowFall(double vy, double maxFall) {
        return vy < -maxFall ? -maxFall : vy;
    }
}
