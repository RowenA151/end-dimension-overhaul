package io.github.rowena151.endoverhaul.crawler;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A Chorus Nest hanging off a chorus plant's stem as an offshoot (a one-block chorus stalk with the nest on its end), with its Crawlers stored in the block entity (no entity is made in world
 * gen). One roll per chunk from the seed: likelier in a Chorus Grove, rare elsewhere. It looks only at chorus rooted in
 * its own chunk (on End Stone or a large tree's wood), placed by its own chunk's features, and writes only inside
 * the chunk, so it is safe on any world-gen thread and never touches the ServerLevel.
 */
public class ChorusNestFeature extends Feature<NoneFeatureConfiguration> {
    private static final TagKey<net.minecraft.world.level.block.Block> CHORUS_LOGS =
            TagKey.create(net.minecraft.core.registries.Registries.BLOCK, io.github.rowena151.endoverhaul.EndOverhaul.id("chorus_logs"));

    public ChorusNestFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** Whether the seed's roll gives chunk (cx, cz) a nest (if it has chorus to hang one on). */
    public static boolean rollsNest(long seed, ClusterLattice l, int cx, int cz) {
        boolean grove = EndZones.zone(l, cx * 16 + 8.5, cz * 16 + 8.5, EndOverhaulConfig.biomeMargin(), EndOverhaulConfig.biomeDeep(),
                EndOverhaulConfig.shelfStart()) == EndZones.Zone.GROVE;
        double chance = grove ? EndOverhaulConfig.crawlerNestChanceGrove() : EndOverhaulConfig.crawlerNestChanceWastes();
        return io.github.rowena151.endoverhaul.city.CityState.roll(seed, cx, 0, cz, 23) < chance;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
        if (!rollsNest(level.getSeed(), EndLattice.forSeed(level.getSeed()), x0 >> 4, z0 >> 4)) return false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int t = 0; t < 48; t++) {
            int x = x0 + 2 + r.nextInt(12), z = z0 + 2 + r.nextInt(12);
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            if (top <= level.getMinBuildHeight() + 2) continue;
            // Down the column to a chorus root: a stem standing on End Stone or a tree's wood.
            for (int y = top; y > top - 32 && y > level.getMinBuildHeight(); y--) {
                p.set(x, y, z);
                if (!(level.getBlockState(p).getBlock() instanceof ChorusPlantBlock)) continue;
                BlockState under = level.getBlockState(p.below());
                if (!under.is(Blocks.END_STONE) && !under.is(CHORUS_LOGS)) continue;
                BlockPos root = p.immutable();
                // An offshoot of the stem, a few blocks above the root: a one-block chorus stalk out to the side with the nest on its end.
                int lo = EndOverhaulConfig.crawlerNestHangMin(), hi = EndOverhaulConfig.crawlerNestHangMax();
                Direction first = Direction.Plane.HORIZONTAL.getRandomDirection(r);
                for (int up = 1; up <= hi; up++) {
                    BlockPos stem = root.above(up);
                    BlockState stemState = level.getBlockState(stem);
                    if (!(stemState.getBlock() instanceof ChorusPlantBlock)) break;
                    if (up < lo) continue;
                    for (int turn = 0; turn < 4; turn++) {
                        Direction d = Direction.from2DDataValue(first.get2DDataValue() + turn);
                        BlockPos stalk = stem.relative(d), at = stalk.relative(d);
                        if (((at.getX() - x0) & ~15) != 0 || ((at.getZ() - z0) & ~15) != 0) continue;
                        if (!hangs(level, stalk, at)) continue;
                        place(level, stem, stemState, d, r);
                        return true;
                    }
                }
                break;
            }
        }
        return false;
    }

    /** Air with no chorus flower beside it (a nest beside a side-growing flower would knock it off). */
    private static boolean clear(WorldGenLevel level, BlockPos at) {
        if (!level.isEmptyBlock(at)) return false;
        for (Direction d : Direction.values()) if (level.getBlockState(at.relative(d)).getBlock() instanceof ChorusFlowerBlock) return false;
        return true;
    }

    /**
     * Room for the stalk and the nest on its end: both air, open above and below (so the stalk stands as a side branch
     * and the nest hangs in the air, never sits on the ground), and no other chorus touching the stalk.
     */
    private static boolean hangs(WorldGenLevel level, BlockPos stalk, BlockPos at) {
        if (!clear(level, stalk) || !clear(level, at)) return false;
        if (!level.isEmptyBlock(stalk.above()) || !level.isEmptyBlock(stalk.below())) return false;
        if (!level.isEmptyBlock(at.above()) || !level.isEmptyBlock(at.below())) return false;
        int stems = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(stalk.relative(d)).getBlock() instanceof ChorusPlantBlock) stems++;
        return stems == 1;
    }

    /**
     * The offshoot: {@code stem} grows an arm toward {@code d}, a chorus stalk one block out, and the nest on the
     * stalk's end with its own short stalk drawn back to it. Public for tests.
     */
    public static void place(WorldGenLevel level, BlockPos stem, BlockState stemState, Direction d, RandomSource r) {
        BlockPos stalk = stem.relative(d), at = stalk.relative(d);
        var arm = net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION;
        if (stemState.hasProperty(arm.get(d))) level.setBlock(stem, stemState.setValue(arm.get(d), true), 2);
        // The nest draws the last bit of stalk itself (a chorus stem makes no arm toward anything but chorus).
        level.setBlock(stalk, Blocks.CHORUS_PLANT.defaultBlockState().setValue(arm.get(d.getOpposite()), true), 2);
        int n = EndOverhaulConfig.crawlerNestMin() + r.nextInt(EndOverhaulConfig.crawlerNestMax() - EndOverhaulConfig.crawlerNestMin() + 1);
        n = Math.min(n, EndOverhaulConfig.crawlerHiveCapacity());
        // A ProtoChunk would keep a stale block entity at the spot: clear it before the nest goes in.
        level.getChunk(at).removeBlockEntity(at);
        level.setBlock(at, ChorusHiveBlock.withCrawlers(ModCrawlers.CHORUS_NEST.get().defaultBlockState(), n)
                .setValue(ChorusHiveBlock.STALK, ChorusHiveBlock.Stalk.of(d.getOpposite())), 2);
        if (level.getBlockEntity(at) instanceof ChorusHiveBlockEntity nest)
            for (int i = 0; i < n; i++) nest.storeNew(r.nextInt(EndOverhaulConfig.crawlerRestTicks()));
    }
}
