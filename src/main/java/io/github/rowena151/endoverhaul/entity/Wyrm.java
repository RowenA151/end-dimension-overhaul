package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.FlyerCombatConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Breath;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import io.github.rowena151.endoverhaul.anim.MotionCalls;
import io.github.rowena151.endoverhaul.anim.motion.SerpentMotion;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The Wyrm (bestiary sphere 3): a lesser, wingless draconic that drifts at mid-height through the breath of an active
 * domain. Passive: a player who comes very close gets a harmless burst of breath that pushes them off, and the Wyrm
 * moves away. Now and then, while nourished, it sheds a Wyrm Scale that drifts to the ground (a scale crafts into
 * Phantom Membrane): the renewable source the Potion of Ascent needs, and the reason to keep Wyrms alive (a kill gives a
 * few scales once). Its shadows bleeding into the world are the End's phantoms ({@link WyrmShadows}). In a dead domain
 * its fate (config) is to fall from the sky. Ethereal: a wild one is not saved; a named or leashed one is. A Wyrm hatched
 * from an egg a player set down is <em>tended</em> ({@link #isTended}): always kept, it stays round its egg's spot when
 * grown, never bursts at or turns on players, never nests, sheds more often there, and sheds a scale at once for Breath Gel
 * ({@code tendedWyrms}).
 */
public class Wyrm extends PathfinderMob implements FlyingAnimal, io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    public static final String MODEL = "wyrm";
    /** Its links and how it swims, and what it does of its own accord while it hangs about ({@link SerpentMotion}). */
    public static final SerpentMotion.Nature NATURE = new SerpentMotion.Nature(14, 0.3125F, 4.5F, 28, 1.3F, 4, 1.5F,
            List.of("look_around", "look_around", "stretch", "preen", "tail_flick", "tail_flick", "scratch", "shake", "snap", "yawn", "paws_lick", "sink_nod", "side_loll"), 5,
            List.of("hook_perk", "ripple_greet", "nose_taste", "bob_play", "behind_peek", "yield_greet",
                    "hoop_play", "grip_round", "leap_plunge", "belly_float", "lip_doze", "tag_play", "nipped_play"));
    /** The one-shots the server can trigger, and those its client adds. */
    private static final String[] ACTIONS = {"burst", "shed", "hurt", "anger", "lunge", "bite", "reel", "peer", "look_around", "stretch", "preen", "tail_flick", "scratch", "shake"};
    private static final List<String> CALLS = List.of("burst", "shed", "hurt", "flinch_left", "flinch_right", "anger", "lunge", "bite", "reel", "peer", "hunt", "rear", "fall");

    static {
        // so a test finds a clip missing from the file
        SerpentMotion.names(NATURE, CALLS).forEach(n -> io.github.rowena151.endoverhaul.anim.Anims.name(MODEL, n));
    }

    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);
    /** Client: one-shots not yet drawn. */
    private final MotionCalls calls = new MotionCalls();
    /** Client: when it last got up from its rest, and ticks it has been on the ground. */
    private int wokeAt = Integer.MIN_VALUE / 2, grounded;
    /** Ticks its clip takes to uncoil. */
    private static final int WAKES = 46;

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(MotionCalls.carrier(this, MODEL, move -> calls.add(move, random.nextBoolean()), ACTIONS));
        controllers.add(MotionCalls.manners(this, clip -> MODEL, move -> calls.add(move, false)));
    }

    /** Client: the one-shots its next frame lays over what it is doing. */
    public java.util.Queue<String> motionCalls() {
        return calls.waiting();
    }

    /** What it is doing, for its body to show (client). */
    public SerpentMotion.Stance stance() {
        if (isDeadOrDying()) return SerpentMotion.Stance.DEATH;
        if (isFalling()) return SerpentMotion.Stance.FALL;
        if (isCurled()) return SerpentMotion.Stance.CURL;
        if (isRearing()) return SerpentMotion.Stance.REAR;
        if (state() != STATE_CALM) return SerpentMotion.Stance.HUNT;
        if (tickCount - wokeAt < WAKES) return SerpentMotion.Stance.WAKE;
        return grounded > 5 ? SerpentMotion.Stance.SLITHER : SerpentMotion.Stance.SWIM;
    }

    /** What its body shows this frame (client). A small one is quick for its length. */
    public SerpentMotion.Now motion(float partial) {
        double x = getX() - xo, z = getZ() - zo;
        float blocks = 20 / getScale();
        return new SerpentMotion.Now((tickCount % 96000 + partial) / 20F, getId() * 31 + 7, stance(), Mth.rotLerp(partial, yBodyRotO, yBodyRot),
                (float) Math.sqrt(x * x + z * z) * blocks, (float) (getY() - yo) * blocks, false, (deathTime + partial) / 20F, io.github.rowena151.endoverhaul.anim.Anims.tourPose(this));
    }

    // ---- temperament and rest ----

    /** Calm, curled up resting in a nook, giving its anger warning, or fighting back. */
    public static final int STATE_CALM = 0, STATE_CURLED = 1, STATE_WARNING = 2, STATE_ANGRY = 3;
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(Wyrm.class, EntityDataSerializers.INT);
    /** The player it hunted when a creature's blow drew it off. */
    @Nullable private Player before;
    private int angerTicks, aggroTicks, biteCooldown, restTicks;
    @Nullable private net.minecraft.world.entity.LivingEntity angeredBy;
    @Nullable private BlockPos nook;

    public int state() {
        return entityData.get(DATA_STATE);
    }

    private void setState(int st) {
        if (state() == st) return;
        entityData.set(DATA_STATE, st);
        refreshDimensions();
    }

    /** Client: whether it lay curled till the last word from the server. */
    private boolean curledBefore;

    /** Drawn back, breathing in, about to dive at somebody. */
    private static final EntityDataAccessor<Boolean> DATA_REARING = SynchedEntityData.defineId(Wyrm.class, EntityDataSerializers.BOOLEAN);

    public boolean isRearing() {
        return entityData.get(DATA_REARING);
    }

    /** It draws back to dive, or lets go. Public for the film. */
    public void rear(boolean on) {
        entityData.set(DATA_REARING, on);
    }

    public boolean isCurled() {
        return state() == STATE_CURLED;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_STATE.equals(key)) {
            refreshDimensions();
            if (level().isClientSide) {
                if (state() != STATE_CALM) wokeAt = Integer.MIN_VALUE / 2; // struck awake, it was up at once
                else if (curledBefore) wokeAt = tickCount;
                curledBefore = isCurled();
            }
        }
    }

    /** Curled up it is a small coil that fits its nook. */
    @Override
    protected net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        net.minecraft.world.entity.EntityDimensions d = super.getDefaultDimensions(pose);
        return isCurled() ? net.minecraft.world.entity.EntityDimensions.scalable(0.9F, 0.55F).withEyeHeight(0.4F) : d;
    }

    /** How far off it lets whoever it is after be, blocks. */
    private double giveUp() {
        return io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(level(), position()) ? io.github.rowena151.endoverhaul.config.SkyLifeConfig.wyrmSkyGiveUp() : 48;
    }

    /** Whether it is after {@code who}, or giving them its warning. */
    public boolean isAfter(net.minecraft.world.entity.LivingEntity who) {
        return state() == STATE_ANGRY && getTarget() == who || state() == STATE_WARNING && angeredBy == who;
    }

    /**
     * Struck: it wakes if it was resting and gives a second's warning (the anger animation), then turns on whoever hit
     * it. Hit again while angry, it switches to the newest attacker. Public for tests.
     */
    public void provoke(net.minecraft.world.entity.LivingEntity by) {
        if (level().isClientSide || isFalling() || !isAlive()) return;
        if (by instanceof Player pl && (pl.isSpectator() || pl.getAbilities().instabuild)) return;
        if (tended && by instanceof Player) return; // a tended Wyrm knows people: a stray swing never turns it on you
        if (by instanceof io.github.rowena151.endoverhaul.skylife.SkyDragon) return; // its breath went astray: no Wyrm turns on a dragon
        boolean stray = by instanceof net.minecraft.world.entity.Mob && io.github.rowena151.endoverhaul.config.FrayConfig.enabled();
        // at it with one creature, it isn't drawn off by the next one's blow
        if (stray && state() == STATE_ANGRY && getTarget() instanceof net.minecraft.world.entity.Mob t && t != by && t.isAlive()
                && EndOverhaulConfig.wyrmAggroTicks() - aggroTicks < io.github.rowena151.endoverhaul.config.FrayConfig.holdTicks()) return;
        if (!stray) before = null;
        else if (state() != STATE_CALM && (state() == STATE_WARNING ? angeredBy : getTarget()) instanceof Player p) before = p;
        angeredBy = by;
        if (state() == STATE_ANGRY) {
            setTarget(by);
            aggroTicks = EndOverhaulConfig.wyrmAggroTicks();
            return;
        }
        if (state() == STATE_WARNING) return;
        if (isCurled()) wake();
        setState(STATE_WARNING);
        angerTicks = EndOverhaulConfig.wyrmAngerTicks();
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        playAction("anger");
        level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_HURT.get(), SoundSource.HOSTILE, 0.8F, 0.75F);
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.DRAGON_BREATH, getX(), getY() + getBbHeight(), getZ(), 20, 0.4, 0.2, 0.4, 0.02);
        if (angerTicks <= 0) turnAngry();
    }

    /** It was in the sky when it turned on someone: it never follows them down out of it, where nothing may hold it up. */
    private boolean fromSky;

    private void turnAngry() {
        setState(STATE_ANGRY);
        fromSky = io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(level(), position());
        aggroTicks = EndOverhaulConfig.wyrmAggroTicks();
        setTarget(angeredBy);
    }

    /** Done with a creature that struck it: back to the player it was hunting, if that one is still about. */
    private void done(@Nullable net.minecraft.world.entity.LivingEntity with) {
        Player p = before;
        before = null;
        if (p == null || with == p || !p.isAlive() || p.isRemoved() || p.level() != level() || p.isSpectator() || p.getAbilities().instabuild || distanceToSqr(p) > Mth.square(giveUp())) {
            calmDown();
            return;
        }
        angeredBy = p;
        turnAngry();
    }

    private void calmDown() {
        if (fromSky) { // it pulls out of its dive, or it would sink out of the sky
            Vec3 v = getDeltaMovement();
            setDeltaMovement(v.x, Math.max(v.y, 0.2), v.z);
            fromSky = false;
        }
        before = null;
        setState(STATE_CALM);
        setTarget(null);
        angeredBy = null;
    }

    private void wake() {
        restTicks = 0;
        nook = null;
        stir = null;
        setState(STATE_CALM);
        setDeltaMovement(0, 0.2, 0);
        rising = tickCount + 40;
        squeezing = 100;
        away = null;
    }

    /** Ticks it still has to get out of its hollow. */
    private int squeezing;
    /** Where it makes off to once it is out. */
    @Nullable
    private Vec3 away;

    /** Walls two high or more would hold its uncoiled body fast, so it slips up between them until all of it is clear. */
    private void squeezeOut() {
        if (squeezing == 0) return;
        if (--squeezing == 0 || isCurled() || isFalling() || isPassenger() || level().noCollision(this)) {
            squeezing = 0;
            noPhysics = false;
            if (away != null && state() == STATE_CALM) getNavigation().moveTo(away.x, away.y, away.z, 1.5);
            away = null;
            return;
        }
        noPhysics = true;
        rising = Math.max(rising, tickCount + 20);
        getNavigation().stop();
        setDeltaMovement(0, 0.2, 0);
    }

    /** Until when it is still working itself out of its nook: uncoiled it is wider than the hollow it lay in. */
    private int rising;

    @Override
    public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
        return tickCount < rising && source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || super.isInvulnerableTo(source);
    }

    // ---- company and rest among others (alive/, Rowen 2026-12-22) ----

    /** The dance it is in, both partners' own ({@link io.github.rowena151.endoverhaul.alive.WyrmRounds}). */
    @Nullable public io.github.rowena151.endoverhaul.alive.WyrmRounds.Dance dance;
    /** What it lifts its head to while it lies curled, and until when (its own ticks). */
    @Nullable private Vec3 stir;
    private int stirUntil, stirReady, peerUntil;

    /** Calm, awake and with nothing to do but drift. */
    public boolean idle() {
        return isAlive() && !isNoAi() && state() == STATE_CALM && !isFalling() && !isLeashed() && !isPassenger();
    }

    /** Calm, and neither on its way to a nook nor circling somebody. */
    public boolean free() {
        return idle() && seeking == null && !welcoming;
    }

    /** The nook it is on its way to, if it is. */
    @Nullable private BlockPos seeking;
    private io.github.rowena151.endoverhaul.alive.WyrmRounds.WelcomeGoal welcome;
    /** Circling whoever came home. */
    public boolean welcoming;

    /** Plays one of its actions, for the goals in alive/. */
    public void play(String clip) {
        playAction(clip);
    }

    /** Lying curled with its head up. */
    public boolean stirring() {
        return isCurled() && stir != null;
    }

    /**
     * A noise at {@code at}: curled up it lifts its head and looks; close by, or a second time while it still looks, it
     * gets up and goes, unless it is a tended one, which knows people. Returns whether it minds.
     */
    public boolean hear(Vec3 at) {
        if (!isCurled() || isNoAi() || !io.github.rowena151.endoverhaul.config.MobLifeConfig.enabled()) return false;
        boolean again = stir != null, near = distanceToSqr(at) < Mth.square(io.github.rowena151.endoverhaul.config.MobLifeConfig.wakeRange() / 2.0);
        if (!near && tickCount < stirReady) return false; // one footstep after another is one noise
        if (!tended && (again || near) && !(level() instanceof ServerLevel sl && stormy(sl))) {
            riseFrom(at);
            return true;
        }
        lift(at);
        return true;
    }

    private void lift(Vec3 at) {
        stir = at;
        stirUntil = tickCount + io.github.rowena151.endoverhaul.config.MobLifeConfig.noticeTicks();
        stirReady = tickCount + 15;
        if (tickCount < peerUntil) return; // its head is up already
        peerUntil = tickCount + 60;
        playAction("peer");
    }

    /** Wakes, and makes off from {@code from}, up and away. */
    private void riseFrom(Vec3 from) {
        wake();
        Vec3 off = position().subtract(from).multiply(1, 0, 1);
        off = off.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : off.normalize().scale(7);
        if (!(level() instanceof ServerLevel sl && overLand(sl, getX() + off.x, getZ() + off.z))) off = Vec3.ZERO;
        away = new Vec3(getX() + off.x, getY() + 6, getZ() + off.z);
    }

    /** Once a tick while it lies curled: somebody walking up wakes it, somebody sneaking is only looked at. */
    private void rest() {
        if (stir != null) {
            getLookControl().setLookAt(stir.x, stir.y, stir.z, 6, 30);
            if (tickCount > stirUntil) stir = null;
        }
        if ((tickCount + getId()) % 10 != 0 || !io.github.rowena151.endoverhaul.config.MobLifeConfig.enabled()) return;
        int r = io.github.rowena151.endoverhaul.config.MobLifeConfig.wakeRange();
        Player seen = null;
        for (Player p : level().players()) {
            double d = distanceToSqr(p);
            if (p.isSpectator() || d >= r * r) continue;
            boolean loud = !p.isDiscrete() && p.getKnownMovement().horizontalDistanceSqr() > 1.0E-3;
            if (loud && !tended && d < r * r / 4.0 && !(level() instanceof ServerLevel sl && stormy(sl))) {
                riseFrom(p.position());
                return;
            }
            if (loud || d < 3 * 3) seen = p;
        }
        if (seen != null) lift(seen.getEyePosition());
    }

    /** Another that lies curled near it, whose company it seeks; null for none. */
    @Nullable
    private Wyrm sleeper() {
        int r = EndOverhaulConfig.wyrmNookRange();
        return io.github.rowena151.endoverhaul.config.MobLifeConfig.enabled() ? level().getEntitiesOfClass(Wyrm.class, getBoundingBox().inflate(r, 48, r), w -> w != this && w.isCurled())
                .stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null) : null;
    }

    /** Curls up in {@code at} (a nook's open cell) for {@code ticks}. Public for tests. */
    public void curlUp(BlockPos at, int ticks) {
        nook = at.immutable();
        restTicks = ticks;
        getNavigation().stop();
        setState(STATE_CURLED);
        moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, getYRot(), 0);
        setDeltaMovement(Vec3.ZERO);
    }

    public int angerTicks() {
        return angerTicks;
    }

    /** A one- or two-block hollow in the ground near it ({@link WyrmNook}), or null. */
    @Nullable
    public BlockPos findNook(ServerLevel level) {
        int range = EndOverhaulConfig.wyrmNookRange();
        BlockPos best = null;
        Wyrm beside = sleeper(); // by one that already sleeps, if there is one: then the hollow nearest to that
        BlockPos by = beside == null ? blockPosition() : beside.blockPosition();
        java.util.List<BlockPos> taken = level.getEntitiesOfClass(Wyrm.class, getBoundingBox().inflate(range + 2, 64, range + 2), w -> w != this && (w.isCurled() || w.seeking != null))
                .stream().map(w -> w.isCurled() ? w.blockPosition() : w.seeking).toList();
        // Every column in range (a few hundred heightmap reads, once in a long while): the nearest nook wins.
        for (int dx = -range; dx <= range; dx++)
            for (int dz = -range; dz <= range; dz++) {
                int x = getBlockX() + dx, z = getBlockZ() + dz;
                if (!level.hasChunk(x >> 4, z >> 4)) continue;
                int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z);
                if (io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(level, position())) y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z); // an island up there, not the land below
                if (y <= level.getMinBuildHeight() + 1 || y > getBlockY() + 2 || y < getBlockY() - 48) continue; // the void (tear pools fail the fluid check)
                BlockPos c = new BlockPos(x, y, z);
                if (best != null && c.distSqr(by) >= best.distSqr(by)) continue;
                if (taken.stream().anyMatch(t -> t.distManhattan(c) < 2)) continue;
                if (!level.getFluidState(c).isEmpty() || !level.getFluidState(c.below()).isEmpty()) continue;
                if (WyrmNook.size((ox, oy, oz) -> {
                    BlockPos q = c.offset(ox, oy, oz);
                    return !level.getBlockState(q).getCollisionShape(level, q).isEmpty();
                }) > 0) best = c;
            }
        return best;
    }

    /**
     * Fights back: it circles whoever angered it, and in its turn rears back, hissing, then dives in a straight line
     * through where they stood and climbs away. A dive that finds no one leaves it reeling, open to a blow.
     */
    private class AttackGoal extends Goal implements WindUp {
        private enum Phase { CIRCLE, REAR, DIVE, CLIMB, REEL }

        private Phase phase = Phase.CIRCLE;
        private int time, side = 1, turned;
        private net.minecraft.world.entity.LivingEntity aim;
        /** Ticks it has been ready to dive but had no turn. */
        private int waited;
        /** Where the dive goes, and the way there (unit). */
        private Vec3 spot = Vec3.ZERO, way = Vec3.ZERO;

        AttackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return state() == STATE_ANGRY && !isFalling() && getTarget() != null && getTarget().isAlive()
                    && (level().getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL || !(getTarget() instanceof Player));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public boolean windingUp() {
            return phase == Phase.REAR || phase == Phase.DIVE;
        }

        @Override
        public void start() {
            enter(Phase.CIRCLE, FlyerCombatConfig.circleTicks());
            side = random.nextBoolean() ? 1 : -1;
        }

        @Override
        public void stop() {
            done();
            phase = Phase.CIRCLE;
            getNavigation().stop();
        }

        private void enter(Phase p, int ticks) {
            phase = p;
            time = ticks;
            Wyrm.this.rear(p == Phase.REAR);
        }

        private void done() {
            Wyrm.this.rear(false);
            if (aim != null) AttackTurns.release(Wyrm.this, aim);
            aim = null;
        }

        @Override
        public void tick() {
            net.minecraft.world.entity.LivingEntity t = getTarget();
            if (t == null) return;
            if (aim != null && aim != t && phase == Phase.REAR) { // someone else struck it: it starts over
                done();
                enter(Phase.CIRCLE, FlyerCombatConfig.circleTicks() / 2);
            }
            switch (phase) {
                case CIRCLE -> circle(t);
                case REAR -> rear(t);
                case DIVE -> dive();
                case CLIMB -> {
                    fly(new Vec3(way.x * 0.5, 0.75, way.z * 0.5).normalize().scale(FlyerCombatConfig.circleSpeed()), 0.2);
                    if (--time <= 0) enter(Phase.CIRCLE, FlyerCombatConfig.circleTicks());
                }
                case REEL -> {
                    setDeltaMovement(getDeltaMovement().multiply(0.8, 0.6, 0.8));
                    if (--time <= 0) enter(Phase.CLIMB, FlyerCombatConfig.climbTicks());
                }
            }
        }

        /** Round them, a little above; straight at them first if it is far off or can't see them. */
        private void circle(net.minecraft.world.entity.LivingEntity t) {
            getLookControl().setLookAt(t, 30.0F, 30.0F);
            Vec3 heart = t.position().add(0, t.getBbHeight() * 0.5, 0), off = position().subtract(heart);
            double r = FlyerCombatConfig.circleRadius(), flat = off.horizontalDistance();
            boolean seen = hasLineOfSight(t);
            Vec3 to;
            boolean sky = seen && io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(level(), position());
            if (!seen || flat > r * 2 || sky && off.length() > r * 2.5) {
                to = heart.add(0, seen ? FlyerCombatConfig.circleHeight() : 0, 0).subtract(position());
                if (sky) {
                    // through the open air it snakes at them, fast and hard to hit
                    Vec3 on = to.normalize(), aside = Math.abs(on.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(-on.z, 0, on.x).normalize();
                    fly(on.add(aside.scale(Math.sin((tickCount + getId() * 7) * 0.35) * io.github.rowena151.endoverhaul.config.SkyLifeConfig.wyrmSkyWeave())).normalize()
                            .scale(io.github.rowena151.endoverhaul.config.SkyLifeConfig.wyrmSkyRush()), 0.5);
                    if (time > 0) time--;
                    return;
                }
            }
            else {
                Vec3 out = flat < 0.1 ? new Vec3(1, 0, 0) : new Vec3(off.x / flat, 0, off.z / flat), round = new Vec3(-out.z * side, 0, out.x * side);
                to = round.add(out.scale((r - flat) * 0.4)).add(0, (FlyerCombatConfig.circleHeight() - off.y) * 0.3, 0);
                if (turned > 0) turned--;
                else if (horizontalCollision) { // the other way round, and time to get clear of the wall
                    side = -side;
                    turned = 20;
                }
            }
            fly(to.normalize().scale(FlyerCombatConfig.circleSpeed()), 0.15);
            if (time > 0) time--;
            if (time > 0 || biteCooldown > 0 || !seen || flat > r * 1.6 || off.length() < 1.5) return;
            int lands = FlyerCombatConfig.rearTicks() + (int) (off.length() / FlyerCombatConfig.diveSpeed());
            if (!AttackTurns.claim(Wyrm.this, t, lands, waited < FlyerCombatConfig.diveWait() ? FlyerCombatConfig.diveGap() : 0)) {
                waited++;
                return;
            }
            waited = 0;
            aim = t;
            spot = heart;
            enter(Phase.REAR, FlyerCombatConfig.rearTicks());
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_REAR.get(), 1.5F, getVoicePitch());
        }

        private void rear(net.minecraft.world.entity.LivingEntity t) {
            if (time > FlyerCombatConfig.rearLock()) spot = t.position().add(0, t.getBbHeight() * 0.5, 0);
            Vec3 to = spot.subtract(position()), flat = to.multiply(1, 0, 1).normalize();
            setDeltaMovement(getDeltaMovement().scale(0.7).add(flat.scale(-0.02)).add(0, 0.012, 0)); // it draws back and up
            face(to, 20.0F);
            getLookControl().setLookAt(spot.x, spot.y, spot.z, 40.0F, 40.0F);
            // it fills its chest: the air ahead of it streams into its mouth
            if (level() instanceof ServerLevel sl) io.github.rowena151.endoverhaul.combat.Effort.inhale(sl, getRandom(), getEyePosition().add(getLookAngle().scale(getBbWidth() / 2)), getLookAngle(), 3.5, 3);
            if (--time > 0) return;
            way = to.lengthSqr() < 1.0E-4 ? new Vec3(0, -1, 0) : to.normalize();
            enter(Phase.DIVE, (int) Math.ceil((to.length() + FlyerCombatConfig.divePast()) / FlyerCombatConfig.diveSpeed()));
            playAction("lunge");
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_DIVE.get(), 1.5F, getVoicePitch());
        }

        private void dive() {
            boolean past = way.dot(spot.subtract(position())) < 0;
            Vec3 v = past ? new Vec3(way.x, Math.max(way.y, 0.15), way.z) : way; // past the spot it levels out
            setDeltaMovement(v.scale(FlyerCombatConfig.diveSpeed()));
            face(way, 40.0F);
            if (level() instanceof ServerLevel sl) io.github.rowena151.endoverhaul.combat.Effort.wash(sl, position(), getBbWidth(), 8);
            boolean fair = aim != null && aim.isAlive() && aim.level() == level();
            if (fair && getBoundingBox().inflate(FlyerCombatConfig.diveReach()).intersects(aim.getBoundingBox())) {
                boolean shield = aim.isDamageSourceBlocked(damageSources().mobAttack(Wyrm.this));
                doHurtTarget(aim);
                playSound(io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_BITE.get(), 1.2F, getVoicePitch());
                over(!shield);
            } else if (io.github.rowena151.endoverhaul.fray.Strays.touched(Wyrm.this, aim, getBoundingBox().inflate(FlyerCombatConfig.diveReach()), way, false) instanceof net.minecraft.world.entity.LivingEntity other) {
                doHurtTarget(other); // someone else was in its way
                playSound(io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_BITE.get(), 1.2F, getVoicePitch());
                over(false);
            } else if (--time <= 0 || horizontalCollision || past && verticalCollision) over(false);
        }

        private void over(boolean hit) {
            done();
            biteCooldown = EndOverhaulConfig.wyrmAttackCooldown();
            if (hit) {
                enter(Phase.CLIMB, FlyerCombatConfig.climbTicks());
                playAction("bite");
            }
            else {
                enter(Phase.REEL, FlyerCombatConfig.reelTicks());
                playAction("reel");
            }
        }

        private void fly(Vec3 v, double turn) {
            if (fromSky && v.y < 0 && getY() < io.github.rowena151.endoverhaul.config.SkyConfig.biomeBottom() + 3) v = new Vec3(v.x, 0.2, v.z);
            setDeltaMovement(getDeltaMovement().lerp(v, turn));
            if (v.horizontalDistanceSqr() > 1.0E-4) face(v, 12.0F);
        }

        private void face(Vec3 to, float most) {
            if (to.horizontalDistanceSqr() < 1.0E-4) return;
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, most));
            yBodyRot = getYRot();
        }
    }

    /** Its bite: a config amount, not an attribute (passive Wyrms have none). */
    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = target.hurt(damageSources().mobAttack(this), (float) (EndOverhaulConfig.wyrmAttackDamage() * FlyerCombatConfig.diveDamage()));
        if (hit) swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        return hit;
    }

    /** Now and then a calm Wyrm goes to find a hollow in the ground and curls up in it to rest. */
    /** Whether a Dragon Storm is over it (T14). */
    public boolean stormy(ServerLevel sl) {
        return io.github.rowena151.endoverhaul.weather.DomainWeather.kindAt(sl, getX(), getZ()) == io.github.rowena151.endoverhaul.weather.WeatherKind.DRAGON_STORM;
    }

    private class RestGoal extends Goal {
        @Nullable private BlockPos target;
        private int travel;

        RestGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isCurled()) return true;
            if (state() != STATE_CALM || hatchling || isFalling() || isLeashed() || !(level() instanceof ServerLevel sl)) return false;
            if (stormy(sl)) {
                // A Dragon Storm sends every Wyrm to hide in a nook (T14).
                if ((tickCount + getId()) % 20 != 0) return false;
            } else if ((tickCount + getId()) % EndOverhaulConfig.wyrmRestCheckTicks() != 0 || random.nextDouble() >= restChance(sl)) return false;
            target = findNook(sl);
            return target != null;
        }

        /** On the ground company makes sleepy; in the sky they are out to be seen, so a whole flight never lies down together. */
        private double restChance(ServerLevel sl) {
            if (io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(sl, position())) return EndOverhaulConfig.wyrmRestChance() * io.github.rowena151.endoverhaul.config.SkyLifeConfig.wyrmSkyRest();
            return EndOverhaulConfig.wyrmRestChance() * (sleeper() != null ? io.github.rowena151.endoverhaul.config.MobLifeConfig.wyrmRestCompany() : 1);
        }

        @Override
        public boolean canContinueToUse() {
            return isCurled() || (state() == STATE_CALM && target != null && travel < 400);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            travel = 0;
            seeking = target;
            if (target != null && !isCurled()) getNavigation().moveTo(target.getX() + 0.5, target.getY() + 1.0, target.getZ() + 0.5, 1.0);
        }

        @Override
        public void stop() {
            target = seeking = null;
        }

        @Override
        public void tick() {
            if (isCurled()) {
                // Its hollow filled in (a block placed, sand fallen): it gets up rather than lie inside it.
                if (nook != null && (tickCount + getId()) % 10 == 0 && WyrmNook.size((ox, oy, oz) -> {
                    BlockPos q = nook.offset(ox, oy, oz);
                    return !level().getBlockState(q).getCollisionShape(level(), q).isEmpty();
                }) == 0) {
                    wake();
                    return;
                }
                setDeltaMovement(Vec3.ZERO);
                if (nook != null && distanceToSqr(Vec3.atBottomCenterOf(nook)) > 0.25) moveTo(nook.getX() + 0.5, nook.getY(), nook.getZ() + 0.5, getYRot(), 0);
                if (--restTicks <= 0) {
                    if (level() instanceof ServerLevel sl && stormy(sl)) restTicks = 100; // stays hidden while the storm lasts
                    else wake();
                } else rest();
                return;
            }
            if (target == null) return;
            travel++;
            Vec3 c = Vec3.atBottomCenterOf(target);
            if (distanceToSqr(c) < 2.0) {
                int lo = EndOverhaulConfig.wyrmRestMinTicks(), hi = Math.max(lo, EndOverhaulConfig.wyrmRestMaxTicks());
                curlUp(target, lo + random.nextInt(hi - lo + 1));
                target = seeking = null;
            } else if (getNavigation().isDone()) {
                // The last stretch straight down into the hollow, where the path ends above it.
                Vec3 to = c.subtract(position());
                setDeltaMovement(to.scale(0.12));
            }
        }
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    /** Hisses at something it won't have here, mouth wide. */
    public void scold() {
        playAction("anger");
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_REAR.get(), 1.8F, getVoicePitch() * 1.1F);
    }

    private void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, anim);
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && source.getEntity() instanceof Player p && level() instanceof ServerLevel sl) io.github.rowena151.endoverhaul.skylife.Skein.struck(sl, this, p);
        if (hit && isAlive()) {
            if (isCurled()) wake(); // anything that hurts it in its nook wakes it
            if (source.getEntity() instanceof net.minecraft.world.entity.LivingEntity by && by != this) provoke(by);
            if (state() != STATE_WARNING && !WindUp.of(this)) playAction("hurt");
        }
        return hit;
    }
    private static final EntityDataAccessor<Boolean> DATA_FALLING = SynchedEntityData.defineId(Wyrm.class, EntityDataSerializers.BOOLEAN);

    private int shedTicks = -1, burstCooldown, fallTicks;
    /** A hatchling ({@link WyrmEggBlock}): small, it coils round {@link #home} until it grows up. */
    private boolean hatchling;
    /** Hatched from an egg a player set down: kept, homed on the egg's spot for life ({@link io.github.rowena151.endoverhaul.config.WyrmConfig}). */
    private boolean tended;
    /** Game time from which a tended Wyrm sheds for Breath Gel again. */
    private long gelReadyAt;
    private int growTicks;
    @Nullable
    private BlockPos home;
    /** Where and until when its last nest search found no large tree ({@link WyrmNests#tryLay}); not saved. */
    @Nullable
    BlockPos noTreeFrom;
    long noTreeUntil;

    public Wyrm(EntityType<? extends Wyrm> type, Level level) {
        super(type, level);
        xpReward = EndOverhaulConfig.wyrmXp(); // wyrms.xp
        moveControl = new FlyingMoveControl(this, 6, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.MOVEMENT_SPEED, 0.15)
                .add(Attributes.FLYING_SPEED, 0.15).add(Attributes.FOLLOW_RANGE, 24.0);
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
        goalSelector.addGoal(1, new AttackGoal());
        goalSelector.addGoal(2, new RestGoal());
        goalSelector.addGoal(2, new CoilGoal());
        welcome = new io.github.rowena151.endoverhaul.alive.WyrmRounds.WelcomeGoal(this); // no initializer: goals are registered before a field's would run
        goalSelector.addGoal(2, welcome);
        goalSelector.addGoal(2, new io.github.rowena151.endoverhaul.alive.WyrmRounds.DanceGoal(this));
        goalSelector.addGoal(2, new io.github.rowena151.endoverhaul.skylife.BroodWatch(this));
        goalSelector.addGoal(3, new DriftGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F) {
            @Override
            public boolean canUse() {
                return !isFalling() && !isCurled() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !isCurled() && super.canContinueToUse();
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_FALLING, false);
        b.define(DATA_STATE, STATE_CALM);
        b.define(DATA_REARING, false);
    }

    @Override
    public boolean isFlying() {
        return !isFalling();
    }

    public boolean isFalling() {
        return entityData.get(DATA_FALLING);
    }

    /** Gravity takes a falling Wyrm (FlyingMoveControl would otherwise switch it back off). */
    @Override
    public boolean isNoGravity() {
        return !isFalling() && super.isNoGravity();
    }

    // ---- hatchlings ----

    public boolean isHatchling() {
        return hatchling;
    }

    /** A hatchling with its tree at {@code home}, grown up in {@code wyrmEggs.hatchlingGrowTicks}; false grows it up at once. */
    public void setHatchling(boolean h, @Nullable BlockPos home) {
        hatchling = h;
        growTicks = h ? EndOverhaulConfig.wyrmHatchlingGrowTicks() : 0;
        this.home = h ? home : null;
        var scale = getAttribute(Attributes.SCALE);
        if (scale != null) scale.setBaseValue(h ? EndOverhaulConfig.wyrmHatchlingScale() : 1.0);
        refreshDimensions(); // at once, not on its next tick
    }

    @Nullable
    public BlockPos home() {
        return home;
    }

    /** What two tended ones are fed to lay an egg (Rowen 2026-12-25). */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> BREEDS_ON =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, io.github.rowena151.endoverhaul.EndOverhaul.id("wyrm_breeding_food"));
    /** Ticks a tended one still courts, and the game time from which it takes that food again. */
    int courting, courted;
    private int declinesAgain;
    long courtsAgain;

    public boolean isTended() {
        return tended;
    }

    /** Makes it a tended Wyrm homed on {@code home} (its egg's spot): kept for good. */
    public void setTended(BlockPos home) {
        tended = true;
        this.home = home.immutable();
        setPersistenceRequired();
    }

    /** A grown tended Wyrm led somewhere on a lead and let go there makes that its new home. */
    @Override
    public void dropLeash(boolean broadcastPacket, boolean dropItem) {
        boolean was = isLeashed();
        super.dropLeash(broadcastPacket, dropItem);
        if (was && tended && !hatchling && !level().isClientSide) home = blockPosition();
    }

    /**
     * A tended, grown Wyrm fed Breath Gel sheds a scale at once, at most once in {@code tendedWyrms.gelShedCooldownTicks};
     * fed sooner (or a wild one, or a hatchling) it takes nothing.
     */
    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(BREEDS_ON) && isAlive() && !isFalling() && io.github.rowena151.endoverhaul.config.FamilyConfig.wyrmCrowd() > 0) {
            if (!(level() instanceof ServerLevel sl)) return net.minecraft.world.InteractionResult.CONSUME;
            String no = WyrmNests.refusal(sl, this);
            if (no != null) {
                long rests = Math.max(0, courtsAgain - sl.getGameTime());
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endoverhaul.family." + no, getName(), (rests + 1199) / 1200), true);
                if (tickCount >= declinesAgain) {
                    declinesAgain = tickCount + 20;
                    playAmbientSound();
                }
                return net.minecraft.world.InteractionResult.CONSUME;
            }
            if (WyrmNests.court(sl, this)) held.consume(1, player);
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        if (!held.is(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get()) || !tended || hatchling || isFalling())
            return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel sl) feedGel(sl, player, held);
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Feeds it one Breath Gel from {@code food}; true if it shed a scale for it. Public for tests. */
    public boolean feedGel(ServerLevel level, Player by, ItemStack food) {
        if (!tended || hatchling) return false;
        long now = level.getGameTime();
        if (now < gelReadyAt) {
            level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + getBbHeight(), getZ(), 4, 0.2, 0.1, 0.2, 0.0);
            return false;
        }
        food.consume(1, by);
        gelReadyAt = now + io.github.rowena151.endoverhaul.config.WyrmConfig.gelShedCooldownTicks();
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 2, 0.3, 0.2, 0.3, 0.0);
        shed(level);
        io.github.rowena151.endoverhaul.ModAdvancements.moment(by, io.github.rowena151.endoverhaul.advancement.Moment.TENDED_WYRM_FED);
        return true;
    }

    public int growTicks() {
        return growTicks;
    }

    /** Sets the ticks until a hatchling grows up (tests). */
    public void setGrowTicks(int ticks) {
        growTicks = ticks;
    }

    // ---- shedding ----

    private int nextShed() {
        int lo = EndOverhaulConfig.wyrmShedMin(), hi = Math.max(lo, EndOverhaulConfig.wyrmShedMax());
        int t = lo + random.nextInt(hi - lo + 1);
        return tended ? Math.max(20, (int) Math.round(t * io.github.rowena151.endoverhaul.config.WyrmConfig.shedShare())) : t;
    }

    /** Sheds one Wyrm Scale (which crafts into Phantom Membrane), let go a little below the body to drift down. Public for tests. */
    public void shed(ServerLevel level) {
        var item = new net.minecraft.world.entity.item.ItemEntity(level, getX(), getY() - 0.3, getZ(), new ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.WYRM_SCALE.get()));
        item.setDeltaMovement((random.nextDouble() - 0.5) * 0.1, -0.02, (random.nextDouble() - 0.5) * 0.1);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
        level.playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_SHED.get(), SoundSource.NEUTRAL, 0.6F, 1.0F);
        playAction("shed");
    }

    public int shedTicks() {
        return shedTicks;
    }

    /** Sets the ticks to the next shed scale (tests). */
    public void setShedTicks(int ticks) {
        shedTicks = ticks;
    }

    // ---- the defensive burst ----

    /** The player close enough to set off a burst, or null. */
    @Nullable
    private Player crowding(ServerLevel level) {
        double r = EndOverhaulConfig.wyrmBurstRange();
        Player p = level.getNearestPlayer(getX(), getY(), getZ(), r + getBbWidth() / 2, e -> e instanceof Player pl && !pl.isSpectator() && !pl.getAbilities().instabuild);
        return p;
    }

    /** A harmless burst of breath that pushes {@code from} away, then the Wyrm moves off. Public for tests. */
    public void burst(ServerLevel level, Player from) {
        burstCooldown = EndOverhaulConfig.wyrmBurstCooldown();
        playAction("burst");
        level.sendParticles(ParticleTypes.DRAGON_BREATH, getX(), getY() + getBbHeight() / 2, getZ(), 60, 0.8, 0.6, 0.8, 0.04);
        level.playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_SPIT.get(), SoundSource.NEUTRAL, 0.6F, 1.0F);
        Vec3 away = from.position().subtract(position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
        away = away.normalize();
        double push = EndOverhaulConfig.wyrmBurstPush();
        // Pushed only when standing, not sneaking, with ground where the push lands: someone bridging, pillaring, gliding or
        // at an island's edge is never shoved off it (and a mid-air push would replace their own momentum).
        int lx = Mth.floor(from.getX() + away.x * 3), lz = Mth.floor(from.getZ() + away.z * 3);
        boolean footing = from.onGround() && !from.isShiftKeyDown() && level.hasChunk(lx >> 4, lz >> 4)
                && io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, lx, lz) >= from.getY() - 2;
        if (footing) {
            from.push(away.x * push, 0.35, away.z * push);
            from.hurtMarked = true; // send the push to the client: no damage
        }
        // Reposition: away from the player and up, but never out over the void or the tear ocean (then only up).
        double d = 12 + random.nextInt(6);
        double tx = getX() - away.x * d, tz = getZ() - away.z * d;
        if (!overLand(level, tx, tz)) {
            tx = getX();
            tz = getZ();
        }
        getNavigation().moveTo(tx, getY() + 3 + random.nextInt(4), tz, 1.6);
    }

    /** Whether there is land there, not the void or the tear ocean. */
    private static boolean overLand(ServerLevel level, double x, double z) {
        return level.hasChunk(Mth.floor(x) >> 4, Mth.floor(z) >> 4)
                && (level.dimension() != Level.END || io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) > Math.max(level.getMinBuildHeight(), 0) + 1);
    }

    public int burstCooldown() {
        return burstCooldown;
    }

    // ---- falling (its fate in a dead domain) ----

    /** Its fate outside a living domain: the breath that held it up is gone, and it drops from the sky. */
    public void fall() {
        if (isFalling()) return;
        if (state() != STATE_CALM) calmDown(); // no will left: no anger, no rest
        entityData.set(DATA_FALLING, true);
        setNoAi(false); // a NoAI mob doesn't move at all; a falling Wyrm has no will left anyway
        getNavigation().stop();
        fallTicks = 0;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            calls.tick();
            grounded = onGround() ? grounded + 1 : 0;
        }
        // Growing up runs on its own clock (a NoAI hatchling grows too): then it leaves its tree and joins the adults.
        // A tended one keeps its egg's spot as its home for life.
        if (hatchling && !level().isClientSide && --growTicks <= 0) {
            BlockPos keep = home;
            setHatchling(false, null);
            if (tended && keep != null) home = keep;
        }
        // The fall runs whatever the AI (a NoAI Wyrm falls too): on the ground, or after ten seconds of void, it dies
        // where it lands and its last scales scatter.
        if (isFalling() && isAlive() && level() instanceof ServerLevel sl && (onGround() || isInLiquid() || ++fallTicks > 200)) {
            if (onGround() || isInLiquid()) for (int i = 0, n = 1 + random.nextInt(2); i < n; i++) shed(sl);
            kill();
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        welcome.watch();
        squeezeOut();
        io.github.rowena151.endoverhaul.alive.antic.GreatAntics.meet(this);
        if (isFalling()) {
            getNavigation().stop();
            return;
        }
        if (biteCooldown > 0) biteCooldown--;
        switch (state()) {
            case STATE_WARNING -> {
                getNavigation().stop();
                setDeltaMovement(getDeltaMovement().scale(0.5));
                if (angeredBy != null) getLookControl().setLookAt(angeredBy, 30.0F, 30.0F);
                if (--angerTicks <= 0) turnAngry();
                return;
            }
            case STATE_ANGRY -> {
                net.minecraft.world.entity.LivingEntity t = getTarget();
                if (--aggroTicks <= 0 || t == null || !t.isAlive() || t.level() != level() || distanceToSqr(t) > Mth.square(giveUp())
                        || fromSky && t.getY() < io.github.rowena151.endoverhaul.config.SkyConfig.biomeBottom()
                        || (t instanceof Player pl && (pl.isSpectator() || pl.getAbilities().instabuild))) done(t);
                return;
            }
            default -> {}
        }
        if (burstCooldown > 0) burstCooldown--;
        else if (!isCurled() && !tended && tickCount % 5 == 0) { // a tended Wyrm knows people: it pushes no one off
            Player p = crowding(sl);
            if (p != null) burst(sl, p);
        }
        if (hatchling) return; // too young to shed or nest
        if (courting > 0) WyrmNests.courts(sl, this);
        if (!tended && (tickCount + getId()) % EndOverhaulConfig.wyrmEggCheckTicks() == 0) WyrmNests.tryLay(sl, this, false);
        if (shedTicks < 0) shedTicks = nextShed();
        // Checked once a second: the timer only runs while it is nourished and awake (the shed clip would straighten a
        // curled body in its nook).
        if (!isCurled() && (tickCount % 20 == 0 || shedTicks <= 20) && io.github.rowena151.endoverhaul.skylife.SkyHold.holds(sl, position())) {
            shedTicks -= shedTicks <= 20 ? 1 : 20;
            if (shedTicks <= 0) {
                shed(sl);
                shedTicks = nextShed();
            }
        }
    }

    /** A spot at the side of the nearest wild Elder Wyrm about, on the side it is on and where that one will be in two seconds, at most {@code far} off; null without one, or with no room there. */
    @Nullable
    public Vec3 besideElder(ServerLevel sl, double far) {
        var elder = sl.getEntitiesOfClass(io.github.rowena151.endoverhaul.elder.ElderWyrm.class, getBoundingBox().inflate(far * 2), e -> e.isAlive() && !e.isTame() && !e.isVehicle())
                .stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (elder == null) return null;
        Vec3 side = position().subtract(elder.position()).multiply(1, 0, 1);
        side = side.lengthSqr() < 1 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 to = elder.position().add(elder.getDeltaMovement().multiply(1, 0, 1).scale(40)).add(side.scale(4.5 + random.nextDouble() * 4)).add(0, random.nextInt(5) - 2, 0).subtract(position());
        Vec3 t = position().add(to.length() > far ? to.scale(far / to.length()) : to);
        return sl.isPositionEntityTicking(BlockPos.containing(t)) && sl.noCollision(this, getBoundingBox().move(t.subtract(position()))) ? t : null;
    }

    /**
     * Drifts at mid-height over land, toward breath when there is some near: inside an active domain or a Heart's zone
     * when it is in one, never out over the void or the tear ocean.
     */
    private class DriftGoal extends Goal {
        private Vec3 target;
        private boolean swooping;

        DriftGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isFalling() || hatchling || state() != STATE_CALM || !getNavigation().isDone()
                    || random.nextInt(io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(level(), position())
                            ? io.github.rowena151.endoverhaul.config.SkyLifeConfig.wyrmDriftOdds() : 40) != 0) return false;
            swooping = false;
            target = pick();
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !isFalling() && state() == STATE_CALM && !getNavigation().isDone();
        }

        @Override
        public void start() {
            boolean sky = io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(level(), position());
            getNavigation().moveTo(target.x, target.y, target.z, sky ? io.github.rowena151.endoverhaul.config.SkyLifeConfig.wyrmSkySpeed() : swooping ? 1.7 : 1.0);
        }

        @Nullable
        private Vec3 pick() {
            if (!(level() instanceof ServerLevel sl)) return null;
            // A tended Wyrm drifts round its home (its egg's spot), never off after breath.
            boolean homed = tended && home != null;
            if (homed ? io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(sl, Vec3.atCenterOf(home)) : io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(sl, position())) {
                // In the sky (docs/22) it needs no land under it: off through the open air, up there to stay (a tended one round its home).
                Vec3 from = homed ? Vec3.atCenterOf(home).add(0, 6, 0) : position();
                double lo = homed ? 0 : 6, far = homed ? io.github.rowena151.endoverhaul.config.WyrmConfig.homeRange() : io.github.rowena151.endoverhaul.config.SkyLifeConfig.wyrmSkyReach();
                // an elder of its kind goes by: it falls in beside it
                if (!homed && random.nextDouble() < io.github.rowena151.endoverhaul.config.SkyLifeConfig.elderTrain()) {
                    Vec3 t = besideElder(sl, far);
                    if (t != null && t.y >= io.github.rowena151.endoverhaul.skylife.SkyHold.clampY(t.y)) return t; // never down out of the sky after it
                }
                // it plays at hunting: after a skyfish, which gets away
                if (!homed && random.nextDouble() < io.github.rowena151.endoverhaul.config.SkyLifeConfig.wyrmChaseChance()) {
                    var fish = sl.getEntitiesOfClass(io.github.rowena151.endoverhaul.skylife.Skyfish.class, getBoundingBox().inflate(far), f -> f.isAlive() && !f.isPassenger() && hasLineOfSight(f));
                    if (!fish.isEmpty()) {
                        Vec3 t = fish.get(random.nextInt(fish.size())).position();
                        if (sl.isPositionEntityTicking(BlockPos.containing(t)) && sl.noCollision(Wyrm.this, getBoundingBox().move(t.subtract(position())))) return t;
                    }
                }
                // it takes an Eggshell Knucklebone for one of the brood
                if (!homed && random.nextDouble() < io.github.rowena151.endoverhaul.config.VariantConfig.EGG_DRAW.get()) {
                    var eggs = sl.getEntitiesOfClass(io.github.rowena151.endoverhaul.variant.EggshellKnucklebone.class, getBoundingBox().inflate(far), k -> k.inEgg() && hasLineOfSight(k));
                    if (!eggs.isEmpty()) {
                        double a = random.nextDouble() * Math.PI * 2;
                        Vec3 t = eggs.get(random.nextInt(eggs.size())).position().add(Math.cos(a) * 5, 2.5 + random.nextInt(4), Math.sin(a) * 5);
                        if (sl.isPositionEntityTicking(BlockPos.containing(t)) && sl.noCollision(Wyrm.this, getBoundingBox().move(t.subtract(position())))) return t;
                    }
                }
                // the brood draws them: now and then the next drift is round the nearest brood rock
                if (!homed && random.nextDouble() < io.github.rowena151.endoverhaul.config.SkyLifeConfig.broodDrawChance()) {
                    int[] brood = io.github.rowena151.endoverhaul.skylayer.SkyLayout.broodNear(io.github.rowena151.endoverhaul.lattice.EndLattice.forSeed(sl.getSeed()),
                            io.github.rowena151.endoverhaul.config.SkyConfig.layout(), getX(), getZ());
                    if (brood != null) {
                        double a = random.nextDouble() * Math.PI * 2;
                        Vec3 to = new Vec3(brood[0] + Math.cos(a) * (brood[3] + 5), brood[1] + 3 + random.nextInt(7), brood[2] + Math.sin(a) * (brood[3] + 5)).subtract(from);
                        Vec3 t = from.add(to.length() > far ? to.scale(far / to.length()) : to);
                        t = new Vec3(t.x, io.github.rowena151.endoverhaul.skylife.SkyHold.clampY(t.y), t.z);
                        if (sl.isPositionEntityTicking(BlockPos.containing(t)) && sl.noCollision(Wyrm.this, getBoundingBox().move(t.subtract(position())))) return t;
                    }
                }
                for (int i = 0; i < 6; i++) {
                    double a = random.nextDouble() * Math.PI * 2, d = lo + random.nextDouble() * Math.max(0, far - lo);
                    Vec3 t = new Vec3(from.x + Math.cos(a) * d, io.github.rowena151.endoverhaul.skylife.SkyHold.clampY(from.y + random.nextInt(13) - 6), from.z + Math.sin(a) * d);
                    // never out where nothing ticks: it would hang there, frozen
                    if (sl.isPositionEntityTicking(BlockPos.containing(t)) && sl.noCollision(Wyrm.this, getBoundingBox().move(t.subtract(position())))) return t;
                }
                return null;
            }
            boolean nourished = BreathGrazer.nourishing(sl, position());
            // Breath first: a cloud within reach pulls it, and it hangs a few blocks over it.
            if (!homed && nourished && random.nextInt(3) == 0) {
                AreaEffectCloud c = Breath.nearby(sl, blockPosition(), EndOverhaulConfig.wyrmSeekRange()).stream()
                        .min(java.util.Comparator.comparingDouble(Wyrm.this::distanceToSqr)).orElse(null);
                if (c != null) return new Vec3(c.getX() + random.nextInt(7) - 3, c.getY() + 3 + random.nextInt(4), c.getZ() + random.nextInt(7) - 3);
            }
            for (int i = 0; i < 8; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                double d = homed ? random.nextDouble() * io.github.rowena151.endoverhaul.config.WyrmConfig.homeRange() : 6 + random.nextDouble() * 14;
                double cx = homed ? home.getX() + 0.5 : getX(), cz = homed ? home.getZ() + 0.5 : getZ();
                int x = Mth.floor(cx + Math.cos(a) * d), z = Mth.floor(cz + Math.sin(a) * d);
                if (!sl.hasChunk(x >> 4, z >> 4)) continue;
                int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(sl, Heightmap.Types.MOTION_BLOCKING, x, z);
                if (ground <= Math.max(sl.getMinBuildHeight(), 0) + 1 && sl.dimension() == Level.END) continue;
                if (nourished && !BreathGrazer.nourishing(sl, new Vec3(x, getY(), z))) continue;
                int lo = EndOverhaulConfig.wyrmHeightMin(), hi = Math.max(lo, EndOverhaulConfig.wyrmHeightMax());
                // Now and then a swoop: down low and fast (the next drift climbs back up).
                swooping = random.nextDouble() < EndOverhaulConfig.wyrmSwoopChance();
                if (swooping) return new Vec3(x + 0.5, ground + 3 + random.nextInt(3), z + 0.5);
                return new Vec3(x + 0.5, ground + lo + random.nextInt(hi - lo + 1), z + 0.5);
            }
            return null;
        }
    }

    /** A hatchling coils round the crown of its tree, never more than {@code hatchlingLeash} from it. */
    private class CoilGoal extends Goal {
        private Vec3 target;

        CoilGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!hatchling || home == null || isFalling()) return false;
            boolean strayed = distanceToSqr(Vec3.atCenterOf(home)) > (double) leash() * leash();
            if (!strayed && (!getNavigation().isDone() || random.nextInt(20) != 0)) return false;
            double a = random.nextDouble() * Math.PI * 2, d = 1.5 + random.nextDouble() * Math.max(0.5, leash() - 2.5);
            target = new Vec3(home.getX() + 0.5 + Math.cos(a) * d, home.getY() + random.nextInt(5), home.getZ() + 0.5 + Math.sin(a) * d);
            return true;
        }

        private int leash() {
            return EndOverhaulConfig.wyrmHatchlingLeash();
        }

        @Override
        public boolean canContinueToUse() {
            return hatchling && !isFalling() && !getNavigation().isDone();
        }

        @Override
        public void start() {
            getNavigation().moveTo(target.x, target.y, target.z, 0.8);
        }
    }

    // ---- ethereal ----

    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && (isPersistenceRequired() || requiresCustomPersistence() || hasCustomName() || isLeashed());
    }

    /** A hatchling stays with its tree (the sign of an old, healthy domain) until it grows up and goes ethereal. */
    @Override
    public boolean requiresCustomPersistence() {
        return hatchling || super.requiresCustomPersistence();
    }

    /** Its box is its shoulders' only: by that it would go out, six blocks long, at 96 blocks in a clear sky. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double far = io.github.rowena151.endoverhaul.config.SkyLifeConfig.wyrmSeenFrom() * getViewScale();
        return distance < far * far;
    }

    /**
     * In the sky only once it is far off: vanilla's chance to go from 32 blocks on would take it out of clear air before a player's
     * eyes. Over the ground that chance stays: {@link WyrmSpawner} counts those near by only, and they would pile up.
     */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return !hasCustomName() && !isLeashed() && (distance > 128 * 128 || !io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(level(), position()));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ShedTicks", shedTicks);
        tag.putBoolean("Falling", isFalling());
        if (squeezing > 0) tag.putInt("Squeezing", squeezing);
        if (isCurled() && nook != null) {
            tag.putLong("Nook", nook.asLong());
            tag.putInt("RestTicks", restTicks);
        }
        if (hatchling) tag.putInt("GrowTicks", growTicks);
        if ((hatchling || tended) && home != null) tag.putLong("Home", home.asLong());
        if (tended) tag.putBoolean("Tended", true);
        if (courtsAgain > 0) tag.putLong("CourtsAgain", courtsAgain);
        if (gelReadyAt != 0) tag.putLong("GelReadyAt", gelReadyAt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("ShedTicks")) shedTicks = tag.getInt("ShedTicks");
        if (tag.getBoolean("Falling")) entityData.set(DATA_FALLING, true);
        squeezing = tag.getInt("Squeezing");
        if (tag.contains("Nook")) {
            nook = BlockPos.of(tag.getLong("Nook"));
            restTicks = Math.max(1, tag.getInt("RestTicks"));
            setState(STATE_CURLED);
        }
        hatchling = tag.contains("GrowTicks");
        growTicks = hatchling ? Math.max(1, tag.getInt("GrowTicks")) : 0;
        tended = tag.getBoolean("Tended");
        courtsAgain = tag.getLong("CourtsAgain");
        home = (hatchling || tended) && tag.contains("Home") ? BlockPos.of(tag.getLong("Home")) : null;
        gelReadyAt = tag.getLong("GelReadyAt");
    }

    // ---- body ----

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos) {}

    @Override
    protected SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.WYRM_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return 1.0F + (random.nextFloat() - 0.5F) * 0.2F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.3F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    /** Ticks it lies dying: long enough for its death animation (2.9 s), not vanilla's one second. */
    private static final int DEATH_TICKS = 58;
    private final DyingFall dying = new DyingFall();

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        io.github.rowena151.endoverhaul.skylife.SkyHold.loot(this, () -> super.dropAllDeathLoot(level, source));
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (!level().isClientSide && !isRemoved() && dying.tick(this, DEATH_TICKS)) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }
}
