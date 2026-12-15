package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import javax.annotation.Nullable;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ItemBasedSteering;
import net.minecraft.world.entity.ItemSteerable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/**
 * The Void Drifter (bestiary sphere 2): the End's fish. It drifts on the void-tear ocean rather than swims, turning
 * slowly. The large kind carries a rider over the tears without the tears carrying them home (see
 * {@link io.github.rowena151.endoverhaul.fluid.VoidTearsBlock}), steered with Chorus Fruit on a Stick the way a Strider
 * is; the small kind is caught in a Bucket of Void Tears. Chorus Fruit breeds them. No drops. Ethereal: a wild one
 * is not saved with its chunk; one that was bred, bucketed, named, leashed or ridden is.
 */
public class VoidDrifter extends Animal implements ItemSteerable, Bucketable, software.bernie.geckolib.animatable.GeoEntity {
    private static final String MODEL = "void_drifter";
    private static final software.bernie.geckolib.animation.RawAnimation DRIFT = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "drift"),
            RIDDEN = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "ridden"),
            BOOST = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "boost"),
            TURN_LEFT = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "turn_left"),
            TURN_RIGHT = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "turn_right"),
            STRANDED = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "stranded"),
            LOVE = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "love"),
            DEATH = io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, "death");
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);
    /** Client: out of the tears (checked once a tick, not every frame). */
    private boolean stranded;
    /** Client: ticks of the love pose left (the heart particles' entity event starts it; love is server-only state). */
    private int loveTicks;
    private static final EntityDataAccessor<Boolean> DATA_LARGE = SynchedEntityData.defineId(VoidDrifter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_BOOST_TIME = SynchedEntityData.defineId(VoidDrifter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_STEERABLE = SynchedEntityData.defineId(VoidDrifter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FROM_BUCKET = SynchedEntityData.defineId(VoidDrifter.class, EntityDataSerializers.BOOLEAN);
    /** How far below the surface each kind floats: the large one rides high enough to keep a rider's feet dry. */
    private static final double LARGE_DRAFT = 0.35, SMALL_DRAFT = 1.2;

    private final ItemBasedSteering steering = new ItemBasedSteering(entityData, DATA_BOOST_TIME, DATA_STEERABLE);
    private float driftYaw;
    private int driftTurn, dryTicks;

    public VoidDrifter(EntityType<? extends VoidDrifter> type, Level level) {
        super(type, level);
        setNoGravity(true); // it floats; travel() applies its own fall when out of the tears
        driftYaw = getYRot();
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(EndOverhaulConfig.drifterSpeed());
        refreshDimensions(); // the type is sized large; a small one (the default) must shrink now, not on a data change
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "base", 6, state -> state.setAndContinue(basePose())));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.actions(this, MODEL, "hurt"));
    }

    /** Dead, stranded out of the tears, boosted, ridden, in love, turning, or drifting. */
    private software.bernie.geckolib.animation.RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        if (stranded) return STRANDED;
        if (isVehicle()) return steering.boostFactor() > 1.0F ? BOOST : RIDDEN;
        if (loveTicks > 0) return LOVE;
        float turn = net.minecraft.util.Mth.wrapDegrees(getYRot() - yRotO);
        if (turn > 1.5F) return TURN_RIGHT;
        if (turn < -1.5F) return TURN_LEFT;
        return DRIFT;
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == net.minecraft.world.entity.EntityEvent.IN_LOVE_HEARTS) loveTicks = 60;
        super.handleEntityEvent(id);
    }

    @Override
    public void tick() {
        super.tick();
        if (loveTicks > 0) loveTicks--;
        if (level().isClientSide) stranded = Double.isNaN(tearsSurface());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !level().isClientSide) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "hurt");
        return hit;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 12.0).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_LARGE, false);
        b.define(DATA_BOOST_TIME, 0);
        b.define(DATA_STEERABLE, true); // no saddle: a large Drifter can always be steered
        b.define(DATA_FROM_BUCKET, false);
    }

    /** A mount the tears let a rider keep: a grown large Drifter. */
    public static boolean carries(net.minecraft.world.entity.Entity e) {
        return e instanceof VoidDrifter d && d.isLarge() && !d.isBaby();
    }

    public boolean isLarge() {
        return entityData.get(DATA_LARGE);
    }

    public void setLarge(boolean large) {
        entityData.set(DATA_LARGE, large);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (DATA_LARGE.equals(key)) refreshDimensions();
        if (DATA_BOOST_TIME.equals(key) && level().isClientSide) steering.onSynced();
        super.onSyncedDataUpdated(key);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions d = super.getDefaultDimensions(pose);
        return isLarge() ? d : d.scale(0.35F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Large", isLarge());
        tag.putBoolean("FromBucket", fromBucket());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setLarge(tag.getBoolean("Large"));
        setFromBucket(tag.getBoolean("FromBucket"));
        refreshDimensions();
        // Speed is config: a kept Drifter takes the current value rather than the one saved with it.
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(EndOverhaulConfig.drifterSpeed());
    }

    // ---- ethereal: only a Drifter someone made theirs is kept ----

    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && (isPersistenceRequired() || requiresCustomPersistence() || hasCustomName() || isLeashed());
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || fromBucket();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !fromBucket() && !hasCustomName() && !isLeashed();
    }

    // ---- the tears ----

    /** Height of the void-tear surface in this column, searched from just above to a few blocks below; NaN if none. */
    public double tearsSurface() {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int top = Mth.floor(getY() + 2), bottom = Mth.floor(getY()) - 3;
        for (int y = top; y >= bottom; y--) {
            p.set(getBlockX(), y, getBlockZ());
            FluidState f = level().getFluidState(p);
            if (isTears(f)) return y + f.getHeight(level(), p);
        }
        return Double.NaN;
    }

    public static boolean isTears(FluidState f) {
        return !f.isEmpty() && f.getFluidType() == ModFluids.VOID_TEARS_TYPE.get();
    }

    private boolean tearsAt(double x, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(getY() + 1); y >= Mth.floor(getY()) - 3; y--)
            if (isTears(level().getFluidState(p.set(Mth.floor(x), y, Mth.floor(z))))) return true;
        return false;
    }

    @Override
    public void travel(Vec3 input) {
        if (!isControlledByLocalInstance()) {
            calculateEntityAnimation(false);
            return;
        }
        boolean ridden = getControllingPassenger() instanceof Player;
        double surface = tearsSurface();
        Vec3 v = getDeltaMovement();
        if (!Double.isNaN(surface)) {
            dryTicks = 0;
            resetFallDistance();
            // Steered: the rider's speed; drifting: a slow push forward. Friction 0.9 makes the top speed ten times this.
            float push = ridden ? getSpeed() * 0.25F : isNoAi() ? 0.0F : (float) (getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.0375);
            moveRelative(push, ridden ? input : new Vec3(0, 0, 1));
            v = getDeltaMovement();
            double target = surface - (isLarge() ? LARGE_DRAFT : SMALL_DRAFT);
            setDeltaMovement(v.x, Mth.clamp((target - getY()) * 0.1, -0.1, 0.1), v.z);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().multiply(0.9, 1.0, 0.9));
        } else {
            // Out of the tears: it falls and slides like a stranded fish.
            setDeltaMovement(v.x * 0.8, v.y - 0.08, v.z * 0.8);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().multiply(1.0, 0.98, 1.0));
        }
        calculateEntityAnimation(false);
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        if (Double.isNaN(tearsSurface())) {
            if (++dryTicks > 300 && tickCount % 20 == 0) hurt(damageSources().dryOut(), 1.0F);
        } else dryTicks = 0;
        if (getControllingPassenger() instanceof Player) return;
        // Find a partner in love, or drift: a new heading now and then, and away from shores and walls.
        if (isInLove()) {
            VoidDrifter mate = null;
            for (VoidDrifter d : sl.getEntitiesOfClass(VoidDrifter.class, getBoundingBox().inflate(8.0), d -> d != this && canMate(d)))
                if (mate == null || d.distanceToSqr(this) < mate.distanceToSqr(this)) mate = d;
            if (mate != null) {
                driftYaw = (float) (Mth.atan2(mate.getZ() - getZ(), mate.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
                if (distanceToSqr(mate) < 9.0) spawnChildFromBreeding(sl, mate);
            }
        } else if (--driftTurn <= 0) {
            driftTurn = 60 + random.nextInt(140);
            driftYaw = getYRot() + (random.nextFloat() - 0.5F) * 180.0F;
        }
        float rad = getYRot() * Mth.DEG_TO_RAD;
        double ahead = getBbWidth() + 1.0;
        if (horizontalCollision || !tearsAt(getX() - Mth.sin(rad) * ahead, getZ() + Mth.cos(rad) * ahead)) {
            driftYaw = getYRot() + 180.0F + (random.nextFloat() - 0.5F) * 60.0F;
            driftTurn = 80;
        }
        float yaw = Mth.approachDegrees(getYRot(), driftYaw, 3.0F);
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    // ---- riding and steering (Strider logic) ----

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isLarge() && held.is(ModDrifters.VOID_TEARS_BUCKET.get()) && isAlive()) {
            playSound(getPickupSound(), 1.0F, 1.0F);
            ItemStack bucket = new ItemStack(ModDrifters.VOID_DRIFTER_BUCKET.get());
            saveToBucketTag(bucket);
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, bucket, false));
            if (player instanceof ServerPlayer sp) CriteriaTriggers.FILLED_BUCKET.trigger(sp, bucket);
            discard();
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isFood(held)) {
            InteractionResult r = super.mobInteract(player, hand);
            if (r.consumesAction()) {
                setPersistenceRequired(); // fed by someone: theirs now
                return r;
            }
        }
        if (isLarge() && !isBaby() && !isVehicle() && !player.isSecondaryUseActive()) {
            if (!level().isClientSide) {
                setPersistenceRequired();
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        if (getFirstPassenger() instanceof Player p && (p.getMainHandItem().is(ModDrifters.CHORUS_FRUIT_ON_A_STICK.get())
                || p.getOffhandItem().is(ModDrifters.CHORUS_FRUIT_ON_A_STICK.get()))) return p;
        return super.getControllingPassenger();
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        setRot(player.getYRot(), player.getXRot() * 0.5F);
        yRotO = yBodyRot = yHeadRot = getYRot();
        driftYaw = getYRot();
        steering.tickBoost();
        super.tickRidden(player, input);
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        return new Vec3(0.0, 0.0, 1.0);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) (getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.55 * steering.boostFactor());
    }

    @Override
    public boolean boost() {
        return steering.boost(getRandom());
    }

    // ---- breeding ----

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.CHORUS_FRUIT);
    }

    @Override
    public boolean canMate(Animal other) {
        return other instanceof VoidDrifter d && d.isLarge() == isLarge() && super.canMate(other);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        VoidDrifter child = ModDrifters.VOID_DRIFTER.get().create(level);
        if (child != null) {
            child.setLarge(isLarge());
            child.setPersistenceRequired();
        }
        return child;
    }

    // ---- the bucket ----

    @Override
    public boolean fromBucket() {
        return entityData.get(DATA_FROM_BUCKET);
    }

    @Override
    public void setFromBucket(boolean fromBucket) {
        entityData.set(DATA_FROM_BUCKET, fromBucket);
    }

    @Override
    public void saveToBucketTag(ItemStack stack) {
        Bucketable.saveDefaultDataToBucketTag(this, stack);
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.BUCKET_ENTITY_DATA, stack, t -> t.putInt("Age", getAge()));
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        if (tag.contains("Age")) setAge(tag.getInt("Age"));
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(ModDrifters.VOID_DRIFTER_BUCKET.get());
    }

    @Override
    public SoundEvent getPickupSound() {
        return SoundEvents.BUCKET_FILL_FISH;
    }

    // ---- presence: quiet, low, wrong ----

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SALMON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SALMON_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return (isLarge() ? 0.45F : 0.7F) + (random.nextFloat() - 0.5F) * 0.1F;
    }

    /** It lives in the tears, in the End's dark: no light or ground rule, and fluid is no obstruction (as for fish). */
    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
        return true;
    }

    @Override
    public boolean checkSpawnObstruction(net.minecraft.world.level.LevelReader level) {
        return level.isUnobstructed(this);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Ticks it lies dying: long enough for its death animation (2.2 s), not vanilla's one second. */
    private static final int DEATH_TICKS = 44;

    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }
}
