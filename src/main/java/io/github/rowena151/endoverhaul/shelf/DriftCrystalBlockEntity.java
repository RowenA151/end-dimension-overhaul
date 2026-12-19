package io.github.rowena151.endoverhaul.shelf;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lift.LiftMath;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Drift Crystal's XP store, fed like a Lift Pad's (crouch-use with an empty hand). A placed crystal outside a placed
 * Dragon Heart's powered set holds its field while it has XP, using up a point every {@code shelf.placedDrainTicks} the
 * field is on; a redstone signal stills it and stops the drain. Whether it has XP is the block state's
 * {@link DriftCrystalBlock#FUELED}, which {@link DriftFields} reads (block states only, like the rest of its answer).
 * A player-placed End Crystal within {@code shelf.endCrystalRange} powers it for free while it stands (docs/20), as a
 * Heart does. Grown crystals carry one too but never tick.
 */
public class DriftCrystalBlockEntity extends BlockEntity {
    private int storedXp;
    private long fieldTicks;
    private int heartIn;
    private boolean heart;
    /** Whether a player-placed End Crystal stands within {@code shelf.endCrystalRange} (as last checked): its field is free then. */
    private boolean endCrystal;

    public DriftCrystalBlockEntity(BlockPos pos, BlockState state) {
        super(ModShelf.DRIFT_CRYSTAL_BE.get(), pos, state);
    }

    public int storedXp() {
        return storedXp;
    }

    /** Whether a placed Dragon Heart powers it (as last checked, at most a second ago): then its field is free. */
    public boolean heartPowered() {
        return heart;
    }

    /** Whether a player-placed End Crystal powers it (as last checked, at most a second ago): then its field is free. */
    public boolean endCrystalPowered() {
        return endCrystal;
    }

    /** Adds XP points (capped); returns how many were taken. */
    public int store(int points) {
        int took = Math.max(0, Math.min(points, EndOverhaulConfig.driftMaxStoredXp() - storedXp));
        storedXp += took;
        setChanged();
        sync();
        return took;
    }

    public void setStoredXp(int xp) {
        storedXp = Math.max(0, xp);
        setChanged();
        sync();
    }

    /** Forces the next tick to re-read the Heart (tests, a Heart set down or lifted). */
    public void recheckHeart() {
        heartIn = 0;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, DriftCrystalBlockEntity be) {
        if (!(level instanceof ServerLevel sl) || state.getValue(DriftCrystalBlock.NATURAL)) return;
        if (--be.heartIn <= 0) {
            be.heart = DriftFields.heartPowered(sl, pos);
            be.endCrystal = DriftFields.endCrystalPowered(sl, pos);
            be.heartIn = 20;
        }
        // Only a field the XP holds uses it: not one a Heart or an End Crystal pays for, nor one redstone stills.
        if (!state.getValue(DriftCrystalBlock.POWERED) && !be.heart && !be.endCrystal && be.storedXp > 0) {
            be.fieldTicks++;
            if (LiftMath.drains(be.fieldTicks, EndOverhaulConfig.driftDrainTicks())) {
                be.storedXp--;
                be.setChanged();
            }
        }
        be.sync();
    }

    /**
     * Brings the block state's FUELED and the fed-crystal index in line with the store: a crystal with XP, or one a
     * player-placed End Crystal powers (docs/20), counts as fed, so {@link DriftFields} needs no entity lookup.
     */
    private void sync() {
        if (!(level instanceof ServerLevel sl) || isRemoved()) return;
        BlockState state = sl.getBlockState(worldPosition);
        if (!(state.getBlock() instanceof DriftCrystalBlock) || state.getValue(DriftCrystalBlock.NATURAL)) return;
        boolean fed = storedXp > 0 || endCrystal;
        DriftFields.noteFed(sl, worldPosition, fed);
        if (state.getValue(DriftCrystalBlock.FUELED) != fed) sl.setBlock(worldPosition, state.setValue(DriftCrystalBlock.FUELED, fed), 3);
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel sl) DriftFields.noteFed(sl, worldPosition, false);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        if (level instanceof ServerLevel sl) DriftFields.noteFed(sl, worldPosition, false);
        super.onChunkUnloaded();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("StoredXp", storedXp);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        storedXp = tag.getInt("StoredXp");
    }
}
