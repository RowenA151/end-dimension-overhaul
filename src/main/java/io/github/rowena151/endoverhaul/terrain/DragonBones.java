package io.github.rowena151.endoverhaul.terrain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * The skeleton of one {@link Dragonfall}, worked out whole from the fall's own seed and then only read: each chunk sets its own
 * blocks. A skull with its jaw dropped (its brain case a small room), a neck, a rib cage to walk through, a hip, a tail that ends over the
 * edge, one wing spread with its fingers out across the cracks and one broken under the body.
 *
 * <p>Immutable once built, so any thread may read it. No Minecraft types.
 */
public final class DragonBones {
    /** The most any bone (the tail) lies past the reach of its fall, blocks. */
    public static final int OVERHANG = 6;

    /** What a block of it is: nothing, or bone lying along x, y or z ({@link #MARROW} added where its marrow shows, {@link #BREATH} where it breathes). */
    public static final byte NONE = 0, X = 1, Y = 2, Z = 3, MARROW = 4, BREATH = 8;
    /** Inside {@link #head} only: a hole through whatever is there. */
    private static final byte CUT = -1;
    /** Lowest and highest y a bone may have. */
    public static final int BOTTOM = -60, TOP = -9;
    private static final int H = TOP - BOTTOM + 1;

    /** One of its Breath Bones: open air over it. */
    public record Lung(int x, int y, int z) {}

    /** A block with marrow in it, and when the breath reaches it: 0 at the tail's tip to 1 at the skull. */
    public record Marrow(int x, int y, int z, float when) {}

    private final Map<Long, byte[]> chunks = new HashMap<>();
    private final Map<Long, List<Marrow>> marrow = new HashMap<>();
    private final Dragonfall.Site site;
    private final double base;
    private int blocks;
    private List<Marrow> all = List.of();
    private List<Lung> lungs = List.of();
    /** The middle of the brain case's floor, where the urns stand; the skull's mouth, and the way it points. */
    private int[] room;
    private double mouthX, mouthY, mouthZ, headX, headZ;

    private DragonBones(Dragonfall.Site site, double base) {
        this.site = site;
        this.base = base;
    }

    public static DragonBones of(Dragonfall.Site site, Dragonfall.Settings s, double marrowShare) {
        DragonBones b = new DragonBones(site, s.top());
        b.build();
        b.turn();
        b.findLungs();
        b.marrow(marrowShare);
        return b;
    }

    // ---- reading ----

    public byte at(int x, int y, int z) {
        if (y < BOTTOM || y > TOP) return NONE;
        byte[] c = chunks.get(key(x >> 4, z >> 4));
        return c == null ? NONE : c[((y - BOTTOM) << 8) | ((x & 15) << 4) | (z & 15)];
    }

    /** Whether any bone lies in chunk (cx, cz). */
    public boolean in(int cx, int cz) {
        return chunks.containsKey(key(cx, cz));
    }

    /** The marrow of chunk (cx, cz), in the order the breath reaches it. */
    public List<Marrow> marrowIn(int cx, int cz) {
        return marrow.getOrDefault(key(cx, cz), List.of());
    }

    /** All of its marrow, in the order the breath reaches it. */
    public List<Marrow> allMarrow() {
        return all;
    }

    /** The bones its breath comes from: down the breastbone between the ribs, then in the throat. */
    public List<Lung> lungs() {
        return lungs;
    }

    private static final java.util.Comparator<Marrow> ORDER = java.util.Comparator.comparingDouble(Marrow::when).thenComparingInt(Marrow::x)
            .thenComparingInt(Marrow::y).thenComparingInt(Marrow::z);

    public Dragonfall.Site site() {
        return site;
    }

    public int blocks() {
        return blocks;
    }

    /** The middle of the brain case's floor (the air over it): {x, y, z}. */
    public int[] room() {
        return room.clone();
    }

    /**
     * Up to {@code n} places on the brain case's floor for the urns, the middle first and then the ones farthest from the way
     * in, so whoever walks up the tongue bone still finds room to stand: {x, y, z} each, in air on bone.
     */
    public List<int[]> urns(int n) {
        List<int[]> out = new ArrayList<>();
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                double ahead = dx * headX + dz * headZ;
                if (dx * dx + dz * dz > 10 || ahead > 0.6 || dx == 0 && dz == 0) continue;
                for (int y = room[1] + 1; y >= room[1] - 1; y--)
                    if (at(room[0] + dx, y, room[2] + dz) == NONE && at(room[0] + dx, y + 1, room[2] + dz) == NONE && at(room[0] + dx, y - 1, room[2] + dz) != NONE) {
                        out.add(new int[] {room[0] + dx, y, room[2] + dz});
                        break;
                    }
            }
        // close round the middle one, and as far back as that allows
        out.sort(java.util.Comparator.comparingDouble(q -> {
            double dx = q[0] - room[0], dz = q[2] - room[2];
            return Math.hypot(dx, dz) + 0.6 * (dx * headX + dz * headZ) + 0.01 * dx + 0.001 * dz;
        }));
        out.addFirst(room.clone());
        return List.copyOf(out.subList(0, Math.min(n, out.size())));
    }

    /** Between its jaws: {x, y, z}. */
    public double[] mouth() {
        return new double[] {mouthX, mouthY, mouthZ};
    }

    /** The way the skull faces, a unit vector: {x, z}. */
    public double[] facing() {
        return new double[] {headX, headZ};
    }

    private static long key(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
    }

    // ---- building ----

    private void set(int x, int y, int z, byte what) {
        if (y < BOTTOM || y > TOP) return;
        byte[] c = chunks.computeIfAbsent(key(x >> 4, z >> 4), k -> new byte[H << 8]);
        int i = ((y - BOTTOM) << 8) | ((x & 15) << 4) | (z & 15);
        if (c[i] == NONE && what != NONE) blocks++;
        if (c[i] != NONE && what == NONE) blocks--;
        c[i] = what;
    }

    /** A bone from one point of the fall's frame (u, v at scale 1, blocks over the ground) to another, {@code r0} thick at one end and {@code r1} at the other. */
    private void bone(double u0, double v0, double y0, double u1, double v1, double y1, double r0, double r1) {
        double k = site.scale();
        capsule(site.wx(u0 * k, v0 * k), base + y0 * k, site.wz(u0 * k, v0 * k), site.wx(u1 * k, v1 * k), base + y1 * k, site.wz(u1 * k, v1 * k), r0 * k, r1 * k);
    }

    private void capsule(double ax, double ay, double az, double bx, double by, double bz, double r0, double r1) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, l2 = dx * dx + dy * dy + dz * dz, r = Math.max(r0, r1);
        byte axis = Math.abs(dy) >= Math.abs(dx) && Math.abs(dy) >= Math.abs(dz) ? Y : Math.abs(dx) >= Math.abs(dz) ? X : Z;
        for (int x = (int) Math.floor(Math.min(ax, bx) - r); x <= Math.max(ax, bx) + r; x++)
            for (int z = (int) Math.floor(Math.min(az, bz) - r); z <= Math.max(az, bz) + r; z++)
                for (int y = (int) Math.floor(Math.min(ay, by) - r); y <= Math.max(ay, by) + r; y++) {
                    double px = x + 0.5 - ax, py = y + 0.5 - ay, pz = z + 0.5 - az;
                    double t = l2 < 1e-9 ? 0 : Math.max(0, Math.min(1, (px * dx + py * dy + pz * dz) / l2));
                    double qx = px - t * dx, qy = py - t * dy, qz = pz - t * dz, rr = r0 + (r1 - r0) * t;
                    if (qx * qx + qy * qy + qz * qz <= rr * rr) set(x, y, z, axis);
                }
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** One vertebra at (u, v, y): a body, a disc's gap before the next, a spike {@code spike} up leaning to the tail, two side wings. */
    private void vertebra(double u, double v, double y, double du, double dv, double r, double spike, double wing) {
        bone(u - du * 0.9, v - dv * 0.9, y, u + du * 0.9, v + dv * 0.9, y, r, r);
        if (spike > 0) bone(u, v, y + r * 0.6, u - du * 1.4, v - dv * 1.4, y + r + spike, r * 0.55, 0.5);
        if (wing > 0) {
            bone(u, v, y, u - dv * wing, v + du * wing, y - 0.4, r * 0.5, 0.5);
            bone(u, v, y, u + dv * wing, v - du * wing, y - 0.4, r * 0.5, 0.5);
        }
    }

    private void build() {
        SplittableRandom r = new SplittableRandom(site.seed());
        double floor = -3, hip = 9.5, back = 19; // over the ground: the trough's floor, the hip's height, the rib cage's
        // the back: from the hip up over the ribs and down to the shoulders
        int ribs = 9;
        double first = -12, step = 5.5;
        for (double u = -20; u <= 36; u += 3.4) {
            double t = (u + 20) / 56, y = spine(t, hip, back);
            vertebra(u, 0.8 * Math.sin(u * 0.13), y, 1.1, 0, 1.95, 2.2 + 3.2 * Math.sin(Math.PI * Math.min(1, t * 1.1)), 2.6);
        }
        bone(-20, 0, hip, 8, 0, spine(0.5, hip, back), 1.1, 1.1);
        bone(8, 0, spine(0.5, hip, back), 36, 0, spine(1, hip, back), 1.1, 1.1);
        for (int i = 0; i < ribs; i++) {
            double u = first + i * step, t = (u + 20) / 56, y0 = spine(t, hip, back), k = 0.72 + 0.42 * Math.sin(Math.PI * (i + 0.8) / (ribs + 0.6));
            for (int side = -1; side <= 1; side += 2) {
                double end = r.nextDouble() < 0.24 ? 50 + r.nextDouble() * 35 : 150; // some are broken short
                double w = 14 * k, h = (y0 - floor) / 1.87, lean = 5 + 3 * r.nextDouble();
                double pu = u, pv = 0, py = y0;
                for (int d = 1; d <= 15; d++) {
                    double a = Math.toRadians(end * d / 15.0), f = d / 15.0 * end / 150;
                    double nu = u - lean * f * f, nv = side * w * Math.sin(a), ny = y0 - h * (1 - Math.cos(a));
                    bone(pu, pv, py, nu, nv, ny, lerp(1.45, 0.95, f), lerp(1.45, 0.95, f));
                    pu = nu;
                    pv = nv;
                    py = ny;
                }
                if (end < 140) // the rest of it lies where it fell
                    bone(u - 3 + r.nextDouble() * 6, side * (w + 1), floor + 2.6, u + 4 - r.nextDouble() * 12, side * (w + 10 + r.nextDouble() * 3), floor + 6, 1.05, 0.8);
            }
        }
        // the breastbone, half sunk in the ground
        bone(-4, 0, floor + 0.2, 28, 0, floor + 1.1, 1.3, 1.8);
        // the hip: two blades and the legs folded under
        for (int side = -1; side <= 1; side += 2) {
            bone(-16, 0, hip, -23, side * 7, hip + 3, 1.6, 2.1);
            bone(-23, side * 7, hip + 3, -29, side * 7.5, hip - 1, 2.1, 1.1);
            bone(-21, side * 6.5, hip, -10, side * 15, 6.5, 1.8, 1.5);
            bone(-10, side * 15, 6.5, -25, side * 20, 2.6, 1.4, 1.1);
            for (int toe = -1; toe <= 1; toe++) bone(-25, side * 20, 2.6, -17 + toe, side * (22.5 + toe * 3.5), 2.6, 0.95, 0.6);
            // the forelegs, thrown forward
            bone(27, side * 6, 6, 36, side * 14, 5.4, 1.5, 1.2);
            bone(36, side * 14, 5.4, 46, side * 11, 2.2, 1.2, 1.0);
            for (int toe = -1; toe <= 1; toe++) bone(46, side * 11, 2.2, 52, side * 11 + toe * 3.4, 1.4, 0.85, 0.55);
        }
        // the tail: down to the ground, winding, and over the edge
        double pu = -20, pv = 0, py = hip, phase = r.nextDouble() * 0.6;
        int n = 24;
        for (int i = 1; i <= n; i++) {
            double t = i / (double) n, u = -20 - 72 * t, v = 9 * Math.sin(t * 5.2 + phase) * Math.min(1, t * 2.2) - 9 * Math.sin(phase) * Math.min(1, t * 2.2) * (1 - t);
            double y = t < 0.3 ? lerp(hip, 2.4, Dragonfall.ease(t / 0.3)) : t < 0.8 ? lerp(2.4, 1.6, (t - 0.3) / 0.5) : 1.6 - 12 * Math.pow((t - 0.8) / 0.2, 2);
            double du = u - pu, dv = v - pv, l = Math.max(0.01, Math.hypot(du, dv));
            vertebra(u, v, y, -du / l * 0.9, -dv / l * 0.9, lerp(1.9, 0.75, t), t > 0.85 ? 0 : 2.6 * (1 - t), t > 0.7 ? 0 : 2.3 * (1 - t));
            bone(pu, pv, py, u, v, y, lerp(1.0, 0.5, t), lerp(1.0, 0.5, t));
            pu = u;
            pv = v;
            py = y;
        }
        // the whole wing: arm, forearm, and fingers fanned out over the broken ground
        double sh = spine(0.82, hip, back) - 2;
        bone(26, 2, sh, 12, 24, 13, 2.0, 1.6);
        bone(12, 24, 13, 33, 41, 8, 1.6, 1.3);
        bone(33, 41, 8, 37, 45, 9.5, 1.5, 0.5); // the thumb's claw
        double[][] tips = {{62, 40}, {49, 56}, {20, 62}, {-9, 55}, {-24, 41}};
        for (double[] tip : tips) {
            double mu = lerp(33, tip[0], 0.5), mv = lerp(41, tip[1], 0.5) + 1.5, my = 6.4 + 1.5 * r.nextDouble(), ty = 0.6 + r.nextDouble() * 1.4;
            bone(33, 41, 8, mu, mv, my, 1.2, 1.15);
            bone(mu, mv, my, tip[0], tip[1], ty, 1.25, 0.9);
        }
        // the other: broken, its arm down at the ribs and what is left of it flung aside
        bone(26, -2, sh, 17, -19, 6, 2.0, 1.5);
        bone(24, -23, 5, 43, -34, 3, 1.5, 1.2);
        bone(41, -31, 3.4, 58, -47, 2, 1.15, 0.8);
        bone(38, -37, 3.2, 28, -53, 2, 1.15, 0.8);
        bone(4, -31, 4, -14, -44, 2.4, 1.1, 0.8);
        // the neck: from the shoulders down in one long bend
        double yaw = (r.nextDouble() < 0.5 ? -1 : 1) * Math.toRadians(8 + 14 * r.nextDouble()), hu = 61, hv = Math.sin(yaw) * 16;
        pu = 36;
        pv = 0;
        py = spine(1, hip, back);
        for (int i = 1; i <= 8; i++) {
            double t = i / 8.0, u = lerp(36, hu, t), v = hv * Dragonfall.ease(t) - Math.signum(yaw) * 5 * Math.sin(Math.PI * t), y = lerp(spine(1, hip, back), 9.2, Dragonfall.ease(t)) - 2.5 * Math.sin(Math.PI * t);
            double du = u - pu, dv = v - pv, l = Math.max(0.01, Math.hypot(du, dv));
            vertebra(u, v, y, du / l, dv / l, lerp(1.95, 1.7, t), 2.6 * (1 - 0.5 * t), 2.1);
            bone(pu, pv, py, u, v, y, 1.05, 1.05);
            pu = u;
            pv = v;
            py = y;
        }
        skull(hu, hv, yaw);
    }

    /** Height of the back over the ground, from the hip (0) to the shoulders (1). */
    private static double spine(double t, double hip, double back) {
        return hip + (back - hip) * Math.sin(Math.PI * Math.min(0.5, t * 0.85)) - 3.5 * Math.max(0, t - 0.6) / 0.4;
    }

    /** The skull, its neck joint at (hu, hv), turned {@code yaw} from the body's line: {@code a} forward, {@code b} aside, {@code c} up from the jaw's hinge. */
    private void skull(double hu, double hv, double yaw) {
        double k = headScale(), cos = Math.cos(yaw), sin = Math.sin(yaw), up = 4.6;
        int reach = (int) Math.ceil(27 * k);
        double n = site.scale(), ox = site.wx(hu * n, hv * n), oz = site.wz(hu * n, hv * n), oy = base + up * k;
        double fx = site.wx((hu + cos) * n, (hv + sin) * n) - ox, fz = site.wz((hu + cos) * n, (hv + sin) * n) - oz, fl = Math.hypot(fx, fz);
        headX = fx / fl;
        headZ = fz / fl;
        byte along = Math.abs(headX) >= Math.abs(headZ) ? X : Z;
        for (int x = (int) Math.floor(ox) - reach; x <= ox + reach; x++)
            for (int z = (int) Math.floor(oz) - reach; z <= oz + reach; z++) {
                double px = x + 0.5 - ox, pz = z + 0.5 - oz, a = (px * headX + pz * headZ) / k, b = Math.abs((pz * headX - px * headZ) / k);
                if (a < -1 || a > 26 || b > 9) continue;
                for (int y = (int) Math.floor(oy - 7 * k); y <= oy + 13 * k; y++) {
                    double c = (y + 0.5 - oy) / k;
                    byte what = head(a, b, c);
                    if (what == NONE) continue;
                    set(x, y, z, what == CUT ? NONE : what == X ? along : what);
                }
            }
        for (int side = -1; side <= 1; side += 2) {
            // horns, back over the neck
            horn(ox, oy, oz, 2, side * 4, 9.5, -7, side * 7.4, 14.2, 1.6, 1.25);
            horn(ox, oy, oz, -7, side * 7.4, 14.2, -15, side * 7.4, 15.4, 1.25, 0.9);
            horn(ox, oy, oz, -15, side * 7.4, 15.4, -21, side * 5.6, 14, 0.9, 0.45);
            horn(ox, oy, oz, 1, side * 6, 4.5, -6, side * 9.6, 4.6, 1.15, 0.5);
        }
        // the brain case's floor
        int rx = (int) Math.floor(ox + headX * 4.2 * k), rz = (int) Math.floor(oz + headZ * 4.2 * k), ry = (int) Math.floor(oy + 5.5 * k);
        while (ry > oy - 2 && at(rx, ry - 1, rz) == NONE) ry--;
        room = new int[] {rx, ry, rz};
        mouthX = ox + headX * 15 * k;
        mouthY = oy + 1.2 * k;
        mouthZ = oz + headZ * 15 * k;
    }

    private double headScale() {
        return site.scale() * 1.15;
    }

    private void horn(double ox, double oy, double oz, double a0, double b0, double c0, double a1, double b1, double c1, double r0, double r1) {
        double k = headScale();
        capsule(ox + (headX * a0 - headZ * b0) * k, oy + c0 * k, oz + (headZ * a0 + headX * b0) * k, ox + (headX * a1 - headZ * b1) * k, oy + c1 * k,
                oz + (headZ * a1 + headX * b1) * k, r0 * k, r1 * k);
    }

    private static double ball(double a, double b, double c, double ra, double rb, double rc) {
        return Math.sqrt(a * a / (ra * ra) + b * b / (rb * rb) + c * c / (rc * rc));
    }

    /** What the skull is at (a, b, c), b from its middle line: X along it, Y upright, CUT to cut whatever is there, NONE outside. */
    private static byte head(double a, double b, double c) {
        // teeth: down from the snout, up from the jaw
        for (int i = 0; i < 6; i++) {
            double ta = 10.2 + i * 2.3, tb = lerp(4.7, 1.9, (ta - 8) / 14), long_ = i == 4 ? 3.8 : 2.4;
            double w = 0.78 * (1 - (3.6 - c) / (long_ + 0.6));
            if (c < 3.8 && c > 3.6 - long_ && Math.abs(a - ta) < w && Math.abs(b - tb) < Math.max(0.45, w)) return Y;
            double jc = jaw(ta) + 0.8, jw = 0.7 * (1 - (c - jc) / 2.4);
            if (i > 0 && c > jc && c < jc + 1.9 && Math.abs(a - ta - 1.1) < jw && Math.abs(b - tb + 0.5) < Math.max(0.45, jw)) return Y;
        }
        // the chin has sprung open along its seam, wide enough to walk through onto the tongue bone
        double tongue = 4.4 - 0.78 * Math.abs(a - 8.2); // over the palate's edge, and down again into the brain case's hollow
        if (a > 18 && a < 24 && b < 1.5 && c >= tongue && c < 2) return CUT;
        // the dropped jaw: two bars that all but meet at the chin
        if (a > 1 && a < 23.5) {
            double jb = lerp(5.4, 1.7, Math.max(0, (a - 3) / 20)), jc = jaw(a);
            boolean chin = a > 20.5 && b < jb + 0.9 && Math.abs(c - jc) < 1.1;
            if (chin || Math.abs(b - jb) < 1.05 && Math.abs(c - jc) < 1.25 + 0.5 * Math.max(0, 1 - Math.abs(a - 5) / 4)) return X;
        }
        // the tongue bone: from the ground between the jaws up into the gap in the palate, the way in
        if (a > 5 && a < 21 && b < 1.5 && c < tongue && c > tongue - 1.25) return X;
        if (a > 6 && a < 13.5 && b < 1.6 && c >= tongue && c < 6.3) return CUT;
        // hinge posts, and the cheekbones that run forward from them under the eyes
        if (Math.abs(a - 2.2) < 1.3 && Math.abs(b - 5.4) < 1.2 && c > -0.6 && c < 5) return Y;
        if (a > 1.5 && a < 14 && Math.abs(b - lerp(6.3, 4.6, (a - 1.5) / 12.5)) < 0.85 && Math.abs(c - 4.3) < 0.9) return X;
        // the brows: a heavy ridge over each eye that ends in a point behind it
        if (a > 1.5 && a < 13 && ball(a - 8, b - 5.1, c - lerp(11.4, 9.6, (a - 1.5) / 11.5), 6.4, 1.5, 1.2) <= 1) return X;
        double t = Math.max(0, Math.min(1, (a - 7) / 17));
        // the snout runs down from the brow, dips, and lifts again over the nostrils
        double half = lerp(5.0, 2.3, Math.pow(t, 0.8)) + 0.7 * Math.exp(-Math.pow((a - 21.5) / 1.7, 2)), roof = lerp(10.6, 5.9, Math.pow(t, 0.62)) + 1.5 * Math.exp(-Math.pow((a - 21.8) / 1.9, 2));
        double side = Math.min(1, b / half), nose = Math.max(0, a - 22.3); // it rounds off to the tip
        boolean brain = ball(a - 5, b, c - 6.4, 6.4, 6.3, 5.2) <= 1;
        boolean snout = a >= 6 && a <= 24.4 && c >= 3.2 && c <= roof - (roof - 4.6) * 0.62 * Math.pow(side, 2.4) - 0.9 * nose * nose && c >= 3.2 + 0.35 * nose * nose && b <= half - 0.55 * nose * nose;
        boolean crest = b < 0.7 && a > 2 && a < 19 && c > 8 && c < roof + 1.0 && a >= 6; // a keel down the middle of it
        if (!brain && !snout && !crest) return NONE;
        // a leaf of bone between the eyes, wet with marrow: when the breath gets there both of them glow
        if (b < 0.75 && a > 8 && a < 9.9 && c > 6 && c < 8.3) return Y | MARROW;
        // holes: the eye, the window before it, the nostril, the rooms inside, the gap in the palate that leads up into them
        if (ball(a - 8.8, b - 5.4, c - 7.1, 3.3, 3.8, 2.3) <= 1) return CUT;
        if (ball(a - 14.8, b - 3.9, c - 5.9, 2.3, 2.4, 1.25) <= 1) return CUT;
        if (ball(a - 22.4, b - 1.9, c - 5.7, 1.9, 1.0, 1.0) <= 1) return CUT;
        if (ball(a - 4.6, b, c - 6.2, 4.9, 4.7, 3.7) <= 1) return CUT;
        if (a > 7 && a < 19.5 && b < half - 1.5 && c > 4.4 && c < roof - 1.9 - 1.4 * side) return CUT;
        if (a > 7.5 && a < 13 && b < 2.6 && c < 4.6) return CUT;
        return X;
    }

    private static double jaw(double a) {
        return 0.4 - 3.4 * Math.max(0, a - 3) / 20;
    }

    /** Turns each block whose cut end would show to lie another way, if that hides it: bones look long, not sawn up. */
    private void turn() {
        for (Map.Entry<Long, byte[]> e : chunks.entrySet()) {
            int x0 = (int) (e.getKey() >> 32) << 4, z0 = (int) e.getKey().longValue() << 4;
            byte[] c = e.getValue();
            for (int i = 0; i < c.length; i++) {
                if (c[i] == NONE) continue;
                int y = (i >> 8) + BOTTOM, x = x0 + (i >> 4 & 15), z = z0 + (i & 15), was = c[i] & 3, flags = c[i] & ~3;
                int[] shown = {0, open(x - 1, y, z) + open(x + 1, y, z), open(x, y - 1, z) + open(x, y + 1, z), open(x, y, z - 1) + open(x, y, z + 1)};
                int to = was;
                for (int axis = X; axis <= Z; axis++) if (shown[axis] < shown[to]) to = axis;
                c[i] = (byte) (to | flags);
            }
        }
    }

    private int open(int x, int y, int z) {
        return at(x, y, z) == NONE ? 1 : 0;
    }

    /** The Breath Bones: a row along the breastbone under the ribs, and two on the tongue bone between the jaws. Each lies open to the air above it. */
    private void findLungs() {
        List<Lung> found = new ArrayList<>();
        double k = site.scale();
        for (double u = 1; u <= 25; u += 8) lung(found, site.wx(u * k, 0), base + 5 * k, site.wz(u * k, 0));
        double h = headScale();
        for (int i = 0; i < 2; i++) lung(found, mouthX + headX * (3 * i - 1) * h, mouthY, mouthZ + headZ * (3 * i - 1) * h);
        lungs = List.copyOf(found);
    }

    /** The first bone down from (x, y, z) with room over it for someone to stand there. */
    private void lung(List<Lung> found, double x, double y, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z), from = (int) Math.floor(y);
        if (at(bx, from, bz) != NONE) return;
        for (int by = from - 1; by > from - 12 && by >= BOTTOM; by--) {
            byte what = at(bx, by, bz);
            if (what == NONE) continue;
            if (at(bx, by + 2, bz) != NONE) return;
            set(bx, by, bz, (byte) (what & 3 | BREATH));
            found.add(new Lung(bx, by, bz));
            return;
        }
    }

    /** Marrow shows in streaks along the bones' open faces, never on the wing's thin fingers' tips. */
    private void marrow(double share) {
        MossPatches streaks = new MossPatches(site.seed() ^ 0x3A440, share, 5);
        List<Marrow> found = new ArrayList<>();
        for (Map.Entry<Long, byte[]> e : chunks.entrySet()) {
            int x0 = (int) (e.getKey() >> 32) << 4, z0 = (int) e.getKey().longValue() << 4;
            byte[] c = e.getValue();
            for (int i = 0; i < c.length; i++) {
                if (c[i] == NONE || (c[i] & BREATH) != 0) continue;
                int y = (i >> 8) + BOTTOM, x = x0 + (i >> 4 & 15), z = z0 + (i & 15);
                if ((c[i] & MARROW) == 0 && !streaks.mossed(x + y, z - y, 0)) continue;
                if (at(x + 1, y, z) != NONE && at(x - 1, y, z) != NONE && at(x, y, z + 1) != NONE && at(x, y, z - 1) != NONE && at(x, y + 1, z) != NONE && at(x, y - 1, z) != NONE) continue;
                found.add(new Marrow(x, y, z, (float) site.u(x + 0.5, z + 0.5)));
            }
        }
        // from how far along the spine each lies to when the breath gets there
        float tail = Float.MAX_VALUE, skull = -Float.MAX_VALUE;
        for (Marrow m : found) {
            tail = Math.min(tail, m.when());
            skull = Math.max(skull, m.when());
        }
        float from = tail, length = Math.max(1, skull - tail);
        found.replaceAll(m -> new Marrow(m.x(), m.y(), m.z(), (m.when() - from) / length));
        for (Marrow m : found) {
            chunks.get(key(m.x() >> 4, m.z() >> 4))[((m.y() - BOTTOM) << 8) | ((m.x() & 15) << 4) | (m.z() & 15)] |= MARROW;
            marrow.computeIfAbsent(key(m.x() >> 4, m.z() >> 4), k -> new ArrayList<>()).add(m);
        }
        marrow.values().forEach(l -> l.sort(ORDER));
        found.sort(ORDER);
        all = List.copyOf(found);
    }
}
