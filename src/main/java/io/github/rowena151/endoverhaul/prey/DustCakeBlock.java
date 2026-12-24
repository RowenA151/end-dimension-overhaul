package io.github.rowena151.endoverhaul.prey;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.config.CommonGoodsConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Dust Cake (Rowen 2026-12-23): nine Moth Dust pressed into a block. Over a farm it sheds a layer now and then, worn away
 * from underneath, and the dust grows a few of the plants below a step, chorus flowers too. With nothing to grow, or a
 * redstone signal, it keeps its dust. When its last layer is gone, so is it.
 */
public class DustCakeBlock extends TooltipBlock {
    public static final MapCodec<DustCakeBlock> CODEC = simpleCodec(DustCakeBlock::new);
    public static final int MOST = 8;
    public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;
    private static final VoxelShape[] SHAPES = Util.make(new VoxelShape[MOST + 1], a -> {
        for (int i = 1; i <= MOST; i++) a[i] = Block.box(0, 16 - 2 * i, 0, 16, 16, 16);
    });

    public DustCakeBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LAYERS, MOST));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(LAYERS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(LAYERS)];
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) level.scheduleTick(pos, this, CommonGoodsConfig.cakeTicks());
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!sift(state, level, pos, random) || state.getValue(LAYERS) > 1) level.scheduleTick(pos, this, CommonGoodsConfig.cakeTicks());
    }

    /** Sheds one layer over the plants below, if any would grow. Returns whether it did. Public for tests. */
    public boolean sift(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.hasNeighborSignal(pos)) return false;
        List<BlockPos> plants = below(level, pos);
        Util.shuffle(plants, random);
        int grown = 0;
        for (BlockPos p : plants) {
            if (grown >= CommonGoodsConfig.cakePlants()) break;
            if (!MothDustItem.apply(level, p, random)) continue;
            grown++;
            level.levelEvent(1505, p, 15);
            // The dust seen coming down over it.
            level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, state), p.getX() + 0.5, p.getY() + 1.6, p.getZ() + 0.5, 6, 0.25, 0.5, 0.25, 0);
        }
        if (grown == 0) return false;
        int left = state.getValue(LAYERS) - 1;
        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, state), pos.getX() + 0.5, pos.getY() + 0.9 - left / 8.0, pos.getZ() + 0.5, 24, 0.4, 0.05, 0.4, 0);
        level.playSound(null, pos, getSoundType(state, level, pos, null).getHitSound(), SoundSource.BLOCKS, 0.5F, 1.2F);
        if (left > 0) level.setBlock(pos, state.setValue(LAYERS, left), Block.UPDATE_ALL);
        else level.removeBlock(pos, false);
        return true;
    }

    /** The plants its dust reaches: in each column round it the first thing below, if that grows. Grass and what grows wild in it don't count. */
    private static List<BlockPos> below(ServerLevel level, BlockPos pos) {
        List<BlockPos> out = new ArrayList<>();
        int r = CommonGoodsConfig.cakeRange(), down = CommonGoodsConfig.cakeDrop();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++)
                for (int dy = 1; dy <= down; dy++) {
                    at.setWithOffset(pos, dx, -dy, dz);
                    if (!level.isLoaded(at)) break;
                    BlockState s = level.getBlockState(at);
                    if (s.isAir()) continue;
                    if (grows(level, at, s)) out.add(at.immutable());
                    if (grows(level, at, s) || !s.getCollisionShape(level, at).isEmpty()) break;
                }
        return out;
    }

    private static boolean grows(ServerLevel level, BlockPos pos, BlockState s) {
        if (s.canBeReplaced() || s.is(BlockTags.TALL_FLOWERS) || s.getBlock() instanceof BonemealableBlock b && b.getType() != BonemealableBlock.Type.GROWER) return false;
        return MothDustItem.takes(level, pos, s);
    }

    /** A little dust always comes off it. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(6) == 0 && level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty())
            level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, state), pos.getX() + r.nextDouble(), pos.getY() + 0.95 - state.getValue(LAYERS) / 8.0, pos.getZ() + r.nextDouble(), 0, 0, 0);
    }
}
