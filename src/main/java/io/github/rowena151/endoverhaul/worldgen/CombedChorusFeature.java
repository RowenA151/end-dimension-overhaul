package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.terrain.CombedChorus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Ribbons' chorus (Dec 23), in place of vanilla's straight plants: it stands in loose groups with open strip between
 * them, and all of it leans the way the wind blows ({@link CombedChorus}). Each plant lies whole inside this chunk,
 * and off its far edges, so that two of neighbouring chunks never touch.
 */
public class CombedChorusFeature extends Feature<NoneFeatureConfiguration> {
    private static final long STAND = 0x59F1A3D25BE0CD19L;
    private static final ResourceKey<Biome> RIBBONS = ResourceKey.create(Registries.BIOME, EndOverhaul.id("ribbons"));
    /** Rough size of a stand and the open strip after it, blocks. */
    private static final int SCALE = 60;

    public CombedChorusFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        int x0 = ctx.origin().getX() >> 4 << 4, z0 = ctx.origin().getZ() >> 4 << 4;
        RandomSource r = RandomSource.create(GroundMath.hash(level.getSeed() ^ STAND, x0, 1, z0));
        boolean stand = GroundMath.patchRank(level.getSeed() ^ STAND, x0 + 8, z0 + 8, SCALE) > 1 - OpenLandConfig.chorusCover();
        int tries = stand ? OpenLandConfig.chorusStand() : r.nextDouble() < OpenLandConfig.chorusLone() ? 1 : 0;
        boolean any = false;
        for (int i = 0; i < tries; i++) {
            CombedChorus plant = new CombedChorus(r.nextLong(), Math.toRadians(OpenLandConfig.windDegrees()));
            int[] b = plant.bounds();
            int x = x0 - b[0] + r.nextInt(15 - (b[1] - b[0])), z = z0 - b[2] + r.nextInt(15 - (b[3] - b[2]));
            BlockPos root = new BlockPos(x, SkyGround.height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z), z);
            if (fits(level, plant, root)) any |= grow(level, plant, root);
        }
        return any;
    }

    private static boolean fits(WorldGenLevel level, CombedChorus plant, BlockPos root) {
        if (!level.getBlockState(root.below()).is(Blocks.END_STONE) || !level.getBiome(root).is(RIBBONS)
                || EyrieGen.onWildNest(level.getSeed(), root.getX(), root.getZ(), CombedChorus.SPREAD)) return false;
        for (CombedChorus.Cell c : plant.stems()) {
            BlockPos p = root.offset(c.x(), c.y(), c.z());
            if (!level.getBlockState(p).isAir() || crowds(level, p)) return false;
            // and free above each arm and turn, for the same reason: a fin's swept top may hang there
            if (!level.getBlockState(p.above()).isAir()) return false;
            // two blocks free under an arm: chorus with something both over and under it lets go, and litter still falls there
            if (c.y() > 0 && !plant.stems().contains(new CombedChorus.Cell(c.x(), c.y() - 1, c.z()))
                    && !(level.getBlockState(p.below()).isAir() && level.getBlockState(p.below(2)).isAir())) return false;
        }
        for (CombedChorus.Cell c : plant.flowers()) {
            BlockPos p = root.offset(c.x(), c.y(), c.z());
            if (!level.getBlockState(p).isAir() || crowds(level, p)) return false;
        }
        return true;
    }

    /** Whether another plant touches this spot. */
    private static boolean crowds(WorldGenLevel level, BlockPos p) {
        for (Direction d : Direction.values()) {
            BlockPos n = p.relative(d);
            if (level.getBlockState(n).is(Blocks.CHORUS_PLANT) || level.getBlockState(n).is(Blocks.CHORUS_FLOWER)) return true;
        }
        return false;
    }

    private static boolean grow(WorldGenLevel level, CombedChorus plant, BlockPos root) {
        for (CombedChorus.Cell c : plant.stems()) level.setBlock(root.offset(c.x(), c.y(), c.z()), Blocks.CHORUS_PLANT.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (CombedChorus.Cell c : plant.flowers())
            level.setBlock(root.offset(c.x(), c.y(), c.z()), Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, ChorusFlowerBlock.DEAD_AGE), Block.UPDATE_CLIENTS);
        for (CombedChorus.Cell c : plant.stems()) {
            BlockPos p = root.offset(c.x(), c.y(), c.z());
            level.setBlock(p, ChorusPlantBlock.getStateWithConnections(level, p, Blocks.CHORUS_PLANT.defaultBlockState()), Block.UPDATE_CLIENTS);
        }
        return true;
    }
}
