package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.config.DuskcapConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Duskcap Sprouts: one to three little mushrooms on the Duskcap Forest's floor, in clumps and in rings round a giant's
 * foot. They glow and dim with the caps over them ({@code life.LifeRules}). Set more on a clump to thicken it, as with
 * candles. Bone meal thickens a clump, and grows a full one into a Duskcap, so the bouncy caps can be farmed anywhere.
 */
public class DuskcapSproutBlock extends Block implements BonemealableBlock {
    public static final IntegerProperty SPROUTS = IntegerProperty.create("sprouts", 1, 3);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape[] SHAPES = {box(5, 0, 5, 11, 7, 11), box(3, 0, 3, 13, 9, 13), box(2, 0, 2, 14, 12, 14)};

    public DuskcapSproutBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SPROUTS, 1).setValue(LIT, false));
    }

    public static int light(BlockState s) {
        return s.getValue(LIT) ? 3 + s.getValue(SPROUTS) : 0;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SPROUTS, LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        Vec3 o = state.getOffset(level, pos);
        return SHAPES[state.getValue(SPROUTS) - 1].move(o.x, o.y, o.z);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return dir == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext ctx) {
        return !ctx.isSecondaryUseActive() && ctx.getItemInHand().is(asItem()) && state.getValue(SPROUTS) < 3 || super.canBeReplaced(state, ctx);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState was = ctx.getLevel().getBlockState(ctx.getClickedPos());
        return was.is(this) ? was.setValue(SPROUTS, Math.min(3, was.getValue(SPROUTS) + 1)) : defaultBlockState();
    }

    /** Sprouts set down by hand in the End take the live life's look soon, as a cap does. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this) && level instanceof ServerLevel sl) io.github.rowena151.endoverhaul.life.LifeCatchup.settleSoon(sl, pos);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return state.getValue(SPROUTS) < 3 || random.nextDouble() < DuskcapConfig.sproutGrowChance();
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        if (state.getValue(SPROUTS) < 3) level.setBlock(pos, state.cycle(SPROUTS), Block.UPDATE_ALL);
        else grow(level, random, pos, state);
    }

    /** Grows the clump at {@code pos} into a Duskcap as high as its room allows. Returns false, the clump left standing, with too little. */
    public static boolean grow(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        int min = DuskcapConfig.sproutHeightMin(), h = min + random.nextInt(Math.max(1, DuskcapConfig.sproutHeightMax() - min + 1));
        int room = 1;
        while (room < h + 1 + DuskcapFeature.CAP_RISE && !level.isOutsideBuildHeight(pos.above(room)) && level.getBlockState(pos.above(room)).canBeReplaced()) room++;
        h = Math.min(h, room - 1 - DuskcapFeature.CAP_RISE);
        if (h < min) return false;
        level.removeBlock(pos, false);
        return DuskcapFeature.giant(level, random, pos, h);
    }
}
