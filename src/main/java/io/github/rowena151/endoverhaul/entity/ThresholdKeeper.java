package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.KeeperCombatConfig;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.EnumSet;
import io.github.rowena151.endoverhaul.chain.ChainShot;
import io.github.rowena151.endoverhaul.telegraph.Gathering;
import io.github.rowena151.endoverhaul.telegraph.Stirred;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/**
 * The Threshold Keeper: end stone and chains animated by a single Eye, guarding a satellite ruin's survey. A three-phase
 * miniboss (docs/03; phases decided 2026-12-14, see the decision log):
 * <ul>
 * <li>Dormant at its post until a player comes close or hurts it; it rises (invulnerable) and only then shows its bar.
 * <li>Guard (full health to phase2Health): slow heavy melee, the chain pull at range (a preview of domain grounding),
 *     and the telegraphed chain sweep, after which the Eye is exposed and takes extra damage.
 * <li>Unbound (below phase2Health): it sheds its chains. The sweep comes twice before the opening, and it gains the
 *     Chain Slam, a telegraphed ground ring that launches anyone inside.
 * <li>Bared Eye (below phase3Health): faster, the opening lasts longer, and it gains the Eye's Glare, a charged beam that
 *     only lands if the target is still in sight when it fires: break line of sight behind the hall's pillars.
 * </ul>
 * A crew of Shellless Shulkers works it ({@link KeeperCrew}); one gets out at each new phase, the last two when it falls.
 * Projectiles do reduced damage except while it is exposed, so the fight is fought in the hall. With no target for a
 * while it walks home and heals to the top of its current phase (phases never reset). Drops a Trial Key for each player who fought it.
 */
public class ThresholdKeeper extends IronGolem implements net.minecraft.world.entity.monster.Enemy, io.github.rowena151.endoverhaul.anim.SafeGeoEntity, io.github.rowena151.endoverhaul.alive.Manners.Mannered, KeeperAlly {
    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
            io.github.rowena151.endoverhaul.EndOverhaul.id("entities/threshold_keeper"));
    private static final ResourceLocation BARED_SPEED = io.github.rowena151.endoverhaul.EndOverhaul.id("bared_eye_speed");
    private static final ResourceLocation COOP_HEALTH = io.github.rowena151.endoverhaul.EndOverhaul.id("keeper_coop_health");

    /** 0 dormant, 1 guard, 2 unbound, 3 bared eye. */
    public static final int DORMANT = 0, GUARD = 1, UNBOUND = 2, BARED = 3;

    private final ServerBossEvent bossBar = new ServerBossEvent(Component.translatable("entity.endoverhaul.threshold_keeper"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_6);
    { bossBar.setPlayBossMusic(true); } // its own piece (client/EndMusic)
    private boolean placedByHand;
    private int phase = DORMANT, shifting, pullCooldown = 40, sweepCooldown = 60, sweepWindup = -1, sweepsLeft, vulnerable;
    /** Ticks till it is seen to sag open after a sweep: first its spin runs out (the clips sweep and sweep_again). */
    private int opensIn;
    private static final int THROUGH = 8;
    private int slamCooldown = 40, slamWindup = -1, glareCooldown = 40, glareWindup = -1, idle, slamsLanded;
    /** Ticks left of the chain pull's wind-up and of a drawn-back fist (-1: neither), and before any chain move may start. */
    private int pullWindup = -1, punchWindup = -1, rest;
    /** The tick from which its fist may be drawn back again, and whether its last catch was followed by a sweep. */
    private int nextPunch;
    private boolean follows;
    @javax.annotation.Nullable
    private LivingEntity punching;
    /** The players who have attacked it: only they see its bar. */
    private final BossFighters fighters = new BossFighters();
    /** Rising from dormancy: invulnerable and not yet showing its bar. */
    private boolean awakening;
    /** Players who have hurt it since it woke: each near when it falls wins a Trial Key, and the vault's Rift Gate. */
    private final java.util.Set<java.util.UUID> contributors = new java.util.HashSet<>();
    /** Players its co-op health counts: those near when it woke and everyone who has hurt it. Only grows. */
    private final java.util.Set<java.util.UUID> counted = new java.util.HashSet<>();

    // ---- animation (GeckoLib): the phase is synced so the client holds the dormant pose; one-shots are triggered ----
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_PHASE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ThresholdKeeper.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    /** Players its co-op health counts (for Jade). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_FIGHTERS =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ThresholdKeeper.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    /** What it is winding up (telegraph/Gathering): its chain or its Eye burns brighter with it, and the ground answers. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_GATHER =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ThresholdKeeper.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    /** Who is still in it (KeeperCrew), and which arm hangs slack for how many ticks (arm | ticks << 2). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_CREW =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ThresholdKeeper.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_SLACK =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ThresholdKeeper.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    /** Client: the tick its arm went slack. */
    private int slackSince;
    private static final int PULLS = 1, SWEEPS = 2, SLAMS = 3, GLARES = 4, THROWN = 5;
    /** Client: the tick it began to gather. */
    private int gatherSince;
    /** Ticks the death animation plays before the body is removed (4 s, the animation's length). */
    public static final int DEATH_TICKS = 80;
    private static final String ACTION = "action";
    private static final String MODEL = "threshold_keeper";
    private static final io.github.rowena151.endoverhaul.anim.Anims.Idles IDLES =
            io.github.rowena151.endoverhaul.anim.Anims.idles(MODEL, "idle_guard", "idle_scan", "idle_chains", "idle_shift",
                    "idle_keystone", "idle_vigil", "idle_visor", "idle_crew");
    /**
     * Blocks a second each gait's feet are planted at (scripts/models/threshold_keeper_anims.py: step / (stance * cycle)),
     * so the clips play at the speed it really covers ground.
     */
    private static final double STRIDE_SPEED = 1.41, STALK_SPEED = 1.62, RUN_SPEED = 3.40;
    private static final software.bernie.geckolib.animation.RawAnimation WALK = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "stride"),
            STALK = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "stalk"),
            RUN = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "run"),
            STANCE = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "combat_stance"),
            DEATH = io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, "death"),
            DORMANT_POSE = io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, "dormant");
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache = software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

    public ThresholdKeeper(EntityType<? extends IronGolem> type, Level level) {
        super(type, level);
        setPlayerCreated(false);
        xpReward = KeeperCombatConfig.xp();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return IronGolem.createAttributes().add(Attributes.MAX_HEALTH, EndOverhaulConfig.keeperHealth())
                .add(Attributes.MOVEMENT_SPEED, EndOverhaulConfig.keeperSpeed()).add(Attributes.ATTACK_DAMAGE, EndOverhaulConfig.keeperAttack())
                .add(Attributes.ARMOR, EndOverhaulConfig.keeperArmor()).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    public void setHome(BlockPos home) {
        restrictTo(home, EndOverhaulConfig.keeperLeash());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new GlareGoal());
        goalSelector.addGoal(0, new SlamGoal());
        goalSelector.addGoal(0, new SweepGoal());
        goalSelector.addGoal(1, new PullGoal());
        goalSelector.addGoal(2, new FightingGoal(new MeleeAttackGoal(this, 0.9, true) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (punchWindup >= 0 || tickCount < nextPunch || !canPerformAttack(target)) return;
                resetAttackCooldown();
                punch(target);
            }
        }));
        goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(5, new io.github.rowena151.endoverhaul.alive.Manners.Hold(this));
        goalSelector.addGoal(7, new FightingGoal(new LookAtPlayerGoal(this, Player.class, 12.0F)));
        goalSelector.addGoal(8, new FightingGoal(new RandomLookAroundGoal(this)));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> !((Player) p).isCreative()));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS; // no iron-ingot repairs
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return LOOT;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity other) {
        return KeeperAlly.allied(this, other) || super.isAlliedTo(other);
    }

    public int phase() {
        return phase;
    }

    public boolean isVulnerable() {
        return vulnerable > 0;
    }

    public boolean isWindingUp() {
        return pullWindup >= 0 || sweepWindup >= 0 || slamWindup >= 0 || glareWindup >= 0;
    }

    /** Its fist is drawn back: a blow is coming. */
    public boolean isPunching() {
        return punchWindup >= 0;
    }

    /** Awake, not mid phase change, and not on Peaceful: free to act. */
    public boolean canAct() {
        return phase != DORMANT && shifting <= 0 && !peaceful();
    }

    /** Free to begin a chain move: rested, and neither open, winding one up nor in the middle of a blow. */
    private boolean mayBegin() {
        return canAct() && rest <= 0 && vulnerable <= 0 && punchWindup < 0 && !isWindingUp();
    }

    /** A chain move is over: it stands off a while, shorter in each phase. */
    private void rest() {
        rest = KeeperRules.rest(phase, KeeperCombatConfig.restGuard(), KeeperCombatConfig.restUnbound(), KeeperCombatConfig.restBared());
    }

    /** It begins to gather itself for {@code what}, which lands in {@code ticks}. */
    private void gather(int what, int ticks, double radius) {
        entityData.set(DATA_GATHER, Gathering.of(what, ticks, radius), true); // forced: a second sweep begins afresh
    }

    /** It has struck, or will not after all: chain and Eye go dark, the ground lies still. */
    private void spent() {
        entityData.set(DATA_GATHER, Gathering.NONE);
    }

    /** Test and admin hook: set the attack cooldowns (ticks). */
    public void setCooldowns(int sweep, int slam, int glare) {
        sweepCooldown = sweep;
        slamCooldown = slam;
        glareCooldown = glare;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_PHASE, DORMANT);
        b.define(DATA_FIGHTERS, 0);
        b.define(DATA_GATHER, Gathering.NONE);
        b.define(DATA_CREW, KeeperCrew.ABOARD);
        b.define(DATA_SLACK, 0);
    }

    @Override
    public void onSyncedDataUpdated(net.minecraft.network.syncher.EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_GATHER.equals(key)) gatherSince = tickCount;
        if (DATA_SLACK.equals(key)) slackSince = tickCount;
    }

    /** Shellless still in it, {@link KeeperCrew#ABOARD} at first. */
    public int crew() {
        return entityData.get(DATA_CREW);
    }

    /** For tests that want none running about. */
    public void setCrew(int aboard) {
        entityData.set(DATA_CREW, aboard);
    }

    /** Which arm hangs slack now, or {@link KeeperCrew#NONE}. */
    public int slackArm() {
        return entityData.get(DATA_SLACK) & 3;
    }

    /** Ticks that arm hangs slack in all, and (client) how many of them are over. */
    public int slackTicks() {
        return entityData.get(DATA_SLACK) >> 2;
    }

    public float slackFor(float partialTick) {
        return tickCount - slackSince + partialTick;
    }

    /** One of its crew gets out as it enters {@code phase}: an arm drops, and it stands open once it has shed its chains. */
    private void loseOne(int phase) {
        int arm = phase == UNBOUND ? KeeperCrew.FREE_ARM : KeeperCrew.CHAIN_ARM;
        if (!KeeperCombatConfig.crewGetsOut() || crew() <= 0 || !(level() instanceof ServerLevel sl)) return;
        entityData.set(DATA_CREW, crew() - 1);
        KeeperCrew.breakOut(this, sl, arm);
        int open = KeeperCombatConfig.crewOpening();
        if (open <= 0) return;
        entityData.set(DATA_SLACK, arm | open << 2, true);
        vulnerable = open;
    }

    /** Client: how brightly its chain burns, 0 to 1: a chain move is coming. */
    public float chainGlow(float partialTick) {
        int g = entityData.get(DATA_GATHER);
        return Gathering.kind(g) == THROWN ? 1.0F : Gathering.kind(g) == GLARES ? 0.0F : Gathering.far(g, tickCount - gatherSince + partialTick);
    }

    /** Client: it is winding something up. */
    public boolean gathering() {
        return entityData.get(DATA_GATHER) != Gathering.NONE;
    }

    /** Client: its chain is out of its hand. */
    public boolean chainThrown() {
        return Gathering.kind(entityData.get(DATA_GATHER)) == THROWN;
    }

    /** Client: how brightly its Eye burns, 0 to 1: the Glare is coming. */
    public float eyeGlow(float partialTick) {
        int g = entityData.get(DATA_GATHER);
        return Gathering.kind(g) == GLARES ? Gathering.far(g, tickCount - gatherSince + partialTick) : 0.0F;
    }

    /** Client: loose ground jumps all through the reach of a sweep or a slam, more and more; air streams into the Eye. */
    private void stir() {
        int g = entityData.get(DATA_GATHER);
        float far = Gathering.far(g, tickCount - gatherSince);
        switch (Gathering.kind(g)) {
            case SWEEPS -> Stirred.ground(level(), position(), Gathering.radius(g), 3 + (int) (9 * far));
            case SLAMS -> Stirred.ground(level(), position(), Gathering.radius(g), 5 + (int) (16 * far));
            case GLARES -> Stirred.air(level(), eye(), getViewVector(1.0F), 5.0, 1.2, Vec3.ZERO, 2 + (int) (4 * far));
            default -> {}
        }
    }

    /** The Eye in its visor. */
    private Vec3 eye() {
        return position().add(0, 2.4, 0).add(getViewVector(1.0F).scale(0.85));
    }

    /** Where its throwing hand lets go of the chain. */
    private Vec3 hand(Vec3 dir) {
        return position().add(dir.scale(1.0)).add(-dir.z * 0.6, 1.6, dir.x * 0.6);
    }

    /** The phase as the client sees it. */
    public int syncedPhase() {
        return entityData.get(DATA_PHASE);
    }

    /** Plays a one-shot animation on every watching client (emerge, chain_pull, sweep, sweep_again, vulnerable, hurt). */
    private int actionLock;

    private void play(String anim) {
        if (level().isClientSide) return;
        triggerAnim(ACTION, anim);
        if (!anim.equals("hurt")) actionLock = 20; // a flinch doesn't cut a move off in its first second
    }

    private static final java.util.Map<String, Integer> MOMENTS = java.util.Map.of("perk", 12, "look_up", 50);
    private final io.github.rowena151.endoverhaul.alive.Manners manners = new io.github.rowena151.endoverhaul.alive.Manners(this, MOMENTS);

    @Override
    public io.github.rowena151.endoverhaul.alive.Manners manners() {
        return manners;
    }

    @Override
    public boolean calm() {
        return isAlive() && phase != DORMANT && getTarget() == null && shifting <= 0 && vulnerable <= 0 && !isWindingUp() && !isPunching();
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        // Base: dormant it holds the first frame of its rising (the `dormant` pose); dead, the fall. Awake with no one to
        // fight it idles (a guard's contrapposto; scanning the hall, gathering its chain, shifting its weight, looking at
        // the keystone, sagging at its post and starting awake) or strides, its feet planted at the ground's speed; in a fight it holds a
        // crouched stance, stalks, and in the Bared Eye phase runs.
        controllers.add(new io.github.rowena151.endoverhaul.anim.GaitController<>(this, "base", 6, state -> {
            state.setControllerSpeed(1F);
            if (isDeadOrDying()) return state.setAndContinue(DEATH);
            String tour = io.github.rowena151.endoverhaul.anim.Anims.tourPose(this); // dev only: null outside the tour
            if (tour != null) return state.setAndContinue(io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, tour));
            state.getController().transitionLength(syncedPhase() == DORMANT ? 0 : 6); // first seen asleep, it must not sink through the floor from standing
            if (syncedPhase() == DORMANT) return state.setAndContinue(DORMANT_POSE);
            boolean fighting = isAggressive();
            if (state.isMoving()) {
                boolean run = fighting && syncedPhase() >= BARED;
                double nominal = !fighting ? STRIDE_SPEED : run ? RUN_SPEED : STALK_SPEED;
                state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gait(this, nominal, 0.5F, 1.8F));
                return state.setAndContinue(!fighting ? WALK : run ? RUN : STALK);
            }
            return state.setAndContinue(fighting ? STANCE : IDLES.pick(this));
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.manners(this, MODEL, false, (k, clip) -> k.syncedPhase() != DORMANT && !k.isAggressive(), MOMENTS.keySet()));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.actions(this, MODEL, "emerge", "chain_pull", "sweep", "sweep_again", "vulnerable", "hurt",
                "slam", "glare", "phase_shift", "punch"));
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    /** A one-shot under way must not cover the fall: a kill in the Eye's opening is the likeliest kill. */
    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide) spent();
        super.die(source);
        if (!level().isClientSide) stopTriggeredAnim(ACTION, null);
        if (!level().isClientSide && !isRemoved()) KeeperCompanions.onDeath(this);
        if (level() instanceof ServerLevel sl && !contributors.isEmpty())
            KeeperVictors.get(sl).record(post(), fightersNear(sl).stream().map(ServerPlayer::getUUID).toList());
    }

    /** The death animation plays out before the body goes (vanilla removes it after one second). */
    @Override
    protected void tickDeath() {
        if (deathTime == KeeperCrew.RUBBLE && level() instanceof ServerLevel sl && KeeperCombatConfig.crewGetsOut()) {
            KeeperCrew.climbOut(this, sl, crew());
            entityData.set(DATA_CREW, 0);
        }
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    /** Asleep it lies whole under the floor. One put down by an egg or a command would seem not to be there, so it gets up at once. */
    @Override
    @javax.annotation.Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type, @javax.annotation.Nullable SpawnGroupData data) {
        placedByHand = type == MobSpawnType.SPAWN_EGG || type == MobSpawnType.COMMAND || type == MobSpawnType.DISPENSER;
        return super.finalizeSpawn(level, difficulty, type, data);
    }

    /** Wake the Keeper: it rises at its post, invulnerable, then fights. */
    public void awaken() {
        if (phase != DORMANT) return;
        phase = GUARD;
        shifting = EndOverhaulConfig.keeperAwakenTicks();
        awakening = shifting > 0;
        getNavigation().stop();
        entityData.set(DATA_PHASE, phase);
        play("emerge");
        level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_AWAKEN.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
        if (!level().isClientSide) KeeperCompanions.onAwaken(this, getTarget());
        if (level() instanceof ServerLevel sl) {
            double r = KeeperCombatConfig.coopRange();
            for (ServerPlayer p : sl.players())
                if (!p.isSpectator() && !p.getAbilities().instabuild && p.isAlive() && p.distanceToSqr(this) <= r * r) counted.add(p.getUUID());
            rescale();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide) fighters.attackedBy(source.getEntity());
        if (!level().isClientSide && source.getEntity() instanceof LivingEntity attacker && !(attacker instanceof KeeperAlly)) KeeperCompanions.onHurt(this, attacker);
        if (phase == DORMANT && !level().isClientSide) {
            // Only a player wakes it; the blow that does glances off, and the Keeper turns on whoever struck it.
            if (source.getEntity() instanceof Player p && !p.isCreative() && !p.isSpectator()) {
                awaken();
                setLastHurtByMob(p);
                setTarget(p);
            }
            if (!source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        }
        if (shifting > 0 && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        float dealt = amount;
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) dealt = amount; // /kill's blow is the largest there is: times anything it is infinite, and kills nothing
        else if (isVulnerable()) dealt *= (float) EndOverhaulConfig.keeperVulnerableMultiplier();
        else if (source.getDirectEntity() instanceof Projectile) dealt *= (float) EndOverhaulConfig.keeperProjectileMultiplier();
        boolean hit = super.hurt(source, dealt);
        if (hit && !level().isClientSide && source.getEntity() instanceof ServerPlayer p && !p.isSpectator()) {
            contributors.add(p.getUUID());
            if (counted.add(p.getUUID())) rescale();
        }
        if (hit && isAlive() && !level().isClientSide) {
            checkPhase();
            if (!isWindingUp() && punchWindup < 0 && vulnerable <= 0 && actionLock <= 0) play("hurt"); // never over a telegraph
        }
        return hit;
    }

    /**
     * No blow skips a phase (audit 2026-12-19): a guard-phase blow stops inside Unbound, an unbound one at
     * {@code keeperCombat.lastPhaseFloor}, so the Bared Eye is always fought. Kill commands and the void still kill.
     */
    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        float floor = KeeperRules.floor(phase, getMaxHealth(), EndOverhaulConfig.keeperPhase3(), KeeperCombatConfig.lastPhaseFloor());
        if (floor > 0 && before > floor && getHealth() < floor) setHealth(floor);
    }

    /**
     * Melee reads true (audit 2026-12-19): {@code attackDamage × (1 ± keeperCombat.meleeSpread)} instead of the iron
     * golem's 50–150 % roll, keeping its upward fling ({@code meleeLift}).
     */
    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity entity) {
        level().broadcastEntityEvent(this, (byte) 4);
        float dmg = KeeperRules.melee(getAttributeValue(Attributes.ATTACK_DAMAGE), KeeperCombatConfig.meleeSpread(), getRandom().nextDouble());
        DamageSource src = damageSources().mobAttack(this);
        boolean hit = entity.hurt(src, dmg);
        if (hit) {
            double resist = entity instanceof LivingEntity le ? le.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) : 0.0;
            entity.setDeltaMovement(entity.getDeltaMovement().add(0.0, KeeperCombatConfig.meleeLift() * Math.max(0.0, 1.0 - resist), 0.0));
            if (level() instanceof ServerLevel sl) net.minecraft.world.item.enchantment.EnchantmentHelper.doPostAttackEffects(sl, entity, src);
        }
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_ATTACK.get(), 1.0F, 0.95F + random.nextFloat() * 0.1F);
        return hit;
    }

    /** Draws its fist back at {@code target}: the blow lands {@code punchWindup} ticks later, if they are still in reach. */
    private void punch(LivingEntity target) {
        punching = target;
        punchWindup = KeeperCombatConfig.punchWindup();
        nextPunch = tickCount + punchWindup + KeeperCombatConfig.punchRest() + 6; // room for a chain move between two blows
        play("punch");
        if (punchWindup == 0) land();
    }

    private void land() {
        LivingEntity t = punching;
        punching = null;
        punchWindup = -1;
        rest = Math.max(rest, KeeperCombatConfig.punchRest());
        if (t != null && t.isAlive() && t.level() == level() && isWithinMeleeAttackRange(t) && hasLineOfSight(t)) doHurtTarget(t);
        else playSound(io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_ATTACK.get(), 0.7F, 1.25F); // it swings at air
    }

    /** Co-op (audit 2026-12-19): max health × {@link KeeperRules#healthMultiplier} for the players counted; keeps its share. */
    private void rescale() {
        var attr = getAttribute(Attributes.MAX_HEALTH);
        if (attr == null) return;
        entityData.set(DATA_FIGHTERS, counted.size());
        double mult = KeeperRules.healthMultiplier(counted.size(), KeeperCombatConfig.healthPerFighter(), KeeperCombatConfig.maxFighters());
        var old = attr.getModifier(COOP_HEALTH);
        double had = old == null ? 0.0 : old.amount();
        if (Math.abs(had - (mult - 1.0)) < 1e-6) return;
        float share = getHealth() / getMaxHealth();
        attr.removeModifier(COOP_HEALTH);
        if (mult > 1.0) attr.addPermanentModifier(new AttributeModifier(COOP_HEALTH, mult - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        setHealth(getMaxHealth() * share);
    }

    /** Players its co-op health counts, as the client sees it. */
    public int syncedFighters() {
        return entityData.get(DATA_FIGHTERS);
    }

    /** Players its co-op health counts now. */
    public int fightersCounted() {
        return counted.size();
    }

    /** Players who have hurt it since it woke. */
    public java.util.Set<java.util.UUID> contributors() {
        return java.util.Collections.unmodifiableSet(contributors);
    }

    /** Its post (the hall's middle), where the vault looks for who fought it. */
    public BlockPos post() {
        return hasRestriction() ? getRestrictCenter() : blockPosition();
    }

    /** The fighters near enough when it falls to win a key: alive, in its dimension, within {@code keeperHunt.keyRange}. */
    private java.util.List<ServerPlayer> fightersNear(ServerLevel sl) {
        double r = KeeperCombatConfig.keyRange();
        java.util.List<ServerPlayer> out = new java.util.ArrayList<>();
        for (ServerPlayer p : sl.players())
            if (contributors.contains(p.getUUID()) && p.isAlive() && !p.isSpectator() && p.distanceToSqr(this) <= r * r) out.add(p);
        return out;
    }

    /**
     * The Trial Key, one for each fighter near (audit 2026-12-19, {@code keeperHunt.keyPerFighter}, at most
     * {@code maxKeys}): each dropped at its body for its fighter alone to pick up. With no fighter near, one key for anyone.
     */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        var near = fightersNear(level);
        int keys = KeeperRules.keys(near.size(), KeeperCombatConfig.keyPerFighter(), KeeperCombatConfig.maxKeys());
        if (near.isEmpty() || !KeeperCombatConfig.keyPerFighter()) {
            spawnAtLocation(new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.TRIAL_KEY.get()));
            return;
        }
        for (int i = 0; i < keys; i++) {
            var item = spawnAtLocation(new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.TRIAL_KEY.get()));
            if (item != null) item.setTarget(near.get(i).getUUID());
        }
    }

    private void checkPhase() {
        float f = getHealth() / getMaxHealth();
        if (phase == GUARD && f < EndOverhaulConfig.keeperPhase2()) shiftTo(UNBOUND);
        else if (phase == UNBOUND && f < EndOverhaulConfig.keeperPhase3()) shiftTo(BARED);
    }

    private void shiftTo(int next) {
        phase = next;
        // One huge blow can't skip a phase (actuallyHurt stops it at the phase's floor); a set health can't either.
        if (next == UNBOUND) setHealth(Math.max(getHealth(), KeeperRules.floor(GUARD, getMaxHealth(), EndOverhaulConfig.keeperPhase3(), 0)));
        shifting = EndOverhaulConfig.keeperShiftTicks();
        play("phase_shift");
        if (isWindingUp()) spent();
        pullWindup = punchWindup = sweepWindup = slamWindup = glareWindup = -1;
        vulnerable = opensIn = 0;
        sweepsLeft = 0;
        getNavigation().stop();
        level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_BREAK_CHAINS.get(), SoundSource.HOSTILE, 2.5F, 1.0F);
        if (next == BARED) level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_EYE_OPENS.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
        if (level() instanceof ServerLevel sl)
            sl.sendParticles(next == BARED ? ParticleTypes.END_ROD : ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.6, getZ(), 30, 0.6, 0.8, 0.6, 0.05);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (next == BARED && speed != null && !speed.hasModifier(BARED_SPEED))
            speed.addPermanentModifier(new AttributeModifier(BARED_SPEED, EndOverhaulConfig.keeperPhase3Speed() - 1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        if (shifting == 0) loseOne(phase);
    }

    /** Top of the current phase's health: where a reset heals it back to. */
    private float phaseCap() {
        double f = phase >= BARED ? EndOverhaulConfig.keeperPhase3() : phase == UNBOUND ? EndOverhaulConfig.keeperPhase2() : 1.0;
        return (float) (getMaxHealth() * f);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (peaceful() && getTarget() != null) setTarget(null);
        if (level() instanceof ServerLevel msl) manners.tick(msl);
        LivingEntity t = getTarget();
        setAggressive(phase != DORMANT && t != null); // synced: the client shows its fighting stance
        if (phase == DORMANT) {
            getNavigation().stop();
            if (level() instanceof ServerLevel sl) KeeperCrew.stirBelow(this, sl);
            // a few ticks in, the players about know of it and see it climb out
            if (placedByHand && tickCount > 4 || t instanceof Player && distanceTo(t) <= EndOverhaulConfig.keeperAwakenRange()) awaken();
        }
        if (shifting > 0) {
            getNavigation().stop();
            if (tickCount % 4 == 0 && level() instanceof ServerLevel sl)
                sl.sendParticles(ModWeather.VOID_SPARK.get(), getX(), getY() + 1.4, getZ(), 8, 0.5, 0.8, 0.5, 0.05);
        }
        if (punchWindup > 0 && canAct() && --punchWindup == 0) land();
        if (rest > 0 && !isWindingUp() && vulnerable <= 0) rest--; // its rest comes after its opening
        if (pullCooldown > 0) pullCooldown--;
        if (sweepCooldown > 0) sweepCooldown--;
        if (slamCooldown > 0) slamCooldown--;
        if (glareCooldown > 0) glareCooldown--;
        if (vulnerable > 0) {
            vulnerable--;
            if (opensIn > 0 && --opensIn == 0) play("vulnerable");
            getNavigation().stop(); // open, it stands where it is and does nothing: this is the time to strike
            if (tickCount % 5 == 0 && level() instanceof ServerLevel sl)
                sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2.2, getZ(), 6, 0.4, 0.3, 0.4, 0.1);
        }
        // Reset: nobody to fight (or the target left the hall) for a while; walk home and heal to the phase's top.
        boolean away = t == null || (hasRestriction() && !isWithinRestriction(t.blockPosition()));
        if (phase == DORMANT || !away) idle = 0;
        else if (shifting <= 0 && vulnerable <= 0) idle++; // not while it can do nothing about it
        if (idle >= EndOverhaulConfig.keeperResetTicks()) {
            if (t != null) setTarget(null);
            if (getHealth() < phaseCap() && tickCount % 20 == 0) setHealth(Math.min(phaseCap(), getHealth() + getMaxHealth() * 0.05F));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            stir();
            return;
        }
        if (entityData.get(DATA_PHASE) != phase) entityData.set(DATA_PHASE, phase);
        if (actionLock > 0) actionLock--;
        if (shifting > 0 && --shifting == 0) { // counted here so pauses end even with no AI
            boolean rose = awakening;
            awakening = false;
            if (!rose && phase >= UNBOUND && isAlive()) loseOne(phase);
        }
        if (slackArm() != KeeperCrew.NONE && vulnerable <= 0) entityData.set(DATA_SLACK, 0);
        bossBar.setProgress(getHealth() / getMaxHealth());
        if (tickCount % 10 == 0) updateBossBarPlayers();
    }

    public java.util.Collection<ServerPlayer> bossBarViewers() {
        return bossBar.getPlayers();
    }

    /** Only players who have attacked it and stay near see the bar, and only once the Keeper has woken. */
    private void updateBossBarPlayers() {
        double r = EndOverhaulConfig.keeperBossBarRange();
        if (level() instanceof ServerLevel sl) fighters.prune(this, sl.getServer().getPlayerList().getPlayers(), EndOverhaulConfig.dragonBarRange());
        for (ServerPlayer p : new java.util.ArrayList<>(bossBar.getPlayers()))
            if (!inFight(p, r)) bossBar.removePlayer(p);
        if (level() instanceof ServerLevel sl)
            for (ServerPlayer p : sl.players()) if (inFight(p, r)) bossBar.addPlayer(p);
    }

    private boolean inFight(ServerPlayer p, double r) {
        return phase != DORMANT && !awakening && isAlive() && fighters.has(p.getUUID()) && p.isAlive() && !p.isSpectator() && p.level() == level()
                && Math.abs(p.getY() - getY()) <= EndOverhaulConfig.keeperBossBarVerticalRange() && p.distanceToSqr(getX(), p.getY(), getZ()) <= r * r;
    }

    @Override
    public void setCustomName(@javax.annotation.Nullable Component name) {
        super.setCustomName(name);
        bossBar.setName(getDisplayName());
    }

    /** Iron golems shove any Enemy they bump into into a fight; the Keeper only wakes for players. */
    @Override
    protected void doPush(net.minecraft.world.entity.Entity e) {
        e.push(this);
    }

    /** One of its crew springing out of its side doesn't shove it along. */
    @Override
    public void push(net.minecraft.world.entity.Entity e) {
        if (!(e instanceof io.github.rowena151.endoverhaul.shellless.ShelllessShulker s && s.ofCrew())) super.push(e);
    }

    private boolean peaceful() {
        return level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL;
    }

    @Override
    public void setTarget(@javax.annotation.Nullable LivingEntity target) {
        if (target != null && peaceful()) return; // on Peaceful it holds its post and picks no fights
        super.setTarget(target);
    }

    public int slamsLanded() {
        return slamsLanded;
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", phase);
        fighters.save(tag);
        tag.put("Contributors", uuids(contributors));
        tag.put("Counted", uuids(counted));
        tag.putInt("Shifting", shifting);
        tag.putBoolean("Awakening", awakening);
        tag.putInt("Crew", crew());
        tag.putInt("Idle", idle);
        tag.putInt("PullCooldown", pullCooldown);
        tag.putInt("SweepCooldown", sweepCooldown);
        tag.putInt("SlamCooldown", slamCooldown);
        tag.putInt("GlareCooldown", glareCooldown);
        if (hasRestriction()) tag.putLong("Home", getRestrictCenter().asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        phase = tag.getInt("Phase");
        if (!tag.contains("Phase")) placedByHand = true; // summoned with data of its own: finalizeSpawn is not asked then
        fighters.load(tag);
        readUuids(tag.getList("Contributors", net.minecraft.nbt.Tag.TAG_INT_ARRAY), contributors);
        readUuids(tag.getList("Counted", net.minecraft.nbt.Tag.TAG_INT_ARRAY), counted);
        entityData.set(DATA_FIGHTERS, counted.size());
        entityData.set(DATA_PHASE, phase);
        shifting = tag.getInt("Shifting");
        awakening = tag.getBoolean("Awakening");
        if (tag.contains("Crew")) entityData.set(DATA_CREW, tag.getInt("Crew"));
        idle = tag.getInt("Idle");
        pullCooldown = tag.getInt("PullCooldown");
        sweepCooldown = tag.getInt("SweepCooldown");
        slamCooldown = tag.getInt("SlamCooldown");
        glareCooldown = tag.getInt("GlareCooldown");
        if (tag.contains("Home")) setHome(BlockPos.of(tag.getLong("Home")));
        if (hasCustomName()) bossBar.setName(getDisplayName());
    }

    private static net.minecraft.nbt.ListTag uuids(java.util.Set<java.util.UUID> ids) {
        net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
        for (java.util.UUID id : ids) l.add(net.minecraft.nbt.NbtUtils.createUUID(id));
        return l;
    }

    private static void readUuids(net.minecraft.nbt.ListTag list, java.util.Set<java.util.UUID> into) {
        into.clear();
        for (net.minecraft.nbt.Tag t : list) into.add(net.minecraft.nbt.NbtUtils.loadUUID(t));
    }

    /** Wraps a vanilla goal so it only runs while the Keeper is awake and free to act. */
    private class FightingGoal extends Goal {
        private final Goal inner;

        FightingGoal(Goal inner) {
            this.inner = inner;
            setFlags(inner.getFlags());
        }

        @Override
        public boolean canUse() {
            return canAct() && !isWindingUp() && vulnerable <= 0 && inner.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return canAct() && !isWindingUp() && vulnerable <= 0 && inner.canContinueToUse();
        }

        @Override
        public void start() {
            inner.start();
        }

        @Override
        public void stop() {
            inner.stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return inner.requiresUpdateEveryTick();
        }

        @Override
        public void tick() {
            inner.tick();
            if (punchWindup >= 0) getNavigation().stop(); // it plants its feet to strike
        }
    }

    /**
     * Chain pull: at pullMinRange to pullMaxRange blocks (config) it draws back, its chain burning gold; it throws the chain
     * {@code pullLock} ticks before the haul, straight at where its target stands, and hauls them in if they are still by it then.
     * Step aside or put a pillar between you. Unbound, every second chain that catches is followed close by its sweep.
     */
    private class PullGoal extends Goal {
        private LivingEntity aim;
        private Vec3 dir = Vec3.ZERO;
        private double length;
        @javax.annotation.Nullable
        private ChainShot chain;
        /** Where the chain runs from and to. */
        private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;

        PullGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            if (t == null || !mayBegin() || pullCooldown > 0) return false;
            double d = distanceTo(t);
            return d >= EndOverhaulConfig.keeperPullMin() && d <= EndOverhaulConfig.keeperPullMax() && hasLineOfSight(t);
        }

        @Override
        public boolean canContinueToUse() {
            return pullWindup >= 0 && canAct() && aim != null && aim.isAlive() && aim.level() == level();
        }

        @Override
        public void start() {
            aim = getTarget();
            pullWindup = KeeperCombatConfig.pullWindup();
            dir = Vec3.ZERO;
            length = 0;
            getNavigation().stop();
            play("chain_pull");
            int follow = pullWindup - KeeperCombatConfig.pullLock();
            var coil = io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_COIL.get();
            if (follow > 0) playSound(coil, 1.2F, io.github.rowena151.endoverhaul.sound.ChargeSounds.pitch(coil, follow));
            gather(PULLS, follow, 0);
        }

        @Override
        public void stop() {
            spent();
            if (chain != null) chain.haul(null);
            chain = null;
            pullWindup = -1;
            aim = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (pullWindup < 0) return; // landed or broken off: a goal still ticks once before it is stopped
            getNavigation().stop();
            int lock = KeeperCombatConfig.pullLock();
            if (pullWindup > lock) getLookControl().setLookAt(aim, 30.0F, 30.0F);
            else if (pullWindup == lock) {
                Vec3 to = aim.position().subtract(position()).multiply(1, 0, 1);
                length = Math.min(EndOverhaulConfig.keeperPullMax(), to.length()) + 1.0;
                dir = to.normalize();
                if (level() instanceof ServerLevel sl) cast(sl, lock);
                level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_PULL.get(), SoundSource.HOSTILE, 1.5F,
                        io.github.rowena151.endoverhaul.sound.ChargeSounds.pitch(io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_PULL.get(), lock)); // it bites as it hauls
            }
            if (--pullWindup >= 0) return;
            int cd = EndOverhaulConfig.keeperPullCooldown();
            pullCooldown = phase >= UNBOUND ? cd * 7 / 10 : cd;
            boolean caught = KeeperRules.inLane(aim.getX(), aim.getZ(), getX(), getZ(), dir.x, dir.z, length, KeeperCombatConfig.pullWidth() / 2 + aim.getBbWidth() / 2)
                    && (chain == null || onChain(aim)) && hasLineOfSight(aim);
            if (chain != null) chain.haul(caught ? aim : null);
            chain = null;
            rest();
            if (!caught) return; // the chain comes back empty
            Vec3 in = position().subtract(aim.position()).normalize();
            double pull = KeeperCombatConfig.pullStrength();
            aim.push(in.x * pull, KeeperCombatConfig.pullLift(), in.z * pull);
            aim.hurtMarked = true;
            follows = phase >= UNBOUND && !follows; // every second catch, so that being caught is no way to call for an opening
            if (follows) {
                rest = Math.min(rest, 10); // hauled in, it has a moment to run before the sweep that follows
                sweepCooldown = 0;
            }
        }

        /** The chain itself, out in half the time that is left; a wall or a pillar in its way stops it, and there it ends. */
        private void cast(ServerLevel sl, int lock) {
            Vec3 body = position().add(0, 1.6, 0);
            from = clip(sl, body, hand(dir)) == null ? hand(dir) : body; // its hand may be in the pillar beside it
            to = position().add(dir.scale(length)).with(net.minecraft.core.Direction.Axis.Y, aim.getY() + aim.getBbHeight() * 0.6);
            Vec3 stopped = clip(sl, from, to);
            if (stopped != null) {
                to = stopped;
                length = to.subtract(position()).horizontalDistance();
            }
            gather(THROWN, lock, 0);
            chain = ChainShot.cast(sl, ThresholdKeeper.this, from, to, lock / 2);
        }

        @javax.annotation.Nullable
        private Vec3 clip(ServerLevel sl, Vec3 a, Vec3 b) {
            var hit = sl.clip(new net.minecraft.world.level.ClipContext(a, b, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, ThresholdKeeper.this));
            return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? null : hit.getLocation();
        }

        /** The chain runs at {@code e}'s height where they stand, not over or under them. */
        private boolean onChain(LivingEntity e) {
            double whole = to.subtract(from).horizontalDistance();
            double along = whole < 0.01 ? 0 : Math.min(1, e.position().subtract(from).horizontalDistance() / whole), y = from.y + (to.y - from.y) * along;
            return y >= e.getY() - 0.5 && y <= e.getY() + e.getBbHeight() + 0.5;
        }
    }

    /** Chain sweep: wind up (stand still, rattle), then hit everyone close; unbound, it sweeps twice; then the Eye opens. */
    private class SweepGoal extends Goal {
        SweepGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && mayBegin() && sweepCooldown <= 0
                    && distanceTo(t) < EndOverhaulConfig.keeperSweepRadius();
        }

        @Override
        public boolean canContinueToUse() {
            return sweepWindup >= 0 && canAct();
        }

        @Override
        public void start() {
            sweepsLeft = phase >= UNBOUND ? 1 : 0;
            sweepWindup = EndOverhaulConfig.keeperSweepWindup();
            getNavigation().stop();
            play("sweep");
            gather(SWEEPS, sweepWindup, EndOverhaulConfig.keeperSweepRadius());
            swingSound();
        }

        /** The chain winding back, then the swing, which lands with the blow. */
        private void swingSound() {
            var sound = io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_SWEEP.get();
            level().playSound(null, blockPosition(), sound, SoundSource.HOSTILE, 2.0F, io.github.rowena151.endoverhaul.sound.ChargeSounds.pitch(sound, sweepWindup));
        }

        @Override
        public void stop() {
            spent();
            sweepWindup = -1;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (sweepWindup < 0) return; // landed or broken off: a goal still ticks once before it is stopped
            getNavigation().stop();
            if (--sweepWindup >= 0) return;
            level().broadcastEntityEvent(ThresholdKeeper.this, (byte) 4); // the golem's swing
            double r = EndOverhaulConfig.keeperSweepRadius();
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, 1, r),
                    e -> e != ThresholdKeeper.this && !(e instanceof KeeperAlly) && !(e instanceof io.github.rowena151.endoverhaul.shellless.ShelllessShulker s && s.ofCrew()) && Math.hypot(e.getX() - getX(), e.getZ() - getZ()) <= r)) {
                e.hurt(damageSources().mobAttack(ThresholdKeeper.this), (float) EndOverhaulConfig.keeperSweepDamage());
                Vec3 away = e.position().subtract(position()).normalize();
                e.push(away.x * KeeperCombatConfig.sweepKnockback(), KeeperCombatConfig.sweepLift(), away.z * KeeperCombatConfig.sweepKnockback());
                e.hurtMarked = true;
            }
            if (level() instanceof ServerLevel sl) Stirred.burst(sl, position(), r, 70, 2);
            if (sweepsLeft > 0) {
                sweepsLeft--;
                sweepWindup = Math.max(4, EndOverhaulConfig.keeperSweepWindup() / 2); // the second sweep comes quicker
                play("sweep_again");
                gather(SWEEPS, sweepWindup, EndOverhaulConfig.keeperSweepRadius());
                swingSound();
                return;
            }
            sweepCooldown = EndOverhaulConfig.keeperSweepCooldown();
            int open = EndOverhaulConfig.keeperVulnerableTicks();
            vulnerable = phase >= BARED ? open * 3 / 2 : open;
            opensIn = THROUGH;
            rest();
        }
    }

    /** Unbound and after: the Chain Slam. The ground within its reach shakes loose, then everyone standing in it is hurt and thrown up. */
    private class SlamGoal extends Goal {
        SlamGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && mayBegin() && phase >= UNBOUND && slamCooldown <= 0
                    && distanceTo(t) <= EndOverhaulConfig.keeperSlamRadius() + 2;
        }

        @Override
        public boolean canContinueToUse() {
            return slamWindup >= 0 && canAct();
        }

        @Override
        public void start() {
            slamWindup = EndOverhaulConfig.keeperSlamWindup();
            getNavigation().stop();
            play("slam");
            gather(SLAMS, slamWindup, EndOverhaulConfig.keeperSlamRadius());
            level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_RAISE.get(), SoundSource.HOSTILE, 1.0F,
                    io.github.rowena151.endoverhaul.sound.ChargeSounds.pitch(io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_RAISE.get(), slamWindup));
        }

        @Override
        public void stop() {
            spent();
            slamWindup = -1;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (slamWindup < 0) return; // landed or broken off: a goal still ticks once before it is stopped
            getNavigation().stop();
            double r = EndOverhaulConfig.keeperSlamRadius();
            if (--slamWindup >= 0) return;
            level().broadcastEntityEvent(ThresholdKeeper.this, (byte) 4);
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, 2, r),
                    e -> e != ThresholdKeeper.this && !(e instanceof KeeperAlly) && !(e instanceof io.github.rowena151.endoverhaul.shellless.ShelllessShulker s && s.ofCrew()) && e.onGround() && e.distanceToSqr(ThresholdKeeper.this) <= r * r)) {
                e.hurt(damageSources().mobAttack(ThresholdKeeper.this), (float) EndOverhaulConfig.keeperSlamDamage());
                Vec3 away = e.position().subtract(position()).normalize();
                e.push(away.x * KeeperCombatConfig.slamKnockback(), KeeperCombatConfig.slamLift(), away.z * KeeperCombatConfig.slamKnockback());
                e.hurtMarked = true;
            }
            level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_SLAM.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
            if (level() instanceof ServerLevel sl) {
                Stirred.burst(sl, position(), r, 110, 2);
                io.github.rowena151.endoverhaul.fx.Stir.burst(sl, position().add(Vec3.directionFromRotation(0, yBodyRot).scale(2)), 0, 2.4, 1.2); // the ground right under its fists breaks
                io.github.rowena151.endoverhaul.fx.Stir.blow(sl, position(), r, 1.0); // and the blow drives the dust outward
            }
            slamCooldown = EndOverhaulConfig.keeperSlamCooldown();
            slamsLanded++;
            rest();
        }
    }

    /** Bared Eye: the Glare. It stares, the Eye burning brighter as air streams into it; if the target is still seen, it burns. */
    private class GlareGoal extends Goal {
        private LivingEntity aim;

        GlareGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && mayBegin() && phase >= BARED && glareCooldown <= 0
                    && distanceTo(t) > EndOverhaulConfig.keeperSweepRadius() && distanceTo(t) <= EndOverhaulConfig.keeperGlareRange() && hasLineOfSight(t);
        }

        @Override
        public boolean canContinueToUse() {
            return glareWindup >= 0 && aim != null && aim.isAlive() && canAct();
        }

        @Override
        public void start() {
            aim = getTarget();
            glareWindup = EndOverhaulConfig.keeperGlareWindup();
            getNavigation().stop();
            play("glare");
            gather(GLARES, glareWindup, 0);
            level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_GLARE.get(), SoundSource.HOSTILE, 1.5F,
                    io.github.rowena151.endoverhaul.sound.ChargeSounds.pitch(io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_GLARE.get(), glareWindup));
        }

        @Override
        public void stop() {
            spent();
            glareWindup = -1;
            aim = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (glareWindup < 0) return; // landed or broken off: a goal still ticks once before it is stopped
            getNavigation().stop();
            getLookControl().setLookAt(aim, 30.0F, 30.0F);
            if (--glareWindup >= 0) return;
            if (hasLineOfSight(aim) && distanceTo(aim) <= EndOverhaulConfig.keeperGlareRange() + 2) {
                if (level() instanceof ServerLevel sl) { // what it drew in goes out again, all the way to whoever it stares at
                    Vec3 from = eye(), to = aim.position().add(0, aim.getBbHeight() * 0.6, 0);
                    for (int i = 0; i < 26; i++) {
                        double far = random.nextDouble();
                        Vec3 at = from.lerp(to, far).offsetRandom(random, (float) (0.9 - 0.6 * far)), left = to.subtract(at);
                        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.DRAWN_AIR.get(), at.x, at.y, at.z, 0, left.x, left.y, left.z, 1.0);
                    }
                }
                aim.hurt(damageSources().indirectMagic(ThresholdKeeper.this, ThresholdKeeper.this), (float) EndOverhaulConfig.keeperGlareDamage());
                level().playSound(null, aim.blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_GLARE_HIT.get(), SoundSource.HOSTILE, 1.5F, 1.0F);
            } else {
                level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_GLARE_MISS.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
            }
            glareCooldown = EndOverhaulConfig.keeperGlareCooldown();
            rest();
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {} // its steps sound as its feet come down: sound/MotionSounds

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return phase == DORMANT ? null : io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    /** The golem under it plays its own cracks and blows: a Keeper has its own. */
    @Override
    public void playSound(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        if (sound == net.minecraft.sounds.SoundEvents.IRON_GOLEM_DAMAGE) sound = io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_CRACK.get();
        else if (sound == net.minecraft.sounds.SoundEvents.IRON_GOLEM_ATTACK) sound = io.github.rowena151.endoverhaul.registry.ModSounds.THRESHOLD_KEEPER_ATTACK.get();
        super.playSound(sound, volume, pitch);
    }
}
