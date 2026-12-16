package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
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
 * One of a Breath Grazer's three orbs as its own hitbox (like the Ender Dragon's parts): it follows the orb on its
 * tether, and a hit on it pops that orb. Only a whole orb can be hit; a stump lets the swing through to the body.
 */
public class GrazerOrbPart extends PartEntity<BreathGrazer> {
    public final int orb;

    public GrazerOrbPart(BreathGrazer parent, int orb) {
        super(parent);
        this.orb = orb;
        refreshDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float s = (float) EndOverhaulConfig.grazerOrbHitbox() * (getParent() == null ? 1.0F : getParent().getScale());
        return EntityDimensions.scalable(s, s);
    }

    @Override
    public boolean isPickable() {
        BreathGrazer g = getParent();
        return g.isAlive() && !g.isBaby() && g.orbStage(orb) >= GrazerOrbs.FULL;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !isInvulnerableTo(source) && getParent().hurtOrb(orb, source, amount);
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
}
