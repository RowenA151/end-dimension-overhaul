package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.worldgen.ChainPostFeature;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A large amethyst-cored chorus tree (docs/12): a thick trunk of Chorus Pith whose base hides a hollow lined with
 * amethyst and budding amethyst, like a geode, and a crown of Chorus Wood arms each carrying vanilla chorus. Trees are
 * world-gen only, in Chorus Groves, likelier toward the Eyrie. Uses only the seed's lattice and the region being
 * decorated (a tree reaches at most 7 blocks from a centre kept 4 blocks inside its chunk), so it is safe on any
 * world-gen thread.
 */
public class ChorusTreeFeature extends Feature<NoneFeatureConfiguration> {
    public ChorusTreeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** Whether chunk (cx, cz) holds a tree: a fixed roll per chunk inside a domain, likelier toward the Eyrie. */
    public static boolean holdsTree(long seed, ClusterLattice l, int cx, int cz) {
        int e = l.settings().endScale();
        double x = (cx * 16 + 8.0) / e, z = (cz * 16 + 8.0) / e;
        Cluster c = l.nearestCluster(x, z);
        if (!c.inDomain(x, z)) return false;
        double d = c.distance(x, z) / Math.max(1, c.domainRadius());
        return io.github.rowena151.endoverhaul.city.CityState.roll(seed, cx, 0, cz, 17)
                < io.github.rowena151.endoverhaul.worldgen.EyrieGen.groveFactor(seed, cx * 16 + 8.0, cz * 16 + 8.0) * ChainPostFeature.chance(d, EndOverhaulConfig.treeChanceCenter(), EndOverhaulConfig.treeChanceEdge());
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int cx = o.getX() >> 4, cz = o.getZ() >> 4;
        ClusterLattice l = EndLattice.forSeed(level.getSeed());
        if (!holdsTree(level.getSeed(), l, cx, cz)) return false;
        for (int t = 0; t < 8; t++) {
            // The centre four blocks inside the chunk: the crown and its chorus reach at most 7 out.
            int x = (cx << 4) + 4 + r.nextInt(8), z = (cz << 4) + 4 + r.nextInt(8);
            if (EndZones.zone(l, x + 0.5, z + 0.5, EndOverhaulConfig.biomeMargin(), EndOverhaulConfig.biomeDeep(), EndOverhaulConfig.shelfStart())
                    != EndZones.Zone.GROVE) continue;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            if (y <= level.getMinBuildHeight() + 1) continue;
            BlockPos base = new BlockPos(x, y, z);
            // Not in the nest or under the Spire (T13); the crown reaches 7 out, so keep that far off too.
            if (!io.github.rowena151.endoverhaul.worldgen.EyrieGen.clear(level.getSeed(), x, z) || !io.github.rowena151.endoverhaul.worldgen.EyrieGen.clear(level.getSeed(), x + 7, z) || !io.github.rowena151.endoverhaul.worldgen.EyrieGen.clear(level.getSeed(), x - 7, z)
                    || !io.github.rowena151.endoverhaul.worldgen.EyrieGen.clear(level.getSeed(), x, z + 7) || !io.github.rowena151.endoverhaul.worldgen.EyrieGen.clear(level.getSeed(), x, z - 7)) continue;
            if (!level.getBlockState(base.below()).is(Blocks.END_STONE) || !footing(level, base)) continue;
            if (grow(level, base, r, true)) return true;
        }
        return false;
    }

    /** The trunk's footprint stands on End Stone no more than two blocks below the base, with open air above. */
    private static boolean footing(WorldGenLevel level, BlockPos base) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > 5) continue;
                int h = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, base.getX() + dx, base.getZ() + dz);
                if (h < base.getY() - 2 || h > base.getY() + 1) return false;
            }
        return true;
    }

    /** Height of the trunk at random within config. */
    public static int height(RandomSource r) {
        int min = EndOverhaulConfig.treeHeightMin(), max = EndOverhaulConfig.treeHeightMax();
        return min + r.nextInt(max - min + 1);
    }

    /** Grows a whole tree on {@code base} (the first block above the ground); false if the space above is not open. */
    public static boolean grow(LevelAccessor level, BlockPos base, RandomSource r, boolean crown) {
        return grow(level, base, r, height(r), crown);
    }

    /**
     * Grows a tree {@code height} tall on {@code base}. The trunk is 5 wide (21 blocks across) for its lower part and 3
     * wide above; the core fills the 3×3 middle of the lower trunk from one block up. With {@code crown} it also grows
     * the arms, their chorus, the roots and the litter round its foot.
     */
    public static boolean grow(LevelAccessor level, BlockPos base, RandomSource r, int height, boolean crown) {
        for (int dy = 1; dy < height + 2; dy++)
            if (!open(level.getBlockState(base.above(dy)))) return false;
        BlockState pith = ModChorusWood.CHORUS_PITH.get().defaultBlockState();
        BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState(), budding = Blocks.BUDDING_AMETHYST.defaultBlockState();
        int core = Math.min(EndOverhaulConfig.treeCoreHeight(), Math.max(3, height - 4));
        int thick = Math.max(core + 2, (int) Math.round(height * 0.6));
        double buddingChance = EndOverhaulConfig.treeBuddingChance();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy < height; dy++) {
            int reach = dy < thick ? 5 : dy < height - 2 ? 2 : 1;
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    int d2 = dx * dx + dz * dz;
                    if (d2 > reach) continue;
                    p.set(base.getX() + dx, base.getY() + dy, base.getZ() + dz);
                    BlockState s = pith;
                    if (dy >= 1 && dy <= core && d2 <= 2) {
                        // The geode: a hollow up the middle, floored and roofed with amethyst, walled with amethyst and buds.
                        if (d2 == 0) s = dy == 1 || dy == core ? amethyst : dy == 2
                                ? Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP)
                                : Blocks.AIR.defaultBlockState();
                        else s = r.nextDouble() < buddingChance ? budding : amethyst;
                    }
                    BlockState cur = level.getBlockState(p);
                    if (trunkSpace(cur) || dy == 0 && cur.is(Blocks.END_STONE)) level.setBlock(p, s, 2); // never over structures or a neighbour's chorus
                }
        }
        // Make sure the core has at least one budding wall facing its hollow, so a tree is always a renewable seam.
        BlockPos side = base.above(2).relative(Direction.Plane.HORIZONTAL.getRandomDirection(r));
        if (!level.getBlockState(side).is(Blocks.BUDDING_AMETHYST)) level.setBlock(side, budding, 2);
        // Fill under the footprint down to the ground, so the trunk never floats over a dip.
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > 5) continue;
                p.set(base.getX() + dx, base.getY() - 1, base.getZ() + dz);
                for (int i = 0; i < 3 && open(level.getBlockState(p)); i++, p.move(Direction.DOWN)) level.setBlock(p, pith, 2);
            }
        if (!crown) return true;
        BlockState wood = ModChorusWood.CHORUS_WOOD.get().defaultBlockState();
        // Roots: a horizontal Pith log out from each side at the foot, where there is ground to lie on.
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos root = base.relative(d, 3);
            if (open(level.getBlockState(root)) && !open(level.getBlockState(root.below())) && r.nextInt(3) > 0)
                level.setBlock(root, pith.setValue(RotatedPillarBlock.AXIS, d.getAxis()), 2);
        }
        // The crown: arms of Chorus Wood out and up from near the top, each tipped with chorus; chorus on the trunk too.
        int top = height - 1;
        List<Direction> dirs = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
        net.minecraft.Util.shuffle(dirs, r);
        int arms = EndOverhaulConfig.treeArmsMin() + r.nextInt(EndOverhaulConfig.treeArmsMax() - EndOverhaulConfig.treeArmsMin() + 1);
        int reachMax = EndOverhaulConfig.treeArmReach(), spread = EndOverhaulConfig.treeChorusSpread();
        for (int a = 0; a < Math.min(arms, dirs.size()); a++) {
            Direction d = dirs.get(a);
            BlockPos at = base.above(top - 1 - r.nextInt(3));
            int len = 2 + r.nextInt(Math.max(1, reachMax - 1));
            for (int i = 1; i <= len; i++) {
                at = at.relative(d);
                if (open(level.getBlockState(at))) level.setBlock(at, wood, 2);
            }
            int rise = 1 + r.nextInt(2);
            for (int i = 0; i < rise; i++) {
                at = at.above();
                if (!open(level.getBlockState(at))) break;
                level.setBlock(at, wood, 2);
            }
            if (level.getBlockState(at.above()).isAir()) ChorusFlowerBlock.generatePlant(level, at.above(), r, spread);
        }
        BlockPos crownTop = base.above(height);
        if (level.getBlockState(crownTop).isAir()) ChorusFlowerBlock.generatePlant(level, crownTop, r, Math.min(spread, 2));
        // Litter about the foot, as under any chorus.
        BlockState litter = ModChorusWood.CHORUS_LITTER.get().defaultBlockState();
        for (int i = 0; i < EndOverhaulConfig.treeLitter(); i++) {
            int x = base.getX() + r.nextInt(11) - 5, z = base.getZ() + r.nextInt(11) - 5;
            for (int y = base.getY() + 2; y >= base.getY() - 3; y--) {
                p.set(x, y, z);
                if (!level.getBlockState(p).isAir()) continue;
                BlockState below = level.getBlockState(p.below());
                if (below.is(Blocks.END_STONE) || below.is(ModChorusWood.CHORUS_PITH.get())) {
                    if (below.isFaceSturdy(level, p.below(), Direction.UP)) level.setBlock(p, litter, 2);
                    break;
                }
                if (!below.isAir()) break;
            }
        }
        return true;
    }

    /** Space the trunk may take: like {@link #open} but never a neighbour's chorus (cutting a stem leaves the rest floating). */
    static boolean trunkSpace(BlockState s) {
        return s.isAir() || s.canBeReplaced() || s.is(ModChorusWood.CHORUS_LITTER.get());
    }

    /** Space a tree may grow into: air, plants and anything else replaceable, and chorus. */
    static boolean open(BlockState s) {
        return s.isAir() || s.canBeReplaced() || s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER)
                || s.is(ModChorusWood.CHORUS_LITTER.get());
    }
}
