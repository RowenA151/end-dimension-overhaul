package io.github.rowena151.endoverhaul.terrain;

import java.util.SplittableRandom;

/**
 * The Bone Shoals' land as pure shape maths (docs/21): where a dragon fell through the deep layer and what it broke. In each
 * {@code cell} grid cell one may lie. Its ground is one great shoal shattered into tilted plates with cracks open to the void
 * between them, sunk into a trough where the body struck and heaved up on either side; the skeleton ({@link DragonBones}) lies
 * across the cracks and bridges them.
 *
 * <p>A fall's own frame: {@code u} along the body (the skull at the high end), {@code v} across it. Its reach is a capsule round
 * the body's middle line. Pure and thread safe: no Minecraft types, no level.
 */
public final class Dragonfall {
    /**
     * @param cell      grid that may hold one fall a cell, blocks
     * @param chance    chance a cell holds one
     * @param tries     spots tried in a cell for one with open void enough
     * @param scaleMin  smallest dragon, 1 = 165 blocks from horn to tail
     * @param scaleMax  greatest
     * @param half      half the length of the reach's middle line, blocks at scale 1
     * @param reach     how far the ground reaches from that line, blocks at scale 1
     * @param top       height of the ground, y
     * @param topVary   how far one plate stands over or under it, blocks
     * @param plate     size of a plate, blocks
     * @param crack     widest crack between two plates, blocks
     * @param tilt      steepest a plate leans, blocks up a block across
     * @param trough    how deep the body struck into the ground, blocks
     * @param heave     how high the ground is thrown up beside it, blocks
     * @param thickMin  thinnest plate, blocks
     * @param thickMax  thickest
     * @param keel      deepest a plate's underside hangs below that, blocks
     * @param gone      share of the plates at the edge that fell away (none by the body)
     * @param bottomMin no rock hangs below this y
     */
    public record Settings(boolean enabled, int cell, double chance, int tries, double scaleMin, double scaleMax, double half, double reach, double top, double topVary,
            double plate, double crack, double tilt, double trough, double heave, double thickMin, double thickMax, double keel, double gone, double bottomMin) {
        public static final Settings DEFAULT = new Settings(true, 640, 0.9, 48, 0.95, 1.15, 38, 58, -40, 2.5, 19, 6, 0.2, 5, 7, 4, 8, 11, 0.55, -52);
    }

    /** What a fall needs of the world: pure functions of the seed and place. */
    public interface Probe {
        /** Whether (x, z) is open from the sea to the sky, with nothing else of the deep layer's to stand there. */
        boolean open(int x, int z);
    }

    /** One fall: its middle, the way the skull points (a unit vector), its size, which side the whole wing lies on (1 or -1), its own seed. */
    public record Site(double x, double z, double dx, double dz, double scale, int side, long seed, double half, double reach) {
        public double u(double px, double pz) {
            return (px - x) * dx + (pz - z) * dz;
        }

        public double v(double px, double pz) {
            return ((pz - z) * dx - (px - x) * dz) * side;
        }

        /** World x of the frame's (u, v). */
        public double wx(double u, double v) {
            return x + u * dx - v * side * dz;
        }

        public double wz(double u, double v) {
            return z + u * dz + v * side * dx;
        }

        /** Blocks from (px, pz) to the edge of the fall's reach; negative inside. */
        public double outside(double px, double pz) {
            double u = u(px, pz), v = v(px, pz);
            double o = Math.max(0, Math.abs(u) - half);
            return Math.sqrt(o * o + v * v) - reach;
        }
    }

    /** One column of the ground: rock from {@code lo} to {@code hi} ({@code hi} below {@code lo}: none). */
    public static final class Column {
        public double lo, hi;

        public boolean rock() {
            return hi > lo;
        }

        public void clear() {
            lo = 1;
            hi = 0;
        }
    }

    private static final long SALT = 0x0DE4DB0E5F411L;

    private final long seed;
    private final Settings s;
    private final Probe probe;
    private final Simplex coast, roll, under;
    private final CellCache<Site> sites = new CellCache<>(16384, this::make);

    public Dragonfall(long seed, Settings s, Probe probe) {
        this.seed = seed;
        this.s = s;
        this.probe = probe;
        coast = new Simplex(seed ^ 0x51DE0FBE11L);
        roll = new Simplex(seed ^ 0x2C0A57A1BL);
        under = new Simplex(seed ^ 0x7E15CADE5L);
    }

    public Settings settings() {
        return s;
    }

    /** The highest y any of the ground reaches. */
    public double ceiling() {
        return s.top() + s.topVary() + s.heave() + 8;
    }

    static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    /** The farthest a fall's reach goes from its middle. */
    private double far() {
        return (s.half() + s.reach()) * Math.max(s.scaleMin(), s.scaleMax());
    }

    /** The fall of grid cell (cx, cz), or null. */
    public Site site(int cx, int cz) {
        return s.enabled() ? sites.get(cx, cz) : null;
    }

    private Site make(int cx, int cz) {
        SplittableRandom r = new SplittableRandom(mix(seed ^ SALT ^ mix(((long) cx << 32) ^ (cz & 0xFFFFFFFFL))));
        if (r.nextDouble() >= s.chance()) return null;
        double scale = s.scaleMin() + r.nextDouble() * Math.max(0, s.scaleMax() - s.scaleMin());
        // the whole of it stays in its own cell, so a place has one fall at most
        double edge = Math.min(s.cell() / 2.0, far() + 1);
        for (int t = 0; t < s.tries(); t++) {
            double x = cx * (double) s.cell() + edge + r.nextDouble() * (s.cell() - 2 * edge), z = cz * (double) s.cell() + edge + r.nextDouble() * (s.cell() - 2 * edge);
            double a = r.nextDouble() * Math.PI * 2;
            Site site = new Site(x, z, Math.cos(a), Math.sin(a), scale, r.nextBoolean() ? 1 : -1, r.nextLong(), s.half() * scale, s.reach() * scale);
            if (open(site)) return site;
        }
        return null;
    }

    private boolean open(Site site) {
        if (!probe.open((int) site.x(), (int) site.z())) return false;
        double step = 14, lu = site.half() + site.reach(), lv = site.reach();
        for (double u = -lu; u <= lu; u += step)
            for (double v = -lv; v <= lv; v += step) {
                double x = site.wx(u, v), z = site.wz(u, v);
                if (site.outside(x, z) <= 0 && !probe.open((int) Math.floor(x), (int) Math.floor(z))) return false;
            }
        return true;
    }

    /** The fall whose reach, grown by {@code grow} blocks, holds block column (x, z), or null. */
    public Site at(int x, int z, double grow) {
        if (!s.enabled()) return null;
        int g = (int) Math.ceil(Math.max(0, grow));
        for (int cx = Math.floorDiv(x - g, s.cell()); cx <= Math.floorDiv(x + g, s.cell()); cx++)
            for (int cz = Math.floorDiv(z - g, s.cell()); cz <= Math.floorDiv(z + g, s.cell()); cz++) {
                Site site = sites.get(cx, cz);
                if (site != null && site.outside(x + 0.5, z + 0.5) <= grow) return site;
            }
        return null;
    }

    private static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    /** The ground of {@code site} at block column (x, z). */
    public void column(Site site, int x, int z, Column out) {
        out.clear();
        double px = x + 0.5, pz = z + 0.5;
        double in = -site.outside(px, pz) - 5 - 7 * coast.noise(px / 23, pz / 23);
        double u = site.u(px, pz) / site.scale(), v = site.v(px, pz) / site.scale();
        // under the head the ground is pressed flat and whole, and reaches out before the jaws, so there is a way up into them
        double pressed = ease((30 - Math.hypot(u - 76, v)) / 8);
        if (pressed > 0) in = Math.max(in, Math.min(-site.outside(px, pz), in + 10 * pressed));
        if (in <= 0) return;
        // the plates: cells of a jittered grid, their edges bent a little
        double wx = (px + 3 * coast.noise(px / 13 + 71, pz / 13)) / s.plate(), wz = (pz + 3 * coast.noise(px / 13, pz / 13 - 71)) / s.plate();
        int gx = (int) Math.floor(wx), gz = (int) Math.floor(wz);
        double d1 = 1e9, d2 = 1e9, cx1 = 0, cz1 = 0, cx2 = 0, cz2 = 0;
        long h1 = 0;
        for (int i = -2; i <= 2; i++)
            for (int j = -2; j <= 2; j++) {
                long h = mix(site.seed() ^ mix(((long) (gx + i) << 32) ^ ((gz + j) & 0xFFFFFFFFL)));
                double cx = gx + i + 0.15 + 0.7 * unit(mix(h ^ 1)), cz = gz + j + 0.15 + 0.7 * unit(mix(h ^ 2));
                double d = (cx - wx) * (cx - wx) + (cz - wz) * (cz - wz);
                if (d < d1) {
                    d2 = d1;
                    cx2 = cx1;
                    cz2 = cz1;
                    d1 = d;
                    cx1 = cx;
                    cz1 = cz;
                    h1 = h;
                } else if (d < d2) {
                    d2 = d;
                    cx2 = cx;
                    cz2 = cz;
                }
            }
        double wide = Math.hypot(cx2 - cx1, cz2 - cz1);
        double toEdge = wide < 1e-6 ? 0 : (d2 - d1) / (2 * wide) * s.plate(); // blocks from the line halfway to the next plate
        double body = Math.exp(-(v / 15) * (v / 15)) * ease((u + 66) / 12) * ease((86 - u) / 12); // 1 under the body, 0 far from it
        double crack = 0.5 * s.crack() * (0.55 + 0.45 * coast.noise(px / 17 - 33, pz / 17 + 33)) * (1 - 0.45 * body);
        crack *= 1 - pressed;
        if (pressed < 1 && toEdge < crack) return;
        double off = Math.min(1, Math.max(0, 1 - in / (0.7 * site.reach())));
        // a plate stands or falls whole, by where its middle lies
        double mu = site.u(cx1 * s.plate(), cz1 * s.plate()) / site.scale(), mv = site.v(cx1 * s.plate(), cz1 * s.plate()) / site.scale();
        if (unit(mix(h1 ^ 3)) < s.gone() * off * (1 - pressed) * Math.min(1, Math.max(0, Math.abs(mv) - 14) / 20)) return;
        double top = s.top() + (unit(mix(h1 ^ 4)) * 2 - 1) * s.topVary();
        // the lean: its own, and out from the body where the blow threw it up
        double ta = unit(mix(h1 ^ 5)) * Math.PI * 2, tm = unit(mix(h1 ^ 6)) * s.tilt() * 0.6;
        double ox = px - cx1 * s.plate(), oz = pz - cz1 * s.plate();
        double along = ease((mu + 46) / 14) * ease((62 - mu) / 14);
        double thrown = along * Math.exp(-Math.pow((Math.abs(mv) - 28) / 9, 2));
        top += Math.cos(ta) * tm * ox + Math.sin(ta) * tm * oz;
        top += thrown * (s.heave() - s.tilt() * 1.6 * Math.signum(mv) * (v - mv) * site.scale());
        top -= s.trough() * along * Math.exp(-(v / 16) * (v / 16));
        top = top * (1 - pressed) + s.top() * pressed;
        top += 0.9 * roll.noise(px / 8, pz / 8) + 0.5 * roll.noise(px / 3.3, pz / 3.3);
        top = Math.min(top, ceiling() - 1);
        double e = Math.min(1, Math.min((toEdge - crack) / 7, in / 9));
        double thick = s.thickMin() + unit(mix(h1 ^ 7)) * Math.max(0, s.thickMax() - s.thickMin());
        double depth = 1.5 + thick * Math.sqrt(e) + s.keel() * (0.4 + 0.6 * unit(mix(h1 ^ 8))) * Math.pow(e, 1.4) * (0.6 + 0.5 * under.noise(px / 7, pz / 7));
        double drip = 1 - Math.abs(under.noise(px / 3.1 + 9, pz / 3.1 - 9));
        if (drip > 0.86) depth += 6 * Math.sqrt(e) * (drip - 0.86) / 0.14;
        double room = top - s.bottomMin(), knee = 0.6 * room;
        if (room < 1) return;
        if (depth > knee) depth = knee + (room - knee) * Math.tanh((depth - knee) / (room - knee));
        out.lo = top - depth;
        out.hi = top;
    }

    static double ease(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** The density of a column at y: positive is rock. */
    public static double density(Column c, int y) {
        return c.rock() ? Math.max(-1, Math.min(1, Math.min(c.hi - y, y + 1 - c.lo))) : -1;
    }
}
