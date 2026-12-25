package io.github.rowena151.endoverhaul.waterkin;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.FightBack;
import io.github.rowena151.endoverhaul.config.FightBackConfig;
import io.github.rowena151.endoverhaul.config.WaterKinConfig;
import io.github.rowena151.endoverhaul.fray.Strays;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Tideray, the Skyray's sister in the water. Where Skyrays cross the sky in a wedge, a few Tiderays trail one another
 * low over the reefs and lie down flat on them for a while. Come close to one lying there and it shakes off in a cloud of
 * silt. Swim along with one and its wake tows you (Dolphin's Grace), as the Skyrays' slipstream carries a glider.
 * Struck from close by, it curls its tail over its back and stings, once, before it flees.
 */
public class Tideray extends WaterKin {
    private static final EntityDataAccessor<Boolean> RESTING = SynchedEntityData.defineId(Tideray.class, EntityDataSerializers.BOOLEAN);
    private static final String MODEL = "tideray";
    private static final RawAnimation SWIM = Anims.loop(MODEL, "swim"), DART = Anims.loop(MODEL, "dart"), DEATH = Anims.hold(MODEL, "death");

    private static final Anims.Idles GLIDE = Anims.idles(MODEL, "glide", "glide_belly", "glide_scoop", "glide_ruffle", "glide_flick"), REST = Anims.idles(MODEL, "rest", "rest_bury", "rest_peek");

    /** The tick it next changes between resting and swimming. */
    private int turnAt;
    /** The tick it gives up lying down here: the rock may be too uneven. */
    private int settleBy;
    private boolean settling, towing;
    @Nullable
    private Tideray leader;

    public Tideray(EntityType<? extends Tideray> type, Level level) {
        super(type, level, MODEL);
        turnAt = 100 + random.nextInt(400);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(RESTING, false);
    }

    /** Client: when it lay down. */
    private long restingSince;

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (RESTING.equals(key)) restingSince = level().getGameTime();
    }

    /** Whether it lies on the reef. */
    public boolean resting() {
        return entityData.get(RESTING);
    }

    /** Whether it has a swimmer in its wake. */
    public boolean towing() {
        return towing;
    }

    @Override
    protected Vec3 drive(ServerLevel level) {
        if (foe != null) return sting(level);
        if (resting()) {
            if (scared() || tickCount > turnAt || disturbed(level) || Double.isNaN(floor(position().add(0, 0.05, 0), 1))) stir(level);
            else return new Vec3(0, -0.02, 0);
        }
        if (scared()) {
            settling = false;
            return bolt(WaterKinConfig.dartSpeed());
        }
        if (tickCount % 5 == 0) tow(level);
        if (tickCount % 40 == getId() % 40) follow(level);
        if (towing) turnAt = Math.max(turnAt, tickCount + 100); // no lying down on a passenger
        if (!settling && tickCount > turnAt && !Double.isNaN(floor(position(), 8))) {
            settling = true;
            settleBy = tickCount + 200;
        }
        if (settling) return settle();
        if (leader != null && leader.isAlive() && !leader.resting()) {
            // One behind the other, a little to the side
            Vec3 back = leader.getDeltaMovement().multiply(1, 0, 1);
            back = back.lengthSqr() < 1e-5 ? Vec3.directionFromRotation(0, leader.getYRot()) : back.normalize();
            int s = (getId() & 1) == 0 ? 1 : -1;
            Vec3 at = leader.position().subtract(back.scale(2.2)).add(-back.z * 1.1 * s, 0.15 * s, back.x * 1.1 * s);
            if (at.distanceToSqr(position()) < 16 * 16) return toward(at, Math.max(speed() * 1.35, leader.speed()));
        }
        if (arrived(2)) {
            Vec3 at = searches() ? somewhere(WaterKinConfig.roam(), 3) : null;
            if (at != null) {
                double floor = floor(at, 10);
                if (!Double.isNaN(floor)) at = new Vec3(at.x, Math.min(at.y, floor + 1.2 + random.nextDouble() * 1.5), at.z);
                setGoal(at, 260);
            }
        }
        return goal == null ? Vec3.ZERO : toward(goal, speed());
    }

    /** Whoever has it come along keeps it off the reef for that long. */
    @Override
    public void call(Vec3 at, Vec3 look, int ticks, double fast) {
        if (resting()) return;
        settling = false;
        turnAt = Math.max(turnAt, tickCount + ticks + 60);
        super.call(at, look, ticks, fast);
    }

    @Override
    protected boolean touching() {
        return settling || resting();
    }

    @Override
    public boolean calm() {
        return super.calm() && !touching();
    }

    // ---- struck (2026-12-23) ----

    /** Ticks into its `lash` clip at which the sting lands, and those it goes on reaching after. */
    private static final int LEAD = 2, LASHES = 4;
    /** Whoever struck it, while its tail is up at them; ticks since it went up, and the tick it does that again. */
    @Nullable
    private LivingEntity foe;
    private int raised, dareAt;
    /** The sting went home: it only follows through. */
    private boolean stung;
    private Vec3 aim = Vec3.ZERO;

    @Override
    protected void provoked(LivingEntity by) {
        if (tickCount < dareAt || distanceTo(by) > FightBackConfig.tiderayRange() || !by.isInWater() || !AttackTurns.claim(this, by, FightBackConfig.tiderayWindup())) return;
        foe = by;
        aim = by.getBoundingBox().getCenter();
        raised = 0;
        stung = false;
        settling = false;
        if (resting()) entityData.set(RESTING, false);
        triggerAnim(Anims.ACTION, "tail_up");
        playSound(ModSounds.TIDERAY_RAISE.get(), 1.0F, 0.95F + random.nextFloat() * 0.1F);
    }

    @Override
    public boolean windingUp() {
        return foe != null;
    }

    /** Its tail stands over its back, shivering, while it turns with them; then it throws itself forward under it and stings. */
    private Vec3 sting(ServerLevel level) {
        int up = FightBackConfig.tiderayWindup();
        raised++;
        if (raised < up - LEAD && !FightBack.may(this, foe)) {
            stopTriggeredAnim(Anims.ACTION, null); // its tail up, or already on its way
            return off();
        }
        if (raised <= up - FightBackConfig.tiderayLock()) aim = foe.getBoundingBox().getCenter();
        if (raised < up) {
            turnTo(aim);
            Vec3 tip = position().add(getLookAngle().scale(0.4)).add(0, 1.1, 0);
            if (raised % 2 == 0) level.sendParticles(ParticleTypes.BUBBLE, tip.x, tip.y, tip.z, 2, 0.1, 0.1, 0.1, 0.02);
        }
        if (raised == Math.max(1, up - LEAD - Anims.SEEN_AFTER)) triggerAnim(Anims.ACTION, "lash");
        if (raised < up) return Vec3.ZERO;
        if (raised == up) playSound(ModSounds.TIDERAY_LASH.get(), 1.0F, 0.95F + random.nextFloat() * 0.1F);
        Vec3 way = Vec3.directionFromRotation(getXRot(), getYRot());
        if (stung) return raised > up + LASHES ? off() : way.scale(0.08);
        var box = getBoundingBox().inflate(FightBackConfig.tiderayReach());
        // in front of it only: whoever swam round behind it is out of its way
        LivingEntity met = foe.isAlive() && box.intersects(foe.getBoundingBox()) && foe.getBoundingBox().getCenter().subtract(position()).dot(way) > 0 ? foe : Strays.touched(this, foe, box, way, false);
        if (met != null) {
            if (met.hurt(damageSources().mobAttack(this), (float) FightBackConfig.tiderayDamage()) && FightBackConfig.tiderayPoisonTicks() > 0)
                met.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, FightBackConfig.tiderayPoisonTicks(), 0), this);
            stung = true;
            return way.scale(0.08);
        }
        return raised > up + LASHES ? off() : way.scale(FightBackConfig.tideraySurge());
    }

    @Override
    protected void stranded() {
        if (foe != null) { // out of the water nothing comes of it
            stopTriggeredAnim(Anims.ACTION, null);
            off();
        }
        super.stranded();
    }

    /** It has stung or it hasn't: away from them. */
    private Vec3 off() {
        AttackTurns.release(this, foe);
        scare(foe.position());
        dareAt = tickCount + FightBackConfig.tiderayCooldown();
        foe = null;
        return bolt(WaterKinConfig.dartSpeed());
    }

    @Override
    protected double grip() {
        return foe != null ? 0.6 : super.grip();
    }

    private double speed() {
        return towing ? WaterKinConfig.towSpeed() : WaterKinConfig.tideraySpeed();
    }

    /** Keeps behind an older one of its kind near it, so a few of them go in a line. */
    private void follow(ServerLevel level) {
        leader = null;
        double best = 14 * 14;
        for (Tideray t : level.getEntitiesOfClass(Tideray.class, getBoundingBox().inflate(14), t -> t.getId() < getId() && t.isAlive())) {
            double d = t.distanceToSqr(this);
            if (d < best) {
                best = d;
                leader = t;
            }
        }
        // when the one ahead lies down, so does it
        if (leader != null && leader.resting() && !settling) turnAt = Math.min(turnAt, tickCount + 20);
    }

    private Vec3 settle() {
        double floor = floor(position().add(0, 0.05, 0), 9);
        if (Double.isNaN(floor) || tickCount > settleBy) {
            settling = false;
            goal = null;
            turnAt = tickCount + 200;
            return Vec3.ZERO;
        }
        if (getY() - floor < 0.12) {
            settling = false;
            goal = null;
            entityData.set(RESTING, true);
            turnAt = tickCount + WaterKinConfig.restTicks() / 2 + random.nextInt(WaterKinConfig.restTicks());
            return Vec3.ZERO;
        }
        // coasting down, not dropping
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        if (!wet(position().add(ahead.x * 1.3, 0.2, ahead.z * 1.3))) ahead = Vec3.ZERO;
        return new Vec3(ahead.x * 0.04, -Math.min(0.09, 0.03 + (getY() - floor) * 0.04), ahead.z * 0.04);
    }

    private boolean disturbed(ServerLevel level) {
        double r = WaterKinConfig.stirRange();
        return tickCount % 5 == 0 && level.getNearestPlayer(getX(), getY(), getZ(), r, p -> !p.isSpectator() && !p.isShiftKeyDown()) != null;
    }

    /** Up off the reef, in a cloud of what it lay on; Bellfish come to see what it turned up. Public for tests and films. */
    public void stir(ServerLevel level) {
        entityData.set(RESTING, false);
        settling = false;
        turnAt = tickCount + WaterKinConfig.swimTicks() / 2 + random.nextInt(WaterKinConfig.swimTicks());
        triggerAnim(Anims.ACTION, "stir");
        playSound(ModSounds.TIDERAY_STIR.get(), 0.7F, 0.9F + random.nextFloat() * 0.2F);
        BlockPos under = BlockPos.containing(getX(), getY() - 0.2, getZ());
        var ground = level.getBlockState(under);
        if (!ground.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1, getZ(), 24, 0.6, 0.1, 0.6, 0.05);
        level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.2, getZ(), 10, 0.5, 0.1, 0.5, 0.05);
        Vec3 up = position().add(Vec3.directionFromRotation(0, getYRot()).scale(5)).add(0, 1.8, 0);
        if (!scared()) setGoal(up, 80);
        for (Bellfish b : level.getEntitiesOfClass(Bellfish.class, getBoundingBox().inflate(12), Bellfish::content)) b.setGoal(position().add(random.nextGaussian(), 0.8, random.nextGaussian()), 160);
    }

    /** Its wake takes swimmers along; with one in it, it swims faster. Public for tests. */
    public void tow(ServerLevel level) {
        double r = WaterKinConfig.towRange();
        towing = false;
        if (r <= 0 || isBaby() || getDeltaMovement().lengthSqr() < 0.0016) return;
        for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(r), p -> p.isAlive() && !p.isSpectator() && p.isSwimming() && p.distanceToSqr(this) <= r * r)) {
            p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, WaterKinConfig.towTicks(), 0, true, true, true), this);
            towing = true;
        }
        if (towing) level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.1, getZ(), 5, 0.5, 0.1, 0.5, 0.02);
    }

    @Override
    protected void face(Vec3 v) {
        if (foe != null) return; // turnTo has it
        if (resting()) {
            yBodyRot = yHeadRot = getYRot();
            setXRot(0);
        } else super.face(v);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.TIDERAY_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.TIDERAY_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.TIDERAY_DEATH.get();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 8, state -> {
            RawAnimation pose = basePose();
            state.setControllerSpeed(pose == SWIM || pose == DART ? Anims.gait(this, pose == DART ? 8 : 3, 0.7F, 1.8F) : 1.0F);
            return state.setAndContinue(pose);
        }));
        controllers.add(Anims.shoalMoods(this, MODEL, Tideray::resting));
        controllers.add(Anims.actions(this, MODEL, "hurt", "stir", "tail_up", "lash"));
    }

    private RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        String tour = Anims.tourPose(this);
        if (tour != null) return Anims.loopOrHold(MODEL, tour);
        if (resting()) return REST.pick(this, COAST, 0.5, restingSince);
        double dx = getX() - xo, dz = getZ() - zo, v = Math.sqrt(dx * dx + dz * dz);
        if (v > 0.27) return DART;
        // ripple a while, coast a while
        return v > 0.01 && Anims.strokes(this, COAST, 0.52) ? SWIM : GLIDE.pick(this, COAST, 0.4);
    }
}
