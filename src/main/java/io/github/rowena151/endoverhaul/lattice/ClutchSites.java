package io.github.rowena151.endoverhaul.lattice;

import java.util.ArrayList;
import java.util.List;

/**
 * Where Wyrm Clutches lie (change plan Dec 20, Chorus Grove: "random-gen egg structures that keep part of a domain alive
 * on their own"): at most one per square cell of {@code spacing} End blocks, at a seeded spot in it, kept only where the
 * spot falls in a domain's rim band ({@code inner}..{@code outer} of the nearest domain's radius from its centre). World gen
 * builds a clutch there if there is ground; the server gives life round it while its brood eggs lie there. Pure seed and
 * position maths, no Minecraft types: thread safe, so world gen and the server agree on every site.
 */
public final class ClutchSites {
    private ClutchSites() {}

    /** Clutch placement: on or off, the grid, the chance per cell, the rim band as shares of a domain's radius. */
    public record Settings(boolean enabled, int spacing, double chance, double inner, double outer) {
        public static final Settings DEFAULT = new Settings(true, 320, 0.8, 0.45, 1.2);
    }

    /** One clutch's centre, End blocks. */
    public record Site(int x, int z) {
        public double distance(double px, double pz) {
            return Math.hypot(px - (x + 0.5), pz - (z + 0.5));
        }
    }

    /** The cell holding End block coordinate {@code v}. */
    public static int cell(double v, int spacing) {
        return (int) Math.floor(v / spacing);
    }

    /** The clutch in cell (ci, cj), or null where it has none. Its spot keeps 16 blocks from the cell's edges. */
    public static Site inCell(ClusterLattice l, int ci, int cj, Settings s) {
        if (!s.enabled() || s.spacing() <= 0 || s.chance() <= 0) return null;
        long seed = l.seed();
        if (unit(seed, ci, cj, 1) >= s.chance()) return null;
        int margin = Math.min(16, s.spacing() / 4), span = Math.max(1, s.spacing() - 2 * margin);
        int x = ci * s.spacing() + margin + (int) (unit(seed, ci, cj, 2) * span);
        int z = cj * s.spacing() + margin + (int) (unit(seed, ci, cj, 3) * span);
        int e = Math.max(1, l.settings().endScale());
        Domain d = l.nearestEdgeDomain((x + 0.5) / e, (z + 0.5) / e);
        if (d == null || d.radius() <= 0) return null;
        double f = d.distance((x + 0.5) / e, (z + 0.5) / e) / d.radius();
        return f >= s.inner() && f <= s.outer() ? new Site(x, z) : null;
    }

    /** Every clutch whose centre lies within {@code radius} of End (x, z). */
    public static List<Site> near(ClusterLattice l, double x, double z, double radius, Settings s) {
        if (!s.enabled() || s.spacing() <= 0) return List.of();
        List<Site> out = new ArrayList<>(1);
        for (int ci = cell(x - radius, s.spacing()); ci <= cell(x + radius, s.spacing()); ci++)
            for (int cj = cell(z - radius, s.spacing()); cj <= cell(z + radius, s.spacing()); cj++) {
                Site site = inCell(l, ci, cj, s);
                if (site != null && site.distance(x, z) <= radius) out.add(site);
            }
        return out;
    }

    /** The clutch whose centre lies in the 16x16 chunk (cx, cz), or null: what world gen builds there. */
    public static Site inChunk(ClusterLattice l, int cx, int cz, Settings s) {
        if (!s.enabled() || s.spacing() <= 0) return null;
        Site site = inCell(l, cell(cx * 16 + 8, s.spacing()), cell(cz * 16 + 8, s.spacing()), s);
        return site != null && site.x() >> 4 == cx && site.z() >> 4 == cz ? site : null;
    }

    /** A stable roll in [0, 1) for cell (i, j) and a salt. */
    static double unit(long seed, int i, int j, int salt) {
        long h = seed ^ 0x6A09E667F3BCC909L * (salt + 7);
        h ^= i * 0xC2B2AE3D27D4EB4FL;
        h = Long.rotateLeft(h, 29) ^ j * 0x85EBCA77C2B2AE63L;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }
}
