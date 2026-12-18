package io.github.rowena151.endoverhaul.sky;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** What the server checks of the sky on its own: a scan's reach and darkness, a lock's border, the sky's cap. */
class SkyServerChecksTest {
    private static final double HALFWAY = 8000, LATTICE_HALFWAY = 48000, SPYGLASS = 40000;

    @Test
    void aStarIsInReachExactlyWhenTheClientStillDrawsIt() {
        double h = SkyMath.horizon(SPYGLASS, HALFWAY);
        for (double d : new double[] {0, 1000, SPYGLASS * 0.99, SPYGLASS, SPYGLASS * 1.01}) {
            boolean in = SkyMath.inRange(100 + d, 50, SkyGraph.Kind.SATELLITE, 100, 50, HALFWAY, LATTICE_HALFWAY, SPYGLASS);
            assertEquals(SkyMath.rangeFade(d / HALFWAY, h, 0.3) > 0, in, "at " + d);
        }
        // A Lattice Gate reaches as much further as its own halfway distance is.
        assertTrue(SkyMath.inRange(SPYGLASS * 5, 0, SkyGraph.Kind.LATTICE, 0, 0, HALFWAY, LATTICE_HALFWAY, SPYGLASS));
        assertFalse(SkyMath.inRange(SPYGLASS * 5, 0, SkyGraph.Kind.EYRIE, 0, 0, HALFWAY, LATTICE_HALFWAY, SPYGLASS));
    }

    @Test
    void theStarsAreOutAtNightAndNotByDay() {
        // Vanilla's time of day: 0 noon, 0.5 midnight.
        assertEquals(0.0F, SkyMath.starBrightness(0.0F));
        assertEquals(0.5F, SkyMath.starBrightness(0.5F), 1e-4);
        assertTrue(SkyMath.brightness(SkyMath.starBrightness(0.0F), 0) <= 0.01F, "stars by day");
        assertTrue(SkyMath.brightness(SkyMath.starBrightness(0.5F), 0) > 0.9F, "no stars at midnight");
        assertTrue(SkyMath.brightness(SkyMath.starBrightness(0.5F), 1) <= 0.01F, "stars through full rain");
    }

    @Test
    void aLockIsKeptInsideTheBorder() {
        assertArrayEquals(new int[] {700, -900}, StarLock.clamp(700.4, -899.6, 0, 0, 60_000_000, 16));
        assertArrayEquals(new int[] {984, -984}, StarLock.clamp(5000, -5000, 0, 0, 2000, 16));
        // Round its centre, not the origin.
        assertArrayEquals(new int[] {1984, 16}, StarLock.clamp(9000, -9000, 1000, 1000, 2000, 16));
        // Narrower than the margin: its centre.
        assertArrayEquals(new int[] {5, 5}, StarLock.clamp(100, -100, 5, 5, 10, 16));
    }

    private static SkyGraph.Placed at(double x, double z, long id) {
        SkyGraph.Node n = new SkyGraph.Node(x, z, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.DORMANT, false, id);
        return new SkyGraph.Placed(n, "minecraft:the_end", x, z);
    }

    @Test
    void theCapDropsTheFurthestUntouchedGatesFromAnyPlayer() {
        List<SkyGraph.Placed> fixed = List.of(at(1e6, 1e6, 1));
        // Given far ones first (as a fixed-order fill would put a far cluster's gates before a near one's).
        List<SkyGraph.Placed> dim = new ArrayList<>();
        dim.add(at(90_000, 0, 10));
        dim.add(at(0, 70_000, 11));
        dim.add(at(500, 0, 12));
        dim.add(at(200_000, 1000, 13));
        dim.add(at(201_000, 1000, 14));
        List<double[]> players = List.of(new double[] {0, 0}, new double[] {200_000, 0});
        var out = SkyGraph.fill(fixed, dim, players, 4, 0, 65536);
        assertEquals(List.of(1L, 12L, 13L, 14L), out.stream().map(p -> p.node().id()).toList(), "not nearest a player first");
        // Ties go by id, whatever order they come in.
        var tie = SkyGraph.fill(List.of(), List.of(at(10, 0, 9), at(-10, 0, 3)), List.<double[]>of(new double[] {0, 0}), 1, 0, 65536);
        assertEquals(3L, tie.get(0).node().id());
        // Within keepWithin of a player a gate shows even past the cap (an old, lower cap), never past the hard cap.
        var kept = SkyGraph.fill(fixed, dim, players, 1, 2000, 65536);
        assertEquals(List.of(1L, 12L, 13L, 14L), kept.stream().map(p -> p.node().id()).toList());
        assertEquals(2, SkyGraph.fill(fixed, dim, players, 1, 2000, 2).size());
        // The registry's own lights are never dropped for dim ones.
        assertEquals(fixed, SkyGraph.fill(fixed, dim, players, 0, 0, 65536));
    }
}
