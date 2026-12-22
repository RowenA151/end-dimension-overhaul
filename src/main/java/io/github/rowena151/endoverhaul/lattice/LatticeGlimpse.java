package io.github.rowena151.endoverhaul.lattice;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The Lattice shows the road (docs/07, w5 ticket B), pure: which standing wells a traveller passes, what lies by the
 * well a trip is bound for, and which passing well the traveller is looking at. A trip may be turned aside ("diverted")
 * to a passing well only on the way: never to the well it began at, never to one farther off than where it was bound.
 */
public final class LatticeGlimpse {
    private LatticeGlimpse() {}

    /** What can lie by a trip's far end, in the order a tie is named: an End City, a Keeper's hold, a quarry, a living domain. */
    public enum Sign { CITY, KEEPER, QUARRY, DOMAIN }

    /** A sign confirmed by the far end, {@code distance} End blocks from it. */
    public record Found(Sign sign, double distance) {}

    /**
     * The sites (End x, z pairs) within {@code range} of virtual (x, z), nearest first, at most {@code max}; a site
     * within {@code clear} of an excluded point (where the trip began, where it is bound) is left out.
     */
    public static List<int[]> passing(List<int[]> sites, double x, double z, double range, int max, double clear, List<int[]> excluded) {
        List<int[]> out = new ArrayList<>();
        if (max <= 0) return out;
        for (int[] s : sites) {
            if (Math.hypot(s[0] + 0.5 - x, s[1] + 0.5 - z) > range) continue;
            boolean skip = false;
            for (int[] e : excluded)
                if (Math.hypot(s[0] - e[0], s[1] - e[1]) <= clear) {
                    skip = true;
                    break;
                }
            if (!skip) out.add(s);
        }
        out.sort(Comparator.comparingDouble(s -> Math.hypot(s[0] + 0.5 - x, s[1] + 0.5 - z)));
        return out.size() > max ? new ArrayList<>(out.subList(0, max)) : out;
    }

    /**
     * Whether a trip now at virtual (x, z), bound for (tx, tz), may turn aside to the well at (wx, wz): only one nearer
     * than where it is bound (a divert shortens a trip, never stretches it), and never within {@code clear} of where it
     * began ({@code entryX}, {@code entryZ}) or of where it is bound.
     */
    public static boolean divertable(int wx, int wz, double x, double z, int tx, int tz, int entryX, int entryZ, double clear) {
        if (Math.hypot(wx - entryX, wz - entryZ) <= clear || Math.hypot(wx - tx, wz - tz) <= clear) return false;
        return Math.hypot(wx + 0.5 - x, wz + 0.5 - z) < Math.hypot(tx + 0.5 - x, tz + 0.5 - z);
    }

    /**
     * Which of {@code dirs} the gaze {@code look} is on: the index of the one at the least angle from it, if that angle
     * is within {@code coneDegrees}; else -1. Directions need not be unit length.
     */
    public static int aimed(List<LatticeSky.Dir> dirs, LatticeSky.Dir look, double coneDegrees) {
        double ll = Math.sqrt(look.x() * look.x() + look.y() * look.y() + look.z() * look.z());
        if (ll < 1e-9) return -1;
        double best = Math.cos(Math.toRadians(Math.max(0, coneDegrees)));
        int pick = -1;
        for (int i = 0; i < dirs.size(); i++) {
            LatticeSky.Dir d = dirs.get(i);
            double dl = Math.sqrt(d.x() * d.x() + d.y() * d.y() + d.z() * d.z());
            if (dl < 1e-9) continue;
            double c = (d.x() * look.x() + d.y() * look.y() + d.z() * look.z()) / (dl * ll);
            if (c >= best) {
                best = c;
                pick = i;
            }
        }
        return pick;
    }

    /**
     * As {@link #aimed}, where only the {@code open} ones can be come out at: one of those in the cone always wins over
     * a closed one, which is picked only when alone there (to say why it is closed).
     */
    public static int aimed(List<LatticeSky.Dir> dirs, boolean[] open, LatticeSky.Dir look, double coneDegrees) {
        List<LatticeSky.Dir> can = new ArrayList<>();
        List<Integer> at = new ArrayList<>();
        for (int i = 0; i < dirs.size(); i++)
            if (open[i]) {
                can.add(dirs.get(i));
                at.add(i);
            }
        int k = aimed(can, look, coneDegrees);
        return k >= 0 ? at.get(k) : aimed(dirs, look, coneDegrees);
    }

    /**
     * Whether a passing well's figure at {@code well} stands clear of the bound figure (centre {@code bound}, radius
     * {@code boundRadius} degrees) by more than {@code cone} degrees: only such a well can be picked, so a traveller who
     * simply watches where they are bound never turns aside by accident.
     */
    public static boolean clearOf(LatticeSky.Dir well, LatticeSky.Dir bound, double boundRadius, double cone) {
        return degrees(well, bound) > boundRadius + cone;
    }

    /** Angle in degrees between two directions (need not be unit length). */
    public static double degrees(LatticeSky.Dir a, LatticeSky.Dir b) {
        double la = Math.sqrt(a.x() * a.x() + a.y() * a.y() + a.z() * a.z()), lb = Math.sqrt(b.x() * b.x() + b.y() * b.y() + b.z() * b.z());
        if (la < 1e-9 || lb < 1e-9) return 180;
        double c = (a.x() * b.x() + a.y() * b.y() + a.z() * b.z()) / (la * lb);
        return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, c))));
    }

    /** A Minecraft gaze (yaw, pitch in degrees) as a unit direction, the way {@code Entity.getLookAngle} reads it. */
    public static LatticeSky.Dir look(double yawDegrees, double pitchDegrees) {
        double yaw = Math.toRadians(yawDegrees), pitch = Math.toRadians(pitchDegrees);
        double c = Math.cos(pitch);
        return new LatticeSky.Dir(-Math.sin(yaw) * c, -Math.sin(pitch), Math.cos(yaw) * c);
    }

    /**
     * The signs to show for a far end: one of each kind (its nearest), nearest first (ties in {@link Sign} order),
     * at most {@code max}.
     */
    public static List<Found> signs(List<Found> found, int max) {
        List<Found> sorted = new ArrayList<>(found);
        sorted.sort(Comparator.comparingDouble(Found::distance).thenComparing(Found::sign));
        List<Found> out = new ArrayList<>();
        boolean[] seen = new boolean[Sign.values().length];
        for (Found f : sorted) {
            if (out.size() >= max) break;
            if (seen[f.sign().ordinal()]) continue;
            seen[f.sign().ordinal()] = true;
            out.add(f);
        }
        return out;
    }
}
