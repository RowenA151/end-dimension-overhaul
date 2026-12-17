package io.github.rowena151.endoverhaul.prey;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Chorus Moth (2026-12-17): a pale moth with dusky-violet wings that flutters low through the Chorus Grove. It
 * settles on chorus flowers to rest (or on an End Rod's tip, drawn to its light), and a rest on a chorus flower may
 * make the flower grow a step. The First catch it while it rests. Two hits kill it; it leaves a little XP and now and
 * then a pinch of Moth Dust ({@link MothDustItem}).
 */
public class ChorusMoth extends PathfinderMob implements FlyingAnimal, GeoEntity, EndPrey {
    private static final EntityDataAccessor<Boolean> RESTING = SynchedEntityData.defineId(ChorusMoth.class, EntityDataSerializers.BOOLEAN);

    public ChorusMoth(EntityType<? extends ChorusMoth> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        xpReward = 1;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 3.0).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FLYING_SPEED, 0.16)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(RESTING, false);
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
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(3, new SettleGoal());
        goalSelector.addGoal(5, new FlutterGoal());
    }

    /** It flies (constructor setup is lost to /summon NBT, so the getter says so). */
    @Override
    public boolean isNoGravity() {
        return true;
    }

    /** It moves as the Puffwisp does: its move control's speed straight into the air, with air drag. */
    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance() && !isInWater() && !isInLava()) {
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.85F));
            calculateEntityAnimation(false);
            return;
        }
        super.travel(input);
    }

    @Override
    public boolean isFlying() {
        return !resting();
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ---- resting on flowers ----

    public boolean resting() {
        return entityData.get(RESTING);
    }

    public void setResting(boolean r) {
        entityData.set(RESTING, r);
        if (r) setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean huntable() {
        return resting();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide) setResting(false);
        return hit;
    }

    /** Where a moth rests: a chorus flower near {@code from}, else an End Rod near it, else null. Public for tests. */
    @Nullable
    public static BlockPos perchNear(Level level, BlockPos from) {
        int r = EndOverhaulConfig.mothFlowerRange();
        if (r <= 0) return null;
        var flower = BlockPos.findClosestMatch(from, r, Math.max(2, r / 2), p -> level.getBlockState(p).is(Blocks.CHORUS_FLOWER)
                && level.getBlockState(p.above()).isAir());
        if (flower.isPresent()) return flower.get().immutable();
        return io.github.rowena151.endoverhaul.lift.EndRodUses.nearestRod(level, from, r);
    }

    /**
     * Its rest on the flower at {@code flower} begins: now and then the flower grows a step, as a random tick would grow
     * it. Returns whether it did. Public for tests.
     */
    public boolean pollinate(BlockPos flower) {
        if (!(level() instanceof ServerLevel sl)) return false;
        BlockState s = sl.getBlockState(flower);
        if (!s.is(Blocks.CHORUS_FLOWER) || random.nextDouble() >= EndOverhaulConfig.mothPollinateChance()) return false;
        growFlower(sl, flower, random);
        return true;
    }

    /** One growth step of the chorus flower at {@code pos}, as a random tick would grow it (a moth's rest, Moth Dust). */
    public static void growFlower(ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource r) {
        level.getBlockState(pos).randomTick(level, pos, r);
    }

    /** Flies to a flower (or a rod) and rests on it for a while. */
    private class SettleGoal extends Goal {
        private BlockPos perch;
        private Vec3 spot = Vec3.ZERO;
        private int ticks, rest;

        SettleGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (random.nextInt(60) != 0) return false;
            perch = perchNear(level(), blockPosition());
            return perch != null;
        }

        @Override
        public boolean canContinueToUse() {
            if (getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 100) return false;
            BlockState s = level().getBlockState(perch);
            if (!s.is(Blocks.CHORUS_FLOWER) && !s.is(Blocks.END_ROD)) return false;
            return resting() ? rest > 0 : ticks > 0;
        }

        @Override
        public void start() {
            ticks = 200;
            rest = 0;
            spot = Vec3.atBottomCenterOf(perch.above()).add(0, 0.02, 0);
        }

        @Override
        public void stop() {
            setResting(false);
        }

        @Override
        public void tick() {
            if (resting()) {
                rest--;
                setDeltaMovement(Vec3.ZERO);
                if (spot.distanceToSqr(position()) > 0.01) setPos(spot);
                return;
            }
            ticks--;
            moveControl.setWantedPosition(spot.x, spot.y, spot.z, 1.0);
            if (spot.distanceToSqr(position()) < 0.3) {
                setPos(spot);
                int lo = EndOverhaulConfig.mothPerchMin(), hi = Math.max(lo, EndOverhaulConfig.mothPerchMax());
                rest = lo + random.nextInt(hi - lo + 1);
                setResting(true);
                pollinate(perch);
            }
        }
    }

    /** A low flutter about: a few blocks at a time, one to five blocks over the ground. */
    private class FlutterGoal extends Goal {
        private int ticks;
        private Vec3 target = Vec3.ZERO;

        FlutterGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !resting() && random.nextInt(10) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && !resting() && target.distanceToSqr(position()) > 0.5;
        }

        @Override
        public void start() {
            ticks = 100;
            double x = getX() + (random.nextDouble() * 2 - 1) * 6, z = getZ() + (random.nextDouble() * 2 - 1) * 6;
            int ground = level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            // Over the void it keeps near its own height.
            double y = ground <= level().getMinBuildHeight() + 1 ? getY() + random.nextDouble() * 2 - 1 : ground + 1 + random.nextDouble() * 4;
            target = new Vec3(x, y, z);
        }

        @Override
        public void tick() {
            ticks--;
            moveControl.setWantedPosition(target.x, target.y, target.z, 1.0);
        }
    }

    // ---- spawning and keeping ----

    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType reason) {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isPersistenceRequired() && !hasCustomName() && !isLeashed() && distance > 96 * 96;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setResting(false);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.CHORUS_MOTH_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.CHORUS_MOTH_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.CHORUS_MOTH_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "chorus_moth";
    private static final RawAnimation FLY = Anims.loop(MODEL, "fly");
    private static final RawAnimation REST = Anims.loop(MODEL, "rest");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "base", 5,
                state -> state.setAndContinue(resting() && !isDeadOrDying() ? REST : FLY)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
