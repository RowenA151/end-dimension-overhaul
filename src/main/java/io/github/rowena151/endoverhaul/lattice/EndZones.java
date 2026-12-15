package io.github.rowena151.endoverhaul.lattice;

/**
 * The biome layer's distance rule (docs/11): biomes follow distance from the nearest domain, not noise. Inside a
 * domain is Chorus Grove; a band either side of its edge is the First Margin; beyond is the End Wastes, then the outer
 * Wastes (Crystal Shelf); far beyond, the deep Wastes (Void Kelp Forest). Pure: Overworld-block distances on the lattice.
 */
public final class EndZones {
    private EndZones() {}

    public enum Zone { GROVE, MARGIN, WASTES, SHELF, DEEP }

    /**
     * How far Overworld (x, z) lies past the nearest domain edge (negative inside a domain). Domains differ in size,
     * so this is the least of distance minus radius over the 3×3 cells around, not the nearest centre's.
     */
    public static double pastEdge(ClusterLattice lattice, double x, double z) {
        Cluster d = domainCluster(lattice, x, z);
        return d.distance(x, z) - d.domainRadius();
    }

    /** The cluster whose domain edge is nearest Overworld (x, z) (least distance minus radius over the 3×3 cells around). */
    public static Cluster domainCluster(ClusterLattice lattice, double x, double z) {
        CellPos c = lattice.cellAt(x, z);
        double best = Double.MAX_VALUE;
        Cluster found = null;
        for (int di = -1; di <= 1; di++)
            for (int dj = -1; dj <= 1; dj++) {
                Cluster cl = lattice.cluster(c.i() + di, c.j() + dj);
                double d = cl.distance(x, z) - cl.domainRadius();
                if (d < best) {
                    best = d;
                    found = cl;
                }
            }
        return found;
    }

    /**
     * @param x End block x
     * @param z End block z
     * @param margin half-width of the First Margin band, Overworld blocks
     * @param deep how far past a domain's edge the deep Wastes begin, Overworld blocks
     */
    public static Zone zone(ClusterLattice lattice, double x, double z, double margin, double deep) {
        return zone(lattice, x, z, margin, deep, deep);
    }

    /**
     * As {@link #zone(ClusterLattice, double, double, double, double)}, with the outer Wastes from {@code shelf} out to
     * {@code deep} as the Crystal Shelf (none when {@code shelf} is at or past {@code deep}).
     */
    public static Zone zone(ClusterLattice lattice, double x, double z, double margin, double deep, double shelf) {
        double scale = lattice.settings().endScale();
        double ox = x / scale, oz = z / scale;
        double past = pastEdge(lattice, ox, oz);
        if (past <= -margin) return Zone.GROVE;
        if (past <= margin) return Zone.MARGIN;
        double d = Math.max(deep, margin + 1);
        if (past >= d) return Zone.DEEP;
        return past >= Math.max(shelf, margin + 1) ? Zone.SHELF : Zone.WASTES;
    }
}
