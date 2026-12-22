package io.github.rowena151.endoverhaul.relay;

/** How full a Relay looks: pure maths, so the server (which sends it) and the drawing agree on it. */
public final class RelayFill {
    private RelayFill() {}

    /** A full store. */
    public static final int FULL = 1000;
    /** Corner lamps on the Relay's collar. */
    public static final int LAMPS = 4;

    /** {@code total} of {@code cap} in thousandths: anything stored shows (at least 1), and only a store with no room left is full. */
    public static int of(long total, long cap) {
        if (total <= 0) return 0;
        if (total >= cap) return FULL;
        return (int) Math.max(1, Math.min(FULL - 1, total * FULL / cap));
    }

    /** Lamps lit at {@code fill}: one with anything stored, then one more at each quarter, all of them from three quarters up. */
    public static int lamps(int fill) {
        return fill <= 0 ? 0 : Math.min(LAMPS, 1 + fill * LAMPS / FULL);
    }

    /** How high the light stands in the tank at {@code fill} (thousandths), 0 to 1: a single stack already lifts it off the floor. */
    public static float height(float fill) {
        return fill <= 0 ? 0 : 0.08F + 0.92F * Math.min(1F, fill / FULL);
    }

    /** {@code shown} moved toward {@code fill} over {@code ticks}: quick at first, then settling. */
    public static float ease(float shown, float fill, float ticks) {
        float to = shown + (fill - shown) * (1F - (float) Math.exp(-0.18F * Math.max(0F, ticks)));
        return Math.abs(fill - to) < 0.5F ? fill : to;
    }
}
