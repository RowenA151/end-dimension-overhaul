package io.github.rowena151.endoverhaul.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.NotNull;

/** A link of the True Wyrm's body, or one of its stars: only there to be hit. What stands on its back is {@link WyrmBack}'s. */
public class WyrmPart extends PartEntity<TrueWyrm> {
    /** The link it is or sits on, and which star it is, or -1. */
    public final int link, star;
    private final EntityDimensions size;

    WyrmPart(TrueWyrm wyrm, int link, int star, double wide, double tall) {
        super(wyrm);
        this.link = link;
        this.star = star;
        size = EntityDimensions.scalable((float) wide, (float) tall);
        refreshDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder b) {}

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {}

    @Override
    public @NotNull EntityDimensions getDimensions(@NotNull Pose pose) {
        return size == null ? EntityDimensions.scalable(1, 1) : size;
    }

    @Override
    public boolean isPickable() {
        return getParent().isAlive() && (star < 0 || getParent().burns(star));
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        return !isInvulnerableTo(source) && getParent().hurt(this, source, amount);
    }

    @Override
    public @NotNull InteractionResult interact(@NotNull Player player, @NotNull InteractionHand hand) {
        return getParent().interact(player, hand);
    }

    @Override
    public boolean is(@NotNull Entity entity) {
        return this == entity || getParent() == entity;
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
