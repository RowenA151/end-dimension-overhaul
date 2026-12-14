package io.github.rowena151.endoverhaul.lattice;

/** One satellite of a cluster, at Overworld (x, z). */
public record Satellite(CellPos cell, int index, int x, int z) {
    public long distanceSq(double px, double pz) {
        double dx = px - x, dz = pz - z;
        return (long) (dx * dx + dz * dz);
    }
}
