package io.github.rowena151.endoverhaul.waterkin;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.FishCompany;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.combat.FightBack;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.WaterKinConfig;
import io.github.rowena151.endoverhaul.family.Family;
import io.github.rowena151.endoverhaul.family.Member;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The water kin (docs/21, Rowen 2026-12-22: "a species that evolved for two different environements"): the sisters of the
 * sky's Skyray, Moonfish, Puffwisp and Skylance that live in the Hanging Waters. This holds what they all share: they
 * steer themselves a tick at a time, look ahead and never swim out of the water into the void, bolt when one of them is
 * hurt, and flop like any fish on dry land. What each does with its day is {@link #drive}.
 */
public abstract class WaterKin extends WaterAnimal implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, io.github.rowena151.endoverhaul.entity.InSight.Kept, FishCompany.Shoaler, Bucketable, WindUp, Member {
    /** Ways tried in turn when what lies ahead is no water: straight on, then turned and tilted, last of all back. */
    private static final double[][] TURNS = {{0, 0}, {0.7, 0}, {-0.7, 0}, {0, 0.8}, {0, -0.8}, {1.5, 0.2}, {-1.5, 0.2}, {1.5, -0.6}, {-1.5, -0.6}, {Math.PI, 0}, {0, 1.5}, {0, -1.5}};

    /** Ticks from one coast of a kin's to the next: long enough that its longest idle fits in the part it coasts. */
    static final int COAST = 220;

    final String model;
    private final FishCompany company = new FishCompany(this);
    /** Where it is swimming to, and the tick it gives that up. */
    @Nullable
    protected Vec3 goal;
    private int goalUntil;
    @Nullable
    private Vec3 threat;
    private int scaredUntil;
    /** Which side it turned to last, so it follows a wall round instead of dithering before it. */
    private int side = 1;
    /** The velocity it is taking up. Kept here because the game rounds a slow mob's velocity off to nothing every tick. */
    private Vec3 course = Vec3.ZERO;
    /** Where the way ahead of it was last clear. */
    @Nullable
    private Vec3 haven;
    /** The wild ones in the world, and how many looks in a row each had nobody near (see {@link #sweep}). */
    private static final java.util.Set<WaterKin> ALL = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private static final int STRANDED = 10;
    private int stranded;

    protected WaterKin(EntityType<? extends WaterKin> type, Level level, String model) {
        super(type, level);
        this.model = model;
        // it points its own nose: the usual look control would level it off again every tick
        lookControl = new net.minecraft.world.entity.ai.control.LookControl(this) {
            @Override
            protected boolean resetXRotOnTick() {
                return false;
            }
        };
    }

    public static AttributeSupplier.Builder createAttributes(double health) {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    // ---- young ones ----

    private static final EntityDataAccessor<Boolean> BABY = SynchedEntityData.defineId(WaterKin.class, EntityDataSerializers.BOOLEAN);
    /** What two of a kind are fed to have a young one: skyfish and water kin alike. */
    public static final TagKey<Item> BREEDS_ON = TagKey.create(Registries.ITEM, EndOverhaul.id("fish_breeding_food"));
    private final Family family = new Family(this, BABY, BREEDS_ON);

    @Override
    public Family family() {
        return family;
    }

    @Override
    public boolean isBaby() {
        return entityData.get(BABY);
    }

    @Override
    public void setBaby(boolean young) {
        family.setBaby(young);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (BABY.equals(key)) refreshDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(BABY, false);
    }

    @Override
    public boolean courts() {
        return !scared() && !windingUp() && isInWater();
    }

    @Override
    public String unwilling() {
        return isInWater() ? "busy" : "dry";
    }

    /** As large as its parents are, between them. */
    @Override
    public void born(net.minecraft.world.entity.Mob one, net.minecraft.world.entity.Mob other) {
        var size = getAttribute(Attributes.SCALE);
        if (size != null) size.setBaseValue((one.getScale() + other.getScale()) / 2);
    }

    // ---- steering ----

    /** The velocity it wants this tick, blocks a tick. Called on the server while it is in water. */
    protected abstract Vec3 drive(ServerLevel level);

    /** Whether it means to touch what bounds the water just now (to lie down on a reef), so it isn't turned aside. */
    protected boolean touching() {
        return false;
    }

    /** How quickly it takes up a new course, 0 to 1. */
    protected double grip() {
        return scared() ? 0.35 : 0.14;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        if (!isInWater()) {
            stranded();
            return;
        }
        family.tick();
        Vec3 want = drive(sl), pulled = courts() ? family.pull(WaterKinConfig.tideraySpeed() * 1.5) : null;
        company.tick(sl);
        boolean called = pulled == null && tickCount < calledUntil && calm() && !windingUp();
        if (called) want = toward(calledTo, calledFast);
        if (pulled != null) want = pulled; // to its mate, to food in a hand, or after a grown one
        if (pulled != null || !touching() && !(called && calledClose && wet(calledTo.add(0, getBbHeight() / 2, 0)))) want = keepIn(want);
        Vec3 now = getDeltaMovement();
        if (now.distanceToSqr(course) > 0.0004) course = now; // knocked, thrown or stopped by a wall
        course = course.lerp(want, grip());
        setDeltaMovement(course);
        if (called) turnTo(regards);
        else face(course);
    }

    private static final double CALLED_SPEED = 0.09;
    private int calledUntil;
    private boolean calledClose;
    private double calledFast = CALLED_SPEED;
    private Vec3 calledTo = Vec3.ZERO, regards = Vec3.ZERO;

    /** For {@code ticks} it goes to {@code at}, or keeps there, with its nose to {@code look} (alive/antic). */
    public void call(Vec3 at, Vec3 look, int ticks) {
        call(at, look, ticks, CALLED_SPEED);
    }

    /** The same, at {@code fast} blocks a tick. */
    public void call(Vec3 at, Vec3 look, int ticks, double fast) {
        calledClose = false;
        calledFast = fast;
        calledTo = at;
        regards = look;
        calledUntil = tickCount + ticks;
    }

    /** The same, and it means to touch what is there. */
    public void callClose(Vec3 at, Vec3 look, int ticks, double fast) {
        call(at, look, ticks, fast);
        calledClose = true;
    }

    /** On dry land: it flops, as vanilla's fish do, but back toward water if there is any near. */
    protected void stranded() {
        haven = null; // whatever water it gets back to is another
        if (!onGround()) return;
        int far = WaterKinConfig.flopReach();
        Vec3 home = far <= 0 ? null : BlockPos.findClosestMatch(blockPosition(), far, 4, p -> wet(level(), p)).map(p -> p.getCenter().subtract(position()).multiply(1, 0, 1)).orElse(null);
        Vec3 way = home == null || home.lengthSqr() < 0.01 ? new Vec3(random.nextFloat() * 2 - 1, 0, random.nextFloat() * 2 - 1).scale(0.05) : home.normalize().scale(WaterKinConfig.flopSpeed());
        setDeltaMovement(getDeltaMovement().add(way.x, 0.4, way.z));
        setOnGround(false);
        hasImpulse = true;
    }

    /** How far off it sees what it would run into, going {@code fast} blocks a tick. */
    protected double looksAhead(double fast) {
        return 0.7 + getBbWidth() / 2 + fast * 7;
    }

    /** {@code want}, turned aside where it would leave the water or run into rock. */
    private Vec3 keepIn(Vec3 want) {
        double fast = want.length();
        if (fast < 0.004) return want;
        double look = looksAhead(fast);
        Vec3 mid = position().add(0, getBbHeight() / 2, 0), dir = want.scale(1 / fast);
        for (double[] t : TURNS) {
            Vec3 d = turned(dir, t[0] * side, t[1]);
            // straight on it need look no further than where it stops: a stand of tendrils may be close to the rock
            double far = d == dir && goal != null && !scared() ? Math.min(look, Math.max(0.3, goal.distanceTo(position()))) : look;
            if (!clear(mid, d, far)) continue;
            if (t[0] < 0) side = -side;
            if (d != dir) goalUntil -= 4; // a goal behind a wall is soon given up
            else haven = position();
            return d.scale(fast);
        }
        // hemmed in, at the water's very edge as a rule: back to where it last swam freely, or it would sink out of a lake that has no floor
        return haven == null || haven.distanceToSqr(position()) < 0.09 ? want.scale(0.1) : toward(haven, Math.max(fast, 0.04));
    }

    /** A pull faster than this (a fishing rod's, blocks a tick) takes it out of the water all the same. */
    private static final double PULLED = 0.6;

    /** It turns in a curve, and near the water's edge that curve may lead out through it, into the void under a lake: there it stops short. */
    private void heldIn() {
        Vec3 v = getDeltaMovement(), mid = position().add(0, getBbHeight() / 2, 0);
        if (v.lengthSqr() < 1.0E-6 || v.lengthSqr() > PULLED * PULLED || !wet(mid) || !dry(mid.add(v))) return;
        for (Vec3 along : new Vec3[] {new Vec3(v.x, 0, v.z), new Vec3(v.x, v.y, 0), new Vec3(0, v.y, v.z), new Vec3(0, v.y, 0), new Vec3(v.x, 0, 0), new Vec3(0, 0, v.z)})
            if (!dry(mid.add(along))) {
                setDeltaMovement(along);
                return;
            }
        setDeltaMovement(Vec3.ZERO);
    }

    /** Open air: neither water nor anything it would bump into. */
    private boolean dry(Vec3 p) {
        BlockPos at = BlockPos.containing(p);
        return !level().getFluidState(at).is(FluidTags.WATER) && level().getBlockState(at).getCollisionShape(level(), at).isEmpty();
    }

    private static Vec3 turned(Vec3 dir, double yaw, double tilt) {
        if (yaw == 0 && tilt == 0) return dir;
        Vec3 d = yaw == 0 ? dir : dir.yRot((float) yaw);
        return tilt == 0 ? d : new Vec3(d.x * Math.max(0.05, Math.cos(tilt)), d.y + Math.sin(tilt), d.z * Math.max(0.05, Math.cos(tilt))).normalize();
    }

    private boolean clear(Vec3 from, Vec3 dir, double far) {
        for (double d = 0.8; d < far; d += 0.8) if (!wet(from.add(dir.scale(d)))) return false;
        return wet(from.add(dir.scale(far)));
    }

    /** Whether the block at {@code p} is water it can swim through (plants are no wall). */
    protected boolean wet(Vec3 p) {
        return wet(level(), BlockPos.containing(p));
    }

    static boolean wet(Level level, BlockPos p) {
        return level.isLoaded(p) && level.getFluidState(p).is(FluidTags.WATER) && level.getBlockState(p).getCollisionShape(level, p).isEmpty();
    }

    /** Toward {@code at}, at {@code speed}, easing off over the last blocks. */
    protected Vec3 toward(Vec3 at, double speed) {
        Vec3 to = at.subtract(position());
        double far = to.length();
        return far < 0.05 ? Vec3.ZERO : to.scale(speed * Math.min(1, far / 1.5) / far);
    }

    /** Sets a course for {@code at} that it keeps for at most {@code ticks}. */
    protected void setGoal(Vec3 at, int ticks) {
        goal = at;
        goalUntil = tickCount + ticks;
    }

    protected boolean arrived(double within) {
        return goal == null || tickCount > goalUntil || goal.distanceToSqr(position()) < within * within;
    }

    /** Whether to look for a new place to go this tick: at once after a trip, else now and then, so tight water costs little. */
    protected boolean searches() {
        return goal != null || tickCount % 10 == getId() % 10;
    }

    /** Somewhere to swim to within {@code range}, in open water; null if ten tries found none. */
    @Nullable
    protected Vec3 somewhere(double range, double rise) {
        for (int i = 0; i < 10; i++) {
            double a = random.nextDouble() * Math.PI * 2, d = range * (0.35 + 0.65 * random.nextDouble());
            Vec3 p = position().add(Math.cos(a) * d, (random.nextDouble() * 2 - 1) * rise, Math.sin(a) * d);
            if (wet(p) && wet(p.add(0, 1, 0)) && wet(p.add(0, -1, 0))) return p;
        }
        return null;
    }

    /** The first dry block over it, or {@code reach} blocks up if there is none; negative if that is rock. */
    protected double surface(int reach) {
        BlockPos.MutableBlockPos p = blockPosition().mutable();
        for (int i = 0; i < reach; i++, p.move(0, 1, 0)) {
            if (level().getFluidState(p).is(FluidTags.WATER)) continue;
            return level().getBlockState(p).getCollisionShape(level(), p).isEmpty() ? p.getY() : -1000;
        }
        return p.getY();
    }

    /** The top of the rock under {@code at}, at most {@code reach} blocks down through water; NaN if there is none (the void, in a lake's middle). */
    protected double floor(Vec3 at, int reach) {
        BlockPos.MutableBlockPos p = BlockPos.containing(at).mutable();
        for (int i = 0; i <= reach; i++, p.move(0, -1, 0)) {
            if (wet(level(), p)) continue;
            var shape = level().getBlockState(p).getCollisionShape(level(), p);
            return shape.isEmpty() ? Double.NaN : p.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
        }
        return Double.NaN;
    }

    /** Nose along its way, turning no faster than a fish can. */
    protected void face(Vec3 v) {
        double flat = Math.sqrt(v.x * v.x + v.z * v.z);
        if (flat > 0.01) setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90F, 12));
        yBodyRot = yHeadRot = getYRot();
        float pitch = v.length() < 0.012 ? 0 : (float) -(Mth.atan2(v.y, Math.max(flat, 0.02)) * Mth.RAD_TO_DEG);
        setXRot(Mth.approach(getXRot(), Mth.clamp(pitch, -45, 45), 5));
    }

    // ---- company ----

    @Override
    public FishCompany company() {
        return company;
    }

    /** Nothing on its mind that a greeting or a game would get in the way of. Server only. */
    @Override
    public boolean calm() {
        return !scared() && isInWater();
    }

    // ---- fright ----

    protected boolean scared() {
        return tickCount < scaredUntil;
    }

    @Nullable
    protected Vec3 threat() {
        return threat;
    }

    /** It bolts from {@code from}. */
    public void scare(Vec3 from) {
        threat = from;
        scaredUntil = tickCount + WaterKinConfig.scareTicks();
        goal = null;
        stopTriggeredAnim(Anims.MOOD, null); // its own client does not know it is frightened
    }

    /** Away from what frightened it, at {@code speed}, each a little its own way. */
    protected Vec3 bolt(double speed) {
        Vec3 off = threat == null ? Vec3.ZERO : position().subtract(threat);
        double own = getId() * 2.399963;
        Vec3 d = (off.lengthSqr() < 1e-4 ? Vec3.ZERO : off.normalize()).add(Math.cos(own) * 0.5, Math.sin(own * 3) * 0.3, Math.sin(own) * 0.5);
        return d.normalize().scale(speed);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide) {
            if (isAlive() && !windingUp()) triggerAnim(Anims.ACTION, "hurt");
            Entity by = source.getEntity();
            Vec3 from = by != null ? by.position() : position();
            for (WaterKin k : level().getEntitiesOfClass(WaterKin.class, getBoundingBox().inflate(10), k -> k.getType() == getType())) k.scare(from);
            if (isAlive() && !isBaby() && !fromBucket && !windingUp() && FightBack.culprit(this, source) instanceof LivingEntity who) provoked(who);
        }
        return hit;
    }

    /** {@code by} struck it, and it may strike back. */
    protected void provoked(LivingEntity by) {}

    /** Whether it is about to strike, or striking. */
    @Override
    public boolean windingUp() {
        return false;
    }

    /** Nose at {@code at}, which its own way would not turn it to. */
    protected void turnTo(Vec3 at) {
        Vec3 d = at.subtract(position().add(0, getBbHeight() / 2, 0));
        setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F, 30));
        setXRot(Mth.approach(getXRot(), Mth.clamp((float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG), -60, 60), 12));
        yBodyRot = yHeadRot = getYRot();
    }

    // ---- body ----

    /** A blow is carrying it off: it does not steer. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || io.github.rowena151.endoverhaul.anim.Floored.carried(this);
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance() && isInWater()) {
            if (!isDeadOrDying()) heldIn();
            move(MoverType.SELF, getDeltaMovement());
            if (isDeadOrDying()) setDeltaMovement(getDeltaMovement().scale(0.85)); // nothing steers it any more
            calculateEntityAnimation(false);
            return;
        }
        super.travel(input);
    }

    /** Its death is its own clip, a second and a half long. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= 28 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    // ---- the bucket ----

    /** Out of a bucket: somebody's, and kept. */
    private boolean fromBucket;

    /** The bucket it fits in; null for one too big. */
    @Nullable
    protected net.minecraft.world.item.Item bucket() {
        return io.github.rowena151.endoverhaul.registry.ModWaterKin.bucketOf(getType());
    }

    /** Whether somebody keeps it: named, or out of a bucket or an egg. */
    public boolean kept() {
        return isPersistenceRequired() || requiresCustomPersistence() || hasCustomName();
    }

    @Override
    public boolean fromBucket() {
        return fromBucket;
    }

    @Override
    public void setFromBucket(boolean from) {
        fromBucket = from;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || fromBucket;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void saveToBucketTag(net.minecraft.world.item.ItemStack stack) {
        Bucketable.saveDefaultDataToBucketTag(this, stack);
        if (family.age() != 0) net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.BUCKET_ENTITY_DATA, stack, family::save);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void loadFromBucketTag(net.minecraft.nbt.CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        family.load(tag);
    }

    @Override
    public net.minecraft.world.item.ItemStack getBucketItemStack() {
        var b = bucket();
        return b == null ? net.minecraft.world.item.ItemStack.EMPTY : new net.minecraft.world.item.ItemStack(b);
    }

    @Override
    public SoundEvent getPickupSound() {
        return net.minecraft.sounds.SoundEvents.BUCKET_FILL_FISH;
    }

    @Override
    protected net.minecraft.world.InteractionResult mobInteract(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        var ate = family.interact(player, hand, getAmbientSound());
        if (ate != null) return ate;
        return bucket() == null ? super.mobInteract(player, hand) : Bucketable.bucketMobPickup(player, hand, this).orElseGet(() -> super.mobInteract(player, hand));
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        family.save(tag);
        tag.putBoolean("FromBucket", fromBucket);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        family.load(tag);
        fromBucket = tag.getBoolean("FromBucket");
    }

    // ---- coming and going ----

    /** Wild ones are never saved (docs/THEME.md): they come when someone is near. */
    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && kept();
    }

    /** Nobody sees one blink out. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return super.removeWhenFarAway(distance) && !io.github.rowena151.endoverhaul.entity.InSight.lately(this);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide) ALL.add(this);
    }

    /** Takes the wild ones with nobody left near them out of the world; the game keeps what it won't save in memory when its chunk unloads. Called once a second. */
    static void sweep() {
        ALL.removeIf(WaterKin::isRemoved);
        for (WaterKin k : List.copyOf(ALL)) {
            if (((ServerLevel) k.level()).isPositionEntityTicking(k.blockPosition())) k.stranded = 0;
            else if (!k.shouldBeSaved() && ++k.stranded >= STRANDED) k.discard();
        }
    }

    /** The server has stopped. */
    public static void forget() {
        ALL.clear();
    }

    @Nullable
    @Override
    @SuppressWarnings("deprecation")
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type, @Nullable SpawnGroupData data) {
        if (type == MobSpawnType.SPAWN_EGG || type == MobSpawnType.DISPENSER) setPersistenceRequired();
        return super.finalizeSpawn(level, difficulty, type, data);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    @Override
    protected SoundEvent getSwimSound() {
        return net.minecraft.sounds.SoundEvents.EMPTY;
    }

    // ---- model (GeckoLib) ----

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
