package io.github.rowena151.endoverhaul.sky;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import io.github.rowena151.endoverhaul.rift.RiftLattice;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Every constellation shows from the start (dim until lit), and the range caps keep the horizon sparse (Rowen,
 * 2026-12-17: "make sure the range isn't so large that the edges of the sky get tons of populated portals").
 */
class SkyRangeTest {
    // The sky config's defaults (config/EndOverhaulConfig, section sky).
    private static final double HALFWAY = 8000, LATTICE_HALFWAY = 48000, EYE = 32000, SPYGLASS = 40000, AMETHYST = 56000, FADE = 0.3;
    private static final double MERGE = 256, LINK = 6000;

    @Test
    void lightsFadeOutTowardTheRangeAndAreGonePastIt() {
        double h = SkyMath.horizon(EYE, HALFWAY);
        assertEquals(4.0, h, 1e-9);
        assertEquals(1.0F, SkyMath.rangeFade(0, h, FADE));
        assertEquals(1.0F, SkyMath.rangeFade(h * (1 - FADE), h, FADE), 1e-6);
        assertEquals(0.0F, SkyMath.rangeFade(h, h, FADE));
        assertEquals(0.0F, SkyMath.rangeFade(h * 2, h, FADE));
        float last = 1;
        for (double r = h * 0.7; r <= h; r += h * 0.01) {
            float f = SkyMath.rangeFade(r, h, FADE);
            assertTrue(f <= last + 1e-6 && f >= 0 && f <= 1, "the fade does not fall steadily at " + r);
            last = f;
        }
        assertEquals(1.0F, SkyMath.rangeFade(h * 0.999, h, 0), "no fade is a hard edge");
        // A Lattice Gate is drawn on its own halfway, so the same range in End blocks reaches as much further for it.
        assertEquals(SkyMath.horizon(EYE, HALFWAY) * LATTICE_HALFWAY, SkyMath.horizon(EYE * 6, HALFWAY) * HALFWAY, 1e-6);
    }

    @Test
    void aDormantLinkIsDimAndALitGateInTheSameStarWins() {
        float[] lit = SkyMath.colour(SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE);
        float[] dim = SkyMath.colour(SkyGraph.Kind.SATELLITE, SkyGraph.Tint.DORMANT);
        assertTrue(dim[3] < lit[3] * 0.6F, "a dormant link is not dim");
        var stars = SkyStars.merge(List.of(
                new SkyGraph.Node(0, 0, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.DORMANT, false, 1),
                new SkyGraph.Node(10, 0, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, false, 2)), MERGE);
        assertEquals(1, stars.size());
        assertEquals(SkyGraph.Tint.NONE, stars.get(0).tint(), "a star holding a lit gate looks dormant");
    }

    @Test
    void everyLatticeLinkOfAClusterShowsUntilTheRegistryHoldsIt() {
        ClusterLattice l = new ClusterLattice(20261214L, LatticeSettings.DEFAULT);
        Cluster c = l.cluster(1, -1);
        int e = l.settings().endScale();
        var all = SkyGraph.dormant(l, List.of(c), id -> false);
        assertEquals(c.satellites().size() * 2, all.size());
        for (Satellite s : c.satellites()) {
            long sat = SkyGraph.halfId(RiftLattice.pairId(l.seed(), s), 0), eyrie = SkyGraph.halfId(RiftLattice.pairId(l.seed(), s), 1);
            int[] xz = RiftLattice.satelliteHalf(s, e);
            assertTrue(all.stream().anyMatch(p -> p.node().id() == sat && p.node().kind() == SkyGraph.Kind.SATELLITE && p.x() == xz[0] + 0.5
                    && p.node().tint() == SkyGraph.Tint.DORMANT), "satellite " + s.index() + "'s half is missing");
            assertTrue(all.stream().anyMatch(p -> p.node().id() == eyrie && p.node().kind() == SkyGraph.Kind.EYRIE), "its Eyrie half is missing");
        }
        // Once the registry holds a pair, the registry's own light stands for it (no light twice).
        var known = RiftLattice.pairId(l.seed(), c.satellites().get(0));
        assertEquals(all.size() - 2, SkyGraph.dormant(l, List.of(c), known::equals).size());
    }

    /** Every gate of the clusters round the viewer, as the server sends them: lattice links and every extra gate. */
    private static List<SkyGraph.Node> everyGate(ClusterLattice l, int radius) {
        List<Cluster> cs = new ArrayList<>();
        for (int i = -radius; i <= radius; i++) for (int j = -radius; j <= radius; j++) cs.add(l.cluster(i, j));
        List<SkyGraph.Node> out = new ArrayList<>();
        for (SkyGraph.Placed p : SkyGraph.dormant(l, cs, id -> false)) out.add(p.node());
        for (Cluster c : cs)
            for (Satellite s : c.satellites())
                for (RiftExtras.Extra x : RiftExtras.plan(l, s, RiftExtras.Settings.DEFAULT, (a, b) -> true, (a, b) -> true))
                    for (int side = 0; side < 2; side++) {
                        int[] xz = x.half(side);
                        out.add(new SkyGraph.Node(xz[0] + 0.5, xz[1] + 0.5, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, false,
                                SkyGraph.halfId(x.pair(l.seed()), side)));
                    }
        return out;
    }

    /**
     * With every gate shown, the band of sky near the horizon stays sparse at the default ranges, from anywhere: on an
     * Eyrie, among its satellites, out in the Wastes between clusters. Counted over a seeded lattice.
     */
    @Test
    void theHorizonStaysSparseWithEveryGateShown() {
        ClusterLattice l = new ClusterLattice(20261214L, LatticeSettings.DEFAULT);
        int e = l.settings().endScale();
        var sky = SkyStars.of(everyGate(l, 5), MERGE, LINK);
        List<double[]> viewers = new ArrayList<>();
        java.util.Random r = new java.util.Random(7);
        for (int i = 0; i < 40; i++) viewers.add(new double[] {(r.nextDouble() - 0.5) * 2 * 3 * 4000 * e, (r.nextDouble() - 0.5) * 2 * 3 * 4000 * e});
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) viewers.add(new double[] {l.cluster(i, j).centerX() * e, l.cluster(i, j).centerZ() * e});
        double[] ranges = {EYE, SPYGLASS, AMETHYST};
        // Most lights below 15 degrees, and the fade-weighted count of them, for each of the eye, a spyglass and the Amethyst Spyglass.
        int[] minAll = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] maxLow = new int[3], maxAll = new int[3], maxEdge = new int[3], maxSector = new int[3];
        double[] maxWeighted = new double[3];
        for (double[] v : viewers)
            for (int k = 0; k < 3; k++) {
                double horizon = SkyMath.horizon(ranges[k], HALFWAY);
                var lights = SkyMath.lights(sky.stars(), v[0], v[1], HALFWAY, LATTICE_HALFWAY, horizon, 0);
                int low = 0, edge = 0;
                int[] sectors = new int[12];
                double weighted = 0;
                for (var li : lights) {
                    double el = Math.toDegrees(Math.asin(li.dir().y()));
                    assertTrue(Math.hypot(li.x() - v[0], li.z() - v[1]) <= ranges[k] + 1e-6, "a light past the range is drawn");
                    if (el < 15) {
                        low++;
                        sectors[Math.floorMod((int) Math.floor(Math.toDegrees(Math.atan2(li.dir().z(), li.dir().x())) / 30), 12)]++;
                        weighted += SkyMath.rangeFade(li.reach(), horizon, FADE);
                    }
                    if (el < 10) edge++;
                }
                maxLow[k] = Math.max(maxLow[k], low);
                maxEdge[k] = Math.max(maxEdge[k], edge);
                for (int c : sectors) maxSector[k] = Math.max(maxSector[k], c);
                maxAll[k] = Math.max(maxAll[k], lights.size());
                minAll[k] = Math.min(minAll[k], lights.size());
                maxWeighted[k] = Math.max(maxWeighted[k], weighted);
            }
        System.out.printf("fewest " + java.util.Arrays.toString(minAll) + "; lights (eye, spyglass, amethyst): most %s, most below 15deg %s (fade-weighted %s), most below 10deg %s, most below 15deg in one 30deg of compass %s%n",
                java.util.Arrays.toString(maxAll), java.util.Arrays.toString(maxLow), java.util.Arrays.toString(maxWeighted), java.util.Arrays.toString(maxEdge), java.util.Arrays.toString(maxSector));
        // The eye sees about one cluster out, so nothing below 14 degrees, and the band above that is thin all round.
        assertEquals(0, maxEdge[0], "the naked eye sees lights below 10 degrees");
        assertTrue(maxLow[0] <= 30 && maxSector[0] <= 12, "the naked eye's horizon is crowded");
        // A spyglass reaches 11 degrees down.
        assertEquals(0, maxEdge[1], "a spyglass sees lights below 10 degrees");
        assertTrue(maxLow[1] <= 110 && maxSector[1] <= 35 && maxWeighted[1] <= 60, "a spyglass's horizon is crowded");
        // The Amethyst Spyglass reaches 8 degrees down, its last stretch fading.
        assertTrue(maxEdge[2] <= 100 && maxLow[2] <= 200 && maxSector[2] <= 45 && maxWeighted[2] <= 150, "the Amethyst Spyglass's horizon is crowded");
        // And the sky is not empty from anywhere: the eye always has a constellation or two.
        assertTrue(minAll[0] >= 10, "the naked eye sees only " + minAll[0] + " lights from somewhere");
        Set<Long> seen = new HashSet<>();
        for (SkyGraph.Node n : sky.stars()) assertTrue(seen.add(n.id()), "two stars share an id");
    }
}
