package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.CellPos;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DragonArenaTest {
    @Test
    void pillarsAreFixedPerSeedAndCell() {
        assertEquals(DragonArena.pillars(7, new CellPos(2, -1), 10, 30), DragonArena.pillars(7, new CellPos(2, -1), 10, 30));
        assertNotEquals(DragonArena.pillars(7, new CellPos(2, -1), 10, 30), DragonArena.pillars(7, new CellPos(2, 0), 10, 30));
    }

    @Test
    void pillarsRingThePerchWithEveryHeightOnce() {
        for (long seed = 0; seed < 200; seed++) {
            List<DragonArena.Pillar> ps = DragonArena.pillars(seed, new CellPos((int) seed % 5, 3), 10, 30);
            assertEquals(10, ps.size());
            Set<Integer> heights = new HashSet<>();
            for (DragonArena.Pillar p : ps) {
                double r = Math.sqrt(p.dx() * p.dx() + p.dz() * p.dz());
                assertTrue(Math.abs(r - 30) <= 1, "pillar off the ring: " + r);
                assertEquals(p.height() <= 25, p.caged());
                assertEquals(2 + (p.height() - 22) / 9, p.radius());
                heights.add(p.height());
            }
            for (int i = 0; i < 10; i++) assertTrue(heights.contains(22 + 3 * i));
        }
    }

    @Test
    void neighbouringPillarsDoNotTouch() {
        List<DragonArena.Pillar> ps = DragonArena.pillars(1, new CellPos(0, 0), 10, 30);
        for (int i = 0; i < ps.size(); i++) {
            DragonArena.Pillar a = ps.get(i), b = ps.get((i + 1) % ps.size());
            double d = Math.hypot(a.dx() - b.dx(), a.dz() - b.dz());
            assertTrue(d > a.radius() + b.radius() + 2, "pillars " + i + " touch: " + d);
        }
    }
}
