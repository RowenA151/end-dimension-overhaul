package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The First (docs/07, bestiary sphere 1): tall, old, passive. They move in stretch-phase bursts (the reach, slow, then
 * the body following fast), stand long as if considering something, leave End Sculk and Sculk Vein where they walk,
 * never enter an active domain, and never attack a player: hurt one and it phases away. An Echo Shard in their well
 * makes them go still and mourn. Their voice is the Enderman's language spoken forward and lower.
 */
public class TheFirst extends PathfinderMob {
    /** Mourning shows on the client too (the bowed pose, no flicker). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> MOURNING =
            net.minecraft.network.syncher.SynchedEntityData.defineId(TheFirst.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    /** Ticks still mourning (an Echo Shard in the well), and what it faces. */
    private int mourning;
    @Nullable
    private Vec3 mournAt;
    /** The well this one keeps to, if any. */
    @Nullable
    private BlockPos well;

    public TheFirst(EntityType<? extends TheFirst> type, Level level) {
        super(type, level);
        this.xpReward = 3;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(MOURNING, false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MournGoal());
        goalSelector.addGoal(5, new Stroll());
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F, 0.02F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    public void mourn(int ticks, Vec3 toward) {
        mourning = Math.max(mourning, ticks);
        mournAt = toward;
        entityData.set(MOURNING, true);
        getNavigation().stop();
        getLookControl().setLookAt(toward);
    }

    public boolean mourning() {
        return entityData.get(MOURNING);
    }

    public void setWell(@Nullable BlockPos well) {
        this.well = well;
        if (well != null) restrictTo(well, EndOverhaulConfig.firstWellRadius());
    }

    @Nullable
    public BlockPos well() {
        return well;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (mourning > 0 && --mourning == 0) {
            mournAt = null;
            entityData.set(MOURNING, false);
        }
        // Stretch-phase: the reach (slow) then the body following (fast), as one cycle while walking. Game time keeps
        // the client's drawing in step with it.
        boolean reaching = reachPhase(level().getGameTime() + getId());
        if (getNavigation().isInProgress())
            getNavigation().setSpeedModifier(reaching ? EndOverhaulConfig.firstReachSpeed() : EndOverhaulConfig.firstFollowSpeed());
        if (tickCount % EndOverhaulConfig.firstDomainCheckTicks() == 0 && level() instanceof ServerLevel sl && Domains.isActive(sl, getX(), getZ())) leaveDomain(sl);
        if (onGround() && getDeltaMovement().horizontalDistanceSqr() > 1.0E-4 && random.nextDouble() < EndOverhaulConfig.firstTrailChance()) trail();
    }

    /** The only thing in the End that grows sculk: a vein or a patch of End Sculk where it has just stepped. */
    public void trail() {
        if (!(level() instanceof ServerLevel sl) || !net.neoforged.neoforge.event.EventHooks.canEntityGrief(sl, this)) return;
        BlockPos feet = blockPosition(), below = feet.below();
        BlockState ground = sl.getBlockState(below);
        // Only End Stone with nothing over it turns to sculk (a heightmap: the End has no sky light). A roofed floor,
        // a base even of End Stone, gets veins at most.
        if (random.nextDouble() < EndOverhaulConfig.firstSculkGroundShare() && ground.is(Blocks.END_STONE)
                && sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, feet.getX(), feet.getZ()) <= feet.getY()) {
            sl.setBlockAndUpdate(below, Blocks.SCULK.defaultBlockState());
        } else if (sl.getBlockState(feet).isAir() && ground.isFaceSturdy(sl, below, Direction.UP)) {
            sl.setBlockAndUpdate(feet, Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true));
        }
    }

    /** Never inside an active domain: phase out of it, away from the cluster. */
    private void leaveDomain(ServerLevel sl) {
        for (int i = 0; i < 16; i++) {
            double x = getX() + (random.nextDouble() - 0.5) * 64, z = getZ() + (random.nextDouble() - 0.5) * 64;
            if (!Domains.isActive(sl, x, z) && phaseTo(x, getY() + random.nextInt(16) - 8, z)) return;
        }
    }

    /** A hop out of phase to (x, y, z) if there is ground; true if it went. */
    public boolean phaseTo(double x, double y, double z) {
        double fx = getX(), fy = getY(), fz = getZ();
        if (!randomTeleport(x, y, z, true)) return false;
        level().playSound(null, fx, fy, fz, SoundEvents.ENDERMAN_TELEPORT, getSoundSource(), 0.6F, 0.5F);
        playSound(SoundEvents.ENDERMAN_TELEPORT, 0.6F, 0.5F);
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        // A player does not register as a threat; it simply is no longer where it was. Its well answers for it.
        if (hit && isAlive() && level() instanceof ServerLevel sl && source.getEntity() instanceof net.minecraft.server.level.ServerPlayer attacker
                && !(attacker instanceof net.neoforged.neoforge.common.util.FakePlayer) && attacker.gameMode.getGameModeForPlayer().isSurvival() && heart() != null) {
            heart().shriek(sl, attacker);
            return hit;
        }
        if (hit && isAlive() && !level().isClientSide && source.getEntity() instanceof Player) {
            getNavigation().stop();
            int r = EndOverhaulConfig.firstPhaseRange();
            for (int i = 0; i < 16; i++)
                if (phaseTo(getX() + (random.nextDouble() - 0.5) * 2 * r, getY() + random.nextInt(r) - r / 2, getZ() + (random.nextDouble() - 0.5) * 2 * r)) break;
        }
        return hit;
    }

    @Nullable
    private io.github.rowena151.endoverhaul.block.WellHeartBlockEntity heart() {
        return well != null && level().isLoaded(well) && level().getBlockEntity(well) instanceof io.github.rowena151.endoverhaul.block.WellHeartBlockEntity be ? be : null;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide && heart() != null) heart().lost(getUUID()); // the village becomes less
    }

    /** A well drained again and again: they drift toward the one who drains it, more insistently. */
    public void drift(Player p) {
        if (mourning() || distanceToSqr(p) < 9) return;
        getNavigation().moveTo(p, 1.0);
        getLookControl().setLookAt(p);
    }

    /** They are not led away from their well. */
    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean canAttack(net.minecraft.world.entity.LivingEntity target) {
        return !(target instanceof Player) && super.canAttack(target);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public float getVoicePitch() {
        return 0.45F + (random.nextFloat() - 0.5F) * 0.1F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENDERMAN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENDERMAN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENDERMAN_DEATH;
    }

    /** Speak once (the well answering). */
    public void speak() {
        playSound(SoundEvents.ENDERMAN_AMBIENT, 1.0F, getVoicePitch());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (well != null) tag.putLong("Well", well.asLong());
        tag.putInt("Mourning", mourning);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Well")) setWell(BlockPos.of(tag.getLong("Well")));
        mourning = tag.getInt("Mourning");
        entityData.set(MOURNING, mourning > 0);
    }

    /** Stands still, silent, facing what it mourns. */
    private final class MournGoal extends Goal {
        MournGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return mourning > 0;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (mournAt != null) getLookControl().setLookAt(mournAt);
        }
    }

    /** Long still spells between short walks, never into an active domain. */
    private final class Stroll extends WaterAvoidingRandomStrollGoal {
        Stroll() {
            super(TheFirst.this, 1.0, 0.0F);
            setInterval(EndOverhaulConfig.firstStandTicks());
        }

        @Nullable
        @Override
        protected Vec3 getPosition() {
            Vec3 p = super.getPosition();
            if (p != null && level() instanceof ServerLevel sl && Domains.isActive(sl, p.x, p.z)) return null;
            return p;
        }
    }

    /** True through the slow reach of a stride, false as the body follows. */
    public static boolean reachPhase(long time) {
        return time % (EndOverhaulConfig.firstReachTicks() + EndOverhaulConfig.firstFollowTicks()) < EndOverhaulConfig.firstReachTicks();
    }

    /** How far the body reaches this cycle (0 at rest, rising through the reach, snapping back as the body follows); for the renderer. */
    public static float stretch(long time, float partial, boolean moving) {
        if (!moving) return 0;
        int reach = EndOverhaulConfig.firstReachTicks(), follow = EndOverhaulConfig.firstFollowTicks();
        float t = (time % (reach + follow)) + partial;
        return t < reach ? t / reach : Mth.clamp(1 - (t - reach) / follow, 0, 1);
    }
}
