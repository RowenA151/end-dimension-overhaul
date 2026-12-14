package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LatticeGatesTest {
    private static LatticeGates gates(long seed) {
        return new LatticeGates(new ClusterLattice(seed, LatticeSettings.DEFAULT), 48000, 10000, 3000, 29_000_000);
    }

    @Test
    void gatesKeepClearOfEveryDomainAndStayInTheirRegion() {
        for (long seed : new long[] {1, 4, 77, 20261214L, -42}) {
            LatticeGates g = gates(seed);
            int found = 0, regions = 0;
            for (int ri = -6; ri <= 6; ri++)
                for (int rj = -6; rj <= 6; rj++) {
                    regions++;
                    var gate = g.gate(ri, rj);
                    if (gate.isEmpty()) continue;
                    found++;
                    var x = gate.get();
                    assertTrue(g.clearanceAt(x.x(), x.z()) >= 10000, "gate too close to a domain: " + x);
                    assertEquals(ri, Math.floorDiv(x.x(), 48000));
                    assertEquals(rj, Math.floorDiv(x.z(), 48000));
                }
            // Roughly one gate per region (docs/02); most regions hold one.
            assertTrue(found * 10 >= regions * 6, "only " + found + " of " + regions + " regions hold a gate (seed " + seed + ")");
        }
    }

    @Test
    void theSameSeedGivesTheSameGatesAndNearFindsThem() {
        LatticeGates a = gates(9001), b = gates(9001);
        for (int ri = -3; ri <= 3; ri++)
            for (int rj = -3; rj <= 3; rj++) assertEquals(a.gate(ri, rj), b.gate(ri, rj));
        var g = a.near(0, 0, 200000);
        assertFalse(g.isEmpty());
        for (int k = 1; k < g.size(); k++) assertTrue(g.get(k - 1).distance(0, 0) <= g.get(k).distance(0, 0));
        var first = g.get(0);
        assertTrue(a.gateInChunk(first.x() >> 4, first.z() >> 4).isPresent());
        assertTrue(a.gateInChunk((first.x() >> 4) + 1, first.z() >> 4).isEmpty());
    }
}
