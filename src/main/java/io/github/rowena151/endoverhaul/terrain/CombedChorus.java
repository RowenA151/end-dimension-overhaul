package io.github.rowena151.endoverhaul.terrain;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * A chorus plant that has grown up in the wind of the Ribbons (Dec 23): a short stem, then a long crown that climbs away
 * downwind like a combed hedge, now and then forked, a flower at each tip. Every joint is one that vanilla's chorus holds
 * on to ({@link #holds}). Pure: the same roll gives the same plant.
 */
public final class CombedChorus {
    /** Most blocks a plant spreads from end to end along either axis. */
    public static final int SPREAD = 8;

    /** A block of it, from its root. */
    public record Cell(int x, int y, int z) {
        Cell to(int dx, int dy, int dz) {
            return new Cell(x + dx, y + dy, z + dz);
        }
    }

    private final Set<Cell> stems = new LinkedHashSet<>();
    private final List<Cell> flowers = new ArrayList<>();
    private final double wx, wz;

    /** @param wind the way the wind blows, an angle */
    public CombedChorus(long roll, double wind) {
        SplittableRandom r = new SplittableRandom(roll);
        double a = wind + (r.nextDouble() - 0.5) * 0.5;
        wx = Math.cos(a);
        wz = Math.sin(a);
        int stem = 3 + r.nextInt(2), steps = 2 + r.nextInt(3);
        Cell at = new Cell(0, 0, 0);
        stems.add(at);
        for (int i = 1; i < stem; i++) stems.add(at = at.to(0, 1, 0));
        Cell fork = at;
        crown(r, at, steps);
        if (r.nextDouble() < 0.6) { // a second crown beside the first, kept only if the plant still holds together
            Set<Cell> stemsWere = new LinkedHashSet<>(stems);
            List<Cell> flowersWere = new ArrayList<>(flowers);
            int side = r.nextBoolean() ? 1 : -1;
            boolean alongX = Math.abs(wx) >= Math.abs(wz);
            Cell out = alongX ? fork.to(0, 0, side) : fork.to(side, 0, 0);
            Cell up = out.to(0, 1, 0);
            boolean room = stems.add(out) & stems.add(up);
            crown(r, up, Math.max(2, steps - 1));
            if (!room || !holds()) {
                stems.clear();
                stems.addAll(stemsWere);
                flowers.clear();
                flowers.addAll(flowersWere);
            }
        }
    }

    /** Climbs downwind from the stem's top {@code at}, a step along and one or two up at a time, to a flower. */
    private void crown(SplittableRandom r, Cell at, int steps) {
        double ox = 0, oz = 0;
        for (int i = 0; i < steps; i++) {
            ox += Math.abs(wx);
            oz += Math.abs(wz);
            if (ox >= oz) {
                at = at.to((int) Math.signum(wx), 0, 0);
                ox -= 1;
            } else {
                at = at.to(0, 0, (int) Math.signum(wz));
                oz -= 1;
            }
            stems.add(at);
            for (int up = r.nextDouble() < 0.3 ? 2 : 1; up > 0; up--) stems.add(at = at.to(0, 1, 0));
        }
        flowers.add(at.to(0, 1, 0));
    }

    /** Whether vanilla's chorus would stay up: each stem on a stem or beside one that stands on something, and none squeezed. */
    public boolean holds() {
        for (Cell c : stems) {
            if (c.y == 0) continue;
            boolean above = filled(c.to(0, 1, 0)), below = filled(c.to(0, -1, 0)), held = stems.contains(c.to(0, -1, 0));
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                Cell n = c.to(d[0], 0, d[1]);
                if (!stems.contains(n)) continue;
                if (above && below) return false;
                held |= stems.contains(n.to(0, -1, 0)) || n.y == 0;
            }
            if (!held) return false;
        }
        for (Cell f : flowers) if (stems.contains(f) || !stems.contains(f.to(0, -1, 0))) return false;
        return true;
    }

    private boolean filled(Cell c) {
        return stems.contains(c) || flowers.contains(c);
    }

    public Set<Cell> stems() {
        return stems;
    }

    public List<Cell> flowers() {
        return flowers;
    }

    /** Its least and greatest x and z from its root: {x, x, z, z}. */
    public int[] bounds() {
        int[] b = new int[4];
        for (Cell c : stems) {
            b[0] = Math.min(b[0], c.x);
            b[1] = Math.max(b[1], c.x);
            b[2] = Math.min(b[2], c.z);
            b[3] = Math.max(b[3], c.z);
        }
        return b;
    }
}
