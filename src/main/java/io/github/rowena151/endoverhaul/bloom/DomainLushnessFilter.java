package io.github.rowena151.endoverhaul.bloom;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Placement filter {@code endoverhaul:domain_lushness}: keeps a position with the chance of the domain's lushness there
 * (1 at the nest down to the edge's share, 0 outside any domain; the seeded potential, never the live state), so grove flora thickens toward the centre and stops
 * dead at the dome. Lattice maths on the world seed and the domain registry's world-gen view: thread safe, no ServerLevel.
 */
public class DomainLushnessFilter extends PlacementFilter {
    public static final DomainLushnessFilter INSTANCE = new DomainLushnessFilter();
    public static final MapCodec<DomainLushnessFilter> CODEC = MapCodec.unit(() -> INSTANCE);

    @Override
    protected boolean shouldPlace(PlacementContext ctx, RandomSource random, BlockPos pos) {
        double lush = GroveLushness.at(EndLattice.forSeed(ctx.getLevel().getSeed()), pos.getX() + 0.5, pos.getZ() + 0.5);
        return lush > 0 && random.nextDouble() < lush;
    }

    @Override
    public PlacementModifierType<?> type() {
        return ModBloom.DOMAIN_LUSHNESS.get();
    }
}
