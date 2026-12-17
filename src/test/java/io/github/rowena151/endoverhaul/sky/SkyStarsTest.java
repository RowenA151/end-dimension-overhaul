package io.github.rowena151.endoverhaul.sky;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Rowen (1.0.0): every Rift Gate is one star; gates within ~256 blocks are one bigger, brighter star; those make the constellations. */
class SkyStarsTest {
    private static SkyGraph.Node gate(double x, double z) {
        return new SkyGraph.Node(x, z, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, false);
    }

    @Test
    void eachGateIsOneStarAndNearGatesMergeCountingAll() {
        var stars = SkyStars.merge(List.of(gate(0, 0), gate(100, 0), gate(0, 200), gate(5000, 0), gate(-9000, 3000)), 256);
        assertEquals(3, stars.size());
        var knot = stars.stream().filter(s -> s.count() == 3).findFirst().orElseThrow();
        assertTrue(knot.x() <= 100 && knot.z() <= 200 && knot.x() >= 0, "the star sits on one of its gates");
        assertEquals(knot.id(), List.of(gate(0, 0), gate(100, 0), gate(0, 200)).stream().mapToLong(SkyGraph.Node::id).min().getAsLong(),
                "led by its smallest id");
        assertEquals(5, stars.stream().mapToInt(SkyGraph.Node::count).sum(), "every gate is counted once");
        // Merging off: one star per gate.
        assertEquals(5, SkyStars.merge(List.of(gate(0, 0), gate(100, 0), gate(0, 200), gate(5000, 0), gate(-9000, 3000)), 0).size());
    }

    @Test
    void theLargestKindLeadsTheStrongestTintAndAnyFlickerCarry() {
        var stars = SkyStars.merge(List.of(
                new SkyGraph.Node(0, 0, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.ORPHAN, true, 1L),
                new SkyGraph.Node(50, 50, SkyGraph.Kind.EYRIE, SkyGraph.Tint.DOMAIN, false, 2L)), 256);
        assertEquals(1, stars.size());
        var s = stars.get(0);
        assertEquals(SkyGraph.Kind.EYRIE, s.kind());
        assertEquals(2L, s.id(), "the star keeps its lead gate's id (its name)");
        assertEquals(50, s.x(), 1e-9);
        assertEquals(SkyGraph.Tint.ORPHAN, s.tint());
        assertTrue(s.flicker());
        assertEquals(2, s.count());
    }

    @Test
    void latticeGatesAndRiftGatesNeverMerge() {
        var stars = SkyStars.merge(List.of(gate(0, 0), new SkyGraph.Node(10, 0, SkyGraph.Kind.LATTICE, SkyGraph.Tint.NONE, false)), 256);
        assertEquals(2, stars.size());
    }

    /** A gate added to a star never moves it: the star is its lead gate's place; the graph and the viewer change nothing. */
    @Test
    void addingAGateNeverMovesAStar() {
        java.util.Random r = new java.util.Random(3);
        List<SkyGraph.Node> gates = new ArrayList<>();
        for (int i = 0; i < 600; i++) gates.add(gate((r.nextDouble() - 0.5) * 60_000, (r.nextDouble() - 0.5) * 60_000));
        var before = SkyStars.merge(gates, 256);
        gates.add(gate(before.get(0).x() + 30, before.get(0).z() - 30));
        var after = SkyStars.merge(gates, 256, ids(before));
        assertEquals(before.size(), after.size());
        for (int i = 0; i < before.size(); i++) {
            assertEquals(before.get(i).x(), after.get(i).x());
            assertEquals(before.get(i).id(), after.get(i).id());
        }
        assertEquals(before.get(0).count() + 1, after.get(0).count());
    }

    @Test
    void mergeMatchesBruteForce() {
        java.util.Random r = new java.util.Random(9);
        List<SkyGraph.Node> gates = new ArrayList<>();
        for (int i = 0; i < 800; i++) gates.add(gate((r.nextDouble() - 0.5) * 20_000, (r.nextDouble() - 0.5) * 20_000));
        var stars = SkyStars.merge(gates, 256);
        // The same rule, brute force: gates (smallest id first) lead unless a lead stands within 256; then each other
        // gate joins its nearest lead.
        gates.sort(java.util.Comparator.comparingLong(SkyGraph.Node::id));
        List<SkyGraph.Node> leads = new ArrayList<>();
        for (SkyGraph.Node g : gates)
            if (leads.stream().noneMatch(l -> Math.hypot(l.x() - g.x(), l.z() - g.z()) <= 256)) leads.add(g);
        List<Integer> counts = new ArrayList<>();
        for (SkyGraph.Node l : leads) counts.add(1);
        for (SkyGraph.Node g : gates) {
            if (leads.contains(g)) continue;
            int best = -1;
            double bd = Double.MAX_VALUE;
            for (int i = 0; i < leads.size(); i++) {
                double d = Math.hypot(leads.get(i).x() - g.x(), leads.get(i).z() - g.z());
                if (d < bd) {
                    bd = d;
                    best = i;
                }
            }
            counts.set(best, counts.get(best) + 1);
        }
        assertEquals(counts, stars.stream().map(SkyGraph.Node::count).toList());
    }

    @Test
    void nearStarsFormConstellationsAndFarOnesStandAlone() {
        // Two clusters' worth of stars 30,000 apart, each a ring round its middle.
        List<SkyGraph.Node> gates = new ArrayList<>();
        for (int c = 0; c < 2; c++)
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3;
                gates.add(gate(c * 30_000 + Math.cos(a) * 3000, Math.sin(a) * 3000));
            }
        SkyStars.Sky sky = SkyStars.of(gates, 256, 6000);
        assertEquals(12, sky.stars().size());
        int roots = 0;
        for (int i = 0; i < 12; i++) {
            int j = sky.links()[i];
            if (j < 0) {
                roots++;
                continue;
            }
            assertTrue(Math.hypot(sky.stars().get(i).x() - sky.stars().get(j).x(), sky.stars().get(i).z() - sky.stars().get(j).z()) <= 6000);
            assertEquals(sky.stars().get(i).x() > 15_000, sky.stars().get(j).x() > 15_000, "a line never joins two clusters");
        }
        assertEquals(2, roots, "one figure per cluster");
        assertTrue(java.util.Arrays.stream(SkyStars.of(gates, 256, 0).links()).allMatch(x -> x < 0), "0: no lines");
    }

    @Test
    void moreGatesMakeALargerBrighterStar() {
        assertEquals(1, SkyMath.grow(1, 0.3, 32), 1e-6);
        assertTrue(SkyMath.grow(4, 0.3, 32) > SkyMath.grow(2, 0.3, 32));
        assertEquals(SkyMath.grow(32, 0.3, 32), SkyMath.grow(500, 0.3, 32), 1e-6, "it stops growing at the cap");
        assertTrue(SkyMath.size(SkyGraph.Kind.SATELLITE, SkyMath.grow(5, 0.3, 32), 1) > SkyMath.size(SkyGraph.Kind.SATELLITE, 1, 1));
    }

    /** The spyglass only adds far stars: through it, every star seen by eye is still there, exactly where it was. */
    @Test
    void theSpyglassOnlyAddsFarStars() {
        java.util.Random r = new java.util.Random(5);
        List<SkyGraph.Node> gates = new ArrayList<>();
        for (int i = 0; i < 500; i++) gates.add(gate((r.nextDouble() - 0.5) * 300_000, (r.nextDouble() - 0.5) * 300_000));
        var stars = SkyStars.merge(gates, 256);
        var eye = SkyMath.lights(stars, 100, -200, 8000, 48000, 8.0, 0);
        var glass = SkyMath.lights(stars, 100, -200, 8000, 48000, 8.0, 0, 16.0, 0);
        assertTrue(glass.size() > eye.size());
        java.util.Map<Long, SkyMath.Dir> seen = new java.util.HashMap<>();
        for (var l : glass) seen.put(l.id(), l.dir());
        for (var l : eye) assertEquals(l.dir(), seen.get(l.id()));
        for (var l : glass) assertEquals(stars.stream().filter(s -> s.id() == l.id()).findFirst().orElseThrow().count(), l.count(), "a star's count is its gates'");
    }

    private static java.util.Set<Long> ids(List<SkyGraph.Node> stars) {
        java.util.Set<Long> out = new java.util.HashSet<>();
        for (SkyGraph.Node n : stars) out.add(n.id());
        return out;
    }

    /**
     * The gates come from a hash map, in no set order: the stars do not depend on it. And once a star is up, adding
     * gates near it (of any kind, with any id) never moves it or changes its id (its sky name) while its lead stands.
     */
    @Test
    void shuffledGatesAndNewNearbyGatesNeverMoveAStarOrChangeItsId() {
        java.util.Random r = new java.util.Random(17);
        List<SkyGraph.Node> gates = new ArrayList<>();
        SkyGraph.Kind[] kinds = {SkyGraph.Kind.SATELLITE, SkyGraph.Kind.SIFT, SkyGraph.Kind.EYRIE};
        for (int i = 0; i < 700; i++)
            gates.add(new SkyGraph.Node((r.nextDouble() - 0.5) * 30_000, (r.nextDouble() - 0.5) * 30_000, kinds[r.nextInt(kinds.length)],
                    SkyGraph.Tint.NONE, false, r.nextLong()));
        SkyStars.Sky sky = SkyStars.of(gates, 256, 6000);
        for (int round = 0; round < 20; round++) {
            List<SkyGraph.Node> shuffled = new ArrayList<>(gates);
            java.util.Collections.shuffle(shuffled, r);
            assertEquals(SkyStars.of(gates, 256, 6000).stars(), SkyStars.of(shuffled, 256, 6000).stars(), "the order given changes nothing");
            assertEquals(sky.stars(), SkyStars.of(shuffled, 256, 6000, sky).stars(), "nothing new: the same sky");
            // A new gate beside a star: the largest kind and a small id, the two things that used to win the lead.
            SkyGraph.Node near = sky.stars().get(r.nextInt(sky.stars().size()));
            shuffled.add(new SkyGraph.Node(near.x() + 40, near.z() - 25, SkyGraph.Kind.EYRIE, SkyGraph.Tint.ORPHAN, false, Long.MIN_VALUE + round));
            java.util.Collections.shuffle(shuffled, r);
            SkyStars.Sky next = SkyStars.of(shuffled, 256, 6000, sky);
            java.util.Map<Long, SkyGraph.Node> after = new java.util.HashMap<>();
            for (SkyGraph.Node n : next.stars()) after.put(n.id(), n);
            for (SkyGraph.Node s : sky.stars()) {
                SkyGraph.Node a = after.get(s.id());
                assertNotNull(a, "a star keeps its id");
                assertEquals(s.x(), a.x());
                assertEquals(s.z(), a.z());
            }
            assertEquals(near.count() + 1, after.get(near.id()).count(), "the new gate joins the star beside it");
            gates = shuffled;
            sky = next;
        }
    }
}
