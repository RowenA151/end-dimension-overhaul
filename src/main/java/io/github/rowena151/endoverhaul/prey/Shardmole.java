package io.github.rowena151.endoverhaul.prey;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Shardmole (2026-12-17): a low dark digger of the Crystal Shelf with Shelf crystals grown through its back. When a
 * player who is not sneaking, or a First, comes close (or something hurts it) it digs itself into the ground, leaving
 * only its crystals showing like a little cluster, and takes far less damage there; with nothing near for a while it
 * climbs back out. The First catch it above ground. It may drop a Small Shelf Crystal Bud.
 */
public class Shardmole extends PathfinderMob implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, EndPrey {
    private static final EntityDataAccessor<Boolean> BURROWED = SynchedEntityData.defineId(Shardmole.class, EntityDataSerializers.BOOLEAN);
    /** Ticks dug in with nothing near (server). */
    private int calm;

    public Shardmole(EntityType<? extends Shardmole> type, Level level) {
        super(type, level);
        xpReward = 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.MOVEMENT_SPEED, 0.17).add(Attributes.ARMOR, 4.0)
                .add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(BURROWED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new HoldStillGoal(this, this::burrowed));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    // ---- digging in ----

    public boolean burrowed() {
        return entityData.get(BURROWED);
    }

    /** Whether it can dig into the ground under it: solid, breakable, not a fluid. */
    public boolean canDig() {
        BlockPos below = blockPosition().below();
        BlockState s = level().getBlockState(below);
        return onGround() && !s.isAir() && s.getFluidState().isEmpty() && s.getDestroySpeed(level(), below) >= 0 && s.isSolidRender(level(), below);
    }

    /** Digs in (true) or climbs out (false). Public for tests. */
    public void setBurrowed(boolean b) {
        if (b == burrowed()) return;
        entityData.set(BURROWED, b);
        calm = 0;
        getNavigation().stop();
        playSound(b ? ModSounds.SHARDMOLE_BURROW.get() : ModSounds.SHARDMOLE_EMERGE.get(), 0.8F, 0.9F + random.nextFloat() * 0.2F);
        dust(12);
    }

    private void dust(int n) {
        if (!(level() instanceof ServerLevel sl)) return;
        BlockState below = level().getBlockState(blockPosition().below());
        if (below.isAir()) return;
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, below), getX(), getY() + 0.1, getZ(), n, 0.35, 0.05, 0.35, 0.08);
    }

    /** A player who is not sneaking (and not in creative or spectator), or a First, within the burrow range. Public for tests. */
    public boolean threatened() {
        double r = EndOverhaulConfig.shardmoleBurrowRange();
        if (r <= 0) return false;
        return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r), e -> e.isAlive() && e.distanceToSqr(this) <= r * r
                && (e instanceof TheFirst || e instanceof Player p && !p.isDiscrete() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(p))).isEmpty();
    }

    /** Watches for threats here, not in the AI step, so it keeps watching (and climbs out) while dug in. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isAlive() || isNoAi() || (tickCount + getId()) % 5 != 0) return;
        boolean near = threatened();
        if (burrowed()) {
            calm = near ? 0 : calm + 5;
            if (calm >= EndOverhaulConfig.shardmoleEmergeTicks()) setBurrowed(false);
            else if (random.nextInt(8) == 0) dust(2);
        } else if (near && canDig()) setBurrowed(true);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        float a = burrowed() ? (float) (amount * EndOverhaulConfig.shardmoleBurrowedDamage()) : amount;
        boolean hit = super.hurt(source, a);
        if (hit && isAlive() && !level().isClientSide) {
            if (!burrowed() && canDig()) setBurrowed(true);
            calm = 0;
        }
        return hit;
    }

    /** Dug in, nothing pushes it about. */
    @Override
    public boolean isPushable() {
        return !burrowed() && super.isPushable();
    }

    @Override
    public boolean huntable() {
        return !burrowed();
    }

    // ---- spawning and keeping ----

    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType reason) {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isPersistenceRequired() && !hasCustomName() && !isLeashed() && distance > 128 * 128;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Burrowed", burrowed());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(BURROWED, tag.getBoolean("Burrowed"));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return burrowed() ? null : ModSounds.SHARDMOLE_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SHARDMOLE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SHARDMOLE_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "shardmole";
    private static final RawAnimation WALK = Anims.loop(MODEL, "walk");
    private static final RawAnimation RUN = Anims.loop(MODEL, "run");
    /** Digging in: dig_in once, then the burrowed loop (only the crystals above the ground, twitching now and then). */
    private static final RawAnimation DIG = RawAnimation.begin().thenPlay(Anims.name(MODEL, "dig_in")).thenLoop(Anims.name(MODEL, "burrowed"));
    private static final RawAnimation BURROWED_LOOP = Anims.loop(MODEL, "burrowed");
    private static final RawAnimation DIG_OUT = Anims.hold(MODEL, "dig_out");
    private static final RawAnimation DEATH = Anims.hold(MODEL, "death");
    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_sniff", "idle_scratch", "idle_shake", "idle_eat");
    /** The clips' own speeds at controller speed 1 (scripts/models/shardmole_anims.py prints them). */
    private static final double WALK_BPS = 0.53, RUN_BPS = 1.33;
    /** Ticks dig_out lasts (1.2 s). */
    private static final int DIG_OUT_TICKS = 24;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    /** Client side: the burrow state the animations last saw, whether it was already dug in when it came into view, until when it climbs out, whether it runs. */
    private boolean wasBurrowed, skipDig, running;
    private int emergeUntil;

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 5, state -> {
            String tour = Anims.tourPose(this);
            if (tour != null) return state.setAndContinue(Anims.loopOrHold(MODEL, tour));
            // Its feet plant: play the gait at the pace the body covers.
            double ground = Math.hypot(getX() - xo, getZ() - zo) * 20;
            RawAnimation a = basePose(ground);
            state.setControllerSpeed(a == WALK ? Anims.gaitFor(ground, WALK_BPS, 0.4F, 2.0F)
                    : a == RUN ? Anims.gaitFor(ground, RUN_BPS, 0.6F, 1.8F) : 1F);
            return state.setAndContinue(a != null ? a : IDLES.pick(this));
        }));
        controllers.add(Anims.moods(this, MODEL, false, Shardmole::burrowed));
        controllers.add(Anims.actions(this, MODEL, "hurt"));
    }

    /** The base clip now, or null for one of its idles (client side; speed in blocks/s). */
    private RawAnimation basePose(double speed) {
        if (burrowed()) {
            if (!wasBurrowed) {
                wasBurrowed = true;
                skipDig = tickCount < 5; // already dug in when it came into view
            }
            return skipDig || isDeadOrDying() ? BURROWED_LOOP : DIG; // killed dug in, it stays in the ground
        }
        if (isDeadOrDying()) return DEATH;
        if (wasBurrowed) {
            wasBurrowed = false;
            emergeUntil = tickCount + DIG_OUT_TICKS;
        }
        if (tickCount < emergeUntil) return DIG_OUT;
        if (speed <= 0.05) {
            running = false;
            return null;
        }
        running = speed > (running ? 0.9 : 1.1);
        return running ? RUN : WALK;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        if (getHealth() < before && getHealth() > 0.0F) triggerAnim(Anims.ACTION, "hurt");
    }

    /** Its death animation (1.3 s, after a 5-tick blend) plays out before it goes. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= 31 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(ModSounds.SHARDMOLE_STEP.get(), 0.5F, 1.0F);
    }
}
