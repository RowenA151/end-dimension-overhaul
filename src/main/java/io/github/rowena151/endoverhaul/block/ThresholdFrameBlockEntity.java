package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.registry.ModBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Which of End Remastered's eyes a frame block holds ({@link ThresholdFrameBlock#OTHER_EYE}); nothing for an Eye of Ender. */
public class ThresholdFrameBlockEntity extends BlockEntity {
    @Nullable
    private ResourceLocation eye;

    public ThresholdFrameBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.THRESHOLD_FRAME_BE.get(), pos, state);
    }

    @Nullable
    public ResourceLocation eye() {
        return eye;
    }

    public void setEye(Item item) {
        eye = BuiltInRegistries.ITEM.getKey(item);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (eye != null) tag.putString("eye", eye.toString());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        eye = tag.contains("eye") ? ResourceLocation.tryParse(tag.getString("eye")) : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
