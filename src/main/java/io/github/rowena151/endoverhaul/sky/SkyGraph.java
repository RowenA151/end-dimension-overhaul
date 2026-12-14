package io.github.rowena151.endoverhaul.sky;

import io.github.rowena151.endoverhaul.rift.RiftNetwork;
import io.github.rowena151.endoverhaul.scale.DimensionScale;
import java.util.ArrayList;
import java.util.List;

/**
 * The network as the sky shows it (docs/06, The sky): one light per placed half of every lit pair, at its position in
 * End space (Overworld × 8, Nether × 64). Chained lattice halves are not lit yet and show nothing. Pure Java, so it
 * unit tests; the server sends the result to every player and the client draws it.
 */
public final class SkyGraph {
    private SkyGraph() {}

    /** What a light is: its size and colour. Ordered by size, so a merged light takes the largest. */
    public enum Kind {
        /** Small, dim white: a satellite's link, or a player's own pair. */
        SATELLITE,
        /** Pink: a pair tuned to the Sift (once the Sift exists). */
        SIFT,
        /** Medium purple: the Eyrie's end of a lattice link. */
        EYRIE,
        /** Large amber: a Lattice Gate (once they exist). */
        LATTICE
    }

    /** The state tint, strongest first: orphaned beats Overworld beats inside an active domain. */
    public enum Tint {
        NONE, DOMAIN, OVERWORLD, ORPHAN
    }

    public record Node(double x, double z, Kind kind, Tint tint, boolean flicker) {}

    /** Whether End (x, z) lies inside an active domain. */
    @FunctionalInterface
    public interface Domains {
        boolean active(double x, double z);
    }

    /** Where world generation put a lattice half (End x, z), for halves no one has visited yet; null if unknown. */
    @FunctionalInterface
    public interface LatticeSpots {
        double[] at(String latticeRef, int side);
    }

    /** The tuning id of the Sift, once it exists on the target version (docs/17). */
    public static final String SIFT_DIMENSION = "minecraft:the_sift";

    public static List<Node> build(RiftNetwork network, DimensionScale scale, Domains domains, int max) {
        return build(network, scale, domains, (ref, side) -> null, max);
    }

    /**
     * Every lit half as a light. A lattice half nobody has visited since it was generated is not in the registry
     * yet; it still stands where generation put it, so it shows there until it is first moved.
     */
    public static List<Node> build(RiftNetwork network, DimensionScale scale, Domains domains, LatticeSpots spots, int max) {
        List<Node> lattice = new ArrayList<>(), own = new ArrayList<>();
        for (RiftNetwork.Pair p : network.pairs()) {
            if (p.chained()) continue;
            for (int side = 0; side < 2; side++) {
                RiftNetwork.Place at = where(p, side, spots);
                if (at == null || at == UNKNOWN) continue;
                double[] end = scale.scale(at.dimension(), DimensionScale.END, at.x() + 0.5, at.z() + 0.5).orElse(null);
                if (end == null) continue;
                RiftNetwork.Half other = p.half(1 - side);
                boolean loose = where(p, 1 - side, spots) == null;
                Tint tint = loose && other.everPlaced() ? Tint.ORPHAN
                        : DimensionScale.OVERWORLD.equals(at.dimension()) ? Tint.OVERWORLD
                        : DimensionScale.END.equals(at.dimension()) && domains.active(end[0], end[1]) ? Tint.DOMAIN : Tint.NONE;
                Kind kind = SIFT_DIMENSION.equals(p.tuning()) ? Kind.SIFT : p.lattice() != null && side == 1 ? Kind.EYRIE : Kind.SATELLITE;
                (p.lattice() != null ? lattice : own).add(new Node(end[0], end[1], kind, tint, loose));
            }
        }
        // Over the cap, the world's own links keep their place before players' pairs.
        List<Node> out = new ArrayList<>(Math.min(max, lattice.size() + own.size()));
        for (Node n : lattice) if (out.size() < max) out.add(n);
        for (Node n : own) if (out.size() < max) out.add(n);
        return out;
    }

    /** A lattice half whose generated spot cannot be worked out: neither shown nor counted as loose. */
    private static final RiftNetwork.Place UNKNOWN = new RiftNetwork.Place("?", 0, 0, 0);

    private static RiftNetwork.Place where(RiftNetwork.Pair p, int side, LatticeSpots spots) {
        RiftNetwork.Half h = p.half(side);
        if (h.placed() != null || p.lattice() == null || h.moved()) return h.placed();
        double[] xz = spots.at(p.lattice(), side);
        return xz == null ? UNKNOWN : new RiftNetwork.Place(DimensionScale.END, (int) Math.floor(xz[0]), 0, (int) Math.floor(xz[1]));
    }

    /** Whether the cap dropped lights (for a one-time warning). */
    public static boolean capped(List<Node> built, int max) {
        return built.size() >= max;
    }
}
