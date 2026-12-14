package io.github.rowena151.endoverhaul.lattice;

import java.util.List;

/**
 * One cluster: a main stronghold (Overworld) / Eyrie (End) at the center, ringed by satellites.
 * All coordinates are Overworld blocks; multiply by {@link LatticeSettings#endScale()} for the End.
 */
public record Cluster(CellPos cell, int centerX, int centerZ, List<Satellite> satellites, int domainRadius) {
    public Cluster {
        satellites = List.copyOf(satellites);
    }

    public double distance(double x, double z) {
        double dx = x - centerX, dz = z - centerZ;
        return Math.sqrt(dx * dx + dz * dz);
    }

    public boolean inDomain(double x, double z) {
        return distance(x, z) <= domainRadius;
    }
}
