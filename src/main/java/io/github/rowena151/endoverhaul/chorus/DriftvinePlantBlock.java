package io.github.rowena151.endoverhaul.chorus;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantBodyBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** Driftvine's body segments (see {@link Driftvine}): they ripen and bear berries like the tip. */
public class DriftvinePlantBlock extends GrowingPlantBodyBlock {
    public static final MapCodec<DriftvinePlantBlock> CODEC = simpleCodec(DriftvinePlantBlock::new);

    public DriftvinePlantBlock(Properties p) {
        super(p, Direction.DOWN, Driftvine.SHAPE, false);
        registerDefaultState(defaultBlockState().setValue(Driftvine.BERRIES, false));
    }

    @Override
    protected MapCodec<? extends GrowingPlantBodyBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(Driftvine.BERRIES);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(Driftvine.BERRIES);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        Driftvine.ripen(state, level, pos, r);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Driftvine.canHang(level, pos);
    }

    @Override
    protected BlockState updateHeadAfterConvertedFromBody(BlockState body, BlockState head) {
        return head.setValue(Driftvine.BERRIES, body.getValue(Driftvine.BERRIES));
    }

    @Override
    protected GrowingPlantHeadBlock getHeadBlock() {
        return ModChorus.DRIFTVINE.get();
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(ModChorus.DRIFTBERRIES.get());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return Driftvine.pick(player, state, level, pos);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.Entity entity) {
        io.github.rowena151.endoverhaul.registry.ModGrowth.stir(level, pos, entity, io.github.rowena151.endoverhaul.registry.ModGrowth.PALE_BLUE);
    }
}
