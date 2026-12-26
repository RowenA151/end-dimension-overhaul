package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Stormglass (docs/22): the High Roost's one new block, glass the dragon's storm leaves on the crags' windward rims.
 * Light 9 while the domain below lives (2 when it is quiet), so a placed one keeps hostiles off in the End; a natural
 * cluster grows a block now and then while the domain lives ({@code skyLayer.stormglassGrowChance}), never past three tall.
 * It stands as a slanted crystal ({@link #TIP}); under more glass or a Lift Pad it is a straight shaft that carries it.
 * Set under a Lift Pad it lifts the End Rod cap: the Sky Lift ({@code skyLayer.skyLiftReach}). Drops itself.
 */
public class StormglassBlock extends TooltipBlock {
    /** The domain below is quiet (its dragon dead): the glass dims. Kept up to date by random ticks. */
    public static final BooleanProperty QUIET = BooleanProperty.create("quiet");
    /** Grown on a crag (world gen); only natural glass grows. */
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");
    /** The top of its crystal: nothing rests on it. */
    public static final BooleanProperty TIP = BooleanProperty.create("tip");
    public static final int MAX_CLUSTER = 3;
    private static final VoxelShape SHAFT = Block.box(3, 0, 3, 13, 16, 13), POINT = Block.box(3, 0, 3, 13, 14, 13);

    public StormglassBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(QUIET, false).setValue(NATURAL, false).setValue(TIP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(QUIET, NATURAL, TIP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(TIP) ? POINT : SHAFT;
    }

    /** Whether glass at {@code pos} ends there: neither glass nor anything resting on it stands above. */
    private static boolean tip(BlockGetter level, BlockPos pos) {
        BlockState up = level.getBlockState(pos.above());
        return !(up.getBlock() instanceof StormglassBlock) && !up.isFaceSturdy(level, pos.above(), Direction.DOWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(TIP, tip(ctx.getLevel(), ctx.getClickedPos()));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos from) {
        return dir == Direction.UP ? state.setValue(TIP, tip(level, pos)) : super.updateShape(state, dir, neighbour, level, pos, from);
    }

    /** Light 9, or 2 when quiet. */
    public static int light(BlockState s) {
        return s.getValue(QUIET) ? 2 : 9;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.dimension() != Level.END) return;
        boolean quiet = !Domains.isActive(level, pos.getX() + 0.5, pos.getZ() + 0.5);
        if (quiet != state.getValue(QUIET)) {
            level.setBlock(pos, state.setValue(QUIET, quiet), Block.UPDATE_ALL);
            return;
        }
        if (quiet || !state.getValue(NATURAL) || random.nextDouble() >= SkyConfig.stormglassGrowChance()) return;
        BlockPos up = pos.above();
        if (!level.isEmptyBlock(up) || clusterHeight(level, pos) >= MAX_CLUSTER) return;
        grow(level, up, state);
    }

    /** One more block of a cluster of {@code state}, at {@code up}: a point, unless what is over it rests on it. Public for tests. */
    public static void grow(ServerLevel level, BlockPos up, BlockState state) {
        level.setBlock(up, state.setValue(TIP, tip(level, up)), Block.UPDATE_ALL);
    }

    /** How tall the cluster is from its foot up to {@code top}. */
    static int clusterHeight(Level level, BlockPos top) {
        int n = 0;
        BlockPos.MutableBlockPos p = top.mutable();
        while (n < 8 && level.getBlockState(p).getBlock() instanceof StormglassBlock) {
            n++;
            p.move(0, -1, 0);
        }
        return n;
    }
}
