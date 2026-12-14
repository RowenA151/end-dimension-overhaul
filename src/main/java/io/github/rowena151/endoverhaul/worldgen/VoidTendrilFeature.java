package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.Codec;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Hangs void-tendrils under an island: from the column's top down, the first solid block with air under it gets a
 * strand 4..15 long (stopping at anything in the way). One column per placement; the placed feature sets the count.
 */
public class VoidTendrilFeature extends Feature<NoneFeatureConfiguration> {
    public VoidTendrilFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, o.getX(), o.getZ());
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(o.getX(), top, o.getZ());
        int floor = level.getMinBuildHeight() + 1;
        boolean solid = false;
        for (int y = top; y > floor; y--) {
            p.setY(y);
            boolean s = level.getBlockState(p).isSolid();
            if (solid && level.getBlockState(p).isAir()) {
                var tendril = ModWorldgen.VOID_TENDRIL.get().defaultBlockState();
                if (!tendril.canSurvive(level, p)) return false; // the underside must hold it
                int len = 4 + r.nextInt(12), placed = 0;
                for (int i = 0; i < len && y - i > floor; i++) {
                    p.setY(y - i);
                    if (!level.getBlockState(p).isAir()) break;
                    level.setBlock(p, tendril, 2);
                    placed++;
                }
                return placed > 0;
            }
            solid = s;
        }
        return false;
    }
}
