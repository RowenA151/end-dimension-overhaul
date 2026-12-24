package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.terrain.Ribbons;
import java.util.Random;
import org.junit.jupiter.api.Test;

class RibbonBiomeTest {
    /** About one spot in eighteen of the Ribbons biome had no Ribbon in sight: it ran on where a strip had broken off (Dec 24). */
    @Test
    void theRibbonBiomeAlwaysHasARibbon() {
        ClusterLattice l = new ClusterLattice(20261214L, LatticeSettings.DEFAULT);
        Ribbons ribbons = EndBiomes.ribbons(l);
        double e = l.settings().endScale();
        Ribbons.Column c = new Ribbons.Column();
        Random r = new Random(5);
        int bare = 0, all = 0;
        for (int k = 0; k < 20000; k++) {
            int x = r.nextInt(40000) - 20000, z = r.nextInt(40000) - 20000;
            if (!ribbons.biome(x, z, EndZones.pastAnyEdge(l, x / e, z / e))) continue;
            all++;
            boolean rock = false;
            for (int a = -24; a <= 24 && !rock; a += 4)
                for (int b = -24; b <= 24 && !rock; b += 4) {
                    ribbons.column(x + a, z + b, EndZones.pastAnyEdge(l, (x + a) / e, (z + b) / e), c);
                    rock = c.strips() > 0;
                }
            if (!rock) bare++;
        }
        assertTrue(all > 200, "only " + all + " spots in the Ribbons");
        assertTrue(bare <= all / 100, bare + " of " + all + " spots in the Ribbons have none within 24 blocks");
    }
}
