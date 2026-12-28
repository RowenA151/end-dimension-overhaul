package io.github.rowena151.endoverhaul.sky;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rift Gates as stars (docs/06, The sky; 1.0.0): every gate is one star at its own place in End space, and gates
 * standing within {@code mergeBlocks} of each other are one star that is larger and brighter the more gates it holds.
 * Stars are joined into constellations by their real links: one line per pair of gates (each satellite to its own
 * Eyrie), none longer than {@code linkBlocks} but those of gates that lead that far by design. All of it is in world space, so it does not depend on where the viewer stands: worked out
 * once per graph (the client caches it), and a spyglass that sees further only adds stars, never moves or splits one.
 * Pure Java.
 */
public final class SkyStars {
    private SkyStars() {}

    /**
     * The stars, the constellation lines between them ({@code lines[k]} = {i, j}, star indices, i &lt; j) and how many
     * links each star holds ({@link #linkCount}). A line is one real pair: each gate is joined to the other half of its
     * own pair ({@link SkyGraph.Node#partner}), so a satellite joins its own Eyrie and nothing else (Rowen, 2026-12-21).
     */
    public record Sky(List<SkyGraph.Node> stars, int[][] lines, int[] links) {
        public static final Sky EMPTY = new Sky(List.of(), new int[0][], new int[0]);

        /** How many real links star {@code i} holds: one per gate of it whose pair's other half is another star. */
        public int linkCount(int i) {
            return i < 0 || i >= links.length ? 0 : links[i];
        }
    }

    /** {@link #merge} then {@link #constellations}. */
    public static Sky of(List<SkyGraph.Node> gates, double mergeBlocks, double linkBlocks) {
        return of(gates, mergeBlocks, linkBlocks, null);
    }

    /** As {@link #of}, keeping the leads of {@code before} (the last sky worked out; null for none): see {@link #merge}. */
    public static Sky of(List<SkyGraph.Node> gates, double mergeBlocks, double linkBlocks, Sky before) {
        java.util.Set<Long> leads = new java.util.HashSet<>();
        if (before != null) for (SkyGraph.Node n : before.stars()) leads.add(n.id());
        Merged m = mergeWith(gates, mergeBlocks, leads);
        return constellations(gates, m, linkBlocks);
    }

    /** {@link #merge} with no earlier leads. */
    public static List<SkyGraph.Node> merge(List<SkyGraph.Node> gates, double radius) {
        return merge(gates, radius, java.util.Set.of());
    }

    /** The stars, and for each gate given (in the order given) the index of the star it is part of. */
    private record Merged(List<SkyGraph.Node> stars, int[] starOf) {}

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
        return mergeWith(gates, radius, leadsBefore).stars();
    }

    private static Merged mergeWith(List<SkyGraph.Node> gates, double radius, java.util.Set<Long> leadsBefore) {
        Integer[] order = new Integer[gates.size()];
        for (int i = 0; i < order.length; i++) order[i] = i;
        java.util.Comparator<SkyGraph.Node> first = java.util.Comparator.<SkyGraph.Node>comparingInt(n -> leadsBefore.contains(n.id()) ? 0 : 1).thenComparing(CANON);
        java.util.Arrays.sort(order, (a, b) -> first.compare(gates.get(a), gates.get(b)));
        List<SkyGraph.Node> sorted = new ArrayList<>(gates.size());
        for (int i : order) sorted.add(gates.get(i));
        int[] starOf = new int[gates.size()];
        if (radius <= 0) {
            Integer[] canon = order.clone();
            java.util.Arrays.sort(canon, (a, b) -> CANON.compare(gates.get(a), gates.get(b)));
            List<SkyGraph.Node> out = new ArrayList<>(gates.size());
            for (int k = 0; k < canon.length; k++) {
                starOf[canon[k]] = k;
                out.add(gates.get(canon[k]));
            }
            return new Merged(List.copyOf(out), starOf);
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
        java.util.Map<SkyGraph.Node, Integer> leadIndex = new java.util.IdentityHashMap<>();
        for (int i = 0; i < leads.size(); i++) leadIndex.put(leads.get(i), i);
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
            SkyGraph.Node n = sorted.get(k);
            if (isLead[k]) {
                starOf[order[k]] = leadIndex.get(n);
                continue;
            }
            int best = nearest(grid, leads, n, radius, r2);
            starOf[order[k]] = best;
            counts[best] += n.count();
            if (n.tint().ordinal() > tints[best].ordinal()) tints[best] = n.tint();
            if (n.flicker()) flickers[best] = true;
        }
        List<SkyGraph.Node> out = new ArrayList<>(leads.size());
        for (int i = 0; i < leads.size(); i++) {
            SkyGraph.Node l = leads.get(i);
            out.add(new SkyGraph.Node(l.x(), l.z(), l.kind(), tints[i], flickers[i], l.id(), counts[i], l.partner(), l.anyLength()));
        }
        return new Merged(List.copyOf(out), starOf);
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
     * The constellations: one line per real pair (Rowen, 2026-12-21): each gate is joined to the other half of its own
     * pair ({@link SkyGraph.Node#partner}), from the star it is part of to the star its partner is part of. Two halves in
     * one star draw nothing; a pair further apart than {@code linkBlocks} (End blocks; 0: no lines at all) draws no line, unless a gate's line may be any length, but still
     * counts as a link. Each line once, however many pairs share it. A partner not in the graph (past the cap) still counts.
     */
    private static Sky constellations(List<SkyGraph.Node> gates, Merged m, double linkBlocks) {
        List<SkyGraph.Node> stars = m.stars();
        Map<Long, Integer> starOfId = new HashMap<>(gates.size() * 2);
        for (int g = 0; g < gates.size(); g++) starOfId.putIfAbsent(gates.get(g).id(), m.starOf()[g]);
        int[] links = new int[stars.size()];
        java.util.Set<Long> seen = new java.util.HashSet<>();
        List<int[]> lines = new ArrayList<>();
        for (int g = 0; g < gates.size(); g++) {
            SkyGraph.Node n = gates.get(g);
            if (n.partner() == 0) continue;
            int i = m.starOf()[g];
            Integer j = starOfId.get(n.partner());
            if (j != null && j == i) continue;
            links[i]++;
            if (j == null || linkBlocks <= 0) continue;
            SkyGraph.Node a = stars.get(i), b = stars.get(j);
            if (!n.anyLength() && Math.hypot(a.x() - b.x(), a.z() - b.z()) > linkBlocks) continue;
            int lo = Math.min(i, j), hi = Math.max(i, j);
            if (seen.add((long) lo << 32 | hi)) lines.add(new int[] {lo, hi});
        }
        lines.sort(java.util.Comparator.<int[]>comparingInt(l -> l[0]).thenComparingInt(l -> l[1]));
        return new Sky(stars, lines.toArray(new int[0][]), links);
    }

    private static long key(long x, long z) {
        return x * 0x9E3779B97F4A7C15L ^ z;
    }
}
