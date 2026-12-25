package io.github.rowena151.endoverhaul.waterkin;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.WaterKinConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Bellfish, the Moonfish's sister in the water: a living diving bell. Its clear brow is full of air, fetched at the
 * surface. Whoever runs short of breath near one is given the lot; the brow goes slack, and it has to go up and gulp it full
 * again before it can give any more. It hides from hunters among a {@link Deepwisp}'s threads, which don't sting it.
 */
public class Bellfish extends WaterKin {
    private static final EntityDataAccessor<Boolean> FULL = SynchedEntityData.defineId(Bellfish.class, EntityDataSerializers.BOOLEAN);
    private static final String MODEL = "bellfish";
    private static final RawAnimation SWIM = Anims.loop(MODEL, "swim"), DART = Anims.loop(MODEL, "dart"),
            SPENT = Anims.loop(MODEL, "spent"), DEATH = Anims.hold(MODEL, "death");
    private static final Anims.Idles GLIDE = Anims.idles(MODEL, "glide", "glide_hiccup", "glide_polish", "glide_nod", "glide_yawn", "glide_shake");
    /** Ticks into a gulp at which its brow swells (the clip's 0.95 s). */
    private static final int GULP_TICKS = 18;

    /** The tick it next goes up for fresh air of its own accord, and the one its gulp ends (0: none). */
    private int airAt, gulpEnds;
    /** The tick it may try the way up again, and the one it looks for a Deepwisp again. */
    private int riseAt, lookAt;
    /** Whether it is on its way up for air, or at the surface. */
    private boolean surfacing;
    @Nullable
    private Player friend;

    public Bellfish(EntityType<? extends Bellfish> type, Level level) {
        super(type, level, MODEL);
        airAt = 600 + random.nextInt(1800);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(FULL, true);
    }

    /** Whether it has air to give. */
    public boolean full() {
        return entityData.get(FULL);
    }

    public void setFull(boolean full) {
        entityData.set(FULL, full);
    }

    /** Nothing on its mind: not fleeing, short of air or on its way to someone who is. */
    boolean content() {
        return isAlive() && !scared() && full() && friend == null && gulpEnds == 0;
    }

    @Override
    public boolean calm() {
        return super.calm() && content() && !surfacing;
    }

    @Override
    protected boolean touching() {
        return surfacing;
    }

    @Override
    protected Vec3 drive(ServerLevel level) {
        surfacing = false;
        if (scared()) {
            gulpEnds = 0;
            return flee(level);
        }
        if (full() && !isBaby() && tickCount % 10 == getId() % 10) look(level);
        if (friend != null) {
            if (!full() || !needs(friend) || friend.distanceToSqr(this) > 16 * 16) friend = null;
            else return toward(friend.getEyePosition().add(0, -0.4, 0), WaterKinConfig.bellfishSpeed() * 2.2);
        }
        if (gulpEnds > 0 || !full() || tickCount > airAt) {
            Vec3 up = surfacing(level);
            if (up != null) {
                surfacing = true;
                return up;
            }
        }
        if (arrived(1)) {
            Vec3 at = !searches() ? null : somewhere(WaterKinConfig.roam() * 0.6, 2.5);
            // two or three keep each other company
            var near = level.getEntitiesOfClass(Bellfish.class, getBoundingBox().inflate(12), b -> b != this && b.isAlive());
            if (!near.isEmpty() && random.nextInt(3) > 0) {
                Vec3 by = near.get(random.nextInt(near.size())).position().add(random.nextGaussian() * 1.5, random.nextGaussian() * 0.7, random.nextGaussian() * 1.5);
                if (wet(by)) at = by;
            }
            if (at != null) setGoal(at, 200 + random.nextInt(160));
        }
        return goal == null ? Vec3.ZERO : toward(goal, WaterKinConfig.bellfishSpeed()).add(0, Math.sin(tickCount * 0.08 + getId()) * 0.006, 0);
    }

    /** Whether the water over all of it, not only its middle, is free a few blocks up. */
    private boolean open() {
        double r = getBbWidth() / 2;
        for (int i = 0; i < 4; i++)
            for (int up = 1; up < 5; up++) {
                var p = net.minecraft.core.BlockPos.containing(getX() + ((i & 1) == 0 ? r : -r), getY() + up, getZ() + ((i & 2) == 0 ? r : -r));
                if (!level().getBlockState(p).getCollisionShape(level(), p).isEmpty()) return false;
                if (!level().getFluidState(p).is(FluidTags.WATER)) break; // the surface: rock over the air above it is not in its way
            }
        return true;
    }

    /** Up to the surface, and the gulp there. Null if there is only rock overhead: it swims on and tries elsewhere. */
    @Nullable
    private Vec3 surfacing(ServerLevel level) {
        if (gulpEnds > 0) {
            if (tickCount >= gulpEnds) {
                gulpEnds = 0;
                setFull(true);
                airAt = tickCount + 1200 + random.nextInt(2400);
            }
            return Vec3.ZERO;
        }
        if (tickCount < riseAt) return null;
        double top = open() ? surface(48) : -1000;
        if (top < -900 || verticalCollision && !verticalCollisionBelow) {
            // rock over some part of it: swim on a while, and try elsewhere
            riseAt = tickCount + 100;
            goal = null;
            return null;
        }
        double left = top - (getY() + getBbHeight());
        if (left < 0.25) {
            gulpEnds = tickCount + GULP_TICKS;
            triggerAnim(Anims.ACTION, "gulp");
            playSound(ModSounds.BELLFISH_GULP.get(), 0.8F, 0.9F + random.nextFloat() * 0.2F);
            level.sendParticles(ParticleTypes.BUBBLE_POP, getX(), top + 0.05, getZ(), 8, 0.3, 0.02, 0.3, 0.02);
            return Vec3.ZERO;
        }
        return new Vec3(0, Math.min(left * 0.3 + 0.02, WaterKinConfig.bellfishSpeed() * 1.8), 0);
    }

    private static boolean needs(Player p) {
        return p.isAlive() && !p.isSpectator() && !p.getAbilities().invulnerable && !net.minecraft.world.effect.MobEffectUtil.hasWaterBreathing(p)
                && p.isEyeInFluid(FluidTags.WATER) && p.getAirSupply() < p.getMaxAirSupply() * WaterKinConfig.breathBelow();
    }

    /** Gives its air to a swimmer short of it, or sets off to one a little way off. */
    private void look(ServerLevel level) {
        double r = WaterKinConfig.rescueRange();
        friend = level.getNearestPlayer(getX(), getY(), getZ(), Math.max(r, WaterKinConfig.breathRange()), p -> p instanceof Player q && needs(q));
        if (friend != null) goal = null;
        if (friend != null && friend.getEyePosition().distanceTo(position().add(0, getBbHeight() / 2, 0)) <= WaterKinConfig.breathRange()) give(friend);
    }

    /** Gives {@code p} all its air. Returns whether it had any. Public for tests. */
    public boolean give(Player p) {
        if (!full() || !(level() instanceof ServerLevel sl)) return false;
        setFull(false);
        friend = null;
        p.setAirSupply(p.getMaxAirSupply());
        triggerAnim(Anims.ACTION, "give");
        playSound(ModSounds.BELLFISH_GIVE.get(), 1.0F, 0.95F + random.nextFloat() * 0.1F);
        // a string of bubbles from its brow to their mouth
        Vec3 from = position().add(0, getBbHeight() * 0.7, 0), to = p.getEyePosition();
        for (int i = 0; i <= 8; i++) {
            Vec3 at = from.lerp(to, i / 8.0);
            sl.sendParticles(ParticleTypes.BUBBLE, at.x, at.y, at.z, 3, 0.12, 0.12, 0.12, 0.02);
        }
        return true;
    }

    /** From a hunter, in among the threads of a Deepwisp if there is one near. */
    private Vec3 flee(ServerLevel level) {
        if (tickCount >= lookAt) {
            lookAt = tickCount + 20;
            Deepwisp near = null;
            double best = WaterKinConfig.shelterRange() * WaterKinConfig.shelterRange();
            for (Deepwisp w : level.getEntitiesOfClass(Deepwisp.class, getBoundingBox().inflate(WaterKinConfig.shelterRange()), Deepwisp::isAlive)) {
                double d = w.distanceToSqr(this);
                if (d < best) {
                    best = d;
                    near = w;
                }
            }
            if (near != null) setGoal(near.shelter(), 40);
            else goal = null;
        }
        return goal != null ? toward(goal, WaterKinConfig.dartSpeed() * 0.8) : bolt(WaterKinConfig.dartSpeed() * 0.8);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Full", full());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Full")) setFull(tag.getBoolean("Full"));
    }

    /** A spent one stays spent in the bucket. */
    @Override
    public void saveToBucketTag(net.minecraft.world.item.ItemStack stack) {
        super.saveToBucketTag(stack);
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.BUCKET_ENTITY_DATA, stack, t -> t.putBoolean("Full", full()));
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        super.loadFromBucketTag(tag);
        if (tag.contains("Full")) setFull(tag.getBoolean("Full"));
    }

    /** Its brow bursts with it. */
    @Override
    protected void tickDeath() {
        if (deathTime == 2 && level() instanceof ServerLevel sl)
            sl.sendParticles(ParticleTypes.BUBBLE, getX(), getY(0.6), getZ(), full() ? 30 : 8, 0.3, 0.3, 0.3, 0.1);
        super.tickDeath();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.BELLFISH_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.BELLFISH_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.BELLFISH_DEATH.get();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 8, state -> {
            RawAnimation pose = basePose();
            state.setControllerSpeed(pose == SWIM ? Anims.gait(this, 1.6, 0.7F, 1.9F) : 1.0F);
            return state.setAndContinue(pose);
        }));
        controllers.add(Anims.shoalMoods(this, MODEL, b -> !b.full()));
        // the brow's own state, over whatever it is doing
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "dome", 6, state ->
                full() || isDeadOrDying() ? PlayState.STOP : state.setAndContinue(SPENT)));
        controllers.add(Anims.actions(this, MODEL, "hurt", "gulp", "give"));
    }

    private RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        String tour = Anims.tourPose(this);
        if (tour != null) return Anims.loopOrHold(MODEL, tour);
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo, v = Math.sqrt(dx * dx + dy * dy + dz * dz);
        // a few flaps, then it drifts on
        return v > 0.2 ? DART : v > 0.1 || v > 0.025 && Anims.strokes(this, COAST, 0.48) ? SWIM : GLIDE.pick(this, COAST, 0.3);
    }
}
