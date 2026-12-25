package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Breath;
import io.github.rowena151.endoverhaul.domain.Destabilisation;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Breath Grazer (bestiary sphere 3): a slow, open-mouthed filter feeder of an active domain. It drifts to the
 * breath clouds and feeds in them, and a feeding Grazer now and then breathes out a fresh cloud: a herd makes more
 * breath than it takes, the clearest reason to leave a dragon alive. It trails three orbs of gathered breath on
 * tethers: a player's hit pops one, which drops a Breath Gel and grows back in time (one at a time, and only where
 * the Grazer is fed); with two gone it flees, and its last orb is never taken, so harvesting does not kill it. A
 * bottle of dragon's breath or a bulb breeds them; a lead keeps them. Outside an
 * active domain or a Heart's zone they don't feed, and in a dead domain their Destabilised fate (config) kills them.
 * Ethereal: a wild one is not saved; one that was bred, fed, leashed or named is.
 */
public class BreathGrazer extends Animal implements FlyingAnimal, io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    private static final EntityDataAccessor<Boolean> DATA_FEEDING = SynchedEntityData.defineId(BreathGrazer.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FLEEING = SynchedEntityData.defineId(BreathGrazer.class, EntityDataSerializers.BOOLEAN);
    /** Each orb's growth stage (see {@link GrazerOrbs}), packed: what the client draws. */
    private static final EntityDataAccessor<Integer> DATA_ORBS = SynchedEntityData.defineId(BreathGrazer.class, EntityDataSerializers.INT);
    /** Its cosmetic colour ({@link GrazerVariants}); rolled by where it spawned, saved. */
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(BreathGrazer.class, EntityDataSerializers.INT);
    /** What its swoop is doing ({@link #MOTION_NONE} and on), for the animations. */
    private static final EntityDataAccessor<Integer> DATA_MOTION = SynchedEntityData.defineId(BreathGrazer.class, EntityDataSerializers.INT);
    /** What it is doing in a {@link GrazerPack} ({@link GrazerPack#NONE} and on). */
    private static final EntityDataAccessor<Integer> DATA_PACK = SynchedEntityData.defineId(BreathGrazer.class, EntityDataSerializers.INT);
    /** While it leads a breath in: where the air is drawn to, and the way the pack faces, as long as the pull is strong (zero: none). */
    private static final EntityDataAccessor<org.joml.Vector3f> DATA_DRAW_TO = SynchedEntityData.defineId(BreathGrazer.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<org.joml.Vector3f> DATA_DRAW = SynchedEntityData.defineId(BreathGrazer.class, EntityDataSerializers.VECTOR3);
    public static final int MOTION_NONE = 0, MOTION_SWOOP = 1, MOTION_GRAZE = 2, MOTION_RISE = 3;
    /** Ticks after an orb pops in which further hits from a player do nothing: one swing, one orb. */
    private static final int POP_GRACE = 10;
    /** The pop animation of each orb, in {@link GrazerOrbs} order. */
    private static final String[] POPS = {"pop_left", "pop_right", "pop_top"};
    private static final String ACTION = "action";
    private static final String MODEL = "breath_grazer";
    /** At rest: the hand-made idle and its variations, picked on a timer (anim/IdleCycle). */
    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "hover_bob", "idle_stretch", "idle_preen", "idle_loll", "idle_nod", "idle_itch", "idle_sneeze");
    private static final RawAnimation CRUISE = Anims.loop(MODEL, "cruise"),
            SWOOP = Anims.loop(MODEL, "swoop"),
            GRAZE = Anims.loop(MODEL, "graze"),
            RISE = Anims.loop(MODEL, "rise"),
            DRIFT = Anims.loop(MODEL, "drift"),
            TURN_LEFT = Anims.loop(MODEL, "turn_left"),
            TURN_RIGHT = Anims.loop(MODEL, "turn_right"),
            REST = Anims.loop(MODEL, "rest_drift"),
            FEED = Anims.loop(MODEL, "feed"),
            FLEE = Anims.loop(MODEL, "flee"),
            PACK = Anims.loop(MODEL, "pack"),
            SWELL = Anims.hold(MODEL, "swell"),
            INHALE = Anims.loop(MODEL, "inhale"),
            WINDED = Anims.loop(MODEL, "winded"),
            CHOKE = Anims.loop(MODEL, "choke"),
            DEATH = Anims.hold(MODEL, "death");
    /** Client: its body's turn, smoothed (degrees per tick, + to the right), and the turn clip it plays (-1 left, 1 right, 0 none). */
    private float turnRate;
    private int turning;
    /** Ticks the death animation plays before the body goes (its 3 s). */
    public static final int DEATH_TICKS = 60;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int feedTicks, fleeTicks;
    /** Ticks until each orb is whole again (0: intact), in {@link GrazerOrbs} order: left, right, top. */
    private final int[] regrow = new int[GrazerOrbs.COUNT];
    /** Ticks left of the flight after its second orb went, and where the one who took it stood. */
    private int orbFleeTicks;
    private Vec3 fleeFrom = Vec3.ZERO;
    private int lastPopTick = -POP_GRACE;
    private boolean nourished;
    /** Where the herd rests between grazes; set on its first tick in a living domain (a nearby herd's, if any). */
    @Nullable private BlockPos nest;
    @Nullable private Boolean layerOverride;
    /** Ticks until it may swoop on a flower again. */
    private int swoopCooldown = 100;
    /** The last tick a goal steered it by hand (no idle bob over that). */
    private int steeredTick = -100;
    /** The herd it is fighting back with, or null; and the ticks it has left to choke. */
    @Nullable GrazerPack pack;
    private int choking;
    /** The players who have fed it (or bred its parents): it never turns on them. */
    private final java.util.Set<java.util.UUID> friends = new java.util.HashSet<>();
    /** Each orb's own hitbox, in {@link GrazerOrbs} order. */
    private final GrazerOrbPart[] parts;

    public BreathGrazer(EntityType<? extends BreathGrazer> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 10, true);
        setNoGravity(true);
        parts = new GrazerOrbPart[GrazerOrbs.COUNT];
        for (int i = 0; i < parts.length; i++) parts[i] = new GrazerOrbPart(this, i);
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1); // part ids follow the Grazer's, as the dragon's do
    }

    // ---- the orbs' own hitboxes ----


    /** Whether a Dragon Storm is over it (T14): Grazers dive, cruising low. */
    private boolean storm() {
        return level() instanceof ServerLevel sl
                && io.github.rowena151.endoverhaul.weather.DomainWeather.kindAt(sl, getX(), getZ()) == io.github.rowena151.endoverhaul.weather.WeatherKind.DRAGON_STORM;
    }

    /** Lowest cruising height over the ground: lower in a Dragon Storm. */
    public int cruiseMin() {
        return storm() ? EndOverhaulConfig.stormGrazerCruiseMin() : EndOverhaulConfig.grazerCruiseMin();
    }

    public int cruiseMax() {
        return storm() ? EndOverhaulConfig.stormGrazerCruiseMax() : EndOverhaulConfig.grazerCruiseMax();
    }
    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public GrazerOrbPart[] getParts() {
        return parts;
    }

    private void placeParts() {
        if (parts == null) return;
        for (int i = 0; i < parts.length; i++) {
            GrazerOrbPart p = parts[i];
            Vec3 o = orbPosition(i);
            double h = p.getBbHeight() / 2;
            p.xo = p.xOld = p.getX();
            p.yo = p.yOld = p.getY();
            p.zo = p.zOld = p.getZ();
            p.setPos(o.x, o.y - h, o.z);
        }
    }

    @Override
    public void setPos(double x, double y, double z) {
        super.setPos(x, y, z);
        placeParts();
    }

    @Override
    public void tick() {
        super.tick();
        placeParts(); // after the body has turned this tick
    }

    @Override
    public void refreshDimensions() {
        super.refreshDimensions();
        if (parts != null) for (GrazerOrbPart p : parts) p.refreshDimensions();
    }

    /**
     * A hit on orb {@code i}'s own hitbox: a player's pops that orb (one swing, one orb; never the last), anything else
     * hurts the body as usual.
     */
    public boolean hurtOrb(int i, DamageSource source, float amount) {
        if (!level().isClientSide && isAlive() && !isBaby() && source.getEntity() instanceof Player player && !isInvulnerableTo(source)) {
            if (tickCount - lastPopTick < POP_GRACE) return false;
            if (intactOrbs() > 1 && popOrb(i, player.position())) {
                provoke(player);
                return true;
            }
        }
        return hurt(source, amount);
    }

    // ---- colour variants ----

    public int variant() {
        return GrazerVariants.clamp(entityData.get(DATA_VARIANT));
    }

    public void setVariant(int v) {
        entityData.set(DATA_VARIANT, GrazerVariants.clamp(v));
    }

    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> FIRST_MARGIN =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, io.github.rowena151.endoverhaul.EndOverhaul.id("first_margin"));

    /** Where it stands for the colour roll: near a domain's Roost (End only), in the First Margin, or anywhere else. */
    public static GrazerVariants.Place placeAt(ServerLevel level, BlockPos pos) {
        boolean roost = false;
        if (level.dimension() == Level.END) {
            var l = io.github.rowena151.endoverhaul.lattice.EndLattice.get(level.getServer());
            int e = l.settings().endScale();
            var c = l.nearestCluster(pos.getX() / (double) e, pos.getZ() / (double) e);
            int[] perch = io.github.rowena151.endoverhaul.dragon.DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
            double r = EndOverhaulConfig.grazerRoostRange();
            roost = net.minecraft.util.Mth.lengthSquared(pos.getX() - perch[0], pos.getZ() - perch[1]) <= r * r;
        }
        return GrazerVariants.place(roost, level.getBiome(pos).is(FIRST_MARGIN));
    }

    /** A colour rolled for {@code place} from the config shares. */
    public static int rollVariant(GrazerVariants.Place place, double r) {
        return switch (place) {
            case ROOST -> GrazerVariants.roll(r, EndOverhaulConfig.grazerGroveLavender(), EndOverhaulConfig.grazerRoostRoseGold());
            case MARGIN -> GrazerVariants.roll(r, EndOverhaulConfig.grazerMarginLavender(), EndOverhaulConfig.grazerMarginRoseGold());
            case GROVE -> GrazerVariants.roll(r, EndOverhaulConfig.grazerGroveLavender(), EndOverhaulConfig.grazerGroveRoseGold());
        };
    }

    @Nullable
    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty,
            net.minecraft.world.entity.MobSpawnType reason, @Nullable net.minecraft.world.entity.SpawnGroupData data) {
        setVariant(rollVariant(placeAt(level.getLevel(), blockPosition()), random.nextDouble()));
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    public int motion() {
        return entityData.get(DATA_MOTION);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 16.0).add(Attributes.MOVEMENT_SPEED, 0.12)
                .add(Attributes.FLYING_SPEED, 0.12).add(Attributes.FOLLOW_RANGE, 32.0);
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
        goalSelector.addGoal(0, new OrbFleeGoal());
        goalSelector.addGoal(1, new PackGoal());
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.0, this::isFood, false));
        goalSelector.addGoal(3, new SwoopGoal());
        goalSelector.addGoal(4, new LayerGoal());
        goalSelector.addGoal(4, new SeekBreathGoal());
        goalSelector.addGoal(5, new GrazeWanderGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_FEEDING, false);
        b.define(DATA_FLEEING, false);
        b.define(DATA_ORBS, GrazerOrbs.ALL_INTACT);
        b.define(DATA_VARIANT, GrazerVariants.VIOLET);
        b.define(DATA_MOTION, MOTION_NONE);
        b.define(DATA_PACK, GrazerPack.NONE);
        b.define(DATA_DRAW_TO, new org.joml.Vector3f());
        b.define(DATA_DRAW, new org.joml.Vector3f());
    }

    public boolean isFeeding() {
        return entityData.get(DATA_FEEDING);
    }

    @Override
    public boolean isFlying() {
        return true;
    }

    // ---- feeding: in a cloud, in a living domain or a Heart's zone ----

    /** Whether this spot can feed a Grazer: an active domain or a placed Heart's zone. */
    public static boolean nourishing(ServerLevel level, Vec3 at) {
        return Domains.isActive(level, at.x, at.z) || Destabilisation.inHeartZone(level, at);
    }

    /** The breath cloud this Grazer is inside (within the cloud's radius and a few blocks above it), or null. */
    @Nullable
    public AreaEffectCloud cloudHere(ServerLevel level) {
        for (AreaEffectCloud c : Breath.nearby(level, blockPosition(), 4)) {
            double dx = c.getX() - getX(), dz = c.getZ() - getZ(), dy = getY() - c.getY();
            if (dx * dx + dz * dz <= (c.getRadius() + 0.5) * (c.getRadius() + 0.5) && dy >= -1 && dy <= 4) return c;
        }
        return null;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        if (tickCount % 20 == 0 || tickCount < 2) nourished = nourishing(sl, position());
        growOrbs(nourished);
        if (pack != null) pack.tick(sl);
        if (choking > 0 && --choking == 0 && pack != null) packPose(pack.phase() == GrazerPack.WINDED ? GrazerPack.WINDED : GrazerPack.GATHER);
        if (orbFleeTicks > 0) orbFleeTicks--;
        if (fleeTicks > 0) fleeTicks--;
        boolean fleeing = fleeTicks > 0 || isPanicking();
        if (entityData.get(DATA_FLEEING) != fleeing) entityData.set(DATA_FLEEING, fleeing);
        if (nest == null && tickCount % 20 == 0 && sl.dimension() == Level.END && Domains.isActive(sl, getX(), getZ())) nest = findNest(sl);
        boolean feeding = pack == null && !fleeing && tickCount % 10 == 0 ? (cloudHere(sl) != null || inLayer(sl)) && nourishing(sl, position()) : isFeeding() && !fleeing;
        if (feeding != isFeeding()) entityData.set(DATA_FEEDING, feeding);
        if (!feeding) feedTicks = 0; // one cloud's worth of feeding, not time gathered across many
        else if (++feedTicks >= EndOverhaulConfig.grazerExhaleTicks()) {
            feedTicks = 0;
            exhale(sl);
        }
        pastime();
        // Now and then, at rest, it peeks about.
        if (!feeding && !fleeing && getDeltaMovement().lengthSqr() < 1.0E-3 && random.nextInt(600) == 0) triggerAnim(ACTION, "idle_peek");
        // Idle in the air it bobs gently up and down.
        // A set vertical speed, not a push each tick (which would build up), and never over a hand-steered flight.
        if (!fleeing && !feeding && motion() == MOTION_NONE && getNavigation().isDone() && !isLeashed() && tickCount - steeredTick > 10) {
            double bob = EndOverhaulConfig.grazerBob() * net.minecraft.util.Mth.cos((tickCount + getId() * 13) * 0.07F);
            Vec3 dm = getDeltaMovement();
            setDeltaMovement(dm.x, net.minecraft.util.Mth.lerp(0.2, dm.y, bob), dm.z);
        }
        if (swoopCooldown > 0) swoopCooldown--;
    }

    /** Where it means to do what it is about to ({@link io.github.rowena151.endoverhaul.alive.antic.Pastimes}), and the tick it was last flown by hand. */
    @Nullable private Vec3 headed;
    private int flown = -100;

    /** It goes to {@code at} to do something there. */
    public void headFor(Vec3 at) {
        headed = at;
    }

    /** Server: moves it at {@code v} this tick, whatever else it had in mind. */
    public void fly(Vec3 v) {
        setDeltaMovement(v);
        flown = steeredTick = tickCount;
    }

    /** Server: a tick of its way straight to {@code to}, at {@code most} at the fastest: it gathers way, and eases in. Nothing if there is something between. */
    public void glide(Vec3 to, double most) {
        Vec3 way = to.subtract(position());
        double d = way.length();
        if (d < 0.02) {
            fly(Vec3.ZERO);
            return;
        }
        if (d > 0.5 && !level().noBlockCollision(this, getBoundingBox().move(way.scale(Math.min(1, 1.2 / d))))) return;
        fly(getDeltaMovement().lerp(way.scale(Math.min(most, d * 0.1 + 0.004) / d), 0.25));
        if (way.horizontalDistance() < 1) return;
        setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), (float) (net.minecraft.util.Mth.atan2(way.z, way.x) * net.minecraft.util.Mth.RAD_TO_DEG) - 90, 7));
        yBodyRot = getYRot();
    }

    /** Its way to where it does something with itself, which its own wings are too slow for and no path is fine enough; and it hangs still there. */
    private void pastime() {
        if (io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(this) == null) {
            headed = null;
            return;
        }
        if (io.github.rowena151.endoverhaul.alive.antic.Pastimes.doing(this) == null) {
            if (headed != null) glide(headed, 0.13);
        } else if (tickCount - flown > 1) fly(getDeltaMovement().scale(0.7));
    }

    /** A blow is carrying it off: it does not steer. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || io.github.rowena151.endoverhaul.anim.Floored.carried(this);
    }

    /** Client: breath puffs from its mouth while it cruises, swoops and grazes. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (breathOut > 0 && level() instanceof ServerLevel sl && !isDeadOrDying()) puff(sl);
        if (!level().isClientSide || isDeadOrDying()) return;
        drawIn();
        // A turn held a moment plays its banking turn clip (with hysteresis, so it doesn't flicker in and out). From its
        // yaw, which the client has lerped by now (yBodyRot only follows later in the tick, in tickHeadTurn).
        turnRate += (net.minecraft.util.Mth.wrapDegrees(getYRot() - yRotO) - turnRate) * 0.3F;
        if (Math.abs(turnRate) > 2.5F) turning = turnRate > 0 ? 1 : -1;
        else if (Math.abs(turnRate) < 1.0F || Math.signum(turnRate) != turning) turning = 0;
        int m = motion();
        double speed = getDeltaMovement().length();
        int every = m == MOTION_GRAZE || isFeeding() ? 4 : m != MOTION_NONE || speed > 0.12 ? 7 : 30;
        if ((tickCount + getId()) % every != 0) return;
        float rad = yBodyRot * net.minecraft.util.Mth.DEG_TO_RAD;
        double fx = -net.minecraft.util.Mth.sin(rad) * 1.0 * getScale(), fz = net.minecraft.util.Mth.cos(rad) * 1.0 * getScale();
        level().addParticle(net.minecraft.core.particles.ParticleTypes.DRAGON_BREATH, getX() + fx, getY() + 0.55 * getScale(), getZ() + fz,
                fx * 0.02 + (random.nextDouble() - 0.5) * 0.02, -0.01, fz * 0.02 + (random.nextDouble() - 0.5) * 0.02);
    }

    // ---- swooping on flowers ----

    /** Whether the block at {@code pos} is a flower a Grazer is drawn to: a Breathbloom or a chorus flower. */
    public static boolean flower(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(io.github.rowena151.endoverhaul.registry.ModBloom.BREATHBLOOM.get()) || state.is(net.minecraft.world.level.block.Blocks.CHORUS_FLOWER)
                || state.is(io.github.rowena151.endoverhaul.registry.ModChorus.STABILISED_CHORUS_FLOWER.get())
                || state.is(io.github.rowena151.endoverhaul.registry.ModChorus.UNSTABLE_CHORUS_FLOWER.get());
    }

    /** The nearest flower within {@code grazerBehaviour.flowerRange}: Breathblooms by their POI, chorus flowers by a few column samples. */
    @Nullable
    public BlockPos findFlower(ServerLevel sl) {
        int range = EndOverhaulConfig.grazerFlowerRange();
        // Looked for from the ground under it: from the breath layer the blooms are far below, out of a 3D radius.
        BlockPos under = new BlockPos(getBlockX(), io.github.rowena151.endoverhaul.skylayer.SkyGround.height(sl, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ()), getBlockZ());
        BlockPos best = sl.getPoiManager().findClosest(h -> h.is(io.github.rowena151.endoverhaul.registry.ModBloom.BREATHBLOOM_POI_TYPE.getKey()), under, range,
                net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).orElse(null);
        for (int i = 0; i < 12; i++) {
            int x = getBlockX() + random.nextInt(2 * range + 1) - range, z = getBlockZ() + random.nextInt(2 * range + 1) - range;
            if (!sl.hasChunk(x >> 4, z >> 4)) continue;
            int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(sl, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
            for (int dy = 0; dy >= -1; dy--) {
                BlockPos q = new BlockPos(x, top + dy, z);
                if (flower(sl.getBlockState(q)) && (best == null || q.distSqr(blockPosition()) < best.distSqr(blockPosition()))) best = q;
            }
        }
        return best != null && flower(sl.getBlockState(best)) && best.getY() < getY() - 2 ? best : null;
    }

    /** For tests: let it swoop at once. */
    public void readyToSwoop() {
        swoopCooldown = 0;
    }

    /**
     * High in the air it watches for flowers below; now and then it swoops down on one, grazes over it a while (an open
     * Breathbloom it hovers on feeds it, see BreathbloomBlock), and rises back to its cruising height.
     */
    private class SwoopGoal extends Goal {
        @Nullable private BlockPos flower;
        private int phase, ticks;
        private double riseTo;

        SwoopGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (swoopCooldown > 0 || isFeeding() || isLeashed() || isVehicle() || isBaby() || orbFleeTicks > 0 || fleeTicks > 0 || isInLove()) return false;
            if (!(level() instanceof ServerLevel sl)) return false;
            if (nest != null && !grazingLayer()) return false; // resting at the nest
            swoopCooldown = 40; // look again in a while if nothing is found
            flower = findFlower(sl);
            return flower != null;
        }

        @Override
        public boolean canContinueToUse() {
            return phase >= 0 && !isLeashed() && fleeTicks <= 0 && orbFleeTicks <= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
            phase = MOTION_SWOOP;
            ticks = 0;
            riseTo = getY();
            entityData.set(DATA_MOTION, MOTION_SWOOP);
        }

        @Override
        public void stop() {
            entityData.set(DATA_MOTION, MOTION_NONE);
            int lo = EndOverhaulConfig.grazerSwoopMinTicks(), hi = Math.max(lo, EndOverhaulConfig.grazerSwoopMaxTicks());
            swoopCooldown = lo + random.nextInt(hi - lo + 1);
            phase = -1;
            flower = null;
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel sl) || flower == null) {
                phase = -1;
                return;
            }
            ticks++;
            Vec3 over = Vec3.atBottomCenterOf(flower).add(0, 1.2, 0);
            switch (phase) {
                case MOTION_SWOOP -> {
                    if (!flower(sl.getBlockState(flower)) || ticks > 600) { // from the layer the dive is long
                        toRise();
                        return;
                    }
                    Vec3 to = over.subtract(position());
                    double d = to.length();
                    if (d < 1.2) {
                        phase = MOTION_GRAZE;
                        ticks = 0;
                        entityData.set(DATA_MOTION, MOTION_GRAZE);
                        return;
                    }
                    // Steeper and faster as it nears, then easing in over the flower.
                    double speed = Math.min(EndOverhaulConfig.grazerSwoopSpeed(), 0.08 + d * 0.06);
                    steer(to, speed, 0.2);
                }
                case MOTION_GRAZE -> {
                    setDeltaMovement(getDeltaMovement().scale(0.6).add(over.subtract(position()).scale(0.05)));
                    getLookControl().setLookAt(Vec3.atCenterOf(flower));
                    if (ticks % 10 == 0) sl.sendParticles(net.minecraft.core.particles.ParticleTypes.DRAGON_BREATH, flower.getX() + 0.5, flower.getY() + 0.6, flower.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.0);
                    if (ticks >= EndOverhaulConfig.grazerGrazeTicks()) toRise();
                }
                case MOTION_RISE -> {
                    Vec3 to = new Vec3(getX() + Math.sin(getId()) * 2, riseTo, getZ() + Math.cos(getId()) * 2).subtract(position());
                    if (to.y < 1.0 || ticks > 160) {
                        phase = -1;
                        return;
                    }
                    steer(to, 0.3, 0.12);
                }
                default -> phase = -1;
            }
        }

        private void toRise() {
            int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level(), net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ());
            int lo = cruiseMin(), hi = Math.max(lo, cruiseMax());
            riseTo = Math.max(riseTo, ground + lo + random.nextInt(hi - lo + 1));
            phase = MOTION_RISE;
            ticks = 0;
            entityData.set(DATA_MOTION, MOTION_RISE);
        }

        private void steer(Vec3 to, double speed, double ease) {
            steeredTick = tickCount;
            double d = to.length();
            if (d < 1.0E-3) return;
            setDeltaMovement(getDeltaMovement().lerp(to.scale(speed / d), ease));
            float yaw = (float) (Math.atan2(to.z, to.x) * 180.0 / Math.PI) - 90.0F;
            setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), yaw, 8.0F));
            yBodyRot = getYRot();
        }
    }

    /** Always weightless: a summon or a saved entity's tag would otherwise switch gravity back on (Entity.load reads NoGravity). */
    @Override
    public boolean isNoGravity() {
        return true;
    }

    // ---- the breath layer and the nest ----

    /**
     * Grazing the layer or resting at the nest: a herd shares a nest, so its members share the cycle and rise and come
     * down together. Always the nest outside a living domain, or with no nest yet.
     */
    public boolean grazingLayer() {
        int up = EndOverhaulConfig.grazerLayerTicks();
        if (nest == null || up <= 0 || !(level() instanceof ServerLevel sl) || !Domains.isActive(sl, nest.getX(), nest.getZ())) return false;
        long cycle = up + EndOverhaulConfig.grazerNestTicks();
        if (layerOverride != null) return layerOverride;
        // By the day's clock, like the tide: sleeping the night through moves the herds on too.
        // The day clock, or the game clock where the daylight cycle is stopped, so herds never freeze in one phase.
        long clock = sl.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DAYLIGHT) ? sl.getDayTime() : sl.getGameTime();
        long phase = Math.floorMod(clock + (nest.asLong() * 0x9E3779B97F4A7C15L >>> 40), cycle);
        return phase < up;
    }

    /** For tests and the client tour: hold it in the layer (true), at the nest (false), or back to its cycle (null). */
    public void holdPhase(@Nullable Boolean layer, @Nullable BlockPos nestAt) {
        layerOverride = layer;
        if (nestAt != null) nest = nestAt;
    }

    /** Whether it floats in the breath layer overhead (a few blocks either side of the tide's height). */
    public boolean inLayer(ServerLevel level) {
        return Domains.isActive(level, getX(), getZ()) && Math.abs(getY() - Domains.cloudHeight(level)) <= 4;
    }

    @Nullable
    public BlockPos nest() {
        return nest;
    }

    /** A nest: a nearby herd-mate's, else the ground beneath it; null over the void or tears (tried again later). */
    @Nullable
    private BlockPos findNest(ServerLevel level) {
        for (BreathGrazer other : level.getEntitiesOfClass(BreathGrazer.class, getBoundingBox().inflate(24), g -> g != this && g.nest != null))
            return other.nest;
        int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ());
        if (ground <= level.getMinBuildHeight() + 1) return null;
        BlockPos at = new BlockPos(getBlockX(), ground, getBlockZ());
        if (!level.getFluidState(at.below()).isEmpty()) return null;
        return at;
    }

    /** Farther than this from its nest (led away, tempted off, or moved), a Grazer forgets it and settles where it is. */
    private static final double NEST_LEASH = 96;

    /**
     * The daily round in a living domain: rise to the breath layer overhead and drift through it grazing for a long
     * while, then come down and rest packed close at the nest.
     */
    private class LayerGoal extends Goal {
        private int repath, stuck;
        /** Where it is flying straight for (the move control forgets a wanted position every tick), or null. */
        @Nullable private Vec3 aim;
        private double aimSpeed;

        LayerGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (nest == null || isVehicle() || isLeashed() || !(level() instanceof ServerLevel sl)) return false;
            double home = Math.hypot(nest.getX() + 0.5 - getX(), nest.getZ() + 0.5 - getZ());
            if (sl.dimension() != Level.END || home > NEST_LEASH) {
                nest = null;
                return false;
            }
            return grazingLayer() || distanceToSqr(Vec3.atCenterOf(nest)) > 8 * 8;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            repath = 0;
            aim = null;
            getNavigation().stop();
        }

        @Override
        public void stop() {
            aim = null;
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel sl)) return;
            if (--repath <= 0) {
                repath = 60 + random.nextInt(60);
                aim = null;
                if (grazingLayer()) {
                    // Drift through the layer above the nest, a little apart from each other.
                    double y = Domains.cloudHeight(sl) + random.nextGaussian();
                    aim = new Vec3(nest.getX() + 0.5 + random.nextInt(33) - 16, y, nest.getZ() + 0.5 + random.nextInt(33) - 16);
                    aimSpeed = inLayer(sl) ? 0.5 : 1.0;
                } else {
                    // Home, packed close: within a couple of blocks of the nest, just above the ground.
                    Vec3 home = new Vec3(nest.getX() + 0.5 + random.nextInt(5) - 2, nest.getY() + 1.5 + random.nextInt(2), nest.getZ() + 0.5 + random.nextInt(5) - 2);
                    // A path once close (around the island's chorus), straight down from the sky.
                    if (distanceToSqr(home) < 24 * 24) getNavigation().moveTo(home.x, home.y, home.z, 0.9);
                    else {
                        aim = home;
                        aimSpeed = 1.0;
                    }
                }
            }
            // Straight up and across, not a path: the layer is far beyond pathfinding range, with open air between.
            if (aim != null) {
                Vec3 to = aim.subtract(position());
                double d = to.length();
                if (d < 1.5) {
                    aim = null;
                    return;
                }
                steeredTick = tickCount;
                // Steered by hand: the flying move control climbs at a crawl. A slow, buoyant drift that eases in and out.
                double speed = Math.min(aimSpeed * 0.3, d * 0.05);
                Vec3 want = to.scale(speed / d);
                setDeltaMovement(getDeltaMovement().lerp(want, 0.15));
                // Caught under a chorus canopy or an overhang on the way up: slip out sideways first.
                stuck = to.y > 2 && getDeltaMovement().y < 0.02 ? stuck + 1 : 0;
                if (stuck > 20) {
                    stuck = 0;
                    aim = new Vec3(getX() + random.nextInt(17) - 8, getY() + 0.2, getZ() + random.nextInt(17) - 8);
                    repath = 40;
                }
                float yaw = (float) (Math.atan2(to.z, to.x) * 180.0 / Math.PI) - 90.0F;
                setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), yaw, 4.0F));
                yBodyRot = getYRot();
            }
        }
    }

    /** Ticks into {@code exhale} at which the breath leaves its mouth, and for how long it does. */
    private static final int BREATH_FROM = 22, BREATH_FOR = 18;
    /** Ticks of that clip still to go until the breath is out; server only. */
    private int breathOut;
    private int breathFor = BREATH_FOR;

    /** The breath leaves its mouth as the clip pushes it out, thins and hangs in the air. */
    private void puff(ServerLevel level) {
        if (breathOut-- > breathFor) return;
        float rad = yBodyRot * net.minecraft.util.Mth.DEG_TO_RAD, size = getScale();
        double fx = -net.minecraft.util.Mth.sin(rad), fz = net.minecraft.util.Mth.cos(rad), push = 0.09 * size;
        for (int i = 0; i < 2; i++) // no count: the rest is each one's way
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.DRAGON_BREATH, getX() + fx * 1.15 * size, getY() + 0.58 * size, getZ() + fz * 1.15 * size, 0,
                    fx * push + (random.nextDouble() - 0.5) * 0.04, (random.nextDouble() - 0.4) * 0.03, fz * push + (random.nextDouble() - 0.5) * 0.04, 1);
    }

    /** Breathes out: a puff at its mouth that thins away in the air, never a cloud on the ground. */
    public void exhale(ServerLevel level) {
        breathOut = BREATH_FROM + BREATH_FOR;
        breathFor = BREATH_FOR;
        level.playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.BREATH_GRAZER_EXHALE.get(), SoundSource.NEUTRAL, 0.8F, 1.0F);
        triggerAnim(ACTION, "exhale");
    }

    /** It hangs in the air: it takes no step a clip would have to stop for ({@code Anims.moods} drops one begun over the walk). */
    @Override
    protected void updateWalkAnimation(float moved) {
        super.updateWalkAnimation(0);
    }

    /** The breath alone, from now on for {@code ticks}, for a clip that has its own way of letting it out. */
    public void breathe(int ticks) {
        breathOut = breathFor = ticks;
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.BREATH_GRAZER_EXHALE.get(), 0.7F, 1.0F + random.nextFloat() * 0.1F);
    }

    public int feedTicks() {
        return feedTicks;
    }

    /**
     * Wanders a little, always over land and a few blocks above it, and (in the End) inside a living domain or a
     * Heart's zone; never while feeding. Keeps Grazers off the void and out of the tear ocean.
     */
    private class GrazeWanderGoal extends Goal {
        private double tx, ty, tz;

        GrazeWanderGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isFeeding() || isVehicle() || random.nextInt(reducedTickDelay(60)) != 0) return false;
            for (int i = 0; i < 6; i++) {
                // At the nest the herd stays packed: short drifts around it, not away.
                double ox = nest != null ? nest.getX() + 0.5 : getX(), oz = nest != null ? nest.getZ() + 0.5 : getZ();
                int spread = nest != null ? 3 : 10;
                double x = ox + random.nextInt(2 * spread + 1) - spread, z = oz + random.nextInt(2 * spread + 1) - spread;
                int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level(), net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
                if (ground <= Math.max(level().getMinBuildHeight(), 0) + 1) continue; // the void or the tear ocean
                if (!level().getFluidState(new BlockPos((int) Math.floor(x), ground - 1, (int) Math.floor(z))).isEmpty()) continue;
                if (level() instanceof ServerLevel sl && sl.dimension() == Level.END && !nourishing(sl, new Vec3(x, ground, z))) continue;
                tx = x;
                int lo = cruiseMin(), hi = Math.max(lo, cruiseMax());
                // At the nest it rests low; otherwise it keeps high, at its cruising height.
                ty = ground + (nest != null ? 1 + random.nextInt(2) : lo + random.nextInt(hi - lo + 1));
                tz = z;
                return true;
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return !isFeeding() && !getNavigation().isDone();
        }

        @Override
        public void start() {
            getNavigation().moveTo(tx, ty, tz, nest != null ? 0.7 : 1.0);
        }
    }

    /** Heads for the nearest breath cloud within range and hovers just over it. */
    private class SeekBreathGoal extends Goal {
        @Nullable private AreaEffectCloud target;

        SeekBreathGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!(level() instanceof ServerLevel sl) || random.nextInt(reducedTickDelay(20)) != 0 || cloudHere(sl) != null || grazingLayer()) return false;
            if (!nourishing(sl, position())) return false;
            List<AreaEffectCloud> clouds = Breath.nearby(sl, blockPosition(), EndOverhaulConfig.grazerSeekRange());
            target = null;
            for (AreaEffectCloud c : clouds) {
                // At rest the herd keeps to its nest: only clouds close by it.
                if (nest != null && c.distanceToSqr(Vec3.atCenterOf(nest)) > 12 * 12) continue;
                if (target == null || c.distanceToSqr(BreathGrazer.this) < target.distanceToSqr(BreathGrazer.this)) target = c;
            }
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && target.isAlive() && !getNavigation().isDone() && !grazingLayer();
        }

        @Override
        public void start() {
            getNavigation().moveTo(target.getX(), target.getY() + 1.5, target.getZ(), 1.0);
        }

        @Override
        public void stop() {
            target = null;
        }
    }

    // ---- the three orbs ----

    /** The growth stage of orb {@code i} (0 a stump, {@link GrazerOrbs#FULL} whole); synced, so the client may ask. */
    public int orbStage(int i) {
        return GrazerOrbs.unpack(entityData.get(DATA_ORBS), i);
    }

    /** How many of its three orbs are whole. */
    public int intactOrbs() {
        return GrazerOrbs.intact(entityData.get(DATA_ORBS));
    }

    /** Ticks until the orb that is growing back is whole (0: none is missing). Server. */
    public int regrowTicks() {
        int next = GrazerOrbs.next(regrow);
        return next < 0 ? 0 : regrow[next];
    }

    /** Whether it is in flight after losing its second orb. Server. */
    public boolean fleeingForItsOrbs() {
        return orbFleeTicks > 0;
    }

    private void syncOrbs() {
        int total = EndOverhaulConfig.grazerOrbRegrowTicks();
        int packed = 0;
        for (int i = 0; i < GrazerOrbs.COUNT; i++) packed = GrazerOrbs.with(packed, i, GrazerOrbs.stage(regrow[i], total));
        if (entityData.get(DATA_ORBS) != packed) entityData.set(DATA_ORBS, packed);
    }

    /** One tick of regrowth: the orb broken longest grows, the others wait their turn; nothing grows unfed. */
    public void growOrbs(boolean fed) {
        int next = GrazerOrbs.next(regrow);
        if (next < 0 || !fed) return;
        if (--regrow[next] == 0 && !level().isClientSide)
            level().playSound(null, blockPosition(), SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.NEUTRAL, 0.4F, 1.4F);
        syncOrbs();
    }

    /** Where orb {@code i} floats in the world: behind the body on its tether (the model's sac bones). */
    public Vec3 orbPosition(int i) {
        float rad = yBodyRot * net.minecraft.util.Mth.DEG_TO_RAD;
        double sin = net.minecraft.util.Mth.sin(rad), cos = net.minecraft.util.Mth.cos(rad);
        double side = GrazerOrbs.OFFSETS[i][0] * getScale(), up = GrazerOrbs.OFFSETS[i][1] * getScale(), back = GrazerOrbs.OFFSETS[i][2] * getScale();
        // Facing south (yaw 0) its left is east and its back is north.
        return new Vec3(getX() + cos * side + sin * back, getY() + up, getZ() + sin * side - cos * back);
    }

    /** The whole orb a hit lands nearest: along the attacker's line of sight for a blow, at the missile for a shot. */
    private int orbHit(DamageSource source, Player player) {
        double[][] at = new double[GrazerOrbs.COUNT][];
        boolean[] whole = new boolean[GrazerOrbs.COUNT];
        for (int i = 0; i < GrazerOrbs.COUNT; i++) {
            Vec3 o = orbPosition(i);
            at[i] = new double[] {o.x, o.y, o.z};
            whole[i] = regrow[i] == 0;
        }
        net.minecraft.world.entity.Entity direct = source.getDirectEntity();
        if (direct != null && direct != player) return GrazerOrbs.nearest(at, whole, new double[] {direct.getX(), direct.getY(0.5), direct.getZ()}, null);
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        return GrazerOrbs.nearest(at, whole, new double[] {eye.x, eye.y, eye.z}, new double[] {look.x, look.y, look.z});
    }

    /**
     * Pops orb {@code i}: it drops a Breath Gel and starts to grow back. With only one orb left the Grazer flees from
     * {@code from}. False if that orb is not whole, or it is the last one (never taken).
     */
    public boolean popOrb(int i, @Nullable Vec3 from) {
        if (!(level() instanceof ServerLevel sl) || i < 0 || regrow[i] > 0 || intactOrbs() <= 1) return false;
        Vec3 at = orbPosition(i);
        regrow[i] = Math.max(1, EndOverhaulConfig.grazerOrbRegrowTicks());
        syncOrbs();
        lastPopTick = tickCount;
        net.minecraft.world.entity.item.ItemEntity bulb = new net.minecraft.world.entity.item.ItemEntity(sl, at.x, at.y, at.z, new ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get()));
        bulb.setDefaultPickUpDelay();
        sl.addFreshEntity(bulb);
        sl.playSound(null, at.x, at.y, at.z, io.github.rowena151.endoverhaul.registry.ModSounds.BREATH_GRAZER_POP.get(), SoundSource.NEUTRAL, 1.0F, 0.9F + random.nextFloat() * 0.2F);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.DRAGON_BREATH, at.x, at.y, at.z, 30, 0.2, 0.2, 0.2, 0.06);
        triggerAnim(ACTION, POPS[i]);
        triggerAnim(FLINCH, "orb_flinch");
        setPersistenceRequired(); // harvested: someone's herd now, kept with its missing orbs
        if (intactOrbs() <= 1) {
            if (pack != null) pack.drop(this);
            orbFleeTicks = EndOverhaulConfig.grazerFleeTicks();
            fleeTicks = Math.max(fleeTicks, orbFleeTicks);
            fleeFrom = from != null ? from : position();
        }
        return true;
    }

    /** With two orbs gone: up and fast away from whoever took them, for {@code grazers.fleeTicks}. */
    private class OrbFleeGoal extends Goal {
        private double awayX, awayZ;

        OrbFleeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return orbFleeTicks > 0 && !isLeashed() && !isVehicle();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
            double dx = getX() - fleeFrom.x, dz = getZ() - fleeFrom.z, d = Math.hypot(dx, dz);
            if (d < 0.1) { // struck from right above or below: any way out
                float any = random.nextFloat() * net.minecraft.util.Mth.TWO_PI;
                dx = net.minecraft.util.Mth.cos(any);
                dz = net.minecraft.util.Mth.sin(any);
                d = 1;
            }
            awayX = dx / d;
            awayZ = dz / d;
        }

        @Override
        public void tick() {
            steeredTick = tickCount;
            // Steered by hand, like the rise to the layer: the flying move control is far too slow for a flight.
            double speed = EndOverhaulConfig.grazerFleeSpeed();
            setDeltaMovement(getDeltaMovement().lerp(new Vec3(awayX * speed, speed * 0.5, awayZ * speed), 0.2));
            float yaw = (float) (Math.atan2(awayZ, awayX) * 180.0 / Math.PI) - 90.0F;
            setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), yaw, 10.0F));
            yBodyRot = getYRot();
        }
    }

    // ---- provoked: the pack ----

    /** {@code by} struck it: it and its herd turn on them (see {@link GrazerPack}). */
    public void provoke(LivingEntity by) {
        if (pack != null) pack.struck(this);
        GrazerPack.provoke(this, by);
    }

    /** Whether it would join a pack against {@code by}: grown, free, with an orb to spare, and never fed by them. */
    boolean canPack(LivingEntity by) {
        return isAlive() && !isBaby() && !isNoAi() && !isLeashed() && !isVehicle() && !isPassenger() && orbFleeTicks <= 0 && fleeTicks <= 0 && intactOrbs() > 1
                && !knows(by) && (pack == null || pack.target == by);
    }

    /** Whether {@code e} has fed it or its parents: then it never turns on them. */
    public boolean knows(LivingEntity e) {
        return friends.contains(e.getUUID());
    }

    /** What it is doing in its pack ({@link GrazerPack#NONE}: it is in none). */
    public int packPose() {
        return entityData.get(DATA_PACK);
    }

    void packPose(int pose) {
        entityData.set(DATA_PACK, pose);
    }

    void joinPack(GrazerPack p) {
        pack = p;
        choking = 0;
        setTarget(p.target);
        packPose(GrazerPack.GATHER);
        triggerAnim(ACTION, "rally");
    }

    void leftPack() {
        pack = null;
        choking = 0;
        setTarget(null);
        packPose(GrazerPack.NONE);
        hideDraw();
    }

    void choke() {
        choking = Math.max(1, io.github.rowena151.endoverhaul.config.GrazerPackConfig.chokeTicks());
        packPose(GrazerPack.CHOKE);
    }

    void gulped() {
        triggerAnim(ACTION, "gulp");
    }

    void showDraw(Vec3 to, Vec3 pull) {
        entityData.set(DATA_DRAW_TO, to.toVector3f());
        entityData.set(DATA_DRAW, pull.toVector3f());
    }

    void hideDraw() {
        entityData.set(DATA_DRAW, new org.joml.Vector3f());
    }

    /** The middle of its open mouth. */
    public Vec3 mouth() {
        float rad = yBodyRot * net.minecraft.util.Mth.DEG_TO_RAD;
        return position().add(-net.minecraft.util.Mth.sin(rad) * 1.05 * getScale(), 0.55 * getScale(), net.minecraft.util.Mth.cos(rad) * 1.05 * getScale());
    }

    /**
     * Client, for the one that leads: the air it and its pack draw in, where it pulls and as hard as it pulls, and the drag
     * on this player. Bits of the ground lift and tumble to the mouths with threads of breath between, and more comes off
     * whoever is caught. While they still swell only a little dust stirs.
     */
    private void drawIn() {
        org.joml.Vector3f p = entityData.get(DATA_DRAW);
        double pull = p.length();
        if (pull < 1.0E-4) return;
        Vec3 to = new Vec3(entityData.get(DATA_DRAW_TO)), way = new Vec3(p).scale(1 / pull);
        List<BreathGrazer> mouths = level().getEntitiesOfClass(BreathGrazer.class, getBoundingBox().inflate(8), g -> g.packPose() == GrazerPack.SWELL || g.packPose() == GrazerPack.INHALE);
        if (mouths.isEmpty()) return;
        boolean stirring = pull < 1.0E-3;
        double reach = io.github.rowena151.endoverhaul.config.GrazerPackConfig.reach(), wide = io.github.rowena151.endoverhaul.config.GrazerPackConfig.width();
        int grit = stirring ? 2 : 4 + 2 * mouths.size(), breath = stirring ? 1 : 1 + mouths.size();
        for (int i = 0; i < grit + breath; i++) {
            double far = (stirring ? 1 + random.nextDouble() * reach * 0.6 : 1 + random.nextDouble() * (reach - 1)), aside = (random.nextDouble() - 0.5) * wide;
            double x = to.x + way.x * far - way.z * aside, z = to.z + way.z * far + way.x * aside;
            if (i < grit) grit(x, to.y, z, mouths);
            else breath(new Vec3(x, to.y + (random.nextDouble() - 0.4) * 1.6, z), mouths);
        }
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(to, to.add(way.scale(reach))).inflate(wide, 4, wide),
                e -> !(e instanceof BreathGrazer) && !e.isSpectator() && GrazerPack.drags(e, to, way))) {
            if (!stirring || random.nextInt(3) == 0) {
                // off the one they drag: the dust under its feet, and its own breath
                grit(e.getRandomX(0.6), e.getY() + 0.5, e.getRandomZ(0.6), mouths);
                breath(new Vec3(e.getRandomX(0.6), e.getRandomY(), e.getRandomZ(0.6)), mouths);
            }
            if (e instanceof Player q && q.isLocalPlayer() && !q.isCreative()) GrazerPack.drag(q, to, new Vec3(p));
        }
    }

    private Vec3 anyMouth(List<BreathGrazer> mouths) {
        return mouths.get(random.nextInt(mouths.size())).mouth().add((random.nextDouble() - 0.5) * 0.5, 0.2 + random.nextDouble() * 0.5, (random.nextDouble() - 0.5) * 0.5); // the open gape stands taller than the closed mouth
    }

    private void breath(Vec3 from, List<BreathGrazer> mouths) {
        Vec3 d = anyMouth(mouths).subtract(from);
        level().addAlwaysVisibleParticle(io.github.rowena151.endoverhaul.registry.ModWeather.DRAWN_AIR.get(), from.x, from.y, from.z, d.x, d.y, d.z);
    }

    /** A bit of the ground under a spot, if there is any within a few blocks below it. */
    private void grit(double x, double y, double z, List<BreathGrazer> mouths) {
        BlockPos.MutableBlockPos at = BlockPos.containing(x, y, z).mutable();
        for (int i = 0; i < 5; i++, at.move(0, -1, 0)) {
            var shape = level().getBlockState(at).getCollisionShape(level(), at);
            if (shape.isEmpty()) continue;
            Vec3 from = new Vec3(x, at.getY() + shape.max(net.minecraft.core.Direction.Axis.Y) + 0.03, z), d = anyMouth(mouths).subtract(from);
            level().addAlwaysVisibleParticle(io.github.rowena151.endoverhaul.registry.ModWeather.DRAWN_GRIT.get(), from.x, from.y, from.z, d.x, d.y, d.z);
            return;
        }
    }

    /** With its pack: to its place in the bunch, then mouth first at whoever provoked them. */
    private class PackGoal extends Goal implements io.github.rowena151.endoverhaul.combat.WindUp {
        PackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return pack != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public boolean windingUp() {
            return pack != null && pack.attacking() && packPose() == pack.phase();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (pack == null) return;
            steeredTick = tickCount;
            Vec3 to = pack.place(BreathGrazer.this);
            if (to == null) { // winded, choking, or nowhere to stand: it sags on the air
                setDeltaMovement(getDeltaMovement().scale(0.85).add(0, packPose() == GrazerPack.GATHER ? 0 : -0.002, 0));
                return;
            }
            Vec3 d = to.subtract(position());
            double far = d.length(), speed = Math.min(io.github.rowena151.endoverhaul.config.GrazerPackConfig.flySpeed(), far * 0.2);
            setDeltaMovement(far < 0.05 ? getDeltaMovement().scale(0.5) : getDeltaMovement().lerp(d.scale(speed / far), 0.25));
            // Far off it flies nose first; near its place it turns its mouth on them.
            Vec3 at = far > 4 ? d : pack.faces(BreathGrazer.this).subtract(position());
            float yaw = (float) (Math.atan2(at.z, at.x) * 180.0 / Math.PI) - 90.0F;
            setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), yaw, 12.0F));
            yBodyRot = getYRot();
            getLookControl().setLookAt(pack.target, 20, 20);
        }
    }

    // ---- breeding and the lead ----

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (isFood(held)) {
            boolean bottled = held.is(Items.DRAGON_BREATH);
            InteractionResult r = super.mobInteract(player, hand);
            if (r.consumesAction()) {
                setPersistenceRequired();
                friends.add(player.getUUID());
                if (pack != null && pack.target == player) pack.drop(this);
                if (bottled && !player.getAbilities().instabuild && !player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE)))
                    player.drop(new ItemStack(Items.GLASS_BOTTLE), false); // the bottle comes back
            }
            return r;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        // A Breathbloom (open or not) is what it breeds on; dragon's breath and Breath Gel still do too, and a Pulse Pod anywhere.
        return stack.is(io.github.rowena151.endoverhaul.registry.ModBloom.BREATHBLOOM_ITEM.get()) || stack.is(Items.DRAGON_BREATH)
                || stack.is(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get())
                || stack.is(io.github.rowena151.endoverhaul.registry.ModUnder.PULSE_POD_ITEM.get());
    }

    /** It drifts in the End's dark, above the ground: no light or grass rule for its spawns (as for Drifters). */
    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
        return true;
    }

    /** No breeding in a crowd: a herd kept fed by a placed Heart would otherwise grow without end. */
    @Override
    public boolean canFallInLove() {
        return super.canFallInLove() && level().getEntitiesOfClass(BreathGrazer.class, getBoundingBox().inflate(48)).size() < EndOverhaulConfig.grazerBreedCap();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        BreathGrazer child = ModGrazers.BREATH_GRAZER.get().create(level);
        if (child != null) {
            child.setPersistenceRequired();
            child.friends.addAll(friends);
            if (other instanceof BreathGrazer o) child.friends.addAll(o.friends);
            // A calf takes either parent's colour.
            child.setVariant(random.nextBoolean() || !(other instanceof BreathGrazer o) ? variant() : o.variant());
        }
        return child;
    }

    @Override
    public void setInLove(@Nullable Player player) {
        super.setInLove(player);
        if (!level().isClientSide) triggerAnim(ACTION, "breed");
    }

    // ---- ethereal ----

    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && (isPersistenceRequired() || requiresCustomPersistence() || hasCustomName() || isLeashed());
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        // Up in the layer it is far above the players below it: no chance despawns past 32 blocks there, only past 128.
        return !hasCustomName() && !isLeashed() && (distance > 128 * 128 || !grazingLayer());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putIntArray("OrbRegrow", regrow);
        if (nest != null) tag.putLong("Nest", nest.asLong());
        var fedBy = new net.minecraft.nbt.ListTag();
        for (java.util.UUID id : friends) fedBy.add(net.minecraft.nbt.NbtUtils.createUUID(id));
        tag.put("FedBy", fedBy);
        tag.putString("Variant", GrazerVariants.NAMES[variant()]);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int[] saved = tag.getIntArray("OrbRegrow");
        // Clamped to the current regrow time: a timer saved under a longer config does not outlast it.
        int most = Math.max(1, EndOverhaulConfig.grazerOrbRegrowTicks());
        for (int i = 0; i < regrow.length; i++) regrow[i] = i < saved.length ? net.minecraft.util.Mth.clamp(saved[i], 0, most) : 0;
        syncOrbs();
        nest = tag.contains("Nest") ? BlockPos.of(tag.getLong("Nest")) : null;
        friends.clear();
        for (net.minecraft.nbt.Tag id : tag.getList("FedBy", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) friends.add(net.minecraft.nbt.NbtUtils.loadUUID(id));
        String v = tag.getString("Variant");
        for (int i = 0; i < GrazerVariants.COUNT; i++) if (GrazerVariants.NAMES[i].equals(v)) setVariant(i);
    }

    // ---- body ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // A player's hit takes an orb, not health, while there is one to spare; the last orb is never taken, and a
        // Grazer down to it is hurt (and can be killed) like any animal.
        if (!level().isClientSide && isAlive() && !isBaby() && source.getEntity() instanceof Player player && !isInvulnerableTo(source)) {
            if (tickCount - lastPopTick < POP_GRACE) return false;
            if (intactOrbs() > 1 && popOrb(orbHit(source, player), player.position())) {
                provoke(player);
                return true;
            }
        }
        boolean wasCalm = fleeTicks <= 0;
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !level().isClientSide) {
            if (source.getEntity() instanceof Player player) provoke(player);
            if (pack != null) pack.drop(this); // wounded: it only wants away
            fleeTicks = 100;
            triggerAnim(ACTION, wasCalm ? "startled" : "hurt");
        }
        return hit;
    }

    /** Whatever orbs it still had fall as Breath Gel (its loot table is empty). */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (isBaby()) return;
        for (int i = 0; i < GrazerOrbs.COUNT; i++) if (regrow[i] == 0) spawnAtLocation(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get());
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) stopTriggeredAnim(ACTION, null);
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos) {}

    @Override
    protected SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.BREATH_GRAZER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.BREATH_GRAZER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.BREATH_GRAZER_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return 1.0F + (random.nextFloat() - 0.5F) * 0.15F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    // ---- animation (GeckoLib) ----

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.gaitController(this, "base", 8, state -> {
            RawAnimation pose = basePose();
            state.setControllerSpeed(poseSpeed(pose));
            return state.setAndContinue(pose);
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.moods(this, MODEL, true));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.actions(this, MODEL, "idle_peek", "startled", "hurt", "pop_left", "pop_right", "pop_top", "breed", "exhale", "gulp", "rally")
                .atOnce("gulp", "pop_left", "pop_right", "pop_top"));
        // The whole-body flinch when an orb pops: on the root bone only, so it plays over the orb's own pop.
        AnimationController<BreathGrazer> flinch = new AnimationController<>(this, FLINCH, 2, state -> PlayState.STOP);
        flinch.triggerableAnim("orb_flinch", Anims.once(MODEL, "orb_flinch"));
        controllers.add(flinch);
    }

    /**
     * How fast a pose plays: the wingbeat clips at the speed matched to how fast it flies (each clip was made for the
     * blocks per second given here), and a calf's plain hover a little quicker and bouncier.
     */
    private float poseSpeed(RawAnimation pose) {
        if (pose == CRUISE) return Anims.gait(this, 3.5, 0.8F, 1.5F);
        if (pose == DRIFT) return Anims.gait(this, 1.2, 0.7F, 1.4F);
        if (pose == SWELL) return (1 + 0.06F * (getId() % 4)) * 28F / Math.max(1, io.github.rowena151.endoverhaul.config.GrazerPackConfig.swellTicks() + io.github.rowena151.endoverhaul.config.GrazerPackConfig.warnTicks()); // made for 1.4 s; no two quite together
        if (pose == PACK || pose == INHALE || pose == WINDED) return 0.92F + 0.05F * (getId() % 4);
        if (pose == FLEE) return Anims.gait(this, 5.0, 0.85F, 1.5F);
        // a calf: its plain hover idles only (the variations are timed to the idle slot)
        return isBaby() && (pose == IDLES.clips().get(0) || pose == IDLES.clips().get(1)) ? 1.25F : 1.0F;
    }

    private static final String FLINCH = "flinch";

    /**
     * Active states first (dying, fleeing, a swoop's dive, graze and climb, feeding in a cloud), then by speed: a fast
     * cruise, a banking turn (slow or still) or a slow drift; still, its idles (rest drift on a lead).
     */
    private RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        if (entityData.get(DATA_FLEEING)) return FLEE;
        switch (packPose()) {
            case GrazerPack.GATHER: return PACK;
            case GrazerPack.SWELL: return SWELL;
            case GrazerPack.INHALE: return INHALE;
            case GrazerPack.WINDED: return WINDED;
            case GrazerPack.CHOKE: return CHOKE;
            default: break;
        }
        switch (motion()) {
            case MOTION_SWOOP: return SWOOP;
            case MOTION_GRAZE: return GRAZE;
            case MOTION_RISE: return RISE;
            default: break;
        }
        if (isFeeding()) return FEED;
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo;
        double speed = Math.sqrt(dx * dx + dz * dz);
        if (dy > 0.08 && speed < 0.15) return RISE;
        if (speed > 0.14) return CRUISE;
        if (turning != 0) return turning > 0 ? TURN_RIGHT : TURN_LEFT; // slow or still: a banking turn (at speed the life layer banks it)
        if (speed > 0.02) return DRIFT;
        if (isLeashed()) return REST;
        return IDLES.pick(this);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
