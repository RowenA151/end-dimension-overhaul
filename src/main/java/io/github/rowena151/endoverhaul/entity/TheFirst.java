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
public class TheFirst extends PathfinderMob implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, io.github.rowena151.endoverhaul.alive.Manners.Mannered {
    private static final String MODEL = "the_first";
    /**
     * At rest (scripts/models/the_first_anims.py): its idle (a deep contrapposto, slow breath), shifting its weight,
     * a glance over its shoulder, weighing something (consider), watching its halo, swaying, studying its hands,
     * reaching with arms that lengthen; and two mannerisms of its role's own.
     */
    private static final String[] SHARED_IDLES = {"idle_shift", "idle_glance", "consider", "idle_halo", "idle_sway", "idle_hands", "idle_reach", "idle_robes", "idle_settle", "idle_drowse", "idle_wind"};
    private static final io.github.rowena151.endoverhaul.anim.Anims.Idles[] IDLES = new io.github.rowena151.endoverhaul.anim.Anims.Idles[
            io.github.rowena151.endoverhaul.first.FirstRole.values().length];

    static {
        for (io.github.rowena151.endoverhaul.first.FirstRole r : io.github.rowena151.endoverhaul.first.FirstRole.values())
            IDLES[r.ordinal()] = io.github.rowena151.endoverhaul.anim.Anims.idles(MODEL, "idle", roleIdles(r));
    }

    /** The idle variations of a role: the shared ones and its own two (the Wellkeeper's vessel and watch, ...). */
    static String[] roleIdles(io.github.rowena151.endoverhaul.first.FirstRole r) {
        String[] own = switch (r) {
            case WELLKEEPER -> new String[] {"idle_wellkeeper_vessel", "idle_wellkeeper_watch"};
            case MENDER -> new String[] {"idle_mender_brace", "idle_mender_lens"};
            case GATHERER -> new String[] {"idle_gatherer_basket", "idle_gatherer_forage"};
            case WAYFINDER -> new String[] {"idle_wayfinder_lantern", "idle_wayfinder_point"};
            case MOURNER -> new String[] {"idle_mourner_vigil", "idle_mourner_grieve"};
            case ELDER -> new String[] {"idle_elder_tendrils", "idle_elder_rest"};
            default -> new String[0];
        };
        String[] all = java.util.Arrays.copyOf(SHARED_IDLES, SHARED_IDLES.length + own.length);
        System.arraycopy(own, 0, all, SHARED_IDLES.length, own.length);
        return all;
    }

    private static final software.bernie.geckolib.animation.RawAnimation STALK = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "stalk"),
            WALK = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "stretch_walk"),
            WALK_ELDER = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "stretch_walk_elder"),
            MOURN = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "mourn"),
            LISTEN = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "listen"),
            DEATH = io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, "death");

    /** What it is busy with as it stands, shown by a pose of its own (synced); {@code clip} null: its idles. */
    public enum Doing {
        NONE(null),
        /** Hands stacked before it, knees soft: the vigil, a rite, its still spell. */
        STAND("idle_elder_rest"),
        /** Its hands over the well's liquid (the Wellkeeper). */
        TEND_WELL("idle_wellkeeper_vessel"),
        /** Bent to the ground or a plant: chipping a stone loose, tending chorus. */
        FORAGE("idle_gatherer_forage"),
        /** Its hands to hurt kin (the Mender). */
        MEND("idle_mender_lens"),
        /** Bowed over a grave cairn, or at a well that has lost its Wellkeeper. */
        GRIEVE("idle_mourner_grieve"),
        /** Pointing the way out over the void (the Wayfinder). */
        POINT("idle_wayfinder_point"),
        /** Its back turned on a player who wronged it: it does not listen. */
        TURNED(null);

        @Nullable
        private final software.bernie.geckolib.animation.RawAnimation pose;

        Doing(@Nullable String clip) {
            pose = clip == null ? null : io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, clip);
        }
    }

    private static final net.minecraft.network.syncher.EntityDataAccessor<Byte> DOING =
            net.minecraft.network.syncher.SynchedEntityData.defineId(TheFirst.class, net.minecraft.network.syncher.EntityDataSerializers.BYTE);
    /** Ticks a stride takes in the walk clips (two strides a loop); the clips' dash sits at this stride tick. */
    private static final int CLIP_STRIDE = 26, CLIP_DASH = 21;
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);
    /** Mourning shows on the client too (the bowed pose, no flicker). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> MOURNING =
            net.minecraft.network.syncher.SynchedEntityData.defineId(TheFirst.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    /** Its role in its village (markings, size and particles on the client; Jade names it). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Byte> ROLE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(TheFirst.class, net.minecraft.network.syncher.EntityDataSerializers.BYTE);
    /** A Gatherer's hands are full of orbs (a brighter shimmer). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> CARRYING =
            net.minecraft.network.syncher.SynchedEntityData.defineId(TheFirst.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    /** XP a Gatherer carries to its well. */
    private int carried;
    /** A visitor to the Overworld (docs/07): synced for its sculk tint and its fade. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> PILGRIM =
            net.minecraft.network.syncher.SynchedEntityData.defineId(TheFirst.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    /** Ticks left of a visitor's fade (0: not fading). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> FADING =
            net.minecraft.network.syncher.SynchedEntityData.defineId(TheFirst.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    /** A visitor's last game tick before it fades, and where it walks to (the city, portal or Relay it came to). */
    private long pilgrimUntil;
    @Nullable
    private BlockPos pilgrimTo;
    private static final net.minecraft.resources.ResourceLocation ELDER_PACE = io.github.rowena151.endoverhaul.EndOverhaul.id("elder_pace");
    /** Ticks still mourning (an Echo Shard in the well), and what it faces. */
    private int mourning;
    @Nullable
    private Vec3 mournAt;
    /** Domain checks in a row spent held inside an active domain. */
    private int caught;
    /** The last Aberrant this one mourned before hunting it. */
    @Nullable
    private java.util.UUID mourned;
    /** The well this one keeps to, if any. */
    @Nullable
    private BlockPos well;

    public TheFirst(EntityType<? extends TheFirst> type, Level level) {
        super(type, level);
        this.xpReward = 3;
    }

    private static final java.util.Map<String, Integer> MOMENTS = java.util.Map.of("perk", 12, "look_up", 70, "greet", 24);
    private final io.github.rowena151.endoverhaul.alive.Manners manners = new io.github.rowena151.endoverhaul.alive.Manners(this, MOMENTS);

    @Override
    public io.github.rowena151.endoverhaul.alive.Manners manners() {
        return manners;
    }

    @Override
    public boolean calm() {
        // nothing it has set out to do is broken off for one: only its strolls and looks
        return idle() && !isAggressive() && !pilgrim() && goalSelector.getAvailableGoals().stream()
                .noneMatch(g -> g.isRunning() && g.getPriority() < 9 && !(g.getGoal() instanceof io.github.rowena151.endoverhaul.alive.Manners.Hold)
                        && g.getGoal().getClass().getEnclosingClass() != io.github.rowena151.endoverhaul.alive.antic.Antics.class // nor what it does about a player
                        && g.getGoal().getClass().getEnclosingClass() != io.github.rowena151.endoverhaul.alive.antic.Pastimes.class); // or with itself
    }

    /** Who comes to its well is greeted, by how they are held (FirstDays). */
    @Override
    public boolean wary() {
        return false;
    }

    /** And those that came loose from them. */
    @Override
    public boolean kin(net.minecraft.world.entity.Mob other) {
        return other instanceof TheFirst || other instanceof io.github.rowena151.endoverhaul.hollow.Hollow;
    }

    /** Swims chest deep; the usual 0.4 blocks would stand one this tall on the water. Against a bank it rises to climb out. */
    @Override
    public double getFluidJumpThreshold() {
        return horizontalCollision ? super.getFluidJumpThreshold() : Math.max(super.getFluidJumpThreshold(), 0.5 * getBbHeight());
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new io.github.rowena151.endoverhaul.anim.GaitController<>(this, "base", 8, state -> {
            software.bernie.geckolib.animation.RawAnimation pose = basePose(state.isMoving());
            state.setControllerSpeed(pose == WALK || pose == STALK || pose == WALK_ELDER
                    ? strideSpeed((io.github.rowena151.endoverhaul.anim.GaitController<?>) state.getController(), state.getPartialTick()) : 1F);
            return state.setAndContinue(pose);
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.manners(this, MODEL, false, (f, clip) -> !f.mourning() && !f.isAggressive() && f.doing() == Doing.NONE, MOMENTS.keySet()));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.actions(this, MODEL, "hurt", "offering", "bow", "nod", "phase_in", "phase_out", "flicker", "attack", "convert"));
    }

    /** Dead, mourning, hunting an Aberrant, walking (the long reach), listening to a player close by, or at rest (its idles). */
    private software.bernie.geckolib.animation.RawAnimation basePose(boolean moving) {
        if (isDeadOrDying()) return DEATH;
        if (mourning()) return MOURN;
        if (moving) return isAggressive() ? STALK : role() == io.github.rowena151.endoverhaul.first.FirstRole.ELDER ? WALK_ELDER : WALK;
        Doing d = doing();
        if (d.pose != null) return d.pose;
        if (d != Doing.TURNED && level().getNearestPlayer(this, 5.0) != null) return LISTEN;
        return IDLES[role().ordinal()].pick(this);
    }

    /**
     * The walk clip's speed that keeps its strides on the server's stretch-phase clock ({@link #reachPhase}): its slow
     * reach and fast dash then land where the body really creeps and slides. Assumes the default reach and follow ticks
     * (the clips are made for 20 + 6); other settings just drift out of step.
     */
    private float strideSpeed(io.github.rowena151.endoverhaul.anim.GaitController<?> c, float partialTick) {
        int cycle = EndOverhaulConfig.firstReachTicks() + EndOverhaulConfig.firstFollowTicks();
        // the stride tick the server is at now, moved so its follow lands on the clip's dash (the client draws a mob's
        // moves a couple of ticks after the server makes them)
        double target = (level().getGameTime() + getId()) % cycle + (double) partialTick - EndOverhaulConfig.firstReachTicks() + CLIP_DASH - 2;
        return io.github.rowena151.endoverhaul.anim.ClipClock.lockTo(c.clipTicks(), target, CLIP_STRIDE, 0.08F, 0.5F);
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    /** Plays a one-shot (hurt, offering, phase_in, flicker) on every watching client. */
    public void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, anim);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(MOURNING, false);
        b.define(ROLE, (byte) 0);
        b.define(CARRYING, false);
        b.define(PILGRIM, false);
        b.define(FADING, 0);
        b.define(DOING, (byte) 0);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.STEP_HEIGHT, 1.0).add(Attributes.ATTACK_DAMAGE, 8.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MournGoal());
        goalSelector.addGoal(1, new WatchGoal());
        goalSelector.addGoal(2, new LeaveFieldGoal());
        goalSelector.addGoal(3, new PilgrimGoal());
        goalSelector.addGoal(3, new io.github.rowena151.endoverhaul.first.Wayfinder.EscortGoal(this));
        goalSelector.addGoal(4, new io.github.rowena151.endoverhaul.first.Gatherer.GatherGoal(this));
        // Their only hostility: an Aberrant, once mourned.
        goalSelector.addGoal(2, new io.github.rowena151.endoverhaul.combat.SwingGoal(this, 1.2,
                new io.github.rowena151.endoverhaul.combat.Swing(io.github.rowena151.endoverhaul.config.MobCombatConfig.FIRST_STRIKE, null, "attack", null, 11,
                        null, io.github.rowena151.endoverhaul.registry.ModSounds.FIRST_STRIKE, -1, false, false)));
        // Seen, not sensed through walls; never followed into an active domain.
        targetSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(this,
                io.github.rowena151.endoverhaul.aberrant.Aberrant.class, 10, true, false,
                a -> (!(a.level() instanceof ServerLevel sl) || !Domains.isActive(sl, a.getX(), a.getZ())) && leadsHunt(a)));
        // They hunt the small prey (2026-12-17): a Scutter, a Shardmole above ground, a Chorus Moth at rest; never an Elder or a
        // Mourner, never into an active domain, and only close by.
        int hunt = EndOverhaulConfig.firstHuntInterval();
        if (hunt > 0)
            targetSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(this,
                    net.minecraft.world.entity.LivingEntity.class, hunt, true, false, this::huntsNow) {
                // A chase ends as soon as the prey would no longer be picked (got away, out of range, into a domain).
                @Override
                public boolean canContinueToUse() {
                    return mob.getTarget() instanceof net.minecraft.world.entity.LivingEntity t && huntsNow(t) && super.canContinueToUse();
                }
            });
        goalSelector.addGoal(4, new AttendGoal());
        goalSelector.addGoal(4, new io.github.rowena151.endoverhaul.first.FirstDays.SearchGoal(this));
        // Their days by the well (1.0.0; the vigil, stillness, meetings and greetings 2026-12-22): a rite or a load of orbs
        // first, then a player come to the well, then the vigil, then each one's own work, and home again.
        goalSelector.addGoal(4, new io.github.rowena151.endoverhaul.first.WellLife.RiteGoal(this));
        goalSelector.addGoal(5, new io.github.rowena151.endoverhaul.first.FirstDays.GreetGoal(this));
        goalSelector.addGoal(5, new io.github.rowena151.endoverhaul.first.FirstDays.MendKinGoal(this));
        goalSelector.addGoal(6, new io.github.rowena151.endoverhaul.first.FirstDays.VigilGoal(this));
        goalSelector.addGoal(7, new io.github.rowena151.endoverhaul.first.WellLife.BuildGoal(this));
        goalSelector.addGoal(7, new io.github.rowena151.endoverhaul.first.WellLife.TendGoal(this));
        goalSelector.addGoal(7, new io.github.rowena151.endoverhaul.first.WellLife.EatMoteGoal(this));
        goalSelector.addGoal(7, new io.github.rowena151.endoverhaul.first.FirstDays.RimGoal(this));
        goalSelector.addGoal(7, new io.github.rowena151.endoverhaul.first.FirstDays.MeetGoal(this));
        goalSelector.addGoal(8, new io.github.rowena151.endoverhaul.first.FirstDays.StillGoal(this));
        goalSelector.addGoal(8, new io.github.rowena151.endoverhaul.first.WellLife.EdgeGoal(this));
        goalSelector.addGoal(8, new io.github.rowena151.endoverhaul.first.WellLife.ReturnGoal(this));
        goalSelector.addGoal(6, new io.github.rowena151.endoverhaul.alive.Manners.Hold(this));
        goalSelector.addGoal(9, new Stroll());
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 10.0F, 0.02F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    public Doing doing() {
        int i = entityData.get(DOING);
        return i >= 0 && i < Doing.values().length ? Doing.values()[i] : Doing.NONE;
    }

    public void setDoing(Doing d) {
        entityData.set(DOING, (byte) d.ordinal());
    }

    /** Ticks left attending to {@link #attended} (or a spot), called by another's goal, and the pose it holds meanwhile. */
    private int attending;
    @Nullable
    private net.minecraft.world.entity.Entity attended;
    private Vec3 attendAt = Vec3.ZERO;
    @Nullable
    private BlockPos attendFrom;
    private Doing attendDoing = Doing.NONE;

    /** Stops where it is and faces {@code e} for {@code ticks} (kin come to meet it, a player greeted); null lets it go. */
    public void attend(@Nullable net.minecraft.world.entity.Entity e, int ticks, Doing d) {
        attending = e == null ? 0 : ticks;
        attended = e;
        attendFrom = null;
        attendDoing = d;
    }

    /** Goes to {@code from} (null: stays where it is) and faces {@code at} until {@code ticks} have passed: a rite, an offering. */
    public void attend(Vec3 at, @Nullable BlockPos from, int ticks, Doing d) {
        attending = ticks;
        attended = null;
        attendAt = at;
        attendFrom = from;
        attendDoing = d;
    }

    /** A gesture to make in {@link #soonIn} ticks, so a group's do not all come at once. */
    @Nullable
    private String soon;
    private int soonIn;

    /** Plays {@code anim} in {@code ticks} (now for 0). */
    public void playSoon(String anim, int ticks) {
        if (ticks <= 0) {
            playAction(anim);
            return;
        }
        soon = anim;
        soonIn = ticks;
    }

    /** Whether it is attending to {@code e} now. */
    public boolean attending(net.minecraft.world.entity.Entity e) {
        return attending > 0 && attended == e;
    }

    /** Whether it is attending to anything now: kin, a player, a rite, an offering. */
    public boolean attending() {
        return attending > 0;
    }

    /** Nothing presses on it: it is free to be met, called to a rite, or to turn to a guest. */
    public boolean idle() {
        return isAlive() && !mourning() && !watchingNow() && !escorting() && !searching && lostPrey == null && attending <= 0 && carried == 0 && !fetching && getTarget() == null && doing() == Doing.NONE
                && (getMainHandItem().isEmpty() || role() == io.github.rowena151.endoverhaul.first.FirstRole.WELLKEEPER); // not while it carries a stone
    }

    /** Holds its feet and eyes on what it attends to. */
    private final class AttendGoal extends Goal {
        AttendGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return attending > 0 && !mourning() && !watchingNow() && !escorting() && getTarget() == null;
        }

        @Override
        public void start() {
            getNavigation().stop();
            if (attendFrom != null) getNavigation().moveTo(attendFrom.getX() + 0.5, attendFrom.getY(), attendFrom.getZ() + 0.5, 1.0);
        }

        @Override
        public void stop() {
            attending = 0;
            attended = null;
            setDoing(Doing.NONE);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (attended != null && (!attended.isAlive() || attended.level() != level())) {
                attending = 0;
                return;
            }
            if (attended != null) getLookControl().setLookAt(attended);
            else getLookControl().setLookAt(attendAt);
            if (getNavigation().isDone()) setDoing(attendDoing);
        }
    }

    /** Game time until which a test has it at one chore, and which: its days ({@code FirstDays}) wait meanwhile. */
    private long hurriedUntil;
    @Nullable
    private Class<?> hurriedAt;

    public boolean hurriedAway(Class<?> from) {
        return hurriedAt != null && hurriedAt != from && level().getGameTime() < hurriedUntil;
    }

    /** Tests: whether a goal of {@code kind} was hurried, so it does not wait for its part of the day. */
    public boolean hurried(Class<?> kind) {
        return hurriedAt == kind && level().getGameTime() < hurriedUntil;
    }

    /** Tests: the next try of each of its well-life goals of {@code kind} comes now. */
    public void hurry(Class<?> kind) {
        hurriedUntil = level().getGameTime() + 1200;
        hurriedAt = kind;
        for (var g : goalSelector.getAvailableGoals())
            if (kind.isInstance(g.getGoal()) && g.getGoal() instanceof io.github.rowena151.endoverhaul.first.WellLife.Paced p) p.hurry();
    }

    public void mourn(int ticks, Vec3 toward) {
        mourning = Math.max(mourning, ticks);
        mournAt = toward;
        forKin = false;
        entityData.set(MOURNING, true);
        getNavigation().stop();
        getLookControl().setLookAt(toward);
    }

    /** Whether it mourns one of its kin now, and the mourning a fight put off: ticks, and what it will face. */
    private boolean forKin;
    private int owed;
    private Vec3 owedAt = Vec3.ZERO;

    /** Mourns one of its kin, fallen at {@code at}: now, or once the fight it is in is over. */
    public void mournKin(int ticks, Vec3 at) {
        if (fighting()) {
            owed = Math.max(owed, ticks);
            owedAt = at;
            return;
        }
        mourn(ticks, at);
        forKin = true;
    }

    private boolean fighting() {
        return getTarget() != null && !quarry(getTarget());
    }

    /** A fight breaks off the mourning of kin; what is left of it comes after. */
    private void mournAfterTheFight() {
        if (forKin && mourning > 0 && fighting()) {
            owed = Math.max(owed, mourning);
            owedAt = mournAt == null ? position() : mournAt;
            mourning = 0;
            mournAt = null;
            forKin = false;
            entityData.set(MOURNING, false);
        } else if (owed > 0 && !fighting() && mourning <= 0) {
            int ticks = owed;
            owed = 0;
            mournKin(ticks, owedAt);
        }
    }

    /** Ticks left listening to music near the well (a horn, note block or jukebox), and where it comes from. */
    private int listening;
    @Nullable
    private Vec3 listenAt;

    /** Stands still and faces {@code at} for {@code ticks}: music near its well (docs/07). Not while mourning or hunting. */
    public void listen(int ticks, Vec3 at) {
        if (ticks <= 0 || mourning() || getTarget() != null) return;
        listening = Math.max(listening, ticks);
        listenAt = at;
        getNavigation().stop();
        getLookControl().setLookAt(at);
    }

    public boolean listeningNow() {
        return listening > 0;
    }

    /** Ticks left watching {@link #watched}, called by a shrieker (T19). */
    private int watching;
    @Nullable
    private net.minecraft.world.entity.Entity watched;

    /** Stands and watches {@code e} for {@code ticks}: a Wellkeeper come to see who set a shrieker off. */
    public void watch(int ticks, @Nullable net.minecraft.world.entity.Entity e) {
        watching = Math.max(watching, ticks);
        watched = e;
        getNavigation().stop();
        if (e != null) getLookControl().setLookAt(e);
    }

    public boolean watchingNow() {
        return watching > 0;
    }

    public boolean mourning() {
        return entityData.get(MOURNING);
    }

    public void setWell(@Nullable BlockPos well) {
        this.well = well;
        if (well != null) restrictTo(well, role() == io.github.rowena151.endoverhaul.first.FirstRole.WELLKEEPER
                ? Math.min(EndOverhaulConfig.firstWellRadius(), EndOverhaulConfig.wellkeeperRadius()) : EndOverhaulConfig.firstWellRadius());
        else clearRestriction(); // a village lost: it belongs nowhere now
    }

    public io.github.rowena151.endoverhaul.first.FirstRole role() {
        return io.github.rowena151.endoverhaul.first.FirstRole.byId(entityData.get(ROLE));
    }

    /** Takes a role: the Wellkeeper keeps close to its well, an Elder walks slower. */
    public void setRole(io.github.rowena151.endoverhaul.first.FirstRole role) {
        entityData.set(ROLE, (byte) role.ordinal());
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(ELDER_PACE);
            if (role == io.github.rowena151.endoverhaul.first.FirstRole.ELDER)
                speed.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ELDER_PACE, -0.3,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (well != null) setWell(well);
    }

    /** The role's signs on the client: a green shimmer of orbs at a Gatherer's hands, dim motes around an Elder. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide || isDeadOrDying()) return;
        if (fading() > 0) {
            // A visitor's fade: it comes apart into sculk souls and motes, rising.
            for (int i = 0; i < 3; i++)
                level().addParticle(random.nextInt(3) == 0 ? net.minecraft.core.particles.ParticleTypes.SCULK_SOUL : io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(),
                        getRandomX(0.8), getY() + random.nextDouble() * getBbHeight(), getRandomZ(0.8), 0, 0.03 + random.nextDouble() * 0.03, 0);
            return;
        }
        if (pilgrim() && random.nextInt(30) == 0)
            level().addParticle(net.minecraft.core.particles.ParticleTypes.SCULK_CHARGE_POP, getRandomX(0.6), getY() + random.nextDouble() * 0.3, getRandomZ(0.6), 0, 0.01, 0);
        switch (role()) {
            case GATHERER -> {
                if (random.nextInt(entityData.get(CARRYING) ? 1 : 6) == 0) {
                    double side = random.nextBoolean() ? 1 : -1, yaw = Math.toRadians(yBodyRot);
                    double hx = getX() + Math.cos(yaw) * 0.5 * side, hz = getZ() + Math.sin(yaw) * 0.5 * side;
                    level().addParticle(net.minecraft.core.particles.ParticleTypes.COMPOSTER, hx + (random.nextDouble() - 0.5) * 0.3,
                            getY() + 0.9 + random.nextDouble() * 0.4, hz + (random.nextDouble() - 0.5) * 0.3, 0, 0.01, 0);
                }
            }
            case ELDER -> {
                if (random.nextInt(4) == 0)
                    level().addParticle(net.minecraft.core.particles.ParticleTypes.WHITE_ASH, getRandomX(0.9), getY() + random.nextDouble() * getBbHeight(),
                            getRandomZ(0.9), 0, 0.01, 0);
            }
            case MOURNER -> {
                if (random.nextInt(20) == 0)
                    level().addParticle(io.github.rowena151.endoverhaul.registry.ModWeather.WELL_HAZE.get(), getRandomX(0.4), getY() + getBbHeight() * 0.85, getRandomZ(0.4), 0, -0.02, 0);
            }
            default -> {
            }
        }
    }

    /**
     * Whether this one may pick a fight with {@code a} on its own: a Mourner leads, and the rest wait for it while a
     * Mourner near them can see that Aberrant (it will start the hunt and rally them). Struck by one, any First fights back.
     */
    private boolean leadsHunt(net.minecraft.world.entity.LivingEntity a) {
        if (role() == io.github.rowena151.endoverhaul.first.FirstRole.MOURNER) return true;
        return level().getEntitiesOfClass(TheFirst.class, getBoundingBox().inflate(EndOverhaulConfig.mournerLeadRange()),
                k -> k != this && k.isAlive() && k.role() == io.github.rowena151.endoverhaul.first.FirstRole.MOURNER && k.hasLineOfSight(a)).isEmpty();
    }

    /** The Shardmole it is after, and where the last one dug itself in (until it goes to look: {@code FirstDays.SearchGoal}). */
    @Nullable
    private io.github.rowena151.endoverhaul.prey.Shardmole hunted;
    @Nullable
    private BlockPos lostPrey;
    private long lostAt;
    /** Whether it is on its way to such a spot, or bent over it. */
    private boolean searching;
    /** Whether it is on its way to a stray orb (Gatherer). */
    private boolean fetching;

    /** Where prey has just dug itself in, once: asking forgets it. Null too when that was a while ago, or far from here. */
    @Nullable
    public BlockPos takeLostPrey() {
        BlockPos p = lostPrey;
        lostPrey = null;
        return p != null && level().getGameTime() - lostAt <= 100 && p.distToCenterSqr(position()) <= 16 * 16 ? p : null;
    }

    public void setFetching(boolean s) {
        fetching = s;
    }

    public void setSearching(boolean s) {
        searching = s;
    }

    /** Whether it is after prey that dug itself in (bending down for a crop or a cairn's stone is not that). */
    public boolean searching() {
        return searching;
    }

    /** Whether {@code e} is something the First hunt for food: the small prey, a wild Breath Grazer or Void Drifter. */
    public static boolean quarry(@Nullable net.minecraft.world.entity.Entity e) {
        return e instanceof io.github.rowena151.endoverhaul.prey.EndPrey || e instanceof io.github.rowena151.endoverhaul.entity.BreathGrazer
                || e instanceof io.github.rowena151.endoverhaul.entity.VoidDrifter;
    }

    /**
     * Whether this one would hunt {@code e} now: catchable prey, or a wild Breath Grazer or Void Drifter low enough to
     * reach, within 16 blocks, outside any active domain. Public for tests.
     */
    public boolean huntsNow(net.minecraft.world.entity.LivingEntity e) {
        boolean prey = e instanceof io.github.rowena151.endoverhaul.prey.EndPrey p ? p.huntable() : io.github.rowena151.endoverhaul.first.WellLife.beast(this, e);
        if (!prey) return false;
        io.github.rowena151.endoverhaul.first.FirstRole r = role();
        if (r == io.github.rowena151.endoverhaul.first.FirstRole.ELDER || r == io.github.rowena151.endoverhaul.first.FirstRole.MOURNER) return false;
        if (mourning() || watchingNow() || escorting() || e.distanceToSqr(this) > 16 * 16) return false;
        return !(e.level() instanceof ServerLevel sl) || !Domains.isActive(sl, e.getX(), e.getZ());
    }

    @Nullable
    public BlockPos well() {
        return well;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (level() instanceof ServerLevel msl) manners.tick(msl);
        // Pinstone (docs/19): stability is what unmade them. Caught in a field it stops flickering and leaves by the
        // shortest way; it keeps out of one.
        if (tickCount % EndOverhaulConfig.pinstoneFirstCheckTicks() == 0 && level() instanceof ServerLevel psl) {
            BlockPos pin = io.github.rowena151.endoverhaul.pinstone.Pinstone.nearest(psl, getX(), getY() + getBbHeight() * 0.5, getZ());
            fieldPin = pin;
            if (pin != null && leavingField) leavePinField(pin); // only while leaving is what it does: never a mourner's or a fighter's feet
        }
        if (pilgrim() && level() instanceof ServerLevel psl && pilgrimTick(psl)) return;
        // At rest it now and then slips briefly out of phase.
        if (fieldPin == null && !mourning() && getNavigation().isDone() && random.nextInt(240) == 0) playAction("flicker");
        if (mourning > 0 && --mourning == 0) {
            mournAt = null;
            entityData.set(MOURNING, false);
        }
        mournAfterTheFight();
        if (attending > 0) attending--;
        if (soon != null && --soonIn <= 0) {
            playAction(soon);
            soon = null;
        }
        if (listening > 0) {
            listening--;
            if (listenAt != null && getTarget() == null && !mourning()) {
                getNavigation().stop();
                getLookControl().setLookAt(listenAt);
            }
        }
        // Stretch-phase: the reach (slow) then the body following (fast), as one cycle while walking. Game time keeps
        // the client's drawing in step with it.
        boolean reaching = reachPhase(level().getGameTime() + getId());
        if (getNavigation().isInProgress())
            getNavigation().setSpeedModifier((reaching ? EndOverhaulConfig.firstReachSpeed() : EndOverhaulConfig.firstFollowSpeed())
                    * (pilgrim() ? EndOverhaulConfig.visitWalkSpeed() : 1.0));
        if (tickCount % EndOverhaulConfig.firstDomainCheckTicks() == 0 && level() instanceof ServerLevel sl && domainCheck(sl) != null) return;
        // Prey that got away (a moth took off, a Shardmole dug in, it fled too far) is let go.
        if (getTarget() instanceof io.github.rowena151.endoverhaul.prey.Shardmole m) hunted = m;
        if (quarry(getTarget()) && !huntsNow(getTarget())) setTarget(null);
        if (hunted != null && getTarget() != hunted) {
            // One that dug itself in under its hands is looked for a while.
            if (getTarget() == null && hunted.isAlive() && hunted.burrowed() && hunted.distanceToSqr(this) <= 16 * 16) {
                lostPrey = hunted.blockPosition();
                lostAt = level().getGameTime();
            }
            hunted = null;
        }
        if (getTarget() instanceof io.github.rowena151.endoverhaul.aberrant.Aberrant a && level() instanceof ServerLevel sl) {
            if (Domains.isActive(sl, a.getX(), a.getZ())) setTarget(null); // it fled into a domain: let it go
            else if (!a.getUUID().equals(mourned)) {
                // On first seeing an Aberrant: silence, then the hunt, with every First nearby.
                mourned = a.getUUID();
                if (EndOverhaulConfig.firstAberrantMournTicks() > 0) mourn(EndOverhaulConfig.firstAberrantMournTicks(), a.position().add(0, 2, 0));
                for (TheFirst kin : sl.getEntitiesOfClass(TheFirst.class, getBoundingBox().inflate(16), k -> k != this && k.isAlive() && (k.getTarget() == null || quarry(k.getTarget()))))
                    kin.setTarget(a);
            }
        }
        if (!pilgrim() && onGround() && getDeltaMovement().horizontalDistanceSqr() > 1.0E-4 && random.nextDouble() < EndOverhaulConfig.firstTrailChance()) trail();
    }

    /** The only thing in the End that grows sculk: a vein or a patch of End Sculk where it has just stepped. */
    public void trail() {
        if (!(level() instanceof ServerLevel sl) || !net.neoforged.neoforge.event.EventHooks.canEntityGrief(sl, this)) return;
        BlockPos feet = blockPosition(), below = feet.below();
        if (well() != null && io.github.rowena151.endoverhaul.first.Cairns.get(sl).keepsBare(well(), feet)) return;
        BlockState ground = sl.getBlockState(below);
        // Only End ground (End Stone or the Grove's soils) with nothing over it turns to sculk (a heightmap: the End has no sky light). A roofed floor,
        // a base even of End Stone, gets veins at most.
        if (random.nextDouble() < EndOverhaulConfig.firstSculkGroundShare() && ground.is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND)
                && io.github.rowena151.endoverhaul.skylayer.SkyGround.height(sl, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, feet.getX(), feet.getZ()) <= feet.getY()) {
            sl.setBlockAndUpdate(below, Blocks.SCULK.defaultBlockState());
        } else if (sl.getBlockState(feet).isAir() && ground.isFaceSturdy(sl, below, Direction.UP)) {
            sl.setBlockAndUpdate(feet, Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true));
        }
    }

    /**
     * Never inside an active domain: a First phases out of it. One held there (with nowhere to phase to) for
     * {@code first.caughtChecks} checks in a row is closed over and becomes an Aberrant, which is returned.
     */
    @Nullable
    public io.github.rowena151.endoverhaul.aberrant.Aberrant domainCheck(ServerLevel sl) {
        if (!Domains.isActive(sl, getX(), getZ())) {
            caught = 0;
            return null;
        }
        if (!isLeashed() && leaveDomain(sl)) {
            caught = 0;
            return null;
        }
        // the check before it turns, it shudders: the domain closing over it
        if (++caught == EndOverhaulConfig.firstCaughtChecks() - 1) playAction("convert");
        return caught >= EndOverhaulConfig.firstCaughtChecks() ? io.github.rowena151.endoverhaul.aberrant.Aberrant.convert(sl, this) : null;
    }

    private boolean leaveDomain(ServerLevel sl) {
        // Near first, then further: only a First with truly nowhere to go is caught.
        for (int reach : new int[] {64, 192})
            for (int i = 0; i < 16; i++) {
                double x = getX() + (random.nextDouble() - 0.5) * reach, z = getZ() + (random.nextDouble() - 0.5) * reach;
                if (!Domains.isActive(sl, x, z) && phaseTo(x, getY() + random.nextInt(16) - 8, z)) return true;
            }
        return false;
    }

    /** The Pinstone whose field it stood in at its last check, or null. */
    @Nullable
    private BlockPos fieldPin;
    /** Whether {@link LeaveFieldGoal} has its feet now. */
    private boolean leavingField;

    public boolean inPinField() {
        return fieldPin != null;
    }

    /** Whether it is walking out of a Pinstone field now, not mourning, watching or fighting in it. */
    public boolean leavingPinField() {
        return leavingField;
    }

    /** Holds its feet while it leaves a Pinstone field, so a stroll or a chore started on the way can't turn it back in. */
    private final class LeaveFieldGoal extends net.minecraft.world.entity.ai.goal.Goal {
        LeaveFieldGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return fieldPin != null;
        }

        @Override
        public void start() {
            leavingField = true;
            leavePinField(fieldPin); // each check after this sets the way out anew
        }

        @Override
        public void stop() {
            leavingField = false;
        }
    }

    /** Walks straight away from the Pinstone block at {@code pin} to just past its field. */
    private void leavePinField(BlockPos pin) {
        Vec3 away = position().subtract(Vec3.atCenterOf(pin)).multiply(1, 0, 1);
        if (away.lengthSqr() < 1.0E-4) away = new Vec3(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5);
        Vec3 to = Vec3.atCenterOf(pin).add(away.normalize().scale(EndOverhaulConfig.pinstoneRadius() + 2.5));
        getNavigation().moveTo(to.x, getY(), to.z, EndOverhaulConfig.firstFollowSpeed());
    }

    /** A hop out of phase to (x, y, z) if there is ground; true if it went. Never into or out of a Pinstone field. */
    public boolean phaseTo(double x, double y, double z) {
        double fx = getX(), fy = getY(), fz = getZ();
        if (io.github.rowena151.endoverhaul.enhance.WornEffects.held(this) || io.github.rowena151.endoverhaul.pinstone.Pinstone.pinned(level(), x, y + 1, z)) return false;
        if (!randomTeleport(x, y, z, true)) return false;
        playAction("phase_in");
        level().playSound(null, fx, fy, fz, io.github.rowena151.endoverhaul.registry.ModSounds.THE_FIRST_ARRIVE.get(), getSoundSource(), 0.6F, 1.0F);
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.THE_FIRST_ARRIVE.get(), 0.6F, 1.0F);
        return true;
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        return super.doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // A visitor hurt by anything simply goes: it blinks away, leaving nothing.
        if (pilgrim() && !level().isClientSide && !isInvulnerableTo(source) && isAlive()
                && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && level() instanceof ServerLevel sl) {
            blinkAway(sl);
            return true;
        }
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !io.github.rowena151.endoverhaul.combat.WindUp.of(this)) playAction("hurt");
        if (hit && level() instanceof ServerLevel && heart() != null && source.getEntity() instanceof Player p && !(p instanceof net.neoforged.neoforge.common.util.FakePlayer))
            heart().wronged(p, level().getGameTime(), isAlive() ? io.github.rowena151.endoverhaul.config.FirstDaysConfig.hurtRegard()
                    : io.github.rowena151.endoverhaul.config.FirstDaysConfig.killRegard());
        if (hit && isAlive() && source.getEntity() instanceof io.github.rowena151.endoverhaul.aberrant.Aberrant ab && (getTarget() == null || quarry(getTarget()))) setTarget(ab);
        // A player does not register as a threat; it simply is no longer where it was. Its well answers for it.
        if (hit && isAlive() && level() instanceof ServerLevel sl && source.getEntity() instanceof net.minecraft.server.level.ServerPlayer attacker
                && !(attacker instanceof net.neoforged.neoforge.common.util.FakePlayer) && attacker.gameMode.getGameModeForPlayer().isSurvival() && heart() != null) {
            heart().shriek(sl, attacker);
            return hit;
        }
        // Nor does it brawl with a creature that struck it by mistake: only an Aberrant is worth a blow.
        if (hit && isAlive() && !level().isClientSide && (source.getEntity() instanceof Player
                || source.getEntity() instanceof net.minecraft.world.entity.Mob m && m != getTarget() && !(m instanceof io.github.rowena151.endoverhaul.aberrant.Aberrant) && io.github.rowena151.endoverhaul.config.FrayConfig.enabled() && io.github.rowena151.endoverhaul.fray.Frays.known(m))) {
            getNavigation().stop();
            int r = EndOverhaulConfig.firstPhaseRange();
            for (int i = 0; i < 16; i++)
                if (phaseTo(getX() + (random.nextDouble() - 0.5) * 2 * r, getY() + random.nextInt(r) - r / 2, getZ() + (random.nextDouble() - 0.5) * 2 * r)) break;
        }
        return hit;
    }

    @Nullable
    public io.github.rowena151.endoverhaul.block.WellHeartBlockEntity heart() {
        return well != null && level().isLoaded(well) && level().getBlockEntity(well) instanceof io.github.rowena151.endoverhaul.block.WellHeartBlockEntity be ? be : null;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel sl)) return;
        if (heart() != null) heart().lost(getUUID()); // the village becomes less
        // Its kin who see it stop, bow to where it fell, and mourn (after the fight, if they are in one).
        int ticks = io.github.rowena151.endoverhaul.config.FirstDaysConfig.kinMournTicks();
        if (ticks > 0 && well != null && !pilgrim())
            for (TheFirst k : sl.getEntitiesOfClass(TheFirst.class, getBoundingBox().inflate(16), k -> k != this && k.isAlive() && well.equals(k.well()) && k.hasLineOfSight(this)))
                k.mournKin(k.role() == io.github.rowena151.endoverhaul.first.FirstRole.MOURNER ? ticks * 2 : ticks, position().add(0, 0.5, 0));
    }

    /** A well drained again and again: they drift toward the one who drains it, more insistently. */
    public void drift(Player p) {
        if (mourning() || distanceToSqr(p) < 9) return;
        getNavigation().moveTo(p, 1.0);
        getLookControl().setLookAt(p);
    }

    public int carried() {
        return carried;
    }

    /** What a Gatherer holds now: orbs' worth of XP, shown as a brighter shimmer at its hands. */
    public void carry(int xp) {
        carried = Math.max(0, xp);
        entityData.set(CARRYING, carried > 0);
    }

    /** A Gatherer that dies, is sent away or turns Aberrant lets its orbs go where it stood. */
    @Override
    public void remove(RemovalReason reason) {
        if (carried > 0 && reason.shouldDestroy() && level() instanceof ServerLevel sl) {
            net.minecraft.world.entity.ExperienceOrb.award(sl, position(), carried);
            carried = 0;
        }
        super.remove(reason);
    }

    /** A Wayfinder's walk: who it leads and to where (null when it leads no one), and for how long so far. */
    @Nullable
    private java.util.UUID escortPlayer;
    @Nullable
    private BlockPos escortTarget;
    private int escortTicks;
    /** Where it belonged before the walk (its well, or a colonist's settling place), and how far it roamed from it. */
    @Nullable
    private BlockPos escortHome;
    private int escortRadius;

    /** Leads {@code p} to {@code gate}: the well lets it go for the walk. */
    public void escort(Player p, BlockPos gate) {
        escortPlayer = p.getUUID();
        escortTarget = gate;
        escortTicks = 0;
        escortHome = hasRestriction() ? getRestrictCenter() : null;
        escortRadius = (int) getRestrictRadius();
        clearRestriction();
    }

    /** Home: its well, or where it had settled before a walk. */
    @Nullable
    public BlockPos home() {
        return well != null ? well : escortHome != null ? escortHome : hasRestriction() ? getRestrictCenter() : null;
    }

    public boolean escorting() {
        return escortTarget != null;
    }

    @Nullable
    public BlockPos escortTarget() {
        return escortTarget;
    }

    @Nullable
    public Player escortPlayer() {
        return escortPlayer == null ? null : level().getPlayerByUUID(escortPlayer);
    }

    public int tickEscort() {
        return ++escortTicks;
    }

    /** The walk is over: it belongs to its well again. */
    public void endEscort() {
        escortPlayer = null;
        escortTarget = null;
        escortTicks = 0;
        if (well != null) setWell(well);
        else if (escortHome != null) restrictTo(escortHome, escortRadius > 0 ? escortRadius : EndOverhaulConfig.firstWellRadius());
        escortHome = null;
    }

    /** Game time before which it takes no First Trinket (it gave a gift for one lately). */
    private long trinketReadyAt;

    public long trinketReadyAt() {
        return trinketReadyAt;
    }

    public void setTrinketReadyAt(long at) {
        trinketReadyAt = at;
    }

    /** Any of the First takes a First Trinket for a gift; a Mender takes a Broken Rift Gate and a bottle of First Liquid and gives back the gate mended. */
    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        {
            var r = io.github.rowena151.endoverhaul.first.WellAskOffer.offer(this, player, hand); // the Wellkeeper's daily ask (w6 B)
            if (r != net.minecraft.world.InteractionResult.PASS) return r;
        }
        {
            var r = io.github.rowena151.endoverhaul.first.TrinketOffer.offer(this, player, hand);
            if (r != net.minecraft.world.InteractionResult.PASS) return r;
        }
        if (role() == io.github.rowena151.endoverhaul.first.FirstRole.MENDER) {
            var r = io.github.rowena151.endoverhaul.first.Mender.mend(this, player, hand);
            if (r != net.minecraft.world.InteractionResult.PASS) return r;
        }
        if (role() == io.github.rowena151.endoverhaul.first.FirstRole.WAYFINDER) {
            var r = io.github.rowena151.endoverhaul.first.Wayfinder.offer(this, player, hand);
            if (r != net.minecraft.world.InteractionResult.PASS) return r;
        }
        return super.mobInteract(player, hand);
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
        // A visitor is not kept: left far behind, it is gone.
        double far = EndOverhaulConfig.visitDespawnDistance();
        return pilgrim() && distance > far * far;
    }

    /** A visitor's steps wake no sculk sensor or Warden. */
    @Override
    public boolean dampensVibrations() {
        return pilgrim() || super.dampensVibrations();
    }

    // ---- a visitor to the Overworld (docs/07, 2026-12-18) ----

    public boolean pilgrim() {
        return entityData.get(PILGRIM);
    }

    /** Ticks left of its fade; 0 when not fading. */
    public int fading() {
        return entityData.get(FADING);
    }

    @Nullable
    public BlockPos pilgrimTo() {
        return pilgrimTo;
    }

    public long pilgrimUntil() {
        return pilgrimUntil;
    }

    /** Makes this one a visitor: plain (no role, no well), walking to {@code to}, fading after game time {@code until}. */
    public void makePilgrim(@Nullable BlockPos to, long until) {
        entityData.set(PILGRIM, true);
        setRole(io.github.rowena151.endoverhaul.first.FirstRole.NONE);
        setWell(null);
        pilgrimTo = to;
        pilgrimUntil = until;
    }

    /** Begins the slow fade (no-op if already fading). */
    public void startFade() {
        if (fading() > 0 || !isAlive()) return;
        entityData.set(FADING, Math.max(1, EndOverhaulConfig.visitFadeTicks()));
        getNavigation().stop();
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.THE_FIRST_FADE.get(), 0.8F, 1.0F);
    }

    /** A visitor's own tick; true when it is fading (nothing else runs). */
    private boolean pilgrimTick(ServerLevel sl) {
        int f = fading();
        if (f > 0) {
            getNavigation().stop();
            if (f == 1) fadeAway(sl);
            else entityData.set(FADING, f - 1);
            return true;
        }
        // Its time is up, or the sun has come up on it where it stands.
        if (sl.getGameTime() >= pilgrimUntil
                || tickCount % 20 == 0 && !io.github.rowena151.endoverhaul.first.Pilgrims.night(sl.getDayTime()) && sl.canSeeSky(blockPosition())) {
            startFade();
            return true;
        }
        return false;
    }

    /** Faded: one Echo Shard where it stood and a little sculk on the ground round it. */
    public void fadeAway(ServerLevel sl) {
        if (isRemoved()) return;
        net.minecraft.world.entity.item.ItemEntity shard = new net.minecraft.world.entity.item.ItemEntity(sl, getX(), getY() + 0.5, getZ(),
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ECHO_SHARD));
        shard.setDefaultPickUpDelay();
        sl.addFreshEntity(shard);
        if (net.neoforged.neoforge.event.EventHooks.canEntityGrief(sl, this)) sculkPatch(sl, blockPosition());
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SCULK_SOUL, getX(), getY() + 1.5, getZ(), 20, 0.3, 0.9, 0.3, 0.02);
        sl.playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.THE_FIRST_GONE.get(), getSoundSource(), 0.8F, 1.0F);
        discard();
    }

    /** Sculk on the ground round {@code at}: the block it stood on, and a share of the rest within the radius. */
    private void sculkPatch(ServerLevel sl, BlockPos at) {
        int r = EndOverhaulConfig.visitPatchRadius();
        double share = EndOverhaulConfig.visitPatchShare();
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r + r) continue;
                if ((dx != 0 || dz != 0) && random.nextDouble() >= share) continue;
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos g = at.offset(dx, dy - 1, dz), above = g.above();
                    var state = sl.getBlockState(g);
                    if (!state.is(net.minecraft.tags.BlockTags.SCULK_REPLACEABLE) || sl.getBlockEntity(g) != null) continue;
                    var up = sl.getBlockState(above);
                    if (!up.isAir() && !up.canBeReplaced()) continue;
                    if (!up.isAir()) sl.removeBlock(above, false); // grass and flowers over it go
                    sl.setBlockAndUpdate(g, Blocks.SCULK.defaultBlockState());
                    break;
                }
            }
    }

    /** Hurt: it is no longer here. No shard, no sculk. */
    public void blinkAway(ServerLevel sl) {
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), getX(), getY() + 1.6, getZ(), 30, 0.3, 1.0, 0.3, 0.05);
        sl.playSound(null, getX(), getY(), getZ(), io.github.rowena151.endoverhaul.registry.ModSounds.THE_FIRST_ARRIVE.get(), getSoundSource(), 0.8F, 1.3F);
        io.github.rowena151.endoverhaul.anim.Parting.leave(this, "phase_out", 14);
        discard();
    }

    @Override
    public float getVoicePitch() {
        return 1.0F + (random.nextFloat() - 0.5F) * 0.12F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.THE_FIRST_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.THE_FIRST_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.THE_FIRST_DEATH.get();
    }

    /** Speak once (the well answering). */
    public void speak() {
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.THE_FIRST_AMBIENT.get(), 1.0F, getVoicePitch());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (well != null) tag.putLong("Well", well.asLong());
        tag.putInt("Mourning", mourning);
        tag.putString("Role", role().id());
        if (carried > 0) tag.putInt("Carried", carried);
        if (trinketReadyAt > 0) tag.putLong("TrinketReadyAt", trinketReadyAt);
        if (pilgrim()) {
            tag.putBoolean("Pilgrim", true);
            tag.putLong("PilgrimUntil", pilgrimUntil);
            if (pilgrimTo != null) tag.putLong("PilgrimTo", pilgrimTo.asLong());
            if (fading() > 0) tag.putInt("Fading", fading());
        }
        if (mourned != null) tag.putUUID("Mourned", mourned);
        // A colonist keeps no well but settles where it came in.
        if (well == null && hasRestriction()) tag.putLong("Home", getRestrictCenter().asLong());
        if (escortTarget != null) {
            tag.putLong("EscortTarget", escortTarget.asLong());
            if (escortPlayer != null) tag.putUUID("EscortPlayer", escortPlayer);
            tag.putInt("EscortTicks", escortTicks);
            if (escortHome != null) tag.putLong("EscortHome", escortHome.asLong());
            tag.putInt("EscortRadius", escortRadius);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Role")) setRole(io.github.rowena151.endoverhaul.first.FirstRole.byName(tag.getString("Role")));
        carry(tag.getInt("Carried"));
        trinketReadyAt = tag.getLong("TrinketReadyAt");
        if (tag.getBoolean("Pilgrim")) {
            // Summoned as one with no end given: it stays its usual while from now.
            long until = tag.contains("PilgrimUntil") ? tag.getLong("PilgrimUntil") : level().getGameTime() + EndOverhaulConfig.visitStayTicks();
            makePilgrim(tag.contains("PilgrimTo") ? BlockPos.of(tag.getLong("PilgrimTo")) : null, until);
            entityData.set(FADING, Math.max(0, tag.getInt("Fading")));
        }
        if (tag.contains("Well")) setWell(BlockPos.of(tag.getLong("Well")));
        mourning = tag.getInt("Mourning");
        entityData.set(MOURNING, mourning > 0);
        if (tag.hasUUID("Mourned")) mourned = tag.getUUID("Mourned");
        if (well == null && tag.contains("Home")) restrictTo(BlockPos.of(tag.getLong("Home")), EndOverhaulConfig.firstWellRadius());
        if (tag.contains("EscortTarget")) {
            // Mid-walk: it carries on (or, its player gone, ends the walk and phases home).
            escortTarget = BlockPos.of(tag.getLong("EscortTarget"));
            escortPlayer = tag.hasUUID("EscortPlayer") ? tag.getUUID("EscortPlayer") : null;
            escortTicks = tag.getInt("EscortTicks");
            escortHome = tag.contains("EscortHome") ? BlockPos.of(tag.getLong("EscortHome")) : null;
            escortRadius = tag.getInt("EscortRadius");
            clearRestriction();
        }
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

    /** Stands still and watches whoever it was called to see (a shrieker's answer). */
    private final class WatchGoal extends Goal {
        WatchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return watching > 0 && mourning <= 0;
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
            if (--watching <= 0) watched = null;
            else if (watched != null && watched.isAlive()) getLookControl().setLookAt(watched);
        }
    }

    /**
     * A visitor's walk: slowly to the nearest sculk, else to the place it came to; now and then it stops and looks up at
     * the sky a long while (it is homesick). A player close by draws its look instead (and can offer it a trinket).
     */
    private final class PilgrimGoal extends Goal {
        private int gaze;
        @Nullable
        private BlockPos goal;
        private int repath;

        PilgrimGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return pilgrim() && fading() == 0 && level().getNearestPlayer(TheFirst.this, 5.0) == null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void stop() {
            gaze = 0;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (gaze > 0) {
                gaze--;
                getNavigation().stop();
                double yaw = Math.toRadians(yBodyRot + 90);
                getLookControl().setLookAt(getX() + Math.cos(yaw) * 2, getEyeY() + 12, getZ() + Math.sin(yaw) * 2, 10F, 10F);
                return;
            }
            if (random.nextInt(Math.max(1, EndOverhaulConfig.visitGazeEvery())) == 0) {
                gaze = EndOverhaulConfig.visitGazeTicks();
                return;
            }
            if (--repath > 0) return;
            repath = 100;
            if (level() instanceof ServerLevel sl) {
                BlockPos sculk = nearestSculk(sl);
                goal = sculk != null ? sculk : pilgrimTo;
            }
            if (goal == null) return;
            int arrive = EndOverhaulConfig.visitArriveDistance();
            double dx = goal.getX() + 0.5 - getX(), dz = goal.getZ() + 0.5 - getZ();
            if (dx * dx + dz * dz <= arrive * arrive) {
                getNavigation().stop();
                return;
            }
            // Far off, a step of up to 16 blocks toward it on the surface.
            double d = Math.sqrt(dx * dx + dz * dz), step = Math.min(d, 16);
            int x = Mth.floor(getX() + dx / d * step), z = Mth.floor(getZ() + dz / d * step);
            if (!level().hasChunkAt(new BlockPos(x, 0, z))) return;
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level(), net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            getNavigation().moveTo(x + 0.5, y, z + 0.5, 1.0);
        }

        /** The nearest sculk on the ground about it (a small box, read a few times a minute); null if none. */
        @Nullable
        private BlockPos nearestSculk(ServerLevel sl) {
            int r = EndOverhaulConfig.visitSculkRange();
            if (r <= 0) return null;
            BlockPos me = blockPosition(), best = null;
            double bestSq = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(me.offset(-r, -3, -r), me.offset(r, 2, r))) {
                if (!sl.isLoaded(p)) continue;
                var st = sl.getBlockState(p);
                if (!st.is(Blocks.SCULK) && !st.is(Blocks.SCULK_VEIN) && !st.is(Blocks.SCULK_CATALYST)) continue;
                double sq = p.distSqr(me);
                if (sq < bestSq) {
                    bestSq = sq;
                    best = p.immutable();
                }
            }
            return best;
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
            Vec3 tear = level() instanceof ServerLevel sl && random.nextDouble() < EndOverhaulConfig.firstTearPull() ? towardTear(sl) : null;
            if (tear != null) return tear;
            Vec3 p = super.getPosition();
            if (p != null && level() instanceof ServerLevel sl && Domains.isActive(sl, p.x, p.z)) return null;
            return p;
        }
    }

    /**
     * The First are drawn to Dimensional Tears (bestiary placed features): a spot beside the nearest loaded one in
     * {@code first.tearRange}, on either side of its face and within this one's bounds; null if none.
     */
    @Nullable
    public Vec3 towardTear(ServerLevel sl) {
        var found = io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem.nearest(sl, blockPosition(), EndOverhaulConfig.firstTearRange(),
                h -> h.is(io.github.rowena151.endoverhaul.registry.ModTear.TEAR_POI));
        if (found.isEmpty()) return null;
        var tearBlock = io.github.rowena151.endoverhaul.registry.ModTear.DIMENSIONAL_TEAR.get();
        BlockPos t = found.get();
        var state = sl.getBlockState(t);
        if (!state.is(tearBlock)) return null;
        // From the tear's base, whichever of its blocks was nearest.
        for (int i = 0; i < 16 && sl.getBlockState(t.below()).is(tearBlock); i++) t = t.below();
        Direction across = state.getValue(io.github.rowena151.endoverhaul.tear.DimensionalTearBlock.AXIS) == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        if (random.nextBoolean()) across = across.getOpposite();
        BlockPos stand = t.relative(across, 2);
        // Somewhere to stand: open for its height, on solid ground (not in the island, not over the void).
        if (!sl.getBlockState(stand.below()).isFaceSturdy(sl, stand.below(), Direction.UP)
                || !sl.noCollision(this, getType().getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(stand)))) return null;
        if (!isWithinRestriction(stand) || Domains.isActive(sl, stand.getX(), stand.getZ())) return null;
        return Vec3.atBottomCenterOf(stand);
    }

    /** True through the slow reach of a stride, false as the body follows. */
    public static boolean reachPhase(long time) {
        return time % (EndOverhaulConfig.firstReachTicks() + EndOverhaulConfig.firstFollowTicks()) < EndOverhaulConfig.firstReachTicks();
    }

    /** Ticks it lies dying: long enough for its death animation (3 s), not vanilla's one second. */
    private static final int DEATH_TICKS = 60;

    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {} // its steps sound as its feet come down: sound/MotionSounds
}
