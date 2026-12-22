package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.first.FirstWell;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The surface of a Void Well (docs/07): dark, half deep, and the place offerings go. An item a player throws that
 * settles in it is answered by the First (first.FirstWell); what they don't take floats back up. While the well holds
 * First Liquid it is FULL and gives underfoot (you stand shin-deep in it, and a player who stays sinks through to the next
 * well: first.WellSink); a glass bottle takes all of it at once.
 */
public class VoidWellBlock extends TooltipBlock {
    public static final MapCodec<VoidWellBlock> CODEC = simpleCodec(VoidWellBlock::new);
    public static final BooleanProperty FULL = BooleanProperty.create("full");
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 8, 16);

    public VoidWellBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FULL, true));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FULL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    /** Holding liquid, the surface gives: you stand shin-deep in it (the way in, first.WellSink); dry, it is the floor it looks. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(FULL) ? SUNK : SHAPE;
    }

    private static final VoxelShape SUNK = Block.box(0, 0, 0, 16, 4, 16);

    /** Holding liquid, the surface stirs now and then: a mote of it lifts and falls back (it reads as a way in). */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (!state.getValue(FULL) || random.nextFloat() > 0.35F) return;
        for (int i = io.github.rowena151.endoverhaul.config.LookConfig.SPARK_AMBIENT.i(); i > 0; i--)
            level.addParticle(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), pos.getX() + random.nextDouble(), pos.getY() + 0.52,
                pos.getZ() + random.nextDouble(), 0, 0.02 + random.nextDouble() * 0.03, 0);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level instanceof ServerLevel sl && entity instanceof ItemEntity item && item.isAlive()) FirstWell.receive(sl, pos, item);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return bottle(stack, level, pos, player, hand);
    }

    /** A glass bottle on the well (its surface or its heart): all of the First Liquid in one bottle, if it holds any. */
    public static ItemInteractionResult bottle(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!stack.is(Items.GLASS_BOTTLE)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        WellHeartBlockEntity heart = WellHeartBlockEntity.near(level, pos);
        // The client knows only what the surface shows; the server knows the heart.
        boolean full = level.isClientSide ? showsFull(level, pos) : heart != null && heart.full();
        if (heart == null || !full) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level instanceof ServerLevel sl) {
            heart.drain(sl);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(ModFirst.FIRST_LIQUID.get())));
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.BLOCKS, 1.0F, 0.6F);
            level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean showsFull(Level level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            BlockState s = level.getBlockState(p);
            if (s.hasProperty(FULL)) return s.getValue(FULL);
        }
        return false;
    }

    /** Shows the well around {@code heart} as holding First Liquid or not. */
    public static void setFull(ServerLevel level, BlockPos heart, boolean full) {
        for (BlockPos p : BlockPos.betweenClosed(heart.offset(-2, -1, -2), heart.offset(2, 1, 2))) {
            BlockState s = level.getBlockState(p);
            if (!s.is(ModFirst.VOID_WELL.get()) || s.getValue(FULL) == full) continue;
            // Dry, the surface firms up from shin-deep to its half block: lift whoever stands in it onto it, not inside it.
            BlockState to = full ? s.setValue(FULL, true) : pushEntitiesUp(s, s.setValue(FULL, false), level, p);
            level.setBlock(p, to, 3);
        }
    }
}
