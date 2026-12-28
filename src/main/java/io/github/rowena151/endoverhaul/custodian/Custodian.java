package io.github.rowena151.endoverhaul.custodian;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.city.EndCities;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.EnumSet;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Custodian (docs/19): a First its End City finished corrupting. Where an Enderman is a First that came loose, a
 * Custodian is one that locked; it is still keeping the vault. One stands in each Domain City's tallest tower, placed
 * with the top vault (which remembers it) and saved with the city; it never fades and is never replaced.
 * <p>
 * It walks a slow round of its room ({@link CustodianRoom}: whatever hall its vault stands in) and minds nobody else's
 * business, until someone comes into that room, strikes it or tries its vault. Then it wakes, for {@code custodian.wakeTicks}
 * in which it does nothing but be seen to, and has one rule: watched (a player's crosshair on it within
 * {@code custodian.watchRange}, with a clear line) it walks slowly with its plates shut and takes
 * {@code custodian.shutDamage} of every hit; unwatched it leaks violet light for a moment and blinks beside its target,
 * limbs first, and for {@code custodian.openTicks} its plates stand open and it takes full damage, then they shut and it
 * swings its slab. Pinned, or standing in a Pinstone field, it cannot blink and never opens. It follows nobody out of its
 * city. It mends nothing in a fight, only once everybody has been gone for {@code custodian.healAfterTicks}. Under a
 * ceiling too low for it it stoops; walls do it no harm.
 * <p>
 * When its domain dies it comes loose over the city's days of decay ({@code cities.decayDays}): its plates fall one by one
 * and at the end it walks out a Peeled. Killed, its plates drop one by one off the light under them,
 * it kneels and breaks apart; it drops only XP, and its top vault opens.
 */
public class Custodian extends Monster implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, io.github.rowena151.endoverhaul.alive.Manners.Mannered {
    public static final String MODEL = "custodian";
    /** Its plates as model bones, in the order they fall as it comes loose (scripts/models/custodian.py). */
    public static final String[] PLATES = {"plate_shin_left", "plate_shin_right", "plate_tabard", "plate_hip_left", "plate_hip_right", "plate_back",
            "plate_shoulder_left", "plate_shoulder_right", "plate_chest_left", "plate_chest_right", "plate_head"};

    /** What it is doing, as the clients see it. */
    public enum Phase { STILL, WINDUP, OPEN, WAKE }

    private static final EntityDataAccessor<Boolean> WATCHED = SynchedEntityData.defineId(Custodian.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(Custodian.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> RAISED = SynchedEntityData.defineId(Custodian.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SHED = SynchedEntityData.defineId(Custodian.class, EntityDataSerializers.INT);
    /** It stands under a ceiling too low for it, bowed. */
    private static final EntityDataAccessor<Boolean> STOOPED = SynchedEntityData.defineId(Custodian.class, EntityDataSerializers.BOOLEAN);
    /** How high it stands bowed, and its eyes: a room three blocks high is just enough. */
    private static final float BOWED = 2.9F, BOWED_EYES = 2.4F;
    private static final ResourceLocation SLOW = io.github.rowena151.endoverhaul.EndOverhaul.id("custodian_watched");
    private static final ResourceLocation COOP_HEALTH = io.github.rowena151.endoverhaul.EndOverhaul.id("custodian_coop_health");
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.78F, 0.45F, 1.0F), 1.2F);

    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_crown", "idle_slab", "idle_seize", "idle_lull") /* what it does at a place is its round's: Round */,
            WATCHED_IDLES = Anims.idles(MODEL, "idle_watched", "watched_strain", "watched_level");
    /** Blocks a second its walk clip's feet are planted at: stride 20 px over 0.55 of 2.4 s (custodian_anims.py). */
    private static final double WALK_SPEED = 20 / (0.55 * 2.4) / 16;
    private static final RawAnimation WALK = Anims.loop(MODEL, "walk"), STANCE = Anims.loop(MODEL, "idle") /* no small habits between its blows */,
            WINDUP = Anims.loop(MODEL, "windup"), OPEN = Anims.loop(MODEL, "open"), WAKE = Anims.hold(MODEL, "wake"), DEATH = Anims.hold(MODEL, "death");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /** The top vault it keeps (the middle of its floors); null until it has a place. */
    @Nullable
    private BlockPos home;
    /** The registry key of the domain whose death loosens it; computed once, in the End, from its home. */
    private long domainKey = UNKNOWN;
    private static final long UNKNOWN = Long.MAX_VALUE;
    /** The room it keeps; null until it has been measured. */
    @Nullable
    private BoundingBox room;
    /** The player who struck it from outside its room: it follows them down the whole tower (never out of the city). */
    @Nullable
    private UUID angeredBy;
    private int windupLeft, openLeft, wakeLeft, attackCooldown;
    /** Game time at which somebody last had to do with it: it mends, and falls asleep again, only long after. */
    private long lastBusy = Long.MIN_VALUE / 2;
    /** Ticks until its raised slab lands (-1: it is not raised), and on whom. */
    private int swingLeft = -1;
    @Nullable
    private LivingEntity swingAt;
    /** Client: how far its raised slab has lit up, 0..1, this tick and last. */
    private float slabLit, slabLitBefore;
    /** Client: how far it is bowed, 0..1, this tick and last. */
    private float bowed, bowedBefore;
    /** Client: game time at which it was last not watched. */
    private long watchedSince;
    private long lastBlink = -100000;
    /** Players its co-op health counts this fight: those on its floors when it turned on someone, and anyone who hurt it. */
    private final java.util.Set<UUID> fighters = new java.util.HashSet<>();

    public Custodian(EntityType<? extends Custodian> type, Level level) {
        super(type, level);
        xpReward = EndOverhaulConfig.custodianXp();
        setPersistenceRequired();
        if (!level.isClientSide) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(EndOverhaulConfig.custodianHealth());
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(EndOverhaulConfig.custodianSpeed());
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(EndOverhaulConfig.custodianAttackDamage());
            getAttribute(Attributes.ATTACK_KNOCKBACK).setBaseValue(EndOverhaulConfig.custodianKnockback());
            setHealth(getMaxHealth());
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 80.0).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 11.0).add(Attributes.ATTACK_KNOCKBACK, 1.4).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 48.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(WATCHED, false);
        b.define(PHASE, (byte) 0);
        b.define(RAISED, false);
        b.define(SHED, 0);
        b.define(STOOPED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new HoldGoal());
        goalSelector.addGoal(2, new KeepGoal());
        goalSelector.addGoal(4, new io.github.rowena151.endoverhaul.alive.Manners.Hold(this));
        goalSelector.addGoal(5, round = new CustodianRound(this));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    // ---------------------------------------------------------------- state
    public boolean isWatched() {
        return entityData.get(WATCHED);
    }

    public Phase phase() {
        return Phase.values()[Math.min(entityData.get(PHASE), Phase.values().length - 1)];
    }

    private void setPhase(Phase p) {
        entityData.set(PHASE, (byte) p.ordinal());
    }

    /** Whether its plates stand open (it takes full damage). */
    public boolean isOpen() {
        return phase() == Phase.OPEN;
    }

    /** Plates fallen as it comes loose (the first n of {@link #PLATES}). */
    public int shed() {
        return entityData.get(SHED);
    }

    @Nullable
    public BlockPos home() {
        return home;
    }

    /** Gives it its place: the top vault it keeps. Its round stays in the room round it, measured anew. */
    public void setHome(BlockPos vault) {
        home = vault.immutable();
        room = null;
        restrictTo(home, EndOverhaulConfig.custodianHomeRadius());
    }

    /** The room it keeps, if its builder knows it better than {@link CustodianRoom} could tell; after {@link #setHome}. */
    public void setRoom(BoundingBox hall) {
        room = hall;
    }

    /** The room it keeps; null while it can't be told, its land not being loaded. */
    @Nullable
    public BoundingBox room() {
        if (room == null && home != null && !level().isClientSide)
            room = CustodianRoom.measure(level(), home, EndOverhaulConfig.custodianHomeRadius(), EndOverhaulConfig.custodianHomeAbove());
        return room;
    }

    /** Whether it is bowed under a low ceiling. */
    public boolean isStooped() {
        return entityData.get(STOOPED);
    }

    @Override
    public net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        var full = super.getDefaultDimensions(pose);
        return isStooped() ? net.minecraft.world.entity.EntityDimensions.scalable(full.width(), BOWED).withEyeHeight(BOWED_EYES) : full;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STOOPED.equals(key)) refreshDimensions();
    }

    /** Bows under a ceiling too low for it, over it or a step from it, and rises where there is room again. */
    private void stoop() {
        boolean low = false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1 && !low; dx++) for (int dz = -1; dz <= 1 && !low; dz++) low = lowOver(p.setWithOffset(blockPosition(), dx, 0, dz));
        if (low != isStooped()) entityData.set(STOOPED, low);
    }

    /** Whether one can stand at {@code foot} bowed, but not upright: the fourth block up is stone. */
    private boolean lowOver(BlockPos foot) {
        for (int y = 0; y < 3; y++) if (!level().getBlockState(foot.above(y)).getCollisionShape(level(), foot.above(y)).isEmpty()) return false;
        return !level().getBlockState(foot.above(3)).getCollisionShape(level(), foot.above(3)).isEmpty();
    }

    /** For tests and commands: the domain whose death loosens it (by registry key), instead of the one its city is in. */
    public void setDomainKey(long key) {
        domainKey = key;
    }

    /** Pinned (the effect, a Pinstone field or a player's armor near it): no blink, plates never open. */
    public boolean isPinned() {
        return io.github.rowena151.endoverhaul.enhance.WornEffects.held(this);
    }

    /** Whether {@code at} is in its room, widened by {@code margin}. Anywhere, if it has no place yet; nowhere, while its room can't be told. */
    public boolean inRoom(Vec3 at, double margin) {
        if (home == null) return true;
        BoundingBox b = room();
        return b != null && CustodianRules.within(at.x, at.y, at.z, b.minX(), b.minY(), b.minZ(), b.maxX() + 1, b.maxY() + 1, b.maxZ() + 1, margin);
    }

    /** Whether {@code at} is in its tower: its room and every floor below it, down {@code custodian.towerDepth}. */
    public boolean inTower(Vec3 at) {
        if (home == null) return false;
        BoundingBox b = room();
        return b != null && CustodianRules.within(at.x, at.y, at.z, b.minX(), b.minY() - EndOverhaulConfig.custodianTowerDepth(), b.minZ(), b.maxX() + 1, b.maxY() + 1, b.maxZ() + 1,
                EndOverhaulConfig.custodianLeashMargin());
    }

    /** Whether it may go to {@code at} after {@code t}: in its room or a step past it; down its tower too after one who struck it from there. */
    private boolean mayFollow(LivingEntity t, Vec3 at) {
        return inRoom(at, EndOverhaulConfig.custodianLeashMargin()) || t.getUUID().equals(angeredBy) && inTower(at);
    }

    /**
     * Whether a player's crosshair is on it: within {@code custodian.watchRange}, the look ray through its body, and a
     * clear line between them (a wall between you is looking away). The Enderman's stare check turned round: it is the
     * body, not the eyes, and it calms it rather than angering it.
     */
    public boolean watchedBy(Player p) {
        if (p.isSpectator() || !p.isAlive() || p.level() != level()) return false;
        double r = EndOverhaulConfig.custodianWatchRange();
        if (p.distanceToSqr(this) > r * r) return false;
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getViewVector(1.0F).scale(r));
        return getBoundingBox().inflate(0.3).clip(eye, end).isPresent() && p.hasLineOfSight(this);
    }

    /**
     * Whether its plates are held shut by watching now: only its target's gaze counts (audit 2026-12-19: a friend's gaze
     * no longer keeps it shut, so co-op can open it), unless {@code custodian.anyWatcherShuts}; on its round, anyone's.
     */
    public boolean heldByGaze() {
        LivingEntity t = getTarget();
        boolean targetWatching = t instanceof Player tp && watchedBy(tp);
        boolean anyWatcher = EndOverhaulConfig.custodianAnyWatcherShuts();
        boolean anyone = (t == null || anyWatcher) && !targetWatching && anyoneWatching();
        return CustodianRules.watched(t != null, targetWatching, targetWatching || anyone, anyWatcher);
    }

    /** Ticks somebody who is not its foe has been looking at it. */
    private int looked;

    /** {@link #heldByGaze}; but one that has nothing against whoever looks is not held at once, nor for ever, nor in the middle of something it does for them. */
    private boolean held() {
        if (!heldByGaze()) {
            looked = 0;
            return false;
        }
        if (getTarget() != null) return true;
        if (io.github.rowena151.endoverhaul.alive.antic.Antics.at(this) != null || io.github.rowena151.endoverhaul.alive.antic.Pastimes.doing(this) != null || io.github.rowena151.endoverhaul.alive.Encounters.busy(this)) return false;
        return ++looked > io.github.rowena151.endoverhaul.config.MobLifeConfig.custodianLookHolds() && looked < io.github.rowena151.endoverhaul.config.MobLifeConfig.custodianLookTires();
    }

    private boolean anyoneWatching() {
        for (Player p : level().players()) if (watchedBy(p)) return true;
        return false;
    }

    // ---------------------------------------------------------------- ticking
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            if (!isWatched()) watchedSince = level().getGameTime();
            slabLitBefore = slabLit;
            if (tickCount <= 1) bowed = isStooped() ? 1 : 0;
            bowedBefore = bowed;
            bowed = net.minecraft.util.Mth.clamp(bowed + (isStooped() && isAlive() ? 0.12F : -0.06F), 0, 1);
            boolean up = entityData.get(RAISED) && isAlive();
            slabLit = net.minecraft.util.Mth.clamp(slabLit + (up ? 1.0F / Math.max(1, EndOverhaulConfig.custodianSwingWindup()) : -0.25F), 0, 1);
        }
        if (!(level() instanceof ServerLevel sl) || !isAlive()) return;
        if (home == null) setHome(blockPosition());
        else if (!hasRestriction()) restrictTo(home, EndOverhaulConfig.custodianHomeRadius());
        keepTarget(sl); // first, so a target who died or logged out this tick is let go before its gaze is read
        boolean watched = held(), pinned = isPinned();
        entityData.set(WATCHED, watched);
        if (tickCount % 5 == 1) stoop();
        manners.tick(sl);
        pressing(sl);
        speed(watched, pinned);
        fight(sl, watched, pinned);
        heal(sl);
        // The fight is over once it is whole again with nobody to keep: its co-op count starts afresh.
        if (getTarget() == null && !fighters.isEmpty() && getHealth() >= getMaxHealth()) {
            fighters.clear();
            rescale();
        }
        setAggressive(getTarget() != null);
        if (swingLeft >= 0) {
            getNavigation().stop(); // it plants itself behind the slab
            if (--swingLeft < 0) land();
            else heave(sl);
        }
        if (attackCooldown > 0) attackCooldown--;
        int every = EndOverhaulConfig.custodianCheckTicks();
        if ((tickCount + getId()) % every == 0) {
            keepEndermenOff(sl);
            loosen(sl);
        }
    }

    /** The wall it is putting a piece back into, and ticks until it presses it home. */
    @Nullable
    private BlockPos wall;
    private int pressIn;

    private CustodianRound round;

    /** Whether it is on its round, going to a stop or at one. */
    public boolean onRound() {
        return goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() == round && g.isRunning());
    }

    /** Sends it on its round at once, to a place where it does {@code clip}. For tests. */
    public void sendTo(String clip) {
        round.wish = clip;
    }

    /** What it turns to for {@code clip} at {@code at}: at a window a little to one side, for the clip then turns its frame to the glass. */
    Vec3 facingFor(String clip, BlockPos at) {
        Vec3 to = at.getCenter();
        return clip.equals("idle_window") ? position().add(to.subtract(position()).yRot(WINDOW_TURN * net.minecraft.util.Mth.DEG_TO_RAD)) : to;
    }

    /** How far idle_window turns it, in degrees (custodian_anims.py). */
    private static final float WINDOW_TURN = -32;

    /** It has reached a stop on its round: there it does {@code clip}, facing {@code at}. False if it can't yet. Public for films. */
    public boolean stopAt(String clip, BlockPos at) {
        if (!manners.show(clip, facingFor(clip, at))) return false;
        wall = clip.equals("idle_tend") ? at.immutable() : null;
        pressIn = CustodianRound.PRESS;
        return true;
    }

    /** The heel of its hand on the stone: it carries down the tower, so you hear it at work before you see it. */
    private void pressing(ServerLevel sl) {
        if (wall == null) return;
        if (!manners.holding()) wall = null; // looked at, or roused
        else if (--pressIn <= 0) {
            var stone = sl.getBlockState(wall);
            if (!stone.isAir()) {
                var set = stone.getSoundType(sl, wall, this);
                sl.playSound(null, wall, set.getPlaceSound(), net.minecraft.sounds.SoundSource.HOSTILE, (float) EndOverhaulConfig.custodianTendVolume(), set.getPitch() * 0.7F);
                Vec3 face = wall.getCenter(), out = getEyePosition().subtract(face).multiply(1, 0, 1).normalize().scale(0.6);
                sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, stone), face.x + out.x, face.y, face.z + out.z, 12, 0.15, 0.2, 0.15, 0.03);
            }
            wall = null;
        }
    }

    /** The slow walk while watched or pinned, its own pace otherwise (a transient multiplier on its speed). */
    private void speed(boolean watched, boolean pinned) {
        var attr = getAttribute(Attributes.MOVEMENT_SPEED);
        double share = CustodianRules.speedShare(watched, pinned, EndOverhaulConfig.custodianWatchedSpeed());
        var mod = attr.getModifier(SLOW);
        if (share >= 1) {
            if (mod != null) attr.removeModifier(SLOW);
        } else if (mod == null || mod.amount() != share - 1) {
            attr.addOrUpdateTransientModifier(new AttributeModifier(SLOW, share - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Takes a player who comes into its room; lets go of one who leaves it (or its tower, if they struck it from there). */
    private void keepTarget(ServerLevel sl) {
        LivingEntity t = getTarget();
        if (sl.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) { // on Peaceful it keeps its round and turns on nobody
            if (t != null) {
                setTarget(null);
                angeredBy = null;
                setPhase(Phase.STILL);
                if (home != null) getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.0);
            }
            return;
        }
        if (t != null) {
            boolean angered = t.getUUID().equals(angeredBy), inReach = mayFollow(t, t.position());
            if (!t.isAlive() || t.isRemoved() || t.level() != sl || !inReach || (t instanceof Player p && (p.isSpectator() || p.getAbilities().instabuild))) {
                io.github.rowena151.endoverhaul.fray.Frays.forget(this);
                setTarget(null);
                if (angered) angeredBy = null;
                if (home != null) getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.0);
            }
            return;
        }
        if (tickCount % 10 != 0) return;
        if (home != null && sl.getGameTime() - lastBusy > 40 && !inRoom(position(), 1) && getNavigation().isDone()) goHome(sl);
        Player nearest = null;
        double best = Double.MAX_VALUE;
        for (Player p : sl.players()) {
            if (p.isSpectator() || p.getAbilities().instabuild || !p.isAlive() || !inRoom(p.position(), 0)) continue;
            double d = p.distanceToSqr(this);
            if (d < best) {
                best = d;
                nearest = p;
            }
        }
        if (nearest != null) provoke(nearest, false);
    }

    /**
     * Turns on {@code p}: they came into its room, struck it or tried its vault. {@code outside}: also down its tower.
     * Undisturbed until now it first wakes, for all to see.
     */
    public void provoke(Player p, boolean outside) {
        if (level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL || !isAlive()) return;
        if (outside) angeredBy = p.getUUID();
        if (getTarget() == p) return;
        boolean fresh = getTarget() == null;
        setTarget(p);
        if (getTarget() != p) return;
        if (phase() != Phase.WAKE) playSound(ModSounds.CUSTODIAN_CRACK.get(), 1.2F, 0.8F);
        if (fresh) countFighters();
        count(p);
    }

    /** Undisturbed until now it first wakes, whoever or whatever it is that disturbs it. */
    @Override
    public void setTarget(@Nullable LivingEntity t) {
        boolean asleep = !roused();
        super.setTarget(t);
        if (getTarget() == null || level().isClientSide) return;
        lastBusy = level().getGameTime();
        if (!asleep || phase() != Phase.STILL || EndOverhaulConfig.custodianWakeTicks() <= 0) return;
        wakeLeft = EndOverhaulConfig.custodianWakeTicks();
        getNavigation().stop();
        setPhase(Phase.WAKE);
        playSound(ModSounds.CUSTODIAN_WAKE.get(), 1.4F, 1.0F);
    }

    /** Whether it still is on its guard from the last time somebody had to do with it. */
    public boolean roused() {
        return getTarget() != null || level().getGameTime() - lastBusy < EndOverhaulConfig.custodianHealAfterTicks();
    }

    /** As it turns on someone: every player in its room (or at its door) counts toward its co-op health. */
    private void countFighters() {
        if (!(level() instanceof ServerLevel sl)) return;
        double margin = EndOverhaulConfig.custodianLeashMargin();
        for (Player q : sl.players())
            if (!q.isSpectator() && !q.getAbilities().instabuild && q.isAlive() && inRoom(q.position(), margin)) fighters.add(q.getUUID());
        rescale();
    }

    private void count(Player p) {
        if (p.isSpectator() || p.getAbilities().instabuild) return;
        if (fighters.add(p.getUUID())) rescale();
    }

    /**
     * Co-op health (audit 2026-12-19, the same rule as the Keeper's and the dragons'): max health times
     * {@code 1 + custodian.healthPerFighter × (n − 1)}, n capped at {@code custodian.maxFighters}; it keeps its share
     * of health, so a fight under way is neither healed nor cut short.
     */
    private void rescale() {
        var attr = getAttribute(Attributes.MAX_HEALTH);
        if (attr == null) return;
        double mult = CustodianRules.healthMultiplier(fighters.size(), EndOverhaulConfig.custodianHealthPerFighter(), EndOverhaulConfig.custodianMaxFighters());
        var old = attr.getModifier(COOP_HEALTH);
        double had = old == null ? 0.0 : old.amount();
        if (Math.abs(had - (mult - 1.0)) < 1e-6) return;
        float share = getHealth() / getMaxHealth();
        attr.removeModifier(COOP_HEALTH);
        if (mult > 1.0) attr.addPermanentModifier(new AttributeModifier(COOP_HEALTH, mult - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        setHealth(getMaxHealth() * share);
    }

    /** Players its co-op health counts this fight. */
    public int fightersCounted() {
        return fighters.size();
    }

    /** The blink and the opening (docs/19): windup, the blink, open, shut and swing. */
    private void fight(ServerLevel sl, boolean watched, boolean pinned) {
        LivingEntity t = getTarget();
        long now = sl.getGameTime();
        switch (phase()) {
            case WAKE -> {
                getNavigation().stop();
                if (t != null) {
                    getLookControl().setLookAt(t, 8F, 30F);
                    setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), yawTo(t), 6F));
                    yBodyRot = getYRot();
                }
                // the light under its plates comes up with it
                if (tickCount % 2 == 0) sl.sendParticles(VIOLET, getX(), getY() + 0.55 * getBbHeight(), getZ(), 1 + 4 * (EndOverhaulConfig.custodianWakeTicks() - wakeLeft) / EndOverhaulConfig.custodianWakeTicks(), 0.35, 0.8, 0.35, 0.0);
                if (t == null || --wakeLeft <= 0) {
                    setPhase(Phase.STILL);
                    lastBlink = now - EndOverhaulConfig.custodianBlinkCooldown();
                    playSound(ModSounds.CUSTODIAN_CRACK.get(), 1.2F, 0.8F);
                }
            }
            case WINDUP -> {
                if (t == null || watched || pinned) { // looked back at in time, or pinned: it stays put
                    setPhase(Phase.STILL);
                    return;
                }
                if (tickCount % 2 == 0) sl.sendParticles(VIOLET, getX(), getY() + 2.0, getZ(), 6, 0.35, 0.8, 0.35, 0.0);
                if (--windupLeft <= 0) {
                    if (blinkTo(sl, t)) {
                        lastBlink = now;
                        openLeft = EndOverhaulConfig.custodianOpenTicks();
                        setPhase(Phase.OPEN);
                    } else {
                        lastBlink = now; // nowhere to land: try again after a rest
                        setPhase(Phase.STILL);
                    }
                }
            }
            case OPEN -> {
                getNavigation().stop();
                if (t != null) getLookControl().setLookAt(t, 30F, 30F);
                if (tickCount % 3 == 0) sl.sendParticles(VIOLET, getX(), getY() + 1.8, getZ(), 3, 0.4, 0.7, 0.4, 0.0);
                if (pinned || --openLeft <= 0) {
                    setPhase(Phase.STILL);
                    playSound(ModSounds.CUSTODIAN_CRACK.get(), 1.0F, 1.1F);
                    if (t != null && inReach(t)) swing(t);
                }
            }
            case STILL -> {
                if (t == null || swingLeft >= 0) return; // the raised slab comes down first
                double d = distanceTo(t);
                if (CustodianRules.mayBlink(true, watched, pinned, now - lastBlink, EndOverhaulConfig.custodianBlinkCooldown(), d,
                        EndOverhaulConfig.custodianBlinkMinDistance())) {
                    windupLeft = EndOverhaulConfig.custodianBlinkWindup();
                    getNavigation().stop();
                    setPhase(Phase.WINDUP);
                    if (windupLeft <= 0) fight(sl, watched, pinned);
                }
            }
        }
    }

    private float yawTo(Entity t) {
        return (float) (net.minecraft.util.Mth.atan2(t.getZ() - getZ(), t.getX() - getX()) * net.minecraft.util.Mth.RAD_TO_DEG) - 90F;
    }

    /** Its slab is raised and about to come down. */
    public boolean isSwinging() {
        return swingLeft >= 0;
    }

    private boolean inReach(LivingEntity t) {
        double r = EndOverhaulConfig.custodianReach();
        return distanceToSqr(t) <= r * r && hasLineOfSight(t);
    }

    /** Its slab: a hard hit at arm's length that throws you back. */
    private void swing(LivingEntity t) {
        if (attackCooldown > 0 || swingLeft >= 0 || phase() != Phase.STILL) return; // never with a blink on its way
        attackCooldown = EndOverhaulConfig.custodianAttackCooldown();
        playAction("attack");
        swingAt = t;
        swingLeft = EndOverhaulConfig.custodianSwingWindup();
        if (swingLeft == 0) {
            land();
            return;
        }
        entityData.set(RAISED, true);
        playSound(ModSounds.CUSTODIAN_CRACK.get(), 1.0F, 0.75F);
    }

    /** The strain of holding the slab up: grit runs off it and the void's light is drawn into its seams, more as the blow nears. */
    private void heave(ServerLevel sl) {
        if (swingAt != null) { // it turns with whoever it means to hit
            lookAt(swingAt, 20F, 30F);
            setYBodyRot(getYRot());
        }
        Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot), slab = position().add(ahead.scale(-0.5)).add(-ahead.z * 0.1, 3.7, ahead.x * 0.1);
        float near = 1 - (float) swingLeft / Math.max(1, EndOverhaulConfig.custodianSwingWindup());
        sl.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, net.minecraft.world.level.block.Blocks.PURPUR_BLOCK.defaultBlockState()), slab.x, slab.y, slab.z,
                1 + Math.round(3 * near), 0.25, 0.3, 0.25, 0);
        io.github.rowena151.endoverhaul.combat.Effort.gather(sl, random, slab, 1.6, 1 + Math.round(2 * near));
    }

    /** Client: how far it is bowed under a low ceiling, 0..1. */
    public float stooped(float partial) {
        float k = net.minecraft.util.Mth.lerp(partial, bowedBefore, bowed);
        return k * k * (3 - 2 * k);
    }

    /** Client: how brightly the seams of its raised slab shine, 0..1. */
    public float slabLit(float partial) {
        return net.minecraft.util.Mth.lerp(partial, slabLitBefore, slabLit);
    }

    /** The slab comes down where its clip does: on its mark if they are still in reach, else on nothing. */
    private void land() {
        LivingEntity t = swingAt;
        swingAt = null;
        swingLeft = -1;
        entityData.set(RAISED, false);
        playSound(ModSounds.CUSTODIAN_ATTACK.get(), 1.2F, 1.0F);
        if (level() instanceof ServerLevel sl) { // the floor in front of it breaks under the blow, hit or miss
            Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
            io.github.rowena151.endoverhaul.combat.Effort.lash(sl, position(), ahead, 2.6);
            io.github.rowena151.endoverhaul.fx.Stir.burst(sl, position().add(ahead.scale(1.6)), 0, 1.4, 0.7);
        }
        if (t != null && t.isAlive() && t.level() == level() && inReach(t)) doHurtTarget(t);
        else { // it comes down on whoever else stands there
            Vec3 at = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(EndOverhaulConfig.custodianReach() / 2));
            io.github.rowena151.endoverhaul.fray.Strays.in(this, t, AABB.ofSize(at.add(0, 1, 0), EndOverhaulConfig.custodianReach(), 2.5, EndOverhaulConfig.custodianReach())).stream()
                    .filter(this::inReach).findFirst().ifPresent(this::doHurtTarget);
        }
    }

    /**
     * The blink: to open ground beside {@code t} (never into or out of a Pinstone field, never out of its room), limbs
     * first. Returns whether it went. Public for tests.
     */
    public boolean blinkTo(ServerLevel sl, LivingEntity t) {
        Vec3 from = position();
        Vec3 dir = from.subtract(t.position()).multiply(1, 0, 1);
        double base = dir.lengthSqr() < 1.0E-4 ? random.nextDouble() * Math.PI * 2 : Math.atan2(dir.z, dir.x);
        for (int i = 0; i < 16; i++) {
            // Beside the target first (a quarter turn either way), then all round.
            double a = base + (i < 2 ? (i == 0 ? 1 : -1) * Math.PI / 2 : (i - 2) * Math.PI * 2 / 14);
            double r = 1.8 + (i % 3) * 0.3;
            for (int dy = 0; dy >= -2; dy = dy == 0 ? 1 : dy == 1 ? -1 : -3) {
                double x = t.getX() + Math.cos(a) * r, z = t.getZ() + Math.sin(a) * r;
                BlockPos at = BlockPos.containing(x, t.getY() + dy, z);
                if (!sl.hasChunkAt(at)) continue; // never load a chunk to look for a landing
                if (!sl.getBlockState(at.below()).isFaceSturdy(sl, at.below(), Direction.UP)) continue;
                Vec3 to = new Vec3(x, at.getY(), z);
                if (!mayFollow(t, to) || !fits(sl, to)) continue;
                if (io.github.rowena151.endoverhaul.pinstone.Pinstone.pinned(sl, to)) continue;
                step(sl, to);
                lookAt(t, 360F, 360F);
                setYBodyRot(getYRot());
                setYHeadRot(getYRot());
                sl.playSound(null, to.x, to.y, to.z, ModSounds.CUSTODIAN_OPEN.get(), getSoundSource(), 1.2F, 1.0F);
                return true;
            }
        }
        return false;
    }

    /** Whether there is room for it at {@code to}, bowed if need be. */
    private boolean fits(net.minecraft.world.level.LevelReader level, Vec3 to) {
        double half = getBbWidth() / 2;
        return level.noCollision(this, new AABB(to.x - half, to.y, to.z - half, to.x + half, to.y + BOWED * getScale(), to.z + half));
    }

    /** The blink itself: gone here, there there, limbs first. */
    private void step(ServerLevel sl, Vec3 to) {
        Vec3 from = position();
        sl.sendParticles(VIOLET, from.x, from.y + 1.5, from.z, 30, 0.3, 1.2, 0.3, 0.0);
        sl.sendParticles(ModWeather.VOID_SPARK.get(), from.x, from.y + 1.5, from.z, 20, 0.3, 1.0, 0.3, 0.05);
        sl.playSound(null, from.x, from.y, from.z, ModSounds.CUSTODIAN_BLINK.get(), getSoundSource(), 1.0F, 1.0F);
        io.github.rowena151.endoverhaul.anim.Parting.leave(this, "blink_out", 9); // it folds up where it stood
        teleportTo(to.x, to.y, to.z);
        stoop();
        getNavigation().stop();
        playAction("arrive");
        sl.sendParticles(VIOLET, to.x, to.y + 1.5, to.z, 30, 0.6, 1.0, 0.6, 0.0);
    }

    /** It followed someone out and nobody is left there: on foot if there is a way, else it blinks back to its vault. */
    private void goHome(ServerLevel sl) {
        if (home == null || !sl.isLoaded(home)) return;
        var way = getNavigation().createPath(home, 2);
        if (way != null && way.canReach() && getNavigation().moveTo(way, 1.0)) return;
        if (isPinned() || phase() != Phase.STILL) return;
        BlockPos at = stand(sl, home, Direction.NORTH, null);
        if (at != null && !io.github.rowena151.endoverhaul.pinstone.Pinstone.pinned(sl, at.getBottomCenter())) step(sl, at.getBottomCenter());
    }

    /** It mends nothing while anybody is about: only once nobody has struck it, faced it or stood in its room for a while. */
    private void heal(ServerLevel sl) {
        if (tickCount % 10 != 0) return;
        long now = sl.getGameTime();
        if (getTarget() != null || anyoneIn(sl)) lastBusy = now;
        if (getHealth() < getMaxHealth() && CustodianRules.mends(now - lastBusy, EndOverhaulConfig.custodianHealAfterTicks()))
            heal((float) (EndOverhaulConfig.custodianHealPerSecond() / 2));
    }

    private boolean anyoneIn(ServerLevel sl) {
        for (Player p : sl.players()) if (!p.isSpectator() && !p.getAbilities().instabuild && p.isAlive() && inRoom(p.position(), 0)) return true;
        return false;
    }

    /** Endermen in the city keep out of its room: one that strays into it goes elsewhere. */
    private void keepEndermenOff(ServerLevel sl) {
        if (home == null || room() == null) return;
        int r = EndOverhaulConfig.custodianHomeRadius();
        for (EnderMan e : sl.getEntitiesOfClass(EnderMan.class, AABB.of(room()), e -> e.isAlive() && e != getTarget() && !(e instanceof io.github.rowena151.endoverhaul.peeled.Peeled))) {
            boolean gone = false;
            for (int i = 0; i < 16 && !gone; i++) {
                double a = random.nextDouble() * Math.PI * 2, d = r + 6 + random.nextDouble() * 10;
                gone = e.randomTeleport(home.getX() + 0.5 + Math.cos(a) * d, room().minY() - random.nextInt(1 + EndOverhaulConfig.custodianTowerDepth() / 2),
                        home.getZ() + 0.5 + Math.sin(a) * d, true);
            }
            if (!gone) e.getNavigation().moveTo(e.getX() + (e.getX() - home.getX()), e.getY(), e.getZ() + (e.getZ() - home.getZ()), 1.0);
        }
    }

    // ---------------------------------------------------------------- coming loose
    /**
     * How far it has come loose (0..1): its domain's dragon dead for this share of {@code cities.decayDays}, as its
     * city decays. Its domain is the one its city belongs to ({@link EndCities#domainKey}); outside the End, or out in
     * the Wastes, it has none and never loosens.
     */
    public double loosening(ServerLevel sl) {
        if (domainKey == UNKNOWN) {
            domainKey = sl.dimension() == Level.END && home != null ? EndCities.domainKey(sl.getSeed(), home.getX() + 0.5, home.getZ() + 0.5) : EndCities.NO_DOMAIN;
        }
        if (domainKey == EndCities.NO_DOMAIN) return 0;
        DomainRegistry.Entry e = DomainRegistry.get(sl.getServer()).peek(domainKey);
        boolean dead = e != null && e.state() != DomainState.ACTIVE;
        return CustodianRules.loosening(dead, e != null && e.state() == DomainState.ABANDONED, dead ? sl.getGameTime() - e.stateSince() : 0,
                EndOverhaulConfig.cityDecayDays() * 24000L);
    }

    /** Sheds the plates its loosening has come to; at the end it walks out a Peeled. Public for tests. */
    public void loosen(ServerLevel sl) {
        double k = loosening(sl);
        int shed = CustodianRules.platesShed(k, PLATES.length);
        if (shed > shed()) {
            for (int i = shed(); i < shed; i++) FallenPlate.drop(this, i, 0);
            entityData.set(SHED, shed);
            playSound(ModSounds.CUSTODIAN_LOOSEN.get(), 1.0F, 1.0F);
            sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.PURPUR_BLOCK.defaultBlockState()),
                    getX(), getY() + 1.5, getZ(), 30, 0.4, 0.9, 0.4, 0.1);
        }
        if (k >= 1) becomePeeled(sl);
    }

    /** Its last plate falls and it is a Peeled: an Enderman's frame unwinding toward the First, free to be led to a well. */
    @Nullable
    public io.github.rowena151.endoverhaul.peeled.Peeled becomePeeled(ServerLevel sl) {
        var peeled = convertTo(io.github.rowena151.endoverhaul.registry.ModPeeled.PEELED.get(), false);
        if (peeled != null) {
            peeled.setPersistenceRequired();
            sl.sendParticles(ModWeather.VOID_SPARK.get(), peeled.getX(), peeled.getY() + 1.5, peeled.getZ(), 60, 0.5, 1.2, 0.5, 0.05);
            sl.playSound(null, peeled.blockPosition(), ModSounds.CUSTODIAN_LOOSEN.get(), getSoundSource(), 1.4F, 0.7F);
        }
        return peeled;
    }

    // ---------------------------------------------------------------- damage
    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Shulkers do not fire on it; a stray bullet meant for you does nothing to it.
        if (source.getDirectEntity() instanceof ShulkerBullet || source.getEntity() instanceof Shulker) return false;
        if (!source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
            amount *= (float) CustodianRules.damageShare(isOpen(), EndOverhaulConfig.custodianShutDamage());
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive()) {
            if (!isSwinging()) playAction("hurt"); // a flinch would wipe the raised slab that warns you
            if (source.getEntity() instanceof Player p && getTarget() != null) count(p);
            // from where it can never follow them it stands still and mends: it can't be worn down through a window
            boolean beyond = source.getEntity() instanceof Player far && !inRoom(far.position(), EndOverhaulConfig.custodianLeashMargin()) && !inTower(far.position());
            if (!beyond && source.getEntity() instanceof Player p && !p.getAbilities().instabuild && !p.isSpectator() && getTarget() == null)
                provoke(p, !inRoom(p.position(), EndOverhaulConfig.custodianLeashMargin()));
            if (source.getEntity() != null && !beyond) lastBusy = level().getGameTime(); // last: struck in its sleep it wakes first
        }
        return hit;
    }

    /** Stone does not choke in stone: a wall or a low ceiling does it no harm. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || super.isInvulnerableTo(source);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        // Only a real death: a LivingDeathEvent listener may cancel it, and then the vault stays chained.
        if (dead && level() instanceof ServerLevel sl) CustodianRecord.get(sl.getServer()).slay(getUUID());
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ---------------------------------------------------------------- saving
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.put("Home", NbtUtils.writeBlockPos(home));
        if (domainKey != UNKNOWN) tag.putLong("Domain", domainKey);
        tag.putInt("Shed", shed());
        if (angeredBy != null) tag.putUUID("AngeredBy", angeredBy);
        if (room != null) tag.putIntArray("Room", new int[] {room.minX(), room.minY(), room.minZ(), room.maxX(), room.maxY(), room.maxZ()});
        var list = new net.minecraft.nbt.ListTag();
        for (UUID u : fighters) list.add(NbtUtils.createUUID(u));
        tag.put("Fighters", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
        int[] b = tag.getIntArray("Room");
        if (b.length == 6) room = new BoundingBox(b[0], b[1], b[2], b[3], b[4], b[5]);
        if (tag.contains("Domain")) domainKey = tag.getLong("Domain");
        entityData.set(SHED, Math.max(0, Math.min(PLATES.length, tag.getInt("Shed"))));
        angeredBy = tag.hasUUID("AngeredBy") ? tag.getUUID("AngeredBy") : null;
        fighters.clear();
        for (var u : tag.getList("Fighters", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) fighters.add(NbtUtils.loadUUID(u));
    }

    // ---------------------------------------------------------------- world gen
    /**
     * Stands a Custodian by a Domain City's top vault as the city is placed, and binds the vault to it. It stands on
     * open floor in front of the vault (else beside it, else on top of it), where it can stand upright if there is such a
     * place, always inside the chunk being placed.
     * World gen: the level is the generating region, never the live server level.
     */
    public static void placeAtVault(ServerLevelAccessor level, BlockPos vault, Direction facing, BoundingBox box) {
        Custodian c = io.github.rowena151.endoverhaul.registry.ModCustodian.CUSTODIAN.get().create(level.getLevel());
        if (c == null) return;
        BlockPos at = stand(level, vault, facing, box);
        if (at == null) at = vault.above();
        c.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, facing.toYRot(), 0);
        c.setYHeadRot(facing.toYRot());
        c.setYBodyRot(facing.toYRot());
        c.setHome(vault);
        level.addFreshEntity(c);
        if (level.getBlockEntity(vault) instanceof io.github.rowena151.endoverhaul.block.TopVaultBlockEntity v) v.bindCustodian(c.getUUID());
    }

    /** A place to stand by {@code vault}, before it if it can be: with its full height over it, else at least its height bowed. Null: none. */
    @Nullable
    private static BlockPos stand(net.minecraft.world.level.LevelReader level, BlockPos vault, Direction facing, @Nullable BoundingBox box) {
        Direction[] order = {facing, facing.getClockWise(), facing.getCounterClockWise(), facing.getOpposite()};
        for (float height : new float[] {io.github.rowena151.endoverhaul.registry.ModCustodian.CUSTODIAN.get().getHeight(), BOWED})
            for (int d : new int[] {2, 1, 3})
                for (Direction dir : order)
                    for (int down = 0; down <= 1; down++) { // the vault may stand on a step
                        BlockPos q = vault.relative(dir, d).below(down);
                        if ((box == null || box.isInside(q)) && standable(level, q, net.minecraft.util.Mth.ceil(height))) return q;
                    }
        return null;
    }

    private static boolean standable(net.minecraft.world.level.LevelReader level, BlockPos q, int height) {
        for (int y = 0; y < height; y++) if (!level.getBlockState(q.above(y)).isAir()) return false;
        return level.getBlockState(q.below()).isFaceSturdy(level, q.below(), Direction.UP);
    }

    // ---------------------------------------------------------------- goals
    /** While it wakes, winds up or stands open: it does not move. */
    private final class HoldGoal extends Goal {
        HoldGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return phase() != Phase.STILL;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }

    /** At its target: it walks at them (slowly while watched) and swings when they are at arm's length. */
    private final class KeepGoal extends Goal {
        private int repath;

        KeepGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive() && phase() == Phase.STILL;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            getLookControl().setLookAt(t, 20F, 20F);
            if (inReach(t)) {
                getNavigation().stop();
                swing(t);
            } else if (--repath <= 0) {
                repath = 10;
                getNavigation().moveTo(t, 1.0);
            }
        }
    }

    // ---------------------------------------------------------------- animation

    private static final java.util.Map<String, Integer> MOMENTS = java.util.Map.of("perk", 12, "look_up", 50, "greet", 24,
            "idle_tend", CustodianRound.TEND, "idle_window", CustodianRound.WINDOW, "idle_remember", CustodianRound.REMEMBER);
    private final io.github.rowena151.endoverhaul.alive.Manners manners = new io.github.rowena151.endoverhaul.alive.Manners(this, MOMENTS);

    @Override
    public io.github.rowena151.endoverhaul.alive.Manners manners() {
        return manners;
    }

    @Override
    public boolean calm() {
        return isAlive() && getTarget() == null && phase() == Phase.STILL && swingLeft < 0 && !isWatched();
    }

    /** Swims chest deep; the usual 0.4 blocks would stand one this tall on the water. Against a bank it rises to climb out. */
    @Override
    public double getFluidJumpThreshold() {
        return horizontalCollision ? super.getFluidJumpThreshold() : Math.max(super.getFluidJumpThreshold(), 0.5 * getBbHeight());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new io.github.rowena151.endoverhaul.anim.GaitController<>(this, "base", 4, state -> {
            RawAnimation pose = basePose(state.isMoving());
            state.setControllerSpeed(pose == WALK ? Anims.gait(this, WALK_SPEED, 0.4F, 2.4F) : 1F);
            return state.setAndContinue(pose);
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.manners(this, MODEL, false, (c, clip) -> c.phase() == Phase.STILL && !c.isWatched(), MOMENTS.keySet()));
        controllers.add(Anims.actions(this, MODEL, "arrive", "blink_out", "attack", "hurt"));
    }

    private RawAnimation basePose(boolean moving) {
        if (isDeadOrDying()) return DEATH;
        String tour = Anims.tourPose(this);
        if (tour != null) return Anims.loopOrHold(MODEL, tour);
        return switch (phase()) {
            case WAKE -> WAKE;
            case WINDUP -> WINDUP;
            case OPEN -> OPEN;
            default -> moving ? WALK : isWatched() ? WATCHED_IDLES.pick(this, EndOverhaulConfig.animIdleSlotTicks(), EndOverhaulConfig.animIdleMainShare(), watchedSince) : isAggressive() ? STANCE : IDLES.pick(this);
        };
    }

    private void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(Anims.ACTION, anim);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    /** Its death, in ticks: its plates drop off one by one from the first, it is down on its knees at the second, and it breaks apart at the end (custodian_anims.py). */
    private static final int DEATH_TICKS = 90, FIRST_PLATE = 8, PLATE_EVERY = 5, KNEEL = 36, KNELT = 50;
    /** How far its body has sunk once it kneels, blocks. */
    private static final double SUNK = 0.66;

    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel sl)) return;
        double low = SUNK * net.minecraft.util.Mth.clamp((deathTime - KNEEL) / (double) (KNELT - KNEEL), 0, 1);
        if (deathTime >= FIRST_PLATE && (deathTime - FIRST_PLATE) % PLATE_EVERY == 0 && shed() < PLATES.length) {
            int plate = shed();
            FallenPlate.drop(this, plate, low);
            entityData.set(SHED, plate + 1);
            playSound(ModSounds.CUSTODIAN_CRACK.get(), 1.0F, 0.75F + 0.04F * plate);
            Vec3 gap = position().add(FallenPlate.seat(this, plate, 1.2)).add(0, -low, 0);
            sl.sendParticles(ModWeather.VOID_SPARK.get(), gap.x, gap.y, gap.z, 10, 0.12, 0.15, 0.12, 0.08);
        }
        // what was under the plates runs out of every gap
        for (int i = 0; i < shed(); i++) {
            if (random.nextInt(4) != 0) continue;
            Vec3 gap = position().add(FallenPlate.seat(this, i, 1.3)).add(0, -low, 0);
            sl.sendParticles(VIOLET, gap.x, gap.y, gap.z, 1, 0.08, 0.12, 0.08, 0.0);
        }
        if (deathTime < DEATH_TICKS || isRemoved()) return;
        Vec3 heap = position().add(0, 0.5, 0);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.PURPUR_BLOCK.defaultBlockState()), heap.x, heap.y, heap.z, 60, 0.5, 0.3, 0.5, 0.12);
        sl.sendParticles(ModWeather.VOID_SPARK.get(), heap.x, heap.y, heap.z, 40, 0.4, 0.3, 0.4, 0.12);
        io.github.rowena151.endoverhaul.fx.Stir.burst(sl, position(), 0, 1.8, 0.6);
        remove(RemovalReason.KILLED);
    }

    /** Client: how bright the light out of its gaps stands as it dies, 0..1. */
    public float deathLight(float partial) {
        float t = deathTime + partial;
        return deathTime <= 0 ? 0 : net.minecraft.util.Mth.clamp(t / 20F, 0, 1) * net.minecraft.util.Mth.clamp((DEATH_TICKS - t) / 14F, 0, 1);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.CUSTODIAN_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.CUSTODIAN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.CUSTODIAN_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {} // its steps sound as its feet come down: sound/MotionSounds
}
