package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EndZonesTest {
    private static final LatticeSettings S = LatticeSettings.DEFAULT;

    @Test
    void biomeFollowsDistanceFromTheDomain() {
        for (long seed = 0; seed < 50; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            Cluster c = l.cluster(0, 0);
            int e = S.endScale();
            double r = c.domainRadius();
            // Walk out from the Eyrie along +x: grove, then margin across the edge, then wastes, then deep.
            EndZones.Zone last = EndZones.Zone.GROVE;
            for (double d = 0; d < r + 900; d += 5) {
                double ox = c.centerX() + d, oz = c.centerZ();
                if (EndZones.pastEdge(l, ox, oz) < c.distance(ox, oz) - c.domainRadius()) break; // another domain's edge is nearer
                EndZones.Zone z = EndZones.zone(l, ox * e, oz * e, 60, 600);
                assertTrue(z.ordinal() >= last.ordinal(), "seed " + seed + ": zone went back from " + last + " to " + z + " at " + d);
                last = z;
                if (d < r - 61) assertEquals(EndZones.Zone.GROVE, z, "seed " + seed + " at " + d);
                if (Math.abs(d - r) < 59) assertEquals(EndZones.Zone.MARGIN, z, "seed " + seed + " at " + d);
                if (d > r + 61 && d < r + 599) assertEquals(EndZones.Zone.WASTES, z, "seed " + seed + " at " + d);
                if (d > r + 601) assertEquals(EndZones.Zone.DEEP, z, "seed " + seed + " at " + d);
            }
        }
    }

    @Test
    void zonesMeasureFromTheNearestDomainEdgeNotCentre() {
        for (long seed = 0; seed < 30; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            for (int i = -2; i <= 2; i++)
                for (int j = -2; j <= 2; j++) {
                    Cluster c = l.cluster(i, j);
                    // A point just inside any domain is grove, whichever centre is nearer.
                    for (int a = 0; a < 8; a++) {
                        double ang = a * Math.PI / 4, d = c.domainRadius() - 70;
                        double ox = c.centerX() + Math.cos(ang) * d, oz = c.centerZ() + Math.sin(ang) * d;
                        assertEquals(EndZones.Zone.GROVE, EndZones.zone(l, ox * S.endScale(), oz * S.endScale(), 60, 600), "seed " + seed + " cell " + i + "," + j);
                    }
                }
        }
    }

    @Test
    void theCrystalShelfIsTheOuterWastesBandAndCanBeTurnedOff() {
        ClusterLattice l = new ClusterLattice(3, S);
        Cluster c = l.cluster(0, 0);
        int e = S.endScale();
        double r = c.domainRadius();
        java.util.function.DoubleFunction<EndZones.Zone> at = past -> EndZones.zone(l, (c.centerX() + r + past) * e, c.centerZ() * e, 60, 600, 400);
        org.junit.jupiter.api.Assertions.assertEquals(EndZones.Zone.WASTES, at.apply(300));
        org.junit.jupiter.api.Assertions.assertEquals(EndZones.Zone.SHELF, at.apply(450));
        org.junit.jupiter.api.Assertions.assertEquals(EndZones.Zone.DEEP, at.apply(650));
        // At or past deepWastes there is no Shelf; below the margin it starts just past the margin.
        org.junit.jupiter.api.Assertions.assertEquals(EndZones.Zone.WASTES, EndZones.zone(l, (c.centerX() + r + 450) * e, c.centerZ() * e, 60, 600, 600));
        org.junit.jupiter.api.Assertions.assertEquals(EndZones.Zone.MARGIN, EndZones.zone(l, (c.centerX() + r + 30) * e, c.centerZ() * e, 60, 600, 10));
        org.junit.jupiter.api.Assertions.assertEquals(EndZones.Zone.SHELF, EndZones.zone(l, (c.centerX() + r + 70) * e, c.centerZ() * e, 60, 600, 10));
    }
}
