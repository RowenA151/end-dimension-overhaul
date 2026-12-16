package io.github.rowena151.endoverhaul.entity;

/**
 * The arithmetic of a Breath Grazer's three orbs (left, right, top), free of Minecraft types so it unit tests: the
 * growth stage the client draws, which orb grows back next, and which orb a hit lands nearest.
 */
public final class GrazerOrbs {
    private GrazerOrbs() {}

    public static final int COUNT = 3, LEFT = 0, RIGHT = 1, TOP = 2;
    /** Growth stages: 0 a shrivelled stump, 1 to 9 swelling back over the last part of the regrow time, 10 whole. */
    public static final int FULL = 10;
    /** The share of the regrow time, at its end, over which the orb visibly swells back. */
    public static final double SWELL_SHARE = 0.2;
    /** How small a stump is drawn, as a share of a whole orb. */
    public static final float STUMP_SCALE = 0.22F;
    /** All three orbs whole, packed (4 bits an orb). */
    public static final int ALL_INTACT = FULL | FULL << 4 | FULL << 8;
    /**
     * Where each orb floats from the Grazer's feet, in blocks: to its left, up, and behind it (the pivots of the
     * model's sac_left, sac_right and sac_top bones, a sixteenth of a block a pixel).
     */
    public static final double[][] OFFSETS = {{0.625, 1.0, 1.125}, {-0.656, 0.906, 1.219}, {0.0, 1.219, 1.313}};

    /** The stage of an orb with {@code remaining} of {@code total} regrow ticks left. */
    public static int stage(int remaining, int total) {
        if (remaining <= 0) return FULL;
        double swell = Math.max(1.0, total * SWELL_SHARE);
        if (remaining >= swell) return 0;
        return Math.max(1, Math.min(FULL - 1, 1 + (int) ((FULL - 1) * (1.0 - remaining / swell))));
    }

    /** How large an orb at {@code stage} is drawn, as a share of a whole one. */
    public static float scale(int stage) {
        if (stage >= FULL) return 1.0F;
        return STUMP_SCALE + (1.0F - STUMP_SCALE) * Math.max(0, stage) / FULL;
    }

    /** The stage of orb {@code orb} in a packed value. */
    public static int unpack(int packed, int orb) {
        return packed >> orb * 4 & 15;
    }

    public static int with(int packed, int orb, int stage) {
        return packed & ~(15 << orb * 4) | (stage & 15) << orb * 4;
    }

    /** How many orbs are whole. */
    public static int intact(int packed) {
        int n = 0;
        for (int i = 0; i < COUNT; i++) if (unpack(packed, i) >= FULL) n++;
        return n;
    }

    /** The one orb that grows now: the broken one with the least time left (the first broken), or -1 if all are whole. */
    public static int next(int[] regrow) {
        int best = -1;
        for (int i = 0; i < regrow.length; i++) if (regrow[i] > 0 && (best < 0 || regrow[i] < regrow[best])) best = i;
        return best;
    }

    /**
     * The whole orb nearest a hit: nearest the ray from {@code origin} along {@code dir}, or nearest {@code origin}
     * itself when {@code dir} is null. -1 if none is whole.
     */
    public static int nearest(double[][] orbs, boolean[] whole, double[] origin, double[] dir) {
        int best = -1;
        double bestD = Double.MAX_VALUE;
        double len = dir == null ? 0 : Math.sqrt(dir[0] * dir[0] + dir[1] * dir[1] + dir[2] * dir[2]);
        for (int i = 0; i < orbs.length; i++) {
            if (!whole[i]) continue;
            double x = orbs[i][0] - origin[0], y = orbs[i][1] - origin[1], z = orbs[i][2] - origin[2];
            if (len > 1.0E-9) {
                double t = Math.max(0, (x * dir[0] + y * dir[1] + z * dir[2]) / len);
                x -= dir[0] / len * t;
                y -= dir[1] / len * t;
                z -= dir[2] / len * t;
            }
            double d = x * x + y * y + z * z;
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }
}
