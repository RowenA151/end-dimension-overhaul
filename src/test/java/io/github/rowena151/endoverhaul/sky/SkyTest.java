package io.github.rowena151.endoverhaul.sky;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.rift.RiftNetwork;
import io.github.rowena151.endoverhaul.rift.RiftNetwork.Place;
import io.github.rowena151.endoverhaul.scale.DimensionScale;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SkyTest {
    private static final double HALF = 8000;

    @Test
    void elevationFallsWithDistance() {
        assertEquals(Math.PI / 2, SkyMath.elevation(0, HALF), 1e-9);
        assertEquals(Math.PI / 4, SkyMath.elevation(HALF, HALF), 1e-9);
        assertTrue(SkyMath.elevation(1_000_000, HALF) < Math.toRadians(1));
        SkyMath.Dir east = SkyMath.direction(0, 0, 50_000, 0, HALF);
        assertTrue(east.x() > 0 && Math.abs(east.z()) < 1e-9 && east.y() > 0, "east is east and above the horizon");
        SkyMath.Dir north = SkyMath.direction(0, 0, 0, -50_000, HALF);
        assertTrue(north.z() < 0, "north is -z");
        assertEquals(1, Math.hypot(Math.hypot(east.x(), east.y()), east.z()), 1e-9);
    }

    private static SkyGraph.Node node(double x, double z, SkyGraph.Kind k, SkyGraph.Tint t, boolean f) {
        return new SkyGraph.Node(x, z, k, t, f);
    }

    @Test
    void lightsWithinTwoDegreesMergeTakingTheLargestKindStrongestTintAndAnyFlicker() {
        var g = List.of(
                node(30_000, 0, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.ORPHAN, true),
                node(30_000, 500, SkyGraph.Kind.EYRIE, SkyGraph.Tint.OVERWORLD, false), // ~1° away
                node(-30_000, 0, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, false));
        var lights = SkyMath.lights(g, 0, 0, HALF, Math.toRadians(2));
        assertEquals(2, lights.size());
        var merged = lights.stream().filter(l -> l.count() == 2).findFirst().orElseThrow();
        assertEquals(SkyGraph.Kind.EYRIE, merged.kind());
        assertEquals(SkyGraph.Tint.ORPHAN, merged.tint(), "orphaned beats Overworld");
        assertTrue(merged.flicker(), "a loose light in a merge still flickers");
        assertTrue(merged.dir().x() > 0);
    }

    /** Rowen: a route of Lattice Gates crowded one spot of horizon. They use their own halfway, and far ones set. */
    @Test
    void latticeGatesUseTheirOwnHalfwayAndFarLightsSetBelowTheHorizon() {
        var g = List.of(
                node(48_000, 0, SkyGraph.Kind.LATTICE, SkyGraph.Tint.NONE, false),
                node(48_000, 0, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, false), // same spot, rift halfway: lower
                node(0, 500_000, SkyGraph.Kind.LATTICE, SkyGraph.Tint.NONE, false), // past 8 × 48,000: set
                node(-70_000, 0, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, false)); // past 8 × 8,000: set
        var lights = SkyMath.lights(g, 0, 0, 8_000, 48_000, 8.0, Math.toRadians(2));
        assertEquals(2, lights.size());
        var gate = lights.stream().filter(l -> l.kind() == SkyGraph.Kind.LATTICE).findFirst().orElseThrow();
        var link = lights.stream().filter(l -> l.kind() == SkyGraph.Kind.SATELLITE).findFirst().orElseThrow();
        assertEquals(Math.PI / 4, Math.asin(gate.dir().y()), 1e-6, "a gate at its halfway sits 45 degrees up");
        assertTrue(link.dir().y() < gate.dir().y(), "a rift link the same distance away is lower");
        assertTrue(Math.asin(link.dir().y()) > Math.toRadians(7), "nothing drawn sits below 7 degrees");
    }

    @Test
    void bucketedMergeMatchesBruteForce() {
        java.util.Random r = new java.util.Random(7);
        java.util.List<SkyGraph.Node> g = new java.util.ArrayList<>();
        for (int i = 0; i < 1500; i++) g.add(node((r.nextDouble() - 0.5) * 200_000, (r.nextDouble() - 0.5) * 200_000,
                SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, false));
        // A tight knot straight overhead, where azimuth cells are tiny.
        for (int i = 0; i < 20; i++) g.add(node(r.nextDouble() * 40 - 20, r.nextDouble() * 40 - 20, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, false));
        double merge = Math.toRadians(2);
        var lights = SkyMath.lights(g, 0, 0, HALF, merge);
        // Greedy brute force in the same order must give the same counts.
        int n = g.size();
        SkyMath.Dir[] d = new SkyMath.Dir[n];
        for (int i = 0; i < n; i++) d[i] = SkyMath.direction(0, 0, g.get(i).x(), g.get(i).z(), HALF);
        boolean[] used = new boolean[n];
        java.util.List<Integer> counts = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (used[i]) continue;
            used[i] = true;
            int c = 1;
            for (int j = i + 1; j < n; j++) if (!used[j] && d[i].dot(d[j]) >= Math.cos(merge)) {
                used[j] = true;
                c++;
            }
            counts.add(c);
        }
        assertEquals(counts, lights.stream().map(SkyMath.Light::count).toList());
        assertEquals(n, lights.stream().mapToInt(SkyMath.Light::count).sum());
    }

    @Test
    void kindsGrowAndLightsAreBrightAtNight() {
        assertTrue(SkyMath.size(SkyGraph.Kind.SATELLITE, 1, 1) < SkyMath.size(SkyGraph.Kind.EYRIE, 1, 1));
        assertTrue(SkyMath.size(SkyGraph.Kind.EYRIE, 1, 1) < SkyMath.size(SkyGraph.Kind.LATTICE, 1, 1));
        assertTrue(SkyMath.size(SkyGraph.Kind.SATELLITE, 3, 1) > SkyMath.size(SkyGraph.Kind.SATELLITE, 1, 1));
        assertEquals(1, SkyMath.brightness(0.5F, 0), 1e-6, "full night is full brightness");
        assertEquals(0, SkyMath.brightness(0.5F, 1), 1e-6, "rain hides them");
        float[] eyrie = SkyMath.colour(SkyGraph.Kind.EYRIE, SkyGraph.Tint.NONE);
        float[] sat = SkyMath.colour(SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE);
        assertTrue(eyrie[2] - eyrie[1] > 0.4F, "the Eyrie light is clearly purple, not white");
        assertTrue(Math.abs(sat[0] - eyrie[0]) + Math.abs(sat[1] - eyrie[1]) > 0.4F);
    }

    @Test
    void anUnvisitedLatticeHalfStaysWhenItsPartnerIsMinedAndAnUnknownOneIsNotOrphaning() {
        RiftNetwork n = new RiftNetwork(6);
        UUID link = new UUID(0, 9);
        n.ensureLattice(link, "1,1,0");
        n.unchain(link);
        SkyGraph.LatticeSpots spots = (ref, side) -> new double[] {side == 0 ? 50_000 : 40_000, 0};
        // The satellite half is visited and mined; the Eyrie half nobody has seen still stands where it was made.
        n.notePlaced(link, 0, new Place(DimensionScale.END, 50_000, 60, 0));
        assertTrue(n.mine(link, 0).ok());
        var g = SkyGraph.build(n, DimensionScale.vanilla(), (x, z) -> false, spots, 100);
        assertEquals(1, g.size(), "the mined half is gone, its partner stays");
        assertEquals(40_000.5, g.get(0).x(), 1e-9);
        assertEquals(SkyGraph.Tint.ORPHAN, g.get(0).tint());
        assertTrue(g.get(0).flicker());
        // A half whose generated spot is unknown is neither drawn nor makes its partner look loose.
        UUID other = new UUID(0, 10);
        n.ensureLattice(other, "2,2,0");
        n.unchain(other);
        n.notePlaced(other, 0, new Place(DimensionScale.END, 70_000, 60, 0));
        var g2 = SkyGraph.build(n, DimensionScale.vanilla(), (x, z) -> false, (ref, side) -> null, 100);
        var sat = g2.stream().filter(x -> x.x() == 70_000.5).findFirst().orElseThrow();
        assertFalse(sat.flicker());
        assertEquals(SkyGraph.Tint.NONE, sat.tint());
    }

    @Test
    void latticeLightsKeepTheirPlaceOverTheCap() {
        RiftNetwork n = new RiftNetwork(6);
        n.create(new UUID(0, 20), new Place(DimensionScale.OVERWORLD, 0, 64, 0));
        UUID link = new UUID(0, 21);
        n.ensureLattice(link, "3,3,0");
        n.unchain(link);
        n.notePlaced(link, 0, new Place(DimensionScale.END, 1000, 60, 0));
        n.notePlaced(link, 1, new Place(DimensionScale.END, 2000, 60, 0));
        var g = SkyGraph.build(n, DimensionScale.vanilla(), (x, z) -> false, 2);
        assertEquals(2, g.size());
        assertTrue(g.stream().allMatch(x -> x.x() >= 1000), "the world's link before a player's pair");
        assertTrue(SkyGraph.capped(g, 2));
    }

    @Test
    void graphShowsLitHalvesInEndSpaceWithKindsAndTints() {
        RiftNetwork n = new RiftNetwork(6);
        // A chained lattice link shows nothing; lit, its satellite half is small white and its Eyrie half purple.
        UUID lattice = new UUID(0, 1);
        n.ensureLattice(lattice, "0,0,1");
        n.notePlaced(lattice, 0, new Place(DimensionScale.END, 1000, 60, 0));
        n.notePlaced(lattice, 1, new Place(DimensionScale.END, 0, 60, 0));
        SkyGraph.Domains none = (x, z) -> false;
        assertTrue(SkyGraph.build(n, DimensionScale.vanilla(), none, 100).isEmpty());
        n.unchain(lattice);
        var g = SkyGraph.build(n, DimensionScale.vanilla(), (x, z) -> Math.abs(x) < 10, 100);
        assertEquals(2, g.size());
        var sat = g.stream().filter(x -> x.x() > 500).findFirst().orElseThrow();
        var eyrie = g.stream().filter(x -> x.x() < 500).findFirst().orElseThrow();
        assertEquals(SkyGraph.Kind.SATELLITE, sat.kind());
        assertEquals(SkyGraph.Kind.EYRIE, eyrie.kind());
        assertEquals(SkyGraph.Tint.DOMAIN, eyrie.tint());
        assertEquals(SkyGraph.Tint.NONE, sat.tint());
        // A player's pair with its Tether still loose flickers at the Anchor; an Overworld half sits at ×8.
        UUID own = new UUID(0, 2);
        n.create(own, new Place(DimensionScale.OVERWORLD, 100, 64, -50));
        var anchor = SkyGraph.build(n, DimensionScale.vanilla(), none, 100).stream().filter(x -> x.x() > 700 && x.x() < 900).findFirst().orElseThrow();
        assertEquals(804, anchor.x(), 1e-9);
        assertEquals(-396, anchor.z(), 1e-9);
        assertTrue(anchor.flicker());
        assertEquals(SkyGraph.Tint.OVERWORLD, anchor.tint());
        // Mined after both were placed: the half left behind is orphaned (red).
        var tether = n.refresh(new RiftNetwork.Loose(own, 1, 0, 0, false));
        assertTrue(n.place(tether, new Place(DimensionScale.NETHER, 10, 64, 10)).ok());
        var nether = SkyGraph.build(n, DimensionScale.vanilla(), none, 100).stream().filter(x -> x.x() == 10.5 * 64).findFirst().orElseThrow();
        assertFalse(nether.flicker());
        assertTrue(n.mine(own, 0).ok());
        var left = SkyGraph.build(n, DimensionScale.vanilla(), none, 100).stream().filter(x -> x.x() == 10.5 * 64).findFirst().orElseThrow();
        assertEquals(SkyGraph.Tint.ORPHAN, left.tint());
        assertEquals(1, SkyGraph.build(n, DimensionScale.vanilla(), none, 1).size(), "the cap holds");
        // A lit lattice link nobody has visited shows where generation put its halves.
        UUID far = new UUID(0, 3);
        n.ensureLattice(far, "5,5,0");
        n.unchain(far);
        var spots = SkyGraph.build(n, DimensionScale.vanilla(), none, (ref, side) -> new double[] {side == 0 ? 160_000 : 150_000, 0}, 100);
        assertTrue(spots.stream().anyMatch(x -> x.x() == 160_000.5 && x.kind() == SkyGraph.Kind.SATELLITE && !x.flicker()));
        assertTrue(spots.stream().anyMatch(x -> x.x() == 150_000.5 && x.kind() == SkyGraph.Kind.EYRIE));
    }

    /**
     * Rowen: holding a spyglass moved the stars. The Amethyst Spyglass's further horizon, finer merge and kind filter
     * may add or hide lights, but every light it shows sits exactly where the naked eye sees the same gate.
     */
    @Test
    void aSpyglassNeverMovesALight() {
        java.util.Random r = new java.util.Random(11);
        List<SkyGraph.Node> g = new java.util.ArrayList<>();
        SkyGraph.Kind[] kinds = SkyGraph.Kind.values();
        for (int i = 0; i < 400; i++) g.add(node((r.nextDouble() - 0.5) * 300_000, (r.nextDouble() - 0.5) * 300_000, kinds[r.nextInt(kinds.length)],
                SkyGraph.Tint.NONE, false));
        // A tight knot of mixed kinds that merges to the naked eye.
        g.add(node(20_000, 0, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, false));
        g.add(node(20_000, 150, SkyGraph.Kind.SIFT, SkyGraph.Tint.NONE, false));
        g.add(node(20_000, -150, SkyGraph.Kind.EYRIE, SkyGraph.Tint.NONE, false));
        // An Eyrie light just inside the naked-eye horizon (first of its kind, so it leads its merge), and a Lattice Gate
        // just past its own horizon in the same direction: the glass sees both, and must not fold the first into the second.
        g.add(0, node(1234 + 63_600, -567, SkyGraph.Kind.EYRIE, SkyGraph.Tint.NONE, false));
        g.add(0, node(1234 + 385_000, -567, SkyGraph.Kind.LATTICE, SkyGraph.Tint.NONE, false));
        double merge = Math.toRadians(2);
        var plain = SkyMath.lights(g, 1234, -567, 8_000, 48_000, 8.0, merge);
        java.util.Map<Long, SkyMath.Dir> where = new java.util.HashMap<>();
        for (SkyGraph.Node n : g) where.put(SkyMath.seed(n), SkyMath.direction(1234, -567, n.x(), n.z(), n.kind() == SkyGraph.Kind.LATTICE ? 48_000 : 8_000));
        for (SkyGraph.Kind filter : new SkyGraph.Kind[] {null, SkyGraph.Kind.SATELLITE, SkyGraph.Kind.LATTICE}) {
            List<SkyGraph.Node> nodes = filter == null ? g : g.stream().filter(n -> n.kind() == filter).toList();
            var glass = SkyMath.lights(nodes, 1234, -567, 8_000, 48_000, 8.0, merge, 16.0, merge * 0.5);
            assertTrue(glass.size() >= (filter == null ? plain.size() : 1));
            for (var l : glass) assertEquals(where.get(l.seed()), l.dir(), "a light through the glass sits on its own gate");
            if (filter == null) {
                // Every light seen by eye is still there through the glass, exactly where it was.
                java.util.Map<Long, SkyMath.Dir> seen = new java.util.HashMap<>();
                for (var l : glass) seen.put(l.seed(), l.dir());
                for (var l : plain) assertEquals(l.dir(), seen.get(l.seed()), "a naked-eye light vanished or moved through the glass");
            }
        }
        for (var l : plain) assertEquals(where.get(l.seed()), l.dir(), "a merged light sits on its lead gate");
        long eyrie = SkyMath.seed(node(20_000, -150, SkyGraph.Kind.EYRIE, SkyGraph.Tint.NONE, false));
        var knot = plain.stream().filter(l -> l.seed() == eyrie).findFirst().orElseThrow();
        assertTrue(knot.count() >= 3, "the largest kind leads a merge");
        // Its figure: the lead star on the light, the same figure every time, 4 to 7 stars all within its radius, one tree.
        var f = SkyMath.Figure.DEFAULT;
        double deg = SkyMath.figureDegrees(knot.kind(), knot.reach(), f);
        var stars = SkyMath.figure(knot, deg, f);
        assertTrue(stars.length >= 4 && stars.length <= 7);
        assertEquals(knot.dir(), stars[0].dir());
        assertEquals(-1, stars[0].link());
        for (int i = 1; i < stars.length; i++) {
            assertTrue(stars[i].link() >= 0 && stars[i].link() < stars.length);
            assertTrue(Math.toDegrees(stars[i].dir().angleTo(knot.dir())) <= deg * 1.01);
            assertEquals(stars[i].dir(), SkyMath.figure(knot, deg, f)[i].dir());
        }
        assertTrue(SkyMath.figureDegrees(SkyGraph.Kind.EYRIE, 0.2, f) > SkyMath.figureDegrees(SkyGraph.Kind.EYRIE, 4, f), "nearer is larger");
        assertTrue(SkyMath.nearness(0.2, f) > SkyMath.nearness(4, f), "nearer is brighter");
    }
}
