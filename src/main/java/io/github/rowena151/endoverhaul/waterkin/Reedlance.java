package io.github.rowena151.endoverhaul.waterkin;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.Effort;
import io.github.rowena151.endoverhaul.combat.FightBack;
import io.github.rowena151.endoverhaul.config.FightBackConfig;
import io.github.rowena151.endoverhaul.config.WaterKinConfig;
import io.github.rowena151.endoverhaul.fray.Strays;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Reedlance, the Skylance's sister in the water. There is no room to race in a lake, so it waits: upright and nose down
 * in a stand of Void Tendrils, swaying as they do. A small fish that comes by sees it draw into an S, and then it strikes.
 * It never goes for a player first, and slips off if one comes close without sneaking. Struck by one in the water it slips
 * off a little, turns, and strikes at them as it does at a fish; it bites once, and flees.
 */
public class Reedlance extends WaterKin {
    /** The small fish it swallows whole. */
    public static final TagKey<EntityType<?>> PREY = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("reedlance_prey"));
    /** What it hides among. */
    public static final TagKey<Block> COVER = TagKey.create(Registries.BLOCK, EndOverhaul.id("reedlance_cover"));
    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(Reedlance.class, EntityDataSerializers.BYTE);
    public static final byte SWIMS = 0, LURKS = 1, COILS = 2, STRIKES = 3;
    private static final EntityDimensions UPRIGHT = EntityDimensions.scalable(0.5F, 2.4F).withEyeHeight(0.6F);
    private static final String MODEL = "reedlance";
    private static final RawAnimation SWIM = Anims.loop(MODEL, "swim"), COIL = Anims.hold(MODEL, "coil"), DART = Anims.loop(MODEL, "dart"), STRIKE = Anims.loop(MODEL, "strike"), DEATH = Anims.hold(MODEL, "death");

    private static final Anims.Idles GLIDE = Anims.idles(MODEL, "glide", "glide_ripple", "glide_yawn", "glide_scratch", "glide_snap"), LURK = Anims.idles(MODEL, "lurk", "lurk_peek", "lurk_gust");

    /** Ticks in this state, the tick it is hungry again, and the one it moves to another stand. */
    private int since, hungryAt, moveAt;
    @Nullable
    private LivingEntity prey;
    private Vec3 aim = Vec3.ZERO;
    /** Whether it is on its way to a stand of tendrils, not just about. */
    private boolean toStand;

    public Reedlance(EntityType<? extends Reedlance> type, Level level) {
        super(type, level, MODEL);
        hungryAt = 100 + random.nextInt(300);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STATE, SWIMS);
    }

    public byte state() {
        return entityData.get(STATE);
    }

    @Override
    public boolean calm() {
        return super.calm() && state() == SWIMS;
    }

    /** Client: when it took up this state. */
    private long stateSince;

    private void enter(byte state) {
        entityData.set(STATE, state);
        since = 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!STATE.equals(key)) return;
        refreshDimensions();
        stateSince = level().getGameTime();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return state() == LURKS ? UPRIGHT : super.getDefaultDimensions(pose);
    }

    @Override
    protected double grip() {
        return switch (state()) {
            case STRIKES -> 0.6;
            case COILS -> 0.4;
            default -> super.grip();
        };
    }

    /**
     * Striking at whoever struck it, it only just pulls up short of a shore, or anybody near one is safe from it. (It flees
     * right after, and so keeps a strong grip on its course; after a fish it glides on, and must see an edge from farther off.)
     */
    @Override
    protected double looksAhead(double fast) {
        return state() == STRIKES && foe != null ? 0.9 + fast : super.looksAhead(fast);
    }

    @Override
    protected Vec3 drive(ServerLevel level) {
        since++;
        if (foe != null && !windingUp()) turnOn();
        if (scared() && !windingUp()) {
            if (state() != SWIMS) enter(SWIMS);
            return bolt(WaterKinConfig.dartSpeed() * (foe != null ? 0.5 : 1));
        }
        switch (state()) {
            case LURKS -> {
                if (since % 10 == 0 && level.getNearestPlayer(getX(), getY(), getZ(), WaterKinConfig.shyRange(), p -> !p.isSpectator() && !p.isShiftKeyDown()) != null || tickCount > moveAt) {
                    enter(SWIMS);
                    goal = null;
                    moveAt = tickCount + 100;
                    return Vec3.ZERO;
                }
                if (tickCount > hungryAt && since % 5 == 0) hunt(level);
                return Vec3.ZERO;
            }
            case COILS -> {
                if (!onto()) {
                    leaveOff();
                    return Vec3.ZERO;
                }
                int coil = foe != null ? FightBackConfig.reedlanceCoil() : WaterKinConfig.coilTicks();
                if (foe == null || since < coil - FightBackConfig.reedlanceLock()) aim = prey.getBoundingBox().getCenter();
                turnTo(aim);
                if (foe != null) Effort.inhale(level, random, position().add(0, getBbHeight() / 2, 0).add(getLookAngle().scale(0.9)), getLookAngle(), 1.2, 1);
                if (since == 4) for (Bellfish b : level.getEntitiesOfClass(Bellfish.class, getBoundingBox().inflate(8), Bellfish::isAlive)) b.scare(position());
                if (since < coil) return Vec3.ZERO;
                enter(STRIKES);
                playSound(ModSounds.REEDLANCE_STRIKE.get(), 0.9F, 0.95F + random.nextFloat() * 0.1F);
                return strike();
            }
            case STRIKES -> {
                if (foe != null) return bite(level);
                if (onto() && getBoundingBox().inflate(0.35).intersects(prey.getBoundingBox())) {
                    swallow(level);
                    return getDeltaMovement().scale(0.3);
                }
                if (since > 12) {
                    hungryAt = tickCount + 100;
                    enter(SWIMS);
                }
                return strike();
            }
            default -> {
                if (tickCount > hungryAt && tickCount % 10 == 0 && hunt(level)) return Vec3.ZERO;
                return toCover();
            }
        }
    }

    private boolean onto() {
        return prey != null && (foe == null || FightBack.may(this, foe)) && prey.isAlive() && !prey.isRemoved() && prey.isInWater() && prey.distanceToSqr(this) < 14 * 14;
    }

    // ---- struck itself (2026-12-23) ----

    /** Whoever struck it, while it means to answer them, and the ticks it turns on them and dares that again. */
    @Nullable
    private LivingEntity foe;
    private int turnAt, dareAt;

    @Override
    protected void provoked(LivingEntity by) {
        if (foe != null || tickCount < dareAt || !by.isInWater() || distanceTo(by) > FightBackConfig.reedlanceRange()) return;
        foe = by;
        turnAt = tickCount + FightBackConfig.reedlanceSlipTicks();
    }

    @Override
    public boolean windingUp() {
        return foe != null && prey == foe && (state() == COILS || state() == STRIKES);
    }

    /** Far enough off, it coils at them, once it is its turn. */
    private void turnOn() {
        if (!FightBack.may(this, foe) || !foe.isInWater() || distanceTo(foe) > FightBackConfig.reedlanceRange() + 4 || tickCount > turnAt + 60) {
            foe = null;
            return;
        }
        if (tickCount < turnAt || !hasLineOfSight(foe) || !AttackTurns.claim(this, foe, FightBackConfig.reedlanceCoil() + 6)) return;
        prey = foe;
        aim = foe.getBoundingBox().getCenter();
        enter(COILS);
        playSound(ModSounds.REEDLANCE_COIL.get(), 1.0F, 0.95F + random.nextFloat() * 0.1F);
    }

    /** One tick of its strike at whoever struck it: it bites the first it meets, and is off. */
    private Vec3 bite(ServerLevel level) {
        Vec3 way = strike();
        // as it gets to them, not a step before: a player sees it a little behind where it is
        LivingEntity met = foe.isAlive() && getBoundingBox().inflate(0.2).intersects(foe.getBoundingBox()) ? foe
                : Strays.touched(this, foe, getBoundingBox().inflate(0.15), way, false);
        if (met == null && since <= 12) return way;
        if (met != null) {
            Vec3 at = met.getBoundingBox().getCenter();
            triggerAnim(Anims.ACTION, "gape");
            playSound(ModSounds.REEDLANCE_SNAP.get(), 1.0F, 0.85F + random.nextFloat() * 0.1F);
            level.sendParticles(ParticleTypes.BUBBLE, at.x, at.y, at.z, 14, 0.2, 0.2, 0.2, 0.05);
            met.hurt(damageSources().mobAttack(this), (float) FightBackConfig.reedlanceDamage());
        }
        leaveOff();
        return way.scale(0.3);
    }

    @Override
    protected void stranded() {
        if (foe != null) leaveOff(); // out of the water nothing comes of it
        super.stranded();
    }

    /** Done with whatever it was coiled at; whoever struck it, it flees now. */
    private void leaveOff() {
        enter(SWIMS);
        prey = null;
        if (foe == null) return;
        AttackTurns.release(this, foe);
        scare(foe.position());
        dareAt = tickCount + FightBackConfig.reedlanceCooldown();
        foe = null;
    }

    private Vec3 strike() {
        Vec3 d = aim.subtract(position().add(0, getBbHeight() / 2, 0));
        // straight at where the fish was: it can be missed
        return (since <= 1 && d.lengthSqr() > 0.01 ? d.normalize() : getDeltaMovement().lengthSqr() > 1e-4 ? getDeltaMovement().normalize() : d.normalize()).scale(WaterKinConfig.strikeSpeed());
    }

    /** Picks out a small fish near it and draws back to strike. Public for tests and films. */
    public boolean hunt(ServerLevel level) {
        double r = WaterKinConfig.huntRange();
        prey = null;
        if (isBaby()) return false;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r), e -> e != this && e.getType().is(PREY) && e.isAlive() && e.isInWater()
                && !e.hasCustomName() && !(e instanceof Mob m && (m.isPersistenceRequired() || m.requiresCustomPersistence())))) {
            double d = e.distanceTo(this);
            if (d < r && hasLineOfSight(e)) {
                r = d;
                prey = e;
            }
        }
        if (prey == null) return false;
        enter(COILS);
        return true;
    }

    /** Down in one: the fish is gone, with nothing left over to drift into the void. One that somebody keeps fishes for them. */
    private void swallow(ServerLevel level) {
        Vec3 at = prey.getBoundingBox().getCenter();
        if (kept() && io.github.rowena151.endoverhaul.config.MobUsesConfig.fisher()) { // somebody's: it leaves the catch, and that floats up
            prey.invulnerableTime = 0;
            prey.hurt(damageSources().mobAttack(this), Float.MAX_VALUE);
        } else prey.discard();
        prey = null;
        hungryAt = tickCount + WaterKinConfig.hungerTicks() / 2 + random.nextInt(WaterKinConfig.hungerTicks());
        triggerAnim(Anims.ACTION, "gape");
        playSound(ModSounds.REEDLANCE_SNAP.get(), 0.9F, 0.95F + random.nextFloat() * 0.1F);
        level.sendParticles(ParticleTypes.BUBBLE, at.x, at.y, at.z, 14, 0.2, 0.2, 0.2, 0.05);
        enter(SWIMS);
        goal = null;
    }

    /** To a stand of tendrils, and upright into it. */
    private Vec3 toCover() {
        if (toStand && goal != null && goal.distanceToSqr(position()) < 0.3) {
            if (wet(position().add(0, 1.2, 0)) && wet(position().add(0, 2.2, 0))) {
                setDeltaMovement(Vec3.ZERO);
                enter(LURKS);
                moveAt = tickCount + WaterKinConfig.lurkTicks() / 2 + random.nextInt(WaterKinConfig.lurkTicks());
                return Vec3.ZERO;
            }
            goal = null;
        }
        if (toStand && arrived(0.3)) toStand = false; // it couldn't get there
        // it keeps an eye out for a stand on the way, but not for the one it just left
        if (!toStand && tickCount > moveAt && tickCount % 10 == getId() % 10) {
            Vec3 at = cover();
            if (at != null) {
                toStand = true;
                setGoal(at, 240);
            }
        }
        if (!toStand && arrived(0.3) && searches()) {
            Vec3 at = somewhere(WaterKinConfig.roam(), 3);
            if (at != null) setGoal(at, 240);
        }
        return goal == null ? Vec3.ZERO : toward(goal, WaterKinConfig.reedlanceSpeed());
    }

    /** Open water beside a tendril, with room to hang upright; null if none is near. */
    @Nullable
    private Vec3 cover() {
        // stands are small and far between: a few looks a second over a wide stretch find one within seconds
        BlockPos me = blockPosition();
        int r = WaterKinConfig.coverRange();
        for (int i = 0; i < 90; i++) {
            BlockPos p = me.offset(random.nextInt(2 * r + 1) - r, random.nextInt(15) - 7, random.nextInt(2 * r + 1) - r);
            if (!level().isLoaded(p) || !level().getBlockState(p).is(COVER)) continue;
            BlockPos by = p.relative(net.minecraft.core.Direction.Plane.HORIZONTAL.getRandomDirection(random));
            if (wet(level(), by) && wet(level(), by.above()) && wet(level(), by.above(2))) return Vec3.atBottomCenterOf(by).add(0, 0.1, 0);
        }
        return null;
    }

    @Override
    protected void face(Vec3 v) {
        if (state() == COILS) return; // turnTo has it
        if (state() == LURKS) {
            yBodyRot = yHeadRot = getYRot();
            setXRot(0);
        } else super.face(v);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.REEDLANCE_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.REEDLANCE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.REEDLANCE_DEATH.get();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 5, state -> {
            RawAnimation pose = basePose();
            state.setControllerSpeed(pose == SWIM ? Anims.gait(this, 2.2, 0.7F, 1.8F) : 1.0F);
            state.getController().transitionLength(pose == STRIKE ? 1 : 5); // out of its coil like a spring
            return state.setAndContinue(pose);
        }));
        controllers.add(Anims.shoalMoods(this, MODEL, r -> r.state() != SWIMS));
        controllers.add(Anims.actions(this, MODEL, "hurt", "gape").atOnce("gape"));
    }

    private RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        String tour = Anims.tourPose(this);
        if (tour != null) return Anims.loopOrHold(MODEL, tour);
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo, v = Math.sqrt(dx * dx + dy * dy + dz * dz);
        return switch (state()) {
            case LURKS -> LURK.pick(this, COAST, 0.5, stateSince);
            case COILS -> COIL;
            case STRIKES -> STRIKE;
            default -> v > 0.25 ? DART : v > 0.03 && Anims.strokes(this, COAST, 0.6) ? SWIM : GLIDE.pick(this, COAST, 0.4);
        };
    }
}
