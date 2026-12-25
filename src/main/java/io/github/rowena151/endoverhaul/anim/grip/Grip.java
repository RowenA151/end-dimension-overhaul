package io.github.rowena151.endoverhaul.anim.grip;

import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * How one many-legged creature holds on to the blocks round it, frame by frame (pure). Its body leans to whatever is under
 * it, so it rounds an edge instead of snapping from floor to wall, and rides at its own height over it. Where the ground is
 * uneven each foot has a spot of its own: it stays put in the world until the body has moved too far from it, then steps
 * over to the nearest hold, half the feet at a time. On a flat face {@link #rough} is 0 and its clips walk it as they always did.
 */
public final class Grip {
    /** What a kind is like, in blocks at scale 1. {@code height}: its middle over the ground; {@code reach}: how far about it feels for ground;
     * {@code lean}: how far (degrees) its body tips as it stands; on a wall it lies as the wall does;
     * {@code curl}: the share of its bend a part takes that hangs past an edge with no ground in reach, so it goes on down (0: it stays straight). */
    public record Build(double height, double reach, double stride, double lift, double lean, double curl) {
        public Build(double height, double reach, double stride, double lift) {
            this(height, reach, stride, lift, 180, 0);
        }
    }

    /** The creature this frame. {@code held}: it stands or clings; {@code climbing}: to a wall. */
    public record Body(double x, double y, double z, double yaw, double scale, double vx, double vy, double vz, boolean held, boolean climbing) {}

    /** How much a wall beside it counts while it walks past on the ground. */
    private static final double PASSING = 0.4;
    /** The steepest a part that hangs past an edge gets. */
    private static final double DOWN = Math.toRadians(82);

    private static final class Foot {
        final Vector3d at = new Vector3d(), from = new Vector3d(), hold = new Vector3d();
        /** 0..1 through a step, or -1 standing. */
        double step = -1;
        boolean found, set;
    }

    private final Build build;
    private final Foot[] feet;
    private final double[] bends;
    private final Vector3d up = new Vector3d(0, 1, 0), aim = new Vector3d(), mid = new Vector3d();
    private final Vector3d a = new Vector3d(), b = new Vector3d(), c = new Vector3d(), e = new Vector3d();
    private final Vector3d origin = new Vector3d(), move = new Vector3d();
    private final Quaterniond tilt = new Quaterniond(), turn = new Quaterniond();
    private double over, wall, contact, rough, scale = 1, dt, time;
    private boolean fresh = true;

    /** {@code feet}: how many; {@code joints}: how many {@link #bend}s it asks for. */
    public Grip(Build build, int feet, int joints) {
        this.build = build;
        this.feet = new Foot[feet];
        for (int i = 0; i < feet; i++) this.feet[i] = new Foot();
        bends = new double[joints];
    }

    /** Leans and seats the body for this frame, {@code dt} seconds after the last (0: drawn again). */
    public void body(Surface ground, Body in, double dt) {
        this.dt = dt = Math.min(dt, 0.1);
        time += dt;
        scale = in.scale();
        double h = build.height() * scale, r = build.reach() * scale;
        mid.set(in.x(), in.y() + h, in.z());
        move.set(in.vx(), in.vy(), in.vz());
        if (fresh) wall = in.climbing() ? 1 : 0;
        wall += ((in.climbing() ? 1 : 0) - wall) * ease(8);
        // Between a wall's top and the ground on it, nothing holds it for a moment: it still counts as held that close.
        boolean near = ground.nearest(mid, a) && a.distance(mid) < h + 0.5 * scale && move.length() < 6 * scale;
        double hold = in.held() || in.climbing() || near ? 1 : 0;
        contact = fresh ? hold : contact + (hold - contact) * ease(hold > contact ? 16 : 9);

        aim.set(0, 1, 0);
        if (hold > 0) ground.out(mid, r, PASSING + (1 - PASSING) * wall, aim);
        if (aim.y < -0.2) { // never belly to a ceiling
            double side = Math.hypot(aim.x, aim.z);
            if (side < 0.05) aim.set(0, 1, 0);
            else aim.set(aim.x * 0.98 / side, -0.2, aim.z * 0.98 / side);
        }
        double most = Math.toRadians(build.lean()), leant = Math.acos(Math.max(-1, Math.min(1, aim.y)));
        if (!in.climbing() && leant > most) {
            double side = Math.sin(most) / Math.hypot(aim.x, aim.z);
            aim.set(aim.x * side, Math.cos(most), aim.z * side);
        }
        double turning = up.angle(aim);
        if (fresh) up.set(aim);
        else up.lerp(aim, ease(11)).normalize();
        if (!up.isFinite()) up.set(0, 1, 0);

        // How far under its middle the ground is, that way; past an edge, the nearest of it.
        a.set(up).negate();
        double d = ground.ray(mid, a, r * 1.3);
        if (d < 0) d = ground.nearest(mid, a) ? a.sub(mid).negate().dot(up) : h;
        d = Math.max(0.3 * h, Math.min(d, h + (build.lean() < 180 ? 0.3 * h : 0.35 * scale) * (1 - wall) + r * wall));
        d = h + (d - h) * contact;
        over = fresh ? d : over + (d - over) * ease(14);

        origin.set(mid).fma(-over, up);
        tilt.rotationTo(0, 1, 0, up.x, up.y, up.z);
        turn.set(tilt).rotateY(Math.toRadians(180 - in.yaw()));
        if (hold > 0 && turning > Math.toRadians(8)) rough += (1 - rough) * ease(14);
        fresh = false;
    }

    /** For one that turns itself to the face it is on: how it lies there now, instead of {@link #body}. {@code turned}: from its model to the world. */
    public void lie(Vector3d at, Quaterniond turned, double scale, boolean held, double dt) {
        this.dt = dt = Math.min(dt, 0.1);
        this.scale = scale;
        origin.set(at);
        turn.set(turned);
        turn.transform(up.set(0, 1, 0));
        mid.set(at).fma(build.height() * scale, up);
        contact = fresh ? held ? 1 : 0 : contact + ((held ? 1 : 0) - contact) * ease(9);
        wall = 1;
        fresh = false;
    }

    private double ease(double rate) {
        return 1 - Math.exp(-rate * dt);
    }

    /** Where the model's origin goes, in the world. */
    public Vector3d origin() {
        return origin;
    }

    /** How the upright creature is turned to lean with the ground (before its own yaw). */
    public Quaterniond tilt() {
        return tilt;
    }

    /** 0 (on a flat face, or in the air: its clips move its legs) to 1 (its feet find their own holds). */
    public double rough() {
        return rough * contact;
    }

    /** How much it is held, 0 in the air to 1. */
    public double contact() {
        return contact;
    }

    /** The model's turn in the world: its lean and its yaw. */
    public Quaterniond turn() {
        return turn;
    }

    /** From the model (blocks) to the world. */
    public Vector3d toWorld(Vector3d model, Vector3d to) {
        return turn.transform(to.set(model).mul(scale)).add(origin);
    }

    public Vector3d toModel(Vector3d world, Vector3d to) {
        return turn.transformInverse(to.set(world).sub(origin)).div(scale);
    }

    /**
     * Moves every foot for this frame. {@code rest} and {@code hips}: where each foot stands and each hip is, on the model;
     * {@code clip}: where the clip has each foot now (they start from there); {@code group}: 0 or 1, which half steps together.
     */
    public void feet(Surface ground, Vector3d[] rest, Vector3d[] hips, Vector3d[] clip, int[] group, double legLength) {
        double reach = legLength * scale, uneven = 0;
        double speed = move.length(), stride = build.stride() * scale;
        double lasts = Math.max(0.05, Math.min(0.15, 0.45 * stride / Math.max(0.01, speed)));
        boolean[] stepping = new boolean[2];
        for (int i = 0; i < feet.length; i++) if (feet[i].step >= 0) stepping[group[i]] = true;
        for (int i = 0; i < feet.length; i++) {
            Foot f = feet[i];
            toWorld(rest[i], a); // where it would stand on a flat face
            // it reaches ahead by half of what the body moves while it steps and stands
            double lead = Math.min(0.5 * stride, speed * lasts);
            if (speed > 0.05) a.fma(lead / speed, move).fma(-lead / speed * move.dot(up), up);
            toWorld(hips[i], b);
            f.found = hold(ground, a, b, reach, f.hold);
            double off = f.found ? Math.abs(f.hold.distance(a)) : 1;
            uneven = Math.max(uneven, off);
            if (!f.set || f.at.distance(a) > 2.5 * scale || rough < 0.02) {
                toWorld(clip[i], f.at);
                f.step = -1;
                f.set = true;
            }
            if (!f.found) {
                // Nothing to stand on: it hangs, feeling about for a hold.
                f.step = -1;
                double far = 0.18 * reach, t = time * 5 + i * 2.1;
                a.fma(-0.2 * reach + far * Math.sin(t), up).fma(far * Math.sin(0.7 * t + i), turn.transform(c.set(0, 0, 1)));
                f.at.lerp(a, ease(9));
                continue;
            }
            double away = f.at.distance(f.hold), slack = speed > 0.15 ? stride : 0.3 * stride;
            if (f.step < 0 && away > 0.02 * scale && (away > slack && !stepping[1 - group[i]] || away > 1.7 * stride || f.at.distance(b) > reach)) {
                f.step = 0;
                f.from.set(f.at);
                stepping[group[i]] = true;
            }
            if (f.step >= 0) {
                f.step = Math.min(1, f.step + dt / lasts);
                double t = f.step * f.step * (3 - 2 * f.step);
                f.from.lerp(f.hold, t, f.at).fma(Math.sin(Math.PI * f.step) * build.lift() * scale, up);
                if (f.step >= 1) f.step = -1;
            }
        }
        boolean on = uneven > 0.09 * scale;
        rough += ((on ? 1 : 0) - rough) * ease(on ? 14 : 5);
    }

    /** Foot {@code i} on the model, now. */
    public Vector3d foot(int i, Vector3d to) {
        return toModel(feet[i].at, to);
    }

    /** Whether foot {@code i} has ground to stand on (else it hangs). */
    public boolean stands(int i) {
        return feet[i].found;
    }

    /** The hold for a foot that would stand at {@code home}: a wall in its way, the ground under it, or the face round the edge it hangs over. */
    private boolean hold(Surface ground, Vector3d home, Vector3d hip, double reach, Vector3d to) {
        double s = scale * build.height() / 0.35; // these feelers were sized on the big ones
        c.set(home).fma(0.15 * s, up);
        double l = c.distance(hip);
        e.set(c).sub(hip).div(l);
        double t = ground.ray(hip, e, l);
        if (t >= 0) return within(to.set(hip).fma(t, e), hip, reach);
        e.set(up).negate();
        double down = ground.ray(c, e, 1.5 * s);
        if (down >= 0 && down < 0.65 * s) return within(to.set(c).fma(down, e), hip, reach);
        // back under the edge, toward the body
        Vector3d q = to.set(home).fma(-0.35 * s, up);
        e.set(mid).sub(q);
        e.fma(-e.dot(up), up);
        l = e.length();
        if (l > 1.0E-4) {
            t = ground.ray(q, e.div(l), l + 0.2 * s);
            if (t >= 0 && within(q.fma(t, e), hip, reach)) return true;
        }
        if (down >= 0 && within(to.set(c).fma(-down, up), hip, reach)) return true;
        return ground.nearest(c.set(home).fma(-0.2 * s, up), to) && within(to, hip, 0.8 * reach);
    }

    private static boolean within(Vector3d p, Vector3d hip, double reach) {
        return p.distance(hip) <= 0.99 * reach;
    }

    /**
     * How far (radians, nose down) joint {@code i} bends to follow the ground at {@code at} (on the model, over its part of
     * the body): the part's own slope against the body's, less {@code before}, what the joints before it already took.
     */
    public double bend(int i, Surface ground, Vector3d at, double about, double before, double limit) {
        double want = 0;
        toWorld(at, a);
        if (contact > 0.05 && ground.out(a, about * scale, PASSING + (1 - PASSING) * wall, b)) {
            turn.transform(c.set(0, 0, -1)); // the way it faces
            want = Math.atan2(b.dot(c), b.dot(up)) - before;
        } else if (contact > 0.05 && build.curl() > 0) {
            // on down, but never back under the edge
            double front = at.z < 0 ? 1 : -1, now = front * Math.asin(Math.max(-1, Math.min(1, -turn.transform(c.set(0, 0, -1)).y))) * (1 - wall);
            want = front * Math.max(0, Math.min(build.curl() * limit, DOWN - now - front * before));
        }
        want = Math.max(-limit, Math.min(limit, want)) * contact;
        return bends[i] += (want - bends[i]) * ease(10);
    }
}
