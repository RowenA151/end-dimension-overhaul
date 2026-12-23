package io.github.rowena151.endoverhaul.fen;

import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The Breath Fen's landmark (change plan Dec 20, "one Rookery Stack per fen"; mock-up breath_fen/notes.md): an End Stone
 * pillar 18-24 blocks up from the deepest hollow of a fen (the chunk whose fen depth is the deepest within
 * {@code rookerySpacingChunks}), radius 3 at the foot to 2 at the top, with mossy ledges where Grazers nest, a 3x3 tear pool
 * on Fen Silt on top and a tear-fall: a one-wide column of still Void Tears down one side into a sealed pool at its foot.
 * Sealed tears never carry you home, and a column of them lifts you ({@link VoidTearsLift}), so the tear-fall is the way
 * up and out of the hollow. Where the fen is generated dead the pools are dry silt and there is no fall. Built by
 * {@link FenFeature} inside its own chunk (everything within 6 blocks of the chunk's middle), so it is C2ME-safe.
 */
public final class Rookery {
    private Rookery() {}

    private static final long SALT = 0x2C9A41E7B05D3F86L;
    private static final Map<Long, Double> DEPTH = new ConcurrentHashMap<>();
    private static volatile long depthSeed;

    /** Forgets what is cached ({@link io.github.rowena151.endoverhaul.worldgen.WorldGenCaches}). */
    public static void clearCaches() {
        DEPTH.clear();
    }

    private static double depth(ClusterLattice l, int cx, int cz) {
        if (depthSeed != l.seed()) {
            DEPTH.clear();
            depthSeed = l.seed();
        }
        if (DEPTH.size() > 200_000) DEPTH.clear();
        long k = ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
        Double d = DEPTH.get(k);
        if (d == null) {
            // The hollow the fen would sink at the chunk's middle (no mask, full basin): a fen patch's depth only counts on a big, thick island.
            int x = cx * 16 + 8, z = cz * 16 + 8;
            double fen = EndBiomes.fenDepth(l, x, z);
            // not over a cave biome's way in: the Stack would stand on the shaft's foot and plug it (Dec 22, seed 20261214)
            if (fen > 0 && !io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity.sites(l).nearMouth(x, z, 8)) {
                double[] r = {0};
                double f = io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x, z, r);
                d = io.github.rowena151.endoverhaul.terrain.BreathFen.hollow(FenConfig.shape(), fen, f, r[0], 1, 1);
            } else d = 0.0;
            DEPTH.put(k, d);
        }
        return d;
    }

    /** Whether chunk (cx, cz) holds its fen's Stack: the hollow its fen would sink there is the deepest within {@code rookerySpacingChunks} (ties by a seeded roll). */
    public static boolean holds(ClusterLattice l, int cx, int cz) {
        if (!FenConfig.rookery()) return false;
        double d = depth(l, cx, cz);
        if (!(d > 0)) return false;
        int s = FenConfig.rookerySpacing();
        double tie = io.github.rowena151.endoverhaul.city.CityState.roll(l.seed(), cx, 0, cz, 61);
        for (int i = -s; i <= s; i++)
            for (int j = -s; j <= s; j++) {
                if (i == 0 && j == 0) continue;
                double o = depth(l, cx + i, cz + j);
                if (o > d || o == d && io.github.rowena151.endoverhaul.city.CityState.roll(l.seed(), cx + i, 0, cz + j, 61) > tie) return false;
            }
        return true;
    }

    /** Whether End (x, z) in chunk (cx, cz) lies under a Stack (within 7 of its middle): pools keep off. */
    public static boolean near(ClusterLattice l, int cx, int cz, int x, int z) {
        int mx = (cx << 4) + 8, mz = (cz << 4) + 8;
        return (x - mx) * (x - mx) + (z - mz) * (z - mz) <= 64 && holds(l, cx, cz);
    }

    /** The tear-fall's side of the Stack in chunk (cx, cz). */
    public static Direction fallSide(long seed, int cx, int cz) {
        return Direction.from2DDataValue((int) (io.github.rowena151.endoverhaul.city.CityState.roll(seed, cx, 1, cz, 62) * 4));
    }

    /**
     * Builds the Stack in chunk (cx, cz) on its hollow's floor ({@code hollow} blocks deep at the middle); false (nothing
     * built) where the hollow is too shallow or there is no ground. Public for tests via {@link #build(LevelAccessor, BlockPos, RandomSource, Direction, boolean)}.
     */
    public static boolean build(LevelAccessor level, long seed, int cx, int cz, int[] hollow, boolean alive) {
        // The deepest hollow column near the chunk's middle (the Stack's reach stays inside the chunk).
        int best = -1;
        for (int dx = 7; dx <= 9; dx++)
            for (int dz = 7; dz <= 9; dz++) if (best < 0 || hollow[dx * 16 + dz] > hollow[best]) best = dx * 16 + dz;
        if (hollow[best] < FenConfig.rookeryMinHollow()) return false;
        int x = (cx << 4) + best / 16, z = (cz << 4) + best % 16;
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        if (y <= level.getMinBuildHeight() + 4) return false;
        RandomSource r = RandomSource.create(seed ^ SALT ^ (cx * 341873128712L + cz * 132897987541L));
        return build(level, new BlockPos(x, y, z), r, fallSide(seed, cx, cz), alive);
    }

    /** Builds a Stack whose foot stands on the ground under {@code base}, its tear-fall on side {@code fall}. */
    public static boolean build(LevelAccessor level, BlockPos base, RandomSource r, Direction fall, boolean alive) {
        if (!level.getBlockState(base.below()).isSolid()) return false;
        int lo = FenConfig.rookeryHeightMin(), h = lo + r.nextInt(FenConfig.rookeryHeightMax() - lo + 1);
        BlockState stone = Blocks.END_STONE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        BlockState moss = alive ? ModBloom.BREATH_MOSS.get().defaultBlockState() : ModFen.ASHEN_MOSS.get().defaultBlockState();
        BlockState tears = ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
        BlockState silt = ModFen.FEN_SILT.get().defaultBlockState().setValue(FenSiltBlock.DEPTH, 1).setValue(FenSiltBlock.DRY, !alive);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int fx = fall.getStepX(), fz = fall.getStepZ();
        // The pillar, narrowing from 3 to 2, each layer wobbling a little; the tear-fall's column (3 out on its side) stays open.
        for (int dy = 0; dy < h; dy++) {
            double rr = 3.0 - dy / (double) Math.max(1, h - 1) + (r.nextDouble() - 0.5) * 0.5;
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++) {
                    if (dx * dx + dz * dz > rr * rr + 0.25 || dx == 3 * fx && dz == 3 * fz) continue;
                    p.set(base.getX() + dx, base.getY() + dy, base.getZ() + dz);
                    if (replaceable(level.getBlockState(p))) level.setBlock(p, stone, 2);
                }
        }
        // Mossy ledges, spaced up the pillar on the sides away from the fall: where the Grazers nest.
        int ledges = FenConfig.rookeryLedgesMin() + r.nextInt(FenConfig.rookeryLedgesMax() - FenConfig.rookeryLedgesMin() + 1);
        List<Direction> sides = new ArrayList<>();
        for (Direction d : Direction.Plane.HORIZONTAL) if (d != fall) sides.add(d);
        int at = 3;
        for (int i = 0; i < ledges && at < h - 4; i++, at += 4 + r.nextInt(3)) {
            Direction d = sides.get(r.nextInt(sides.size()));
            int jut = FenConfig.rookeryLedgeMin() + r.nextInt(FenConfig.rookeryLedgeMax() - FenConfig.rookeryLedgeMin() + 1);
            Direction across = d.getClockWise();
            for (int out = 2; out <= 2 + jut; out++)
                for (int w = -1; w <= 1; w++) {
                    if (out == 2 + jut && w != 0) continue; // a rounded tip
                    int dx = d.getStepX() * out + across.getStepX() * w, dz = d.getStepZ() * out + across.getStepZ() * w;
                    if (Math.abs(dx) > 6 || Math.abs(dz) > 6) continue;
                    p.set(base.getX() + dx, base.getY() + at - 1, base.getZ() + dz);
                    if (replaceable(level.getBlockState(p))) level.setBlock(p, stone, 2);
                    p.move(Direction.UP);
                    if (replaceable(level.getBlockState(p)) || level.getBlockState(p).is(Blocks.END_STONE)) level.setBlock(p, moss, 2);
                    p.move(Direction.UP);
                    if (!level.getBlockState(p).isAir() && replaceable(level.getBlockState(p))) level.setBlock(p, air, 2);
                }
        }
        // The top: a 3x3 pool on silt in a stone rim, open to the fall's side.
        int top = base.getY() + h - 1;
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > 8) continue;
                boolean in = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                p.set(base.getX() + dx, top, base.getZ() + dz);
                if (in) level.setBlock(p, silt, 2);
                else if (replaceable(level.getBlockState(p))) level.setBlock(p, stone, 2);
                p.move(Direction.UP);
                if (in) level.setBlock(p, alive ? tears : air, 2);
                else if (!(dx == 2 * fx && dz == 2 * fz)) level.setBlock(p, stone, 2);
            }
        if (!alive) return true;
        // The notch over the lip and the fall: still tears down to a sealed pool at the foot.
        level.setBlock(p.set(base.getX() + 2 * fx, top + 1, base.getZ() + 2 * fz), tears, 2);
        level.setBlock(p.set(base.getX() + 2 * fx, top, base.getZ() + 2 * fz), stone, 2);
        int colX = base.getX() + 3 * fx, colZ = base.getZ() + 3 * fz;
        for (int y = top + 1; y >= base.getY(); y--) level.setBlock(p.set(colX, y, colZ), tears, 2);
        // The foot pool: one deep in the floor, silt under it, round the column's foot and one out.
        Direction across = fall.getClockWise();
        for (int out = 3; out <= 4; out++)
            for (int w = -1; w <= 1; w++) {
                int x = base.getX() + fx * out + across.getStepX() * w, z = base.getZ() + fz * out + across.getStepZ() * w;
                level.setBlock(p.set(x, base.getY() - 2, z), silt, 2);
                // Right under the column, stone: the column stays sealed (never carries anyone home) even once the pool dries.
                level.setBlock(p.set(x, base.getY() - 1, z), out == 3 && w == 0 ? stone : tears, 2);
                if (!(out == 3 && w == 0) && replaceable(level.getBlockState(p.set(x, base.getY(), z)))) level.setBlock(p, air, 2);
            }
        return true;
    }

    private static boolean replaceable(BlockState s) {
        return s.isAir() || s.canBeReplaced() || s.is(ModFen.FEN_ASH.get());
    }
}
