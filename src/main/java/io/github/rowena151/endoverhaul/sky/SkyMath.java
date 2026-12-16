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

    /**
     * A light as drawn: where (always exactly where its lead node is), the lead's kind (the largest among its nodes),
     * the strongest tint among them, whether any flickers, how many, a seed from the lead (stable, for its figure and
     * its flicker) and how far the lead is, as a share of its kind's halfway distance (1 = 45 degrees up).
     */
    public record Light(Dir dir, SkyGraph.Kind kind, SkyGraph.Tint tint, boolean flicker, int count, long seed, double reach,
            long id, double x, double z, double halfway) {
        /**
         * This light as seen from End (x, z): its lead's direction and reach worked out again (the merge is kept).
         * The sky draws every frame from the camera where it is that frame, so lights glide as you walk instead of
         * stepping each time the merged list is rebuilt.
         */
        public Light seenFrom(double viewerX, double viewerZ) {
            Dir d = direction(viewerX, viewerZ, x, z, halfway);
            double r = Math.hypot(x - viewerX, z - viewerZ) / Math.max(1.0E-9, halfway);
            return new Light(d, kind, tint, flicker, count, seed, r, id, x, z, halfway);
        }
    }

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
     * <p>
     * A light always sits exactly at its lead node's own direction, and the lead of a merge is its largest kind (then
     * the first given): so a looser merge, a kind filter or a further horizon (a spyglass) only adds or hides lights,
     * it never moves one (Rowen: holding a spyglass moved the stars).
     */
    public static List<Light> lights(List<SkyGraph.Node> all, double viewerX, double viewerZ, double halfway, double latticeHalfway,
            double horizon, double mergeRadians) {
        List<SkyGraph.Node> graph = new ArrayList<>(all.size());
        for (SkyGraph.Node node : all) {
            double h = node.kind() == SkyGraph.Kind.LATTICE ? latticeHalfway : halfway;
            if (Math.hypot(node.x() - viewerX, node.z() - viewerZ) <= horizon * h) graph.add(node);
        }
        // Largest kind first (stable: the given order within a kind), so each merge is led by its largest kind.
        graph.sort((a, b) -> Integer.compare(b.kind().ordinal(), a.kind().ordinal()));
        int n = graph.size();
        Dir[] dirs = new Dir[n];
        double[] reach = new double[n];
        for (int i = 0; i < n; i++) {
            SkyGraph.Node node = graph.get(i);
            double h = node.kind() == SkyGraph.Kind.LATTICE ? latticeHalfway : halfway;
            dirs[i] = direction(viewerX, viewerZ, node.x(), node.z(), h);
            reach[i] = Math.hypot(node.x() - viewerX, node.z() - viewerZ) / Math.max(1.0E-9, h);
        }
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
            SkyGraph.Tint tint = lead.tint();
            boolean flicker = lead.flicker();
            int count = 1;
            if (mergeRadians > 0) {
                for (long k : neighbours(dirs[i], cell)) {
                    List<Integer> b = buckets.get(k);
                    if (b == null) continue;
                    for (int j : b) {
                        if (used[j] || dirs[i].dot(dirs[j]) < cos) continue;
                        used[j] = true;
                        SkyGraph.Node m = graph.get(j);
                        if (m.tint().ordinal() > tint.ordinal()) tint = m.tint();
                        flicker |= m.flicker();
                        count++;
                    }
                }
            }
            double h = lead.kind() == SkyGraph.Kind.LATTICE ? latticeHalfway : halfway;
            out.add(new Light(dirs[i], lead.kind(), tint, flicker, count, seed(lead), reach[i], lead.id(), lead.x(), lead.z(), h));
        }
        return out;
    }

    /**
     * The lights through an Amethyst Spyglass, which sees further ({@code glassHorizon}) and merges finer
     * ({@code glassMerge}). The naked-eye lights ({@code horizon}, {@code merge}) are all kept exactly as they are; the
     * glass only adds lights from nodes the eye cannot see (past the naked-eye horizon), merged among themselves. Such
     * a node within the naked-eye merge of a light already shown joins that light (its count and tint) rather than
     * standing beside it. So a light seen by eye never vanishes or jumps when the glass is held.
     */
    public static List<Light> lights(List<SkyGraph.Node> all, double viewerX, double viewerZ, double halfway, double latticeHalfway,
            double horizon, double merge, double glassHorizon, double glassMerge) {
        List<Light> base = lights(all, viewerX, viewerZ, halfway, latticeHalfway, horizon, merge);
        List<SkyGraph.Node> far = new ArrayList<>();
        for (SkyGraph.Node node : all) {
            double h = node.kind() == SkyGraph.Kind.LATTICE ? latticeHalfway : halfway;
            double d = Math.hypot(node.x() - viewerX, node.z() - viewerZ);
            if (d > horizon * h && d <= glassHorizon * h) far.add(node);
        }
        if (far.isEmpty()) return base;
        List<Light> extra = lights(far, viewerX, viewerZ, halfway, latticeHalfway, glassHorizon, glassMerge);
        List<Light> out = new ArrayList<>(base);
        double cos = Math.cos(merge);
        double cell = Math.max(merge, 1.0E-3);
        java.util.Map<Long, List<Integer>> buckets = new java.util.HashMap<>();
        for (int i = 0; i < base.size(); i++) buckets.computeIfAbsent(key(base.get(i).dir(), cell), k -> new ArrayList<>()).add(i);
        for (Light x : extra) {
            int into = -1;
            if (merge > 0)
                for (long k : neighbours(x.dir(), cell)) {
                    List<Integer> b = buckets.get(k);
                    if (b == null) continue;
                    for (int i : b)
                        if (x.dir().dot(base.get(i).dir()) >= cos && (into < 0 || i < into)) into = i;
                }
            if (into < 0) {
                out.add(x);
                continue;
            }
            Light l = out.get(into);
            SkyGraph.Tint tint = x.tint().ordinal() > l.tint().ordinal() ? x.tint() : l.tint();
            out.set(into, new Light(l.dir(), l.kind(), tint, l.flicker() || x.flicker(), l.count() + x.count(), l.seed(), l.reach(), l.id(), l.x(), l.z(),
                    l.halfway()));
        }
        return out;
    }

    /** A node's own seed, from where it stands: the same light keeps its figure and its flicker whatever is merged. */
    public static long seed(SkyGraph.Node n) {
        return Double.doubleToLongBits(n.x()) * 31 + Double.doubleToLongBits(n.z()) + n.kind().ordinal() * 0x9E3779B97F4A7C15L;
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

    /**
     * The constellations' numbers (config {@code sky.figure*}): star counts, the radius (degrees) of an Eyrie's figure
     * at its halfway distance, and how much brighter one overhead is than one at its halfway distance.
     */
    public record Figure(int minStars, int maxStars, double degrees, double near) {
        public static final Figure DEFAULT = new Figure(4, 7, 2.4, 0.35);
    }

    /** One star of a light's constellation: its direction, its size (the lead is 1) and the star it is joined to (-1: none). */
    public record Star(Dir dir, float size, int link) {}

    /** A light's figure on the sky: its radius in degrees, larger for larger kinds and for nearer lights. */
    public static double figureDegrees(SkyGraph.Kind k, double reach, Figure f) {
        double kind = switch (k) {
            case SATELLITE -> 0.75;
            case SIFT -> 0.9;
            case EYRIE -> 1.0;
            case LATTICE -> 1.35;
        };
        return f.degrees() * kind * (0.55 + 0.9 / (1 + Math.max(0, reach)));
    }

    /** How bright a light's figure is for its reach: 1 at its halfway distance, more overhead, less far off (never under half). */
    public static float nearness(double reach, Figure f) {
        return (float) Math.max(0.5, Math.min(1 + f.near(), 1 + f.near() * (1 - Math.max(0, reach)) / (1 + Math.max(0, reach) * 0.5)));
    }

    /**
     * The constellation a light stands for: 4 to 7 stars from the light's own seed (so every gate has its own, stable
     * figure), the lead star exactly at the light (so aiming at it aims at the gate), the rest round it within
     * {@code degrees}, joined by the shortest tree over them. Upright on the sky, turned by the seed.
     */
    public static Star[] figure(Light l, double degrees, Figure f) {
        return figure(l.dir(), shape(l.seed(), f), degrees);
    }

    /** A light's figure before it is put on the sky: its stars in the unit disc and its turn (cache it; it only depends on the seed). */
    public record Shape(ConstellationShape.Point[] points, double turn) {}

    public static Shape shape(long seed, Figure f) {
        int lo = Math.max(1, Math.min(f.minStars(), f.maxStars())), hi = Math.max(lo, f.maxStars());
        int n = lo + (int) (ConstellationShape.unit(seed, 7) * (hi - lo + 1));
        return new Shape(ConstellationShape.figure(seed, Math.min(n, hi)), ConstellationShape.unit(seed, 8) * Math.PI * 2);
    }

    /** {@code shape} put on the sky at {@code d}, {@code degrees} in radius. */
    public static Star[] figure(Dir d, Shape shape, double degrees) {
        ConstellationShape.Point[] pts = shape.points();
        double turn = shape.turn(), c = Math.cos(turn), s = Math.sin(turn);
        // A frame on the sky at the light: a along the horizon, b up the sky (straight overhead: any fixed pair).
        double ax, ay, az;
        double h = Math.hypot(d.x(), d.z());
        if (h < 1.0E-6) {
            ax = 1;
            ay = 0;
            az = 0;
        } else {
            ax = -d.z() / h;
            ay = 0;
            az = d.x() / h;
        }
        double bx = d.y() * az - d.z() * ay, by = d.z() * ax - d.x() * az, bz = d.x() * ay - d.y() * ax;
        double r = Math.tan(Math.toRadians(degrees));
        Star[] out = new Star[pts.length];
        for (int i = 0; i < pts.length; i++) {
            double u = (pts[i].u() * c - pts[i].v() * s) * r, v = (pts[i].u() * s + pts[i].v() * c) * r;
            double x = d.x() + ax * u + bx * v, y = d.y() + ay * u + by * v, z = d.z() + az * u + bz * v, len = Math.sqrt(x * x + y * y + z * z);
            out[i] = new Star(i == 0 ? d : new Dir(x / len, y / len, z / len), pts[i].size(), pts[i].link());
        }
        return out;
    }

    /** How a light reads: the name key of its kind (sky.endoverhaul.<kind>). */
    public static String nameKey(SkyGraph.Kind k) {
        return "sky.endoverhaul." + k.name().toLowerCase(java.util.Locale.ROOT);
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
