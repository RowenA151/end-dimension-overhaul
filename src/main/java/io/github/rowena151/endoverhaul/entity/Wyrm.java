package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Breath;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The Wyrm (bestiary sphere 3): a lesser, wingless draconic that drifts at mid-height through the breath of an active
 * domain. Passive: a player who comes very close gets a harmless burst of breath that pushes them off, and the Wyrm
 * moves away. Now and then, while nourished, it sheds a scale that drifts to the ground as Phantom Membrane: the
 * renewable source the Potion of Ascent needs, and the reason to keep Wyrms alive (a kill gives membrane once). Its
 * shadows bleeding into the world are the End's phantoms ({@link WyrmShadows}). In a dead domain its fate (config) is
 * to fall from the sky. Ethereal: a wild one is not saved; a named or leashed one is.
 */
public class Wyrm extends PathfinderMob implements FlyingAnimal, software.bernie.geckolib.animatable.GeoEntity {
    private static final String MODEL = "wyrm";
    private static final software.bernie.geckolib.animation.RawAnimation HOVER = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "hover"),
            DRIFT = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "drift"),
            SWIM = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "swim"),
            FALL = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "fall"),
            DEATH = io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, "death");
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "base", 8, state -> state.setAndContinue(basePose())));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.actions(this, MODEL, "burst", "shed", "hurt"));
    }

    /** Dead, falling from a cleared sky, swimming through the air at speed, drifting slowly, or hovering still. */
    private software.bernie.geckolib.animation.RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        if (isFalling()) return FALL;
        double speed = Math.sqrt((getX() - xo) * (getX() - xo) + (getZ() - zo) * (getZ() - zo)); // steadier than the client's motion
        return speed > 0.12 ? SWIM : speed > 0.02 ? DRIFT : HOVER;
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    private void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, anim);
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive()) playAction("hurt");
        return hit;
    }
    private static final EntityDataAccessor<Boolean> DATA_FALLING = SynchedEntityData.defineId(Wyrm.class, EntityDataSerializers.BOOLEAN);

    private int shedTicks = -1, burstCooldown, fallTicks;
    /** A hatchling ({@link WyrmEggBlock}): small, it coils round {@link #home} until it grows up. */
    private boolean hatchling;
    private int growTicks;
    @Nullable
    private BlockPos home;
    /** Where and until when its last nest search found no large tree ({@link WyrmNests#tryLay}); not saved. */
    @Nullable
    BlockPos noTreeFrom;
    long noTreeUntil;

    public Wyrm(EntityType<? extends Wyrm> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 6, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.MOVEMENT_SPEED, 0.15)
                .add(Attributes.FLYING_SPEED, 0.15).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new CoilGoal());
        goalSelector.addGoal(3, new DriftGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F) {
            @Override
            public boolean canUse() {
                return !isFalling() && super.canUse();
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_FALLING, false);
    }

    @Override
    public boolean isFlying() {
        return !isFalling();
    }

    public boolean isFalling() {
        return entityData.get(DATA_FALLING);
    }

    /** Gravity takes a falling Wyrm (FlyingMoveControl would otherwise switch it back off). */
    @Override
    public boolean isNoGravity() {
        return !isFalling() && super.isNoGravity();
    }

    // ---- hatchlings ----

    public boolean isHatchling() {
        return hatchling;
    }

    /** A hatchling with its tree at {@code home}, grown up in {@code wyrmEggs.hatchlingGrowTicks}; false grows it up at once. */
    public void setHatchling(boolean h, @Nullable BlockPos home) {
        hatchling = h;
        growTicks = h ? EndOverhaulConfig.wyrmHatchlingGrowTicks() : 0;
        this.home = h ? home : null;
        var scale = getAttribute(Attributes.SCALE);
        if (scale != null) scale.setBaseValue(h ? EndOverhaulConfig.wyrmHatchlingScale() : 1.0);
        refreshDimensions(); // at once, not on its next tick
    }

    @Nullable
    public BlockPos home() {
        return home;
    }

    public int growTicks() {
        return growTicks;
    }

    /** Sets the ticks until a hatchling grows up (tests). */
    public void setGrowTicks(int ticks) {
        growTicks = ticks;
    }

    // ---- shedding ----

    private int nextShed() {
        int lo = EndOverhaulConfig.wyrmShedMin(), hi = Math.max(lo, EndOverhaulConfig.wyrmShedMax());
        return lo + random.nextInt(hi - lo + 1);
    }

    /** Sheds one Wyrm Scale (which crafts into Phantom Membrane), let go a little below the body to drift down. Public for tests. */
    public void shed(ServerLevel level) {
        var item = new net.minecraft.world.entity.item.ItemEntity(level, getX(), getY() - 0.3, getZ(), new ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.WYRM_SCALE.get()));
        item.setDeltaMovement((random.nextDouble() - 0.5) * 0.1, -0.02, (random.nextDouble() - 0.5) * 0.1);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
        level.playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_SHED.get(), SoundSource.NEUTRAL, 0.6F, 1.0F);
        playAction("shed");
    }

    public int shedTicks() {
        return shedTicks;
    }

    /** Sets the ticks to the next shed scale (tests). */
    public void setShedTicks(int ticks) {
        shedTicks = ticks;
    }

    // ---- the defensive burst ----

    /** The player close enough to set off a burst, or null. */
    @Nullable
    private Player crowding(ServerLevel level) {
        double r = EndOverhaulConfig.wyrmBurstRange();
        Player p = level.getNearestPlayer(getX(), getY(), getZ(), r + getBbWidth() / 2, e -> e instanceof Player pl && !pl.isSpectator() && !pl.getAbilities().instabuild);
        return p;
    }

    /** A harmless burst of breath that pushes {@code from} away, then the Wyrm moves off. Public for tests. */
    public void burst(ServerLevel level, Player from) {
        burstCooldown = EndOverhaulConfig.wyrmBurstCooldown();
        playAction("burst");
        level.sendParticles(ParticleTypes.DRAGON_BREATH, getX(), getY() + getBbHeight() / 2, getZ(), 60, 0.8, 0.6, 0.8, 0.04);
        level.playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_SPIT.get(), SoundSource.NEUTRAL, 0.6F, 1.0F);
        Vec3 away = from.position().subtract(position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
        away = away.normalize();
        double push = EndOverhaulConfig.wyrmBurstPush();
        // Pushed only when standing, not sneaking, with ground where the push lands: someone bridging, pillaring, gliding or
        // at an island's edge is never shoved off it (and a mid-air push would replace their own momentum).
        int lx = Mth.floor(from.getX() + away.x * 3), lz = Mth.floor(from.getZ() + away.z * 3);
        boolean footing = from.onGround() && !from.isShiftKeyDown() && level.hasChunk(lx >> 4, lz >> 4)
                && level.getHeight(Heightmap.Types.MOTION_BLOCKING, lx, lz) >= from.getY() - 2;
        if (footing) {
            from.push(away.x * push, 0.35, away.z * push);
            from.hurtMarked = true; // send the push to the client: no damage
        }
        // Reposition: away from the player and up, but never out over the void or the tear ocean (then only up).
        double d = 12 + random.nextInt(6);
        double tx = getX() - away.x * d, tz = getZ() - away.z * d;
        boolean land = level.hasChunk(Mth.floor(tx) >> 4, Mth.floor(tz) >> 4)
                && (level.dimension() != Level.END || level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(tx), Mth.floor(tz)) > Math.max(level.getMinBuildHeight(), 0) + 1);
        if (!land) {
            tx = getX();
            tz = getZ();
        }
        getNavigation().moveTo(tx, getY() + 3 + random.nextInt(4), tz, 1.6);
    }

    public int burstCooldown() {
        return burstCooldown;
    }

    // ---- falling (its fate in a dead domain) ----

    /** Its fate outside a living domain: the breath that held it up is gone, and it drops from the sky. */
    public void fall() {
        if (isFalling()) return;
        entityData.set(DATA_FALLING, true);
        setNoAi(false); // a NoAI mob doesn't move at all; a falling Wyrm has no will left anyway
        getNavigation().stop();
        fallTicks = 0;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // Growing up runs on its own clock (a NoAI hatchling grows too): then it leaves its tree and joins the adults.
        if (hatchling && !level().isClientSide && --growTicks <= 0) setHatchling(false, null);
        // The fall runs whatever the AI (a NoAI Wyrm falls too): on the ground, or after ten seconds of void, it dies
        // where it lands and its last scales scatter.
        if (isFalling() && isAlive() && level() instanceof ServerLevel sl && (onGround() || isInLiquid() || ++fallTicks > 200)) {
            if (onGround() || isInLiquid()) for (int i = 0, n = 1 + random.nextInt(2); i < n; i++) shed(sl);
            kill();
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        if (isFalling()) {
            getNavigation().stop();
            return;
        }
        if (burstCooldown > 0) burstCooldown--;
        else if (tickCount % 5 == 0) {
            Player p = crowding(sl);
            if (p != null) burst(sl, p);
        }
        if (hatchling) return; // too young to shed or nest
        if ((tickCount + getId()) % EndOverhaulConfig.wyrmEggCheckTicks() == 0) WyrmNests.tryLay(sl, this, false);
        if (shedTicks < 0) shedTicks = nextShed();
        // Checked once a second: the timer only runs while it is nourished.
        if ((tickCount % 20 == 0 || shedTicks <= 20) && BreathGrazer.nourishing(sl, position())) {
            shedTicks -= shedTicks <= 20 ? 1 : 20;
            if (shedTicks <= 0) {
                shed(sl);
                shedTicks = nextShed();
            }
        }
    }

    /**
     * Drifts at mid-height over land, toward breath when there is some near: inside an active domain or a Heart's zone
     * when it is in one, never out over the void or the tear ocean.
     */
    private class DriftGoal extends Goal {
        private Vec3 target;

        DriftGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isFalling() || hatchling || !getNavigation().isDone() || random.nextInt(40) != 0) return false;
            target = pick();
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !isFalling() && !getNavigation().isDone();
        }

        @Override
        public void start() {
            getNavigation().moveTo(target.x, target.y, target.z, 1.0);
        }

        @Nullable
        private Vec3 pick() {
            if (!(level() instanceof ServerLevel sl)) return null;
            boolean nourished = BreathGrazer.nourishing(sl, position());
            // Breath first: a cloud within reach pulls it, and it hangs a few blocks over it.
            if (nourished && random.nextInt(3) == 0) {
                AreaEffectCloud c = Breath.nearby(sl, blockPosition(), EndOverhaulConfig.wyrmSeekRange()).stream()
                        .min(java.util.Comparator.comparingDouble(Wyrm.this::distanceToSqr)).orElse(null);
                if (c != null) return new Vec3(c.getX() + random.nextInt(7) - 3, c.getY() + 3 + random.nextInt(4), c.getZ() + random.nextInt(7) - 3);
            }
            for (int i = 0; i < 8; i++) {
                double a = random.nextDouble() * Math.PI * 2, d = 6 + random.nextDouble() * 14;
                int x = Mth.floor(getX() + Math.cos(a) * d), z = Mth.floor(getZ() + Math.sin(a) * d);
                if (!sl.hasChunk(x >> 4, z >> 4)) continue;
                int ground = sl.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                if (ground <= Math.max(sl.getMinBuildHeight(), 0) + 1 && sl.dimension() == Level.END) continue;
                if (nourished && !BreathGrazer.nourishing(sl, new Vec3(x, getY(), z))) continue;
                int lo = EndOverhaulConfig.wyrmHeightMin(), hi = Math.max(lo, EndOverhaulConfig.wyrmHeightMax());
                return new Vec3(x + 0.5, ground + lo + random.nextInt(hi - lo + 1), z + 0.5);
            }
            return null;
        }
    }

    /** A hatchling coils round the crown of its tree, never more than {@code hatchlingLeash} from it. */
    private class CoilGoal extends Goal {
        private Vec3 target;

        CoilGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!hatchling || home == null || isFalling()) return false;
            boolean strayed = distanceToSqr(Vec3.atCenterOf(home)) > (double) leash() * leash();
            if (!strayed && (!getNavigation().isDone() || random.nextInt(20) != 0)) return false;
            double a = random.nextDouble() * Math.PI * 2, d = 1.5 + random.nextDouble() * Math.max(0.5, leash() - 2.5);
            target = new Vec3(home.getX() + 0.5 + Math.cos(a) * d, home.getY() + random.nextInt(5), home.getZ() + 0.5 + Math.sin(a) * d);
            return true;
        }

        private int leash() {
            return EndOverhaulConfig.wyrmHatchlingLeash();
        }

        @Override
        public boolean canContinueToUse() {
            return hatchling && !isFalling() && !getNavigation().isDone();
        }

        @Override
        public void start() {
            getNavigation().moveTo(target.x, target.y, target.z, 0.8);
        }
    }

    // ---- ethereal ----

    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && (isPersistenceRequired() || requiresCustomPersistence() || hasCustomName() || isLeashed());
    }

    /** A hatchling stays with its tree (the sign of an old, healthy domain) until it grows up and goes ethereal. */
    @Override
    public boolean requiresCustomPersistence() {
        return hatchling || super.requiresCustomPersistence();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !hasCustomName() && !isLeashed();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ShedTicks", shedTicks);
        tag.putBoolean("Falling", isFalling());
        if (hatchling) {
            tag.putInt("GrowTicks", growTicks);
            if (home != null) tag.putLong("Home", home.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("ShedTicks")) shedTicks = tag.getInt("ShedTicks");
        if (tag.getBoolean("Falling")) entityData.set(DATA_FALLING, true);
        hatchling = tag.contains("GrowTicks");
        growTicks = hatchling ? Math.max(1, tag.getInt("GrowTicks")) : 0;
        home = hatchling && tag.contains("Home") ? BlockPos.of(tag.getLong("Home")) : null;
    }

    // ---- body ----

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos) {}

    @Override
    protected SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return 1.8F + (random.nextFloat() - 0.5F) * 0.2F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.3F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    /** Ticks it lies dying: long enough for its death animation (2.4 s), not vanilla's one second. */
    private static final int DEATH_TICKS = 48;

    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }
}
