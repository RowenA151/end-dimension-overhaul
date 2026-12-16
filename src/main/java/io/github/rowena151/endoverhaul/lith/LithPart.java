package io.github.rowena151.endoverhaul.lith;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * One block-wide column of a Lith's body (like the Ender Dragon's parts). Its centre is a fixed local offset on the
 * Lith's back, turned with the Lith's yaw each tick, so the set of them follows the model however the Lith faces.
 * They are what you stand on, bump into and hit; the Lith's own box is only for culling and lane checks.
 */
public class LithPart extends PartEntity<Lith> {
    /** Local offset of this column's centre at full size (x across, z along the Lith's facing). */
    public final double localX, localZ;

    public LithPart(Lith parent, double localX, double localZ) {
        super(parent);
        this.localX = localX;
        this.localZ = localZ;
        refreshDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float g = getParent() == null ? 1.0F : getParent().growth();
        return EntityDimensions.scalable(Lith.PART_SIZE * g, getParent() == null ? 2.0F : getParent().getType().getHeight() * g);
    }

    @Override
    public boolean isPickable() {
        return getParent().isAlive();
    }

    /** Solid to stand on and bump into, except in the server's check of a player's own move (LithCarry). */
    @Override
    public boolean canBeCollidedWith() {
        return getParent().isAlive() && !LithCarry.ignoringParts();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !isInvulnerableTo(source) && getParent().hurt(source, amount);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        return getParent().interact(player, hand);
    }

    @Override
    public boolean is(Entity entity) {
        return this == entity || getParent() == entity;
    }

    @Nullable
    @Override
    public ItemStack getPickResult() {
        return getParent().getPickResult();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }
}
