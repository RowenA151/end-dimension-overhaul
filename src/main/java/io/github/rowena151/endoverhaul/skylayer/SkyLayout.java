package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The sky layer's places (docs/22), from the seed and the lattice alone: pure, no Minecraft types, thread safe (C2ME asks
 * it from many world-gen threads at once; the caches are concurrent maps of immutable values). End blocks throughout.
 *
 * <ul>
 *   <li><b>High Roost</b>: a disc over every Eyrie (a cluster's centre), radius {@code roostShare} of the domain's,
 *       capped at {@code roostMax}. Its crags never stand within {@code roostClear} of the Eyrie.</li>
 *   <li><b>The Halo</b>: rings round a Fixed Star, at most one per {@code haloCell} square, out past
 *       {@code haloClear} times every domain's radius (the wild Wastes).</li>
 *   <li><b>The Wyrm Cradle</b>: the band from {@code cradleBottom} up, over any dragon domain (the Roost aside).</li>
 *   <li><b>The Starward Shoals</b>: the rest of the sky.</li>
 * </ul>
 * The islands themselves are {@link SkyShapes}; this class says where they stand.
 */
public final class SkyLayout {
    private SkyLayout() {}

    /** Every number the layout uses (config {@code skyLayer}). */
    public record Params(int biomeBottom, double roostShare, int roostMax, int roostClear, int cragsMin, int cragsMax, int cragTopMin, int cragTopMax,
            int glassMin, int glassMax, int haloCell, double haloChance, double haloClear, int haloY, int haloRadius,
            int cradleBottom, int cradleCell, double cradleChance, int shoalCell, double shoalChance, double shoalCrystal, int shoalTopMin, int shoalTopMax,
            int thermalsMin, int thermalsMax) {
        public static final Params DEFAULT = new Params(304, 0.45, 320, 64, 6, 14, 352, 392, 4, 12, 1536, 0.35, 1.15, 364, 64,
                392, 112, 0.45, 128, 0.3, 0.25, 324, 380, 3, 6);
    }

    /** What a sky column is, from above {@code biomeBottom}. */
    public enum Kind { ROOST, HALO, OPEN }

    /** The four sky biomes, as the dimension JSON names their rules. */
    public enum Biome {
        HIGH_ROOST("endoverhaul:high_roost"), HALO("endoverhaul:halo"), WYRM_CRADLE("endoverhaul:wyrm_cradle"), STARWARD_SHOALS("endoverhaul:starward_shoals");

        public final String id;

        Biome(String id) {
            this.id = id;
        }
    }

    // ---- hashing ----

    static long mix(long h) {
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    static long hash(long seed, long a, long b, long salt) {
        return mix(seed ^ mix(a * 0x9E3779B97F4A7C15L + b * 0xC2B2AE3D27D4EB4FL + salt));
    }

    /** A hash as a double in [0, 1). */
    static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    private static final long ROOST_SALT = 0x5EED_0F_A1E5L, HALO_SALT = 0x4A10_57A2L, CRADLE_SALT = 0xC4AD_1E00L, SHOAL_SALT = 0x5404_15L;

    // ---- the Roost ----

    /** One crag: its middle, top y, radius and keel depth; {@code main} for the one carrying the Elder Perch. */
    public record Crag(int x, int z, int top, int radius, int depth, boolean main, long seed) {}

    /** A Roost: its Eyrie, footprint radius, crags, windward angle (radians) and Elder Perch nest (x, y, z). */
    public record Roost(int x, int z, int radius, List<Crag> crags, double wind, int[] nest, List<int[]> thermals) {}

    private static final ConcurrentHashMap<Long, Roost> ROOSTS = new ConcurrentHashMap<>();

    /** The Roost over cluster {@code c}'s Eyrie. */
    public static Roost roost(ClusterLattice lattice, Params p, Cluster c) {
        long key = lattice.seed() * 31 + c.cell().key() * 0x9E3779B97F4A7C15L + p.hashCode();
        Roost r = ROOSTS.get(key);
        if (r != null) return r;
        if (ROOSTS.size() > 4096) ROOSTS.clear();
        r = buildRoost(lattice, p, c);
        ROOSTS.putIfAbsent(key, r);
        return r;
    }

    /** The Roost's footprint radius over cluster {@code c}. */
    public static int roostRadius(ClusterLattice lattice, Params p, Cluster c) {
        return (int) Math.min(p.roostMax(), p.roostShare() * c.domainRadius() * lattice.settings().endScale());
    }

    private static Roost buildRoost(ClusterLattice lattice, Params p, Cluster c) {
        int e = lattice.settings().endScale();
        int cx = c.centerX() * e, cz = c.centerZ() * e;
        int fr = roostRadius(lattice, p, c);
        long seed = hash(lattice.seed(), c.cell().i(), c.cell().j(), ROOST_SALT);
        int n = p.cragsMin() + (int) (unit(mix(seed + 1)) * (p.cragsMax() - p.cragsMin() + 1));
        double wind = unit(mix(seed + 2)) * Math.PI * 2;
        List<Crag> crags = new ArrayList<>();
        int inner = Math.min(fr - 8, p.roostClear());
        for (int tries = 0; crags.size() < n && tries < n * 30; tries++) {
            long h = mix(seed + 100 + tries);
            boolean main = crags.isEmpty();
            int radius = main ? 20 + (int) (unit(h) * 9) : 7 + (int) (unit(mix(h + 1)) * 6);
            double lo = inner + radius + 2, hi = fr - radius - 2;
            if (hi <= lo) {
                radius = Math.max(4, radius / 2);
                lo = inner + radius + 1;
                hi = Math.max(lo + 1, fr - radius - 1);
            }
            double a = unit(mix(h + 2)) * Math.PI * 2;
            double d = main ? lo + (hi - lo) * 0.35 : lo + (hi - lo) * Math.sqrt(unit(mix(h + 3)));
            int x = cx + (int) Math.round(Math.cos(a) * d), z = cz + (int) Math.round(Math.sin(a) * d);
            boolean clear = true;
            for (Crag o : crags) {
                double dx = o.x() - x, dz = o.z() - z;
                if (dx * dx + dz * dz < (double) (o.radius() + radius + 10) * (o.radius() + radius + 10)) {
                    clear = false;
                    break;
                }
            }
            if (!clear) continue;
            int top = main ? p.cragTopMin() + (p.cragTopMax() - p.cragTopMin()) / 3
                    : p.cragTopMin() + (int) (unit(mix(h + 4)) * (p.cragTopMax() - p.cragTopMin() + 1));
            int depth = (int) Math.round(radius * (main ? 1.9 : 1.5 + unit(mix(h + 5)) * 0.8));
            crags.add(new Crag(x, z, top, radius, depth, main, mix(h + 6)));
        }
        Crag m = crags.isEmpty() ? null : crags.get(0);
        int[] nest = m == null ? new int[] {cx, p.cragTopMax(), cz} : SkyShapes.perchNest(m);
        // Breath Thermals: beside the satellite crags, on the side toward the Eyrie, rising from the deck to over the crag.
        List<int[]> thermals = new ArrayList<>();
        int want = p.thermalsMin() + (int) (unit(mix(seed + 3)) * (p.thermalsMax() - p.thermalsMin() + 1));
        for (int i = 1; i < crags.size() && thermals.size() < want; i++) {
            Crag g = crags.get(i);
            double a = Math.atan2(cz - g.z(), cx - g.x());
            int tx = g.x() + (int) Math.round(Math.cos(a) * (g.radius() + 3)), tz = g.z() + (int) Math.round(Math.sin(a) * (g.radius() + 3));
            thermals.add(new int[] {tx, tz, g.top() + 4});
        }
        return new Roost(cx, cz, fr, List.copyOf(crags), wind, nest, List.copyOf(thermals));
    }

    /** The Roost whose footprint holds End (x, z), or null. */
    public static Roost roostAt(ClusterLattice lattice, Params p, double x, double z) {
        int e = lattice.settings().endScale();
        Cluster c = lattice.nearestCluster(x / e, z / e);
        double dx = x - c.centerX() * (double) e, dz = z - c.centerZ() * (double) e;
        int r = roostRadius(lattice, p, c);
        if (dx * dx + dz * dz > (double) r * r) return null;
        return roost(lattice, p, c);
    }

    /** Whether End (x, z) lies within {@code margin} of a Roost footprint (cheap: no crags built). */
    public static boolean nearRoost(ClusterLattice lattice, Params p, double x, double z, int margin) {
        int e = lattice.settings().endScale();
        Cluster c = lattice.nearestCluster(x / e, z / e);
        double dx = x - c.centerX() * (double) e, dz = z - c.centerZ() * (double) e;
        double r = roostRadius(lattice, p, c) + margin;
        return dx * dx + dz * dz <= r * r;
    }

    // ---- the Halo ----

    /** A Halo: the Fixed Star's place (x, y, z), its rings' seed. */
    public record Halo(int x, int y, int z, long seed) {}

    private static final Halo NO_HALO = new Halo(0, 0, 0, 0);
    private static final ConcurrentHashMap<Long, Halo> HALOS = new ConcurrentHashMap<>();

    /** The Halo of cell (i, j) of the {@code haloCell} grid, or null. */
    public static Halo halo(ClusterLattice lattice, Params p, int i, int j) {
        long key = hash(lattice.seed(), i, j, HALO_SALT ^ p.hashCode());
        Halo h = HALOS.get(key);
        if (h == null) {
            if (HALOS.size() > 16384) HALOS.clear();
            h = buildHalo(lattice, p, i, j);
            HALOS.putIfAbsent(key, h == null ? NO_HALO : h);
            return h;
        }
        return h == NO_HALO ? null : h;
    }

    private static Halo buildHalo(ClusterLattice lattice, Params p, int i, int j) {
        long h = hash(lattice.seed(), i, j, HALO_SALT);
        if (unit(h) >= p.haloChance()) return null;
        int cell = p.haloCell(), margin = p.haloRadius() + 8;
        if (cell <= 2 * margin) return null;
        int x = i * cell + margin + (int) (unit(mix(h + 1)) * (cell - 2 * margin));
        int z = j * cell + margin + (int) (unit(mix(h + 2)) * (cell - 2 * margin));
        int e = lattice.settings().endScale();
        double ox = x / (double) e, oz = z / (double) e;
        for (Domain d : lattice.domainsAround(ox, oz))
            if (d.distance(ox, oz) < d.radius() * p.haloClear() + p.haloRadius() / (double) e) return null;
        int y = p.haloY() + (int) Math.round((unit(mix(h + 3)) - 0.5) * 8);
        return new Halo(x, y, z, mix(h + 4));
    }

    /** The Halo whose biome (within {@code haloRadius} + {@code margin} of its star) holds End (x, z), or null. */
    public static Halo haloAt(ClusterLattice lattice, Params p, double x, double z, int margin) {
        int cell = p.haloCell();
        int i = Math.floorDiv((int) Math.floor(x), cell), j = Math.floorDiv((int) Math.floor(z), cell);
        Halo h = halo(lattice, p, i, j);
        if (h == null) return null;
        double dx = x - h.x(), dz = z - h.z(), r = p.haloRadius() + margin;
        return dx * dx + dz * dz <= r * r ? h : null;
    }

    /** Where a Fixed Star lock lands: on the Halo's inner ring, at its spoke. */
    public static int[] haloLanding(Halo h) {
        return SkyShapes.haloLanding(h);
    }

    // ---- columns and biomes ----

    /** What End column (x, z) is in the sky. */
    public static Kind kind(ClusterLattice lattice, Params p, double x, double z) {
        if (roostAt(lattice, p, x, z) != null) return Kind.ROOST;
        if (haloAt(lattice, p, x, z, 0) != null) return Kind.HALO;
        return Kind.OPEN;
    }

    /** Whether End (x, z) lies in any dragon domain (main or wild). Allocation free. */
    public static boolean inDomain(ClusterLattice lattice, double x, double z) {
        int e = lattice.settings().endScale();
        return lattice.pastAnyEdge(x / e, z / e) <= 0;
    }

    private static final ThreadLocal<long[]> CACHE_KEYS = ThreadLocal.withInitial(() -> {
        long[] k = new long[256];
        java.util.Arrays.fill(k, Long.MIN_VALUE);
        return k;
    });
    private static final ThreadLocal<byte[]> CACHE_VALS = ThreadLocal.withInitial(() -> new byte[256]);
    private static final ThreadLocal<Object[]> CACHE_OWNER = ThreadLocal.withInitial(() -> new Object[2]);

    /**
     * The sky biome of End block (x, y, z), or null below {@code biomeBottom}. Cached per thread by quart column, so the
     * biome source's twelve sky sections per column cost one lookup.
     */
    public static Biome biomeAt(ClusterLattice lattice, Params p, int x, int y, int z) {
        if (y < p.biomeBottom()) return null;
        int qx = x >> 2, qz = z >> 2;
        long key = ((long) qx << 32) ^ (qz & 0xFFFFFFFFL);
        int slot = (int) (mix(key) & 255);
        long[] keys = CACHE_KEYS.get();
        byte[] vals = CACHE_VALS.get();
        Object[] owner = CACHE_OWNER.get();
        if (owner[0] != lattice || owner[1] != p) {
            java.util.Arrays.fill(keys, Long.MIN_VALUE);
            owner[0] = lattice;
            owner[1] = p;
        }
        int v;
        if (keys[slot] == key) v = vals[slot];
        else {
            double cx = (qx << 2) + 2, cz = (qz << 2) + 2;
            Kind k = kind(lattice, p, cx, cz);
            v = k == Kind.ROOST ? 0 : k == Kind.HALO ? 1 : inDomain(lattice, cx, cz) ? 2 : 3;
            keys[slot] = key;
            vals[slot] = (byte) v;
        }
        return switch (v) {
            case 0 -> Biome.HIGH_ROOST;
            case 1 -> Biome.HALO;
            case 2 -> y >= p.cradleBottom() ? Biome.WYRM_CRADLE : Biome.STARWARD_SHOALS;
            default -> Biome.STARWARD_SHOALS;
        };
    }

    // ---- cradle rocks and shoal islets ----

    /** A small floating rock: middle, top y, radius, depth; {@code extra}: a Drift Crystal (shoals) or eggs (cradle). */
    public record Rock(int x, int z, int top, int radius, int depth, boolean cradle, int extra, long seed) {}

    /** The brood rock of Wyrm Cradle cell (i, j), or null. */
    public static Rock cradleRock(ClusterLattice lattice, Params p, int i, int j) {
        long h = hash(lattice.seed(), i, j, CRADLE_SALT);
        if (unit(h) >= p.cradleChance()) return null;
        int cell = p.cradleCell(), m = Math.min(cell / 2 - 1, 12);
        int x = i * cell + m + (int) (unit(mix(h + 1)) * Math.max(1, cell - 2 * m));
        int z = j * cell + m + (int) (unit(mix(h + 2)) * Math.max(1, cell - 2 * m));
        if (!inDomain(lattice, x, z) || nearRoost(lattice, p, x, z, 16)) return null;
        int r = 6 + (int) (unit(mix(h + 3)) * 6);
        int top = Math.min(436, p.cradleBottom() + 10 + (int) (unit(mix(h + 4)) * 26));
        int eggs = 1 + (int) (unit(mix(h + 5)) * 3);
        return new Rock(x, z, top, r, (int) Math.round(r * 1.5), true, eggs, mix(h + 6));
    }

    /** The islet of Starward Shoals cell (i, j), or null. */
    public static Rock shoal(ClusterLattice lattice, Params p, int i, int j) {
        long h = hash(lattice.seed(), i, j, SHOAL_SALT);
        if (unit(h) >= p.shoalChance()) return null;
        int cell = p.shoalCell(), m = Math.min(cell / 2 - 1, 10);
        int x = i * cell + m + (int) (unit(mix(h + 1)) * Math.max(1, cell - 2 * m));
        int z = j * cell + m + (int) (unit(mix(h + 2)) * Math.max(1, cell - 2 * m));
        if (nearRoost(lattice, p, x, z, 16) || haloAt(lattice, p, x, z, 16) != null) return null;
        int r = 3 + (int) (unit(mix(h + 3)) * 5);
        int top = p.shoalTopMin() + (int) (unit(mix(h + 4)) * (p.shoalTopMax() - p.shoalTopMin() + 1));
        int crystal = unit(mix(h + 5)) < p.shoalCrystal() ? 1 : 0;
        return new Rock(x, z, top, r, (int) Math.round(r * (1.1 + unit(mix(h + 6)) * 0.6)), false, crystal, mix(h + 7));
    }

    /** Every sky island that may reach the chunk at block (x0, z0) (16 x 16): the feature fills them. */
    public static List<SkyShapes.Shape> shapesNear(ClusterLattice lattice, Params p, int x0, int z0) {
        List<SkyShapes.Shape> out = new ArrayList<>(2);
        int x1 = x0 + 15, z1 = z0 + 15;
        // the Roost: crags (and the perch and bones on the main one)
        if (nearRoost(lattice, p, x0 + 8, z0 + 8, 64)) {
            int e = lattice.settings().endScale();
            Roost r = roost(lattice, p, lattice.nearestCluster((x0 + 8) / (double) e, (z0 + 8) / (double) e));
            for (Crag c : r.crags()) {
                int reach = (int) Math.ceil(c.radius() * 1.25) + 8;
                if (c.x() + reach < x0 || c.x() - reach > x1 || c.z() + reach < z0 || c.z() - reach > z1) continue;
                out.add(new SkyShapes.CragShape(c, r));
            }
        }
        // the Halo
        int hc = p.haloCell();
        for (int i = Math.floorDiv(x0 - p.haloRadius(), hc); i <= Math.floorDiv(x1 + p.haloRadius(), hc); i++)
            for (int j = Math.floorDiv(z0 - p.haloRadius(), hc); j <= Math.floorDiv(z1 + p.haloRadius(), hc); j++) {
                Halo h = halo(lattice, p, i, j);
                if (h == null) continue;
                int reach = 52;
                if (h.x() + reach < x0 || h.x() - reach > x1 || h.z() + reach < z0 || h.z() - reach > z1) continue;
                out.add(new SkyShapes.HaloShape(h));
            }
        // cradle rocks and shoal islets
        rocks(out, lattice, p, x0, z0, p.cradleCell(), 24, true);
        rocks(out, lattice, p, x0, z0, p.shoalCell(), 10, false);
        return out;
    }

    private static void rocks(List<SkyShapes.Shape> out, ClusterLattice lattice, Params p, int x0, int z0, int cell, int reach, boolean cradle) {
        for (int i = Math.floorDiv(x0 - reach, cell); i <= Math.floorDiv(x0 + 15 + reach, cell); i++)
            for (int j = Math.floorDiv(z0 - reach, cell); j <= Math.floorDiv(z0 + 15 + reach, cell); j++) {
                Rock r = cradle ? cradleRock(lattice, p, i, j) : shoal(lattice, p, i, j);
                if (r == null) continue;
                int rr = r.radius() + (r.cradle() ? 11 : 3);
                if (r.x() + rr < x0 || r.x() - rr > x0 + 15 || r.z() + rr < z0 || r.z() - rr > z0 + 15) continue;
                out.add(new SkyShapes.RockShape(r));
            }
    }

    /** A Breath Thermal: 3 x 3 column centred on (x, z), from {@code bottom} to {@code top}. */
    public static boolean inThermal(int[] t, double x, double z) {
        return Math.abs(x - (t[0] + 0.5)) <= 1.5 && Math.abs(z - (t[1] + 0.5)) <= 1.5;
    }
}
