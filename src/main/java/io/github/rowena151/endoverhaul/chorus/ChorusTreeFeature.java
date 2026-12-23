package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.worldgen.ChainPostFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A pith tree (docs/12): two shapes ({@link Shape}) for each chorus type ({@link ChorusType}), both Parasols
 * ({@link ParasolTree}): Chorus Pith trunks under flat crowns of the type's Chorus Fronds, Driftvine at the rims. Trees
 * grow in Chorus Groves (likelier toward the Eyrie; the type by {@link #typeAt}) and from a 2x2 of Grove Sprouts. Uses
 * only the seed's lattice and the region being decorated (a tree reaches at most 13 blocks from a trunk inside its
 * chunk), so it is safe on any world-gen thread.
 */
public class ChorusTreeFeature extends Feature<NoneFeatureConfiguration> {
    public ChorusTreeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /**
     * Whether chunk (cx, cz) holds a tree: a fixed roll per chunk in a Grove pocket, in a domain or out past it (Dec 21:
     * biomes anywhere), likelier toward a nest (main or wild, by the seeded nests: never the live state).
     */
    public static boolean holdsTree(long seed, ClusterLattice l, int cx, int cz) {
        // Trees grow in the Grove's pockets only (V1-D): the chunk's middle in one.
        if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.groveDepth(l, cx * 16 + 8.0, cz * 16 + 8.0) <= 0) return false;
        double d = io.github.rowena151.endoverhaul.worldgen.EndBiomes.domainFraction(l, cx * 16 + 8.0, cz * 16 + 8.0); // past 1: the edge's chance
        return io.github.rowena151.endoverhaul.city.CityState.roll(seed, cx, 0, cz, 17)
                < io.github.rowena151.endoverhaul.worldgen.EyrieGen.decorationFactor(seed, cx * 16 + 8.0, cz * 16 + 8.0) * ChainPostFeature.chance(d, EndOverhaulConfig.treeChanceCenter(), EndOverhaulConfig.treeChanceEdge());
    }

    /** The two pith-tree shapes every chorus type grows (Rowen: "two variants per type"; redrawn as the Parasol 2026-12-22). */
    public enum Shape {
        /** A straight trunk round an amethyst geode, with a crown of its own over its limbs' (see {@link ParasolTree#great}). */
        GREAT,
        /** A one-wide leaning trunk with two or three crowns (see {@link ParasolTree#slim}). */
        SLIM;

        /** A shape at random, by {@code chorusGrove.slimShare}. */
        public static Shape roll(RandomSource r) {
            return r.nextDouble() < io.github.rowena151.endoverhaul.config.GroveConfig.slimShare() ? SLIM : GREAT;
        }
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
        boolean trees = trees(ctx);
        BlockPos o = ctx.origin();
        return GroveUndergrowth.place(ctx.level(), EndLattice.forSeed(ctx.level().getSeed()), o.getX() >> 4, o.getZ() >> 4) || trees; // once the trees stand
    }

    private static boolean trees(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int cx = o.getX() >> 4, cz = o.getZ() >> 4;
        ClusterLattice l = EndLattice.forSeed(level.getSeed());
        // The Elder Pith of the pocket, if this chunk holds it, then the grove's spaced trees; shallower than those
        // start (the pocket's edge), a sparse single tree.
        boolean grew = false;
        if (io.github.rowena151.endoverhaul.config.GroveConfig.elder()) grew = ElderPith.place(level, l, cx, cz, r);
        if (io.github.rowena151.endoverhaul.config.GroveConfig.canopy()) grew |= ElderPith.canopy(level, l, cx, cz, r);
        if (grew) return true;
        if (!holdsTree(level.getSeed(), l, cx, cz)) return false;
        var beams = io.github.rowena151.endoverhaul.city.LiftBeams.near(level, cx, cz);
        for (int t = 0; t < 8; t++) {
            // The centre four blocks inside the chunk, clear of the ones beside it.
            int x = (cx << 4) + 4 + r.nextInt(8), z = (cz << 4) + 4 + r.nextInt(8);
            if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, x + 0.5, z + 0.5)
                    != EndZones.Zone.GROVE || !ElderPith.sparse(l, x, z)) continue;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            if (y <= level.getMinBuildHeight() + 1) continue;
            BlockPos base = new BlockPos(x, y, z);
            if (io.github.rowena151.endoverhaul.city.LiftBeams.meets(beams, x, y, z, ParasolTree.REACH, ParasolTree.TALLEST)) continue; // a city's gravity lift
            // Not under the Spire, and no part of the crown in the breath zone (T13).
            if (io.github.rowena151.endoverhaul.worldgen.EyrieGen.inSpire(level.getSeed(), x, z, ParasolTree.REACH) || !io.github.rowena151.endoverhaul.worldgen.EyrieGen.clearForChorus(level.getSeed(), x, z, ParasolTree.REACH)) continue;
            if (!level.getBlockState(base.below()).is(Blocks.END_STONE) || !footing(level, base)) continue;
            if (io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity.roofsMouth(l, x, z, ParasolTree.REACH)) continue;
            ChorusType type = typeAt(l, x + 0.5, z + 0.5, r.nextDouble());
            Shape shape = Shape.roll(r);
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

    /** A plain great tree {@code height} tall (see {@link ParasolTree#great}). */
    public static boolean grow(LevelAccessor level, BlockPos base, RandomSource r, int height, boolean crown) {
        return ParasolTree.great(level, base, r, height, crown, ChorusType.PLAIN);
    }

    /** Grows a tree of {@code type} in {@code shape} on {@code base}; false if the space above is not open. */
    public static boolean grow(LevelAccessor level, BlockPos base, RandomSource r, ChorusType type, Shape shape, boolean crown) {
        return shape == Shape.SLIM ? ParasolTree.slim(level, base, r, type) : ParasolTree.great(level, base, r, height(r), crown, type);
    }

    /** The geode's height in a great tree {@code height} tall: the config's, but always leaving room above for the split. */
    public static int coreHeight(int height) {
        return Math.min(EndOverhaulConfig.treeCoreHeight(), Math.max(3, height - 6));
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
        return s.isAir() || s.canBeReplaced() || ChorusType.isLitter(s) || s.getBlock() instanceof GroveSproutBlock || s.is(ModChorusWood.CHORUS_FRONDS.get());
    }

    /** Space a tree may grow into: air, plants and anything else replaceable, and chorus. */
    static boolean open(BlockState s) {
        return s.isAir() || s.canBeReplaced() || s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER)
                || ChorusType.isLitter(s) || s.getBlock() instanceof GroveSproutBlock || s.is(ModChorusWood.CHORUS_FRONDS.get());
    }

    /** A pith tree's parts that hang over open ground (fronds, limbs, vines): surface scans look through them. */
    public static boolean overhead(BlockState s) {
        return s.is(ModChorusWood.CHORUS_FRONDS.get()) || s.is(ModChorusWood.PITH_LIMB.get()) || s.is(ModChorus.DRIFTVINE.get()) || s.is(ModChorus.DRIFTVINE_PLANT.get());
    }
}
