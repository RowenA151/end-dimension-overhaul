package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.terrain.CaveSites;

/**
 * How one Drowned Reliquary lies: pure numbers from its breach's site. It is told in its own frame: {@code v} runs from the
 * gallery's broken end, by the catch pool, through the gallery to the well hall and the vault's apse; {@code u} runs across it
 * (0 down the gallery's middle); y counts from the floor block. The carvers' room and the old door lie at u over 0, the
 * room of the last ones at u under 0, and {@link #side} says which hand that is in the world.
 *
 * @param x     the world column of (u 0, v 0)
 * @param floor the world y of the floor block
 * @param dir   which way v runs: 0 +x, 1 +z, 2 -x, 3 -z
 * @param side  1 or -1: u is {@code side} times v's clockwise neighbour
 * @param bays  bays of niches down the gallery, {@link #BAY} blocks each
 * @param r     the well hall's inner radius
 */
public record ReliquaryPlan(int x, int floor, int z, int dir, int side, int bays, int r, int sink, Ground ground, long seed) {
    /** How the well hall's floor lies. */
    public enum Ground {
        /** Two steps down to the well all round, cut through level with each door. */
        STEPS,
        /** The side toward the last ones' room has sunk, in broken shelves with tears in the lowest. */
        SUNK,
        /** A ring of standing tears, bridged at the four ways and here and there by a fallen plate. */
        MOAT
    }

    public static final int BAY = 4;
    /** Reach of the frame: what is built lies in u -{@link #left} to {@link #right}, v {@link #BACK} to {@link #front}, y {@link #DOWN} to {@link #UP}. */
    public static final int BACK = -9, DOWN = -26, UP = 19;
    private static final int[] DX = {1, 0, -1, 0}, DZ = {0, 1, 0, -1};

    public static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    /** The reliquary of breach {@code s}, its way in toward the catch pool. */
    public static ReliquaryPlan of(CaveSites.Site s, int sink, int baysMin, int baysMax, int r) {
        long h = mix(s.seed() ^ 0x5E11C4L);
        int dir = dir(s);
        double[] c = CaveSites.slabCentre(s);
        // clear of a fall from the Throat, and at the slab's rim or a little inside it
        int from = (int) Math.ceil(Math.max(CaveSites.slabRadius(s) - 3, s.rx() + 1.5));
        return new ReliquaryPlan((int) Math.floor(c[0]) + DX[dir] * from, CaveSites.slabTop(s) - sink, (int) Math.floor(c[1]) + DZ[dir] * from, dir, (h & 1) == 0 ? 1 : -1,
                baysMin + (int) Math.floorMod(h >>> 8, (long) (baysMax - baysMin + 1)), r, sink, Ground.values()[(int) Math.floorMod(h >>> 24, 3L)], h);
    }

    /** Which way it runs from its breach: away from the Throat's phase, squared to the blocks. */
    static int dir(CaveSites.Site s) {
        return Math.floorMod(Math.round((s.ph() + Math.PI) / (Math.PI / 2)), 4);
    }

    /** The bearing it lies on from the landing slab's middle. */
    public static double bearing(CaveSites.Site s) {
        return dir(s) * Math.PI / 2;
    }

    /** The well hall's middle, where the core stands. */
    public int hall() {
        return bays * BAY + 3 + r;
    }

    public int front() {
        return hall() + r + 13;
    }

    public int left() {
        return r + 21;
    }

    public int right() {
        return r + 21;
    }

    public int wx(int u, int v) {
        return x + DX[dir] * v + DX[dir + 1 & 3] * u * side;
    }

    public int wz(int u, int v) {
        return z + DZ[dir] * v + DZ[dir + 1 & 3] * u * side;
    }

    public int u(int wx, int wz) {
        return ((wx - x) * DX[dir + 1 & 3] + (wz - z) * DZ[dir + 1 & 3]) * side;
    }

    public int v(int wx, int wz) {
        return (wx - x) * DX[dir] + (wz - z) * DZ[dir];
    }

    /** A steady roll in [0, 1) for a block of the frame. */
    double roll(int u, int y, int v, int salt) {
        return (mix(seed ^ (u + 64L) << 40 ^ (y + 64L) << 20 ^ (v + 64L) ^ salt * 0x9E3779B97F4A7C15L) >>> 11) * 0x1.0p-53;
    }

    /** The bay whose roof came down after everyone had gone ({@link #roof}'s hole), always one with solid roof on either side. */
    int fallenBay() {
        return 2 + (int) (roll(0, 0, 0, 1) * (bays - 3));
    }

    /**
     * How new the wall at {@code v} is: 0 at the well, where they began with pale stone brought from the island's top, 1 at the
     * end they never finished, cut from the dark rock they had sunk into.
     */
    double age(int v) {
        return Math.max(0, Math.min(1, 1 - (double) v / (bays * BAY)));
    }

    /** The floor's height over y 0 in the gallery: rubble down from the slab where the breach broke in. */
    int gallery(int v) {
        return v < 0 ? sink : Math.max(0, sink - 1 - v / 2);
    }

    /** The floor of the well hall at (u, w), w counted from its middle; {@link Integer#MIN_VALUE} for a block of tears lying level with y 0. */
    int hallFloor(int u, int w) {
        double d = Math.hypot(u, w);
        boolean lane = Math.abs(u) <= 1 || Math.abs(w) <= 1;
        return switch (ground) {
            case STEPS -> lane || d < 6 ? 0 : d < 8.6 ? 1 : 2;
            case SUNK -> {
                if (u >= -2 || d < 3.6) yield 0;
                int down = (int) Math.floor((-u - 2 + 1.3 * Math.sin(w * 0.7 + seed % 7)) / 3.2);
                yield Math.abs(w) <= 1 ? -Math.min(2, (-u - 1) / 4) : -Math.max(0, Math.min(2, down));
            }
            case MOAT -> d >= 5.6 && d < 7.4 && !lane && roll(u >> 1, 0, w >> 1, 2) > 0.16 ? Integer.MIN_VALUE : 0;
        };
    }

    /** The floor of the last ones' room and the way to it: two steps down from the hall. */
    int lastFloor(int u) {
        return ground == Ground.SUNK ? -2 : Math.max(-2, (u + r) / 2);
    }

    /** The middle of the last ones' round room, u (its v is the hall's). */
    public int last() {
        return -(r + 11);
    }

    /** The least v of the carvers' room, nine long; its door is in its middle. */
    public int carvers() {
        return BAY * 2 - 1;
    }
}
