package io.github.rowena151.endoverhaul.lattice;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Well roads (w4 audit, ticket A, 2026-12-20): which well the way out of a First well (or a Sealed First Liquid drunk
 * in the End) leads to. The nearest well was a short hop (median 225 blocks) that most often led straight back, so the
 * way now follows the traveller's facing and goes far: among the wells between {@code minHop} and {@code maxHop} End
 * blocks away, the one closest in angle to the facing line within {@code coneDegrees} (ties: the nearer). If none lies in
 * the cone, the nearest at {@code minHop} or more in any direction; if none of those either, the nearest at least
 * {@code ignoreWithin} away (the old rule). With {@code skipLast}, the well the traveller last came out of is never
 * taken unless it is the only one. Pure: no Minecraft types, so it unit tests (WellRouteTest).
 */
public final class WellRoute {
    private WellRoute() {}

    /** A well, by its Heart's column in End blocks. */
    public record Point(int x, int z) {
        public double distance(double px, double pz) {
            double dx = px - x, dz = pz - z;
            return Math.sqrt(dx * dx + dz * dz);
        }
    }

    /** The rule's numbers (config {@code firstWells.road*}; {@code ignoreWithin} is the old nearest-well floor). */
    public record Settings(double minHop, double maxHop, double coneDegrees, boolean skipLast, double ignoreWithin) {}

    /**
     * The well the way from End ({@code fromX}, {@code fromZ}) leads to, for a traveller facing {@code yawDegrees}
     * (Minecraft's yaw: 0 faces south, +Z; 90 west; -90 east), who last came out of {@code lastFrom} (null: none).
     * {@code sites} are the standing wells to choose from, in any order. Empty if none is at least {@code ignoreWithin} away.
     */
    public static Optional<Point> pick(List<Point> sites, double fromX, double fromZ, double yawDegrees, Point lastFrom, Settings cfg) {
        List<Point> all = new ArrayList<>();
        for (Point s : sites) if (s.distance(fromX, fromZ) >= cfg.ignoreWithin()) all.add(s);
        if (all.isEmpty()) return Optional.empty();
        List<Point> pool = all;
        if (cfg.skipLast() && lastFrom != null) {
            List<Point> rest = new ArrayList<>();
            for (Point s : all) if (!s.equals(lastFrom)) rest.add(s);
            if (!rest.isEmpty()) pool = rest;
        }
        double yaw = Math.toRadians(yawDegrees);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double minHop = Math.max(cfg.ignoreWithin(), cfg.minHop());
        Point best = null;
        double bestAngle = Double.MAX_VALUE, bestDist = Double.MAX_VALUE;
        for (Point s : pool) {
            double d = s.distance(fromX, fromZ);
            if (d < minHop || d > cfg.maxHop() || d <= 0) continue;
            double a = angleOff(s.x() - fromX, s.z() - fromZ, fx, fz);
            if (a > cfg.coneDegrees()) continue;
            if (a < bestAngle - 1.0E-9 || Math.abs(a - bestAngle) <= 1.0E-9 && d < bestDist) {
                best = s;
                bestAngle = a;
                bestDist = d;
            }
        }
        if (best != null) return Optional.of(best);
        Point far = nearest(pool, fromX, fromZ, minHop);
        if (far != null) return Optional.of(far);
        return Optional.ofNullable(nearest(pool, fromX, fromZ, cfg.ignoreWithin()));
    }

    private static Point nearest(List<Point> pool, double x, double z, double atLeast) {
        Point best = null;
        double bd = Double.MAX_VALUE;
        for (Point s : pool) {
            double d = s.distance(x, z);
            if (d >= atLeast && d < bd) {
                best = s;
                bd = d;
            }
        }
        return best;
    }

    /** Degrees between the offset (dx, dz) and the unit facing (fx, fz): 0 dead ahead, 180 behind. */
    static double angleOff(double dx, double dz, double fx, double fz) {
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len == 0) return 0;
        double c = Math.max(-1, Math.min(1, (dx * fx + dz * fz) / len));
        return Math.toDegrees(Math.acos(c));
    }

    /** The eight compass words, clockwise from north (-Z), as {@link #compass} numbers them. */
    public static final String[] COMPASS = {"north", "northeast", "east", "southeast", "south", "southwest", "west", "northwest"};

    /** The compass word (an index into {@link #COMPASS}) for the offset (dx, dz) in End blocks: north is -Z, east +X. */
    public static int compass(double dx, double dz) {
        double bearing = Math.toDegrees(Math.atan2(dx, -dz)); // 0 north, 90 east
        int i = (int) Math.floor(((bearing % 360 + 360) % 360 + 22.5) / 45.0);
        return i % 8;
    }
}
