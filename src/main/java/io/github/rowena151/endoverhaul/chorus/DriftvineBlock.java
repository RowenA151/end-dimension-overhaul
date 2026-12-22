package io.github.rowena151.endoverhaul.chorus;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** Driftvine's growing tip (see {@link Driftvine}). */
public class DriftvineBlock extends GrowingPlantHeadBlock {
    public static final MapCodec<DriftvineBlock> CODEC = simpleCodec(DriftvineBlock::new);

    public DriftvineBlock(Properties p) {
        // Growth is gated by config in randomTick, so the vanilla chance is 1.
        super(p, Direction.DOWN, Driftvine.SHAPE, false, 1.0);
        registerDefaultState(defaultBlockState().setValue(Driftvine.BERRIES, false));
    }

    @Override
    protected MapCodec<? extends GrowingPlantHeadBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(Driftvine.BERRIES);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(Driftvine.BERRIES) || super.isRandomlyTicking(state);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        Driftvine.ripen(state, level, pos, r);
        state = level.getBlockState(pos);
        if (r.nextDouble() >= EndOverhaulConfig.driftvineGrowChance()) return;
        if (Driftvine.lengthAbove(level, pos) + 1 >= EndOverhaulConfig.driftvineMaxLength()) return;
        super.randomTick(state, level, pos, r);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Driftvine.canHang(level, pos);
    }

    @Override
    protected int getBlocksToGrowWhenBonemealed(RandomSource r) {
        return 1;
    }

    @Override
    protected boolean canGrowInto(BlockState s) {
        return s.isAir();
    }

    @Override
    protected Block getBodyBlock() {
        return ModChorus.DRIFTVINE_PLANT.get();
    }

    @Override
    protected BlockState updateBodyAfterConvertedFromHead(BlockState head, BlockState body) {
        return body.setValue(Driftvine.BERRIES, head.getValue(Driftvine.BERRIES));
    }

    @Override
    protected BlockState getGrowIntoState(BlockState state, RandomSource r) {
        return super.getGrowIntoState(state, r).setValue(Driftvine.BERRIES, false);
    }

    /** Bone meal lengthens the vine by one bare segment; berries still come only by ripening. */
    @Override
    public void performBonemeal(ServerLevel level, RandomSource r, BlockPos pos, BlockState state) {
        super.performBonemeal(level, r, pos, state);
        BlockState grown = level.getBlockState(pos.below());
        if (grown.is(this) && grown.getValue(Driftvine.BERRIES)) level.setBlock(pos.below(), grown.setValue(Driftvine.BERRIES, false), Block.UPDATE_CLIENTS);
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
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.driftvine").withStyle(ChatFormatting.GRAY));
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.Entity entity) {
        io.github.rowena151.endoverhaul.registry.ModGrowth.stir(level, pos, entity, io.github.rowena151.endoverhaul.registry.ModGrowth.PALE_BLUE);
    }
}
