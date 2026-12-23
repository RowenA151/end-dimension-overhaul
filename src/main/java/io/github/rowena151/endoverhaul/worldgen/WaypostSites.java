package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.TerrainShapeConfig;
import io.github.rowena151.endoverhaul.config.WaypostConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.structure.WaypostLayout;
import io.github.rowena151.endoverhaul.terrain.Ribbons;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the Wayposts stand (Ribbons landmark, change plan Dec 21): at most one per {@code waypost.spacing} square, at a
 * crossing, where a strip of the Ribbons' lower layer and one of the upper layer both run under the whole footprint
 * with room for a walker between them. Seed maths only (the Ribbons as world gen builds them,
 * {@link TallTerrainDensity#ribbonColumn}, and the First wells' seeded sites), cached per square, so world gen on any
 * thread, the structure placement, /locate and the First-sight trip all agree without loading a chunk. The Ribbons
 * already thin away round every other structure and well, so a crossing is always clear of them.
 */
public final class WaypostSites {
    private WaypostSites() {}

    private static final long SALT = 0x3C6EF372FE94F82BL;

    /**
     * One Waypost: its square (i, j), the tower's middle column (x, z), the lower strip's walk y ({@code floor}, the
     * stair's foot) and the upper strip's walk y over the middle, which wall the bottom door is in (0..3: north, east,
     * south, west), where a trip lands (on the upper walk, outside the upper door), and the First well the lantern's rod
     * points to (absent: none within {@code waypost.wellRange}).
     */
    public record Site(int i, int j, int x, int z, int floor, int upper, int door, int landX, int landZ, boolean hasWell, int wellX, int wellZ) {
        public int chunkX() {
            return x >> 4;
        }

        public int chunkZ() {
            return z >> 4;
        }

        public double distance(double px, double pz) {
            return Math.hypot(px - x, pz - z);
        }

        /** The tower's plan. */
        public WaypostLayout layout(int lift) {
            return new WaypostLayout(door, upper - floor, lift);
        }

        /** The First-sight star's id: the tower's place. */
        public long id() {
            long h = (long) x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL + 0x5A17_0B05L;
            h = (h ^ (h >>> 31)) * 0xBF58476D1CE4E5B9L;
            return h ^ (h >>> 29);
        }
    }

    /** The numbers the search uses (the config's, or a test's). */
    public record Params(int spacing, double window, int step, double chance, int minGap, int minRise, int maxRise, int maxStep, int lift) {
        public static Params config() {
            return new Params(WaypostConfig.spacingChunks() * 16, WaypostConfig.searchShare(), WaypostConfig.searchStep(), WaypostConfig.chance(),
                    WaypostConfig.minGap(), WaypostConfig.minRise(), WaypostConfig.maxRise(), WaypostConfig.maxStep(), WaypostConfig.lanternLift());
        }
    }

    /** The ribbons over an End column as world gen builds them ({@code out} is cleared first). */
    public interface Columns {
        void column(int x, int z, Ribbons.Column out);
    }

    /** The two strips over a column: the lower walk's y and top, the upper's underside and walk y; null unless both run there. */
    static int[] strips(Ribbons.Column c) {
        int lo = -1, hi = -1;
        for (int k = 0; k < c.layers; k++) {
            if (c.loose[k]) continue;
            if (lo < 0 || c.top[k] < c.top[lo]) {
                hi = lo;
                lo = k;
            } else if (hi < 0 || c.top[k] > c.top[hi]) hi = k;
        }
        if (lo < 0 || hi < 0) return null;
        return new int[] {(int) Math.ceil(c.top[lo]), (int) Math.floor(c.bottom[hi]), (int) Math.ceil(c.top[hi])};
    }

    private record Key(long seed, int i, int j) {}

    private static final ConcurrentHashMap<Key, Optional<Site>> CACHE = new ConcurrentHashMap<>();

    /** Drops the cached squares (a new world, or changed config in tests). */
    public static void clearCache() {
        CACHE.clear();
    }

    /** The Waypost of square (i, j) of the seed's End, if it has one. Cached; thread safe. */
    public static Optional<Site> site(ClusterLattice l, int i, int j) {
        if (!WaypostConfig.enabled() || !TerrainShapeConfig.ribbons().enabled()) return Optional.empty();
        if (CACHE.size() > 16384) CACHE.clear();
        Key k = new Key(l.seed(), i, j);
        Optional<Site> s = CACHE.get(k);
        if (s != null) return s;
        Ribbons r = Ribbons.of(l.seed(), TerrainShapeConfig.ribbons());
        double e = l.settings().endScale();
        Params p = Params.config();
        // Only in the Ribbon biome (the structure's biome tag, asked at the quart the tower's middle is in): biomes follow
        // noise, so a Grove patch or a well's Margin can lie over the strips, and a site there was refused by its biome
        // and never built while /locate and the eyes still led to it (Dec 21, seed 123456789).
        Columns cols = (x, z, out) -> {
            if (EndBiomes.zone(l, (x & ~3) + 2, (z & ~3) + 2) != io.github.rowena151.endoverhaul.lattice.EndZones.Zone.RIBBON) out.clear();
            else TallTerrainDensity.ribbonColumn(l, x, z, out);
        };
        s = Optional.ofNullable(find(l.seed(), r, (x, z) -> l.pastAnyEdge(x / e, z / e), cols, p, i, j));
        if (s.isPresent() && WaypostConfig.wellRange() > 0) {
            Site t = s.get();
            Optional<FirstWellSites.Site> w = FirstSites.nearestSite(l, t.x(), t.z(), WaypostConfig.wellRange());
            if (w.isPresent())
                s = Optional.of(new Site(t.i(), t.j(), t.x(), t.z(), t.floor(), t.upper(), t.door(), t.landX(), t.landZ(), true, w.get().x(), w.get().z()));
        }
        Optional<Site> was = CACHE.putIfAbsent(k, s);
        return was != null ? was : s;
    }

    /** The Waypost whose tower stands in End chunk (cx, cz), if any. */
    public static Optional<Site> inChunk(ClusterLattice l, int cx, int cz) {
        int n = WaypostConfig.spacingChunks();
        return site(l, Math.floorDiv(cx, n), Math.floorDiv(cz, n)).filter(s -> s.chunkX() == cx && s.chunkZ() == cz);
    }

    /** Every Waypost within {@code radius} End blocks of (x, z), nearest first. */
    public static List<Site> near(ClusterLattice l, double x, double z, double radius) {
        List<Site> out = new ArrayList<>();
        if (radius <= 0) return out;
        int span = WaypostConfig.spacingChunks() * 16;
        for (int i = (int) Math.floor((x - radius) / span); i <= (int) Math.floor((x + radius) / span); i++)
            for (int j = (int) Math.floor((z - radius) / span); j <= (int) Math.floor((z + radius) / span); j++)
                site(l, i, j).filter(s -> s.distance(x, z) <= radius).ifPresent(out::add);
        out.sort(java.util.Comparator.comparingDouble(s -> s.distance(x, z)));
        return out;
    }

    /** How far past the nearest domain's edge (Overworld blocks) an End column lies. */
    public interface Past {
        double past(int x, int z);
    }

    /**
     * The search for square (i, j), pure: a seeded roll, then a grid over the middle {@code window} of the square, nearest
     * its middle first; each point where the raw strips of both layers run is checked with {@code cols} (the ribbons as
     * built) over the whole footprint. Null when the square has no crossing, or its roll fails.
     */
    public static Site find(long seed, Ribbons r, Past past, Columns cols, Params p, int i, int j) {
        if (unit(seed, i, j, 0) >= p.chance()) return null;
        int span = p.spacing(), half = (int) (span * p.window() / 2), step = Math.max(2, p.step());
        int mx = i * span + span / 2, mz = j * span + span / 2;
        List<int[]> pts = new ArrayList<>();
        Ribbons.Column c = new Ribbons.Column();
        for (int dx = -half; dx <= half; dx += step)
            for (int dz = -half; dz <= half; dz += step) {
                int x = mx + dx, z = mz + dz;
                if (!r.mayHold(x, z)) continue;
                r.column(x, z, past.past(x, z), c);
                if (c.strips() >= 2) pts.add(new int[] {x, z, dx * dx + dz * dz});
            }
        if (pts.isEmpty()) return null;
        pts.sort(java.util.Comparator.<int[]>comparingInt(a -> a[2]).thenComparingInt(a -> a[0]).thenComparingInt(a -> a[1]));
        int door = (int) (unit(seed, i, j, 1) * 4);
        int tried = 0;
        for (int[] pt : pts) {
            if (++tried > 64) break;
            Site s = check(cols, p, i, j, pt[0], pt[1], door, c);
            if (s != null) return s;
        }
        return null;
    }

    /** Blocks out from the tower's middle a door's strip should run on for, so the way from it does not end at once in the void. */
    private static final int RUN_ON = 9;

    /** The footprint check at (x, z): both strips under every sampled column, level enough, room between. */
    static Site check(Columns cols, Params p, int i, int j, int x, int z, int door, Ribbons.Column c) {
        cols.column(x, z, c);
        int[] mid = strips(c);
        if (mid == null) return null;
        int floor = mid[0], upper = mid[2];
        if (upper - floor > p.maxRise() || upper - floor < p.minRise()) return null;
        for (int dx = -2; dx <= 2; dx += 2)
            for (int dz = -2; dz <= 2; dz += 2) {
                if (dx == 0 && dz == 0) continue;
                cols.column(x + dx, z + dz, c);
                int[] s = strips(c);
                if (s == null) return null;
                if (Math.abs(s[0] - floor) > p.maxStep() || Math.abs(s[2] - upper) > p.maxStep()) return null;
                if (s[1] - s[0] < p.minGap()) return null;
            }
        if (mid[1] - floor < p.minGap()) return null;
        // the doors: the seeded wall first, then round, until both open onto their strip's walk; first where it also runs on from there
        for (int t = 0; t < 8; t++) {
            int d = (door + t) & 3, far = t < 4 ? RUN_ON : 4;
            WaypostLayout plan = new WaypostLayout(d, upper - floor, p.lift());
            int[] lo = plan.lowerDoor(), up = plan.upperDoor();
            boolean ok = true;
            for (int r = 3; r <= far && ok; r++) {
                cols.column(x + lo[0] * r, z + lo[1] * r, c);
                ok = hasWalk(c, floor, p.maxStep());
                cols.column(x + up[0] * r, z + up[1] * r, c);
                ok &= hasWalk(c, floor + plan.upperSill() + 1, p.maxStep() + 1);
            }
            if (ok) return new Site(i, j, x, z, floor, upper, d, x + up[0] * 4, z + up[1] * 4, false, 0, 0);
        }
        return null;
    }

    /** Whether a strip's walk (its top's y) lies within {@code tol} of {@code y} over this column. */
    static boolean hasWalk(Ribbons.Column c, int y, int tol) {
        for (int k = 0; k < c.layers; k++)
            if (!c.loose[k] && Math.abs((int) Math.ceil(c.top[k]) - y) <= tol) return true;
        return false;
    }

    /** The walk (a walker's feet) of the strip over End column (x, z) that lies nearest {@code y}, at most {@code tol} off; empty without one. Seed maths, thread safe. */
    public static java.util.OptionalInt walk(ClusterLattice l, int x, int z, int y, int tol) {
        Ribbons.Column c = new Ribbons.Column();
        TallTerrainDensity.ribbonColumn(l, x, z, c);
        int best = Integer.MAX_VALUE;
        for (int k = 0; k < c.layers; k++) {
            int h = (int) Math.ceil(c.top[k]);
            if (!c.loose[k] && Math.abs(h - y) <= tol && Math.abs(h - y) < Math.abs((long) best - y)) best = h;
        }
        return best == Integer.MAX_VALUE ? java.util.OptionalInt.empty() : java.util.OptionalInt.of(best);
    }

    static double unit(long seed, int i, int j, int salt) {
        long h = seed ^ SALT ^ (i * 0x9E3779B97F4A7C15L) ^ (j * 0xC2B2AE3D27D4EB4FL) ^ (salt * 0x165667B19E3779F9L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 11) * 0x1.0p-53;
    }
}
