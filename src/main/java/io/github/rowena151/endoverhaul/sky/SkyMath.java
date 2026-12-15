package io.github.rowena151.endoverhaul.sky;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a light sits in the viewer's sky and how it looks (docs/06): its direction is the compass direction from the
 * viewer's own position in End space to the node, and its elevation falls with distance, from the zenith overhead to
 * the horizon far away. Lights within about 2° merge into one. Pure Java.
 */
public final class SkyMath {
    private SkyMath() {}

    /** A light's unit direction in the sky: x east, y up, z south. */
    public record Dir(double x, double y, double z) {
        public double dot(Dir o) {
            return x * o.x + y * o.y + z * o.z;
        }

        public double angleTo(Dir o) {
            return Math.acos(Math.max(-1, Math.min(1, dot(o))));
        }
    }

    /** Elevation in radians for a node {@code distance} End blocks away: π/2 overhead, π/4 at {@code halfway}, → 0. */
    public static double elevation(double distance, double halfway) {
        return Math.atan2(halfway, Math.max(0, distance));
    }

    public static Dir direction(double viewerX, double viewerZ, double nodeX, double nodeZ, double halfway) {
        double dx = nodeX - viewerX, dz = nodeZ - viewerZ, d = Math.hypot(dx, dz);
        double el = elevation(d, halfway);
        if (d < 1.0E-9) return new Dir(0, 1, 0);
        double h = Math.cos(el);
        return new Dir(h * dx / d, Math.sin(el), h * dz / d);
    }

    /** A light as drawn: where, the largest kind and strongest tint among its nodes, whether any flickers, how many. */
    public record Light(Dir dir, SkyGraph.Kind kind, SkyGraph.Tint tint, boolean flicker, int count, long seed) {}

    /**
     * The graph seen from End (x, z), lights within {@code mergeRadians} merged. Directions are bucketed in cube cells
     * the merge angle wide, so merging stays close to linear for thousands of lights.
     */
    public static List<Light> lights(List<SkyGraph.Node> graph, double viewerX, double viewerZ, double halfway, double mergeRadians) {
        return lights(graph, viewerX, viewerZ, halfway, halfway, Double.POSITIVE_INFINITY, mergeRadians);
    }

    /**
     * As above, but Lattice Gates (tens of thousands of blocks apart, so a whole route of them would crowd one patch of
     * horizon) use their own {@code latticeHalfway}, and a node further than {@code horizon} times its kind's halfway
     * distance is below the horizon: not drawn.
     */
    public static List<Light> lights(List<SkyGraph.Node> all, double viewerX, double viewerZ, double halfway, double latticeHalfway,
            double horizon, double mergeRadians) {
        List<SkyGraph.Node> graph = new ArrayList<>(all.size());
        List<Dir> kept = new ArrayList<>(all.size());
        for (SkyGraph.Node node : all) {
            double h = node.kind() == SkyGraph.Kind.LATTICE ? latticeHalfway : halfway;
            if (Math.hypot(node.x() - viewerX, node.z() - viewerZ) > horizon * h) continue;
            graph.add(node);
            kept.add(direction(viewerX, viewerZ, node.x(), node.z(), h));
        }
        int n = graph.size();
        Dir[] dirs = kept.toArray(new Dir[0]);
        double cos = Math.cos(mergeRadians);
        double cell = Math.max(mergeRadians, 1.0E-3);
        java.util.Map<Long, List<Integer>> buckets = new java.util.HashMap<>();
        for (int i = 0; i < n; i++) buckets.computeIfAbsent(key(dirs[i], cell), k -> new ArrayList<>()).add(i);
        boolean[] used = new boolean[n];
        List<Light> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (used[i]) continue;
            used[i] = true;
            SkyGraph.Node lead = graph.get(i);
            SkyGraph.Kind kind = lead.kind();
            SkyGraph.Tint tint = lead.tint();
            boolean flicker = lead.flicker();
            int count = 1;
            double sx = dirs[i].x(), sy = dirs[i].y(), sz = dirs[i].z();
            long[] near = neighbours(dirs[i], cell);
            for (long k : near) {
                List<Integer> b = buckets.get(k);
                if (b == null) continue;
                for (int j : b) {
                    if (used[j] || dirs[i].dot(dirs[j]) < cos) continue;
                    used[j] = true;
                    SkyGraph.Node m = graph.get(j);
                    if (m.kind().ordinal() > kind.ordinal()) kind = m.kind();
                    if (m.tint().ordinal() > tint.ordinal()) tint = m.tint();
                    flicker |= m.flicker();
                    count++;
                    sx += dirs[j].x();
                    sy += dirs[j].y();
                    sz += dirs[j].z();
                }
            }
            double len = Math.sqrt(sx * sx + sy * sy + sz * sz);
            long seed = Double.doubleToLongBits(lead.x()) * 31 + Double.doubleToLongBits(lead.z());
            out.add(new Light(new Dir(sx / len, sy / len, sz / len), kind, tint, flicker, count, seed));
        }
        return out;
    }

    /**
     * A cube cell of the unit sphere's bounding box. Two directions within the merge angle are within that distance
     * as a chord too (a chord is never longer than its arc), so they lie in the same or neighbouring cells.
     */
    private static long key(Dir d, double cell) {
        return pack((int) Math.floor((d.x() + 1) / cell), (int) Math.floor((d.y() + 1) / cell), (int) Math.floor((d.z() + 1) / cell));
    }

    private static long pack(int x, int y, int z) {
        return ((long) (x & 0x1fffff) << 42) | ((long) (y & 0x1fffff) << 21) | (z & 0x1fffff);
    }

    private static long[] neighbours(Dir d, double cell) {
        int x = (int) Math.floor((d.x() + 1) / cell), y = (int) Math.floor((d.y() + 1) / cell), z = (int) Math.floor((d.z() + 1) / cell);
        long[] out = new long[27];
        int i = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) out[i++] = pack(x + dx, y + dy, z + dz);
        return out;
    }

    /** Size (half-width at 100 blocks) of a light of this kind standing for {@code count} nodes. */
    public static float size(SkyGraph.Kind k, int count, float scale) {
        float base = switch (k) {
            case SATELLITE -> 0.55F;
            case SIFT -> 0.75F;
            case EYRIE -> 0.95F;
            case LATTICE -> 1.4F;
        };
        return base * scale * (1.0F + 0.15F * Math.min(4, count - 1));
    }

    /** r, g, b and alpha for a kind with its state tint. */
    public static float[] colour(SkyGraph.Kind k, SkyGraph.Tint t) {
        float[] c = switch (k) {
            case SATELLITE -> new float[] {0.9F, 0.9F, 1.0F, 0.85F};
            case SIFT -> new float[] {1.0F, 0.45F, 0.75F, 1.0F};
            case EYRIE -> new float[] {0.75F, 0.35F, 1.0F, 1.0F};
            case LATTICE -> new float[] {1.0F, 0.7F, 0.2F, 1.0F};
        };
        switch (t) {
            case OVERWORLD -> mix(c, 0.35F, 1.0F, 0.4F, 0.55F);
            case DOMAIN -> {
                mix(c, 0.6F, 0.6F, 0.65F, 0.5F);
                c[3] *= 0.75F;
            }
            case ORPHAN -> mix(c, 1.0F, 0.25F, 0.25F, 0.6F);
            default -> {}
        }
        return c;
    }

    private static void mix(float[] c, float r, float g, float b, float w) {
        c[0] += (r - c[0]) * w;
        c[1] += (g - c[1]) * w;
        c[2] += (b - c[2]) * w;
    }

    /** How bright the lights are: vanilla's star brightness (0 to 0.5 at night) brought to 0 to 1, less any rain. */
    public static float brightness(float starBrightness, float rain) {
        return Math.max(0, Math.min(1, starBrightness * 2)) * (1 - rain);
    }
}
