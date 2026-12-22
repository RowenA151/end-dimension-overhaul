package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.block.VoidTendrilBlock;
import io.github.rowena151.endoverhaul.config.KelpBellConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Void Kelp Forest from above (2026-12-22): its kelp hung only under the islands, so the tops read as bare Wastes.
 * Two things, a chunk at a time. <b>Kelp Crowns</b>: a leaning stalk of Tendril Mat with a ragged crown and tendrils
 * weeping off its edge, mat creeping over the ground at its foot. <b>The fringe</b>: along runs of an island's rim the
 * kelp grows out over the edge and hangs down the side. Everything comes from hashes of the seed and place, every block
 * lands in this chunk, and only the frozen world-gen heights of the columns next to it are read, so chunks agree in any
 * order (C2ME safe).
 */
public class KelpCrownFeature extends Feature<NoneFeatureConfiguration> {
    private static final ResourceKey<Biome> FOREST = ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,
            io.github.rowena151.endoverhaul.EndOverhaul.id("void_kelp_forest"));
    private static final long CROWN = 0x2C7E19B4D05A63F8L, FRINGE = 0x4B9D3E7205C8A61FL;
    /** Farthest a Crown reaches from its foot, so it stays in its chunk. */
    private static final int REACH = 4;

    public KelpCrownFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        long seed = level.getSeed();
        int x0 = ctx.origin().getX() >> 4 << 4, z0 = ctx.origin().getZ() >> 4 << 4;
        if (!EyrieGen.clear(seed, x0 + 8, z0 + 8)) return false; // nothing lives in the breath zone
        // a structure standing (or about to stand) here keeps its ground
        if (level.getChunk(x0 >> 4, z0 >> 4).hasAnyStructureReferences()) return false;
        boolean any = false;
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) any |= fringe(level, seed, x, z);
        double many = KelpBellConfig.crownsPerChunk();
        for (int i = 0; i < Math.ceil(many); i++) {
            if (unit(seed ^ CROWN, x0, i, z0) >= many - i) continue;
            int x = x0 + REACH + (int) (unit(seed ^ CROWN, x0, i + 10, z0) * (16 - 2 * REACH)), z = z0 + REACH + (int) (unit(seed ^ CROWN, x0, i + 20, z0) * (16 - 2 * REACH));
            int top = SkyGround.height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
            BlockPos foot = new BlockPos(x, top, z);
            if (top <= level.getMinBuildHeight() + 2 || !level.getBiome(foot).is(FOREST) || !level.getBlockState(foot).is(Blocks.END_STONE)) continue;
            any |= crown(level, seed, foot) > 0;
        }
        return any;
    }

    private static double unit(long salt, int x, int y, int z) {
        return GroundMath.unit(salt, x, y, z);
    }

    private static BlockState mat() {
        return ModWorldgen.TENDRIL_MAT.get().defaultBlockState();
    }

    /**
     * Grows a Kelp Crown from the End Stone at {@code foot}, within {@link #REACH} of it. Returns the blocks placed (0 where
     * there is no room). Any level: public for game tests.
     */
    public static int crown(LevelAccessor level, long seed, BlockPos foot) {
        long s = seed ^ CROWN;
        int fx = foot.getX(), fy = foot.getY(), fz = foot.getZ();
        int lo = KelpBellConfig.crownMin(), tall = lo + (int) (Math.pow(unit(s, fx, 1, fz), 1.4) * (KelpBellConfig.crownMax() - lo + 1));
        for (int y = 1; y <= tall + 2; y++) if (!level.getBlockState(foot.above(y)).isAir()) return 0;
        double lean = unit(s, fx, 2, fz) * Math.PI * 2, far = 0.6 + unit(s, fx, 3, fz) * 1.1;
        int n = 0, cx = fx, cz = fz;
        // The stalk leans as it climbs, a block at a time, each block touching the last.
        for (int y = 1; y <= tall; y++) {
            double t = Math.pow(y / (double) tall, 1.6) * far;
            int x = fx + (int) Math.round(Math.cos(lean) * t), z = fz + (int) Math.round(Math.sin(lean) * t);
            if (x != cx && z != cz) n += put(level, new BlockPos(x, fy + y - 1, cz), mat());
            if (x != cx || z != cz) n += put(level, new BlockPos(x, fy + y - 1, z), mat());
            cx = x;
            cz = z;
            n += put(level, new BlockPos(x, fy + y, z), mat());
        }
        // The crown: lobed, a block thick with a smaller cap on the taller ones, the outermost blocks drooping one down.
        double r = Math.min(REACH - far, 1.6 + tall * 0.17), p = unit(s, fx, 4, fz) * 6.28;
        int reach = (int) Math.ceil(r);
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++) {
                double d = Math.hypot(dx, dz), edge = r * (0.86 + 0.2 * Math.sin(3 * Math.atan2(dz, dx) + p));
                if (d > edge) continue;
                boolean rim = d > edge - 1;
                int x = cx + dx, z = cz + dz, y = fy + tall + (rim && r > 2 ? 0 : 1);
                if (Math.max(Math.abs(x - fx), Math.abs(z - fz)) > REACH) continue;
                n += put(level, new BlockPos(x, y, z), mat());
                if (r > 2.4 && d < r * 0.42) n += put(level, new BlockPos(x, y + 1, z), mat());
                if (d < 0.5 || unit(s, x, 5, z) >= (rim ? 0.72 : 0.16)) continue;
                // the longest strands brush the ground, most stop well short of it
                int len = 1 + (int) (unit(s, x, 6, z) * (tall + 1));
                n += strand(level, s, new BlockPos(x, y - 1, z), len, KelpBellConfig.podChance() * 1.5);
            }
        // The mat at its foot, thinning outward.
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 3.3 || d > 1.1 && unit(s, fx + dx, 7, fz + dz) >= KelpBellConfig.crownMat() * (1.6 - d * 0.32)) continue;
                for (int dy = 2; dy >= -2; dy--) {
                    BlockPos g = foot.offset(dx, dy, dz);
                    if (!level.getBlockState(g).is(Blocks.END_STONE)) continue;
                    if (level.getBlockState(g.above()).isSolid() && d > 0) break; // under something
                    level.setBlock(g, mat(), 2);
                    n++;
                    break;
                }
            }
        return n;
    }

    /**
     * Kelp over the rim: this column is open beside a rim {@code fringeDrop} or more above whatever is under it. A block of mat
     * grows out level with that rim and a strand hangs from it. The columns of a run go by a slow noise along the rim.
     */
    private static boolean fringe(WorldGenLevel level, long seed, int x, int z) {
        double run = GroundMath.noise(seed ^ FRINGE, x, z, 7) * 0.5 + 0.5, share = KelpBellConfig.fringeShare();
        if (run * 0.8 + unit(seed ^ FRINGE, x, 0, z) * 0.2 >= share) return false;
        int here = SkyGround.height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1, rim = Integer.MIN_VALUE;
        BlockPos from = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int y = SkyGround.height(level, Heightmap.Types.WORLD_SURFACE_WG, x + d.getStepX(), z + d.getStepZ()) - 1;
            if (y > rim) {
                rim = y;
                from = new BlockPos(x + d.getStepX(), y, z + d.getStepZ());
            }
        }
        if (from == null || rim <= level.getMinBuildHeight() + 2 || rim - here < KelpBellConfig.fringeDrop() || !level.getBiome(from).is(FOREST)) return false;
        return over(level, seed, new BlockPos(x, rim, z)) > 0;
    }

    /** The mat grown out at {@code at} and the strand under it. Returns the blocks placed. Public for game tests. */
    public static int over(LevelAccessor level, long seed, BlockPos at) {
        if (!level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()) return 0;
        int lo = KelpBellConfig.fringeMin(), len = lo + (int) (Math.pow(unit(seed ^ FRINGE, at.getX(), 1, at.getZ()), 1.3) * (KelpBellConfig.fringeMax() - lo + 1));
        level.setBlock(at, mat(), 2);
        return 1 + strand(level, seed ^ FRINGE, at.below(), len, KelpBellConfig.podChance());
    }

    /** Hangs up to {@code len} of tendril down from {@code top} (which must have something to hang from). */
    private static int strand(LevelAccessor level, long salt, BlockPos top, int len, double pods) {
        BlockState t = ModWorldgen.VOID_TENDRIL.get().defaultBlockState();
        int n = 0;
        for (; n < len; n++) {
            BlockPos p = top.below(n);
            if (p.getY() <= level.getMinBuildHeight() + 1 || !level.getBlockState(p).isAir() || !t.canSurvive(level, p)) break;
            level.setBlock(p, t.setValue(VoidTendrilBlock.PODS, unit(salt, p.getX(), p.getY(), p.getZ()) < pods), 2);
        }
        return n;
    }

    private static int put(LevelAccessor level, BlockPos p, BlockState s) {
        if (!level.getBlockState(p).isAir() && !level.getBlockState(p).is(ModWorldgen.VOID_TENDRIL.get())) return 0;
        level.setBlock(p, s, 2);
        return 1;
    }
}
