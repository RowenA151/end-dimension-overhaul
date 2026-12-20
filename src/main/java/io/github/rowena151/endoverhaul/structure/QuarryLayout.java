package io.github.rowena151.endoverhaul.structure;

import java.util.ArrayList;
import java.util.List;

/**
 * The plan of a First quarry (w4 ticket C), a pure function of a seed and a few sizes: no Minecraft types, so it unit
 * tests. The pit is a rounded, slightly long rectangle (a superellipse) with ragged edges, cut in {@code tiers}
 * terraces {@code step} blocks high, deepest in the middle. A haul stair two blocks wide runs from the rim on one side
 * down to the floor, a block a step; the vault sits in the bottom face on the far side, facing the stair. Coordinates
 * are relative to the pit's middle; depth is in blocks below the ground's level there.
 */
public final class QuarryLayout {
    /** The four ways the stair may face, as (dx, dz): east, south, west, north. */
    public static final int[][] DIRS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

    public final int radius, tiers, step, maxDepth;
    /** Index into {@link #DIRS} of the way from the pit's middle out to the stair's top. */
    public final int dir;
    /** Half axes along x and z, blocks. */
    public final double ax, az;
    private final long seed;
    private final int span;
    private final int[] depth;
    private final boolean[] stairs;

    /** A spot in the plan: x, z (relative), and a seeded number for its own choices. */
    public record Spot(int x, int z, double roll) {}

    public QuarryLayout(long seed, int radius, int tiersMin, int tiersMax, int step) {
        this.seed = seed;
        this.radius = radius;
        this.step = step;
        int lo = Math.max(1, Math.min(tiersMin, tiersMax)), hi = Math.max(lo, Math.max(tiersMin, tiersMax));
        this.tiers = lo + (int) (unit(1) * (hi - lo + 1));
        this.maxDepth = tiers * step;
        double minor = radius * (0.72 + 0.18 * unit(2));
        boolean longX = unit(3) < 0.5;
        this.ax = longX ? radius : minor;
        this.az = longX ? minor : radius;
        this.dir = (int) (unit(4) * 4);
        this.span = radius + 3;
        int w = 2 * span + 1;
        int[] d = new int[w * w];
        for (int x = -span; x <= span; x++)
            for (int z = -span; z <= span; z++) d[(x + span) * w + z + span] = cut(x, z);
        // No lone pits or spurs: a cut column with fewer than two cut neighbours is left whole.
        int[] e = d.clone();
        for (int x = -span + 1; x < span; x++)
            for (int z = -span + 1; z < span; z++) {
                int i = (x + span) * w + z + span;
                if (d[i] == 0) continue;
                int n = (d[i + w] > 0 ? 1 : 0) + (d[i - w] > 0 ? 1 : 0) + (d[i + 1] > 0 ? 1 : 0) + (d[i - 1] > 0 ? 1 : 0);
                if (n < 2) e[i] = 0;
            }
        System.arraycopy(e, 0, d, 0, d.length);
        // The haul stair: a two-wide band from the rim inward (past the middle if it must), a block deeper each block,
        // never deeper than the cut, until it meets the floor.
        int[] o = DIRS[dir];
        int px = -o[1], pz = o[0];
        boolean[] st = new boolean[w * w];
        for (int l = 0; l <= 1; l++) {
            int prev = 0;
            boolean done = false;
            for (int u = span; u >= -span && !done; u--) {
                int x = o[0] * u + px * l, z = o[1] * u + pz * l;
                if (Math.abs(x) > span || Math.abs(z) > span) continue;
                int i = (x + span) * w + z + span;
                if (d[i] == 0) {
                    prev = 0;
                    continue;
                }
                d[i] = Math.min(d[i], prev + 1);
                st[i] = true;
                prev = d[i];
                done = d[i] >= maxDepth;
            }
        }
        this.stairs = st;
        this.depth = d;
    }

    /** The depth of the cut at (x, z) before the stair: {@code step} for each terrace edge the column lies inside. */
    private int cut(int x, int z) {
        double s = shape(x, z);
        if (s >= 1) return 0;
        double band = 0.66 / tiers;
        int k = 0;
        for (int t = 0; t < tiers; t++) if (s < 1 - t * band) k++;
        return k * step;
    }

    /** The pit's shape at (x, z): under 1 inside, with each column's own small raggedness. */
    double shape(int x, int z) {
        double p = 2.6;
        double s = Math.pow(Math.pow(Math.abs(x) / ax, p) + Math.pow(Math.abs(z) / az, p), 1 / p);
        return s + (hash(x * 7919L + z * 104729L + 11) - 0.5) * 0.12;
    }

    /** Depth of the cut at (x, z): 0 outside the pit, at most {@link #maxDepth}. */
    public int depth(int x, int z) {
        if (Math.abs(x) > span || Math.abs(z) > span) return 0;
        return depth[(x + span) * (2 * span + 1) + z + span];
    }

    /** Half the width of the square the plan covers (the pit and its rim). */
    public int span() {
        return span;
    }

    /** Whether (x, z) is on the haul stair (its last step is a floor column). */
    public boolean stair(int x, int z) {
        if (Math.abs(x) > span || Math.abs(z) > span) return false;
        return stairs[(x + span) * (2 * span + 1) + z + span];
    }

    /** The column the vault is set in: the first one out from the middle, away from the stair and off it, shallower than the floor. */
    public Spot vault() {
        int[] o = DIRS[dir];
        int u = 0;
        while (u < span && (stair(-o[0] * u, -o[1] * u) || depth(-o[0] * u, -o[1] * u) >= maxDepth)) u++;
        return new Spot(-o[0] * u, -o[1] * u, unit(5));
    }

    /** Where the sculk scar is centred: on the floor, off the middle a little, away from the vault's front. */
    public Spot sculk() {
        int[] o = DIRS[dir];
        int x = (int) Math.round(o[0] * 1.5 + -o[1] * (unit(6) * 4 - 2)), z = (int) Math.round(o[1] * 1.5 + o[0] * (unit(6) * 4 - 2));
        return new Spot(x, z, unit(7));
    }

    /** Where the lift frame's standing post is: just outside the rim, on the side right of the stair. */
    public Spot liftPost() {
        int[] o = DIRS[dir];
        int px = -o[1], pz = o[0];
        int u = 0;
        while (u <= span && depth(px * u, pz * u) > 0) u++;
        return new Spot(px * (u + 1), pz * (u + 1), unit(8));
    }

    /** The side of the pit opposite the lift post, as (dx, dz): where the frame's fallen post lies. */
    public int[] fallenSide() {
        int[] o = DIRS[dir];
        return new int[] {o[1], -o[0]};
    }

    /**
     * Up to {@code count} terrace or rim columns for stacks of cut blocks (or rubble): spread out, off the stair, the
     * vault's front and the lift; the rolls vary by {@code salt}.
     */
    public List<Spot> spots(int count, int salt, List<Spot> taken) {
        List<Spot> out = new ArrayList<>();
        Spot v = vault();
        int[] o = DIRS[dir];
        for (int t = 0; t < 40 && out.size() < count; t++) {
            double a = unit(salt * 131L + t * 2) * Math.PI * 2, r = 0.45 + unit(salt * 131L + t * 2 + 1) * 0.7;
            int x = (int) Math.round(Math.cos(a) * ax * r), z = (int) Math.round(Math.sin(a) * az * r);
            if (Math.abs(x) > span - 1 || Math.abs(z) > span - 1 || stair(x, z) || stair(x - o[0], z - o[1]) || stair(x + o[0], z + o[1])) continue;
            if (Math.abs(x - (v.x() + o[0])) <= 1 && Math.abs(z - (v.z() + o[1])) <= 1) continue;
            if (depth(x, z) >= maxDepth) continue; // the floor stays clear for the scar and the guard
            boolean clear = true;
            for (Spot s : out) if (Math.abs(s.x() - x) <= 2 && Math.abs(s.z() - z) <= 2) clear = false;
            for (Spot s : taken) if (Math.abs(s.x() - x) <= 2 && Math.abs(s.z() - z) <= 2) clear = false;
            if (clear) out.add(new Spot(x, z, unit(salt * 131L + t * 2 + 77)));
        }
        return out;
    }

    /** A seeded number in [0, 1) for {@code salt}. */
    public double unit(long salt) {
        return hash(salt * 0x9E3779B97F4A7C15L);
    }

    private double hash(long salt) {
        long h = seed ^ salt;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 11) * 0x1.0p-53;
    }
}
