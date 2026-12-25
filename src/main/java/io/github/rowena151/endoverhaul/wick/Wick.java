package io.github.rowena151.endoverhaul.wick;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.GaitController;
import io.github.rowena151.endoverhaul.city.CityKin;
import io.github.rowena151.endoverhaul.config.WickConfig;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Wick (docs/12): Enderman-kin the dragons hollowed out to hold a light. It stands chained in a city's room, a flame
 * burning in the cage of its ribs, and the latch of the cage is on the outside.
 * <p>
 * Open it, and it is yours, or you are its. It walks a few steps ahead of you with its lamp, and the light about it is
 * real. Walk toward a long drop and it stands at the edge with its arm across your way. Use it again and it sits down where
 * it is, a lamp, until you come back for it. It never fights: near a monster on the hunt it folds up over its light.
 */
public class Wick extends CityKin {
    public static final String MODEL = "wick";

    /** What it is busy with, for the client's pose. */
    private enum Mood { NONE, REST, WARN, COWER }

    /** Whether the cage's door (and the shackle) still hang on it. */
    private static final EntityDataAccessor<Boolean> DOOR = SynchedEntityData.defineId(Wick.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> MOOD = SynchedEntityData.defineId(Wick.class, EntityDataSerializers.BYTE);

    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_tend", "idle_flame", "idle_grip", "idle_sag", "idle_count", "idle_draught"), FREE_IDLES = Anims.idles(MODEL, "free_idle", "free_look", "free_polish", "free_sway", "free_hat", "free_toes");
    private static final RawAnimation WALK = Anims.loop(MODEL, "walk"), FREE_WALK = Anims.loop(MODEL, "free_walk"), RUN = Anims.loop(MODEL, "run"), WARN = Anims.loop(MODEL, "warn"),
            REST = Anims.loop(MODEL, "rest"), COWER = Anims.loop(MODEL, "cower"), DEATH = Anims.hold(MODEL, "death");
    /** Blocks a second its clips' feet are planted at (wick_anims.py prints them), and the speed from which it runs. */
    private static final double WALK_SPEED = 0.987, RUN_SPEED = 2.663, RUNS_FROM = 1.9;
    /** Paces, times its movement speed: on its chain, beside someone walking, and catching up. */
    private static final double CHAINED = 0.42, STEADY = 0.9, HURRY = 1.05;
    /** Ticks of the {@code opened} clip, and when in it the door lies on the ground. */
    private static final int OPENED_TICKS = 100, DOOR_DOWN = 30, DEATH_TICKS = 48;

    /** For the client: how bright its lamp looks. */
    private float lamp = 1, lampBefore = 1;

    /** Set as its goals are made, before its fields: it must not be given a value here. */
    private LeadGoal lead;

    /** Where its light stands in the world. */
    @Nullable
    private BlockPos glow;

    public Wick(EntityType<? extends Wick> type, Level level) {
        super(type, level);
        xpReward = WickConfig.xp();
        if (!level.isClientSide) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(WickConfig.health());
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(WickConfig.movementSpeed());
            setHealth(getMaxHealth());
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.36).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DOOR, true);
        b.define(MOOD, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StandGoal(() -> openedLeft > 0, false));
        goalSelector.addGoal(2, new PanicGoal(this, 1.0) {
            @Override
            public boolean canUse() {
                return isOpen() && super.canUse();
            }
        });
        goalSelector.addGoal(3, new StandGoal(this::isResting, true));
        goalSelector.addGoal(4, new StandGoal(this::isCowering, false));
        goalSelector.addGoal(5, new StandGoal(() -> company().holding(), false));
        lead = new LeadGoal();
        goalSelector.addGoal(6, lead);
        goalSelector.addGoal(7, new MoveTowardsRestrictionGoal(this, CHAINED));
        goalSelector.addGoal(8, new RandomStrollGoal(this, CHAINED, 140));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    // ---------------------------------------------------------------- state
    public boolean hasDoor() {
        return entityData.get(DOOR);
    }

    public boolean isResting() {
        return mood() == Mood.REST;
    }

    public boolean isWarning() {
        return mood() == Mood.WARN;
    }

    /** How bright its lamp looks, 1 to 0 as it folds up over it. */
    public float lamp(float partial) {
        return Mth.lerp(partial, lampBefore, lamp);
    }

    public boolean isCowering() {
        return mood() == Mood.COWER;
    }

    @Override
    public boolean calm() {
        return openedLeft <= 0 && !isCowering() && !isWarning() && !lead.underWay() && !leftBehind();
    }

    @Override
    public String waiting() {
        return isResting() ? "rest" : null;
    }

    @Override
    public SoundEvent cringeSound() {
        return ModSounds.WICK_COWER.get();
    }

    private Mood mood() {
        return Mood.values()[entityData.get(MOOD)];
    }

    private void setMood(Mood m) {
        entityData.set(MOOD, (byte) m.ordinal());
    }

    @Override
    public void setOpen() {
        super.setOpen();
        entityData.set(DOOR, false);
    }

    /** The latch lifts and the door falls. */
    @Override
    protected void onOpened() {
        setMood(Mood.NONE); // whatever it was afraid of
        playAction("opened");
        playSound(ModSounds.WICK_OPENED.get(), 1.2F, 1.0F);
    }

    @Override
    protected int chainLength() {
        return WickConfig.chainLength();
    }

    @Override
    protected int checkTicks() {
        return WickConfig.checkTicks();
    }

    @Override
    protected int healTicks() {
        return WickConfig.healTicks();
    }

    @Override
    protected int openedTicks() {
        return OPENED_TICKS;
    }

    @Override
    protected int deathTicks() {
        return DEATH_TICKS;
    }

    @Override
    protected SoundEvent blinkSound() {
        return ModSounds.WICK_BLINK.get();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || player.getItemInHand(hand).is(Items.LEAD) || openedLeft > 0) return super.mobInteract(player, hand);
        boolean client = level().isClientSide;
        if (!isOpen()) {
            if (!client) open(player);
            return InteractionResult.sidedSuccess(client);
        }
        if (client) return InteractionResult.CONSUME;
        if (friend == null) {
            friend = player.getUUID();
            setMood(Mood.NONE);
        } else if (!friend.equals(player.getUUID())) return InteractionResult.PASS;
        else setMood(isResting() ? Mood.NONE : Mood.REST);
        getNavigation().stop();
        if (!isResting()) playAction("bow");
        playSound(ModSounds.WICK_BOW.get(), 0.9F, getVoicePitch());
        return InteractionResult.SUCCESS;
    }

    // ---------------------------------------------------------------- ticking
    @Override
    public void aiStep() {
        super.aiStep();
        lampBefore = lamp;
        lamp = Mth.approach(lamp, isCowering() ? 0 : 1, 0.12F);
        if (!(level() instanceof ServerLevel sl) || !isAlive()) return;
        if (openedLeft == OPENED_TICKS - DOOR_DOWN) entityData.set(DOOR, false);
        if (tickCount % 5 == 0) {
            fear();
            shine(sl);
        }
    }

    /** It folds up over its light while something near it hunts, and unfolds when that is over. */
    private void fear() {
        Mood m = mood();
        if (m == Mood.REST || openedLeft > 0) return;
        int r = WickConfig.cowerRange();
        boolean afraid = r > 0 && !level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(r), e -> e instanceof Enemy && e.isAlive() && e.getTarget() != null && hasLineOfSight(e)).isEmpty();
        if (afraid && m != Mood.COWER) {
            setMood(Mood.COWER);
            playSound(ModSounds.WICK_COWER.get(), 0.9F, getVoicePitch());
        } else if (!afraid && m == Mood.COWER) setMood(Mood.NONE);
    }

    // ---------------------------------------------------------------- its light
    /** Where its light stands now (null: nowhere). */
    @Nullable
    public BlockPos glowAt() {
        return glow;
    }

    private void shine(ServerLevel sl) {
        int light = isOpen() ? WickConfig.light() : WickConfig.cagedLight();
        if (mood() == Mood.COWER) light = Math.min(light, WickConfig.cowerLight());
        BlockPos at = BlockPos.containing(getX(), getY() + 1, getZ());
        BlockState mine = ModCityFolk.WICK_GLOW.get().defaultBlockState().setValue(WickGlowBlock.LEVEL, light);
        if (glow != null && light > 0 && glow.distManhattan(at) <= 1 && sl.getBlockState(glow) == mine) return; // near enough: light is slow to lay
        BlockPos old = glow;
        glow = null;
        if (light > 0)
            for (BlockPos p : new BlockPos[] {at, at.above(), at.below()}) {
                BlockState there = sl.getBlockState(p);
                if (!there.isAir() && !there.is(ModCityFolk.WICK_GLOW.get())) continue;
                if (!there.isAir() && there.getValue(WickGlowBlock.LEVEL) > light && !p.equals(old)) break; // another's, and brighter: enough for both
                sl.setBlock(p, mine, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                glow = p;
                break;
            }
        if (old != null && !old.equals(glow)) putOut(sl, old);
    }

    private static void putOut(ServerLevel sl, BlockPos at) {
        if (sl.isLoaded(at) && sl.getBlockState(at).is(ModCityFolk.WICK_GLOW.get())) sl.removeBlock(at, false);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && glow != null && level() instanceof ServerLevel sl) {
            putOut(sl, glow);
            glow = null;
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------- goals
    /** Ahead of its friend with the lamp, and at an edge between them and the drop. */
    private final class LeadGoal extends Goal {
        private Player p;
        /** Where its friend was a moment ago, and the way they are going (flat, unit; null: standing). */
        private Vec3 last;
        @Nullable
        private Vec3 way;
        /** Blocks its friend went in the last quarter second. */
        private double stride;
        private int still, warnLeft, warnRest;
        @Nullable
        private Vec3 going;
        @Nullable
        private Vec3 edge;
        private int time;

        LeadGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            p = isOpen() && !isLeashed() && !isPassenger() ? friendHere() : null;
            return p != null;
        }

        /** Whether its friend is walking, or on the way to a drop: no time for anything else. */
        boolean underWay() {
            return way != null || warnLeft > 0;
        }

        @Override
        public boolean canContinueToUse() {
            return p != null && !p.isRemoved() && canUse();
        }

        @Override
        public void start() {
            last = p.position();
            way = null;
            time = 0;
            warnLeft = 0;
        }

        @Override
        public void stop() {
            getNavigation().stop();
            unwarn();
            way = null;
            p = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (warnRest > 0) warnRest--;
            if (time++ % 5 == 0) watch();
            if (warnLeft > 0) {
                warn();
                return;
            }
            double d = distanceTo(p);
            if (way == null || time % 70 < 18) getLookControl().setLookAt(p, 30F, 30F); // walking, it only glances back
            int blink = WickConfig.blinkRange();
            if (blink > 0 && d > blink && time % 10 == 0 && p.onGround() && blinkTo(p)) return;
            if (time % 5 != 0) return;
            Vec3 to = way == null ? null : foothold(p.position().add(way.scale(WickConfig.leadBy() + 3 * stride))); // they keep walking while it gets there
            if (to != null) {
                double off = position().distanceTo(to);
                double pace = p.isSprinting() || off > 3 ? HURRY : STEADY;
                // A new path starts from the middle of the block it is on, a step back: only when the old one leads elsewhere.
                if (off > 1.2 && (getNavigation().isDone() || going == null || going.distanceToSqr(to) > 4)) {
                    if (getNavigation().moveTo(to.x, to.y, to.z, pace)) going = to;
                } else getNavigation().setSpeedModifier(pace);
            } else if (d > 4) getNavigation().moveTo(p, d > 7 ? HURRY : STEADY);
            else if (way == null) getNavigation().stop();
        }

        /** Which way its friend goes, and whether that ends in a drop. */
        private void watch() {
            Vec3 now = p.position(), by = now.subtract(last).multiply(1, 0, 1);
            last = now;
            stride = Math.min(by.length(), 2);
            if (by.lengthSqr() > 0.04) {
                way = by.normalize();
                still = 0;
            } else if (++still > 3) way = null; // three beats of standing still: come round to them
            if (warnLeft > 0 || warnRest > 0 || way == null || WickConfig.warnDrop() <= 0 || !p.onGround() || p.isShiftKeyDown() || distanceTo(p) > 10) return;
            Vec3 lip = lip(now, way);
            if (lip == null) return;
            edge = lip;
            warnLeft = WickConfig.warnTicks();
        }

        /** The last footing before a long drop, a few blocks along {@code dir}; null: there is none. */
        @Nullable
        private Vec3 lip(Vec3 from, Vec3 dir) {
            Vec3 ground = null;
            for (int i = 0; i <= WickConfig.warnAhead(); i++) {
                Vec3 at = foothold(from.add(dir.scale(i)));
                if (at != null) ground = at;
                else return ground != null && deep(from.add(dir.scale(i))) && deep(from.add(dir.scale(i + 1))) ? ground : null;
            }
            return null;
        }

        private boolean deep(Vec3 at) {
            BlockPos.MutableBlockPos q = BlockPos.containing(at.x, at.y + 1.2, at.z).mutable();
            for (int i = 0; i <= WickConfig.warnDrop() + 1; i++, q.move(Direction.DOWN)) if (!level().getBlockState(q).getCollisionShape(level(), q).isEmpty() || !level().getFluidState(q).isEmpty()) return false;
            return true;
        }

        private void warn() {
            double off = position().subtract(edge).horizontalDistance();
            if (off > 0.9 && !isWarning()) {
                if (time % 5 == 0) getNavigation().moveTo(edge.x, edge.y, edge.z, HURRY);
                if (--warnLeft <= 0 || p.distanceToSqr(edge) > 100) unwarn();
                return;
            }
            if (!isWarning()) {
                setMood(Mood.WARN);
                playSound(ModSounds.WICK_WARN.get(), 1.2F, 1.0F);
            }
            getNavigation().stop();
            getLookControl().setLookAt(p, 30F, 30F);
            Vec3 out = way != null ? way : edge.subtract(p.position());
            float yaw = (float) (Mth.atan2(out.z, out.x) * Mth.RAD_TO_DEG) - 90F;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 15F));
            yBodyRot = getYRot();
            if (--warnLeft <= 0 || p.distanceToSqr(edge) > 64 || p.isShiftKeyDown() || p.getY() < edge.y - 2) unwarn();
        }

        private void unwarn() {
            if (warnLeft > 0 || isWarning()) warnRest = WickConfig.warnRestTicks();
            warnLeft = 0;
            edge = null;
            if (isWarning()) setMood(Mood.NONE);
        }
    }

    // ---------------------------------------------------------------- the rest of it
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !level().isClientSide) {
            playAction(isCowering() ? "cower_hurt" : isWarning() ? "warn_hurt" : isOpen() ? "free_hurt" : "hurt");
            if (isResting()) setMood(Mood.NONE);
        }
        return hit;
    }

    // ---------------------------------------------------------------- animation
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new GaitController<>(this, "base", 6, state -> {
            String tour = Anims.tourPose(this);
            if (tour != null) return state.setAndContinue(Anims.loop(MODEL, tour));
            RawAnimation pose = basePose(state.isMoving());
            double nominal = pose == RUN ? RUN_SPEED : pose == WALK || pose == FREE_WALK ? WALK_SPEED : 0;
            state.setControllerSpeed(nominal > 0 ? Anims.gait(this, nominal, 0.5F, 2.2F) : 1F);
            return state.setAndContinue(pose);
        }));
        controllers.add(Anims.folkMoods(this, MODEL, w -> w.isCowering() || w.isWarning(), Wick::waiting, "glad", "rest_glad"));
        controllers.add(Anims.fightActions(this, MODEL, "opened", "bow", "hurt", "free_hurt", "cower_hurt", "warn_hurt"));
    }

    private RawAnimation basePose(boolean moving) {
        if (isDeadOrDying()) return DEATH;
        switch (mood()) {
            case REST: return REST;
            case WARN: return WARN;
            case COWER: return COWER;
            default: break;
        }
        if (moving) return !isOpen() ? WALK : Math.hypot(getX() - xo, getZ() - zo) * 20 > RUNS_FROM ? RUN : FREE_WALK;
        return (isOpen() ? FREE_IDLES : IDLES).pick(this);
    }

    // ---------------------------------------------------------------- sound
    @Override
    protected SoundEvent getAmbientSound() {
        return isOpen() ? ModSounds.WICK_FREE.get() : ModSounds.WICK_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.WICK_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.WICK_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(ModSounds.WICK_STEP.get(), 0.35F, 1.0F);
    }

    // ---------------------------------------------------------------- saving
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (glow != null) tag.put("Glow", NbtUtils.writeBlockPos(glow));
        tag.putBoolean("Resting", isResting());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        glow = NbtUtils.readBlockPos(tag, "Glow").orElse(null);
        entityData.set(DOOR, !isOpen());
        setMood(tag.getBoolean("Resting") ? Mood.REST : Mood.NONE);
    }
}
