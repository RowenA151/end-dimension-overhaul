package io.github.rowena151.endoverhaul.fx;

/** How a beam, a breath and a wave run and die away: what the server hits by and what the client draws, one and the same. Pure. */
public final class RayMath {
    private RayMath() {}

    /** How much of it is left {@code age} ticks after it was let go: whole for {@code hold} of them, then thinner over {@code fade}. */
    public static double left(double age, double hold, double fade) {
        if (age < 0) return 0;
        if (age <= hold) return 1;
        return fade <= 0 ? 0 : Math.max(0, 1 - (age - hold) / fade);
    }

    /** How far out a wave is, {@code age} ticks after it set out {@code start} from its middle. */
    public static double front(double start, double speed, double age) {
        return start + speed * age;
    }

    /** Where a turning arm points after {@code age} ticks, degrees. */
    public static double angle(double first, double perTick, double age) {
        return first + perTick * age;
    }

    /** Smoothly from 0 at {@code from} to 1 at {@code to}. */
    public static double ease(double from, double to, double x) {
        double t = Math.clamp((x - from) / Math.max(1.0E-6, to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** How far off the nearest point of the line a-b is from p, each {x, y, z}. */
    public static double off(double[] p, double[] a, double[] b) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], len = dx * dx + dy * dy + dz * dz;
        double t = len < 1.0E-9 ? 0 : Math.clamp(((p[0] - a[0]) * dx + (p[1] - a[1]) * dy + (p[2] - a[2]) * dz) / len, 0, 1);
        double x = a[0] + dx * t - p[0], y = a[1] + dy * t - p[1], z = a[2] + dz * t - p[2];
        return Math.sqrt(x * x + y * y + z * z);
    }
}
