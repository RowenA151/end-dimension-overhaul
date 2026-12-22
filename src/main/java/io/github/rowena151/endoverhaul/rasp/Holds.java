package io.github.rowena151.endoverhaul.rasp;

/**
 * Where a Rasp's body lies, as pure vectors ({x, y, z}): on the block face it clings to, or on the back of whoever carries
 * it. Free of Minecraft types, so it unit tests.
 */
public final class Holds {
    private Holds() {}

    /** A place to lie: the point its belly touches, the way up from there, and the way its head points. */
    public record Lie(double[] at, double[] up, double[] ahead) {}

    /**
     * On a player's back. {@code lean} is how far the body is tipped forward from standing, degrees: 0 upright, 90 lying flat
     * as in a glide. {@code yaw} is the body's, Minecraft's way (0 south, 90 west).
     */
    public static Lie onBack(double x, double y, double z, double yaw, double lean, double along, double off) {
        double t = Math.toRadians(lean), a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a), c = Math.cos(t), s = Math.sin(t);
        double[] spine = {s * fx, c, s * fz}, out = {-c * fx, s, -c * fz};
        return new Lie(new double[] {x + spine[0] * along + out[0] * off, y + spine[1] * along + out[1] * off, z + spine[2] * along + out[2] * off}, out, spine);
    }

    /** A point on the cubic curve a, b, c, d at t (0 to 1). */
    public static double curve(double a, double b, double c, double d, double t) {
        double u = 1 - t;
        return u * u * u * a + 3 * u * u * t * b + 3 * u * t * t * c + t * t * t * d;
    }

    /** {@code v} without its part along {@code n} (both of length 1), at length 1; {@code or} when nothing is left. */
    public static double[] flat(double[] v, double[] n, double[] or) {
        double k = v[0] * n[0] + v[1] * n[1] + v[2] * n[2];
        double x = v[0] - k * n[0], y = v[1] - k * n[1], z = v[2] - k * n[2], l = Math.sqrt(x * x + y * y + z * z);
        return l < 1e-4 ? or : new double[] {x / l, y / l, z / l};
    }
}
