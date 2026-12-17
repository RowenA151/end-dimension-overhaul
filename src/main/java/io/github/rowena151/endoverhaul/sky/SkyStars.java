package io.github.rowena151.endoverhaul.sky;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rift Gates as stars (docs/06, The sky; 1.0.0): every gate is one star at its own place in End space, and gates
 * standing within {@code mergeBlocks} of each other are one star that is larger and brighter the more gates it holds.
 * Nearby stars are joined into constellations by the shortest tree over them, cut where two stars are further than
 * {@code linkBlocks} apart. All of it is in world space, so it does not depend on where the viewer stands: worked out
 * once per graph (the client caches it), and a spyglass that sees further only adds stars, never moves or splits one.
 * Pure Java.
 */
public final class SkyStars {
    private SkyStars() {}

    /** The stars and, for each, the star it is joined to in its constellation (-1: none, or the root of its figure). */
    public record Sky(List<SkyGraph.Node> stars, int[] links) {
        public static final Sky EMPTY = new Sky(List.of(), new int[0]);
    }

    /** {@link #merge} then {@link #constellations}. */
    public static Sky of(List<SkyGraph.Node> gates, double mergeBlocks, double linkBlocks) {
        return of(gates, mergeBlocks, linkBlocks, null);
    }

    /** As {@link #of}, keeping the leads of {@code before} (the last sky worked out; null for none): see {@link #merge}. */
    public static Sky of(List<SkyGraph.Node> gates, double mergeBlocks, double linkBlocks, Sky before) {
        java.util.Set<Long> leads = new java.util.HashSet<>();
        if (before != null) for (SkyGraph.Node n : before.stars()) leads.add(n.id());
        List<SkyGraph.Node> stars = merge(gates, mergeBlocks, leads);
        return new Sky(stars, constellations(stars, linkBlocks));
    }

    /** Whether two lights are drawn on the same scale (Lattice Gates have their own halfway distance): only those merge or join. */
    private static boolean lattice(SkyGraph.Node n) {
        return n.kind() == SkyGraph.Kind.LATTICE;
    }

    /** {@link #merge} with no earlier leads. */
    public static List<SkyGraph.Node> merge(List<SkyGraph.Node> gates, double radius) {
        return merge(gates, radius, java.util.Set.of());
    }

    /**
     * The gates as stars: each gate leads a star unless a lead already chosen stands within {@code radius} (End
     * blocks) of it. A star sits exactly at its lead gate, so a gate joining it never moves it; it takes the strongest
     * tint and any flicker of its gates, and counts them all. The leads are chosen first, then every other gate joins
     * the nearest of them, so the counts do not depend on the order either; stars come out largest kind first, then
     * smallest id. The order does not depend on the order of {@code gates}
     * (it comes from a hash map): gates that led a star before ({@code leadsBefore}, ids) go first, so a star keeps its
     * lead, its place and its id (its name) for as long as that gate stands, and a gate added near it only joins it;
     * then the largest kind, then the smallest id. Leads stand more than {@code radius} apart, so every earlier lead
     * still standing leads again. A grid of {@code radius} cells keeps it close to linear.
     */
    public static List<SkyGraph.Node> merge(List<SkyGraph.Node> gates, double radius, java.util.Set<Long> leadsBefore) {
        List<SkyGraph.Node> sorted = new ArrayList<>(gates);
        sorted.sort(java.util.Comparator.<SkyGraph.Node>comparingInt(n -> leadsBefore.contains(n.id()) ? 0 : 1).thenComparing(CANON));
        if (radius <= 0) {
            sorted.sort(CANON);
            return List.copyOf(sorted);
        }
        double r2 = radius * radius;
        // First the leads: a gate leads unless a lead already chosen stands within the radius.
        List<SkyGraph.Node> leads = new ArrayList<>();
        boolean[] isLead = new boolean[sorted.size()];
        Map<Long, List<Integer>> grid = new HashMap<>();
        for (int k = 0; k < sorted.size(); k++) {
            SkyGraph.Node n = sorted.get(k);
            if (nearest(grid, leads, n, radius, r2) >= 0) continue;
            isLead[k] = true;
            grid.computeIfAbsent(cell(n, radius), c -> new ArrayList<>()).add(leads.size());
            leads.add(n);
        }
        // Then every other gate joins the nearest lead (one always stands within the radius), in a fixed order.
        leads.sort(CANON);
        grid.clear();
        for (int i = 0; i < leads.size(); i++) grid.computeIfAbsent(cell(leads.get(i), radius), c -> new ArrayList<>()).add(i);
        int[] counts = new int[leads.size()];
        SkyGraph.Tint[] tints = new SkyGraph.Tint[leads.size()];
        boolean[] flickers = new boolean[leads.size()];
        for (int i = 0; i < leads.size(); i++) {
            counts[i] = leads.get(i).count();
            tints[i] = leads.get(i).tint();
            flickers[i] = leads.get(i).flicker();
        }
        for (int k = 0; k < sorted.size(); k++) {
            if (isLead[k]) continue;
            SkyGraph.Node n = sorted.get(k);
            int best = nearest(grid, leads, n, radius, r2);
            counts[best] += n.count();
            if (n.tint().ordinal() > tints[best].ordinal()) tints[best] = n.tint();
            if (n.flicker()) flickers[best] = true;
        }
        List<SkyGraph.Node> out = new ArrayList<>(leads.size());
        for (int i = 0; i < leads.size(); i++) {
            SkyGraph.Node l = leads.get(i);
            out.add(new SkyGraph.Node(l.x(), l.z(), l.kind(), tints[i], flickers[i], l.id(), counts[i]));
        }
        return List.copyOf(out);
    }

    /** The fixed order of gates and stars: largest kind first, then smallest id (then place, for equal ids). */
    private static final java.util.Comparator<SkyGraph.Node> CANON =
            java.util.Comparator.comparingInt((SkyGraph.Node n) -> n.kind().ordinal()).reversed()
                    .thenComparingLong(SkyGraph.Node::id)
                    .thenComparingDouble(SkyGraph.Node::x)
                    .thenComparingDouble(SkyGraph.Node::z);

    private static long cell(SkyGraph.Node n, double radius) {
        return key((long) Math.floor(n.x() / radius), (long) Math.floor(n.z() / radius));
    }

    /** The nearest lead of n's scale within the radius (ties: the lower index), or -1. */
    private static int nearest(Map<Long, List<Integer>> grid, List<SkyGraph.Node> leads, SkyGraph.Node n, double radius, double r2) {
        long cx = (long) Math.floor(n.x() / radius), cz = (long) Math.floor(n.z() / radius);
        int best = -1;
        double bestD = Double.MAX_VALUE;
        for (long dx = -1; dx <= 1; dx++)
            for (long dz = -1; dz <= 1; dz++) {
                List<Integer> cell = grid.get(key(cx + dx, cz + dz));
                if (cell == null) continue;
                for (int i : cell) {
                    SkyGraph.Node l = leads.get(i);
                    if (lattice(l) != lattice(n)) continue;
                    double ddx = l.x() - n.x(), ddz = l.z() - n.z(), d = ddx * ddx + ddz * ddz;
                    if (d <= r2 && (d < bestD || d == bestD && i < best)) {
                        best = i;
                        bestD = d;
                    }
                }
            }
        return best;
    }

    /**
     * The constellations: for each star, the star it is joined to (-1: none). The shortest tree over the stars of each
     * scale (Rift Gates, Lattice Gates), with every join longer than {@code linkBlocks} cut, so each figure is a group of
     * stars that stand near each other in the world (in practice a cluster's satellites round its Eyrie). Lines of a
     * shortest tree never cross. Quadratic in the stars of a scale (2,000 stars: a few million steps, once per graph).
     */
    public static int[] constellations(List<SkyGraph.Node> stars, double linkBlocks) {
        int n = stars.size();
        int[] out = new int[n];
        java.util.Arrays.fill(out, -1);
        if (linkBlocks <= 0) return out;
        for (boolean scale : new boolean[] {false, true}) {
            List<Integer> idx = new ArrayList<>();
            for (int i = 0; i < n; i++) if (lattice(stars.get(i)) == scale) idx.add(i);
            int m = idx.size();
            if (m < 2) continue;
            double[] x = new double[m], y = new double[m], z = new double[m];
            for (int i = 0; i < m; i++) {
                x[i] = stars.get(idx.get(i)).x();
                y[i] = stars.get(idx.get(i)).z();
            }
            int[] link = ConstellationShape.tree(x, y, z);
            for (int i = 0; i < m; i++) {
                int j = link[i];
                if (j >= 0 && Math.hypot(x[i] - x[j], y[i] - y[j]) <= linkBlocks) out[idx.get(i)] = idx.get(j);
            }
        }
        return out;
    }

    private static long key(long x, long z) {
        return x * 0x9E3779B97F4A7C15L ^ z;
    }
}
