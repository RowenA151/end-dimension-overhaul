package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Placement filter {@code endoverhaul:surface_biome}: {@code minecraft:biome} asked at the ground's top. A feature that
 * finds its own height is placed at the world's floor, and there vanilla's filter sees the deep layer's biome, not the
 * land's: whole chunks over a Shoal went without it. Reads the region only; thread safe.
 */
public class SurfaceBiomeFilter extends PlacementFilter {
    public static final SurfaceBiomeFilter INSTANCE = new SurfaceBiomeFilter();
    public static final MapCodec<SurfaceBiomeFilter> CODEC = MapCodec.unit(() -> INSTANCE);
    /** Over open void there is no ground: the height the islands' tops lie round. */
    private static final int OPEN = 60;

    @Override
    protected boolean shouldPlace(PlacementContext ctx, RandomSource random, BlockPos pos) {
        var feature = ctx.topFeature().orElseThrow(() -> new IllegalStateException("surface_biome needs a registered placed feature"));
        int y = Math.max(OPEN, SkyGround.height(ctx.getLevel(), Heightmap.Types.WORLD_SURFACE_WG, pos.getX(), pos.getZ()));
        return ctx.generator().getBiomeGenerationSettings(ctx.getLevel().getBiome(pos.atY(y))).hasFeature(feature);
    }

    @Override
    public PlacementModifierType<?> type() {
        return ModBloom.SURFACE_BIOME.get();
    }
}
