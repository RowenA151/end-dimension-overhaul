package io.github.rowena151.endoverhaul.terrain;

import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the small cave biomes stand (plan "Small cave biomes", Dec 21), as pure shape maths: each kind (Weeping Grotto,
 * Lantern Hollow, Crystal Hollow, Heart Hollow) may hold one site per {@code cell}-block grid cell, in a big host
 * island (the {@link Probe} decides the chance there: host zone, island size, domain rim). A site is a domed chamber
 * with a flat floor and a wobbly wall, and a shaft from its roof up through the island top (the way in; it may flare
 * into a wide ragged mouth and carry ledges to climb). Kinds earlier in the list win where two would overlap.
 *
 * <p>Pure and thread safe: no Minecraft types, no level; per-cell results cached in concurrent maps.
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
            double shaftR, double flare, double mouthR, int ledgeStep) {
        public int maxY() {
            return 200;
        }
    }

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
    private final ConcurrentHashMap<Long, Site>[] cache;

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
        this.cache = new ConcurrentHashMap[this.kinds.size()];
        for (int i = 0; i < cache.length; i++) cache[i] = new ConcurrentHashMap<>();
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
        var m = cache[k];
        if (m.size() > 32768) m.clear();
        Site s = m.computeIfAbsent(key(cx, cz), q -> make(k, cx, cz));
        return s == NONE ? null : s;
    }

    private Site make(int k, int cx, int cz) {
        Kind kind = kinds.get(k);
        SplittableRandom r = new SplittableRandom(mix(seed ^ kind.salt() ^ mix(key(cx, cz))));
        double roll = r.nextDouble();
        // up to `tries` spots in the cell: the first the probe allows is the cell's one candidate, kept at its chance
        for (int t = 0; t < tries; t++) {
            double rx = kind.rMin() + r.nextDouble() * Math.max(0, kind.rMax() - kind.rMin());
            double margin = rx + 8;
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

    /** Any site (of any kind) whose chamber or shaft holds End block (x, y, z), grown by {@code grow} blocks, or null. */
    public Site at(int x, int y, int z, double grow) {
        for (int k = 0; k < kinds.size(); k++) {
            Site s = near(k, x, z);
            if (s != null && (inChamber(s, x, y, z, grow) || inShaft(s, x, y, z, grow))) return s;
        }
        return null;
    }

    /** The wall's wobble at angle {@code t}: the chamber is not a perfect dome. */
    static double wobble(Site s, double t) {
        return 1 + 0.12 * Math.sin(3 * t + s.ph()) + 0.06 * Math.sin(7 * t + 2 * s.ph());
    }

    /** Whether End block (x, y, z) is inside the site's chamber (flat floor at {@code floor}), grown by {@code grow}. */
    public static boolean inChamber(Site s, int x, int y, int z, double grow) {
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
        return new double[] {s.sx() + 0.5 + 1.5 * Math.sin(y * 0.15 + s.ph()), s.sz() + 0.5 + 1.5 * Math.cos(y * 0.12 + s.ph())};
    }

    /** The shaft's radius at height y and angle t: its base, flaring above the dome's top + 4, ragged. */
    public static double shaftRadius(Site s, int y, double t) {
        Kind k = s.kind();
        double r = k.shaftR();
        if (k.flare() > 0) r += Math.max(0, Math.min(k.mouthR() - k.shaftR(), (y - (s.top() + 4)) * k.flare()));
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
        if (step <= 0 || Math.floorMod(y - s.top(), step) != 0 || d < r - 1.6) return false;
        double centre = (y - s.top()) / step * 2.1 + s.ph();
        double diff = Math.abs(Math.atan2(Math.sin(t - centre), Math.cos(t - centre)));
        return diff < Math.PI / 3;
    }
}
