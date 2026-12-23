package io.github.rowena151.endoverhaul.anim.motion;

/**
 * How the Threshold Keeper's limbs show who moves them (entity/KeeperCrew), laid over its clips: each limb with one of the
 * crew in it jerks by itself now and then, and one whose mover has just got out hangs and swings until the others have it.
 * Pure: seconds in, degrees out.
 */
public final class CrewMotion {
    private CrewMotion() {}

    /** Limbs, and about how many seconds lie between one's jerks: none keeps time with another. */
    public static final int LEFT = 0, RIGHT = 1, HIPS = 2;
    private static final float[] EVERY = {2.7F, 3.4F, 4.3F};
    private static final float JERK = 0.55F;

    /** -1 to 1: how far {@code limb} is jerked at {@code t}: in a tenth of a second, and shaken off in half of one. */
    public static float jerk(float t, int seed, int limb) {
        float every = EVERY[limb], at = t / every + ((seed >>> limb * 5) & 31) / 31F;
        int n = (int) Math.floor(at);
        int h = (n * 0x9E3779B9) ^ (seed * 31 + limb * 7919);
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        if ((h & 3) == 0) return 0; // sometimes it lets one go by
        float u = ((at - n) * every - (h >>> 8 & 255) / 255F * (every - JERK)) / JERK;
        if (u <= 0 || u >= 1) return 0;
        float shape = u < 0.18F ? u / 0.18F : (float) (Math.cos((u - 0.18F) * 11) * Math.pow(1 - (u - 0.18F) / 0.82F, 2));
        return (h >>> 20 & 1) == 0 ? shape : -shape;
    }

    /** 0 to 1: how slack a limb hangs {@code t} seconds after its mover got out, for {@code whole} seconds in all. */
    public static float slack(float t, float whole) {
        if (t < 0 || t >= whole || whole <= 0) return 0;
        float in = Math.min(1, t / 0.18F), out = Math.min(1, (whole - t) / 0.3F);
        return in * in * (3 - 2 * in) * out * out * (3 - 2 * out);
    }

    /** Degrees a slack limb swings, {@code t} seconds after it dropped: wide at first, then dying away. */
    public static float swing(float t) {
        return t < 0 ? 0 : (float) (34 * Math.exp(-1.5 * t) * Math.sin(t * 6.2));
    }
}
