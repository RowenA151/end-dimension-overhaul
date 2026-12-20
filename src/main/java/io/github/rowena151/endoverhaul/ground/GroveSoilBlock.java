package io.github.rowena151.endoverhaul.ground;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.TriState;

/**
 * The Chorus Grove's soils (Chorus Loam, Pebbled Loam, Crusted End Stone): chorus of every kind roots in them as it
 * does in End Stone. Grove Sprouts and Breathblooms still need Breath Moss, which spreads onto these soils.
 */
public class GroveSoilBlock extends Block {
    public GroveSoilBlock(Properties properties) {
        super(properties);
    }

    /** Whether {@code plant} is a chorus stem or flower (vanilla's or Stabilised Chorus's). */
    public static boolean chorus(BlockState plant) {
        return plant.getBlock() instanceof ChorusPlantBlock || plant.getBlock() instanceof ChorusFlowerBlock
                || plant.is(io.github.rowena151.endoverhaul.registry.ModChorus.STABILISED_CHORUS_PLANT.get())
                || plant.is(io.github.rowena151.endoverhaul.registry.ModChorus.STABILISED_CHORUS_FLOWER.get());
    }

    @Override
    public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos soilPosition, Direction facing, BlockState plant) {
        return facing == Direction.UP && chorus(plant) ? TriState.TRUE : TriState.DEFAULT;
    }
}
