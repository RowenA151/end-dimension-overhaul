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
 * A Chorus Nest on a chorus plant's stem, with its Crawlers stored in the block entity (no entity is made in world
 * gen). One roll per chunk from the seed: likelier in a Chorus Grove, rare elsewhere. It looks only at chorus rooted in
 * its own chunk (on End Stone or a large tree's wood), placed by its own chunk's features, and writes one block inside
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
                // Hang it on the stem one to three above the root.
                for (int up = 1; up <= 3; up++) {
                    BlockPos stem = root.above(up);
                    if (!(level.getBlockState(stem).getBlock() instanceof ChorusPlantBlock)) break;
                    Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
                    BlockPos at = stem.relative(d);
                    if (((at.getX() - x0) & ~15) != 0 || ((at.getZ() - z0) & ~15) != 0 || !clear(level, at)) continue;
                    place(level, at, r);
                    return true;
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

    private static void place(WorldGenLevel level, BlockPos at, RandomSource r) {
        // A ProtoChunk would keep a stale block entity at the spot: clear it before the nest goes in.
        level.getChunk(at).removeBlockEntity(at);
        level.setBlock(at, ModCrawlers.CHORUS_NEST.get().defaultBlockState(), 2);
        if (level.getBlockEntity(at) instanceof ChorusHiveBlockEntity nest) {
            int n = EndOverhaulConfig.crawlerNestMin() + r.nextInt(EndOverhaulConfig.crawlerNestMax() - EndOverhaulConfig.crawlerNestMin() + 1);
            for (int i = 0; i < Math.min(n, EndOverhaulConfig.crawlerHiveCapacity()); i++) nest.storeNew(r.nextInt(EndOverhaulConfig.crawlerRestTicks()));
        }
    }
}
