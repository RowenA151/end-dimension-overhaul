package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * The smoke test's world-gen timing log (V1-J): how long fresh End chunks take to generate in a domain and in the
 * Wastes, and how long the noise router's final density takes over a chunk's blocks on one thread. Logged, never
 * failed: other work on the machine makes the wall clock noisy, so compare runs on the same box.
 */
final class WorldgenTiming {
    private WorldgenTiming() {}

    /** Fresh chunks per timed area: an n x n block. */
    private static final int N = 8;

    static void run(ServerLevel end, ClusterLattice l, int[]... extra) {
        int e = l.settings().endScale();
        Cluster c0 = l.cluster(0, 0), c1 = l.cluster(1, 0);
        // Domain land 3000 blocks out from the spawn Eyrie (past its clearing, short of the domain's edge), and the
        // Wastes halfway to the next cluster.
        int[][] areas = new int[2 + extra.length][];
        areas[0] = new int[] {c0.centerX() * e + 3000, c0.centerZ() * e + 1200};
        areas[1] = new int[] {(c0.centerX() + c1.centerX()) * e / 2, (c0.centerZ() + c1.centerZ()) * e / 2};
        System.arraycopy(extra, 0, areas, 2, extra.length);
        String[] names = {"domain", "wastes", "ribbon region", "lifted islands", "extra"};
        for (int a = 0; a < areas.length; a++) {
            int cx0 = areas[a][0] >> 4, cz0 = areas[a][1] >> 4;
            long t0 = System.nanoTime();
            for (int i = 0; i < N; i++)
                for (int j = 0; j < N; j++) end.getChunk(cx0 + i, cz0 + j, ChunkStatus.FULL, true);
            double ms = (System.nanoTime() - t0) / 1e6;
            // the router's final density over every block of 4 of those chunks, on this thread (no interpolation, so
            // slower than real generation; a fair before/after measure of the density's own cost)
            DensityFunction fd = end.getChunkSource().randomState().router().finalDensity();
            int minY = end.getMinBuildHeight(), maxY = end.getMaxBuildHeight();
            double sink = 0;
            long t1 = System.nanoTime();
            for (int k = 0; k < 4; k++) {
                int bx = (cx0 + k) << 4, bz = cz0 << 4;
                for (int x = 0; x < 16; x++)
                    for (int z = 0; z < 16; z++)
                        for (int y = minY; y < maxY; y++) sink += fd.compute(new DensityFunction.SinglePointContext(bx + x, y, bz + z));
            }
            double densityMs = (System.nanoTime() - t1) / 1e6 / 4;
            // V1-J's own share of that: the vertical terrain and Ribbons alone over the same blocks
            DensityFunction own = io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity.INSTANCE;
            long t2 = System.nanoTime();
            for (int k = 0; k < 4; k++) {
                int bx = (cx0 + k) << 4, bz = cz0 << 4;
                for (int x = 0; x < 16; x++)
                    for (int z = 0; z < 16; z++)
                        for (int y = minY; y < maxY; y++) sink += own.compute(new DensityFunction.SinglePointContext(bx + x, y, bz + z));
            }
            double ownMs = (System.nanoTime() - t2) / 1e6 / 4;
            EndOverhaul.LOGGER.info("SMOKE worldgen timing [{}] at {},{}: {} fresh chunks in {} ms ({} ms a chunk, {} chunks/s); final density {} ms a chunk on one thread, of it vertical terrain + Ribbons {} ms ({})",
                    names[a], areas[a][0], areas[a][1], N * N, Math.round(ms), String.format("%.1f", ms / (N * N)),
                    String.format("%.1f", N * N * 1000 / ms), String.format("%.2f", densityMs), String.format("%.2f", ownMs), sink > 0 ? "+" : "-");
        }
    }
}
