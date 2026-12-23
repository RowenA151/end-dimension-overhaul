package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.terrain.CellCache;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * The small cave biomes cut into the End's noise ({@code endoverhaul:cave_biomes}; the router takes the min of it and
 * the islands): each {@link CaveSites} chamber and its shaft to the surface. A chamber block is cut only where the
 * uncarved island ({@code island}) is solid {@code caveBiomes.floorThickness} under it (so the floor rises where the
 * island's underside does) and {@code roofThickness} over it (so the roof sinks where the island's top does), so a chamber never opens to the void below or holes the top; the shaft is
 * the one way in.
 *
 * <p>Thread safe: the sites are pure and cached per lattice; the island is read through the caves' per-thread column
 * cache. Never touches a level.
 */
public record CaveBiomeDensity(DensityFunction island) implements CellFold {
    public static final MapCodec<CaveBiomeDensity> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("island").forGetter(CaveBiomeDensity::island)).apply(i, CaveBiomeDensity::new));
    public static final KeyDispatchDataCodec<CaveBiomeDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private static final ConcurrentHashMap<ClusterLattice, CaveSites> SITES = new ConcurrentHashMap<>();

    /** The cave biome sites of a lattice (the active world's, as world gen and the biome source see them). */
    public static CaveSites sites(ClusterLattice l) {
        return of(l).sites;
    }

    /** The Deep Breach's kind index in {@link #sites}{@code (l)}, or -1 (looked up once, not by name per block). */
    public static int breachIndex(ClusterLattice l) {
        return of(l).breach;
    }

    /** {@code l}'s own entry, never re-read from {@link #last}: another thread may have asked for another lattice since. */
    private static Last of(ClusterLattice l) {
        Last c = last;
        if (c != null && c.lattice == l) return c;
        if (SITES.size() > 8) SITES.clear();
        CaveSites s = SITES.computeIfAbsent(l, CaveBiomeDensity::make);
        last = c = new Last(l, s, new IslandRock(l), kindIndex(s, io.github.rowena151.endoverhaul.under.UnderBiomes.DEEP_BREACH));
        return c;
    }

    /** Forgets every lattice's sites ({@link WorldGenCaches}); a thread's columns go with them, being kept by the sites they came from. */
    static void clearCaches() {
        SITES.clear();
        last = null;
    }

    /** The last lattice asked for and its sites (perf pass: one volatile read per block instead of a map look-up). */
    private record Last(ClusterLattice lattice, CaveSites sites, IslandRock rock, int breach) {}

    private static volatile Last last;

    /**
     * A coarse look at where land lies, shared by every kind: heights on a {@link #STEP} grid, a tile at a time. Most
     * spots a site tries are open void, and an exact height costs far more than this look-up, so /locate and the arena
     * planner, which ask for many new cells, need it.
     */
    private static final class BigLand {
        private static final int STEP = 32, TILE = 8;
        /** Land this high at a corner may hold a host in its square: islands slope up to a host's height from here. */
        private static final double SHORE = 0;
        private final CellCache<boolean[]> tiles;

        BigLand(ClusterLattice l) {
            tiles = new CellCache<>(32768, (tx, tz) -> {
                boolean[] t = new boolean[TILE * TILE];
                for (int i = 0; i < TILE; i++)
                    for (int j = 0; j < TILE; j++) t[i * TILE + j] = ClusterIslandsDensity.height(l, (tx * TILE + i) * STEP, (tz * TILE + j) * STEP) > SHORE;
                return t;
            });
        }

        private boolean corner(int i, int j) {
            return tiles.get(Math.floorDiv(i, TILE), Math.floorDiv(j, TILE))[Math.floorMod(i, TILE) * TILE + Math.floorMod(j, TILE)];
        }

        /** Whether any corner of the square that holds End (x, z) is land. */
        boolean near(int x, int z) {
            int i = Math.floorDiv(x, STEP), j = Math.floorDiv(z, STEP);
            return corner(i, j) || corner(i + 1, j) || corner(i, j + 1) || corner(i + 1, j + 1);
        }
    }

    /** Whether a tree or giant cap at End block (x, z) that reaches {@code reach} sideways would roof a cave biome's way in. */
    public static boolean roofsMouth(ClusterLattice l, int x, int z, int reach) {
        return sites(l).nearMouth(x, z, reach + UnderConfig.mouthTreeClearance());
    }

    /** How far over the island's own top a hill (a mesa, a fin) may rise, and the gap under rock past which that hangs over the ground (a stacked island: 8 at least) instead of standing on it. */
    private static final int HILL = 96, GAP = 6;

    /** The planned top of the ground at (x, z), hills included, from the seed alone; NaN where there is no island. Shears and terraces may leave the real one a few blocks off. */
    public static double ground(ClusterLattice l, int x, int z) {
        double[] span = of(l).rock.span(x, z);
        if (span == null) return Double.NaN;
        double top = span[1];
        for (int y = (int) Math.floor(top) + 1; y <= top + GAP && y <= span[1] + HILL; y++)
            if (TallTerrainDensity.INSTANCE.compute(new SinglePointContext(x, y, z)) > 0) top = y;
        return top;
    }

    /** Index of a kind by its biome id in {@link #sites}, or -1. */
    public static int kindIndex(CaveSites s, String id) {
        for (int i = 0; i < s.kinds().size(); i++) if (s.kinds().get(i).id().equals(id)) return i;
        return -1;
    }

    private static CaveSites make(ClusterLattice l) {
        BigLand land = new BigLand(l);
        IslandRock rock = new IslandRock(l);
        return new CaveSites(l.seed(), UnderConfig.caveKinds(), new CaveSites.Probe() {
            @Override
            public double chance(CaveSites.Kind kind, int x, int z, double r) {
                return siteChance(l, land, kind, x, z, r);
            }

            @Override
            public int[] fit(CaveSites.Kind kind, int x, int z, double r, int floor, int h) {
                return kind.breach() != null ? new int[] {floor, h} : room(rock, kind, x, z, r, floor, h); // a breach's keel brings its own rock
            }
        }, UnderConfig.caveSiteTries());
    }

    private static double siteChance(ClusterLattice l, BigLand land, CaveSites.Kind kind, int x, int z, double r) {
        if (!land.near(x, z)) return 0;
        // the island first: big ones cover about 1% of the End, so nearly every spot tried ends here
        double least = EndOverhaulConfig.cavesMinIslandHeight(), rim = least + UnderConfig.caveHostRimHeightExtra();
        if (ClusterIslandsDensity.height(l, x, z) < least + UnderConfig.caveHostHeightExtra()) return 0;
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            if (ClusterIslandsDensity.height(l, (int) (x + Math.cos(a) * r), (int) (z + Math.sin(a) * r)) < rim) return 0;
        }
        double c = UnderConfig.caveChance(kind.id(), EndBiomes.zone(l, x, z));
        if (c <= 0) return 0;
        // a breach's forced keel would break an Inverted Shelf's hanging range
        if (kind.breach() != null && EndBiomes.invertedDepth(l, x, z) > 0) return 0;
        if (EndZones.nearEyrie(l, x, z, UnderConfig.caveEyrieClearance() + r)) return 0;
        int e = l.settings().endScale();
        Cluster cl = l.nearestCluster(x / (double) e, z / (double) e);
        for (var sat : cl.satellites())
            if (Math.hypot(sat.x() * (double) e - x, sat.z() * (double) e - z) < UnderConfig.caveSatelliteClearance() + r) return 0;
        for (var d : l.domainsAround(x / (double) e, z / (double) e)) // a wild dragon's nest: its small island is its own
            if (d.wild() != 0 && Math.hypot(d.centerX() * (double) e - x, d.centerZ() * (double) e - z) < UnderConfig.caveWildNestClearance() + r) return 0;
        Cluster dom = EndZones.domainCluster(l, x / (double) e, z / (double) e);
        if (dom != null && dom.domainRadius() > 0) c *= UnderConfig.caveRimWeight(kind.id(), dom.distance(x / (double) e, z / (double) e) / dom.domainRadius());
        if (c <= 0) return 0;
        // clear of what stands on the island: its way in would hole a floor, or be buried
        double reach = kind.breach() != null ? kind.reach() : r;
        int clear = (int) Math.ceil(reach) + (kind.breach() != null ? UnderConfig.breachStructureClearance() : UnderConfig.caveStructureClearance());
        int wells = kind.id().equals(UnderConfig.HEART.id()) ? Math.max(clear, UnderConfig.heartWellClearance()) : clear;
        if (TallTerrainDensity.wellDistance(l, x, z, wells) < wells) return 0;
        if (TallTerrainDensity.structureDistance(l, x, z, clear) < clear) return 0;
        if (TallTerrainDensity.spireDistance(l, x, z) < clear) return 0;
        return c;
    }

    /** The share of a room's half-widths out to which its island is looked at: past it the wall comes down anyway. */
    private static final double LOOK = 0.85;

    /**
     * The room the island holds at a spot: a dome is cut only where rock reaches {@code caveFloorThickness} under its floor
     * and {@code caveRoofThickness} over its roof ({@link #compute}). So the floor lies over the island's underside and
     * the dome under its top all across the room, moved no further from the drawn ones than that takes; null where
     * the kind's own range has no such room (Dec 21, seed -42: a Lantern Hollow mostly uncut; Dec 22: a Crystal Hollow
     * whose tree hung under its island, a Heart Hollow with a pillar through its cradle).
     */
    private static int[] room(IslandRock rock, CaveSites.Kind kind, int x, int z, double r, int floor, int h) {
        double rx = r * LOOK, rz = r * kind.zScale() * LOOK, low = kind.floorMin();
        int w = IslandRock.WIDE, thick = UnderConfig.caveFloorThickness() + UnderConfig.caveFloorSlack(), over = UnderConfig.caveRoofThickness() + UnderConfig.caveRoofSlack();
        java.util.List<double[]> tops = new java.util.ArrayList<>(); // {highest the dome may reach there, the dome's height there as a share}
        double[] middle = rock.span(x, z); // always: a small room may hold none of the cells' corners
        if (middle == null) return null;
        low = Math.max(low, middle[0] + thick);
        tops.add(new double[] {middle[1] - over, 1});
        for (int cx = Math.floorDiv((int) (x - rx), w) * w; cx <= x + rx + w; cx += w)
            for (int cz = Math.floorDiv((int) (z - rz), w) * w; cz <= z + rz + w; cz += w) {
                double ax = (cx - x) / rx, az = (cz - z) / rz, q = ax * ax + az * az;
                if (q > 1) continue;
                double[] span = rock.span(cx, cz);
                if (span == null) return null;
                low = Math.max(low, span[0] + thick);
                tops.add(new double[] {span[1] - over, Math.sqrt(1 - q * LOOK * LOOK)});
            }
        int least = (int) Math.ceil(low);
        floor = Math.max(floor, least);
        int fits = tallest(tops, floor, h);
        if (fits < h) {
            floor = Math.max(least, floor - (h - fits));
            h = tallest(tops, floor, h);
        }
        return floor > kind.floorMax() || h < kind.hMin() ? null : new int[] {floor, h};
    }

    private static int tallest(java.util.List<double[]> tops, int floor, int h) {
        double most = h;
        for (double[] t : tops) most = Math.min(most, (t[0] - floor) / t[1]);
        return (int) Math.floor(most);
    }

    /**
     * The lowest open y of a domed site's chamber in column (x, z): its planned floor or, where the floor rises with the
     * island's underside ({@link #compute}), the first air over it; MIN_VALUE where the column is uncut. For features:
     * reads only that column.
     */
    public static int openFloor(net.minecraft.world.level.WorldGenLevel level, CaveSites.Site s, int x, int z, net.minecraft.core.BlockPos.MutableBlockPos m) {
        int roof = (int) Math.floor(CaveSites.roofAt(s, x, z));
        for (int y = s.floor(); y <= roof; y++) if (level.getBlockState(m.set(x, y, z)).isAir()) return y;
        return Integer.MIN_VALUE;
    }

    /** No floor lies under this (floorYMin's range), nor a breach's drop. */
    private static final int LOWEST = -42;

    @Override
    public double compute(FunctionContext ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return 1;
        int x = ctx.blockX(), y = ctx.blockY(), z = ctx.blockZ();
        if (y < LOWEST) return 1;
        CaveSites.Site[] near = Columns.near(COLUMNS.get(), sites(l), x, z);
        return near == null ? 1 : at(near, x, y, z);
    }

    @Override
    public boolean foldsMax() {
        return false;
    }

    @Override
    public void fold(double[] a, Cell cell) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null || cell.yTop() < LOWEST) return;
        CaveSites sites = sites(l);
        Columns columns = COLUMNS.get();
        for (int dx = 0; dx < cell.w; dx++)
            for (int dz = 0; dz < cell.w; dz++) {
                int x = cell.x0 + dx, z = cell.z0 + dz;
                CaveSites.Site[] near = Columns.near(columns, sites, x, z);
                if (near == null || !CaveSites.mayCut(near, x, z)) continue;
                for (int dy = Math.max(0, LOWEST - cell.y0); dy < cell.h; dy++) {
                    int k = cell.index(dx, dy, dz);
                    a[k] = Math.min(a[k], at(near, x, cell.y0 + dy, z));
                }
            }
    }

    /** -1 where one of {@code near} is cut at (x, y, z), else 1. */
    private double at(CaveSites.Site[] near, int x, int y, int z) {
        for (int k = 0; k < near.length; k++) {
            CaveSites.Site s = near[k];
            if (s == null) continue;
            if (CaveSites.inShaft(s, x, y, z, 0)) return -1;
            if (s.kind().breach() != null) { // a Deep Breach: the Throat opens below, its forced keel holds it (BreachRockDensity)
                if (CaveSites.inChamber(s, x, y, z, 0)) return -1;
                continue;
            }
            if (CaveSites.inChamber(s, x, y, z, 0)) {
                // caveFloorThickness of rock under the air at y (y - thickness .. y - 1), not under the planned floor: where the island's underside
                // rises over the plan the floor rises with it (an uneven floor), instead of the whole column staying
                // solid (Dec 21, seed -42: a Lantern Hollow left mostly uncut, its garden 20 litter blocks).
                if (EndCaveDensity.islandAt(island, x, y - UnderConfig.caveFloorThickness(), z) <= 0) return 1;
                // and caveRoofThickness over it: under a dip in the island's top the roof sinks with it, where the whole column
                // once stayed solid (Dec 22, seed 123456789: a pillar where a Heart Tree's cradle hangs)
                if (EndCaveDensity.islandAt(island, x, y + UnderConfig.caveRoofThickness(), z) <= 0
                        && !CaveSites.inShaft(s, x, (int) Math.ceil(CaveSites.roofAt(s, x, z)) + 1, z, 1)) return 1;
                return -1;
            }
        }
        return 1;
    }

    /**
     * A worker thread's last chunk of columns: the site of each kind whose cell holds the column (perf pass 2026-12-21:
     * looked up once a column, not once a block and kind). Shared with {@link BreachRockDensity}.
     */
    static final class Columns {
        CaveSites sites;
        /** The last block {@link CaveBiomeDensity#siteAt} was asked for and its answer: five biome rules ask for each quart in turn. */
        CaveSites atSites;
        int atX, atY, atZ;
        double atGrow;
        CaveSites.Site at;
        int cx = Integer.MIN_VALUE, cz = Integer.MIN_VALUE, n;
        final boolean[] valid = new boolean[256];
        CaveSites.Site[][] near = new CaveSites.Site[256][];

        /** The sites of every kind near column (x, z), indexed by kind, or null when there are none. */
        static CaveSites.Site[] near(Columns c, CaveSites sites, int x, int z) {
            int cx = x >> 4, cz = z >> 4;
            if (c.sites != sites || c.cx != cx || c.cz != cz) {
                if (c.sites != sites || c.n != sites.kinds().size()) {
                    c.n = sites.kinds().size();
                    c.near = new CaveSites.Site[256][];
                }
                c.sites = sites;
                c.cx = cx;
                c.cz = cz;
                java.util.Arrays.fill(c.valid, false);
            }
            int i = ((x & 15) << 4) | (z & 15);
            if (!c.valid[i]) {
                CaveSites.Site[] a = null;
                for (int k = 0; k < c.n; k++) {
                    CaveSites.Site s = sites.near(k, x, z);
                    if (s == null) continue;
                    if (a == null) a = new CaveSites.Site[c.n];
                    a[k] = s;
                }
                c.near[i] = a;
                c.valid[i] = true;
            }
            return c.near[i];
        }
    }

    /** {@link CaveSites#at} for the biome source, off this thread's columns: null at once in a column with no site near. */
    public static CaveSites.Site siteAt(ClusterLattice l, int x, int y, int z, double grow) {
        CaveSites sites = sites(l);
        Columns c = COLUMNS.get();
        if (c.atSites == sites && c.atX == x && c.atY == y && c.atZ == z && c.atGrow == grow) return c.at;
        CaveSites.Site[] near = Columns.near(c, sites, x, z);
        CaveSites.Site s = near == null ? null : CaveSites.at(near, x, y, z, grow);
        c.atSites = sites;
        c.atX = x;
        c.atY = y;
        c.atZ = z;
        c.atGrow = grow;
        c.at = s;
        return s;
    }

    static final ThreadLocal<Columns> COLUMNS = ThreadLocal.withInitial(Columns::new);

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        provider.fillAllDirectly(array, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new CaveBiomeDensity(island.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        return -1;
    }

    @Override
    public double maxValue() {
        return 1;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
