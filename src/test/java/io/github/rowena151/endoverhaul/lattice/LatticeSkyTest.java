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
}
