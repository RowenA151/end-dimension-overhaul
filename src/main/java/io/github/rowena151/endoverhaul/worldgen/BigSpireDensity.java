package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

/**
 * Big spires as part of the End's terrain: the noise router takes the max of the islands and this, so a spire is one
 * piece of rock with its island (and the height structures and features read already includes it).
 *
 * <p>Where one stands is a pure function of the seed. The End is cut into cells; a cell in the Wastes, the Crystal
 * Shelf or the deep Wastes may raise one spire on the thickest land it holds. To keep the ground under structures as
 * it was, a spire never stands near a spot where an End City, First well or Ender Relay could start on
 * land (nor where a First quarry could stand in the Obsidian Wastes), and never in a domain or the First Margin. Thread safe: immutable lattice, startup
 * config, a concurrent cache and a per-thread memo.
 */
public final class BigSpireDensity implements DensityFunction.SimpleFunction, CellFold {
    public static final BigSpireDensity INSTANCE = new BigSpireDensity();
    public static final MapCodec<BigSpireDensity> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<BigSpireDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    /** Blocks kept between a cell's edge and a spire's centre, so a spire's rock never leaves its cell. */
    private static final int EDGE = 40;
    /** Island height value (vanilla units, 80 is a plateau) a spire's centre needs, and its rim. */
    private static final float CENTRE_LAND = 60, RIM_LAND = 30;

    /** The structure sets whose ground a spire must leave alone: spacing, separation, salt, spread (their JSON). */
    private record Sites(int spacing, int separation, int salt, RandomSpreadType spread) {}

    private static final Sites[] SITES = {
            new Sites(20, 11, 10387313, RandomSpreadType.TRIANGULAR), // minecraft:end_cities
            new Sites(20, 8, 52817361, RandomSpreadType.LINEAR), // endoverhaul:ender_relay
    };

    private record Key(long seed, int ci, int cj) {}

    private static final ConcurrentHashMap<Key, Optional<SpireShape>> CELLS = new ConcurrentHashMap<>();
    /** The last cell this thread asked about: terrain fills column by column, so nearly every lookup hits it. */
    private static final ThreadLocal<Object[]> LAST = new ThreadLocal<>();
    /**
     * Bumped by {@link #clearCaches}: a worker thread outlives the world (the integrated server's next world may share
     * the seed but not the biome source's patch flags a spire's cell reads), so its memo is good only for one generation.
     */
    private static volatile int generation;

    private BigSpireDensity() {}

    /** Forgets the cached cells and every thread's memo (on server start and stop, and for the concurrency test). */
    public static synchronized void clearCaches() {
        generation++;
        CELLS.clear();
    }

    @Override
    public double compute(FunctionContext ctx) {
        int y = ctx.blockY();
        if (y < EndOverhaulConfig.bigSpireBaseY() - SpireShape.ROOT || !EndOverhaulConfig.bigSpires()) return -1;
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return -1;
        SpireShape s = spireFor(l, ctx.blockX(), ctx.blockZ());
        return s == null ? -1 : s.density(ctx.blockX(), y, ctx.blockZ());
    }

    @Override
    public boolean foldsMax() {
        return true;
    }

    @Override
    public void fold(double[] a, Cell cell) {
        int low = EndOverhaulConfig.bigSpireBaseY() - SpireShape.ROOT;
        if (cell.yTop() < low || !EndOverhaulConfig.bigSpires()) return;
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return;
        int size = EndOverhaulConfig.bigSpireCell(), x1 = cell.x0 + cell.w - 1, z1 = cell.z0 + cell.w - 1;
        // nearly every noise cell lies in one spire cell: one look-up
        boolean one = Math.floorDiv(cell.x0, size) == Math.floorDiv(x1, size) && Math.floorDiv(cell.z0, size) == Math.floorDiv(z1, size);
        SpireShape s = one ? spireFor(l, cell.x0, cell.z0) : null;
        if (one && (s == null || s.clearOf(cell.x0, cell.z0, x1, z1))) return;
        for (int dx = 0; dx < cell.w; dx++)
            for (int dz = 0; dz < cell.w; dz++) {
                int x = cell.x0 + dx, z = cell.z0 + dz;
                SpireShape at = one ? s : spireFor(l, x, z);
                if (at == null) continue;
                for (int dy = Math.max(0, low - cell.y0); dy < cell.h; dy++) {
                    int k = cell.index(dx, dy, dz);
                    a[k] = Math.max(a[k], at.density(x, cell.y0 + dy, z));
                }
            }
    }

    /** The spire of the cell End block (x, z) lies in, or null. */
    public static SpireShape spireFor(ClusterLattice lattice, int x, int z) {
        int cell = EndOverhaulConfig.bigSpireCell();
        int ci = Math.floorDiv(x, cell), cj = Math.floorDiv(z, cell);
        int gen = generation;
        Object[] last = LAST.get();
        if (last != null && last[0] instanceof Key k && k.ci() == ci && k.cj() == cj && k.seed() == lattice.seed() && (int) last[2] == gen)
            return (SpireShape) last[1];
        Key key = new Key(lattice.seed(), ci, cj);
        if (CELLS.size() > 16384) CELLS.clear();
        SpireShape s = CELLS.computeIfAbsent(key, k -> Optional.ofNullable(find(lattice, k.ci(), k.cj(), cell))).orElse(null);
        LAST.set(new Object[] {key, s, gen});
        return s;
    }

    /** The nearest cell with a spire, searching rings of cells out from End block (x, z); null when none within {@code rings}. */
    public static SpireShape nearest(ClusterLattice lattice, int x, int z, int rings) {
        int cell = EndOverhaulConfig.bigSpireCell();
        for (int r = 0; r <= rings; r++)
            for (int a = -r; a <= r; a++)
                for (int b = -r; b <= r; b++) {
                    if (Math.max(Math.abs(a), Math.abs(b)) != r) continue;
                    SpireShape s = spireFor(lattice, x + a * cell, z + b * cell);
                    if (s != null) return s;
                }
        return null;
    }

    private static SpireShape find(ClusterLattice lattice, int ci, int cj, int cell) {
        long seed = lattice.seed();
        long hash = mix(mix(seed ^ 0x5B1C6E0D3A9F4C27L) + ci * 0x9E3779B97F4A7C15L + cj * 0xC2B2AE3D27D4EB4FL);
        int x0 = ci * cell, z0 = cj * cell;
        EndZones.Zone zone = io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(lattice, x0 + cell / 2.0, z0 + cell / 2.0);
        if (zone == EndZones.Zone.GROVE || zone == EndZones.Zone.MARGIN || EndBiomes.inDomain(lattice, x0 + cell / 2.0, z0 + cell / 2.0)) return null;
        if (((hash >>> 11) * 0x1.0p-53) >= EndOverhaulConfig.bigSpireChance() * RoughWastesFeature.roughness(zone)) return null;
        // The thickest land in the cell, on a coarse grid.
        int bx = 0, bz = 0;
        float best = CENTRE_LAND;
        boolean found = false;
        for (int x = x0 + EDGE; x <= x0 + cell - EDGE; x += 12)
            for (int z = z0 + EDGE; z <= z0 + cell - EDGE; z += 12) {
                float h = ClusterIslandsDensity.height(lattice, x, z);
                if (h > best || (!found && h >= best)) {
                    best = h;
                    bx = x;
                    bz = z;
                    found = true;
                }
            }
        if (!found) return null;
        // The tip stays under the End's build height (127), whatever the config says.
        int baseY = EndOverhaulConfig.bigSpireBaseY(), tallest = Math.min(EndOverhaulConfig.bigSpireMaxHeight(), 124 - baseY);
        SpireShape s = SpireShape.of(mix(hash + 1), bx, bz, baseY, EndOverhaulConfig.bigSpireMinRadius(), EndOverhaulConfig.bigSpireMaxRadius(),
                Math.min(EndOverhaulConfig.bigSpireMinHeight(), tallest), tallest);
        // The whole base stands on land, and the zone holds at the spire itself (not only at the cell's middle).
        double rim = s.radius() * SpireShape.BULGE + 1;
        for (int a = 0; a < 8; a++)
            if (ClusterIslandsDensity.height(lattice, bx + (int) Math.round(Math.cos(a * Math.PI / 4) * rim), bz + (int) Math.round(Math.sin(a * Math.PI / 4) * rim)) < RIM_LAND)
                return null;
        EndZones.Zone at = io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(lattice, bx, bz);
        if (at == EndZones.Zone.GROVE || at == EndZones.Zone.MARGIN || EndBiomes.inDomain(lattice, bx, bz)) return null;
        int clear = EndOverhaulConfig.bigSpireClearance();
        if (structureSiteNear(lattice, bx, bz, clear)
                || io.github.rowena151.endoverhaul.structure.ObsidianQuarryStructure.mayStandNear(lattice, bx, bz, clear) // a quarry's spread is config: its own check
                || !EndLattice.wells(seed).near(bx, bz, clear + 16).isEmpty()) return null; // nor near a First well
        return s;
    }

    /** Whether a structure of one of {@link #SITES} could start on land within {@code clear} blocks of (x, z). */
    public static boolean structureSiteNear(ClusterLattice lattice, int x, int z, int clear) {
        long seed = lattice.seed();
        int c0x = (x - clear) >> 4, c1x = (x + clear) >> 4, c0z = (z - clear) >> 4, c1z = (z + clear) >> 4;
        for (Sites s : SITES)
            for (int i = Math.floorDiv(c0x, s.spacing()); i <= Math.floorDiv(c1x, s.spacing()); i++)
                for (int j = Math.floorDiv(c0z, s.spacing()); j <= Math.floorDiv(c1z, s.spacing()); j++) {
                    // As RandomSpreadStructurePlacement.getPotentialStructureChunk.
                    WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
                    r.setLargeFeatureWithSalt(seed, i, j, s.salt());
                    int span = s.spacing() - s.separation();
                    int sx = i * s.spacing() + s.spread().evaluate(r, span), sz = j * s.spacing() + s.spread().evaluate(r, span);
                    if (sx < c0x || sx > c1x || sz < c0z || sz > c1z) continue;
                    if (ClusterIslandsDensity.height(lattice, (sx << 4) + 8, (sz << 4) + 8) > 0) return true;
                }
        return false;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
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
