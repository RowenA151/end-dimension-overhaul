package io.github.rowena151.endoverhaul.shelf;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The heart of a Crystal Shelf low-gravity pocket. While a grown one sits in the End outside a domain, everything living within
 * {@code shelf.fieldRadius} of it falls slowly (see {@link DriftFields}). Motes rise around it to show the field.
 */
public class DriftCrystalBlock extends TooltipBlock {
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 15, 13);
    /** Grown on the Shelf (set only by world gen). Only a grown crystal holds a field: one placed by a player is a lamp. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty NATURAL =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("natural");

    public DriftCrystalBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(NATURAL, false));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> b) {
        b.add(NATURAL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        // Client side: show the field by the biome, not the lattice (a client on a dedicated server has none).
        if (!state.getValue(NATURAL) || !level.getBiome(pos).is(io.github.rowena151.endoverhaul.shelf.DriftFields.SHELF_BIOME)) return;
        double rad = Math.min(8, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.shelfRadius());
        for (int i = 0; i < 2; i++) {
            double x = pos.getX() + 0.5 + (r.nextDouble() * 2 - 1) * rad, z = pos.getZ() + 0.5 + (r.nextDouble() * 2 - 1) * rad;
            double y = pos.getY() + (r.nextDouble() * 2 - 1) * rad * 0.6;
            level.addParticle(ParticleTypes.END_ROD, x, y, z, 0, 0.015 + r.nextDouble() * 0.02, 0);
        }
    }
}
