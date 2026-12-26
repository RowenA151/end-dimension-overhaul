package io.github.rowena151.endoverhaul.crawler;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.nest.Nests;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.ItemAbilities;

/**
 * The Chorus Nest (natural, found on chorus) and the Chorus Hive (crafted from Chorus Planks): home to up to three
 * Chorus Crawlers. Their deposits raise its fill; shears on a full one take 2 to 4 fruit, Stabilised if most of the
 * deposits were fed on Stabilised Chorus. Shearing with Crawlers home scatters them unless a lit campfire is under it.
 */
public class ChorusHiveBlock extends BaseEntityBlock {
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 5);
    /** At or past {@code crawler.fillLevels}: the full look, and shears work. */
    public static final BooleanProperty FULL = BooleanProperty.create("full");

    /** How many Crawlers are inside, up to three shown: eyes in the holes. Kept in step by the block entity. */
    public static final IntegerProperty CRAWLERS = IntegerProperty.create("crawlers", 0, 3);
    /** The side a chorus stem holds it by (it grows a short stalk to the stem), or none. */
    public static final EnumProperty<Stalk> STALK = EnumProperty.create("stalk", Stalk.class);

    /** Which horizontal neighbour is the chorus stem the nest hangs off. */
    public enum Stalk implements StringRepresentable {
        NONE("none", null), NORTH("north", Direction.NORTH), EAST("east", Direction.EAST), SOUTH("south", Direction.SOUTH), WEST("west", Direction.WEST);

        private final String id;
        @Nullable private final Direction dir;

        Stalk(String id, @Nullable Direction dir) {
            this.id = id;
            this.dir = dir;
        }

        @Nullable
        public Direction dir() {
            return dir;
        }

        public static Stalk of(@Nullable Direction d) {
            if (d != null) for (Stalk s : values()) if (s.dir == d) return s;
            return NONE;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    /**
     * A crafted hive's shape: a woven skep stepping in from a full-width foot to a small crown (the boxes of its model,
     * written by scripts/chorus-hive-models.py). A wild Chorus Nest stays a full block.
     */
    public static final VoxelShape HIVE_SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 2, 16), Block.box(1, 2, 1, 15, 8, 15), Block.box(2, 8, 2, 14, 12, 14),
            Block.box(3, 12, 3, 13, 14, 13), Block.box(5, 14, 5, 11, 16, 11));

    private final boolean natural;

    public ChorusHiveBlock(boolean natural, Properties p) {
        super(p);
        this.natural = natural;
        registerDefaultState(stateDefinition.any().setValue(FILL, 0).setValue(FULL, false).setValue(CRAWLERS, 0).setValue(STALK, Stalk.NONE).setValue(Nests.KEPT, false));
    }

    public boolean natural() {
        return natural;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return natural ? Shapes.block() : HIVE_SHAPE;
    }

    /** The nest's is a hair short of a full block, so what sticks out of it stays lit when it is set in a wall. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return natural ? CrawlerSacBlock.NEST_SHAPE : HIVE_SHAPE;
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return natural ? Shapes.block() : super.getBlockSupportShape(state, level, pos);
    }

    /** Mobs path round a hive, as round a chest: its skep shape is not a full block, but it is never open ground. */
    @Override
    protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
        return false;
    }

    public static BlockState withFill(BlockState s, int fill) {
        int f = Math.max(0, Math.min(5, fill));
        return s.setValue(FILL, f).setValue(FULL, f >= EndOverhaulConfig.crawlerFillLevels());
    }

    /** Whether shears work: the {@code full} state (set from {@code crawler.fillLevels} on the server), so the client agrees. */
    public static boolean full(BlockState s) {
        return s.getValue(FULL);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(p -> new ChorusHiveBlock(natural, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FILL, FULL, CRAWLERS, STALK, Nests.KEPT);
    }

    /** The state showing {@code n} Crawlers inside (three or more look the same). */
    public static BlockState withCrawlers(BlockState s, int n) {
        return s.setValue(CRAWLERS, Math.max(0, Math.min(3, n)));
    }

    /** Set against the side of a chorus stem, it hangs off it by a stalk. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction face = ctx.getClickedFace();
        if (face.getAxis().isHorizontal()) {
            Direction toStem = face.getOpposite();
            if (ctx.getLevel().getBlockState(ctx.getClickedPos().relative(toStem)).getBlock() instanceof ChorusPlantBlock)
                return defaultBlockState().setValue(Nests.KEPT, true).setValue(STALK, Stalk.of(toStem));
        }
        return defaultBlockState().setValue(Nests.KEPT, true);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        // The stem it hung off is gone: the stalk goes too (the nest itself stays put).
        if (state.getValue(STALK).dir() == dir && !(neighbour.getBlock() instanceof ChorusPlantBlock)) return state.setValue(STALK, Stalk.NONE);
        return super.updateShape(state, dir, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rot) {
        Direction d = state.getValue(STALK).dir();
        return d == null ? state : state.setValue(STALK, Stalk.of(rot.rotate(d)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Direction d = state.getValue(STALK).dir();
        return d == null ? state : state.setValue(STALK, Stalk.of(mirror.mirror(d)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChorusHiveBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModCrawlers.HIVE_BE.get(), ChorusHiveBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!natural && stack.is(io.github.rowena151.endoverhaul.registry.ModVaulters.VAULTER_HUSK.get()) && io.github.rowena151.endoverhaul.config.CommonGoodsConfig.huskWeaveSpeed() > 0) {
            if (level instanceof ServerLevel sl && sl.getBlockEntity(pos) instanceof ChorusHiveBlockEntity hive ) {
                String why = hive.feedHusk(sl, stack.copyWithCount(1));
                if (why == null) stack.consume(1, player);
                else player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endoverhaul.hive.husk." + why), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!stack.canPerformAction(ItemAbilities.SHEARS_HARVEST) || !full(state)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (level instanceof ServerLevel sl && sl.getBlockEntity(pos) instanceof ChorusHiveBlockEntity hive) {
            shear(sl, pos, hive, player);
            stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Shears a full hive: its fruit pops out and the fill drops to 0; Crawlers at home scatter unless calmed. Returns the fruit. */
    public static ItemStack shear(ServerLevel level, BlockPos pos, ChorusHiveBlockEntity hive, @Nullable Player player) {
        var haul = hive.harvest();
        int n = EndOverhaulConfig.crawlerShearMin() + level.random.nextInt(EndOverhaulConfig.crawlerShearMax() - EndOverhaulConfig.crawlerShearMin() + 1);
        ItemStack fruit = new ItemStack(haul.fruit(), n);
        if (!fruit.isEmpty()) Block.popResource(level, pos, fruit.copy());
        level.playSound(null, pos, ModSounds.NEST_HARVEST.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, GameEvent.SHEAR, pos);
        if (!hive.calmed()) hive.releaseAll(true, false);
        return fruit;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // Broken without Silk Touch, it lets its Crawlers out (they stay as wild ones); with it, they go along in the item.
        if (level instanceof ServerLevel sl && sl.getBlockEntity(pos) instanceof ChorusHiveBlockEntity hive) {
            if (!player.getAbilities().instabuild) {
                var silk = sl.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SILK_TOUCH);
                if (EnchantmentHelper.getItemEnchantmentLevel(silk, player.getMainHandItem()) <= 0) hive.releaseAll(true, true);
            } else if (sl.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS) && (hive.occupants() > 0 || state.getValue(FILL) > 0)) {
                // In creative, as with a beehive: one with Crawlers or fill drops itself with them.
                ItemStack item = new ItemStack(this);
                item.applyComponents(hive.collectComponents());
                item.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(FILL, state.getValue(FILL)).with(FULL, state.getValue(FULL)));
                ItemEntity drop = new ItemEntity(sl, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, item);
                drop.setDefaultPickUpDelay();
                sl.addFreshEntity(drop);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(FILL);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(natural ? "tooltip.endoverhaul.chorus_nest" : "tooltip.endoverhaul.chorus_hive").withStyle(ChatFormatting.GRAY));
    }
}
