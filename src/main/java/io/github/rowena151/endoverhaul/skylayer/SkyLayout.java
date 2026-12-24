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
 *   <li><b>The Moult</b>: a stand of needles hung with shed skins ({@link SkyMoult}), at most one per {@code moult.cell} square, over any land.</li>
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
            int thermalsMin, int thermalsMax, int cragGapMin, int cragGapMax, double cragStep, double cragLinks, int nestScalePiles,
            int shoalChainMin, int shoalChainMax, int shoalGapMin, int shoalGapMax, SkyDressing.Params dressing, SkyAerie.Params aerie, SkyMoult.Params moult, SkyRuins.Params ruins, SkyObservatory.Params observatory, SkyWays.Params ways,
            SkyGreat.Params great, double shoalDrift, SkyStairs.Params stairs) {
        public static final Params DEFAULT = new Params(304, 0.45, 320, 64, 6, 14, 352, 392, 4, 12, 1536, 0.35, 1.15, 364, 64,
                392, 112, 0.45, 144, 0.6, 0.35, 324, 380, 3, 6, 10, 20, 0.6, 0.8, 4, 5, 9, 4, 9, SkyDressing.Params.DEFAULT, SkyAerie.Params.DEFAULT, SkyMoult.Params.DEFAULT, SkyRuins.Params.DEFAULT, SkyObservatory.Params.DEFAULT, SkyWays.Params.DEFAULT, SkyGreat.Params.DEFAULT, 0.8, SkyStairs.Params.DEFAULT);
    }

    /** What a sky column is, from above {@code biomeBottom}. */
    public enum Kind { ROOST, HALO, MOULT, OPEN }

    /** The sky biomes, as the dimension JSON names their rules. */
    public enum Biome {
        HIGH_ROOST("endoverhaul:high_roost"), HALO("endoverhaul:halo"), WYRM_CRADLE("endoverhaul:wyrm_cradle"), STARWARD_SHOALS("endoverhaul:starward_shoals"),
        MOULT("endoverhaul:moult");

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

    public static long hash(long seed, long a, long b, long salt) {
        return mix(seed ^ mix(a * 0x9E3779B97F4A7C15L + b * 0xC2B2AE3D27D4EB4FL + salt));
    }

    /** A hash as a double in [0, 1). */
    public static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    private static final long ROOST_SALT = 0x5EED_0F_A1E5L, HALO_SALT = 0x4A10_57A2L, CRADLE_SALT = 0xC4AD_1E00L, SHOAL_SALT = 0x5404_15L, AERIE_SALT = 0xAE21E;

    // ---- the Roost ----

    /** One crag: its middle, top y, radius and keel depth; {@code main} for the one carrying the Elder Perch. */
    public record Crag(int x, int z, int top, int radius, int depth, boolean main, long seed) {}

    /** A broken causeway of End Stone from the rim of crag {@code a} to the rim of crag {@code b}: a run and a few jumps cross it. */
    public record Link(Crag a, Crag b, long seed) {}

    /**
     * A Roost: its Eyrie, footprint radius, crags, windward angle (radians) and Elder Perch nest (x, y, z); its Elder Aerie
     * with the causeway to it from the main crag, both null for a Roost without one.
     */
    public record Roost(int x, int z, int radius, List<Crag> crags, List<Link> links, double wind, int[] nest, List<int[]> thermals, int scalePiles, int glassMin, int glassMax,
            SkyAerie.Aerie aerie, Link way) {}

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
        List<Link> links = new ArrayList<>();
        int inner = Math.min(fr - 8, p.roostClear());
        SkyAerie.Aerie aerie = null;
        Link way = null;
        // The crags are one broken mass: the main one first, then each new one stands a short gap off a crag already there
        // (the first few off the main one), its top a little over or under that crag's, so the Roost reads as a group.
        for (int tries = 0; crags.size() < n && tries < n * 60; tries++) {
            long h = mix(seed + 100 + tries);
            boolean main = crags.isEmpty();
            int radius = main ? 21 + (int) (unit(h) * 8) : 7 + (int) (unit(mix(h + 1)) * unit(mix(h + 8)) * 11);
            double lo = inner + radius + 2, hi = fr - radius - 2;
            if (hi <= lo) {
                radius = Math.max(4, radius / 2);
                lo = inner + radius + 1;
                hi = Math.max(lo + 1, fr - radius - 1);
            }
            double a = unit(mix(h + 2)) * Math.PI * 2;
            Crag by = main ? null : crags.get(crags.size() < 4 ? 0 : (int) (unit(mix(h + 9)) * crags.size()));
            double gap = p.cragGapMin() + unit(mix(h + 3)) * (p.cragGapMax() - p.cragGapMin());
            double d = main ? lo + (hi - lo) * 0.35 : by.radius() + radius + gap;
            int x = (main ? cx : by.x()) + (int) Math.round(Math.cos(a) * d), z = (main ? cz : by.z()) + (int) Math.round(Math.sin(a) * d);
            double off = Math.hypot(x - cx, z - cz);
            if (!main && (off < lo || off > hi)) continue;
            boolean clear = true;
            for (Crag o : crags) {
                double dx = o.x() - x, dz = o.z() - z, need = o.radius() + radius + p.cragGapMin() - 1;
                if (dx * dx + dz * dz < need * need) {
                    clear = false;
                    break;
                }
            }
            if (!clear || aerie != null && (aerie.near(x, z, radius * 1.22, 6) || offLine(way, x, z) < radius * 1.22 + 6)) continue;
            int top = main ? p.cragTopMin() + (p.cragTopMax() - p.cragTopMin()) / 3
                    : by.top() + (int) Math.round((unit(mix(h + 4)) * 2 - 1) * gap * p.cragStep());
            top = Math.max(p.cragTopMin(), Math.min(p.cragTopMax(), top));
            int depth = (int) Math.round(radius * (main ? 1.7 : 1.4 + unit(mix(h + 5)) * 0.9));
            Crag made = new Crag(x, z, top, radius, depth, main, mix(h + 6));
            crags.add(made);
            if (main) {
                aerie = SkyAerie.site(p.aerie(), mix(seed + AERIE_SALT), made, cx, cz, inner, fr);
                if (aerie != null) way = SkyAerie.way(made, aerie);
            } else if (unit(mix(h + 7)) < p.cragLinks()) {
                Link l = new Link(by, made, mix(h + 10));
                if (aerie == null || offLine(l, aerie.x(), aerie.z()) >= aerie.form().reach() + 4) links.add(l);
            }
        }
        Crag m = crags.isEmpty() ? null : crags.get(0);
        int[] nest = m == null ? new int[] {cx, p.cragTopMax(), cz} : SkyShapes.perchNest(m);
        // Breath Thermals: beside the satellite crags, on the side toward the Eyrie, rising from the deck to over the crag.
        List<int[]> thermals = new ArrayList<>();
        int want = p.thermalsMin() + (int) (unit(mix(seed + 3)) * (p.thermalsMax() - p.thermalsMin() + 1));
        for (int i = 1; i < crags.size() && thermals.size() < want; i++) {
            Crag g = crags.get(i);
            int[] at = thermalSpot(g, Math.atan2(cz - g.z(), cx - g.x()), crags, links, aerie, way);
            if (at != null) thermals.add(new int[] {at[0], at[1], g.top() + 4});
        }
        return new Roost(cx, cz, fr, List.copyOf(crags), List.copyOf(links), wind, nest, List.copyOf(thermals), p.nestScalePiles(), p.glassMin(), p.glassMax(), aerie, way);
    }

    /** Where a thermal rises off crag {@code g}'s rim: at bearing {@code to} or the nearest one to it with open sky all the way up; null if none has. */
    private static int[] thermalSpot(Crag g, double to, List<Crag> crags, List<Link> links, SkyAerie.Aerie aerie, Link way) {
        for (int k = 0; k < 24; k++) {
            double a = to + (k % 2 == 0 ? 1 : -1) * ((k + 1) / 2) * Math.PI / 12;
            double rim = SkyShapes.rim(g, a);
            for (int out = 2; out <= 5; out++) {
                int x = g.x() + (int) Math.round(Math.cos(a) * (rim + out)), z = g.z() + (int) Math.round(Math.sin(a) * (rim + out));
                if (open(x, z, crags, links) && (aerie == null || !aerie.near(x, z, 3, 0) && offLine(way, x, z) >= 6)) return new int[] {x, z};
            }
        }
        return null;
    }

    /** Whether no crag or causeway stands over or under the 5 x 5 columns round (x, z): the thermal's three and one to spare. */
    private static boolean open(int x, int z, List<Crag> crags, List<Link> links) {
        for (Crag c : crags)
            for (int i = -2; i <= 2; i++)
                for (int j = -2; j <= 2; j++) if (Math.hypot(x + i - c.x(), z + j - c.z()) <= SkyShapes.rim(c, Math.atan2(z + j - c.z(), x + i - c.x()))) return false;
        for (Link l : links) {
            // a causeway keeps within 3 of its line, and the square's corner lies 2.9 from its middle
            if (offLine(l, x, z) < 6) return false;
        }
        return true;
    }

    /** How far (x, z) lies from the line of causeway {@code l}. */
    private static double offLine(Link l, double x, double z) {
        double dx = l.b().x() - l.a().x(), dz = l.b().z() - l.a().z();
        double t = Math.max(0, Math.min(1, ((x - l.a().x()) * dx + (z - l.a().z()) * dz) / (dx * dx + dz * dz)));
        return Math.hypot(x - l.a().x() - dx * t, z - l.a().z() - dz * t);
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

    /**
     * The Halos nearest the straight way from End (ax, az) to (bx, bz), nearest to it first: at most {@code max}, none
     * farther from it than {@code range}. Pure.
     */
    public static List<Halo> halosAlong(ClusterLattice lattice, Params p, double ax, double az, double bx, double bz, double range, int max) {
        List<Halo> out = new ArrayList<>();
        if (max <= 0 || range <= 0) return out;
        int cell = p.haloCell(), reach = (int) Math.ceil(range / cell) + 1;
        double dx = bx - ax, dz = bz - az, len = Math.hypot(dx, dz);
        int steps = (int) Math.min(64, Math.ceil(len / cell));
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (int k = 0; k <= steps; k++) {
            double f = steps == 0 ? 0 : k / (double) steps;
            int ci = Math.floorDiv((int) Math.floor(ax + dx * f), cell), cj = Math.floorDiv((int) Math.floor(az + dz * f), cell);
            for (int i = ci - reach; i <= ci + reach; i++)
                for (int j = cj - reach; j <= cj + reach; j++) {
                    if (!seen.add((long) i << 32 | j & 0xFFFFFFFFL)) continue;
                    Halo h = halo(lattice, p, i, j);
                    if (h != null && offWay(h.x(), h.z(), ax, az, bx, bz) <= range) out.add(h);
                }
        }
        out.sort(java.util.Comparator.comparingDouble(h -> offWay(h.x(), h.z(), ax, az, bx, bz)));
        return out.size() > max ? new ArrayList<>(out.subList(0, max)) : out;
    }

    /** Distance from (x, z) to the segment from (ax, az) to (bx, bz). */
    static double offWay(double x, double z, double ax, double az, double bx, double bz) {
        double dx = bx - ax, dz = bz - az, l2 = dx * dx + dz * dz;
        double t = l2 <= 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * dx + (z - az) * dz) / l2));
        return Math.hypot(x - ax - dx * t, z - az - dz * t);
    }

    /** Where a trip to a Fixed Star comes out: on the Halo's inner ring, at its spoke. */
    public static int[] haloLanding(Halo h) {
        return SkyShapes.haloLanding(h);
    }

    // ---- columns and biomes ----

    /** What End column (x, z) is in the sky. */
    public static Kind kind(ClusterLattice lattice, Params p, double x, double z) {
        if (roostAt(lattice, p, x, z) != null) return Kind.ROOST;
        if (haloAt(lattice, p, x, z, 0) != null) return Kind.HALO;
        if (SkyMoult.at(lattice, p, x, z, 0) != null) return Kind.MOULT;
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
            v = k == Kind.ROOST ? 0 : k == Kind.HALO ? 1 : k == Kind.MOULT ? 4 : inDomain(lattice, cx, cz) ? 2 : 3;
            keys[slot] = key;
            vals[slot] = (byte) v;
        }
        return switch (v) {
            case 0 -> Biome.HIGH_ROOST;
            case 1 -> Biome.HALO;
            case 4 -> Biome.MOULT;
            case 2 -> y >= p.cradleBottom() ? Biome.WYRM_CRADLE : Biome.STARWARD_SHOALS;
            default -> Biome.STARWARD_SHOALS;
        };
    }

    // ---- cradle rocks and shoal islets ----

    /** A small floating rock: middle, top y, radius, depth; {@code extra}: a Drift Crystal (shoals) or eggs (cradle); {@code head}: the bearing an islet noses along. */
    public record Rock(int x, int z, int top, int radius, int depth, boolean cradle, int extra, double head, long seed) {
        private Rock at(double nx, double nz, double ntop) {
            return new Rock((int) Math.round(nx), (int) Math.round(nz), (int) Math.round(ntop), radius, depth, cradle, extra, head, seed);
        }
    }

    /** The brood rock of Wyrm Cradle cell (i, j), or null. */
    public static Rock cradleRock(ClusterLattice lattice, Params p, int i, int j) {
        long h = hash(lattice.seed(), i, j, CRADLE_SALT);
        if (unit(h) >= p.cradleChance()) return null;
        int cell = p.cradleCell(), m = Math.min(cell / 2 - 1, 12);
        int x = i * cell + m + (int) (unit(mix(h + 1)) * Math.max(1, cell - 2 * m));
        int z = j * cell + m + (int) (unit(mix(h + 2)) * Math.max(1, cell - 2 * m));
        if (!inDomain(lattice, x, z) || nearRoost(lattice, p, x, z, 16) || SkyMoult.at(lattice, p, x, z, 20) != null) return null;
        int r = 7 + (int) (unit(mix(h + 3)) * 4);
        int top = Math.min(436, p.cradleBottom() + 10 + (int) (unit(mix(h + 4)) * 26));
        int eggs = 3 + (int) (unit(mix(h + 5)) * 3);
        return new Rock(x, z, top, r, (int) Math.round(r * 1.5), true, eggs, 0, mix(h + 6));
    }

    /** Farthest an islet's middle lies from its chain's own spot, and with its rim the farthest the chain reaches. */
    static final int CHAIN_SPAN = 72, CHAIN_REACH = CHAIN_SPAN + 33;
    private static final ConcurrentHashMap<Long, List<Rock>> CHAINS = new ConcurrentHashMap<>();

    /**
     * The islets of Starward Shoals cell (i, j): a chain of them, each a short hop from the last, bending as it goes and
     * climbing or sinking a little; empty when the cell has none. One or two large islets among small stepping stones.
     * The first islet and, outside the domains (a Drift Crystal is still inside one), others along it carry crystals.
     * Every islet noses toward the nearest Halo's star, so the Shoals show the way there.
     */
    public static List<Rock> shoals(ClusterLattice lattice, Params p, int i, int j) {
        long key = hash(lattice.seed(), i, j, SHOAL_SALT ^ p.hashCode());
        List<Rock> c = CHAINS.get(key);
        if (c != null) return c;
        if (CHAINS.size() > 16384) CHAINS.clear();
        c = buildChain(lattice, p, i, j);
        CHAINS.putIfAbsent(key, c);
        return c;
    }

    /** How many Halo cells out the Shoals look for a star to nose toward. */
    private static final int STAR_SEEK = 8;

    /** The bearing from End (x, z) to the nearest Halo's star; one bearing for the whole sky where there is none near. */
    static double starward(ClusterLattice lattice, Params p, double x, double z) {
        int cell = p.haloCell(), ci = Math.floorDiv((int) Math.floor(x), cell), cj = Math.floorDiv((int) Math.floor(z), cell);
        Halo best = null;
        double near = Double.MAX_VALUE;
        // ring by ring: a star in ring n + 1 is at least n cells off
        for (int n = 0; n <= STAR_SEEK && near > (n - 1.0) * cell; n++)
            for (int i = -n; i <= n; i++)
                for (int j = -n; j <= n; j += Math.abs(i) == n ? 1 : 2 * n) {
                    Halo h = halo(lattice, p, ci + i, cj + j);
                    if (h == null || Math.hypot(h.x() - x, h.z() - z) >= near) continue;
                    near = Math.hypot(h.x() - x, h.z() - z);
                    best = h;
                }
        return best == null ? unit(mix(lattice.seed() ^ SHOAL_SALT)) * Math.PI * 2 : Math.atan2(best.z() - z, best.x() - x);
    }

    /** How many Shoals cells one crowded or empty stretch of the sky measures. */
    private static final double STRETCH = 5.5;

    /** How crowded the Shoals are round cell (i, j): under 1 in the open stretches between them, over it where they gather. */
    static double crowd(ClusterLattice lattice, Params p, int i, int j) {
        double n = SkyShapes.noise(lattice.seed() ^ SHOAL_SALT, i / STRETCH, j / STRETCH);
        return 1 + p.shoalDrift() * Math.max(-1, Math.min(1, (n - 0.5) * 3.2));
    }

    private static List<Rock> buildChain(ClusterLattice lattice, Params p, int i, int j) {
        long h = hash(lattice.seed(), i, j, SHOAL_SALT);
        if (unit(h) >= p.shoalChance() * crowd(lattice, p, i, j)) return List.of();
        int cell = p.shoalCell();
        double mx = i * cell + unit(mix(h + 1)) * cell, mz = j * cell + unit(mix(h + 2)) * cell;
        int n = p.shoalChainMin() + (int) (unit(mix(h + 3)) * (p.shoalChainMax() - p.shoalChainMin() + 1));
        int big = (int) (unit(mix(h + 4)) * n), big2 = unit(mix(h + 5)) < 0.4 ? (big + 2 + (int) (unit(mix(h + 6)) * 3)) % n : -1;
        double a = unit(mix(h + 7)) * Math.PI * 2, bend = (unit(mix(h + 8)) - 0.5) * 1.2;
        double top = p.shoalTopMin() + unit(mix(h + 9)) * (p.shoalTopMax() - p.shoalTopMin()), star = starward(lattice, p, mx, mz);
        // walk back half the chain first, so it lies round its own spot
        double x = mx - Math.cos(a) * n * 5, z = mz - Math.sin(a) * n * 5;
        List<Rock> out = new ArrayList<>(n);
        Rock last = null;
        for (int k = 0; k < n; k++) {
            long q = mix(h + 100 + k);
            int r = k == big ? 7 + (int) (unit(q) * 4) : k == big2 ? 5 + (int) (unit(q) * 3) : 3 + (int) (unit(q) * unit(mix(q + 7)) * 4);
            double gap = p.shoalGapMin() + unit(mix(q + 1)) * (p.shoalGapMax() - p.shoalGapMin());
            Rock next = new Rock(0, 0, 0, r, 0, false, 0, star + (unit(mix(q + 8)) - 0.5) * 0.3, mix(q + 6)).at(x, z, top);
            if (last != null) {
                a += bend * 0.5 + (unit(mix(q + 2)) - 0.5) * 2.2;
                double far = SkyShapes.reach(last, a) + SkyShapes.reach(next, a + Math.PI) + gap;
                x += Math.cos(a) * far;
                z += Math.sin(a) * far;
                next = next.at(x, z, top);
                // long stones met at an angle lie nearer than their reaches say: out until the hop is there
                double[] hop = SkyShapes.hop(last, next);
                for (int n1 = 0; n1 < 24 && hop[0] < p.shoalGapMin(); n1++) {
                    x += Math.cos(a);
                    z += Math.sin(a);
                    next = next.at(x, z, top);
                    hop = SkyShapes.hop(last, next);
                }
                // and from rim to rim, whatever nose or tail faces the other
                top += SkyShapes.isletTop(last, (int) hop[1], (int) hop[2]) - SkyShapes.isletTop(next, (int) hop[3], (int) hop[4]) + (unit(mix(q + 3)) - 0.45) * gap * 0.9;
            }
            top = Math.max(p.shoalTopMin(), Math.min(p.shoalTopMax(), top));
            next = next.at(x, z, top);
            last = next;
            if (Math.hypot(x - mx, z - mz) > CHAIN_SPAN) break;
            int ix = (int) Math.round(x), iz = (int) Math.round(z);
            if (nearRoost(lattice, p, ix, iz, 16) || haloAt(lattice, p, ix, iz, 16) != null || SkyMoult.at(lattice, p, ix, iz, 24) != null
                    || SkyGreat.at(lattice, p, ix, iz, (int) Math.ceil(SkyShapes.farthest(next)) + p.shoalGapMin()) != null) continue;
            boolean crystal = (out.isEmpty() || k == big || unit(mix(q + 4)) < p.shoalCrystal()) && !inDomain(lattice, ix, iz);
            out.add(new Rock(ix, iz, next.top(), r, (int) Math.round(r * (1.2 + unit(mix(q + 5)) * 0.8)) + 1, false, crystal ? 1 : 0, next.head(), next.seed()));
        }
        return List.copyOf(out);
    }

    /** The radius {@link #landmarks} gives the Elder Perch's nest: a perch as it is, not an island to look for one on. */
    public static final int NEST = 1;

    /**
     * The sky islands with room for a dragon to circle and perch on, whose middle lies within {@code range} of End (x, z):
     * {x, top y, z, radius} each (crags, the Elder Perch's nest with radius {@link #NEST}, Halos, a Moult's broken needles, brood rocks and the larger islets).
     */
    public static List<int[]> landmarks(ClusterLattice lattice, Params p, double x, double z, int range) {
        List<int[]> out = new ArrayList<>();
        if (nearRoost(lattice, p, x, z, range)) {
            int e = lattice.settings().endScale();
            Roost r = roost(lattice, p, lattice.nearestCluster(x / e, z / e));
            for (Crag c : r.crags()) if (c.radius() >= 9) landmark(out, x, z, range, c.x(), c.top(), c.z(), c.radius());
            if (!r.crags().isEmpty()) landmark(out, x, z, range, r.nest()[0], r.nest()[1], r.nest()[2], NEST);
        }
        int mc = p.moult().cell();
        for (int i = Math.floorDiv((int) Math.floor(x) - range, mc); i <= Math.floorDiv((int) Math.floor(x) + range, mc); i++)
            for (int j = Math.floorDiv((int) Math.floor(z) - range, mc); j <= Math.floorDiv((int) Math.floor(z) + range, mc); j++) {
                SkyMoult.Moult m = SkyMoult.moult(lattice, p, i, j);
                if (m != null) for (int[] s : m.seats()) landmark(out, x, z, range, s[0], s[1], s[2], s[3]);
            }
        int gc = p.great().cell();
        for (int i = Math.floorDiv((int) Math.floor(x) - range, gc); i <= Math.floorDiv((int) Math.floor(x) + range, gc); i++)
            for (int j = Math.floorDiv((int) Math.floor(z) - range, gc); j <= Math.floorDiv((int) Math.floor(z) + range, gc); j++) {
                SkyGreat.Great g = SkyGreat.great(lattice, p, i, j);
                if (g != null) landmark(out, x, z, range, g.flat()[0], g.flat()[1], g.flat()[2], SkyGreat.FLAT_R);
            }
        int[] cells = {p.haloCell(), p.cradleCell(), p.shoalCell()};
        for (int k = 0; k < 3; k++) {
            int cell = cells[k], reach = range + (k == 2 ? CHAIN_REACH : 0);
            for (int i = Math.floorDiv((int) Math.floor(x) - reach, cell); i <= Math.floorDiv((int) Math.floor(x) + reach, cell); i++)
                for (int j = Math.floorDiv((int) Math.floor(z) - reach, cell); j <= Math.floorDiv((int) Math.floor(z) + reach, cell); j++) {
                    if (k == 0) {
                        Halo h = halo(lattice, p, i, j);
                        if (h != null) landmark(out, x, z, range, h.x(), h.y(), h.z(), 48);
                    } else if (k == 1) {
                        Rock r = cradleRock(lattice, p, i, j);
                        if (r != null) landmark(out, x, z, range, r.x(), r.top(), r.z(), r.radius());
                    } else for (Rock r : shoals(lattice, p, i, j)) if (r.radius() >= 6) landmark(out, x, z, range, r.x(), r.top(), r.z(), r.radius());
                }
        }
        return out;
    }

    /** The nearest brood rock in the Wyrm Cradle cells round End (x, z), {x, top y, z, radius}, or null. */
    public static int[] broodNear(ClusterLattice lattice, Params p, double x, double z) {
        int cell = p.cradleCell(), ci = Math.floorDiv((int) Math.floor(x), cell), cj = Math.floorDiv((int) Math.floor(z), cell);
        Rock best = null;
        for (int i = ci - 1; i <= ci + 1; i++)
            for (int j = cj - 1; j <= cj + 1; j++) {
                Rock r = cradleRock(lattice, p, i, j);
                if (r != null && (best == null || Math.hypot(r.x() - x, r.z() - z) < Math.hypot(best.x() - x, best.z() - z))) best = r;
            }
        return best == null || Math.hypot(best.x() - x, best.z() - z) > cell ? null : new int[] {best.x(), best.top(), best.z(), best.radius()};
    }

    private static void landmark(List<int[]> out, double x, double z, int range, int lx, int top, int lz, int radius) {
        if (Math.hypot(lx - x, lz - z) <= range) out.add(new int[] {lx, top, lz, radius});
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
                out.add(new SkyShapes.CragShape(c, r, p.dressing()));
            }
            for (Link k : r.links()) addLink(out, k, x0, z0);
            if (r.aerie() != null) {
                addLink(out, r.way(), x0, z0);
                SkyAerie.Aerie a = r.aerie();
                int reach = a.form().reach() + 3;
                if (a.x() + reach >= x0 && a.x() - reach <= x1 && a.z() + reach >= z0 && a.z() - reach <= z1) out.add(new SkyAerie.AerieShape(a));
            }
        }
        // the Halo
        int hc = p.haloCell();
        for (int i = Math.floorDiv(x0 - p.haloRadius(), hc); i <= Math.floorDiv(x1 + p.haloRadius(), hc); i++)
            for (int j = Math.floorDiv(z0 - p.haloRadius(), hc); j <= Math.floorDiv(z1 + p.haloRadius(), hc); j++) {
                Halo h = halo(lattice, p, i, j);
                if (h == null) continue;
                int reach = HALO_REACH;
                if (h.x() + reach < x0 || h.x() - reach > x1 || h.z() + reach < z0 || h.z() - reach > z1) continue;
                out.add(new SkyShapes.HaloShape(h, p.dressing()));
                SkyObservatory.Observatory o = SkyObservatory.at(p.observatory(), h);
                int near = SkyObservatory.R;
                if (o != null && h.x() + near >= x0 && h.x() - near <= x1 && h.z() + near >= z0 && h.z() - near <= z1) out.add(new SkyObservatory.ObservatoryShape(o));
            }
        SkyMoult.Moult moult = SkyMoult.at(lattice, p, x0 + 8, z0 + 8, 12);
        if (moult != null) out.add(new SkyMoult.MoultShape(moult));
        int gc = p.great().cell();
        for (int i = Math.floorDiv(x0 - SkyGreat.REACH, gc); i <= Math.floorDiv(x1 + SkyGreat.REACH, gc); i++)
            for (int j = Math.floorDiv(z0 - SkyGreat.REACH, gc); j <= Math.floorDiv(z1 + SkyGreat.REACH, gc); j++) {
                SkyGreat.Great g = SkyGreat.great(lattice, p, i, j);
                if (g == null) continue;
                if (Math.hypot(g.x() - x0 - 8, g.z() - z0 - 8) < g.length() * 1.1 + 12) out.add(new SkyGreat.GreatShape(g, p.dressing()));
                for (Rock r : SkyGreat.stones(p, g)) addRock(out, r, p, x0, z0);
            }
        // cradle rocks and shoal islets
        int cc = p.cradleCell();
        for (int i = Math.floorDiv(x0 - 24, cc); i <= Math.floorDiv(x1 + 24, cc); i++)
            for (int j = Math.floorDiv(z0 - 24, cc); j <= Math.floorDiv(z1 + 24, cc); j++) addRock(out, cradleRock(lattice, p, i, j), p, x0, z0);
        SkyWays.addNear(out, lattice, p, x0, z0);
        SkyStairs.addNear(out, lattice, p, x0, z0);
        int sc = p.shoalCell();
        for (int i = Math.floorDiv(x0 - CHAIN_REACH, sc); i <= Math.floorDiv(x1 + CHAIN_REACH, sc); i++)
            for (int j = Math.floorDiv(z0 - CHAIN_REACH, sc); j <= Math.floorDiv(z1 + CHAIN_REACH, sc); j++) {
                for (Rock r : shoals(lattice, p, i, j)) addRock(out, r, p, x0, z0);
                SkyRuins.Ruin u = SkyRuins.ruin(lattice, p, i, j);
                int reach = SkyRuins.R;
                if (u != null && u.x() + reach >= x0 && u.x() - reach <= x1 && u.z() + reach >= z0 && u.z() - reach <= z1) out.add(new SkyRuins.RuinShape(u));
            }
        return out;
    }

    /** How far a Halo's outermost ring can reach from its star, blocks. */
    static final int HALO_REACH = 58;

    private static void addLink(List<SkyShapes.Shape> out, Link k, int x0, int z0) {
        if (Math.max(k.a().x(), k.b().x()) + 4 < x0 || Math.min(k.a().x(), k.b().x()) - 4 > x0 + 15
                || Math.max(k.a().z(), k.b().z()) + 4 < z0 || Math.min(k.a().z(), k.b().z()) - 4 > z0 + 15) return;
        out.add(new SkyShapes.LinkShape(k));
    }

    private static void addRock(List<SkyShapes.Shape> out, Rock r, Params p, int x0, int z0) {
        if (r == null) return;
        int rr = r.cradle() ? r.radius() + 13 : (int) Math.ceil(SkyShapes.farthest(r)) + (r.radius() >= 6 ? 14 : 1);
        if (r.x() + rr < x0 || r.x() - rr > x0 + 15 || r.z() + rr < z0 || r.z() - rr > z0 + 15) return;
        out.add(new SkyShapes.RockShape(r, p.dressing()));
    }

    /** A Breath Thermal: 3 x 3 column centred on (x, z), from {@code bottom} to {@code top}. */
    public static boolean inThermal(int[] t, double x, double z) {
        return Math.abs(x - (t[0] + 0.5)) <= 1.5 && Math.abs(z - (t[1] + 0.5)) <= 1.5;
    }
}
