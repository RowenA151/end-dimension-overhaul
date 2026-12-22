package io.github.rowena151.endoverhaul.entity;

/**
 * The arithmetic of a ridden Void Drifter's charged leap, free of Minecraft types so it unit tests: how a held jump
 * scales the launch, and how high, how far and how long a launch flies.
 */
public final class DrifterLeap {
    private DrifterLeap() {}

    /**
     * The share of a leap's launch push kept a tick while it is in the air (its fall a tick is config, drifters.leapGravity).
     * The speed it was already going at when it left the tears is not dragged: a leap never slows it.
     */
    public static final double DRAG = 0.98;
    /** The share of its speed a Drifter just down from a leap keeps a tick while it skims on above its own top speed. */
    public static final double GLIDE_FRICTION = 0.97;

    /** Peak height and distance in blocks, and ticks in the air, of a leap that comes back down to where it left. */
    public record Arc(double height, double distance, int ticks) {}

    /**
     * Where the jump bar counts as full. Vanilla's bar peaks at 100 for a single tick (half a second in) and then sinks back
     * to about 80 for as long as jump is held on, so a rider who simply holds it down lets go at about 82.
     */
    public static final int FULL_BAR = 80;

    /** The share of the full launch a jump bar at {@code jumpPower} (0..100) gives: 0.4 for a tap, 1 for a full charge, however long it is held. */
    public static double charge(int jumpPower) {
        return 0.4 + 0.6 * Math.max(0, Math.min(jumpPower, FULL_BAR)) / FULL_BAR;
    }

    /** The upward speed that peaks {@code height} blocks up, falling {@code gravity} a tick (the first tick's fall comes off it at once). */
    public static double launchFor(double height, double gravity) {
        return height <= 0 ? 0 : gravity / 2 + Math.sqrt(gravity * gravity / 4 + 2 * gravity * height);
    }

    /** The next tick's upward and forward speed in the air, falling {@code gravity} a tick. */
    public static double[] fly(double up, double forward, double gravity) {
        return fly(up, forward, gravity, 0.0);
    }

    /**
     * As {@link #fly(double, double, double)}, for a leap taken at {@code carry} blocks a tick: the speed it had on the
     * tears is kept the whole way, and only the launch's own push on top of it fades.
     */
    public static double[] fly(double up, double forward, double gravity, double carry) {
        return new double[] {up - gravity, keep(forward, carry)};
    }

    /** One tick of air drag on a leap's sideways speed {@code v}: what is above {@code carry} fades, {@code carry} itself is kept. */
    public static double keep(double v, double carry) {
        return carry + (v - carry) * DRAG;
    }

    /** The flight of a launch at {@code up} and {@code forward} blocks a tick, over level tears, falling {@code gravity} a tick. */
    public static Arc arc(double up, double forward, double gravity) {
        return arc(up, forward, gravity, 0.0);
    }

    /** The flight of a launch at {@code up} and {@code forward} (on top of {@code carry}, the speed it left the tears at). */
    public static Arc arc(double up, double forward, double gravity, double carry) {
        forward += carry;
        double y = 0, x = 0, peak = 0;
        int ticks = 0;
        while (ticks < 2000) {
            double[] next = fly(up, forward, gravity, carry);
            up = next[0];
            forward = next[1];
            if (up < 0 && y + up <= 0) break; // back on the tears
            y += up;
            x += forward;
            peak = Math.max(peak, y);
            ticks++;
        }
        return new Arc(peak, x, ticks);
    }

    /** Degrees either side of level a rider's look counts as level (riding, one looks a little down), and past which it counts in full. */
    public static final double LEVEL_LOOK = 15.0, FULL_LOOK = 60.0;

    /** How far a look at {@code pitch} degrees (+ down) tips a glide: -1 nose up, 0 level, 1 a full dive. */
    public static double dive(double pitch) {
        double p = Math.max(0.0, Math.min(Math.abs(pitch), FULL_LOOK) - LEVEL_LOOK) / (FULL_LOOK - LEVEL_LOOK);
        return pitch < 0 ? -p : p;
    }

    /** Radians below level a rider's look at {@code pitch} degrees (+ down) takes a swimming Drifter: none within {@link #LEVEL_SWIM}, then easing into the look itself. */
    public static double slant(double pitch) {
        double p = Math.min(Math.abs(pitch), 85.0);
        double s = p <= LEVEL_SWIM ? 0.0 : p >= 2 * LEVEL_SWIM ? p : 2 * (p - LEVEL_SWIM);
        return Math.toRadians(pitch < 0 ? -s : s);
    }

    /** Degrees either side of level a rider's look counts as level when it swims. */
    public static final double LEVEL_SWIM = 12.0;

    /**
     * One tick of a glide, a small slow cousin of the elytra's: it settles to {@code cruise} blocks a tick along {@code yaw}
     * (radians), sinking one block for every {@code ratio} forward. Tipped down ({@code dive} above 0) it steepens and
     * gathers speed, up to {@code diveSpeed} times cruise; tipped up it spends speed to sink less, until it is slow and
     * sinks again. Everything eases, so nothing snaps. Returns the next {x, y, z} speed.
     */
    public static double[] glide(double vx, double vy, double vz, double yaw, double dive, double cruise, double ratio, double diveSpeed) {
        return glide(vx, vy, vz, yaw, dive, cruise, ratio, diveSpeed, Trim.NONE);
    }

    /**
     * What a rider does with a glide besides looking. {@code grip} is how quickly it answers (1 plain, more with a saddle);
     * {@code tuck} above 1 folds the fins once tipped down ({@link #fold}): it plunges, up to that many times faster; {@code brake} (0..1) spreads them
     * against the air: it slows, to set down where it is wanted; {@code swoop} is the share of the speed gathered in a dive
     * that nose up turns into climb (0: it only flattens out).
     */
    public record Trim(double grip, double tuck, double brake, double swoop) {
        public static final Trim NONE = new Trim(1.0, 1.0, 0.0, 0.0);
    }

    /**
     * One tick of an elytra's flight as vanilla flies it (Aileron keeps it so): nose down gathers speed, nose up spends it to
     * climb, and what speed it has it keeps. {@code pitch} in radians, + down; {@code yaw} in radians; {@code grip} is how
     * quickly it turns (1 as an elytra, more with a saddle). Returns {x, y, z} speed.
     */
    public static double[] elytra(double vx, double vy, double vz, double yaw, double pitch, double grip) {
        double turn = Math.min(0.5, 0.1 * grip), fx = -Math.sin(yaw), fz = Math.cos(yaw), level = Math.cos(pitch), h = Math.hypot(vx, vz), lift = level * level;
        double x = vx, y = vy + 0.08 * (-1.0 + lift * 0.75), z = vz;
        if (y < 0 && level > 1.0E-6) {
            double turned = y * -0.1 * lift;
            x += fx * turned;
            y += turned;
            z += fz * turned;
        }
        if (pitch < 0 && level > 1.0E-6) {
            double climb = h * -Math.sin(pitch) * 0.04;
            x -= fx * climb;
            y += climb * 3.2;
            z -= fz * climb;
        }
        return new double[] {(x + (fx * h - x) * turn) * 0.99, y * 0.98, (z + (fz * h - z) * turn) * 0.99};
    }

    /** {@code own}, leant {@code lean} (0..1) of the way towards {@code to}. */
    public static double[] lean(double[] own, double[] to, double lean) {
        double[] v = new double[3];
        for (int i = 0; i < 3; i++) v[i] = own[i] + (to[i] - own[i]) * lean;
        return v;
    }

    /** How far (0..1) a sprinting rider's Drifter folds its fins at {@code dive}: level not at all, for a rider who sprinted up to the leap still holds sprint. */
    public static double fold(double dive) {
        return Math.clamp(dive / 0.15, 0.0, 1.0);
    }

    /** As {@link #glide(double, double, double, double, double, double, double, double)}, trimmed. Height a swoop wins is always less than its dive lost. */
    public static double[] glide(double vx, double vy, double vz, double yaw, double dive, double cruise, double ratio, double diveSpeed, Trim trim) {
        double want = cruise * (dive > 0 ? 1 + (diveSpeed - 1) * dive : 1 + 0.4 * dive), ease = Math.min(0.5, 0.08 * trim.grip);
        double fold = trim.tuck > 1.0 ? fold(dive) : 0.0;
        want *= 1 + (trim.tuck - 1) * (0.4 + 0.6 * dive) * fold;
        want *= 1 - 0.65 * trim.brake;
        double spare = Math.hypot(vx, vz) - cruise * 1.1;
        boolean swoops = dive < 0 && spare > 0 && trim.swoop > 0 && trim.brake <= 0;
        if (swoops) ease *= 0.5; // its speed carries it up before it is spent
        double x = vx + (-Math.sin(yaw) * want - vx) * ease, z = vz + (Math.cos(yaw) * want - vz) * ease;
        double speed = Math.hypot(x, z), stall = Math.min(2.0, Math.max(1.0, cruise / Math.max(speed, 1.0E-6)));
        double sink = cruise / Math.max(1.0, ratio) * (dive > 0 ? 1 + 3 * dive : 1 + 0.6 * dive) * stall;
        sink *= 1 + 1.2 * fold;
        if (trim.brake > 0) sink = Math.min(sink, cruise / Math.max(1.0, ratio)); // fins spread: slow, not stalling
        if (swoops) return new double[] {x, vy + (spare * trim.swoop * -dive - vy) * (vy < 0 ? 0.25 : 0.12), z};
        return new double[] {x, vy + (-sink - vy) * 0.1, z};
    }
}
