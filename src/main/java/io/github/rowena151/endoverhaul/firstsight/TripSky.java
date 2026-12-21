package io.github.rowena151.endoverhaul.firstsight;

import io.github.rowena151.endoverhaul.lattice.LatticeSky;
import java.util.ArrayList;
import java.util.List;

/**
 * The End's trip targets as horizon figures, pure (first-sight-trip notes, "Look"): each standing well and gate within
 * the glass's sky range drawn low on the horizon by its bearing, the Lattice sky's figure art laid over the End sky.
 * A gate's figure has 1 + its real links stars (a well 2 or 3), smaller the further it is.
 */
public final class TripSky {
    private TripSky() {}

    /** Degrees above the horizon the lowest and highest figures stand, and the figures' size limits (degrees). */
    public static final double LOW = 2.0, HIGH = 9.0, MIN_RADIUS = 0.7, MAX_RADIUS = 4.0, SIZE = 600;

    /** The figure of target {@code t} seen from End (x, z), as a Lattice constellation (its gate coordinates are the target's). */
    public static LatticeSky.Constellation figure(double x, double z, FirstSightTrip.Target t) {
        double dx = t.x() - x, dz = t.z() - z, d = Math.max(1, Math.hypot(dx, dz));
        double az = Math.atan2(-dx, dz);
        long seed = t.id();
        double elev = Math.toRadians(LOW + (HIGH - LOW) * unit(seed, 1));
        double rDeg = Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, Math.toDegrees(Math.atan(SIZE / d))));
        double r = Math.toRadians(rDeg);
        int n = t.kind() == FirstSightTrip.Kind.WELL ? 2 + (int) (unit(seed, 2) * 2) : LatticeSky.starsFor(Math.max(0, t.links()));
        List<LatticeSky.Star> stars = new ArrayList<>(n);
        for (int k = 0; k < n; k++) {
            double a = unit(seed, 10 + k) * Math.PI * 2, rr = k == 0 ? 0 : (0.35 + 0.65 * Math.sqrt(unit(seed, 30 + k))) * r;
            stars.add(new LatticeSky.Star(LatticeSky.dir(az + Math.cos(a) * rr / Math.max(0.2, Math.cos(elev)), elev + Math.sin(a) * rr),
                    k == 0 ? 1.0F : 0.55F + 0.35F * (float) unit(seed, 50 + k)));
        }
        return new LatticeSky.Constellation((int) Math.floor(t.x()), (int) Math.floor(t.z()), LatticeSky.dir(az, elev), rDeg, stars, false, false,
                t.kind() == FirstSightTrip.Kind.WELL ? LatticeSky.Kind.WELL : LatticeSky.Kind.GATE);
    }

    /** The angle (radians) between view direction (vx, vy, vz) and a figure's centre. */
    public static double angle(double vx, double vy, double vz, LatticeSky.Dir d) {
        double l = Math.sqrt(vx * vx + vy * vy + vz * vz);
        double dot = (vx * d.x() + vy * d.y() + vz * d.z()) / Math.max(1e-9, l);
        return Math.acos(Math.max(-1, Math.min(1, dot)));
    }

    private static double unit(long seed, int k) {
        long h = seed + k * 0x94D049BB133111EBL;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }
}
