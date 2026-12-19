package io.github.rowena151.endoverhaul.tear;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModTear;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Now and then, in the Wastes and over the void-tear pools, a Dimensional Tear stands a block above the surface. World
 * gen only: thread safe, no server level.
 */
public class DimensionalTearFeature extends Feature<NoneFeatureConfiguration> {
    public DimensionalTearFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        var r = ctx.random();
        if (r.nextDouble() >= EndOverhaulConfig.tearChance()) return false;
        BlockPos o = ctx.origin();
        return placeAt(ctx.level(), o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16), r.nextBoolean());
    }

    /** A tear standing a block over column x, z; false if there's no surface or no room. */
    public static boolean placeAt(WorldGenLevel level, int x, int z, boolean alongX) {
        return placeAt(level, x, z, alongX, Heightmap.Types.WORLD_SURFACE_WG);
    }

    /**
     * As {@link #placeAt(WorldGenLevel, int, int, boolean)}, reading the given surface heightmap: WORLD_SURFACE_WG
     * during generation, WORLD_SURFACE on a finished level (a full chunk keeps no WG heightmaps). For the smoke test.
     */
    public static boolean placeAt(WorldGenLevel level, int x, int z, boolean alongX, Heightmap.Types surface) {
        int top = level.getHeight(surface, x, z);
        if (top <= level.getMinBuildHeight() + 1) return false; // the open void: nothing for it to stand over
        BlockPos base = new BlockPos(x, top + 1, z);
        // On solid ground or over the void-tear pools, never on a chorus top or a roof.
        var under = level.getBlockState(base.below(2));
        if (under.getFluidState().isEmpty() && !under.is(net.minecraft.world.level.block.Blocks.END_STONE)) return false;
        for (int i = 0; i < 3; i++) if (!level.getBlockState(base.above(i)).isAir()) return false;
        var state = ModTear.DIMENSIONAL_TEAR.get().defaultBlockState().setValue(DimensionalTearBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
        for (int i = 0; i < 3; i++) level.setBlock(base.above(i), state, Block.UPDATE_CLIENTS);
        return true;
    }
}
