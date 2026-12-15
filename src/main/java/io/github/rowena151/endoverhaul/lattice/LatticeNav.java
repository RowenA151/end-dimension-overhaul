package io.github.rowena151.endoverhaul.lattice;

import java.util.List;

/**
 * Gaze navigation in the Lattice (docs/07), pure: the traveller never moves, a virtual End position does. Looking
 * toward a gate's constellation accelerates the position toward it; looking elsewhere coasts and slows. Passing within
 * {@code arrive} blocks of the gate looked at (or of any gate, once slowed below a quarter of top speed) arrives there;
 * the gate entered by only counts once the traveller has left it.
 */
public final class LatticeNav {
    private LatticeNav() {}

    /**
     * Tuning, in End blocks and ticks. {@code cruise}: when above 0, a gate far away is approached faster than
     * {@code maxSpeed}, at up to its distance / {@code cruise} a tick, so any trip takes seconds, not minutes.
     */
    public record Params(double maxSpeed, double accel, double decel, double aimDegrees, double arrive, double steerPitch, double cruise) {
        public Params(double maxSpeed, double accel, double decel, double aimDegrees, double arrive, double steerPitch) {
            this(maxSpeed, accel, decel, aimDegrees, arrive, steerPitch, 0);
        }

        /** Top speed toward a gate {@code d} blocks away. */
        public double top(double d) {
            return cruise > 0 ? Math.max(maxSpeed, d / cruise) : maxSpeed;
        }
    }

    /** The traveller's virtual state. {@code entry} is the gate they came in by. */
    public record State(double x, double z, double dirX, double dirZ, double speed, boolean leftEntry, int entryX, int entryZ) {
        public static State at(LatticeGates.Gate entry) {
            return new State(entry.x() + 0.5, entry.z() + 0.5, 0, 0, 0, false, entry.x(), entry.z());
        }
    }

    public record Step(State state, LatticeGates.Gate arrived, LatticeGates.Gate aimed) {}

    /** The gate the gaze (Minecraft yaw, degrees) points at within the aim cone, nearest bearing first; or null. */
    public static LatticeGates.Gate aim(State s, float yaw, List<LatticeGates.Gate> visible, Params p) {
        double lx = -Math.sin(Math.toRadians(yaw)), lz = Math.cos(Math.toRadians(yaw));
        LatticeGates.Gate best = null;
        double bestCos = Math.cos(Math.toRadians(p.aimDegrees()));
        for (LatticeGates.Gate g : visible) {
            double dx = g.x() + 0.5 - s.x(), dz = g.z() + 0.5 - s.z(), d = Math.sqrt(dx * dx + dz * dz);
            if (d < 1e-6) continue;
            double cos = (dx * lx + dz * lz) / d;
            if (cos >= bestCos) {
                bestCos = cos;
                best = g;
            }
        }
        return best;
    }

    /**
     * The gate whose constellation the gaze (a unit look vector, x east, y up, z south) rests on, as drawn in the sky:
     * the look within the constellation's own radius plus {@code aimDegrees} of its centre, the snuggest fit first.
     * The gate already locked ({@code held}) stays locked while the look stays within twice that margin, and is
     * favoured over a neighbour unless the look sits inside that one as drawn, so a lock never flickers or drops on a
     * glance. The gate underfoot and the entry before leaving it never lock. Null if none.
     */
    public static LatticeGates.Gate aimSky(State s, double lookX, double lookY, double lookZ, List<LatticeGates.Gate> visible, LatticeSky.Params sky,
            double aimDegrees, LatticeGates.Gate held) {
        List<int[]> gates = new java.util.ArrayList<>(visible.size());
        for (LatticeGates.Gate g : visible) gates.add(new int[] {g.x(), g.z()});
        List<LatticeSky.Constellation> cs = LatticeSky.constellations(s.x(), s.z(), gates, s.entryX(), s.entryZ(), 0, 0, false, sky);
        double len = Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ);
        if (len < 1e-9) return null;
        LatticeGates.Gate best = null;
        double bestFit = Double.MAX_VALUE;
        for (int i = 0; i < cs.size(); i++) {
            LatticeSky.Constellation c = cs.get(i);
            LatticeSky.Dir d = c.centre();
            double cos = (d.x() * lookX + d.y() * lookY + d.z() * lookZ) / len;
            double angle = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, cos))));
            LatticeGates.Gate g = visible.get(i);
            // Never the gate underfoot (it has no bearing), nor the way in until you have left it.
            if (Math.hypot(g.x() + 0.5 - s.x(), g.z() + 0.5 - s.z()) < 1e-6) continue;
            if (!s.leftEntry() && g.x() == s.entryX() && g.z() == s.entryZ()) continue;
            boolean isHeld = held != null && held.x() == g.x() && held.z() == g.z();
            double reach = c.radiusDegrees() + aimDegrees * (isHeld ? 2 : 1);
            if (angle > reach) continue;
            // A look inside a constellation as drawn beats a near miss, and among overlapping ones the look nearer a
            // centre (relative to its size) wins, so a small far constellation drawn over a wide near one can be picked.
            // The held lock wins near-misses outright and close calls inside by a small margin, so it never flickers.
            double fit = angle <= c.radiusDegrees() ? angle / Math.max(1e-6, c.radiusDegrees()) - 2 - (isHeld ? 0.1 : 0)
                    : angle / reach - (isHeld ? 0.5 : 0);
            if (fit < bestFit) {
                bestFit = fit;
                best = g;
            }
        }
        return best;
    }

    /** One tick. Pitch beyond {@code steerPitch} (looking up at what is above, or down) never steers. */
    public static Step step(State s, float yaw, float pitch, List<LatticeGates.Gate> visible, Params p) {
        return step(s, Math.abs(pitch) > p.steerPitch() ? null : aim(s, yaw, visible, p), visible, p);
    }

    /** One tick toward {@code aimed} (null: none; coasting down). */
    public static Step step(State s, LatticeGates.Gate aimed, List<LatticeGates.Gate> visible, Params p) {
        double dirX = s.dirX(), dirZ = s.dirZ(), speed;
        if (aimed != null) {
            double dx = aimed.x() + 0.5 - s.x(), dz = aimed.z() + 0.5 - s.z(), d = Math.sqrt(dx * dx + dz * dz);
            if (d > 1e-9) {
                dirX = dx / d;
                dirZ = dz / d;
            }
            double top = p.top(d), k = top / p.maxSpeed(); // accelerate in the same time whatever the top speed
            speed = Math.min(top, s.speed() + p.accel() * k);
        } else // losing the gaze drops cruise at once, so a glance away never flings a traveller past their gate
            speed = Math.max(0, Math.min(s.speed(), p.maxSpeed()) - p.decel());
        double nx = s.x() + dirX * speed, nz = s.z() + dirZ * speed;
        boolean left = s.leftEntry() || Math.hypot(nx - s.entryX() - 0.5, nz - s.entryZ() - 0.5) > p.arrive() * 2;
        LatticeGates.Gate arrived = null;
        double bestD = Double.MAX_VALUE;
        for (LatticeGates.Gate g : visible) {
            boolean entry = g.x() == s.entryX() && g.z() == s.entryZ();
            if (entry && !left) continue;
            // At speed a traveller streams past gates they are not looking at; slowed down, any gate takes them.
            if (g != aimed && !g.equals(aimed) && speed > p.maxSpeed() / 4) continue;
            double d = segmentDistance(s.x(), s.z(), nx, nz, g.x() + 0.5, g.z() + 0.5);
            if (d <= p.arrive() && d < bestD) {
                bestD = d;
                arrived = g;
            }
        }
        return new Step(new State(nx, nz, dirX, dirZ, speed, left, s.entryX(), s.entryZ()), arrived, aimed);
    }

    /** Distance from (px, pz) to the segment (ax, az)–(bx, bz). */
    public static double segmentDistance(double ax, double az, double bx, double bz, double px, double pz) {
        double vx = bx - ax, vz = bz - az, len2 = vx * vx + vz * vz;
        double t = len2 < 1e-9 ? 0 : Math.max(0, Math.min(1, ((px - ax) * vx + (pz - az) * vz) / len2));
        double cx = ax + vx * t - px, cz = az + vz * t - pz;
        return Math.sqrt(cx * cx + cz * cz);
    }
}
