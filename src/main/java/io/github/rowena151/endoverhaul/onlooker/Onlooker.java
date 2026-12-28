package io.github.rowena151.endoverhaul.onlooker;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.OnlookerConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.hollow.Hollow;
import io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem;
import io.github.rowena151.endoverhaul.registry.ModOnlookers;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Onlooker (docs/19): one eye about two blocks across, a violet iris, a pupil that is a hole into the void, no body,
 * a trail of fading lines behind it and a lid that never closes. The Onlookers make the End's Hoard Crystals (Rowen
 * 2026-12-23): they sweep down onto sculk and draw XP out of it (never a block of it), glow green while they carry it,
 * and set it into stone by a First's well ({@link CrystalBeds}).
 * <ul>
 * <li>A few belong to each well's crystal bed, are saved with the world and guard it: mine the bed in their sight, or hit
 * one, and every one that sees you closes its pupil, drags dust into it and fires ({@link #provoke}). The beam trails a
 * step behind a runner, stops at rock and at a raised shield, and pulls levels out before it hurts. What it pulls out
 * goes into a stone of its own ({@link KeptXp}).</li>
 * <li>The rest drift over the Wastes, in the Hushed Shoals and in the sky's flocks. A full one makes for the nearest well:
 * follow it.</li>
 * <li>Die within the sight of any and your whole bar is set into a stone where you fell.</li>
 * <li>It looks at the player it watches; when something hostile comes within {@code warnRange} of them it looks at
 * that instead (the warning). Endermen it sees turn and walk away. Stray orbs with no player near drift up into it; hit,
 * it spills a quarter and blinks away; killed, the rest pours out. A wild one shadows a Hollow ahead of any player.</li>
 * </ul>
 * Ethereal: a wild one is not saved and fades when nobody is near. One of a bed, a named or leashed one, one made to persist,
 * and any that has gathered XP ({@link #keepsXp}) is saved and stays, until that XP is out of it again. So that those do not
 * pile up, the one with the least of a crowd puts its XP into a stone ({@link #crowd}).
 */
public class Onlooker extends PathfinderMob implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, io.github.rowena151.endoverhaul.alive.Manners.Mannered {
    /** What it is doing, synced for its clips. */
    public static final byte IDLE = 0, WATCH = 1, WARN = 2, DRAW = 3, PAY = 4, SHADOW = 5, AIM = 6, BEAM = 7;
    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(Onlooker.class, EntityDataSerializers.BYTE);
    /** Whether it carries enough XP to fill a crystal: it glows green. */
    private static final EntityDataAccessor<Boolean> FULL = SynchedEntityData.defineId(Onlooker.class, EntityDataSerializers.BOOLEAN);
    /** Where its beam ends while it fires (state {@link #BEAM}). */
    private static final EntityDataAccessor<org.joml.Vector3f> BEAM_END = SynchedEntityData.defineId(Onlooker.class, EntityDataSerializers.VECTOR3);

    public Onlooker(EntityType<? extends Onlooker> type, Level level) {
        super(type, level);
        setNoGravity(true);
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null && hp.getBaseValue() != OnlookerConfig.health()) {
            hp.setBaseValue(OnlookerConfig.health());
            setHealth(getMaxHealth());
        }
        xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.1).add(Attributes.FLYING_SPEED, 0.1)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STATE, IDLE);
        b.define(FULL, false);
        b.define(BEAM_END, new org.joml.Vector3f());
    }

    public byte state() {
        return entityData.get(STATE);
    }

    public boolean full() {
        return entityData.get(FULL);
    }

    /** Where its beam ends now; null while it does not fire. */
    @Nullable
    public Vec3 beamEnd() {
        return state() == BEAM ? new Vec3(entityData.get(BEAM_END)) : null;
    }

    /** Client: where its beam ends now, eased from tick to tick; null while it does not fire. */
    @Nullable
    public Vec3 shownBeam(float partialTick) {
        return beamNow == null || beamWas == null ? null : beamWas.lerp(beamNow, partialTick);
    }

    @Nullable
    private Vec3 beamWas, beamNow;

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        beamWas = beamNow;
        beamNow = beamEnd();
        if (beamWas == null) beamWas = beamNow;
        if (full() && tickCount % 4 == 0) // what it carries seeps out behind it: a trail to follow
            level().addParticle(ParticleTypes.HAPPY_VILLAGER, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0, 0);
    }

    private void setState(byte s) {
        if (state() != s) entityData.set(STATE, s);
    }

    // ---- body: it floats, never falls, never takes fall damage ----

    /** It hangs in the air whatever /summon or a save says (constructor settings are overwritten by NBT). */
    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos) {}

    /** A drifting eye is not crushed by walls or crowds and does not drown. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)
            || source.is(net.minecraft.world.damagesource.DamageTypes.CRAMMING)
            || source.is(net.minecraft.world.damagesource.DamageTypes.DROWN)
            || super.isInvulnerableTo(source);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** It is all eye: the body turns with the look, so the whole eye faces what it watches. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                yBodyRot = yHeadRot;
                yBodyRotO = yHeadRotO;
            }
        };
    }

    @Override
    public int getMaxHeadYRot() {
        return 180;
    }

    /** A blow is carrying it off: it does not steer. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || io.github.rowena151.endoverhaul.anim.Floored.carried(this);
    }

    /** It drifts by its own steering ({@link #steer}): velocity straight into the air, with drag. */
    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
            calculateEntityAnimation(false);
            return;
        }
        super.travel(input);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
        return true; // it hangs in the open sky: no light or ground rule
    }

    // ---- what it does, every tick (NoAI or not: looking is not an AI goal) ----

    /** The player it watches, a Hollow it shadows, and the threat it is looking at instead; null when none. */
    @Nullable
    private Entity focus, lookAt;
    @Nullable
    private Hollow hollow;
    /** What it is busy with (a state) for how many more ticks, and where it looks meanwhile (null: at what it watches). */
    private byte busy;
    private int busyFor;
    @Nullable
    private Vec3 busyAt;

    private void busy(byte state, int ticks, @Nullable Vec3 at) {
        busy = state;
        busyFor = ticks;
        busyAt = at;
        setState(state);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive()) return;
        manners.tick(sl);
        long now = sl.getGameTime();
        int phase = (int) ((now + getId()) % 20);
        if (phase == 0 || (hollow != null && !hollow.isAlive())) hollow = findHollow(sl);
        if (phase == 0 && skyHome != null) passer = passing(sl);
        if (phase % 5 == 0 || (focus != null && !focus.isAlive())) chooseFocus(sl);
        if (busyFor > 0 && busyAt != null) turnTo(busyAt);
        else if (heard != null && now >= heardFrom && hollow == null && state() != WARN) turnTo(heard);
        else if (regarding()) turnTo(regards);
        else turnToward(lookAt);
        if (now > heardUntil) heard = null;
        if ((now + getId()) % Math.max(1, OnlookerConfig.strayCheckTicks()) == 0) gatherStray(sl);
        if ((now + getId()) % Math.max(1, OnlookerConfig.endermanCheckTicks()) == 0) turnEndermenAway(sl);
        if (busyFor > 0) busyFor--;
        else setState(lookAt == null ? IDLE : hollow != null && lookAt == hollow ? SHADOW : lookAt == focus ? WATCH : WARN);
    }

    /** Something it has gone to look at for itself (alive/antic), where from, and how many ticks it has been at it. */
    private Vec3 regards = Vec3.ZERO, regardsFrom = Vec3.ZERO;
    private int regardsUntil = -1, regarded;

    /** It goes to {@code from} and looks at {@code at}, for as long as this is asked every tick. Returns the ticks it has been there, 0 on the way. */
    public int regard(Vec3 at, Vec3 from, boolean begin) {
        if (tickCount > regardsUntil) regarded = 0;
        regards = at;
        regardsFrom = from;
        regardsUntil = tickCount + 2;
        if (regarded > 0 || begin || from.distanceToSqr(position()) < 0.25) regarded++;
        return regarded;
    }

    /** Ticks it has been at that. */
    public int studied() {
        return tickCount > regardsUntil ? 0 : regarded;
    }

    private boolean regarding() {
        return tickCount <= regardsUntil && calm();
    }

    /** Nothing it ought to be at: no sculk under it, no stone to fill, nowhere to be. */
    public boolean atLeisure() {
        return calm() && sculk == null && seeking == null && !feeding() && !angry();
    }

    /** A dragon or an Elder Wyrm going by its flock: all of its eyes go with it. */
    @Nullable
    private Entity passer;

    @Nullable
    private Entity passing(ServerLevel level) {
        double r = io.github.rowena151.endoverhaul.config.SkyMeetingsConfig.eyesRange();
        if (r <= 0) return null;
        Entity best = null;
        for (Mob m : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(r), m -> m.isAlive() && (m instanceof io.github.rowena151.endoverhaul.skylife.SkyDragon || m instanceof io.github.rowena151.endoverhaul.elder.ElderWyrm)))
            if (best == null || m.distanceToSqr(this) < best.distanceToSqr(this)) best = m;
        return best;
    }

    /** Where a noise came from, and from when until when it looks there (alive/). */
    @Nullable
    private Vec3 heard;
    private long heardFrom, heardUntil;

    /** Every eye within {@code r} of a noise turns to it, the near ones first. Returns how many. */
    public static int hear(ServerLevel level, Vec3 at, double r, int ticks) {
        return hear(level, at, r, ticks, false);
    }

    /** The same; with {@code over} also those already turned to an earlier noise. */
    public static int hear(ServerLevel level, Vec3 at, double r, int ticks, boolean over) {
        int n = 0;
        for (Onlooker o : level.getEntitiesOfClass(Onlooker.class, AABB.ofSize(at, r * 2, r * 2, r * 2), o -> (over || o.heard == null) && o.isAlive() && o.distanceToSqr(at) <= r * r)) {
            o.heard = at;
            o.heardFrom = level.getGameTime() + (long) (Math.sqrt(o.distanceToSqr(at)) * 0.5);
            o.heardUntil = o.heardFrom + ticks;
            n++;
        }
        return n;
    }

    /** The Hollow within hollowRange it shadows, the nearest; null if none. */
    @Nullable
    private Hollow findHollow(ServerLevel level) {
        int r = OnlookerConfig.hollowRange();
        if (r <= 0 || bed != null) return null; // an eye with a bed keeps to it
        Hollow best = null;
        double bestSq = (double) r * r;
        for (Hollow h : level.getEntitiesOfClass(Hollow.class, getBoundingBox().inflate(r), Hollow::isAlive)) {
            double d = h.distanceToSqr(this);
            if (d < bestSq) {
                best = h;
                bestSq = d;
            }
        }
        return best;
    }

    /**
     * Picks what it watches and what it looks at: a Hollow first; else the nearest player within watchRange, or (the
     * warning) the nearest hostile creature within warnRange of them. Public for tests.
     */
    public void chooseFocus(ServerLevel level) {
        Player p = null;
        double r = OnlookerConfig.watchRange(), bestSq = r * r;
        for (Player q : level.players()) {
            if (q.isSpectator() || !q.isAlive()) continue;
            double d = q.distanceToSqr(this);
            if (d < bestSq) {
                p = q;
                bestSq = d;
            }
        }
        if (hollow != null && hollow.isAlive()) {
            focus = hollow;
            lookAt = hollow;
            return;
        }
        if (skyHome != null && passer != null && passer.isAlive() && passer.distanceToSqr(this) < Math.min(bestSq, Mth.square((double) io.github.rowena151.endoverhaul.config.SkyMeetingsConfig.eyesRange()))) {
            focus = lookAt = passer;
            return;
        }
        focus = p;
        if (p == null) {
            lookAt = null;
            return;
        }
        Mob threat = threatNear(level, p);
        lookAt = threat != null ? threat : p;
    }

    /** The nearest hostile creature within warnRange of {@code p}: a monster (a neutral one only once angry at them), or anything hunting them. */
    @Nullable
    public static Mob threatNear(ServerLevel level, Player p) {
        double r = OnlookerConfig.warnRange();
        if (r <= 0) return null;
        Mob best = null;
        double bestSq = r * r;
        for (Mob m : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(r), m -> m.isAlive() && !(m instanceof Onlooker) && !(m instanceof io.github.rowena151.endoverhaul.entity.TheFirst))) {
            boolean hostile = m.getTarget() == p || (m instanceof Enemy && !(m instanceof NeutralMob n && !n.isAngryAt(p)));
            if (!hostile) continue;
            double d = m.distanceToSqr(p);
            if (d < bestSq) {
                best = m;
                bestSq = d;
            }
        }
        return best;
    }

    /** What it looks at now: the player it watches, a threat near them, a Hollow, or nothing. */
    @Nullable
    public Entity lookTarget() {
        return lookAt;
    }

    /** The player or Hollow it watches; null if none. */
    @Nullable
    public Entity focus() {
        return focus;
    }

    /** Turns the whole eye toward {@code e} (not through the look control, so it watches even when held still). */
    private void turnToward(@Nullable Entity e) {
        if (e == null) {
            setXRot(Mth.approach(getXRot(), 0, 2));
            return;
        }
        turnTo(e.getEyePosition());
    }

    private void turnTo(Vec3 at) {
        Vec3 to = at.subtract(getEyePosition());
        double h = Math.sqrt(to.x * to.x + to.z * to.z);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90F;
        float pitch = (float) -(Mth.atan2(to.y, h) * Mth.RAD_TO_DEG);
        float step = state() == WARN || state() == AIM || state() == BEAM ? 24 : 12; // the warning snaps round; watching is a slow turn
        yHeadRot = Mth.approachDegrees(yHeadRot, yaw, step);
        setYRot(yHeadRot);
        yBodyRot = yHeadRot;
        setXRot(Mth.approach(getXRot(), Mth.clamp(pitch, -85, 85), step));
    }

    /** Whether it sees {@code e}: a clear line between its eye and theirs. */
    public boolean sees(Entity e) {
        return e.level() == level() && hasLineOfSight(e);
    }

    // ---- the beam ----

    /** Whoever robbed its bed or struck it, until when it goes on, and how far into its round of aim, fire and rest it is. */
    @Nullable
    private UUID foe;
    private long foeUntil;
    private int beat;
    /** Where the beam points; and where its target was a moment ago, which is where it starts. */
    private Vec3 aim = Vec3.ZERO;
    private final java.util.ArrayDeque<Vec3> trail = new java.util.ArrayDeque<>();
    /** The stone that takes what this fight's beams pull out. */
    @Nullable
    private BlockPos takenTo;

    /** Ticks behind its target the beam starts. */
    private static final int LAG = 12;

    public boolean angry() {
        return foe != null;
    }

    /** Turns on {@code p}: it aims, fires and rests until it has not seen them for {@code angerTicks}. False if it may not. */
    public boolean provoke(ServerPlayer p) {
        if (!mayStrike(p) || !isAlive()) return false;
        if (!p.getUUID().equals(foe)) {
            foe = p.getUUID();
            beat = -random.nextInt(8); // a flock's beams come one after another, not as one
            trail.clear();
            takenTo = null;
        }
        foeUntil = level().getGameTime() + OnlookerConfig.angerTicks();
        return true;
    }

    /** Struck while it aims or fires: a hard blow breaks the shot off and it has to rest first. True: a plain one, which it holds through. */
    public boolean steady(boolean hard) {
        if (state() != AIM && state() != BEAM) return false;
        if (!hard) return true;
        beat = OnlookerConfig.beamAimTicks() + OnlookerConfig.beamTicks();
        busy(WATCH, 2, null);
        return false;
    }

    private boolean mayStrike(Player p) {
        return OnlookerConfig.beamRange() > 0 && p.canBeSeenAsEnemy() && p.level() == level()
                && level().getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL;
    }

    /** Struck: it turns on whoever did it, and so do the others of its bed or its flock that see them. */
    private void roused(ServerLevel level, ServerPlayer p) {
        provoke(p);
        CrystalBeds.Bed b = CrystalBeds.get(level).bedIfAny(bed);
        List<Onlooker> kin = b != null ? b.live(level) : level.getEntitiesOfClass(Onlooker.class, getBoundingBox().inflate(24), o -> o.bed == null && o.isAlive());
        for (Onlooker o : kin) if (o != this && !o.feeding() && o.sees(p)) o.provoke(p);
    }

    /** Someone is at its crystals: it stares, lids wide. */
    void glare(Player p) {
        if (!angry()) busy(WARN, 25, p.getEyePosition());
    }

    private void calmDown() {
        foe = null;
        trail.clear();
        takenTo = null;
        busyFor = 0;
    }

    /** One tick of its anger; false when it has none. */
    private boolean fight(ServerLevel level) {
        if (foe == null) return false;
        Player p = level.getPlayerByUUID(foe);
        long now = level.getGameTime();
        double range = OnlookerConfig.beamRange();
        if (p == null || !mayStrike(p) || now > foeUntil || p.distanceToSqr(this) > range * range * 2.25) {
            calmDown();
            return false;
        }
        boolean seen = p.distanceToSqr(this) <= range * range && sees(p);
        if (seen) foeUntil = now + OnlookerConfig.angerTicks();
        Vec3 chest = p.position().add(0, p.getBbHeight() * 0.6, 0);
        trail.addLast(chest);
        if (trail.size() > LAG) trail.removeFirst();
        int aiming = OnlookerConfig.beamAimTicks(), firing = OnlookerConfig.beamTicks();
        switch (BeamMath.at(beat, aiming, firing, OnlookerConfig.beamRestTicks())) {
            case AIM -> {
                if (!seen) { // behind rock: it waits, and starts over once it sees them
                    beat = 0;
                    busy(WATCH, 2, chest);
                    return true;
                }
                if (beat == 0) level.playSound(null, getX(), getY(), getZ(), ModOnlookers.AIM.get(), SoundSource.HOSTILE, 1.6F,
                        io.github.rowena151.endoverhaul.sound.ChargeSounds.pitch(ModOnlookers.AIM.get(), aiming));
                if (beat >= 0) gatherDust(level, beat / (double) aiming);
                busy(beat < 0 ? WARN : AIM, 2, chest);
            }
            case FIRE -> {
                if (beat == aiming) {
                    aim = trail.getFirst();
                    level.playSound(null, getX(), getY(), getZ(), ModOnlookers.BEAM.get(), SoundSource.HOSTILE, 2.0F, 0.95F + 0.1F * random.nextFloat());
                }
                double[] a = BeamMath.follow(new double[] {aim.x, aim.y, aim.z}, new double[] {chest.x, chest.y, chest.z}, OnlookerConfig.beamStep());
                aim = new Vec3(a[0], a[1], a[2]);
                fire(level, (beat - aiming) % Math.max(1, OnlookerConfig.beamHitTicks()) == 0);
                busy(BEAM, 2, aim);
            }
            case REST -> busy(WATCH, 2, chest);
            case OVER -> beat = -1;
        }
        beat++;
        return true;
    }

    /** Dust and sparks from the air and the ground round it run up into the pupil, thicker as the shot nears. */
    private void gatherDust(ServerLevel level, double u) {
        Vec3 eye = getEyePosition(), front = eye.add(getViewVector(1.0F).scale(getBbWidth() * 0.5));
        int n = 1 + (int) (u * 4);
        for (int i = 0; i < n; i++) {
            Vec3 from = front.add(getViewVector(1.0F).scale(1.2)).add(new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(1.4 + random.nextDouble()));
            Vec3 v = front.subtract(from).scale(0.09);
            level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), from.x, from.y, from.z, 0, v.x, v.y, v.z, 1.0);
        }
    }

    /** The beam this tick: to the first rock, or the first player in it. On a {@code hit} tick it takes from them. */
    private void fire(ServerLevel level, boolean hit) {
        Vec3 eye = getEyePosition(), way = aim.subtract(eye);
        if (way.lengthSqr() < 1e-4) return;
        Vec3 far = eye.add(way.normalize().scale(OnlookerConfig.beamRange() + 4));
        var rock = level.clip(new net.minecraft.world.level.ClipContext(eye, far, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        Vec3 end = rock.getLocation();
        ServerPlayer caught = null;
        for (ServerPlayer q : level.players()) {
            if (!mayStrike(q)) continue;
            var at = q.getBoundingBox().inflate(0.15).clip(eye, end);
            if (at.isPresent()) {
                caught = q;
                end = at.get();
            }
        }
        entityData.set(BEAM_END, end.toVector3f());
        if (caught == null) {
            if (rock.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                var s = level.getBlockState(rock.getBlockPos());
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, s), end.x, end.y, end.z, 2, 0.1, 0.05, 0.1, 0.05);
                level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), end.x, end.y, end.z, 1, 0.1, 0.1, 0.1, 0.03);
            }
        } else if (hit) strike(level, caught);
    }

    /** What the beam does to {@code p}: a raised shield takes it; else it pulls a level out into a stone, or hurts one with none. Public for tests. */
    public void strike(ServerLevel level, ServerPlayer p) {
        DamageSource beam = damageSources().mobAttack(this);
        long have = KeptXp.points(p), take = XpMath.levelStep(have);
        CrystalBeds beds = CrystalBeds.get(level);
        CrystalBeds.Bed b = beds.bedIfAny(bed);
        if (b != null) takenTo = b.stones.stream().filter(s -> level.isLoaded(s) && KeptXp.kept(level, s)).findFirst().orElse(null); // one for the whole bed
        if (take <= 0 || have > Integer.MAX_VALUE || p.isDamageSourceBlocked(beam)) {
            p.hurt(beam, (float) OnlookerConfig.beamDamage());
            return;
        }
        if (takenTo == null || !KeptXp.add(level, takenTo, take)) {
            takenTo = KeptXp.keep(level, b != null && b.centre != null ? b.centre : p.blockPosition(), take);
            if (takenTo == null) { // over the void: it carries what it can, and stays in the world with it (keepsXp)
                take = Math.min(take, OnlookerConfig.strayMax() - stray);
                if (take <= 0) {
                    p.hurt(beam, (float) OnlookerConfig.beamDamage());
                    return;
                }
                gather((int) take);
            } else if (b != null) {
                b.stones.add(takenTo);
                beds.setDirty();
            }
        }
        KeptXp.setPoints(p, have - take);
        Vec3 chest = p.position().add(0, p.getBbHeight() * 0.6, 0);
        stream(level, chest.lerp(getEyePosition(), 0.2), getEyePosition(), 8); // off them, not in their face
        KeptXp.sound(level, this, true);
    }

    /** Motes of XP running from {@code from} to {@code to}. */
    private void stream(ServerLevel level, Vec3 from, Vec3 to, int n) {
        Vec3 d = to.subtract(from);
        for (int i = 0; i < n; i++) {
            Vec3 q = from.add(d.scale((i + random.nextDouble()) / n));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, q.x, q.y, q.z, 1, 0.08, 0.08, 0.08, 0);
        }
    }

    // ---- a death in its sight ----

    /** A player died where it could see, and their XP went into the stone at {@code at}: it turns to it, and pours. */
    void sawDeath(Vec3 at) {
        if (angry()) calmDown();
        busy(PAY, 40, at);
        if (level() instanceof ServerLevel sl) {
            stream(sl, getEyePosition(), at, 16);
            sl.playSound(null, getX(), getY(), getZ(), ModOnlookers.KEEP.get(), SoundSource.NEUTRAL, 1.0F, 0.8F);
        }
    }

    // ---- its work: sculk, and the bed ----

    /** The Heart of the well whose crystal bed it belongs to; null for a wild one. */
    @Nullable
    private BlockPos bed;
    /** The sculk it is on, and for how long it has drawn on it. */
    @Nullable
    private BlockPos sculk;
    private int drawnFor, nextLook;
    /** A full wild one's way: the well it makes for. */
    @Nullable
    private Vec3 seeking;
    private boolean sought;

    /** Ticks a full one that found no room waits before it looks for a well again. */
    private static final int SEEK_AGAIN = 6000;

    void setBed(BlockPos well) {
        bed = well.immutable();
        seeking = null;
        skyHome = null;
    }

    @Nullable
    public BlockPos bed() {
        return bed;
    }

    /** Down at the sculk (or on its way), minding nothing else. */
    public boolean feeding() {
        if (!(level() instanceof ServerLevel sl)) return false;
        CrystalBeds.Bed b = CrystalBeds.get(sl).bedIfAny(bed);
        return b != null ? b.phase == CrystalBeds.Phase.FEED : sculk != null;
    }

    /** Whether it has sculk under it now. */
    boolean drawing() {
        return sculk != null;
    }

    /** Where a full wild one is headed; null if nowhere. */
    @Nullable
    public Vec3 seeking() {
        return seeking;
    }

    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> SHOALS =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, io.github.rowena151.endoverhaul.EndOverhaul.id("hushed_shoals"));

    /** The deep layer's sculk country, under the islands: heights over the ground mean nothing there. */
    static boolean shoals(Level level, BlockPos at) {
        return level.dimension() == Level.END && level.getBiome(at).is(SHOALS);
    }

    private boolean inShoals(ServerLevel level) {
        return shoals(level, blockPosition());
    }

    /** One tick of its work: drawing on sculk, filling a stone, or finding its way to a well. */
    private void work(ServerLevel level) {
        if (bed != null && (tickCount + getId()) % 100 == 0 && level.isLoaded(bed)
                && !level.getBlockState(bed).is(io.github.rowena151.endoverhaul.registry.ModFirst.WELL_HEART.get())) CrystalBeds.forget(level, bed);
        CrystalBeds.Bed b = CrystalBeds.get(level).bedIfAny(bed);
        if (bed != null && (b == null || !b.eyes.contains(getUUID()))) { // a bed that forgot it, or never was
            bed = null;
            b = null;
        }
        if (b != null) {
            switch (b.phase) {
                case FEED -> {
                    if (!full()) draw(level, b.sculk);
                    else sculk = null;
                }
                case FILL -> {
                    sculk = null;
                    if (b.filling == null || !b.charging) poured = 0;
                    if (getUUID().equals(b.filler)) pour(level, b);
                }
                case WATCH -> sculk = null;
            }
            return;
        }
        if (skyHome != null) return;
        if (!full()) {
            sought = false;
            seeking = null;
            if (escape != null) { // it has a domain to leave first
                sculk = null;
                return;
            }
            if (sculk != null) draw(level, new java.util.ArrayList<>());
            else if (--nextLook <= 0) {
                nextLook = OnlookerConfig.wildFeedInterval() / 2 + random.nextInt(OnlookerConfig.wildFeedInterval());
                sculk = sculkBelow(level);
            }
            return;
        }
        sculk = null;
        if (!sought) {
            sought = true;
            seeking = level.dimension() != Level.END || inShoals(level) ? null
                    : io.github.rowena151.endoverhaul.lattice.EndLattice.wells(level.getSeed()).near(getX(), getZ(), OnlookerConfig.carrierRange()).stream()
                            .filter(s -> io.github.rowena151.endoverhaul.first.Wells.stands(level, s)).findFirst().map(s -> new Vec3(s.x(), 0, s.z())).orElse(null);
        }
        if (seeking != null && Math.hypot(seeking.x - getX(), seeking.z - getZ()) < 40 && tickCount % 20 == 0) {
            BlockPos heart = BottledVoidMoteItem.nearestWell(level, blockPosition(), 64).orElse(null);
            CrystalBeds.Bed to = CrystalBeds.get(level).bedIfAny(heart);
            if (to != null && to.centre != null && to.eyes.size() < OnlookerConfig.makers() + 2) CrystalBeds.join(level, to, this);
            else if (heart != null) { // no room for it there: it asks again later, or goes where another well is nearer by then
                seeking = null;
                nextLook = SEEK_AGAIN;
            }
        } else if (seeking == null && nextLook > 0 && --nextLook == 0) sought = false;
    }

    /** Draws on the sculk under it, spot after spot ({@code from} the bed's list, or what it finds itself). */
    private void draw(ServerLevel level, List<BlockPos> from) {
        if (sculk != null && !CrystalBeds.fresh(level, sculk)) sculk = null;
        if (sculk == null) {
            drawnFor = 0;
            from.removeIf(p -> !CrystalBeds.fresh(level, p));
            sculk = from.isEmpty() ? null : from.stream().min(java.util.Comparator.comparingDouble(p -> p.distToCenterSqr(position()) + (crowded(level, p) ? 1000 : 0))).orElse(null);
            if (sculk != null) from.remove(sculk);
            return;
        }
        Vec3 at = sculk.getCenter().add(0, 0.5, 0);
        if (at.distanceToSqr(getEyePosition()) > 12) {
            if (++drawnFor > 600) { // it cannot get down there
                sculk = null;
                nextLook = OnlookerConfig.wildFeedInterval();
            }
            return;
        }
        if (drawnFor > OnlookerConfig.feedTicks()) drawnFor = 0;
        busy(DRAW, 4, at);
        if (tickCount % 3 == 0) stream(level, at, getEyePosition(), 1);
        if (++drawnFor < OnlookerConfig.feedTicks()) return;
        gather(CrystalBeds.drain(level, sculk));
        KeptXp.sound(level, this, true);
        drawnFor = 0;
        BlockPos was = sculk;
        sculk = null;
        if (bed == null && !full()) sculk = near(level, was);
    }

    /** Whether another eye of its bed is at the sculk right beside {@code p}. */
    private boolean crowded(ServerLevel level, BlockPos p) {
        CrystalBeds.Bed b = CrystalBeds.get(level).bedIfAny(bed);
        return b != null && b.live(level).stream().anyMatch(o -> o != this && o.sculk != null && o.sculk.distSqr(p) < 9);
    }

    /** The next fresh sculk beside {@code at}. */
    @Nullable
    private static BlockPos near(ServerLevel level, BlockPos at) {
        for (BlockPos p : BlockPos.withinManhattan(at, 4, 2, 4)) if (CrystalBeds.fresh(level, p)) return p.immutable();
        return null;
    }

    /** Sculk somewhere below a wild one: a few glances, not a search. */
    @Nullable
    private BlockPos sculkBelow(ServerLevel level) {
        int r = OnlookerConfig.feedRange();
        for (int i = 0; i < 48; i++) {
            BlockPos.MutableBlockPos p = blockPosition().offset(random.nextInt(2 * r + 1) - r, 0, random.nextInt(2 * r + 1) - r).mutable();
            if (!level.isLoaded(p)) continue;
            for (int dy = 0; dy < 2 * r; dy++, p.move(0, -1, 0)) {
                if (level.isOutsideBuildHeight(p.getY())) break;
                if (level.getBlockState(p).isAir()) continue;
                if (CrystalBeds.fresh(level, p)) return p.immutable();
                break;
            }
        }
        return null;
    }

    /** How much of a charge it has let out over the crystal it fills; still its own until the charge is in. */
    private int poured;

    private void pour(ServerLevel level, CrystalBeds.Bed b) {
        if (b.filling == null || stray <= 0) return;
        Vec3 at = b.filling.getCenter().add(0, 0.5, 0);
        if (at.distanceToSqr(getEyePosition()) > 36 || level.getGameTime() < b.fillFrom) {
            busy(WATCH, 2, at);
            return;
        }
        busy(PAY, 4, at);
        if (tickCount % 2 == 0) stream(level, getEyePosition(), at, 1);
        if (tickCount % 20 == 0) KeptXp.sound(level, this, false);
        if (!b.charging) {
            setStray(stray - CrystalBeds.pour(level, b, Math.min(stray, OnlookerConfig.pourXp())));
            return;
        }
        // A crystal takes a charge whole: it pours for as long as one lasts, and pays when it goes in, so nothing is lost if the crystal is mined meanwhile.
        int cost = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.hoardCrystalChargeXp();
        if (stray < cost) return;
        poured += OnlookerConfig.pourXp();
        if (poured < cost) return;
        poured = 0;
        if (CrystalBeds.charge(level, b)) setStray(stray - cost);
    }

    /** Where its work or its anger wants it; null when neither says. */
    @Nullable
    private Vec3 post(ServerLevel level) {
        CrystalBeds.Bed b = CrystalBeds.get(level).bedIfAny(bed);
        double turn = level.getGameTime() * 0.012;
        if (sculk != null && foe == null) return sculk.getCenter().add(0, 1.4, 0);
        if (b != null && b.centre != null) {
            Vec3 c = Vec3.atBottomCenterOf(b.centre);
            int i = Math.max(0, b.eyes.indexOf(getUUID()));
            double a = turn + i * Math.PI * 2 / Math.max(1, b.eyes.size());
            if (foe == null && b.phase == CrystalBeds.Phase.FILL && b.filling != null && getUUID().equals(b.filler))
                return b.filling.getCenter().add(Math.cos(a) * 1.5, 3.0, Math.sin(a) * 1.5);
            return c.add(Math.cos(a) * 5.5, 6 + i % 3, Math.sin(a) * 5.5);
        }
        if (foe != null && level.getPlayerByUUID(foe) instanceof Player p) {
            Vec3 off = position().subtract(p.position());
            double d = Math.max(0.1, Math.hypot(off.x, off.z)), want = OnlookerConfig.keepMin();
            return new Vec3(p.getX() + off.x / d * want, p.getY() + 7, p.getZ() + off.z / d * want);
        }
        if (seeking != null) {
            Vec3 way = new Vec3(seeking.x - getX(), 0, seeking.z - getZ());
            double d = way.length();
            Vec3 to = d < 24 ? new Vec3(seeking.x, 0, seeking.z) : position().add(way.scale(24 / d));
            return new Vec3(to.x, cruiseY(level, Mth.floor(to.x), Mth.floor(to.z), getY(), 0), to.z);
        }
        return null;
    }

    /** On its way to a well with somebody following a good way behind: it takes its time. */
    private boolean lagging() {
        return seeking != null && foe == null && focus instanceof Player p && p.distanceToSqr(this) > 28 * 28;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && bed != null && level() instanceof ServerLevel sl) CrystalBeds.left(sl, bed, getUUID());
        super.remove(reason);
    }

    /** One of a bed stays by it: through a portal it would be lost to it. */
    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return bed == null && super.canChangeDimensions(from, to);
    }

    /** Ethereal: a wild eye is not saved; one of a crystal bed, one with XP it gathered, one named, leashed or made to persist, is. */
    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && (isPersistenceRequired() || hasCustomName() || isLeashed() || bed != null || keepsXp());
    }

    @Override
    public boolean requiresCustomPersistence() {
        return bed != null || keepsXp() || super.requiresCustomPersistence();
    }

    /** High up, it is far above the players below: no chance despawn within despawnRange, only past it. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        int r = OnlookerConfig.despawnRange();
        return bed == null && !keepsXp() && !hasCustomName() && !isLeashed() && distance > (double) r * r;
    }

    // ---- stray XP ----

    private int stray;
    /** Some of what it carries it gathered itself (sculk, orbs, a player's levels), and did not come with. */
    private boolean gathered;

    public int stray() {
        return stray;
    }

    public void setStray(int points) {
        stray = Math.max(0, points);
        if (stray == 0) gathered = false;
        entityData.set(FULL, stray >= OnlookerConfig.fullXp());
    }

    /** Takes in XP it came by, as much as it can hold. From now on it stays in the world, until all of it is out again. */
    public void gather(int points) {
        if (points <= 0 || stray >= OnlookerConfig.strayMax()) return;
        gathered = true;
        setStray((int) Math.min(OnlookerConfig.strayMax(), (long) stray + points));
    }

    /**
     * Whether it carries XP it gathered (Rowen 2026-12-28: those "might need to be persistent"): then it is saved, never
     * fades, and flies out of a dragon's domain. One that only came full, to show the way to a well, may still fade.
     */
    public boolean keepsXp() {
        return gathered && stray > 0;
    }

    /** It is here for nothing but that XP: no bed, no name, no lead, nobody asked it to stay. */
    private boolean staysForXp() {
        return bed == null && keepsXp() && !isPersistenceRequired() && !hasCustomName() && !isLeashed();
    }

    /**
     * Those that stay must not pile up: with more than {@code onlooker.crowdMost} of them within {@code crowdRange}, the one
     * with the least lets go of its XP. It sets it into a stone on the ground under it, or over the void gives it to the
     * others, as much as they can hold. Then it is an ordinary wild one again. True if it let go. Public for tests.
     */
    public boolean crowd(ServerLevel level) {
        if (!staysForXp() || angry()) return false;
        double r = OnlookerConfig.crowdRange();
        List<Onlooker> others = level.getEntitiesOfClass(Onlooker.class, getBoundingBox().inflate(r), o -> o != this && o.isAlive() && o.staysForXp() && o.distanceToSqr(this) <= r * r);
        if (others.size() < OnlookerConfig.crowdMost()) return false;
        for (Onlooker o : others) if (o.stray < stray || o.stray == stray && o.getUUID().compareTo(getUUID()) < 0) return false;
        BlockPos under = level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING) ? groundUnder(level) : null;
        BlockPos stone = under == null ? null : KeptXp.keep(level, under, stray);
        if (stone != null) {
            setStray(0);
            Vec3 at = Vec3.atCenterOf(stone);
            busy(PAY, 40, at);
            stream(level, getEyePosition(), at, 16);
            KeptXp.sound(level, this, false);
            return true;
        }
        int before = stray;
        others.sort(java.util.Comparator.comparingDouble(o -> o.distanceToSqr(this)));
        for (Onlooker o : others) {
            int give = Math.min(stray, OnlookerConfig.strayMax() - o.stray);
            if (give <= 0) continue;
            o.gather(give);
            setStray(stray - give);
            busy(PAY, 40, o.getEyePosition());
            stream(level, getEyePosition(), o.getEyePosition(), 16);
            KeptXp.sound(level, o, true);
            if (stray <= 0) break;
        }
        return stray < before;
    }

    /** The first thing under it that is not air, no farther down than it ever drifts over the ground; null over the void. */
    @Nullable
    private BlockPos groundUnder(ServerLevel level) {
        BlockPos.MutableBlockPos p = blockPosition().mutable();
        for (int i = OnlookerConfig.cruiseMax() + OnlookerConfig.keepReach(); i > 0 && !level.isOutsideBuildHeight(p); i--, p.move(0, -1, 0))
            if (!level.getBlockState(p).isAir()) return p.immutable();
        return null;
    }

    /** Orbs in its view with no player near drift up into the eye; those that reach it join its own pool. */
    private void gatherStray(ServerLevel level) {
        int r = OnlookerConfig.strayRange(), max = OnlookerConfig.strayMax();
        if (r <= 0 || stray >= max) return;
        double clear = OnlookerConfig.strayPlayerClear();
        Vec3 eye = getEyePosition();
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, getBoundingBox().inflate(r), ExperienceOrb::isAlive)) {
            if (orb.getPersistentData().getBoolean(io.github.rowena151.endoverhaul.first.Gatherer.DEATH_DROP)) continue;
            if (clear > 0 && level.getNearestPlayer(orb, clear) != null) continue;
            if (!hasLineOfSight(orb)) continue;
            Vec3 to = eye.subtract(orb.position());
            if (to.lengthSqr() < 1.6 * 1.6) {
                int worth = orb.getValue() * Math.max(1, ((io.github.rowena151.endoverhaul.mixin.ExperienceOrbAccessor) orb).endoverhaul$count());
                int rest = worth - Math.max(0, max - stray); // more than it can hold stays an orb
                gather(worth);
                orb.discard();
                if (rest > 0) ExperienceOrb.award(level, orb.position(), rest);
                level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), eye.x, eye.y, eye.z, 4, 0.3, 0.3, 0.3, 0.02);
                if (stray >= max) return;
            } else {
                orb.setDeltaMovement(to.normalize().scale(0.25));
                orb.setNoGravity(true);
                orb.hurtMarked = true;
            }
        }
    }

    /** Killed, the stray XP pours out (and nothing else: it drops no items). */
    @Override
    protected int getBaseExperienceReward() {
        return stray;
    }

    @Override
    protected boolean isAlwaysExperienceDropper() {
        return true;
    }

    // ---- Endermen ----

    /** Endermen it sees within endermanRange stop what they are doing, turn and walk away from it. */
    private void turnEndermenAway(ServerLevel level) {
        int r = OnlookerConfig.endermanRange();
        if (r <= 0) return;
        for (EnderMan e : level.getEntitiesOfClass(EnderMan.class, getBoundingBox().inflate(r), e -> e.isAlive() && e.distanceToSqr(this) <= (double) r * r)) {
            if (e instanceof io.github.rowena151.endoverhaul.peeled.Peeled || !sees(e)) continue;
            turnAway(e);
        }
    }

    /** One Enderman turns from it and walks off. Public for tests. */
    public void turnAway(EnderMan e) {
        e.stopBeingAngry();
        e.setTarget(null);
        Vec3 away = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(e, 16, 7, position());
        if (away != null) {
            e.getNavigation().moveTo(away.x, away.y, away.z, 1.0);
            e.getLookControl().setLookAt(away.x, away.y + e.getEyeHeight(), away.z);
        }
    }

    // ---- hit: it spills and blinks ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && level() instanceof ServerLevel sl) {
            triggerAnim(Anims.ACTION, "hurt");
            // Only a blow from something spills and blinks; the world grazing it (a wall, a crowd) does not.
            if (source.getEntity() == null && source.getDirectEntity() == null) return hit;
            int spill = (int) Math.floor(stray * OnlookerConfig.spillShare());
            if (spill > 0) {
                setStray(stray - spill);
                ExperienceOrb.award(sl, getEyePosition(), spill);
            }
            Vec3 knock = getDeltaMovement();
            if (blink(sl)) setDeltaMovement(knock); // it comes out of the blink still reeling
            if (source.getEntity() instanceof ServerPlayer p) roused(sl, p);
        }
        return hit;
    }

    /** Blinks up to blinkRange away into open air; true if it went. Pinned, or in a Pinstone field, it cannot. Public for tests. */
    public boolean blink(ServerLevel level) {
        int r = OnlookerConfig.blinkRange();
        if (r <= 0) return false;
        for (int i = 0; i < 16; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double x = getX() + Math.cos(a) * r, z = getZ() + Math.sin(a) * r, y = getY() + random.nextInt(9) - 2;
            AABB box = getBoundingBox().move(x - getX(), y - getY(), z - getZ());
            if (!level.noCollision(this, box) || !level.hasChunkAt(BlockPos.containing(x, y, z))) continue;
            var ev = net.neoforged.neoforge.event.EventHooks.onEnderTeleport(this, x, y, z);
            if (ev.isCanceled()) return false;
            Vec3 from = position();
            level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), from.x, from.y + 0.95, from.z, 20, 0.5, 0.5, 0.5, 0.05);
            level.playSound(null, from.x, from.y, from.z, ModOnlookers.BLINK.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            teleportTo(ev.getTargetX(), ev.getTargetY(), ev.getTargetZ());
            setDeltaMovement(Vec3.ZERO);
            level.playSound(null, getX(), getY(), getZ(), ModOnlookers.BLINK.get(), SoundSource.NEUTRAL, 1.0F, 1.2F);
            triggerAnim(Anims.ACTION, "blink");
            wanted = null;
            return true;
        }
        return false;
    }

    // ---- the sky's flocks (docs/22): small eyes circling a patch of air of their own ----

    @Nullable
    private io.github.rowena151.endoverhaul.skylife.SkyHome skyHome;
    private double skyPhase;
    private Vec3 skyOffset = Vec3.ZERO;

    /** Makes it one of a flock that circles {@code home} together ({@code phase}), {@code offset} from the flock's middle. */
    public void setSkyHome(io.github.rowena151.endoverhaul.skylife.SkyHome home, double phase, Vec3 offset) {
        skyHome = home;
        skyPhase = phase;
        skyOffset = offset;
    }

    /** The patch of sky its flock circles; null for one of the Wastes' eyes. */
    @Nullable
    public io.github.rowena151.endoverhaul.skylife.SkyHome skyHome() {
        return skyHome;
    }

    /** Where its flock's loop has it now. */
    private Vec3 inFlock(ServerLevel level) {
        double t = level.getGameTime() / 20.0;
        double turn = t * 0.12 + skyPhase, c = Math.cos(turn), s = Math.sin(turn);
        return skyHome.loop(t, io.github.rowena151.endoverhaul.config.SkyFlyersConfig.ONLOOKERS.lap(), skyPhase)
                .add(skyOffset.x * c - skyOffset.z * s, skyOffset.y + Math.sin(t * 0.7 + skyOffset.x) * 0.8, skyOffset.x * s + skyOffset.z * c);
    }

    // ---- where it drifts ----

    /** The way it flies, level and one block long, to leave a living domain it was caught in: kept until it is out, whatever other domain lies there. */
    @Nullable
    private Vec3 escape;

    /** Straight away from the middle of the living domain it is in. */
    private Vec3 wayOut(ServerLevel level) {
        var d = Domains.livingAt(level, getX(), getZ());
        int e = io.github.rowena151.endoverhaul.lattice.EndLattice.get(level.getServer()).settings().endScale();
        Vec3 out = d == null ? Vec3.ZERO : new Vec3(getX() - d.centerX() * (double) e, 0, getZ() - d.centerZ() * (double) e);
        return out.lengthSqr() < 1 ? new Vec3(1, 0, 0) : out.normalize();
    }

    @Nullable
    private Vec3 wanted;
    private int nextSteer, wellCheck;
    @Nullable
    private BlockPos wellNear;

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        if (!fight(sl)) work(sl);
        // Never inside a living domain: a wild eye caught in one (a dragon called back round it) fades, or flies out if it carries XP it gathered.
        if (skyHome == null && bed == null && seeking == null && sl.dimension() == Level.END && (tickCount + getId()) % 40 == 0 && !isPersistenceRequired() && !hasCustomName()
                && Domains.isActive(sl, getX(), getZ()) && !inShoals(sl)) {
            if (!keepsXp()) {
                discard();
                return;
            }
            if (escape == null) escape = wayOut(sl);
        } else if (escape != null && (tickCount + getId()) % 40 == 0) escape = null; // out of it, or something else wants it now
        if ((tickCount + getId()) % OnlookerConfig.crowdCheckTicks() == 0) crowd(sl);
        if (--wellCheck <= 0) {
            wellCheck = 100;
            int d = OnlookerConfig.wellDistance();
            wellNear = d <= 0 || bed != null || seeking != null ? null : BottledVoidMoteItem.nearestWell(sl, blockPosition(), d).orElse(null);
        }
        if (regarding()) {
            Vec3 way = regardsFrom.subtract(position());
            double far = way.length();
            Vec3 go = far < 0.02 ? Vec3.ZERO : way.scale(Math.min(OnlookerConfig.flyingSpeed() * 2.2, far * 0.12) / far);
            setDeltaMovement(getDeltaMovement().add(go.subtract(getDeltaMovement()).scale(0.2)));
            wanted = null;
            return;
        }
        if (--nextSteer <= 0 || wanted == null) {
            nextSteer = 10;
            Vec3 w = steer(sl);
            if (w != null) wanted = w;
        }
        if (wanted != null) {
            Vec3 to = wanted.subtract(position());
            double len = to.length();
            if (len < 0.75) wanted = null;
            else {
                double speed = OnlookerConfig.flyingSpeed() * (len > 16 && !lagging() ? 2.0 : len > 4 ? 1.0 : 0.5);
                Vec3 want = to.scale(speed / len);
                setDeltaMovement(getDeltaMovement().add(want.subtract(getDeltaMovement()).scale(0.12)));
            }
        }
    }

    /** Where it wants to be next: away from a village, near what it watches, or a slow drift high over the ground; never into a living domain. */
    @Nullable
    private Vec3 steer(ServerLevel level) {
        Vec3 pos = position();
        Vec3 out;
        if (skyHome != null) {
            out = inFlock(level);
            // An island in the way: over it.
            if (horizontalCollision || verticalCollision) out = new Vec3(out.x, Math.max(out.y, pos.y + 6), out.z);
            return out;
        }
        Vec3 job = post(level);
        if (job != null) return job;
        if (escape != null) {
            out = pos.add(escape.scale(24));
            return new Vec3(out.x, cruiseY(level, Mth.floor(out.x), Mth.floor(out.z), getY(), 0.5), out.z);
        }
        if (wellNear != null) {
            Vec3 away = pos.subtract(Vec3.atCenterOf(wellNear));
            away = new Vec3(away.x, 0, away.z);
            if (away.lengthSqr() < 1e-4) away = new Vec3(1, 0, 0);
            out = pos.add(away.normalize().scale(24));
            out = new Vec3(out.x, cruiseY(level, Mth.floor(out.x), Mth.floor(out.z), getY(), 0.5), out.z);
        } else if (focus != null && focus.isAlive()) {
            Vec3 f = focus.position();
            Vec3 flat = new Vec3(pos.x - f.x, 0, pos.z - f.z);
            double d = flat.length();
            int lo = OnlookerConfig.keepMin(), hi = OnlookerConfig.keepMax();
            double above = focus instanceof Hollow ? 6 : 10;
            if (d > hi || d < lo) {
                Vec3 dir = d < 1e-3 ? new Vec3(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5).normalize() : flat.scale(1 / d);
                Vec3 at = f.add(dir.scale((lo + hi) / 2.0));
                out = new Vec3(at.x, inShoals(level) ? f.y + above * 0.6 : Math.max(f.y + above, groundAt(level, at) + 4), at.z);
            } else if (random.nextInt(6) == 0) {
                out = pos.add(random.nextDouble() * 4 - 2, random.nextDouble() * 2 - 1, random.nextDouble() * 4 - 2);
            } else return null;
        } else if (wanted == null && random.nextInt(8) == 0) {
            int roam = 24;
            double x = pos.x + (random.nextDouble() * 2 - 1) * roam, z = pos.z + (random.nextDouble() * 2 - 1) * roam;
            out = new Vec3(x, cruiseY(level, Mth.floor(x), Mth.floor(z), getY(), random.nextDouble()), z);
        } else return null;
        if (level.dimension() == Level.END && Domains.isActive(level, out.x, out.z) && !inShoals(level)) return null;
        int top = level.getMaxBuildHeight() - 4;
        return new Vec3(out.x, Math.min(top, out.y), out.z);
    }

    private static int groundAt(Level level, Vec3 at) {
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, Mth.floor(at.x), Mth.floor(at.z));
    }

    /** A drifting height at (x, z): high over the ground there (cruiseMin to cruiseMax, u picks where), or near {@code now} over the void. */
    public static double cruiseY(Level level, int x, int z, double now, double u) {
        if (shoals(level, BlockPos.containing(x, now, z))) return now + (u * 2 - 1) * 3; // under the islands: no ground of theirs counts
        int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z);
        int lo = OnlookerConfig.cruiseMin(), hi = OnlookerConfig.cruiseMax();
        // Up in the sky layer (one from an egg there) it keeps its height: the ground is far below.
        if (level.dimension() == Level.END && now > io.github.rowena151.endoverhaul.config.SkyConfig.veilBottom() + 40) return now + (u * 2 - 1) * 3;
        if (ground <= level.getMinBuildHeight() + 1 || !level.getFluidState(new BlockPos(x, ground - 1, z)).isEmpty()) return now + (u * 2 - 1) * 3;
        return Math.min(level.getMaxBuildHeight() - 4, ground + lo + u * (hi - lo));
    }

    // ---- saved ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Stray", stray);
        tag.putBoolean("Gathered", gathered);
        if (skyHome != null) {
            tag.put("SkyHome", skyHome.save());
            tag.putDouble("SkyPhase", skyPhase);
            tag.putDouble("SkyX", skyOffset.x);
            tag.putDouble("SkyY", skyOffset.y);
            tag.putDouble("SkyZ", skyOffset.z);
        }
        if (bed != null) tag.putLong("Bed", bed.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        gathered = tag.getBoolean("Gathered");
        setStray(tag.getInt("Stray"));
        if (tag.contains("SkyHome")) setSkyHome(io.github.rowena151.endoverhaul.skylife.SkyHome.load(tag.getCompound("SkyHome")), tag.getDouble("SkyPhase"),
                new Vec3(tag.getDouble("SkyX"), tag.getDouble("SkyY"), tag.getDouble("SkyZ")));
        if (tag.contains("Bed")) bed = BlockPos.of(tag.getLong("Bed"));
    }

    // ---- sounds ----

    @Override
    protected SoundEvent getAmbientSound() {
        return ModOnlookers.AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModOnlookers.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModOnlookers.DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 320;
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "onlooker";
    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_scan", "idle_dilate", "idle_roll", "idle_sink", "idle_lull", "idle_comb");
    private static final RawAnimation DRIFT = Anims.loop(MODEL, "drift");
    private static final RawAnimation WATCHING = Anims.loop(MODEL, "watch");
    private static final RawAnimation WARNING = Anims.loop(MODEL, "warn");
    private static final RawAnimation DRAWING = Anims.loop(MODEL, "draw");
    private static final RawAnimation PAYING = Anims.loop(MODEL, "pay");
    private static final RawAnimation AIMING = Anims.hold(MODEL, "aim");
    private static final RawAnimation BEAMING = Anims.loop(MODEL, "beam");
    private static final RawAnimation DEATH = Anims.hold(MODEL, "death");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private static final java.util.Map<String, Integer> MOMENTS = java.util.Map.of("perk", 12, "look_up", 50, "greet", 24);
    private final io.github.rowena151.endoverhaul.alive.Manners manners = new io.github.rowena151.endoverhaul.alive.Manners(this, MOMENTS);

    @Override
    public io.github.rowena151.endoverhaul.alive.Manners manners() {
        return manners;
    }

    @Override
    public boolean calm() {
        return isAlive() && busyFor == 0 && (state() == IDLE || state() == WATCH || state() == SHADOW);
    }

    @Override
    public boolean floats() {
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // The eye's mood: what it is doing (synced); moving, it drifts with its trail streaming; else one of its idles.
        controllers.add(Anims.gaitController(this, "base", 6, state -> {
            RawAnimation pose = basePose();
            state.setControllerSpeed(pose == DRIFT ? Anims.gait(this, 2.0, 0.6F, 1.8F) : 1.0F);
            return state.setAndContinue(pose);
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.manners(this, MODEL, true, (o, clip) -> o.state() == IDLE || o.state() == WATCH || o.state() == SHADOW, MOMENTS.keySet()));
        controllers.add(Anims.actions(this, MODEL, "hurt", "blink"));
    }

    /** Client: drifting (on above 0.6 blocks/s, off below 0.4, so it doesn't flicker between clips). */
    private boolean drifting;

    private RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        String tour = Anims.tourPose(this);
        if (tour != null) return Anims.loopOrHold(MODEL, tour);
        switch (state()) {
            case DRAW: return DRAWING;
            case PAY: return PAYING;
            case WARN: return WARNING;
            case AIM: return AIMING;
            case BEAM: return BEAMING;
            default: break;
        }
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo, sp = Math.sqrt(dx * dx + dy * dy + dz * dz);
        drifting = drifting ? sp > 0.02 : sp > 0.03;
        if (drifting) return DRIFT;
        return state() == WATCH || state() == SHADOW ? WATCHING : IDLES.pick(this);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
