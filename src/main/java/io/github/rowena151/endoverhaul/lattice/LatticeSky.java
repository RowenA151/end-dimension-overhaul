package io.github.rowena151.endoverhaul.lattice;

import java.util.ArrayList;
import java.util.List;

/**
 * What a traveller in the Lattice sees (docs/07), pure: each visible gate as a constellation of a few stars, placed
 * by its bearing and lifted above or below the horizon by its own seed, smaller the further it is. The Lattice is
 * secretly 8× scaled, so a constellation looks as near as one an eighth of its distance away. Above the origin
 * there is the marker (a codename; see docs/13).
 */
public final class LatticeSky {
    private LatticeSky() {}

    /** A unit direction in Minecraft's axes (x east, y up, z south). */
    public record Dir(double x, double y, double z) {}

    /** One star of a constellation: its direction and how bright (0..1). */
    public record Star(Dir dir, float bright) {}

    /** A gate's constellation: its centre, its stars in drawing order (lines join neighbours) and its role. */
    public record Constellation(int gateX, int gateZ, Dir centre, double radiusDegrees, List<Star> stars, boolean entry, boolean aimed, Kind kind) {
        public Constellation(int gateX, int gateZ, Dir centre, double radiusDegrees, List<Star> stars, boolean entry, boolean aimed) {
            this(gateX, gateZ, centre, radiusDegrees, stars, entry, aimed, Kind.GATE);
        }
    }

    /** What a figure stands for: where a trip is bound (or began), or a standing well it passes (w5 B). */
    public enum Kind { GATE, WELL }

    /**
     * How passing wells look (config {@code latticeSky.*}): their size as a share of a bound figure's at the same
     * distance, their star counts, how high the nearest stands (degrees; they rise from the horizon as they near and
     * sink as they fall behind), the range they are seen within, and the cone (degrees) the gaze must hold to pick one.
     */
    public record WellLook(double scale, int minStars, int maxStars, double band, double range, double cone) {
        public static final WellLook DEFAULT = new WellLook(0.25, 2, 3, 20, 1200, 6);
    }

    /**
     * The sky's numbers (config {@code latticeTravel.sky*}): elevation band (degrees either side of the horizon), the
     * size a constellation would have at apparent distance {@code size} (blocks), the secret scale that divides true
     * distance, radius clamps (degrees), star counts, the marker's height and size above the origin with its clamps,
     * and how many field stars.
     */
    public record Params(double band, double size, double apparent, double minRadius, double maxRadius, int minStars, int maxStars,
                         double markerHeight, double markerSize, double markerMin, double markerMax, int field) {
        public static final Params DEFAULT = new Params(30, 1500, 8, 1.2, 18, 4, 7, 60000, 9000, 2.5, 14, 900);
    }

    public static Dir dir(double azimuthRad, double elevationRad) {
        double c = Math.cos(elevationRad);
        // Azimuth 0 is south (+z), as Minecraft yaw 0 looks; turning west is +x negative.
        return new Dir(-Math.sin(azimuthRad) * c, Math.sin(elevationRad), Math.cos(azimuthRad) * c);
    }

    /** Apparent angular radius of a constellation at a true distance; the 8× secret makes it look an eighth as far. */
    public static double radiusDegrees(double distance, Params p) {
        double apparent = Math.max(1, distance / Math.max(1, p.apparent()));
        return Math.max(p.minRadius(), Math.min(p.maxRadius(), Math.toDegrees(Math.atan(p.size() / apparent))));
    }

    /** The constellations of {@code gates} seen from virtual (x, z). */
    public static List<Constellation> constellations(double x, double z, List<int[]> gates, int entryX, int entryZ, int aimedX, int aimedZ, boolean hasAim, Params p) {
        return constellations(x, z, gates, entryX, entryZ, aimedX, aimedZ, hasAim, p, -1);
    }

    /**
     * As above, the aimed figure drawn with its true link count: {@code aimedLinks} links make 1 + links stars (Rowen,
     * 2026-12-21; -1: not a gate, its seeded {@code minStars..maxStars}).
     */
    public static List<Constellation> constellations(double x, double z, List<int[]> gates, int entryX, int entryZ, int aimedX, int aimedZ, boolean hasAim, Params p,
            int aimedLinks) {
        List<Constellation> out = new ArrayList<>(gates.size());
        for (int[] g : gates) {
            double dx = g[0] + 0.5 - x, dz = g[1] + 0.5 - z, d = Math.hypot(dx, dz);
            double az = Math.atan2(-dx, dz);
            long seed = mix(g[0], g[1]);
            double elev = Math.toRadians((unit(seed, 1) * 2 - 1) * p.band());
            double r = Math.toRadians(radiusDegrees(d, p));
            boolean aimed = hasAim && g[0] == aimedX && g[1] == aimedZ;
            int lo = Math.max(1, p.minStars()), n = aimed && aimedLinks >= 0 ? starsFor(aimedLinks)
                    : lo + (int) (unit(seed, 2) * (Math.max(lo, p.maxStars()) - lo + 1));
            List<Star> stars = new ArrayList<>(n);
            for (int k = 0; k < n; k++) {
                // The first star is the thing itself, at the figure's heart; the rest its links round it.
                double a = unit(seed, 10 + k) * Math.PI * 2, rr = k == 0 && aimed && aimedLinks >= 0 ? 0 : Math.sqrt(unit(seed, 30 + k)) * r;
                stars.add(new Star(dir(az + Math.cos(a) * rr / Math.max(0.2, Math.cos(elev)), elev + Math.sin(a) * rr), 0.55F + 0.45F * (float) unit(seed, 50 + k)));
            }
            out.add(new Constellation(g[0], g[1], dir(az, elev), Math.toDegrees(r), stars, g[0] == entryX && g[1] == entryZ, aimed));
        }
        return out;
    }

    /** Most stars one figure draws (a merged Eyrie of many links is capped here). */
    public static final int MAX_FIGURE_STARS = 16;

    /** Stars in the figure of a gate with {@code links} real links: itself and one per link. */
    public static int starsFor(int links) {
        return Math.max(1, Math.min(MAX_FIGURE_STARS, 1 + links));
    }

    /**
     * The passing wells (End x, z pairs) seen from virtual (x, z): small dim figures of {@code look.minStars..maxStars}
     * stars, by the same seeded placement and radius maths as a bound figure but {@code look.scale} its size, standing
     * higher the nearer they are (none above {@code look.band} degrees), so they rise, sweep past and fall behind.
     */
    public static List<Constellation> wells(double x, double z, List<int[]> wells, WellLook look, Params p) {
        List<Constellation> out = new ArrayList<>(wells.size());
        for (int[] g : wells) {
            double dx = g[0] + 0.5 - x, dz = g[1] + 0.5 - z, d = Math.hypot(dx, dz);
            double az = Math.atan2(-dx, dz);
            long seed = mix(g[0], g[1]) ^ WELL_SALT;
            double near = Math.max(0, Math.min(1, 1 - d / Math.max(1, look.range())));
            double elev = Math.toRadians(1.5 + Math.max(0, look.band() - 1.5) * (0.35 + 0.65 * unit(seed, 1)) * near);
            double rDeg = Math.max(p.minRadius() * 0.5, radiusDegrees(d, p) * Math.max(0.01, Math.min(1, look.scale())));
            double r = Math.toRadians(rDeg);
            int lo = Math.max(1, look.minStars()), n = lo + (int) (unit(seed, 2) * (Math.max(lo, look.maxStars()) - lo + 1));
            List<Star> stars = new ArrayList<>(n);
            for (int k = 0; k < n; k++) {
                double a = unit(seed, 10 + k) * Math.PI * 2, rr = (0.35 + 0.65 * Math.sqrt(unit(seed, 30 + k))) * r;
                stars.add(new Star(dir(az + Math.cos(a) * rr / Math.max(0.2, Math.cos(elev)), elev + Math.sin(a) * rr), 0.4F + 0.3F * (float) unit(seed, 50 + k)));
            }
            out.add(new Constellation(g[0], g[1], dir(az, elev), rDeg, stars, false, false, Kind.WELL));
        }
        return out;
    }

    /**
     * Where the {@code count} sign stars of a bound figure sit: seeded by its place, inside its radius, the same
     * every time (one bright star per thing found by its far end).
     */
    public static List<Dir> signStars(Constellation c, int count) {
        List<Dir> out = new ArrayList<>(count);
        long seed = mix(c.gateX(), c.gateZ()) ^ SIGN_SALT;
        double r = Math.toRadians(c.radiusDegrees()), cy = Math.asin(Math.max(-1, Math.min(1, c.centre().y())));
        double az = Math.atan2(-c.centre().x(), c.centre().z());
        for (int k = 0; k < count; k++) {
            double a = (unit(seed, k) + k / (double) Math.max(1, count)) * Math.PI * 2, rr = (0.25 + 0.3 * unit(seed, 20 + k)) * r;
            out.add(dir(az + Math.cos(a) * rr / Math.max(0.2, Math.cos(cy)), cy + Math.sin(a) * rr));
        }
        return out;
    }

    /**
     * How Fixed Stars stand in the sky (config {@code latticeSky.star*}): the lowest one's height over the horizon and
     * the spread above it (degrees), and the reach of a star's rays (degrees).
     */
    public record StarLook(double height, double spread, double size) {
        public static final StarLook DEFAULT = new StarLook(24, 8, 3.0);
    }

    /**
     * Where the Fixed Stars (End x, z in each entry's first two) stand, seen from virtual (x, z): over their bearing, at
     * a height of their own that never sinks with distance, above the passing wells. One whose bearing nears the
     * {@code bound} figure's rises clear over it by more than {@code cone} degrees (gliding, not stepping), so every star
     * always shows and can be picked, and no one watching where they are bound picks one by accident.
     */
    public static List<Dir> fixedStars(double x, double z, List<int[]> stars, Constellation bound, double cone, StarLook look) {
        double baz = Math.atan2(-bound.centre().x(), bound.centre().z());
        double clear = bound.radiusDegrees() + Math.max(0, cone) + 1;
        double top = Math.min(85, Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, bound.centre().y())))) + clear);
        double full = Math.min(120, clear * 1.8), none = Math.min(180, clear * 3.2);
        List<Dir> out = new ArrayList<>(stars.size());
        for (int[] s : stars) {
            double az = Math.atan2(-(s[0] + 0.5 - x), s[1] + 0.5 - z);
            double elev = Math.min(85, look.height() + look.spread() * unit(mix(s[0], s[1]) ^ STAR_SALT, 1));
            if (top > elev) {
                double off = Math.abs(Math.toDegrees(Math.IEEEremainder(az - baz, 2 * Math.PI)));
                double u = Math.max(0, Math.min(1, (none - off) / (none - full)));
                elev += (top - elev) * u * u * (3 - 2 * u);
            }
            out.add(dir(az, Math.toRadians(elev)));
        }
        return out;
    }

    private static final long STAR_SALT = 0xF1BED57A2L, WELL_SALT = 0x57E11_5A17L, SIGN_SALT = 0x5161_0F_7EL;

    /** Where the marker above the origin is, from virtual (x, z): its direction and angular radius in degrees. */
    public static double[] marker(double x, double z, Params p) {
        double d = Math.hypot(x, z);
        double elev = Math.atan2(p.markerHeight(), d), az = Math.atan2(x, -z); // looking from (x, z) back toward the origin
        Dir v = dir(az, elev);
        double dist3 = Math.hypot(d, p.markerHeight());
        return new double[] {v.x(), v.y(), v.z(), Math.max(p.markerMin(), Math.min(p.markerMax(), Math.toDegrees(Math.atan(p.markerSize() / dist3))))};
    }

    private static long mix(int a, int b) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        return h ^ (h >>> 29);
    }

    private static double unit(long seed, int k) {
        long h = seed + k * 0x94D049BB133111EBL;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }
}
