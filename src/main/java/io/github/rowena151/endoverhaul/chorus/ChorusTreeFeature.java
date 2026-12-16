package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModChorus;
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
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A pith tree (docs/12; T7): two shapes ({@link Shape}) for each chorus type ({@link ChorusType}), its chorus
 * growing from Pith Joints at the branch tips, Driftvine hanging below. The great shape is the large amethyst-cored chorus tree: a thick trunk of Chorus Pith whose base hides a hollow lined with
 * amethyst and budding amethyst, like a geode, and a crown of Chorus Wood arms each carrying vanilla chorus. Trees are
 * grown in Chorus Groves (likelier toward the Eyrie; the type by {@link #typeAt}) and from a 2x2 of Grove Sprouts. Uses only the seed's lattice and the region being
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

    /** The two pith-tree shapes every chorus type grows (Rowen: "two variants per type"). */
    public enum Shape {
        /** The great tree: a thick trunk round an amethyst geode, a root flare, side branches and a crown of arms. */
        GREAT,
        /** The leaning fork: a slimmer trunk that leans as it rises and splits into two limbs, with a root flare. */
        FORK
    }

    /** The chorus type world gen grows at End block (x, z), from a roll in [0, 1) (see {@link ChorusMix}). Thread safe. */
    public static ChorusType typeAt(ClusterLattice l, double x, double z, double roll) {
        int e = l.settings().endScale();
        Cluster c = EndZones.domainCluster(l, x / e, z / e);
        double frac = c.domainRadius() <= 0 ? 1 : c.distance(x / e, z / e) / c.domainRadius();
        io.github.rowena151.endoverhaul.domain.DomainRegistry.Entry entry = io.github.rowena151.endoverhaul.domain.DomainRegistry.viewOf(c.cell());
        boolean dead = entry != null && entry.state() != io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE;
        double unstable = ChorusMix.unstableShare(frac, dead, EndOverhaulConfig.unstableEdgeStart(), EndOverhaulConfig.unstableEdgeShare(),
                EndOverhaulConfig.unstableDeadShare());
        return switch (ChorusMix.pick(roll, unstable, EndOverhaulConfig.stableTreeShare())) {
            case ChorusMix.UNSTABLE -> ChorusType.UNSTABLE;
            case ChorusMix.STABLE -> ChorusType.STABLE;
            default -> ChorusType.PLAIN;
        };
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
            ChorusType type = typeAt(l, x + 0.5, z + 0.5, r.nextDouble());
            Shape shape = r.nextDouble() < EndOverhaulConfig.treeForkShare() ? Shape.FORK : Shape.GREAT;
            if (grow(level, base, r, type, shape, true)) {
                // Some trunks hold a Chorus Nest in a hollow (T11).
                if (r.nextDouble() < EndOverhaulConfig.crawlerTrunkNestChance()) io.github.rowena151.endoverhaul.crawler.ChorusNestFeature.inTrunk(level, base, r);
                return true;
            }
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

    /** Grows a whole plain great tree on {@code base} (the first block above the ground); false if the space above is not open. */
    public static boolean grow(LevelAccessor level, BlockPos base, RandomSource r, boolean crown) {
        return grow(level, base, r, height(r), crown);
    }

    /** A plain great tree {@code height} tall (see {@link #great}). */
    public static boolean grow(LevelAccessor level, BlockPos base, RandomSource r, int height, boolean crown) {
        return great(level, base, r, height, crown, ChorusType.PLAIN);
    }

    /** Grows a tree of {@code type} in {@code shape} on {@code base}; false if the space above is not open. */
    public static boolean grow(LevelAccessor level, BlockPos base, RandomSource r, ChorusType type, Shape shape, boolean crown) {
        return shape == Shape.FORK ? fork(level, base, r, type) : great(level, base, r, height(r), crown, type);
    }

    /**
     * The great tree, {@code height} tall on {@code base}. The trunk is 5 wide (21 blocks across) for its lower part
     * and 3 wide above, with a full 5x5 flare at its foot; the core fills the 3x3 middle of the lower trunk from one
     * block up. With {@code crown} it also grows roots, side branches, the arms, Pith Joints with the type's chorus on
     * them, Driftvine under the branches and arms, and the type's litter round its foot.
     */
    public static boolean great(LevelAccessor level, BlockPos base, RandomSource r, int height, boolean crown, ChorusType type) {
        for (int dy = 1; dy < height + 2; dy++)
            if (!open(level.getBlockState(base.above(dy)))) return false;
        BlockState pith = ModChorusWood.CHORUS_PITH.get().defaultBlockState();
        BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState(), budding = Blocks.BUDDING_AMETHYST.defaultBlockState();
        int core = Math.min(EndOverhaulConfig.treeCoreHeight(), Math.max(3, height - 4));
        int thick = Math.max(core + 2, (int) Math.round(height * 0.6));
        double buddingChance = EndOverhaulConfig.treeBuddingChance();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy < height; dy++) {
            // The root flare: the full 5x5 at the foot.
            int reach = dy == 0 && crown ? 8 : dy < thick ? 5 : dy < height - 2 ? 2 : 1;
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
        fillUnder(level, base, crown ? 8 : 5, pith);
        if (!crown) return true;
        BlockState wood = ModChorusWood.CHORUS_WOOD.get().defaultBlockState();
        // Roots: Pith logs out from each side at the foot, where there is ground to lie on; sometimes a second.
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int k = 3; k <= 4; k++) {
                BlockPos root = base.relative(d, k);
                if (k == 4 && r.nextInt(2) == 0) break;
                if (!open(level.getBlockState(root)) || open(level.getBlockState(root.below()))) break;
                level.setBlock(root, pith.setValue(RotatedPillarBlock.AXIS, d.getAxis()), 2);
            }
        }
        int spread = EndOverhaulConfig.treeChorusSpread(), vineMax = EndOverhaulConfig.treeVineLength();
        // Side branches: short pith limbs out of the upper trunk, a joint and a little chorus on each, vines below.
        int branches = EndOverhaulConfig.treeBranches();
        for (int b = 0; b < branches && height - 2 > thick; b++) {
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            BlockPos at = base.above(thick + r.nextInt(Math.max(1, height - 2 - thick))).relative(d, 1);
            int len = 1 + r.nextInt(2);
            for (int i = 0; i < len; i++) {
                at = at.relative(d);
                if (!open(level.getBlockState(at))) break;
                level.setBlock(at, pith.setValue(RotatedPillarBlock.AXIS, d.getAxis()), 2);
                if (r.nextDouble() < EndOverhaulConfig.treeVineChance()) Driftvine.hang(level, at, 1 + r.nextInt(vineMax), r);
            }
            if (level.getBlockState(at).is(ModChorusWood.CHORUS_PITH.get())) joint(level, at.above(), r, type, 1);
        }
        // The crown: arms of Chorus Wood out and up from near the top, each tipped with a joint and chorus; vines hang below.
        int top = height - 1;
        List<Direction> dirs = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
        net.minecraft.Util.shuffle(dirs, r);
        int arms = EndOverhaulConfig.treeArmsMin() + r.nextInt(EndOverhaulConfig.treeArmsMax() - EndOverhaulConfig.treeArmsMin() + 1);
        int reachMax = EndOverhaulConfig.treeArmReach();
        for (int a = 0; a < Math.min(arms, dirs.size()); a++) {
            Direction d = dirs.get(a);
            BlockPos at = base.above(top - 1 - r.nextInt(3));
            int len = 2 + r.nextInt(Math.max(1, reachMax - 1));
            for (int i = 1; i <= len; i++) {
                at = at.relative(d);
                if (open(level.getBlockState(at))) {
                    level.setBlock(at, wood, 2);
                    if (i >= 2 && r.nextDouble() < EndOverhaulConfig.treeVineChance()) Driftvine.hang(level, at, 1 + r.nextInt(vineMax), r);
                }
            }
            int rise = 1 + r.nextInt(2);
            for (int i = 0; i < rise; i++) {
                at = at.above();
                if (!open(level.getBlockState(at))) break;
                level.setBlock(at, wood, 2);
            }
            joint(level, at.above(), r, type, spread);
        }
        joint(level, base.above(height), r, type, Math.min(spread, 2));
        litter(level, base, r, type, 5, EndOverhaulConfig.treeLitter());
        return true;
    }

    /**
     * The leaning fork: a 3-wide trunk (plus a flare at its foot) that steps one block toward its lean every few
     * blocks in its upper half, then splits into two limbs climbing out diagonally, each ending in a Pith Joint with
     * the type's chorus; Driftvine hangs from the limbs. Reaches at most 7 blocks from {@code base} sideways.
     */
    public static boolean fork(LevelAccessor level, BlockPos base, RandomSource r, ChorusType type) {
        int min = EndOverhaulConfig.forkHeightMin(), height = min + r.nextInt(Math.max(1, EndOverhaulConfig.forkHeightMax() - min + 1));
        for (int dy = 1; dy < height + 2; dy++)
            if (!open(level.getBlockState(base.above(dy)))) return false;
        BlockState pith = ModChorusWood.CHORUS_PITH.get().defaultBlockState();
        BlockState wood = ModChorusWood.CHORUS_WOOD.get().defaultBlockState();
        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        int every = EndOverhaulConfig.forkLeanEvery();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockPos centre = base;
        for (int dy = 0; dy < height; dy++) {
            if (dy > height / 2 && every > 0 && (dy - height / 2) % every == 0) {
                BlockPos next = centre.relative(lean);
                // Blocked: this step stays upright, so the trunk always reaches the fork.
                if (open(level.getBlockState(next.above(dy)))) centre = next;
            }
            int reach = dy == 0 ? 5 : dy < height - 1 ? 2 : 0; // the top is a single block the limbs fork from
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx * dx + dz * dz > reach) continue;
                    p.set(centre.getX() + dx, base.getY() + dy, centre.getZ() + dz);
                    BlockState cur = level.getBlockState(p);
                    if (trunkSpace(cur) || dy == 0 && cur.is(Blocks.END_STONE)) level.setBlock(p, pith, 2);
                }
        }
        fillUnder(level, base, 5, pith);
        // Roots, one block past the flare on each side.
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos root = base.relative(d, 3);
            if (open(level.getBlockState(root)) && !open(level.getBlockState(root.below())) && r.nextInt(3) > 0)
                level.setBlock(root, pith.setValue(RotatedPillarBlock.AXIS, d.getAxis()), 2);
        }
        BlockPos top = new BlockPos(centre.getX(), base.getY() + height - 1, centre.getZ());
        int spread = Math.min(2, EndOverhaulConfig.treeChorusSpread()), vineMax = EndOverhaulConfig.treeVineLength();
        Direction[] limbs = r.nextBoolean() ? new Direction[] {lean, lean.getOpposite()} : new Direction[] {lean.getClockWise(), lean.getCounterClockWise()};
        for (Direction d : limbs) {
            BlockPos at = top;
            int steps = 2 + r.nextInt(3);
            for (int i = 0; i < steps; i++) {
                BlockPos out = at.relative(d);
                if (!open(level.getBlockState(out)) || !open(level.getBlockState(out.above()))) break;
                level.setBlock(out, wood, 2);
                if (r.nextDouble() < EndOverhaulConfig.treeVineChance()) Driftvine.hang(level, out, 1 + r.nextInt(vineMax), r);
                level.setBlock(out.above(), wood, 2);
                at = out.above();
            }
            joint(level, at.above(), r, type, spread);
        }
        // Now and then a third, short leader straight up from the fork.
        if (r.nextInt(3) == 0 && open(level.getBlockState(top.above())) && open(level.getBlockState(top.above(2)))) {
            level.setBlock(top.above(), wood, 2);
            joint(level, top.above(2), r, type, 1);
        }
        litter(level, base, r, type, 4, EndOverhaulConfig.treeLitter() / 2);
        return true;
    }

    /** A Pith Joint at {@code at} (air, on top of wood) and the type's chorus on top of it. */
    private static void joint(LevelAccessor level, BlockPos at, RandomSource r, ChorusType type, int spread) {
        if (!level.isEmptyBlock(at) || !level.isEmptyBlock(at.above())) return;
        level.setBlock(at, ModChorus.PITH_JOINT.get().defaultBlockState(), 2);
        ChorusGrowth.grow(level, at.above(), r, spread, type);
    }

    /** Fills under the trunk's footprint (within {@code reach}, squared) down to the ground, so it never floats over a dip. */
    private static void fillUnder(LevelAccessor level, BlockPos base, int reach, BlockState pith) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > reach) continue;
                p.set(base.getX() + dx, base.getY() - 1, base.getZ() + dz);
                for (int i = 0; i < 3 && open(level.getBlockState(p)); i++, p.move(Direction.DOWN)) level.setBlock(p, pith, 2);
            }
    }

    /** The type's litter about the foot, as under any chorus. */
    private static void litter(LevelAccessor level, BlockPos base, RandomSource r, ChorusType type, int radius, int tries) {
        BlockState litter = type.litter().defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < tries; i++) {
            int x = base.getX() + r.nextInt(radius * 2 + 1) - radius, z = base.getZ() + r.nextInt(radius * 2 + 1) - radius;
            for (int y = base.getY() + 2; y >= base.getY() - 3; y--) {
                p.set(x, y, z);
                if (!level.getBlockState(p).isAir()) continue;
                BlockState below = level.getBlockState(p.below());
                if (below.is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND) || below.is(ModChorusWood.CHORUS_PITH.get())
                        || below.is(io.github.rowena151.endoverhaul.registry.ModBloom.BREATH_MOSS.get())) {
                    if (below.isFaceSturdy(level, p.below(), Direction.UP)) level.setBlock(p, litter, 2);
                    break;
                }
                if (!below.isAir()) break;
            }
        }
    }

    /** Space the trunk may take: like {@link #open} but never a neighbour's chorus (cutting a stem leaves the rest floating). */
    static boolean trunkSpace(BlockState s) {
        return s.isAir() || s.canBeReplaced() || ChorusType.isLitter(s) || s.getBlock() instanceof GroveSproutBlock;
    }

    /** Space a tree may grow into: air, plants and anything else replaceable, and chorus. */
    static boolean open(BlockState s) {
        return s.isAir() || s.canBeReplaced() || s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER)
                || ChorusType.isLitter(s) || s.getBlock() instanceof GroveSproutBlock;
    }
}
