package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Placement filter {@code endoverhaul:well_clear}: nothing within {@code firstWells.featureClearance} of a First well's
 * Heart (the First Margin's chorus and floating islets stay off the well and its cairns). Pure on the seed; thread safe.
 */
public class WellClearFilter extends PlacementFilter {
    public static final WellClearFilter INSTANCE = new WellClearFilter();
    public static final MapCodec<WellClearFilter> CODEC = MapCodec.unit(() -> INSTANCE);

    @Override
    protected boolean shouldPlace(PlacementContext ctx, RandomSource random, BlockPos pos) {
        int r = EndOverhaulConfig.wellFeatureClearance();
        return r <= 0 || EndLattice.wells(ctx.getLevel().getSeed()).near(pos.getX() + 0.5, pos.getZ() + 0.5, r).isEmpty();
    }

    @Override
    public PlacementModifierType<?> type() {
        return ModBloom.WELL_CLEAR.get();
    }
}
