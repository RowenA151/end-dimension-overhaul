package io.github.rowena151.endoverhaul.lattice;

/**
 * Navigation in the Lattice (docs/07), pure: the traveller never moves, a virtual End position does. A guided trip
 * (a Sealed First Liquid drunk, or a First well walked into) is a flight of a set length ({@link Flight}): the traveller
 * hangs still a moment under the constellations, is drawn toward the one star ever faster, slows as it nears, and is
 * there when the flight's ticks are flown (2026-12-20: "even the liquid instantly forces you to exit": at the old
 * top speeds a trip between wells was over in under a second, mostly behind the loading screen). The free gaze travel
 * among Lattice Gates was cut with the gates.
 */
public final class LatticeNav {
    private LatticeNav() {}

    /**
     * How long a guided flight lasts, in ticks: {@code minTicks} plus {@code ticksPerThousand} for every 1,000 End
     * blocks of the way, never more than {@code maxTicks}.
     */
    public record Flight(int minTicks, int maxTicks, double ticksPerThousand) {
        public Flight {
            minTicks = Math.max(1, minTicks);
            maxTicks = Math.max(minTicks, maxTicks);
            ticksPerThousand = Math.max(0, ticksPerThousand);
        }

        /** Ticks of flight for a way {@code distance} End blocks long. */
        public int ticks(double distance) {
            double t = minTicks + Math.max(0, distance) / 1000.0 * ticksPerThousand;
            return (int) Math.max(minTicks, Math.min(maxTicks, Math.round(t)));
        }
    }

    /** The traveller's virtual state. {@code entry} is where they came in (where they drank, or the well). */
    public record State(double x, double z, double dirX, double dirZ, double speed, boolean leftEntry, int entryX, int entryZ) {}

    /** Share of the way flown at {@code t} of {@code total} ticks: eased in and out (still at both ends). */
    public static double along(int t, int total) {
        if (total <= 0) return 1;
        double u = Math.max(0, Math.min(1, t / (double) total));
        return u * u * u * (u * (u * 6 - 15) + 10); // smootherstep: no jolt at the start or the end
    }

    /**
     * Where a flight from the entry ({@code s.entryX/Z}, block centre) to ({@code tx}, {@code tz}) (block centre) is
     * after {@code t} of {@code total} ticks: position, heading, and blocks covered in that tick (its speed).
     */
    public static State flown(State s, int tx, int tz, int t, int total) {
        return flownFrom(s, s.entryX() + 0.5, s.entryZ() + 0.5, tx, tz, t, total);
    }

    /**
     * As {@link #flown}, for a leg that starts at virtual ({@code ax}, {@code az}) rather than the entry: a trip turned
     * aside to a passing well flies on from where it was (its entry, the way home, is kept).
     */
    public static State flownFrom(State s, double ax, double az, int tx, int tz, int t, int total) {
        double bx = tx + 0.5, bz = tz + 0.5;
        double dx = bx - ax, dz = bz - az, d = Math.hypot(dx, dz);
        double f = along(t, total), was = along(t - 1, total);
        double dirX = d > 1e-9 ? dx / d : 0, dirZ = d > 1e-9 ? dz / d : 0;
        return new State(ax + dx * f, az + dz * f, dirX, dirZ, d * Math.max(0, f - was), s.leftEntry() || f > 0, s.entryX(), s.entryZ());
    }

    /** Fastest a flight of {@code distance} blocks over {@code total} ticks goes, blocks a tick (its middle). */
    public static double topSpeed(double distance, int total) {
        return total <= 0 ? distance : distance * 1.875 / total; // smootherstep's slope peaks at 15/8
    }
}
