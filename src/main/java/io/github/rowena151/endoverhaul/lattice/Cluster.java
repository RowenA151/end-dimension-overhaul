package io.github.rowena151.endoverhaul.lattice;

import java.util.ArrayList;
import java.util.List;

/**
 * One cluster: a main stronghold (Overworld) / Eyrie (End) at the center, ringed by satellites, and (in about half of
 * them) one or two wild dragon nests out past the domain's edge, each the centre of a smaller domain of its own.
 * All coordinates are Overworld blocks; multiply by {@link LatticeSettings#endScale()} for the End.
 *
 * @param baseAngle the bearing (radians) of satellite 0's spoke; satellite k's spoke is baseAngle + k * 2pi / count
 * @param wild      the wild nests' domains (wild 1..n), empty in most clusters
 */
public record Cluster(CellPos cell, int centerX, int centerZ, List<Satellite> satellites, int domainRadius, double baseAngle, List<Domain> wild) {
    public Cluster {
        satellites = List.copyOf(satellites);
        wild = List.copyOf(wild);
    }

    public double distance(double x, double z) {
        double dx = x - centerX, dz = z - centerZ;
        return Math.sqrt(dx * dx + dz * dz);
    }

    public boolean inDomain(double x, double z) {
        return distance(x, z) <= domainRadius;
    }

    /** The cluster's own domain (its Eyrie dragon's). */
    public Domain main() {
        return new Domain(cell, 0, centerX, centerZ, domainRadius);
    }

    /** The main domain and every wild one, main first. */
    public List<Domain> domains() {
        List<Domain> out = new ArrayList<>(1 + wild.size());
        out.add(main());
        out.addAll(wild);
        return out;
    }

    /** The domain numbered {@code wild} (0 = main), or null if the cluster has no such nest. */
    public Domain domain(int wild) {
        if (wild == 0) return main();
        for (Domain d : this.wild) if (d.wild() == wild) return d;
        return null;
    }

    /** The even spoke bearing of satellite {@code index} (radians): its satellite lies within a sixth of a spoke of it. */
    public double spokeAngle(int index) {
        return baseAngle + index * Math.PI * 2 / Math.max(1, satellites.size());
    }
}
