package io.github.rowena151.endoverhaul.elder;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.MotionCalls;
import io.github.rowena151.endoverhaul.anim.motion.SerpentMotion;
import io.github.rowena151.endoverhaul.config.ElderWyrmSafetyConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.RidingConfig;
import io.github.rowena151.endoverhaul.domain.Breath;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.mixin.LivingEntityJumpingAccessor;
import io.github.rowena151.endoverhaul.mount.MountMath;
import io.github.rowena151.endoverhaul.mount.Mounts;
import io.github.rowena151.endoverhaul.mount.RidingLessons;
import io.github.rowena151.endoverhaul.home.HomeTie;
import io.github.rowena151.endoverhaul.registry.ModCoral;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModMaterials;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import java.util.List;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Elder Wyrm (docs/19, the ecosystem writeup's proposal): a rare, larger Wyrm of old living domains, and the only
 * one that can be ridden. It is the live-dragon counterpart of the Dragonwing Elytra: slow, it hovers and climbs, made
 * for reaching heights (the breath cloud layer, chorus crowns, the Eyrie's pillars) rather than distance. It flies only
 * where the breath holds it up, in a living domain or a Heart's zone; anywhere else it settles to the ground and
 * slithers, and will not leave it. A wild one lets a player climb on; fed Coral Dust while it carries them through
 * breath (a breath cloud, or the cloud layer overhead) it takes them as its rider. A tamed one answers its
 * rider bare-handed (Rowen 2026-12-22; config riding.elderWyrmNeedsStick asks for the stick again): forward goes where the
 * rider looks, jump climbs straight up; let go, it hovers. A Breathbloom on a Stick spurs it. A wild one goes where it likes. Neither it nor its rider takes fall damage. Sheds Wyrm Scales like a Wyrm.
 */
public class ElderWyrm extends TamableAnimal implements HomeTie.Dweller, FlyingAnimal, io.github.rowena151.endoverhaul.combat.WindUp, io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    public static final String MODEL = "elder_wyrm";
    /** Its links and how it swims, and what it does of its own accord while it hangs about ({@link SerpentMotion}): all of it slower than a young one's. */
    public static final SerpentMotion.Nature NATURE = new SerpentMotion.Nature(20, 0.3125F, 5.6F, 24, 0.9F, 4.5F, 1,
            List.of("look_around", "look_around", "stretch", "preen", "rub", "nod", "nod", "shake", "tail_flick", "yawn", "sail_ruffle", "breath_taste", "breath_taste", "hind_scratch"), 8,
            List.of("sail_heed", "antler_greet", "whisker_scent", "eyes_wonder", "spread_sail",
                    "bark_rub", "plume_gust", "ring_nod", "slow_belly", "feeler_sift", "brow_rub"));
    /** The one-shots the server can trigger, and those its client adds. */
    private static final String[] ACTIONS = {"eat", "refuse", "tame", "hurt", "hum", "peer", "rebuke"};
    private static final List<String> CALLS = List.of("eat", "refuse", "tame", "hurt", "flinch_left", "flinch_right", "hum", "peer", "rebuke", "carry");

    static {
        // so a test finds a clip missing from the file
        SerpentMotion.names(NATURE, CALLS).forEach(n -> Anims.name(MODEL, n));
    }

    /** Whether the breath here holds it up (a living domain or a Heart's zone): set by the server, synced. */
    private static final EntityDataAccessor<Boolean> DATA_AIRWORTHY = SynchedEntityData.defineId(ElderWyrm.class, EntityDataSerializers.BOOLEAN);
    /**
     * The server's flight tuning, synced: a ridden Elder Wyrm is flown on its rider's client and config is not synced.
     * A: (flySpeed, riseSpeed, flyEase); B: (landSpeed, turnDegrees, boostFactor).
     */
    private static final EntityDataAccessor<Vector3f> DATA_TUNE_A = SynchedEntityData.defineId(ElderWyrm.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_TUNE_B = SynchedEntityData.defineId(ElderWyrm.class, EntityDataSerializers.VECTOR3);
    /** Ticks left of a Breathbloom on a Stick's burst (synced so its rider's client flies it). */
    private static final EntityDataAccessor<Integer> DATA_BOOST = SynchedEntityData.defineId(ElderWyrm.class, EntityDataSerializers.INT);
    /**
     * Turning back at the breath's edge (audit 2026-12-19): where it makes for, and how fast (blocks a tick; 0: it is
     * not turning back). Set by the server, synced so its rider's client flies it back.
     */
    private static final EntityDataAccessor<Vector3f> DATA_EDGE_TARGET = SynchedEntityData.defineId(ElderWyrm.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DATA_EDGE_SPEED = SynchedEntityData.defineId(ElderWyrm.class, EntityDataSerializers.FLOAT);

    /** Whether the server's config has it obey only a rider holding a Breathbloom on a Stick (synced: the rider's client asks too). */
    private static final EntityDataAccessor<Boolean> DATA_NEEDS_STICK = SynchedEntityData.defineId(ElderWyrm.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    /** Coral Dust eaten in breath toward its taming. */
    private int trust;
    private int boostLeft, stirLeft, shedTicks = -1;
    /** Client: one-shots not yet drawn. */
    private final MotionCalls calls = new MotionCalls();
    /** Client: ticks it has lain still on the ground, been moving, and had nothing under it; whether it is down there and coiled, and when it last uncoiled. */
    private int still, stirred, aloft, wokeAt = Integer.MIN_VALUE / 2;
    private boolean down, curled;
    /** Ticks on the ground before it lies down (come upon there, it already has), and its clip's to uncoil. */
    private static final int SETTLES = 15, WAKES = 62;
    /** Server: the controls it moves by now (flying or walking), swapped when the breath under it comes or goes. */
    @Nullable private PathNavigation flyNav, walkNav;
    private final MoveControl flyControl, walkControl;
    private boolean flyMode = true;
    /** Server: the last place the breath held it up in flight, and the last place it had ground under it. */
    @Nullable private Vec3 lastAir, lastGround;
    /** Server: the game time it found itself over the void without the breath (-1: it has not). */
    private long edgeSince = -1;

    public ElderWyrm(EntityType<? extends ElderWyrm> type, Level level) {
        super(type, level);
        flyControl = new FlyingMoveControl(this, 10, false);
        walkControl = new MoveControl(this);
        moveControl = flyControl;
        var health = getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(EndOverhaulConfig.elderWyrmHealth());
            setHealth(getMaxHealth());
        }
        var walk = getAttribute(Attributes.MOVEMENT_SPEED);
        if (walk != null) walk.setBaseValue(EndOverhaulConfig.elderWyrmWalkSpeed());
        if (!level.isClientSide) {
            entityData.set(DATA_NEEDS_STICK, RidingConfig.elderWyrmNeedsStick());
            entityData.set(DATA_TUNE_A, new Vector3f((float) EndOverhaulConfig.elderWyrmFlySpeed(), (float) EndOverhaulConfig.elderWyrmRiseSpeed(),
                    (float) EndOverhaulConfig.elderWyrmFlyEase()));
            entityData.set(DATA_TUNE_B, new Vector3f((float) EndOverhaulConfig.elderWyrmLandSpeed(), (float) EndOverhaulConfig.elderWyrmTurnDegrees(),
                    (float) EndOverhaulConfig.elderWyrmBoostFactor()));
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100.0).add(Attributes.MOVEMENT_SPEED, 0.12)
                .add(Attributes.FLYING_SPEED, 0.12).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_AIRWORTHY, false);
        b.define(DATA_NEEDS_STICK, false);
        b.define(DATA_TUNE_A, new Vector3f(0.2F, 0.3F, 0.12F));
        b.define(DATA_TUNE_B, new Vector3f(0.25F, 8.0F, 1.6F));
        b.define(DATA_BOOST, 0);
        b.define(DATA_EDGE_TARGET, new Vector3f());
        b.define(DATA_EDGE_SPEED, 0.0F);
    }

    // ---- where it can fly ----

    @Override
    protected PathNavigation createNavigation(Level level) {
        return flyNav(level);
    }

    private PathNavigation flyNav(Level level) {
        if (flyNav == null) {
            FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
            nav.setCanOpenDoors(false);
            nav.setCanFloat(true);
            nav.setCanPassDoors(false);
            flyNav = nav;
        }
        return flyNav;
    }

    private PathNavigation walkNav() {
        if (walkNav == null) {
            walkNav = new GroundPathNavigation(this, level());
            walkNav.setCanFloat(true); // its ways out of a lake begin at the top, where it lies
        }
        return walkNav;
    }

    /** Whether the breath holds it up where it is: a living domain or a Heart's zone (synced; the server's answer). */
    public boolean airworthy() {
        return entityData.get(DATA_AIRWORTHY);
    }

    /** Server: whether the breath holds it up at its position now (in the sky it always does: docs/22). */
    public static boolean breathHolds(ServerLevel level, Vec3 at) {
        return io.github.rowena151.endoverhaul.skylife.SkyHold.holds(level, at);
    }

    /** Server: looks again at whether it may fly here (each half second, and at once for tests). */
    public void refreshAirworthy() {
        if (level() instanceof ServerLevel sl) {
            boolean ok = breathHolds(sl, position());
            if (ok != airworthy()) entityData.set(DATA_AIRWORTHY, ok);
            updateEdge(sl, ok);
        }
    }

    /**
     * In the air under its own power: where it may fly and not told to rest, or turning back from the breath's edge
     * over the void (it keeps its flight until it is over ground again).
     */
    public boolean flying() {
        return (airworthy() && !isOrderedToSit() || edgeReturning()) && !isDeadOrDying();
    }

    // ---- the breath's edge (audit 2026-12-19): never lost to the void ----

    /** Whether it is turning back from the breath's edge over the void (synced). */
    public boolean edgeReturning() {
        return entityData.get(DATA_EDGE_SPEED) > 0;
    }

    /** Where it is making for while it turns back, or null. */
    @Nullable
    public Vec3 edgeTarget() {
        if (!edgeReturning()) return null;
        Vector3f t = entityData.get(DATA_EDGE_TARGET);
        return new Vec3(t.x, t.y, t.z);
    }

    /** Server: whether neither ground nor water lies within {@code elderWyrmSafety.edgeDrop} blocks under it (or the world ends first). */
    public boolean overVoid(ServerLevel level) {
        BlockPos at = blockPosition();
        int drop = ElderWyrmSafetyConfig.edgeDrop();
        for (int i = 0; i <= drop; i++) {
            BlockPos q = at.below(i);
            if (q.getY() < level.getMinBuildHeight()) return true;
            if (!level.hasChunkAt(q)) return false; // unknown ground: never guess the void
            if (!level.getBlockState(q).getCollisionShape(level, q).isEmpty() || level.getFluidState(q).is(net.minecraft.tags.FluidTags.WATER)) return false; // water bears it up
        }
        return true;
    }

    /**
     * Server, each time it looks at the breath: remembers the last place the breath held it up and the last place it had
     * ground under it. Where it may not fly (no breath, or told to rest) and the void is under it, it keeps its flight
     * and makes for the last place the breath held it, then, after {@code edgeGraceTicks} still without breath, for the
     * last ground it flew over; over ground it settles as ever.
     */
    private void updateEdge(ServerLevel sl, boolean ok) {
        if (!ElderWyrmSafetyConfig.enabled() || isDeadOrDying()) {
            stopEdge();
            return;
        }
        Vec3 here = position();
        boolean overVoid = overVoid(sl);
        if (!overVoid) lastGround = here;
        if (ok && !isOrderedToSit()) lastAir = here;
        if (ok && !isOrderedToSit() || !overVoid || !ok && leavingSkyOverLand(sl)) {
            edgeSince = -1;
            stopEdge();
            return;
        }
        long now = sl.getGameTime();
        if (edgeSince < 0) edgeSince = now;
        // In the breath but told to rest over the void: down onto the last ground. Out of the breath: back into it first.
        // Come to the last ground and still over the void (the ground was broken away, or it was carried off): forget it,
        // or it would hover there for good with its rider unable to steer.
        if (lastGround != null && here.distanceToSqr(lastGround) < 1.0 && (ok || now - edgeSince >= ElderWyrmSafetyConfig.edgeGraceTicks()))
            lastGround = null;
        Vec3 target = !ok && lastAir != null && now - edgeSince < ElderWyrmSafetyConfig.edgeGraceTicks() ? lastAir : lastGround;
        if (target == null && ok) target = here; // told to rest in the breath with no ground known: it hovers where it is
        if (target == null) { // never known a safe place (made out over the void): nothing to turn back to
            stopEdge();
            return;
        }
        boolean starting = !edgeReturning();
        entityData.set(DATA_EDGE_TARGET, new Vector3f((float) target.x, (float) target.y, (float) target.z));
        entityData.set(DATA_EDGE_SPEED, (float) Math.max(0.01, EndOverhaulConfig.elderWyrmFlySpeed() * ElderWyrmSafetyConfig.edgeReturnSpeed()));
        int every = ElderWyrmSafetyConfig.messageTicks();
        if (starting) navigation.stop();
        if (every > 0 && (starting || (now - edgeSince) % every == 0) && getFirstPassenger() instanceof Player p)
            p.displayClientMessage(Component.translatable("message.endoverhaul.elder_wyrm.edge"), true);
    }

    /** Down out of the sky biomes with land far below: it settles onto it (no fall damage, its rider none), it is not lost. */
    private boolean leavingSkyOverLand(ServerLevel sl) {
        if (lastAir == null || !io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(sl, lastAir) || !sl.hasChunkAt(blockPosition())) return false;
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(sl, Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ()) > Math.max(sl.getMinBuildHeight(), 0) + 1;
    }

    private void stopEdge() {
        if (edgeReturning()) entityData.set(DATA_EDGE_SPEED, 0.0F);
    }

    /**
     * One tick of turning back (on the side that moves it): toward {@link #edgeTarget} at the synced speed, whatever its
     * rider steers, turning its nose that way; it eases in like any flight but never slower than a fifth a tick.
     */
    private void edgeFly() {
        Vector3f t = entityData.get(DATA_EDGE_TARGET);
        double speed = entityData.get(DATA_EDGE_SPEED), rise = entityData.get(DATA_TUNE_A).y;
        Vec3 to = new Vec3(t.x - getX(), t.y - getY(), t.z - getZ());
        double d = to.length();
        Vec3 want = d < 1.0E-3 ? Vec3.ZERO : to.scale(Math.min(speed, d) / d);
        want = new Vec3(want.x, Mth.clamp(want.y, -rise, rise), want.z);
        if (to.horizontalDistanceSqr() > 0.01) {
            float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(MountMath.turn(getYRot(), yaw, entityData.get(DATA_TUNE_B).y, (float) Math.max(0.05, EndOverhaulConfig.mountTurnEase())));
            yRotO = yBodyRot = yHeadRot = getYRot();
        }
        double ease = Math.max(0.2, entityData.get(DATA_TUNE_A).z);
        Vec3 v = getDeltaMovement();
        Vec3 nv = v.add(want.subtract(v).scale(ease));
        setDeltaMovement(nv);
        move(MoverType.SELF, nv);
        resetFallDistance();
        calculateEntityAnimation(false);
    }

    @Override
    public boolean isFlying() {
        return flying() && !onGround();
    }

    /** Gravity takes it wherever it may not fly (it settles, never drops: see {@link #settle}). */
    @Override
    public boolean isNoGravity() {
        return flying() || super.isNoGravity();
    }

    private void useControls(boolean fly) {
        if (fly == flyMode) return;
        flyMode = fly;
        navigation.stop();
        moveControl = fly ? flyControl : walkControl;
        navigation = fly ? flyNav(level()) : walkNav();
        if (!fly) {
            setZza(0);
            setNoGravity(false); // its flight's control turns gravity off, and it would hang there for good
        }
    }

    /** Vanilla keeps the order on the server and tells clients only of the pose: here they are one, so a client knows that it rests. */
    @Override
    public void setOrderedToSit(boolean sit) {
        super.setOrderedToSit(sit);
        setInSittingPose(sit);
    }

    @Override
    public boolean isOrderedToSit() {
        return level().isClientSide ? isInSittingPose() : super.isOrderedToSit();
    }

    // ---- riding ----

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean client = level().isClientSide;
        if (isTame() && isOwnedBy(player) && player.isSecondaryUseActive() && held.isEmpty()) {
            // Its owner, crouching, tells it to settle and coil (or to rise again).
            if (!client) {
                setOrderedToSit(!isOrderedToSit());
                navigation.stop();
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (isTame() && held.is(ModCoral.CORAL_DUST.get()) && getHealth() < getMaxHealth()) {
            if (!client) eat(player, held, hand);
            return InteractionResult.sidedSuccess(client);
        }
        if (!isVehicle() && !player.isSecondaryUseActive() && !isBaby()) {
            if (!client) {
                setOrderedToSit(false);
                player.startRiding(this);
                if (!isTame() && held.is(ModCoral.CORAL_DUST.get()))
                    player.displayClientMessage(Component.translatable("message.endoverhaul.elder_wyrm.hint"), true);
            }
            return InteractionResult.sidedSuccess(client);
        }
        return super.mobInteract(player, hand);
    }

    /** Whoever rides a tamed one steers it (holding a Breathbloom on a Stick, if the server asks for one); a wild one goes its own way. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        if (isTame() && getFirstPassenger() instanceof Player p && (!needsStick() || holdsStick(p))) return p;
        return super.getControllingPassenger();
    }

    /** Whether it obeys only a rider holding a Breathbloom on a Stick. */
    public boolean needsStick() {
        return entityData.get(DATA_NEEDS_STICK);
    }

    public static boolean holdsStick(Player p) {
        return p.isHolding(ModElderWyrms.BREATHBLOOM_ON_A_STICK.get());
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        if (flying() && isControlledByLocalInstance()) Mounts.undoClientDrag(this); // it flew an eighth slower than its config
        // It turns toward where its rider looks, slowly and easing out; flying, its nose follows their pitch a little.
        Vector3f b = entityData.get(DATA_TUNE_B);
        if (!edgeReturning()) setYRot(MountMath.turn(getYRot(), player.getYRot(), b.y, (float) Math.max(0.05, EndOverhaulConfig.mountTurnEase())));
        setXRot(MountMath.ease(getXRot(), flying() ? Mth.clamp(player.getXRot(), -40, 40) * 0.5F : 0.0F, 0.2F));
        yRotO = yBodyRot = yHeadRot = getYRot();
        if (boostLeft > 0) boostLeft--;
        super.tickRidden(player, input);
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        float forward = player.zza <= 0 ? player.zza * 0.4F : player.zza;
        return new Vec3(player.xxa * 0.5F, 0.0, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance() && edgeReturning()) {
            edgeFly();
            return;
        }
        if (isControlledByLocalInstance() && flying() && getControllingPassenger() instanceof Player p) {
            fly(input.z, input.x, p.getXRot(), ((LivingEntityJumpingAccessor) p).endoverhaul$jumping());
            return;
        }
        if (isControlledByLocalInstance() && flying()) {
            // Going its own way: as an Allay flies. The plain walk-in-the-air travel barely moves it (Dec 22: 13 blocks
            // up in five minutes, so it never brought a rider to the breath layer).
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.91));
            resetFallDistance();
            calculateEntityAnimation(false);
            return;
        }
        super.travel(input);
        if (!flying() && !isDeadOrDying()) settle();
    }

    /**
     * One tick of ridden flight, on the side that moves it (the rider's client; tests call it directly): forward
     * ({@code forward} -1..1) goes where the rider looks, pitch and all, back backs away level, a sidestep at half speed, {@code rise} climbs
     * straight up; it eases toward that speed and, let go, eases to a hover. Nothing here once it may not fly.
     */
    public void fly(double forward, double strafe, float pitchDeg, boolean rise) {
        if (edgeReturning()) {
            edgeFly();
            return;
        }
        if (!flying()) {
            super.travel(new Vec3(strafe, 0, forward));
            settle();
            return;
        }
        Vector3f a = entityData.get(DATA_TUNE_A);
        double speed = a.x * (boostLeft > 0 ? entityData.get(DATA_TUNE_B).z : 1.0);
        double yaw = getYRot() * Mth.DEG_TO_RAD, pitch = forward < 0 ? 0.0 : pitchDeg * Mth.DEG_TO_RAD;
        double f = forward * speed, s = strafe * speed * 0.5;
        double horiz = f * Math.cos(pitch);
        double tx = s * Math.cos(yaw) - horiz * Math.sin(yaw), tz = horiz * Math.cos(yaw) + s * Math.sin(yaw);
        double ty = Mth.clamp(-f * Math.sin(pitch) + (rise ? a.y : 0.0), -a.y, a.y);
        Vec3 v = getDeltaMovement();
        double ease = a.z;
        Vec3 nv = new Vec3(v.x + (tx - v.x) * ease, v.y + (ty - v.y) * ease, v.z + (tz - v.z) * ease);
        setDeltaMovement(nv);
        move(MoverType.SELF, nv);
        resetFallDistance();
        calculateEntityAnimation(false);
    }

    /** How deep it lies in water that bears it up, in blocks: its rider's head stays out. */
    private static final double FLOATS = 0.5;

    /** Where it may not fly it sinks no faster than landSpeed, and never carries a fall. Water bears it up: it swims with its rider, and neither drowns. */
    private void settle() {
        Vec3 v = getDeltaMovement();
        if (getFluidHeight(net.minecraft.tags.FluidTags.WATER) > FLOATS) {
            if (v.y < 0.12) setDeltaMovement(v.x, Math.min(0.12, v.y + 0.05), v.z);
            resetFallDistance();
            return;
        }
        double land = entityData.get(DATA_TUNE_B).x;
        if (v.y < -land) setDeltaMovement(v.x, -land, v.z);
        resetFallDistance();
    }

    /** Spurred with a Breathbloom on a Stick: a short burst of speed. False if it is already bursting or cannot fly. */
    public boolean boost() {
        if (boostLeft > 0 || !flying() || EndOverhaulConfig.elderWyrmBoostTicks() <= 0) return false;
        boostLeft = EndOverhaulConfig.elderWyrmBoostTicks();
        entityData.set(DATA_BOOST, boostLeft);
        playSound(ModSounds.ELDER_WYRM_BOOST.get(), 1.0F, 1.0F);
        return true;
    }

    public int boostLeft() {
        return boostLeft;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_BOOST.equals(key) && level().isClientSide) boostLeft = entityData.get(DATA_BOOST);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        // On the saddle plate behind its neck (scripts/models/elder_wyrm.py), turned with its body; lower when it is
        // down on the ground.
        boolean grounded = !flying() && onGround();
        return new Vec3(0.0, grounded ? SADDLE_Y_GROUND : SADDLE_Y, SADDLE_Z).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    /**
     * The saddle's top in blocks (14.3 px in scripts/models/elder_wyrm.py), then on the ground, where its spine
     * lies 4 px lower, and how far forward of its middle it is.
     */
    static final double SADDLE_Y = 0.89, SADDLE_Y_GROUND = 0.64, SADDLE_Z = 0.5;

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction callback) {
        super.positionRider(passenger, callback);
        if (passenger instanceof LivingEntity l) l.yBodyRot = yBodyRot;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        // Off its back in the air: drifting down on its breath, long enough to reach the ground from its heights.
        if (!level().isClientSide && passenger instanceof LivingEntity l) {
            l.resetFallDistance();
            if (!onGround() && EndOverhaulConfig.elderWyrmDismountSlowFall() > 0)
                l.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, EndOverhaulConfig.elderWyrmDismountSlowFall(), 0, false, false, true));
        }
        boostLeft = 0;
    }

    // ---- learning to ride it ----

    private final RidingLessons lessons = new RidingLessons(this, java.util.List.of(
            new RidingLessons.Step("elder_wyrm.wild", p -> !isTame() && RidingLessons.pushing(p), null, 0),
            new RidingLessons.Step("elder_wyrm.stick", p -> isTame() && needsStick() && !holdsStick(p) && RidingLessons.pushing(p), null, 0),
            new RidingLessons.Step("elder_wyrm.grounded", p -> isTame() && !flying() && RidingLessons.jumping(p), null, 0),
            new RidingLessons.Step("elder_wyrm.fly", this::flownBy, p -> flownBy(p) && RidingLessons.forward(p), 30, RidingLessons.FORWARD),
            new RidingLessons.Step("elder_wyrm.climb", this::flownBy, p -> flownBy(p) && RidingLessons.jumping(p), 15, RidingLessons.JUMP),
            new RidingLessons.Step("elder_wyrm.sink", this::flownBy, p -> flownBy(p) && RidingLessons.forward(p) && p.getXRot() > 30.0F, 15, RidingLessons.FORWARD),
            new RidingLessons.Step("elder_wyrm.spur", p -> flownBy(p) && holdsStick(p), p -> boostLeft > 0, 1)));

    private boolean flownBy(Player p) {
        return flying() && !edgeReturning() && getControllingPassenger() == p;
    }

    /** What it teaches its rider (tests). */
    public RidingLessons lessons() {
        return lessons;
    }

    @Override
    public boolean canSprint() {
        return false;
    }

    /** Blocks it climbs or sinks in one leg while it carries a rider to the breath layer. */
    private static final double CLIMB_LEG = 12;

    // ---- taming: Coral Dust, eaten in breath with its feeder on its back ----

    /** Whether it (with its rider) is in breath now: within a breath cloud, in the cloud layer over a living domain, or by a placed Heart. */
    public boolean inBreath(ServerLevel level) {
        if (io.github.rowena151.endoverhaul.domain.Destabilisation.inHeartZone(level, position())) return true;
        for (AreaEffectCloud c : Breath.nearby(level, blockPosition(), 8)) {
            double dx = c.getX() - getX(), dz = c.getZ() - getZ(), dy = getY() - c.getY();
            double r = c.getRadius() + getBbWidth() / 2;
            if (dx * dx + dz * dz <= r * r && dy >= -2 && dy <= 4) return true;
        }
        double mid = getY() + getBbHeight() / 2;
        return Domains.isActive(level, getX(), getZ()) && Math.abs(mid - Domains.cloudHeight(level)) <= EndOverhaulConfig.elderWyrmLayerBand();
    }

    /**
     * {@code player}, riding it, offers it the Coral Dust in {@code hand}. Wild, it eats only where it can fly (in breath, or
     * anywhere in the sky biomes it lives in), and after
     * {@code elderWyrm.tameFeeds} of them takes its feeder as its rider; tamed, it eats to heal. True if the offer was
     * taken up (eaten or refused); false if this is not its rider or not Coral Dust.
     */
    public boolean feedFromBack(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player.getVehicle() != this || !held.is(ModCoral.CORAL_DUST.get()) || !(level() instanceof ServerLevel sl)) return false;
        if (isTame()) {
            if (getHealth() >= getMaxHealth()) return false;
            eat(player, held, hand);
            return true;
        }
        if (!inBreath(sl) && !io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(sl, position())) {
            playAction("refuse");
            playSound(ModSounds.ELDER_WYRM_REFUSE.get(), 1.0F, 1.0F);
            level().broadcastEntityEvent(this, (byte) 6); // smoke
            player.displayClientMessage(Component.translatable("message.endoverhaul.elder_wyrm.no_breath"), true);
            return true;
        }
        eat(player, held, hand);
        trust++;
        if (trust >= EndOverhaulConfig.elderWyrmTameFeeds() && !net.neoforged.neoforge.event.EventHooks.onAnimalTame(this, player)) {
            tame(player);
            setOrderedToSit(false);
            setPersistenceRequired();
            HomeTie.keep(this); // its nest lost it, at once
            playAction("tame");
            playSound(ModSounds.ELDER_WYRM_TAME.get(), 1.2F, 1.0F);
            level().broadcastEntityEvent(this, (byte) 7); // hearts
            player.displayClientMessage(Component.translatable("message.endoverhaul.elder_wyrm.tamed"), true);
        } else {
            HomeTie.keep(this); // its nest remembers this meal, at once
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight(), getZ(), 6, 0.6, 0.3, 0.6, 0.02);
        }
        return true;
    }

    private void eat(Player player, ItemStack held, InteractionHand hand) {
        if (!player.getAbilities().instabuild) held.shrink(1);
        playAction("eat");
        playSound(ModSounds.ELDER_WYRM_EAT.get(), 1.0F, 0.9F + random.nextFloat() * 0.2F);
        if (isTame()) heal((float) EndOverhaulConfig.elderWyrmHealPerDust());
        gameEvent(net.minecraft.world.level.gameevent.GameEvent.EAT, player);
    }

    /** Coral Dust eaten toward its taming. */
    @Override
    public int trust() {
        return trust;
    }

    @Override
    public void setTrust(int trust) {
        this.trust = trust;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false; // no breeding: Elder Wyrms are old Wyrms, not a brood
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    // ---- life ----

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new DriftGoal());
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0) {
            @Override
            public boolean canUse() {
                return !flyMode && !isTame() && !isVehicle() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !flyMode && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F) {
            @Override
            public boolean canUse() {
                return flyMode && super.canUse(); // coiled, it lifts its head to them instead (stir)
            }

            @Override
            public boolean canContinueToUse() {
                return flyMode && super.canContinueToUse();
            }
        });
    }

    @Override
    public void tick() {
        // Before it moves: at once after a load (airworthy is not saved), each tick under a rider (whose client flies it
        // by this synced answer, so it must not lag at a domain's edge), else each half second. Here, not in the AI step,
        // so a NoAI one still knows.
        if (!level().isClientSide && (tickCount < 2 || isVehicle() || edgeReturning() || tickCount % 10 == 0)) refreshAirworthy();
        super.tick();
        Mounts.keepRidersSoft(this);
        resetFallDistance();
        if (level().isClientSide) {
            calls.tick();
            double dx = getX() - xo, dz = getZ() - zo;
            // a client is told whether something stands on the ground only as it moves: one come upon at rest is looked at
            aloft = onGround() || !level().noCollision(this, getBoundingBox().move(0, -0.1, 0)) ? 0 : aloft + 1;
            down = !flying() && aloft < (down ? 5 : 1); // a step down is no flight
            still = !down || isVehicle() || dx * dx + dz * dz > 2.0E-4 ? 0 : still + 1;
            stirred = still > 0 ? 0 : stirred + 1;
            boolean lies = down && !isVehicle() && (curled ? stirred < 5 : still > (isOrderedToSit() ? 3 : SETTLES) || still > 0 && tickCount < 10);
            if (curled && !lies) wokeAt = tickCount;
            curled = lies;
        } else {
            if (boostLeft > 0 && getControllingPassenger() == null) boostLeft--;
            lessons.tick();
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        useControls(flying());
        if (tickCount % 20 == 0 && !HomeTie.keep(this)) return;
        if (grudge != null) nurse();
        rebuke.tick(sl);
        io.github.rowena151.endoverhaul.alive.antic.GreatAntics.meet(this);
        if (!flyMode && isOrderedToSit()) navigation.stop();
        if (entityData.get(DATA_BOOST) != boostLeft && boostLeft == 0) entityData.set(DATA_BOOST, 0);
        if (stirLeft > 0) stirLeft--;
        else if (!flyMode && onGround() && !isVehicle() && navigation.isDone() && tickCount % 10 == 0) stir();
        // Nourished and awake, it sheds a scale now and then, like any Wyrm.
        if (shedTicks < 0) shedTicks = nextShed();
        if (tickCount % 20 == 0 && breathHolds(sl, position()) && (shedTicks -= 20) <= 0) {
            shed(sl);
            shedTicks = nextShed();
        }
    }

    /** Coiled, it lifts its head to see who comes near, and then lets a while go by. */
    private void stir() {
        double r = io.github.rowena151.endoverhaul.config.MobLifeConfig.wakeRange();
        if (level().getNearestPlayer(getX(), getY(), getZ(), r, e -> !e.isSpectator() && !((Player) e).isDiscrete()) == null) return;
        playAction("peer");
        stirLeft = 160 + random.nextInt(240);
    }

    private int nextShed() {
        int lo = EndOverhaulConfig.elderWyrmShedMin(), hi = EndOverhaulConfig.elderWyrmShedMax();
        return lo + random.nextInt(hi - lo + 1);
    }

    private void shed(ServerLevel level) {
        var item = new net.minecraft.world.entity.item.ItemEntity(level, getX(), getY() - 0.3, getZ(), new ItemStack(ModMaterials.WYRM_SCALE.get()));
        item.setDeltaMovement((random.nextDouble() - 0.5) * 0.1, -0.02, (random.nextDouble() - 0.5) * 0.1);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
        level.playSound(null, blockPosition(), ModSounds.WYRM_SHED.get(), SoundSource.NEUTRAL, 0.7F, 0.8F);
    }

    /**
     * Wild and flying, it drifts slowly at height over land, toward breath when there is some near; carrying someone,
     * it makes for a breath cloud, or else climbs to the breath layer: the ride a wild one gives is the way to tame it.
     * A tamed one with no one steering it stays where it was left.
     */
    private class DriftGoal extends Goal {
        @Nullable private Vec3 target;

        DriftGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!flyMode || isTame() || grudge != null || rebuke.busy() || !navigation.isDone() || random.nextInt(isVehicle() ? 10 : io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(level(), position()) ? io.github.rowena151.endoverhaul.config.SkyLifeConfig.elderDriftOdds() : 50) != 0) return false;
            target = pick();
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return flyMode && !isTame() && !rebuke.busy() && !navigation.isDone();
        }

        @Override
        public void start() {
            if (target != null) navigation.moveTo(target.x, target.y, target.z, 1.0);
        }

        /** The island it is on its way to in the sky, a spot over its middle. */
        @Nullable private Vec3 goal;

        /** Up there it goes its rounds: from island to island about the nearest player (about itself, with none near), slow and in no hurry. */
        @Nullable
        private Vec3 round(ServerLevel sl) {
            if (goal != null && goal.distanceToSqr(position()) > 12 * 12 && goal.distanceToSqr(position()) < Mth.square(2.0 * io.github.rowena151.endoverhaul.config.SkyLifeConfig.elderRoundRange())) return goal;
            Player p = sl.getNearestPlayer(ElderWyrm.this, 128);
            Vec3 at = p != null && io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(sl, p.position()) ? p.position() : position();
            var near = io.github.rowena151.endoverhaul.skylayer.SkyLayout.landmarks(io.github.rowena151.endoverhaul.lattice.EndLattice.get(sl.getServer()), io.github.rowena151.endoverhaul.config.SkyConfig.layout(), at.x, at.z, io.github.rowena151.endoverhaul.config.SkyLifeConfig.elderRoundRange());
            goal = null;
            if (near.isEmpty()) return null;
            int[] n = near.get(random.nextInt(near.size()));
            goal = new Vec3(n[0] + 0.5, io.github.rowena151.endoverhaul.skylife.SkyHold.clampY(n[1] + 7 + random.nextInt(6)), n[2] + 0.5);
            return goal;
        }

        @Nullable
        private Vec3 pick() {
            if (!(level() instanceof ServerLevel sl)) return null;
            boolean carrying = isVehicle();
            if (carrying || random.nextInt(3) == 0) {
                AreaEffectCloud c = Breath.nearby(sl, blockPosition(), EndOverhaulConfig.elderWyrmSeekRange()).stream()
                        .min(java.util.Comparator.comparingDouble(ElderWyrm.this::distanceToSqr)).orElse(null);
                if (c != null) return new Vec3(c.getX() + random.nextInt(3) - 1, c.getY() + 0.5 + random.nextInt(2), c.getZ() + random.nextInt(3) - 1);
                if (carrying && Domains.isActive(sl, getX(), getZ())) {
                    // up to the breath layer a leg at a time: a path straight there is longer than it can plan
                    double rise = Domains.cloudHeight(sl) - getBbHeight() / 2 - getY();
                    return new Vec3(getX() + random.nextInt(17) - 8, getY() + net.minecraft.util.Mth.clamp(rise, -CLIMB_LEG, CLIMB_LEG), getZ() + random.nextInt(17) - 8);
                }
            }
            if (io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(sl, position())) {
                // In the sky (docs/22) it needs no land under it: it goes where the air is open, and stays up there.
                int reach = io.github.rowena151.endoverhaul.config.SkyLifeConfig.elderReach();
                Vec3 round = round(sl);
                if (round != null && random.nextInt(5) != 0) {
                    Vec3 to = round.subtract(position());
                    if (to.length() > reach) to = to.scale(reach / to.length());
                    Vec3 t = position().add(to);
                    if (sl.isPositionEntityTicking(BlockPos.containing(t)) && sl.noCollision(ElderWyrm.this, getBoundingBox().move(to))) return t;
                    goal = null; // something stands in its way: another island
                }
                double ang = random.nextDouble() * Math.PI * 2, d = 10 + random.nextDouble() * (reach - 10);
                Vec3 t = new Vec3(getX() + Math.cos(ang) * d, io.github.rowena151.endoverhaul.skylife.SkyHold.clampY(getY() + random.nextInt(17) - 8), getZ() + Math.sin(ang) * d);
                return sl.hasChunkAt(BlockPos.containing(t)) && sl.noCollision(ElderWyrm.this, getBoundingBox().move(t.subtract(position()))) ? t : null;
            }
            for (int i = 0; i < 8; i++) {
                double ang = random.nextDouble() * Math.PI * 2, d = 6 + random.nextDouble() * 16;
                int x = Mth.floor(getX() + Math.cos(ang) * d), z = Mth.floor(getZ() + Math.sin(ang) * d);
                if (!sl.hasChunk(x >> 4, z >> 4)) continue;
                int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(sl, Heightmap.Types.MOTION_BLOCKING, x, z);
                if (ground <= Math.max(sl.getMinBuildHeight(), 0) + 1 && sl.dimension() == Level.END) continue; // never out over the void
                if (!breathHolds(sl, new Vec3(x + 0.5, getY(), z + 0.5))) continue; // never past the breath's edge
                int lo = EndOverhaulConfig.elderWyrmHeightMin(), hi = EndOverhaulConfig.elderWyrmHeightMax();
                return new Vec3(x + 0.5, ground + lo + random.nextInt(hi - lo + 1), z + 0.5);
            }
            return null;
        }
    }

    // ---- animation ----

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(MotionCalls.carrier(this, MODEL, move -> {
            if (curled || !move.equals("peer")) calls.add(move, random.nextBoolean());
        }, ACTIONS));
        controllers.add(MotionCalls.manners(this, clip -> MODEL, move -> {
            if (!curled) calls.add(move, false); // coiled, it only lifts its head
        }));
    }

    /** Client: the one-shots its next frame lays over what it is doing. */
    public java.util.Queue<String> motionCalls() {
        return calls.waiting();
    }

    /**
     * What it is doing, for its body to show (client): on the ground (outside the breath, or told to rest) it slithers
     * or lies coiled; in the air it swims, whichever way it goes.
     */
    public SerpentMotion.Stance stance() {
        if (isDeadOrDying()) return SerpentMotion.Stance.DEATH;
        if (curled) return SerpentMotion.Stance.CURL;
        if (tickCount - wokeAt < WAKES && !isVehicle()) return SerpentMotion.Stance.WAKE;
        return down ? SerpentMotion.Stance.SLITHER : SerpentMotion.Stance.SWIM;
    }

    /** What its body shows this frame (client). */
    public SerpentMotion.Now motion(float partial) {
        double x = getX() - xo, z = getZ() - zo;
        return new SerpentMotion.Now((tickCount % 96000 + partial) / 20F, getId() * 31 + 7, stance(), Mth.rotLerp(partial, yBodyRotO, yBodyRot),
                (float) Math.sqrt(x * x + z * z) * 20, (float) (getY() - yo) * 20, isVehicle(), (deathTime + partial) / 20F, Anims.tourPose(this));
    }

    void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(Anims.ACTION, anim);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    // ---- body ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !rebuke.windingUp()) playAction("hurt");
        if (hit && !level().isClientSide && isAlive() && io.github.rowena151.endoverhaul.combat.FightBack.culprit(this, source) instanceof LivingEntity by) {
            rebuke.struck(by);
            if (by instanceof Player p && !isTame() && !isVehicle()) io.github.rowena151.endoverhaul.skylife.Skein.guard((ServerLevel) level(), this, p);
        }
        return hit;
    }

    /** Server: what it does about somebody who struck it. */
    private final ElderRebuke rebuke = new ElderRebuke(this);

    /** Who broke its nest's heart, and until when it goes on coming for them. */
    @Nullable
    private LivingEntity grudge;
    private int grudgeUntil;

    @Override
    public void avenge(LivingEntity by) {
        grudge = by;
        grudgeUntil = tickCount + io.github.rowena151.endoverhaul.config.HomesConfig.angerTicks();
        rebuke.struck(by);
    }

    /** It goes after whom it bears a grudge, breath after breath, until its anger is spent. */
    private void nurse() {
        if (tickCount > grudgeUntil || isTame() || !grudge.isAlive() || grudge.level() != level() || distanceTo(grudge) > 96) {
            grudge = null;
            return;
        }
        if (tickCount % 10 != 0 || rebuke.busy()) return;
        rebuke.struck(grudge);
        if (!rebuke.busy() && navigation.isDone()) navigation.moveTo(grudge.getX(), grudge.getY() + 3, grudge.getZ(), 1.3);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        HomeTie.lost(this);
    }

    @Override
    public boolean windingUp() {
        return rebuke.windingUp();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && (isTame() || isPersistenceRequired() || requiresCustomPersistence() || hasCustomName() || isLeashed());
    }

    /** It comes out of the air, wherever its home sends it: an animal's rule (grass or daylight under it) would never let one in here. */
    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return distance > 128 * 128 && !isTame() && !hasCustomName() && !isLeashed() && !isVehicle() && !isPersistenceRequired();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Trust", trust);
        // Entity saves NoGravity from isNoGravity(), which is true whenever it flies: keep only the flag itself, or one
        // saved in flight would float forever after a load, even outside the breath.
        if (super.isNoGravity()) tag.putBoolean("NoGravity", true);
        else tag.remove("NoGravity");
        tag.putInt("ShedTicks", shedTicks);
        if (lastAir != null) putVec(tag, "LastAir", lastAir);
        if (lastGround != null) putVec(tag, "LastGround", lastGround);
        // The places are only good in this dimension: one carried through a portal forgets them (see readAdditionalSaveData).
        if (lastAir != null || lastGround != null) tag.putString("EdgeDim", level().dimension().location().toString());
    }

    private void putVec(CompoundTag tag, String key, Vec3 v) {
        tag.put(key, newDoubleList(v.x, v.y, v.z));
    }

    @Nullable
    private static Vec3 getVec(CompoundTag tag, String key) {
        var l = tag.getList(key, net.minecraft.nbt.Tag.TAG_DOUBLE);
        return l.size() == 3 ? new Vec3(l.getDouble(0), l.getDouble(1), l.getDouble(2)) : null;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        trust = tag.getInt("Trust");
        if (tag.contains("ShedTicks")) shedTicks = tag.getInt("ShedTicks");
        boolean here = !tag.contains("EdgeDim") || tag.getString("EdgeDim").equals(level().dimension().location().toString());
        lastAir = here ? getVec(tag, "LastAir") : null;
        lastGround = here ? getVec(tag, "LastGround") : null;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.ELDER_WYRM_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.ELDER_WYRM_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.ELDER_WYRM_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    /** Its box is its shoulders' only; its tail and head reach far out of it. */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(6);
    }

    /** It hums with its whole throat, not only its voice. */
    @Override
    public void playAmbientSound() {
        super.playAmbientSound();
        if (flying() && !rebuke.windingUp()) playAction("hum");
    }

    @Override
    public int getAmbientSoundInterval() {
        return 480;
    }

    /** Ticks it lies dying: long enough for its death clip, not vanilla's one second. */
    private static final int DEATH_TICKS = 78;
    private final io.github.rowena151.endoverhaul.entity.DyingFall dying = new io.github.rowena151.endoverhaul.entity.DyingFall();

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        io.github.rowena151.endoverhaul.skylife.SkyHold.loot(this, () -> super.dropAllDeathLoot(level, source));
    }

    @Override
    protected void tickDeath() {
        // Its rider would go on steering the body from their own game: they come off, floating down (removePassenger).
        if (deathTime == 0 && !level().isClientSide) ejectPassengers();
        deathTime++;
        if (!level().isClientSide && !isRemoved() && dying.tick(this, DEATH_TICKS)) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(ModSounds.ELDER_WYRM_STEP.get(), 0.6F, 1.0F);
    }
}
