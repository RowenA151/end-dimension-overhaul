package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Stormglass (docs/22): the High Roost's one new block, glass the dragon's storm leaves on the crags' windward rims.
 * Light 9 while the domain below lives (2 when it is quiet), so a placed one keeps hostiles off in the End; a natural
 * cluster grows a block now and then while the domain lives ({@code skyLayer.stormglassGrowChance}), never past three tall.
 * Set under a Lift Pad it lifts the End Rod cap: the Sky Lift ({@code skyLayer.skyLiftReach}). Drops itself.
 */
public class StormglassBlock extends TooltipBlock {
    /** The domain below is quiet (its dragon dead): the glass dims. Kept up to date by random ticks. */
    public static final BooleanProperty QUIET = BooleanProperty.create("quiet");
    /** Grown on a crag (world gen); only natural glass grows. */
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");
    public static final int MAX_CLUSTER = 3;

    public StormglassBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(QUIET, false).setValue(NATURAL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(QUIET, NATURAL);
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
        level.setBlock(up, state, Block.UPDATE_ALL);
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
