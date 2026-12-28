package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.anim.SafeGeoEntity;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Something that fell off one of the city's creatures. It drops, lies where it landed for a while and crumbles. Only to
 * look at: nothing to pick up, stand on or hit, and never saved.
 */
public abstract class FallenPart extends Entity implements SafeGeoEntity {
    private static final EntityDataAccessor<Integer> PART = SynchedEntityData.defineId(FallenPart.class, EntityDataSerializers.INT);
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    /** Ticks it has lain where it landed. */
    private int lain;

    protected FallenPart(EntityType<? extends FallenPart> type, Level level) {
        super(type, level);
    }

    /** Sets it off from {@code height} up {@code from}, {@code to} its side of it, turned {@code yaw}, thrown {@code push}. */
    protected void fall(ServerLevel level, Entity from, int part, double height, Vec3 to, float yaw, Vec3 push) {
        entityData.set(PART, part);
        moveTo(from.getX() + to.x, from.getY() + height, from.getZ() + to.z, yaw, 0);
        // one in a wall or a ceiling starts from the middle of whoever wore it
        if (!level.noBlockCollision(this, getBoundingBox())) setPos(from.getX(), from.getY() + height, from.getZ());
        if (!level.noBlockCollision(this, getBoundingBox())) setPos(from.getX(), from.getY() + from.getBbHeight() / 2, from.getZ());
        setDeltaMovement(push);
        level.addFreshEntity(this);
    }

    /** Which part it is, as its own class counts them. */
    public int which() {
        return entityData.get(PART);
    }

    /** Server and client, the tick it comes to lie: its sound. */
    protected abstract void landed();

    /** Ticks after which it crumbles. */
    protected abstract int lies();

    /** What it crumbles to. */
    protected abstract Block dust();

    /** How far it has settled since it landed, 0 to 1. */
    public float settled(float partial) {
        return lain == 0 ? 0 : Math.min(1, (lain + partial) / 7);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(PART, 0);
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(getDeltaMovement().add(0, -0.05, 0));
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().multiply(onGround() ? 0.5 : 0.98, 0.98, onGround() ? 0.5 : 0.98));
        if (onGround() && lain++ == 0 && !level().isClientSide) landed();
        if (!(level() instanceof ServerLevel sl) || tickCount < lies() && getY() > sl.getMinBuildHeight() - 32) return;
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, dust().defaultBlockState()), getX(), getY() + 0.15, getZ(), 12, 0.2, 0.1, 0.2, 0.02);
        discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
