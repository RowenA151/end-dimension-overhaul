package io.github.rowena151.endoverhaul.anim.grip;

import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * How a creature that stands upright on its legs stands on the blocks round it, frame by frame (pure). Its body tips a little
 * with the ground under it and sinks so its lowest foot reaches down, and each foot moves from where its clip has it: up onto a
 * slab, down off one, back to the edge when it would stand on air, or it hangs feeling for a hold. On a flat floor all of it is
 * 0. (A crawler goes round edges and up walls instead: {@link Grip}.) Lengths are in blocks at scale 1, on the model (it looks
 * to -z), before its own turn.
 */
public final class Stance {
    /**
     * What a kind is like. {@code front}, {@code back}, {@code side}: how far its body reaches over the ground from its middle;
     * {@code follow}: the share of the ground's slope its body takes (below 0: it leans away, as one on two legs does), up to
     * {@code tilt} degrees; {@code brink}: how deep a drop it still tips toward, deeper ones count as this; {@code step}: how far up or
     * down a foot goes for ground; {@code pull}: how far back a foot comes to an edge; {@code sink}: how low its body goes.
     */
    public record Build(double front, double back, double side, double follow, double tilt, double brink, double step, double pull, double sink) {}

    private final Build build;
    private final Vector3d[] off;
    private final double[] bends;
    private final boolean[] hangs;
    private final Vector3d a = new Vector3d(), b = new Vector3d(), at = new Vector3d(), shift = new Vector3d(), want = new Vector3d();
    private final Quaterniond yaw = new Quaterniond(), tilt = new Quaterniond();
    private final Vector3d origin = new Vector3d();
    private double pitch, roll, sink, lag, rise, need, lastY, contact, scale = 1, dt, time;
    private int pulled;
    private boolean fresh = true;

    public Stance(Build build, int feet, int joints) {
        this.build = build;
        off = new Vector3d[feet];
        for (int i = 0; i < feet; i++) off[i] = new Vector3d();
        hangs = new boolean[feet];
        bends = new double[joints];
    }

    private double ease(double rate) {
        return fresh ? 1 : 1 - Math.exp(-rate * dt);
    }

    /** Tips the body for this frame, {@code dt} seconds after the last. {@code held}: it stands on something. */
    public void body(Surface ground, double x, double y, double z, double facing, double scale, boolean held, double dt) {
        this.dt = Math.min(dt, 0.1);
        time += this.dt;
        this.scale = scale;
        at.set(x, y, z);
        yaw.identity().rotateY(Math.toRadians(180 - facing));
        contact += ((held ? 1 : 0) - contact) * ease(held ? 16 : 10);
        // A step taken in one tick is taken by the body over a few.
        double rose = (y - lastY) / scale;
        rise = fresh || !held || Math.abs(rose) > 0.8 ? 0 : rose;
        lag = (lag - rise) * (1 - ease(14));
        lastY = y;

        double sx = 0, sz = 0, xx = 0, zz = 0;
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                double px = i * build.side(), pz = j < 0 ? -build.front() : j * build.back(), h = under(ground, px, pz, build.step(), build.brink());
                if (Double.isNaN(h)) h = 0;
                else if (h == Double.NEGATIVE_INFINITY) h = -build.brink();
                sx += px * h;
                sz += pz * h;
                xx += px * px;
                zz += pz * pz;
            }
        double most = Math.toRadians(build.tilt());
        pitch += (clamp(-build.follow() * Math.atan(sz / zz), most) - pitch) * ease(8);
        roll += (clamp(build.follow() * Math.atan(sx / xx), most) - roll) * ease(8);
        need = 0;
        want.zero();
        pulled = 0;
    }

    /** The ground's height under a spot of the model over what the creature stands on, as {@link Surface#floor}. */
    private double under(Surface ground, double x, double z, double up, double down) {
        yaw.transform(a.set(x, 0, z)).mul(scale).add(at);
        return (ground.floor(a.x, a.z, at.y + up * scale + 1.0E-4, at.y - down * scale - 1.0E-4) - at.y) / scale;
    }

    /**
     * Finds ground for foot {@code i}: {@code sole} where its clip has it, {@code hip} where its leg hangs from, {@code end} the point its leg carries
     * (its ankle, or the sole again), {@code reach} how long the leg is from the one to the other. Ask {@link #settle} once all feet have been asked.
     */
    public void foot(int i, Surface ground, Vector3d sole, Vector3d hip, Vector3d end, double reach) {
        double h = under(ground, sole.x, sole.z, build.step(), build.step());
        b.zero();
        hangs[i] = false;
        if (Double.isNaN(h)) h = 0;
        if (h != Double.NEGATIVE_INFINITY) b.y = h;
        else {
            yaw.transform(a.set(sole.x, 0, sole.z)).mul(scale).add(at);
            if (ground.ledge(a, at.y + build.step() * scale, at.y - build.step() * scale, 0.07 * scale, build.pull() * scale, b)) {
                yaw.transformInverse(b.sub(a.x, at.y, a.z)).div(scale);
                want.add(b.x, 0, b.z);
                pulled++;
            } else {
                hangs[i] = true;
                double t = time * 3.4 + i * 1.9;
                b.set(0.05 * reach * Math.sin(0.6 * t), 0.1 * reach + 0.07 * reach * Math.sin(t), 0.16 * reach + 0.1 * reach * Math.cos(0.8 * t));
            }
        }
        off[i].y -= rise; // the body went up or down a step, the foot did not
        off[i].lerp(b, ease(hangs[i] ? 7 : 13));
        if (hangs[i]) return;
        // how far down its hip has to come
        double x = end.x + off[i].x - hip.x, z = end.z + off[i].z - hip.z, over = reach * reach - x * x - z * z;
        need = Math.max(need, hip.y - tilted(hip) + lag - (end.y + off[i].y + (over > 0 ? Math.sqrt(over) : 0)));
    }

    /** How much lower a spot is once the body is tipped. */
    private double tilted(Vector3d p) {
        return p.y - tilt.identity().rotateX(pitch).rotateZ(roll).transform(a.set(p)).y;
    }

    /** Sinks and shifts the body after its feet. */
    public void settle() {
        sink += (Math.min(build.sink(), need) - sink) * ease(10);
        if (pulled > 0) want.mul(0.55 / off.length);
        double l = want.length();
        if (l > 0.6 * build.pull()) want.mul(0.6 * build.pull() / l);
        shift.lerp(want, ease(8));
        tilt.identity().rotateX(pitch).rotateZ(roll);
        origin.set(shift).add(0, lag - sink, 0);
        fresh = false;
    }

    /** Whether there is anything to do: false on a flat floor. */
    public boolean uneven() {
        if (contact < 0.004) return false;
        if (Math.abs(pitch) > 1.0E-3 || Math.abs(roll) > 1.0E-3 || Math.abs(sink) > 1.0E-3 || Math.abs(lag) > 1.0E-3 || shift.lengthSquared() > 1.0E-6) return true;
        for (Vector3d o : off) if (o.lengthSquared() > 1.0E-6) return true;
        for (double r : bends) if (Math.abs(r) > 1.0E-3) return true;
        return false;
    }

    /** 0 in the air to 1. */
    public double contact() {
        return contact;
    }

    /** How the model is moved and turned about its own origin. */
    public Vector3d origin() {
        return origin;
    }

    public Quaterniond tilt() {
        return tilt;
    }

    /** How far foot {@code i} goes from where its clip has it. */
    public Vector3d off(int i) {
        return off[i];
    }

    public boolean hangs(int i) {
        return hangs[i];
    }

    /**
     * How far joint {@code i} turns about X so that its part, from {@code hinge} to {@code end} (both as the body now lies), keeps its own height over
     * the ground, {@code high}: down over a brink, up over a slab, no more than {@code limit}.
     */
    public double bend(int i, Surface ground, Vector3d hinge, Vector3d end, double high, double limit) {
        double h = under(ground, end.x, end.z, build.step(), build.brink());
        if (h == Double.NEGATIVE_INFINITY) h = -build.brink();
        double long_ = Math.abs(end.z - hinge.z), a = Double.isNaN(h) || long_ < 1.0E-3 ? 0 : Math.atan((end.y - high - h) / long_);
        a = Math.max(-0.5 * limit, Math.min(limit, a)) * contact;
        if (end.z < hinge.z) a = -a;
        return bends[i] += (a - bends[i]) * ease(8);
    }

    private static double clamp(double v, double most) {
        return Math.max(-most, Math.min(most, v));
    }
}
