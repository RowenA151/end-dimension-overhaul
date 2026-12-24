package io.github.rowena151.endoverhaul.stray;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StrayShellTest {
    private static StrayLayout.Plan plan(long seed) {
        return StrayLayout.plan(seed, new StrayLayout.Shape(new int[] {8, 12, 20}[(int) (seed / 6 % 3)], 3, (int) (seed % 3), 1 + (int) (seed % 2)));
    }

    /** Walls and ribs leave every way through a door open, from where travellers come out to over their heads. */
    @Test
    void nothingOfTheShellStandsBeforeADoorOrOnAnArrival() {
        for (long seed = 0; seed < 200; seed++) {
            StrayLayout.Plan p = plan(seed);
            for (int room = 0; room < p.rooms().size(); room++) {
                StrayLayout.Room r = p.rooms().get(room);
                Set<List<Integer>> full = new HashSet<>();
                for (StrayShell.Bit b : StrayShell.of(p, room, seed * 31 + room)) full.add(List.of(b.x() + r.x(), b.y() + r.y(), b.z() + r.z()));
                StrayLayout.Spot s = p.arrival(room);
                for (int y = 0; y < 3; y++) assertTrue(!full.contains(List.of((int) Math.floor(s.x()), (int) s.y() + y, (int) Math.floor(s.z()))), "seed " + seed + ": something stands where one arrives in " + r);
                for (StrayLayout.Door d : p.doors()) if (d.room() == room)
                    for (int out = 0; out < 4; out++) for (int side = -1; side <= 1; side++) for (int y = 0; y < 3; y++)
                        assertTrue(!full.contains(List.of(d.x() + d.fx() * out + d.fz() * side, d.y() + y, d.z() + d.fz() * out + d.fx() * side)), "seed " + seed + ": the shell of " + r + " stands before " + d);
            }
        }
    }

    /** The pieces that broke off drift clear of the other platforms and stay on the hall's own ground. */
    @Test
    void piecesDriftClearOfTheOtherPlatforms() {
        for (long seed = 0; seed < 200; seed++) {
            StrayLayout.Plan p = plan(seed);
            for (int room = 0; room < p.rooms().size(); room++) {
                StrayLayout.Room r = p.rooms().get(room);
                for (StrayShell.Bit b : StrayShell.of(p, room, seed * 31 + room)) {
                    int x = b.x() + r.x(), z = b.z() + r.z();
                    assertTrue(Math.abs(x) <= StrayLayout.WIDTH && z <= StrayLayout.LENGTH, "seed " + seed + ": " + b + " of " + r + " left the hall's ground");
                    for (StrayLayout.Room o : p.rooms()) if (o != r) assertTrue(Math.hypot(x - o.x(), z - o.z()) > o.r() + 1.5, "seed " + seed + ": " + b + " of " + r + " drifted into " + o);
                }
            }
        }
    }

    /** Every platform on the way keeps a good part of its wall after the tear, and an arena is more open than closed. */
    @Test
    void theWallStandsRoundTheSmallOnesAndTheArenaIsOpen() {
        for (long seed = 0; seed < 200; seed++) {
            StrayLayout.Plan p = plan(seed);
            for (int room = 0; room <= p.lastArena(); room++) {
                StrayLayout.Room r = p.rooms().get(room);
                if (r.kind() == StrayLayout.Kind.SPAN) continue;
                Set<List<Integer>> feet = new HashSet<>();
                for (StrayShell.Bit b : StrayShell.of(p, room, seed * 31 + room)) if (b.foot()) feet.add(List.of(b.x(), b.z()));
                int closed = 0;
                for (int i = 0; i < 180; i++) {
                    double t = i * Math.PI / 90;
                    if (feet.contains(List.of((int) Math.round(Math.cos(t) * r.r()), (int) Math.round(Math.sin(t) * r.r())))) closed++;
                }
                double share = closed / 180.0;
                if (r.kind() == StrayLayout.Kind.ARENA) assertTrue(share < 0.6, "seed " + seed + ": the arena is shut in, " + share);
                else assertTrue(share > 0.2, "seed " + seed + ": hardly a wall round " + r + ", " + share);
            }
        }
    }

    /** All that stands is joined to a foot on the ground or to a door's frame; only what tore off with its rock floats. */
    @Test
    void nothingFloatsButWhatToreOff() {
        for (long seed = 0; seed < 200; seed++) {
            StrayLayout.Plan p = plan(seed);
            for (int room = 0; room < p.rooms().size(); room++) {
                StrayLayout.Room r = p.rooms().get(room);
                java.util.Map<List<Integer>, StrayShell.Bit> left = new java.util.HashMap<>();
                for (StrayShell.Bit b : StrayShell.of(p, room, seed * 31 + room)) left.merge(List.of(b.x(), b.y(), b.z()), b, (a, c) -> a.foot() || a.part() == StrayShell.Part.ROCK ? a : c);
                while (!left.isEmpty()) {
                    java.util.ArrayDeque<StrayShell.Bit> next = new java.util.ArrayDeque<>();
                    StrayShell.Bit first = left.values().iterator().next();
                    next.add(first);
                    left.remove(List.of(first.x(), first.y(), first.z()));
                    boolean held = false;
                    int size = 0;
                    while (!next.isEmpty()) {
                        StrayShell.Bit b = next.poll();
                        size++;
                        held |= b.foot() || b.part() == StrayShell.Part.ROCK;
                        for (StrayLayout.Door d : p.doors())
                            held |= d.room() == room && Math.hypot(b.x() + r.x() - d.x(), b.z() + r.z() - d.z()) < 2.5 && b.y() + r.y() - d.y() <= 5;
                        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                            StrayShell.Bit n = left.remove(List.of(b.x() + dx, b.y() + dy, b.z() + dz));
                            if (n != null) next.add(n);
                        }
                    }
                    assertTrue(held, "seed " + seed + ": " + size + " blocks float round " + r + ", from " + first);
                }
            }
        }
    }
}
