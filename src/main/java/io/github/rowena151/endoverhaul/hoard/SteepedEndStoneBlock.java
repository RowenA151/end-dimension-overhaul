package io.github.rowena151.endoverhaul.hoard;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * End Stone part way to a Hoard Crystal: it holds the XP poured in so far (its block entity) and shows it as one to
 * three stages of glints. Crouch-use with an empty hand pours in another level. Broken, it gives back every point it
 * holds and drops what End Stone drops. It has no item of its own.
 */
public class SteepedEndStoneBlock extends BaseEntityBlock {
    public static final MapCodec<SteepedEndStoneBlock> CODEC = simpleCodec(SteepedEndStoneBlock::new);
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 1, 3);

    public SteepedEndStoneBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 1));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(STAGE);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SteepedEndStoneBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) return InteractionResult.PASS;
        if (!player.isSecondaryUseActive()) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof SteepedEndStoneBlockEntity be) HoardSteeping.report(player, be.points());
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        HoardSteeping.pour(level, pos, player);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        // moving: a mod carrying the block (Create, Carry On) keeps its points with it
        if (!moving && !state.is(newState.getBlock()) && level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof SteepedEndStoneBlockEntity be
                && be.points() > 0)
            ExperienceOrb.award(sl, Vec3.atCenterOf(pos), be.points());
        super.onRemove(state, level, pos, newState, moving);
    }
}
