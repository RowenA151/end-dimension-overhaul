package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Shellward (2026-12-17): a small guard of the Keeper's hall. The builders housed a Shellless Shulker in a box of
 * the Keeper's banded End Stone, bound it shut with chain and set it on four stubby stone feet. It stands shut at its
 * post until a player comes within {@code wakeRange}, hurts it, or the Keeper wakes; with no one to fight for a while
 * it walks home and shuts again.
 * <ul>
 * <li>Shut, it takes only {@code shutDamageTaken} of any damage.
 * <li>To attack at range it opens its lid and its Eye charges a small Glare ({@code glareWindup} ticks, a line of light
 *     growing toward the target) that only lands if the target is still in sight when it fires: the hall's pillars are
 *     the answer, as with the Keeper's own Glare. It stays open {@code openAfterGlare} ticks after; open, it takes full
 *     damage.
 * <li>Up close it shoves with its shell (a heavy knockback).
 * </ul>
 * When it breaks, the Shellless inside crawls out at {@code releaseChance}; the Keeper's death breaks every Shellward of
 * its hall ({@link KeeperCompanions}).
 */
public class Shellward extends Monster implements software.bernie.geckolib.animatable.GeoEntity, KeeperAlly {
    private static final EntityDataAccessor<Boolean> DATA_OPEN = SynchedEntityData.defineId(Shellward.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_AWAKE = SynchedEntityData.defineId(Shellward.class, EntityDataSerializers.BOOLEAN);
    private int glareCooldown = 20, glareWindup = -1, openFor, idle;
    @Nullable
    private LivingEntity aim;

    public Shellward(EntityType<? extends Shellward> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, EndOverhaulConfig.shellwardHealth())
                .add(Attributes.ARMOR, EndOverhaulConfig.shellwardArmor())
                .add(Attributes.ATTACK_DAMAGE, EndOverhaulConfig.shellwardBash())
                .add(Attributes.ATTACK_KNOCKBACK, 1.2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.MOVEMENT_SPEED, EndOverhaulConfig.shellwardSpeed())
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_OPEN, false);
        b.define(DATA_AWAKE, false);
    }

    /** Lid up: its Eye is out and it takes full damage (synced, for the model). */
    public boolean isOpen() {
        return entityData.get(DATA_OPEN);
    }

    public boolean isAwake() {
        return entityData.get(DATA_AWAKE);
    }

    public boolean isCharging() {
        return glareWindup >= 0;
    }

    /** Stand guard here: it keeps within {@code leash} of the post. */
    public void setPost(BlockPos post) {
        restrictTo(post, EndOverhaulConfig.shellwardLeash());
    }

    /** Wake it (the Keeper waking, a player close by or a blow); {@code target} is who to turn on, if anyone. */
    public void wake(@Nullable LivingEntity target) {
        if (target != null && KeeperAlly.allied(this, target)) target = null;
        if (!isAwake()) {
            entityData.set(DATA_AWAKE, true);
            playSound(ModSounds.SHELLWARD_OPEN.get(), 1.0F, 0.8F);
        }
        idle = 0;
        if (target != null && validTarget(target) && (getTarget() == null || !getTarget().isAlive())) setTarget(target);
    }

    /** Test hook: lift the lid for {@code ticks}. */
    public void holdOpen(int ticks) {
        openFor = ticks;
        entityData.set(DATA_OPEN, ticks > 0);
    }

    /** Test hook: ticks before it may Glare again. */
    public void setGlareCooldown(int ticks) {
        glareCooldown = ticks;
    }

    private static boolean validTarget(LivingEntity e) {
        return !(e instanceof KeeperAlly) && (!(e instanceof Player p) || (!p.isCreative() && !p.isSpectator()));
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return KeeperAlly.allied(this, other) || super.isAlliedTo(other);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new GlareGoal());
        goalSelector.addGoal(2, new AwakeGoal(new MeleeAttackGoal(this, 1.1, true)));
        goalSelector.addGoal(3, new AwakeGoal(new MoveTowardsRestrictionGoal(this, 0.9)));
        goalSelector.addGoal(4, new AwakeGoal(new GoHomeGoal()));
        goalSelector.addGoal(7, new AwakeGoal(new LookAtPlayerGoal(this, Player.class, 10.0F)));
        // Target goals keep running through a Glare (stopping one drops the target): they only need it awake.
        targetSelector.addGoal(1, new AwakeGoal(new HurtByTargetGoal(this), true));
        targetSelector.addGoal(2, new AwakeGoal(new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> validTarget(p)), true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (glareCooldown > 0) glareCooldown--;
        if (openFor > 0) openFor--;
        boolean open = glareWindup >= 0 || openFor > 0;
        if (open != isOpen()) {
            entityData.set(DATA_OPEN, open);
            playSound(open ? ModSounds.SHELLWARD_OPEN.get() : ModSounds.SHELLWARD_CLOSE.get(), 1.0F, 1.0F);
        }
        if (!isAwake()) {
            Player p = level().getNearestPlayer(this, EndOverhaulConfig.shellwardWakeRange());
            if (p != null && validTarget(p)) wake(p);
            return;
        }
        LivingEntity t = getTarget();
        if (t != null && t.isAlive()) {
            idle = 0;
        } else if (++idle > EndOverhaulConfig.shellwardRestTicks() && atPost() && !open) {
            entityData.set(DATA_AWAKE, false); // home and no one about: it shuts and stands guard again
            playSound(ModSounds.SHELLWARD_CLOSE.get(), 1.0F, 0.8F);
            idle = 0;
        }
    }

    /** Shut and asleep it doesn't stir. */
    @Override
    public void travel(Vec3 input) {
        super.travel(!level().isClientSide && !isAwake() ? Vec3.ZERO : input);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) return super.hurt(source, amount);
        if (source.getEntity() instanceof LivingEntity attacker && attacker != this && !KeeperAlly.allied(this, attacker)) wake(attacker);
        float dealt = amount;
        boolean shut = !isOpen() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (shut) dealt *= (float) EndOverhaulConfig.shellwardShutDamage();
        boolean hit = super.hurt(source, dealt);
        if (hit && isAlive()) playAction("hurt");
        return hit;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            playAction("bash");
            playSound(ModSounds.SHELLWARD_BASH.get(), 1.0F, 1.0F);
        }
        return hit;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel sl && random.nextDouble() < EndOverhaulConfig.shellwardRelease()) release(sl);
    }

    /** The Shellless inside crawls out of the broken box, still in the fight. */
    private void release(ServerLevel sl) {
        ShelllessShulker s = io.github.rowena151.endoverhaul.registry.ModShellless.SHELLLESS.get().create(sl);
        if (s == null) return;
        s.moveTo(getX(), getY() + 0.3, getZ(), getYRot(), 0);
        s.finalizeSpawn(sl, sl.getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null);
        if (isPersistenceRequired()) s.setPersistenceRequired();
        LivingEntity t = getTarget() != null ? getTarget() : getLastHurtByMob();
        if (t != null && t.isAlive() && validTarget(t)) s.setTarget(t);
        sl.addFreshEntity(s);
        sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.5, getZ(), 8, 0.3, 0.3, 0.3, 0.02);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return isAwake();
    }

    /** An awake guard's goal: nothing runs while it stands shut at its post. */
    private class AwakeGoal extends Goal {
        private final Goal inner;
        /** Runs through a Glare too (target goals); movement goals wait while it charges. */
        private final boolean duringGlare;

        AwakeGoal(Goal inner, boolean duringGlare) {
            this.inner = inner;
            this.duringGlare = duringGlare;
            setFlags(inner.getFlags());
        }

        AwakeGoal(Goal inner) {
            this(inner, false);
        }

        private boolean free() {
            return isAwake() && (duringGlare || glareWindup < 0);
        }

        @Override
        public boolean canUse() {
            return free() && inner.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return free() && inner.canContinueToUse();
        }

        @Override
        public void start() {
            inner.start();
        }

        @Override
        public void stop() {
            inner.stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return inner.requiresUpdateEveryTick();
        }

        @Override
        public void tick() {
            inner.tick();
        }
    }

    /** The small Glare: open, charge a line of light toward the target, and burn it if it is still in sight. */
    private class GlareGoal extends Goal {
        GlareGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            if (!isAwake() || t == null || !t.isAlive() || glareCooldown > 0 || !validTarget(t)) return false;
            double d = distanceTo(t);
            return d > EndOverhaulConfig.shellwardGlareMin() && d <= EndOverhaulConfig.shellwardGlareRange() && hasLineOfSight(t);
        }

        @Override
        public boolean canContinueToUse() {
            return glareWindup >= 0 && aim != null && aim.isAlive() && isAwake();
        }

        @Override
        public void start() {
            aim = getTarget();
            glareWindup = EndOverhaulConfig.shellwardGlareWindup();
            getNavigation().stop();
            playAction("charge");
            playSound(ModSounds.SHELLWARD_GLARE.get(), 1.0F, 1.0F);
        }

        @Override
        public void stop() {
            glareWindup = -1;
            aim = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            getNavigation().stop();
            getLookControl().setLookAt(aim, 30.0F, 30.0F);
            int total = Math.max(1, EndOverhaulConfig.shellwardGlareWindup());
            if (level() instanceof ServerLevel sl && glareWindup % 2 == 0) {
                Vec3 from = eyeAt(), to = aim.position().add(0, aim.getBbHeight() / 2, 0);
                double reach = 1.0 - Math.max(0, glareWindup) / (double) total;
                for (int i = 0; i <= 8; i++) {
                    Vec3 p = from.lerp(to, reach * i / 8.0);
                    sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                }
            }
            if (--glareWindup >= 0) return;
            if (hasLineOfSight(aim) && distanceTo(aim) <= EndOverhaulConfig.shellwardGlareRange()) {
                aim.hurt(damageSources().indirectMagic(Shellward.this, Shellward.this), (float) EndOverhaulConfig.shellwardGlareDamage());
                level().playSound(null, aim.blockPosition(), net.minecraft.sounds.SoundEvents.GUARDIAN_ATTACK, SoundSource.HOSTILE, 1.0F, 1.2F);
            } else {
                level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.8F, 1.2F);
            }
            glareCooldown = EndOverhaulConfig.shellwardGlareCooldown();
            openFor = EndOverhaulConfig.shellwardOpenAfter();
        }
    }

    /** Back at its post (within a block and a half of it), or it has none. */
    private boolean atPost() {
        return !hasRestriction() || getRestrictCenter().distToCenterSqr(getX(), getY(), getZ()) <= 2.25;
    }

    /** With no one to fight it walks back to its very post (MoveTowardsRestriction only brings it inside its leash). */
    private class GoHomeGoal extends Goal {
        GoHomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && hasRestriction() && !atPost();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && !getNavigation().isDone();
        }

        @Override
        public void start() {
            BlockPos p = getRestrictCenter();
            getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0.9);
        }
    }

    /** Where the Eye looks out from with the lid up. */
    private Vec3 eyeAt() {
        return position().add(0, getBbHeight() * 0.95, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Awake", isAwake());
        if (hasRestriction()) tag.putLong("Post", getRestrictCenter().asLong()); // vanilla saves no restriction
        tag.putInt("GlareCooldown", glareCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_AWAKE, tag.getBoolean("Awake"));
        if (tag.contains("Post")) setPost(BlockPos.of(tag.getLong("Post")));
        glareCooldown = tag.getInt("GlareCooldown");
    }

    // ---- sounds ----

    @Override
    protected SoundEvent getAmbientSound() {
        return isAwake() ? ModSounds.SHELLWARD_AMBIENT.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isOpen() ? ModSounds.SHELLWARD_HURT.get() : ModSounds.SHELLWARD_HURT_SHUT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SHELLWARD_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(ModSounds.SHELLWARD_STEP.get(), 0.4F, 1.0F);
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "shellward";
    /** Blocks a second its trot covers at controller speed 1: 4-px legs swinging 30 degrees either way (a quarter block a step), two steps in its 0.5 s cycle. */
    private static final double WALK_BPS = 1.0;
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache = software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 4, state -> {
            state.setControllerSpeed(1);
            if (isDeadOrDying()) return state.setAndContinue(Anims.hold(MODEL, "death"));
            String tour = Anims.tourPose(this);
            if (tour != null) return state.setAndContinue(Anims.loopOrHold(MODEL, tour));
            if (isOpen()) return state.setAndContinue(Anims.hold(MODEL, "open"));
            if (state.isMoving()) {
                state.setControllerSpeed(Anims.gait(this, WALK_BPS, 0.5F, 2.0F));
                return state.setAndContinue(Anims.loop(MODEL, "walk"));
            }
            return state.setAndContinue(Anims.loop(MODEL, "idle"));
        }));
        controllers.add(Anims.actions(this, MODEL, "charge", "bash", "hurt"));
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    private void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(Anims.ACTION, anim);
    }

    /** Its death (the lid sliding off, the box settling) plays out before it goes. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= 30 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }
}
