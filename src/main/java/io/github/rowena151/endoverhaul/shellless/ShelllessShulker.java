package io.github.rowena151.endoverhaul.shellless;

import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.LeapGoal;
import io.github.rowena151.endoverhaul.combat.Swing;
import io.github.rowena151.endoverhaul.combat.SwingGoal;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MobCombatConfig;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.lith.LithLanes;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A Shellless Shulker (bestiary sphere 3): what a shulker becomes when the space around it stops having a reliable inside
 * and outside. Only the soft body is left, so it walks and leaps instead of waiting, bites instead of firing, and has no
 * levitation bullet. Never spawned naturally; a shulker sheds into one.
 *
 * <p>A Lith's pits make a shell of sorts: one that comes within {@code shellless.lithRange} of a Lith with a free pit
 * makes for it, and on touching it lodges in the pit and rides there (held to the pit each tick, not a passenger, so
 * the Lith's two seats stay for players). Only a docked Lith is sought, and it hops only where it lands on the Lith or
 * on ground. Lodged, it takes {@code lodgedDamageTaken} of any damage (none from being in a wall) and bites whatever it
 * hunts within reach of the pit; it holds on while a brought-down Lith limps to shore, leaves when the Lith crumbles or
 * dies (put ashore with the riders) or when hurt {@code lodgedLeaveDamage} in all, hopping out, over the void or not,
 * and then waits {@code relodgeCooldown} before making for a Lith again.
 */
public class ShelllessShulker extends Monster implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    public static final double HEALTH = 12.0;
    /** Sunk this far into the Lith's back. */
    private static final double SINK = 0.25;
    /** Ticks it keeps its pit while its Lith isn't there (taken away with the chunk, put back by LithManager). */
    private static final int LITH_GRACE = 100;

    private int lodgedLane = -1, pit = -1, lithMissing;
    /** Ticks before it makes for a Lith again: set on leaving a pit (relodgeCooldown) and on giving up a seek. */
    private int relodgeCooldown;
    private float pitHurt;
    /** Ticks until it plays "emerge" (a few after it is shed, so the players who can see it are tracking it), or -1. */
    private int emergeIn = -1;

    /** Lodged in a Lith's pit (synced: the client shows it clinging). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> DATA_LODGED =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ShelllessShulker.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    private static final String MODEL_NAME = "shellless_shulker";
    /** Still on the ground: its idle, rearing up to look about, curled tight, a shiver (T13a). */
    private static final io.github.rowena151.endoverhaul.anim.Anims.Idles IDLES =
            io.github.rowena151.endoverhaul.anim.Anims.idles(MODEL_NAME, "idle", "idle_look", "idle_curl", "idle_shiver", "idle_yawn", "idle_itch", "idle_sag");
    /** The gaits' own speeds at controller speed 1 (scripts/models/shellless_shulker_anims.py prints them). */
    private static final double WALK_BPS = 1.53, RUN_BPS = 2.98;
    /** Client side: whether it is running (a bound, when it chases) rather than trotting, with hysteresis. */
    private boolean running;

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_LODGED, false);
    }

    public ShelllessShulker(EntityType<? extends ShelllessShulker> type, Level level) {
        super(type, level);
        this.xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH)
                .add(Attributes.MOVEMENT_SPEED, EndOverhaulConfig.shelllessSpeed())
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LodgedBiteGoal());
        goalSelector.addGoal(1, new SeekLithGoal());
        io.github.rowena151.endoverhaul.entity.KeeperCrew.goals(this, goalSelector);
        goalSelector.addGoal(2, new SquashLeapGoal());
        goalSelector.addGoal(3, new SwingGoal(this, 1.25, Swing.of(MobCombatConfig.SHELLLESS_BITE, "bite_windup", "bite", "splat", 3,
                sound("windup"), sound("bite"))) {
            @Override
            protected boolean maySwing() {
                return splatted <= 0 && !donning();
            }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return super.canUse() && !sizesUp((Player) target);
            }
        });
    }

    /** Its own voice for an attack ({@code windup}, {@code bite}, {@code leap}, {@code splat}). */
    private static java.util.function.Supplier<SoundEvent> sound(String what) {
        return switch (what) {
            case "windup" -> io.github.rowena151.endoverhaul.registry.ModSounds.SHELLLESS_SHULKER_WINDUP;
            case "bite" -> io.github.rowena151.endoverhaul.registry.ModSounds.SHELLLESS_SHULKER_BITE;
            case "leap" -> io.github.rowena151.endoverhaul.registry.ModSounds.SHELLLESS_SHULKER_LEAP;
            default -> io.github.rowena151.endoverhaul.registry.ModSounds.SHELLLESS_SHULKER_SPLAT;
        };
    }

    /** Ticks it still lies flat after a leap that missed, and until it may leap again. */
    private int splatted, leapCooldown = 20;

    public boolean isSplatted() {
        return splatted > 0;
    }

    /** Test hook: ticks before it may leap again. */
    public void setLeapCooldown(int ticks) {
        leapCooldown = ticks;
    }

    private void play(String clip) {
        if (!level().isClientSide && isAlive() && (!donning() || clip.equals("don_shell"))) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, clip);
    }

    /** Flat and gathering itself after a missed leap, it goes nowhere. */
    @Override
    public void travel(Vec3 input) {
        super.travel(!level().isClientSide && (splatted > 0 || donning > 0) ? Vec3.ZERO : input);
    }

    /** It squashes down, springs at where you stood ({@code mobCombat.shelllessLeap}), and bounces back off you or splats on the ground. */
    private final class SquashLeapGoal extends LeapGoal {
        SquashLeapGoal() {
            super(ShelllessShulker.this);
        }

        @Override
        protected boolean canLeap(@Nullable LivingEntity t) {
            if (donning() || lodged() || leapCooldown > 0 || splatted > 0 || !onGround() || !biteable(t)) return false;
            double d = distanceTo(t);
            return d >= MobCombatConfig.leapMin() && d <= MobCombatConfig.leapMax() && Math.abs(t.getY() - getY()) <= 2.5 && hasLineOfSight(t);
        }

        @Override
        protected boolean lost(LivingEntity t) {
            return donning() || !biteable(t) || t.level() != level() || distanceTo(t) > MobCombatConfig.leapMax() * 1.5;
        }

        @Override
        protected int windup() {
            return MobCombatConfig.leapWindup();
        }

        @Override
        protected int lock() {
            return MobCombatConfig.leapLock();
        }

        @Override
        protected double lift() {
            return MobCombatConfig.leapLift();
        }

        @Override
        protected void crouch() {
            leapCooldown = MobCombatConfig.leapCooldown();
            play("leap_windup");
            playSound(sound("windup").get(), 1.0F, 0.85F);
        }

        @Override
        protected void uncrouch() {
            stopTriggeredAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, null);
        }

        @Override
        protected void pushOff() {
            leapAnim();
        }

        @Override
        protected void sprung() {
            playSound(sound("leap").get(), 1.0F, 1.0F);
        }

        @Override
        protected void landed(LivingEntity t) {
            doHurtTarget(t);
            play("bite");
            playSound(sound("bite").get(), 1.0F, 1.0F);
            // it bounces off, as jelly does
            Vec3 off = position().subtract(t.position()).multiply(1, 0, 1);
            off = off.lengthSqr() < 1.0E-4 ? Vec3.ZERO : off.normalize().scale(MobCombatConfig.leapBounce());
            setDeltaMovement(off.x, 0.8 * MobCombatConfig.leapBounce(), off.z);
            hasImpulse = true;
        }

        @Override
        protected void missed() {
            splatted = MobCombatConfig.leapMissTicks();
            getNavigation().stop();
            if (splatted > 0) play("splat");
            playSound(sound("splat").get(), 1.0F, 1.0F);
        }

        @Override
        protected void gaveUp() {
            play("hurt");
        }
    }

    /** A body this low bites up and down too: after a leap it often lands on, or under, what it hunts. */
    @Override
    protected net.minecraft.world.phys.AABB getAttackBoundingBox() {
        double reach = lodged() ? EndOverhaulConfig.shelllessLodgedReach() : 0.0;
        return super.getAttackBoundingBox().inflate(reach, 0.6, reach);
    }

    // ---- lodged in a Lith's pit ----

    public boolean lodged() {
        return pit >= 0;
    }

    /** The lane of the Lith it is lodged in, or -1. */
    public int lodgedLane() {
        return lodgedLane;
    }

    public int pit() {
        return pit;
    }

    /** The Lith it is lodged in, if that Lith is here now. */
    @Nullable
    public Lith lodgedIn() {
        if (!lodged() || !(level() instanceof ServerLevel sl)) return null;
        LithLanes.Lane lane = LithLanes.get(sl).lane(lodgedLane);
        if (lane == null || lane.entity == null) return null;
        return sl.getEntity(lane.entity) instanceof Lith l && !l.isRemoved() ? l : null;
    }

    /** A free pit on {@code lith} (one Shellless each, up to {@code lithPits}), or -1. */
    public static int freePit(Lith lith, @Nullable ShelllessShulker except) {
        int n = Lith.pitCount();
        if (n == 0 || !lith.isAlive() || lith.limping()) return -1;
        var lodgers = lith.level().getEntitiesOfClass(ShelllessShulker.class, lith.getBoundingBox().inflate(3.0),
                s -> s != except && s.lodged() && s.lodgedLane == lith.laneId());
        for (int i = 0; i < n; i++) {
            int fi = i;
            if (lodgers.stream().noneMatch(s -> s.pit == fi)) return i;
        }
        return -1;
    }

    /** Crawls into pit {@code i} of {@code lith}. */
    public void lodge(Lith lith, int i) {
        lodgedLane = lith.laneId();
        pit = i;
        pitHurt = 0;
        lithMissing = 0;
        getNavigation().stop();
        setNoGravity(true);
        holdTo(lith);
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SHELLLESS_SHULKER_LODGE.get(), 1.0F, 1.0F);
    }

    /** Leaves its pit; {@code hop}: jumps out of it, away from the Lith. */
    public void leavePit(boolean hop) {
        if (!lodged()) return;
        Lith lith = lodgedIn();
        lodgedLane = -1;
        pit = -1;
        pitHurt = 0;
        relodgeCooldown = Math.max(relodgeCooldown, EndOverhaulConfig.shelllessRelodgeCooldown());
        setNoGravity(false);
        if (hop) {
            Vec3 out = lith == null ? Vec3.ZERO : position().subtract(lith.position()).multiply(1, 0, 1);
            out = out.lengthSqr() < 1.0E-4 ? new Vec3(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5) : out;
            out = out.normalize().scale(0.3);
            setDeltaMovement(out.x, 0.4, out.z);
            hasImpulse = true;
            leapAnim();
        }
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SHELLLESS_SHULKER_LEAVE.get(), 1.0F, 1.0F);
    }

    /** Lith.tick: held to its pit once the Lith has moved this tick, so it never lags a tick behind. */
    public void followLith(Lith lith) {
        if (lodged() && lodgedLane == lith.laneId() && !lith.isDeadOrDying()) holdTo(lith);
    }

    /** Puts it on the nearer shore of the lane it lodged on, or drops it where it is if that lane is gone. */
    private void leaveForShore() {
        if (!(level() instanceof ServerLevel sl)) return;
        LithLanes.Lane lane = LithLanes.get(sl).lane(lodgedLane);
        leavePit(false);
        if (lane == null) return;
        Vec3 shore = Lith.shoreNearer(lane, position(), sl.getGameTime());
        teleportTo(shore.x, shore.y, shore.z);
        resetFallDistance();
    }

    private void holdTo(Lith lith) {
        Vec3 p = lith.pitPosition(pit, SINK);
        setPos(p.x, p.y, p.z);
        setDeltaMovement(Vec3.ZERO);
        resetFallDistance();
        setOnGround(true);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) return;
        if (entityData.get(DATA_LODGED) != lodged()) entityData.set(DATA_LODGED, lodged());
        if (relodgeCooldown > 0) relodgeCooldown--;
        if (splatted > 0) splatted--;
        if (donning > 0 && isAlive()) {
            pullOn((ServerLevel) level());
            if (isRemoved()) return;
        }
        if (leapCooldown > 0) leapCooldown--;
        if (emergeIn >= 0 && emergeIn-- == 0) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "emerge");
        if (!lodged()) return;
        Lith lith = lodgedIn();
        // A limping Lith carries it on to shore (holding on beats the void); a dying one puts it ashore (setAshore),
        // and this is only the fallback for one that went without doing so.
        if (lith != null && lith.isDeadOrDying()) {
            leaveForShore();
            return;
        }
        if (lith == null) {
            // Its Lith was taken away with its chunk; LithManager puts one back on the lane while players are near.
            if (++lithMissing > LITH_GRACE) leaveForShore();
            return;
        }
        lithMissing = 0;
        holdTo(lith);
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "shellless_shulker";
    /** The length of the death animation: it plays out before the body goes. */
    private static final int DEATH_TICKS = 34;
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

    /** Until when it only makes itself big at a player, and from when it would do it again (its own ticks). */
    private int sizingUp = -1, sizeAgain;

    /** A player it sees from far enough off it first shows how big it is, for a moment (or begs for the shell they hold); then it goes for them. */
    private boolean sizesUp(Player p) {
        if (tickCount < sizingUp) return true;
        if (tickCount < sizeAgain || io.github.rowena151.endoverhaul.config.MobLifeConfig.anticRate() <= 0 || distanceToSqr(p) < 6 * 6 || !onGround() || lodged() || donning() || splatted > 0 || isPassenger()
                || hurtTime > 0 || getTags().contains(io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity.MOB_TAG)
                || !level().getEntitiesOfClass(ShelllessShulker.class, getBoundingBox().inflate(8), s -> s != this && s.tickCount < s.sizingUp).isEmpty()) return false;
        String how = p.isHolding(net.minecraft.world.item.Items.SHULKER_SHELL) ? "reach_shell" : p.isCrouching() ? "shut_tight" : "puff_up";
        if (!io.github.rowena151.endoverhaul.alive.antic.Antics.ask(this, how)) return false;
        sizingUp = tickCount + 72;
        sizeAgain = tickCount + io.github.rowena151.endoverhaul.config.MobLifeConfig.anticWarnCooldown();
        return true;
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.gaitController(this, "base", 4, state -> {
            state.setControllerSpeed(1);
            String a = io.github.rowena151.endoverhaul.anim.Anims.tourPose(this);
            if (a == null) a = basePose(state.isMoving());
            if (a == null) return state.setAndContinue(IDLES.pick(this));
            // Its feet are planted: a gait plays at the speed its feet need for how fast it goes over the ground.
            double ground = Math.hypot(getX() - xo, getZ() - zo) * 20 / Math.max(0.1, getScale());
            if ("walk".equals(a)) state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(ground, WALK_BPS, 0.35F, 1.7F));
            else if ("run".equals(a)) state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(ground, RUN_BPS, 0.6F, 1.8F));
            return state.setAndContinue(io.github.rowena151.endoverhaul.anim.Anims.loopOrHold(MODEL_NAME, a));
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.moods(this, MODEL, false, s -> s.entityData.get(DATA_LODGED)));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.fightActions(this, MODEL, "leap_windup", "leap", "splat", "bite_windup", "bite", "emerge", "hurt", "don_shell"));
    }

    /** The base clip now, or null for an idle (client side, from the base controller every frame). */
    private String basePose(boolean moving) {
        if (isDeadOrDying()) return "death";
        if (entityData.get(DATA_LODGED)) return "cling";
        double ground = Math.hypot(getX() - xo, getZ() - zo) * 20 / Math.max(0.1, getScale());
        if (!moving && ground < 0.1) {
            running = false;
            return null;
        }
        running = ground > (running ? 1.8 : 2.1);
        return running ? "run" : "walk";
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    /** A leap at prey, a hop at a Lith or out of its pit. */
    private void leapAnim() {
        play("leap");
    }

    // ---- a shell again ----

    /** Tag of a Shulker that was given its shell by hand: it never sheds it. */
    public static final String RESHELLED = "endoverhaul.reshelled";
    /** Ticks until the shell it was given is on, 0 when it has none (server). */
    private int donning;

    public boolean donning() {
        return donning > 0;
    }

    /** Given a Shulker Shell it forgets its hunger, pulls it on and is a Shulker again. */
    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (!held.is(net.minecraft.world.item.Items.SHULKER_SHELL) || !io.github.rowena151.endoverhaul.config.MobUsesConfig.takesShell()) return super.mobInteract(player, hand);
        if (donning() || lodged() || !isAlive()) return net.minecraft.world.InteractionResult.CONSUME;
        if (!level().isClientSide) {
            held.consume(1, player);
            don();
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Sets about pulling a shell on. Public for tests and films. */
    public void don() {
        donning = io.github.rowena151.endoverhaul.config.MobUsesConfig.donTicks();
        setPersistenceRequired();
        setTarget(null);
        getNavigation().stop();
        play("don_shell");
        playSound(sound("windup").get(), 1.0F, 0.7F);
    }

    private void pullOn(net.minecraft.server.level.ServerLevel sl) {
        setTarget(null);
        setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
        if (donning % 8 == 0) sl.sendParticles(new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHULKER_SHELL)), getX(), getY(0.6), getZ(), 6, 0.25, 0.2, 0.25, 0.04);
        if (--donning > 0) return;
        if (!net.neoforged.neoforge.event.EventHooks.canLivingConvert(this, net.minecraft.world.entity.EntityType.SHULKER, t -> {})) {
            spawnAtLocation(net.minecraft.world.item.Items.SHULKER_SHELL);
            stopTriggeredAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "don_shell");
            return;
        }
        var made = convertTo(net.minecraft.world.entity.EntityType.SHULKER, false);
        if (made == null) return;
        net.neoforged.neoforge.event.EventHooks.onLivingConvert(this, made);
        made.setPersistenceRequired();
        made.addTag(RESHELLED);
        sl.playSound(null, made.getX(), made.getY(), made.getZ(), io.github.rowena151.endoverhaul.registry.ModSounds.SHELL_SHED.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 0.75F);
    }

    /** A little hop against what it knocks at. */
    public void bump() {
        leapAnim();
        playSound(sound("splat").get(), 0.5F, 1.4F);
    }

    /** It got out of a Threshold Keeper (entity/KeeperCrew): it has had enough of fighting. Saved. */
    private boolean crew;

    public boolean ofCrew() {
        return crew;
    }

    @Override
    public void push(net.minecraft.world.entity.Entity e) {
        if (!(crew && e instanceof io.github.rowena151.endoverhaul.entity.ThresholdKeeper)) super.push(e);
    }

    /** The same of one saved in {@code tag}. */
    public static boolean ofCrew(net.minecraft.nbt.CompoundTag tag) {
        return tag.getBoolean("KeeperCrew");
    }

    public void joinCrew() {
        crew = true;
        setTarget(null);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(crew ? null : target);
    }

    /** Just shed: it squeezes out of the shell it left. */
    public void emerge() {
        emergeIn = 3;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        if (getHealth() < before && getHealth() > 0.0F && !WindUp.of(this) && !donning()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "hurt");
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Sunk into the Lith's back, it is always "in a wall": that never hurts it there.
        if (lodged() && source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) return false;
        boolean shelled = lodged() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (shelled) amount *= (float) EndOverhaulConfig.shelllessLodgedDamage();
        boolean hit = super.hurt(source, amount);
        if (hit && shelled && !level().isClientSide) {
            pitHurt += amount;
            if (pitHurt >= EndOverhaulConfig.shelllessLodgedLeave() && isAlive()) leavePit(true);
        }
        return hit;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (lodged()) {
            tag.putInt("LithLane", lodgedLane);
            tag.putInt("LithPit", pit);
            tag.putFloat("PitHurt", pitHurt);
        }
        if (relodgeCooldown > 0) tag.putInt("RelodgeCooldown", relodgeCooldown);
        if (donning > 0) tag.putInt("Donning", donning);
        if (crew) tag.putBoolean("KeeperCrew", true);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("LithPit")) {
            lodgedLane = tag.getInt("LithLane");
            pit = tag.getInt("LithPit");
            pitHurt = tag.getFloat("PitHurt");
        }
        relodgeCooldown = tag.getInt("RelodgeCooldown");
        donning = tag.getInt("Donning");
        crew = tag.getBoolean("KeeperCrew");
    }

    /** Whether it would bite {@code t} (players in creative or spectator are left alone, as by its other goals). */
    private static boolean biteable(@Nullable LivingEntity t) {
        if (t == null || !t.isAlive()) return false;
        return !(t instanceof Player p) || !p.isSpectator() && !p.getAbilities().instabuild;
    }

    /** Lodged: stays in its pit and bites what it hunts once it is in reach, like a shulker that can't shoot. */
    private final class LodgedBiteGoal extends Goal implements WindUp {
        private int cooldown;
        /** Ticks left of its gape before the bite, and whom it gapes at. */
        private int gape;
        /** Ticks before the bite at which its clip is sent off, to be seen shutting as it hurts. */
        private int snap;
        @Nullable
        private LivingEntity prey;

        @Override
        public boolean windingUp() {
            return gape > 0;
        }

        @Override
        public void stop() {
            if (gape > 0) stopTriggeredAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, null);
            if (prey != null) AttackTurns.release(ShelllessShulker.this, prey);
            gape = 0;
            prey = null;
        }

        LodgedBiteGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return lodged();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (cooldown > 0) cooldown--;
            LivingEntity t = getTarget();
            if (gape > 0) {
                if (prey != null) getLookControl().setLookAt(prey, 30.0F, 30.0F);
                if (gape == snap) play("bite");
                if (gape == 3) playSound(sound("bite").get(), 1.0F, 1.0F);
                if (--gape > 0) return;
                cooldown = MobCombatConfig.SHELLLESS_BITE.get().cooldown();
                if (prey == null) return;
                if (biteable(prey) && isWithinMeleeAttackRange(prey) && getSensing().hasLineOfSight(prey)) SwingGoal.blow(ShelllessShulker.this, prey, MobCombatConfig.SHELLLESS_BITE.get().damage());
                AttackTurns.release(ShelllessShulker.this, prey);
                prey = null;
                return;
            }
            if (!biteable(t)) return;
            getLookControl().setLookAt(t, 30.0F, 30.0F);
            int windup = MobCombatConfig.SHELLLESS_BITE.get().windup() + 3;
            if (cooldown <= 0 && isWithinMeleeAttackRange(t) && getSensing().hasLineOfSight(t) && AttackTurns.claim(ShelllessShulker.this, t, windup)) {
                prey = t;
                gape = windup;
                snap = Math.min(windup, 4 + io.github.rowena151.endoverhaul.anim.Anims.SEEN_AFTER);
                play("bite_windup");
                playSound(sound("windup").get(), 1.0F, 1.0F);
            }
        }
    }

    /** Whether {@code lith} is docked at an end, beside its shore: the only time it is worth making for. */
    private static boolean docked(Lith lith) {
        if (!(lith.level() instanceof ServerLevel sl)) return false;
        LithLanes.Lane lane = LithLanes.get(sl).lane(lith.laneId());
        return lane != null && !lane.dying && Lith.state(lane, sl.getGameTime()).dock() != io.github.rowena151.endoverhaul.lith.LithPath.Dock.NONE;
    }

    /**
     * Where a hop of velocity {@code v} from here comes down (simulated the way a mob falls through air), and whether
     * that is on {@code lith}'s back or over solid ground within 3 blocks: it never hops off a shore into the void.
     */
    private boolean safeHop(Lith lith, Vec3 v) {
        Vec3 p = position();
        double vx = v.x, vy = v.y, vz = v.z, g = getGravity(), top = Math.max(p.y, lith.getBoundingBox().maxY);
        for (int t = 0; t < 40; t++) {
            p = p.add(vx, vy, vz);
            vy = (vy - g) * 0.98;
            vx *= 0.91;
            vz *= 0.91;
            if (vy < 0 && p.y <= top) break;
        }
        AABB back = lith.getBoundingBox().inflate(0.3, 0, 0.3);
        if (p.x >= back.minX && p.x <= back.maxX && p.z >= back.minZ && p.z <= back.maxZ) return true;
        net.minecraft.core.BlockPos.MutableBlockPos q = net.minecraft.core.BlockPos.containing(p.x, Math.max(p.y, position().y) + 0.5, p.z).mutable();
        for (int i = 0; i < 4 + (int) Math.ceil(Math.abs(p.y - position().y)); i++, q.move(0, -1, 0))
            if (!level().getBlockState(q).getCollisionShape(level(), q).isEmpty()) return true;
        return false;
    }

    /** Makes for a docked Lith with a free pit nearby: walks to it, hops the last few blocks, and lodges on touching it. */
    private final class SeekLithGoal extends Goal {
        @Nullable
        private Lith lith;
        private int ticks, free = -1;

        SeekLithGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (lodged() || donning() || relodgeCooldown > 0) return false;
            double range = EndOverhaulConfig.shelllessLithRange();
            if (range <= 0 || Lith.pitCount() == 0 || (tickCount + getId()) % 20 != 0) return false;
            Lith best = null;
            double bestD = range * range;
            int bestPit = -1;
            for (Lith l : level().getEntitiesOfClass(Lith.class, getBoundingBox().inflate(range))) {
                double d = l.distanceToSqr(ShelllessShulker.this);
                if (d > bestD || !docked(l)) continue; // out over the void it can't be reached
                int p = freePit(l, ShelllessShulker.this);
                if (p >= 0) {
                    best = l;
                    bestD = d;
                    bestPit = p;
                }
            }
            lith = best;
            free = bestPit;
            return best != null;
        }

        @Override
        public boolean canContinueToUse() {
            double range = EndOverhaulConfig.shelllessLithRange() * 1.5;
            return !lodged() && lith != null && lith.isAlive() && free >= 0 && ticks < 300 && docked(lith)
                    && lith.distanceToSqr(ShelllessShulker.this) < range * range;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void stop() {
            if (!lodged()) relodgeCooldown = Math.max(relodgeCooldown, 100);
            lith = null;
            free = -1;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (lith == null) return;
            // Touching it: crawls into the pit, if that is still free.
            AABB box = getBoundingBox().inflate(0.3);
            if (box.intersects(lith.getBoundingBox())) {
                free = freePit(lith, ShelllessShulker.this);
                if (free >= 0) lodge(lith, free);
                return;
            }
            if (ticks % 10 == 0) free = freePit(lith, ShelllessShulker.this); // taken meanwhile: gives up
            if (free < 0) return;
            Vec3 to = lith.pitPosition(free, SINK);
            getLookControl().setLookAt(to.x, to.y, to.z);
            Vec3 d = to.subtract(position());
            double flat = Math.sqrt(d.x * d.x + d.z * d.z);
            if (onGround() && flat < 4.0 && ticks % 10 == 0) {
                // The last few blocks in a hop, the way it leaps at prey; never one that comes down in the void.
                Vec3 h = new Vec3(d.x, 0, d.z).normalize().scale(Math.min(0.5, 0.15 + flat * 0.1));
                Vec3 v = new Vec3(h.x, 0.35 + Math.max(0.0, Math.min(d.y, 2.0)) * 0.12, h.z);
                if (safeHop(lith, v)) {
                    setDeltaMovement(v);
                    hasImpulse = true;
                    leapAnim();
                    return;
                }
            }
            if (ticks % 10 == 1) getNavigation().moveTo(to.x, to.y, to.z, 1.1);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.SHELLLESS_SHULKER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.SHELLLESS_SHULKER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.SHELLLESS_SHULKER_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SHELLLESS_SHULKER_STEP.get(), 0.5F, 1.0F);
    }
}
