package io.github.rowena151.endoverhaul.home;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * The Ward Lantern (docs/08): Abyss Moss behind Shelf Crystal, standing or hung. While it is lit no hostile creature
 * spawns by itself round it, whatever the light there ({@link Wards}). A redstone signal puts it out, as it does Pinstone.
 */
public class WardLanternBlock extends LanternBlock {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final MapCodec<LanternBlock> CODEC = (MapCodec) simpleCodec(WardLanternBlock::new);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public WardLanternBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(POWERED, false));
    }

    @Override
    public MapCodec<LanternBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(POWERED);
    }

    public static boolean lit(BlockState s) {
        return s.getBlock() instanceof WardLanternBlock && !s.getValue(POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = super.getStateForPlacement(ctx);
        return s == null ? null : s.setValue(POWERED, ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block from, BlockPos fromPos, boolean moving) {
        if (level.isClientSide) return;
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_ALL);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED) || random.nextInt(4) != 0) return;
        double a = random.nextDouble() * Math.PI * 2;
        level.addParticle(ModWeather.VOID_SPARK.get(), pos.getX() + 0.5 + Math.cos(a) * 0.35, pos.getY() + 0.3 + random.nextDouble() * 0.3,
                pos.getZ() + 0.5 + Math.sin(a) * 0.35, Math.cos(a) * 0.03, 0.005, Math.sin(a) * 0.03);
    }
}
