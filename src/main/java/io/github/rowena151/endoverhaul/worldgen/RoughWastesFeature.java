package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.Codec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.terrain.WindRidge;
import io.github.rowena151.endoverhaul.terrain.WindStack;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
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
 * anything else decorates it, islands are sheared (one side of a cut lifted 2-6 blocks), slopes come out stepped, low ridges lie along the wind, a
 * wind-worn stack may stand on top with a hanging spire underneath, and in the deep Wastes a crater may hold a void-tear
 * pool. How rough depends on the zone: domains are smooth (the grove never runs this), the First Margin a little, the
 * Wastes more, the deep Wastes most.
 *
 * <p>Thread safe and chunk-local: it reads and writes only the chunk being decorated, and every shape that crosses a
 * chunk (shears, terraces) is a pure function of position and the world seed ({@link RoughShapes}), so neighbours agree.
 * The ground of cities, First wells and the like is left as they were placed on it, and the shapes die away toward it ({@link RoughCalm}).
 */
public class RoughWastesFeature extends Feature<NoneFeatureConfiguration> {
    /** A gap this tall under solid ground ends an island's column. */
    private static final int GAP = 6;
    private static final long STACK_SALT = 0x7137449123EF65CDL;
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
    static EndZones.Zone zone(ClusterLattice l, double x, double z) {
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
        if (rough <= 0 || zone == EndZones.Zone.RIBBON) return false; // a Ribbon is thin land: a cut would sever it
        int minY = level.getMinBuildHeight(), maxY = Math.min(level.getMaxBuildHeight() - 1, io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling()); // the ground only: the sky layer is drawn after (docs/22)
        long seed = lattice.seed();
        // V1-J: a lifted island's cliffs are already the rough ground, and a shear would lift the Inverted Shelf's hanging
        // range whole (spires, shelves and all); shears and steps die away toward both, and toward every structure
        RoughCalm calm = RoughCalm.round(level, lattice, cx, cz);
        boolean[] road = calm == null ? null : CausewayStones.levelled(lattice, x0, z0);
        int floor = Math.max(minY, io.github.rowena151.endoverhaul.config.UnderConfig.biomeTop() + 1); // the deep layer's Shoals lie as they are
        boolean sheared = calm != null && shear(level, lattice, seed, x0, z0, floor, maxY, road, calm);
        if (sheared) STATS.incrementAndGet(0);
        boolean stepped = calm != null && terrace(level, seed, x0, z0, floor, road, calm);
        if (stepped) STATS.incrementAndGet(1);
        boolean changed = sheared | stepped | ridges(level, lattice, x0, z0, minY, maxY);
        // Craters and stacks keep a chunk off every structure. (A wind ridge keeps clear of the building itself instead, or
        // one would end in a straight wall where these chunks begin.)
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                if (!level.hasChunk(cx + i, cz + j)) continue;
                ChunkAccess c = level.getChunk(cx + i, cz + j);
                if (!c.getAllReferences().isEmpty() || !c.getAllStarts().isEmpty()) return changed && prime(level, cx, cz);
            }
        // Per-chunk features roll from the seed and the chunk, not the decorator's random: same world, same spires.
        RandomSource r = RandomSource.create(seed ^ (cx * 341873128712L + cz * 132897987541L) ^ 0x2545F4914F6CDD1DL);
        if (zone == EndZones.Zone.DEEP && r.nextDouble() < EndOverhaulConfig.roughCraterChance() * rough)
            if (crater(level, r, x0, z0, minY)) {
                STATS.incrementAndGet(2);
                changed = true;
            }
        // stacks stand in loose fields: thick where the field noise is high, a lone one here and there elsewhere
        double field = stackField(seed, x0 + 8, z0 + 8) ? OpenLandConfig.stackFieldDensity() : OpenLandConfig.stackLoneDensity();
        if (r.nextDouble() < EndOverhaulConfig.roughSpireChance() * rough * field && spires(level, r, seed, zone, x0, z0, rough, minY, maxY)) {
            STATS.incrementAndGet(3);
            changed = true;
        }
        return changed && prime(level, cx, cz);
    }

    /**
     * Features later in this chunk find the ground by the world-gen heightmaps, which a block change at this stage
     * no longer updates: brings them up to the changed terrain, or they set things in the air or buried.
     */
    private static boolean prime(WorldGenLevel level, int cx, int cz) {
        net.minecraft.world.level.levelgen.Heightmap.primeHeightmaps(level.getChunk(cx, cz),
                java.util.EnumSet.of(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG));
        return true;
    }

    /** Whether (x, z) lies in a field of wind-worn stacks. */
    public static boolean stackField(long seed, int x, int z) {
        return io.github.rowena151.endoverhaul.ground.GroundMath.patchRank(seed ^ STACK_SALT, x, z, OpenLandConfig.stackFieldScale()) > 1 - OpenLandConfig.stackFieldCover();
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
                RoughShapes.Shear s = RoughShapes.shear(seed, i, j, cell, radius, EndOverhaulConfig.roughShearMin(), EndOverhaulConfig.roughShearMax(), EndOverhaulConfig.roughShearWaver());
                if (RoughShapes.shearRoll(seed, i, j) >= EndOverhaulConfig.roughShearChance() * roughness(zone(lattice, s.cx(), s.cz()))) continue;
                rise = Math.max(rise, s.shift(x, z));
            }
        return rise;
    }

    private static boolean shear(WorldGenLevel level, ClusterLattice lattice, long seed, int x0, int z0, int minY, int maxY, @Nullable boolean[] road, RoughCalm calm) {
        int cell = EndOverhaulConfig.roughShearCell();
        double radius = EndOverhaulConfig.roughShearRadius();
        int ci = Math.floorDiv(x0 + 8, cell), cj = Math.floorDiv(z0 + 8, cell);
        java.util.List<RoughShapes.Shear> near = new java.util.ArrayList<>();
        for (int i = ci - 1; i <= ci + 1; i++)
            for (int j = cj - 1; j <= cj + 1; j++) {
                RoughShapes.Shear s = RoughShapes.shear(seed, i, j, cell, radius, EndOverhaulConfig.roughShearMin(), EndOverhaulConfig.roughShearMax(), EndOverhaulConfig.roughShearWaver());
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
                if (road != null && road[x - x0 + (z - z0) * 16]) continue;
                int rise = 0;
                for (RoughShapes.Shear s : near) rise = Math.max(rise, s.shift(x, z));
                if (rise > 0) rise = (int) Math.round(rise * calm.at(x, z)); // down in whole steps, a slope and not a wall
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

    private static boolean terrace(WorldGenLevel level, long seed, int x0, int z0, int minY, @Nullable boolean[] road, RoughCalm calm) {
        double share = EndOverhaulConfig.roughTerraceShare(), edge = EndOverhaulConfig.roughTerraceEdge();
        if (share <= 0) return false;
        int step = EndOverhaulConfig.roughTerraceStep();
        SimplexNoise n = noise(seed);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean changed = false;
        int maxY = Math.min(level.getMaxBuildHeight() - 1, io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling()); // the ground only: the sky layer is drawn after (docs/22)
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) {
                double in = n.getValue(x / 64.0, z / 64.0) - (1 - 2 * share * calm.rough(x, z)); // simplex noise is roughly symmetric around 0
                if (in < 0 || road != null && road[x - x0 + (z - z0) * 16]) continue;
                int top = top(level, p, x, z, minY, maxY);
                if (top < minY) continue;
                // the steps come in over the edge of the stepped land and of ground left alone
                int cut = top - (int) Math.round((top - RoughShapes.terrace(top, step)) * Math.min(1, in / edge) * calm.at(x, z));
                // Keep at least a block of island: a thin edge is not cut through.
                int low = bottom(level, p, x, z, top, minY);
                if (cut <= low) continue;
                for (int y = top; y > cut; y--) level.setBlock(p.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                if (top > cut) changed = true;
            }
        return changed;
    }

    // ---- wind ridges ----

    /** The End Wastes' ridges ({@link WindRidge}) that reach into this chunk, carved on the ground as it lies. */
    private static boolean ridges(WorldGenLevel level, ClusterLattice lattice, int x0, int z0, int minY, int maxY) {
        WindRidge.Settings set = OpenLandConfig.ridges();
        if (set.cover() <= 0) return false;
        List<WindRidge> near = new ArrayList<>();
        WindRidge.near(set, lattice.seed(), x0 + 8, z0 + 8, WindRidge.REACH + 12, near);
        near.removeIf(r -> Math.max(Math.abs(r.x() - x0 - 8), Math.abs(r.z() - z0 - 8)) > WindRidge.REACH + 8 || !stands(level, lattice, r));
        if (near.isEmpty()) return false;
        long seed = lattice.seed();
        BlockState stone = Blocks.END_STONE.defaultBlockState(), worn = io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get().defaultBlockState(),
                slab = io.github.rowena151.endoverhaul.registry.ModEndStone.END_STONE_SLAB.get().defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean changed = false;
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) {
                int up = 0, down = 0;
                for (WindRidge r : near) {
                    int h = r.halves(x, z);
                    up = Math.max(up, h);
                    down = Math.min(down, h);
                }
                if (up == 0 && down == 0) continue;
                int top = top(level, p, x, z, minY, maxY);
                if (top < minY || top + 1 + up / 2 > maxY || !level.getBlockState(p.set(x, top, z)).is(Blocks.END_STONE)) continue;
                boolean thick = true; // an island's rim and a ledge over a cave stay as they are
                for (int k = 1; k <= 3 && thick; k++) thick = level.getBlockState(p.set(x, top - k, z)).is(Blocks.END_STONE);
                if (!thick) continue;
                if (up > 0) {
                    for (int k = 1; k <= up / 2; k++) level.setBlock(p.set(x, top + k, z), k < up / 2 && WindStack.bed(seed, x, top + k, z, OpenLandConfig.stackBedShare()) ? worn : stone, 2);
                    if ((up & 1) == 1) level.setBlock(p.set(x, top + 1 + up / 2, z), slab, 2);
                } else level.setBlock(p.set(x, top, z), down == -1 ? slab : air, 2);
                changed = true;
            }
        return changed;
    }

    /**
     * Whether a ridge stands: all of it in the End Wastes, off a Ragwing's nest and a cave's way in, and clear of any
     * structure. It asks the starts round its own middle, which every chunk it crosses can see, so they all agree.
     */
    public static boolean stands(net.minecraft.world.level.LevelReader level, ClusterLattice lattice, WindRidge r) {
        int x = (int) Math.floor(r.x()), z = (int) Math.floor(r.z()), reach = WindRidge.REACH + 4;
        if (!inWastes(lattice, r)) return false;
        if (EyrieGen.onWildNest(lattice.seed(), x - reach, z - reach, x + reach, z + reach, 2)) return false;
        if (CaveBiomeDensity.sites(lattice).nearMouth(x, z, reach)) return false;
        return !RibbonEdgeFeature.built(level, x, z, reach);
    }

    /** Whether the End Wastes lie under and all round a ridge. */
    public static boolean inWastes(ClusterLattice lattice, WindRidge r) {
        int x = (int) Math.floor(r.x()), z = (int) Math.floor(r.z()), reach = WindRidge.REACH + 8; // to the middle of the farthest chunk it crosses, which place() goes by
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                EndZones.Zone zone = zone(lattice, x + i * reach, z + j * reach);
                if (zone != EndZones.Zone.WASTES && zone != EndZones.Zone.DEEP) return false;
            }
        return true;
    }

    // ---- craters ----

    private static boolean crater(WorldGenLevel level, RandomSource r, int x0, int z0, int minY) {
        int maxY = Math.min(level.getMaxBuildHeight() - 1, io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling()); // the ground only: the sky layer is drawn after (docs/22)
        double radius = 3 + r.nextDouble() * 1.5; // the bowl and its one-block ring stay inside the chunk
        int ri = (int) Math.ceil(radius);
        int ccx = x0 + ri + 1 + r.nextInt(16 - 2 * (ri + 1)), ccz = z0 + ri + 1 + r.nextInt(16 - 2 * (ri + 1));
        if (CaveBiomeDensity.sites(EndLattice.activeOrNull()).nearMouth(ccx, ccz, radius + 1)) return false; // nor a pool that drains into one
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

    /**
     * A wind-worn stack on top ({@link WindStack}; in the plain lands only, the Shelf and the Obsidian Wastes grow their
     * own) and, at times, a hanging spire underneath.
     */
    private static boolean spires(WorldGenLevel level, RandomSource r, long seed, EndZones.Zone zone, int x0, int z0, double rough, int minY, int maxY) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int sx = x0 + 6 + r.nextInt(4), sz = z0 + 6 + r.nextInt(4); // the stack or spire stays inside the chunk
        int top = top(level, p, sx, sz, minY, maxY);
        if (top < minY) return false;
        int low = bottom(level, p, sx, sz, top, minY);
        int min = EndOverhaulConfig.roughSpireMin(), max = EndOverhaulConfig.roughSpireMax();
        double scale = 0.6 + 0.4 * rough;
        int height = (int) Math.round((min + r.nextInt(max - min + 1)) * scale);
        long roll = r.nextLong();
        boolean stands = zone != EndZones.Zone.SHELF && zone != EndZones.Zone.OBSIDIAN && zone != EndZones.Zone.INVERTED;
        WindStack stack = new WindStack(roll, height, Math.toRadians(OpenLandConfig.windDegrees()));
        // never in or beside a cave biome's way in: the column's top there is the shaft's foot, and the stack would plug it (Dec 22)
        stands &= !CaveBiomeDensity.sites(EndLattice.activeOrNull()).nearMouth(sx, sz, stack.reach());
        // nor on the First's road from well to well, which it would bury (Dec 23)
        stands &= !CausewayStones.onRoad(EndLattice.activeOrNull(), sx, sz, stack.reach());
        boolean placed = stands && stack(level, stack, seed, sx, top, sz, x0, z0, minY, maxY);
        if (r.nextDouble() < EndOverhaulConfig.roughHangingChance()) {
            int hang = (int) Math.round((min + r.nextInt(max - min + 1)) * scale * 0.8);
            placed |= hanging(level, r, sx, low, sz, hang, minY);
        }
        return placed;
    }

    /** The stack on the island top at (x, top, z), rooted into the slope under it, and the worn ground downwind of it. */
    private static boolean stack(WorldGenLevel level, WindStack s, long seed, int x, int top, int z, int x0, int z0, int minY, int maxY) {
        if (top + s.height + 1 > maxY) return false;
        BlockState stone = Blocks.END_STONE.defaultBlockState(), worn = io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get().defaultBlockState();
        double share = OpenLandConfig.stackBedShare(), tail = OpenLandConfig.stackScour();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean placed = false;
        int reach = (int) Math.ceil(s.reach());
        // the scour first, so the ground is read before the stack covers it
        for (int bx = x0; bx < x0 + 16; bx++)
            for (int bz = z0; bz < z0 + 16; bz++) {
                if (tail <= 0 || !s.scour(bx - x, bz - z, tail)) continue;
                int y = top(level, p, bx, bz, minY, maxY);
                if (y >= minY && Math.abs(y - top) <= 4 && level.getBlockState(p.set(bx, y, bz)).is(Blocks.END_STONE)) level.setBlock(p, worn, 2);
            }
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++) {
                int bx = x + dx, bz = z + dz;
                if (bx >> 4 != x0 >> 4 || bz >> 4 != z0 >> 4) continue;
                for (int k = -4; k < s.height; k++) {
                    int y = top + 1 + k;
                    if (!s.rock(dx, k, dz)) continue;
                    BlockState was = level.getBlockState(p.set(bx, y, bz));
                    if (!was.isAir() && !was.is(io.github.rowena151.endoverhaul.registry.ModEndStone.END_STONE_SLAB.get())) continue; // a ridge's half step under the foot is filled
                    level.setBlock(p, k >= 0 && WindStack.bed(seed, bx, y, bz, share) ? worn : stone, 2);
                    placed = true;
                }
            }
        return placed;
    }

    /** A hanging spire: a smooth taper down from the island's underside at (x, y, z), into air only. */
    private static boolean hanging(WorldGenLevel level, RandomSource r, int x, int y, int z, int length, int minY) {
        if (length < 3) return false;
        double base = 1.4 + 0.08 * length + r.nextDouble() * 0.6, leanX = (r.nextDouble() - 0.5) * 0.12, leanZ = (r.nextDouble() - 0.5) * 0.12;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState stone = Blocks.END_STONE.defaultBlockState();
        boolean placed = false;
        for (int i = -2; i <= length && y - i >= minY; i++) {
            double rad = Math.max(0.5, RoughShapes.spireRadius(Math.max(0, i) / (double) length, base, 0));
            double cx = x + 0.5 + leanX * i, cz = z + 0.5 + leanZ * i;
            int ri = (int) Math.ceil(rad), mx = (int) Math.floor(cx), mz = (int) Math.floor(cz);
            for (int dx = -ri; dx <= ri; dx++)
                for (int dz = -ri; dz <= ri; dz++) {
                    double ex = mx + dx + 0.5 - cx, ez = mz + dz + 0.5 - cz;
                    if ((dx != 0 || dz != 0) && ex * ex + ez * ez > rad * rad) continue;
                    if (!level.getBlockState(p.set(mx + dx, y - i, mz + dz)).isAir()) continue;
                    level.setBlock(p, stone, 2);
                    placed = true;
                }
        }
        return placed;
    }
}
