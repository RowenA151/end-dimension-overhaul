package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * C2ME stand-in: our End terrain's density functions and biome zones asked from many threads at once, chunks shuffled
 * so neighbours land on different threads and the shared caches (spire and feature cells, chunk corners, lattice,
 * gates, wells) fill under contention, give bit for bit what one thread gives with the caches cold.
 */
@org.junit.jupiter.api.parallel.Isolated("sets the active seed and clears the shared terrain caches")
class ConcurrentGenTest {
    private static final long SEED = 20261214L;
    private static final int THREADS = 12, SPAN = 8, STRIDE = 9, STEP = 4;
    private static final DensityFunction[] FUNCTIONS = {ClusterIslandsDensity.INSTANCE, BigSpireDensity.INSTANCE, TallTerrainDensity.INSTANCE,
            EndCaveDensity.Mask.INSTANCE};

    @AfterEach
    void stop() {
        EndLattice.clearActiveSeed();
        TallTerrainDensity.clearCaches();
        BigSpireDensity.clearCaches();
    }

    @Test
    void manyThreadsGiveWhatOneThreadGives() throws Exception {
        EndLattice.setActiveSeed(SEED);
        ClusterLattice l = EndLattice.active();
        Cluster c = l.nearestCluster(0, 0);
        int e = l.settings().endScale();
        int cx0 = (c.centerX() * e) >> 4, cz0 = (c.centerZ() * e) >> 4;
        List<int[]> chunks = new ArrayList<>();
        for (int i = -SPAN; i <= SPAN; i++)
            for (int j = -SPAN; j <= SPAN; j++) {
                chunks.add(new int[] {cx0 + i * STRIDE, cz0 + j * STRIDE});
                chunks.add(new int[] {cx0 + i * STRIDE + 1, cz0 + j * STRIDE}); // a neighbour, likely on another thread
            }

        // Many threads first, while every cache is cold.
        List<int[]> order = new ArrayList<>(chunks);
        Collections.shuffle(order, new Random(77));
        double[][] parallel = new double[chunks.size()][];
        String[][] parallelZones = new String[chunks.size()][];
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            List<Future<?>> jobs = new ArrayList<>();
            for (int[] ch : order) {
                int k = chunks.indexOf(ch);
                jobs.add(pool.submit(() -> {
                    parallel[k] = sample(ch[0], ch[1]);
                    parallelZones[k] = zones(l, ch[0], ch[1]);
                }));
            }
            for (Future<?> f : jobs) f.get(); // rethrows any worker's exception (a recursive cache update, say)
        } finally {
            pool.shutdownNow();
        }

        // Then one thread, the shared caches cleared.
        TallTerrainDensity.clearCaches();
        BigSpireDensity.clearCaches();
        long nonVoid = 0;
        for (int k = 0; k < chunks.size(); k++) {
            int[] ch = chunks.get(k);
            double[] one = sample(ch[0], ch[1]);
            for (int n = 0; n < one.length; n++) {
                if (Double.doubleToLongBits(one[n]) != Double.doubleToLongBits(parallel[k][n]))
                    fail("chunk " + ch[0] + "," + ch[1] + " sample " + n + ": " + parallel[k][n] + " on many threads, " + one[n] + " on one");
                if (one[n] > 0) nonVoid++;
            }
            assertArrayEquals(zones(l, ch[0], ch[1]), parallelZones[k], "zones of chunk " + ch[0] + "," + ch[1]);
        }
        assertTrue(nonVoid > 0, "the sampled chunks hold no land at all: the test checks nothing");
    }

    /** Every function on a 4x4 grid of columns of a chunk, y 0..124 every 4 blocks; the tall terrain column by column, as gen asks. */
    private static double[] sample(int cx, int cz) {
        double[] out = new double[FUNCTIONS.length * 16 * 32];
        int n = 0;
        for (DensityFunction f : FUNCTIONS)
            for (int x = 0; x < 16; x += STEP)
                for (int z = 0; z < 16; z += STEP)
                    for (int y = 0; y < 128; y += 4)
                        out[n++] = f.compute(new DensityFunction.SinglePointContext((cx << 4) + x, y, (cz << 4) + z));
        return out;
    }

    private static String[] zones(ClusterLattice l, int cx, int cz) {
        String[] out = new String[16];
        for (int qx = 0; qx < 4; qx++)
            for (int qz = 0; qz < 4; qz++) out[qx * 4 + qz] = EndBiomes.quartZone(l, (cx << 2) + qx, (cz << 2) + qz).name();
        return out;
    }
}
