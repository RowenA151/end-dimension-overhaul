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
}
