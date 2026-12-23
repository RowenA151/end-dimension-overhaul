package io.github.rowena151.endoverhaul.bloom;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModGround;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The ground of a Chorus Grove, in two passes over one chunk.
 *
 * <p>Soil: End Stone stays the Grove's ground; the soils lie in small patches over it ({@link GroundMath#soil}: a
 * Crusted rim, a Pebbled ring, a Chorus Loam core a few blocks deep), their share of the ground ramping up over
 * {@code ground.groveSoilRamp} End blocks from the edge to {@code ground.groveSoilCover} (depth read by
 * {@link #soilDepth}, on a world-aligned grid, so every chunk's pass agrees on every column). Only open ground changes (air above, or vanilla chorus, which roots in the soils), so coral, posts, nests and
 * structures keep the End Stone they stand on. Dead domains keep their soil.
 *
 * <p>Cover: patches of Breath Moss (a full block now, set into the ground) and Grove Sprouts (each on moss), inside the
 * Grove's pockets only, as many as the domain's seeded lushness at the chunk allows ({@link GroveLushness}: full at the
 * nest, main or wild, thin at the edge, none outside). Never the live state: whether the moss spreads or sits quiet is
 * the random tick's business ({@link io.github.rowena151.endoverhaul.ground.BreathMossBlock} reads the life value).
 *
 * <p>Uses only the chunk being decorated, the seed and the lattice's pure maths, so it is thread safe.
 */
public class GroveCoverFeature extends Feature<NoneFeatureConfiguration> {
    public GroveCoverFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int x0 = (o.getX() >> 4) << 4, z0 = (o.getZ() >> 4) << 4;
        ClusterLattice l = EndLattice.forSeed(level.getSeed());
        int placed = soil(level, l, x0, z0);
        double lush = GroveLushness.at(l, x0 + 8, z0 + 8);
        if (lush <= 0) return placed > 0;
        // Cover lies only in the Grove's pockets, by the same world-aligned depth the soil reads.
        double[] grid = samples(l, x0, z0, 0);
        if (grid == null) return placed > 0;
        java.util.function.IntPredicate inside = i -> soilDepth(grid, 0, i & 15, i >> 4) > 0;
        // The chunk's open ground: patches start on it, so an island in a corner of the chunk is not missed.
        java.util.List<Integer> ground = new java.util.ArrayList<>();
        for (int i = 0; i < 256; i++)
            if (inside.test(i) && ground(level, x0 + (i & 15), z0 + (i >> 4)) != null) ground.add(i);
        if (ground.isEmpty()) return placed > 0;
        double share = Math.min(1.0, ground.size() / 64.0); // a quarter chunk of ground takes the full count
        int patches = (int) Math.floor(EndOverhaulConfig.groveMossPatches() * lush * share + r.nextDouble());
        for (int p = 0; p < patches; p++) {
            int c = ground.get(r.nextInt(ground.size())), cx = x0 + (c & 15), cz = z0 + (c >> 4);
            placed += bed(level, r, x0, z0, cx, cz, EndOverhaulConfig.groveMossPatchSize(), inside).size();
        }
        int sprouts = (int) Math.floor(EndOverhaulConfig.groveSprouts() * lush * share + r.nextDouble());
        // Sprouts come up a few together on a bed of moss of their own.
        while (sprouts > 0) {
            int c = ground.get(r.nextInt(ground.size())), some = Math.min(sprouts, 2 + r.nextInt(3));
            sprouts -= some;
            java.util.List<BlockPos> bed = bed(level, r, x0, z0, x0 + (c & 15), z0 + (c >> 4), some + 2 + r.nextInt(3), inside);
            for (; some > 0 && !bed.isEmpty(); some--) {
                BlockPos g = bed.remove(r.nextInt(bed.size()));
                // Mostly plain sprouts; unstable toward the edge, now and then a stable one (the trees' mix).
                level.setBlock(g.above(), io.github.rowena151.endoverhaul.chorus.ChorusTreeFeature.typeAt(l, g.getX() + 0.5, g.getZ() + 0.5, r.nextDouble())
                        .sprout().defaultBlockState(), 2);
                placed++;
            }
        }
        return placed > 0;
    }

    /**
     * One joined bed of about {@code size} blocks of Breath Moss round column (cx, cz) of the chunk at (x0, z0), a little
     * carpet creeping off its rim; returns its moss blocks. Whole beds read as moss, single blocks as noise (Dec 23).
     */
    static java.util.List<BlockPos> bed(WorldGenLevel level, RandomSource r, int x0, int z0, int cx, int cz, int size, java.util.function.IntPredicate inside) {
        BlockState moss = ModBloom.BREATH_MOSS.get().defaultBlockState(), carpet = ModGround.BREATH_MOSS_CARPET.get().defaultBlockState();
        java.util.List<BlockPos> bed = new java.util.ArrayList<>();
        double rad = Math.sqrt(size / Math.PI), turn = r.nextDouble() * Math.PI, flat = 0.65 + 0.35 * r.nextDouble();
        int reach = (int) Math.ceil(rad / Math.sqrt(flat) + 1);
        for (int bx = Math.max(x0, cx - reach); bx <= Math.min(x0 + 15, cx + reach); bx++)
            for (int bz = Math.max(z0, cz - reach); bz <= Math.min(z0 + 15, cz + reach); bz++) {
                double u = (bx - cx) * Math.cos(turn) + (bz - cz) * Math.sin(turn), v = (bz - cz) * Math.cos(turn) - (bx - cx) * Math.sin(turn);
                double d = Math.hypot(u * Math.sqrt(flat), v / Math.sqrt(flat));
                if (d > rad + 1 || !inside.test((bx - x0) | (bz - z0) << 4)) continue;
                BlockPos g = ground(level, bx, bz);
                if (g == null) continue;
                if (d <= rad) {
                    level.setBlock(g, moss, 2);
                    bed.add(g);
                } else if (r.nextInt(4) == 0) level.setBlock(g.above(), carpet, 2);
            }
        return bed;
    }

    /** Surface height {@code y} of column (x, z), or the ground's under it where a pith tree's crown is what stands on top. */
    private static int underCrown(WorldGenLevel level, int x, int y, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, y - 1, z);
        if (!io.github.rowena151.endoverhaul.chorus.ChorusTreeFeature.overhead(level.getBlockState(m))) return y;
        for (int floor = Math.max(level.getMinBuildHeight(), y - 64); m.getY() > floor; m.move(0, -1, 0)) {
            BlockState s = level.getBlockState(m);
            if (!s.isAir() && !io.github.rowena151.endoverhaul.chorus.ChorusTreeFeature.overhead(s)) break;
        }
        return m.getY() + 1;
    }

    /** The top ground block of column (x, z) if it is open moss-able ground (End Stone or a Grove soil, air above), else null. */
    private static BlockPos ground(WorldGenLevel level, int x, int z) {
        // The nest and the Spire keep their own ground (T13).
        if (!io.github.rowena151.endoverhaul.worldgen.EyrieGen.clear(level.getSeed(), x, z)) return null;
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x, z);
        BlockPos p = new BlockPos(x, underCrown(level, x, y, z) - 1, z);
        if (p.getY() <= level.getMinBuildHeight()) return null;
        return level.getBlockState(p).is(ModGround.BREATH_MOSS_REPLACEABLE) && level.getBlockState(p.above()).isAir() ? p : null;
    }

    /** How far End block (x, z) lies inside a Chorus Grove pocket, in End blocks (0 or less outside; see {@link io.github.rowena151.endoverhaul.lattice.EndZones#groveDepth}). */
    public static double inside(ClusterLattice l, int x, int z) {
        return io.github.rowena151.endoverhaul.worldgen.EndBiomes.groveDepth(l, x, z);
    }

    /**
     * How far End block (x, z) lies inside a Grove pocket as the soil and the cover read it: {@link #inside} sampled on
     * a fixed 16-block grid aligned to world coordinates (the chunk corners), bilinear between. Every chunk's pass,
     * and every test, reads the same value for the same column whichever chunk asks, so the soil ramp stays sharp and
     * decoration order cannot change it. Pure lattice maths, thread safe.
     */
    public static double soilDepth(ClusterLattice l, int x, int z) {
        int gx = x >> 4 << 4, gz = z >> 4 << 4;
        double fx = ((x & 15) + 0.5) / 16, fz = ((z & 15) + 0.5) / 16;
        return bilinear(inside(l, gx, gz), inside(l, gx + 16, gz), inside(l, gx, gz + 16), inside(l, gx + 16, gz + 16), fx, fz);
    }

    private static double bilinear(double a, double b, double c, double d, double fx, double fz) {
        return (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz;
    }

    /**
     * The grid samples of {@link #soilDepth} for the chunks within {@code reach} chunks of the one at (x0, z0) (a
     * (2*reach+2)-square array, row-major by z), or null if none is positive (nothing in reach lies in a pocket).
     */
    private static double[] samples(ClusterLattice l, int x0, int z0, int reach) {
        int n = 2 * reach + 2;
        double[] g = new double[n * n];
        boolean any = false;
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) {
                g[i + j * n] = inside(l, x0 + (i - reach) * 16, z0 + (j - reach) * 16);
                any |= g[i + j * n] > 0;
            }
        return any ? g : null;
    }

    /** {@link #soilDepth} at offset (lx, lz) from the chunk {@code samples} was taken around (lx, lz may reach into neighbours). */
    private static double soilDepth(double[] g, int reach, int lx, int lz) {
        int n = 2 * reach + 2, i = (lx >> 4) + reach, j = (lz >> 4) + reach;
        double fx = ((lx & 15) + 0.5) / 16, fz = ((lz & 15) + 0.5) / 16;
        return bilinear(g[i + j * n], g[i + 1 + j * n], g[i + (j + 1) * n], g[i + 1 + (j + 1) * n], fx, fz);
    }

    /**
     * Lays the Grove's soil bands over the chunk at (x0, z0), and over the 8-block rim of each neighbour already
     * decorated (land a later neighbour's features spilled into it, which its own pass could not see); returns how many
     * blocks changed. The band of a column depends only on the column ({@link #soilDepth}, on a world-aligned grid, and
     * the patch rank), so whichever chunk lays it lays the same band, a second pass is a no-op, and decoration order
     * (parallel under C2ME) changes nothing.
     */
    static int soil(WorldGenLevel level, ClusterLattice l, int x0, int z0) {
        int cx = x0 >> 4, cz = z0 >> 4;
        boolean[] done = new boolean[9];
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                done[(dx + 1) + (dz + 1) * 3] = dx == 0 && dz == 0 || decorated(level, cx + dx, cz + dz);
        // The world-aligned grid around this chunk and its neighbours: 16 lattice lookups.
        double[] g = samples(l, x0, z0, 1);
        if (g == null) return 0;
        long seed = level.getSeed();
        double ramp = EndOverhaulConfig.groveSoilRamp(), cover = EndOverhaulConfig.groveSoilCover();
        int scale = EndOverhaulConfig.groveSoilPatchScale(), depth = EndOverhaulConfig.loamDepth();
        BlockState loam = ModGround.CHORUS_LOAM.get().defaultBlockState();
        int changed = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int lx = -8; lx < 24; lx++)
            for (int lz = -8; lz < 24; lz++) {
                if (!done[((lx >> 4) + 1) + ((lz >> 4) + 1) * 3]) continue; // a neighbour still to come lays its own
                double in = soilDepth(g, 1, lx, lz);
                int x = x0 + lx, z = z0 + lz;
                GroundMath.Soil band = GroundMath.soil(in, ramp, GroundMath.patchRank(seed, x, z, scale), cover);
                if (band == GroundMath.Soil.END_STONE) continue;
                int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                if (y <= level.getMinBuildHeight() + 1) continue;
                BlockState s = level.getBlockState(m.set(x, y, z));
                // Through vanilla chorus (and the air under its branches), chorus litter, sprouts and moss carpet to the
                // ground they lie on (chorus roots in every Grove soil; the rest are a thin layer over it).
                for (int floor = Math.max(level.getMinBuildHeight() + 1, y - 64); (overGround(s) || s.isAir()) && y > floor; )
                    s = level.getBlockState(m.set(x, --y, z));
                if (!s.is(Blocks.END_STONE)) continue;
                BlockState top = switch (band) {
                    case CRUSTED -> ModGround.CRUSTED_END_STONE.get().defaultBlockState();
                    case PEBBLED -> ModGround.PEBBLED_LOAM.get().defaultBlockState();
                    default -> loam;
                };
                level.setBlock(m, top, 2);
                changed++;
                if (band == GroundMath.Soil.CRUSTED) continue;
                for (int k = 1; k <= depth; k++) {
                    if (!level.getBlockState(m.set(x, y - k, z)).is(Blocks.END_STONE)) break;
                    level.setBlock(m, loam, 2);
                    changed++;
                }
            }
        return changed;
    }

    /** A thin layer or a plant lying on the Grove's ground: the soil goes on under it. */
    private static boolean overGround(BlockState s) {
        return s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER) || s.getBlock() instanceof io.github.rowena151.endoverhaul.chorus.ChorusLitterBlock
                || s.getBlock() instanceof io.github.rowena151.endoverhaul.chorus.GroveSproutBlock || s.is(ModGround.BREATH_MOSS_CARPET.get())
                || io.github.rowena151.endoverhaul.chorus.ChorusTreeFeature.overhead(s);
    }

    private static boolean decorated(WorldGenLevel level, int cx, int cz) {
        if (!level.hasChunk(cx, cz)) return false;
        return level.getChunk(cx, cz).getPersistedStatus().isOrAfter(net.minecraft.world.level.chunk.status.ChunkStatus.FEATURES);
    }
}
