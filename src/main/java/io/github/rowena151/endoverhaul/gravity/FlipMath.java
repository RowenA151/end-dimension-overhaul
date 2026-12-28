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
     * One tick of an entity's upward speed while its gravity is flipped: never over {@code cap} blocks a tick (0: no cap), and
     * a fall faster than 0.8 of {@link #fast} (over a jump off the ceiling, Jump Boost II too) loses {@code brake} of its speed, so that a field stops a long drop before the
     * faller runs out of its far end. Run by whichever side moves the entity: a player's own client.
     */
    public static double speed(double up, double cap, double brake) {
        if (cap > 0 && up > cap) return cap;
        return up < -0.8 * fast(cap) ? up * (1 - brake) : up;
    }

    /**
     * How fast a beam on its side carries someone with {@code left} blocks of it still to go: {@code top} blocks a tick, and
     * over the last few blocks slower and slower, down to a drift, so they drop where it ends.
     */
    public static double push(double left, double top) {
        return Math.min(top, 0.08 + 0.12 * Math.max(0, left));
    }

    /**
     * One tick of an Elytra glide while gravity pulls up with {@code pull} (over 0): vanilla's glide turned upside down, so
     * looking up is the dive that gathers speed and looking down spends it to sink. (vx, vy, vz) is the speed so far and
     * (lx, ly, lz) the unit way the glider looks. The field itself never lifts faster than {@code cap} blocks a tick (0: no
     * limit), but takes nothing off a glider who came in faster.
     */
    public static double[] glide(double vx, double vy, double vz, double lx, double ly, double lz, double pull, double cap) {
        double flat = Math.sqrt(lx * lx + lz * lz), speed = Math.sqrt(vx * vx + vz * vz), level = flat * flat;
        double x = vx, y = -vy, z = vz; // y counts down from here to the end
        y += pull * (-1.0 + level * 0.75);
        if (flat > 0) {
            double ax = lx / flat, az = lz / flat;
            if (y < 0) {
                double turned = y * -0.1 * level;
                x += ax * turned;
                y += turned;
                z += az * turned;
            }
            if (ly < 0) {
                double spent = speed * -ly * 0.04;
                x -= ax * spent;
                y += spent * 3.2;
                z -= az * spent;
            }
            x += (ax * speed - x) * 0.1;
            z += (az * speed - z) * 0.1;
        }
        double up = -y * 0.98;
        if (cap > 0) up = Math.min(up, Math.max(cap, vy));
        return new double[] {x * 0.99, up, z * 0.99};
    }

    /** How far {@code n} crystal blocks together lighten: {@code one} reaches {@code base} blocks, {@code full} of them {@code most}. */
    public static double lightReach(int n, double base, double most, int full) {
        if (n <= 0) return 0;
        double share = full <= 1 ? 1 : Math.min(1, (n - 1) / (full - 1.0));
        return base + (Math.max(base, most) - base) * share;
    }

    /** The way from a point to the nearest part of the block at (bx, by, bz), squared. */
    public static double toBlock(double x, double y, double z, int bx, int by, int bz) {
        double dx = Math.max(0, Math.max(bx - x, x - bx - 1)), dy = Math.max(0, Math.max(by - y, y - by - 1)), dz = Math.max(0, Math.max(bz - z, z - bz - 1));
        return dx * dx + dy * dy + dz * dz;
    }

    /** What counts as fast in a field whose lift is capped at {@code cap}. */
    private static double fast(double cap) {
        return Math.max(cap, 0.9);
    }

    /** The ticks gravity takes to turn over: {@code easeTicks}, but a quarter of it for someone falling in fast. */
    public static int easeTicks(double up, double cap, int easeTicks) {
        return up < -fast(cap) ? Math.max(1, easeTicks / 4) : easeTicks;
    }

    /** One tick of easing the modifier toward {@link #FULL} ({@code flipped}) or 0; a full turn takes {@code easeTicks}. */
    public static double ease(double now, boolean flipped, int easeTicks) {
        double step = Math.abs(FULL) / Math.max(1, easeTicks), target = flipped ? FULL : 0.0;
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

    /**
     * The bottom of a rider's box under a mount that stands on a ceiling: the seat it would have on the ground, mirrored in the
     * mount's box. {@code riderY} is where the ground seat puts the rider's feet.
     */
    public static double hangingRider(double mountY, double mountHeight, double riderY, double riderHeight) {
        return mountY + mountHeight - (riderY - mountY) - riderHeight;
    }

    /** How many times its bare size {@code veins} veined blocks make a field: 1 with none, {@code 1 + boost} at {@code full} of them or more. */
    public static double veinScale(int veins, int full, double boost) {
        return 1 + boost * Math.min(1.0, Math.max(0, veins) / (double) Math.max(1, full));
    }

    /** Field size scaled by the dragon's life: full where life is 1, {@code quietScale} where it is 0. */
    public static double lifeScale(double life, double quietScale) {
        double l = Math.max(0, Math.min(1, life));
        return quietScale + (1 - quietScale) * l;
    }
}
