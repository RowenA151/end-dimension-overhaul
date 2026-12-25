package io.github.rowena151.endoverhaul.home;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.HomesConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Brood Heart: a cracked egg of crystal in a big one's nest, and what brings the next one back to it (Rowen
 * 2026-12-23: "nest or heart or some crystal something that facilitates their spawning"). It beats slowly while its owner
 * lives, dim and ever faster while the nest waits for the next. Broken, or taken with Silk Touch, nobody comes back;
 * set in a nest of its kind that lost its own, it brings one there. {@link Homes} knows whose it is.
 */
public final class BroodHeartBlock extends Block {
    /** Whose heart beats: nobody's (it lies still), one that is to come, or one that lives. */
    public enum Owner implements StringRepresentable {
        NONE("none"), WAITING("waiting"), LIVING("living");

        private final String id;

        Owner(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    public static final MapCodec<BroodHeartBlock> CODEC = simpleCodec(BroodHeartBlock::new);
    public static final EnumProperty<HomeKind> KIND = EnumProperty.create("kind", HomeKind.class);
    public static final EnumProperty<Owner> OWNER = EnumProperty.create("owner", Owner.class);
    /** Lit up, in the middle of a beat. */
    public static final BooleanProperty BEAT = BooleanProperty.create("beat");
    /** Ticks a beat stays lit. */
    private static final int LIT = 6;
    private static final VoxelShape SHAPE = Block.box(0, 0, 2, 16, 12, 14);

    public BroodHeartBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(KIND, HomeKind.RAGWING).setValue(OWNER, Owner.NONE).setValue(BEAT, false));
    }

    public static int light(BlockState s) {
        return switch (s.getValue(OWNER)) {
            case NONE -> 1;
            case WAITING -> s.getValue(BEAT) ? 6 : 3;
            case LIVING -> s.getValue(BEAT) ? 12 : 9;
        };
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(KIND, OWNER, BEAT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(this)) level.scheduleTick(pos, this, 2);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        super.onRemove(state, level, pos, now, moved);
        if (!now.is(this) && level instanceof ServerLevel sl) Homes.get(sl).heartGone(pos);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @javax.annotation.Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (level instanceof ServerLevel sl && Homes.get(sl).plant(state.getValue(KIND), pos, HomesConfig.heartReach(), sl.getGameTime()) != null)
            sl.sendParticles(ModWeather.VOID_SPARK.get(), pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 24, 0.4, 0.3, 0.4, 0.05);
    }

    /** Raw meat or fish for the young one its living owner is to have ({@link BroodGifts}). */
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand,
            net.minecraft.world.phys.BlockHitResult hit) {
        if (!stack.is(io.github.rowena151.endoverhaul.young.YoungDragon.FOOD) || io.github.rowena151.endoverhaul.config.FamilyConfig.heartFood() <= 0)
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (level instanceof ServerLevel sl) BroodGifts.offer(sl, pos, stack, player);
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Its owner feels it, and comes for whoever broke it. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel sl) BigHomes.heartBroken(sl, pos, player);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Homes.Pulse pulse = Homes.get(level).pulse(level, pos);
        boolean beat = pulse.owner() != Owner.NONE && !state.getValue(BEAT);
        BlockState now = state.setValue(OWNER, pulse.owner()).setValue(BEAT, beat);
        if (now != state) level.setBlock(pos, now, Block.UPDATE_CLIENTS);
        if (pulse.owner() == Owner.NONE) return; // it lies still until a nest takes it (setPlacedBy sets it off again)
        if (beat) {
            boolean lives = pulse.owner() == Owner.LIVING;
            if (lives) BroodGifts.beat(level, pos);
            level.playSound(null, pos, ModSounds.BROOD_HEART_BEAT.get(), SoundSource.BLOCKS, lives ? 1.0F : 0.6F, lives ? 1.0F : (float) (0.85 + 0.35 * pulse.near()));
            level.sendParticles(ModWeather.VOID_SPARK.get(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, lives ? 3 : 1, 0.3, 0.2, 0.3, 0.01);
        }
        level.scheduleTick(pos, this, beat ? LIT : Math.max(LIT, (pulse.owner() == Owner.LIVING ? BroodGifts.carries(level, pos) ? HomesConfig.beatLiving() / 2 : HomesConfig.beatLiving() : gap(HomesConfig.beatWaiting(), HomesConfig.beatNear(), pulse.near())) - LIT));
    }

    /** Ticks between two beats of a waiting heart: from {@code slow} right after the death to {@code fast} just before the next comes. */
    static int gap(int slow, int fast, double near) {
        return (int) Math.round(slow + (fast - slow) * near);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return of(this, state.getValue(KIND));
    }

    /** A heart of {@code kind} to hold. */
    public static ItemStack of(net.minecraft.world.level.ItemLike heart, HomeKind kind) {
        ItemStack s = new ItemStack(heart);
        s.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(KIND, kind));
        return s;
    }

    /** The item says whose heart it is, and that a nest brings it back to life. */
    public static final class HeartItem extends BlockItem {
        public HeartItem(Block block, Properties props) {
            super(block, props);
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            HomeKind kind = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(KIND);
            lines.add(Component.translatable("tooltip.endoverhaul.brood_heart." + (kind == null ? HomeKind.RAGWING : kind).getSerializedName()).withStyle(ChatFormatting.GRAY));
        }
    }
}
