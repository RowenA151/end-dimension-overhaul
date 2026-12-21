package io.github.rowena151.endoverhaul.terrain;

import java.util.List;
import java.util.SplittableRandom;

/**
 * Where the small cave biomes stand (plan "Small cave biomes", Dec 21), as pure shape maths: each kind (Weeping Grotto,
 * Lantern Hollow, Crystal Hollow, Heart Hollow) may hold one site per {@code cell}-block grid cell, in a big host
 * island (the {@link Probe} decides the chance there: host zone, island size, domain rim). A site is a domed chamber
 * with a flat floor and a wobbly wall, and a shaft from its roof up through the island top (the way in; it may flare
 * into a wide ragged mouth and carry ledges to climb). Kinds earlier in the list win where two would overlap.
 *
 * <p>Pure and thread safe: no Minecraft types, no level; per-cell results cached in {@link CellCache}s.
 */
public final class CaveSites {
    /**
     * One kind of cave biome's shape numbers.
     *
     * @param id         the biome id the kind's vertical rule claims (e.g. {@code endoverhaul:weeping_grotto})
     * @param cell       grid that may hold one site per cell, blocks (at least 2 x rMax + 16)
     * @param zScale     the chamber's z radius as a share of its x radius
     * @param floorMin   lowest chamber floor, y
     * @param shaftR     the shaft's radius at the chamber, blocks
     * @param flare      how fast the shaft widens per block once past the roof (0: straight)
     * @param mouthR     the widest the shaft flares to at the surface
     * @param ledgeStep  blocks between ledges in the shaft (0: none)
     */
    public record Kind(String id, long salt, int cell, int rMin, int rMax, double zScale, int hMin, int hMax, int floorMin, int floorMax,
            double shaftR, double flare, double mouthR, int ledgeStep, Breach breach) {
        /** A domed chamber (no breach). */
        public Kind(String id, long salt, int cell, int rMin, int rMax, double zScale, int hMin, int hMax, int floorMin, int floorMax,
                double shaftR, double flare, double mouthR, int ledgeStep) {
            this(id, salt, cell, rMin, rMax, zScale, hMin, hMax, floorMin, floorMax, shaftR, flare, mouthR, ledgeStep, null);
        }

        public int maxY() {
            return 200;
        }

        /** The lowest y a breach of this kind's forced keel or landing slab may hold rock at ({@link #inKeel}, {@link #inSlab}). */
        public int breachMinY() {
            return breach == null ? Integer.MAX_VALUE : Math.min(floorMin, breach.slabTopMin() - (int) Math.ceil(breach.slabThick()) - 1);
        }

        /** The highest y a breach of this kind's forced keel or landing slab may hold rock at. */
        public int breachMaxY() {
            return breach == null ? Integer.MIN_VALUE : Math.max(Math.max(floorMin, floorMax) + Math.max(hMin, hMax) + breach.keelUp(), Math.max(breach.slabTopMin(), breach.slabTopMax()));
        }

        /** Blocks from a site's centre its shapes may reach sideways (the cell keeps this clear of its edge). */
        public double reach() {
            if (breach == null) return rMax;
            Breach b = breach;
            return Math.max(rMax + b.keelWall() + hMax * b.keelSlope(), b.slabRMax() * 1.2) + b.wander() + 4;
        }
    }

    /**
     * A Deep Breach's shape (plan "Deep Breach", Dec 21): the site's chamber is the Throat, a bell open at its lip
     * ({@code floor}, the bell's bottom) that narrows up into the shaft ({@code rx} the lip's radius, {@code h} its
     * height); the shaft winds ({@code wander}) up through the island and flares into a ragged mouth from
     * {@code mouthFromY}; ledges cover {@code ledgeArc} degrees, {@code ledgeWidth} deep. A forced keel (a cone of rock
     * {@code keelWall} thick at the lip, thickening {@code keelSlope} a block upward, up to {@code keelUp} over the
     * Throat's top) holds the bell, and a landing slab (top {@code slabTopMin..Max}, radius {@code slabRMin..Max},
     * {@code slabThick} deep at its middle) lies under it.
     */
    public record Breach(double wander, double ledgeArc, double ledgeWidth, int mouthFromY, double keelWall, double keelSlope, int keelUp,
            int slabTopMin, int slabTopMax, int slabRMin, int slabRMax, double slabThick) {}

    /** A site: its kind, centre, floor y, radii, dome height, wall phase and the shaft's foot. */
    public record Site(Kind kind, int x, int z, int floor, double rx, double rz, int h, double ph, int sx, int sz, long seed) {
        /** The dome's top y. */
        public int top() {
            return floor + h;
        }
    }

    /** What the sites read of the world: pure functions of the seed and position. */
    public interface Probe {
        /** The chance a site of {@code kind} centred at End block (x, z) with radius {@code r} stands (0: not here). */
        double chance(Kind kind, int x, int z, double r);
    }

    private static final Site NONE = new Site(null, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);

    private final long seed;
    private final List<Kind> kinds;
    private final Probe probe;
    private final int tries;
    private final CellCache<Site>[] cache;

    /** As {@link #CaveSites(long, List, Probe, int)} with one spot tried per cell. */
    public CaveSites(long seed, List<Kind> kinds, Probe probe) {
        this(seed, kinds, probe, 1);
    }

    /** {@code tries}: spots tried per cell for one the probe allows (a host island is often smaller than a cell). */
    @SuppressWarnings("unchecked")
    public CaveSites(long seed, List<Kind> kinds, Probe probe, int tries) {
        this.seed = seed;
        this.tries = Math.max(1, tries);
        this.kinds = List.copyOf(kinds);
        this.probe = probe;
        this.cache = new CellCache[this.kinds.size()];
        for (int i = 0; i < cache.length; i++) {
            int k = i;
            cache[i] = new CellCache<>(32768, (cx, cz) -> make(k, cx, cz));
        }
    }

    public List<Kind> kinds() {
        return kinds;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    private static long key(int a, int b) {
        return ((long) a << 32) ^ (b & 0xFFFFFFFFL);
    }

    /** The site of kind index {@code k} in grid cell (cx, cz), or null. */
    public Site site(int k, int cx, int cz) {
        Site s = cache[k].get(cx, cz);
        return s == NONE ? null : s;
    }

    private Site make(int k, int cx, int cz) {
        Kind kind = kinds.get(k);
        SplittableRandom r = new SplittableRandom(mix(seed ^ kind.salt() ^ mix(key(cx, cz))));
        double roll = r.nextDouble();
        // up to `tries` spots in the cell: the first the probe allows is the cell's one candidate, kept at its chance
        for (int t = 0; t < tries; t++) {
            double rx = kind.rMin() + r.nextDouble() * Math.max(0, kind.rMax() - kind.rMin());
            double margin = (kind.breach() != null ? kind.reach() : rx) + 8;
            int x = (int) (cx * (long) kind.cell() + margin + r.nextDouble() * Math.max(1, kind.cell() - 2 * margin));
            int z = (int) (cz * (long) kind.cell() + margin + r.nextDouble() * Math.max(1, kind.cell() - 2 * margin));
            int h = kind.hMin() + r.nextInt(Math.max(1, kind.hMax() - kind.hMin() + 1));
            int floor = kind.floorMin() + r.nextInt(Math.max(1, kind.floorMax() - kind.floorMin() + 1));
            double ph = r.nextDouble() * Math.PI * 2;
            double sa = r.nextDouble() * Math.PI * 2, sd = r.nextDouble() * rx * 0.35;
            int sx = x + (int) Math.round(Math.cos(sa) * sd), sz = z + (int) Math.round(Math.sin(sa) * sd);
            long sseed = r.nextLong();
            double c = probe.chance(kind, x, z, rx);
            if (c <= 0) continue;
            if (roll >= c) return NONE;
            // an earlier kind wins where two would share an island
            for (int j = 0; j < k; j++) if (near(j, x, z, rx + kinds.get(j).rMax() + 24)) return NONE;
            return new Site(kind, x, z, floor, rx, rx * kind.zScale(), h, ph, sx, sz, sseed);
        }
        return NONE;
    }

    private boolean near(int k, int x, int z, double reach) {
        Kind kind = kinds.get(k);
        int c0x = Math.floorDiv((int) (x - reach), kind.cell()), c1x = Math.floorDiv((int) (x + reach), kind.cell());
        int c0z = Math.floorDiv((int) (z - reach), kind.cell()), c1z = Math.floorDiv((int) (z + reach), kind.cell());
        for (int cx = c0x; cx <= c1x; cx++)
            for (int cz = c0z; cz <= c1z; cz++) {
                Site o = site(k, cx, cz);
                if (o != null && (double) (o.x() - x) * (o.x() - x) + (double) (o.z() - z) * (o.z() - z) < reach * reach) return true;
            }
        return false;
    }

    /** The site of kind index {@code k} whose chamber or shaft may reach End block column (x, z), or null. */
    public Site near(int k, int x, int z) {
        Kind kind = kinds.get(k);
        Site s = site(k, Math.floorDiv(x, kind.cell()), Math.floorDiv(z, kind.cell()));
        return s;
    }

    /** Any site (of any kind) whose chamber or shaft (or a breach's landing slab) holds End block (x, y, z), grown by {@code grow} blocks, or null. */
    public Site at(int x, int y, int z, double grow) {
        for (int k = 0; k < kinds.size(); k++) {
            Site s = near(k, x, z);
            if (s != null && (inChamber(s, x, y, z, grow) || inShaft(s, x, y, z, grow) || s.kind().breach() != null && inSlab(s, x, y, z))) return s;
        }
        return null;
    }

    /** The wall's wobble at angle {@code t}: the chamber is not a perfect dome. */
    static double wobble(Site s, double t) {
        return 1 + 0.12 * Math.sin(3 * t + s.ph()) + 0.06 * Math.sin(7 * t + 2 * s.ph());
    }

    /** Whether End block (x, y, z) is inside the site's chamber (flat floor at {@code floor}), grown by {@code grow}. */
    public static boolean inChamber(Site s, int x, int y, int z, double grow) {
        if (s.kind().breach() != null) return inThroat(s, x, y, z, grow) || inFall(s, x, y, z, grow);
        if (y < s.floor() - grow || y > s.top() + grow) return false;
        double dx = x + 0.5 - s.x(), dz = z + 0.5 - s.z();
        double w = wobble(s, Math.atan2(dz, dx));
        double ax = dx / (s.rx() * w + grow), az = dz / (s.rz() * w + grow);
        double ay = Math.max(0, y + 0.5 - s.floor()) / (s.h() + grow);
        return ax * ax + az * az + ay * ay <= 1;
    }

    /** The dome's roof y over column (x, z) (below the floor: outside the chamber). */
    public static double roofAt(Site s, int x, int z) {
        double dx = x + 0.5 - s.x(), dz = z + 0.5 - s.z();
        double w = wobble(s, Math.atan2(dz, dx));
        double ax = dx / (s.rx() * w), az = dz / (s.rz() * w);
        double q = 1 - ax * ax - az * az;
        return q <= 0 ? s.floor() - 1 : s.floor() + s.h() * Math.sqrt(q);
    }

    /** The shaft's axis at height y (it wanders a little). */
    public static double[] axis(Site s, int y) {
        double w = s.kind().breach() != null ? s.kind().breach().wander() : 1.5;
        return new double[] {s.sx() + 0.5 + w * Math.sin(y * 0.15 + s.ph()), s.sz() + 0.5 + w * Math.cos(y * 0.12 + s.ph())};
    }

    /** The shaft's radius at height y and angle t: its base, flaring above the dome's top + 4, ragged. */
    public static double shaftRadius(Site s, int y, double t) {
        Kind k = s.kind();
        double r = k.shaftR();
        int from = k.breach() != null ? k.breach().mouthFromY() : s.top() + 4;
        if (k.flare() > 0) r += Math.max(0, Math.min(k.mouthR() - k.shaftR(), (y - from) * k.flare()));
        return r * (1 + 0.18 * Math.sin(5 * t + y * 0.3 + s.ph()) + 0.08 * Math.sin(11 * t + s.ph()));
    }

    /** Whether End block (x, y, z) is open in the site's shaft (ledges stay rock), grown by {@code grow}. */
    public static boolean inShaft(Site s, int x, int y, int z, double grow) {
        if (y < s.top() - 4) return false;
        double[] a = axis(s, y);
        double dx = x + 0.5 - a[0], dz = z + 0.5 - a[1];
        double t = Math.atan2(dz, dx), d = Math.sqrt(dx * dx + dz * dz), r = shaftRadius(s, y, t);
        if (d > r + grow) return false;
        if (grow == 0 && ledge(s, y, t, d, r)) return false;
        return true;
    }

    /** A ledge: every {@code ledgeStep} blocks a 120-degree shelf on the shaft's rim, turning as it rises. */
    public static boolean ledge(Site s, int y, double t, double d, double r) {
        int step = s.kind().ledgeStep();
        Breach b = s.kind().breach();
        double width = b != null ? b.ledgeWidth() : 1.6, half = b != null ? Math.toRadians(b.ledgeArc()) / 2 : Math.PI / 3;
        if (step <= 0 || Math.floorMod(y - s.top(), step) != 0 || d < r - width) return false;
        double diff = Math.abs(Math.atan2(Math.sin(t - ledgeAngle(s, y)), Math.cos(t - ledgeAngle(s, y))));
        return diff < half;
    }

    /** The bearing of the middle of the ledge at height y (a ledge every {@code ledgeStep}, turning as it rises). */
    public static double ledgeAngle(Site s, int y) {
        int step = Math.max(1, s.kind().ledgeStep());
        return (y - s.top()) / step * 2.1 + s.ph();
    }

    // ---- the Deep Breach (plan Dec 21) ----

    private static double clamp01(double v) {
        return Math.max(0, Math.min(1, v));
    }

    /** The Throat's radius at height y: the lip's {@code rx} at its bottom, narrowing up like a bell to the shaft's. */
    public static double throatRadius(Site s, int y) {
        double t = clamp01((y - s.floor()) / (double) Math.max(1, s.h()));
        return s.kind().shaftR() + (s.rx() - s.kind().shaftR()) * Math.pow(1 - t, 1.6);
    }

    /** Whether End block (x, y, z) is open in a breach's Throat (lip to top), grown by {@code grow}. */
    public static boolean inThroat(Site s, int x, int y, int z, double grow) {
        if (y < s.floor() - grow || y > s.top() + grow) return false;
        double[] a = axis(s, y);
        double dx = x + 0.5 - a[0], dz = z + 0.5 - a[1];
        double r = throatRadius(s, y) * wobble(s, Math.atan2(dz, dx)) + grow;
        return dx * dx + dz * dz <= r * r;
    }

    /** Whether End block (x, y, z) is in the open drop under a breach's lip, down to its landing slab's top, grown by {@code grow}. */
    public static boolean inFall(Site s, int x, int y, int z, double grow) {
        if (y >= s.floor() || y <= slabTop(s) - grow) return false;
        double[] a = axis(s, s.floor());
        double dx = x + 0.5 - a[0], dz = z + 0.5 - a[1], r = s.rx() + grow;
        return dx * dx + dz * dz <= r * r;
    }

    /** The top y of a breach's landing slab. */
    public static int slabTop(Site s) {
        Breach b = s.kind().breach();
        return b.slabTopMin() + (int) Math.floorMod(s.seed() >>> 7, (long) Math.max(1, b.slabTopMax() - b.slabTopMin() + 1));
    }

    /** The radius of a breach's landing slab. */
    public static double slabRadius(Site s) {
        Breach b = s.kind().breach();
        return b.slabRMin() + Math.floorMod(s.seed() >>> 19, (long) Math.max(1, b.slabRMax() - b.slabRMin() + 1));
    }

    /** The landing slab's middle: under the lip, where a fall from the Throat lands. */
    public static double[] slabCentre(Site s) {
        return axis(s, s.floor());
    }

    /** Whether End block (x, y, z) is rock of a breach's landing slab: a lens, flat on top, ragged at its rim. */
    public static boolean inSlab(Site s, int x, int y, int z) {
        int top = slabTop(s);
        Breach b = s.kind().breach();
        if (y > top || y < top - b.slabThick() - 1) return false;
        double[] c = slabCentre(s);
        double dx = x + 0.5 - c[0], dz = z + 0.5 - c[1];
        double t = Math.atan2(dz, dx), R = slabRadius(s) * (1 + 0.12 * Math.sin(4 * t + 1.7 * s.ph()) + 0.07 * Math.sin(9 * t + s.ph()));
        double q = (dx * dx + dz * dz) / (R * R);
        if (q > 1) return false;
        return y >= top - b.slabThick() * Math.sqrt(1 - q);
    }

    /** Whether End block (x, y, z) is rock of a breach's forced keel: a cone round the Throat and the shaft's foot, never inside either. */
    public static boolean inKeel(Site s, int x, int y, int z) {
        Breach b = s.kind().breach();
        if (y < s.floor() || y > s.top() + b.keelUp()) return false;
        double[] a = axis(s, y);
        double dx = x + 0.5 - a[0], dz = z + 0.5 - a[1];
        double t = Math.atan2(dz, dx);
        double outer = s.rx() * wobble(s, t) + b.keelWall() * (1 + 0.2 * Math.sin(5 * t + 0.4 * y + s.ph())) + (y - s.floor()) * b.keelSlope();
        if (dx * dx + dz * dz > outer * outer) return false;
        return !inThroat(s, x, y, z, 0) && !inShaft(s, x, y, z, 0);
    }
}
