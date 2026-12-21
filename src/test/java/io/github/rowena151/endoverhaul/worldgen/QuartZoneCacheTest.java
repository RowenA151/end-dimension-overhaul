package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import org.junit.jupiter.api.Test;

/**
 * The biome source's per-chunk zone cache ({@link EndBiomes#quartZone}): the same zones as asking the rules each time,
 * in the order a chunk's biome fill asks (per section: quart x, y, z with z innermost, 16 sections), and a rough
 * timing of both (printed as "QUART ZONE BENCH").
 */
@org.junit.jupiter.api.parallel.Isolated("times the cache against no cache")
class QuartZoneCacheTest {
    private static final EndZones.Rules R = EndZones.Rules.DEFAULT;

    @Test
    void theCacheGivesTheRulesZonesAndSavesTheWork() {
        ClusterLattice l = new ClusterLattice(20261214L, LatticeSettings.DEFAULT);
        EndZones.Sites sites = (x, z, reach) -> FirstSites.nearest(l, x, z, reach);
        Cluster c = l.nearestCluster(0, 0);
        int e = l.settings().endScale();
        int cx0 = (c.centerX() * e) >> 4, cz0 = (c.centerZ() * e) >> 4;
        // warm up and check: a 24x24-chunk patch round the spawn Eyrie, out into its Grove pockets
        for (int pass = 0; pass < 2; pass++) {
            for (int dx = -12; dx < 12; dx++)
                for (int dz = -12; dz < 12; dz++) fillChunk(l, sites, cx0 + dx * 7, cz0 + dz * 7, true);
        }
        int chunks = 0;
        long t0 = System.nanoTime();
        for (int dx = -12; dx < 12; dx++)
            for (int dz = -12; dz < 12; dz++, chunks++) fillChunk(l, sites, cx0 + dx * 7 + 3, cz0 + dz * 7 + 3, false);
        long cached = System.nanoTime() - t0;
        t0 = System.nanoTime();
        int sink = 0;
        for (int dx = -12; dx < 12; dx++)
            for (int dz = -12; dz < 12; dz++)
                for (int s = 0; s < 16; s++)
                    for (int qx = 0; qx < 4; qx++)
                        for (int qy = 0; qy < 4; qy++)
                            for (int qz = 0; qz < 4; qz++) {
                                int ax = ((cx0 + dx * 7 + 3) << 2) + qx, az = ((cz0 + dz * 7 + 3) << 2) + qz;
                                sink += EndZones.zone(l, (ax << 2) + 2, (az << 2) + 2, R, sites).ordinal();
                            }
        long uncached = System.nanoTime() - t0;
        System.out.printf("QUART ZONE BENCH: %d chunks, per chunk %.1f us asking the rules each time (1024 asks), %.1f us cached (16) (%d)%n",
                chunks, uncached / 1000.0 / chunks, cached / 1000.0 / chunks, sink & 1);
        assertTrue(cached < uncached, "the cache was no faster: " + cached + " vs " + uncached + " ns");
    }

    /** One chunk's biome fill (16 sections of 4x4x4 quarts), through the cache; optionally checked against the rules. */
    private static void fillChunk(ClusterLattice l, EndZones.Sites sites, int cx, int cz, boolean check) {
        for (int s = 0; s < 16; s++)
            for (int qx = 0; qx < 4; qx++)
                for (int qy = 0; qy < 4; qy++)
                    for (int qz = 0; qz < 4; qz++) {
                        int ax = (cx << 2) + qx, az = (cz << 2) + qz;
                        EndZones.Zone z = EndBiomes.quartZone(l, ax, az, R, sites);
                        if (check) assertEquals(EndZones.zone(l, (ax << 2) + 2, (az << 2) + 2, R, sites), z, "quart " + ax + "," + az);
                    }
    }
}
