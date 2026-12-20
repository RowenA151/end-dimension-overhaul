package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.registry.ModRift;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Which pair and side a placed Rift Gate half is. Pre-placed lattice halves also carry their satellite reference. */
public class RiftGateBlockEntity extends BlockEntity {
    @Nullable private UUID pair;
    private int side;
    @Nullable private String lattice;
    /** A satellite's extra gate ({@code RiftExtras}): its ref, else null. */
    @Nullable private String extra;

    public RiftGateBlockEntity(BlockPos pos, BlockState state) {
        super(ModRift.RIFT_GATE_BE.get(), pos, state);
    }

    public void set(UUID pair, int side, @Nullable String lattice) {
        this.pair = pair;
        this.side = side;
        this.lattice = lattice;
        this.extra = null;
        setChanged();
    }

    /** Marks this half as one of a satellite's extra gates (world generation). */
    public void setExtra(@Nullable String extra) {
        this.extra = extra;
        setChanged();
    }

    @Nullable
    public String extra() {
        return extra;
    }

    @Nullable
    public UUID pair() {
        return pair;
    }

    public int side() {
        return side;
    }

    @Nullable
    public String lattice() {
        return lattice;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (pair != null) tag.putUUID("pair", pair);
        tag.putInt("side", side);
        if (lattice != null) tag.putString("lattice", lattice);
        if (extra != null) tag.putString("extra", extra);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        pair = tag.hasUUID("pair") ? tag.getUUID("pair") : null;
        side = tag.getInt("side");
        lattice = tag.contains("lattice") ? tag.getString("lattice") : null;
        extra = tag.contains("extra") ? tag.getString("extra") : null;
    }
}
