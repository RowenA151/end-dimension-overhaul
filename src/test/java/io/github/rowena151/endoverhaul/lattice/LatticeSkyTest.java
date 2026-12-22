package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class LatticeSkyTest {
    @Test
    void aConstellationSitsInItsGatesBearingAndShrinksWithDistance() {
        var near = LatticeSky.constellations(0, 0, List.of(new int[] {0, 48000}), 0, 0, 0, 0, false, LatticeSky.Params.DEFAULT).get(0);
        var far = LatticeSky.constellations(0, 0, List.of(new int[] {0, 400000}), 0, 0, 0, 0, false, LatticeSky.Params.DEFAULT).get(0);
        // Due south: the horizontal part of the centre points along +z.
        assertTrue(near.centre().z() > 0.8 && Math.abs(near.centre().x()) < 1e-3, "not south: " + near.centre());
        assertTrue(near.radiusDegrees() > far.radiusDegrees());
        assertTrue(Math.abs(Math.toDegrees(Math.asin(near.centre().y()))) <= 30.0001, "outside the band");
        assertTrue(near.stars().size() >= 4 && near.stars().size() <= 7);
        var tight = new LatticeSky.Params(10, 1500, 8, 1.2, 18, 3, 3, 60000, 9000, 2.5, 14, 0);
        var t = LatticeSky.constellations(0, 0, List.of(new int[] {0, 48000}), 0, 0, 0, 0, false, tight).get(0);
        assertEquals(3, t.stars().size());
        assertTrue(Math.abs(Math.toDegrees(Math.asin(t.centre().y()))) <= 10.0001, "outside a configured band");
        // The constellation looks the way a Minecraft player at yaw 0 looks: same rule as LatticeNav.aim.
        double yaw = 0, lx = -Math.sin(Math.toRadians(yaw)), lz = Math.cos(Math.toRadians(yaw));
        assertTrue(near.centre().x() * lx + near.centre().z() * lz > 0.8);
    }

    @Test
    void theEntryAndTheAimedGateAreMarkedAndTheSameGateLooksTheSameEveryTime() {
        var a = LatticeSky.constellations(0, 0, List.of(new int[] {1000, 2000}, new int[] {-5000, 7}), 1000, 2000, -5000, 7, true, LatticeSky.Params.DEFAULT);
        assertTrue(a.get(0).entry() && !a.get(0).aimed());
        assertTrue(a.get(1).aimed() && !a.get(1).entry());
        var b = LatticeSky.constellations(0, 0, List.of(new int[] {1000, 2000}), 0, 0, 0, 0, false, LatticeSky.Params.DEFAULT);
        assertEquals(a.get(0).stars(), b.get(0).stars());
    }

    @Test
    void theMarkerIsOverheadAtTheOriginAndLowFarAway() {
        assertTrue(LatticeSky.marker(0, 1, LatticeSky.Params.DEFAULT)[1] > 0.99);
        double[] far = LatticeSky.marker(0, 1_000_000, LatticeSky.Params.DEFAULT);
        assertTrue(far[1] < 0.1 && far[2] < 0, "far south, it should be low in the north: " + java.util.Arrays.toString(far));
    }

    @Test
    void passingWellFiguresAreSmallerThanTheBoundFigureRiseAsTheyNearAndLookTheSameEveryTime() {
        var p = LatticeSky.Params.DEFAULT;
        var look = LatticeSky.WellLook.DEFAULT;
        for (int d : new int[] {100, 400, 1100, 5000}) {
            var gate = LatticeSky.constellations(0, 0, List.of(new int[] {0, d}), 0, 0, 0, d, true, p).get(0);
            var well = LatticeSky.wells(0, 0, List.of(new int[] {0, d}), look, p).get(0);
            assertTrue(well.radiusDegrees() < gate.radiusDegrees(), "a well figure as big as the bound one at " + d);
            assertTrue(well.stars().size() >= 2 && well.stars().size() <= 3);
            assertEquals(LatticeSky.Kind.WELL, well.kind());
            assertEquals(LatticeSky.Kind.GATE, gate.kind());
            assertTrue(well.centre().y() > 0 && Math.toDegrees(Math.asin(well.centre().y())) <= look.band() + 1e-6, "outside the well band");
        }
        var near = LatticeSky.wells(0, 0, List.of(new int[] {300, 200}), look, p).get(0);
        var far = LatticeSky.wells(0, 0, List.of(new int[] {3000, 2000}), look, p).get(0);
        // The same well from far off stands lower than near (it rises from the horizon as it nears).
        var farSame = LatticeSky.wells(-1000, -2000, List.of(new int[] {300, 200}), look, p).get(0);
        assertTrue(farSame.centre().y() < near.centre().y());
        assertNotNull(far);
        assertEquals(near.stars(), LatticeSky.wells(0, 0, List.of(new int[] {300, 200}), look, p).get(0).stars());
        // Sign stars sit inside the bound figure.
        var gate = LatticeSky.constellations(0, 0, List.of(new int[] {0, 2000}), 0, 0, 0, 2000, true, p).get(0);
        for (var d : LatticeSky.signStars(gate, 4)) {
            double cos = d.x() * gate.centre().x() + d.y() * gate.centre().y() + d.z() * gate.centre().z();
            assertTrue(Math.toDegrees(Math.acos(Math.min(1, cos))) <= gate.radiusDegrees() * 1.1, "a sign star outside its figure");
        }
    }

    /** Rowen (2026-12-21): a gate's figure has 1 + its real links, not a seeded 4-7; a well keeps its seeded count. */
    @Test
    void aGatesFigureHasOnePlusItsLinks() {
        for (int links = 0; links < 9; links++) {
            var c = LatticeSky.constellations(0, 0, java.util.List.of(new int[] {0, 4000}), 0, 0, 0, 4000, true, LatticeSky.Params.DEFAULT, links).get(0);
            org.junit.jupiter.api.Assertions.assertEquals(1 + links, c.stars().size());
        }
        var seeded = LatticeSky.constellations(0, 0, java.util.List.of(new int[] {0, 4000}), 0, 0, 0, 4000, true, LatticeSky.Params.DEFAULT, -1).get(0);
        org.junit.jupiter.api.Assertions.assertTrue(seeded.stars().size() >= 4 && seeded.stars().size() <= 7);
        org.junit.jupiter.api.Assertions.assertEquals(LatticeSky.MAX_FIGURE_STARS, LatticeSky.starsFor(500));
    }

    @Test
    void fixedStarsAlwaysShowClearOfTheBoundFigure() {
        var p = LatticeSky.Params.DEFAULT;
        var look = LatticeSky.StarLook.DEFAULT;
        var r = new java.util.Random(7);
        for (int n = 0; n < 200; n++) {
            int tx = r.nextInt(20000) - 10000, tz = r.nextInt(20000) - 10000;
            var bound = LatticeSky.constellations(0, 0, List.<int[]>of(new int[] {tx, tz}), 0, 0, tx, tz, true, p).get(0);
            LatticeSky.Dir was = null;
            for (int a = 0; a <= 720; a++) {
                // One star swung all round the traveller: above the horizon, clear of the bound figure, never jumping.
                double az = Math.toRadians(a / 2.0);
                double x = 500.5 - Math.sin(az) * 5000, z = 500.5 + Math.cos(az) * 5000;
                var d = LatticeSky.fixedStars(x, z, List.<int[]>of(new int[] {500, 500}), bound, 6, look).get(0);
                assertTrue(Math.toDegrees(Math.asin(d.y())) >= look.height() - 1e-6, "sunk");
                assertTrue(LatticeGlimpse.clearOf(d, bound.centre(), bound.radiusDegrees(), 6), "in the bound figure, target " + tx + " " + tz + " at " + a / 2.0);
                if (was != null) assertTrue(LatticeGlimpse.degrees(was, d) < 2, "the star jumped");
                was = d;
            }
        }
    }

    @Test
    void aClosedStarNeverTakesTheGazeFromAWell() {
        var well = LatticeSky.dir(0, Math.toRadians(20));
        var star = LatticeSky.dir(0, Math.toRadians(24));
        var gaze = LatticeSky.dir(0, Math.toRadians(23));
        var both = List.of(well, star);
        assertEquals(0, LatticeGlimpse.aimed(both, new boolean[] {true, false}, gaze, 6));
        assertEquals(1, LatticeGlimpse.aimed(both, new boolean[] {true, true}, gaze, 6));
        assertEquals(1, LatticeGlimpse.aimed(both, new boolean[] {true, false}, LatticeSky.dir(0, Math.toRadians(29)), 6));
    }
}
