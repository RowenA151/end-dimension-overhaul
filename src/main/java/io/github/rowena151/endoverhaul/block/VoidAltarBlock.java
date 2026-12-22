package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An End City's one-time enchanting altar (docs/10): use an item on it and one enchantment goes one level above its
 * maximum, through the same code as a Void Enchantment. A Domain City's altar applies the enchantment its rune names
 * (read it with an empty hand); a Decaying City's rune is worn away and the altar picks from the weighted pool of what
 * the item can take. One use, then it is spent. No screen.
 */
public class VoidAltarBlock extends BaseEntityBlock {
    public static final MapCodec<VoidAltarBlock> CODEC = simpleCodec(VoidAltarBlock::new);
    public static final BooleanProperty SPENT = BooleanProperty.create("spent");
    private static final VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(Block.box(0, 0, 0, 16, 12, 16), Block.box(6, 12, 6, 10, 17, 10));

    public VoidAltarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SPENT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SPENT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VoidAltarBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        // A Void book (or Void Enchantment) in either hand, the item in the other: bind it, on any altar, spent or not.
        if (wantsBinding(player, hand)) {
            if (level instanceof ServerLevel sl) io.github.rowena151.endoverhaul.enchant.VoidBinding.tryAtAltar(sl, pos, player, hand);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof VoidAltarBlockEntity altar) altar.use(sl, player, stack);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean wantsBinding(Player player, InteractionHand hand) {
        ItemStack used = player.getItemInHand(hand);
        ItemStack held = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        return binder(used) || binder(held);
    }

    private static boolean binder(ItemStack s) {
        return io.github.rowena151.endoverhaul.enchant.VoidBinding.isVoidBook(s) || s.getItem() instanceof io.github.rowena151.endoverhaul.enchant.VoidEnchantmentItem;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof VoidAltarBlockEntity altar) player.displayClientMessage(altar.rune(state), true);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(SPENT) || random.nextInt(3) != 0) return;
        for (int i = io.github.rowena151.endoverhaul.config.LookConfig.SPARK_AMBIENT.i(); i > 0; i--)
            level.addParticle(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 1.0 + random.nextDouble() * 0.3,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0.03, 0);
        // A mote in the crystal's colour rises from it now and then.
        if (random.nextInt(2) == 0 && level.getBlockEntity(pos) instanceof VoidAltarBlockEntity altar) {
            int c = altar.crystalColour();
            level.addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f,
                    (c & 255) / 255f), 0.8F), pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.3, pos.getY() + 1.15, pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.3,
                    0, 0, 0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.void_altar").withStyle(ChatFormatting.GRAY));
    }
}
