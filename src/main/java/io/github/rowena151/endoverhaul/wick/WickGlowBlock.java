package io.github.rowena151.endoverhaul.wick;

import io.github.rowena151.endoverhaul.starfall.FallingStar;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The light of a {@link Wick}, where it stands, or of a fallen star ({@link FallingStar}): nothing to see, touch or keep, and
 * anything can be built into it. It puts itself out within a few seconds of there being neither by it, so none is ever left behind.
 */
public class WickGlowBlock extends Block {
    public static final IntegerProperty LEVEL = BlockStateProperties.LEVEL;
    private static final int CHECK = 40;

    public WickGlowBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(LEVEL, 15));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(LEVEL);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!level.isClientSide) level.scheduleTick(pos, this, CHECK);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        AABB near = new AABB(pos).inflate(2);
        if (level.getEntitiesOfClass(Wick.class, near, w -> pos.equals(w.glowAt())).isEmpty()
                && level.getEntitiesOfClass(FallingStar.class, near, s -> pos.equals(s.glowAt())).isEmpty()) level.removeBlock(pos, false);
        else level.scheduleTick(pos, this, CHECK);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }
}
