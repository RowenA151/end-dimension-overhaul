package io.github.rowena151.endoverhaul.chorus;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluids;

/**
 * Chorus Fronds: the flat crowns of the pith trees (Rowen picked the Parasol shape, 2026-12-22). They carry the tree's
 * chorus type, which turns with the grove like any chorus ({@link GroveWither}); some are in bloom and drop that
 * type's fruit. Leaves for every rule that asks (heightmaps, hoes, shears), except that they never decay, like the
 * Nether's giant fungi.
 */
public class ChorusFrondsBlock extends LeavesBlock {
    public static final MapCodec<ChorusFrondsBlock> CODEC = simpleCodec(ChorusFrondsBlock::new);
    public static final EnumProperty<ChorusType> TYPE = EnumProperty.create("chorus", ChorusType.class);
    public static final BooleanProperty BLOOM = BooleanProperty.create("bloom");

    public ChorusFrondsBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(PERSISTENT, true).setValue(TYPE, ChorusType.PLAIN).setValue(BLOOM, false));
    }

    @Override
    public MapCodec<? extends ChorusFrondsBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(TYPE, BLOOM);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(WATERLOGGED, ctx.getLevel().getFluidState(ctx.getClickedPos()).is(Fluids.WATER));
    }

    @Override
    protected boolean isRandomlyTicking(BlockState s) {
        return false;
    }

    /** No distance to keep: fronds never decay. */
    @Override
    protected void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {}

    @Override
    protected BlockState updateShape(BlockState s, Direction d, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        if (s.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return s;
    }
}
