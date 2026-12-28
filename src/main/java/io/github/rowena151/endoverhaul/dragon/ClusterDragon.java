package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.domain.PostReplant;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.mixin.EnderDragonAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import io.github.rowena151.endoverhaul.anim.motion.DragonMotion;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * One cluster's dragon: vanilla's attacks with the mod's own model (GeckoLib) and voice, flying around its own perch
 * instead of the End's origin. It belongs to a lattice cell and reports its death to {@link ClusterFights}, which owns
 * the fight around it. Its animations follow the synced fight phase; one-shots (hurt, a shed scale, the resummon) are
 * triggered from the server.
 */
public class ClusterDragon extends EnderDragon implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, io.github.rowena151.endoverhaul.fx.Ray.Source {
    private static final String ACTION = "action";

    /** The one-shots the server can trigger. */
    private static final String[] ACTIONS = {"hurt", "shed_scale", "spit", "perch_roar", "replant", "talons", "tail_swipe", "downbeat", "thrash"};

    /** The Eyrie Sovereign's ways (client/DragonPoser plays it): beats, cruising speed, and what it does for no reason. */
    public static final DragonMotion.Nature SOVEREIGN = new DragonMotion.Nature(
            2.0F, 1.45F, 16, 2.0F, java.util.List.of("look_about", "shift_feet", "tail_sweep", "yawn", "wing_stretch", "sniff", "preen", "shake", "scratch", "deep_sigh", "deep_sigh", "foot_lick", "wing_ruffle", "doze_nod"), 7,
            java.util.List.of("loom_heed", "eye_peek", "old_greet", "outstare_snort", "left_peek", "right_peek",
                    "web_preen", "jaw_rub", "cat_stretch", "breath_yawn", "mote_watch", "nest_tread", "low_peek", "tail_tease"));
    /** The Ragwing's: a quicker beat, and it is never still for long. */
    public static final DragonMotion.Nature RAGWING = new DragonMotion.Nature(
            1.4F, 1.05F, 15, 2.2F, java.util.List.of("look_about", "listen", "listen", "sniff", "gnaw", "bristle", "scratch", "shake", "shift_feet", "yawn", "tail_sweep", "wing_stretch", "chop_lick", "far_perk", "far_perk", "low_stretch"), 4.5F,
            java.util.List.of("slink_heed", "snatch_scent", "scrape_greet", "broadside_rattle", "nestle_groom", "left_perk", "right_perk",
                    "shoulder_rub", "dig_sniff", "flea_gnaw", "claw_scratch", "nothing_bristle", "rag_tend", "rim_peek", "tail_tease"));
    /** What either is told to do over whatever it is doing. */
    private static final java.util.List<String> CALLS = java.util.List.of("hurt", "flinch_left", "flinch_right", "shed_scale", "spit", "perch_roar", "replant",
            "roar_air", "breath_air", "stagger", "stagger_air", "hesitate", "recoil", "talons", "maul", "buffet");

    static {
        // so a test finds a clip missing from the files
        DragonMotion.names(SOVEREIGN, CALLS).forEach(n -> io.github.rowena151.endoverhaul.anim.Anims.name("cluster_dragon", n));
        DragonMotion.names(RAGWING, CALLS).forEach(n -> io.github.rowena151.endoverhaul.anim.Anims.name("wild_dragon", n));
    }

    /** Client: one-shots not yet drawn. */
    private final io.github.rowena151.endoverhaul.anim.MotionCalls calls = new io.github.rowena151.endoverhaul.anim.MotionCalls();
    /** Client: the attack pose of the last tick. */
    private int poseWas;
    /** Client: its {@link #beat} and what it watched, as of the last tick. */
    private DragonAttacks.Beat beatWas = DragonAttacks.Beat.NONE;
    private int watchedWas = Gaze.NOTHING;

    /** Client, each tick: the moves that belong to a change in what it is about. */
    private void moveTick() {
        var beat = beat();
        if (beat != beatWas && beat == DragonAttacks.Beat.RECOIL) call("recoil");
        if (beat != beatWas && beat == DragonAttacks.Beat.SIZE_UP) call("hesitate");
        beatWas = beat;
        int watched = entityData.get(WATCHING);
        if (watched != watchedWas && stance() == DragonMotion.Stance.PERCH && watching() instanceof net.minecraft.world.entity.player.Player) call("notice");
        watchedWas = watched;
    }

    public java.util.Queue<String> motionCalls() {
        return calls.waiting();
    }

    /** Client: does {@code move} over what it is doing (forgotten if it is not drawn within a few ticks). */
    private void call(String move) {
        calls.add(move, random.nextBoolean());
    }

    /** What it is doing, for its body to show (both sides; drawn on the client by DragonPoser). */
    public DragonMotion.Stance stance() {
        if (isDeadOrDying()) return DragonMotion.Stance.DEATH;
        if (rebornTicks() < REBORN_TICKS) return DragonMotion.Stance.REBORN;
        if (entityData.get(WINDUP)) return DragonMotion.Stance.HANG;
        switch (entityData.get(ATTACK_POSE)) {
            case DragonAttacks.POSE_HOVER, DragonAttacks.POSE_SETTLE, DragonAttacks.POSE_ROAR, DragonAttacks.POSE_BREATH -> { return DragonMotion.Stance.HANG; }
            case DragonAttacks.POSE_FLY -> { return DragonMotion.Stance.FLY; }
            case DragonAttacks.POSE_DIVE -> { return DragonMotion.Stance.CHARGE; }
            case DragonAttacks.POSE_RAKE -> { return DragonMotion.Stance.RAKE; }
            case DragonAttacks.POSE_CRASH -> { return DragonMotion.Stance.CRASH; }
            case DragonAttacks.POSE_LAND -> { return DragonMotion.Stance.LAND; }
            case DragonAttacks.POSE_STAND -> { return DragonMotion.Stance.ALERT; }
            case DragonAttacks.POSE_LEAP -> { return DragonMotion.Stance.TAKEOFF; }
            case DragonAttacks.POSE_MAUL -> { return DragonMotion.Stance.MAUL; }
            case DragonAttacks.POSE_SLAP -> { return DragonMotion.Stance.SLAP; }
            case DragonAttacks.POSE_BUFFET -> { return DragonMotion.Stance.BUFFET; }
            default -> {}
        }
        var phase = getPhaseManager().getCurrentPhase().getPhase();
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING_APPROACH
                || phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING) return DragonMotion.Stance.HANG;
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING) return DragonMotion.Stance.LAND;
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.TAKEOFF) return DragonMotion.Stance.TAKEOFF;
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING)
            return entityData.get(RESTING) ? mood() == DragonMood.REST_WATCH ? DragonMotion.Stance.REST_WATCH : DragonMotion.Stance.REST
                    : wakeTicks > 0 ? DragonMotion.Stance.WAKE
                    : switch (mood()) { case WARN -> DragonMotion.Stance.WARN; case FIGHTING -> DragonMotion.Stance.ALERT; default -> DragonMotion.Stance.PERCH; };
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_FLAMING) return DragonMotion.Stance.BREATH;
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_ATTACKING) return DragonMotion.Stance.ROAR;
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER) return DragonMotion.Stance.CHARGE;
        return DragonMotion.Stance.FLY; // DYING too: on its last health it still has to fly home, and falls when that is gone
    }

    /** What its body shows this frame (client). */
    public DragonMotion.Now motion(float partial) {
        var stance = stance();
        double x = getX() - xo, y = getY() - yo, z = getZ() - zo;
        float turn = net.minecraft.util.Mth.wrapDegrees((float) (getLatencyPos(5, partial)[0] - getLatencyPos(10, partial)[0])) * 4; // over five ticks
        float left = getHealth() / Math.max(1, getMaxHealth());
        boolean flying = flyingPose();
        return new DragonMotion.Now((tickCount % 96000 + partial) / 20F, getId() * 31 + 7, stance, (float) Math.sqrt(x * x + z * z) * 20,
                (float) y * 20, flying ? turn : 0, gathered(partial), net.minecraft.util.Mth.clamp((0.35F - left) / 0.25F, 0, 1), healing(), flying,
                stance == DragonMotion.Stance.DEATH ? (dragonDeathTime + partial) / 20F : Math.min(rebornTicks(), 100000) / 20F + partial / 20F,
                io.github.rowena151.endoverhaul.anim.Anims.tourPose(this));
    }

    /** Game time the dragon was reborn on the Heart, or -1 (synced once): it rises from the Heart before it flies. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Long> REBORN_AT =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.LONG);
    private static final int REBORN_TICKS = 80;
    /** The pose an attack under way wants (DragonAttacks.POSE_*; synced). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> ATTACK_POSE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    /** Server: its fight's attacks (change plan 2026-12-20: three phases, fourteen attacks). */
    private final DragonAttacks attacks = new DragonAttacks(this);

    public DragonAttacks attacks() {
        return attacks;
    }

    /** Whether a scripted attack is under way (both sides: its synced pose). */
    public boolean attacking() {
        int pose = entityData.get(ATTACK_POSE);
        return pose != DragonAttacks.POSE_NONE && pose != DragonAttacks.POSE_SETTLE;
    }

    /** How far it has gathered itself for a blow, in {@link #GATHER_STEPS}ths (synced): its glow swells with it. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Byte> GATHERED =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.BYTE);
    private static final int GATHER_STEPS = 10;
    /** Client: the same, eased. */
    private float gathered, gatheredO;

    /** How far it has gathered itself for a blow, 0 to 1 (client, eased). */
    public float gathered(float partial) {
        return net.minecraft.util.Mth.lerp(partial, gatheredO, gathered);
    }

    private void gatherTick() {
        if (level().isClientSide) {
            gatheredO = gathered;
            gathered += (entityData.get(GATHERED) / (float) GATHER_STEPS - gathered) * 0.35F;
            return;
        }
        double k = isDeadOrDying() ? 0 : windupLeft > 0 ? 1.0 - windupLeft / (double) Math.max(windupLeft, EndOverhaulConfig.dragonChargeWindup()) : attacks.gathering();
        byte step = (byte) Math.round(k * GATHER_STEPS);
        if (entityData.get(GATHERED) != step) entityData.set(GATHERED, step);
    }

    // ---- its temper and its eyes (docs/05, "Its temper") ----

    /** Its {@link DragonMood}, the attack under way (its ordinal, -1 none) and the id of what it looks at ({@link Gaze}); all synced. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Byte> MOOD =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.BYTE),
            BEAT = net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.BYTE),
            PLAYING = net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.BYTE);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> WATCHING =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    /** Ticks between two looks around. */
    private static final int LOOK_EVERY = 10;
    private final Gaze gaze = new Gaze();
    /** Server: game time someone was last near its perch, and of its last warning growl. */
    private long companyAt = Long.MIN_VALUE / 2, warnedAt = Long.MIN_VALUE / 2;

    @Override
    protected net.minecraft.world.entity.ai.control.BodyRotationControl createBodyControl() {
        return io.github.rowena151.endoverhaul.dragon.Gaze.body(this);
    }

    /** Shows a mood at once, up on its feet, for a film's client; {@link #lookAround} sets the real one. */
    public void showMood(DragonMood mood) {
        entityData.set(RESTING, false);
        entityData.set(MOOD, (byte) mood.ordinal());
    }

    /** How it takes whoever is near (both sides). */
    public DragonMood mood() {
        return DragonMood.values()[entityData.get(MOOD)];
    }

    /** The attack under way, vanilla's strafe and charge too, or null (both sides). */
    @org.jetbrains.annotations.Nullable
    public DragonFightPlan.Attack attackPlaying() {
        int i = entityData.get(PLAYING);
        return i < 0 ? null : DragonFightPlan.Attack.values()[i];
    }

    /** What it does between two attacks now (both sides). */
    public DragonAttacks.Beat beat() {
        return DragonAttacks.Beat.values()[entityData.get(BEAT)];
    }

    /** What it looks at, or null (both sides). */
    @org.jetbrains.annotations.Nullable
    public net.minecraft.world.entity.Entity watching() {
        int id = entityData.get(WATCHING);
        return id == Gaze.NOTHING ? null : level().getEntity(id);
    }

    /** Server, each tick: what it is about, for the clients to show. */
    private void moodTick(ServerLevel server) {
        var now = windupLeft > 0 ? DragonFightPlan.Attack.LANE_CHARGE : attacks.playing();
        byte playing = (byte) (now == null ? -1 : now.ordinal());
        if (entityData.get(PLAYING) != playing) entityData.set(PLAYING, playing);
        byte beat = (byte) attacks.beat().ordinal();
        if (entityData.get(BEAT) != beat) entityData.set(BEAT, beat);
        upFor = entityData.get(RESTING) || flyingPose() ? 0 : upFor + 1;
        // an End dragon's goals are never asked: the only one it has is what it does about people (alive/antic)
        if (calm() && !isDeadOrDying() && !attacking() && !isStaggered()) {
            if ((tickCount + getId()) % 2 == 0) goalSelector.tick(); // as vanilla does: asked every other tick
            else goalSelector.tickRunningGoals(false);
            io.github.rowena151.endoverhaul.alive.antic.GreatAntics.meet(this);
            // it doesn't lie down in the middle of something
            if (io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(this) != null) stirUntil = Math.max(stirUntil, server.getGameTime() + 20);
        } else if (io.github.rowena151.endoverhaul.alive.antic.Antics.at(this) != null || io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(this) != null) goalSelector.getAvailableGoals().forEach(g -> {
            if (g.isRunning()) g.stop();
        });
        if (tickCount % LOOK_EVERY == 0) lookAround(server);
        // vanilla's scan breathes on anyone within 20 blocks once it has run a second: a calm dragon only looks at them
        if (calm() && getPhaseManager().getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.SittingScanningAccessor scan) scan.endoverhaul$setScanningTime(0);
    }

    /** Server: ticks it has been up on its feet. */
    private int upFor;
    /** Ticks its clips take to get it on its feet, and to growl at someone. */
    private static final int GOT_UP = 70, GROWLED = 62;

    /** Server: standing on its perch at peace, with nothing under way that a small show for somebody would cut into. */
    public boolean atEase() {
        return calm() && upFor > GOT_UP && level().getGameTime() - warnedAt > GROWLED;
    }

    /** Server: on the wing at peace, on its rounds. */
    public boolean cruising() {
        return calm() && flyingPose() && getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN;
    }

    /** Server: takes in who is near. Public for tests, which hold its other ticks. */
    public void lookAround(ServerLevel server) {
        long time = server.getGameTime();
        var near = Gaze.noticed(this, io.github.rowena151.endoverhaul.config.DragonMoodConfig.WATCH.get());
        boolean calm = calm(), curled = entityData.get(RESTING);
        boolean perched = getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING;
        DragonMood mood = DragonMood.of(calm, perched, curled, weather == io.github.rowena151.endoverhaul.weather.WeatherKind.HUSH,
                near == null ? -1 : near.distanceTo(this), io.github.rowena151.endoverhaul.config.DragonMoodConfig.WARN.get());
        if (mood == DragonMood.WARN || mood == DragonMood.REST_WATCH) {
            // someone new: it gets up for a look at them; whoever comes close it stands over for as long as they stay
            boolean fresh = time - companyAt > io.github.rowena151.endoverhaul.config.DragonMoodConfig.FORGET.i();
            companyAt = time;
            int up = mood == DragonMood.WARN ? 60 : fresh ? io.github.rowena151.endoverhaul.config.DragonMoodConfig.NOTICE.i() : 0;
            if (up > 0 && !neverStirs) {
                if (curled) stirNow(up);
                else stirUntil = Math.max(stirUntil, time + up);
            }
            if (mood == DragonMood.WARN && time - warnedAt >= io.github.rowena151.endoverhaul.config.DragonMoodConfig.WARN_EVERY.i()) {
                warnedAt = time;
                io.github.rowena151.endoverhaul.alive.antic.GreatPastimes.drop(this);
                if (!curled) playAction("perch_roar");
                if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_GROWL.get(), 4.0F, 0.75F);
            }
        } else if (near != null && mood == DragonMood.ALERT && perched) companyAt = time;
        if (entityData.get(MOOD) != (byte) mood.ordinal()) entityData.set(MOOD, (byte) mood.ordinal());
        var at = eyesOn(server, mood, near);
        int id = at == null ? Gaze.NOTHING : at.getId();
        if (entityData.get(WATCHING) != id) entityData.set(WATCHING, id);
    }

    /** What it has its eyes on: whom it fights or warns, else now one thing and now another. */
    @org.jetbrains.annotations.Nullable
    private net.minecraft.world.entity.Entity eyesOn(ServerLevel server, DragonMood mood, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.player.Player near) {
        if (isDeadOrDying() || isStaggered() || mood == DragonMood.ASLEEP || attacks.diving()) return gaze.fix(null);
        if (mood == DragonMood.WARN || mood == DragonMood.REST_WATCH) return gaze.fix(near);
        if (io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(this) != null) return gaze.fix(null); // its own business has its eyes
        var minds = io.github.rowena151.endoverhaul.alive.antic.GreatAntics.minds(this);
        if (minds != null && mood != DragonMood.FIGHTING) return gaze.fix(minds);
        if (mood != DragonMood.FIGHTING) return gaze.glance(this, io.github.rowena151.endoverhaul.config.DragonMoodConfig.WATCH.get(), LOOK_EVERY);
        var victim = attacks.victim();
        if (victim != null && victim.isAlive() && victim.level() == server) return gaze.fix(victim);
        net.minecraft.world.entity.player.Player best = null;
        for (var p : server.players()) if (fighters.has(p.getUUID()) && p.isAlive() && (best == null || p.distanceToSqr(this) < best.distanceToSqr(this))) best = p;
        return gaze.fix(best != null ? best : near);
    }

    void setAttackPose(int pose) {
        if (entityData.get(ATTACK_POSE) != pose) entityData.set(ATTACK_POSE, pose);
    }

    /**
     * The phase of its fight: Tower Watch while a crystal on its towers stands, Unbound at or under
     * {@code dragonAttacks.phase3Health}, the Hunt between; never one before what this fight has reached. A wild dragon (no towers) is always hunting.
     */
    public DragonFightPlan.Phase fightPhase() {
        if (isWild()) return DragonFightPlan.Phase.HUNT;
        return attacks.reached(DragonFightPlan.phase(crystalsAlive(), getHealth() / Math.max(1.0F, getMaxHealth()),
                io.github.rowena151.endoverhaul.config.DragonAttackConfig.PHASE3.get()));
    }

    /** Hanging in the air before a charge (synced; it gathers itself, then dives). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> WINDUP =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    /** Server: ticks of wind-up left, and where the charge will fly (where its target stood when the wind-up began). */
    private int windupLeft;
    @org.jetbrains.annotations.Nullable
    private net.minecraft.world.phys.Vec3 windupTarget;
    /** Server: the current charge has already wound up (so it is not held a second time). */
    private boolean chargeWound;
    /** Server: its height when the wind-up began; it rises {@link #WINDUP_RISE} above it. */
    private double windupFloor;
    private static final double WINDUP_RISE = 8.0;
    /** Server: the last tick it sat on its perch. */
    private int satAt = Integer.MIN_VALUE / 2;
    /** Server: game time its perch cycle next brings it down (0 = not yet scheduled). */
    private long nextPerchAt;
    /** Curled up on its perch while no one is near (synced; the client plays lie_down then rest_curled). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> RESTING =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    /** Ticks of wake_up still to play after resting ends. Server: ticks no player has been near. */
    private int wakeTicks, aloneTicks;
    /** wake_up's length (3.4 s): it stays sitting while it wakes, then roars. */
    private static final int WAKE_TICKS = 68;
    /** Server: ticks left of waking up before it attacks. */
    private int waking;
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache = software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

    /**
     * Whether a crystal is healing it now. Vanilla points nearestCrystal at any crystal within 32 blocks, on the client
     * too, whether or not it heals; the overlay drives head and chest, so it must play only while the beam mends a
     * wound, or it holds the head in the healing pose through every other move near the pillars.
     */
    private boolean healing() {
        return nearestCrystal != null && !nearestCrystal.isRemoved() && !isDeadOrDying() && getHealth() < getMaxHealth();
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        // DragonPoser poses it: this only carries the server's one-shots to the client
        controllers.add(io.github.rowena151.endoverhaul.anim.MotionCalls.carrier(this, "cluster_dragon", this::call, ACTIONS));
        controllers.add(io.github.rowena151.endoverhaul.anim.MotionCalls.manners(this, clip -> RAGWING.manners().contains(clip) ? "wild_dragon" : "cluster_dragon", this::call));
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(REBORN_AT, -1L);
        builder.define(RESTING, false);
        builder.define(WINDUP, false);
        builder.define(WILD, false);
        builder.define(SCALE, 1.0F);
        builder.define(AGE, -1);
        builder.define(TUCKED, false);
        builder.define(STAGGERED, false);
        builder.define(BOUND, false);
        builder.define(ATTACK_POSE, 0);
        builder.define(GATHERED, (byte) 0);
        builder.define(MOOD, (byte) DragonMood.ALERT.ordinal());
        builder.define(PLAYING, (byte) -1);
        builder.define(BEAT, (byte) 0);
        builder.define(WATCHING, Gaze.NOTHING);
    }

    @Override
    public void onSyncedDataUpdated(net.minecraft.network.syncher.EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SCALE.equals(key)) resize();
    }

    /** Marks a dragon just reborn on the Heart: its first seconds play the resummon (a start time, so a late watcher
     *  sees the right part of it and nothing is sent each tick). */
    public void markReborn() {
        entityData.set(REBORN_AT, level().getGameTime());
        if (arriving) moveTo(getFightOrigin().getX() + 0.5, arrivalY, getFightOrigin().getZ() + 0.5, getYRot(), 0.0F); // high over the Heart, not out on its circle
    }

    /** Ticks since the dragon was reborn on the Heart (a large number if it never was). */
    private long rebornTicks() {
        long at = entityData.get(REBORN_AT);
        return at < 0 ? Long.MAX_VALUE : level().getGameTime() - at;
    }

    /** Plays a one-shot (hurt, shed_scale, spit, perch_roar, replant) on every watching client. */
    public void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(ACTION, anim);
    }

    @Override
    protected boolean reallyHurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        boolean hurt = super.reallyHurt(source, amount);
        if (hurt) {
            playAction("hurt");
            if (!level().isClientSide) attacks.battered(amount, source.getSourcePosition());
        }
        return hurt;
    }
    private CellPos cell = new CellPos(0, 0);
    private int crystals;
    /** Never counted yet: far enough back that now minus it cannot overflow (Long.MIN_VALUE did, so it never counted). */
    private long crystalsCountedAt = Long.MIN_VALUE / 2;

    public ClusterDragon(EntityType<? extends EnderDragon> type, Level level) {
        super(type, level); // it keeps this type only by EnderDragonTypeMixin: vanilla's constructor passes on its own
        growLegs();
        var hp = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(io.github.rowena151.endoverhaul.config.DragonAttackConfig.HEALTH.get());
        setHealth(getMaxHealth());
    }

    /** Vanilla's dragon has no box for a leg: ours has four, after vanilla's eight, so a blow or an arrow at a leg is one at its body. */
    private void growLegs() {
        var parts = java.util.Arrays.copyOf(getSubEntities(), DragonBoxes.Part.values().length);
        for (int i = DragonBoxes.VANILLA; i < parts.length; i++) parts[i] = new net.minecraft.world.entity.boss.EnderDragonPart(this, "leg", 2.0F, 3.0F);
        ((EnderDragonAccessor) this).endoverhaul$setSubEntities(parts);
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1); // the parts' ids follow its own
    }

    /** Where its boxes are in its pose, on both sides (null while its constructor runs), and for which of the two dragons. */
    @org.jetbrains.annotations.Nullable
    private DragonBoxes boxes;
    private boolean boxesWild;
    /** Degrees its head is turned to its right and down. */
    private float[] look = new float[2];

    /** Both sides, once a tick as vanilla places its parts: every box on what is drawn of it. */
    public void layParts() {
        if (boxes == null || boxesWild != isWild()) boxes = new DragonBoxes(boxesWild = isWild());
        boxes.tick(stance(), look[0], look[1]);
        float heading = (float) getLatencyPos(7, 1.0F)[0], roll = roll(1), tip = tip(1), low = renderDrop(1), scale = renderScale();
        var parts = getSubEntities();
        for (var p : DragonBoxes.Part.values()) {
            var part = parts[p.ordinal()];
            // sized anew only once it shows: a pose changes a little every tick
            if (Math.abs(part.getBbWidth() - boxes.width(p) * scale) > SIZED || Math.abs(part.getBbHeight() - boxes.height(p) * scale) > SIZED) part.refreshDimensions();
            double[] at = boxes.at(p, heading, roll, tip, low, scale);
            part.setPos(getX() + at[0], getY() + at[1], getZ() + at[2]);
        }
    }

    /**
     * Its jaws, on both sides: ahead of the head part, or (a dragon with no AI, whose parts never move) a point ahead of its body
     * where the head would be.
     */
    @Override
    public Vec3 raySource(float partialTick) {
        Vec3 h = new Vec3(net.minecraft.util.Mth.lerp(partialTick, head.xo, head.getX()), net.minecraft.util.Mth.lerp(partialTick, head.yo, head.getY()) + head.getBbHeight() * 0.5,
                net.minecraft.util.Mth.lerp(partialTick, head.zo, head.getZ())), at = getPosition(partialTick);
        double s = renderScale();
        if (h.distanceToSqr(at) < 400.0 * s * s) {
            // out of its jaws, ahead of the head's box the way the neck holds it, not out of the skull's middle
            var neck = getSubEntities()[1];
            Vec3 way = new Vec3(head.getX() - neck.getX(), head.getY(0.5) - neck.getY(0.5), head.getZ() - neck.getZ());
            return way.lengthSqr() < 1.0E-4 ? h : h.add(way.normalize().scale(head.getBbWidth() * 0.6));
        }
        double yaw = Math.toRadians(getYRot());
        return at.add(Math.sin(yaw) * 7.0 * s, 1.0 * s, -Math.cos(yaw) * 7.0 * s);
    }

    /** Blocks a box may be too large or too small before it is made to fit. */
    private static final float SIZED = 0.08F;

    /** How large {@code part} is now, or null before its boxes are laid. */
    @org.jetbrains.annotations.Nullable
    public net.minecraft.world.entity.EntityDimensions partSize(net.minecraft.world.entity.boss.EnderDragonPart part) {
        if (boxes == null) return null;
        var parts = getSubEntities();
        for (int i = 0; i < parts.length; i++) if (parts[i] == part) {
            var p = DragonBoxes.Part.values()[i];
            return net.minecraft.world.entity.EntityDimensions.scalable(boxes.width(p) * renderScale(), boxes.height(p) * renderScale());
        }
        return null;
    }

    /** Whether its head or its neck, as drawn, touches {@code e}. */
    public boolean touches(net.minecraft.world.entity.Entity e) {
        var parts = getSubEntities();
        return e.getBoundingBox().intersects(parts[DragonBoxes.Part.HEAD.ordinal()].getBoundingBox()) || e.getBoundingBox().intersects(parts[DragonBoxes.Part.NECK.ordinal()].getBoundingBox());
    }

    /** Degrees it banks into its turns: rolled by how fast its heading is swinging (as vanilla's renderer does, by -1.5x the heading swing). */
    public float roll(float partial) {
        float turn = net.minecraft.util.Mth.wrapDegrees((float) (getLatencyPos(5, partial)[0] - getLatencyPos(10, partial)[0]));
        return net.minecraft.util.Mth.clamp(-turn * 1.5F, -25.0F, 25.0F) * flight(partial);
    }

    /** How much of its bank and its climb show: all in flight, none on its feet. */
    private float flight(float partial) {
        return net.minecraft.util.Mth.clamp((renderDrop(partial) - (float) DragonAttacks.CRASH_HEIGHT) / (DROP - (float) DragonAttacks.CRASH_HEIGHT), 0, 1);
    }

    /** Degrees its body is tipped by its climb; it leans into one by itself, and rears where it hangs (DragonMotion), so little is left. */
    public float tip(float partial) {
        float climb = (float) (getLatencyPos(5, partial)[1] - getLatencyPos(10, partial)[1]);
        return net.minecraft.util.Mth.clamp(climb * 0.7F, -3.2F, 2.4F) * levelling(partial) * 10.0F * flight(partial);
    }

    /** How far the model is lowered (blocks), eased between flight (the flight animations lift the body) and
     *  standing poses so a phase change never jumps. */
    private float drop, dropO;
    /** How much the renderer pitches it by its climb: little where it hangs, or it would tip onto its back. */
    private float levelling = 1, levellingO = 1;

    public float levelling(float partial) {
        return net.minecraft.util.Mth.lerp(partial, levellingO, levelling);
    }

    /** Ticks into its takeoff. */
    private int springing;
    /** Blocks the standing model is lowered in flight, so its body (lifted by the flight animations) meets the hitbox. */
    public static final float DROP = 4.5F;

    public float renderDrop(float partialTick) {
        return net.minecraft.util.Mth.lerp(partialTick, dropO, drop);
    }

    /** True while the base animation flies (the body lifted above the root): hovering counts, landing does not. */
    private boolean flyingPose() {
        if (isDeadOrDying() || entityData.get(ATTACK_POSE) == DragonAttacks.POSE_SETTLE) return true;
        if (onFoot(entityData.get(ATTACK_POSE))) return false;
        var phase = getPhaseManager().getCurrentPhase().getPhase();
        return phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING
                && phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING
                && phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_FLAMING
                && phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_ATTACKING
                && rebornTicks() >= REBORN_TICKS; // the resummon rises from the Heart in a standing pose
    }

    public CellPos cell() {
        return cell;
    }

    public void setCell(CellPos cell) {
        this.cell = cell;
    }

    /** Server: 0 for a cluster's own portal dragon, else the number of the wild nest it belongs to (V1-A). */
    private int wild;
    /** Synced so the client draws a wild dragon smaller. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> WILD =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    /**
     * Its size as a share of the portal dragon's, set by the server ({@code wildDragons.renderScale} for a wild dragon)
     * and synced, so its model, its own box and its part hit boxes on every side follow the one number.
     */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Float> SCALE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.FLOAT);

    /** 0 for the cluster's portal dragon, else its wild nest's number. */
    public int wild() {
        return wild;
    }

    public boolean isWild() {
        return entityData.get(WILD);
    }

    /** To players an Eyrie's dragon is the Eyrie Sovereign and a wild one a Ragwing. */
    @Override
    protected net.minecraft.network.chat.Component getTypeName() {
        return isWild() ? net.minecraft.network.chat.Component.translatable("entity.endoverhaul.wild_dragon") : super.getTypeName();
    }

    /**
     * Makes it a wild dragon of nest {@code wild} (0: the portal dragon): smaller ({@code wildDragons.renderScale}) and
     * weaker ({@code wildDragons.health}), the fight on its own nest and not the portal's.
     */
    public void setWild(int wild) {
        this.wild = wild;
        entityData.set(WILD, wild != 0);
        entityData.set(SCALE, kindScale() * (float) ageParams().scale());
        if (wild != 0) {
            var hp = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
            if (hp != null) hp.setBaseValue(EndOverhaulConfig.wildDragonHealth());
            setHealth(getMaxHealth());
        }
    }

    /** The key of the domain it belongs to ({@link io.github.rowena151.endoverhaul.lattice.Domain#key}). */
    public long domainKey() {
        return io.github.rowena151.endoverhaul.lattice.Domain.key(cell, wild);
    }

    /**
     * How big it is as a share of the portal dragon (1 for the portal dragon, {@code wildDragons.renderScale} for a
     * wild one): the model is drawn at it and its box and part hit boxes are sized and placed by it (see
     * {@code mixin.DragonPartScaleMixin}).
     */
    public float renderScale() {
        return entityData.get(SCALE);
    }

    // ---- age (docs/20, "Dragon variants") ----

    /** Its age step (synced, for its look): 0 a young adult .. {@code dragonAge.steps} old; -1 ageless (outside the End: plain). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> AGE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.INT);

    /** Its size before age: the portal dragon's 1, a wild one's {@code wildDragons.renderScale}. */
    private float kindScale() {
        return wild != 0 || entityData.get(WILD) ? (float) EndOverhaulConfig.wildDragonScale() : 1.0F;
    }

    /** Its age step (0 young .. {@code dragonAge.steps} old). */
    public int ageStep() {
        return entityData.get(AGE);
    }

    /** Its look by age: {@link DragonAge#YOUNG}, {@link DragonAge#ADULT} or {@link DragonAge#OLD}. */
    public int ageLook() {
        int step = ageStep();
        return step < 0 ? DragonAge.ADULT : DragonAge.look(step, io.github.rowena151.endoverhaul.config.YoungDragonConfig.ageSteps());
    }

    /** What its age does to it: size, speed, breath (nothing while ageless). */
    public DragonAge.Params ageParams() {
        int step = ageStep();
        return step < 0 ? DragonAge.Params.PLAIN : io.github.rowena151.endoverhaul.config.YoungDragonConfig.params(step);
    }

    /** Sets its age step (the server, from its domain's age; tests). Its size follows. */
    public void setAgeStep(int step) {
        int s = step < 0 ? -1 : Math.min(step, io.github.rowena151.endoverhaul.config.YoungDragonConfig.ageSteps());
        if (s != ageStep()) entityData.set(AGE, s);
        float scale = kindScale() * (float) ageParams().scale();
        if (scale != renderScale()) entityData.set(SCALE, scale);
    }

    /** Server: reads its domain's age from the registry (since the world began, or since it came back). */
    public void refreshAge(ServerLevel server) {
        // domains (and so ages) are the End's; elsewhere, and as a prop (no AI: the tour, tests), it keeps the age it was given
        if (server.dimension() != Level.END || isNoAi()) return;
        var entry = io.github.rowena151.endoverhaul.domain.DomainRegistry.get(server.getServer()).peek(domainKey());
        long now = server.getGameTime();
        long age = entry == null ? now : DragonAge.ageTicks(entry.state() == io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE,
                entry.firstSeen(), entry.stateSince(), now);
        setAgeStep(DragonAge.step(age, io.github.rowena151.endoverhaul.config.YoungDragonConfig.ageStepTicks(),
                io.github.rowena151.endoverhaul.config.YoungDragonConfig.ageSteps()));
    }

    /** Flies at its age's speed: vanilla's flight pushes it on through this, once a tick. */
    @Override
    public void moveRelative(float amount, Vec3 relative) {
        super.moveRelative(level().isClientSide ? amount : amount * (float) ageParams().speed(), relative);
    }

    // ---- the hunt for whoever hurt its young (docs/20, "Young dragons") ----

    /** Server: its own perch while it hunts away from it (null when not hunting), until when, and whom. */
    @org.jetbrains.annotations.Nullable private BlockPos huntHome;
    private long huntUntil;
    @org.jetbrains.annotations.Nullable private java.util.UUID huntTarget;

    /** Whether it is out hunting whoever hurt one of its young. */
    public boolean isHunting() {
        return huntHome != null;
    }

    @org.jetbrains.annotations.Nullable
    public java.util.UUID huntTarget() {
        return huntTarget;
    }

    /**
     * One of its young was hurt by {@code attacker} near {@code where}: it wakes, takes its fight there (its flight
     * nodes round that spot) and goes for the attacker until {@code ticks} after the last hurt, then flies home.
     */
    public void huntFor(net.minecraft.world.entity.player.Player attacker, BlockPos where, int ticks) {
        if (level().isClientSide) return;
        if (huntHome == null) huntHome = getFightOrigin();
        huntTarget = attacker.getUUID();
        huntUntil = level().getGameTime() + ticks;
        setFightOrigin(where);
        java.util.Arrays.fill(((EnderDragonAccessor) this).endoverhaul$nodes(), null);
        provoke();
        provokedUntil = Math.max(provokedUntil, huntUntil);
        addFighter(attacker);
        endPatrol();
        strafe(attacker);
        if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_ROAR.get(), 8.0F, 1.0F);
    }

    /** Its attacks' Breath Strafe: vanilla's strafe and fireball at {@code p}, with the strafe telegraph. */
    void strafeAt(net.minecraft.world.entity.player.Player p) {
        strafe(p);
    }

    private void strafe(net.minecraft.world.entity.player.Player p) {
        var phases = getPhaseManager();
        if (phases.getCurrentPhase().isSitting()) {
            entityData.set(RESTING, false);
            phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.TAKEOFF);
            return;
        }
        phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.STRAFE_PLAYER);
        phases.getPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.STRAFE_PLAYER).setTarget(p);
    }

    /** Server, each second: keeps after its quarry while the hunt lasts, then goes home to its own perch. */
    private void huntTick(ServerLevel server) {
        if (huntHome == null) return;
        net.minecraft.world.entity.player.Player p = huntTarget == null ? null : server.getPlayerByUUID(huntTarget);
        boolean over = server.getGameTime() >= huntUntil || p == null || !p.isAlive() || p.level() != server || p.isSpectator();
        if (over) {
            setFightOrigin(huntHome);
            endLanding(); // a way down laid to its quarry's side is not the way home
            huntHome = null;
            huntTarget = null;
            java.util.Arrays.fill(((EnderDragonAccessor) this).endoverhaul$nodes(), null);
            if (!getPhaseManager().getCurrentPhase().isSitting() && !takenLastBlow())
                getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
            return;
        }
        if (getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN
                && distanceToSqr(p) < 160.0 * 160.0)
            strafe(p);
    }

    /** Its own box and every part's to the current scale (the parts are placed by it on their next tick). */
    private void resize() {
        refreshDimensions();
        for (var part : getSubEntities()) part.refreshDimensions();
    }

    @Override
    protected net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        // Read before the synced data exists while the constructor sizes it: full size then.
        var full = super.getDefaultDimensions(pose);
        float s = entityData == null ? 1.0F : renderScale();
        return s == 1.0F ? full : full.scale(s);
    }

    /**
     * How far it looks for a crystal to heal from: its pillars stand up to {@code pillarRingMax} from the perch and it
     * circles up to 60 out the other side, so a crystal anywhere on its pillars can reach it (vanilla: 32).
     */
    public static double crystalReach() {
        return Math.max(32.0, EndOverhaulConfig.pillarRingMax() + 64.0);
    }

    /** Live crystals on this perch's pillars, counted at most once a second. */
    public int crystalsAlive() {
        long now = level().getGameTime();
        if (now - crystalsCountedAt >= 20) {
            BlockPos o = getFightOrigin();
            int r = EndOverhaulConfig.pillarRingMax() + 12;
            crystals = level().getEntitiesOfClass(EndCrystal.class, new AABB(o).inflate(r, 96, r)).size();
            crystalsCountedAt = now;
        }
        return crystals;
    }

    /** Whether its flight nodes were laid with all the land under them loaded. */
    private boolean nodesOnLand;

    /** Vanilla's 24 flight nodes (rings of 60, 40 and 20), centered on the perch and never below it. */
    @Override
    public int findClosestNode() {
        Node[] nodes = ((EnderDragonAccessor) this).endoverhaul$nodes();
        if (nodes[0] == null || !nodesOnLand) {
            BlockPos o = getFightOrigin();
            // A column not loaded reads as the void: a circle laid over it would run straight through the towers and
            // hills there, so until every node's land has loaded the circle is laid again each time it is asked for.
            nodesOnLand = true;
            for (int i = 0; i < 24; i++) {
                int up = 5, x, z;
                if (i < 12) {
                    x = Mth.floor(60.0F * Mth.cos(2.0F * (-(float) Math.PI + (float) (Math.PI / 12) * i)));
                    z = Mth.floor(60.0F * Mth.sin(2.0F * (-(float) Math.PI + (float) (Math.PI / 12) * i)));
                } else if (i < 20) {
                    x = Mth.floor(40.0F * Mth.cos(2.0F * (-(float) Math.PI + (float) (Math.PI / 8) * (i - 12))));
                    z = Mth.floor(40.0F * Mth.sin(2.0F * (-(float) Math.PI + (float) (Math.PI / 8) * (i - 12))));
                    up += 10;
                } else {
                    x = Mth.floor(20.0F * Mth.cos(2.0F * (-(float) Math.PI + (float) (Math.PI / 4) * (i - 20))));
                    z = Mth.floor(20.0F * Mth.sin(2.0F * (-(float) Math.PI + (float) (Math.PI / 4) * (i - 20))));
                }
                if (!level().hasChunk((o.getX() + x) >> 4, (o.getZ() + z) >> 4)) nodesOnLand = false;
                int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.heightmapPos(level(), Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(o.getX() + x, 0, o.getZ() + z)).getY();
                int y = Math.max(o.getY() + 10, ground + up);
                nodes[i] = new Node(o.getX() + x, y, o.getZ() + z);
            }
            int[] adj = ((EnderDragonAccessor) this).endoverhaul$nodeAdjacency();
            int[] vanilla = {6146, 8197, 8202, 16404, 32808, 32848, 65696, 131392, 131712, 263424, 526848, 525313, 1581057, 3166214,
                    2138120, 6373424, 4358208, 12910976, 9044480, 9706496, 15216640, 13688832, 11763712, 8257536};
            System.arraycopy(vanilla, 0, adj, 0, 24);
        }
        return findClosestNode(getX(), getY(), getZ());
    }

    /** The players who have attacked it: only they see its boss bar and hear the fight music. */
    private final io.github.rowena151.endoverhaul.entity.BossFighters fighters = new io.github.rowena151.endoverhaul.entity.BossFighters();

    public io.github.rowena151.endoverhaul.entity.BossFighters fighters() {
        return fighters;
    }

    /** Its max-health modifier while more than one player fights it ({@code dragonCombat.healthPerFighter}). */
    private static final net.minecraft.resources.ResourceLocation FIGHT_HEALTH = io.github.rowena151.endoverhaul.EndOverhaul.id("dragon_fighters");
    /** Server: the fighters its health is scaled for (1 alone); it only grows during a fight (saved). */
    private int fightSize = 1;

    public int fightSize() {
        return fightSize;
    }

    /** A player attacked it: they join the fight, and its health grows if they are one more than it was scaled for. */
    private void addFighter(net.minecraft.world.entity.player.Player p) {
        // a machine's fake player is no one: it neither sees the bar nor makes the dragon tougher or its kill richer
        if (p instanceof net.neoforged.neoforge.common.util.FakePlayer) return;
        fighters.attackedBy(p);
        int n = DragonCombatRules.fightSize(fighters.size(), io.github.rowena151.endoverhaul.config.DragonCombatConfig.maxFighters());
        if (n > fightSize) setFightSize(n);
    }

    /**
     * Scales its max health for {@code n} fighters ({@code dragonCombat.healthPerFighter}), keeping the share of health it
     * has, so a fight that grows does not hand back a fresh dragon and one that shrinks does not leave it half dead.
     */
    public void setFightSize(int n) {
        var hp = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (hp == null || level().isClientSide || isDeadOrDying() || dragonDeathTime > 0) return;
        float share = Mth.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F);
        fightSize = Math.max(1, n);
        hp.removeModifier(FIGHT_HEALTH);
        double m = DragonCombatRules.healthMultiplier(fightSize, io.github.rowena151.endoverhaul.config.DragonCombatConfig.healthPerFighter());
        if (m != 1.0) hp.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(FIGHT_HEALTH, m - 1.0,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        setHealth(Math.max(1.0F, share * getMaxHealth()));
    }

    /** The fighters its kill pays for: as many as its health was scaled for, or more if more were fighting at the end. */
    public int rewardFighters() {
        return Math.max(fightSize, DragonCombatRules.fightSize(fighters.size(), io.github.rowena151.endoverhaul.config.DragonCombatConfig.maxFighters()));
    }

    /** Server, each second (and tests): a fight that is over (no fighter left, calm again) gives back its own health. */
    public void fightOverTick(ServerLevel server) {
        // the Eyrie's fight prunes its fighters with its bar; a wild dragon has no bar, so it prunes its own
        if (wild != 0) fighters.prune(this, server.players(), EndOverhaulConfig.dragonBarRange());
        if (fightSize > 1 && fighters.isEmpty() && server.getGameTime() >= provokedUntil) setFightSize(1);
    }

    /** Tests: its provocation runs out now. */
    public void calmNowForTests() {
        provokedUntil = 0;
    }

    /** The player who dealt the killing blow, kept through the 10 s death (vanilla forgets kill credit after 5 s). */
    @org.jetbrains.annotations.Nullable
    private java.util.UUID slayer;

    @org.jetbrains.annotations.Nullable
    public java.util.UUID slayer() {
        return slayer;
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource src) {
        if (slayer == null && !isRemoved()) {
            // a blast no player set off was blamed on a player as it landed (hurt): they hold the kill credit
            net.minecraft.world.entity.Entity by = blamedNow != null ? blamedNow
                    : src.getEntity() instanceof net.minecraft.world.entity.player.Player ? src.getEntity() : getKillCredit();
            // A machine's fake player never counts: no real player could then ever lift the Heart.
            if (by instanceof net.minecraft.world.entity.player.Player pl && !(pl instanceof net.neoforged.neoforge.common.util.FakePlayer)) {
                slayer = pl.getUUID();
                // A wild dragon is no boss: its kill earns neither Free the End nor the Monsters Hunted line.
                if (wild == 0 && pl instanceof net.minecraft.server.level.ServerPlayer sp) awardVanillaKill(sp);
                // Everyone in the fight freed the End, not only who struck last: it opens the sky to each of them.
                if (wild == 0 && level() instanceof ServerLevel server)
                    for (var f : server.players()) if (fighters.has(f.getUUID())) awardVanillaKill(f);
                io.github.rowena151.endoverhaul.ModAdvancements.moment(pl, wild == 0 ? io.github.rowena151.endoverhaul.advancement.Moment.DOMAIN_DRAGON_SLAIN : io.github.rowena151.endoverhaul.advancement.Moment.WILD_DRAGON_SLAIN);
            }
        }
        super.die(src);
    }

    /** The vanilla dragon is cut, so nothing in the world is a minecraft:ender_dragon: a cluster dragon's slayer, and everyone in its last fight, earns
     *  the advancements vanilla gives for one (Free the End, which opens its branch, and its line in Monsters Hunted). */
    public static void awardVanillaKill(net.minecraft.server.level.ServerPlayer p) {
        award(p, "end/kill_dragon", "killed_dragon");
        award(p, "adventure/kill_all_mobs", "minecraft:ender_dragon");
    }

    private static void award(net.minecraft.server.level.ServerPlayer p, String advancement, String criterion) {
        var holder = p.server.getAdvancements().get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(advancement));
        if (holder != null) p.getAdvancements().award(holder, criterion);
    }

    @Override
    public void remove(RemovalReason reason) {
        boolean first = !isRemoved();
        super.remove(reason);
        if (!first || !(level() instanceof ServerLevel server)) return;
        if (reason == RemovalReason.KILLED) ClusterFights.onKilled(server, this);
        else if (reason == RemovalReason.DISCARDED) ClusterFights.onDiscarded(server, this);
    }

    @Override
    public void tick() {
        super.tick();
        settle();
        if (level().isClientSide) {
            int posed = entityData.get(ATTACK_POSE);
            if (posed != poseWas) {
                if (posed == DragonAttacks.POSE_ROAR) call("roar_air");
                else if (posed == DragonAttacks.POSE_BREATH) call("breath_air");
            }
            poseWas = posed;
            moveTick();
            calls.tick();
        }
        // A dragon that is not its cluster's recorded dragon (a stale copy reloaded with an old chunk, or a leftover
        // in a slain domain) leaves, so a cluster never has two.
        if (level() instanceof ServerLevel server && tickCount % 100 == 0 && dragonDeathTime == 0 && !ClusterFights.isCurrent(server, this)) {
            discard();
            return;
        }
        if (level() instanceof ServerLevel server && dragonDeathTime == 0 && tickCount % EndOverhaulConfig.xpTrailInterval() == 0) trailXp(server);
        if (!level().isClientSide && dragonDeathTime == 0) lastBlowTick();
        bodyTick();
        gatherTick();
        if (resting && !entityData.get(RESTING)) wakeTicks = WAKE_TICKS;
        else if (wakeTicks > 0) wakeTicks--;
        resting = entityData.get(RESTING);
        if (!level().isClientSide && dragonDeathTime == 0 && rebornTicks() >= REBORN_TICKS) {
            if (level() instanceof ServerLevel server) {
                if (tickCount % io.github.rowena151.endoverhaul.config.YoungDragonConfig.ageCheckTicks() == 1) refreshAge(server);
                if (tickCount % 20 == 0) huntTick(server);
            }
            if (tickCount % 20 == 0) restCycle();
            if (!isNoAi()) flightTick();
            if (!isNoAi() && level() instanceof ServerLevel server) moodTick(server);
            yHeadRot = getYRot(); // vanilla's takeoff and fireball read where its head points
        }
        // its body is drawn at the heading it had a moment ago, and a dragon's heading points out behind it
        if (isDeadOrDying()) return;
        look = Gaze.look(this, entityData.get(WATCHING), (float) getLatencyPos(7, 1.0F)[0] + 180.0F, new net.minecraft.world.phys.Vec3(head.getX(), head.getY(0.5), head.getZ()), Math.abs(look[0]) > 0.01F);
        if (!level().isClientSide) return;
        yHeadRot = yBodyRot + look[0];
        setXRot(look[1]);
    }

    /** Both sides, each tick: how low its body is carried and how level, for what is drawn and for its boxes. */
    private void settle() {
        dropO = drop;
        levellingO = levelling;
        var stance = stance();
        levelling += ((stance == DragonMotion.Stance.HANG ? 0.25F : 1) - levelling) * 0.12F;
        int posed = entityData.get(ATTACK_POSE);
        // down on open ground its hull, and so it itself, stays a little over it: its body is drawn that much lower
        float target = flyingPose() ? DROP : onFoot(posed) && !getPhaseManager().getCurrentPhase().getPhase().equals(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING)
                ? (float) DragonAttacks.CRASH_HEIGHT / Math.max(0.1F, renderScale()) : 0.0F;
        // up with the spring of takeoff (0.6 s in), down in time for land's feet to take the ground
        boolean crouched = stance == DragonMotion.Stance.TAKEOFF && ++springing < 11;
        if (stance != DragonMotion.Stance.TAKEOFF) springing = 0;
        if (posed == DragonAttacks.POSE_CRASH) drop += (target - drop) * 0.6F; // its feet on the ground at once
        else if (tickCount <= 1) dropO = drop = target; // come upon already flying
        else if (!crouched) drop += (target - drop) * (target < DROP ? 0.2F : 0.12F);
    }

    /** True while it hangs in the air winding up a charge. */
    public boolean isWindingUp() {
        return entityData.get(WINDUP);
    }

    /**
     * Server, each tick: telegraphs its charges and keeps its perch cycle. Vanilla's dragon charges straight off its
     * perch the moment its scan picks a player out beyond 20 blocks; a cluster dragon first rears up off the perch for
     * {@code dragon.chargeWindup} ticks, turns on its target and growls, gathering itself, then charges
     * at where the target stood (as vanilla, the charge never re-aims, so the wind-up is the warning to move). Its perch cycle brings it down to its perch every {@code dragon.perchEveryMin..Max} ticks it
     * flies awake (vanilla lands only by chance, which with standing crystals can take a long time).
     */
    public void flightTick() {
        if (takenLastBlow()) return; // on its way home to die: nothing else flies it now
        if (arrivalTick()) return;
        if (level() instanceof ServerLevel attackLevel) attacks.tick(attackLevel);
        var phases = getPhaseManager();
        var phase = phases.getCurrentPhase().getPhase();
        int windup = EndOverhaulConfig.dragonChargeWindup();
        if (phases.getCurrentPhase().isSitting() && phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING) satAt = tickCount;
        if (windupLeft > 0) {
            if (phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING || windupTarget == null) {
                endWindup(); // knocked out of it (landed, died, a crystal reset the fight)
            } else {
                faceToward(windupTarget);
                // rears up off the perch as it winds up: hover straight above where it is (no sideways steering)
                if (phases.getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.DragonHoverAccessor hover)
                    hover.endoverhaul$setTargetLocation(new net.minecraft.world.phys.Vec3(getX(), windupFloor + WINDUP_RISE, getZ()));
                // the wind it will fly on, along the ground it will cross, for the wind-up's last laneCharge.laneTicks
                if (windupLeft <= io.github.rowena151.endoverhaul.config.DragonAttackConfig.LANE_TICKS.i() && windupLeft % 2 == 0
                        && level() instanceof ServerLevel laneLevel) attacks.lane(laneLevel, windupTarget, 1.0 - windupLeft / (double) windup);
                if (windupLeft % 7 == 0 && level() instanceof ServerLevel server)
                    server.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), head.getX(), head.getY(0.5), head.getZ(), 12, 0.6, 0.4, 0.6, 0.01);
                if (--windupLeft == 0) {
                    net.minecraft.world.phys.Vec3 at = windupTarget;
                    endWindup();
                    chargeWound = true;
                    phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER);
                    phases.getPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER).setTarget(at);
                }
            }
        } else if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER && !chargeWound && windup > 0) {
            net.minecraft.world.phys.Vec3 at = phases.getPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER).getFlyTargetLocation();
            if (at != null && tickCount - satAt <= 2 && !roomToRear()) {
                phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.TAKEOFF); // up out of its nest first, or it would push at the rock round it
            } else if (at != null) {
                windupTarget = at;
                windupLeft = windup;
                windupFloor = getY();
                phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING);
                entityData.set(WINDUP, true);
                if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_GROWL.get(), 6.0F, 1.15F);
            }
        }
        // a charge that has ended (or never wound up) lets the next one wind up again
        if (windupLeft == 0 && phases.getCurrentPhase().getPhase() != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER)
            chargeWound = false;
        patrolTick();
        if (level() instanceof ServerLevel server) {
            if (tickCount % 20 == 0 && !replantedWithin(EndOverhaulConfig.dragonReplantInterval())
                    && server.getGameTime() - replantTriedAt >= EndOverhaulConfig.dragonReplantRetry() && replantBelow(server) == null)
                replantTriedAt = server.getGameTime(); // nothing to replant here: it looks again a while later
        }
        perchCycle();
    }

    /** Whether its body has open air all the way up a charge's wind-up from where it is. */
    private boolean roomToRear() {
        if (!io.github.rowena151.endoverhaul.config.DragonCollisionConfig.enabled()) return true;
        for (int up = 2; up <= WINDUP_RISE; up += 2)
            if (DragonCollision.embeddedAfter(this, new Vec3(0, up, 0))) return false;
        return true;
    }

    private void endWindup() {
        windupLeft = 0;
        windupTarget = null;
        entityData.set(WINDUP, false);
    }

    void face(net.minecraft.world.phys.Vec3 at) {
        faceToward(at);
    }

    /** Turns toward {@code at} by at most {@code most} degrees, on its feet. */
    void faceSlowly(net.minecraft.world.phys.Vec3 at, float most) {
        if (Math.hypot(at.x - getX(), at.z - getZ()) > 1) turnTo(headingTo(at.x - getX(), at.z - getZ()), most);
    }

    /** Whether {@code pose} is one it stands on the ground in. */
    private static boolean onFoot(int pose) {
        return pose == DragonAttacks.POSE_CRASH || pose >= DragonAttacks.POSE_LAND && pose != DragonAttacks.POSE_LEAP;
    }

    /** Both sides: whether its feet are on the ground, by its perch or in the open, its wings folded. */
    public boolean grounded() {
        return !flyingPose() && !isDeadOrDying();
    }

    /** Turns toward a point a little each tick (vanilla's heading: 180 - atan2(dx, dz)). */
    private void faceToward(net.minecraft.world.phys.Vec3 at) {
        double dx = at.x - getX(), dz = at.z - getZ();
        if (Math.abs(dx) < 1.0E-5 && Math.abs(dz) < 1.0E-5) return;
        turnTo(headingTo(dx, dz), 8.0F);
    }

    /** Turns toward heading {@code want} by at most {@code most} degrees. */
    private void turnTo(float want, float most) {
        float step = net.minecraft.util.Mth.clamp(net.minecraft.util.Mth.wrapDegrees(want - getYRot()), -most, most);
        setYRot(net.minecraft.util.Mth.wrapDegrees(getYRot() + step));
        yRotA = 0.0F;
    }

    private void perchCycle() {
        var phases = getPhaseManager();
        var phase = phases.getCurrentPhase().getPhase();
        long now = level().getGameTime();
        if (nextPerchAt == 0 || phases.getCurrentPhase().isSitting() && phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING) {
            satUntil = now;
            nextPerchAt = now + perchDelay();
            return;
        }
        // its towers have fallen since: it no longer waits as long as while they stood
        if (attacks.towersDown() && !calm()) nextPerchAt = Math.min(nextPerchAt, now + io.github.rowena151.endoverhaul.config.DragonAttackConfig.PERCH_DOWN_MAX.i());
        if (now >= nextPerchAt && phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN && !isPatrolling())
            phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING_APPROACH);
    }

    private int perchDelay() {
        boolean down = attacks.towersDown() && !calm();
        return DragonFlight.perchDelay(down ? io.github.rowena151.endoverhaul.config.DragonAttackConfig.PERCH_DOWN_MIN.i() : EndOverhaulConfig.dragonPerchMin(),
                down ? io.github.rowena151.endoverhaul.config.DragonAttackConfig.PERCH_DOWN_MAX.i() : EndOverhaulConfig.dragonPerchMax(), getRandom().nextDouble());
    }

    /** Server: the game time it last sat on its perch. */
    private long satUntil;

    long satUntil() {
        return satUntil;
    }

    /** Tests: brings its perch cycle due now. */
    public void perchDueNow() {
        nextPerchAt = Math.max(1, level().getGameTime());
    }

    /** Fired by the strafe each tick it holds its line on a player before spitting: breath gathers at its jaws, and
     *  the first tick of a new line growls, so the fireball is never a surprise. */
    public void aimingFireball(int charge, boolean newLine) {
        if (!(level() instanceof ServerLevel server)) return;
        if (newLine && !isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_GROWL.get(), 4.0F, 1.3F);
        if (charge % 3 == 0)
            server.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), head.getX(), head.getY(0.5), head.getZ(), 6, 0.4, 0.3, 0.4, 0.005);
    }

    /** Sits and curls up now, where it is (tests and the client tour); it stays down while no player is near. */
    public void restNow() {
        getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING);
        {
            aloneTicks = EndOverhaulConfig.dragonRestAfter();
            entityData.set(RESTING, true);
        }
    }

    public boolean isResting() {
        return entityData.get(RESTING);
    }

    /** Wakes a resting dragon: it uncurls where it lies (wake_up), then roars and takes up the fight. */
    public void wake() {
        if (level().isClientSide || !entityData.get(RESTING)) return;
        entityData.set(RESTING, false);
        aloneTicks = 0;
        if (getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING) {
            waking = WAKE_TICKS;
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_GROWL.get(), 6.0F, 0.9F);
        }
    }

    /**
     * Anything a player does to it provokes and wakes it, even what its sitting pose shrugs off (arrows), or a crystal
     * shot. So does any other attack (dragonCombat, audit 2b ticket A): a bed or anchor going off, dispenser TNT or
     * arrows, lava. One no player made is blamed on the nearest player within {@code dragonCombat.blameRange}, who joins
     * the fight and holds the kill credit; an unowned explosion does {@code dragonCombat.unownedExplosionShare} of its
     * damage, and none with no one to blame (unless {@code dragonCombat.hurtWithNoOneNear}). The blow a broken healing
     * crystal deals it is vanilla's own and stays as it is.
     */
    @Override
    public boolean hurt(net.minecraft.world.entity.boss.EnderDragonPart part, net.minecraft.world.damagesource.DamageSource source, float amount) {
        // dazed after flying into a wall: every blow lands harder (dragonCollision.staggerDamageMultiplier)
        if (isStaggered()) amount *= (float) io.github.rowena151.endoverhaul.config.DragonCollisionConfig.staggerDamageMultiplier();
        // chained down by an anchor: its glowing head takes dragonAttacks.anchorThrash.headMultiplier
        if (isBound() && part == head) amount *= (float) io.github.rowena151.endoverhaul.config.DragonAttackConfig.TH_HEAD.get();
        // a machine's fake player is treated as no player: its blow is blamed on the nearest real one and, with no one
        // near, does nothing (unless hurtWithNoOneNear), so a machine far from anyone cannot wear a dragon down
        net.minecraft.world.entity.player.Player by = source.getEntity() instanceof net.minecraft.world.entity.player.Player pl
                && !(pl instanceof net.neoforged.neoforge.common.util.FakePlayer) ? pl : null;
        boolean attack = by != null;
        if (by == null && !crystalBlow && !level().isClientSide && dragonDeathTime == 0
                && getPhaseManager().getCurrentPhase().getPhase() != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.DYING
                && io.github.rowena151.endoverhaul.config.DragonCombatConfig.anyDamageProvokes() && DragonCombat.isAttack(source, this)) {
            attack = true;
            by = DragonCombat.blame(source, this, io.github.rowena151.endoverhaul.config.DragonCombatConfig.blameRange());
            amount = DragonCombatRules.unownedDamage(amount, source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION), by != null,
                    io.github.rowena151.endoverhaul.config.DragonCombatConfig.unownedExplosionShare(),
                    io.github.rowena151.endoverhaul.config.DragonCombatConfig.hurtWithNoOneNear());
            if (by != null) {
                // the kill credit vanilla gives a player's own blow (die() reads it for the slayer)
                lastHurtByPlayer = by;
                lastHurtByPlayerTime = 100;
            }
        }
        if (attack) {
            if (by != null && !blamelessCrystal) addFighter(by);
            // In a Hush it sleeps deeply: a calm dragon curled on its perch shrugs off weather.hushProvokeHits - 1 hits.
            if (weather == io.github.rowena151.endoverhaul.weather.WeatherKind.HUSH && calm() && entityData.get(RESTING)
                    && ++hushHits < EndOverhaulConfig.hushProvokeHits()) {
                if (level() instanceof ServerLevel server)
                    server.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), head.getX(), head.getY(0.5), head.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
            } else provoke();
        }
        if (!(source.getEntity() instanceof net.neoforged.neoforge.common.util.FakePlayer) || by == null) return struck(super.hurt(part, source, amount));
        // vanilla hands a fake player's blow the kill credit: it goes to the real player blamed for it instead
        blamedNow = by;
        try {
            return struck(super.hurt(part, source, amount));
        } finally {
            blamedNow = null;
            if (lastHurtByPlayer instanceof net.neoforged.neoforge.common.util.FakePlayer) lastHurtByPlayer = by;
        }
    }

    /** After a blow: if it was its last (vanilla has just turned it to dying), that is remembered at once. */
    private boolean struck(boolean hurt) {
        if (!level().isClientSide) lastBlowTick();
        return hurt;
    }

    /** Server, only inside hurt: the real player blamed for a machine's fake player's blow (die() reads it). */
    @org.jetbrains.annotations.Nullable
    private net.minecraft.world.entity.player.Player blamedNow;

    @Override
    public void onCrystalDestroyed(EndCrystal crystal, BlockPos pos, net.minecraft.world.damagesource.DamageSource source) {
        if (source.getEntity() instanceof net.minecraft.world.entity.player.Player pl) {
            provoke();
            addFighter(pl); // breaking any of its crystals is an attack on it
        }
        // A crystal broken by no player (a mob's arrow, lightning): vanilla blames the nearest player for the hurt it
        // passes on, but that player attacked nothing and must not get the bar.
        blamelessCrystal = !(source.getEntity() instanceof net.minecraft.world.entity.player.Player);
        crystalBlow = true;
        try {
            super.onCrystalDestroyed(crystal, pos, source);
        } finally {
            blamelessCrystal = false;
            crystalBlow = false;
        }
    }

    /** Server, only inside onCrystalDestroyed: the hurt is vanilla's blow from a broken healing crystal, not an attack to blame. */
    private boolean crystalBlow;

    /** Server, only inside onCrystalDestroyed: the crystal was broken by no player. */
    private boolean blamelessCrystal;

    /** Server: game time until which it stays provoked (a player hit it, broke a crystal, or stood on its perch). */
    private long provokedUntil;
    /** Server, refreshed each second by the rest cycle: its domain's weather (T14). */
    private io.github.rowena151.endoverhaul.weather.WeatherKind weather = io.github.rowena151.endoverhaul.weather.WeatherKind.CLEAR;
    /** Server: hits taken in this Hush while asleep. */
    private int hushHits;

    /** Its domain's weather, as the rest cycle last read it (tests). */
    public io.github.rowena151.endoverhaul.weather.WeatherKind weather() {
        return weather;
    }
    /** Server: when a calm dragon next gets up off its perch, or comes down from its flight (0 = not yet set). */
    private long calmTurnAt;
    /** Server: game time a calm dragon that stirred on its perch lies down again (0 = not stirring). */
    private long stirUntil;

    /** Tests and the tour: a calm dragon curled on its perch stirs now (gets up for {@code ticks}). */
    public void stirNow(int ticks) {
        if (!entityData.get(RESTING)) return;
        entityData.set(RESTING, false);
        stirUntil = level().getGameTime() + ticks;
    }

    /** Tests: this dragon never stirs on its own (the random roll), so a test of its rest is deterministic. Not saved. */
    private boolean neverStirs;

    public void neverStirForTests() {
        neverStirs = true;
    }

    public boolean isStirring() {
        return stirUntil != 0 && !entityData.get(RESTING);
    }

    /**
     * The dragon at rest (T13, {@code eyrie.dragonAtRest}): unprovoked, it keeps to its nest. A player nearby no longer
     * wakes it into the fight; only an attack does (a hit, a crystal broken, a step onto its perch), and it stays
     * provoked for {@code eyrie.calmAfterTicks} after the last one.
     */
    public boolean calm() {
        return !level().isClientSide && EndOverhaulConfig.dragonAtRest() && level().getGameTime() >= provokedUntil;
    }

    /** Whether it was hit or roused lately (server; {@link #calm()} is never true with {@code dragonAtRest} off). */
    private boolean provoked() {
        return level().getGameTime() < provokedUntil;
    }

    /** Provokes it: it wakes (roaring) and fights until it has been left alone for {@code eyrie.calmAfterTicks}. */
    public void provoke() {
        if (level().isClientSide) return;
        provokedUntil = level().getGameTime() + EndOverhaulConfig.dragonCalmAfter();
        calmTurnAt = 0;
        wake();
        if (stirUntil != 0) {
            // provoked while up on its perch after a stir: it roars and takes up the fight at once
            stirUntil = 0;
            if (getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING)
                getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_ATTACKING);
        }
    }

    /** Its last fighter is dead: it has nothing left to be angry at, and goes home. */
    public void standDown() {
        provokedUntil = level().getGameTime();
    }

    /**
     * A calm dragon sits on its perch for {@code eyrie.sitMin..MaxTicks}, gets up quietly and flies its circle for
     * {@code eyrie.flightMin..MaxTicks} (a patrol, if one is due, comes first), then lands and sits again.
     */
    private void calmCycle(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhaseManager phases,
            net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase<?> phase) {
        long now = level().getGameTime();
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING) {
            if (now < stirUntil && (weather == io.github.rowena151.endoverhaul.weather.WeatherKind.DRAGON_STORM || calmTurnAt != 0 && now >= calmTurnAt)) {
                // its flight is due, or a storm calls it up, whoever it is standing over
                stirUntil = 0;
                calmTurnAt = Math.max(1, now);
                calmGetUp(phases);
                return;
            }
            if (now < stirUntil) {
                // Up and about on its perch (the client plays its perch idles); now and then a roar at the sky.
                if (phases.getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.SittingScanningAccessor scan) scan.endoverhaul$setScanningTime(0);
                if (getRandom().nextDouble() < EndOverhaulConfig.dragonPerchRoarChance()) {
                    playAction("perch_roar");
                    if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_ROAR.get(), 3.0F, 0.95F);
                }
                return;
            }
            boolean stirred = stirUntil != 0;
            stirUntil = 0;
            entityData.set(RESTING, true);
            if (stirred && calmTurnAt != 0) return; // lying down again after a stir: its sit keeps its time
            calmTurnAt = now + DragonFlight.perchDelay(EndOverhaulConfig.dragonSitMin(), EndOverhaulConfig.dragonSitMax(), getRandom().nextDouble());
            if (phases.getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.SittingScanningAccessor scan) scan.endoverhaul$setScanningTime(0);
        } else if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN) {
            stirUntil = 0;
            if (weather == io.github.rowena151.endoverhaul.weather.WeatherKind.DRAGON_STORM) {
                calmTurnAt = 0; // circles while the storm lasts
                return;
            }
            if (weather == io.github.rowena151.endoverhaul.weather.WeatherKind.HUSH && calmTurnAt != 0) calmTurnAt = Math.min(calmTurnAt, now); // goes down to sleep
            if (calmTurnAt == 0)
                calmTurnAt = now + DragonFlight.perchDelay(EndOverhaulConfig.dragonFlightMin(), EndOverhaulConfig.dragonFlightMax(), getRandom().nextDouble());
            else if (now >= calmTurnAt && !isPatrolling() && plannedPatrol.isEmpty()) {
                calmTurnAt = 0;
                phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING_APPROACH);
            }
        }
    }

    /** A calm dragon resting on its perch gets up for its flight once its sit is over: no roar, no fight. */
    private boolean calmGetUp(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhaseManager phases) {
        long now = level().getGameTime();
        if (calmTurnAt == 0)
            calmTurnAt = now + DragonFlight.perchDelay(EndOverhaulConfig.dragonSitMin(), EndOverhaulConfig.dragonSitMax(), getRandom().nextDouble());
        if (now < calmTurnAt) return false;
        entityData.set(RESTING, false);
        aloneTicks = 0;
        calmTurnAt = 0;
        phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.TAKEOFF);
        return true;
    }

    /** Tests: brings a calm dragon's next get-up (or landing) due now. */
    public void calmTurnDueNow() {
        calmTurnAt = Math.max(1, level().getGameTime());
    }

    /** Whether it was resting last tick. */
    private boolean resting;

    /**
     * Left alone, the dragon goes home and sleeps: after {@code dragon.restAfter} ticks with no player within
     * {@code dragon.wakeRadius} of its perch it lands there and curls up; a player coming near wakes it, and it takes
     * off. Vanilla would circle the empty Eyrie forever.
     */
    private void restCycle() {
        if (level() instanceof ServerLevel server) fightOverTick(server);
        scanDomain();
        BlockPos o = getFightOrigin();
        var was = weather;
        weather = level() instanceof ServerLevel sl ? io.github.rowena151.endoverhaul.weather.DomainWeather.kindAt(sl, o)
                : io.github.rowena151.endoverhaul.weather.WeatherKind.CLEAR;
        if (weather != io.github.rowena151.endoverhaul.weather.WeatherKind.HUSH) hushHits = 0;
        boolean storm = weather == io.github.rowena151.endoverhaul.weather.WeatherKind.DRAGON_STORM;
        boolean hush = weather == io.github.rowena151.endoverhaul.weather.WeatherKind.HUSH;
        if (storm && was != weather && !isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_ROAR.get(), 6.0F, 0.9F);
        double r = EndOverhaulConfig.dragonWakeRadius();
        boolean near = !level().getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, new AABB(o).inflate(r, 128, r),
                p -> p.isAlive() && !p.isSpectator()).isEmpty();
        aloneTicks = near ? 0 : aloneTicks + 20;
        perchWatched = near;
        int t = EndOverhaulConfig.dragonTrespassRadius();
        if (t > 0 && !hush && !level().getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, new AABB(o).inflate(t, 8, t),
                p -> p.isAlive() && !p.isSpectator() && !p.getAbilities().instabuild && p.distanceToSqr(o.getX() + 0.5, p.getY(), o.getZ() + 0.5) <= (double) t * t).isEmpty())
            provoke();
        // A calm dragon (at rest, unprovoked) is not stirred by players near; only an attack is.
        boolean calm = calm();
        if (arriving) return; // still up in the sky, coming down to its nest for the first time (arrivalTick)
        if (calm) near = false;
        var phases = getPhaseManager();
        var phase = phases.getCurrentPhase().getPhase();
        if (waking > 0) {
            if (phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING) waking = 0;
            else if ((waking -= 20) <= 0) phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_ATTACKING); // vanilla's roar, then the fight
            else if (phases.getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.SittingScanningAccessor scan)
                scan.endoverhaul$setScanningTime(0);
            return;
        }
        if (entityData.get(RESTING)) {
            if (near || phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING) wake();
            else if (calm && storm) {
                // A Dragon Storm wakes it: up at once, and it circles while the storm lasts.
                calmTurnAt = Math.max(1, level().getGameTime());
                stirUntil = 0;
                calmGetUp(phases);
                return;
            }
            else if (calm && hush) {
                // A Hush: it sleeps deeply; no getting up, no stirring.
                stirUntil = 0;
                if (phases.getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.SittingScanningAccessor scan) scan.endoverhaul$setScanningTime(0);
            }
            else if (calm && calmGetUp(phases)) return;
            else if (calm && !neverStirs && getRandom().nextDouble() < EndOverhaulConfig.dragonStirChance()) {
                // T13a: now and then it stirs: gets up where it lies, looks about, stretches, lies down again
                entityData.set(RESTING, false);
                int lo = EndOverhaulConfig.dragonStirMin(), hi = EndOverhaulConfig.dragonStirMax();
                stirUntil = level().getGameTime() + lo + getRandom().nextInt(hi - lo + 1);
                if (phases.getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.SittingScanningAccessor scan) scan.endoverhaul$setScanningTime(0);
            }
            else if (phases.getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.SittingScanningAccessor scan)
                scan.endoverhaul$setScanningTime(0); // keeps vanilla's scan from taking off
            return;
        }
        if (calm) {
            calmCycle(phases, phase);
            return;
        }
        if (near || aloneTicks < EndOverhaulConfig.dragonRestAfter()) return;
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN) {
            // a patrol flying, or due with someone in the domain to fly it over, comes first; it rests after
            if (!isPatrolling() && !patrolWanted() && plannedPatrol.isEmpty()) phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING_APPROACH);
        } else if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING) entityData.set(RESTING, true);
    }

    /** Server: the patrol loop it is flying (empty when not), the waypoint it heads for, and when it gives up on it. */
    private List<Vec3> patrol = List.of();
    private int patrolIndex;
    private long patrolGivesUpAt;
    /** Server: game time its next patrol is due (0 = not yet scheduled). */
    private long nextPatrolAt;
    /** Server: a patrol just ended, so the holding pattern drops the far waypoint it was steering for. */
    private boolean patrolReset;
    /** Server: game time it last replanted a Chain Post. */
    private long replantedAt = Long.MIN_VALUE / 2;
    /** Server: game time its last look for a post to replant found none it could. */
    private long replantTriedAt = Long.MIN_VALUE / 2;
    /** Server, refreshed each second by the rest cycle: a player stands in its domain; a player stands in its Roost. */
    private boolean domainWatched, roostOccupied;
    /** Server, refreshed each second by the rest cycle: a player within {@code dragon.wakeRadius} of its perch. */
    private boolean perchWatched;
    /** Horizontal distance at which a patrol waypoint counts as reached. */
    private static final double WAYPOINT_REACHED = 24.0;

    private void scanDomain() {
        domainWatched = false;
        roostOccupied = false;
        if (!(level() instanceof ServerLevel server) || server.dimension() != Level.END) return;
        BlockPos o = getFightOrigin();
        int roost = EndOverhaulConfig.roostRadius();
        for (net.minecraft.server.level.ServerPlayer p : server.players()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            if (DragonArena.inRoost(p.getX(), p.getZ(), o.getX(), o.getZ(), roost)) roostOccupied = true;
            var c = Domains.activeAt(server, p.getX(), p.getZ());
            if (c != null && c.key() == domainKey()) domainWatched = true;
        }
    }

    /** Tests: who the last scan saw (the game-test world is not the End, so nothing is ever seen there). */
    public void setWatched(boolean domain, boolean roost) {
        domainWatched = domain;
        roostOccupied = roost;
    }

    public boolean isPatrolling() {
        return !patrol.isEmpty();
    }

    /** Where its patrol (or its first flight, circling over the nest) goes now, or null: the holding pattern steers here instead of its circle (DragonHoldingPatternMixin). */
    @org.jetbrains.annotations.Nullable
    public Vec3 patrolTarget() {
        if (arriving && arrivalTarget != null) return arrivalTarget;
        return patrol.isEmpty() ? null : patrol.get(patrolIndex);
    }

    /** True once after a patrol ends: the holding pattern forgets its target and finds its circle again. */
    public boolean takePatrolReset() {
        boolean r = patrolReset;
        patrolReset = false;
        return r;
    }

    /** Tests: makes its last replant {@code ticks} older (as if it had happened that much earlier). */
    public void ageReplant(int ticks) {
        replantedAt -= ticks;
    }

    /** Whether it replanted a Chain Post within the last {@code ticks}. */
    public boolean replantedWithin(int ticks) {
        long now = level().getGameTime();
        return now >= replantedAt && now - replantedAt < ticks;
    }

    private boolean patrolDue() {
        return EndOverhaulConfig.dragonPatrol() && nextPatrolAt != 0 && level().getGameTime() >= nextPatrolAt;
    }

    /** A patrol is due and there is someone in its domain to fly it over, and no one in its Roost or within {@code dragon.wakeRadius} of its perch. */
    private boolean patrolWanted() {
        return patrolDue() && domainWatched && !roostOccupied && !perchWatched;
    }

    /** Tests: brings its next patrol due now. */
    public void patrolDueNow() {
        nextPatrolAt = Math.max(1, level().getGameTime());
    }

    private void schedulePatrol() {
        nextPatrolAt = level().getGameTime() + DragonFlight.perchDelay(EndOverhaulConfig.dragonPatrolMin(), EndOverhaulConfig.dragonPatrolMax(), getRandom().nextDouble());
    }

    /** Whether it may fly, or keep flying, a patrol: awake, circling, not winding up, unhurt lately, the Roost empty. */
    private boolean mayPatrol() {
        return EndOverhaulConfig.dragonPatrol() && !entityData.get(RESTING) && windupLeft == 0 && waking == 0 && lastHurtByPlayerTime == 0
                && !roostOccupied && getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN;
    }

    /**
     * Sets off round {@code waypoints}; false (and nothing changes) if it may not patrol now or there is nowhere to go.
     * A loop that ends far out gets a last leg home to the nearest node of its outer ring, so it finds its circle there.
     */
    public boolean startPatrol(List<Vec3> waypoints) {
        if (waypoints.isEmpty() || !mayPatrol()) return false;
        List<Vec3> route = new java.util.ArrayList<>(waypoints);
        Vec3 last = route.get(route.size() - 1);
        BlockPos o = getFightOrigin();
        if (Math.hypot(last.x - o.getX(), last.z - o.getZ()) > HOME_RING) {
            Vec3 home = homeNode(last.x, last.z);
            route.add(new Vec3(home.x, Math.max(last.y, home.y), home.z));
        }
        patrol = List.copyOf(route);
        patrolIndex = 0;
        patrolGivesUpAt = level().getGameTime() + EndOverhaulConfig.dragonPatrolMaxTicks();
        return true;
    }

    /** Ends a patrol (come round, cut short, or given up): it returns to its circle and the next one is scheduled. */
    public void endPatrol() {
        if (patrol.isEmpty()) return;
        patrol = List.of();
        patrolIndex = 0;
        patrolReset = true;
        schedulePatrol();
    }

    /** Whether it is on its patrol's last leg, the flight home to its circle. */
    public boolean flyingHome() {
        return !patrol.isEmpty() && patrolIndex >= patrol.size() - 1;
    }

    /** A patrol that ends farther than this from the perch gets a leg home to its outer ring (vanilla's 60-block ring, with slack). */
    private static final double HOME_RING = 80.0;

    /**
     * The outer-ring flight node (vanilla's ring of 60) nearest End (x, z), {@code dragon.patrolHeight} above it:
     * where a patrol hands back to the holding pattern, close enough that vanilla's next target is never out of reach
     * (beyond 150 blocks it would pick a new one, and roll a landing or a strafe, every tick).
     */
    public Vec3 homeNode(double x, double z) {
        findClosestNode(); // builds the nodes
        Node[] nodes = ((EnderDragonAccessor) this).endoverhaul$nodes();
        Node best = nodes[0];
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < 12; i++) {
            double d = Math.pow(nodes[i].x - x, 2) + Math.pow(nodes[i].z - z, 2);
            if (d < bestD) {
                bestD = d;
                best = nodes[i];
            }
        }
        return new Vec3(best.x, best.y + EndOverhaulConfig.dragonPatrolHeight(), best.z);
    }

    /** Server: the patrol planned while it rested, flown once it has taken off and circles (empty when none). */
    private List<Vec3> plannedPatrol = List.of();
    /** Tests: plans in place of {@link #planPatrol(ServerLevel)} (the game-test world has no domain to plan over). */
    @org.jetbrains.annotations.Nullable
    private java.util.function.Function<ServerLevel, List<Vec3>> planner;

    public void setPatrolPlanner(@org.jetbrains.annotations.Nullable java.util.function.Function<ServerLevel, List<Vec3>> planner) {
        this.planner = planner;
    }

    private List<Vec3> plan(ServerLevel server) {
        return planner != null ? planner.apply(server) : planPatrol(server);
    }

    /** Whether chunks at End (x, z) tick: it never flies on into land that does not (it would hang there until fetched). */
    private static boolean ticks(ServerLevel server, double x, double y, double z) {
        return server.isPositionEntityTicking(BlockPos.containing(x, y, z));
    }

    /**
     * Its patrol (docs/05, "it patrols and perches on a cycle"): every {@code dragon.patrolEveryMin..Max} ticks, with a
     * player in its domain and none in its Roost or near its perch, it flies a loop of {@code dragon.patrolWaypoints}
     * points {@code dragon.patrolRadiusMin..Max} out from its perch (inside the domain, above the ground), then a leg
     * home to its outer ring, where it finds its circle again (and goes back to rest if no one is near). A resting
     * dragon plans the loop first and rises for it only if there is somewhere to fly. Anything that draws it into the
     * fight cuts the loop short: a player in the Roost or hitting it, a strafe, a charge, a landing. Land that does not
     * tick ahead of it, or running out of time, sends it home early; on the way home either ends the patrol.
     */
    private void patrolTick() {
        if (!(level() instanceof ServerLevel server)) return;
        long now = server.getGameTime();
        if (nextPatrolAt == 0) schedulePatrol();
        if (isPatrolling()) {
            if (!mayPatrol()) {
                endPatrol();
                return;
            }
            Vec3 t = patrol.get(patrolIndex);
            double dx = t.x - getX(), dz = t.z - getZ(), d = Math.sqrt(dx * dx + dz * dz);
            if (d < WAYPOINT_REACHED) {
                if (++patrolIndex >= patrol.size()) endPatrol();
                return;
            }
            boolean cut = now >= patrolGivesUpAt;
            if (!cut && tickCount % 10 == 0) {
                Vec3 v = getDeltaMovement();
                cut = !ticks(server, getX(), getY(), getZ()) || !ticks(server, getX() + v.x * 20, getY(), getZ() + v.z * 20)
                        || !ticks(server, getX() + dx / d * 32, getY(), getZ() + dz / d * 32);
            }
            if (!cut) return;
            if (flyingHome()) {
                endPatrol();
            } else {
                // straight home from here, no lower than it flies now (the planned home leg started elsewhere)
                Vec3 home = patrol.get(patrol.size() - 1);
                patrol = List.of(new Vec3(home.x, Math.max(home.y, getY()), home.z));
                patrolIndex = 0;
                patrolGivesUpAt = now + EndOverhaulConfig.dragonPatrolMaxTicks();
            }
            return;
        }
        if (tickCount % 20 != 0) return;
        if (!patrolWanted()) {
            plannedPatrol = List.of();
            return;
        }
        var phase = getPhaseManager().getCurrentPhase().getPhase();
        if (entityData.get(RESTING) && phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING) {
            // it plans its rounds before it rises: with nowhere to fly it sleeps on until the next is due
            List<Vec3> planned = plan(server);
            if (planned.isEmpty()) {
                schedulePatrol();
                return;
            }
            plannedPatrol = planned;
            // it rises from its rest to fly its rounds, quietly: no roar, that greets an intruder
            entityData.set(RESTING, false);
            getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.TAKEOFF);
            return;
        }
        if (!mayPatrol()) return;
        List<Vec3> route = plannedPatrol.isEmpty() ? plan(server) : plannedPatrol;
        plannedPatrol = List.of();
        if (!startPatrol(route)) schedulePatrol(); // nowhere to fly now: try again next cycle
    }

    /**
     * A patrol loop round its perch: {@code dragon.patrolWaypoints} points on a ring {@code dragon.patrolRadiusMin..Max}
     * out, starting on its own side of the perch and turning either way, kept {@code dragon.patrolMargin} inside its
     * domain, then a leg home to the nearest node of its outer ring. Only points in its own living domain, in chunks
     * that tick, are kept, and only as one unbroken run round the ring; the ground is sampled every
     * {@link #LEG_SAMPLE} blocks along each leg (in loaded chunks only: a leg over land that is not is cut, with the
     * rest of the loop after it), and each waypoint flies {@code dragon.patrolHeight} above the highest ground on the
     * legs into and out of it. Empty when there is nowhere to fly.
     */
    public List<Vec3> planPatrol(ServerLevel end) {
        return planPatrol(end, end::isPositionEntityTicking);
    }

    /** Blocks between ground samples along a patrol leg. */
    private static final double LEG_SAMPLE = 12.0;

    /** As {@link #planPatrol(ServerLevel)}, keeping only waypoints where {@code live} holds (tests: loaded rather than ticking). */
    public List<Vec3> planPatrol(ServerLevel end, java.util.function.Predicate<BlockPos> live) {
        return planPatrol(end, live,
                DragonFlight.patrolRadius(EndOverhaulConfig.dragonPatrolRadiusMin(), EndOverhaulConfig.dragonPatrolRadiusMax(), getRandom().nextDouble()));
    }

    /** As {@link #planPatrol(ServerLevel, java.util.function.Predicate)}, on a loop {@code radius} out (tests). */
    public List<Vec3> planPatrol(ServerLevel end, java.util.function.Predicate<BlockPos> live, double radius) {
        var lattice = io.github.rowena151.endoverhaul.lattice.EndLattice.get(end.getServer());
        var mine = lattice.cluster(cell).domain(wild);
        int[] domain = Domains.layerOf(end, mine != null ? mine : lattice.cluster(cell).main());
        BlockPos o = getFightOrigin();
        double start = Math.atan2(getZ() - o.getZ(), getX() - o.getX());
        double[][] ring = DragonFlight.patrolRing(o.getX(), o.getZ(), radius, EndOverhaulConfig.dragonPatrolWaypoints(), start, getRandom().nextBoolean(),
                domain[0], domain[1], domain[2], EndOverhaulConfig.dragonPatrolMargin());
        boolean[] kept = new boolean[ring.length];
        for (int i = 0; i < ring.length; i++) {
            BlockPos at = BlockPos.containing(ring[i][0], o.getY(), ring[i][1]);
            if (!end.hasChunk(at.getX() >> 4, at.getZ() >> 4) || !live.test(at)) continue;
            var here = Domains.activeAt(end, ring[i][0], ring[i][1]);
            kept[i] = here != null && here.key() == domainKey(); // where domains meet, the edge is not a circle
        }
        int[] run = DragonFlight.contiguousRun(kept);
        if (run == null) return List.of(); // kept points in pieces: the legs between would cross land it may not fly over
        // the run's waypoints, up to the first whose leg in crosses land not loaded
        List<double[]> pts = new java.util.ArrayList<>();
        List<Integer> legIn = new java.util.ArrayList<>();
        double fx = getX(), fz = getZ();
        for (int k = 0; k < run[1]; k++) {
            double[] p = ring[(run[0] + k) % ring.length];
            int g = legGround(end, live, fx, fz, p[0], p[1]);
            if (g == Integer.MIN_VALUE) break;
            pts.add(p);
            legIn.add(g);
            fx = p[0];
            fz = p[1];
        }
        // the leg home from the last waypoint; if it cannot be flown, the loop ends a waypoint sooner
        while (!pts.isEmpty()) {
            double[] last = pts.get(pts.size() - 1);
            Vec3 home = homeNode(last[0], last[1]);
            int g = legGround(end, live, last[0], last[1], home.x, home.z);
            if (g != Integer.MIN_VALUE) {
                int height = EndOverhaulConfig.dragonPatrolHeight();
                List<Vec3> out = new java.util.ArrayList<>();
                for (int i = 0; i < pts.size(); i++) {
                    int ground = Math.max(legIn.get(i), i + 1 < pts.size() ? legIn.get(i + 1) : g);
                    out.add(new Vec3(pts.get(i)[0], Math.max(ground, o.getY()) + height, pts.get(i)[1]));
                }
                out.add(new Vec3(home.x, Math.max(Math.max(g, o.getY()) + height, home.y), home.z));
                return out;
            }
            pts.remove(pts.size() - 1);
            legIn.remove(legIn.size() - 1);
        }
        return List.of();
    }

    /**
     * The highest ground (MOTION_BLOCKING_NO_LEAVES) under the leg from (x0, z0) to (x1, z1), sampled every
     * {@link #LEG_SAMPLE} blocks; {@link Integer#MIN_VALUE} if any sample lies in a chunk that is not loaded (never loads one) or
     * where {@code live} fails.
     */
    private int legGround(ServerLevel end, java.util.function.Predicate<BlockPos> live, double x0, double z0, double x1, double z1) {
        int top = end.getMinBuildHeight();
        int y = getFightOrigin().getY();
        for (double[] s : DragonFlight.legSamples(x0, z0, x1, z1, LEG_SAMPLE)) {
            int x = Mth.floor(s[0]), z = Mth.floor(s[1]);
            if (!end.hasChunk(x >> 4, z >> 4) || !live.test(new BlockPos(x, y, z))) return Integer.MIN_VALUE;
            top = Math.max(top, io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
        }
        return top;
    }

    /**
     * Replanting in person (docs/04, "free to fly in, until the dragon replants them"): flying over its own living
     * domain, it gives the nearest chunk within {@code dragon.replantReach} that lost its Chain Post a new one, breath
     * streaming down from its jaws to the post with a ring of iron. At most one every {@code dragon.replantInterval}
     * ticks, and a look that finds nothing to replant waits {@code dragon.replantRetry} ticks for the next (both
     * checked by the caller). None at all while {@code domain.postReplantInterval} is 0. Returns the post, or null.
     */
    @org.jetbrains.annotations.Nullable
    public BlockPos replantBelow(ServerLevel end) {
        if (getPhaseManager().getCurrentPhase().isSitting()) return null;
        int reach = EndOverhaulConfig.dragonReplantReach();
        if (reach <= 0 || EndOverhaulConfig.postReplantInterval() <= 0) return null; // replanting is off, for the dragon too
        var c = Domains.activeAt(end, getX(), getZ());
        if (c == null || c.key() != domainKey()) return null;
        List<net.minecraft.world.level.ChunkPos> lost = new java.util.ArrayList<>();
        int bx = getBlockX(), bz = getBlockZ();
        for (int cx = (bx - reach) >> 4; cx <= (bx + reach) >> 4; cx++)
            for (int cz = (bz - reach) >> 4; cz <= (bz + reach) >> 4; cz++) {
                // the chunk's nearest column within reach
                int nx = Mth.clamp(bx, cx << 4, (cx << 4) + 15) - bx, nz = Mth.clamp(bz, cz << 4, (cz << 4) + 15) - bz;
                if (nx * nx + nz * nz <= reach * reach && PostReplant.lostPost(end, c, cx, cz)) lost.add(new net.minecraft.world.level.ChunkPos(cx, cz));
            }
        lost.sort(java.util.Comparator.comparingDouble(ch -> Math.pow(ch.getMiddleBlockX() - getX(), 2) + Math.pow(ch.getMiddleBlockZ() - getZ(), 2)));
        for (var chunk : lost) {
            BlockPos post = PostReplant.plant(end, chunk);
            if (post == null) continue;
            replantedAt = end.getGameTime();
            replantCue(end, post);
            return post;
        }
        return null;
    }

    /** Breath streams from its jaws down to the new post, and the post rings as it is driven in. */
    private void replantCue(ServerLevel end, BlockPos post) {
        // the neck curls down to the post and the jaws open on the breath; the clip holds the flight neck, so only
        // in flight (on its perch the neck would jump to the flight pose and back)
        if (flyingPose()) playAction("replant");
        Vec3 from = new Vec3(head.getX(), head.getY(0.5), head.getZ()), to = Vec3.atCenterOf(post);
        int steps = Mth.clamp((int) (from.distanceTo(to) / 1.5), 8, 64);
        for (net.minecraft.server.level.ServerPlayer p : end.players()) {
            if (p.distanceToSqr(to) > 160 * 160) continue;
            for (int i = 0; i <= steps; i++) {
                Vec3 at = from.lerp(to, i / (double) steps);
                end.sendParticles(p, io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), true, at.x, at.y, at.z, 2, 0.15, 0.15, 0.15, 0.0);
            }
            end.sendParticles(p, io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), true, to.x, to.y, to.z, 24, 0.5, 0.8, 0.5, 0.02);
        }
        end.playSound(null, post, net.minecraft.sounds.SoundEvents.ANVIL_PLACE, net.minecraft.sounds.SoundSource.HOSTILE, 0.6F, 0.5F);
        end.playSound(null, post, io.github.rowena151.endoverhaul.registry.ModSounds.CHAIN_RATTLE.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.2F, 0.5F);
    }

    /** Flying over the Roost, the dragon trails XP: standing in the most dangerous part of the domain is paid for. */
    public boolean trailXp(ServerLevel server) {
        if (getPhaseManager().getCurrentPhase().isSitting()) return false;
        BlockPos o = getFightOrigin();
        int r = EndOverhaulConfig.roostRadius();
        if (!DragonArena.inRoost(getX(), getZ(), o.getX(), o.getZ(), r)) return false;
        // Paid to whoever stands in the Roost: no one there, no XP.
        boolean someone = false;
        for (var p : server.players()) {
            if (!p.isSpectator() && DragonArena.inRoost(p.getX(), p.getZ(), o.getX(), o.getZ(), r)) {
                someone = true;
                break;
            }
        }
        if (!someone) return false;
        net.minecraft.world.entity.ExperienceOrb.award(server, position().add(0, -2, 0), EndOverhaulConfig.xpTrailValue());
        return true;
    }

    /** Server: game time of its last heal spill (rate limit: {@code dragon.healSpillInterval}). */
    private long lastHealSpill = Long.MIN_VALUE / 2;

    /**
     * Heal-spill XP (docs/05): an End Crystal just mended it, so {@code dragon.healSpillXp} XP spills as orbs scattered
     * round that crystal's pillar base, at most once every {@code dragon.healSpillInterval} ticks. Each orb lands on the
     * ground {@code dragon.healSpillRadius} out from the pillar (a random side), or at the crystal if that side is void.
     * Returns whether XP spilled. Called by vanilla's crystal heal (DragonCrystalRingsMixin), server side.
     */
    public boolean spillHealXp(ServerLevel server, EndCrystal crystal) {
        int xp = EndOverhaulConfig.healSpillXp();
        if (xp <= 0 || crystal == null || crystal.isRemoved()) return false;
        long now = server.getGameTime();
        if (now - lastHealSpill < EndOverhaulConfig.healSpillInterval()) return false;
        lastHealSpill = now;
        double r = EndOverhaulConfig.healSpillRadius();
        // a few orbs, one per point up to three, so it scatters rather than landing in one heap
        int orbs = Math.min(3, xp);
        for (int i = 0; i < orbs; i++) {
            int share = xp / orbs + (i < xp % orbs ? 1 : 0);
            Vec3 at = crystal.position(); // every side void (or walled): it drops from the crystal
            for (int tries = 0; tries < 4; tries++) {
                double a = random.nextDouble() * Math.PI * 2;
                double d = r * (0.75 + 0.25 * random.nextDouble());
                int x = Mth.floor(crystal.getX() + Math.cos(a) * d), z = Mth.floor(crystal.getZ() + Math.sin(a) * d);
                // only where entities tick: an orb in a chunk still loading (loaded, entities not yet visible) or at the
                // loaded edge would hang there unseen (2026-12-21: the heal-spill game test found none round the pillar)
                if (!server.isPositionEntityTicking(new net.minecraft.core.BlockPos(x, crystal.getBlockY(), z))) continue;
                int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(server, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                // the ground round the pillar's foot: not the void, and not the pillar's own top
                if (y > server.getMinBuildHeight() + 1 && y < crystal.getY() - 3) {
                    at = new Vec3(x + 0.5, y + 0.2, z + 0.5);
                    break;
                }
            }
            server.addFreshEntity(new net.minecraft.world.entity.ExperienceOrb(server, at.x, at.y, at.z, share));
        }
        return true;
    }

    // ---- coming down out of the sky: its arrival, and every landing (Rowen, 2026-12-22; DragonGlide) ----

    /** Server: a new dragon that has not come down to its nest yet: it circles high over it until a player can see it (saved). */
    private boolean arriving;
    /** Server: where its circle takes it next; the circle's height, the side it turns in from, and which way round it flies. */
    @org.jetbrains.annotations.Nullable private Vec3 arrivalTarget;
    private double arrivalY, arrivalBearing;
    private int arrivalTurn = 1;
    /** Server: someone has seen it: it turns in for its nest once it comes round to its side. */
    private boolean arrivalSeen;
    /** Server: the way down of the landing it is on (null when not landing), and the heading it lies down at. */
    @org.jetbrains.annotations.Nullable private DragonGlide.Path landingPath;
    private float landingYaw;
    /** Server: where it slides to first, out from under an overhang it cannot climb through (null: nothing over it). */
    @org.jetbrains.annotations.Nullable private Vec3 fromUnder;
    /** Server: that landing began with no one provoking it; hit while still this high over its perch, it breaks it off. */
    private boolean calmLanding;
    private static final int BREAK_OFF = 16;
    /** Ticks its landing clip needs before it touches down (land, 2.6 s). */
    private static final int LAND_TICKS = 52;

    private DragonGlide.Ground ground() {
        return (x, z) -> io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level(), Heightmap.Types.MOTION_BLOCKING, x, z);
    }

    /** Whether it is on its first flight, still circling over its nest. */
    public boolean isArriving() {
        return arriving;
    }

    /** Blocks round a nest whose land must be loaded before its dragon can be put in the sky over it. */
    public static int arrivalReach() {
        return Mth.ceil(EndOverhaulConfig.dragonArrivalRadius()) + 16;
    }

    /**
     * Puts a new dragon in the open sky over its nest (its fight origin; the land within {@link #arrivalReach()} loaded),
     * on its circle, on the side away from {@code from}. It circles there until a player has it in sight, then comes
     * down and settles in the nest.
     */
    public void arrive(@org.jetbrains.annotations.Nullable net.minecraft.world.entity.player.Player from) {
        BlockPos o = getFightOrigin();
        arriving = true;
        planArrival();
        double a = from == null ? getRandom().nextDouble() * Math.PI * 2 : Math.atan2(o.getZ() + 0.5 - from.getZ(), o.getX() + 0.5 - from.getX());
        arrivalTurn = getRandom().nextBoolean() ? 1 : -1;
        double r = EndOverhaulConfig.dragonArrivalRadius();
        double x = o.getX() + 0.5 + Math.cos(a) * r, z = o.getZ() + 0.5 + Math.sin(a) * r;
        double[] next = DragonGlide.circle(x, z, o.getX() + 0.5, o.getZ() + 0.5, r, 1.0, arrivalTurn);
        moveTo(x, arrivalY, z, headingTo(next[0] - x, next[1] - z), 0.0F);
        getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
    }

    private void planArrival() {
        BlockPos o = getFightOrigin();
        double cx = o.getX() + 0.5, cz = o.getZ() + 0.5, r = EndOverhaulConfig.dragonArrivalRadius();
        double ceiling = Domains.cloudHeight(level()) - EndOverhaulConfig.dragonArrivalUnderCloud();
        arrivalY = DragonGlide.circleY(o.getY(), EndOverhaulConfig.dragonArrivalHeight(), ceiling,
                DragonGlide.ringTop(ground(), cx, cz, r, 12), EndOverhaulConfig.dragonGlideClearance());
        var hull = DragonCollision.dims(this);
        arrivalBearing = DragonGlide.bestBearing(ground(), cx, cz, o.getY(), r, hull.nose(), hull.length() - hull.nose(), hull.width() / 2, 8);
        arrivalTarget = position();
    }

    /** Its heading (vanilla's dragon yaw) when it flies toward (dx, dz). */
    static float headingTo(double dx, double dz) {
        return Mth.wrapDegrees(180.0F - (float) Math.toDegrees(Math.atan2(dx, dz)));
    }

    /**
     * Server, each tick: its first flight. True while it circles (nothing else of its flight runs then). Provoked, or
     * knocked out of its circle, it drops the arrival and fights from where it is, in open sky.
     */
    private boolean arrivalTick() {
        if (landingPath != null && getPhaseManager().getCurrentPhase().getPhase() != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING) endLanding();
        if (landingPath != null && calmLanding && provoked() && getY() - getFightOrigin().getY() > BREAK_OFF) {
            endLanding(); // hit on its way down to rest: it takes up the fight instead
            patrolReset = true;
            getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
        }
        if (!arriving) return false;
        if (provoked() || getPhaseManager().getCurrentPhase().getPhase() != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN) {
            arriving = false;
            arrivalTarget = null;
            patrolReset = true;
            return false;
        }
        if (arrivalTarget == null) planArrival(); // loaded from a save
        if (!arrivalSeen && tickCount % 10 == 0 && level() instanceof ServerLevel server && seenFrom(server)) {
            arrivalSeen = true;
            planArrival(); // with the land as it is now
            if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_ROAR.get(), 8.0F, 1.0F);
        }
        BlockPos o = getFightOrigin();
        if (arrivalSeen && DragonGlide.reached(getX(), getZ(), o.getX() + 0.5, o.getZ() + 0.5, arrivalBearing, 0.1)) {
            arriving = false;
            arrivalTarget = null;
            patrolReset = true;
            getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING);
        }
        return true;
    }

    /** Server: ticks since the blow that kills it (0: not struck yet; {@link #lastBlowTick}). */
    private int lastBlowTicks;

    /**
     * Whether it has taken the blow that kills it and is flying home to die (server). Vanilla holds a dragon killed in
     * the air at 1 health, beyond any hurt, until it comes within 10 blocks of its perch.
     */
    public boolean takenLastBlow() {
        return lastBlowTicks > 0 || getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.DYING;
    }

    /**
     * Server, each tick: a dragon dealt its last blow dies, whatever else had hold of it (Rowen, 2026-12-22: "stuck on
     * 1 HP infinitely"). A chain anchor, a stagger or a hunt's end used to put it back in the fight at 1 health, and a
     * hill in its way could keep it from its perch for good. It flies home over everything, and after
     * {@code dragon.deathFlightTicks} it dies where it is.
     */
    private void lastBlowTick() {
        if (!takenLastBlow()) return;
        if (isDeadOrDying()) return;
        if (lastBlowTicks++ == 0) {
            attacks.abort();
            endWindup();
            endLanding(); // the way home is laid from here
            arriving = false;
            arrivalTarget = null;
        }
        if (getPhaseManager().getCurrentPhase().getPhase() != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.DYING)
            getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.DYING);
        if (lastBlowTicks > EndOverhaulConfig.dragonDeathFlight()) setHealth(0.0F);
    }

    /** Tests: as if it had never been killed. */
    public void reviveForTests() {
        lastBlowTicks = 0;
        dragonDeathTime = 0;
        endLanding();
        setHealth(getMaxHealth());
        getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
    }

    /** Tests: someone has it in sight now. */
    public void seenForTests() {
        arrivalSeen = true;
    }

    /** Whether a player near enough for it to be drawn has it in plain sight. */
    private boolean seenFrom(ServerLevel server) {
        double range = Math.min(EndOverhaulConfig.dragonArrivalWatchRange(), server.getServer().getPlayerList().getViewDistance() * 16.0);
        range = Math.max(range, EndOverhaulConfig.dragonArrivalRadius() + 8); // someone in its nest always counts
        Vec3 at = position().add(0, getBbHeight() / 2, 0);
        for (net.minecraft.server.level.ServerPlayer p : server.players()) {
            if (!p.isAlive() || p.isSpectator() || Math.hypot(p.getX() - getX(), p.getZ() - getZ()) > range) continue;
            if (!loadedBetween(server, p.getEyePosition(), at)) continue; // a sight line must never load land
            var hit = server.clip(new net.minecraft.world.level.ClipContext(p.getEyePosition(), at, net.minecraft.world.level.ClipContext.Block.VISUAL,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, p));
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) return true;
        }
        return false;
    }

    /** Whether all the land under the line from {@code a} to {@code b} is loaded. */
    private static boolean loadedBetween(ServerLevel server, Vec3 a, Vec3 b) {
        int n = Mth.ceil(Math.hypot(b.x - a.x, b.z - a.z)) + 1;
        for (int i = 0; i <= n; i++) {
            int x = Mth.floor(Mth.lerp((double) i / n, a.x, b.x)), z = Mth.floor(Mth.lerp((double) i / n, a.z, b.z));
            if (!server.hasChunksAt(x - 1, z - 1, x + 1, z + 1)) return false;
        }
        return true;
    }

    /** Server, from its move: the motion of its arrival or its landing this tick (it turns to face it), or null. */
    @org.jetbrains.annotations.Nullable
    private Vec3 glide() {
        if (dragonDeathTime > 0 || isDeadOrDying()) return null;
        BlockPos o = getFightOrigin();
        double cx = o.getX() + 0.5, cz = o.getZ() + 0.5;
        Vec3 was = getDeltaMovement();
        if (arriving && rebornTicks() < REBORN_TICKS) return Vec3.ZERO; // it rises over the Heart first
        if (arriving && arrivalTarget != null) {
            double speed = EndOverhaulConfig.dragonArrivalSpeed();
            double[] next = DragonGlide.circle(getX(), getZ(), cx, cz, EndOverhaulConfig.dragonArrivalRadius(), speed, arrivalTurn);
            Vec3 v = new Vec3(next[0] - getX(), Mth.clamp((arrivalY - getY()) * 0.05, -speed / 2, speed / 2), next[1] - getZ());
            double[] ahead = DragonGlide.circle(next[0], next[1], cx, cz, EndOverhaulConfig.dragonArrivalRadius(), speed * 10, arrivalTurn);
            arrivalTarget = new Vec3(ahead[0], arrivalY, ahead[1]);
            faceToward(arrivalTarget);
            return v;
        }
        boolean dying = takenLastBlow();
        if (!dying && getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.TAKEOFF) {
            if (!liftingOff()) return null;
            holdHeading();
            return new Vec3(0, Mth.clamp(was.y + 0.04, 0.1, EndOverhaulConfig.dragonArrivalSpeed()), 0);
        }
        liftFrom = Double.NaN;
        if (!dying && getPhaseManager().getCurrentPhase().getPhase() != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING) return null;
        if (fromUnder != null) {
            Vec3 left = new Vec3(fromUnder.x - getX(), 0, fromUnder.z - getZ());
            double step = EndOverhaulConfig.dragonArrivalSpeed() / 2;
            holdHeading();
            if (left.length() > step) return left.normalize().scale(step);
            landingPath = null; // out in the open: its way down is laid again from here
            fromUnder = null;
            return left;
        }
        double dx = cx - getX(), dz = cz - getZ(), dist = Math.sqrt(dx * dx + dz * dz);
        if (dying && dist < 1) { // over its nest: it dies there, in the open, rather than sink into a high rim
            setHealth(0.0F);
            return Vec3.ZERO;
        }
        if (landingPath == null) {
            calmLanding = !provoked();
            landingPath = DragonGlide.path(ground(), getX(), getZ(), cx, cz, o.getY(), 8, EndOverhaulConfig.dragonGlideClearance());
            var hull = DragonCollision.dims(this);
            landingYaw = DragonGlide.yawFrom(DragonGlide.bestBearing(ground(), cx, cz, o.getY(), 12, hull.nose(), hull.length() - hull.nose(), hull.width() / 2, 4));
            if (!dying) setAttackPose(DragonAttacks.POSE_SETTLE);
        }
        double sink = EndOverhaulConfig.dragonSettleSpeed();
        double[] m = DragonGlide.descend(landingPath, dist, getY(), o.getY(), EndOverhaulConfig.dragonArrivalSpeed(), sink);
        Vec3 v = dist < 1.0E-3 ? new Vec3(0, m[1], 0) : new Vec3(dx / dist * m[0], m[1], dz / dist * m[0]);
        // out of its circle into the way in along an arc, not a corner; over the nest it answers at once
        boolean climbing = dist > 6 && m[0] < 0.25 * Math.min(1, EndOverhaulConfig.dragonArrivalSpeed()) && m[1] > 0;
        double turnIn = climbing ? 1.0 : 0.15; // and it stops short of what it must climb
        if (dist > 12) v = new Vec3(Mth.lerp(turnIn, was.x, v.x), v.y, Mth.lerp(turnIn, was.z, v.z));
        // climbing straight up beside a tower or a cliff it keeps its heading: a turn could swing its body into it
        if (climbing) {
            holdHeading();
            // an islet or a ledge over it: out from under it first
            if (DragonCollision.embeddedAfter(this, v) && !DragonCollision.embeddedAfter(this, Vec3.ZERO)) {
                fromUnder = DragonCollision.openSkyNear(this, ground(), EndOverhaulConfig.dragonOverhangReach());
                if (fromUnder != null) return Vec3.ZERO;
            }
        } else if (dist > 6) faceToward(new Vec3(getX() + v.x * 20, getY(), getZ() + v.z * 20));
        else turnTo(landingYaw, 5.0F);
        // the landing clip starts so that it ends as it touches down
        if (dist < 2 && getY() - o.getY() <= sink * LAND_TICKS && entityData.get(ATTACK_POSE) == DragonAttacks.POSE_SETTLE) setAttackPose(DragonAttacks.POSE_NONE);
        return v;
    }

    /** Server: the height it is getting up from (NaN: it is not). A hunt moves its fight origin first, so not its perch's. */
    private double liftFrom = Double.NaN;

    /**
     * Whether it is still getting up: straight up out of its nest, a wingbeat faster each tick, and only then does
     * vanilla's takeoff begin (DragonTakeoffMixin). That one sinks and slides off through the rim, and left it held fast
     * in the nest once its body was solid again.
     */
    public boolean liftingOff() {
        int height = EndOverhaulConfig.dragonLiftOff();
        if (height <= 0 || isDeadOrDying()) return false;
        if (Double.isNaN(liftFrom)) liftFrom = getY();
        double up = getY() - liftFrom;
        return up < height || up < height + 24 && DragonCollision.embeddedAfter(this, Vec3.ZERO);
    }

    /** Keeps the heading its hull stands at (vanilla's phase has already turned it this tick). */
    private void holdHeading() {
        setYRot(hullYaw());
        yRotA = 0.0F;
    }

    private void endLanding() {
        landingPath = null;
        fromUnder = null;
        if (entityData.get(ATTACK_POSE) == DragonAttacks.POSE_SETTLE) setAttackPose(DragonAttacks.POSE_NONE);
    }

    // ---- its solid body (change plan Dec 21: dragonCollision; DragonCollision, DragonHull) ----

    /** Wings tucked in to slip past something a wing probe hit (synced; the client folds them back). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> TUCKED =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    /** Dazed after ramming a wall (synced; the client shows it). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> STAGGERED =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    /** Abyss cyan (#3FE6D2): the dazed glow round its head. */
    private static final org.joml.Vector3f CYAN = new org.joml.Vector3f(0x3F / 255F, 0xE6 / 255F, 0xD2 / 255F);
    /** Ticks a tuck is held after the last probe that wanted it, so the wings do not flicker. */
    private static final int TUCK_HOLD = 10;
    /** Server: the heading its hull last stood at (NaN before its first move); ticks left of a stagger, of a tuck, of
     *  slipping through blocks; ticks it has been wedged. */
    private float hullYaw = Float.NaN;
    private int staggerLeft, tuckLeft, slipLeft, stuckTicks;
    /** Client: how far its wings are tucked (0..1), eased. */
    private float tuck, tuckO;

    /** Every move it makes goes through its hull first: it cannot pass through blocks (dragonCollision.enabled). */
    @Override
    public void move(net.minecraft.world.entity.MoverType type, Vec3 delta) {
        if (!level().isClientSide) {
            Vec3 driven = isDeadOrDying() ? null : attacks.drive(); // a scripted attack flies it itself
            if (driven == null) driven = glide(); // and so do its arrival and every landing
            if (driven != null) {
                delta = driven;
                setDeltaMovement(driven);
            }
        }
        if (DragonCollision.active(this)) delta = DragonCollision.collide(this, delta);
        else if (!level().isClientSide) { // a ghost for now (perch, switch off): its hull follows its heading
            hullYaw = getYRot();
            trail.clear();
            retraceLeft = 0;
        }
        super.move(type, delta);
    }

    /** Server: the heading its hull stood at after its last move (its heading now before the first). */
    public float hullYaw() {
        return Float.isNaN(hullYaw) ? getYRot() : hullYaw;
    }

    public void setHullYaw(float yaw) {
        hullYaw = yaw;
    }

    /** Whether it is ramming (a charge; later a dive): its probes do not steer it off walls, and a hard hit staggers it. */
    public boolean isRamming() {
        return staggerLeft == 0 && (attacks.diving()
                || getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER);
    }

    /** Whether it is dazed after ramming a wall (both sides). */
    public boolean isStaggered() {
        return entityData.get(STAGGERED);
    }

    /**
     * It rammed a wall flying {@code heading}: dazed for {@code dragonCollision.staggerTicks}, it recoils, sinks
     * {@code staggerDrop} and takes {@code staggerDamageMultiplier} damage, its head glowing cyan. The players' window.
     */
    public void stagger(Vec3 heading) {
        if (level().isClientSide || staggerLeft > 0 || takenLastBlow()) return;
        // a Starfall Dive into a tower dazes it longer (dragonAttacks.starfallDive.staggerTicks)
        int ticks = attacks.diving() ? io.github.rowena151.endoverhaul.config.DragonAttackConfig.DIVE_STAGGER.i()
                : io.github.rowena151.endoverhaul.config.DragonCollisionConfig.staggerTicks();
        if (ticks <= 0) return;
        attacks.abort();
        staggerLeft = ticks;
        entityData.set(STAGGERED, true);
        var phases = getPhaseManager();
        phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING);
        if (phases.getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.DragonHoverAccessor hover)
            hover.endoverhaul$setTargetLocation(new Vec3(getX(), getY() - io.github.rowena151.endoverhaul.config.DragonCollisionConfig.staggerDrop(), getZ()));
        Vec3 back = heading.lengthSqr() > 1.0E-6 ? heading.normalize().scale(-0.4) : Vec3.ZERO;
        setDeltaMovement(back.x, -0.1, back.z);
        playAction("stagger_air");
        if (!isSilent()) {
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_HURT.get(), 6.0F, 0.85F);
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_CRASH.get(), 6.0F, 0.75F);
        }
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new net.minecraft.core.particles.DustParticleOptions(CYAN, 2.0F), head.getX(), head.getY(0.5), head.getZ(), 30, 1.0, 0.6, 1.0, 0.0);
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, head.getX(), head.getY(0.5), head.getZ(), 20, 1.2, 0.8, 1.2, 0.3);
        }
    }

    /** Ticks of stagger left (server). */
    public int staggerLeft() {
        return staggerLeft;
    }

    private void endStagger() {
        staggerLeft = 0;
        entityData.set(STAGGERED, false);
    }

    public int stuckTicks() {
        return stuckTicks;
    }

    public void setStuckTicks(int ticks) {
        stuckTicks = ticks;
    }

    /** Server: the way it backs off what it was wedged against, a tick's flight, and the ticks left of it. */
    private Vec3 backOff = Vec3.ZERO;
    /** Ticks after a back-off within which the next one counts as the same corner. */
    private static final int BACK_OFF_ROW = 200;
    private int backOffLeft, backOffs, lastBackOff;

    public void backOff(Vec3 step, int ticks) {
        backOff = step;
        backOffLeft = ticks;
        if (ticks <= 0) return;
        backOffs = backOffsLately() + 1;
        lastBackOff = tickCount;
    }

    /** How often it has backed off in a row, each soon after the last: it keeps coming back to the same corner. */
    public int backOffsLately() {
        return tickCount - lastBackOff > BACK_OFF_ROW ? 0 : backOffs;
    }

    /** This tick's flight while it backs off; null when it does not. */
    @org.jetbrains.annotations.Nullable
    public Vec3 backingOff() {
        return backOffLeft > 0 ? backOff : null;
    }

    /** Where its hull stood and faced, move by move, newest last: the one way out of a corner that is sure to be open. */
    private record Pose(Vec3 at, float yaw) {}

    /** Moves and turns it remembers (10 seconds): enough that turning on the spot in a corner does not push out the way in. */
    private static final int TRAIL = 200;
    /** Turns on the spot it takes back in one tick. */
    private static final int TURNS_BACK = 8;
    private final java.util.ArrayDeque<Pose> trail = new java.util.ArrayDeque<>();
    private int retraceLeft;
    private Vec3 retraceFrom = Vec3.ZERO;

    /** Server: it is about to make a move from where it stands, its hull facing {@code yaw}. */
    void leaves(float yaw) {
        Pose last = trail.peekLast();
        if (last != null && last.at.distanceToSqr(position()) > 16) trail.clear(); // it was put somewhere else
        else if (last != null && last.yaw == yaw && last.at.distanceToSqr(position()) < 1.0E-4) return;
        trail.addLast(new Pose(position(), yaw));
        if (trail.size() > TRAIL) trail.removeFirst();
    }

    /** Server: its hull is inside blocks, so how it got here is no way out. */
    void forgetTrail() {
        trail.clear();
    }

    /** Shut in every way it could back off straight: it breaks off its attack and goes back the way it came, move by move, until it is {@code backOffReach} off. False if it remembers no way that leads {@code least} blocks off. */
    public boolean retrace(double least) {
        if (trail.stream().noneMatch(p -> p.at.distanceToSqr(position()) >= least * least)) return false;
        attacks.giveUp();
        backOff(Vec3.ZERO, 0);
        backOffs = backOffsLately() + 1;
        lastBackOff = tickCount;
        retraceLeft = trail.size();
        retraceFrom = position();
        return true;
    }

    public boolean retracing() {
        return retraceLeft > 0;
    }

    /** One move back along its trail, with the turns on the spot before it: turns its hull as it stood there and returns the way to it, or null when it is through (or something has got in the way). */
    @org.jetbrains.annotations.Nullable
    Vec3 retraceStep() {
        lastBackOff = tickCount; // the tries in a row count from the end of this one
        Pose p = trail.pollLast();
        retraceLeft--;
        for (int i = 1; i < TURNS_BACK && p != null && p.at.distanceToSqr(position()) < 1.0E-4 && !trail.isEmpty(); i++) {
            p = trail.pollLast();
            retraceLeft--;
        }
        Vec3 by = p == null ? null : p.at.subtract(position());
        if (by == null || by.lengthSqr() > 16 || DragonCollision.embeddedAt(this, p.at, p.yaw)) {
            retraceLeft = 0;
            trail.clear();
            return null;
        }
        setYRot(p.yaw);
        yRotA = 0.0F;
        hullYaw = p.yaw;
        setDeltaMovement(Vec3.ZERO);
        double reach = io.github.rowena151.endoverhaul.config.DragonCollisionConfig.backOffReach();
        if (p.at.distanceToSqr(retraceFrom) >= reach * reach) retraceLeft = 0;
        return by;
    }

    /** Wedged too long: for {@code ticks} it slips through blocks, so it is never trapped for good. */
    public void slipThrough(int ticks) {
        slipLeft = Math.max(slipLeft, ticks);
    }

    public boolean slippingThrough() {
        return slipLeft > 0;
    }

    /** Server: a probe wants its wings tucked this tick (held {@link #TUCK_HOLD} ticks after the last). */
    public void setTucked(boolean wanted) {
        if (wanted) tuckLeft = TUCK_HOLD;
        boolean on = tuckLeft > 0;
        if (on != entityData.get(TUCKED)) entityData.set(TUCKED, on);
    }

    public boolean isTucked() {
        return entityData.get(TUCKED);
    }

    /** Client: how far its wings are tucked now (0 spread .. 1 tucked). */
    public float tuck(float partialTick) {
        return Mth.lerp(partialTick, tuckO, tuck);
    }

    // ---- chained down by a Chain Anchor (change plan Dec 21: chains.*; chain.ChainAnchorBlock) ----

    /** Held low by an anchor's chain (synced). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> BOUND =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    /** Server: ticks left chained, where it is held, and the game time any anchor may chain it again. */
    private int bindLeft, bindTicks;
    @org.jetbrains.annotations.Nullable private Vec3 boundAt;
    private long bindAgainAt;

    /**
     * Whether a Chain Anchor may chain it down now: alive, not chained already or lately ({@code chains.globalBindCooldown}),
     * and its towers' crystals all broken (the anchors are the late fight's tool).
     */
    public boolean canBeAnchored() {
        return !level().isClientSide && isAlive() && !isDeadOrDying() && dragonDeathTime == 0 && !takenLastBlow() && bindLeft == 0
                && level().getGameTime() >= bindAgainAt && crystalsAlive() == 0 && fightPhase() == DragonFightPlan.Phase.UNBOUND;
    }

    public boolean isBound() {
        return entityData.get(BOUND);
    }

    /** Tests: when any anchor may chain it again. */
    public void anchorCooldownOverForTests() {
        bindAgainAt = 0;
    }

    /**
     * An anchor's chain caught it: for {@code ticks} it is held {@code chains.boundHeight} over the anchor, a little out
     * toward where it was, hanging in the air where the players can reach it.
     */
    public void bindTo(BlockPos anchor, int ticks) {
        if (level().isClientSide || ticks <= 0 || takenLastBlow()) return;
        if (staggerLeft > 0) endStagger();
        endWindup();
        attacks.abort();
        bindTicks = ticks;
        backOffLeft = retraceLeft = 0;
        Vec3 a = Vec3.atCenterOf(anchor);
        Vec3 out = new Vec3(getX() - a.x, 0, getZ() - a.z);
        double reach = 8.0 * renderScale();
        out = out.lengthSqr() > 1.0E-4 ? out.normalize().scale(reach) : new Vec3(reach, 0, 0);
        boundAt = a.add(out).add(0, io.github.rowena151.endoverhaul.config.ChainConfig.boundHeight(), 0);
        bindLeft = ticks;
        entityData.set(BOUND, true);
        holdBound();
        playAction("hurt");
        if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_ROAR.get(), 8.0F, 0.8F);
    }

    private void holdBound() {
        var phases = getPhaseManager();
        if (phases.getCurrentPhase().getPhase() != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING)
            phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING);
        if (boundAt != null && phases.getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.DragonHoverAccessor hover)
            hover.endoverhaul$setTargetLocation(boundAt);
    }

    private void bindTick() {
        if (bindLeft <= 0) return;
        if (isDeadOrDying() || takenLastBlow()) {
            bindLeft = 0;
            entityData.set(BOUND, false);
            return;
        }
        holdBound();
        if (level() instanceof ServerLevel server) attacks.thrash(server, bindTicks - bindLeft, bindLeft); // Anchor + Thrash
        if (bindLeft % 4 == 0 && level() instanceof ServerLevel server)
            server.sendParticles(new net.minecraft.core.particles.DustParticleOptions(CYAN, 1.4F), head.getX(), head.getY(0.5), head.getZ(), 4, 0.5, 0.3, 0.5, 0.0);
        if (--bindLeft == 0) {
            entityData.set(BOUND, false);
            boundAt = null;
            bindAgainAt = level().getGameTime() + io.github.rowena151.endoverhaul.config.ChainConfig.globalBindCooldown();
            getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
            if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CHAIN_SNAP.get(), 6.0F, 0.5F);
        }
    }

    /** Ticks it stays chained (server). */
    public int bindLeft() {
        return bindLeft;
    }

    /** Each tick, both sides: the stagger runs out, a tuck eases, a slip ends. */
    private void bodyTick() {
        if (level().isClientSide) {
            tuckO = tuck;
            tuck += ((isTucked() ? 1.0F : 0.0F) - tuck) * 0.25F;
            return;
        }
        if (slipLeft > 0) slipLeft--;
        if (backOffLeft > 0) backOffLeft--;
        if (tuckLeft > 0 && --tuckLeft == 0) setTucked(false);
        bindTick();
        if (staggerLeft <= 0) return;
        var phases = getPhaseManager();
        if (isDeadOrDying() || phases.getCurrentPhase().getPhase() != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING) {
            endStagger(); // knocked out of it (died, landed, a test set its phase)
            return;
        }
        if (staggerLeft % 4 == 0 && level() instanceof ServerLevel server)
            server.sendParticles(new net.minecraft.core.particles.DustParticleOptions(CYAN, 1.6F), head.getX(), head.getY(0.5), head.getZ(), 6, 0.6, 0.4, 0.6, 0.0);
        if (--staggerLeft == 0) {
            endStagger();
            phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("Cell", cell.key());
        if (wild != 0) tag.putInt("Wild", wild);
        BlockPos o = getFightOrigin();
        if (huntHome != null) o = huntHome; // a hunt for whoever hurt its young is not kept: it wakes at home
        tag.putIntArray("Perch", new int[] {o.getX(), o.getY(), o.getZ()});
        tag.putInt("AgeStep", ageStep());
        if (slayer != null) tag.putUUID("Slayer", slayer);
        fighters.save(tag);
        if (attacks.rank() >= 0) tag.putInt("FightRank", attacks.rank());
        if (fightSize > 1) tag.putInt("FightSize", fightSize); // its health modifier is saved with its attributes
        if (entityData.get(RESTING)) tag.putBoolean("Resting", true);
        if (arriving) tag.putBoolean("Arriving", true);
        if (lastHealSpill > Long.MIN_VALUE / 2) tag.putLong("LastHealSpill", lastHealSpill); // the rate limit holds over a reload
        long provoked = provokedUntil - level().getGameTime();
        if (provoked > 0) tag.putLong("ProvokedFor", provoked);
        if (windupLeft > 0 && windupTarget != null) {
            tag.putInt("WindupLeft", windupLeft);
            tag.putDouble("WindupFloor", windupFloor);
            tag.putDouble("WindupX", windupTarget.x);
            tag.putDouble("WindupY", windupTarget.y);
            tag.putDouble("WindupZ", windupTarget.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        cell = CellPos.fromKey(tag.getLong("Cell"));
        if (tag.getInt("Wild") != 0) {
            wild = tag.getInt("Wild");
            entityData.set(WILD, true); // its health attribute is saved by vanilla
        }
        if (tag.contains("AgeStep")) entityData.set(AGE, Math.max(-1, tag.getInt("AgeStep")));
        entityData.set(SCALE, kindScale() * (float) ageParams().scale());
        int[] p = tag.getIntArray("Perch");
        if (p.length == 3) setFightOrigin(new BlockPos(p[0], p[1], p[2]));
        if (tag.hasUUID("Slayer")) slayer = tag.getUUID("Slayer");
        fighters.load(tag);
        if (tag.contains("FightRank")) attacks.loadRank(tag.getInt("FightRank"));
        fightSize = Math.max(1, tag.getInt("FightSize"));
        if (tag.contains("LastHealSpill")) lastHealSpill = tag.getLong("LastHealSpill");
        if (tag.getLong("ProvokedFor") > 0) provokedUntil = level().getGameTime() + tag.getLong("ProvokedFor");
        arriving = tag.getBoolean("Arriving");
        if (tag.getBoolean("Resting")) {
            entityData.set(RESTING, true);
            aloneTicks = EndOverhaulConfig.dragonRestAfter();
        }
        // Saved mid wind-up (vanilla saves the HOVERING phase): pick the wind-up up where it was, or vanilla's hover
        // would hold it in the air for good.
        if (tag.getInt("WindupLeft") > 0) {
            windupLeft = tag.getInt("WindupLeft");
            windupFloor = tag.getDouble("WindupFloor");
            windupTarget = new net.minecraft.world.phys.Vec3(tag.getDouble("WindupX"), tag.getDouble("WindupY"), tag.getDouble("WindupZ"));
            entityData.set(WINDUP, true);
        } else if (getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING) {
            getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
        }
    }

    // ---- its own voice (scripts/mob-sounds.py), not vanilla's; the growl between is swapped in DragonVoiceMixin ----

    @Override
    public void playSound(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        super.playSound(io.github.rowena151.endoverhaul.sound.DragonVoice.of(this, sound), volume, pitch);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_GROWL.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        // The last blow only: the long death roar comes as it falls (DragonDeathRoarMixin).
        return io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_HURT.get();
    }

    /** Client: the roar on its perch before it breathes (DragonPerchVoiceMixin, once a breath). */
    public void roarOnPerch() {
        if (isSilent()) return;
        level().playLocalSound(getX(), getY(), getZ(), io.github.rowena151.endoverhaul.sound.DragonVoice.of(this, io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_ROAR.get()),
                getSoundSource(), 2.5F, 0.8F + random.nextFloat() * 0.3F, false);
    }

    @Override
    public void onFlap() {
        // drawn, its wings sound as they beat (sound/MotionSounds); this clock is for one behind you
        if (level().isClientSide && !isSilent() && !io.github.rowena151.endoverhaul.sound.MotionSounds.drawn(this) && !getPhaseManager().getCurrentPhase().isSitting())
            level().playLocalSound(getX(), getY(), getZ(), io.github.rowena151.endoverhaul.sound.DragonVoice.of(this, io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_FLAP.get()), getSoundSource(), 5.0F, 0.9F + random.nextFloat() * 0.2F, false);
    }
}
