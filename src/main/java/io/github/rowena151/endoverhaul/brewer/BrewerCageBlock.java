package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Brewer's cage (docs/10, Rowen's caged ship Brewer): iron bars on a purpur base, standing where an End City's
 * brewing stand stood. A Domain City's is whole and keeps its Brewer in (a hollow shell a little taller than a block,
 * like a fence, as a Brewer is); a Decaying City's is broken open and its Brewer has gone feral. Using the cage uses
 * the Brewer inside, so it brews through the bars. Breaking it frees the Brewer (a whole one drops itself, T17; a
 * broken one, iron bars). Crafted, an empty cage catches a calm Brewer and sets it down again: {@link BrewerCageItem}.
 */
public class BrewerCageBlock extends TooltipBlock {
    public static final BooleanProperty BROKEN = BooleanProperty.create("broken");

    private static final VoxelShape BASE = Block.box(0, 0, 0, 16, 2, 16);
    private static final VoxelShape WHOLE = Shapes.or(BASE, Block.box(0, 0, 0, 16, 22, 1), Block.box(0, 0, 15, 16, 22, 16),
            Block.box(0, 0, 0, 1, 22, 16), Block.box(15, 0, 0, 16, 22, 16), Block.box(0, 20, 0, 16, 22, 16));
    /** The outline: one box to aim at and break. */
    private static final VoxelShape OUTLINE = Block.box(0, 0, 0, 16, 22, 16);
    private static final VoxelShape BROKEN_SHAPE = Shapes.or(BASE, Block.box(0, 2, 0, 16, 9, 1), Block.box(0, 2, 0, 1, 12, 16));

    public BrewerCageBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BROKEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(BROKEN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(BROKEN) ? BROKEN_SHAPE : OUTLINE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(BROKEN) ? BROKEN_SHAPE : WHOLE;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return getShape(state, level, pos, CollisionContext.empty());
    }

    /** The Brewer in this cage, if any. */
    public static EndBrewer inside(Level level, BlockPos pos) {
        List<EndBrewer> in = level.getEntitiesOfClass(EndBrewer.class, new AABB(pos).expandTowards(0, 0.4, 0), b -> b.isAlive() && !(b instanceof Ingestor));
        // A grown Brewer before a baby (a bud that could not squeeze out shares the cage).
        return in.stream().min(java.util.Comparator.comparing(EndBrewer::isBaby)).orElse(null);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        EndBrewer b = inside(level, pos);
        if (b == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        InteractionResult r = b.interact(player, hand);
        // A mushroom it has no use for just now is not planted against the bars instead.
        return r.consumesAction() || stack.is(io.github.rowena151.endoverhaul.registry.ModBrewer.BUD_FOOD) ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        EndBrewer b = inside(level, pos);
        return b == null ? InteractionResult.PASS : b.interact(player, InteractionHand.MAIN_HAND);
    }
}
