package io.github.rowena151.endoverhaul.home;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.config.HomeConfig;
import io.github.rowena151.endoverhaul.ground.GroveSoilBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.neoforged.neoforge.common.util.TriState;

/**
 * Living Loam (docs/08): a soil a player brings to the End. From the block set down it creeps over the End Stone round
 * it, {@code home.loamReach} steps at most, and stops: a patch where someone planted one, never a new ground for the End
 * (docs/THEME.md). In the End crops grow on it as on watered farmland, with no hoe and no water; it is dirt to every other
 * plant. World gen never places it. Each block keeps how many steps it may still go ({@link #SPREAD}).
 */
public class LivingLoamBlock extends TooltipBlock implements BonemealableBlock {
    public static final IntegerProperty SPREAD = IntegerProperty.create("spread", 0, 7);

    public LivingLoamBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SPREAD, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SPREAD);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(SPREAD, HomeConfig.loamReach());
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(SPREAD) > 0;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() < HomeConfig.loamSpreadChance()) step(level, pos, state.getValue(SPREAD), random);
    }

    /** End Stone with room over it: it goes under plants and thin layers, not under a floor, a wall or a pool. */
    private static boolean takes(LevelReader level, BlockPos q) {
        if (!level.getBlockState(q).is(Blocks.END_STONE)) return false;
        BlockState over = level.getBlockState(q.above());
        return over.getFluidState().isEmpty() && !over.isFaceSturdy(level, q.above(), Direction.DOWN);
    }

    /** Tries to turn one block beside {@code pos}, level with it or a step up or down; where it went, or null. */
    private static BlockPos step(ServerLevel level, BlockPos pos, int spread, RandomSource random) {
        if (spread <= 0 || !VoidCatch.home(level) || !level.isAreaLoaded(pos, 2)) return null;
        Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos beside = pos.relative(d);
        for (int dy : new int[] {0, 1, -1}) {
            BlockPos q = beside.above(dy);
            if (!takes(level, q)) continue;
            int left = spread - 1 - (random.nextDouble() < HomeConfig.loamThinning() ? 1 : 0);
            level.setBlockAndUpdate(q, level.getBlockState(pos).setValue(SPREAD, Math.max(0, left)));
            return q;
        }
        return null;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(SPREAD) > 0 && level instanceof Level l && (l.isClientSide ? l.dimension() == Level.END : VoidCatch.home(l))
                && !level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.DOWN) && roomLeft(level, pos);
    }

    /** Whether any loam of the patch round {@code pos} still has End Stone to go to: a finished patch wastes no bone meal. */
    private boolean roomLeft(LevelReader level, BlockPos pos) {
        int r = HomeConfig.loamReach();
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
            BlockState s = level.getBlockState(p);
            if (!s.is(this) || s.getValue(SPREAD) == 0) continue;
            for (Direction d : Direction.Plane.HORIZONTAL)
                for (int dy = -1; dy <= 1; dy++) if (takes(level, p.relative(d).above(dy))) return true;
        }
        return false;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    /** Each walk wanders out over the loam already there and turns the first End Stone it comes to. */
    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        for (int i = 0; i < HomeConfig.loamBonemealTries(); i++) {
            BlockPos at = pos;
            for (int s = 0; s < HomeConfig.loamReach() * 2; s++) {
                BlockState here = level.getBlockState(at);
                if (!here.is(this) || step(level, at, here.getValue(SPREAD), random) != null) break;
                BlockPos next = at.relative(Direction.Plane.HORIZONTAL.getRandomDirection(random));
                for (int dy : new int[] {0, 1, -1})
                    if (level.getBlockState(next.above(dy)).is(this)) {
                        at = next.above(dy);
                        break;
                    }
            }
        }
    }

    @Override
    public BonemealableBlock.Type getType() {
        return BonemealableBlock.Type.NEIGHBOR_SPREADER;
    }

    private static boolean crop(BlockState plant) {
        return plant.getBlock() instanceof CropBlock || plant.getBlock() instanceof StemBlock || plant.getBlock() instanceof AttachedStemBlock || plant.is(BlockTags.CROPS);
    }

    @Override
    public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos soil, Direction facing, BlockState plant) {
        if (facing != Direction.UP) return TriState.DEFAULT;
        if (GroveSoilBlock.chorus(plant)) return TriState.TRUE;
        return crop(plant) && level instanceof Level l && (l.isClientSide ? l.dimension() == Level.END : VoidCatch.home(l)) ? TriState.TRUE : TriState.DEFAULT;
    }

    @Override
    public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
