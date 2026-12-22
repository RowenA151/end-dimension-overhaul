package io.github.rowena151.endoverhaul.terrain;

import io.github.rowena151.endoverhaul.ground.GroundMath;
import java.util.SplittableRandom;

/**
 * A wind-worn stack of End Stone (Dec 22): a flared foot, a waist the wind has cut thin and a broad cap that juts out
 * downwind, in level beds that line up from one stack to the next. The End's wind always blows one way, so the caps of a
 * whole land lean alike. Pure maths (no Minecraft types): the same roll gives the same stack on any world-gen thread.
 */
public final class WindStack {
    private static final long BED_SALT = 0x428A2F98D728AE22L;

    /** Blocks over the foot, the cap's thickness included. */
    public final int height;
    private final int cap;
    private final double foot, waist, capR, waistAt, windX, windZ, lean, p1, p2;

    public WindStack(long roll, int height, double wind) {
        SplittableRandom r = new SplittableRandom(roll);
        this.height = Math.max(4, height);
        double grown = Math.min(1, this.height / 16.0);
        foot = 1.5 + 1.1 * grown + 0.4 * r.nextDouble();
        waist = 0.75 + 0.45 * grown + 0.25 * r.nextDouble();
        capR = 1.7 + 1.2 * grown + 0.5 * r.nextDouble();
        cap = 2 + (int) Math.round(1.4 * grown * r.nextDouble());
        waistAt = 0.55 + 0.2 * r.nextDouble();
        lean = (0.5 + 0.7 * r.nextDouble()) * grown;
        windX = Math.cos(wind);
        windZ = Math.sin(wind);
        p1 = r.nextDouble() * Math.PI * 2;
        p2 = r.nextDouble() * Math.PI * 2;
    }

    /** Farthest the stack reaches from its middle, sideways. */
    public double reach() {
        return Math.max(foot, capR * 1.3 + lean + 0.5) * 1.15 + 1;
    }

    /** Radius at {@code k} blocks up (0 the first block over the ground), before the cap's stretch downwind. */
    public double radius(int k) {
        if (k < 0) return foot + 0.3 * Math.min(3, -k);
        int body = height - cap;
        if (k >= body) return k == height - 1 && cap > 1 ? capR * 0.72 : k == body ? capR * 0.88 : capR;
        double t = k / (double) Math.max(1, body), u = Math.min(1, t / waistAt);
        double r = waist + (foot - waist) * (1 - u) * (1 - u);
        // under the cap the rock flares out again to carry it
        if (t > waistAt) r += (capR * 0.6 - waist) * Math.pow((t - waistAt) / (1 - waistAt), 3);
        return r;
    }

    /** Whether the stack holds rock at offset (dx, dz) from its middle column, {@code k} blocks up. */
    public boolean rock(int dx, int k, int dz) {
        if (k >= height) return false;
        double r = radius(k), up = Math.max(0, k) / (double) height, x = dx - windX * lean * up, z = dz - windZ * lean * up;
        if (k >= height - cap) { // the cap reaches out downwind and is worn back upwind
            double along = x * windX + z * windZ, across = -x * windZ + z * windX;
            along = along > 0 ? along / 1.3 : along / 0.85;
            x = along;
            z = across;
        }
        double d = Math.sqrt(x * x + z * z);
        if (d < 0.75) return true; // the core runs unbroken from foot to cap
        double a = Math.atan2(z, x);
        return d < r * (1 + 0.1 * Math.cos(3 * a + p1) + 0.07 * Math.cos(5 * a + p2));
    }

    /** Whether height {@code y} is one of the worn beds, level across the land (they drift a block over {@code 40}). */
    public static boolean bed(long seed, int x, int y, int z, double share) {
        int d = (int) Math.round(1.2 * GroundMath.noise(seed ^ BED_SALT, x, z, 40));
        return GroundMath.unit(seed ^ BED_SALT, 0, y + d, 0) < share;
    }

    /**
     * Whether offset (dx, dz) lies in the scour behind the stack: a tongue {@code length} blocks long pointing downwind,
     * as wide as the foot where it starts and narrowing to a point.
     */
    public boolean scour(int dx, int dz, double length) {
        double along = dx * windX + dz * windZ, across = Math.abs(-dx * windZ + dz * windX);
        return along > 0 && along < foot + length && across < foot * (1 - along / (foot + length)) + 0.4;
    }
}
