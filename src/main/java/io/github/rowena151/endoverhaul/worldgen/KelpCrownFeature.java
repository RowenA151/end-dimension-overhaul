package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.block.VoidTendrilBlock;
import io.github.rowena151.endoverhaul.config.KelpBellConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.terrain.KelpTower;
import java.util.ArrayList;
import java.util.List;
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
 * Three things, a chunk at a time. <b>Tall kelp</b> (Dec 23), in groves with clearings between them: stalks two to four
 * times a Crown's height, all bent the way the wind blows ({@link KelpTower}). <b>Kelp Crowns</b>, thick under them and few
 * in the clearings, with runners and young kelp between them ({@link KelpFloor}): a leaning stalk of Tendril Mat with a ragged crown and tendrils weeping off its edge, mat creeping
 * over the ground at its foot. <b>The fringe</b>: along runs of an island's rim the
 * kelp grows out over the edge and hangs down the side. Everything comes from hashes of the seed and place, and only
 * the frozen world-gen heights are read. A kelp's foot stands in this chunk and its head may lean over the next one,
 * for kept within its chunk the forest stood in rows; the next chunk's own shaping looks past it ({@link KelpOver}).
 * Tall kelp with no clear room is left out (C2ME safe).
 */
public class KelpCrownFeature extends Feature<NoneFeatureConfiguration> {
    private static final ResourceKey<Biome> FOREST = ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,
            io.github.rowena151.endoverhaul.EndOverhaul.id("void_kelp_forest"));
    private static final long CROWN = 0x2C7E19B4D05A63F8L, FRINGE = 0x4B9D3E7205C8A61FL, TOWER = 0x6E1F83D25AC07B94L;
    /** Farthest a Crown reaches from its foot. */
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
        boolean grove = grove(seed, x0 + 8, z0 + 8);
        double tall = KelpBellConfig.towersPerChunk();
        List<BlockPos> ways = new ArrayList<>(); // the strands to climb by, which the crowns grown under them leave open
        for (int i = 0; i < Math.ceil(tall); i++) {
            if (unit(seed ^ TOWER, x0, i, z0) >= tall - i) continue;
            KelpTower kelp = shape(GroundMath.hash(seed ^ TOWER, x0, i + 30, z0));
            int x = x0 + (int) (unit(seed ^ TOWER, x0, i + 10, z0) * 16), z = z0 + (int) (unit(seed ^ TOWER, x0, i + 20, z0) * 16);
            if (!room(level, seed, x0, z0, x + kelp.minX, z + kelp.minZ, x + kelp.maxX, z + kelp.maxZ)) continue;
            BlockPos foot = grove(seed, x, z) ? foot(level, x, z) : null;
            if (foot == null || tower(level, seed, foot, kelp) == 0) continue;
            any = true;
            if (kelp.ladder != null) ways.add(foot.offset(kelp.ladder.x(), kelp.ladder.y(), kelp.ladder.z()));
        }
        double many = KelpBellConfig.crownsPerChunk() * (grove ? 1 : KelpBellConfig.clearingCrowns());
        for (int i = 0; i < Math.ceil(many); i++) {
            if (unit(seed ^ CROWN, x0, i, z0) >= many - i) continue;
            int x = x0 + (int) (unit(seed ^ CROWN, x0, i + 10, z0) * 16), z = z0 + (int) (unit(seed ^ CROWN, x0, i + 20, z0) * 16);
            BlockPos foot = room(level, seed, x0, z0, x - REACH, z - REACH, x + REACH, z + REACH) ? foot(level, x, z) : null;
            if (foot != null) any |= crown(level, seed, foot, ways) > 0;
        }
        return KelpFloor.grow(level, seed, x0, z0, grove) || any;
    }

    /** Whether kelp may stand over all of (ax, az) to (bx, bz): within the chunks next to this one, none of which holds a structure or an Eyrie's breath. */
    private static boolean room(WorldGenLevel level, long seed, int x0, int z0, int ax, int az, int bx, int bz) {
        if (ax < x0 - 16 || az < z0 - 16 || bx > x0 + 31 || bz > z0 + 31) return false; // only far over the default heights
        for (int cx = ax >> 4; cx <= bx >> 4; cx++)
            for (int cz = az >> 4; cz <= bz >> 4; cz++)
                if ((cx != x0 >> 4 || cz != z0 >> 4) && level.getChunk(cx, cz).hasAnyStructureReferences()) return false;
        for (int k = 0; k < 9; k++) if (!EyrieGen.clear(seed, ax + (bx - ax) * (k % 3) / 2, az + (bz - az) * (k / 3) / 2)) return false;
        return true;
    }

    /** Whether (x, z) lies in one of the forest's groves, where the tall kelp stands. */
    public static boolean grove(long seed, int x, int z) {
        return GroundMath.patchRank(seed ^ TOWER, x, z, KelpBellConfig.groveScale()) > 1 - KelpBellConfig.groveShare();
    }

    /** The End Stone top of column (x, z), or null where kelp has no footing, would grow down in or over a cave biome's way in, or it isn't the forest. */
    static BlockPos foot(WorldGenLevel level, int x, int z) {
        if (CaveBiomeDensity.roofsMouth(io.github.rowena151.endoverhaul.lattice.EndLattice.forSeed(level.getSeed()), x, z, REACH)) return null;
        int top = SkyGround.height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        BlockPos foot = new BlockPos(x, top, z);
        return top <= level.getMinBuildHeight() + 2 || !level.getBiome(foot).is(FOREST) || !level.getBlockState(foot).is(Blocks.END_STONE) ? null : foot;
    }

    /** A tall kelp of the forest: its height, and its bend the way the wind blows. */
    public static KelpTower shape(long roll) {
        int lo = KelpBellConfig.towerMin();
        // most stand middling high, one in several far over the rest
        int tall = lo + (int) (Math.pow(unit(roll, 1, 0, 0), 1.5) * (KelpBellConfig.towerMax() - lo + 1));
        double wind = Math.toRadians(io.github.rowena151.endoverhaul.config.OpenLandConfig.windDegrees()) + (unit(roll, 2, 0, 0) - 0.5) * 0.6;
        KelpTower kelp = new KelpTower(roll, tall, wind);
        for (int k = 1; k < 9 && kelp.ladder == null; k++) kelp = new KelpTower(GroundMath.hash(roll, k, 0, 0), tall, wind); // one in a thousand has no way up
        return kelp;
    }

    /**
     * Grows a tall kelp from the End Stone at {@code foot}, its foot's mat within the foot's chunk. Returns the blocks placed:
     * 0 where its stalk, blades, crown or the strand to climb by would run into something. Any level: public for game tests.
     */
    public static int tower(LevelAccessor level, long seed, BlockPos foot, KelpTower kelp) {
        long s = seed ^ TOWER;
        for (KelpTower.At a : kelp.mat)
            if ((a.y() > 2 || a.x() == 0 && a.z() == 0) && !level.getBlockState(foot.offset(a.x(), a.y(), a.z())).isAir()) return 0;
        if (kelp.ladder != null) // nor would its climbing strand reach the ground
            for (int y = 4; y <= kelp.ladder.y(); y++) if (!level.getBlockState(foot.offset(kelp.ladder.x(), y, kelp.ladder.z())).isAir()) return 0;
        int n = 0;
        for (KelpTower.At a : kelp.mat) n += put(level, foot.offset(a.x(), a.y(), a.z()), mat());
        for (var e : kelp.strands.entrySet()) {
            KelpTower.At a = e.getKey();
            // the way up runs on down to the ground where that lies lower than the foot
            n += strand(level, s, foot.offset(a.x(), a.y(), a.z()), e.getValue() + (a.equals(kelp.ladder) ? 8 : 0), KelpBellConfig.podChance());
        }
        return n + footMat(level, s, foot, 4);
    }

    private static double unit(long salt, int x, int y, int z) {
        return GroundMath.unit(salt, x, y, z);
    }

    static BlockState mat() {
        return ModWorldgen.TENDRIL_MAT.get().defaultBlockState();
    }

    /**
     * Grows a Kelp Crown from the End Stone at {@code foot}, within {@link #REACH} of it. Returns the blocks placed (0 where
     * there is no room). Any level: public for game tests.
     */
    public static int crown(LevelAccessor level, long seed, BlockPos foot) {
        return crown(level, seed, foot, List.of());
    }

    /** {@code open}: the top blocks of strands that lead up a tall kelp. A stalk makes way for them, a crown grows round them. */
    public static int crown(LevelAccessor level, long seed, BlockPos foot, List<BlockPos> open) {
        long s = seed ^ CROWN;
        int fx = foot.getX(), fy = foot.getY(), fz = foot.getZ();
        int lo = KelpBellConfig.crownMin(), tall = lo + (int) (Math.pow(unit(s, fx, 1, fz), 1.4) * (KelpBellConfig.crownMax() - lo + 1));
        for (int y = 1; y <= tall + 2; y++) if (!level.getBlockState(foot.above(y)).isAir()) return 0;
        for (BlockPos w : open) if (Math.max(Math.abs(w.getX() - fx), Math.abs(w.getZ() - fz)) <= 2) return 0; // the stalk leans up to 1.7
        double lean = unit(s, fx, 2, fz) * Math.PI * 2, far = 0.6 + unit(s, fx, 3, fz) * 1.1;
        int n = 0, cx = fx, cz = fz;
        // The stalk leans as it climbs, a block at a time, each block touching the last.
        List<BlockPos> stalk = new ArrayList<>();
        for (int y = 1; y <= tall; y++) {
            double t = Math.pow(y / (double) tall, 1.6) * far;
            int x = fx + (int) Math.round(Math.cos(lean) * t), z = fz + (int) Math.round(Math.sin(lean) * t);
            if (x != cx && z != cz) stalk.add(new BlockPos(x, fy + y - 1, cz));
            if (x != cx || z != cz) stalk.add(new BlockPos(x, fy + y - 1, z));
            cx = x;
            cz = z;
            stalk.add(new BlockPos(x, fy + y, z));
        }
        for (BlockPos p : stalk) if (p.getY() > fy && !level.getBlockState(p).isAir() && !level.getBlockState(p).is(Blocks.END_STONE)) return 0; // another kelp's strand
        for (BlockPos p : stalk) n += put(level, p, mat());
        // The crown: lobed, a block thick with a smaller cap on the taller ones, the outermost blocks drooping one down.
        double r = Math.min(REACH - far, 1.6 + tall * 0.17), p = unit(s, fx, 4, fz) * 6.28;
        int reach = (int) Math.ceil(r);
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++) {
                double d = Math.hypot(dx, dz), edge = r * (0.86 + 0.2 * Math.sin(3 * Math.atan2(dz, dx) + p));
                if (d > edge) continue;
                boolean rim = d > edge - 1;
                int x = cx + dx, z = cz + dz, y = fy + tall + (rim && r > 2 ? 0 : 1);
                if (Math.max(Math.abs(x - fx), Math.abs(z - fz)) > REACH || open.stream().anyMatch(w -> w.getX() == x && w.getZ() == z)) continue;
                n += put(level, new BlockPos(x, y, z), mat());
                if (r > 2.4 && d < r * 0.42) n += put(level, new BlockPos(x, y + 1, z), mat());
                if (d < 0.5 || unit(s, x, 5, z) >= (rim ? 0.72 : 0.16)) continue;
                // the longest strands brush the ground, most stop well short of it
                int len = 1 + (int) (unit(s, x, 6, z) * (tall + 1));
                n += strand(level, s, new BlockPos(x, y - 1, z), len, KelpBellConfig.podChance() * 1.5);
            }
        return n + footMat(level, s, foot, 3);
    }

    /** Lays the mat at a stalk's foot, thinning outward to {@code reach} blocks. Returns the blocks laid. */
    private static int footMat(LevelAccessor level, long s, BlockPos foot, int reach) {
        int n = 0;
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++) {
                double d = Math.hypot(dx, dz);
                if (foot.getX() + dx >> 4 != foot.getX() >> 4 || foot.getZ() + dz >> 4 != foot.getZ() >> 4) continue;
                if (d > reach + 0.3 || d > 1.1 && unit(s, foot.getX() + dx, 7, foot.getZ() + dz) >= KelpBellConfig.crownMat() * (1.6 - d * 0.96 / reach)) continue;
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

    /** How far into a clump of the fringe a column is: 0 outside, rising to 1 at its thickest. The clumps go by a slow noise along the rim, a little ragged. */
    private static double clump(long seed, int x, int z) {
        double share = KelpBellConfig.fringeShare();
        if (share <= 0) return 0;
        double run = (GroundMath.noise(seed ^ FRINGE, x, z, 7) * 0.5 + 0.5) * 0.93 + unit(seed ^ FRINGE, x, 0, z) * 0.07;
        return Math.max(0, Math.min(1, (share - run) / Math.min(share, 0.14))); // the noise keeps near its middle
    }

    /**
     * Kelp spilling over the rim, in clumps (2026-12-22: single strands a block or two apart read as a fence). Beside a rim
     * {@code fringeDrop} or more above whatever is under it, mat grows out level with the rim and hangs down in a
     * skirt, strands under it, both longest in the middle of a clump. On the rim itself the mat creeps a block or two inland.
     */
    private static boolean fringe(WorldGenLevel level, long seed, int x, int z) {
        double in = clump(seed, x, z);
        if (in <= 0 || underSky(level, x, z)) return false;
        int here = top(level, x, z), rim = Integer.MIN_VALUE, low = Integer.MAX_VALUE;
        BlockPos from = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int y = top(level, x + d.getStepX(), z + d.getStepZ());
            low = Math.min(low, y);
            if (y > rim) {
                rim = y;
                from = new BlockPos(x + d.getStepX(), y, z + d.getStepZ());
            }
        }
        int floor = level.getMinBuildHeight() + 2, drop = KelpBellConfig.fringeDrop();
        // In the thick of a clump the corners between two faces fill too, so it hangs as one mass and not a row of strands.
        if (rim - here < drop && in > 0.3) for (int c = 0; c < 4; c++) {
            int cx = x + (c & 1) * 2 - 1, cz = z + (c & 2) - 1, y = top(level, cx, cz);
            // only beside a face that is in the clump too, or it would touch the rim by an edge and nothing else
            if (y - here >= drop && y > rim && (clump(seed, cx, z) > 0 || clump(seed, x, cz) > 0)) {
                rim = y;
                from = new BlockPos(cx, y, cz);
            }
        }
        // the rim of a cave biome's way in is no brink: a skirt there would stop the shaft up
        if (CaveBiomeDensity.sites(io.github.rowena151.endoverhaul.lattice.EndLattice.forSeed(level.getSeed())).nearMouth(x, z, 5)) return false; // 5: a breach's shaft wanders
        if (from != null && rim > floor && rim - here >= drop) return level.getBiome(from).is(FOREST) && over(level, seed, new BlockPos(x, rim, z), in) > 0;
        if (here <= floor) return false;
        // On top: the rim's own block, and in the thick of a clump the one behind it.
        boolean edge = here - low >= drop;
        if (!edge) {
            if (in < 0.45) return false;
            for (Direction d : Direction.Plane.HORIZONTAL) edge |= here - top(level, x + 2 * d.getStepX(), z + 2 * d.getStepZ()) >= drop;
            if (!edge || unit(seed ^ FRINGE, x, 2, z) >= in) return false;
        }
        BlockPos at = new BlockPos(x, here, z);
        if (!level.getBlockState(at).is(Blocks.END_STONE) || !level.getBiome(at).is(FOREST)) return false;
        level.setBlock(at, mat(), 2);
        return true;
    }

    /**
     * Whether a sky island stands over any column the fringe reads from (x, z). Its ground could only be found by scanning live
     * blocks: the kelp just grown would read as a new rim and creep out over the void, and a neighbour chunk would read
     * differently once decorated. So the fringe leaves those columns alone.
     */
    private static boolean underSky(WorldGenLevel level, int x, int z) {
        int ceiling = io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling() + 1;
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++)
                if ((dx == 0 || dz == 0 || Math.abs(dx) + Math.abs(dz) == 2) && level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x + dx, z + dz) > ceiling) return true;
        return false;
    }

    /** The frozen world-gen height of a column's top block (no sky island over it: {@link #underSky}). */
    private static int top(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
    }

    /** The mat grown out at {@code at}, its skirt and the strand under it, {@code in} (0 to 1) of the way into a clump. Returns the blocks placed. Public for game tests. */
    public static int over(LevelAccessor level, long seed, BlockPos at, double in) {
        if (!level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()) return 0;
        long s = seed ^ FRINGE;
        int lo = KelpBellConfig.fringeMin(), x = at.getX(), z = at.getZ(), n = 1;
        double r = unit(s, x, 1, z);
        int len = lo + (int) Math.round(Math.pow(in, 0.8) * (0.55 + 0.45 * r) * (KelpBellConfig.fringeMax() - lo)), skirt = (int) (in * KelpBellConfig.fringeSkirt() * (0.4 + r) + 0.5);
        level.setBlock(at, mat(), 2);
        while (n <= skirt && at.getY() - n > level.getMinBuildHeight() + 1 && level.getBlockState(at.below(n)).isAir()) level.setBlock(at.below(n++), mat(), 2);
        return n + strand(level, s, at.below(n), len, KelpBellConfig.podChance());
    }

    /** Hangs up to {@code len} of tendril down from {@code top} (which must have something to hang from). */
    static int strand(LevelAccessor level, long salt, BlockPos top, int len, double pods) {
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
        if (!level.getBlockState(p).isAir()) return 0; // nor a tendril: it may be the way up another kelp
        level.setBlock(p, s, 2);
        return 1;
    }
}
