package io.github.rowena151.endoverhaul.life;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Life catch-up's pure parts: looks and signatures, the column shuffle, the pace and the budget. */
class LifeCatchupMathTest {
    private static final LifeLook.Thresholds T = new LifeLook.Thresholds(0.1, 0.3, 0.1, 0.3, 0.3, 0.2, 0.2);

    private static long all(int look) {
        int[] a = new int[LifeLook.SAMPLES];
        java.util.Arrays.fill(a, look);
        return LifeLook.pack(a);
    }

    @Test
    void looksFollowTheThresholds() {
        int alive = LifeLook.look(1, true, 1, T), dead = LifeLook.look(0, false, 0, T), mid = LifeLook.look(0.2, false, 0.2, T);
        assertEquals(LifeLook.ALIVE, LifeLook.moss(alive));
        assertEquals(LifeLook.DEAD, LifeLook.moss(dead));
        assertEquals(LifeLook.BETWEEN, LifeLook.moss(mid));
        assertTrue(LifeLook.fed(alive) && LifeLook.deep(alive));
        assertFalse(LifeLook.fed(dead) || LifeLook.deep(dead));
    }

    @Test
    void betweenAsksForNothing() {
        long alive = all(LifeLook.look(1, true, 1, T));
        long mid = all(LifeLook.look(0.2, true, 1, T));
        assertFalse(LifeLook.stale(alive, mid), "a 'between' life changed an alive chunk");
        assertEquals(alive, LifeLook.merge(alive, mid));
        long dead = all(LifeLook.look(0, false, 0, T));
        assertTrue(LifeLook.stale(alive, dead));
        assertTrue(LifeLook.dying(alive, dead));
        assertFalse(LifeLook.dying(dead, alive));
        assertTrue(LifeLook.stale(dead, alive));
    }

    @Test
    void genLookMatchesALivingDomain() {
        // Every dragon alive: the live look of a spot deep in a domain equals what gen laid there (nothing to catch up).
        long gen = all(LifeLook.genLook(1, true, T));
        long live = all(LifeLook.look(1, true, 1, T));
        assertFalse(LifeLook.stale(gen, live));
        // Out in the Wastes, gen grows Grove chorus plain: a Grove there withers at birth.
        long genOut = all(LifeLook.genLook(0, false, T));
        long liveOut = all(LifeLook.look(0, false, 0, T));
        assertTrue(LifeLook.stale(genOut, liveOut));
        assertEquals(LifeLook.DEAD, LifeLook.grove(LifeLook.at(LifeLook.merge(genOut, liveOut), 4)));
    }

    @Test
    void signaturesPackEachSample() {
        int[] looks = new int[LifeLook.SAMPLES];
        for (int i = 0; i < looks.length; i++) looks[i] = LifeLook.look(i / 8.0, i % 2 == 0, i / 8.0, T);
        long s = LifeLook.pack(looks);
        for (int i = 0; i < looks.length; i++) assertEquals(looks[i], LifeLook.at(s, i));
        Set<Integer> cells = new HashSet<>();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) cells.add(LifeLook.sampleOf(x, z));
        assertEquals(LifeLook.SAMPLES, cells.size());
    }

    @Test
    void theShuffleVisitsEveryColumnOnceAndSpreads() {
        int[] o = CatchupPace.order(12345L);
        Set<Integer> seen = new HashSet<>();
        for (int c : o) assertTrue(seen.add(c));
        assertEquals(256, seen.size());
        assertArrayEquals(o, CatchupPace.order(12345L));
        assertFalse(java.util.Arrays.equals(o, CatchupPace.order(12346L)));
        // The first 32 columns reach every quarter of the chunk: the change reads over the whole chunk, not a row.
        boolean[] quarter = new boolean[4];
        for (int i = 0; i < 32; i++) quarter[(o[i] >> 4) / 8 * 2 + (o[i] & 15) / 8] = true;
        for (boolean q : quarter) assertTrue(q);
    }

    @Test
    void thePaceSpreadsTheChunkOverItsDuration() {
        long d = CatchupPace.ticks(4);
        assertEquals(4800, d);
        assertEquals(0, CatchupPace.due(-1, d));
        assertEquals(1, CatchupPace.due(0, d));
        assertTrue(CatchupPace.due(d / 2, d) >= 127 && CatchupPace.due(d / 2, d) <= 129);
        assertEquals(256, CatchupPace.due(d, d));
        assertEquals(256, CatchupPace.due(0, 0), "no duration: all at once");
        int last = 0;
        for (long t = 0; t <= d; t += 7) {
            int n = CatchupPace.due(t, d);
            assertTrue(n >= last);
            last = n;
        }
    }

    @Test
    void theBudgetStopsAtEachLimit() {
        long[] now = {0};
        CatchupPace.Budget b = new CatchupPace.Budget(1000, 3, 100, () -> now[0]);
        assertFalse(b.spent());
        b.changed(3);
        assertTrue(b.spent());
        assertFalse(b.mayChange());
        b = new CatchupPace.Budget(1000, 3, 100, () -> now[0]);
        b.read(100);
        assertTrue(b.spent());
        b = new CatchupPace.Budget(1000, 3, 100, () -> now[0]);
        now[0] = 1000;
        assertTrue(b.spent());
    }
}
