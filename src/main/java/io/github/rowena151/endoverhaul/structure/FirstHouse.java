package io.github.rowena151.endoverhaul.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntBinaryOperator;
import java.util.function.IntToDoubleFunction;

/**
 * Where one house shell of a First village stands (2026-12-22), offsets from the well's Heart: the middle of its door
 * wall {@code (x, z)}, the way its door faces {@code (dx, dz)} (a cardinal, toward the Heart), its {@link Kind}, and the
 * height {@code y} of its floor block. House cells are {@code (u, v)}: {@code u} across the door wall, {@code v} back
 * from it. Pure maths, no Minecraft types: which houses stand is settled once, when the structure starts, and saved
 * with the piece, so every chunk builds the same ones.
 */
public record FirstHouse(int x, int z, int dx, int dz, Kind kind, int y) {
    /** The shells: half width, depth, wall height, and whether a gable roof stands over it. */
    public enum Kind {
        HALL(3, 6, 3, true), TOWER(2, 5, 7, false), COTTAGE(2, 5, 3, true), LODGE(3, 5, 3, true);

        public final int half, depth, walls;
        public final boolean roof;

        Kind(int half, int depth, int walls, boolean roof) {
            this.half = half;
            this.depth = depth;
            this.walls = walls;
            this.roof = roof;
        }
    }

    /** Nothing of a house stands nearer the Heart than this: the court and what the First raise in it are inside. */
    public static final double COURT = 11.8;

    public int cellX(int u, int v) {
        return x - dz * u - dx * v;
    }

    public int cellZ(int u, int v) {
        return z + dx * u - dz * v;
    }

    public int[] encode() {
        return new int[] {x, z, dx, dz, kind.ordinal(), y};
    }

    public static FirstHouse decode(int[] a, int at) {
        return new FirstHouse(a[at], a[at + 1], a[at + 2], a[at + 3], Kind.values()[Math.floorMod(a[at + 4], Kind.values().length)], a[at + 5]);
    }

    /** The house's own cells and the doorstep, {x, z} offsets from the Heart. */
    public List<int[]> cells() {
        List<int[]> out = new ArrayList<>();
        for (int u = -kind.half; u <= kind.half; u++)
            for (int v = 0; v < kind.depth; v++) out.add(new int[] {cellX(u, v), cellZ(u, v)});
        out.add(new int[] {cellX(0, -1), cellZ(0, -1)});
        return out;
    }

    /**
     * The houses of one village: up to {@code want}, spread round the court, each on ground that holds it.
     *
     * @param rand   the site's seeded rolls (salt to 0..1)
     * @param taken  what the court already holds, {x, z}: a house keeps two blocks off
     * @param reach  farthest from the Heart a house may stand
     * @param ground height of the ground at an offset, relative to the Heart, as it will be once the village's ground is raised
     */
    public static List<FirstHouse> plan(int want, IntToDoubleFunction rand, List<int[]> taken, double reach, IntBinaryOperator ground) {
        List<FirstHouse> out = new ArrayList<>();
        List<int[]> full = new ArrayList<>(taken);
        double a0 = rand.applyAsDouble(3000) * Math.PI * 2;
        for (int i = 0; i < want; i++) {
            Kind kind = Kind.values()[i % Kind.values().length];
            FirstHouse h = null;
            for (int t = 0; t < 9 && h == null; t++) {
                double a = a0 + i * Math.PI * 2 / want + (t + 1) / 2 * (t % 2 == 0 ? 1 : -1) * Math.toRadians(11);
                for (double r = COURT + 2; r <= reach && h == null; r += 0.5) h = at(kind, a, r, full, reach, ground);
            }
            if (h == null) continue;
            out.add(h);
            full.addAll(h.cells());
        }
        return out;
    }

    /** A house of {@code kind} with its middle at angle {@code a}, {@code r} out, or null where it does not fit. */
    private static FirstHouse at(Kind kind, double a, double r, List<int[]> full, double reach, IntBinaryOperator ground) {
        double mx = Math.cos(a) * r, mz = Math.sin(a) * r;
        int dx = Math.abs(mx) >= Math.abs(mz) ? -(int) Math.signum(mx) : 0, dz = dx != 0 ? 0 : -(int) Math.signum(mz);
        int x = (int) Math.round(mx + dx * (kind.depth - 1) / 2.0), z = (int) Math.round(mz + dz * (kind.depth - 1) / 2.0);
        FirstHouse h = new FirstHouse(x, z, dx, dz, kind, 0);
        for (int[] c : h.cells()) {
            double d = Math.hypot(c[0], c[1]);
            if (d < COURT - 1 || d > reach) return null;
            for (int[] f : full) if (Math.abs(f[0] - c[0]) <= 2 && Math.abs(f[1] - c[1]) <= 2) return null;
        }
        // Its floor: the middle of the ground at its corners and door, which must not step more than it can be dug in or propped.
        int w = kind.half, b = kind.depth - 1;
        int[][] spots = {{0, -1}, {-w, 0}, {w, 0}, {-w, b}, {w, b}, {0, b / 2}};
        int[] g = new int[spots.length];
        for (int i = 0; i < g.length; i++) {
            g[i] = ground.applyAsInt(h.cellX(spots[i][0], spots[i][1]), h.cellZ(spots[i][0], spots[i][1]));
            if (Math.abs(g[i]) > 5) return null;
        }
        java.util.Arrays.sort(g);
        if (g[g.length - 1] - g[0] > 3) return null;
        return new FirstHouse(x, z, dx, dz, kind, g[g.length / 2]);
    }
}
