package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.RidingConfig;
import io.github.rowena151.endoverhaul.mixin.LivingEntityJumpingAccessor;
import io.github.rowena151.endoverhaul.mount.RidingLessons;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.combat.FightBack;
import io.github.rowena151.endoverhaul.combat.LeapGoal;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.FightBackConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Vaulter (the Looper, T12): a fat chorus-husk inchworm of the outer-island Chorus Grove, and the End's mount for
 * island tops. It is shy of being looked at: a player staring at its face makes it back away, and it will not take food
 * under a stare. Fed Driftberries where it cannot see you looking, it may take you as its owner. Ridden, a held jump
 * charges it (the end-rod nubs along its spine light one by one, tail to head, and it draws itself into an arch);
 * released, it snaps straight and leaps, about five normal jumps high at a full charge, then glides down. Neither it nor
 * its rider takes fall damage. Struck, a wild one butts back once with that same leap ({@link ButtGoal}). Wild ones hop about on their own, only toward ground they can reach. Drops Vaulter Husks.
 */
public class Vaulter extends TamableAnimal implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, io.github.rowena151.endoverhaul.mount.ChorusSaddleable,
        net.minecraft.world.entity.PlayerRideableJumping {
    private static final String MODEL = "vaulter";
    /** Nubs on its spine (the model's charge meter). */
    public static final int NUBS = 7;
    public static final byte GROUND = 0, RISING = 1, GLIDING = 2, WINDED = 3;
    private static final RawAnimation WALK = Anims.loop(MODEL, "walk"), CHARGE = Anims.loop(MODEL, "charge"),
            LEAP = Anims.hold(MODEL, "leap"), GLIDE = Anims.loop(MODEL, "glide"), SIT = Anims.loop(MODEL, "sit"), DEATH = Anims.hold(MODEL, "death"), LIES_FLAT = Anims.loop(MODEL, "cower");

    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_rear", "idle_stretch", "idle_roll", "idle_itch", "idle_nod", "idle_listen");
    /** The walk clip's ground at controller speed 1 (scripts/models/vaulter_anims.py prints it): its ends hold at this. */
    private static final double WALK_BPS = 1.07, GALLOP_BPS = 2.56;
    private static final RawAnimation GALLOP = Anims.loop(MODEL, "gallop");
    /** Client side: in the long loop (with hysteresis). */
    private boolean galloping;

    private static final EntityDataAccessor<Integer> DATA_CHARGE = SynchedEntityData.defineId(Vaulter.class, EntityDataSerializers.INT);
    /** Spine nubs lit for show ({@link #showNubs}). */
    private static final EntityDataAccessor<Byte> DATA_SHOWN = SynchedEntityData.defineId(Vaulter.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_PHASE = SynchedEntityData.defineId(Vaulter.class, EntityDataSerializers.BYTE);
    /**
     * The server's leap tuning, synced: a ridden leap is launched and flown on the rider's client, and config is not
     * synced, so the client flies it by these. (chargeTicks, leapJumpMultiple, leapForward) and (airDrag,
     * glideFallSpeed, chainCharge).
     */
    private static final EntityDataAccessor<org.joml.Vector3f> DATA_TUNE_A = SynchedEntityData.defineId(Vaulter.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<org.joml.Vector3f> DATA_TUNE_B = SynchedEntityData.defineId(Vaulter.class, EntityDataSerializers.VECTOR3);
    /** (driftLeapForward, glideSteer, unused): a leap's forward speed in a Drift field, as a multiple of a normal one, and how its glide turns. */
    private static final EntityDataAccessor<org.joml.Vector3f> DATA_TUNE_C = SynchedEntityData.defineId(Vaulter.class, EntityDataSerializers.VECTOR3);
    /** Wearing a Chorus Saddle (T17), and the server's saddle handling (Mounts.handling()). */
    private static final EntityDataAccessor<Boolean> DATA_SADDLED = SynchedEntityData.defineId(Vaulter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<org.joml.Vector3f> DATA_HANDLING = SynchedEntityData.defineId(Vaulter.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<org.joml.Vector3f> DATA_TURNING = SynchedEntityData.defineId(Vaulter.class, EntityDataSerializers.VECTOR3);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    /** In the air from a leap (on the side that moves it, and on the server for the animation phase). */
    private boolean leaping;
    private int leapTicks;
    /** Height it left the ground from, and whether it has been seen clear of it since (a ridden one is moved by its
     *  rider's client, so the server may not see it rise for a few ticks). */
    private double takeoffY;
    private boolean risen;
    /** Server: height last tick, to tell the rise of a leap from its glide. */
    private double lastY;
    /** Server: whether it last moved up, not down (a ridden one is moved by packets, not every tick). */
    private boolean wentUp;
    /** Ticks of the current charge (both sides keep their own count; the server's is synced for the nubs). */
    private int chargeTicks;
    /** Client: how far into its arch it is drawn (0..1), last tick and this, eased toward the charge. */
    private float archO, arch;
    /** Client: the share of its inching hump that shows: whole, its back rose a block through a rider at every step. */
    private float humpO = 1, hump = 1;
    private static final float RIDDEN_HUMP = 0.3F;
    /** Server: ticks it stays wary of food after being stared at while offered some. */
    private int spooked;
    /** Server, tamed: the last ground it stood on (docs/19's return after a fall), and ticks left before it is back. */
    @javax.annotation.Nullable
    private BlockPos lastGround;
    /** The dimension {@link #lastGround} is in. */
    @javax.annotation.Nullable
    private String lastGroundDim;
    private int returning, inTears;
    private boolean wasNoAi;

    public Vaulter(EntityType<? extends Vaulter> type, Level level) {
        super(type, level);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(EndOverhaulConfig.vaulterSpeed());
        var health = getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(EndOverhaulConfig.vaulterHealth());
            setHealth(getMaxHealth());
        }
        if (!level.isClientSide) {
            entityData.set(DATA_TUNE_A, new org.joml.Vector3f(EndOverhaulConfig.vaulterChargeTicks(), (float) EndOverhaulConfig.vaulterLeapMultiple(),
                    (float) EndOverhaulConfig.vaulterLeapForward()));
            entityData.set(DATA_TUNE_B, new org.joml.Vector3f((float) EndOverhaulConfig.vaulterAirDrag(), (float) EndOverhaulConfig.vaulterGlideFallSpeed(),
                    (float) EndOverhaulConfig.vaulterChainCharge()));
            entityData.set(DATA_TUNE_C, new org.joml.Vector3f((float) EndOverhaulConfig.vaulterDriftLeapForward(), (float) RidingConfig.vaulterGlideSteer(), 0.0F));
            entityData.set(DATA_HANDLING, io.github.rowena151.endoverhaul.mount.Mounts.handling());
            entityData.set(DATA_TURNING, io.github.rowena151.endoverhaul.mount.Mounts.turning(EndOverhaulConfig.vaulterTurnDegrees(), 0.0));
        }
    }

    /** Ticks to a full charge (the server's config, synced). */
    public int fullCharge() {
        return Math.max(1, Math.round(entityData.get(DATA_TUNE_A).x));
    }

    private double leapMultiple() {
        return entityData.get(DATA_TUNE_A).y;
    }

    private double leapForward() {
        return entityData.get(DATA_TUNE_A).z;
    }

    /** Whether a Drift field's low gravity is on it (the field's modifier, synced with its attributes). */
    public boolean inDriftField() {
        var g = getAttribute(Attributes.GRAVITY);
        return g != null && g.getModifier(io.github.rowena151.endoverhaul.shelf.DriftFields.MODIFIER) != null;
    }

    /** Forward speed of a full leap from here: further in a Drift field (docs/19: twice as far there). */
    private double leapForwardHere() {
        return inDriftField() ? leapForward() * entityData.get(DATA_TUNE_C).x : leapForward();
    }

    private double airDrag() {
        return entityData.get(DATA_TUNE_B).x;
    }

    private double glideSpeed() {
        return entityData.get(DATA_TUNE_B).y;
    }

    private double chainCharge() {
        return entityData.get(DATA_TUNE_B).z;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 1024.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_CHARGE, 0);
        b.define(DATA_SHOWN, (byte) 0);
        b.define(DATA_PHASE, GROUND);
        b.define(DATA_TUNE_A, new org.joml.Vector3f(30.0F, 5.0F, 0.5F));
        b.define(DATA_TUNE_B, new org.joml.Vector3f(0.98F, 0.16F, 0.5F));
        b.define(DATA_TUNE_C, new org.joml.Vector3f(1.4F, 0.1F, 0.0F));
        b.define(DATA_SADDLED, false);
        b.define(DATA_HANDLING, new org.joml.Vector3f(1.15F, 1.5F, 0.0F));
        b.define(DATA_TURNING, new org.joml.Vector3f(15.0F, 0.35F, 0.0F));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new ButtGoal());
        goalSelector.addGoal(2, new BoltGoal());
        goalSelector.addGoal(3, new GuardGoal());
        // Shy: a wild one backs away from a player staring at its face.
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 10.0F, 1.0, 1.3, e -> !isTame() && e instanceof Player p && isStaredAtBy(p)));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new WildLeapGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ---- animation ----

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // The charge clip is the full arch; the renderer scales it by arch(), so it builds as the nubs light.
        controllers.add(Anims.gaitController(this, "base", 5, state -> {
            String pose = Anims.tourPose(this);
            if (pose != null) return state.setAndContinue(Anims.loopOrHold(MODEL, pose));
            RawAnimation a = basePose();
            // The inchworm's ends hold the ground: play the loop at the pace the body covers (a calf is half size), the
            // long loop from a quick wander up to a ridden run (about 8.6 blocks/s).
            double ground = Math.hypot(getX() - xo, getZ() - zo) * 20, size = isBaby() ? 0.5 : 1;
            state.setControllerSpeed(a == WALK ? Anims.gaitFor(ground, WALK_BPS * size, 0.2F, 2.0F)
                    : a == GALLOP ? Anims.gaitFor(ground, GALLOP_BPS * size, 0.5F, 3.5F)
                    : a == null && isBaby() ? 1.25F : 1);
            return state.setAndContinue(a != null ? a : IDLES.pick(this));
        }));
        controllers.add(Anims.moods(this, MODEL, true));
        controllers.add(Anims.actions(this, MODEL, "land", "eat", "refuse", "hurt"));
    }

    /** The base clip now, or null for one of its idles. */
    private RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        byte phase = phase();
        if (phase == RISING) return LEAP;
        if (phase == GLIDING) return GLIDE;
        if (phase == WINDED) return LIES_FLAT;
        if (charge() > 0) return CHARGE;
        if (isInSittingPose()) return SIT;
        // By ground covered alone: pushing at a wall it must not inch on the spot (the loop slides its root).
        double ground = Math.hypot(getX() - xo, getZ() - zo) * 20 / (isBaby() ? 0.5 : 1);
        if (ground <= 0.1) {
            galloping = false;
            return null; // an idle
        }
        galloping = ground > (galloping ? 1.4 : 1.8);
        return galloping ? GALLOP : WALK;
    }

    /** Its death animation (1.4 s, after a 5-tick blend) plays out before it goes. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= 33 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    // ---- state ----

    /** Ticks of charge held now (the server's own count; on a client, as last synced or as its rider builds it). */
    public int charge() {
        return level().isClientSide ? entityData.get(DATA_CHARGE) : chargeTicks;
    }

    /**
     * Sets the charge. The server sends it only when a nub lights or goes out, or the charge starts, fills or is spent
     * (T17: a packet a nub, not a packet a tick); watchers' clients ease the arch between, and the rider's client keeps
     * its own count.
     */
    private void setCharge(int ticks) {
        int before = chargeTicks;
        chargeTicks = ticks;
        int full = fullCharge();
        if (level().isClientSide || ticks == 0 || before == 0 || ticks >= full
                || VaulterLeap.litNubs(VaulterLeap.charge(before, full), NUBS) != VaulterLeap.litNubs(VaulterLeap.charge(ticks, full), NUBS))
            entityData.set(DATA_CHARGE, ticks);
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
        return isTame() && !isBaby();
    }

    @Override
    public org.joml.Vector3f mountHandling() {
        return entityData.get(DATA_HANDLING);
    }

    @Override
    public org.joml.Vector3f mountTurning() {
        return entityData.get(DATA_TURNING);
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        io.github.rowena151.endoverhaul.mount.Mounts.dropSaddle(this);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (isChorusSaddled()) tag.putBoolean("ChorusSaddle", true);
        if (lastGround != null && lastGroundDim != null) {
            tag.putLong("LastGround", lastGround.asLong());
            tag.putString("LastGroundDim", lastGroundDim);
        }
        if (returning > 0) {
            tag.putInt("Returning", returning);
            tag.putBoolean("WasNoAi", wasNoAi);
        }
    }

    /** The charge as a share of a full one (0..1). */
    public double chargeFraction() {
        return VaulterLeap.charge(charge(), fullCharge());
    }

    /** How many spine nubs are lit (the charge meter, drawn by the renderer). */
    public int litNubs() {
        return Math.max(entityData.get(DATA_SHOWN), VaulterLeap.litNubs(chargeFraction(), NUBS));
    }

    private int shownUntil;

    /** Server: {@code n} of its spine nubs light for the next few ticks, with no leap behind them. Call it every tick while they should. */
    public void showNubs(int n) {
        if (n > entityData.get(DATA_SHOWN)) playSound(ModSounds.VAULTER_CHARGE.get(), 0.5F, 0.7F + 0.12F * n);
        entityData.set(DATA_SHOWN, (byte) Mth.clamp(n, 0, NUBS));
        shownUntil = tickCount + 3;
    }

    /** Client: how far into its arch it is drawn at {@code partialTick} (0 straight, 1 the full arch). */
    public float arch(float partialTick) {
        return Mth.lerp(partialTick, archO, arch);
    }

    /** Client: how much of its gait's bend shows now (0.3..1): eased, so mounting it or landing does not snap its back. */
    public float hump(float partialTick) {
        return Mth.lerp(partialTick, humpO, hump);
    }

    /** On the ground, rising from a leap, or gliding down from one (synced). */
    public byte phase() {
        return entityData.get(DATA_PHASE);
    }

    public boolean isLeaping() {
        return leaping;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Charge")) setCharge(Math.max(0, tag.getInt("Charge"))); // a held charge, for summons (the screenshot tour)
        setChorusSaddled(tag.getBoolean("ChorusSaddle"));
        lastGround = tag.contains("LastGround") && tag.contains("LastGroundDim") ? BlockPos.of(tag.getLong("LastGround")) : null;
        lastGroundDim = lastGround != null ? tag.getString("LastGroundDim") : null;
        returning = tag.getInt("Returning");
        wasNoAi = tag.getBoolean("WasNoAi");
        if (returning > 0) setInvisible(true); // still away (invisibility is not saved by itself)
        // Speed and health are config: a kept Vaulter takes the current values rather than the ones saved with it.
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(EndOverhaulConfig.vaulterSpeed());
        var health = getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(EndOverhaulConfig.vaulterHealth());
    }

    /** Its spawner picks sturdy ground in its habitat; the End's darkness is no reason to refuse it (as with Grazers). */
    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isTame() && !hasCustomName() && !isLeashed() && !isVehicle();
    }

    // ---- the stare ----

    /** Where its blunt front end is: the end of the body along its heading. */
    public Vec3 facePosition() {
        float rad = yBodyRot * Mth.DEG_TO_RAD;
        double reach = getBbWidth() * 0.5 + 0.6;
        return new Vec3(getX() - Mth.sin(rad) * reach, getY() + getBbHeight() * 0.5, getZ() + Mth.cos(rad) * reach);
    }

    /**
     * A stare: {@code p} stands in front of its face (within faceConeDegrees of its heading, within stareRange) and looks
     * at that face (within stareConeDegrees), with nothing in between. Spectators and players in a carved pumpkin never
     * stare, as with an Enderman.
     */
    public boolean isStaredAtBy(Player p) {
        if (p.isSpectator() || !p.isAlive()) return false;
        if (p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(net.minecraft.world.item.Items.CARVED_PUMPKIN)) return false;
        Vec3 face = facePosition(), eye = p.getEyePosition();
        Vec3 toEye = eye.subtract(face);
        double dist = toEye.length();
        double range = EndOverhaulConfig.vaulterStareRange();
        if (dist > range || dist < 1.0E-3) return false;
        float rad = yBodyRot * Mth.DEG_TO_RAD;
        Vec3 heading = new Vec3(-Mth.sin(rad), 0, Mth.cos(rad));
        Vec3 flat = new Vec3(toEye.x, 0, toEye.z);
        if (flat.lengthSqr() > 1.0E-6 && heading.dot(flat.normalize()) < Math.cos(Math.toRadians(EndOverhaulConfig.vaulterFaceCone()))) return false;
        Vec3 look = p.getViewVector(1.0F).normalize();
        if (look.dot(toEye.scale(-1.0 / dist)) < Math.cos(Math.toRadians(EndOverhaulConfig.vaulterStareCone()))) return false;
        return p.hasLineOfSight(this);
    }

    // ---- taming, sitting, riding ----

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ModChorus.DRIFTBERRIES.get());
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (returning > 0) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        boolean client = level().isClientSide;
        if (!isTame() && isFood(held) && !isBaby()) {
            if (client) return InteractionResult.CONSUME;
            if (spooked > 0 || isStaredAtBy(player)) {
                // It will not eat with you looking it in the face: it rears away, and stays wary for a while.
                if (spooked <= 0) spooked = EndOverhaulConfig.vaulterSpookTicks();
                triggerAnim(Anims.ACTION, "refuse");
                playSound(ModSounds.VAULTER_REFUSE.get(), 1.0F, 0.9F + random.nextFloat() * 0.2F);
                player.displayClientMessage(Component.translatable("message.endoverhaul.vaulter.stared"), true);
                return InteractionResult.CONSUME;
            }
            usePlayerItem(player, hand, held);
            triggerAnim(Anims.ACTION, "eat");
            playSound(ModSounds.VAULTER_EAT.get(), 1.0F, 1.0F);
            if (random.nextDouble() < EndOverhaulConfig.vaulterTameChance()
                    && !net.neoforged.neoforge.event.EventHooks.onAnimalTame(this, player)) {
                tame(player);
                navigation.stop();
                setOrderedToSit(false);
                setPersistenceRequired();
                level().broadcastEntityEvent(this, (byte) 7); // hearts
            } else {
                level().broadcastEntityEvent(this, (byte) 6); // smoke
            }
            return InteractionResult.SUCCESS;
        }
        if (isTame() && isFood(held) && getHealth() < getMaxHealth() && !isInLove()) {
            if (!client) {
                usePlayerItem(player, hand, held);
                heal(4.0F);
                triggerAnim(Anims.ACTION, "eat");
                playSound(ModSounds.VAULTER_EAT.get(), 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (isFood(held)) {
            InteractionResult r = super.mobInteract(player, hand); // breeding: two tamed ones
            if (r.consumesAction()) return r;
        }
        if (isTame() && isOwnedBy(player) && held.isEmpty() && player.isSecondaryUseActive()) {
            if (!client) {
                setOrderedToSit(!isOrderedToSit());
                jumping = false;
                navigation.stop();
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (isTame() && !isBaby() && !isVehicle() && !player.isSecondaryUseActive() && held.isEmpty()) {
            if (!client) {
                setOrderedToSit(false);
                setInSittingPose(false);
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(client);
        }
        return super.mobInteract(player, hand);
    }

    /**
     * Whether {@code rider} can steer it: any rider of a grown tamed Vaulter, no saddle needed, unless config
     * mounts.saddleRequired asks for a Chorus Saddle (T17).
     */
    protected boolean steerableBy(Player rider) {
        return isTame() && !isBaby() && io.github.rowena151.endoverhaul.mount.Mounts.steers(this);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        if (getFirstPassenger() instanceof Player p && steerableBy(p)) return p;
        return super.getControllingPassenger();
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        // Vanilla's drag on what a client drives took about a block off every ridden leap; its glide has its own maths.
        if (leaping && isControlledByLocalInstance()) io.github.rowena151.endoverhaul.mount.Mounts.undoClientDrag(this);
        // Turns to where the rider looks, a little slower than a horse, easing out at the end of a turn (a saddle turns it faster).
        setYRot(io.github.rowena151.endoverhaul.mount.Mounts.turn(this, getYRot(), player.getYRot()));
        setXRot(0.0F);
        yRotO = yBodyRot = yHeadRot = getYRot();
        boolean held = ((LivingEntityJumpingAccessor) player).endoverhaul$jumping();
        if (held && !leaping && standing()) {
            int full = fullCharge();
            int before = chargeTicks;
            setCharge(Math.min(full, chargeTicks + 1));
            if (!level().isClientSide) chargeSound(before);
        } else if (!held && chargeTicks > 0) {
            double c = VaulterLeap.charge(chargeTicks, fullCharge());
            setCharge(0);
            if (!leaping && (standing() || justLeft())) {
                if (c >= 0.95) fullLeap = true;
                leap(c);
            }
        } else if (held && leaping && chargeTicks > 0) {
            setCharge(0);
        }
        super.tickRidden(player, input);
    }

    /** A rising chime each time another nub lights. */
    private void chargeSound(int before) {
        int full = fullCharge();
        int was = VaulterLeap.litNubs(VaulterLeap.charge(before, full), NUBS), now = litNubs();
        if (now > was) playSound(ModSounds.VAULTER_CHARGE.get(), 0.6F, 0.7F + 0.12F * now);
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        // Gathered into its arch it does not walk; in the air the rider can only nudge it.
        if (chargeTicks > 0) return Vec3.ZERO;
        float forward = player.zza <= 0 ? player.zza * 0.3F : player.zza;
        return new Vec3(player.xxa * 0.4F, 0.0, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * io.github.rowena151.endoverhaul.mount.Mounts.speed(this);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        // The rider sits on the plate of its middle segment, lifted with the arch as it charges.
        double arch = 21.0 / 16.0 * Math.sin(chargeFraction() * Math.PI / 2);
        return new Vec3(0.0, 0.72 + arch, 0.0);
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction callback) {
        super.positionRider(passenger, callback);
        if (passenger instanceof LivingEntity l) l.yBodyRot = yBodyRot;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        fullLeap = chained = false;
        setCharge(0);
        // Off its back in the middle of a leap: the glide carries over to the rider for long enough to land softly.
        if (!level().isClientSide && (leaping || !standing()) && passenger instanceof LivingEntity l && EndOverhaulConfig.vaulterDismountSlowFall() > 0) {
            l.resetFallDistance();
            l.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, EndOverhaulConfig.vaulterDismountSlowFall(), 0, false, false, true));
        }
    }

    // ---- the horse jump bar, showing its own charge (client/RidingClient fills it) ----

    /** The charge its rider's client has built itself (0..1), not the server's word, which comes a nub at a time. */
    public double riderCharge() {
        return VaulterLeap.charge(chargeTicks, fullCharge());
    }

    /** The bar shows for whoever steers it. */
    @Override
    public boolean canJump() {
        return getControllingPassenger() instanceof Player;
    }

    /** Nothing here: it reads the held key itself (tickRidden), for its charge is longer than a horse's. */
    @Override
    public void onPlayerJump(int jumpPower) {}

    @Override
    public void handleStartJump(int jumpPower) {}

    @Override
    public void handleStopJump() {}

    /** In the air the bar shows it cannot charge. */
    @Override
    public int getJumpCooldown() {
        return leaping ? 1 : 0;
    }

    // ---- learning to ride it ----

    /** Server: since its rider got on, a leap at a full charge, and a landing with jump held. */
    private boolean fullLeap, chained;
    private final RidingLessons lessons = new RidingLessons(this, java.util.List.of(
            new RidingLessons.Step("saddle", p -> isTame() && !io.github.rowena151.endoverhaul.mount.Mounts.steers(this) && RidingLessons.pushing(p), null, 0),
            new RidingLessons.Step("vaulter.chain", p -> phase() == GLIDING, p -> chained, 1, RidingLessons.JUMP),
            new RidingLessons.Step("go", p -> getControllingPassenger() == p && phase() == GROUND, RidingLessons::forward, 20, RidingLessons.FORWARD),
            new RidingLessons.Step("vaulter.leap", p -> getControllingPassenger() == p && phase() == GROUND, p -> fullLeap, 1, RidingLessons.JUMP)));

    /** What it teaches its rider (tests). */
    public RidingLessons lessons() {
        return lessons;
    }

    // ---- the leap ----

    /**
     * On the ground. The server does not see onGround for a Vaulter its rider moves (a rider's client sends positions,
     * and a still one moves by zero), so it also looks for ground just under its feet.
     */
    public boolean standing() {
        return onGround() || getDeltaMovement().y <= 0.0 && !level().noCollision(this, getBoundingBox().move(0.0, -0.06, 0.0));
    }

    /**
     * Server, ridden: let go of jump, its rider's client has already launched it by the time the server hears of either, so
     * it is a step or two off the ground here. Without this the server never saw a ridden leap: no launch sound, sparks,
     * leap or glide animation, for anyone (found by the "mounts" tour, 2026-12-22). It must be on its way up: knocked off
     * a ledge with a charge held, it is falling, and its client does not leap.
     */
    private boolean justLeft() {
        return !level().isClientSide && !isControlledByLocalInstance() && (getY() == lastY ? wentUp : getY() > lastY) && !level().noCollision(this, getBoundingBox().expandTowards(0.0, -3.0, 0.0));
    }

    /**
     * Snaps straight and leaps at {@code charge} (0..1) along its heading. Moves it only on the side that moves it (the
     * rider's client when ridden, the server otherwise); the server also plays the launch for everyone.
     */
    public void leap(double charge) {
        double up = VaulterLeap.up(charge, leapMultiple());
        double fwd = VaulterLeap.forward(charge, leapForwardHere());
        float rad = getYRot() * Mth.DEG_TO_RAD;
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x * 0.5 - Mth.sin(rad) * fwd, up, v.z * 0.5 + Mth.cos(rad) * fwd);
        hasImpulse = true;
        leaping = true;
        leapTicks = 0;
        takeoffY = getY();
        risen = false;
        setOnGround(false);
        resetFallDistance();
        if (level() instanceof ServerLevel sl) {
            entityData.set(DATA_PHASE, RISING);
            lastY = getY();
            float c = (float) charge;
            sl.playSound(null, getX(), getY(), getZ(), ModSounds.VAULTER_LEAP.get(), getSoundSource(), 0.6F + 0.6F * c, 1.2F - 0.4F * c);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), Math.round(4 + 16 * c), getBbWidth() * 0.4, 0.3, getBbWidth() * 0.4, 0.05);
            sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), getX(), getY() + 0.1, getZ(), Math.round(10 + 30 * c), getBbWidth() * 0.5, 0.1, getBbWidth() * 0.5, 0.1);
        }
    }

    @Override
    public void travel(Vec3 input) {
        Vec3 before = getDeltaMovement();
        super.travel(input);
        if (!leaping || onGround()) return;
        // In the air from a leap: it carries its momentum further than air would let it (vanilla keeps 91% a tick),
        // and past the top it glides, falling no faster than the configured glide speed.
        Vec3 v = getDeltaMovement();
        double keep = airDrag() / 0.91;
        double vx = v.x * keep, vz = v.z * keep;
        double maxH = Math.hypot(before.x, before.z);
        double h = Math.hypot(vx, vz);
        if (h > maxH && h > 1.0E-6 && maxH > 0.05) {
            vx *= maxH / h; // never faster than it went in (the rider's nudge steers, it does not accelerate it)
            vz *= maxH / h;
        }
        if (v.y < 0 && getControllingPassenger() instanceof Player) {
            // Past the top its rider steers: the way it drifts comes round to where it faces, no faster and no slower.
            double[] turned = VaulterLeap.steer(vx, vz, getYRot() * Mth.DEG_TO_RAD, entityData.get(DATA_TUNE_C).y);
            vx = turned[0];
            vz = turned[1];
        }
        setDeltaMovement(vx, VaulterLeap.glide(v.y, glideSpeed()), vz);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            archO = arch;
            float target = (float) Math.sin(chargeFraction() * Math.PI / 2);
            arch += (target - arch) * 0.5F;
            humpO = hump;
            hump += ((isVehicle() && phase() == GROUND ? RIDDEN_HUMP : 1) - hump) * 0.3F;
        }
        io.github.rowena151.endoverhaul.mount.Mounts.keepRidersSoft(this);
        if (leaping) {
            leapTicks++;
            resetFallDistance();
            if (!risen && Math.abs(getY() - takeoffY) > 0.25) risen = true;
            if ((risen || leapTicks > 60) && (standing() || isInWater() || isInLava())) land();
            else if (leapTicks > 1200) leaping = false;
        }
        if (level() instanceof ServerLevel sl) {
            if (entityData.get(DATA_SHOWN) > 0 && tickCount > shownUntil) entityData.set(DATA_SHOWN, (byte) 0);
            if (returning > 0) {
                if (--returning == 0) comeBack(sl);
                return;
            }
            keepTrackOfGround(sl);
            lessons.tick();
            if (spooked > 0) spooked--;
            if (leaping && phase() == RISING && getY() < lastY - 1.0E-3) entityData.set(DATA_PHASE, GLIDING);
            if (getY() != lastY) wentUp = getY() > lastY;
            lastY = getY();
            if (butting == 0 && getTarget() != null && (tickCount > angryUntil || !FightBack.may(this, getTarget()))) setTarget(null);
            if (!leaping && butting != BUTTS) entityData.set(DATA_PHASE, isWinded() ? WINDED : GROUND);
            if (phase() == GLIDING && tickCount % 3 == 0)
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.2, getZ(), 1, getBbWidth() * 0.4, 0.1, getBbWidth() * 0.4, 0.0);
            // A rider gone or the mount turned wild again: no charge left over.
            if (chargeTicks > 0 && !(getControllingPassenger() instanceof Player) && !wildCharging && !isNoAi()) setCharge(0);
        }
    }

    // ---- back after a fall (docs/19) ----

    /** Server, tamed: notes the ground it stands on now and then, and counts it lost after floundering in the tears. */
    private void keepTrackOfGround(ServerLevel sl) {
        if (!isTame() || EndOverhaulConfig.vaulterReturnTicks() <= 0) return;
        // Floundering: in tears that are not a shallow pool on solid ground (wading through a puddle is no fall).
        boolean tears = isInFluidType(io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_TYPE.get())
                && !io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.shallow(sl, blockPosition());
        inTears = tears ? inTears + 1 : 0;
        if (inTears >= EndOverhaulConfig.vaulterTearsLostTicks()) {
            startReturn(sl);
            return;
        }
        if (tickCount % 10 != 0 || !onGround() || isInLiquid()) return;
        BlockPos under = getBlockPosBelowThatAffectsMyMovement();
        if (sl.getBlockState(under).isFaceSturdy(sl, under, net.minecraft.core.Direction.UP)) {
            lastGround = blockPosition();
            lastGroundDim = sl.dimension().location().toString();
        }
    }

    /** Ticks left before a fallen tamed Vaulter is back on its last ground (0: it is here). */
    public int returningTicks() {
        return returning;
    }

    /**
     * A tamed Vaulter fell into the void or the tears: its rider is thrown clear and it is gone, to turn up on the last
     * ground it stood on after {@code vaulter.returnTicks}. False (it falls like any mob) if wild or with no ground noted.
     */
    public boolean startReturn(ServerLevel sl) {
        if (returning > 0) return true;
        if (!isTame() || lastGround == null || EndOverhaulConfig.vaulterReturnTicks() <= 0
                || !sl.dimension().location().toString().equals(lastGroundDim)) return false;
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), getX(), getY() + 0.5, getZ(), 30, getBbWidth() * 0.5, 0.4, getBbWidth() * 0.5, 0.1);
        ejectPassengers();
        leaping = false;
        setCharge(0);
        inTears = 0;
        wasNoAi = isNoAi();
        setNoAi(true);
        setInvisible(true);
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        resetFallDistance();
        returning = EndOverhaulConfig.vaulterReturnTicks();
        teleportTo(lastGround.getX() + 0.5, lastGround.getY(), lastGround.getZ() + 0.5);
        return true;
    }

    private void comeBack(ServerLevel sl) {
        // Its ground must still be there and free (mined away, built over): else the nearest sturdy free spot by it, or
        // it waits a while longer and looks again.
        BlockPos to = lastGround == null ? null : safeNear(sl, lastGround);
        if (to == null) {
            returning = 200;
            return;
        }
        lastGround = to;
        setNoAi(wasNoAi);
        setInvisible(false);
        setNoGravity(false);
        resetFallDistance();
        if (lastGround != null) teleportTo(lastGround.getX() + 0.5, lastGround.getY(), lastGround.getZ() + 0.5);
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), getX(), getY() + 0.5, getZ(), 40, getBbWidth() * 0.5, 0.4, getBbWidth() * 0.5, 0.05);
        sl.playSound(null, getX(), getY(), getZ(), ModSounds.VAULTER_LAND.get(), getSoundSource(), 1.0F, 1.1F);
    }

    /** A spot at or round {@code at} (within 4 blocks) with sturdy ground under it and room for its body; null if none. */
    @javax.annotation.Nullable
    private BlockPos safeNear(ServerLevel sl, BlockPos at) {
        if (!sl.isLoaded(at)) return null;
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-4, -2, -4), at.offset(4, 2, 4))) {
            double d = q.distSqr(at);
            if (d >= bestD) continue;
            BlockPos under = q.below();
            if (!sl.getBlockState(under).isFaceSturdy(sl, under, net.minecraft.core.Direction.UP)) continue;
            Vec3 c = new Vec3(q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
            if (!sl.noCollision(this, getDimensions(getPose()).makeBoundingBox(c))) continue;
            best = q.immutable();
            bestD = d;
        }
        return best;
    }

    @Override
    public boolean isPickable() {
        return returning <= 0 && super.isPickable();
    }

    /** Down from a leap: flat on the ground with a slide; with jump still held the next charge starts part full. */
    private void land() {
        leaping = false;
        resetFallDistance();
        if (level() instanceof ServerLevel sl) {
            entityData.set(DATA_PHASE, GROUND);
            triggerAnim(Anims.ACTION, "land");
            sl.playSound(null, getX(), getY(), getZ(), ModSounds.VAULTER_LAND.get(), getSoundSource(), 1.0F, 0.9F + random.nextFloat() * 0.2F);
            BlockState under = getBlockStateOn();
            if (!under.isAir())
                sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, under), getX(), getY() + 0.1, getZ(), 24,
                        getBbWidth() * 0.5, 0.05, getBbWidth() * 0.5, 0.15);
        }
        if (getControllingPassenger() instanceof Player p && ((LivingEntityJumpingAccessor) p).endoverhaul$jumping()) {
            chained = true;
            setCharge((int) Math.round(chainCharge() * fullCharge()));
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false; // built for coming down: no fall damage to it or to its rider, from any height
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        if (leaping) resetFallDistance();
        super.checkFallDamage(y, onGround, state, pos);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (returning > 0 && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (source.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD) && level() instanceof ServerLevel sl && startReturn(sl)) return false;
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !level().isClientSide) {
            if (!WindUp.of(this)) triggerAnim(Anims.ACTION, "hurt");
            setOrderedToSit(false);
        }
        if (hit && level() instanceof ServerLevel sl && FightBack.culprit(this, source) instanceof LivingEntity by) {
            if (!isBaby()) provoke(by);
            else for (Vaulter v : sl.getEntitiesOfClass(Vaulter.class, getBoundingBox().inflate(FightBackConfig.vaulterGuardRange()), v -> v != this && !v.isBaby())) v.provoke(by);
        }
        return hit;
    }

    // ---- standing its ground (2026-12-23) ----

    /** What {@link #butting} says: nothing, drawn into its arch, in the air at whoever struck it. */
    private static final int ARCHES = 1, BUTTS = 2;
    /** Server: how far it is with a butt; the tick it dares one again, the one its anger ends, the ones it runs and lies flat until. */
    private int butting, buttAt, angryUntil, boltUntil, flatUntil;
    /** Where it runs from. */
    private Vec3 boltFrom = Vec3.ZERO;

    /** {@code by} struck it, or a calf near it: it will stand its ground if they are close enough. */
    private void provoke(LivingEntity by) {
        if (!isAlive() || !FightBack.may(this, by) || butting != 0) return;
        setTarget(by);
        angryUntil = tickCount + (guards() ? FightBackConfig.vaulterAngerTicks() : FightBackConfig.vaulterPatience());
    }

    /** Has it young near, which it won't leave? */
    private boolean guards() {
        return !level().getEntitiesOfClass(Vaulter.class, getBoundingBox().inflate(FightBackConfig.vaulterGuardRange()), v -> v.isBaby() && v.isAlive()).isEmpty();
    }

    /** Standing up for its young: it has no time for company and runs from nobody. */
    public boolean guarding() {
        return getTarget() != null && tickCount <= angryUntil && guards();
    }

    /** Flat on the ground after a butt that met nobody. */
    public boolean isWinded() {
        return !level().isClientSide && tickCount < flatUntil;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isWinded();
    }

    /**
     * The leap it carries riders with, turned on whoever struck it: it draws into its arch, its nubs lighting from tail to
     * head, and snaps straight at where they were. It bounces off whom it meets; meeting nobody it lies there flat. Then it runs.
     */
    private class ButtGoal extends LeapGoal {
        ButtGoal() {
            super(Vaulter.this);
        }

        @Override
        protected boolean canLeap(@Nullable LivingEntity t) {
            return t != null && distanceTo(t) <= FightBackConfig.vaulterRange() && tickCount >= buttAt && tickCount <= angryUntil && !isBaby() && !isVehicle() && !leaping && onGround() && !isInWater() && !lost(t) && reaches(t);
        }

        /** Is there ground under the whole way to {@code t}, and are they on it? */
        private boolean reaches(LivingEntity t) {
            Vec3 way = t.position().subtract(position()).multiply(1, 0, 1);
            double far = way.length();
            return Math.abs(t.getY() - getY()) < 2.5 && (far < 0.5 || GrazerPack.footing(level(), position(), way.scale(1 / far), far) >= far);
        }

        @Override
        protected boolean lost(LivingEntity t) {
            return !FightBack.may(Vaulter.this, t) || distanceTo(t) > FightBackConfig.vaulterRange() + 2 || !hasLineOfSight(t)
                    || butting == ARCHES && !reaches(t); // gone over an edge: it won't follow them
        }

        @Override
        protected int windup() {
            return FightBackConfig.vaulterWindup();
        }

        @Override
        protected int lock() {
            return FightBackConfig.vaulterLock();
        }

        @Override
        protected void crouch() {
            butting = ARCHES;
            wildCharging = true;
            setCharge(0);
        }

        @Override
        protected void brace(ServerLevel level, Vec3 dir, int left) {
            super.brace(level, dir, left);
            int before = chargeTicks;
            // Full by the time it stops turning: every nub lit is the last moment to step aside.
            setCharge(Math.min(fullCharge(), (int) Math.ceil(fullCharge() * (windup() - left) / (double) Math.max(1, windup() - lock()))));
            chargeSound(before);
            if (dir.lengthSqr() < 0.01) return;
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0F, 14));
            yBodyRot = yHeadRot = getYRot();
        }

        @Override
        protected void uncrouch() {
            done();
        }

        @Override
        protected double lift() {
            return 0.36;
        }

        @Override
        protected void sprung() {
            done();
            butting = BUTTS;
            entityData.set(DATA_PHASE, RISING);
            playSound(ModSounds.VAULTER_LEAP.get(), 1.0F, 1.15F);
            if (level() instanceof ServerLevel sl)
                sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), getX(), getY() + 0.6, getZ(), 16, getBbWidth() * 0.4, 0.3, getBbWidth() * 0.4, 0.1);
        }

        @Override
        protected void landed(LivingEntity t) {
            Vec3 way = t.position().subtract(position()).multiply(1, 0, 1);
            way = way.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, getYRot()) : way.normalize();
            done();
            Vec3 motion = t.getDeltaMovement();
            if (t.hurt(damageSources().mobAttack(Vaulter.this), (float) FightBackConfig.vaulterDamage())) {
                t.setDeltaMovement(motion); // harm knocks back too, and knows nothing of edges: only the shove below moves anyone
                GrazerPack.shove(t, way, FightBackConfig.vaulterKnockback(), 0);
            }
            playSound(ModSounds.VAULTER_BUTT.get(), 1.0F, 0.95F + random.nextFloat() * 0.1F);
            setDeltaMovement(way.x * -0.3, 0.34, way.z * -0.3);
            hasImpulse = true;
            run(t.position());
        }

        @Override
        protected void missed() {
            done();
            triggerAnim(Anims.ACTION, "land");
            playSound(ModSounds.VAULTER_LAND.get(), 1.0F, 0.85F);
            flatUntil = tickCount + FightBackConfig.vaulterWinded();
            run(getTarget() != null ? getTarget().position() : position());
        }

        @Override
        protected void gaveUp() {
            done();
            setTarget(null);
        }

        private void done() {
            butting = 0;
            wildCharging = false;
            setCharge(0);
        }

        /** It has said its piece: off, unless it has young here. */
        private void run(Vec3 from) {
            boolean stays = guards();
            buttAt = tickCount + (stays ? FightBackConfig.vaulterGuardCooldown() : FightBackConfig.vaulterCooldown());
            if (stays) return;
            boltFrom = from;
            boltUntil = Math.max(tickCount, flatUntil) + FightBackConfig.vaulterRunTicks();
            setTarget(null);
        }

        @Override
        public void stop() {
            super.stop();
            if (butting != 0) done(); // broken off by something else
        }
    }

    /** One with its young near goes to meet whoever struck it, and waits there for its turn. */
    private class GuardGoal extends net.minecraft.world.entity.ai.goal.Goal {
        GuardGoal() {
            setFlags(java.util.EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !isBaby() && !isVehicle() && guarding() && distanceTo(getTarget()) > FightBackConfig.vaulterRange() * 0.75
                    && distanceTo(getTarget()) < FightBackConfig.vaulterGuardRange() * 2;
        }

        @Override
        public void tick() {
            if (getTarget() != null && (tickCount % 10 == 0 || getNavigation().isDone())) getNavigation().moveTo(getTarget(), 1.3);
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** It runs from what hurt it, unless it means to stand its ground, and from whom it has just butted. */
    private class BoltGoal extends PanicGoal {
        BoltGoal() {
            super(Vaulter.this, 1.4);
        }

        @Override
        protected boolean shouldPanic() {
            return tickCount < boltUntil || super.shouldPanic() && !(getTarget() != null && guards());
        }

        @Override
        protected boolean findRandomPosition() {
            Vec3 to = tickCount < boltUntil ? net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(Vaulter.this, 10, 4, boltFrom) : null;
            if (to == null) return super.findRandomPosition();
            posX = to.x;
            posY = to.y;
            posZ = to.z;
            return true;
        }
    }

    // ---- wild hops ----

    /** Server: a wild one gathering itself for a leap of its own (its charge is shown like a rider's). */
    private boolean wildCharging;

    /**
     * Where a leap at {@code charge} along its heading comes down, if there is ground to land on there: sturdy ground no
     * more than 4 blocks below its feet and no more than the leap's height above them. A wild Vaulter will not leap to its
     * death (docs/19).
     */
    public boolean landingAhead(double charge) {
        VaulterLeap.Flight f = VaulterLeap.flight(VaulterLeap.up(charge, leapMultiple()),
                VaulterLeap.forward(charge, leapForwardHere()), airDrag(), glideSpeed(),
                getAttributeValue(Attributes.GRAVITY) / VaulterLeap.GRAVITY); // a Drift field's low gravity carries it further
        float rad = getYRot() * Mth.DEG_TO_RAD;
        double x = getX() - Mth.sin(rad) * f.distance(), z = getZ() + Mth.cos(rad) * f.distance();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int top = getBlockY() + (int) Math.floor(f.height()), bottom = getBlockY() - 4;
        for (int y = top; y >= bottom; y--) {
            p.set(Mth.floor(x), y, Mth.floor(z));
            if (!level().isLoaded(p)) return false;
            BlockState s = level().getBlockState(p);
            if (!s.getFluidState().isEmpty()) return false;
            if (s.isFaceSturdy(level(), p, net.minecraft.core.Direction.UP)) return level().getBlockState(p.above()).getCollisionShape(level(), p.above()).isEmpty();
        }
        return false;
    }

    /** The charge of a leap it has made up its mind to (0: none). */
    private double planned;

    /** Makes up its mind to leap clean over {@code e}, straight ahead of it, if some charge clears it and comes down on ground beyond. Whether it did. */
    public boolean vaultOver(Entity e) {
        double gap = Math.hypot(e.getX() - getX(), e.getZ() - getZ()), top = e.getBoundingBox().maxY - getY();
        if (leaping || !onGround()) return false;
        for (double c = 0.05; c <= 1.001; c += 0.05) { // the least that will do: it skims over
            VaulterLeap.Flight f = VaulterLeap.flight(VaulterLeap.up(c, leapMultiple()), VaulterLeap.forward(c, leapForwardHere()), airDrag(), glideSpeed(),
                    getAttributeValue(Attributes.GRAVITY) / VaulterLeap.GRAVITY);
            if (f.distance() < gap + e.getBbWidth() / 2 + 1.2 || f.height() < top + 0.4 || !landingAhead(c)) continue;
            planned = c;
            return true;
        }
        return false;
    }

    /** Goes over what {@link #vaultOver} found it can clear, at once: it has drawn itself up already. Whether it left the ground. */
    public boolean spring() {
        if (planned <= 0 || leaping || !onGround() || !landingAhead(planned)) return false;
        double c = planned;
        planned = 0;
        leap(c);
        return true;
    }

    private class WildLeapGoal extends Goal {
        private int target;
        private double charge;

        WildLeapGoal() {
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isTame() || isVehicle() || isBaby() || leaping || !onGround() || isNoAi()) return false;
            if (planned > 0) {
                charge = planned;
                planned = 0;
                return landingAhead(charge); // it may have turned since
            }
            if (random.nextDouble() >= EndOverhaulConfig.vaulterWildLeapChance()) return false;
            charge = 0.3 + random.nextDouble() * 0.7;
            return landingAhead(charge);
        }

        @Override
        public boolean canContinueToUse() {
            return wildCharging && onGround() && !isVehicle() && !isTame();
        }

        @Override
        public void start() {
            navigation.stop();
            wildCharging = true;
            target = Math.max(1, (int) Math.round(charge * fullCharge()));
            setCharge(0);
        }

        @Override
        public void tick() {
            navigation.stop();
            int before = chargeTicks;
            setCharge(chargeTicks + 1);
            chargeSound(before);
            if (chargeTicks >= target) {
                double c = VaulterLeap.charge(chargeTicks, fullCharge());
                setCharge(0);
                wildCharging = false;
                leap(c);
            }
        }

        @Override
        public void stop() {
            wildCharging = false;
            if (!leaping) setCharge(0);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }

    // ---- breeding, sounds ----

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        Vaulter child = ModVaulters.VAULTER.get().create(level);
        if (child != null && getOwnerUUID() != null) {
            child.setOwnerUUID(getOwnerUUID());
            child.setTame(true, true);
        }
        return child;
    }

    @Override
    public boolean canMate(net.minecraft.world.entity.animal.Animal other) {
        return other != this && other instanceof Vaulter v && isTame() && v.isTame() && !isInSittingPose() && !v.isInSittingPose() && isInLove() && v.isInLove();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.VAULTER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.VAULTER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.VAULTER_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(ModSounds.VAULTER_STEP.get(), 0.3F, 0.8F + random.nextFloat() * 0.2F);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }
}
