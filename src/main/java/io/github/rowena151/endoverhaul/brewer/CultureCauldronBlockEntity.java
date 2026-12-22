package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.registry.ModBrewer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Which culture stands in a cauldron or a Breathbloom; synced, for its colour. */
public class CultureCauldronBlockEntity extends BlockEntity {
    private ItemStack culture = ItemStack.EMPTY;

    public CultureCauldronBlockEntity(BlockPos pos, BlockState state) {
        super(ModBrewer.CULTURE_CAULDRON_BE.get(), pos, state);
    }

    public ItemStack culture() {
        return culture;
    }

    public void setCulture(ItemStack culture) {
        this.culture = culture.copyWithCount(1);
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!culture.isEmpty()) tag.put("culture", culture.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        culture = ItemStack.parseOptional(registries, tag.getCompound("culture"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** The liquid's tint is baked into the chunk's mesh: draw it again once the culture is known. */
    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        super.onDataPacket(net, pkt, registries);
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
    }
}
