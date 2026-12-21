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
 * growing from Pith Joints at the leader tips, Driftvine hanging below. Sparse, tall and close to vanilla chorus
 * (Rowen 2026-12-17): the great shape is the candelabra, a 3x3 Chorus Pith trunk round an amethyst geode that splits into
 * one-wide Pith leaders each crowned with the type's chorus; the other is the one-wide Pith stalk. Trees are
 * grown in Chorus Groves (likelier toward the Eyrie; the type by {@link #typeAt}) and from a 2x2 of Grove Sprouts. Uses only the seed's lattice and the region being
 * decorated (a tree reaches at most 6 blocks from a centre kept 4 blocks inside its chunk), so it is safe on any
 * world-gen thread.
 */
public class ChorusTreeFeature extends Feature<NoneFeatureConfiguration> {
    public ChorusTreeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** Whether chunk (cx, cz) holds a tree: a fixed roll per chunk in a Grove pocket of any domain (main or wild), likelier toward its nest. */
    public static boolean holdsTree(long seed, ClusterLattice l, int cx, int cz) {
        int e = l.settings().endScale();
        double x = (cx * 16 + 8.0) / e, z = (cz * 16 + 8.0) / e;
        // Any dragon's domain, main or wild (V1-D), by the seeded nests: never the live state.
        var dom = l.domainAt(x, z);
        if (dom.isEmpty()) return false;
        // Trees grow in the Grove's pockets only (V1-D): the chunk's middle in one.
        if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.groveDepth(l, cx * 16 + 8.0, cz * 16 + 8.0) <= 0) return false;
        double d = dom.get().distance(x, z) / Math.max(1, dom.get().radius());
        return io.github.rowena151.endoverhaul.city.CityState.roll(seed, cx, 0, cz, 17)
                < io.github.rowena151.endoverhaul.worldgen.EyrieGen.decorationFactor(seed, cx * 16 + 8.0, cz * 16 + 8.0) * ChainPostFeature.chance(d, EndOverhaulConfig.treeChanceCenter(), EndOverhaulConfig.treeChanceEdge());
    }

    /** The two pith-tree shapes every chorus type grows (Rowen: "two variants per type"; redrawn sparser and taller 2026-12-17). */
    public enum Shape {
        /** The candelabra: a 3x3 trunk round an amethyst geode that splits into a tall centre leader and two or three side leaders. */
        GREAT,
        /** The Pith stalk: a one-wide trunk with a stub or two and a tall chorus crown. */
        FORK
    }

    /** The chorus type world gen grows at End block (x, z), from a roll in [0, 1) (see {@link ChorusMix}). Thread safe. */
    public static ChorusType typeAt(ClusterLattice l, double x, double z, double roll) {
        int e = l.settings().endScale();
        // The nearest dragon's domain, main or wild; world gen grows the living mix (V1-D: never the live state).
        double frac = Math.min(4, io.github.rowena151.endoverhaul.worldgen.EndBiomes.domainFraction(l, x, z));
        double unstable = ChorusMix.unstableShare(frac, false, EndOverhaulConfig.unstableEdgeStart(), EndOverhaulConfig.unstableEdgeShare(),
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
        // The Elder Pith of the pocket, if this chunk holds it, then the joined canopy (change plan Dec 20); where neither
        // grows anything (the pocket's shallow edge), the old sparse single tree.
        boolean grew = false;
        if (io.github.rowena151.endoverhaul.config.GroveConfig.elder()) grew = ElderPith.place(level, l, cx, cz, r);
        if (io.github.rowena151.endoverhaul.config.GroveConfig.canopy()) grew |= ElderPith.canopy(level, l, cx, cz, r);
        if (grew) return true;
        if (!holdsTree(level.getSeed(), l, cx, cz)) return false;
        for (int t = 0; t < 8; t++) {
            // The centre four blocks inside the chunk: the crown and its chorus reach at most 7 out.
            int x = (cx << 4) + 4 + r.nextInt(8), z = (cz << 4) + 4 + r.nextInt(8);
            if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, x + 0.5, z + 0.5)
                    != EndZones.Zone.GROVE) continue;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            if (y <= level.getMinBuildHeight() + 1) continue;
            BlockPos base = new BlockPos(x, y, z);
            // Not under the Spire, and no part of the crown (7 out, chorus on its tips) in the breath zone (T13).
            if (io.github.rowena151.endoverhaul.worldgen.EyrieGen.inSpire(level.getSeed(), x, z, 7) || !io.github.rowena151.endoverhaul.worldgen.EyrieGen.clearForChorus(level.getSeed(), x, z)) continue;
            if (!level.getBlockState(base.below()).is(Blocks.END_STONE) || !footing(level, base)) continue;
            ChorusType type = typeAt(l, x + 0.5, z + 0.5, r.nextDouble());
            Shape shape = r.nextDouble() < EndOverhaulConfig.treeStalkShare() ? Shape.FORK : Shape.GREAT;
            if (grow(level, base, r, type, shape, true)) {
                // Some trunks hold a Chorus Nest in a hollow (T11).
                if (r.nextDouble() < EndOverhaulConfig.crawlerTrunkNestChance()) io.github.rowena151.endoverhaul.crawler.ChorusNestFeature.inTrunk(level, base, r);
                return true;
            }
        }
        return false;
    }

    /** The trunk's footprint stands on End Stone no more than two blocks below the base, with open air above. */
    static boolean footing(WorldGenLevel level, BlockPos base) {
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
     * The candelabra, {@code height} tall on {@code base} (ground to the top of its centre leader): a 3x3 trunk of Chorus
     * Pith with a small flare at its foot, a geode up its middle (an amethyst floor with a cluster on it, a hollow, an
     * amethyst roof; the four Pith blocks walling the hollow may be Budding Amethyst, one always is), then a one-wide
     * centre leader. With {@code crown} the trunk also splits at its top into side leaders: a Pith leg out to one side,
     * then an upright Pith leader shorter than the centre; every leader ends in a Pith Joint with the type's chorus on
     * it, Driftvine hangs under the legs, roots lie out from the foot and the type's litter falls round it. Reaches at
     * most {@code candelabraLegReach} + the chorus spread sideways (6 by default).
     */
    public static boolean great(LevelAccessor level, BlockPos base, RandomSource r, int height, boolean crown, ChorusType type) {
        for (int dy = 1; dy < height + 2; dy++)
            if (!open(level.getBlockState(base.above(dy)))) return false;
        BlockState pith = ModChorusWood.CHORUS_PITH.get().defaultBlockState();
        BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState(), budding = Blocks.BUDDING_AMETHYST.defaultBlockState();
        int core = coreHeight(height), trunk = core + 2; // the 3x3 runs one block past the core's roof
        double buddingChance = EndOverhaulConfig.treeBuddingChance();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy < height; dy++) {
            // The flare at the foot reaches one block past the 3x3 on each side; the 3x3 up to the split; then the leader.
            int reach = dy == 0 && crown ? 4 : dy < trunk ? 2 : 0;
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    int d2 = dx * dx + dz * dz;
                    if (d2 > reach) continue;
                    p.set(base.getX() + dx, base.getY() + dy, base.getZ() + dz);
                    BlockState s = pith;
                    if (dy >= 1 && dy <= core) {
                        // The geode up the middle: amethyst floor and roof, a cluster on the floor, a hollow between.
                        if (d2 == 0) s = dy == 1 || dy == core ? amethyst : dy == 2
                                ? Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP)
                                : Blocks.AIR.defaultBlockState();
                        else if (d2 == 1 && dy > 1 && dy < core && r.nextDouble() < buddingChance) s = budding;
                    }
                    BlockState cur = level.getBlockState(p);
                    if (trunkSpace(cur) || dy == 0 && cur.is(Blocks.END_STONE)) level.setBlock(p, s, 2); // never over structures or a neighbour's chorus
                }
        }
        // At least one budding wall facing the hollow, so a tree is always a renewable seam.
        BlockPos side = base.above(2).relative(Direction.Plane.HORIZONTAL.getRandomDirection(r));
        if (!level.getBlockState(side).is(Blocks.BUDDING_AMETHYST)) level.setBlock(side, budding, 2);
        fillUnder(level, base, crown ? 4 : 2, pith);
        if (!crown) return true;
        // Roots: Pith logs out from each side past the flare, where there is ground to lie on; sometimes a second.
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int k = 3; k <= 4; k++) {
                BlockPos root = base.relative(d, k);
                if (k == 4 && r.nextInt(2) == 0) break;
                if (!open(level.getBlockState(root)) || open(level.getBlockState(root.below()))) break;
                level.setBlock(root, pith.setValue(RotatedPillarBlock.AXIS, d.getAxis()), 2);
            }
        }
        int spread = EndOverhaulConfig.treeChorusSpread(), vineMax = EndOverhaulConfig.treeVineLength();
        // The side leaders: a leg out of the trunk's top layer, then up; each shorter than the centre.
        List<Direction> dirs = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
        net.minecraft.Util.shuffle(dirs, r);
        int lo = EndOverhaulConfig.treeLeadersMin(), leaders = lo + r.nextInt(EndOverhaulConfig.treeLeadersMax() - lo + 1);
        int maxUp = height - trunk - 2, reachMax = Math.max(2, EndOverhaulConfig.treeLegReach());
        for (int a = 0; a < Math.min(leaders, dirs.size()) && maxUp >= 2; a++) {
            Direction d = dirs.get(a);
            int out = 2 + r.nextInt(reachMax - 1);
            BlockPos at = base.above(trunk - 1);
            for (int i = 1; i <= out; i++) {
                at = at.relative(d);
                if (i < 2) continue; // inside the 3x3
                if (!open(level.getBlockState(at))) break;
                level.setBlock(at, pith.setValue(RotatedPillarBlock.AXIS, d.getAxis()), 2);
                if (r.nextDouble() < EndOverhaulConfig.treeVineChance()) Driftvine.hang(level, at, 1 + r.nextInt(vineMax), r);
            }
            if (!level.getBlockState(at).is(ModChorusWood.CHORUS_PITH.get())) continue;
            int up = Math.max(2, maxUp / 2) + r.nextInt(Math.max(1, maxUp - Math.max(2, maxUp / 2) + 1));
            boolean grew = true;
            for (int i = 0; i < up && grew; i++) {
                at = at.above();
                if (open(level.getBlockState(at))) level.setBlock(at, pith, 2);
                else {
                    at = at.below();
                    grew = false;
                }
            }
            joint(level, at.above(), r, type, Math.min(spread, 2));
        }
        // A perch: a short Pith limb off the centre leader just under its top, where a Wyrm can lay (WyrmNests.nestSpot).
        if (height - 3 >= trunk) {
            Direction d = dirs.get(dirs.size() - 1);
            BlockPos at = base.above(height - 3);
            for (int i = 0, len = 1 + r.nextInt(2); i < len; i++) {
                at = at.relative(d);
                if (!open(level.getBlockState(at)) || !open(level.getBlockState(at.above()))) break;
                level.setBlock(at, pith.setValue(RotatedPillarBlock.AXIS, d.getAxis()), 2);
            }
        }
        joint(level, base.above(height), r, type, spread);
        litter(level, base, r, type, 5, EndOverhaulConfig.treeLitter());
        return true;
    }

    /** The geode's height in a candelabra {@code height} tall: the config's, but always leaving room above for the split. */
    public static int coreHeight(int height) {
        return Math.min(EndOverhaulConfig.treeCoreHeight(), Math.max(3, height - 6));
    }

    /**
     * The Pith stalk: a one-wide Pith trunk ({@code stalkHeightMin}-{@code stalkHeightMax}) with a few Pith knees at its
     * foot, one or more short stubs out of its upper half (each a Pith limb with a Pith Joint and a little chorus, Driftvine
     * below), and a Pith Joint on top crowned with the type's chorus. Reaches at most 2 + the chorus spread sideways.
     */
    public static boolean fork(LevelAccessor level, BlockPos base, RandomSource r, ChorusType type) {
        int min = EndOverhaulConfig.stalkHeightMin(), height = min + r.nextInt(Math.max(1, EndOverhaulConfig.stalkHeightMax() - min + 1));
        for (int dy = 1; dy < height + 2; dy++)
            if (!open(level.getBlockState(base.above(dy)))) return false;
        BlockState pith = ModChorusWood.CHORUS_PITH.get().defaultBlockState();
        for (int dy = 0; dy < height; dy++) {
            BlockPos at = base.above(dy);
            BlockState cur = level.getBlockState(at);
            if (trunkSpace(cur) || dy == 0 && cur.is(Blocks.END_STONE)) level.setBlock(at, pith, 2);
        }
        fillUnder(level, base, 0, pith);
        // Knees: an upright Pith block at the foot on some sides, so the stalk stands rather than pokes out of the ground.
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos knee = base.relative(d);
            if (r.nextInt(2) == 0 && trunkSpace(level.getBlockState(knee)) && !open(level.getBlockState(knee.below()))) level.setBlock(knee, pith, 2);
        }
        int spread = EndOverhaulConfig.treeChorusSpread(), vineMax = EndOverhaulConfig.treeVineLength();
        int stubs = 1 + r.nextInt(Math.max(1, EndOverhaulConfig.stalkStubs()));
        List<Direction> dirs = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
        net.minecraft.Util.shuffle(dirs, r);
        int lo = Math.max(2, height * 9 / 20), hi = Math.max(lo, height - 4);
        for (int b = 0; b < Math.min(stubs, dirs.size()); b++) {
            Direction d = dirs.get(b);
            // Two blocks out, so the stub's chorus stands clear of the trunk (vanilla chorus stops beside a solid block).
            BlockPos at = base.above(lo + r.nextInt(hi - lo + 1));
            boolean placed = true;
            for (int i = 0; i < 2 && placed; i++) {
                at = at.relative(d);
                placed = open(level.getBlockState(at));
                if (!placed) break;
                level.setBlock(at, pith.setValue(RotatedPillarBlock.AXIS, d.getAxis()), 2);
                // A stub's vine is likelier than a leg block's: the stalk has few.
                if (r.nextDouble() < Math.min(1, EndOverhaulConfig.treeVineChance() * 1.5)) Driftvine.hang(level, at, 1 + r.nextInt(vineMax), r);
            }
            if (placed) joint(level, at.above(), r, type, 2);
        }
        joint(level, base.above(height), r, type, spread);
        litter(level, base, r, type, 3, EndOverhaulConfig.treeLitter() / 3);
        return true;
    }

    /** A Pith Joint at {@code at} (air, on top of wood) and the type's chorus on top of it. */
    static void joint(LevelAccessor level, BlockPos at, RandomSource r, ChorusType type, int spread) {
        if (!level.isEmptyBlock(at) || !level.isEmptyBlock(at.above())) return;
        level.setBlock(at, ModChorus.PITH_JOINT.get().defaultBlockState(), 2);
        ChorusGrowth.grow(level, at.above(), r, spread, type);
    }

    /** Fills under the trunk's footprint (within {@code reach}, squared) down to the ground, so it never floats over a dip. */
    static void fillUnder(LevelAccessor level, BlockPos base, int reach, BlockState pith) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > reach) continue;
                p.set(base.getX() + dx, base.getY() - 1, base.getZ() + dz);
                for (int i = 0; i < 3 && open(level.getBlockState(p)); i++, p.move(Direction.DOWN)) level.setBlock(p, pith, 2);
            }
    }

    /** The type's litter about the foot, as under any chorus. */
    static void litter(LevelAccessor level, BlockPos base, RandomSource r, ChorusType type, int radius, int tries) {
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
