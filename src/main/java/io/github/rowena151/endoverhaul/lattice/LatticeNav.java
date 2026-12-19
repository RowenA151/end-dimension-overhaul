package io.github.rowena151.endoverhaul.lattice;

/**
 * Navigation in the Lattice (docs/07), pure: the traveller never moves, a virtual End position does. A guided trip
 * (a Sealed First Liquid drunk in the End) is carried toward its one star, speeding up to top speed (faster still while
 * the star is far, by {@code cruise}), and arrives on passing within {@code arrive} blocks of it. The free gaze travel
 * among Lattice Gates was cut with the gates.
 */
public final class LatticeNav {
    private LatticeNav() {}

    /**
     * Tuning, in End blocks and ticks. {@code cruise}: when above 0, a star far away is approached faster than
     * {@code maxSpeed}, at up to its distance / {@code cruise} a tick, so any trip takes seconds, not minutes.
     */
    public record Params(double maxSpeed, double accel, double decel, double arrive, double cruise) {
        /** Top speed toward a star {@code d} blocks away. */
        public double top(double d) {
            return cruise > 0 ? Math.max(maxSpeed, d / cruise) : maxSpeed;
        }
    }

    /** The traveller's virtual state. {@code entry} is where they came in (where they drank). */
    public record State(double x, double z, double dirX, double dirZ, double speed, boolean leftEntry, int entryX, int entryZ) {}

    /** One tick: the state after it, and whether it reached the star. */
    public record Step(State state, boolean arrived) {}

    /** One tick toward {@code target} (null: none; coasting down). */
    public static Step step(State s, LatticeStar target, Params p) {
        double dirX = s.dirX(), dirZ = s.dirZ(), speed;
        if (target != null) {
            double dx = target.x() + 0.5 - s.x(), dz = target.z() + 0.5 - s.z(), d = Math.sqrt(dx * dx + dz * dz);
            if (d > 1e-9) {
                dirX = dx / d;
                dirZ = dz / d;
            }
            double top = p.top(d), k = top / p.maxSpeed(); // accelerate in the same time whatever the top speed
            speed = Math.min(top, s.speed() + p.accel() * k);
        } else
            speed = Math.max(0, Math.min(s.speed(), p.maxSpeed()) - p.decel());
        double nx = s.x() + dirX * speed, nz = s.z() + dirZ * speed;
        boolean left = s.leftEntry() || Math.hypot(nx - s.entryX() - 0.5, nz - s.entryZ() - 0.5) > p.arrive() * 2;
        boolean arrived = target != null && segmentDistance(s.x(), s.z(), nx, nz, target.x() + 0.5, target.z() + 0.5) <= p.arrive();
        return new Step(new State(nx, nz, dirX, dirZ, speed, left, s.entryX(), s.entryZ()), arrived);
    }

    /** Distance from (px, pz) to the segment (ax, az)–(bx, bz). */
    public static double segmentDistance(double ax, double az, double bx, double bz, double px, double pz) {
        double vx = bx - ax, vz = bz - az, len2 = vx * vx + vz * vz;
        double t = len2 < 1e-9 ? 0 : Math.max(0, Math.min(1, ((px - ax) * vx + (pz - az) * vz) / len2));
        double cx = ax + vx * t - px, cz = az + vz * t - pz;
        return Math.sqrt(cx * cx + cz * cz);
    }
}
