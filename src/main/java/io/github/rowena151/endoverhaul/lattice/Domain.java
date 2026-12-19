package io.github.rowena151.endoverhaul.lattice;

/**
 * One dragon's territory: the cluster's own (the Eyrie's portal dragon, {@code wild == 0}) or one of its wild nests
 * ({@code wild} 1..n). Overworld blocks, like everything in the lattice; the End sees them times the end scale. Pure.
 *
 * @param cell    the cluster this domain belongs to
 * @param wild    0 for the cluster's main domain, else the wild nest's number (1-based); negative for a young dragon's
 *                small domain ({@link #young}: its parent nest and its own number)
 * @param centerX centre (the Eyrie, or the wild nest)
 * @param centerZ centre
 * @param radius  the domain's radius
 */
public record Domain(CellPos cell, int wild, int centerX, int centerZ, int radius) {
    /** The main domain's key is its cell's key (so saves from before wild dragons still read); a wild one's is hashed. */
    public long key() {
        return key(cell, wild);
    }

    public static long key(CellPos cell, int wild) {
        if (wild == 0) return cell.key();
        long h = cell.key() * 0x9E3779B97F4A7C15L + wild * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    /** A wild dragon's domain, or a young dragon's (they follow a wild domain's rules). */
    public boolean isWild() {
        return wild != 0;
    }

    /** Young dragons per nest the numbering leaves room for. */
    public static final int YOUNG_SLOTS = 8;

    /** The {@code wild} number of young dragon {@code index} (1-based) of wild nest {@code parentWild}. */
    public static int young(int parentWild, int index) {
        return -(parentWild * YOUNG_SLOTS + index);
    }

    /** A young dragon's small domain (docs/20): not a lattice nest, but one the registry keeps. */
    public boolean isYoung() {
        return wild < 0;
    }

    /** A young domain's parent nest number (its wild number), else 0. */
    public int parentWild() {
        return wild < 0 ? -wild / YOUNG_SLOTS : 0;
    }

    /** The key of a young domain's parent, else this domain's own key. */
    public long parentKey() {
        return wild < 0 ? key(cell, parentWild()) : key();
    }

    public double distance(double x, double z) {
        double dx = x - centerX, dz = z - centerZ;
        return Math.sqrt(dx * dx + dz * dz);
    }

    public boolean contains(double x, double z) {
        return distance(x, z) <= radius;
    }

    /** How far (x, z) lies past this domain's edge (negative inside). */
    public double pastEdge(double x, double z) {
        return distance(x, z) - radius;
    }

    @Override
    public String toString() {
        if (wild < 0) return cell + "/wild" + parentWild() + "/young" + (-wild % YOUNG_SLOTS);
        return wild == 0 ? cell.toString() : cell + "/wild" + wild;
    }
}
