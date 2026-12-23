package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.compat.EndRemastered;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One block of a 2×2 End frame: a ring of eight around a 2×2 opening. Socket blocks take an Eye of Ender; when every
 * socket in a ring holds an Eye the opening fills with a {@link ThresholdPortalBlock}. A ring has 2–4 sockets,
 * always vanilla Eyes, unless End Remastered is there: then its eyes, each a different one ({@link EndRemastered}). Frames can't be crafted or moved: the lattice placed
 * every one. Mined, one drops nothing and its portal goes out, for good.
 */
public class ThresholdFrameBlock extends Block implements EntityBlock {
    public static final MapCodec<ThresholdFrameBlock> CODEC = simpleCodec(ThresholdFrameBlock::new);
    public static final BooleanProperty SOCKET = BooleanProperty.create("socket");
    public static final BooleanProperty EYE = BlockStateProperties.EYE;
    /** The eye is one of End Remastered's: the block entity knows which, and its renderer draws it. */
    public static final BooleanProperty OTHER_EYE = BooleanProperty.create("other_eye");
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 13, 16);

    public ThresholdFrameBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(SOCKET, false).setValue(EYE, false).setValue(OTHER_EYE, false));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ThresholdFrameBlockEntity(pos, state);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SOCKET, EYE, OTHER_EYE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        boolean other = EndRemastered.isEye(stack), free = state.getValue(SOCKET) && !state.getValue(EYE);
        if (!other && (!stack.is(Items.ENDER_EYE) || !free)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        String refusal = other ? (!free ? "no_socket" : holds(level, pos, stack.getItem()) ? "same_eye" : null)
                : EndRemastered.enderEyesFit() ? null : "ender_eye";
        if (refusal != null) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.endoverhaul.threshold_frame." + refusal), true);
            return ItemInteractionResult.CONSUME; // not passed on: the eye would be thrown
        }
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        putEye(level, pos, state, other ? stack.getItem() : null, Block.UPDATE_ALL);
        stack.consume(1, player);
        level.playSound(null, pos, ModSounds.THRESHOLD_FRAME_EYE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        if (level instanceof net.minecraft.server.level.ServerLevel sl)
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.8125, pos.getZ() + 0.5, 16, 0.1, 0.0, 0.1, 0.0);
        tryLight(level, pos);
        return ItemInteractionResult.CONSUME;
    }

    /** Puts an eye in the socket at {@code pos}: {@code other}, one of End Remastered's, or an Eye of Ender if null. */
    public static void putEye(LevelAccessor level, BlockPos pos, BlockState state, @Nullable Item other, int flags) {
        level.setBlock(pos, state.setValue(EYE, true).setValue(OTHER_EYE, other != null), flags);
        if (other != null && level.getBlockEntity(pos) instanceof ThresholdFrameBlockEntity be) be.setEye(other);
    }

    /** Whether the ring round {@code framePos} already holds an eye like {@code eye}. */
    private static boolean holds(Level level, BlockPos framePos, Item eye) {
        for (BlockPos corner : candidateOpenings(framePos)) {
            List<BlockPos> ring = ring(corner);
            if (!ring.contains(framePos) || !ring.stream().allMatch(r -> level.getBlockState(r).is(ModBlocks.THRESHOLD_FRAME.get()))) continue;
            if (otherEyes(level, ring).contains(BuiltInRegistries.ITEM.getKey(eye))) return true;
        }
        return false;
    }

    /** The kinds of End Remastered's eyes in the frame blocks at {@code ring}. */
    public static Set<ResourceLocation> otherEyes(Level level, List<BlockPos> ring) {
        Set<ResourceLocation> out = new HashSet<>();
        for (BlockPos r : ring)
            if (level.getBlockState(r).getValue(OTHER_EYE) && level.getBlockEntity(r) instanceof ThresholdFrameBlockEntity be && be.eye() != null) out.add(be.eye());
        return out;
    }

    /** If {@code framePos} belongs to a complete ring, fill its 2×2 opening with portal. Returns whether it lit. */
    public static boolean tryLight(Level level, BlockPos framePos) {
        for (BlockPos corner : candidateOpenings(framePos)) {
            List<BlockPos> ring = ring(corner);
            if (!ring.contains(framePos)) continue;
            boolean complete = true;
            int sockets = 0;
            for (BlockPos r : ring) {
                BlockState s = level.getBlockState(r);
                if (!s.is(ModBlocks.THRESHOLD_FRAME.get())) {
                    complete = false;
                    break;
                }
                if (s.getValue(SOCKET)) {
                    sockets++;
                    if (!s.getValue(EYE)) complete = false;
                }
            }
            if (!complete || sockets == 0) continue;
            for (BlockPos o : opening(corner)) level.setBlock(o, ModBlocks.THRESHOLD_PORTAL.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            level.playSound(null, corner, ModSounds.THRESHOLD_FRAME_LIGHT.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            return true;
        }
        return false;
    }

    /** A broken ring holds no portal. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this) && !level.isClientSide)
            for (BlockPos corner : candidateOpenings(pos))
                if (ring(corner).contains(pos))
                    for (BlockPos o : opening(corner))
                        if (level.getBlockState(o).is(ModBlocks.THRESHOLD_PORTAL.get())) level.setBlock(o, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        super.onRemove(state, level, pos, next, moved);
    }

    /** The north-west corners of every 2×2 opening whose ring could include {@code p}. */
    private static List<BlockPos> candidateOpenings(BlockPos p) {
        List<BlockPos> out = new ArrayList<>();
        for (int dx = -2; dx <= 1; dx++)
            for (int dz = -2; dz <= 1; dz++) out.add(p.offset(dx, 0, dz));
        return out;
    }

    public static List<BlockPos> opening(BlockPos corner) {
        return List.of(corner, corner.east(), corner.south(), corner.south().east());
    }

    /** The eight frame positions around the 2×2 opening at {@code corner}. */
    public static List<BlockPos> ring(BlockPos c) {
        return List.of(c.offset(-1, 0, 0), c.offset(-1, 0, 1), c.offset(2, 0, 0), c.offset(2, 0, 1),
                c.offset(0, 0, -1), c.offset(1, 0, -1), c.offset(0, 0, 2), c.offset(1, 0, 2));
    }
}
