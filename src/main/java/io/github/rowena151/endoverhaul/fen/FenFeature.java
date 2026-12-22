package io.github.rowena151.endoverhaul.fen;

import io.github.rowena151.endoverhaul.chorus.FenWillow;
import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.config.TerrainShapeConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.terrain.BreathFen;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.worldgen.EyrieGen;
import io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity;
import io.github.rowena151.endoverhaul.worldgen.TearPoolFeature;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Breath Fen's ground (docs/20), one chunk at a time in the lakes step: sinks the low hollows into big islands
 * ({@link BreathFen#hollow}: a pure function of the column, so neighbouring chunks agree with no seam), floors them with
 * moss in ragged patches, sets a tear pool in a deep hollow, and lays what the fen's seeded life asks for: where the
 * dragons round it would give life ({@code breathFen.aliveGenLife}), Breath Moss with carpets and Breathbloom buds over
 * wet pools of Void Tears; elsewhere Ashen Moss, bare crumbled stone, Fen Ash and dry cracked pools. The live life
 * value then greys or revives every one of those on random ticks, so the seeded look is only where it starts.
 * Keeps off structures, perches, paths and wells (the V1-J clearance mask). Reads only the seed and pure maths; writes
 * only its own chunk, so it is safe on any world-gen thread (C2ME).
 */
public class FenFeature extends Feature<NoneFeatureConfiguration> {
    private static final long BASIN_SALT = 0x3A9C2E71F0B5D846L, MOSS_SALT = 0x51D7A0E3C9248B6FL, DITHER_SALT = 0x0C3B9E5A7D2F1846L,
            CARPET_SALT = 0x7F4E1A2B9C6D3058L, BLOOM_SALT = 0x1B5C8D2E7A9F3064L, POOL_SALT = 0x6A2D9F1C4E7B5038L, WILLOW_SALT = 0x4D83B1F6E20C9A75L;

    /** Hollows carved and pools made so far, alive and dead (the smoke test logs them). */
    public static final java.util.concurrent.atomic.AtomicLongArray STATS = new java.util.concurrent.atomic.AtomicLongArray(6);
    public static final int CHUNKS = 0, HOLLOW_COLUMNS = 1, MOSS_ALIVE = 2, MOSS_DEAD = 3, POOLS_ALIVE = 4, POOLS_DEAD = 5;

    public FenFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        long seed = level.getSeed();
        ClusterLattice l = EndLattice.forSeed(seed);
        int cx = ctx.origin().getX() >> 4, cz = ctx.origin().getZ() >> 4, x0 = cx << 4, z0 = cz << 4;
        BreathFen.Settings s = FenConfig.shape();
        // The fen's depth, island height and radius on a world-aligned 4-block grid (5x5 over the chunk), blended per column.
        double[] depth = new double[25], f = new double[25], rad = new double[25], pot = new double[25];
        boolean any = false;
        double[] r = {0};
        for (int i = 0; i < 5; i++)
            for (int j = 0; j < 5; j++) {
                int gx = x0 + i * 4, gz = z0 + j * 4, k = i * 5 + j;
                depth[k] = EndBiomes.fenDepth(l, gx, gz);
                any |= depth[k] > 0;
                r[0] = 0;
                f[k] = ClusterIslandsDensity.height(l, gx, gz, r);
                rad[k] = r[0];
                pot[k] = depth[k] > -0.05 ? EndBiomes.potential(l, gx, gz) : 0;
            }
        if (!any) return false;
        TallTerrain.Settings ts = TerrainShapeConfig.tallTerrain();
        double[] mask = new double[4];
        for (int k = 0; k < 4; k++) mask[k] = mask(l, ts, x0 + (k >> 1) * 16, z0 + (k & 1) * 16);
        if (mask[0] <= 0 && mask[1] <= 0 && mask[2] <= 0 && mask[3] <= 0) return false;
        STATS.incrementAndGet(CHUNKS);

        double aliveGen = FenConfig.aliveGenLife();
        BlockState moss = ModBloom.BREATH_MOSS.get().defaultBlockState(), ashen = ModFen.ASHEN_MOSS.get().defaultBlockState(),
                ash = ModFen.FEN_ASH.get().defaultBlockState(), carpet = ModGround.BREATH_MOSS_CARPET.get().defaultBlockState(),
                air = Blocks.AIR.defaultBlockState();
        int[] hollow = new int[256], floors = new int[256];
        java.util.Arrays.fill(floors, Integer.MIN_VALUE);
        double[] strengths = new double[256];
        boolean[] alives = new boolean[256];
        List<BlockPos> blooms = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        double mossShare = FenConfig.mossShare();
        int mossScale = FenConfig.mossNoiseScale();
        for (int dx = 0; dx < 16; dx++)
            for (int dz = 0; dz < 16; dz++) {
                int x = x0 + dx, z = z0 + dz;
                double fx = dx / 4.0, fz = dz / 4.0;
                int i = Math.min(3, dx >> 2), j = Math.min(3, dz >> 2);
                double tx = fx - i, tz = fz - j;
                double d = lerp2(depth, i, j, tx, tz);
                if (d <= 0) continue;
                double mx = dx / 16.0, mz = dz / 16.0;
                double m = (mask[0] * (1 - mz) + mask[1] * mz) * (1 - mx) + (mask[2] * (1 - mz) + mask[3] * mz) * mx;
                if (m <= 0 || !EyrieGen.clear(seed, x, z)) continue;
                double basin = GroundMath.noise(seed ^ BASIN_SALT, x, z, s.basinScale()) * 0.5 + 0.5;
                int h = BreathFen.terraced(BreathFen.hollow(s, d, lerp2(f, i, j, tx, tz), lerp2(rad, i, j, tx, tz), m, basin), s.maxDepth(),
                        FenConfig.terraceSteps(), FenConfig.terraceHeight());
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                if (top <= level.getMinBuildHeight() + 2) continue;
                if (!level.getBlockState(p.set(x, top, z)).is(Blocks.END_STONE)) continue; // only bare End Stone tops (no structures, no ribbons of other stone)
                // Thin rock (a ribbon, an arch, a stacked island) keeps its shape: only hollow where the rock runs deep.
                if (h > 0) {
                    for (int y = top; y >= top - h - s.solidBelow(); y--) {
                        BlockState st = level.getBlockState(p.set(x, y, z));
                        if (st.isAir() || !st.getFluidState().isEmpty()) {
                            h = 0;
                            break;
                        }
                    }
                }
                for (int y = top; y > top - h; y--) level.setBlock(p.set(x, y, z), air, 2);
                if (h > 0) STATS.incrementAndGet(HOLLOW_COLUMNS);
                hollow[dx * 16 + dz] = h;
                floors[dx * 16 + dz] = top - h;
                strengths[dx * 16 + dz] = BreathFen.strength(s, d, m);
                alives[dx * 16 + dz] = lerp2(pot, i, j, tx, tz) >= aliveGen;
            }
        // The floors, once every column is cut: a terrace's lip (a column beside a deeper one) is always moss, the rest in ragged patches.
        for (int dx = 0; dx < 16; dx++)
            for (int dz = 0; dz < 16; dz++) {
                int k = dx * 16 + dz, floor = floors[k];
                if (floor == Integer.MIN_VALUE) continue;
                int x = x0 + dx, z = z0 + dz;
                if (!level.getBlockState(p.set(x, floor, z)).is(Blocks.END_STONE)) continue;
                double strength = strengths[k];
                boolean lip = hollow[k] > 0 && (dx > 0 && hollow[k - 16] > hollow[k] || dx < 15 && hollow[k + 16] > hollow[k]
                        || dz > 0 && hollow[k - 1] > hollow[k] || dz < 15 && hollow[k + 1] > hollow[k]);
                double n = 0.75 * (GroundMath.noise(seed ^ MOSS_SALT, x, z, mossScale) * 0.5 + 0.5) + 0.25 * GroundMath.unit(seed ^ DITHER_SALT, x, floor, z);
                if (!lip && !BreathFen.moss(strength, mossShare, n)) continue;
                BlockPos at = new BlockPos(x, floor, z);
                if (alives[k]) {
                    level.setBlock(at, moss, 2);
                    STATS.incrementAndGet(MOSS_ALIVE);
                    BlockState over = dressing(seed, at);
                    if (over == carpet) level.setBlock(at.above(), carpet, 2);
                    else if (over != null) blooms.add(at.above());
                } else {
                    STATS.incrementAndGet(MOSS_DEAD);
                    // The same dead floor a fen that dies at runtime gets (life catch-up): crumbled stone, grey moss, ash.
                    io.github.rowena151.endoverhaul.life.LifeRules.layDeadFenFloor(level, at, 2);
                }
            }
        prime(level, cx, cz);
        boolean aliveHere = EndBiomes.potential(l, x0 + 8.5, z0 + 8.5) >= aliveGen;
        // The fen's Rookery Stack, if this chunk holds it (change plan Dec 20), before its pools.
        if (Rookery.holds(l, cx, cz)) {
            boolean built = Rookery.build(level, seed, cx, cz, hollow, aliveHere);
            if (built) prime(level, cx, cz);
        }
        List<BlockPos> pools = pool(level, seed, cx, cz, hollow, aliveHere);
        BlockState bud = ModBloom.BREATHBLOOM.get().defaultBlockState();
        for (BlockPos b : blooms)
            if (level.getBlockState(b).isAir() && level.getBlockState(b.below()).is(ModBloom.BREATH_MOSS.get()) && bud.canSurvive(level, b)) level.setBlock(b, bud, 2);
        prime(level, cx, cz);
        willows(level, l, seed, cx, cz, hollow, pools, aliveHere); // after the heights are read, so later passes still find the ground under a crown
        return true;
    }

    /** Willows stooping over the chunk's pools, and now and then one alone in a hollow. Each keeps inside the chunk. */
    private static void willows(WorldGenLevel level, ClusterLattice l, long seed, int cx, int cz, int[] hollow, List<BlockPos> pools, boolean alive) {
        if (level.getChunk(cx, cz).hasAnyStructureReferences()) return;
        RandomSource r = RandomSource.create(seed ^ WILLOW_SALT ^ (cx * 341873128712L + cz * 132897987541L));
        int lo = FenWillow.REACH, hi = 15 - FenWillow.REACH;
        for (BlockPos c : pools) {
            if (r.nextDouble() >= FenConfig.willowChance()) continue;
            for (int t = 0; t < 12; t++) {
                Direction from = Direction.from2DDataValue(r.nextInt(4));
                int x = c.getX() + from.getStepX() * (4 + r.nextInt(2)) + (from.getStepX() == 0 ? r.nextInt(3) - 1 : 0);
                int z = c.getZ() + from.getStepZ() * (4 + r.nextInt(2)) + (from.getStepZ() == 0 ? r.nextInt(3) - 1 : 0);
                if (willow(level, l, cx, cz, x, z, r, from.getOpposite(), alive)) break;
            }
        }
        if (r.nextDouble() >= FenConfig.willowStray()) return;
        for (int t = 0; t < 6; t++) {
            int dx = lo + r.nextInt(hi - lo + 1), dz = lo + r.nextInt(hi - lo + 1);
            if (hollow[dx * 16 + dz] > 0 && willow(level, l, cx, cz, (cx << 4) + dx, (cz << 4) + dz, r, Direction.from2DDataValue(r.nextInt(4)), alive)) return;
        }
    }

    /** One willow on dry fen ground at (x, z), if it fits in the chunk and clear of a Rookery Stack. */
    private static boolean willow(WorldGenLevel level, ClusterLattice l, int cx, int cz, int x, int z, RandomSource r, Direction toward, boolean alive) {
        int dx = x - (cx << 4), dz = z - (cz << 4), lo = FenWillow.REACH, hi = 15 - FenWillow.REACH;
        if (dx < lo || dx > hi || dz < lo || dz > hi || Rookery.near(l, cx, cz, x, z)) return false;
        BlockPos ground = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1, z);
        while (ground.getY() > level.getMinBuildHeight() + 4 && !level.getBlockState(ground).isSolid() && level.getBlockState(ground).getFluidState().isEmpty()) ground = ground.below(); // a carpet, a bud, ash
        BlockState g = level.getBlockState(ground);
        if (!g.is(Blocks.END_STONE) && !g.is(ModBloom.BREATH_MOSS.get()) && !g.is(ModFen.ASHEN_MOSS.get())) return false;
        return FenWillow.grow(level, ground.above(), r, toward, alive);
    }

    /**
     * What an alive fen has over the moss at {@code moss}: a Breath Moss Carpet, a Breathbloom bud, or null for nothing. The
     * seed's own answer for the spot, so a fen that comes back to life wears what it would have been born with.
     */
    public static BlockState dressing(long seed, BlockPos moss) {
        int x = moss.getX(), y = moss.getY(), z = moss.getZ();
        if (GroundMath.unit(seed ^ CARPET_SALT, x, y, z) < FenConfig.carpetShare()) return ModGround.BREATH_MOSS_CARPET.get().defaultBlockState();
        return GroundMath.unit(seed ^ BLOOM_SALT, x, y, z) < FenConfig.bloomChance() ? ModBloom.BREATHBLOOM.get().defaultBlockState() : null;
    }

    /** Up to {@code terracePools} tear pools (their middles are returned, y meaningless), the first in the chunk's deepest hollow, wet over Fen Silt where the fen is generated alive, dry and cracked where not. */
    private static List<BlockPos> pool(WorldGenLevel level, long seed, int cx, int cz, int[] hollow, boolean alive) {
        // Pools come before structures (lakes step); none in a chunk a structure reaches (as TearPoolFeature).
        if (level.getChunk(cx, cz).hasAnyStructureReferences()) return List.of();
        RandomSource r = RandomSource.create(seed ^ POOL_SALT ^ (cx * 341873128712L + cz * 132897987541L));
        if (r.nextDouble() >= FenConfig.poolChance()) return List.of();
        int depth = FenConfig.poolDepth(), minHollow = FenConfig.poolMinHollow();
        // First at the chunk's deepest hollow column (its floor is flattest there), then at random spots.
        int deep = -1;
        for (int dx = 4; dx < 12; dx++)
            for (int dz = 4; dz < 12; dz++) if (deep < 0 || hollow[dx * 16 + dz] > hollow[deep]) deep = dx * 16 + dz;
        // Up to terracePools pools, each on a terrace no other pool here took (a ring of pools down the hollow).
        java.util.Set<Integer> taken = new java.util.HashSet<>();
        List<BlockPos> made = new ArrayList<>();
        for (int t = 0; t < FenConfig.poolTries() * FenConfig.terracePools() && made.size() < FenConfig.terracePools(); t++) {
            int dx = t == 0 ? deep / 16 : 4 + r.nextInt(8), dz = t == 0 ? deep % 16 : 4 + r.nextInt(8);
            if (hollow[dx * 16 + dz] < Math.max(1, minHollow) || taken.contains(hollow[dx * 16 + dz])) continue;
            if (Rookery.near(io.github.rowena151.endoverhaul.lattice.EndLattice.forSeed(seed), cx, cz, (cx << 4) + dx, (cz << 4) + dz)) continue; // not under the Stack
            int radius = t % 2 == 0 ? 2 : 2 + r.nextInt(2);
            BlockPos centre = new BlockPos((cx << 4) + dx, 0, (cz << 4) + dz);
            if (!level(level, centre, radius + 1, FenConfig.poolLevel())) continue;
            prime(level, cx, cz);
            if (!TearPoolFeature.pool(level, centre, radius, depth, Heightmap.Types.WORLD_SURFACE_WG)) continue;
            lineWithSilt(level, centre, radius, alive);
            STATS.incrementAndGet(alive ? POOLS_ALIVE : POOLS_DEAD);
            taken.add(hollow[dx * 16 + dz]);
            made.add(centre);
        }
        return made;
    }

    /**
     * Levels the hollow's floor in the square of {@code reach} round {@code centre} down to its lowest ground, when that
     * floor steps at most {@code most} blocks: each higher column loses its top rock and keeps its floor block (moss,
     * ash-grey moss or stone), so a pool sits flat in a bowl that slopes. False (nothing changed) where the floor is
     * steeper or any column is not solid ground.
     */
    static boolean level(WorldGenLevel level, BlockPos centre, int reach, int most) {
        int n = 2 * reach + 1;
        int[] ground = new int[n * n];
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++) {
                int x = centre.getX() + dx, z = centre.getZ() + dz;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                while (y > level.getMinBuildHeight() + 4 && level.getBlockState(p.set(x, y, z)).getFluidState().isEmpty()
                        && !level.getBlockState(p).isSolid()) y--;
                BlockState g = level.getBlockState(p.set(x, y, z));
                if (!g.isSolid() || !g.getFluidState().isEmpty()) return false;
                ground[(dx + reach) * n + dz + reach] = y;
                lo = Math.min(lo, y);
                hi = Math.max(hi, y);
            }
        if (hi - lo > most) return false;
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++) {
                int x = centre.getX() + dx, z = centre.getZ() + dz, g = ground[(dx + reach) * n + dz + reach];
                if (g == lo) continue;
                for (int y = lo; y < g; y++) if (!level.getBlockState(p.set(x, y, z)).isSolid()) return false;
            }
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++) {
                int x = centre.getX() + dx, z = centre.getZ() + dz, g = ground[(dx + reach) * n + dz + reach];
                if (g == lo) continue;
                BlockState top = level.getBlockState(p.set(x, g, z));
                for (int y = g + 2; y > lo; y--) if (!level.getBlockState(p.set(x, y, z)).isAir()) level.setBlock(p, air, 2);
                level.setBlock(p.set(x, lo, z), top, 2);
            }
        return true;
    }

    /** Under every column of tears round {@code centre}, Fen Silt holding the column's depth; a dead fen's pool is emptied and its silt dry. */
    static void lineWithSilt(WorldGenLevel level, BlockPos centre, int radius, boolean alive) {
        BlockState silt = ModFen.FEN_SILT.get().defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++) {
                int x = centre.getX() + dx, z = centre.getZ() + dz;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                int n = 0;
                while (n < 4 && level.getBlockState(p.set(x, y - n, z)).getFluidState().getType().isSame(ModFluids.VOID_TEARS.get())) n++;
                if (n == 0) continue;
                level.setBlock(p.set(x, y - n, z), silt.setValue(FenSiltBlock.DEPTH, Math.min(3, n)).setValue(FenSiltBlock.DRY, !alive), 2);
                if (!alive) for (int k = 0; k < n; k++) level.setBlock(p.set(x, y - k, z), air, 2);
            }
    }

    /** The clearance mask at End (x, z), but full strength inside a domain (the lift's domain share is the lift's, not the fen's). */
    private static double mask(ClusterLattice l, TallTerrain.Settings ts, int x, int z) {
        double m = TallTerrainDensity.maskAt(l, ts, x, z);
        if (m <= 0) return 0;
        double e = l.settings().endScale();
        double past = EndZones.pastAnyEdge(l, x / e, z / e) * e;
        double t = Math.max(0, Math.min(1, past / Math.max(1, ts.clearRamp()) + 0.5));
        double share = ts.domainShare() + (1 - ts.domainShare()) * t * t * (3 - 2 * t);
        return share > 0 ? Math.min(1, m / share) : m;
    }

    private static double lerp2(double[] g, int i, int j, double tx, double tz) {
        double a = g[i * 5 + j], b = g[(i + 1) * 5 + j], c = g[i * 5 + j + 1], d = g[(i + 1) * 5 + j + 1];
        return (a * (1 - tx) + b * tx) * (1 - tz) + (c * (1 - tx) + d * tx) * tz;
    }

    private static void prime(WorldGenLevel level, int cx, int cz) {
        if (level.getChunk(cx, cz) instanceof ProtoChunk chunk)
            Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG, Heightmap.Types.OCEAN_FLOOR_WG));
    }
}
