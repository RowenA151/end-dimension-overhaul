package io.github.rowena151.endoverhaul.dungeon;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Where in an arena one can walk to from its core (pure). A wave comes in only there, never on the top of a pillar, a lamp or a
 * broken wall, where a fighter could not reach it and it might not come down.
 */
public final class ArenaFooting {
    /** What one can stand on in the cell (x, y, z), all from the core: its top's height over the core's floor, or NaN where there is nothing or no room over it. */
    public interface Ground {
        double top(int x, int y, int z);
    }

    /** A cell to stand on, from the core. */
    public record Cell(int x, int y, int z) {}

    /** The most one jumps up. */
    static final double STEP = 1.25;

    private ArenaFooting() {}

    /** Every cell within {@code radius} columns and {@code tall} blocks up or down that can be walked to and back from beside the core. */
    public static Set<Cell> from(Ground g, int radius, int tall) {
        int wide = 2 * radius + 1, high = 2 * tall + 1;
        double[] top = new double[wide * wide * high];
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) for (int y = -tall; y <= tall; y++)
            top[((x + radius) * wide + z + radius) * high + y + tall] = x * x + z * z > radius * radius ? Double.NaN : g.top(x, y, z);
        Set<Cell> out = new HashSet<>();
        ArrayDeque<Cell> next = new ArrayDeque<>();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = -2; y <= 0; y++)
            if ((x != 0 || z != 0) && !Double.isNaN(top[((x + radius) * wide + z + radius) * high + y + tall]) && out.add(new Cell(x, y, z))) next.add(new Cell(x, y, z));
        while (!next.isEmpty()) {
            Cell c = next.poll();
            double from = top[((c.x + radius) * wide + c.z + radius) * high + c.y + tall];
            for (int i = 0; i < 4; i++) {
                int x = c.x + (i == 0 ? 1 : i == 1 ? -1 : 0), z = c.z + (i == 2 ? 1 : i == 3 ? -1 : 0);
                if (Math.abs(x) > radius || Math.abs(z) > radius) continue;
                for (int y = Math.max(-tall, c.y - 2); y <= Math.min(tall, c.y + 2); y++) {
                    double to = top[((x + radius) * wide + z + radius) * high + y + tall];
                    if (Math.abs(to - from) > STEP || Double.isNaN(to)) continue;
                    Cell n = new Cell(x, y, z);
                    if (out.add(n)) next.add(n);
                }
            }
        }
        return out;
    }
}
