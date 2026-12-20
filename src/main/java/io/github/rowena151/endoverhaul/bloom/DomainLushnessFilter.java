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
 * Placement filter {@code endoverhaul:domain_lushness}: keeps a position with the chance of its {@link GroveLushness}
 * (the domain, main or wild, whose edge is nearest: 1 at its nest falling to {@code groveLushnessEdge} at its edge, 0
 * outside every domain; the seeded nests, never the live state), so grove chorus thins out away from the nest. Where it
 * grows at all is the biome filter's call (Chorus Grove pockets, which the Eyrie's clearing never holds); the Enhanced
 * Grove's boost is not applied here. Lattice maths on the world seed: thread safe, no ServerLevel.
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
