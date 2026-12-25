package io.github.rowena151.endoverhaul.boss;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * The Gathered Heart, what is left of The Gathered: whoever set it down leaves nothing behind when they die, in whatever
 * world and however. All they carried comes here ({@link HeartKeep}) and waits for them.
 */
public class GatheredHeartBlock extends BossBlock {
    public static final MapCodec<GatheredHeartBlock> CODEC = simpleCodec(GatheredHeartBlock::new);
    /** Whether it holds somebody's things. */
    public static final BooleanProperty FULL = BooleanProperty.create("full");
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 15, 14);

    public GatheredHeartBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FULL, false));
    }

    @Override
    protected @NotNull MapCodec<GatheredHeartBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape shape() {
        return SHAPE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(FULL);
    }

    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public void setPlacedBy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity by, @NotNull ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (level instanceof ServerLevel sl && by instanceof Player p && sl.getBlockEntity(pos) instanceof Entity e) e.bind(sl, p);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hit) {
        if (!(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        if (!(sl.getBlockEntity(pos) instanceof Entity e)) return InteractionResult.PASS;
        if (e.owner == null || !e.owner.equals(player.getUUID()) && e.empty() && player.isShiftKeyDown()) {
            e.bind(sl, player); // one nobody set down, or one handed on
        } else if (!e.owner.equals(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.gathered_heart.others", e.ownerName), true);
        } else if (!HeartKeep.get(sl.getServer()).isAt(player.getUUID(), sl, pos)) {
            e.bind(sl, player); // they have set down another since: this one again
        }
        if (e.owner.equals(player.getUUID())) {
            if (e.empty()) player.displayClientMessage(Component.translatable("message.endoverhaul.gathered_heart.waits"), true);
            else e.giveBack(sl, player);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level instanceof ServerLevel sl && sl.getBlockEntity(pos) instanceof Entity e) {
            e.spill(sl);
            if (e.owner != null) HeartKeep.get(sl.getServer()).forget(e.owner, sl, pos);
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public void animateTick(BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull RandomSource r) {
        if (!state.getValue(FULL)) return;
        level.addParticle(ModWeather.VOID_SPARK.get(), pos.getX() + 0.2 + r.nextDouble() * 0.6, pos.getY() + 0.4 + r.nextDouble() * 0.7, pos.getZ() + 0.2 + r.nextDouble() * 0.6, 0, 0.01, 0);
        if (r.nextInt(3) == 0) level.playLocalSound(pos, ModSounds.GATHERED_HEART_BEAT.get(), SoundSource.BLOCKS, 0.5F, 0.95F + r.nextFloat() * 0.1F, false);
    }

    /** Whose it is, and what of theirs it holds. */
    public static class Entity extends BlockEntity {
        @Nullable
        private UUID owner;
        private String ownerName = "";
        private final List<ItemStack> kept = new ArrayList<>();
        private int xp;

        public Entity(BlockPos pos, BlockState state) {
            super(ModBosses.GATHERED_HEART_BE.get(), pos, state);
        }

        @Nullable
        public UUID owner() {
            return owner;
        }

        public String ownerName() {
            return ownerName;
        }

        public List<ItemStack> kept() {
            return List.copyOf(kept);
        }

        public int xp() {
            return xp;
        }

        public boolean empty() {
            return kept.isEmpty() && xp == 0;
        }

        /** From now on this is where {@code player}'s things go. */
        public void bind(ServerLevel level, Player player) {
            if (owner != null && !owner.equals(player.getUUID())) HeartKeep.get(level.getServer()).forget(owner, level, worldPosition);
            owner = player.getUUID();
            ownerName = player.getGameProfile().getName();
            HeartKeep.get(level.getServer()).put(owner, level, worldPosition);
            level.playSound(null, worldPosition, ModSounds.GATHERED_HEART_BEAT.get(), SoundSource.BLOCKS, 1, 1);
            changed();
        }

        /** Takes in what somebody dropped as they died. */
        void take(List<ItemStack> items, int points) {
            for (ItemStack s : items) if (!s.isEmpty()) kept.add(s.copy());
            xp += points;
            changed();
        }

        /** Everything back: what can be worn is put on where nothing is, the rest into the pockets, and what has no room there at their feet. */
        void giveBack(ServerLevel level, Player player) {
            List<ItemStack> all = List.copyOf(kept);
            int points = xp;
            kept.clear();
            xp = 0;
            changed();
            for (ItemStack s : all) {
                EquipmentSlot slot = player.getEquipmentSlotForItem(s);
                if (slot.isArmor() && player.getItemBySlot(slot).isEmpty()) player.setItemSlot(slot, s);
                else player.getInventory().placeItemBackInInventory(s);
            }
            if (points > 0) player.giveExperiencePoints(points);
            Vec3 at = worldPosition.getCenter();
            level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 0.5, at.z, 7, 0.25, 0.2, 0.25, 0.03);
            level.sendParticles(ModWeather.VOID_SPARK.get(), player.getX(), player.getY(0.5), player.getZ(), 14, 0.35, 0.6, 0.35, 0.02);
            level.playSound(null, worldPosition, ModSounds.GATHERED_HEART_GIVE.get(), SoundSource.BLOCKS, 1, 1);
        }

        private void spill(ServerLevel level) {
            for (ItemStack s : kept) popResource(level, worldPosition, s);
            if (xp > 0) ExperienceOrb.award(level, worldPosition.getCenter(), xp);
            kept.clear();
            xp = 0;
        }

        private void changed() {
            setChanged();
            if (level == null) return;
            BlockState s = getBlockState();
            if (s.getValue(FULL) == empty()) level.setBlock(worldPosition, s.setValue(FULL, !empty()), Block.UPDATE_ALL);
        }

        @Override
        protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider r) {
            super.saveAdditional(tag, r);
            if (owner != null) tag.putUUID("Owner", owner);
            tag.putString("OwnerName", ownerName);
            ListTag list = new ListTag();
            for (ItemStack s : kept) list.add(s.save(r));
            tag.put("Kept", list);
            tag.putInt("Xp", xp);
        }

        @Override
        protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider r) {
            super.loadAdditional(tag, r);
            owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
            ownerName = tag.getString("OwnerName");
            kept.clear();
            for (Tag t : tag.getList("Kept", Tag.TAG_COMPOUND)) ItemStack.parse(r, t).ifPresent(kept::add);
            xp = tag.getInt("Xp");
        }
    }
}
