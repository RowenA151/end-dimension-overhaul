package io.github.rowena151.endoverhaul.sky;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SkyNamesTest {
    /** T22c: the Lattice's sky labels a gate by the same name the other skies give its light, or the one it was given. */
    @Test
    void aLatticeGateIsCalledWhatItsLightIsCalled() {
        long seed = SkyNames.nameSeed(20261214L);
        SkyGraph.Node lit = new SkyGraph.Node(1234 + 0.5, -567 + 0.5, SkyGraph.Kind.LATTICE, SkyGraph.Tint.NONE, false);
        assertEquals(lit.id(), SkyGraph.latticeGateId(1234, -567));
        assertEquals(SkyNames.generate(seed, lit.id()), SkyGraph.latticeGateName(1234, -567, seed, java.util.Map.of()));
        assertEquals("Rowen's Gate", SkyGraph.latticeGateName(1234, -567, seed, java.util.Map.of(lit.id(), "Rowen's Gate")));
        assertNotEquals(SkyGraph.latticeGateName(1234, -567, seed, java.util.Map.of()), SkyGraph.latticeGateName(1234, -566, seed, java.util.Map.of()));
    }

    @Test
    void aLightKeepsItsNameInItsWorld() {
        long seed = SkyNames.nameSeed(20261214L);
        for (long id = 0; id < 200; id++) assertEquals(SkyNames.generate(seed, id), SkyNames.generate(seed, id));
    }

    @Test
    void lightsGetTheirOwnNames() {
        long seed = SkyNames.nameSeed(42L);
        Set<String> names = new HashSet<>();
        int n = 2000;
        for (long id = 0; id < n; id++) names.add(SkyNames.generate(seed, SkyNames.mix(id)));
        assertTrue(names.size() > n * 0.9, "only " + names.size() + " different names in " + n);
    }

    @Test
    void anotherWorldNamesTheSameLightOtherwise() {
        int same = 0;
        for (long id = 0; id < 200; id++)
            if (SkyNames.generate(SkyNames.nameSeed(1L), id).equals(SkyNames.generate(SkyNames.nameSeed(2L), id))) same++;
        assertTrue(same < 20, same + " of 200 lights share their name across two worlds");
    }

    @Test
    void namesReadAsNames() {
        long seed = SkyNames.nameSeed(-7L);
        for (long id = 0; id < 3000; id++) {
            String s = SkyNames.generate(seed, id * 7919);
            assertFalse(s.isEmpty());
            assertTrue(s.length() <= SkyNames.MAX_LENGTH, s);
            assertTrue(Character.isUpperCase(s.charAt(0)), s);
            assertTrue(s.matches("[A-Za-z' ]+"), s);
            assertFalse(s.contains("  ") || s.endsWith(" ") || s.endsWith("'"), s);
            assertFalse(s.toLowerCase().matches(".*([a-z])\\1\\1.*"), "three of a letter: " + s);
        }
    }

    @Test
    void aPlayersNameIsTidied() {
        assertEquals("The Eye", SkyNames.tidy("  The §cEye  "));
        assertEquals("", SkyNames.tidy("   "));
        assertEquals(SkyNames.MAX_CUSTOM, SkyNames.tidy("x".repeat(80)).length());
    }

    @Test
    void aGateHalfKeepsItsIdWhereverItIsMoved() {
        UUID pair = UUID.randomUUID();
        assertEquals(SkyGraph.halfId(pair, 0), SkyGraph.halfId(pair, 0));
        assertNotEquals(SkyGraph.halfId(pair, 0), SkyGraph.halfId(pair, 1));
        assertNotEquals(SkyGraph.placeId(100, 200, SkyGraph.Kind.LATTICE), SkyGraph.placeId(100, 201, SkyGraph.Kind.LATTICE));
    }

    /** The sky is drawn from the camera every frame: a light seen from a little further on has moved a little, smoothly. */
    @Test
    void aLightSeenFromWhereTheCameraIsMovesSmoothly() {
        var lights = SkyMath.lights(List.of(new SkyGraph.Node(30_000, 4_000, SkyGraph.Kind.EYRIE, SkyGraph.Tint.NONE, false, 99L)),
                0, 0, 8000, 48000, 8.0, Math.toRadians(2));
        SkyMath.Light l = lights.get(0);
        assertEquals(99L, l.id());
        SkyMath.Light same = l.seenFrom(0, 0);
        assertEquals(l.dir().x(), same.dir().x(), 1e-12);
        assertEquals(l.reach(), same.reach(), 1e-12);
        double last = 0;
        SkyMath.Dir prev = l.dir();
        for (int step = 1; step <= 20; step++) {
            SkyMath.Light m = l.seenFrom(step * 4.0, 0);
            double moved = prev.angleTo(m.dir());
            assertTrue(moved > 0 && moved < Math.toRadians(0.05), "step " + step + " moved " + Math.toDegrees(moved) + " degrees");
            if (step > 1) assertEquals(last, moved, last * 0.2, "even steps");
            last = moved;
            prev = m.dir();
        }
    }
}
