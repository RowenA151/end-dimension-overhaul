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
    public record Constellation(int gateX, int gateZ, Dir centre, double radiusDegrees, List<Star> stars, boolean entry, boolean aimed) {}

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
        List<Constellation> out = new ArrayList<>(gates.size());
        for (int[] g : gates) {
            double dx = g[0] + 0.5 - x, dz = g[1] + 0.5 - z, d = Math.hypot(dx, dz);
            double az = Math.atan2(-dx, dz);
            long seed = mix(g[0], g[1]);
            double elev = Math.toRadians((unit(seed, 1) * 2 - 1) * p.band());
            double r = Math.toRadians(radiusDegrees(d, p));
            int lo = Math.max(1, p.minStars()), n = lo + (int) (unit(seed, 2) * (Math.max(lo, p.maxStars()) - lo + 1));
            List<Star> stars = new ArrayList<>(n);
            for (int k = 0; k < n; k++) {
                double a = unit(seed, 10 + k) * Math.PI * 2, rr = Math.sqrt(unit(seed, 30 + k)) * r;
                stars.add(new Star(dir(az + Math.cos(a) * rr / Math.max(0.2, Math.cos(elev)), elev + Math.sin(a) * rr), 0.55F + 0.45F * (float) unit(seed, 50 + k)));
            }
            out.add(new Constellation(g[0], g[1], dir(az, elev), Math.toDegrees(r), stars, g[0] == entryX && g[1] == entryZ,
                    hasAim && g[0] == aimedX && g[1] == aimedZ));
        }
        return out;
    }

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
