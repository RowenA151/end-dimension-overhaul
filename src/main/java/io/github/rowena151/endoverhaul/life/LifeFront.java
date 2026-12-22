package io.github.rowena151.endoverhaul.life;

/**
 * How a change of life crosses the land (pure: no Minecraft types): as a ragged front, not a scatter over every chunk at
 * once. Life comes back out from its source, and draws back toward it when it goes. A front has a centre (the Eyrie or
 * nest, or a placed Heart), the radius it reaches and a speed; each column has its place along the front, pushed about
 * by {@link #ragged} so the edge comes in tongues with loose blocks ahead of it.
 *
 * @param x      the source, in the level's blocks
 * @param z      the source
 * @param radius how far the source's life reaches, blocks
 */
public record LifeFront(double x, double z, double radius) {
    /** How far along the front block (px, pz) lies: from the source outward for life coming back, from the rim inward for life going. */
    public double along(double px, double pz, boolean dying) {
        double d = Math.hypot(px - x, pz - z);
        return dying ? radius - d : d;
    }

    /**
     * Ticks a chunk waits before the front reaches it. Distances repeat every {@code span} blocks, so a wide domain is
     * crossed by several fronts at once and no loaded chunk waits longer than one span takes.
     */
    public long delay(int chunkX, int chunkZ, boolean dying, double blocksPerTick, double span) {
        if (blocksPerTick <= 0 || span <= 0) return 0;
        double a = along(chunkX * 16 + 8, chunkZ * 16 + 8, dying);
        return (long) ((a - span * Math.floor(a / span)) / blocksPerTick);
    }

    /**
     * The chunk's columns (index = x * 16 + z) in the order the front reaches them, its edge ragged over the ground it
     * covers in {@code duration} ticks: a chunk is done in that time, and its neighbours carry the same edge on.
     */
    public int[] order(int chunkX, int chunkZ, boolean dying, double blocksPerTick, long duration) {
        double width = Math.max(4, blocksPerTick * duration - 16);
        double[] at = new double[CatchupPace.COLUMNS];
        Integer[] o = new Integer[CatchupPace.COLUMNS];
        for (int i = 0; i < CatchupPace.COLUMNS; i++) {
            int bx = chunkX * 16 + (i >> 4), bz = chunkZ * 16 + (i & 15);
            at[i] = along(bx + 0.5, bz + 0.5, dying) + width * ragged(bx, bz);
            o[i] = i;
        }
        java.util.Arrays.sort(o, java.util.Comparator.comparingDouble(i -> at[i]));
        int[] out = new int[CatchupPace.COLUMNS];
        for (int i = 0; i < out.length; i++) out[i] = o[i];
        return out;
    }

    /** 0..1: mostly patches some 9 blocks wide, with a little loose scatter; the same for the same block. */
    static double ragged(int bx, int bz) {
        double gx = bx / 9.0, gz = bz / 9.0;
        int x0 = (int) Math.floor(gx), z0 = (int) Math.floor(gz);
        double fx = smooth(gx - x0), fz = smooth(gz - z0);
        double a = hash(x0, z0, 1) * (1 - fx) + hash(x0 + 1, z0, 1) * fx;
        double b = hash(x0, z0 + 1, 1) * (1 - fx) + hash(x0 + 1, z0 + 1, 1) * fx;
        return 0.7 * (a * (1 - fz) + b * fz) + 0.3 * hash(bx, bz, 2);
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double hash(int x, int z, int salt) {
        return (CatchupPace.mix(x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt * 0x632BE59BD9B4E019L) >>> 11) * 0x1.0p-53;
    }
}
