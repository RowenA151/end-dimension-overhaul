package io.github.rowena151.endoverhaul.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BreathDeckTest {
    private static final BreathDeck.Params P = BreathDeck.Params.DEFAULT;
    private static final double R = 600;

    @Test
    void aCellStartsAtTheRimEndsAtTheEyeAndIsDeterministic() {
        assertEquals(R, BreathDeck.radiusAt(0, R, P), 1e-9);
        assertEquals(P.eye(), BreathDeck.radiusAt(1, R, P), 1e-9);
        for (int i = 0; i < 50; i++) {
            var a = BreathDeck.cell(77, i, 123456.5, R, 1, P);
            assertEquals(a, BreathDeck.cell(77, i, 123456.5, R, 1, P), "the same world time gives the same sky");
            assertTrue(a.distance() <= R + 1e-6 && a.distance() >= P.eye() - 1e-6, "cell " + i + " at " + a.distance());
        }
    }

    /** Rowen: "the clouds should always move towards the centre of the dragon's domain roughly". */
    @Test
    void everyCellDriftsInOnASlightSpiralFromAnywhereInTheDomain() {
        int moved = 0;
        for (int i = 0; i < 300; i++) {
            for (double t : new double[] {0, 3333.25, 71000}) {
                var a = BreathDeck.cell(5, i, t, R, 1, P);
                var b = BreathDeck.cell(5, i, t + 20, R, 1, P);
                if (b.shape() != a.shape()) continue; // it reached the eye and was seeded again at the rim
                if (b.distance() < 5) continue; // at the very centre (no eye now) the turn is nothing to measure
                double in = a.distance() - b.distance();
                assertTrue(in > 0, "cell " + i + " at " + t + " moved " + in + " blocks inward in a second");
                // Sideways travel: what is left of the step once the inward part is taken out.
                double step = Math.hypot(b.x() - a.x(), b.z() - a.z());
                double side = Math.sqrt(Math.max(0, step * step - in * in));
                assertTrue(side < in, "the spiral is slight: sideways " + side + " against inward " + in);
                // A fixed share of the inward speed out in the domain; less inside the swirl core, where the turn is capped.
                double want = P.spiral() * Math.min(1, (a.distance() + b.distance()) / 2 / P.swirlCore());
                assertEquals(want, side / in, 0.05, "sideways speed against inward speed at " + a.distance());
                // The angle always turns the same way.
                assertTrue(a.x() * b.z() - a.z() * b.x() > 0, "cell " + i + " turned the other way");
                // The drift the renderer glides the mesh by agrees with where the cells really go.
                double[] v = BreathDeck.drift(a.x(), a.z(), R, P);
                double period = step / 20 / Math.hypot(v[0], v[1]); // each cell's own cycle is within a fifth of the mean
                assertTrue(period > 0.75 && period < 1.35, "drift " + Math.hypot(v[0], v[1]) + " against a real " + step / 20);
                assertTrue(v[0] * (b.x() - a.x()) + v[1] * (b.z() - a.z()) > 0.98 * Math.hypot(v[0], v[1]) * step, "drift points the way the cell goes");
                moved++;
            }
        }
        assertTrue(moved > 800);
    }

    @Test
    void aCellIsNothingAtTheRimAndAtTheEyeSoItNeverPops() {
        for (int i = 0; i < 200; i++) {
            // Walk one cell through several trips: wherever its shape seed changes, it must be invisible on both sides.
            BreathDeck.Cell prev = BreathDeck.cell(9, i, 0, R, 1, P);
            for (double t = 1; t < 30000; t += 1) {
                BreathDeck.Cell c = BreathDeck.cell(9, i, t, R, 1, P);
                if (c.shape() != prev.shape()) {
                    assertTrue(prev.weight() < 0.01, "cell " + i + " vanished at the eye with weight " + prev.weight());
                    assertTrue(c.weight() < 0.01, "cell " + i + " appeared at the rim with weight " + c.weight());
                } else assertTrue(Math.abs(c.weight() - prev.weight()) < 0.02, "weight jumped");
                prev = c;
            }
        }
    }

    @Test
    void calmAirHasFewerCellsThanAStormAndTheTideSetsTheStrength() {
        assertEquals(P.calm(), BreathDeck.strength(0, P), 1e-9);
        assertEquals(1.0, BreathDeck.strength(1, P), 1e-9);
        int cells = BreathDeck.cells(R, P), calm = 0, storm = 0;
        assertEquals(Math.round(Math.PI * R * R / (P.spacing() * P.spacing())), cells);
        for (int i = 0; i < cells; i++) {
            if (BreathDeck.cell(3, i, 5000, R, 0.0, P).weight() > 0.01) calm++;
            if (BreathDeck.cell(3, i, 5000, R, 1.0, P).weight() > 0.01) storm++;
        }
        assertTrue(storm > cells * 0.6, storm + " of " + cells + " in a storm");
        assertTrue(calm < storm * 0.45 && calm > 0, calm + " in calm air against " + storm);
        assertEquals(P.maxCells(), BreathDeck.cells(1_000_000, P), "capped");
    }

    @Test
    void aStormCellTowersAndACalmOneLiesFlat() {
        double calmTop = 0, stormTop = 0;
        for (long s = 1; s <= 200; s++) {
            for (var b : BreathDeck.shape(s, 1, 0.2)) calmTop = Math.max(calmTop, b.y() + b.sy());
            for (var b : BreathDeck.shape(s, 1, 1.0)) stormTop = Math.max(stormTop, b.y() + b.sy());
            var boxes = BreathDeck.shape(s, 1, 1.0);
            assertTrue(boxes.size() >= 8 && boxes.size() <= 20, boxes.size() + " boxes");
            assertTrue(boxes.stream().anyMatch(BreathDeck.Box::core) && boxes.stream().anyMatch(b -> !b.core()));
            for (var b : boxes) {
                assertTrue(b.sx() >= 2 && b.sy() >= 2 && b.sz() >= 2 && b.sx() % 2 == 0 && b.sz() % 2 == 0, "chunky: " + b);
                assertTrue(Math.abs(b.x()) < 70 && Math.abs(b.z()) < 70 && b.y() > -6, "in reach of its cell: " + b);
            }
        }
        assertTrue(stormTop > 45 && stormTop < 80, "storm towers reach " + stormTop);
        assertTrue(calmTop < 20, "calm cells reach " + calmTop);
    }

    @Test
    void theInnerGlowOnlyFlickersInAStrongStorm() {
        int lit = 0;
        for (int i = 0; i < 400; i++)
            for (double t = 0; t < 400; t += 5) {
                assertEquals(0, BreathDeck.flash(1, i, t, 0.7, 1.0), "no glow at strength 0.7");
                double f = BreathDeck.flash(1, i, t, 1.0, 0.05);
                assertTrue(f >= 0 && f <= 1);
                if (f > 0.2) lit++;
            }
        assertTrue(lit > 20 && lit < 400 * 80 * 0.05, lit + " lit samples");
    }

    /** Only the lanes near the camera are worked out: none of the cells in reach may be outside them. */
    @Test
    void theLanesNearAPointHoldEveryCellInReach() {
        double big = 6000, reach = 700;
        int count = BreathDeck.cells(big, P);
        java.util.Random r = new java.util.Random(3);
        for (int k = 0; k < 12; k++) {
            double camR = 900 + r.nextDouble() * 5500, bearing = (r.nextDouble() - 0.5) * 2 * Math.PI, t = r.nextDouble() * 1e6;
            double px = Math.cos(bearing) * camR, pz = Math.sin(bearing) * camR;
            int[] lanes = BreathDeck.lanes(camR, bearing, reach, big, P);
            assertTrue(lanes[1] - lanes[0] + 1 < count / 4, "a few lanes, not the whole deck: " + (lanes[1] - lanes[0] + 1) + " of " + count);
            java.util.Set<Integer> in = new java.util.HashSet<>();
            for (int j = lanes[0]; j <= lanes[1]; j++) in.add(j % count);
            int near = 0;
            for (int i = 0; i < count; i++) {
                var c = BreathDeck.cell(11, i, t, big, 1, P);
                if (Math.hypot(c.x() - px, c.z() - pz) > reach) continue;
                near++;
                assertTrue(in.contains(i), "cell " + i + " is in reach but outside the lanes " + lanes[0] + ".." + lanes[1]);
                assertEquals(c.distance(), BreathDeck.distance(11, i, t, big, P), 1e-9);
            }
            assertTrue(near > 0);
        }
        assertEquals(count - 1, BreathDeck.lanes(100, 0, reach, big, P)[1], "near the centre every lane is in reach");
    }

    /** The build's early-out by life agrees with the full check by distance, cell for cell. */
    @Test
    void theLifeWindowPassesOverExactlyTheCellsOutOfReach() {
        double radius = 4000;
        for (double camR : new double[] {0, 30, 150, 900, 2500, 3990, 4300})
            for (double reach : new double[] {120, 400}) {
                double[] w = BreathDeck.lifeWindow(camR, reach, radius, P);
                for (int i = 0; i < 2000; i++)
                    for (double t : new double[] {0, 5555.5, 91234}) {
                        double life = BreathDeck.life(9, i, t, P);
                        double d = BreathDeck.distance(9, i, t, radius, P);
                        boolean in = Math.abs(d - camR) <= reach;
                        boolean kept = life >= w[0] - 1.0E-9 && life <= w[1] + 1.0E-9;
                        if (Math.abs(Math.abs(d - camR) - reach) > 1.0E-6) assertEquals(in, kept, "cell " + i + " at " + d + " from " + camR);
                    }
            }
        assertEquals(1, BreathDeck.lifeAt(P.eye(), radius, P), 1e-12);
        assertEquals(0, BreathDeck.lifeAt(radius, radius, P), 1e-12);
        assertEquals(0.3, BreathDeck.lifeAt(BreathDeck.radiusAt(0.3, radius, P), radius, P), 1e-9);
    }

    /** Rowen: the clouds drifting to the Eyrie went far too fast near the centre. Turn and inward speed are capped there. */
    @Test
    void nearTheCentreACellNeverWhipsRound() {
        double inward = (R - P.eye()) / P.cycle(); // blocks a tick for a cell of the mean cycle (curve 1: an even speed)
        double maxTurn = P.spiral() * inward / P.swirlCore(); // radians a tick at most
        int near = 0;
        for (int i = 0; i < 400; i++)
            for (double t : new double[] {100, 20000, 61000}) {
                var a = BreathDeck.cell(13, i, t, R, 1, P);
                var b = BreathDeck.cell(13, i, t + 20, R, 1, P);
                if (b.shape() != a.shape() || a.distance() > 120) continue;
                near++;
                double turn = Math.abs(Math.atan2(a.x() * b.z() - a.z() * b.x(), a.x() * b.x() + a.z() * b.z())) / 20;
                assertTrue(turn <= maxTurn * 1.3 + 1e-9, "cell " + i + " at " + a.distance() + " turns " + turn + " rad/tick, cap " + maxTurn);
                assertTrue((a.distance() - b.distance()) / 20 <= inward * 1.3, "cell " + i + " rushes in near the centre");
            }
        assertTrue(near > 0, "no cell came near the centre");
        assertEquals(0, P.eye(), "no clear eye: it read as a black hole from below");
        assertTrue(P.cycle() >= 72000, "slow: a cell takes at least three days from the rim in");
    }

    /** Better Clouds-style bodies: many round puffs of varied sizes, a tower in a strong storm, thin puffs at the fringe. */
    @Test
    void aCellIsAHeapOfSoftPuffsOfManySizes() {
        double calmTop = 0, stormTop = 0;
        for (long s = 1; s <= 200; s++) {
            var storm = BreathDeck.puffs(s, 1, 1.0);
            assertTrue(storm.size() >= 12 && storm.size() <= 40, storm.size() + " puffs");
            assertTrue(storm.stream().anyMatch(BreathDeck.Puff::core) && storm.stream().anyMatch(p -> !p.core()));
            double lo = Double.MAX_VALUE, hi = 0;
            for (var p : storm) {
                assertTrue(p.r() >= 2 && p.r() <= 20, "radius " + p.r());
                assertTrue(Math.hypot(p.x(), p.z()) < 50 && p.y() > -4, "in reach of its cell: " + p);
                lo = Math.min(lo, p.r());
                hi = Math.max(hi, p.r());
                stormTop = Math.max(stormTop, p.y() + p.r());
            }
            assertTrue(hi > lo * 2, "varied sizes: " + lo + ".." + hi);
            for (var p : BreathDeck.puffs(s, 1, 0.2)) calmTop = Math.max(calmTop, p.y() + p.r());
            assertEquals(storm, BreathDeck.puffs(s, 1, 1.0), "the same seed, the same cloud");
        }
        assertTrue(stormTop > calmTop + 10, "storm cells tower: " + stormTop + " against calm " + calmTop);
    }

    /**
     * T22d: from above the storm read as a field of round puffs. Puffs now differ in shape (flat base puffs, tall tower
     * puffs, long wisps), lumps and towers stand above a flat top sheet that merges the cells into one deck, and that
     * sheet is dense in a storm and thin in calm air.
     */
    @Test
    void aStormIsADeckWithTowersAndCalmAirIsThin() {
        int towersUp = 0;
        for (long s = 1; s <= 200; s++) {
            var storm = BreathDeck.puffs(s, 1, 1.0);
            double flat = storm.stream().filter(p -> p.core() && !p.upper()).mapToDouble(BreathDeck.Puff::stretch).average().orElse(0);
            assertTrue(flat > 1.2, "base puffs are flatter than round: " + flat);
            if (storm.stream().anyMatch(BreathDeck.Puff::upper)) towersUp++;
            for (var p : storm) if (p.upper()) assertTrue(p.y() > BreathDeck.SHEET_Y * 0.5, "an upper puff above its sheet: " + p);
            var stormSheets = BreathDeck.sheets(s, 1, 1.0);
            var calmSheets = BreathDeck.sheets(s, 1, 0.0);
            assertTrue(stormSheets.size() >= calmSheets.size());
            assertTrue(stormSheets.get(0).density() > calmSheets.get(0).density() * 3, "a storm's sheet is dense, calm air's thin");
            assertTrue(stormSheets.get(0).half() * 2 > 56, "a full cell's sheet spans the gap to the next cell, so the deck merges");
            assertTrue(BreathDeck.puffs(s, 1, 0.0).size() < storm.size(), "calm air: fewer puffs");
        }
        assertTrue(towersUp > 40 && towersUp < 140, "some storm cells, not all, raise towers out of the deck: " + towersUp);
    }

    /** Every cell drifts in to the centre; thinned, the deck over the Eyrie is about as dense as anywhere, not ten times. */
    @Test
    void theDeckIsNoMoreCrowdedOverTheEyrie() {
        double big = 3200, most = 1.6, mean = BreathDeck.cells(big, P) / (Math.PI * big * big);
        for (double r : new double[] {200, 400, 800, 1600}) {
            double kept = 0, all = 0;
            for (int i = 0; i < BreathDeck.cells(big, P); i++) {
                double d = BreathDeck.distance(21, i, 0, big, P);
                if (Math.abs(d - r) > r * 0.25) continue;
                all++;
                kept += BreathDeck.uncrowd(21, i, d, big, most);
            }
            double ring = Math.PI * r * r * (1.5625 - 0.5625);
            assertTrue(kept / ring < mean * most * 1.35, "at " + r + ": " + kept / ring / mean);
            assertTrue(kept / ring > mean * Math.min(most, all / ring / mean) * 0.65, "not bare at " + r + ": " + kept / ring / mean);
        }
    }
}
