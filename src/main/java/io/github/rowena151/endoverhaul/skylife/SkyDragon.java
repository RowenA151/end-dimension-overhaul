package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.MotionCalls;
import io.github.rowena151.endoverhaul.anim.motion.DragonMotion;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.SkyLifeConfig;
import io.github.rowena151.endoverhaul.config.RaspConfig;
import io.github.rowena151.endoverhaul.config.SkyMoultConfig;
import io.github.rowena151.endoverhaul.home.HomeTie;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkyMoult;
import io.github.rowena151.endoverhaul.telegraph.Gathering;
import io.github.rowena151.endoverhaul.telegraph.Stirred;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A sky dragon (docs/22, "The dragons' sky"): the grown dragons that rule the sky biomes. It soars in wide circles round
 * a crag, a Halo or an islet, moves on to the next, comes down to perch (the Elder Perch's nest first of all, where it
 * now and then leaves a Dragon Scale) and goes to look a player over, circling them. It leaves alone whoever leaves it
 * alone; struck, it hunts its attacker, circling, spitting breath and stooping at them, until its anger runs out or they
 * drop out of the sky. No fight of the Eyrie's: no boss bar, no domain, and killing one opens nothing. Ethereal: a wild
 * one is not saved, only a named one is. To players it is the Veilwing.
 */
public class SkyDragon extends PathfinderMob implements HomeTie.Dweller, FlyingAnimal, io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    /** Its own model, clips and life layer, on the dragons' shared rig. */
    public static final String MODEL = "sky_dragon";
    /** Its ways (client/DragonPoser plays it): a slow beat on long wings, and long spells of standing still. */
    public static final DragonMotion.Nature NATURE = new DragonMotion.Nature(2.7F, 1.8F, 12, 2.0F,
            List.of("look_about", "nod", "nod", "set_sail", "comb", "ruffle", "preen", "shift_feet", "sniff", "yawn", "wing_stretch", "side_stretch", "plume_shake", "plume_shake", "beak_wipe"), 9,
            List.of("crest_perk", "veil_peek", "curtain_display", "one_wing_unfurl", "left_sail", "right_sail",
                    "stilt_nod", "mist_sip", "sun_bask", "still_strike", "down_toss", "wind_sail", "bow_greet", "tail_tease"),
            List.of("mark_left", "mark_right", "tip_left", "tip_right", "snatch", "toss_gulp", "over_left", "over_right"));
    /** The one-shots the server can trigger, and those its client adds. */
    private static final String[] ACTIONS = {"hurt", "roar_air", "spit", "sniff", "wingover", "talons", "downbeat",
            "mark_left", "mark_right", "tip_left", "tip_right", "gape", "snatch", "toss_gulp", "dip_left", "dip_right", "over_left", "over_right"};
    private static final List<String> CALLS = List.of("hurt", "flinch_left", "flinch_right", "roar_air", "spit", "sniff", "wingover", "talons", "gape", "dip_left", "dip_right");

    static {
        // so a test finds a clip missing from the file
        DragonMotion.names(NATURE, CALLS).forEach(n -> Anims.name(MODEL, n));
    }

    /** What it is doing (synced). */
    public static final int SOARING = 0, ESCORTING = 1, LANDING = 2, PERCHED = 3, HUNTING = 4, STOOPING = 5, FEEDING = 6, WINGING = 7, ASLEEP = 8, REARING = 9, LABOURING = 10, HOMING = 11;
    /** Ticks into its spit clip that the breath leaves its jaws. */
    private static final int SPIT_LEAD = 8;
    /** Ticks between its looks at how a player moves. */
    private static final int STEP = 10;

    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(SkyDragon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(SkyDragon.class, EntityDataSerializers.FLOAT);

    /** What it gathers itself for (telegraph/Gathering): its glow flares with it, and air streams into its jaws. */
    private static final EntityDataAccessor<Integer> GATHERING = SynchedEntityData.defineId(SkyDragon.class, EntityDataSerializers.INT);
    /** The id of what it looks at (dragon/Gaze). */
    private static final EntityDataAccessor<Integer> WATCHING = SynchedEntityData.defineId(SkyDragon.class, EntityDataSerializers.INT);
    private final io.github.rowena151.endoverhaul.dragon.Gaze gaze = new io.github.rowena151.endoverhaul.dragon.Gaze();
    private static final int BREATHES = 1, STOOPS = 2;
    /** How it takes whoever is near its perch (synced): no one is, come down to sniff at them, wings up at them, or asleep with one eye open. */
    private static final EntityDataAccessor<Integer> MANNER = SynchedEntityData.defineId(SkyDragon.class, EntityDataSerializers.INT);
    private static final int EASY = 0, VISITS = 1, WARNS = 2, HALF_WAKES = 3;
    /** Ticks from the start of its takeoff, crouching, to its feet leaving the ground. */
    private static final int CROUCH = 11;
    /** Client: the tick it began to gather. */
    private int gatherSince;

    /** What it feeds on. */
    public static final net.minecraft.tags.TagKey<EntityType<?>> PREY = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,
            io.github.rowena151.endoverhaul.EndOverhaul.id("sky_prey"));

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /** Server: the island it circles (its middle's top and its radius; 0 across: open air), and the circle. */
    private BlockPos island = BlockPos.ZERO;
    private int islandRadius = -1;
    private double circle, height;
    private boolean clockwise, drowsy;
    private int modeTicks, modeLength, climbTicks, levelTicks, freeTicks, stuckTicks, angerTicks, sinceAttack, spat, inhale, crouch, warned, composing;
    /** Hunting: the spot its stoop falls on (null: not picked), and whether this is the second of two in a row. */
    @Nullable private Vec3 mark;
    /** Who hurt it while it was in the middle of an attack: it turns on them once that is over. */
    @Nullable private LivingEntity pending;
    private boolean again;
    /** How near the fish it falls on has come, and whether it has had its turn at leading as two fly together. */
    private double nearest, farthest;
    /** Game time before which it does not growl at someone from its perch again. */
    private long growlAgain;
    private boolean led;
    /** Hunting skyfish: ticks it marks one before it stoops, whether it rolls over into that, and whether its jaws are open for it. */
    private int marking;
    private boolean tips, gaped;
    /** Home-bound: ticks from setting off to its call (it may still have its mouth full). */
    private int callAt;
    /** Beside another: the side of it that it flies on (1: its right), ticks into rolling over it, and how it lay to it as that began. */
    private int flank, rolling;
    /** How fast the other turns, evened out, in radians a tick. */
    private double turning;
    private double fromAcross, fromAlong, fromUp;
    /** Who flies beside it and is looking across at it, until when. */
    @Nullable private SkyDragon beside;
    private int besideUntil;
    /** Who has caught its eye from its perch. */
    @Nullable private Player noticed;
    @Nullable private Vec3 perch;
    private Vec3 lastAt = Vec3.ZERO;
    @Nullable private LivingEntity quarry;
    @Nullable private Player watched;
    /** The player it has come down beside to sniff at; where a player it minds stood last, and for how long they have kept still. */
    @Nullable private Player visiting;
    @Nullable private Vec3 stoodAt;
    private int stillFor;
    /** Ticks it has sat on this perch before what it is doing there now. */
    private int rubbed, scraped;
    /** The skyfish it is after or has in its jaws, and the dragon it flies beside. */
    @Nullable private LivingEntity prey;
    @Nullable private SkyDragon partner;

    public SkyDragon(EntityType<? extends SkyDragon> type, Level level) {
        super(type, level);
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(SkyLifeConfig.health());
        setHealth(getMaxHealth());
        xpReward = SkyLifeConfig.xp();
        refreshDimensions(); // the type is the Eyrie dragon's box, drawn at its scale (as a young dragon's)
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 80.0).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FLYING_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 64.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(MODE, SOARING);
        b.define(SCALE, (float) SkyLifeConfig.scale());
        b.define(GATHERING, Gathering.NONE);
        b.define(WATCHING, io.github.rowena151.endoverhaul.dragon.Gaze.NOTHING);
        b.define(MANNER, EASY);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SCALE.equals(key)) refreshDimensions();
        if (GATHERING.equals(key)) gatherSince = tickCount;
        if (MODE.equals(key) && level().isClientSide) turnedTo(mode());
    }

    /** Client: how far it is into gathering a breath or a stoop, 0 to 1. */
    public float gathered(float partialTick) {
        return Gathering.far(entityData.get(GATHERING), tickCount - gatherSince + partialTick);
    }

    /** Its size as a share of the Eyrie dragon (its model and its box). */
    public float renderScale() {
        return entityData.get(SCALE);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return super.getDefaultDimensions(pose).scale(entityData == null ? (float) SkyLifeConfig.scale() : renderScale());
    }

    public int mode() {
        return entityData.get(MODE);
    }

    /** Sitting on its perch, awake or asleep. */
    public boolean isPerched() {
        return mode() == PERCHED || mode() == ASLEEP;
    }

    /** Whether it stands over someone with its wings up, about to go (both sides). */
    public boolean isWarning() {
        return entityData.get(MANNER) == WARNS;
    }

    /** Whether it lies asleep with its head up at someone near (both sides). */
    public boolean halfWakes() {
        return mode() == ASLEEP && entityData.get(MANNER) == HALF_WAKES;
    }

    /** Whether it is after whoever hurt it (both sides). */
    public boolean isHunting() {
        return mode() == HUNTING || mode() == STOOPING || mode() == REARING || mode() == LABOURING;
    }

    /** Whom it hunts, or null. */
    @Nullable
    public LivingEntity quarry() {
        return quarry;
    }

    /** The middle (its top) of the island it circles. */
    public BlockPos island() {
        return island;
    }

    private void setMode(int m, int length) {
        if (mode() == LANDING && m != PERCHED && noPhysics) {
            // called off its perch on the last stretch, inside the nest's lip: up and clear of it, then solid again
            freeTicks = 30;
            climbTicks = 20;
        }
        entityData.set(MODE, m);
        entityData.set(MANNER, m == PERCHED && visiting != null ? VISITS : EASY);
        warned = composing = 0;
        modeTicks = 0;
        modeLength = length;
    }

    // ---- where it keeps to ----

    /** Whether it lives in the sky (one let go elsewhere, from a spawn egg, circles where it was). */
    private boolean ofTheSky() {
        return level().dimension() == Level.END && island.getY() >= SkyConfig.biomeBottom() - 8;
    }

    /** The Eyrie it mourns at, and the middle of its perch; null for one that goes about its own ways. */
    @Nullable
    private io.github.rowena151.endoverhaul.lattice.CellPos mourns;
    private int lowTicks, unseen;

    @Nullable
    public io.github.rowena151.endoverhaul.lattice.CellPos mourns() {
        return mourns;
    }

    /** Sets it to circle over the empty perch {@code over} of {@code cell} ({@link Mourning}). */
    public void mourn(BlockPos over, io.github.rowena151.endoverhaul.lattice.CellPos cell) {
        mourns = cell;
        unseen = 0;
        keepTo(over, 0);
        soar();
    }

    /** One tick of its circles over the empty Eyrie: now and then it comes lower and calls, and gets no answer. */
    private void mourn(ServerLevel server) {
        if (tickCount % 40 == 0) unseen = Mourning.watched(server, island) ? 0 : unseen + 1;
        // its days are over, someone sits there again, or nobody has been about for ten seconds: back up where it belongs
        if (unseen >= 5 || tickCount % 40 == 0 && !Mourning.mourned(server, mourns)) {
            mourns = null;
            keepTo(new BlockPos(island.getX(), (int) SkyHold.clampY(SkyConfig.biomeBottom() + 24), island.getZ()), 0);
            soar();
            return;
        }
        // never out where nothing ticks, to hang there: round the other way
        if (modeTicks % 20 == 0 && !server.isPositionEntityTicking(BlockPos.containing(position().add(heading().scale(28))))) clockwise = !clockwise;
        if (modeTicks % io.github.rowena151.endoverhaul.config.MourningConfig.callInterval() == io.github.rowena151.endoverhaul.config.MourningConfig.callInterval() / 2) {
            lowTicks = io.github.rowena151.endoverhaul.config.MourningConfig.lowTicks();
        }
        if (lowTicks > 0 && --lowTicks == io.github.rowena151.endoverhaul.config.MourningConfig.lowTicks() / 3) { // down there by now
            playAction("roar_air");
            if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 8.0F, 0.7F);
        }
        circle(Vec3.atBottomCenterOf(island), io.github.rowena151.endoverhaul.config.MourningConfig.radius(),
                lowTicks > 0 ? io.github.rowena151.endoverhaul.config.MourningConfig.lowHeight() : io.github.rowena151.endoverhaul.config.MourningConfig.height(), SkyLifeConfig.speed() * 0.8);
    }

    private double floor() {
        if (mourns != null) return island.getY() - 40; // down among the towers after whoever hurts it
        return ofTheSky() ? SkyConfig.biomeBottom() + 6 : island.getY() + 4;
    }

    private double ceiling() {
        return ofTheSky() ? SkyLifeConfig.flightCeiling() : Math.min(level().getMaxBuildHeight() - 8, island.getY() + 64);
    }

    /** Makes {@code at} (its middle's top) the island it circles, {@code radius} across from the middle; 0: open air. */
    public void keepTo(BlockPos at, int radius) {
        island = at.immutable();
        islandRadius = Math.max(0, radius);
    }

    /** Picks the next island to circle: any within reach of the nearest player (so it stays about them), else of itself. */
    private void nextIsland(ServerLevel level) {
        if (!SkyHold.inSky(level, position())) {
            if (islandRadius < 0) keepTo(blockPosition(), 0);
            return;
        }
        Player p = level.getNearestPlayer(this, SkyLifeConfig.despawnDistance());
        Vec3 round = p != null && SkyHold.inSky(level, p.position()) ? p.position() : position();
        BlockPos nest = ownNest(level, round);
        if (nest != null && random.nextDouble() < SkyLifeConfig.nestChance()) {
            keepTo(nest.below(), SkyLayout.NEST);
            return;
        }
        List<int[]> near = SkyLayout.landmarks(EndLattice.get(level.getServer()), SkyConfig.layout(), round.x, round.z, SkyLifeConfig.islandRange());
        if (near.isEmpty()) {
            keepTo(BlockPos.containing(round.x, SkyHold.clampY(round.y), round.z), 0);
            return;
        }
        int[] n = near.get(random.nextInt(near.size()));
        if (random.nextDouble() < SkyLifeConfig.nestChance())
            for (int[] o : near) if (o[3] == SkyLayout.NEST) n = o;
        keepTo(new BlockPos(n[0], n[1], n[2]), n[3]);
    }

    // ---- Wyrms at it over their brood (BroodWatch) ----

    /** Those at it now, how often they have come past, and until when it is left alone. */
    private final List<Mob> wyrmsAtIt = new java.util.ArrayList<>();
    private int passes;
    private long leftAloneUntil;

    public int mobbedBy() {
        wyrmsAtIt.removeIf(w -> w.isRemoved() || !w.isAlive());
        return wyrmsAtIt.size();
    }

    void mobbed(Mob by, boolean on) {
        wyrmsAtIt.remove(by);
        if (on) wyrmsAtIt.add(by);
        else if (mobbedBy() == 0) passes = 0;
    }

    /** Whether Wyrms would fly at it: about its own business, and not just driven off. */
    public boolean canBeMobbed() {
        return isAlive() && (mode() == SOARING || mode() == PERCHED || mode() == LANDING) && visiting == null && level().getGameTime() >= leftAloneUntil;
    }

    /** {@code by} came close past its back. It ducks and growls; soon it has had enough, and goes. */
    void harried(LivingEntity by) {
        if (!(level() instanceof ServerLevel server) || !canBeMobbed()) return;
        if (++passes < io.github.rowena151.endoverhaul.config.SkyMeetingsConfig.mobPasses()) {
            if (passes % 3 == 1 && !isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 4.0F, 1.15F);
            return;
        }
        passes = 0;
        leftAloneUntil = server.getGameTime() + io.github.rowena151.endoverhaul.config.SkyMeetingsConfig.mobRest();
        if (isPerched()) lift();
        Vec3 off = position().subtract(by.position()).multiply(1, 0, 1), to = position().add((off.lengthSqr() < 1e-4 ? heading() : off.normalize()).scale(io.github.rowena151.endoverhaul.config.SkyMeetingsConfig.mobDriven()));
        keepTo(BlockPos.containing(to.x, Mth.clamp(getY(), floor(), ceiling()), to.z), 0);
        climbTicks = 20;
        soar();
        playAction("roar_air");
        if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 5.0F, 1.25F);
    }

    /** Sets off on a fresh circle round its island. Public for tests. */
    public void soar() {
        circle = SkyLifeConfig.circleMin() + random.nextDouble() * (SkyLifeConfig.circleMax() - SkyLifeConfig.circleMin());
        height = SkyLifeConfig.heightMin() + random.nextDouble() * (SkyLifeConfig.heightMax() - SkyLifeConfig.heightMin());
        clockwise = random.nextBoolean();
        setMode(SOARING, between(SkyLifeConfig.soarMin(), SkyLifeConfig.soarMax()));
    }

    private int between(int lo, int hi) {
        return lo + random.nextInt(Math.max(1, hi - lo + 1));
    }

    // ---- flight ----

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean isFlying() {
        return !isPerched();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity e) {}

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
            calculateEntityAnimation(true);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 20 == 0 && !HomeTie.keep(this)) return;
        if (!(level() instanceof ServerLevel server)) return;
        if (islandRadius < 0) {
            nextIsland(server);
            soar();
        }
        // saved with its catch in its jaws: it goes on carrying it
        if (isVehicle() && mode() != FEEDING) setMode(FEEDING, SkyLifeConfig.carryTicks());
        modeTicks++;
        if (crouch > 0) { // gathering itself on the perch: it leaves the ground with its first downstroke
            if (--crouch > 0) {
                setDeltaMovement(Vec3.ZERO); // tears or water under so large a body would lift it off its perch before its wings do
                return;
            }
            setDeltaMovement(0, 0.4, 0);
            if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_FLAP.get(), 4.0F, 0.9F);
        }
        if (freeTicks > 0 && --freeTicks == 0) noPhysics = false;
        switch (mode()) {
            case ESCORTING -> escort(server);
            case LANDING -> land(server);
            case PERCHED, ASLEEP -> perched(server);
            case FEEDING -> feed(server);
            case WINGING -> wing(server);
            case HOMING -> homeward(server);
            case HUNTING, REARING, STOOPING, LABOURING -> hunt(server);
            default -> glide(server);
        }
        if (!isPerched()) unstick();
        io.github.rowena151.endoverhaul.alive.antic.GreatAntics.meet(this);
        if (tickCount % 10 == 0) look();
    }

    private void look() {
        Entity at = eyesOn();
        entityData.set(WATCHING, at == null ? io.github.rowena151.endoverhaul.dragon.Gaze.NOTHING : at.getId());
    }

    @Override
    protected net.minecraft.world.entity.ai.control.BodyRotationControl createBodyControl() {
        return io.github.rowena151.endoverhaul.dragon.Gaze.body(this);
    }

    /** What it looks at, or null (both sides). */
    @Nullable
    public Entity watching() {
        return level().getEntity(entityData.get(WATCHING));
    }

    /** Whom it hunts, visits, looks over or flies beside; at peace now one thing and now another. */
    @Nullable
    private Entity eyesOn() {
        if (io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(this) != null) return gaze.fix(null); // its own business has its eyes
        Entity minds = io.github.rowena151.endoverhaul.alive.antic.GreatAntics.minds(this);
        if (minds != null) return gaze.fix(minds);
        return switch (mode()) {
            case ASLEEP, STOOPING -> gaze.fix(null);
            case HUNTING, REARING, LABOURING -> gaze.fix(quarry);
            case ESCORTING -> gaze.fix(watched);
            case FEEDING -> gaze.fix(isVehicle() || overNow() ? null : prey);
            // its head is turned by the roll itself while that lasts
            case WINGING -> gaze.fix(rolling > 0 || !talking() ? null : partner);
            case SOARING -> beside != null && tickCount < besideUntil && beside.isAlive() ? gaze.fix(beside) : gaze.glance(this, io.github.rowena151.endoverhaul.config.DragonMoodConfig.WATCH.get(), 10);
            case PERCHED -> visiting != null ? gaze.fix(visiting) : noticed != null ? gaze.fix(noticed) : gaze.glance(this, io.github.rowena151.endoverhaul.config.DragonMoodConfig.WATCH.get(), 10);
            default -> gaze.glance(this, io.github.rowena151.endoverhaul.config.DragonMoodConfig.WATCH.get(), 10);
        };
    }

    private void glide(ServerLevel server) {
        if (mourns != null) {
            mourn(server);
            return;
        }
        if (modeTicks >= modeLength) {
            if (random.nextDouble() < SkyLifeConfig.feedChance() && goFeed(server)) return;
            if (random.nextDouble() < SkyLifeConfig.pairChance() && pairUp(server)) return;
            if (random.nextDouble() < SkyLifeConfig.homeChance() && goHome(server)) return;
            double roll = random.nextDouble();
            if (roll < (moultHere(server) != null ? SkyMoultConfig.perchChance() : SkyLifeConfig.perchChance()) && comeDown(server)) return;
            if (roll >= 1 - SkyLifeConfig.escortChance() && server.getNearestPlayer(getX(), getY(), getZ(), SkyLifeConfig.escortRange(), SkyDragon::seen) instanceof Player p
                    && SkyHold.inSky(server, p.position()) == ofTheSky()) {
                lookOver(p);
                return;
            }
            nextIsland(server);
            soar();
        }
        turnBack(server);
        circle(Vec3.atBottomCenterOf(island), circle, height, SkyLifeConfig.speed());
    }

    /**
     * Never out where nothing ticks (it would hang there, frozen, at the edge of sight): when that lies ahead it makes for
     * a circle round the nearest player. Whether it did.
     */
    private boolean turnBack(ServerLevel server) {
        if (modeTicks % 10 != 0 || server.isPositionEntityTicking(BlockPos.containing(position().add(heading().scale(32))))
                || !(server.getNearestPlayer(this, SkyLifeConfig.despawnDistance()) instanceof Player p)) return false;
        keepTo(BlockPos.containing(p.getX(), Mth.clamp(p.getY(), floor(), ceiling()), p.getZ()), 0);
        circle = SkyLifeConfig.circleMin();
        return true;
    }

    /** Leaves a chase or a partner at the edge of what ticks. */
    private boolean calledBack(ServerLevel server) {
        if (!turnBack(server)) return false;
        prey = null;
        partner = null;
        soar();
        circle = SkyLifeConfig.circleMin();
        return true;
    }

    private static boolean seen(Entity e) {
        return e instanceof Player p && !p.isSpectator() && p.isAlive();
    }

    /** Goes to look {@code p} over: circles them a while. */
    public void lookOver(Player p) {
        watched = p;
        stoodAt = null;
        stillFor = 0;
        clockwise = random.nextBoolean();
        setMode(ESCORTING, SkyLifeConfig.escortTicks());
        playAction("roar_air");
        if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 5.0F, 1.1F);
    }

    private void escort(ServerLevel server) {
        Player p = watched;
        if (p == null || modeTicks >= modeLength || !seen(p) || p.level() != level() || distanceToSqr(p) > Mth.square(SkyLifeConfig.escortRange() * 1.5)
                || p.getY() < floor() - 40) {
            boolean seenEnough = p != null && modeTicks >= modeLength;
            watched = null;
            if (seenEnough && SkyLifeConfig.homeChance() > 0 && goHome(server)) return;
            nextIsland(server);
            soar();
            return;
        }
        if (modeTicks % STEP == 0) {
            stillFor = strode(p) <= SkyLifeConfig.visitMove() && p.onGround() ? stillFor + STEP : 0;
            if (SkyLifeConfig.visitStill() > 0 && stillFor >= SkyLifeConfig.visitStill() && visit(server, p)) return;
        }
        circle(p.position(), SkyLifeConfig.escortRadius(), SkyLifeConfig.escortHeight(), SkyLifeConfig.speed());
    }

    /** How far {@code p} went since it last looked, {@link #STEP} ticks ago. */
    private double strode(Player p) {
        double went = stoodAt == null ? 0 : p.position().distanceTo(stoodAt);
        stoodAt = p.position();
        return went;
    }

    /** Comes down beside {@code p}, who has stood still for it, if there is level ground there. Public for tests. */
    public boolean visit(ServerLevel server, Player p) {
        double off = getBbWidth() / 2 + SkyLifeConfig.visitDistance(), a = Math.atan2(getZ() - p.getZ(), getX() - p.getX());
        for (int i = 0; i < 8; i++) {
            double b = a + (i + 1) / 2 * (i % 2 == 0 ? 1 : -1) * Math.PI / 4; // its own side of them first
            Vec3 at = sitAt(server, Mth.floor(p.getX() + Math.cos(b) * off), Mth.floor(p.getZ() + Math.sin(b) * off), p.getBlockY(), 3);
            if (at == null) continue;
            perch = at;
            watched = null;
            visiting = p;
            stoodAt = null;
            setMode(LANDING, 600);
            return true;
        }
        stillFor = 0;
        return false;
    }

    /** Beside a player it has come down to: it turns its head to them and sniffs. Whoever moves off or at it in a hurry sends it up. Whether it stays. */
    private boolean sniff() {
        Player p = visiting;
        if (p == null) return false;
        if (!seen(p) || p.level() != level() || distanceTo(p) > getBbWidth() + 12 || modeTicks % STEP == 0 && strode(p) > SkyLifeConfig.visitStartle()
                || modeTicks >= SkyLifeConfig.visitTicks()) return false;
        face(p.position().subtract(position()), 2.5F);
        if (modeTicks == 55) playAction("sniff"); // once it has folded its wings
        if ((modeTicks == 70 || modeTicks == 120) && !isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 1.5F, 1.5F);
        return true;
    }

    /** Flies a circle of {@code r} round {@code c}, {@code up} over it: always for the point a little ahead of it on that circle. */
    private void circle(Vec3 c, double r, double up, double speed) {
        double a = Math.atan2(getZ() - c.z, getX() - c.x) + (clockwise ? 1 : -1) * Math.min(1.2, 14 / r);
        double ty = Mth.clamp(c.y + up, floor(), ceiling());
        // a long slant to its height, never a dive (that would aim it at the island it circles)
        Vec3 to = new Vec3(c.x + Math.cos(a) * r - getX(), Mth.clamp((ty - getY()) * 0.4, -5, 6), c.z + Math.sin(a) * r - getZ());
        steer(to.lengthSqr() < 1.0e-4 ? Vec3.ZERO : to.normalize().scale(speed), 0.06, true);
    }

    private Vec3 heading() {
        Vec3 v = getDeltaMovement();
        return v.lengthSqr() < 1.0e-4 ? Vec3.directionFromRotation(0, getYRot()) : v.normalize();
    }

    /**
     * Eases its motion toward {@code want} and turns it to face where it goes. When {@code wary}, land ahead sends it up
     * and over (or round, under the ceiling).
     */
    private void steer(Vec3 want, double ease, boolean wary) {
        double speed = want.length();
        if (wary && speed > 1.0e-3) {
            if (horizontalCollision) climbTicks = 14;
            else if (tickCount % 3 == 0 && landAhead(want.scale(1 / speed))) {
                Vec3 flat = new Vec3(want.x, 0, want.z);
                // clear once it levels out: no need to climb
                if (want.y < -0.05 * speed && flat.lengthSqr() > 1.0e-4 && !landAhead(flat.normalize())) levelTicks = 14;
                else climbTicks = 14;
            }
            if (levelTicks > 0) {
                levelTicks--;
                want = new Vec3(want.x, Math.max(0, want.y), want.z);
            }
            if (climbTicks > 0) {
                climbTicks--;
                if (getY() < ceiling() - 2) want = new Vec3(want.x * 0.3, speed * 0.9, want.z * 0.3);
                else want = new Vec3(-want.z, 0, want.x);
            }
        }
        if (getY() < floor() && want.y < 0 && wary) want = new Vec3(want.x, speed * 0.3, want.z);
        Vec3 v = getDeltaMovement().scale(1 - ease).add(want.scale(ease));
        setDeltaMovement(v);
        if (v.horizontalDistanceSqr() > 1.0e-4) face(v, 6.0F);
    }

    private void face(Vec3 dir, float turn) {
        float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(Mth.approachDegrees(getYRot(), yaw, turn));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    /** Whether land lies ahead along {@code dir}, seen from its middle and from either side of its belly. */
    private boolean landAhead(Vec3 dir) {
        double w = getBbWidth() * 0.5;
        Vec3 mid = position().add(0, getBbHeight() * 0.5, 0), side = new Vec3(-dir.z, 0, dir.x).scale(w), go = dir.scale(w + 16);
        return blocked(mid, mid.add(go)) || blocked(position().add(side), position().add(side).add(go)) || blocked(position().subtract(side), position().subtract(side).add(go));
    }

    private boolean blocked(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
    }

    /** Wedged against land for three seconds, it passes through it, climbing, rather than hang there. */
    private void unstick() {
        // xo is this tick's own start here (it moves after this), so it keeps where it was last tick itself
        Vec3 at = position();
        stuckTicks = at.distanceToSqr(lastAt) < 0.0025 ? stuckTicks + 1 : 0;
        lastAt = at;
        if (stuckTicks < 60) return;
        stuckTicks = 0;
        noPhysics = true;
        freeTicks = 40;
        climbTicks = 40;
        if (mode() == LANDING) {
            visiting = null;
            soar();
        }
    }

    // ---- the perch ----

    /** Turns for a perch on its island, if there is one there that holds it. Public for tests. */
    public boolean comeDown(ServerLevel server) {
        perch = findPerch(server);
        if (perch == null) return false;
        setMode(LANDING, 600);
        return true;
    }

    /** A spot on its island level and wide enough to sit on (a nest, radius {@link SkyLayout#NEST}, as it is), in loaded chunks; or null. */
    @Nullable
    private Vec3 findPerch(ServerLevel server) {
        if (islandRadius == 0 || !server.hasChunkAt(island)) return null;
        if (islandRadius == SkyLayout.NEST) {
            Vec3 nest = Vec3.atBottomCenterOf(island.above());
            return taken(server, nest) ? null : nest;
        }
        for (int i = 0; i < 16; i++) {
            double a = random.nextDouble() * Math.PI * 2, d = Math.sqrt(random.nextDouble()) * islandRadius * 0.8;
            int x = Mth.floor(island.getX() + Math.cos(a) * d), z = Mth.floor(island.getZ() + Math.sin(a) * d);
            Vec3 at = sitAt(server, x, z, island.getY(), 12);
            if (at != null) return at;
        }
        return null;
    }

    /** The ground at x, z, if it is loaded, within {@code off} of {@code height}, and level, dry and clear enough to sit on; or null. */
    @Nullable
    private Vec3 sitAt(ServerLevel server, int x, int z, int height, int off) {
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int[] o : FEET) {
            if (!server.hasChunk((x + o[0]) >> 4, (z + o[1]) >> 4)) return null;
            int y = server.getHeight(Heightmap.Types.MOTION_BLOCKING, x + o[0], z + o[1]);
            lo = Math.min(lo, y);
            hi = Math.max(hi, y);
        }
        if (hi - lo > 1 || Math.abs(hi - height) > off || !server.getFluidState(new BlockPos(x, hi - 1, z)).isEmpty()) return null;
        Vec3 at = new Vec3(x + 0.5, hi, z + 0.5);
        return server.noCollision(this, getDimensions(getPose()).makeBoundingBox(at).deflate(0.5, 0, 0.5).setMinY(at.y + 1)) && !taken(server, at) ? at : null;
    }

    /** Whether another sky dragon sits at {@code at}, or is coming down there. */
    private boolean taken(ServerLevel server, Vec3 at) {
        double w = getBbWidth();
        return !server.getEntitiesOfClass(SkyDragon.class, net.minecraft.world.phys.AABB.ofSize(at, 128, 128, 128),
                d -> d != this && d.perch != null && d.perch.distanceToSqr(at) < w * w).isEmpty();
    }

    private static final int[][] FEET = {{0, 0}, {3, 0}, {-3, 0}, {0, 3}, {0, -3}};

    private void land(ServerLevel server) {
        if (perch == null || modeTicks >= modeLength) {
            visiting = null;
            soar();
            return;
        }
        if (visiting != null && (!seen(visiting) || visiting.level() != level() || visiting.position().distanceTo(perch) > getBbWidth() + 4)) {
            visiting = null; // whoever it was coming down to has gone
            soar();
            return;
        }
        Vec3 to = perch.subtract(position());
        double out = to.horizontalDistance();
        if (to.lengthSqr() < 1.5) {
            settle();
            return;
        }
        // in over it first, then down
        double approach = Mth.clamp((out - 2) * 0.6, 0, 14);
        Vec3 aim = to.add(0, approach, 0);
        double speed = SkyLifeConfig.speed() * Mth.clamp(aim.length() / 14, 0.25, 1);
        steer(aim.normalize().scale(speed), 0.12, out > 14);
        if (out < 6) noPhysics = true; // the lip of a nest or a ridge never holds it off its perch
    }

    /** Sits down on its perch. */
    private void settle() {
        moveTo(perch.x, perch.y, perch.z, getYRot(), 0);
        setDeltaMovement(Vec3.ZERO);
        noPhysics = false;
        setMode(PERCHED, between(SkyLifeConfig.perchMin(), SkyLifeConfig.perchMax()));
        composing = LANDS;
        drowsy = visiting == null && random.nextDouble() < SkyLifeConfig.sleepChance();
    }

    private void perched(ServerLevel server) {
        setDeltaMovement(Vec3.ZERO);
        if (perch == null) perch = position();
        if (distanceToSqr(perch) > 0.01) moveTo(perch.x, perch.y, perch.z, getYRot(), 0);
        if (visiting != null) {
            if (!sniff()) rise(server);
            return;
        }
        rub(server);
        if (composing > 0) { // still folding its wings, or getting up: it minds nobody yet
            composing--;
            return;
        }
        Player near = warned > 0 || modeTicks % 10 == 0 ? within(server, SkyLifeConfig.waryDistance()) : null;
        if (warned > 0 && near == null) { // they thought better of it
            warned = 0;
            entityData.set(MANNER, EASY);
            return;
        }
        if (mode() == PERCHED && near != null && warned < SkyLifeConfig.warnTicks()) {
            if (warned++ == 0) { // wings up over its back, and its beak clapping
                io.github.rowena151.endoverhaul.alive.antic.GreatPastimes.drop(this);
                entityData.set(MANNER, WARNS);
                noticed = near;
                drowsy = false;
                if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 4.0F, 1.0F);
            }
            return;
        }
        if (mode() == ASLEEP && modeTicks % 20 == 0) entityData.set(MANNER, within(server, SkyLifeConfig.noticeDistance()) != null ? HALF_WAKES : EASY);
        if (near == null && mode() == PERCHED && modeTicks % 10 == 0) {
            Player p = within(server, SkyLifeConfig.noticeDistance());
            if (p != null && noticed == null) io.github.rowena151.endoverhaul.alive.antic.GreatPastimes.drop(this); // its eyes are for whoever comes
            if (p != null && noticed == null && !isSilent() && server.getGameTime() >= growlAgain) {
                playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 3.0F, 0.75F);
                growlAgain = server.getGameTime() + 400;
            }
            noticed = p;
            if (p != null) drowsy = false; // no sleep with someone about
        }
        if (near == null && modeTicks < modeLength) {
            // it looks about a while before it curls up
            if (drowsy && mode() == PERCHED && modeTicks > 100) curlUp();
            return;
        }
        if (mode() == ASLEEP) { // it wakes and lifts its head before it goes; a player come near it goes to look over from there
            rubbed += modeTicks;
            boolean half = entityData.get(MANNER) == HALF_WAKES;
            setMode(PERCHED, 80);
            composing = half ? WAKES - 26 : WAKES; // half awake its head is up already
            if (near != null && !isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 3.0F, 0.8F);
            return;
        }
        rise(server);
        if (near != null) lookOver(near);
    }

    /** The nearest player within {@code r} of its side; one who sneaks counts from nearer only. */
    @Nullable
    private Player within(ServerLevel server, double r) {
        double side = getBbWidth() / 2, sneak = io.github.rowena151.endoverhaul.config.DragonMoodConfig.SNEAK.get();
        return r <= 0 ? null : server.getNearestPlayer(getX(), getY(), getZ(), side + r, e -> seen(e) && (!e.isShiftKeyDown() || distanceTo(e) <= side + r * sneak));
    }

    /** Curls up asleep where it sits. Public for the tour. */
    public void curlUp() {
        drowsy = false;
        rubbed += modeTicks;
        setMode(ASLEEP, SkyLifeConfig.sleepTicks());
    }

    /** Leaves its perch, now and then with a scale shed on it. Public for tests. */
    public void rise(ServerLevel server) {
        if (isPerched() && visiting == null) { // a visit is no way to farm them
            SkyMoult.Moult moult = moultHere(server);
            boolean moulted = moult != null && modeTicks + rubbed >= SkyMoultConfig.rubTicks(); // called off early, it keeps its skin
            double chance;
            if (moulted) chance = scraped >= SkyMoultConfig.rubTicks() ? RaspConfig.groomedShed() : SkyMoultConfig.shedChance();
            else if (!atHome()) chance = SkyLifeConfig.shedChance();
            else chance = warned > 0 || modeTicks < modeLength ? 0 : SkyLifeConfig.homeShed(); // it always comes home again: sending it up is no way to farm it
            if (random.nextDouble() < chance) shed(server);
            if (moulted) moult(server, moult);
        }
        lift();
    }

    /** Up off its perch, whatever it leaves there. */
    private void lift() {
        rubbed = scraped = 0;
        perch = null;
        visiting = null;
        noticed = null;
        crouch = CROUCH;
        noPhysics = true; // clear of the nest's lip
        freeTicks = 30;
        climbTicks = 20;
        soar();
    }

    /** The Moult it is in ({@link SkyMoult}), or null. */
    @Nullable
    private SkyMoult.Moult moultHere(ServerLevel server) {
        return !SkyHold.inSky(server, position()) ? null : SkyMoult.at(EndLattice.get(server.getServer()), SkyConfig.layout(), getX(), getZ(), 0);
    }

    /** A Rasp's work at its loose skin: worth {@code ticks} of its own rubbing. Once it is worth a whole moult, a scale is sure to come away with the skin. */
    public void groomed(int ticks) {
        if (!isPerched()) return;
        rubbed += ticks;
        scraped += ticks;
    }

    /** On a perch in a Moult it rubs its old skin off: dry flakes come away and drift down the wind. */
    private void rub(ServerLevel server) {
        if (modeTicks % 20 != 5 || moultHere(server) == null) return;
        double w = getBbWidth() * 0.5;
        server.sendParticles(ModWeather.SLOUGH_FLAKE.get(), getX(), getY() + getBbHeight() * 0.5, getZ(), 10, w, getBbHeight() * 0.3, w, 0.02);
        if (modeTicks % 80 == 5 && !isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_MOULT.get(), 2.5F, 0.9F + random.nextFloat() * 0.2F);
    }

    /**
     * It leaves its old skin behind: new slough hangs wherever the Moult's skins have been cut away near its perch, the nearest
     * first, as far as one skin goes ({@code moult.skinRenewBlocks}). Only ever fills air. How many blocks it hung. Public for tests.
     */
    public int moult(ServerLevel server, SkyMoult.Moult moult) {
        int reach = SkyMoultConfig.renewReach(), most = SkyMoultConfig.renewBlocks(), hung = 0;
        BlockPos at = blockPosition();
        server.sendParticles(ModWeather.SLOUGH_FLAKE.get(), getX(), getY() + 2, getZ(), 60, getBbWidth(), 2, getBbWidth(), 0.06);
        if (most <= 0 || reach <= 0 || !net.neoforged.neoforge.event.EventHooks.canEntityGrief(server, this)) return 0;
        List<BlockPos> gone = new java.util.ArrayList<>();
        for (int cx = (at.getX() - reach) >> 4; cx <= (at.getX() + reach) >> 4; cx++)
            for (int cz = (at.getZ() - reach) >> 4; cz <= (at.getZ() + reach) >> 4; cz++) {
                if (!server.hasChunk(cx, cz)) continue;
                for (int[] b : moult.skins(cx << 4, cz << 4)) {
                    BlockPos p = new BlockPos(b[0], b[1], b[2]);
                    if (p.distSqr(at) <= (double) reach * reach && server.isEmptyBlock(p)) gone.add(p);
                }
            }
        gone.sort(java.util.Comparator.comparingDouble(p -> p.distSqr(at)));
        BlockState skin = io.github.rowena151.endoverhaul.registry.ModMoult.DRAGON_SLOUGH.get().defaultBlockState();
        for (BlockPos p : gone) {
            if (hung >= most) break;
            if (!server.getEntities((Entity) null, new net.minecraft.world.phys.AABB(p), e -> e instanceof LivingEntity).isEmpty()) continue; // never round somebody
            if (server.setBlock(p, skin, 3)) hung++;
        }
        return hung;
    }

    /** Leaves one Dragon Scale where it is. */
    public void shed(ServerLevel server) {
        var item = new ItemEntity(server, getX(), getY() + 0.5, getZ(), new ItemStack(ModItems.DRAGON_SCALE.get()), 0, 0.1, 0);
        item.setDefaultPickUpDelay();
        server.addFreshEntity(item);
    }

    // ---- its prey ----

    /** Goes after a skyfish ({@code endoverhaul:sky_prey}) in reach, if it sees one. Public for tests. */
    public boolean goFeed(ServerLevel server) {
        double r = SkyLifeConfig.feedRange();
        LivingEntity found = null;
        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r), this::isPrey))
            if ((found == null || distanceToSqr(e) < distanceToSqr(found)) && hasLineOfSight(e)) found = e;
        if (found == null) return false;
        prey = found;
        nearest = Double.MAX_VALUE;
        farthest = 0;
        gaped = false;
        Vec3 to = found.position().subtract(position());
        tips = to.y < -TIPS;
        // from near by it has less time to look, or it would be past it
        marking = !tips ? 0 : (int) Math.max(1, Math.min(SkyLifeConfig.markTicks(), (to.horizontalDistance() - getBbWidth()) / (SkyLifeConfig.speed() * MARK_PACE)));
        setMode(FEEDING, SkyLifeConfig.feedTicks() + marking);
        if (marking > 6) playAction("mark_" + sideOf(to));
        look();
        return true;
    }

    /** Blocks a fish must be below it for it to roll over into its stoop, and the share of its speed it keeps while it marks one. */
    private static final double TIPS = 4, MARK_PACE = 0.6;
    /** Ticks its roll into the stoop lasts (tip_left), those of them it still floats, and from its jaws opening to their closing on something (gape). */
    private static final int TIP = 24, FLOATS = 7, GAPES = 9;
    /**
     * Ticks from the start of toss_gulp to when its catch leaves its jaws, is back in them, and is gone down its throat
     * (scripts/models/veil_hunt_antics.py); and how long it hangs on opened wings after the snatch.
     */
    public static final int RELEASE = 13, CAUGHT = 27, GONE = 36;
    private static final int PULLS_OUT = 24;

    /** The side of it on which {@code to} lies. */
    private String sideOf(Vec3 to) {
        Vec3 h = Vec3.directionFromRotation(0, getYRot());
        return h.x * to.z - h.z * to.x > 0 ? "right" : "left";
    }

    /** In the middle of its roll into a stoop. */
    private boolean overNow() {
        return tips && modeTicks >= marking && modeTicks < marking + TIP;
    }

    /** Ticks since it began to toss up its catch, or below zero. Public for tests. */
    public int tossing() {
        return mode() == FEEDING && isVehicle() && modeLength >= GONE ? modeTicks - (modeLength - GONE) : -1;
    }

    private boolean isPrey(LivingEntity e) {
        return e.isAlive() && e.getType().is(PREY) && !e.isPassenger() && !e.hasCustomName() && !(e instanceof Mob m && m.isPersistenceRequired());
    }

    /** Down on the school in one long stoop; a catch it carries off in its jaws and eats on the wing. One pass: what gets away, gets away. */
    private void feed(ServerLevel server) {
        if (getFirstPassenger() instanceof LivingEntity caught) {
            if (modeTicks >= modeLength) {
                swallow(server, caught);
                if (SkyLifeConfig.homeChance() > 0 && goHome(server)) {
                    callAt = 50; // once it has it down
                    return;
                }
                nextIsland(server);
                soar();
            } else if (modeTicks < PULLS_OUT) { // out of its fall, on wings thrown open
                Vec3 h = heading();
                steer(new Vec3(h.x, 0, h.z).normalize().scale(SkyLifeConfig.speed()).add(0, SkyLifeConfig.speed() * 0.5, 0), 0.11, true);
            } else {
                int t = tossing();
                if (t == 0) playAction("toss_gulp");
                if (t == CAUGHT && !isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_EAT.get(), 3.0F, 0.75F);
                turnBack(server);
                circle(Vec3.atBottomCenterOf(island), circle, height, SkyLifeConfig.speed());
            }
            return;
        }
        if (calledBack(server)) return;
        if (prey == null || !isPrey(prey) || modeTicks >= modeLength || horizontalCollision || prey.getY() < floor()) {
            leaveOff(server);
            return;
        }
        if (modeTicks < marking + (tips ? FLOATS : 0)) { // slow and level, its eyes on it; the roll lifts it a little first
            Vec3 flat = prey.position().subtract(position()).multiply(1, 0, 1);
            boolean over = modeTicks >= marking;
            if (modeTicks == marking) {
                playAction("tip_" + sideOf(flat));
                look();
                if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_FLAP.get(), 3.0F, 1.25F);
            }
            steer((flat.lengthSqr() < 1 ? heading() : flat.normalize()).scale(SkyLifeConfig.speed() * MARK_PACE).add(0, over ? 0.12 : 0, 0), 0.09, true);
            return;
        }
        if (tips && modeTicks == marking + TIP) look();
        Vec3 to = prey.position().subtract(mouth());
        nearest = Math.min(nearest, to.length());
        if (nearest == to.length() || farthest == 0) farthest = Math.max(farthest, nearest);
        if (nearest < SkyLifeConfig.snapDistance() && farthest > nearest + 4 && to.length() > nearest + 2) { // past it: its jaws shut on nothing
            misses++; // it had been closing in on it
            snap();
            leaveOff(server);
            return;
        }
        if (prey instanceof Skyfish f && f.sheltered() && to.length() < io.github.rowena151.endoverhaul.config.SkyMeetingsConfig.shyDistance()) { // in among a giant's tendrils: not there
            misses++;
            snap();
            f.shelter().stirred();
            leaveOff(server);
            return;
        }
        if (!gaped && to.length() - 3 < getDeltaMovement().length() * GAPES) {
            gaped = true;
            playAction("gape");
        }
        if (to.lengthSqr() < 9) {
            if (!prey.startRiding(this, true)) {
                leaveOff(server);
                return;
            }
            prey = null;
            setMode(FEEDING, SkyLifeConfig.carryTicks());
            playAction("snatch");
            look();
            Vec3 at = mouth();
            server.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 14, 0.8, 0.6, 0.8, 0.06);
            if (!isSilent()) {
                playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_EAT.get(), 3.0F, 0.6F);
                playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_FLAP.get(), 5.0F, 0.75F);
            }
            return;
        }
        boolean close = to.lengthSqr() < 40 * 40;
        steer(to.normalize().scale(close ? SkyLifeConfig.stoopSpeed() : SkyLifeConfig.huntSpeed()), close ? 0.14 : 0.08, to.lengthSqr() > 20 * 20);
    }

    private int misses;

    /** Tests: how often its jaws have shut on nothing. */
    public int missesForTests() {
        return misses;
    }

    public double jawsFrom(Entity e) {
        return mouth().distanceTo(e.position());
    }

    /** Tests: it sits down where it is, for long. */
    public void sitForTests() {
        perch = position();
        setMode(PERCHED, 4000);
        drowsy = false;
    }

    private void snap() {
        playAction("spit"); // its jaws snap to
        if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_EAT.get(), 3.0F, 0.6F);
    }

    private void leaveOff(ServerLevel server) {
        prey = null;
        climbTicks = 20;
        nextIsland(server);
        soar();
    }

    private void swallow(ServerLevel server, LivingEntity caught) {
        caught.stopRiding();
        caught.discard();
        if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_EAT.get(), 3.0F, 0.7F);
    }

    /** Where its jaws are in flight. */
    private Vec3 mouth() {
        return position().add(Vec3.directionFromRotation(0, getYRot()).scale(getBbWidth() * 0.9)).add(0, getBbHeight() * 0.45, 0);
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return getPassengers().isEmpty() && e.getType().is(PREY);
    }

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        Vec3 at = mouth();
        move.accept(rider, at.x, at.y - rider.getBbHeight() * 0.5, at.z);
        rider.setYRot(getYRot()); // CatchLayer turns it crosswise
        rider.setYBodyRot(rider.getYRot());
        rider.setYHeadRot(rider.getYRot());
    }

    /** A catch steers nothing. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    // ---- two together ----

    /** Falls in beside another dragon that is circling near, if one is. Public for tests. */
    public boolean pairUp(ServerLevel server) {
        var near = server.getEntitiesOfClass(SkyDragon.class, getBoundingBox().inflate(SkyLifeConfig.pairRange()), d -> d != this && d.isAlive());
        SkyDragon o = near.stream().filter(d -> d.mode() == SOARING && d.partner == null && near.stream().noneMatch(q -> q.partner == d)).min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (o == null) return false;
        partner = o;
        led = o.led = false;
        o.modeLength = Math.max(o.modeLength, o.modeTicks + SkyLifeConfig.pairTicks());
        setMode(WINGING, SkyLifeConfig.pairTicks());
        if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 4.0F, 1.2F);
        return true;
    }

    /** Ticks before they change places that it dips a wing to the other, how long the other takes to answer, and how long they look at each other before and after. */
    private static final int DIPS = 84, ANSWERS = 26, LOOKS = 60;
    /** Ticks it takes to roll over the other (over_left), and those it waits at most to be in its place for it. */
    private static final int OVER = 90, WAITS = 60;

    /** The tick of its turn beside the other in which it sets about taking the lead, or (having led) in which they have a word once more. */
    private int turnAt() {
        return modeLength / 2;
    }

    /** Whether they are looking across at each other. */
    private boolean talking() {
        int t = modeTicks - (turnAt() - DIPS);
        return t > -LOOKS && t < DIPS + (led ? 0 : OVER);
    }

    /**
     * Off the other's shoulder, a little over it, with room between their wings. They look across at each other, it dips the
     * near wing, the other dips its own; then it rolls right over the other's back and flies on ahead of it.
     */
    private void wing(ServerLevel server) {
        SkyDragon o = partner;
        if (o == null || o.isRemoved() || !o.isAlive() || o.mode() != SOARING || modeTicks >= modeLength || distanceToSqr(o) > Mth.square(SkyLifeConfig.pairRange() * 1.5)) {
            partner = null;
            nextIsland(server);
            soar();
            return;
        }
        Vec3 h = o.heading().multiply(1, 0, 1).normalize(), side = new Vec3(-h.z, 0, h.x), off = position().subtract(o.position());
        if (modeTicks == 1) {
            flank = off.dot(side) < 0 ? -1 : 1;
            rolling = 0;
        }
        if (rolling > 0) {
            over(o, h, side, off);
            return;
        }
        if (calledBack(server)) return;
        if (talking()) {
            o.beside = this;
            o.besideUntil = o.tickCount + 12;
        }
        double gap = getBbWidth() * SkyLifeConfig.pairGap(), sway = Math.sin(modeTicks * Math.PI / 90);
        Vec3 station = side.scale(flank * gap * (1 + 0.06 * sway)).add(h.scale(-getBbWidth() * 0.6)).add(0, 1.5 + sway, 0), to = station.subtract(off);
        boolean there = to.length() < 12;
        int t = modeTicks - turnAt();
        if (t == -DIPS || t == ANSWERS - DIPS) {
            SkyDragon dips = t == -DIPS ? this : o;
            dips.playAction("dip_" + dips.sideOf((dips == this ? o : this).position().subtract(dips.position())));
            if (!isSilent()) dips.playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 3.0F, t == -DIPS ? 1.3F : 1.1F);
            look();
            o.look();
        }
        if (!led && t >= 0) {
            boolean clear = SkyLifeConfig.pairOver() > 0 && !blocked(position(), position().add(0, SkyLifeConfig.pairOver() + 8, 0)) && !landAhead(h);
            if (there && clear) {
                rolling = 1;
                fromAcross = off.dot(side);
                fromAlong = off.dot(h);
                fromUp = off.y;
                playAction("over_" + sideOf(off.reverse()));
                look();
                if (!isSilent()) {
                    playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 4.0F, 1.15F);
                    playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_FLAP.get(), 5.0F, 0.85F);
                }
                over(o, h, side, off);
                return;
            }
            if (t >= WAITS || !clear) {
                playAction("wingover"); // it peels away
                takeTheLead(o);
                return;
            }
        }
        // as fast as its place goes, which on the outside of a turn is faster than the other flies, and a little toward it
        turning = Mth.lerp(0.2, turning, Mth.clamp(Mth.wrapDegrees(o.getYRot() - o.yRotO), -3, 3) * Mth.DEG_TO_RAD);
        Vec3 pull = to.scale(0.05), v = o.getDeltaMovement().add(-station.z * turning, 0, station.x * turning).add(pull.length() > 0.6 ? pull.normalize().scale(0.6) : pull);
        double speed = Mth.clamp(v.length(), SkyLifeConfig.speed() * 0.5, SkyLifeConfig.stoopSpeed());
        steer(v.normalize().scale(speed), 0.12, true);
    }

    /** Where it is to the other {@code t} ticks into rolling over it: across (in {@code x}), up, and along. */
    private Vec3 overAt(double t) {
        double u = Mth.clamp((t - 8) / (OVER - 14), 0, 1), e = u * u * (3 - 2 * u);
        double w = getBbWidth(), up = SkyLifeConfig.pairOver() * Math.min(1, 1.3 * Math.sin(Math.PI * e));
        double out = 1.5 * Math.sin(Math.PI * Mth.clamp(t / 16, 0, 1)); // away from it first
        return new Vec3(Mth.lerp(e, fromAcross, -Math.signum(fromAcross) * w * SkyLifeConfig.pairGap() * 0.7) + Math.signum(fromAcross) * out,
                Mth.lerp(e, fromUp, 1.5) + up - out, Mth.lerp(e, fromAlong, w * 1.3));
    }

    /** Over the other's back, kept to its path so that their wings never meet, and into the lead. */
    private void over(SkyDragon o, Vec3 h, Vec3 side, Vec3 off) {
        o.beside = this;
        o.besideUntil = o.tickCount + 12;
        Vec3 now = overAt(rolling), step = overAt(rolling + 1).subtract(now), lag = now.subtract(new Vec3(off.dot(side), off.y, off.dot(h)));
        Vec3 go = step.add(lag.scale(0.15)), v = o.getDeltaMovement().add(side.scale(go.x)).add(h.scale(go.z)).add(0, go.y, 0);
        double most = SkyLifeConfig.stoopSpeed() * 1.4;
        setDeltaMovement(getDeltaMovement().lerp(v.length() > most ? v.normalize().scale(most) : v, 0.35));
        face(h.scale(1.5).add(side.scale(go.x)), 3.0F); // its nose stays by the way they fly
        if (++rolling > OVER || horizontalCollision || verticalCollision) {
            rolling = 0;
            takeTheLead(o);
        }
    }

    /** Half way through they change places: it flies on round the island, the other falls in beside it. */
    private void takeTheLead(SkyDragon o) {
        int left = modeLength - modeTicks;
        partner = null;
        led = o.led = true;
        keepTo(o.island, o.islandRadius);
        circle = o.circle;
        height = o.height;
        clockwise = o.clockwise;
        setMode(SOARING, left + 40);
        o.partner = this;
        o.setMode(WINGING, left);
    }

    // ---- home ----

    /** Where it is making for: the middle of its nest, or of the island that nest will lie on. */
    @Nullable private BlockPos homeAt;
    /** Ticks it has waited for the sky ahead to be there, and the longest it does. */
    private int held;
    private static final int HOLD = 100;

    @Nullable
    private BlockPos whereabouts(ServerLevel server) {
        var home = HomeTie.home(this);
        return home == null || !SkyHold.inSky(server, position()) ? null : io.github.rowena151.endoverhaul.home.SkyHomes.whereabouts(server, home.key);
    }

    /** Sets off for its nest, if it has one, with a call: whoever flies after it is led there. Public for tests. */
    public boolean goHome(ServerLevel server) {
        homeAt = whereabouts(server);
        if (homeAt == null) return false;
        held = 0;
        callAt = 1;
        setMode(HOMING, 2400);
        return true;
    }

    /**
     * Straight home and down onto its nest. It keeps ahead of a player who comes after it and slows for one who lags; where
     * nobody comes along it turns back at the edge of what ticks, and circles whoever stayed behind.
     */
    private void homeward(ServerLevel server) {
        if (modeTicks == callAt) {
            playAction("roar_air");
            if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 6.0F, 0.95F);
        }
        if (modeTicks % 20 == 0) homeAt = whereabouts(server); // laid by now, or on another island after all
        Player p = server.getNearestPlayer(this, SkyLifeConfig.despawnDistance());
        double behind = p == null ? 0 : Math.hypot(p.getX() - getX(), p.getZ() - getZ());
        if (homeAt == null || modeTicks >= modeLength || behind > SkyLifeConfig.homeFollow()) {
            soar();
            if (p != null) keepTo(BlockPos.containing(p.getX(), Mth.clamp(p.getY(), floor(), ceiling()), p.getZ()), 0);
            circle = SkyLifeConfig.circleMin();
            return;
        }
        if (!server.isPositionEntityTicking(BlockPos.containing(position().add(heading().scale(32))))) {
            // the sky ahead is not there yet, or nobody comes along: it wheels a while, then goes back to them
            if (++held > HOLD) calledBack(server);
            else {
                Vec3 h = heading();
                steer(new Vec3(h.x - h.z * 0.6, 0, h.z + h.x * 0.6).normalize().scale(SkyLifeConfig.speed() * 0.8), 0.06, true);
            }
            if (mode() != HOMING || held > 0 && held <= HOLD) return;
        } else if (held > 0) held--;
        double x = homeAt.getX() + 0.5 - getX(), z = homeAt.getZ() + 0.5 - getZ();
        if (x * x + z * z < 40 * 40) {
            var home = HomeTie.home(this);
            if (home != null && home.nest() != null) keepTo(home.nest().below(), SkyLayout.NEST);
            else keepTo(homeAt, 8); // its nest is not laid yet: it circles the place
            soar();
            comeDown(server);
            return;
        }
        double pace = p == null ? 0 : p.getKnownMovement().horizontalDistance();
        double speed = Mth.clamp(Math.max(pace, SkyLifeConfig.speed()) + (SkyLifeConfig.homeLead() - behind) * 0.02, SkyLifeConfig.speed() * 0.8, Math.max(SkyLifeConfig.speed(), SkyLifeConfig.homeSpeed()));
        Vec3 to = new Vec3(x, Mth.clamp((Mth.clamp(homeAt.getY() + 14, floor(), ceiling()) - getY()) * 0.4, -5, 6), z);
        // level flight first: its height comes as it goes
        steer(new Vec3(to.x, 0, to.z).normalize().scale(12).add(0, to.y, 0).normalize().scale(speed), 0.06, true);
    }

    /** Whether it sits on its own nest. */
    private boolean atHome() {
        var home = HomeTie.home(this);
        return home != null && home.nest() != null && home.nest().distToCenterSqr(position()) < 25;
    }

    // ---- the hunt ----

    /** Turns on {@code by} for {@code skyLife.dragonAngerTicks}. Public for tests. */
    public void hunt(LivingEntity by) {
        if (SkyLifeConfig.angerTicks() <= 0 || !fairGame(by)) return;
        if (isPerched() && level() instanceof ServerLevel server) rise(server);
        visiting = null;
        if (by != quarry && (inhale > 0 || mode() == REARING || mode() == STOOPING) && quarry != null && fairGame(quarry)) {
            pending = by; // the warning is on another: it finishes with them first
            angerTicks = SkyLifeConfig.angerTicks();
            return;
        }
        boolean fresh = quarry != by;
        if (!isHunting()) slipping = 0;
        ejectPassengers(); // it lets a catch go
        prey = null;
        partner = null;
        quarry = by;
        watched = null;
        angerTicks = SkyLifeConfig.angerTicks();
        if (!isHunting()) {
            spat = 0;
            again = false;
            sinceAttack = SkyLifeConfig.attackInterval() / 2;
            setMode(HUNTING, 0);
        }
        if (fresh) {
            playAction("roar_air");
            if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 6.0F, 0.9F);
        }
    }

    /** Dragonkind: caught in its breath, they are not its enemies, and it never turns on them. */
    private static boolean kin(LivingEntity e) {
        return e instanceof SkyDragon || e instanceof io.github.rowena151.endoverhaul.dragon.ClusterDragon || e instanceof io.github.rowena151.endoverhaul.young.YoungDragon
                || e instanceof io.github.rowena151.endoverhaul.entity.Wyrm || e instanceof io.github.rowena151.endoverhaul.elder.ElderWyrm;
    }

    private boolean fairGame(LivingEntity e) {
        if (e == this || kin(e) || !e.isAlive() || e.level() != level()) return false;
        return !(e instanceof Player p) || !p.isSpectator() && !p.getAbilities().instabuild && level().getDifficulty() != Difficulty.PEACEFUL;
    }

    private void hunt(ServerLevel server) {
        boolean busy = inhale > 0 || mode() == REARING || mode() == STOOPING;
        if (pending != null && (!busy || quarry == null || !fairGame(quarry))) {
            if (fairGame(pending)) {
                if (busy) rest(0); // it was after one who is gone
                quarry = pending;
            }
            pending = null;
        }
        LivingEntity t = quarry;
        // It gives up once its anger runs out, on whoever is out of its reach, and on whoever fell out of the sky.
        if (t == null || --angerTicks <= 0 || !fairGame(t) || distanceToSqr(t) > Mth.square((double) SkyLifeConfig.huntRange()) || t.getY() < floor() - 24) {
            quarry = null;
            pending = null;
            offTheMark();
            nextIsland(server);
            soar();
            return;
        }
        Vec3 mid = t.position().add(0, t.getBbHeight() * 0.5, 0);
        switch (mode()) {
            case REARING -> rear(server, t, mid);
            case STOOPING -> stoop(t);
            case LABOURING -> {
                // Spent, it hauls itself back up, slow and near: the time to strike it.
                Vec3 away = heading();
                steer(new Vec3(away.x, 0.5, away.z).normalize().scale(SkyLifeConfig.missSpeed()), 0.12, true);
                if (modeTicks >= SkyLifeConfig.missTicks()) rest(0);
            }
            default -> stalk(server, t, mid);
        }
    }

    /** Circles its quarry; when its rest is over it draws breath and spits, and after so many breaths it stoops. */
    private void stalk(ServerLevel server, LivingEntity t, Vec3 mid) {
        circle(t.position(), SkyLifeConfig.huntRadius(), SkyLifeConfig.huntHeight(), SkyLifeConfig.huntSpeed());
        if (inhale > 0) {
            if (inhale == SPIT_LEAD) playAction("spit"); // its jaws are widest as the breath leaves them
            if (--inhale == 0) {
                spit(server, mid);
                entityData.set(GATHERING, Gathering.NONE);
                spat++;
                sinceAttack = 0;
            }
            return;
        }
        if (slip(server)) return;
        if (++sinceAttack < SkyLifeConfig.attackInterval() || !hasLineOfSight(t)) return;
        boolean near = distanceToSqr(t) <= Mth.square((double) SkyLifeConfig.breathDistance()); // too near to breathe at: it stoops
        if (near || spat >= SkyLifeConfig.breathsPerStoop()) {
            setMode(REARING, 0);
            playAction("roar_air");
            if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 6.0F, 1.3F);
            entityData.set(GATHERING, Gathering.of(STOOPS, SkyLifeConfig.rearTicks(), 0));
        } else {
            inhale = SkyLifeConfig.inhaleTicks();
            if (inhale < SPIT_LEAD) playAction("spit");
            if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get(), 4.0F, 1.6F);
            entityData.set(GATHERING, Gathering.of(BREATHES, inhale, 0));
        }
    }

    /** Ticks of a roll left, ticks until it may roll again, and the way it goes. */
    private int slipping, slipRest, slips;
    private Vec3 slipTo = Vec3.ZERO;

    public int slipsForTests() {
        return slips;
    }

    /** An arrow is on its way to it: it rolls away over a wing, out of its line, now and then. True while it does. */
    private boolean slip(ServerLevel server) {
        if (slipping > 0) {
            slipping--;
            steer(slipTo, 0.4, true);
            return true;
        }
        if (slipRest > 0) slipRest--;
        if (slipRest > 0 || SkyLifeConfig.slipInterval() <= 0 || tickCount % 2 != 0) return false;
        Vec3 mid = getBoundingBox().getCenter();
        for (var arrow : server.getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, getBoundingBox().inflate(SkyLifeConfig.slipRange()), a -> a.getOwner() != this)) {
            Vec3 way = arrow.getDeltaMovement(), to = mid.subtract(arrow.position());
            if (way.lengthSqr() < 0.25 || ((io.github.rowena151.endoverhaul.mixin.ArrowGroundAccessor) arrow).endoverhaul$inGroundTime() > 0) continue; // it lies or sticks somewhere
            Vec3 past = way.subtract(getDeltaMovement()); // as it sees it come, its own flight taken off: archers lead it
            double ticks = to.dot(past) / Math.max(0.25, past.lengthSqr());
            if (ticks < 2 || to.subtract(past.scale(ticks)).length() > getBbWidth()) continue;
            // up and over on one great beat, across the arrow's line and its own: anywhere else the shot was led to
            Vec3 over = way.cross(getDeltaMovement());
            over = over.lengthSqr() < 1.0e-3 ? new Vec3(0, 1, 0) : over.scale(over.y < 0 ? -1 : 1).normalize();
            slipTo = over.scale(SkyLifeConfig.stoopSpeed() * 1.2).add(getDeltaMovement().scale(0.6));
            slipping = SkyLifeConfig.slipTicks();
            slips++;
            slipRest = SkyLifeConfig.slipInterval();
            playAction("wingover");
            if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_FLAP.get(), 5.0F, 1.2F);
            return true;
        }
        return false;
    }

    /** Hangs in the air facing its quarry, then picks the spot it will fall on: that no longer moves. */
    private void rear(ServerLevel server, LivingEntity t, Vec3 mid) {
        int left = SkyLifeConfig.rearTicks() - modeTicks;
        setDeltaMovement(getDeltaMovement().scale(0.82).add(0, 0.02, 0));
        Vec3 to = (mark == null ? mid : mark).subtract(position());
        if (to.horizontalDistanceSqr() > 1.0e-4) face(to, 12.0F);
        if (mark == null && left <= SkyLifeConfig.stoopLock()) {
            if (!hasLineOfSight(t)) { // behind something: it lets them be for now
                rest(20);
                return;
            }
            mark = mid;
        }
        if (mark != null) pressed(server);
        if (left > 0) return;
        setMode(STOOPING, 0);
        playAction("talons");
        if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_FLAP.get(), 6.0F, 0.7F);
    }

    /** Falls on its mark, claws first: whoever is still under it as it comes is struck, whoever got clear is not. */
    private void stoop(LivingEntity t) {
        if (mark == null) mark = t.position();
        if (level() instanceof ServerLevel server) pressed(server);
        // its belly just over the mark, so level ground under it never stops the stoop short
        Vec3 to = mark.subtract(position());
        var claws = getBoundingBox().inflate(1.0);
        boolean there = claws.contains(mark), struck = false;
        if (there)
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, claws.inflate(SkyLifeConfig.stoopReach(), 0, SkyLifeConfig.stoopReach()),
                    e -> (e == t || e instanceof Player) && fairGame(e)))
                if (Math.hypot(e.getX() - mark.x, e.getZ() - mark.z) <= SkyLifeConfig.stoopReach() + e.getBbWidth() / 2) {
                    e.hurt(damageSources().mobAttack(this), (float) SkyLifeConfig.damage());
                    struck = true;
                }
        if (struck) {
            slam();
            breakOff(true);
            if (mode() == HUNTING) playAction("downbeat"); // and hauls itself off them on one great beat
        } else if (there && to.length() < 3 || modeTicks > SkyLifeConfig.stoopTicks() || horizontalCollision) {
            if (there) slam();
            breakOff(false);
        }
        else steer(to.normalize().scale(SkyLifeConfig.stoopSpeed()), 0.14, false);
    }

    /** Its claws have come down on its mark: they are heard, and the ground there, if there is any, breaks. */
    private void slam() {
        if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_SLAM.get(), 5.0F, 0.95F + random.nextFloat() * 0.1F);
        if (level() instanceof ServerLevel server) io.github.rowena151.endoverhaul.fx.Stir.burst(server, mark, 0, SkyLifeConfig.stoopReach(), 2.0);
    }

    /** A stoop is over. Badly hurt it comes round for another at once; a miss leaves it labouring. */
    private void breakOff(boolean struck) {
        if (!again && getHealth() < SkyLifeConfig.furyBelow() * getMaxHealth()) {
            rest(SkyLifeConfig.attackInterval() - SkyLifeConfig.furyGap());
            again = true;
            climbTicks = 14;
            return;
        }
        spat = 0;
        again = false;
        if (struck) {
            rest(0);
            climbTicks = 20;
        } else {
            offTheMark();
            setMode(LABOURING, 0);
        }
    }

    /** Back to circling, {@code served} ticks of its rest already gone. */
    private void rest(int served) {
        offTheMark();
        sinceAttack = served;
        setMode(HUNTING, 0);
    }

    /** The wind of its fall: it beats loose ground up all about its mark, harder the nearer it is, and tears at its own wings. */
    private void pressed(ServerLevel server) {
        double off = Math.sqrt(position().distanceToSqr(mark));
        Stirred.burst(server, mark, SkyLifeConfig.stoopReach(), 5 + (int) (90 / Math.max(5.0, off)), 5);
        if (mode() == STOOPING) server.sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight() * 0.6, getZ(), 4, getBbWidth() * 0.35, 0.3, getBbWidth() * 0.35, 0.0);
    }

    /** What it was about to do is done, or will not be after all: its glow sinks and the air is still. */
    private void offTheMark() {
        entityData.set(GATHERING, Gathering.NONE);
        mark = null;
        inhale = 0;
    }

    private Vec3 throat() {
        return position().add(heading().scale(getBbWidth() * 0.6)).add(0, getBbHeight() * 0.6, 0);
    }

    @Override
    public void die(DamageSource source) {
        offTheMark();
        super.die(source);
        HomeTie.lost(this);
    }

    @Override
    public void avenge(LivingEntity by) {
        hunt(by);
        angerTicks = Math.max(angerTicks, io.github.rowena151.endoverhaul.config.HomesConfig.angerTicks());
    }

    /** The middle of its own nest, if that lies within reach of {@code round}. */
    @Nullable
    private BlockPos ownNest(ServerLevel level, Vec3 round) {
        var home = HomeTie.home(this);
        return home == null || home.nest() == null || home.nest().distToCenterSqr(round) > Mth.square((double) SkyLifeConfig.islandRange()) ? null : home.nest();
    }

    /** Its fireball: the breath it leaves is thinner than a grown dragon's and soon gone, so a small island can still be stood on. */
    private static final class Spit extends DragonFireball {
        Spit(Level level, LivingEntity owner, Vec3 dir) {
            super(level, owner, dir);
        }

        @Override
        protected void onHit(net.minecraft.world.phys.HitResult hit) {
            super.onHit(hit);
            if (!isRemoved()) return;
            for (var cloud : level().getEntitiesOfClass(net.minecraft.world.entity.AreaEffectCloud.class, getBoundingBox().inflate(6), c -> c.tickCount == 0 && c.getOwner() == getOwner())) {
                cloud.setDuration(SkyLifeConfig.breathTicks());
                cloud.setRadiusPerTick((float) (SkyLifeConfig.breathSpread() - cloud.getRadius()) / SkyLifeConfig.breathTicks());
            }
        }
    }

    /** Spits a dragon's fireball at {@code at}: breath where it lands. */
    private void spit(ServerLevel server, Vec3 at) {
        Vec3 from = position().add(0, getBbHeight() * 0.6, 0);
        Vec3 dir = at.subtract(from).normalize();
        from = from.add(dir.scale(getBbWidth() * 0.6));
        DragonFireball ball = new Spit(server, this, dir);
        ball.moveTo(from.x, from.y, from.z, 0, 0);
        server.addFreshEntity(ball);
        server.sendParticles(ParticleTypes.DRAGON_BREATH, from.x, from.y, from.z, 12, 0.3, 0.3, 0.3, 0.02);
        if (!isSilent()) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_SHOOT.get(), 4.0F, 1.1F);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL)) return false; // brushing a crag never hurts it
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAlive()) {
            playAction("hurt");
            if (source.getEntity() instanceof LivingEntity by && !(io.github.rowena151.endoverhaul.config.FrayConfig.enabled() && io.github.rowena151.endoverhaul.fray.Frays.known(by))) hunt(by); // a creature's stray shot is beneath it
            if (mode() == ASLEEP) setMode(PERCHED, 20); // nothing sleeps through that
        }
        return hurt;
    }

    /** Its own breath, and its kin's, does it no harm. */
    @Override
    public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance e) {
        return !e.is(net.minecraft.world.effect.MobEffects.HARM) && super.canBeAffected(e);
    }

    // ---- ethereal ----

    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && (isPersistenceRequired() || hasCustomName());
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !hasCustomName() && !isPersistenceRequired();
    }

    /** Seen from far off, it is kept farther out than a mob's usual 128 blocks. */
    @Override
    public void checkDespawn() {
        if (!removeWhenFarAway(0) || !(level() instanceof ServerLevel)) return;
        Player p = level().getNearestPlayer(this, -1.0);
        if (p != null && p.distanceToSqr(this) > Mth.square((double) SkyLifeConfig.despawnDistance())) discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (islandRadius >= 0) {
            tag.putLong("Island", island.asLong());
            tag.putInt("IslandRadius", islandRadius);
            if (mourns != null) tag.putLong("Mourns", mourns.key());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Island")) {
            keepTo(BlockPos.of(tag.getLong("Island")), tag.getInt("IslandRadius"));
            mourns = tag.contains("Mourns") ? io.github.rowena151.endoverhaul.lattice.CellPos.fromKey(tag.getLong("Mourns")) : null;
            soar();
        }
    }

    // ---- voice ----

    @Override
    protected SoundEvent getAmbientSound() {
        return mode() == ASLEEP || isPerched() || random.nextInt(3) > 0 ? null : io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_GROWL.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.SKY_DRAGON_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return 1.1F + random.nextFloat() * 0.15F;
    }

    @Override
    protected float getSoundVolume() {
        return 3.0F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    private static final String SLAIN = "endoverhaul_sky_dragon_slain";

    /** Whether {@code p} saw a sky dragon killed so lately that no other comes to them yet ({@code skyLife.dragonKillCooldown}). */
    public static boolean shunned(ServerLevel level, @Nullable Player p) {
        return p != null && p.getPersistentData().contains(SLAIN) && level.getGameTime() - p.getPersistentData().getLong(SLAIN) < SkyLifeConfig.killCooldown();
    }

    /** What it drops lands with the player who killed it: it dies in mid-air, and it would all fall out of the sky. */
    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        if (!(getKillCredit() instanceof Player killer) || killer.level() != level) {
            super.dropAllDeathLoot(level, source);
            return;
        }
        for (Player p : level.players())
            if (p == killer || p.distanceToSqr(this) < Mth.square((double) SkyLifeConfig.despawnDistance())) p.getPersistentData().putLong(SLAIN, level.getGameTime());
        Vec3 here = position();
        setPos(killer.position());
        super.dropAllDeathLoot(level, source);
        setPos(here);
    }

    /** Ticks it lies dying: long enough to see it fall, not vanilla's one second. */
    private static final int DEATH_TICKS = 90;

    @Override
    protected void tickDeath() {
        if (!level().isClientSide) setDeltaMovement(getDeltaMovement().scale(0.92).add(0, -0.03, 0));
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    // ---- animation ----

    /** Client: how far the model is lowered in flight (the flight clips lift the body), and its roll and pitch, eased. */
    private static final float STOOP_DROP = 1.5F;
    private float drop, dropO, roll, rollO, climb, climbO, yawO, turn, turnO;

    public float renderDrop(float partialTick) {
        return Mth.lerp(partialTick, dropO, drop);
    }

    public float renderRoll(float partialTick) {
        return Mth.lerp(partialTick, rollO, roll);
    }

    public float renderClimb(float partialTick) {
        return Mth.lerp(partialTick, climbO, climb);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        if (!isDeadOrDying()) io.github.rowena151.endoverhaul.dragon.Gaze.turn(this, entityData.get(WATCHING), yBodyRot, isPerched() ? position().add(0, io.github.rowena151.endoverhaul.dragon.Gaze.STANDING * renderScale(), 0) : mouth());
        if (Gathering.kind(entityData.get(GATHERING)) == BREATHES)
            Stirred.air(level(), throat(), heading(), 5.0, 1.1, position().subtract(xo, yo, zo), 3 + (int) (7 * gathered(0)));
        dropO = drop;
        rollO = roll;
        climbO = climb;
        turnO = turn;
        moveTick();
        var stance = stance();
        String pose = Anims.tourPose(this);
        // up with the spring of its takeoff, down in time for its feet to take the ground
        boolean standing = isPerched() || stance == DragonMotion.Stance.TAKEOFF && since < CROUCH || pose != null && standing(pose);
        // and higher in a stoop, which ends with its claws on the ground and not its belly in it
        float low = standing ? 0 : mode() == STOOPING ? STOOP_DROP : io.github.rowena151.endoverhaul.dragon.ClusterDragon.DROP;
        drop += (low - drop) * (standing ? 0.2F : 0.12F);
        float swing = tickCount < 2 ? 0 : Mth.wrapDegrees(getYRot() - yawO);
        yawO = getYRot();
        turn += (swing - turn) * 0.3F;
        // Its body leans into a turn and a climb by itself (DragonMotion): this is the rest of it.
        roll += ((standing || isDeadOrDying() ? 0 : Mth.clamp(-swing * 6, -18, 18)) - roll) * 0.1F;
        double dy = getY() - yo, flat = Math.sqrt(Mth.square(getX() - xo) + Mth.square(getZ() - zo));
        float level = stance == DragonMotion.Stance.HANG || stance == DragonMotion.Stance.TAKEOFF || stance == DragonMotion.Stance.DEATH ? 0.2F : 1;
        climb += ((standing || flat + Math.abs(dy) < 0.05 ? 0 : level * Mth.clamp((float) (Mth.atan2(dy, Math.max(flat, 0.2)) * Mth.RAD_TO_DEG) * (falling ? 0.85F : 0.45F), falling ? -60 : -30, 22)) - climb) * 0.1F;
    }

    /** Whether a clip held for the tour stands on the ground. */
    private static boolean standing(String clip) {
        return !List.of("fly", "fly_tired", "hover", "glide", "dive", "death").contains(clip.split("\\+")[0]);
    }

    /** Client: one-shots not yet drawn. */
    private final MotionCalls calls = new MotionCalls();
    /** Client: the mode of the last tick, the one before that, ticks since they changed, and whether it is falling on a fish or flaring to land. */
    private int modeWas = -1, modeBefore = -1, since;
    private boolean falling, flaring;
    /** Ticks its clips take to land, to spring up and to wake. */
    private static final int LANDS = 60, RISES = 44, WAKES = 68;

    public java.util.Queue<String> motionCalls() {
        return calls.waiting();
    }

    /** Client: the tick it began to toss up its catch. */
    private int tossedAt = Integer.MIN_VALUE / 2;

    /** Client: ticks since it began to toss up its catch, or more than it takes. */
    public float tossed(float partial) {
        return tickCount - tossedAt + partial;
    }

    private void call(String move) {
        if (move.equals("toss_gulp")) tossedAt = tickCount;
        calls.add(move, random.nextBoolean());
    }

    /** Client: its mode has just come from the server (at once, or its next frame would show the new mode as if nothing led to it). */
    private void turnedTo(int mode) {
        if (mode == modeWas) return;
        // on its way up it may turn to something else: it is still the same takeoff
        if (modeWas == PERCHED || modeWas == ASLEEP || isPerched() || !takingOff()) {
            modeBefore = modeWas;
            since = 0;
        }
        modeWas = mode;
    }

    /** Client, each tick. */
    private void moveTick() {
        calls.tick();
        since++;
        double up = getY() - yo;
        falling = mode() == FEEDING && !isVehicle() && up < (falling ? -0.05 : -0.15);
        flaring = mode() == LANDING && (flaring || Math.sqrt(Mth.square(getX() - xo) + Mth.square(getZ() - zo)) < 0.4);
    }

    private boolean takingOff() {
        return (modeBefore == PERCHED || modeBefore == ASLEEP) && !isPerched() && since < RISES;
    }

    /** What it is doing, for its body to show (client). */
    public DragonMotion.Stance stance() {
        if (isDeadOrDying()) return DragonMotion.Stance.DEATH;
        int manner = entityData.get(MANNER);
        if (mode() == ASLEEP) return manner == HALF_WAKES ? DragonMotion.Stance.REST_WATCH : DragonMotion.Stance.REST;
        if (mode() == PERCHED) {
            if (modeBefore == LANDING && since < LANDS) return DragonMotion.Stance.LAND;
            if (manner == WARNS) return DragonMotion.Stance.WARN;
            if (modeBefore == ASLEEP && since < WAKES) return DragonMotion.Stance.WAKE;
            return manner == EASY && watching() instanceof Player ? DragonMotion.Stance.ALERT : DragonMotion.Stance.PERCH;
        }
        if (mode() == STOOPING || falling) return DragonMotion.Stance.CHARGE;
        if (takingOff()) return DragonMotion.Stance.TAKEOFF;
        return mode() == REARING || flaring ? DragonMotion.Stance.HANG : DragonMotion.Stance.FLY;
    }

    /** What its body shows this frame (client). */
    public DragonMotion.Now motion(float partial) {
        double x = getX() - xo, y = getY() - yo, z = getZ() - zo;
        return new DragonMotion.Now((tickCount % 96000 + partial) / 20F, getId() * 31 + 7, stance(), (float) Math.sqrt(x * x + z * z) * 20, (float) y * 20,
                isPerched() ? 0 : Mth.lerp(partial, turnO, turn) * 20, gathered(partial), mode() == LABOURING ? 1 : 0, false, !isPerched(), (deathTime + partial) / 20F, Anims.tourPose(this));
    }

    private void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(Anims.ACTION, anim);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(MotionCalls.carrier(this, MODEL, this::call, ACTIONS));
        controllers.add(MotionCalls.manners(this, clip -> MODEL, this::call));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
