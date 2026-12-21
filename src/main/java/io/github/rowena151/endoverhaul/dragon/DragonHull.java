package io.github.rowena151.endoverhaul.dragon;

/**
 * The dragon's solid body (Rowen's notes 8 and 11: "a hit box and collision, can't go through walls"), as pure maths so
 * it unit tests: one hull over neck and body that moves with block collision, look-ahead probes that pull it up or
 * turn it before a wall, and the stagger a wall hit at charge speed earns. No Minecraft types; {@link DragonCollision}
 * puts it in the world.
 *
 * <p>Headings are vanilla's dragon yaw in degrees: the dragon flies toward {@code (sin yaw, -cos yaw)} (its head sits
 * that way, see {@code EnderDragon.aiStep}), and its right wing toward {@code (cos yaw, sin yaw)}.
 */
public final class DragonHull {
    private DragonHull() {}

    /**
     * The hull's size, already scaled for the dragon's kind and age: {@code length} along its spine, of which
     * {@code nose} lies ahead of the dragon's position; {@code width} across; {@code height} up from its feet.
     */
    public record Dims(double length, double nose, double width, double height) {
        public Dims scaled(double s) {
            return new Dims(length * s, nose * s, width * s, height * s);
        }
    }

    /** An axis-aligned box: {minX, minY, minZ, maxX, maxY, maxZ}. */
    public static double[] box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return new double[] {minX, minY, minZ, maxX, maxY, maxZ};
    }

    /** The heading the dragon flies at {@code yaw}: {x, z}. */
    public static double[] forward(double yawDeg) {
        double r = Math.toRadians(yawDeg);
        return new double[] {Math.sin(r), -Math.cos(r)};
    }

    /** Its right side at {@code yaw}: {x, z}. */
    public static double[] right(double yawDeg) {
        double r = Math.toRadians(yawDeg);
        return new double[] {Math.cos(r), Math.sin(r)};
    }

    /** How many square boxes stand in for the hull: enough that their gaps never let a block corner through. */
    public static int segments(Dims d) {
        if (d.width() <= 0) return 1;
        return Math.max(1, (int) Math.ceil(d.length() / d.width()) + 1);
    }

    /**
     * The hull as a chain of square boxes ({@code width} by {@code width}, {@code height} tall) centred along its spine,
     * from {@code length - nose} behind (x, y, z) to {@code nose} ahead, at heading {@code yaw}. Square boxes keep the
     * chain the same width whichever way it faces, so turning never shrinks it into a gap it cannot fit.
     */
    public static double[][] boxes(double x, double y, double z, double yawDeg, Dims d) {
        int n = segments(d);
        double[] f = forward(yawDeg);
        double half = d.width() / 2.0;
        double back = d.nose() - d.length() + half, front = d.nose() - half;
        if (front < back) front = back = (d.nose() + d.nose() - d.length()) / 2.0;
        double[][] out = new double[n][];
        for (int i = 0; i < n; i++) {
            double t = n == 1 ? 0.5 : i / (double) (n - 1);
            double s = back + (front - back) * t;
            double cx = x + f[0] * s, cz = z + f[1] * s;
            out[i] = box(cx - half, y, cz - half, cx + half, y + d.height(), cz + half);
        }
        return out;
    }

    /** One box around every hull box, grown by {@code margin} on every side. */
    public static double[] bounds(double[][] boxes, double margin) {
        double[] b = box(Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE);
        for (double[] h : boxes)
            for (int k = 0; k < 3; k++) {
                b[k] = Math.min(b[k], h[k] - margin);
                b[k + 3] = Math.max(b[k + 3], h[k + 3] + margin);
            }
        return b;
    }

    /** Whether two boxes overlap (touching faces do not). */
    public static boolean intersects(double[] a, double[] b) {
        return a[0] < b[3] && a[3] > b[0] && a[1] < b[4] && a[4] > b[1] && a[2] < b[5] && a[5] > b[2];
    }

    /**
     * Where its three look-ahead probes start ({@code dragonCollision.probeRays}): the nose, then the right and left wing
     * tips ({@code span / 2} out, at the wings' height {@code wingUp} above its feet). Each is {x, y, z}. With fewer than 3
     * rays only the nose is probed.
     */
    public static double[][] probeOrigins(double x, double y, double z, double yawDeg, Dims d, double span, double wingUp, int rays) {
        double[] f = forward(yawDeg), r = right(yawDeg);
        double midY = y + d.height() / 2.0;
        double[] nose = {x + f[0] * d.nose(), midY, z + f[1] * d.nose()};
        if (rays < 3) return new double[][] {nose};
        double h = span / 2.0;
        return new double[][] {nose, {x + r[0] * h, y + wingUp, z + r[1] * h}, {x - r[0] * h, y + wingUp, z - r[1] * h}};
    }

    /**
     * Which way the probes look: along its flight if it is moving (more than {@code minSpeed} blocks a tick across),
     * else where it faces. {x, z}, unit length.
     */
    public static double[] probeHeading(double vx, double vz, double yawDeg, double minSpeed) {
        double h = Math.sqrt(vx * vx + vz * vz);
        if (h > minSpeed) return new double[] {vx / h, vz / h};
        return forward(yawDeg);
    }

    /** How it steers this tick: climb (blocks/tick added upward), brake (share of its speed across lost), turn (degrees
     *  of heading swing added), and whether its wings tuck. */
    public record Steer(double lift, double brake, double turn, boolean tuck) {
        public static final Steer NONE = new Steer(0, 0, 0, false);

        public boolean any() {
            return lift != 0 || brake != 0 || turn != 0 || tuck;
        }
    }

    /**
     * Its look-ahead response (the probes: nose, right wing, left wing, and a nose probe {@code climbCheck} higher, each
     * the share of its length that is clear, 1 when nothing is hit). A hit pulls it up and slows it, more the closer the
     * wall ({@code pullUp}, {@code brake} at a wall right ahead); a wing-tip hit tucks the wings; a wall too tall to climb
     * over (the high probe hit too) turns it toward the clearer wing at up to {@code turnRate} degrees a tick.
     */
    public static Steer steer(double nose, double right, double left, double over, double pullUp, double brake, double turnRate) {
        double near = Math.min(nose, Math.min(right, left));
        if (near >= 1.0) return Steer.NONE;
        double u = clamp01(1.0 - near);
        boolean tuck = right < 1.0 || left < 1.0;
        double turn = 0;
        if (nose < 1.0 && over < 1.0) {
            // climbing will not clear it: swing toward the side with more room (right is clockwise, +yaw)
            double side = right == left ? 1.0 : Math.signum(right - left);
            turn = side * turnRate * u;
        } else if (nose >= 1.0 && right != left) {
            // only a wing grazes something: ease away from that side
            turn = Math.signum(right - left) * turnRate * 0.5 * u;
        }
        return new Steer(pullUp * u, brake * u, turn, tuck);
    }

    /**
     * Whether a wall hit staggers it: it was ramming (a charge or a dive), it was flying across faster than
     * {@code staggerSpeed} blocks a tick, and the hull was stopped across (it lost at least half of that speed).
     */
    public static boolean staggers(boolean ramming, double wantX, double wantZ, double gotX, double gotZ, double staggerSpeed) {
        if (!ramming) return false;
        double want = Math.sqrt(wantX * wantX + wantZ * wantZ);
        if (want <= staggerSpeed) return false;
        double got = Math.sqrt(gotX * gotX + gotZ * gotZ);
        return got < want * 0.5;
    }

    /**
     * Its stuck count after this tick: it wanted to move across more than {@code minWant} blocks but got under a fifth of
     * it, so the count grows; any real progress clears it.
     */
    public static int stuckTicks(int before, double want, double got, double minWant) {
        if (want <= minWant) return Math.max(0, before - 1);
        return got < want * 0.2 ? before + 1 : 0;
    }

    private static double clamp01(double v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }
}
