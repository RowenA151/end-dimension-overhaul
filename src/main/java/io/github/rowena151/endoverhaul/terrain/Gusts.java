package io.github.rowena151.endoverhaul.terrain;

/**
 * The gusts of the End's wind over the open land (Dec 22): fronts that cross it downwind, with lulls between. Pure maths of
 * place and time, the same for everyone who stands there, so what is seen and what is heard always agree.
 */
public final class Gusts {
    private Gusts() {}

    private static final Simplex NOISE = new Simplex(0x76F988DA831153B5L);

    /**
     * How hard it blows at (x, z), 0 in a lull to 1 at a gust's height, {@code wind} the way it blows (an angle), {@code front} the
     * blocks a gust's front moves downwind in a tick, {@code period} the ticks from one gust to the next, roughly.
     */
    public static double strength(double x, double z, double time, double wind, double front, double period) {
        double along = x * Math.cos(wind) + z * Math.sin(wind), across = -x * Math.sin(wind) + z * Math.cos(wind);
        // folded, so the noise stays exact in an old world or far out
        double phase = ((time - along / front) / period) % 4096;
        double t = Math.max(0, Math.min(1, (NOISE.noise(phase, across / 160 % 4096) + 0.1) / 0.6));
        return t * t * (3 - 2 * t);
    }
}
