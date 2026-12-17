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
        List<SkyGraph.Node> stars = merge(gates, mergeBlocks);
        return new Sky(stars, constellations(stars, linkBlocks));
    }

    /** Whether two lights are drawn on the same scale (Lattice Gates have their own halfway distance): only those merge or join. */
    private static boolean lattice(SkyGraph.Node n) {
        return n.kind() == SkyGraph.Kind.LATTICE;
    }

    /**
     * The gates as stars: each gate joins the nearest star already made within {@code radius} (End blocks) of it, else
     * starts its own. A star sits exactly at its lead gate (the largest kind, then the first given), so a gate joining it
     * never moves it; it takes the strongest tint and any flicker of its gates, and counts them all. Deterministic for a
     * given order; a grid of {@code radius} cells keeps it close to linear.
     */
    public static List<SkyGraph.Node> merge(List<SkyGraph.Node> gates, double radius) {
        List<SkyGraph.Node> sorted = new ArrayList<>(gates);
        // Largest kind first (stable), so a star is led by its largest kind.
        sorted.sort((a, b) -> Integer.compare(b.kind().ordinal(), a.kind().ordinal()));
        List<SkyGraph.Node> leads = new ArrayList<>();
        List<int[]> counts = new ArrayList<>();
        List<SkyGraph.Tint> tints = new ArrayList<>();
        List<Boolean> flickers = new ArrayList<>();
        if (radius <= 0) {
            for (SkyGraph.Node n : sorted) leads.add(n);
            return List.copyOf(leads);
        }
        double r2 = radius * radius;
        Map<Long, List<Integer>> grid = new HashMap<>();
        for (SkyGraph.Node n : sorted) {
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
            if (best < 0) {
                grid.computeIfAbsent(key(cx, cz), k -> new ArrayList<>()).add(leads.size());
                leads.add(n);
                counts.add(new int[] {n.count()});
                tints.add(n.tint());
                flickers.add(n.flicker());
            } else {
                counts.get(best)[0] += n.count();
                if (n.tint().ordinal() > tints.get(best).ordinal()) tints.set(best, n.tint());
                if (n.flicker()) flickers.set(best, true);
            }
        }
        List<SkyGraph.Node> out = new ArrayList<>(leads.size());
        for (int i = 0; i < leads.size(); i++) {
            SkyGraph.Node l = leads.get(i);
            out.add(new SkyGraph.Node(l.x(), l.z(), l.kind(), tints.get(i), flickers.get(i), l.id(), counts.get(i)[0]));
        }
        return List.copyOf(out);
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
