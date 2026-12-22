package io.github.rowena151.endoverhaul.fen;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.terrain.BreathFen;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Fen Silt (docs/20): the floor of a Breath Fen's tear pool. {@code DEPTH} is how many blocks of Void Tears stand over
 * it when the pool is full (0 for silt set down by hand: it never fills); {@code DRY} shows it cracked and grey. On
 * random ticks a natural pool follows the live life value, the whole pool at once: where the fen is dead it dries
 * (its tears gone, its silt cracked), where it is alive it fills again. Never from world gen: that only lays it.
 */
public class FenSiltBlock extends TooltipBlock {
    public static final BooleanProperty DRY = BooleanProperty.create("dry");
    public static final IntegerProperty DEPTH = IntegerProperty.create("depth", 0, 3);

    public FenSiltBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DRY, false).setValue(DEPTH, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(DRY, DEPTH);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState();
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(DEPTH) > 0 || !state.getValue(DRY);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(DEPTH) == 0) {
            homePond(level, pos, random);
            return;
        }
        if (random.nextDouble() >= FenConfig.poolChangeChance() || io.github.rowena151.endoverhaul.life.LifeCatchup.holds(level, pos)) return; // the dice before the life lookup
        BreathFen.Look look = FenLife.look(level, pos);
        boolean dry = state.getValue(DRY);
        if (look == BreathFen.Look.DEAD && !dry || look == BreathFen.Look.ALIVE && dry) settle(level, pos, look == BreathFen.Look.DEAD);
    }

    /**
     * The pool holding {@code start} (its silt with a depth, joined sideways or diagonally within a block up or down, in
     * loaded chunks, up to {@code breathFen.poolMaxBlocks}) dries or fills all at once. Returns the pool's silt. Public
     * for game tests.
     */
    public static Set<BlockPos> settle(ServerLevel level, BlockPos start, boolean dry) {
        Block silt = ModFen.FEN_SILT.get();
        Set<BlockPos> pool = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        if (!natural(level.getBlockState(start), silt)) return pool;
        pool.add(start);
        open.add(start);
        int max = FenConfig.poolMaxBlocks();
        while (!open.isEmpty() && pool.size() < max) {
            BlockPos p = open.poll();
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos q = p.offset(dx, dy, dz);
                        if (pool.contains(q) || !level.isLoaded(q) || !natural(level.getBlockState(q), silt)) continue;
                        pool.add(q);
                        open.add(q);
                    }
        }
        BlockState tears = ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (BlockPos q : pool) {
            BlockState st = level.getBlockState(q);
            int depth = st.getValue(DEPTH);
            for (int k = 1; k <= depth; k++) {
                BlockPos w = q.above(k);
                BlockState at = level.getBlockState(w);
                if (dry) {
                    if (at.getFluidState().getType().isSame(ModFluids.VOID_TEARS.get())) level.setBlock(w, air, Block.UPDATE_CLIENTS);
                } else if (at.isAir() || at.is(ModFen.FEN_ASH.get())) {
                    level.setBlock(w, tears, Block.UPDATE_CLIENTS);
                }
            }
            if (st.getValue(DRY) != dry) level.setBlock(q, st.setValue(DRY, dry), Block.UPDATE_CLIENTS);
        }
        return pool;
    }

    /**
     * The home tear pond (change plan Dec 20: "the Fen Silt home tear pond works only in a living domain or a Heart's
     * zone"): silt set down by hand, {@code homePondMin} or more joined (sideways, one level) with tears already over some
     * of it, fills the tears over this block now and then ({@code homePondRefillChance}) where the fen's life is alive.
     * True if it filled. Public for tests.
     */
    public static boolean homePond(ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() >= FenConfig.homePondRefillChance()) return false;
        BlockPos up = pos.above();
        if (!level.getBlockState(up).isAir()) return false;
        if (FenLife.look(level, pos) != BreathFen.Look.ALIVE) return false;
        Block silt = ModFen.FEN_SILT.get();
        Set<BlockPos> pond = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        pond.add(pos);
        open.add(pos);
        boolean wet = false;
        int need = FenConfig.homePondMin();
        while (!open.isEmpty() && pond.size() < 64) {
            BlockPos p = open.poll();
            wet |= level.getBlockState(p.above()).getFluidState().getType().isSame(ModFluids.VOID_TEARS.get());
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos q = p.offset(dx, 0, dz);
                    if (pond.contains(q) || !level.isLoaded(q)) continue;
                    BlockState st = level.getBlockState(q);
                    if (!st.is(silt) || st.getValue(DEPTH) != 0) continue;
                    pond.add(q);
                    open.add(q);
                }
        }
        if (pond.size() < need || !wet) return false;
        level.setBlockAndUpdate(up, ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState());
        return true;
    }

    private static boolean natural(BlockState s, Block silt) {
        return s.is(silt) && s.getValue(DEPTH) > 0;
    }
}
