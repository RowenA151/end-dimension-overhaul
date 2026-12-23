package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The Bone Shoals: where the dragons fell, their broken ground, and their skeletons. */
class DragonfallTest {
    private static final Dragonfall.Settings S = Dragonfall.Settings.DEFAULT;
    private static final long[] SEEDS = {20261214L, -42L, 7L};

    private static Dragonfall falls(long seed) {
        return new Dragonfall(seed, S, (x, z) -> true);
    }

    private static Dragonfall.Site any(Dragonfall f) {
        for (int i = 0; ; i++) if (f.site(i, 0) != null) return f.site(i, 0);
    }

    /** Most grid cells have one with open void everywhere, each inside its own cell; a place is in one at most, and none lies where the void is not open. */
    @Test
    void eachFallKeepsToItsCell() {
        for (long seed : SEEDS) {
            Dragonfall f = falls(seed);
            int n = 0;
            for (int cx = -8; cx < 8; cx++)
                for (int cz = -8; cz < 8; cz++) {
                    Dragonfall.Site s = f.site(cx, cz);
                    if (s == null) continue;
                    n++;
                    double far = s.half() + s.reach();
                    assertTrue(s.x() - far >= cx * S.cell() && s.x() + far <= (cx + 1) * S.cell() && s.z() - far >= cz * S.cell() && s.z() + far <= (cz + 1) * S.cell(), "it reaches over its cell");
                    assertSame(s, f.at((int) s.x(), (int) s.z(), 0));
                }
            assertTrue(n > 200, n + " of 256 cells");
        }
        assertNull(new Dragonfall(7, S, (x, z) -> false).site(0, 0));
    }

    /** The ground stays in its band, and there is void between its plates. */
    @Test
    void theGroundIsBrokenAndKeepsItsBand() {
        for (long seed : SEEDS) {
            Dragonfall f = falls(seed);
            Dragonfall.Site s = any(f);
            Dragonfall.Column c = new Dragonfall.Column();
            int rock = 0, gap = 0, far = (int) (s.half() + s.reach());
            for (int x = (int) s.x() - far; x <= s.x() + far; x++)
                for (int z = (int) s.z() - far; z <= s.z() + far; z++) {
                    double out = s.outside(x + 0.5, z + 0.5);
                    if (out > 0) continue;
                    f.column(s, x, z, c);
                    if (c.rock()) {
                        rock++;
                        assertTrue(c.hi <= f.ceiling() && c.lo >= S.bottomMin() - 1 && c.hi > c.lo, "ground from " + c.lo + " to " + c.hi);
                    } else if (out < -s.reach() / 2) gap++;
                }
            assertTrue(rock > 4000, rock + " columns of ground");
            assertTrue(gap > 300, gap + " columns of void between the plates");
        }
    }

    /** The same seed makes the same bones, in its reach; the marrow runs from the tail to the skull; the skull's room is open to its jaws. */
    @Test
    void theSkeletonIsWhole() {
        for (long seed : SEEDS) {
            Dragonfall.Site s = any(falls(seed));
            DragonBones a = DragonBones.of(s, S, 0.04), b = DragonBones.of(s, S, 0.04);
            assertEquals(a.blocks(), b.blocks());
            assertEquals(a.allMarrow(), b.allMarrow());
            assertTrue(a.blocks() > 5000 && a.blocks() < 16000, a.blocks() + " bones");
            assertTrue(a.allMarrow().size() > 150, a.allMarrow().size() + " marrow");
            float last = 0;
            for (DragonBones.Marrow m : a.allMarrow()) {
                assertTrue(m.when() >= last && m.when() <= 1, "marrow out of order");
                last = m.when();
                assertTrue((a.at(m.x(), m.y(), m.z()) & DragonBones.MARROW) != 0, "marrow that is no bone");
            }
            int far = (int) (s.half() + s.reach()) + 40;
            double past = -1e9;
            for (int x = (int) s.x() - far; x <= s.x() + far; x++)
                for (int z = (int) s.z() - far; z <= s.z() + far; z++) {
                    if (s.outside(x + 0.5, z + 0.5) <= 0) continue;
                    for (int y = DragonBones.BOTTOM; y <= DragonBones.TOP; y++) if (a.at(x, y, z) != DragonBones.NONE) past = Math.max(past, s.outside(x + 0.5, z + 0.5));
                }
            assertTrue(past <= DragonBones.OVERHANG, "a bone " + past + " past the reach of the fall");
            // the first of it lies out along the tail, the last of it in the skull, by the jaws
            DragonBones.Marrow tail = a.allMarrow().get(0), head = a.allMarrow().get(a.allMarrow().size() - 1);
            assertTrue(s.u(tail.x(), tail.z()) < -60 * s.scale(), "the light starts at u " + s.u(tail.x(), tail.z()));
            assertTrue(Math.hypot(head.x() - a.mouth()[0], head.z() - a.mouth()[2]) < 26, "the light ends " + Math.hypot(head.x() - a.mouth()[0], head.z() - a.mouth()[2]) + " blocks from the jaws");
            int[] room = a.room();
            assertNotNull(room);
            assertEquals(DragonBones.NONE, a.at(room[0], room[1], room[2]));
            assertTrue(walk(a, room), "no way from the jaws to the room at " + room[0] + " " + room[1] + " " + room[2] + ", seed " + seed);
            var urns = a.urns(6);
            assertEquals(6, urns.size(), "room for urns, seed " + seed);
            assertEquals(java.util.Arrays.toString(room), java.util.Arrays.toString(urns.get(0)));
            Set<String> own = new HashSet<>();
            for (int[] u : urns) {
                assertTrue(own.add(java.util.Arrays.toString(u)), "two urns in one place, seed " + seed);
                assertTrue(a.at(u[0], u[1], u[2]) == DragonBones.NONE && a.at(u[0], u[1] - 1, u[2]) != DragonBones.NONE, "an urn in bone or in the air, seed " + seed);
            }
        }
    }

    /** The greatest dragon the config allows still fits under the top of the band bones may stand in, and in its ground's reach. */
    @Test
    void theGreatestFits() {
        Dragonfall.Settings big = new Dragonfall.Settings(true, S.cell(), 1, S.tries(), 1.15, 1.15, S.half(), S.reach(), S.top(), S.topVary(), S.plate(), S.crack(), S.tilt(), S.trough(), S.heave(),
                S.thickMin(), S.thickMax(), S.keel(), S.gone(), S.bottomMin());
        for (long seed = 1; seed <= 12; seed++) {
            Dragonfall.Site s = any(new Dragonfall(seed, big, (x, z) -> true));
            DragonBones b = DragonBones.of(s, big, 0.04);
            int far = (int) (s.half() + s.reach()) + 12;
            for (int x = (int) s.x() - far; x <= s.x() + far; x++)
                for (int z = (int) s.z() - far; z <= s.z() + far; z++) {
                    assertEquals(DragonBones.NONE, b.at(x, DragonBones.TOP, z), "sliced off at the top, seed " + seed);
                    if (s.outside(x + 0.5, z + 0.5) > DragonBones.OVERHANG)
                        for (int y = DragonBones.BOTTOM; y <= DragonBones.TOP; y++) assertEquals(DragonBones.NONE, b.at(x, y, z), "a bone past the reach, seed " + seed);
                }
        }
    }

    /** Whether a player's two blocks of height fit all the way from before the jaws to {@code to}. */
    private static boolean walk(DragonBones b, int[] to) {
        double[] m = b.mouth(), f = b.facing();
        int sx = (int) Math.floor(m[0] + f[0] * 6), sy = (int) Math.floor(m[1]), sz = (int) Math.floor(m[2] + f[1] * 6);
        ArrayDeque<int[]> open = new ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        open.add(new int[] {sx, sy, sz});
        while (!open.isEmpty()) {
            int[] p = open.poll();
            // only through the mouth: never more than a little to the side of the skull's own middle line
            double ox = p[0] + 0.5 - m[0], oz = p[2] + 0.5 - m[2], side = Math.abs(-ox * f[1] + oz * f[0]), along = ox * f[0] + oz * f[1];
            if (side > 4 || along > 7 || along < -20 || Math.abs(p[1] - m[1]) > 6) continue;
            if (b.at(p[0], p[1], p[2]) != DragonBones.NONE || b.at(p[0], p[1] + 1, p[2]) != DragonBones.NONE) continue;
            if (!seen.add(((long) p[0] << 40) ^ ((long) (p[2] & 0xFFFFF) << 12) ^ (p[1] & 0xFFF))) continue;
            if (Math.abs(p[0] - to[0]) + Math.abs(p[1] - to[1]) + Math.abs(p[2] - to[2]) <= 1) return true;
            for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) open.add(new int[] {p[0] + d[0], p[1] + d[1], p[2] + d[2]});
        }
        return false;
    }

    /** On foot, jumping cracks, from the brain case down the tongue bone and out between the jaws onto the open ground beside the skull; and so up to the chest as well. */
    @Test
    void theSkullIsEnteredOnFoot() {
        int shut = 0;
        StringBuilder which = new StringBuilder();
        for (long seed = -40; seed < 40; seed++) {
            Dragonfall f = falls(seed);
            Dragonfall.Site s = any(f);
            DragonBones b = DragonBones.of(s, S, 0.04);
            if (out(f, s, b)) continue;
            shut++;
            which.append(' ').append(seed);
        }
        assertTrue(shut == 0, shut + " of 80 skulls have no way in on foot, seeds" + which);
    }

    /** Six Breath Bones to a dragon, whatever its size: each a bone, open above it, clear of the ground, and near the jaws or under the ribs. */
    @Test
    void itsBreathBonesCanBeReached() {
        for (long seed = -40; seed < 40; seed++) {
            Dragonfall f = falls(seed);
            Dragonfall.Site s = any(f);
            DragonBones b = DragonBones.of(s, S, 0.07);
            assertEquals(6, b.lungs().size(), "seed " + seed);
            for (DragonBones.Lung l : b.lungs()) {
                assertEquals(DragonBones.BREATH, b.at(l.x(), l.y(), l.z()) & ~3, "seed " + seed);
                assertTrue(clear(f, s, b, l.x(), l.y() + 1, l.z()) && clear(f, s, b, l.x(), l.y() + 2, l.z()), "buried at " + l + ", seed " + seed);
            }
        }
    }

    private static boolean out(Dragonfall f, Dragonfall.Site s, DragonBones b) {
        double[] m = b.mouth(), w = b.facing();
        ArrayDeque<int[]> open = new ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        open.add(b.room());
        int ground = 0;
        while (!open.isEmpty()) {
            int[] p = open.poll();
            if (!seen.add((long) p[0] << 40 ^ (long) (p[2] & 0xFFFFF) << 16 ^ p[1] & 0xFFFF)) continue;
            double side = Math.abs((p[0] + 0.5 - m[0]) * w[1] - (p[2] + 0.5 - m[2]) * w[0]);
            if (side > 9 && b.at(p[0], p[1] - 1, p[2]) == DragonBones.NONE && ++ground > 40) return true;
            // where a player could have come from: a step or a jump over a crack two wide, up one or down three
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                for (int far = 1; far <= 3; far++)
                    for (int up = -1; up <= 3; up++) {
                        int x = p[0] + d[0] * far, y = p[1] + up, z = p[2] + d[1] * far, over = Math.max(y, p[1]) + (up == 0 && far == 1 ? 1 : 2);
                        if (clear(f, s, b, x, y - 1, z)) continue;
                        boolean free = true;
                        for (int i = 0; i <= far && free; i++)
                            for (int h = i == 0 ? p[1] : i == far ? y : Math.max(y, p[1]); h <= over && free; h++) free = clear(f, s, b, p[0] + d[0] * i, h, p[2] + d[1] * i);
                        if (free) open.add(new int[] {x, y, z});
                    }
        }
        return false;
    }

    private static boolean clear(Dragonfall f, Dragonfall.Site s, DragonBones b, int x, int y, int z) {
        if (b.at(x, y, z) != DragonBones.NONE) return false;
        Dragonfall.Column c = new Dragonfall.Column();
        f.column(s, x, z, c);
        return !c.rock() || y + 0.5 > c.hi || y + 0.5 < c.lo;
    }
}
