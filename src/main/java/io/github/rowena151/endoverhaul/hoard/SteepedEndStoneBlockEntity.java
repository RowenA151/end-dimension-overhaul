package io.github.rowena151.endoverhaul.hoard;

import io.github.rowena151.endoverhaul.registry.ModHoard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The XP points poured into a Steeped End Stone so far. */
public class SteepedEndStoneBlockEntity extends BlockEntity {
    private int points;

    public SteepedEndStoneBlockEntity(BlockPos pos, BlockState state) {
        super(ModHoard.STEEPED_END_STONE_BE.get(), pos, state);
    }

    public int points() {
        return points;
    }

    public void setPoints(int points) {
        this.points = Math.max(0, points);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("points", points);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        points = tag.getInt("points");
    }
}
