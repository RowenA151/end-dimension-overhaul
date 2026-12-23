package io.github.rowena151.endoverhaul.dragon;

/**
 * How the dragon's breath has burnt the ground round a perch (weak spots 2026-12-18: "it looks like camouflage from
 * above"): not a blotchy mix but burnt ground read from the air. A dark core round the perch where the fire falls most
 * often, burn fans thrown out from it in the directions the dragon breathes, each streaked along its length (radial
 * streaks pointing away from the perch, never blobs), fading through a crusted middle to a bleached rim at the zone's
 * edge. Every field is smooth over several blocks so the ground breaks into large contiguous patches; only a fine noise
 * of two or three blocks crumbles their edges, so single stray blocks are rare.
 *
 * <p>Pure (no Minecraft types) and deterministic per key: safe on any world-gen thread.
 */
public final class BurnPattern {
    private BurnPattern() {}

    /** What the breath leaves on a column of open ground. */
    public enum Mark {
        /** Untouched: the ground stays as it is (plain End Stone). */
        NONE,
        /** Bleached pale by the breath's heat (Worn End Stone): the rim, and between the fans. */
        BLEACHED,
        /** Half burnt (Crusted End Stone): the fans' fading ends and the core's edge. */
        CRUSTED,
        /** Burnt dark (Scorched End Stone): the core and the fans' hearts. */
        SCORCHED
    }

    /**
     * The pattern's numbers (config {@code breathZone.burn*}).
     *
     * @param core   share of the zone's radius that is a solid burnt core round the perch
     * @param fans   how many burn fans the dragon throws out round the perch
     * @param reach  how far the longest fans run, as a share of the zone's radius
     * @param streaks how many streaks run round a full circle (each fan is streaked by them)
     * @param rim    share of the zone's radius, in from its edge, that is bleached
     */
    public record Params(double core, int fans, double reach, int streaks, double rim) {
        public static final Params DEFAULT = new Params(0.40, 11, 1.15, 40, 0.28);
    }

    /**
     * How burnt (0..1) the ground is at offset (dx, dz) from the perch, where {@code u} is how far out it lies as a share
     * of the zone's radius toward it (0 at the perch, 1 at the zone's edge).
     */
    public static double burn(long key, double dx, double dz, double u, Params p) {
        double a = Math.atan2(dz, dx);
        // The core: solid near the perch, its edge wandering on a slow noise round the circle.
        double coreU = p.core() * (0.8 + 0.4 * ring(key ^ 0xC0E1L, a, 5, 0));
        double core = smooth((coreU - u) / 0.16 + 0.5) * (0.75 + 0.5 * ring(key ^ 0xC0E2L, a, p.streaks(), u * 2));
        // The fans: wedges thrown out from the perch, narrowing outward, each its own length.
        double fan = 0, tail = 0;
        int n = Math.max(0, p.fans());
        for (int i = 0; i < n; i++) {
            double c = (i + 0.7 * (unit(key, 100 + i) - 0.5)) * Math.PI * 2 / n;
            double len = p.reach() * (0.7 + 0.3 * unit(key, 200 + i));
            double w = (0.14 + 0.38 * Math.pow(unit(key, 300 + i), 1.4)) * (1.2 - 0.6 * Math.min(1, u / Math.max(0.05, len)));
            double da = Math.abs(Math.IEEEremainder(a - c, Math.PI * 2));
            double across = smooth(2.2 * (1 - da / w));
            double along = smooth((len - u) / 0.2) * (1.15 - 0.6 * Math.min(1, u / len));
            fan = Math.max(fan, across * along * (0.75 + 0.25 * unit(key, 400 + i)));
            tail = Math.max(tail, across * Math.min(1, u / len));
        }
        // The streaks: a noise stretched along the radius (fine round the circle, slow outward), so the burn breaks
        // into rays pointing away from the perch.
        int s = Math.max(4, p.streaks());
        double streak = 0.65 * ring(key ^ 0x57E4L, a, s, u * 1.6) + 0.35 * ring(key ^ 0x57E5L, a, s * 2, u * 3.1);
        // Toward its end a fan frays into thin rays.
        tail = tail * tail;
        double rays = fan * ((0.5 + 1.05 * streak) * (1 - tail) + 1.8 * streak * streak * tail);
        // Out past the core the burn fades: the fans carry it, thinning toward the rim.
        double b = Math.max(core, rays);
        // A fine crumble on the edges (two to three blocks), never a per-block dither.
        b += 0.16 * (noise(key ^ 0xF1E7L, dx / 2.6, dz / 2.6) - 0.5);
        return Math.max(0, Math.min(1, b));
    }

    /**
     * The mark on the ground at offset (dx, dz) from the perch, {@code u} as in {@link #burn}, and {@code depth} how deep
     * it lies in the breath zone (1 inside, falling to 0 across the fringe; see {@link BreathZone#depth}).
     */
    public static Mark mark(long key, double dx, double dz, double u, double depth, Params p) {
        if (depth <= 0) return Mark.NONE;
        double b = burn(key, dx, dz, u, p);
        // The fringe thins the burn out, by a coarse noise so the edge stays ragged but in clumps.
        double edge = depth + 0.35 * (noise(key ^ 0xE6E1L, dx / 3.2, dz / 3.2) - 0.5);
        if (edge < 0.25) return Mark.NONE;
        b *= Math.min(1, edge * 1.3);
        if (b > 0.5) return Mark.SCORCHED;
        if (b > 0.38) return Mark.CRUSTED;
        // The bleached rim: a band in from the zone's edge, wider and narrower round it, and pale ground between the fans.
        double rimIn = 1 - p.rim() * (0.4 + 1.2 * noise(key ^ 0xB1EAL, dx / 7.0, dz / 7.0));
        if (u > rimIn && noise(key ^ 0xB1EBL, dx / 8.0, dz / 8.0) < 0.68) return Mark.BLEACHED;
        if (b > 0.17) return Mark.BLEACHED;
        return Mark.NONE;
    }

    /**
     * The mark round a Ragwing's nest, whose fire is smaller than an Eyrie's and falls where it comes in: the same burn
     * drawn in to {@code share} of the zone, longest toward {@code way} and shortest behind the nest, and plain ground
     * past it. The other arguments are {@link #mark}'s.
     */
    public static Mark small(long key, double dx, double dz, double u, double depth, double way, double share, Params p) {
        if (share <= 0) return Mark.NONE;
        double behind = RagwingNest.off(Math.atan2(dz, dx), way) / Math.PI;
        double near = u / share * (0.85 + 0.6 * behind);
        return mark(key, dx, dz, near, Math.min(depth, (1.1 - near) / 0.25), p);
    }

    /** The mark at a world column, for {@link #smoothed}. */
    public interface Field {
        Mark at(int x, int z);
    }

    /**
     * The field's mark at (x, z), but a column whose four neighbours all differ from it takes their commonest mark, so
     * the ground holds no lone stray blocks.
     */
    public static Mark smoothed(Field f, int x, int z) {
        Mark self = f.at(x, z);
        int[] count = new int[Mark.values().length];
        for (int k = 0; k < 4; k++) {
            Mark m = f.at(x + (k == 0 ? 1 : k == 1 ? -1 : 0), z + (k == 2 ? 1 : k == 3 ? -1 : 0));
            if (m == self) return self;
            count[m.ordinal()]++;
        }
        int best = 0;
        for (int i = 1; i < count.length; i++) if (count[i] > count[best]) best = i;
        return Mark.values()[best];
    }

    /**
     * A value noise in [0, 1] round the circle: {@code cells} cells round it (so it wraps without a seam at the back),
     * slow along {@code v}.
     */
    static double ring(long key, double angle, int cells, double v) {
        double x = (angle / (Math.PI * 2) + 1) * cells;
        long ix = (long) Math.floor(x), iv = (long) Math.floor(v);
        double fx = x - ix, fv = v - iv;
        fx = fx * fx * (3 - 2 * fx);
        fv = fv * fv * (3 - 2 * fv);
        long x0 = Math.floorMod(ix, cells), x1 = Math.floorMod(ix + 1, cells);
        double a = cell(key, x0, iv), b = cell(key, x1, iv), c = cell(key, x0, iv + 1), d = cell(key, x1, iv + 1);
        return (a * (1 - fx) + b * fx) * (1 - fv) + (c * (1 - fx) + d * fx) * fv;
    }

    private static double noise(long key, double x, double z) {
        return BreathZone.noise(key, x, z);
    }

    private static double cell(long key, long x, long z) {
        return unit(key ^ mix(x * 0x9E3779B97F4A7C15L ^ z * 0xD1B54A32D192ED03L), 7);
    }

    private static double unit(long key, int salt) {
        return (mix(key + salt * 0x9E3779B97F4A7C15L) >>> 11) * 0x1.0p-53;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static double smooth(double v) {
        double t = Math.max(0, Math.min(1, v));
        return t * t * (3 - 2 * t);
    }
}
