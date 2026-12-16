package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.ground.GroveSoilBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.TriState;

/**
 * Pith Joint: the knot where a pith tree's wood gives way to chorus (Rowen: "transition blocks between the tree and
 * the chorus, about midway between the two thicknesses"). A wide pith base narrowing to a chorus-thick neck; any
 * chorus type roots on top of it, and Driftvine hangs from it.
 */
public class PithJointBlock extends TooltipBlock {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 8, 15), Block.box(2.5, 8, 2.5, 13.5, 16, 13.5));

    public PithJointBlock(Properties p) {
        super(p);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos soil, Direction facing, BlockState plant) {
        return facing == Direction.UP && GroveSoilBlock.chorus(plant) ? TriState.TRUE : TriState.DEFAULT;
    }
}
