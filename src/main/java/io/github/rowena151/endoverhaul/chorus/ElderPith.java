package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.GroveConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.worldgen.EyrieGen;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The Chorus Grove's landmark and roof (change plan Dec 20, Biome decisions: Chorus Grove; mock-up chorus_grove/notes.md).
 * <ul>
 *   <li>The <b>Elder Pith</b>: one giant candelabra per pocket, in the chunk whose pocket depth is the deepest of all the
 *   chunks {@code elderSpacingChunks} round it. 26-30 tall, a 3x3 Chorus Pith trunk on a 5x5 flared foot round the
 *   geode hollow (always there, one Budding Amethyst wall at least), four arms out 4-5 that turn up 10-12 into chorus
 *   crowns, a centre leader over them all. Its centre leader is a crown Wyrms favour ({@code elderEggPreference}).</li>
 *   <li>The <b>Pith Canopy</b>: deeper than {@code canopyMinDepth} into a pocket, one pith tree per {@code canopyCell}
 *   cell, so crowns touch into one roof, with {@code canopyGapShare} of cells left open as leap gaps.</li>
 * </ul>
 * Placement is pure seed and pocket maths (cached per chunk), and every tree stays within 10 blocks of a trunk kept
 * near its chunk's middle, so this is safe on any world-gen thread.
 */
public final class ElderPith {
    private ElderPith() {}

    /** Pocket depth at chunk centres, by seed: the Elder test asks each chunk's neighbours, so many chunks ask the same ones. */
    private static final Map<Long, Double> DEPTH = new ConcurrentHashMap<>();
    private static volatile long depthSeed;

    private static double depth(ClusterLattice l, int cx, int cz) {
        if (depthSeed != l.seed()) {
            DEPTH.clear();
            depthSeed = l.seed();
        }
        if (DEPTH.size() > 200_000) DEPTH.clear();
        long k = ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
        Double d = DEPTH.get(k);
        if (d == null) {
            d = EndBiomes.groveDepth(l, cx * 16 + 8.0, cz * 16 + 8.0);
            // Only land holds the Elder (biomes follow noise, so a pocket may lie mostly over the sea, Dec 21): a chunk
            // over the void counts as no pocket, and the deepest land chunk of the pocket holds it.
            if (d > 0 && io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, cx * 16 + 8, cz * 16 + 8) < io.github.rowena151.endoverhaul.config.GroveConfig.elderMinIsland())
                d = 0.0;
            DEPTH.put(k, d);
        }
        return d;
    }

    /** Whether chunk (cx, cz) holds its pocket's Elder: deep enough, and the deepest chunk within {@code elderSpacingChunks} (ties by a seeded roll). */
    public static boolean holdsElder(ClusterLattice l, int cx, int cz) {
        double d = depth(l, cx, cz);
        if (d < GroveConfig.elderMinDepth() || d <= 0) return false;
        int s = GroveConfig.elderSpacing();
        double tie = roll(l.seed(), cx, cz, 91);
        for (int i = -s; i <= s; i++)
            for (int j = -s; j <= s; j++) {
                if (i == 0 && j == 0) continue;
                double o = depth(l, cx + i, cz + j);
                if (o > d || o == d && roll(l.seed(), cx + i, cz + j, 91) > tie) return false;
            }
        return true;
    }

    /** End (x, z) of the Elder's trunk in chunk (cx, cz), or null where the chunk holds none: the chunk's middle, up to 2 off. */
    public static int[] site(ClusterLattice l, int cx, int cz) {
        if (!GroveConfig.elder() || !holdsElder(l, cx, cz)) return null;
        long seed = l.seed();
        return new int[] {cx * 16 + 6 + (int) (roll(seed, cx, cz, 92) * 5), cz * 16 + 6 + (int) (roll(seed, cx, cz, 93) * 5)};
    }

    /** Grows the Elder of chunk (cx, cz), if it holds one and there is ground for it. */
    public static boolean place(WorldGenLevel level, ClusterLattice l, int cx, int cz, RandomSource r) {
        int[] s = site(l, cx, cz);
        if (s == null || EyrieGen.inSpire(level.getSeed(), s[0], s[1], 10) || !EyrieGen.clearForChorus(level.getSeed(), s[0], s[1], 10)) return false;
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, s[0], s[1]);
        // down through what grows on the ground (chorus, litter, sprouts: the trunk takes their place) to the ground itself
        while (y > level.getMinBuildHeight() + 2 && ChorusTreeFeature.open(level.getBlockState(new BlockPos(s[0], y - 1, s[1])))) y--;
        BlockPos base = new BlockPos(s[0], y, s[1]);
        if (y <= level.getMinBuildHeight() + 1 || !level.getBlockState(base.below()).is(Blocks.END_STONE) && !level.getBlockState(base.below()).is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND))
            return false;
        int lo = GroveConfig.elderHeightMin();
        ChorusType type = ChorusTreeFeature.typeAt(l, s[0] + 0.5, s[1] + 0.5, r.nextDouble());
        return grow(level, base, r, lo + r.nextInt(GroveConfig.elderHeightMax() - lo + 1), type);
    }

    /**
     * Grows an Elder Pith {@code height} tall on {@code base} (the first block over the ground); false if the space above
     * is not open. See the class comment for its shape.
     */
    public static boolean grow(LevelAccessor level, BlockPos base, RandomSource r, int height, ChorusType type) {
        for (int dy = 1; dy < height + 2; dy++)
            if (!ChorusTreeFeature.open(level.getBlockState(base.above(dy)))) return false;
        BlockState pith = ModChorusWood.CHORUS_PITH.get().defaultBlockState();
        BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState(), budding = Blocks.BUDDING_AMETHYST.defaultBlockState();
        int riseMax = GroveConfig.elderRiseMax(), core = Math.min(EndOverhaulConfig.treeCoreHeight() + 1, Math.max(3, height - riseMax - 6));
        int trunk = Math.max(core + 2, height - riseMax - 3); // the 3x3 runs up to the arms
        double buddingChance = EndOverhaulConfig.treeBuddingChance();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy < height; dy++) {
            // The 5x5 flared foot, a smaller flare over it, the 3x3 to the arms, then the one-wide centre leader.
            int reach = dy == 0 ? 8 : dy == 1 ? 5 : dy < trunk ? 2 : 0;
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    int d2 = dx * dx + dz * dz;
                    if (d2 > reach) continue;
                    p.set(base.getX() + dx, base.getY() + dy, base.getZ() + dz);
                    BlockState st = pith;
                    if (dy >= 1 && dy <= core) {
                        if (d2 == 0) st = dy == 1 || dy == core ? amethyst : dy == 2
                                ? Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP)
                                : Blocks.AIR.defaultBlockState();
                        else if (d2 == 1 && dy > 1 && dy < core && r.nextDouble() < buddingChance) st = budding;
                    }
                    BlockState cur = level.getBlockState(p);
                    if (ChorusTreeFeature.trunkSpace(cur) || dy == 0 && cur.is(Blocks.END_STONE)) level.setBlock(p, st, 2);
                }
        }
        BlockPos side = base.above(2).relative(Direction.Plane.HORIZONTAL.getRandomDirection(r));
        if (!level.getBlockState(side).is(Blocks.BUDDING_AMETHYST)) level.setBlock(side, budding, 2);
        ChorusTreeFeature.fillUnder(level, base, 8, pith);
        // Roots out past the foot where there is ground to lie on.
        for (Direction d : Direction.Plane.HORIZONTAL)
            for (int k = 3; k <= 5; k++) {
                BlockPos root = base.relative(d, k);
                if (k > 3 && r.nextInt(3) == 0) break;
                if (!ChorusTreeFeature.open(level.getBlockState(root)) || ChorusTreeFeature.open(level.getBlockState(root.below()))) break;
                level.setBlock(root, pith.setValue(RotatedPillarBlock.AXIS, d.getAxis()), 2);
            }
        int vineMax = EndOverhaulConfig.treeVineLength(), spread = GroveConfig.elderCrownSpread();
        List<Direction> dirs = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
        net.minecraft.Util.shuffle(dirs, r);
        int armLo = GroveConfig.elderArmMin(), riseLo = GroveConfig.elderRiseMin();
        for (int a = 0; a < Math.min(GroveConfig.elderArms(), dirs.size()); a++) {
            Direction d = dirs.get(a);
            int out = armLo + r.nextInt(GroveConfig.elderArmMax() - armLo + 1);
            BlockPos at = base.above(trunk - 1);
            for (int i = 1; i <= out; i++) {
                at = at.relative(d);
                if (i < 2) continue; // inside the 3x3
                if (!ChorusTreeFeature.open(level.getBlockState(at))) break;
                level.setBlock(at, pith.setValue(RotatedPillarBlock.AXIS, d.getAxis()), 2);
                if (r.nextDouble() < EndOverhaulConfig.treeVineChance()) Driftvine.hang(level, at, 1 + r.nextInt(vineMax), r);
            }
            if (!level.getBlockState(at).is(ModChorusWood.CHORUS_PITH.get())) continue;
            // Each arm rises short of the centre leader, so the Elder reads as a candelabra.
            int up = Math.min(riseLo + r.nextInt(riseMax - riseLo + 1), height - trunk - 2);
            boolean rising = true;
            for (int i = 0; i < up && rising; i++) {
                at = at.above();
                if (ChorusTreeFeature.open(level.getBlockState(at))) level.setBlock(at, pith, 2);
                else {
                    at = at.below();
                    rising = false;
                }
            }
            ChorusTreeFeature.joint(level, at.above(), r, type, spread);
        }
        // A perch off the centre leader under its top, where Wyrms lay.
        Direction pd = dirs.get(dirs.size() - 1);
        BlockPos at = base.above(height - 3);
        for (int i = 0; i < 2; i++) {
            at = at.relative(pd);
            if (!ChorusTreeFeature.open(level.getBlockState(at)) || !ChorusTreeFeature.open(level.getBlockState(at.above()))) break;
            level.setBlock(at, pith.setValue(RotatedPillarBlock.AXIS, pd.getAxis()), 2);
        }
        ChorusTreeFeature.joint(level, base.above(height), r, type, spread);
        ChorusTreeFeature.litter(level, base, r, type, 7, EndOverhaulConfig.treeLitter() * 2);
        return true;
    }

    /** The Elders whose trunks stand in the 3x3 chunks round (cx, cz). */
    private static List<int[]> eldersAround(ClusterLattice l, int cx, int cz) {
        List<int[]> out = new ArrayList<>(1);
        if (!GroveConfig.elder()) return out;
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                int[] s = site(l, cx + i, cz + j);
                if (s != null) out.add(s);
            }
        return out;
    }

    /** Whether the canopy cell holding End (x, z) is one of the open leap gaps. */
    public static boolean gap(long seed, int x, int z) {
        int c = GroveConfig.canopyCell();
        return roll(seed, Math.floorDiv(x, c), Math.floorDiv(z, c), 94) < GroveConfig.canopyGapShare();
    }

    /** Grows the joined canopy's trees in chunk (cx, cz): one per canopy cell deep enough in a pocket, not a gap, clear of an Elder. */
    public static boolean canopy(WorldGenLevel level, ClusterLattice l, int cx, int cz, RandomSource r) {
        long seed = level.getSeed();
        int cell = GroveConfig.canopyCell(), half = cell / 2, jitter = Math.max(0, Math.min(half - 3, 2));
        double minDepth = Math.max(0.001, GroveConfig.canopyMinDepth());
        List<int[]> elders = eldersAround(l, cx, cz);
        int clear = GroveConfig.elderClear();
        boolean any = false;
        for (int ox = 0; ox < 16; ox += cell)
            for (int oz = 0; oz < 16; oz += cell) {
                int mx = (cx << 4) + ox + half, mz = (cz << 4) + oz + half;
                if (gap(seed, mx, mz) || EndBiomes.groveDepth(l, mx + 0.5, mz + 0.5) < minDepth) continue;
                for (int t = 0; t < 3; t++) {
                    int x = mx + (jitter == 0 ? 0 : r.nextInt(2 * jitter + 1) - jitter), z = mz + (jitter == 0 ? 0 : r.nextInt(2 * jitter + 1) - jitter);
                    boolean nearElder = false;
                    for (int[] e : elders) nearElder |= (x - e[0]) * (x - e[0]) + (z - e[1]) * (z - e[1]) < clear * clear;
                    if (nearElder) break;
                    if (EndBiomes.zone(l, x + 0.5, z + 0.5) != EndZones.Zone.GROVE) continue;
                    if (EyrieGen.inSpire(seed, x, z, 7) || !EyrieGen.clearForChorus(seed, x, z)) continue;
                    int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                    if (y <= level.getMinBuildHeight() + 1) continue;
                    BlockPos base = new BlockPos(x, y, z);
                    if (!level.getBlockState(base.below()).is(Blocks.END_STONE) || !ChorusTreeFeature.footing(level, base)) continue;
                    ChorusType type = ChorusTreeFeature.typeAt(l, x + 0.5, z + 0.5, r.nextDouble());
                    int lo = GroveConfig.canopyHeightMin(), h = lo + r.nextInt(GroveConfig.canopyHeightMax() - lo + 1);
                    boolean grew = r.nextDouble() < GroveConfig.canopyStalkShare() ? ChorusTreeFeature.fork(level, base, r, type)
                            : ChorusTreeFeature.great(level, base, r, h, true, type);
                    if (grew) {
                        any = true;
                        if (r.nextDouble() < EndOverhaulConfig.crawlerTrunkNestChance()) io.github.rowena151.endoverhaul.crawler.ChorusNestFeature.inTrunk(level, base, r);
                        break;
                    }
                }
            }
        return any;
    }

    /** A stable roll in [0, 1) per (x, z) and salt. */
    static double roll(long seed, int x, int z, int salt) {
        return io.github.rowena151.endoverhaul.city.CityState.roll(seed, x, 0, z, salt);
    }
}
