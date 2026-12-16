package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** Placement filter {@code endoverhaul:eyrie_clear}: nothing in a perch's nest or under the Eyrie Spire (T13). Thread safe. */
public class EyrieClearFilter extends PlacementFilter {
    public static final EyrieClearFilter INSTANCE = new EyrieClearFilter();
    public static final MapCodec<EyrieClearFilter> CODEC = MapCodec.unit(() -> INSTANCE);

    @Override
    protected boolean shouldPlace(PlacementContext ctx, RandomSource random, BlockPos pos) {
        return EyrieGen.clear(ctx.getLevel().getSeed(), pos.getX() + 0.5, pos.getZ() + 0.5);
    }

    @Override
    public PlacementModifierType<?> type() {
        return ModBloom.EYRIE_CLEAR.get();
    }
}
