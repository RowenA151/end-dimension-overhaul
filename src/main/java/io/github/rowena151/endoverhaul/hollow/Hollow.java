package io.github.rowena151.endoverhaul.hollow;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Hollow (bestiary sphere 1): a First that lost its well and is coming apart. It drifts one way through the Wastes
 * and takes no notice of anything. Left alone it fades, and a player who sees it go is left an Echo Shard. A Bottled Void
 * Mote set free nearby steadies it for a while: it slows, its form tightens, and it drifts after whoever freed the mote.
 * Brought to a Void Well in that window, it is a First again. Killing one gives nothing.
 */
public class Hollow extends PathfinderMob implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, io.github.rowena151.endoverhaul.alive.Manners.Mannered {
    private static final String MODEL = "hollow";
    /**
     * Drifting whole (scripts/models/hollow_anims.py): the drift, an arm reaching out, a look back the way it came,
     * curled up like a seed, a try at the stretch-phase it can't finish, a slow turn about in the air.
     */
    private static final io.github.rowena151.endoverhaul.anim.Anims.Idles DRIFTS =
            io.github.rowena151.endoverhaul.anim.Anims.idles(MODEL, "drift", "drift_reach", "drift_look", "drift_curl", "drift_remember", "drift_turn", "drift_sleep", "drift_hold");
    private static final software.bernie.geckolib.animation.RawAnimation LOOSE = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "drift_loose"),
            STEADY_POSE = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "steady"),
            DEATH = io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, "death");
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

    private static final java.util.Map<String, Integer> MOMENTS = java.util.Map.of("perk", 12, "look_up", 50, "greet", 24);
    private final io.github.rowena151.endoverhaul.alive.Manners manners = new io.github.rowena151.endoverhaul.alive.Manners(this, MOMENTS);

    @Override
    public io.github.rowena151.endoverhaul.alive.Manners manners() {
        return manners;
    }

    @Override
    public boolean calm() {
        return isAlive() && !steady() && fade() <= 0.5F;
    }

    @Override
    public boolean floats() {
        return true;
    }

    /** It still knows those it was one of. */
    @Override
    public boolean kin(net.minecraft.world.entity.Mob other) {
        return other instanceof Hollow || other instanceof TheFirst;
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "base", 10, state -> state.setAndContinue(basePose())));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.manners(this, MODEL, true, (h, clip) -> h.calm(), MOMENTS.keySet()));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.actions(this, MODEL, "hurt", "restore", "fade_away"));
    }

    /** Dead, steadied by a mote, coming loose (more than half faded), or drifting. */
    private software.bernie.geckolib.animation.RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        if (steady()) return STEADY_POSE;
        return fade() > 0.5F ? LOOSE : DRIFTS.pick(this);
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !level().isClientSide) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "hurt");
        return hit;
    }
    private static final EntityDataAccessor<Float> FADE = SynchedEntityData.defineId(Hollow.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> STEADY = SynchedEntityData.defineId(Hollow.class, EntityDataSerializers.BOOLEAN);

    private float heading;
    private long steadyUntil = -1;
    @Nullable
    private UUID leader;

    public Hollow(EntityType<? extends Hollow> type, Level level) {
        super(type, level);
        setNoGravity(true);
        xpReward = 0;
        heading = random.nextFloat() * 360F;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.1).add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(FADE, 0F);
        b.define(STEADY, false);
    }

    /** fade_away's length (3.2 s). */
    private static final int FADE_AWAY_TICKS = 64;

    private void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, anim);
    }

    /** 0 whole, 1 gone. */
    public float fade() {
        return entityData.get(FADE);
    }

    public void setFade(float f) {
        entityData.set(FADE, Mth.clamp(f, 0F, 1F));
    }

    public boolean steady() {
        return entityData.get(STEADY);
    }

    public float heading() {
        return heading;
    }

    /** Whom it has stopped for a moment to look at (alive/antic), and until what tick. */
    @Nullable private Player minds;
    private int mindsUntil;

    /** It hangs where it is and turns to {@code p} for {@code ticks}; then it drifts on the way it was going. It fades all the same. */
    public void mind(Player p, int ticks) {
        minds = p;
        mindsUntil = tickCount + ticks;
    }

    /** Where it does something for itself (alive/antic), what it looks at there, and how many ticks it has been at it. */
    private Vec3 workAt = Vec3.ZERO, workFrom = Vec3.ZERO;
    private int workUntil = -1, worked;

    /** It drifts to {@code from} and turns to {@code at}, for as long as this is asked every tick. Returns the ticks it has been there, 0 on the way. */
    public int work(Vec3 at, Vec3 from, boolean begin) {
        if (tickCount > workUntil) worked = 0;
        workAt = at;
        workFrom = from;
        workUntil = tickCount + 2;
        if (worked > 0 || begin || from.distanceToSqr(position()) < 0.04) worked++;
        return worked;
    }

    /** A mote was set free near it: steadied for a while, and it follows {@code by}. */
    public void steady(Player by, long now) {
        steadyUntil = now + EndOverhaulConfig.hollowWindow();
        leader = by.getUUID();
        if (!steady()) playAction("restore"); // its form draws itself back together
        entityData.set(STEADY, true);
        if (level() instanceof ServerLevel sl)
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2, getZ(), 12, 0.3, 0.8, 0.3, 0.01);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            // Coming apart: flakes drift off it, more the further gone it is.
            if (random.nextFloat() < 0.2F + fade() * 0.6F)
                level().addParticle(ParticleTypes.ASH, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.02, 0);
            return;
        }
        // Dying (the death animation still ticks) or held still by NoAI: neither fades, drifts nor restores.
        if (!isAlive() || isNoAi()) return;
        ServerLevel level = (ServerLevel) level();
        manners.tick(level);
        long now = level.getGameTime();
        boolean steadyNow = now < steadyUntil;
        if (steady() != steadyNow) entityData.set(STEADY, steadyNow);
        if (steadyNow) {
            setFade(fade() - 1F / Math.max(1, EndOverhaulConfig.hollowFadeTicks()) * 2);
            Player lead = leader == null ? null : level.getPlayerByUUID(leader);
            Vec3 move = Vec3.ZERO;
            if (lead != null && lead.level() == level && distanceToSqr(lead) > 9 && distanceToSqr(lead) < 64 * 64)
                move = lead.position().add(0, 0.5, 0).subtract(position()).normalize().scale(EndOverhaulConfig.hollowFollowSpeed());
            drift(move);
            if (tickCount % 10 == 0) BottledVoidMoteItem.nearestWell(level, blockPosition(), EndOverhaulConfig.hollowRestoreRange()).ifPresent(w -> restore(level, w));
            return;
        }
        float before = fade();
        setFade(fade() + 1F / Math.max(1, EndOverhaulConfig.hollowFadeTicks()));
        // Its last few seconds: it comes apart (the clip runs out as it goes).
        float last = FADE_AWAY_TICKS / (float) Math.max(1, EndOverhaulConfig.hollowFadeTicks());
        if (before < 1F - last && fade() >= 1F - last) playAction("fade_away");
        if (fade() >= 1F) {
            fadeAway(level);
            return;
        }
        if (minds != null && tickCount < mindsUntil && minds.isAlive() && minds.level() == level) {
            setDeltaMovement(getDeltaMovement().scale(0.8));
            turn((float) (Mth.atan2(minds.getZ() - getZ(), minds.getX() - getX()) * Mth.RAD_TO_DEG) - 90F, 10);
            return;
        }
        minds = null;
        if (tickCount <= workUntil) {
            Vec3 way = workFrom.subtract(position());
            double far = way.length();
            Vec3 go = far < 0.02 ? Vec3.ZERO : way.scale(Math.min(0.09, far * 0.15) / far);
            setDeltaMovement(getDeltaMovement().lerp(go, 0.25));
            turn((float) (Mth.atan2(workAt.z - getZ(), workAt.x - getX()) * Mth.RAD_TO_DEG) - 90F, 7);
            return;
        }
        double s = EndOverhaulConfig.hollowDriftSpeed();
        Vec3 dir = new Vec3(-Mth.sin(heading * Mth.DEG_TO_RAD), Mth.sin(tickCount * 0.03F) * 0.1, Mth.cos(heading * Mth.DEG_TO_RAD));
        drift(dir.scale(s));
        if (horizontalCollision) heading = (heading + 90F + random.nextFloat() * 180F) % 360F;
    }

    private void drift(Vec3 v) {
        setDeltaMovement(v);
        if (v.horizontalDistanceSqr() > 1.0E-6) {
            turn((float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90F, 8);
        }
    }

    private void turn(float to, float most) {
        float yaw = Mth.approachDegrees(getYRot(), to, most);
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    /** Fully faded. Whoever saw it go is left an Echo Shard. */
    public void fadeAway(ServerLevel level) {
        double range = EndOverhaulConfig.hollowWitnessRange();
        // the nearest who sees it: a friend nearer by, behind a rock, hides it from nobody
        if (level.getNearestPlayer(getX(), getY(), getZ(), range,
                e -> e.closerThan(this, range) && !e.isSpectator() && e.isAlive() && ((Player) e).hasLineOfSight(this)) instanceof Player p) {
            io.github.rowena151.endoverhaul.ModAdvancements.hollow(p, io.github.rowena151.endoverhaul.advancement.HollowFateTrigger.Fate.WITNESSED);
            ItemEntity shard = new ItemEntity(level, getX(), getY() + 1, getZ(), new ItemStack(Items.ECHO_SHARD));
            shard.setDefaultPickUpDelay();
            level.addFreshEntity(shard);
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 1.5, getZ(), 16, 0.3, 0.8, 0.3, 0.02);
        level.playSound(null, blockPosition(), ModSounds.HOLLOW_FADE.get(), SoundSource.NEUTRAL, 0.8F, 1.0F);
        discard();
    }

    /** At a well inside its window: a First again, keeping to that well. */
    @Nullable
    public TheFirst restore(ServerLevel level, BlockPos well) {
        if (!net.neoforged.neoforge.event.EventHooks.canLivingConvert(this, ModFirst.THE_FIRST.get(), t -> {})) return null;
        TheFirst f = convertTo(ModFirst.THE_FIRST.get(), false);
        if (f == null) return null;
        // Set down beside the well, not over its opening.
        BlockPos stand = besideWell(level, well);
        if (stand != null) f.moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, f.getYRot(), 0);
        // At a village's well it joins the village (keeping to its Heart, as they all do); at a bare well, to the well.
        var heart = io.github.rowena151.endoverhaul.block.WellHeartBlockEntity.near(level, well);
        if (heart != null) heart.join(level, f);
        else f.setWell(well);
        net.neoforged.neoforge.event.EventHooks.onLivingConvert(this, f);
        // Whoever it was following brought it home.
        if (leader != null) io.github.rowena151.endoverhaul.ModAdvancements.hollow(level.getPlayerByUUID(leader), io.github.rowena151.endoverhaul.advancement.HollowFateTrigger.Fate.SAVED);
        f.setPersistenceRequired();
        io.github.rowena151.endoverhaul.block.WellHeartBlockEntity.shine(level, well);
        level.sendParticles(ParticleTypes.END_ROD, f.getX(), f.getY() + 2, f.getZ(), 24, 0.3, 1, 0.3, 0.02);
        level.playSound(null, f.blockPosition(), ModSounds.WELL_SURFACE.get(), SoundSource.NEUTRAL, 1F, 0.8F);
        return f;
    }

    /** Open standing room on a solid block within 3 blocks of the well, nearest first; null if none. */
    @Nullable
    private static BlockPos besideWell(ServerLevel level, BlockPos well) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(well.offset(-3, -1, -3), well.offset(3, 2, 3))) {
            if (level.getBlockState(p).is(ModFirst.VOID_WELL.get()) || level.getBlockState(p.below()).is(ModFirst.VOID_WELL.get())) continue;
            if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)) continue;
            boolean open = true;
            for (int y = 0; y < 4 && open; y++) open = level.getBlockState(p.above(y)).getCollisionShape(level, p.above(y)).isEmpty();
            if (!open) continue;
            double d = p.distSqr(well);
            if (d < bestD) {
                bestD = d;
                best = p.immutable();
            }
        }
        return best;
    }

    /** One being led to a well, or that a mote has steadied, is never despawned. */
    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || steady() || leader != null;
    }

    @Override
    protected void registerGoals() {} // drift is all it does

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float dist, float mult, net.minecraft.world.damagesource.DamageSource src) {
        return false;
    }

    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
        return true;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Fade", fade());
        tag.putFloat("Heading", heading);
        tag.putLong("SteadyUntil", steadyUntil);
        if (leader != null) tag.putUUID("Leader", leader);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFade(tag.getFloat("Fade"));
        heading = tag.getFloat("Heading");
        steadyUntil = tag.contains("SteadyUntil") ? tag.getLong("SteadyUntil") : -1;
        leader = tag.hasUUID("Leader") ? tag.getUUID("Leader") : null;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return ModSounds.HOLLOW_AMBIENT.get(); // only a breath, now and then
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    /** Ticks it lies dying: long enough for its death animation (2 s), not vanilla's one second. */
    private static final int DEATH_TICKS = 40;

    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.HOLLOW_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.HOLLOW_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(ModSounds.HOLLOW_STEP.get(), 0.5F, 1.0F);
    }
}
