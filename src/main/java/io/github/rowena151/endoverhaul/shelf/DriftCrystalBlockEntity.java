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
 * Heart does. It pays {@code shelfHome.budXp} from the store for each stage a Shelf Crystal Bud in its field grows, and a
 * Hoard Crystal touching it feeds the store {@code shelfHome.batteryXp} every {@code shelfHome.batteryTicks}; that XP
 * is used first and never spills. Grown crystals carry one too but never tick.
 */
public class DriftCrystalBlockEntity extends BlockEntity {
    private int storedXp;
    private long fieldTicks;
    private int heartIn;
    private boolean heart;
    /** Whether a player-placed End Crystal stands within {@code shelf.endCrystalRange} (as last checked): its field is free then. */
    private boolean endCrystal;
    /** Of the stored XP, the points a Hoard Crystal fed in: used first, and never spilled when the crystal is broken. */
    private int hoardXp;
    private int batteryIn;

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
        hoardXp = Math.min(hoardXp, storedXp);
        setChanged();
        sync();
    }

    /** XP a Hoard Crystal fed in (part of {@link #storedXp()}); breaking the crystal spills only the rest. */
    public int hoardXp() {
        return hoardXp;
    }

    /** What breaking the crystal spills as orbs: the XP players fed it, not what a Hoard Crystal did. */
    public int spillableXp() {
        return Math.max(0, storedXp - hoardXp);
    }

    /** Takes up to {@code points} from the store (Hoard-fed XP first); returns how many were taken. */
    public int spend(int points) {
        int took = Math.max(0, Math.min(points, storedXp));
        if (took == 0) return 0;
        storedXp -= took;
        hoardXp = Math.max(0, hoardXp - took);
        setChanged();
        sync();
        return took;
    }

    /** Forces the next tick to draw from a touching Hoard Crystal (tests). */
    public void recheckBattery() {
        batteryIn = 0;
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
                be.hoardXp = Math.max(0, be.hoardXp - 1);
                be.setChanged();
            }
        }
        // A touching Hoard Crystal tops the store up when it runs low (a slow battery).
        if (--be.batteryIn <= 0) {
            be.batteryIn = io.github.rowena151.endoverhaul.config.ShelfHomeConfig.batteryTicks();
            int got = io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock.feed(sl, pos, be.storedXp, EndOverhaulConfig.driftMaxStoredXp());
            if (got > 0) {
                be.storedXp += got;
                be.hoardXp += got;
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
        BlockState now = state.setValue(DriftCrystalBlock.FUELED, fed).setValue(DriftCrystalBlock.HEART, heart);
        if (now != state) sl.setBlock(worldPosition, now, 3);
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
        tag.putInt("HoardXp", hoardXp);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        storedXp = tag.getInt("StoredXp");
        hoardXp = Math.min(storedXp, tag.getInt("HoardXp"));
    }
}
