package io.github.rowena151.endoverhaul.entity;

/**
 * A Wyrm's resting nook (pure; no Minecraft types): a one- or two-block hollow in the ground where it curls up. A cell
 * is a nook when it is open, has ground under it, and is walled on at least three sides; or walled on two with its one
 * open neighbour (also open with ground under it) walled on two more, so the pair is a short trench.
 */
public final class WyrmNook {
    private WyrmNook() {}

    /** What the finder may ask about the cell at an offset from the candidate. */
    @FunctionalInterface
    public interface Probe {
        /** Whether the block at (dx, dy, dz) from the candidate is solid. */
        boolean solid(int dx, int dy, int dz);
    }

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** Whether the candidate cell (0, 0, 0) is a nook. Returns 0 (no), 1 (a one-block nook) or 2 (a two-block trench). */
    public static int size(Probe p) {
        if (!open(p, 0, 0)) return 0;
        int walls = walls(p, 0, 0);
        if (walls >= 3) return 1;
        if (walls != 2) return 0;
        for (int[] s : SIDES) {
            if (p.solid(s[0], 0, s[1])) continue;
            if (open(p, s[0], s[1]) && walls(p, s[0], s[1]) >= 2) return 2;
        }
        return 0;
    }

    private static boolean open(Probe p, int dx, int dz) {
        return !p.solid(dx, 0, dz) && !p.solid(dx, 1, dz) && p.solid(dx, -1, dz);
    }

    private static int walls(Probe p, int dx, int dz) {
        int n = 0;
        for (int[] s : SIDES) if (p.solid(dx + s[0], 0, dz + s[1])) n++;
        return n;
    }
}
