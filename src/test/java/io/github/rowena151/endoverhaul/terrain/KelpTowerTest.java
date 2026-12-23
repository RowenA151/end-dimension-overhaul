package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class KelpTowerTest {
    @Test
    void everyStalkIsOnePieceAndFitsAChunk() {
        for (int wind = 0; wind < 360; wind += 25)
            for (int k = 0; k < 40; k++) {
                KelpTower t = new KelpTower(k * 7919L + wind, 13 + k % 11, Math.toRadians(wind));
                assertTrue(t.maxX - t.minX < 16 && t.maxZ - t.minZ < 16, "spans " + (t.maxX - t.minX) + " by " + (t.maxZ - t.minZ) + " at wind " + wind);
                Set<KelpTower.At> seen = new HashSet<>();
                ArrayDeque<KelpTower.At> todo = new ArrayDeque<>();
                todo.add(new KelpTower.At(0, 1, 0));
                while (!todo.isEmpty()) {
                    KelpTower.At a = todo.poll();
                    if (!t.mat.contains(a) || !seen.add(a)) continue;
                    for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) todo.add(new KelpTower.At(a.x() + d[0], a.y() + d[1], a.z() + d[2]));
                }
                assertEquals(t.mat.size(), seen.size(), "loose blocks on stalk " + k + " at wind " + wind);
            }
    }

    @Test
    void aTendrilLeadsUpEveryStalk() {
        for (int k = 0; k < 200; k++) {
            KelpTower t = new KelpTower(k * 104729L, 13 + k % 11, 0.44);
            assertNotNull(t.ladder, "no way up stalk " + k);
            assertEquals(2, t.ladder.y() - t.strands.get(t.ladder) + 1, "the climbing strand's tip");
            for (int y = 1; y <= t.ladder.y(); y++) assertTrue(!t.mat.contains(new KelpTower.At(t.ladder.x(), y, t.ladder.z())), "a blade is in the way of the climb");
            // and at its top one steps off onto the crown: a head's room over the climber, and a block beside with room over it
            KelpTower.At l = t.ladder;
            assertTrue(t.mat.contains(new KelpTower.At(l.x(), l.y() + 1, l.z())), "the strand hangs from nothing");
            boolean off = false;
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                off |= t.mat.contains(new KelpTower.At(l.x() + d[0], l.y() - 2, l.z() + d[1])) && !t.mat.contains(new KelpTower.At(l.x() + d[0], l.y() - 1, l.z() + d[1]))
                        && !t.mat.contains(new KelpTower.At(l.x() + d[0], l.y(), l.z() + d[1]));
            assertTrue(off, "no way off the strand onto the crown of stalk " + k);
        }
    }

    @Test
    void stalksLeanDownwind() {
        for (int k = 0; k < 50; k++) {
            KelpTower t = new KelpTower(k, 20, 0);
            assertTrue(t.maxX > -t.minX + 2, "stalk " + k + " runs " + t.minX + " to " + t.maxX);
        }
    }
}
