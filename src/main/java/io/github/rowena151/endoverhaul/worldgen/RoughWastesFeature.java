package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.Codec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * Rough terrain outside the domains (v2 ecosystem plan, "Rougher terrain in the Wastes"): once per chunk, before
 * anything else decorates it, islands are sheared (one side of a cut lifted 2-6 blocks), slopes come out stepped, a
 * jagged spire may stand on top with a hanging one underneath, and in the deep Wastes a crater may hold a void-tear
 * pool. How rough depends on the zone: domains are smooth (the grove never runs this), the First Margin a little, the
 * Wastes more, the deep Wastes most.
 *
 * <p>Thread safe and chunk-local: it reads and writes only the chunk being decorated, and every shape that crosses a
 * chunk (shears, terraces) is a pure function of position and the world seed ({@link RoughShapes}), so neighbours agree.
 * A chunk with any structure reference in or around it is left alone, so cities, Lattice Gates, First villages and
 * the like keep the ground they were placed on.
 */
public class RoughWastesFeature extends Feature<NoneFeatureConfiguration> {
    /** A gap this tall under solid ground ends an island's column. */
    private static final int GAP = 6;
    private static final ConcurrentHashMap<Long, SimplexNoise> NOISE = new ConcurrentHashMap<>();
    /** Chunks roughened, and of what, since the game started (smoke-test log only). */
    public static final java.util.concurrent.atomic.AtomicIntegerArray STATS = new java.util.concurrent.atomic.AtomicIntegerArray(4);

    public RoughWastesFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static SimplexNoise noise(long seed) {
        return NOISE.computeIfAbsent(seed, s -> new SimplexNoise(new LegacyRandomSource(s ^ 0x6A09E667F3BCC909L)));
    }

    /** Roughness of a zone, 0 (smooth) to 1. */
    public static double roughness(EndZones.Zone zone) {
        return switch (zone) {
            case GROVE -> 0;
            case MARGIN -> EndOverhaulConfig.roughMargin();
            case WASTES, SHELF, RIBBON, OBSIDIAN -> EndOverhaulConfig.roughWastes();
            case MUSHROOM -> EndOverhaulConfig.roughMargin(); // gentler ground under the stalks
            case INVERTED -> EndOverhaulConfig.roughMargin(); // calm tops: the drama hangs underneath
            case FEN -> 0; // calm ground round the fen's hollows (docs/20)
            case DEEP -> EndOverhaulConfig.roughDeep();
        };
    }

    /** The zone roughness goes by: a dragon's domain stays as smooth as its Grove, whatever its biome. */
    private static EndZones.Zone zone(ClusterLattice l, double x, double z) {
        if (EndBiomes.inDomain(l, x, z)) return EndZones.Zone.GROVE;
        return EndBiomes.zone(l, x, z);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        ClusterLattice lattice = EndLattice.activeOrNull();
        if (!EndOverhaulConfig.roughTerrain() || lattice == null) return false;
        WorldGenLevel level = ctx.level();
        int cx = ctx.origin().getX() >> 4, cz = ctx.origin().getZ() >> 4;
        int x0 = cx << 4, z0 = cz << 4;
        EndZones.Zone zone = zone(lattice, x0 + 8, z0 + 8);
        double rough = roughness(zone);
        if (rough <= 0) return false;
        // Leave structures' ground alone: this chunk and its neighbours must carry no structure reference.
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                if (!level.hasChunk(cx + i, cz + j)) continue;
                ChunkAccess c = level.getChunk(cx + i, cz + j);
                if (!c.getAllReferences().isEmpty() || !c.getAllStarts().isEmpty()) return false;
            }
        long seed = lattice.seed();
        int minY = level.getMinBuildHeight(), maxY = Math.min(level.getMaxBuildHeight() - 1, io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling()); // the ground only: the sky layer is drawn after (docs/22)
        // V1-J: a lifted island's cliffs are already the rough ground; shears and steps would only shred them
        boolean lifted = TallTerrainDensity.liftedIn(lattice, cx, cz);
        // 1.0.0: nor under the Inverted Shelf's hanging range, which a shear would lift whole (spires, shelves and all)
        boolean sheared = !lifted && !TallTerrainDensity.hangingIn(lattice, cx, cz) && shear(level, lattice, seed, x0, z0, minY, maxY);
        if (sheared) STATS.incrementAndGet(0);
        boolean stepped = !lifted && terrace(level, seed, x0, z0, rough, minY);
        if (stepped) STATS.incrementAndGet(1);
        boolean changed = sheared | stepped;
        // Per-chunk features roll from the seed and the chunk, not the decorator's random: same world, same spires.
        RandomSource r = RandomSource.create(seed ^ (cx * 341873128712L + cz * 132897987541L) ^ 0x2545F4914F6CDD1DL);
        if (zone == EndZones.Zone.DEEP && r.nextDouble() < EndOverhaulConfig.roughCraterChance() * rough)
            if (crater(level, r, x0, z0, minY)) {
                STATS.incrementAndGet(2);
                changed = true;
            }
        if (r.nextDouble() < EndOverhaulConfig.roughSpireChance() * rough && spires(level, r, x0, z0, rough, minY, maxY)) {
            STATS.incrementAndGet(3);
            changed = true;
        }
        // Features later in this chunk find the ground by the world-gen heightmaps, which a block change at this stage
        // no longer updates: bring them up to the cut and lifted terrain, or they set things in the air or buried.
        if (changed) net.minecraft.world.level.levelgen.Heightmap.primeHeightmaps(level.getChunk(cx, cz),
                java.util.EnumSet.of(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG));
        return changed;
    }

    // ---- columns ----

    private static boolean solid(BlockState s) {
        return !s.isAir() && s.getFluidState().isEmpty();
    }

    /**
     * The highest solid block of the column's island, or minY - 1 when there is none: scanning down, reaching a fluid
     * first means open sea, and the sea floor under the void tears is never roughened.
     */
    private static int top(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int z, int minY, int maxY) {
        for (int y = maxY; y >= minY; y--) {
            BlockState s = level.getBlockState(p.set(x, y, z));
            if (!s.getFluidState().isEmpty()) return minY - 1;
            if (!s.isAir()) return y;
        }
        return minY - 1;
    }

    /** The lowest block of the island whose top is {@code top}: down until a gap of {@link #GAP} air or any fluid. */
    private static int bottom(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int z, int top, int minY) {
        int low = top, air = 0;
        for (int y = top - 1; y >= minY; y--) {
            BlockState s = level.getBlockState(p.set(x, y, z));
            if (!s.getFluidState().isEmpty()) break;
            if (s.isAir()) {
                if (++air >= GAP) break;
            } else {
                air = 0;
                low = y;
            }
        }
        return low;
    }

    // ---- shears ----

    /**
     * The most a shear may lift column (x, z): the largest {@link RoughShapes.Shear#shift} of the shears seeded in the
     * 3x3 cells round the column's chunk (the ones {@link #shear} looks at) that pass their zone's chance. Pure lattice
     * maths, for checks (a bound: the chunk may still skip its shears, near a structure or on a lifted island).
     */
    public static int shearRiseBound(ClusterLattice lattice, int x, int z) {
        if (!EndOverhaulConfig.roughTerrain()) return 0;
        int cell = EndOverhaulConfig.roughShearCell();
        double radius = EndOverhaulConfig.roughShearRadius();
        long seed = lattice.seed();
        int ci = Math.floorDiv((x >> 4 << 4) + 8, cell), cj = Math.floorDiv((z >> 4 << 4) + 8, cell);
        int rise = 0;
        for (int i = ci - 1; i <= ci + 1; i++)
            for (int j = cj - 1; j <= cj + 1; j++) {
                RoughShapes.Shear s = RoughShapes.shear(seed, i, j, cell, radius, EndOverhaulConfig.roughShearMin(), EndOverhaulConfig.roughShearMax());
                if (RoughShapes.shearRoll(seed, i, j) >= EndOverhaulConfig.roughShearChance() * roughness(zone(lattice, s.cx(), s.cz()))) continue;
                rise = Math.max(rise, s.shift(x, z));
            }
        return rise;
    }

    private static boolean shear(WorldGenLevel level, ClusterLattice lattice, long seed, int x0, int z0, int minY, int maxY) {
        int cell = EndOverhaulConfig.roughShearCell();
        double radius = EndOverhaulConfig.roughShearRadius();
        int ci = Math.floorDiv(x0 + 8, cell), cj = Math.floorDiv(z0 + 8, cell);
        java.util.List<RoughShapes.Shear> near = new java.util.ArrayList<>();
        for (int i = ci - 1; i <= ci + 1; i++)
            for (int j = cj - 1; j <= cj + 1; j++) {
                RoughShapes.Shear s = RoughShapes.shear(seed, i, j, cell, radius, EndOverhaulConfig.roughShearMin(), EndOverhaulConfig.roughShearMax());
                // The shear's own zone decides it, so every chunk it touches agrees.
                double chance = EndOverhaulConfig.roughShearChance() * roughness(zone(lattice, s.cx(), s.cz()));
                if (RoughShapes.shearRoll(seed, i, j) >= chance) continue;
                double dx = Math.max(Math.abs(s.cx() - (x0 + 8)) - 8, 0), dz = Math.max(Math.abs(s.cz() - (z0 + 8)) - 8, 0);
                if (dx * dx + dz * dz < radius * radius) near.add(s);
            }
        if (near.isEmpty()) return false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), q = new BlockPos.MutableBlockPos();
        boolean changed = false;
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) {
                int rise = 0;
                for (RoughShapes.Shear s : near) rise = Math.max(rise, s.shift(x, z));
                if (rise <= 0) continue;
                int top = top(level, p, x, z, minY, maxY);
                if (top < minY || top + rise > maxY) continue;
                int low = bottom(level, p, x, z, top, minY);
                // Lift the island's column: copy upward from the top, then open the bottom.
                for (int y = top; y >= low; y--) {
                    BlockState s = level.getBlockState(p.set(x, y, z));
                    level.setBlock(q.set(x, y + rise, z), s, 2);
                }
                for (int y = low; y < Math.min(low + rise, top + 1); y++) level.setBlock(p.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                changed = true;
            }
        return changed;
    }

    // ---- stepped slopes ----

    private static boolean terrace(WorldGenLevel level, long seed, int x0, int z0, double rough, int minY) {
        double share = EndOverhaulConfig.roughTerraceShare() * rough;
        if (share <= 0) return false;
        int step = EndOverhaulConfig.roughTerraceStep();
        SimplexNoise n = noise(seed);
        // Simplex noise is roughly symmetric around 0: the land above this line steps.
        double line = 1 - 2 * share;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean changed = false;
        int maxY = Math.min(level.getMaxBuildHeight() - 1, io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling()); // the ground only: the sky layer is drawn after (docs/22)
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) {
                if (n.getValue(x / 64.0, z / 64.0) < line) continue;
                int top = top(level, p, x, z, minY, maxY);
                if (top < minY) continue;
                int cut = RoughShapes.terrace(top, step);
                // Keep at least a block of island: a thin edge is not cut through.
                int low = bottom(level, p, x, z, top, minY);
                if (cut <= low) continue;
                for (int y = top; y > cut; y--) level.setBlock(p.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                if (top > cut) changed = true;
            }
        return changed;
    }

    // ---- craters ----

    private static boolean crater(WorldGenLevel level, RandomSource r, int x0, int z0, int minY) {
        int maxY = Math.min(level.getMaxBuildHeight() - 1, io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling()); // the ground only: the sky layer is drawn after (docs/22)
        double radius = 3 + r.nextDouble() * 1.5; // the bowl and its one-block ring stay inside the chunk
        int ri = (int) Math.ceil(radius);
        int ccx = x0 + ri + 1 + r.nextInt(16 - 2 * (ri + 1)), ccz = z0 + ri + 1 + r.nextInt(16 - 2 * (ri + 1));
        int depth = EndOverhaulConfig.roughCraterDepth();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int n = 2 * ri + 3;
        int[][] newTop = new int[n][n];
        int rimLow = Integer.MAX_VALUE;
        // Plan first: every column of the bowl and its ring must be land thick enough to hold a pool.
        for (int dx = -ri - 1; dx <= ri + 1; dx++)
            for (int dz = -ri - 1; dz <= ri + 1; dz++) {
                int x = ccx + dx, z = ccz + dz;
                int top = top(level, p, x, z, minY, maxY);
                if (top < minY) return false;
                int low = bottom(level, p, x, z, top, minY);
                double d = Math.sqrt(dx * dx + dz * dz);
                int cut = RoughShapes.craterDepth(d, radius, depth);
                if (top - cut - low < 2) return false;
                newTop[dx + ri + 1][dz + ri + 1] = top - cut;
                if (d >= radius - 1) rimLow = Math.min(rimLow, top - cut);
            }
        int surface = rimLow - 1; // the pool sits a block under the lowest rim, so it cannot spill
        BlockState tears = ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
        for (int dx = -ri - 1; dx <= ri + 1; dx++)
            for (int dz = -ri - 1; dz <= ri + 1; dz++) {
                int x = ccx + dx, z = ccz + dz;
                int t = newTop[dx + ri + 1][dz + ri + 1];
                int top = top(level, p, x, z, minY, maxY);
                for (int y = top; y > t; y--) level.setBlock(p.set(x, y, z), y <= surface ? tears : Blocks.AIR.defaultBlockState(), 2);
                for (int y = top + 1; y <= surface; y++) level.setBlock(p.set(x, y, z), tears, 2); // a column lower than the cut
            }
        return true;
    }

    // ---- spires ----

    private static boolean spires(WorldGenLevel level, RandomSource r, int x0, int z0, double rough, int minY, int maxY) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int sx = x0 + 6 + r.nextInt(4), sz = z0 + 6 + r.nextInt(4); // base radius + lean stay inside the chunk
        int top = top(level, p, sx, sz, minY, maxY);
        if (top < minY) return false;
        int low = bottom(level, p, sx, sz, top, minY);
        int min = EndOverhaulConfig.roughSpireMin(), max = EndOverhaulConfig.roughSpireMax();
        double scale = 0.6 + 0.4 * rough;
        int height = (int) Math.round((min + r.nextInt(max - min + 1)) * scale);
        boolean placed = spire(level, r, sx, top, sz, height, 1, maxY, minY);
        if (r.nextDouble() < EndOverhaulConfig.roughHangingChance()) {
            int hang = (int) Math.round((min + r.nextInt(max - min + 1)) * scale * 0.8);
            placed |= spire(level, r, sx, low, sz, hang, -1, maxY, minY);
        }
        return placed;
    }

    /** One spire from (x, y, z) going {@code dir} (1 up, -1 down) for {@code height} blocks, into air only. */
    private static boolean spire(WorldGenLevel level, RandomSource r, int x, int y, int z, int height, int dir, int maxY, int minY) {
        if (height < 3) return false;
        double base = 1.6 + r.nextDouble() * 1.4;
        double leanX = (r.nextDouble() - 0.5) * 0.12, leanZ = (r.nextDouble() - 0.5) * 0.12;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState stone = Blocks.END_STONE.defaultBlockState();
        boolean placed = false;
        for (int i = 0; i <= height; i++) {
            int yy = y + i * dir;
            if (yy < minY || yy > maxY) break;
            double t = i / (double) height;
            double rad = RoughShapes.spireRadius(t, base, (r.nextDouble() - 0.5) * 0.9); // jagged: the edge wobbles block to block
            double cx = x + 0.5 + leanX * i, cz = z + 0.5 + leanZ * i;
            int ri = (int) Math.ceil(rad);
            for (int dx = -ri; dx <= ri; dx++)
                for (int dz = -ri; dz <= ri; dz++) {
                    int bx = (int) Math.floor(cx) + dx, bz = (int) Math.floor(cz) + dz;
                    double ex = bx + 0.5 - cx, ez = bz + 0.5 - cz;
                    if (ex * ex + ez * ez > rad * rad + 0.2) continue;
                    if (!level.getBlockState(p.set(bx, yy, bz)).isAir()) continue;
                    level.setBlock(p, stone, 2);
                    placed = true;
                }
        }
        return placed;
    }
}
