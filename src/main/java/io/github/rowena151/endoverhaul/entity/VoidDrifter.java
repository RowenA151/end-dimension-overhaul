package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.compat.AileronCompat;
import io.github.rowena151.endoverhaul.config.GravityConfig;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.mount.RidingLessons;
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
 * is; the small kind is caught in a Bucket of Void Tears. Chorus Fruit breeds them. Drops Drifter Fillets (loot table: one from a small one, one or two from a large one). Ethereal: a wild one
 * is not saved with its chunk; one that was bred, bucketed, named, leashed or ridden is.
 */
public class VoidDrifter extends Animal implements io.github.rowena151.endoverhaul.combat.WindUp, ItemSteerable, Bucketable, net.minecraft.world.entity.PlayerRideableJumping, io.github.rowena151.endoverhaul.anim.SafeGeoEntity,
        io.github.rowena151.endoverhaul.mount.ChorusSaddleable, InSight.Kept {
    private static final String MODEL = "void_drifter";
    private static final software.bernie.geckolib.animation.RawAnimation DRIFT = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "drift"),
            RIDDEN = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "ridden"),
            BOOST = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "boost"),
            TURN_LEFT = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "turn_left"),
            TURN_RIGHT = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "turn_right"),
            STRANDED = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "stranded"),
            LOVE = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "love"),
            SWIM = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "swim"),
            LEAP = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "leap"),
            LEAP_FALL = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "leap_fall"),
            DEATH = io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, "death");
    /** Drifting at rest: its main drift, a lazy roll, a yawn, a fan of its filaments, a dip of the head under the tears, an itch, a nod, a shiver. */
    private static final io.github.rowena151.endoverhaul.anim.Anims.Idles IDLES =
            io.github.rowena151.endoverhaul.anim.Anims.idles(MODEL, "drift", "drift_roll", "drift_yawn", "drift_filaments", "drift_dip", "drift_itch", "drift_nod", "drift_shiver");
    /** Client: in the air (a leap out of the tears, or thrown off a ledge), and coming down, checked once a tick. */
    private boolean inAir, falling;
    /** Client: its turn, smoothed (degrees a tick, + to the right), and the turn clip it plays (-1 left, 1 right, 0 none). */
    private float turnRate;
    private int turning;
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
    /** Wearing a Chorus Saddle (T17), and the server's saddle handling (Mounts.handling()). */
    private static final EntityDataAccessor<Boolean> DATA_SADDLED = SynchedEntityData.defineId(VoidDrifter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<org.joml.Vector3f> DATA_HANDLING = SynchedEntityData.defineId(VoidDrifter.class, EntityDataSerializers.VECTOR3);
    /** Fed pips (change plan 2026-12-20): each buys a stronger leap that ends in a glide. */
    private static final EntityDataAccessor<Integer> DATA_FED = SynchedEntityData.defineId(VoidDrifter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<org.joml.Vector3f> DATA_TURNING = SynchedEntityData.defineId(VoidDrifter.class, EntityDataSerializers.VECTOR3);
    /** How far below the surface each kind floats: the large one rides high enough to keep a rider's feet dry. */
    private static final double LARGE_DRAFT = 0.35, SMALL_DRAFT = 1.2;
    /** How far up a Drifter under the surface looks for it. */
    private static final int SURFACE_SEARCH = 48;
    /** Blocks a tick: how fast a Drifter settles onto its float line, and how fast one pushed under bobs back up. */
    private static final double SETTLE_SPEED = 0.1, RESURFACE_SPEED = 0.6;

    private final ItemBasedSteering steering = new ItemBasedSteering(entityData, DATA_BOOST_TIME, DATA_STEERABLE);
    private float driftYaw;
    private int driftTurn, dryTicks, shoreBackoff;
    @Nullable private io.github.rowena151.endoverhaul.lith.Lith shadowTarget;
    /** Controlling side: the charged leap waiting for the next travel tick (0..1), and whether it is in the air from one. */
    private float pendingLeap;
    private boolean leaping;
    /** Controlling side: the sideways speed it left the tears at (a leap keeps it the whole way), and ticks left of the glide after one lands. */
    private double carryX, carryZ;
    private int glideTicks;
    /** Controlling side: blocks of fin glide left from the leap in the air (a pip leap's glide). */
    private double finGlide;
    /** Server: game time of the last berry grazed. */
    private long grazedAt = Long.MIN_VALUE / 2;
    /** Server: out over the tears from a leap or a drop, and not down yet (its landing splashes); its height last tick. */
    private boolean airborne;
    private double lastServerY;
    /** Controlling side: ticks off the ground with no tears under it (past a few, it glides). */
    private int fallTicks;
    /** Controlling side: past the top of a leap or drop, on its fins until it is down (a swoop rises, but is no new leap). */
    private boolean soaring;
    /** Server, nobody steering, in water: how it slants as it swims, -1 down to 1 up. */
    private float rise;
    /** Client: its fins' trails, flare and the light of a berry. */
    private final DrifterLook look = new DrifterLook(this);
    /** Controlling side: resting on blocks, creeping off them. */
    private boolean beached;
    /** Server: where it was last tick, for the vines it tore through since. */
    @Nullable private Vec3 lastAt;
    /** The most that ride a large Drifter: two players, or a player and a creature. */
    public static final int SEATS = 2;
    /** Hanging vines a leaping or gliding Drifter tears where its body passes. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> TEARS_THROUGH = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.BLOCK, io.github.rowena151.endoverhaul.EndOverhaul.id("drifter_tears_through"));

    public VoidDrifter(EntityType<? extends VoidDrifter> type, Level level) {
        super(type, level);
        setNoGravity(true); // it floats; travel() applies its own fall when out of the tears
        if (!level.isClientSide) {
            entityData.set(DATA_HANDLING, io.github.rowena151.endoverhaul.mount.Mounts.handling());
            entityData.set(DATA_TURNING, io.github.rowena151.endoverhaul.mount.Mounts.turning(EndOverhaulConfig.drifterTurnDegrees(), EndOverhaulConfig.drifterPitchShare()));
        }
        driftYaw = getYRot();
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(EndOverhaulConfig.drifterSpeed());
        refreshDimensions(); // the type is sized large; a small one (the default) must shrink now, not on a data change
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.gaitController(this, "base", 6, state -> {
            var pose = basePose();
            state.setControllerSpeed(poseSpeed(pose));
            return state.setAndContinue(pose);
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.moods(this, MODEL, true, d -> d.isVehicle() || d.inAir || d.stranded));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.actions(this, MODEL, "hurt", "splash", "slam"));
    }

    @Override
    public boolean windingUp() {
        return pod.guard().windingUp();
    }

    /** Server: plays the mood clip {@code clip}. */
    public void mood(String clip) {
        triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.MOOD, clip);
    }

    public void endMood(String clip) {
        stopTriggeredAnim(io.github.rowena151.endoverhaul.anim.Anims.MOOD, clip);
    }

    /** The swimming clips play at the speed it moves (each made for the blocks per second given here). */
    private float poseSpeed(software.bernie.geckolib.animation.RawAnimation pose) {
        if (pose == SWIM) return io.github.rowena151.endoverhaul.anim.Anims.gait(this, 3.0, 0.7F, 1.5F);
        if (pose == RIDDEN) return io.github.rowena151.endoverhaul.anim.Anims.gait(this, 8.0, 0.45F, 1.6F);
        if (pose == BOOST) return io.github.rowena151.endoverhaul.anim.Anims.gait(this, 13.0, 0.7F, 1.5F);
        return 1.0F;
    }

    /** Client: the tick it last hurried. */
    private int lastFast = -100;

    /** Dead, in the air from a leap (rising or coming down), stranded out of the tears, boosted, ridden, in love, turning, swimming, or drifting. */
    private software.bernie.geckolib.animation.RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        if (inAir) return falling || look.gliding() ? LEAP_FALL : LEAP;
        if (stranded) return STRANDED;
        if (isVehicle()) return steering.boostFactor() > 1.0F ? BOOST : RIDDEN;
        if (loveTicks > 0) return LOVE;
        if (turning != 0) return turning > 0 ? TURN_RIGHT : TURN_LEFT;
        double dx = getX() - xo, dz = getZ() - zo;
        if (dx * dx + dz * dz > 0.012) lastFast = tickCount;
        if (tickCount - lastFast < 10) return SWIM; // hurrying (fleeing, led, pushed along): the strong stroke, kept up through a slower tick
        return IDLES.pick(this);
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
        io.github.rowena151.endoverhaul.mount.Mounts.keepRidersSoft(this);
        if (loveTicks > 0) loveTicks--;
        if (!level().isClientSide && tickCount % 10 == 0) graze();
        if (level() instanceof ServerLevel sl) {
            tearVines(sl);
            if (tickCount % 5 == 0) takeAboard();
            lessons.tick();
        }
        if (level().isClientSide && fed() > 0 && random.nextFloat() < 0.04F * fed()) {
            // Its core brightens as it fills: a soft white spark from its middle for each pip.
            level().addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5) * getBbWidth() * 0.4,
                    getY() + getBbHeight() * 0.5, getZ() + (random.nextDouble() - 0.5) * getBbWidth() * 0.4, 0.0, 0.02, 0.0);
        }
        if (level().isClientSide) {
            boolean wet = inWater();
            stranded = Double.isNaN(tearsSurface()) && !wet;
            // Latched: once out of the tears and moving fast it stays in the air (through the slow top of a leap) until it
            // is back in the tears or on the ground. (Only the rider's client knows `leaping`.)
            if (onGround() || isInFluidType()) inAir = leaping;
            else if (leaping || Math.abs(getY() - yo) > 0.12) inAir = true;
            falling = inAir && getY() - yo < -0.02;
            look.tick(inAir, falling, wet);
            // A turn held a moment plays its curling turn clip (with hysteresis, so it doesn't flicker in and out).
            turnRate += (net.minecraft.util.Mth.wrapDegrees(getYRot() - yRotO) - turnRate) * 0.35F;
            if (Math.abs(turnRate) > 1.6F) turning = turnRate > 0 ? 1 : -1;
            else if (Math.abs(turnRate) < 0.7F || Math.signum(turnRate) != turning) turning = 0;
        }
    }

    /**
     * Frog food (ticket D, docs/12): a small or baby Drifter no one keeps (not named, leashed, ridden, carrying or from a
     * bucket). Called from {@link io.github.rowena151.endoverhaul.mixin.FrogCanEatMixin}.
     */
    public boolean frogFood() {
        return io.github.rowena151.endoverhaul.config.SmallLifeConfig.frogsEatSmallDrifters() && isAlive() && (!isLarge() || isBaby())
                && !hasCustomName() && !isLeashed() && !fromBucket() && !isPassenger() && !isVehicle();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // A frog's tongue swallows a small one whole (a frog's bite is 10, a Drifter has 12).
        if (source.getEntity() instanceof net.minecraft.world.entity.animal.frog.Frog && frogFood()) amount = Math.max(amount, getHealth() + 1.0F);
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide && io.github.rowena151.endoverhaul.combat.FightBack.culprit(this, source) instanceof LivingEntity by) pod.struck(by);
        if (hit && !level().isClientSide && source.getSourcePosition() != null) pod.bolt(source.getSourcePosition());
        if (hit && isAlive() && !level().isClientSide && !windingUp()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "hurt");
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
        b.define(DATA_SADDLED, false);
        b.define(DATA_HANDLING, new org.joml.Vector3f(1.15F, 1.5F, 0.0F));
        b.define(DATA_TURNING, new org.joml.Vector3f(12.0F, 0.35F, 0.5F));
        b.define(DATA_FED, 0);
    }

    // ---- the Chorus Saddle (T17) ----

    @Override
    public boolean isChorusSaddled() {
        return entityData.get(DATA_SADDLED);
    }

    @Override
    public void setChorusSaddled(boolean saddled) {
        entityData.set(DATA_SADDLED, saddled);
    }

    @Override
    public boolean canWearChorusSaddle() {
        return carries(this);
    }

    @Override
    public org.joml.Vector3f mountHandling() {
        return entityData.get(DATA_HANDLING);
    }

    @Override
    public org.joml.Vector3f mountTurning() {
        return entityData.get(DATA_TURNING);
    }

    /** Eaten by a frog, it leaves a Void Froglight in the frog's colour (pale for a vanilla frog), as a small Tear Cube does. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (source.getEntity() instanceof io.github.rowena151.endoverhaul.pond.TearFrog frog) spawnAtLocation(frog.colour().froglight());
        else if (source.getEntity() instanceof net.minecraft.world.entity.animal.frog.Frog) spawnAtLocation(io.github.rowena151.endoverhaul.pond.TearFrog.Colour.PALE.froglight());
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        io.github.rowena151.endoverhaul.mount.Mounts.dropSaddle(this);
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
        if (DATA_FED.equals(key) && level().isClientSide && look != null) look.fed(fed());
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
        if (isChorusSaddled()) tag.putBoolean("ChorusSaddle", true);
        if (fed() > 0) tag.putInt("Fed", fed());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setLarge(tag.getBoolean("Large"));
        setFromBucket(tag.getBoolean("FromBucket"));
        setChorusSaddled(tag.getBoolean("ChorusSaddle"));
        setFed(tag.getInt("Fed"));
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
        if (fromBucket() || hasCustomName() || isLeashed()) return false;
        // past 64 blocks the game asks every tick: one look a second is enough there
        return (distance < 64 * 64 || tickCount % 20 == getId() % 20) && !InSight.lately(this);
    }

    // ---- the tears ----

    /**
     * Height of the void-tear surface in this column, searched from just above to a few blocks below (further when
     * falling fast, so a long breach can't drop past the surface in one tick); NaN if none.
     */
    public double tearsSurface() {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int top = Mth.floor(getY() + 2), bottom = Mth.floor(getY()) - 3 - Mth.ceil(Math.max(0.0, -getDeltaMovement().y));
        for (int y = top; y >= bottom; y--) {
            p.set(getBlockX(), y, getBlockZ());
            FluidState f = level().getFluidState(p);
            if (!isTears(f)) continue;
            // Tears at the very top of the search: it is under the surface. Follow the column up to the real one.
            if (y == top) for (int up = 0; up < SURFACE_SEARCH && isTears(level().getFluidState(p.set(getBlockX(), y + 1, getBlockZ()))); up++) y++;
            p.set(getBlockX(), y, getBlockZ());
            return y + level().getFluidState(p).getHeight(level(), p);
        }
        return Double.NaN;
    }

    public static boolean isTears(FluidState f) {
        return !f.isEmpty() && f.getFluidType() == ModFluids.VOID_TEARS_TYPE.get();
    }

    /** Height of the surface of the water its body is in, NaN out of it. Water (a pond, an ocean, the Hanging Waters) it swims in; the tears it floats on. */
    public double waterSurface() {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(getY() + getBbHeight() * 0.5); y >= Mth.floor(getY()); y--) {
            if (!isWater(level().getFluidState(p.set(getBlockX(), y, getBlockZ())))) continue;
            for (int up = 0; up < SURFACE_SEARCH && isWater(level().getFluidState(p.set(getBlockX(), y + 1, getBlockZ()))); up++) y++;
            double s = y + level().getFluidState(p.set(getBlockX(), y, getBlockZ())).getHeight(level(), p);
            return s > getY() + 0.05 ? s : Double.NaN;
        }
        return Double.NaN;
    }

    private static boolean isWater(FluidState f) {
        return f.is(net.minecraft.tags.FluidTags.WATER) && !isTears(f);
    }

    /** Whether it is swimming in water (not on the tears). */
    public boolean inWater() {
        return !Double.isNaN(waterSurface()) && Double.isNaN(tearsSurface());
    }

    /** The surface it can leap from: the tears', or that of water it is at the top of; NaN if neither. */
    private double leapSurface() {
        double tears = tearsSurface();
        if (!Double.isNaN(tears)) return tears;
        double water = waterSurface();
        return water - getY() <= draft() + LEAP_DEPTH ? water : Double.NaN;
    }

    private double draft() {
        return isLarge() ? LARGE_DRAFT : SMALL_DRAFT;
    }

    /** How far under its float line in water a jump is still the great leap, not a surge. */
    private static final double LEAP_DEPTH = 1.25;

    private boolean waterAt(double x, double y, double z) {
        return isWater(level().getFluidState(BlockPos.containing(x, y, z)));
    }

    private boolean tearsAt(double x, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(getY() + 1); y >= Mth.floor(getY()) - 3; y--)
            if (isTears(level().getFluidState(p.set(Mth.floor(x), y, Mth.floor(z))))) return true;
        return false;
    }

    /** A blow is carrying it off: it does not steer. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || io.github.rowena151.endoverhaul.anim.Floored.carried(this);
    }

    @Override
    public void travel(Vec3 input) {
        if (!isControlledByLocalInstance()) {
            pendingLeap = 0; // a leap charged by a rider who is gone does not carry over to the next one
            if (level().isClientSide) leaping = false;
            calculateEntityAnimation(false);
            return;
        }
        // Vanilla drags everything a client drives by 2% a tick, up and down too, before it gets here. Undone: that halved
        // the height of every ridden leap, which no server-side test could see (the "ride" tour measures it for real).
        io.github.rowena151.endoverhaul.mount.Mounts.undoClientDrag(this);
        steer(input);
    }

    /**
     * One tick of its own movement, on the side that controls it (the rider's client when ridden; tests call it
     * directly): the charged leap, the flight of a leap, floating on the tears, or falling out of them.
     */
    public void steer(Vec3 input) {
        boolean ridden = getControllingPassenger() instanceof Player;
        if (!leaping || ridden) breaching = false;
        double surface = tearsSurface();
        double draft = draft();
        Vec3 v = getDeltaMovement();
        double water = Double.isNaN(surface) ? waterSurface() : Double.NaN;
        boolean wet = !Double.isNaN(water);
        if (wet && pendingLeap > 0 && ridden) {
            if (!Double.isNaN(leapSurface())) surface = water; // at the top of it: the great leap, as from the tears
            else {
                // Deep down: one strong stroke along its rider's look.
                Vec3 to = getControllingPassenger().getLookAngle().scale(GravityConfig.drifterWaterSurge() * pendingLeap);
                pendingLeap = 0;
                setDeltaMovement(v.add(to));
                v = getDeltaMovement();
            }
        }
        if (pendingLeap > 0 && ridden && Double.isNaN(surface) && onGround() && fed() > 0) {
            // A fed Drifter stranded on dry ground hops off it on a pip: about 20 blocks up, then the glide.
            pendingLeap = 0;
            leaping = true;
            soaring = false;
            spendPip();
            finGlide = GravityConfig.drifterGlideBlocks();
            float rad = getYRot() * Mth.DEG_TO_RAD;
            carryX = carryZ = 0;
            double fwd = GravityConfig.drifterLandLeapForward();
            setDeltaMovement(-Mth.sin(rad) * fwd, GravityConfig.drifterLandLeapPower(), Mth.cos(rad) * fwd);
            v = getDeltaMovement();
        }
        if (pendingLeap > 0 && ridden && !Double.isNaN(surface)) {
            // The leap: launched up out of the tears and far along the heading, scaled by the charge.
            float power = pendingLeap;
            pendingLeap = 0;
            leaping = true;
            soaring = false;
            finGlide = 0;
            // A full charge on a fed Drifter spends a pip: a higher breach that spreads its fins into a glide at the top.
            if (power >= 1.0F && fed() > 0) {
                spendPip();
                power *= (float) GravityConfig.drifterFedLeapScale();
                finGlide = GravityConfig.drifterGlideBlocks();
            }
            float rad = getYRot() * Mth.DEG_TO_RAD;
            double fwd = EndOverhaulConfig.drifterLeapForward() * power;
            carry(v);
            setDeltaMovement(v.x - Mth.sin(rad) * fwd, EndOverhaulConfig.drifterLeapPower() * power, v.z + Mth.cos(rad) * fwd);
            v = getDeltaMovement();
        }
        // Into water it goes on under, with the speed it came down at.
        if (leaping && wet && v.y <= 0) leaping = soaring = false;
        if (wet && !leaping) {
            swim(input, ridden, water - draft);
        } else if (leaping && (v.y > 0 || Double.isNaN(surface) || getY() > surface - draft + 0.2)) {
            // In the air from a leap: carried along by its own momentum, steered a little, falling back to the tears.
            float control = control();
            if (ridden) moveRelative(getSpeed() * 0.05F * control, input);
            v = getDeltaMovement();
            // The launch's push fades; the speed it was going at when it left the tears does not.
            Vec3 step = new Vec3(DrifterLeap.keep(v.x, carryX), v.y - EndOverhaulConfig.drifterLeapGravity(), DrifterLeap.keep(v.z, carryZ));
            if (step.y < 0 && !breaching) soaring = true;
            if (soaring) {
                // Past the top: fins out, it glides where it faces, and its rider's look dives it or holds it up. A pip
                // leap's first drifterGlideBlocks are flatter.
                double cruise = Math.max(GravityConfig.drifterGlideSpeed(), Math.sqrt(carryX * carryX + carryZ * carryZ));
                double[] g = DrifterLeap.glide(v.x, v.y, v.z, getYRot() * Mth.DEG_TO_RAD, ridden ? DrifterLeap.dive(getControllingPassenger().getXRot()) : 0.0,
                        cruise, finGlide > 0 ? GravityConfig.drifterGlideRatio() : GravityConfig.drifterPlainGlideRatio(), GravityConfig.drifterGlideDiveSpeed(), ridden ? trim(input, control) : DrifterLeap.Trim.NONE);
                if (ridden && AileronCompat.on()) g = aileron(g, v, input);
                step = new Vec3(g[0], g[1], g[2]);
                if (finGlide > 0) finGlide -= step.horizontalDistance();
            }
            // It comes down onto the tears, not through them: the fall stops at its float line.
            boolean lands = step.y < 0 && !Double.isNaN(surface) && getY() + step.y <= surface - draft;
            if (lands) step = new Vec3(step.x, Math.min(0.0, surface - draft - getY()), step.z);
            setDeltaMovement(step);
            move(MoverType.SELF, step);
            resetFallDistance();
            // Stopped against a wall: the speed it was carrying is gone, not waiting to come back past the wall.
            if (horizontalCollision) {
                Vec3 after = getDeltaMovement();
                if (Math.abs(after.x) < 1.0E-7) carryX = 0;
                if (Math.abs(after.z) < 1.0E-7) carryZ = 0;
            }
            if (lands) setDeltaMovement(step.x, 0.0, step.z);
            double s2 = tearsSurface();
            if (lands || onGround() || (!Double.isNaN(s2) && getDeltaMovement().y <= 0 && getY() <= s2 - draft + 0.2)) {
                leaping = soaring = false;
                finGlide = 0;
                glideTicks = lands || !Double.isNaN(s2) ? EndOverhaulConfig.drifterLandingGlide() : 0;
            }
        } else if (!Double.isNaN(surface) && !(onGround() && getY() > surface - draft + 0.6)) {
            leaping = beached = soaring = false;
            fallTicks = 0;
            resetFallDistance();
            // Steered: the rider's speed; drifting: a slow push forward. Friction 0.9 makes the top speed ten times this.
            float push = ridden ? getSpeed() * 0.25F : isNoAi() || pod.still() || lying() ? 0.0F : (float) (getAttributeValue(Attributes.MOVEMENT_SPEED) * (pod.hurrying() ? 0.09 : 0.0375));
            // Just down from a leap and still going faster than it swims: it skims on, its speed fading slowly down to
            // its own top speed, rather than stopping dead in the tears.
            double top = push * 10.0, h = getDeltaMovement().horizontalDistance();
            boolean gliding = ridden && glideTicks > 0 && h > top && input.z >= 0; // holding back brakes out of it
            if (gliding) glideTicks--;
            else glideTicks = 0;
            if (gliding) {
                // Skimming: no stroke of its own, but it goes where it faces, so the rider still steers.
                float yaw = getYRot() * Mth.DEG_TO_RAD;
                setDeltaMovement(-Mth.sin(yaw) * h, getDeltaMovement().y, Mth.cos(yaw) * h);
            } else moveRelative(push, ridden ? input : new Vec3(0, 0, 1));
            v = getDeltaMovement();
            // It floats like a boat and never dives: pushed under (a hard landing, a current), it bobs straight back up.
            double target = surface - draft, under = target - getY();
            setDeltaMovement(v.x, under > 0.5 ? Math.min(under * 0.3, RESURFACE_SPEED) : Mth.clamp(under * 0.1, -SETTLE_SPEED, SETTLE_SPEED), v.z);
            move(MoverType.SELF, getDeltaMovement());
            double friction = gliding ? DrifterLeap.GLIDE_FRICTION : 0.9;
            setDeltaMovement(getDeltaMovement().multiply(friction, 1.0, friction));
        } else {
            // On blocks: it creeps over them very slowly, like a boat on land. Off an edge it drops, and glides.
            leaping = soaring = false;
            beached = onGround();
            setDeltaMovement(v.x * 0.8, v.y - 0.08, v.z * 0.8);
            if (beached) moveRelative((float) (GravityConfig.drifterCreepSpeed() * 0.2), ridden ? input : new Vec3(0, 0, 1));
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().multiply(1.0, 0.98, 1.0));
            resetFallDistance();
            if (onGround()) fallTicks = 0;
            else if (++fallTicks >= 4) {
                leaping = true;
                fallTicks = 0;
                carry(getDeltaMovement());
            }
        }
        calculateEntityAnimation(false);
    }

    /** With Aileron installed: its glide {@code g} leant towards an elytra's, momentum and all, and lifted by campfires as an elytra is there. Braking stays its own. */
    private double[] aileron(double[] g, Vec3 v, Vec3 input) {
        double lean = GravityConfig.drifterAileronLean();
        if (lean <= 0) return g;
        if (input.z >= 0) g = DrifterLeap.lean(g, DrifterLeap.elytra(v.x, v.y, v.z, getYRot() * Mth.DEG_TO_RAD, getControllingPassenger().getXRot() * Mth.DEG_TO_RAD, control()), lean);
        double push = AileronCompat.updraft(level(), blockPosition()) * lean;
        if (push > 0) g[1] = Math.max(g[1], Math.min(g[1] + push, 1.0));
        return g;
    }

    /** How closely it answers its rider: 1, or more with a saddle. */
    private float control() {
        return isChorusSaddled() ? (float) EndOverhaulConfig.saddleControlMultiplier() : 1.0F;
    }

    /** What its rider's keys do to a glide: sprint folds the fins to plunge, back spreads them to brake. */
    private DrifterLeap.Trim trim(Vec3 input, float control) {
        boolean back = input.z < 0;
        return new DrifterLeap.Trim(control, !back && plunging() ? GravityConfig.drifterTuckSpeed() : 1.0,
                back ? Math.min(1.0, GravityConfig.drifterGlideBrake() * (isChorusSaddled() ? 1.25 : 1.0)) : 0.0, GravityConfig.drifterSwoop());
    }

    /** Its rider looks down and holds sprint (in a glide: fins folded). */
    public boolean plunging() {
        return getControllingPassenger() instanceof Player p && p.isSprinting() && DrifterLeap.fold(DrifterLeap.dive(p.getXRot())) > 0;
    }

    /**
     * One tick of swimming in water: any way its rider looks, down and up too, as fast as on the tears. Level or let go at
     * the top it floats like a boat; let go deeper it hangs where it is. Swum up fast enough it breaks clear and glides.
     */
    private void swim(Vec3 input, boolean ridden, double floatY) {
        beached = false;
        fallTicks = glideTicks = 0;
        finGlide = 0;
        resetFallDistance();
        float push = ridden ? getSpeed() * 0.25F : isNoAi() || pod.still() ? 0.0F : (float) (getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.0375);
        double ahead = ridden ? input.z : 1.0, slant = ridden ? -DrifterLeap.slant(getControllingPassenger().getXRot()) : rise * 0.6;
        moveRelative(push, new Vec3(ridden ? input.x : 0.0, 0.0, ahead * Math.cos(slant)));
        double under = floatY - getY(), up = push * ahead * Math.sin(slant);
        Vec3 v = getDeltaMovement();
        double vy = v.y + up;
        if (Math.abs(up) < 1.0E-4 && under < 1.0) vy = vy * 0.6 + Mth.clamp(under * 0.1, -SETTLE_SPEED, SETTLE_SPEED) * 0.4;
        if (vy > under) {
            if (ridden && slant > 0 && vy > BREACH_SPEED) {
                leaping = true;
                soaring = false;
                carry(v);
            } else vy = Math.max(-SETTLE_SPEED, under); // it floats at the top of the water, not on it
        }
        setDeltaMovement(v.x, vy, v.z);
        move(MoverType.SELF, getDeltaMovement());
        if (!leaping) setDeltaMovement(getDeltaMovement().scale(0.9));
    }

    /** Upward speed that takes it clean out of the water, blocks a tick. */
    private static final double BREACH_SPEED = 0.35;

    /** Takes {@code v}'s sideways speed into the air, at most its own top speed: chained leaps cannot bank more. */
    private void carry(Vec3 v) {
        double top = getSpeed() * 0.25 * 10.0, hv = v.horizontalDistance(), cap = hv > top ? top / hv : 1.0;
        carryX = v.x * cap;
        carryZ = v.z * cap;
    }

    /** In the air from a leap or a drop (the controlling side knows; for tests). */
    public boolean gliding() {
        return leaping && (soaring || getDeltaMovement().y < 0);
    }

    /** Client: in the air from a leap, a glide or a drop. */
    public boolean inAir() {
        return inAir;
    }

    /** Server: its rider has let go of a full jump bar since they got on. */
    private boolean fullLeap;
    private final RidingLessons lessons = new RidingLessons(this, java.util.List.of(
            new RidingLessons.Step("saddle", p -> isLarge() && !io.github.rowena151.endoverhaul.mount.Mounts.steers(this) && RidingLessons.pushing(p), null, 0),
            new RidingLessons.Step("drifter.ashore", p -> RidingLessons.jumping(p) && fed() <= 0 && onLand(), null, 0),
            new RidingLessons.Step("drifter.glide", p -> aloft() && sinkingUnderRider(), p -> aloft() && sinkingUnderRider() && Math.abs(p.getXRot()) > 25.0F, 15),
            new RidingLessons.Step("drifter.plunge", p -> aloft() && sinkingUnderRider(), p -> aloft() && plunging(), 10, RidingLessons.FORWARD, RidingLessons.SPRINT),
            new RidingLessons.Step("drifter.brake", p -> aloft() && sinkingUnderRider(), p -> aloft() && p.zza < 0, 10, RidingLessons.BACK),
            new RidingLessons.Step("drifter.swim", p -> getControllingPassenger() == p && inWater(), p -> inWater() && RidingLessons.forward(p) && Math.abs(p.getXRot()) > 25.0F, 15),
            new RidingLessons.Step("go", p -> getControllingPassenger() == p && !aloft(), RidingLessons::forward, 20, RidingLessons.FORWARD),
            new RidingLessons.Step("drifter.leap", p -> getControllingPassenger() == p && !aloft() && !onLand(), p -> fullLeap, 1, RidingLessons.JUMP),
            new RidingLessons.Step("drifter.sprint", p -> getControllingPassenger() == p && !aloft() && !onLand(),
                    p -> p.isSprinting() && RidingLessons.forward(p), 20, RidingLessons.SPRINT)));

    private boolean aloft() {
        return airborne;
    }

    private boolean sinkingUnderRider() {
        return lessons.sinking();
    }

    private boolean onLand() {
        return Double.isNaN(tearsSurface()) && groundBelow(getX(), getZ()) && !inWater();
    }

    /** What it teaches its rider (tests). */
    public RidingLessons lessons() {
        return lessons;
    }

    /** Creeping, it gets over a single block, ridden or not. */
    @Override
    public float maxUpStep() {
        return beached ? Math.max(super.maxUpStep(), 1.0F) : super.maxUpStep();
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        boolean wet = inWater();
        if (Double.isNaN(tearsSurface()) && !wet) {
            // Only one left on blocks dries out: not while someone rides it, and not in the air.
            if (getControllingPassenger() instanceof Player || !groundBelow(getX(), getZ())) dryTicks = 0;
            else if (++dryTicks > GravityConfig.drifterDryOutTicks() && tickCount % 20 == 0) hurt(damageSources().dryOut(), 1.0F);
        } else dryTicks = 0;
        boolean descending = getY() <= lastServerY; // the server sees a ridden Drifter's moves, not its motion
        lastServerY = getY();
        double surface = tearsSurface(), floatY = surface - draft();
        if (wet) {
            if (airborne && descending) splashDown(sl, waterSurface());
        } else if (Double.isNaN(surface)) airborne = !groundBelow(getX(), getZ());
        else if (getY() > floatY + 1.0) airborne = !onGround();
        else if (airborne && descending && getY() <= floatY + 0.3) splashDown(sl, surface);
        // The tears spare a rider on a Drifter's back, not one it has somehow taken under them.
        if (sl.dimension() == Level.END && tickCount % 5 == 0)
            for (net.minecraft.world.entity.Entity rider : getIndirectPassengers())
                if (rider instanceof ServerPlayer p && io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.submerged(p)) {
                    io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.carryHome(sl, p);
                    break; // the passenger list has changed
                }
        if (getControllingPassenger() instanceof Player) {
            pod.guard().cancel();
            return;
        }
        if (Double.isNaN(surface) && !wet) {
            pod.guard().cancel();
            // Out of the tears with nobody steering: on blocks it creeps for the nearest edge; in the air it holds its heading.
            if (groundBelow(getX(), getZ()) && --driftTurn <= 0) {
                driftTurn = 40;
                driftYaw = wayOff();
            }
            turnToDriftYaw();
            return;
        }
        pod.tick();
        if (leaping) return; // up out of the tears: it keeps its heading till it is down
        if (lie > 0) lie--;
        if (floe != null && toFloe()) return;
        float podHeading;
        // Find a partner in love, or drift: a new heading now and then, and away from shores and walls.
        if (pod.guard().busy()) {
            driftYaw = pod.heading();
            driftTurn = 20;
        } else if (isInLove()) {
            VoidDrifter mate = null;
            for (VoidDrifter d : sl.getEntitiesOfClass(VoidDrifter.class, getBoundingBox().inflate(8.0), d -> d != this && canMate(d)))
                if (mate == null || d.distanceToSqr(this) < mate.distanceToSqr(this)) mate = d;
            if (mate != null) {
                if (shoreBackoff == 0) driftYaw = (float) (Mth.atan2(mate.getZ() - getZ(), mate.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
                double reach = getBbWidth() + 1.0; // big ones push each other apart at about their width
                if (distanceToSqr(mate) < reach * reach) spawnChildFromBreeding(sl, mate);
            }
        } else if (shoreBackoff == 0 && followPods()) {
            driftTurn = 20; // following the pods; wander again soon after they're put away
        } else if (shoreBackoff == 0 && followLithShadow()) {
            driftTurn = 20; // under the Lith; wander again soon after it has gone
        } else if (shoreBackoff == 0 && !pod.bolting() && !Float.isNaN(podHeading = pod.heading())) {
            driftYaw = podHeading;
            driftTurn = 20; // with its pod; wander again soon after losing it
        } else if (--driftTurn <= 0) {
            driftTurn = 60 + random.nextInt(140);
            driftYaw = getYRot() + (random.nextFloat() - 0.5F) * 180.0F;
        }
        float rad = getYRot() * Mth.DEG_TO_RAD;
        double ahead = getBbWidth() + 1.0;
        double aheadX = getX() - Mth.sin(rad) * ahead, aheadZ = getZ() + Mth.cos(rad) * ahead;
        if (wet && !pod.still()) slant();
        if (pod.still()) {
            // where it is, facing whom it faces
        } else if (horizontalCollision || !(wet ? waterAt(aheadX, getY() + 0.3, aheadZ) : tearsAt(aheadX, aheadZ))) {
            if (pod.guard().busy()) pod.guard().hold();
            else {
                // One way round, kept to: a new one every tick would have it turn left and right by turns, its nose against the bank.
                if (shoreBackoff == 0 || Math.abs(Mth.wrapDegrees(driftYaw - getYRot())) < 3.0F) driftYaw = getYRot() + 180.0F + (random.nextFloat() - 0.5F) * 60.0F;
                driftTurn = 80;
                shoreBackoff = isInLove() || pod.withFriend() ? 20 : 80; // no chasing a Lith over the island for a while; a mate or a friend is soon tried for again, before it is out of reach
            }
        }
        if (shoreBackoff > 0) shoreBackoff--;
        turnToDriftYaw();
    }

    /** Nobody steering, in water: it slants up or down as it wanders, off the bottom (or out of the underside of hanging water) and under the top. */
    private void slant() {
        if (tickCount % 80 == 0) rise = (random.nextFloat() - 0.5F) * 1.6F;
        if (!waterAt(getX(), getY() - 1.5, getZ())) rise = 0.6F;
        else if (!waterAt(getX(), getY() + getBbHeight() + 0.5, getZ())) rise = Math.min(rise, isLarge() ? 0.0F : -0.3F);
    }

    private final io.github.rowena151.endoverhaul.alive.Pod pod = new io.github.rowena151.endoverhaul.alive.Pod(this);

    /** It floats: it takes no step a clip would have to stop for ({@code Anims.moods} drops one begun over the walk). */
    @Override
    protected void updateWalkAnimation(float moved) {
        super.updateWalkAnimation(0);
    }

    /** The others it swims with. */
    public io.github.rowena151.endoverhaul.alive.Pod pod() {
        return pod;
    }

    /** In the air from a leap of its own: it falls back with a splash where a ridden one would glide. */
    private boolean breaching;

    /** In the air over the tears, after a leap or off an edge. */
    public boolean leaping() {
        return leaping;
    }

    /** Following a Lith's shadow. */
    public boolean underLith() {
        return shadowTarget != null && shadowTarget.isAlive();
    }

    /** On its way back from a shore or a wall it came up against. */
    public boolean turningBack() {
        return shoreBackoff > 0;
    }

    /** Frightened: the shore it was turning back from no longer matters. */
    public void forgetShore() {
        shoreBackoff = 0;
    }

    /** Turns to {@code yaw} and holds it for {@code ticks}, shores allowing. */
    public void swimTo(float yaw, int ticks) {
        driftYaw = yaw;
        driftTurn = ticks;
    }

    /** Server, with nobody steering: leaps clear of the tears along its heading, if there is open air over it and tears to come down on. Whether it did. */
    public boolean breach() {
        double surface = tearsSurface();
        if (leaping || isNoAi() || isVehicle() || isInLove() || Double.isNaN(surface) || getY() > surface) return false;
        if (!tearsAhead(getYRot())) return false;
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
        if (!level().noBlockCollision(this, getBoundingBox().move(0, 1, 0).expandTowards(fx * 8, 5, fz * 8))) return false;
        leaping = breaching = true;
        finGlide = 0;
        carry(getDeltaMovement());
        double power = MobLifeConfig.breachPower() * (0.85 + random.nextDouble() * 0.3);
        setDeltaMovement(getDeltaMovement().x + fx * EndOverhaulConfig.drifterLeapForward() * power * 0.6, EndOverhaulConfig.drifterLeapPower() * power,
                getDeltaMovement().z + fz * EndOverhaulConfig.drifterLeapForward() * power * 0.6);
        return true;
    }

    /** Ticks it makes no way of its own; and the floe or shore it has gone up to for the feel of it: where it lies before it, which way it faces, and how long it has left for that. */
    private int lie, floeTicks;
    @Nullable private Vec3 floe;
    private float floeYaw;
    private boolean atFloe;

    /** It lies where it is for {@code ticks}, as far as the tears let it. */
    public void lieStill(int ticks) {
        lie = ticks;
    }

    private boolean lying() {
        return lie > 0 || atFloe;
    }

    /** Lying with its nose to a floe. If there is one near, it goes there now and then for being asked. */
    public boolean atFloe() {
        if (floe == null && shoreBackoff == 0 && random.nextInt(40) == 0) findFloe();
        return floe != null && atFloe;
    }

    /** It has had enough of the floe. */
    public void leaveFloe() {
        floe = null;
        atFloe = false;
    }

    /** An edge no higher than the tears, straight ahead or to a side, with tears all the way there. */
    private void findFloe() {
        double surface = tearsSurface(), half = getBbWidth() * 0.5;
        if (Double.isNaN(surface)) return;
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            for (int i = 1; i <= 10; i++) {
                double x = getX() + d.getStepX() * i, z = getZ() + d.getStepZ() * i;
                BlockPos p = BlockPos.containing(x, surface - 0.2, z);
                if (isTears(level().getFluidState(p)) && tearsAt(x + d.getStepZ() * half, z - d.getStepX() * half) && tearsAt(x - d.getStepZ() * half, z + d.getStepX() * half)) continue;
                if (i <= half || !level().getBlockState(p).isFaceSturdy(level(), p, d.getOpposite()) || !level().getBlockState(p.above()).getCollisionShape(level(), p.above()).isEmpty()) break;
                double off = half + 0.05;
                floe = new Vec3(d.getStepX() == 0 ? getX() : p.getX() + 0.5 - d.getStepX() * (0.5 + off), getY(), d.getStepZ() == 0 ? getZ() : p.getZ() + 0.5 - d.getStepZ() * (0.5 + off));
                floeYaw = d.toYRot();
                floeTicks = 400;
                return;
            }
        }
    }

    /** A tick of going to the floe, or of lying at it; false once that is over. */
    private boolean toFloe() {
        if (--floeTicks <= 0 || hurtTime > 0 || isLeashed() || isInLove() || pod.withFriend() || pod.still() || pod.hurrying() || pod.rising()) {
            leaveFloe();
            return false;
        }
        Vec3 way = floe.subtract(position()).multiply(1, 0, 1);
        double d = way.length();
        boolean close = d < 2.5;
        swimTo(close ? floeYaw : (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, 20);
        turnToDriftYaw();
        if (close) {
            lie = 2;
            Vec3 v = getDeltaMovement();
            double s = d < 0.03 ? 0 : Math.min(0.06, d * 0.2) / d;
            setDeltaMovement(way.x * s, v.y, way.z * s);
        }
        if (!atFloe && d < 0.12 && Math.abs(Mth.wrapDegrees(floeYaw - getYRot())) < 4) {
            atFloe = true;
            floeTicks = 200;
            io.github.rowena151.endoverhaul.alive.antic.Pastimes.ask(this, "floe_sniff");
        }
        return true;
    }

    /** Whether the tears are open round {@code (x, z)}, {@code r} blocks out. */
    public boolean openTears(double x, double z, double r) {
        for (int i = 0; i < 8; i++) if (!tearsAt(x + r * Math.cos(i * Math.PI / 4), z + r * Math.sin(i * Math.PI / 4))) return false;
        return true;
    }

    /** Whether there are ten blocks of tears for it to leap over that way, as wide as it is. */
    private boolean tearsAhead(float degrees) {
        float yaw = degrees * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yaw), fz = Mth.cos(yaw), half = getBbWidth() * 0.5;
        for (int i = 0; i <= 10; i += 2) {
            double x = getX() + fx * i, z = getZ() + fz * i;
            if (!tearsAt(x + fz * half, z - fx * half) || !tearsAt(x - fz * half, z + fx * half)) return false;
        }
        return true;
    }

    /** It means to leap and a shore is in its way: it turns, as little as it must, to where the tears are open. */
    public void turnToOpenTears() {
        for (int i = 0; i <= 8; i++) {
            float to = getYRot() + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * 45;
            if (!tearsAhead(to)) continue;
            if (i > 0) swimTo(to, 40);
            return;
        }
    }

    private void turnToDriftYaw() {
        float yaw = Mth.approachDegrees(getYRot(), driftYaw, 3.0F);
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    /** The heading of the nearest drop (or tears) within drifterEdgeSearch blocks it could creep to, or its own heading if there is none. */
    public float wayOff() {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int reach = GravityConfig.drifterEdgeSearch(), best = reach + 1;
        float yaw = getYRot();
        for (int i = 0; i < 8; i++) {
            float to = i * 45.0F;
            double dx = -Mth.sin(to * Mth.DEG_TO_RAD), dz = Mth.cos(to * Mth.DEG_TO_RAD);
            for (int n = 1; n < best; n++) {
                int x = Mth.floor(getX() + dx * n), z = Mth.floor(getZ() + dz * n), y = getBlockY();
                if (!level().getBlockState(p.set(x, y + 1, z)).getCollisionShape(level(), p).isEmpty()) break; // too high to creep over
                if (!wayDown(p, x, y, z)) continue;
                // Wide enough for its body, not a hole it would creep over: open on to the far side of it, and to both sides.
                double half = getBbWidth() * 0.5;
                boolean wide = true;
                for (int k = 1; k <= Mth.ceil(getBbWidth()) && wide; k++) wide = wayDown(p, Mth.floor(getX() + dx * (n + k)), y, Mth.floor(getZ() + dz * (n + k)));
                for (int side = -1; side <= 1 && wide; side += 2)
                    wide = wayDown(p, Mth.floor(getX() + dx * (n + half) - dz * half * side), y, Mth.floor(getZ() + dz * (n + half) + dx * half * side));
                if (!wide) continue;
                best = n;
                yaw = to;
            }
        }
        return yaw;
    }

    /** Whether a column at height {@code y} drops away more than 4 blocks, or has tears to settle into. */
    private boolean wayDown(BlockPos.MutableBlockPos p, int x, int y, int z) {
        for (int down = 0; down <= 4; down++) {
            var st = level().getBlockState(p.set(x, y - down, z));
            if (isTears(st.getFluidState())) return true;
            if (!st.getCollisionShape(level(), p).isEmpty()) return false;
        }
        return true;
    }

    // ---- vines (Rowen 2026-12-22) ----

    /**
     * Server: a leaping or gliding Drifter tears the hanging vines its body passes through (tag {@link #TEARS_THROUGH}),
     * with their own break sound and drops. What hangs below the hole falls as it would for anyone, what is above stays,
     * and nothing else breaks. Needs mobGriefing. Swimming or creeping, it slips past them.
     */
    private void tearVines(ServerLevel sl) {
        Vec3 from = lastAt, to = position();
        lastAt = to;
        if (from == null || !isLarge() || isBaby() || !(isVehicle() || airborne)) return;
        double far = from.distanceTo(to), surface = tearsSurface();
        if (far < 0.12 || far > 16.0 || onGround() && far < 0.3) return; // still, creeping, or teleported
        if (!Double.isNaN(surface) && getY() < surface + 0.2 || inWater()) return;
        if (!net.neoforged.neoforge.event.EventHooks.canEntityGrief(sl, this)) return;
        java.util.Set<BlockPos> hit = new java.util.LinkedHashSet<>();
        int steps = Mth.ceil(far);
        for (int i = 0; i <= steps; i++) {
            net.minecraft.world.phys.AABB box = getBoundingBox().move(from.subtract(to).scale(1.0 - (double) i / steps)).deflate(0.05);
            for (BlockPos p : BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ), Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ)))
                if (sl.getBlockState(p).is(TEARS_THROUGH)) hit.add(p.immutable());
        }
        Player rider = getControllingPassenger() instanceof Player p ? p : null;
        for (BlockPos p : hit)
            if (sl.getBlockState(p).is(TEARS_THROUGH) && (rider == null || rider.mayBuild() && sl.mayInteract(rider, p))) sl.destroyBlock(p, true, this);
    }

    // ---- the second seat (Rowen 2026-12-22) ----

    @Override
    protected boolean canAddPassenger(net.minecraft.world.entity.Entity passenger) {
        if (!carries(this)) return super.canAddPassenger(passenger);
        return getPassengers().size() < SEATS && (passenger instanceof Player || !hasCreature()); // one seat is always a player's
    }

    /** Whether a creature (not a player) already sits on it. */
    private boolean hasCreature() {
        for (net.minecraft.world.entity.Entity e : getPassengers()) if (!(e instanceof Player)) return true;
        return false;
    }

    /** Whether {@code m} fits on a Drifter's back. */
    private boolean fits(Mob m) {
        return m != this && m.isAlive() && !m.isPassenger() && !m.isVehicle() && !(m instanceof VoidDrifter) && m.getBbWidth() <= getBbWidth() * 0.5F;
    }

    /** The nearest creature {@code player} is leading that could be put on its back. */
    @Nullable
    private Mob ledBy(Player player) {
        Mob best = null;
        for (Mob m : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(8.0), m -> fits(m) && m.getLeashHolder() == player))
            if (best == null || m.distanceToSqr(this) < best.distanceToSqr(this)) best = m;
        return best;
    }

    /** Server: like a boat, a Drifter someone keeps and nobody is steering picks up a peaceful creature that walks into it. */
    private void takeAboard() {
        if (!carries(this) || !isPersistenceRequired() || hasCreature() || getPassengers().size() >= SEATS || getControllingPassenger() instanceof Player) return;
        for (Mob m : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(0.2, 0.0, 0.2), m -> fits(m) && !m.isLeashed()
                && !(m instanceof net.minecraft.world.entity.monster.Enemy) && !(m instanceof net.minecraft.world.entity.animal.WaterAnimal)
                && !(m instanceof net.minecraft.world.entity.animal.frog.Frog)))
            if (m.startRiding(this)) return;
    }

    /** Alone, a rider sits in the middle; two sit one behind the other, the one who steers in front. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(net.minecraft.world.entity.Entity passenger, EntityDimensions dimensions, float partialTick) {
        Vec3 seat = super.getPassengerAttachmentPoint(passenger, dimensions, partialTick);
        if (getPassengers().size() < 2) return seat;
        double along = getPassengers().indexOf(passenger) == 0 ? 0.55 : -0.75;
        return seat.add(new Vec3(0.0, 0.0, along).yRot(-getYRot() * Mth.DEG_TO_RAD));
    }

    /**
     * Drifters gather under a Lith's shadow and follow it along its lane (Lith lanes are Drifter lanes). Steers toward
     * the point under the nearest Lith above within {@code drifters.lithShadowRange}; true while one is there.
     */
    public boolean followLithShadow() {
        double range = EndOverhaulConfig.drifterLithShadowRange();
        if (range <= 0 || isLeashed() || fromBucket()) return false; // wild ones only
        // Liths are rare and slow: look for one once a second, and keep aiming at it in between.
        if (shadowTarget == null || (tickCount + getId()) % 20 == 0) {
            shadowTarget = null;
            double bestD = range * range;
            for (var l : level().getEntitiesOfClass(io.github.rowena151.endoverhaul.lith.Lith.class,
                    new net.minecraft.world.phys.AABB(getX() - range, getY(), getZ() - range, getX() + range, getY() + 384, getZ() + range))) {
                double dx = l.getX() - getX(), dz = l.getZ() - getZ(), d = dx * dx + dz * dz;
                if (l.isAlive() && d < bestD) { shadowTarget = l; bestD = d; }
            }
        }
        var best = shadowTarget;
        if (best == null) return false;
        double dx = best.getX() - getX(), dz = best.getZ() - getZ();
        if (!best.isAlive() || dx * dx + dz * dz > range * range || best.getY() < getY()) {
            shadowTarget = null;
            return false;
        }
        if (dx * dx + dz * dz > 4.0) driftYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        return true;
    }

    /** The heading it is turning toward (for tests). */
    public float driftYaw() {
        return driftYaw;
    }

    /** Client: its trails, flare and fed light. */
    public DrifterLook look() {
        return look;
    }

    /** Its riders keep their breath under water: it stands still, neither spent nor won back. */
    public static void breathe(net.neoforged.neoforge.event.entity.living.LivingBreatheEvent e) {
        if (!e.canBreathe() && e.getEntity().getVehicle() instanceof VoidDrifter d && carries(d) && GravityConfig.drifterKeepsBreath()) e.setConsumeAirAmount(0);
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
        if (pipFood(held) && fed() < GravityConfig.drifterMaxFed()) {
            if (!level().isClientSide) {
                feedPip();
                held.consume(1, player);
                setPersistenceRequired();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isFood(held)) {
            InteractionResult r = super.mobInteract(player, hand);
            if (r.consumesAction()) {
                setPersistenceRequired(); // fed by someone: theirs now
                return r;
            }
        }
        if (carries(this) && player.isSecondaryUseActive() && held.isEmpty()) {
            // Sneaking with an empty hand sets a creature down.
            for (net.minecraft.world.entity.Entity e : getPassengers())
                if (!(e instanceof Player)) {
                    if (!level().isClientSide) e.stopRiding();
                    return InteractionResult.sidedSuccess(level().isClientSide);
                }
        }
        if (carries(this) && getPassengers().size() < SEATS && !player.isSecondaryUseActive()) {
            // A creature the player leads goes on first; the next click is the player's own.
            Mob led = hasCreature() ? null : ledBy(player);
            if (!level().isClientSide) {
                setPersistenceRequired();
                if (led == null || !led.startRiding(this)) player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    /**
     * Ridden like a horse: whoever sits on a large Drifter steers it (a Chorus Fruit on a Stick still gives a burst),
     * unless config mounts.saddleRequired asks for a Chorus Saddle (T17); then an unsaddled one drifts on with its rider.
     */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        if (carries(this) && io.github.rowena151.endoverhaul.mount.Mounts.steers(this) && getFirstPassenger() instanceof Player p) return p;
        return carries(this) ? null : super.getControllingPassenger(); // a creature on its back is cargo: it never steers
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        // Turns toward where the rider looks, a little slower than a horse: it is a big, soft thing. The turn eases out
        // and the nose follows the rider's pitch gently, rather than snapping to it (a saddle turns it faster).
        setYRot(io.github.rowena151.endoverhaul.mount.Mounts.turn(this, getYRot(), player.getYRot()));
        org.joml.Vector3f turning = mountTurning();
        setXRot(io.github.rowena151.endoverhaul.mount.MountMath.ease(getXRot(), player.getXRot() * turning.z, turning.y));
        yBodyRot = yHeadRot = getYRot();
        driftYaw = getYRot();
        steering.tickBoost();
        if (!isControlledByLocalInstance()) {
            // Another side flies it now: nothing of an earlier flight of our own (a riderless fall, a rider who got off) stays on.
            leaping = beached = soaring = false;
            pendingLeap = 0;
            fallTicks = 0;
            finGlide = 0;
        }
        super.tickRidden(player, input);
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        float control = control(), forward = player.zza <= 0 ? player.zza * Math.min(1.0F, 0.35F * control) : player.zza;
        return new Vec3(player.xxa * Math.min(1.0F, 0.5F * control), 0.0, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        double sprint = player.isSprinting() ? EndOverhaulConfig.drifterSprintFactor() : 1.0;
        return (float) (getAttributeValue(Attributes.MOVEMENT_SPEED) * EndOverhaulConfig.drifterRiddenSpeed() * sprint * steering.boostFactor() * io.github.rowena151.endoverhaul.mount.Mounts.speed(this));
    }

    /** The rider may sprint on it (vanilla only lets that happen for a vehicle that says so). */
    @Override
    public boolean canSprint() {
        return carries(this);
    }

    // ---- the leap (horse-style charged jump) ----

    @Override
    public void onPlayerJump(int jumpPower) {
        if (jumpPower <= 0) return;
        pendingLeap = (float) DrifterLeap.charge(jumpPower); // even a short press leaves the tears
    }

    @Override
    public boolean canJump() {
        return carries(this) && !leaping && (!Double.isNaN(tearsSurface()) || inWater() || onGround() && fed() > 0);
    }

    // ---- Fed pips, grazing and the glide (change plan 2026-12-20) ----

    public int fed() {
        return entityData.get(DATA_FED);
    }

    public void setFed(int n) {
        entityData.set(DATA_FED, Math.max(0, Math.min(n, GravityConfig.drifterMaxFed())));
    }

    /** The rider's client launches and spends its copy of the pip; the server spends the real one in {@link #handleStartJump}. */
    private void spendPip() {
        if (level().isClientSide) setFed(fed() - 1);
    }

    /** Whether {@code stack} fills a Fed pip: Driftberries, or Tendril Pods. */
    public static boolean pipFood(ItemStack stack) {
        return stack.is(io.github.rowena151.endoverhaul.registry.ModChorus.DRIFTBERRIES.get())
                || stack.is(io.github.rowena151.endoverhaul.registry.ModWorldgen.TENDRIL_PODS.get());
    }

    /** One more Fed pip, with a sound and sparkle; false if it is full. */
    public boolean feedPip() {
        if (fed() >= GravityConfig.drifterMaxFed()) return false;
        setFed(fed() + 1);
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.VOID_DRIFTER_EAT.get(), 0.8F, 0.8F + random.nextFloat() * 0.3F);
        if (level() instanceof ServerLevel sl)
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.6, getZ(), 6, getBbWidth() * 0.2, 0.2, getBbWidth() * 0.2, 0.02);
        return true;
    }

    /** Server, every 10 ticks: it grazes one ripe Driftvine berry within drifterGrazeReach, at most every drifterGrazeTicks. */
    public void graze() {
        if (fed() >= GravityConfig.drifterMaxFed() || level().getGameTime() - grazedAt < GravityConfig.drifterGrazeTicks()) return;
        double r = GravityConfig.drifterGrazeReach();
        net.minecraft.world.phys.AABB box = getBoundingBox().inflate(r);
        for (BlockPos p : BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ), Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ))) {
            var st = level().getBlockState(p);
            if (!st.hasProperty(io.github.rowena151.endoverhaul.chorus.Driftvine.BERRIES) || !st.getValue(io.github.rowena151.endoverhaul.chorus.Driftvine.BERRIES)) continue;
            if (!(st.getBlock() instanceof io.github.rowena151.endoverhaul.chorus.DriftvineBlock || st.getBlock() instanceof io.github.rowena151.endoverhaul.chorus.DriftvinePlantBlock)) continue;
            level().setBlock(p, st.setValue(io.github.rowena151.endoverhaul.chorus.Driftvine.BERRIES, false), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            grazedAt = level().getGameTime();
            feedPip();
            return;
        }
    }

    @Override
    public void handleStartJump(int jumpPower) {
        boolean tears = !Double.isNaN(leapSurface());
        if (!tears && inWater()) {
            // Deep in water it surges, no leap: a rush of bubbles off its fins.
            if (level() instanceof ServerLevel sl) {
                playSound(io.github.rowena151.endoverhaul.registry.ModSounds.VOID_DRIFTER_SPLASH.get(), 0.7F, 1.3F);
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.BUBBLE, getX(), getY() + getBbHeight() * 0.4, getZ(), 40, getBbWidth() * 0.5, 0.3, getBbWidth() * 0.5, 0.1);
            }
            return;
        }
        if (tears && DrifterLeap.charge(jumpPower) >= 1.0) fullLeap = true;
        // A full-charge breach, or a hop off dry ground, spends a Fed pip (the same rule steer() follows on the rider's client).
        if (!tears && onGround() && fed() > 0) {
            setFed(fed() - 1);
            return;
        }
        if (tears && fed() > 0 && DrifterLeap.charge(jumpPower) >= 1.0) setFed(fed() - 1);
        // The launch, for everyone near (a sound played on the rider's client alone is heard by no one): the harder
        // the charge, the louder and deeper, with a burst of tears thrown up where it left them.
        if (level() instanceof ServerLevel sl) {
            float charge = (float) DrifterLeap.charge(jumpPower);
            sl.playSound(null, getX(), getY(), getZ(), io.github.rowena151.endoverhaul.registry.ModSounds.VOID_DRIFTER_LEAP.get(), getSoundSource(),
                    0.6F + charge, 1.3F - 0.5F * charge);
            double surface = leapSurface();
            double y = Double.isNaN(surface) ? getY() + 0.5 : surface + 0.1;
            int burst = Math.round(60 * charge);
            sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), getX(), y, getZ(), burst, getBbWidth() * 0.4, 0.2, getBbWidth() * 0.4, 0.25);
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.DRAGON_BREATH, getX(), y, getZ(), burst / 2, getBbWidth() * 0.3, 0.1, getBbWidth() * 0.3, 0.08);
        }
    }

    /** Server: a leap has come back down onto the tears. */
    private void splashDown(ServerLevel sl, double surface) {
        airborne = false;
        sl.playSound(null, getX(), getY(), getZ(), io.github.rowena151.endoverhaul.registry.ModSounds.VOID_DRIFTER_SPLASH.get(), getSoundSource(), 1.2F, 0.9F);
        triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "splash");
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), getX(), surface + 0.1, getZ(), 50, getBbWidth() * 0.5, 0.1, getBbWidth() * 0.5, 0.2);
    }

    @Override
    public void handleStopJump() {
    }

    /** Off its back in the middle of a leap: Slow Falling long enough to come down from the top of one (T17). */
    @Override
    protected void removePassenger(net.minecraft.world.entity.Entity passenger) {
        super.removePassenger(passenger);
        fullLeap = false;
        if (!level().isClientSide && (leaping || airborne || Double.isNaN(tearsSurface()) && !inWater() && !groundBelow(getX(), getZ())) && passenger instanceof LivingEntity l && EndOverhaulConfig.drifterDismountSlowFall() > 0) {
            l.resetFallDistance();
            l.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING,
                    EndOverhaulConfig.drifterDismountSlowFall(), 0, false, false, true));
        }
    }

    @Override
    public int getJumpCooldown() {
        return leaping ? 1 : 0;
    }

    /** Whether sturdy ground, and no tears, lies within 2 blocks under this spot at its height. */
    private boolean groundBelow(double x, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy <= 2; dy++) {
            p.set(Mth.floor(x), getBlockY() - dy, Mth.floor(z));
            if (isTears(level().getFluidState(p))) return false;
            if (level().getBlockState(p).isFaceSturdy(level(), p, net.minecraft.core.Direction.UP)) return true;
        }
        return false;
    }

    @Override
    public boolean boost() {
        return steering.boost(getRandom());
    }

    // ---- breeding ----

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.CHORUS_FRUIT) || stack.is(io.github.rowena151.endoverhaul.registry.ModWorldgen.TENDRIL_PODS.get());
    }

    /**
     * The Tendril Pods lure: steers toward the nearest player within {@code kelpForest.podLureRange} holding pods, the
     * way cows follow wheat; true while one is there.
     */
    public boolean followPods() {
        double range = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.kelpPodLureRange();
        if (range <= 0 || isLeashed()) return false;
        var pods = io.github.rowena151.endoverhaul.registry.ModWorldgen.TENDRIL_PODS.get();
        Player lure = level().getNearestPlayer(getX(), getY(), getZ(), range,
                e -> e instanceof Player p && !p.isSpectator() && (p.getMainHandItem().is(pods) || p.getOffhandItem().is(pods)));
        if (lure == null) return false;
        double dx = lure.getX() - getX(), dz = lure.getZ() - getZ();
        double stop = getBbWidth() * 0.5 + 1.5; // close enough: hold the heading, don't push the player
        if (dx * dx + dz * dz > stop * stop) driftYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        return true;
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
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.BUCKET_ENTITY_DATA, stack, t -> {
            t.putInt("Age", getAge());
            t.putDouble("Marrow", io.github.rowena151.endoverhaul.boneshoals.DragonMarrow.added(this));
        });
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        io.github.rowena151.endoverhaul.boneshoals.DragonMarrow.add(this, tag.getDouble("Marrow")); // before its health, which may need the room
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
        return io.github.rowena151.endoverhaul.registry.ModSounds.VOID_DRIFTER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.VOID_DRIFTER_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return (isLarge() ? 0.7F : 1.0F) + (random.nextFloat() - 0.5F) * 0.1F;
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

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.VOID_DRIFTER_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return io.github.rowena151.endoverhaul.config.EndOverhaulConfig.drifterCallInterval(); // a rare, distant call
    }
}
