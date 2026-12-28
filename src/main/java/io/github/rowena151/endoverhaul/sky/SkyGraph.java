package io.github.rowena151.endoverhaul.sky;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.rift.RiftLattice;
import io.github.rowena151.endoverhaul.rift.RiftNetwork;
import io.github.rowena151.endoverhaul.scale.DimensionScale;
import java.util.ArrayList;
import java.util.List;

/**
 * The network as the sky shows it (docs/06, The sky): one light per placed half of every pair, at its position in
 * End space (Overworld × 8, Nether × 64). Every constellation shows from the start: a lattice link not lit yet (chained,
 * or never touched and so not in the registry) still shows, dim ({@link Tint#DORMANT}), worked out from the seeded
 * lattice ({@link #dormant}). Pure Java, so it unit tests; the server sends the result to every player and the client
 * draws it.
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
        EYRIE
    }

    /**
     * The state tint, weakest first: orphaned beats Overworld beats inside an active domain beats none beats dormant (a
     * link not lit yet, drawn dim: a star holding a lit gate looks lit).
     */
    public enum Tint {
        DORMANT, NONE, DOMAIN, OVERWORLD, ORPHAN
    }

    /**
     * One light. {@code count} is how many gates it stands for (1 for a single gate; {@link SkyStars#merge} adds up gates
     * standing close together). {@code id} is the light's own: a gate half keeps it however often it is moved (its pair and side). Names (SkyNames, SkyLore) and visits hang on it.
     * {@code partner}: the id of the other half of this gate's pair (0: none known), the one real line the sky draws from it.
     * {@code anyLength}: that line is drawn however far apart the two stand.
     */
    public record Node(double x, double z, Kind kind, Tint tint, boolean flicker, long id, int count, long partner, boolean anyLength) {
        public Node(double x, double z, Kind kind, Tint tint, boolean flicker, long id, int count, long partner) {
            this(x, z, kind, tint, flicker, id, count, partner, false);
        }

        /** A light standing for {@code count} gates, with no partner. */
        public Node(double x, double z, Kind kind, Tint tint, boolean flicker, long id, int count) {
            this(x, z, kind, tint, flicker, id, count, 0L);
        }

        /** One gate (count 1). */
        public Node(double x, double z, Kind kind, Tint tint, boolean flicker, long id) {
            this(x, z, kind, tint, flicker, id, 1);
        }

        /** One gate joined to the light {@code partner} (the other half of its pair). */
        public static Node paired(double x, double z, Kind kind, Tint tint, boolean flicker, long id, long partner) {
            return new Node(x, z, kind, tint, flicker, id, 1, partner);
        }

        /** A node whose id is its place and kind (tests, and lights with nothing better). */
        public Node(double x, double z, Kind kind, Tint tint, boolean flicker) {
            this(x, z, kind, tint, flicker, placeId(x, z, kind));
        }
    }

    /** A node and where it really is (its dimension and block x, z there): the server's, for who has been near it. */
    public record Placed(Node node, String dimension, double x, double z) {}

    /** The id of a light known only by its place (End x, z) and kind. */
    public static long placeId(double x, double z, Kind kind) {
        long h = Double.doubleToLongBits(Math.floor(x)) * 0x9E3779B97F4A7C15L + Double.doubleToLongBits(Math.floor(z));
        return SkyNames.mix(h + kind.ordinal());
    }

    /** The id of side {@code side} of the pair with UUID {@code pair}. */
    public static long halfId(java.util.UUID pair, int side) {
        return SkyNames.mix(pair.getMostSignificantBits() * 31 + pair.getLeastSignificantBits() + side * 0x632BE59BD9B4E019L);
    }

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
        return buildPlaced(network, scale, domains, spots, max).stream().map(Placed::node).toList();
    }

    /** As {@link #build}, with where each light really is. */
    public static List<Placed> buildPlaced(RiftNetwork network, DimensionScale scale, Domains domains, LatticeSpots spots, int max) {
        List<Placed> lattice = new ArrayList<>(), own = new ArrayList<>();
        for (RiftNetwork.Pair p : network.pairs()) {
            // A satellite's extra gates are a star source of their own (RiftExtraGates), planned halves included.
            if (p.extra() != null) continue;
            for (int side = 0; side < 2; side++) {
                RiftNetwork.Place at = where(p, side, spots);
                if (at == null || at == UNKNOWN) continue;
                double[] end = scale.scale(at.dimension(), DimensionScale.END, at.x() + 0.5, at.z() + 0.5).orElse(null);
                if (end == null) continue;
                RiftNetwork.Half other = p.half(1 - side);
                // A chained link is not lit yet: it shows dim and steady, its state still to come.
                boolean loose = !p.chained() && where(p, 1 - side, spots) == null;
                Tint tint = p.chained() ? Tint.DORMANT : loose && other.everPlaced() ? Tint.ORPHAN
                        : DimensionScale.OVERWORLD.equals(at.dimension()) ? Tint.OVERWORLD
                        : DimensionScale.END.equals(at.dimension()) && domains.active(end[0], end[1]) ? Tint.DOMAIN : Tint.NONE;
                Kind kind = SIFT_DIMENSION.equals(p.tuning()) ? Kind.SIFT : p.lattice() != null && side == 1 ? Kind.EYRIE : Kind.SATELLITE;
                (p.lattice() != null ? lattice : own).add(new Placed(Node.paired(end[0], end[1], kind, tint, loose, halfId(p.id(), side), halfId(p.id(), 1 - side)),
                        at.dimension(), at.x() + 0.5, at.z() + 0.5));
            }
        }
        // Over the cap, the world's own links keep their place before players' pairs.
        List<Placed> out = new ArrayList<>(Math.min(max, lattice.size() + own.size()));
        for (Placed n : lattice) if (out.size() < max) out.add(n);
        for (Placed n : own) if (out.size() < max) out.add(n);
        return out;
    }

    /**
     * The lattice links of {@code clusters} the registry does not hold yet ({@code known} says which pair ids it
     * does), each half a dim light where world generation puts it: the satellite's half and its Eyrie half. Worked out
     * from the seeded lattice alone (no chunk, no level), so the whole of every constellation near a player shows
     * before anyone has been there; the same ids as the registry's pairs, so a light keeps its name once it is lit.
     */
    public static List<Placed> dormant(ClusterLattice l, Iterable<Cluster> clusters, java.util.function.Predicate<java.util.UUID> known) {
        int e = l.settings().endScale();
        List<Placed> out = new ArrayList<>();
        for (Cluster c : clusters)
            for (Satellite s : c.satellites()) {
                java.util.UUID id = RiftLattice.pairId(l.seed(), s);
                if (known.test(id)) continue;
                int[] sat = RiftLattice.satelliteHalf(s, e), eyrie = RiftLattice.eyrieHalf(c, s, e);
                out.add(endLight(sat, Kind.SATELLITE, halfId(id, 0), halfId(id, 1)));
                out.add(endLight(eyrie, Kind.EYRIE, halfId(id, 1), halfId(id, 0)));
            }
        return out;
    }

    private static Placed endLight(int[] xz, Kind kind, long id, long partner) {
        return new Placed(Node.paired(xz[0] + 0.5, xz[1] + 0.5, kind, Tint.DORMANT, false, id, partner), DimensionScale.END, xz[0] + 0.5, xz[1] + 0.5);
    }

    /** A lattice half whose generated spot cannot be worked out: neither shown nor counted as loose. */
    private static final RiftNetwork.Place UNKNOWN = new RiftNetwork.Place("?", 0, 0, 0);

    private static RiftNetwork.Place where(RiftNetwork.Pair p, int side, LatticeSpots spots) {
        RiftNetwork.Half h = p.half(side);
        if (h.placed() != null || p.lattice() == null || h.moved()) return h.placed();
        double[] xz = spots.at(p.lattice(), side);
        return xz == null ? UNKNOWN : new RiftNetwork.Place(DimensionScale.END, (int) Math.floor(xz[0]), 0, (int) Math.floor(xz[1]));
    }

    /**
     * {@code fixed} (the lights the registry holds, kept as given) and then the dim {@code candidates} ordered by their
     * End-space distance to the nearest of {@code viewers} (ties by id, so the order is the same every second), filled up
     * to {@code max}. A candidate within {@code keepWithin} End blocks of a viewer is added even past {@code max} (the
     * sky a plain spyglass reads always shows), but never past {@code hardMax} (what the packet carries). Pure.
     */
    public static List<Placed> fill(List<Placed> fixed, List<Placed> candidates, List<double[]> viewers, int max, double keepWithin, int hardMax) {
        int n = candidates.size();
        double[] dist = new double[n];
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) {
            Node c = candidates.get(i).node();
            double best = Double.POSITIVE_INFINITY;
            for (double[] v : viewers) best = Math.min(best, Math.hypot(c.x() - v[0], c.z() - v[1]));
            dist[i] = best;
            order[i] = i;
        }
        java.util.Arrays.sort(order, (a, b) -> dist[a] != dist[b] ? Double.compare(dist[a], dist[b])
                : Long.compare(candidates.get(a).node().id(), candidates.get(b).node().id()));
        List<Placed> out = new ArrayList<>(fixed);
        for (int i : order) {
            if (out.size() >= hardMax || out.size() >= max && dist[i] > keepWithin) break;
            out.add(candidates.get(i));
        }
        return out;
    }

    /** Whether the cap dropped lights (for a one-time warning). */
    public static boolean capped(List<Node> built, int max) {
        return built.size() >= max;
    }
}
