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
        assertEquals(3, stars.get(0).count(), "three gates within 256 blocks are one star");
        assertEquals(0, stars.get(0).x(), 1e-9, "the star sits on its first gate");
        assertEquals(1, stars.get(1).count());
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
        var after = SkyStars.merge(gates, 256);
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
        // The same greedy rule, brute force: each gate joins the nearest star already made within 256, else starts one.
        List<SkyGraph.Node> leads = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        for (SkyGraph.Node g : gates) {
            int best = -1;
            double bd = Double.MAX_VALUE;
            for (int i = 0; i < leads.size(); i++) {
                double d = Math.hypot(leads.get(i).x() - g.x(), leads.get(i).z() - g.z());
                if (d <= 256 && d < bd) {
                    bd = d;
                    best = i;
                }
            }
            if (best < 0) {
                leads.add(g);
                counts.add(1);
            } else counts.set(best, counts.get(best) + 1);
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
            assertEquals(i / 6, j / 6, "a line never joins two clusters");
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
}
