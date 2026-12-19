package io.github.rowena151.endoverhaul.lattice;

/**
 * A point the Lattice's sky draws as a constellation and a traveller can be carried to (docs/07): an End position.
 * Since the Lattice Gates were cut, the only one a trip shows is its target (a locked star or a First well).
 */
public record LatticeStar(int x, int z) {
    public double distance(double px, double pz) {
        double dx = px - x, dz = pz - z;
        return Math.sqrt(dx * dx + dz * dz);
    }
}
