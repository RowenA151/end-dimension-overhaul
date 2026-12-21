package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** The per-cell cache behind CaveSites and DeepLayer (perf pass 2026-12-21): same answers as no cache, from any thread. */
class CellCacheTest {
    @Test
    void returnsWhatTheMakerMakesNullsIncluded() {
        CellCache<String> c = new CellCache<>(1000, (a, b) -> (a + b) % 3 == 0 ? null : a + "," + b);
        for (int round = 0; round < 3; round++)
            for (int a = -40; a <= 40; a++)
                for (int b = -40; b <= 40; b++) {
                    String want = (a + b) % 3 == 0 ? null : a + "," + b;
                    assertEquals(want, c.get(a, b), a + " " + b);
                }
    }

    @Test
    void makesEachCellOnceWhileItFits() {
        AtomicInteger made = new AtomicInteger();
        CellCache<Integer> c = new CellCache<>(100000, (a, b) -> {
            made.incrementAndGet();
            return a * 31 + b;
        });
        for (int round = 0; round < 4; round++)
            for (int a = -50; a < 50; a++)
                for (int b = -50; b < 50; b++) assertEquals(a * 31 + b, c.get(a, b));
        assertEquals(100 * 100, made.get());
    }

    @Test
    void staysRightPastItsCap() {
        CellCache<Long> c = new CellCache<>(64, (a, b) -> (long) a * 1_000_003L + b);
        for (int round = 0; round < 2; round++)
            for (int a = -100; a < 100; a++)
                for (int b = -10; b < 10; b++) assertEquals((long) a * 1_000_003L + b, c.get(a, b));
    }

    @Test
    void cellKeysNeverCollide() {
        // the old key's hash was a ^ b: (1, 2) and (2, 1) and (0, 3) all collided; the mixed key is a bijection
        var seen = new HashSet<Long>();
        for (int a = -300; a <= 300; a++)
            for (int b = -300; b <= 300; b++) assertTrue(seen.add(CellCache.key(a, b)));
        assertTrue(seen.add(CellCache.key(Integer.MIN_VALUE, Integer.MAX_VALUE)));
    }

    @Test
    void caveSitesAreTheSameFromManyThreadsInAnyOrder() throws Exception {
        List<CaveSites.Kind> kinds = List.of(
                new CaveSites.Kind("endoverhaul:weeping_grotto", 0x7E3A91C2D45B0E17L, 256, 15, 22, 0.8, 18, 24, 10, 14, 2, 0, 2, 4),
                new CaveSites.Kind("endoverhaul:lantern_hollow", 0x51C3A0F7B2E9D46BL, 256, 15, 22, 0.8, 18, 24, 10, 14, 2, 0.5, 6, 0));
        CaveSites.Probe probe = (k, x, z, r) -> ((x * 7 + z * 13) & 3) == 0 ? 0 : 0.7;
        // reference: a fresh instance asked once, in order, on this thread
        CaveSites ref = new CaveSites(99L, kinds, probe, 3);
        List<String> want = new ArrayList<>();
        for (int k = 0; k < 2; k++)
            for (int cx = -20; cx < 20; cx++)
                for (int cz = -20; cz < 20; cz++) want.add(String.valueOf(ref.site(k, cx, cz)));
        CaveSites shared = new CaveSites(99L, kinds, probe, 3);
        ExecutorService pool = Executors.newFixedThreadPool(6);
        try {
            List<Future<List<String>>> fs = new ArrayList<>();
            for (int t = 0; t < 6; t++) {
                boolean reverse = (t & 1) == 1;
                fs.add(pool.submit(() -> {
                    String[] got = new String[want.size()];
                    for (int n = 0; n < want.size(); n++) {
                        int i = reverse ? want.size() - 1 - n : n;
                        int k = i / 1600, cx = (i % 1600) / 40 - 20, cz = i % 40 - 20;
                        got[i] = String.valueOf(shared.site(k, cx, cz));
                    }
                    return List.of(got);
                }));
            }
            for (Future<List<String>> f : fs) assertEquals(want, f.get());
        } finally {
            pool.shutdownNow();
        }
    }
}
