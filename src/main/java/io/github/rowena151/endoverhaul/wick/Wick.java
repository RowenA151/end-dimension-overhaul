package io.github.rowena151.endoverhaul.wick;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.GaitController;
import io.github.rowena151.endoverhaul.anim.SafeGeoEntity;
import io.github.rowena151.endoverhaul.city.CityFolk;
import io.github.rowena151.endoverhaul.config.WickConfig;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.PathfinderMob;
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
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Wick (docs/12): Enderman-kin the dragons hollowed out to hold a light. It stands chained in a city's room, a flame
 * burning in the cage of its ribs, and the latch of the cage is on the outside.
 * <p>
 * Open it, and it is yours, or you are its. It walks a few steps ahead of you with its lamp, and the light about it is
 * real. Walk toward a long drop and it stands at the edge with its arm across your way. Use it again and it sits down where
 * it is, a lamp, until you come back for it. It never fights: near a monster on the hunt it folds up over its light.
 */
public class Wick extends PathfinderMob implements SafeGeoEntity {
    public static final String MODEL = "wick";

    /** What it is busy with, for the client's pose. */
    private enum Mood { NONE, REST, WARN, COWER }

    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(Wick.class, EntityDataSerializers.BOOLEAN);
    /** Whether the cage's door (and the shackle) still hang on it. */
    private static final EntityDataAccessor<Boolean> DOOR = SynchedEntityData.defineId(Wick.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> MOOD = SynchedEntityData.defineId(Wick.class, EntityDataSerializers.BYTE);

    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_tend", "idle_flame"), FREE_IDLES = Anims.idles(MODEL, "free_idle", "free_look");
    private static final RawAnimation WALK = Anims.loop(MODEL, "walk"), FREE_WALK = Anims.loop(MODEL, "free_walk"), RUN = Anims.loop(MODEL, "run"), WARN = Anims.loop(MODEL, "warn"),
            REST = Anims.loop(MODEL, "rest"), COWER = Anims.loop(MODEL, "cower"), DEATH = Anims.hold(MODEL, "death");
    /** Blocks a second its clips' feet are planted at (wick_anims.py prints them), and the speed from which it runs. */
    private static final double WALK_SPEED = 0.987, RUN_SPEED = 2.663, RUNS_FROM = 1.9;
    /** Paces, times its movement speed: on its chain, beside someone walking, and catching up. */
    private static final double CHAINED = 0.42, STEADY = 0.9, HURRY = 1.05;
    /** Ticks of the {@code opened} clip, and when in it the door lies on the ground. */
    private static final int OPENED_TICKS = 100, DOOR_DOWN = 30, DEATH_TICKS = 48;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Nullable
    private BlockPos home;
    /** The registry key of the domain whose dragon keeps it; none for one from an egg, which only a hand can open. */
    private long domainKey = CityFolk.NOBODY;
    @Nullable
    private UUID friend;
    private int openedLeft;
    /** Where its light stands in the world. */
    @Nullable
    private BlockPos glow;

    public Wick(EntityType<? extends Wick> type, Level level) {
        super(type, level);
        xpReward = WickConfig.xp();
        setPersistenceRequired();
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
        b.define(OPEN, false);
        b.define(DOOR, true);
        b.define(MOOD, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StandGoal(Mood.NONE));
        goalSelector.addGoal(2, new PanicGoal(this, 1.0) {
            @Override
            public boolean canUse() {
                return isOpen() && super.canUse();
            }
        });
        goalSelector.addGoal(3, new StandGoal(Mood.REST));
        goalSelector.addGoal(4, new StandGoal(Mood.COWER));
        goalSelector.addGoal(5, new LeadGoal());
        goalSelector.addGoal(6, new MoveTowardsRestrictionGoal(this, CHAINED));
        goalSelector.addGoal(7, new RandomStrollGoal(this, CHAINED, 140));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    // ---------------------------------------------------------------- state
    public boolean isOpen() {
        return entityData.get(OPEN);
    }

    public boolean hasDoor() {
        return entityData.get(DOOR);
    }

    public boolean isResting() {
        return mood() == Mood.REST;
    }

    public boolean isWarning() {
        return mood() == Mood.WARN;
    }

    public boolean isCowering() {
        return mood() == Mood.COWER;
    }

    private Mood mood() {
        return Mood.values()[entityData.get(MOOD)];
    }

    private void setMood(Mood m) {
        entityData.set(MOOD, (byte) m.ordinal());
    }

    public void setHome(BlockPos at) {
        home = at.immutable();
        restrictTo(home, WickConfig.chainLength());
    }

    public void setDomainKey(long key) {
        domainKey = key;
    }

    public long domainKey() {
        return domainKey;
    }

    /** Its cage open from the start (a Decaying City's), and no one's yet. {@link #open} is the moment itself. */
    public void setOpen() {
        entityData.set(OPEN, true);
        entityData.set(DOOR, false);
    }

    @Nullable
    public UUID friend() {
        return friend;
    }

    /** Whoever it follows, if they are in this world with it. */
    @Nullable
    private Player friendHere() {
        Player p = friend == null ? null : level().getPlayerByUUID(friend);
        return p == null || !p.isAlive() || p.isSpectator() ? null : p;
    }

    /** The latch lifts and the door falls: by {@code by}'s hand, or (null) because its dragon is dead. */
    public void open(@Nullable Player by) {
        if (isOpen()) return;
        entityData.set(OPEN, true);
        openedLeft = OPENED_TICKS;
        setMood(Mood.NONE); // whatever it was afraid of
        if (by != null) friend = by.getUUID();
        getNavigation().stop();
        playAction("opened");
        playSound(ModSounds.WICK_OPENED.get(), 1.2F, 1.0F);
    }

    /** Nobody walks off with someone else's Wick on a lead. The game ties one before it asks the creature. */
    public static void guardLead(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof Wick w) || !e.getItemStack().is(Items.LEAD) || w.friend == null || w.friend.equals(e.getEntity().getUUID())) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.FAIL);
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
        if (!(level() instanceof ServerLevel sl) || !isAlive()) return;
        if (openedLeft > 0 && --openedLeft == OPENED_TICKS - DOOR_DOWN) entityData.set(DOOR, false);
        if (isOpen()) {
            // With its friend gone (logged off, in another world) it waits about where it last saw them.
            if (friend == null || friendHere() != null) {
                if (hasRestriction()) clearRestriction();
            } else if (!hasRestriction()) restrictTo(blockPosition(), WickConfig.chainLength());
        } else {
            if (home == null || home.distSqr(blockPosition()) > 256) setHome(blockPosition()); // carried off, chain and all
            if (!hasRestriction()) setHome(home);
            if ((tickCount + getId()) % WickConfig.checkTicks() == 0 && domainKey != CityFolk.NOBODY && !CityFolk.dragonHolds(sl, domainKey)) open(null);
        }
        int heal = WickConfig.healTicks();
        if (heal > 0 && tickCount % heal == 0 && getHealth() < getMaxHealth()) heal(1);
        if (tickCount % 5 == 0) {
            shine(sl);
            fear();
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
        BlockPos at = BlockPos.containing(getX(), getY() + 1, getZ());
        BlockState mine = ModCityFolk.WICK_GLOW.get().defaultBlockState().setValue(WickGlowBlock.LEVEL, light);
        if (glow != null && light > 0 && glow.distManhattan(at) <= 1 && sl.getBlockState(glow) == mine) return; // near enough: light is slow to lay
        BlockPos old = glow;
        glow = null;
        if (light > 0)
            for (BlockPos p : new BlockPos[] {at, at.above(), at.below()}) {
                BlockState there = sl.getBlockState(p);
                if (!there.isAir() && !there.is(ModCityFolk.WICK_GLOW.get())) continue;
                if (!there.isAir() && there.getValue(WickGlowBlock.LEVEL) > light) { // another's, and brighter: enough for both
                    if (p.equals(old)) old = null;
                    break;
                }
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
    /** It stands (or sits, or folds up) where it is, for as long as {@code mood} holds; NONE: while its door falls. */
    private final class StandGoal extends Goal {
        private final Mood mood;

        StandGoal(Mood mood) {
            this.mood = mood;
            setFlags(mood == Mood.REST ? EnumSet.of(Flag.MOVE, Flag.JUMP) : EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mood == Mood.NONE ? openedLeft > 0 : mood() == mood;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }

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

    /** Where it could stand within two blocks of {@code at}'s height; null: nowhere. */
    @Nullable
    private Vec3 foothold(Vec3 at) {
        BlockPos.MutableBlockPos q = BlockPos.containing(at.x, at.y + 0.2, at.z).mutable();
        if (!level().isLoaded(q)) return null;
        for (int dy : new int[] {0, 1, -1, 2, -2}) {
            BlockPos f = BlockPos.containing(at.x, at.y + 0.2 + dy, at.z), below = f.below();
            if (level().getBlockState(below).isFaceSturdy(level(), below, Direction.UP) && level().getBlockState(f).getCollisionShape(level(), f).isEmpty()
                    && level().getBlockState(f.above()).getCollisionShape(level(), f.above()).isEmpty() && level().getFluidState(f).isEmpty()) return Vec3.atBottomCenterOf(f);
        }
        return null;
    }

    /** What the dragons made it forget, and someone to go to made it remember. */
    private boolean blinkTo(Player p) {
        for (int i = 0; i < 12; i++) {
            Vec3 at = foothold(p.position().add(random.nextInt(7) - 3, 0, random.nextInt(7) - 3));
            if (at == null || at.distanceToSqr(p.position()) < 2 || !level().noCollision(this, getDimensions(getPose()).makeBoundingBox(at))) continue;
            puff();
            moveTo(at.x, at.y, at.z, getYRot(), getXRot());
            getNavigation().stop();
            puff();
            playSound(ModSounds.WICK_BLINK.get(), 1.0F, getVoicePitch());
            return true;
        }
        return false;
    }

    private void puff() {
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 12, 0.25, 0.6, 0.25, 0.02);
    }

    // ---------------------------------------------------------------- the rest of it
    /** A free one is never in the way: it walks before people, and they walk through it. */
    @Override
    public boolean isPushable() {
        return !isOpen() && super.isPushable();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (friend != null && source.getEntity() instanceof Player p && friend.equals(p.getUUID()) && !p.getAbilities().instabuild) return false; // no swing that goes wide hurts it
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !level().isClientSide) {
            playAction("hurt");
            if (isResting()) setMood(Mood.NONE);
        }
        return hit;
    }

    @Override
    public boolean canBeLeashed() {
        return isOpen() && isAlive();
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    /** It lies dying for as long as its death animation takes, not vanilla's one second. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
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
        controllers.add(Anims.fightActions(this, MODEL, "opened", "bow", "hurt"));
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

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    private void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(Anims.ACTION, anim);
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
        if (home != null) tag.put("Home", NbtUtils.writeBlockPos(home));
        if (domainKey != CityFolk.NOBODY) tag.putLong("Domain", domainKey);
        if (friend != null) tag.putUUID("Friend", friend);
        if (glow != null) tag.put("Glow", NbtUtils.writeBlockPos(glow));
        tag.putBoolean("Open", isOpen());
        tag.putBoolean("Resting", isResting());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
        if (tag.contains("Domain")) domainKey = tag.getLong("Domain");
        friend = tag.hasUUID("Friend") ? tag.getUUID("Friend") : null;
        glow = NbtUtils.readBlockPos(tag, "Glow").orElse(null);
        entityData.set(OPEN, tag.getBoolean("Open"));
        entityData.set(DOOR, !isOpen());
        setMood(tag.getBoolean("Resting") ? Mood.REST : Mood.NONE);
    }
}
