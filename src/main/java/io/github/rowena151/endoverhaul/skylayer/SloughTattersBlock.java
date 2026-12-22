package io.github.rowena151.endoverhaul.skylayer;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.block.TooltipBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Slough Tatters (docs/22, the Moult): a rag of shed skin that hangs from whatever is over it. It can be climbed, and more of
 * it used on a hanging one adds to its lower end, so a rope of it is let down from above. Cut anywhere, all under it falls.
 */
public class SloughTattersBlock extends TooltipBlock {
    public static final MapCodec<SloughTattersBlock> CODEC = simpleCodec(SloughTattersBlock::new);
    /** Its lowest, frayed piece. */
    public static final BooleanProperty TIP = BooleanProperty.create("tip");
    private static final VoxelShape LONG = Block.box(2, 0, 2, 14, 16, 14), END = Block.box(2, 3, 2, 14, 16, 14);

    public SloughTattersBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(TIP, true));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(TIP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(TIP) ? END : LONG;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState over = level.getBlockState(pos.above());
        return over.is(this) || over.isFaceSturdy(level, pos.above(), Direction.DOWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(TIP, !ctx.getLevel().getBlockState(ctx.getClickedPos().below()).is(this));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState beside, LevelAccessor level, BlockPos pos, BlockPos from) {
        if (dir == Direction.UP && !state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        return dir == Direction.DOWN ? state.setValue(TIP, !beside.is(this)) : super.updateShape(state, dir, beside, level, pos, from);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(asItem())) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        BlockPos.MutableBlockPos end = pos.mutable();
        while (level.getBlockState(end).is(this)) end.move(Direction.DOWN);
        BlockPos at = end.immutable();
        if (level.isOutsideBuildHeight(at) || !level.getBlockState(at).isAir() || !level.mayInteract(player, at) || !player.mayUseItemAt(at, hit.getDirection(), stack))
            return ItemInteractionResult.CONSUME;
        if (!level.isClientSide) {
            level.setBlock(at, defaultBlockState(), Block.UPDATE_ALL);
            level.playSound(null, at, getSoundType(state, level, at, player).getPlaceSound(), SoundSource.BLOCKS, 0.8F, 1.0F);
            level.gameEvent(GameEvent.BLOCK_PLACE, at, GameEvent.Context.of(player, defaultBlockState()));
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
