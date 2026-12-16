package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.enchant.VoidEnchanting;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The altar's rune: the enchantment a Domain City altar names, or none (worn away, a Decaying City's). */
public class VoidAltarBlockEntity extends BlockEntity {
    private ResourceKey<Enchantment> rune;
    /** A point-of-interest altar (Spire, ruin, a Domain City room): it charges at full strength with no rune. */
    private boolean whole;

    public VoidAltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModEnchanting.VOID_ALTAR_ENTITY.get(), pos, state);
    }

    public void setRune(ResourceKey<Enchantment> rune) {
        this.rune = rune;
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public void setWhole(boolean whole) {
        this.whole = whole;
        setChanged();
    }

    public boolean whole() {
        return whole;
    }

    /**
     * Puts a spent altar (one that can Overcharge) at {@code pos} during structure placement. Any stale block entity
     * is dropped first (a proto chunk keeps one), so the new one is fresh.
     */
    public static void placeSpent(net.minecraft.world.level.ServerLevelAccessor level, BlockPos pos, boolean whole) {
        level.getChunk(pos).removeBlockEntity(pos);
        level.setBlock(pos, ModEnchanting.VOID_ALTAR.get().defaultBlockState().setValue(VoidAltarBlock.SPENT, true), Block.UPDATE_CLIENTS);
        if (whole && level.getBlockEntity(pos) instanceof VoidAltarBlockEntity a) a.setWhole(true);
    }

    /** The crystal's colour (RGB): the rune's enchantment, a worn rune's grey-violet, or a spent altar's dark. */
    public int crystalColour() {
        if (getBlockState().getValue(VoidAltarBlock.SPENT)) return io.github.rowena151.endoverhaul.enchant.AltarColours.SPENT;
        return io.github.rowena151.endoverhaul.enchant.AltarColours.colour(rune == null ? null : rune.location().toString());
    }

    // The rune goes to clients so the crystal can show its colour.
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        super.onDataPacket(net, pkt, registries);
        redraw();
    }

    private void redraw() {
        if (level != null && level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 0);
    }

    public Optional<ResourceKey<Enchantment>> rune() {
        return Optional.ofNullable(rune);
    }

    /** What an empty hand reads on the altar. */
    public Component rune(BlockState state) {
        if (state.getValue(VoidAltarBlock.SPENT)) return Component.translatable("message.endoverhaul.altar.spent");
        Holder<Enchantment> e = holder();
        if (e == null) return Component.translatable("message.endoverhaul.altar.worn");
        return Component.translatable("message.endoverhaul.altar.rune", Enchantment.getFullname(e, VoidEnchanting.ceiling(e)));
    }

    private Holder<Enchantment> holder() {
        if (rune == null || level == null) return null;
        return level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(rune).orElse(null);
    }

    /** A sneaking use on a spent altar: Overcharge (a Domain City's, its rune kept, at full strength). */
    public Component charge(ServerLevel level, Player player, ItemStack stack) {
        if (!getBlockState().getValue(VoidAltarBlock.SPENT)) return rune(getBlockState());
        return io.github.rowena151.endoverhaul.overcharge.Overcharge.chargeAt(level, player, stack, rune != null || whole, rune());
    }

    /** One use: the named enchantment, or a weighted pick of what the item can take; then the altar is spent. */
    public void use(ServerLevel level, Player player, ItemStack stack) {
        BlockState state = getBlockState();
        if (state.getValue(VoidAltarBlock.SPENT)) {
            // Spent: a plain use only reads it. Charging takes levels, so it wants a sneak (Overcharge.altarClick), or
            // the held click that just enchanted would go on to spend 30 levels.
            player.displayClientMessage(Component.translatable("message.endoverhaul.altar.spent"), true);
            return;
        }
        if (stack.getCount() > 1) { // one use enchants one item, never a whole stack
            player.displayClientMessage(Component.translatable("message.endoverhaul.altar.one"), true);
            return;
        }
        Holder<Enchantment> e = holder();
        if (e == null) {
            e = pick(level, stack, level.random);
            if (e == null) {
                player.displayClientMessage(Component.translatable("message.endoverhaul.altar.nothing"), true);
                return;
            }
        }
        VoidEnchanting.Result r = VoidEnchanting.apply(e, stack);
        player.displayClientMessage(Component.translatable(r.key(), Enchantment.getFullname(e, VoidEnchanting.ceiling(e))), true);
        if (r != VoidEnchanting.Result.APPLIED) return;
        level.setBlock(worldPosition, state.setValue(VoidAltarBlock.SPENT, true), Block.UPDATE_ALL);
        level.playSound(null, worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, 0.5F);
        level.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 0.8F, 1.2F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5,
                40, 0.3, 0.5, 0.3, 0.06);
    }

    /** A weighted pick (vanilla enchantment weights) among allowed enchantments the item can take now; null if none. */
    public static Holder<Enchantment> pick(ServerLevel level, ItemStack stack, RandomSource random) {
        List<Holder<Enchantment>> fits = new ArrayList<>();
        int total = 0;
        for (Holder<Enchantment> h : level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getTagOrEmpty(VoidEnchanting.ALLOWED))
            if (VoidEnchanting.check(h, stack) == VoidEnchanting.Result.APPLIED) {
                fits.add(h);
                total += Math.max(1, h.value().getWeight());
            }
        if (fits.isEmpty()) return null;
        int roll = random.nextInt(total);
        for (Holder<Enchantment> h : fits) {
            roll -= Math.max(1, h.value().getWeight());
            if (roll < 0) return h;
        }
        return fits.get(fits.size() - 1);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (rune != null) tag.putString("rune", rune.location().toString());
        if (whole) tag.putBoolean("whole", true);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ResourceLocation id = tag.contains("rune") ? ResourceLocation.tryParse(tag.getString("rune")) : null;
        rune = id == null ? null : ResourceKey.create(Registries.ENCHANTMENT, id);
        whole = tag.getBoolean("whole");
    }
}
