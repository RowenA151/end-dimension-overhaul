package io.github.rowena151.endoverhaul.aberrant;

/**
 * The Aberrant's hunt in plain numbers (audit 2 ticket E), free of Minecraft types so it unit tests: where a blink-strike
 * lands, whether the player stepped out of it, what a dazed Aberrant takes, and how its shriek's wail rises.
 */
public final class AberrantRules {
    private AberrantRules() {}

    /**
     * Bearings tried for a blink's landing spot, in degrees off straight behind the target: behind first, then its
     * flanks, then (last) in front. Every one is telegraphed the same way, so none is unfair.
     */
    public static final int[] TURNS = {0, 40, -40, 80, -80, 120, -120, 180};

    /**
     * The spot {@code dist} blocks behind a target at ({@code tx}, {@code tz}) facing {@code yawDeg} (Minecraft yaw:
     * 0 faces +Z, 90 faces -X), turned {@code turnDeg} round it. Returns {x, z}.
     */
    public static double[] behind(double tx, double tz, float yawDeg, double dist, double turnDeg) {
        double a = Math.toRadians(yawDeg + 180.0 + turnDeg);
        // Minecraft's look vector on the ground: (-sin yaw, cos yaw).
        return new double[] {tx - Math.sin(a) * dist, tz + Math.cos(a) * dist};
    }

    /** Whether a target this far away (blocks) is in reach of a blink: close enough to mark, too far to just swing at. */
    public static boolean inBlinkRange(double dist, double min, double max) {
        return dist >= min && dist <= max;
    }

    /**
     * Whether the target stepped out of the strike: after the wind-up it stands farther than {@code reach} from the
     * marked spot ({@code dx, dy, dz} from the spot to the target's feet).
     */
    public static boolean dodged(double dx, double dy, double dz, double reach) {
        return dx * dx + dy * dy + dz * dz > reach * reach;
    }

    /** Damage a hit deals an Aberrant: {@code scale} times as much while it is dazed (a missed blink). */
    public static float damageTaken(float amount, boolean dazed, double scale) {
        return dazed ? (float) (amount * scale) : amount;
    }

    /** Whether a cooldown that last went off at {@code last} has run out at {@code now} (game ticks). */
    public static boolean ready(long now, long last, int cooldown) {
        return now - last >= cooldown;
    }

    /**
     * Pitch of the wail that telegraphs a shriek, {@code left} ticks before it goes off out of {@code windup}: it rises
     * from {@code low} to {@code high}, so the closer it is, the higher.
     */
    public static float wailPitch(int left, int windup, float low, float high) {
        if (windup <= 0) return high;
        float t = 1.0F - Math.max(0, Math.min(windup, left)) / (float) windup;
        return low + (high - low) * t;
    }
}
