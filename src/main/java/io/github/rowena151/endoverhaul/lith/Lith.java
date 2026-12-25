package io.github.rowena151.endoverhaul.lith;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import io.github.rowena151.endoverhaul.config.SkyFlyersConfig;
import io.github.rowena151.endoverhaul.registry.ModLith;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Lith (bestiary sphere 2): a living slab of end stone that ferries up to two riders along its lane between two
 * islands, pausing at each end. It is only a view of its lane (LithLanes): placed near players by LithManager, put
 * where the lane's clock says it is every tick, and never saved in a chunk. It doesn't fight back; only a pickaxe
 * hurts it properly. Brought down mid-gap with riders aboard, it limps to the nearer end and crumbles there.
 * In the sky biomes (docs/22) a Lith wanders instead, on a long winding loop ({@link LithRoute}) that calls at a few
 * islands: with riders aboard it lasts to its next call; without, it crumbles where it is and what it drops hangs in the air.
 */
public class Lith extends Mob implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(Lith.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LANE = SynchedEntityData.defineId(Lith.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_GROWTH = SynchedEntityData.defineId(Lith.class, EntityDataSerializers.FLOAT);
    /** What its model shows: drifting its lane, docked at an end, limping to an end to crumble, or playing dead under a dragon. */
    private static final EntityDataAccessor<Integer> DATA_MODE = SynchedEntityData.defineId(Lith.class, EntityDataSerializers.INT);
    public static final int DRIFTING = 0, DOCKED = 1, DYING = 2, STILL = 3;
    /** Brought down and limping to shore (synced for its listing pose). */
    private static final EntityDataAccessor<Boolean> DATA_LIMPING = SynchedEntityData.defineId(Lith.class, EntityDataSerializers.BOOLEAN);
    /** Its facing, synced exactly (rotation packets round to 1.4 degrees, which would jolt what stands on it). */
    private static final EntityDataAccessor<Float> DATA_YAW = SynchedEntityData.defineId(Lith.class, EntityDataSerializers.FLOAT);
    /** Width of one body column (LithPart) at full size. */
    public static final float PART_SIZE = 1.0F;
    /** Ticks its crumble animation runs after it dies, before it is removed. */
    private static final int DEATH_TICKS = 64;
    /** Ticks a full-grown regrown Lith takes to reach full size. */
    public static final long GROW_TICKS = 24000;

    private int laneId;
    /** Server: the dock state last tick, to hear it dock and cast off (not saved). */
    @Nullable
    private LithPath.Dock lastDock;
    /** Server: who brought it down, for the XP and drops when it crumbles at the end of its limp. */
    @Nullable
    private Player killer;
    /** Server: the shore nearer it at its last tick, where riders and lodgers go if its lane is taken away. */
    @Nullable
    private Vec3 lastShore;

    /**
     * Its body as block-wide columns on a 5 by 5 grid, corners left off (the model's corners are cut): what you stand
     * on, bump into and hit, turned with it (LithPart).
     */
    private final LithPart[] parts;

    public Lith(EntityType<? extends Lith> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
        setPersistenceRequired(); // it never despawns the vanilla way; LithManager takes it away
        java.util.List<LithPart> list = new java.util.ArrayList<>();
        for (int i = -2; i <= 2; i++)
            for (int j = -2; j <= 2; j++)
                if (Math.abs(i) != 2 || Math.abs(j) != 2) list.add(new LithPart(this, i * PART_SIZE, j * PART_SIZE));
        parts = list.toArray(new LithPart[0]);
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1); // part ids follow the Lith's, as the dragon's do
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
    public LithPart[] getParts() {
        return parts;
    }

    /** Where part {@code p}'s centre is (at its feet) for a Lith at {@code at} facing {@code yaw}. */
    public Vec3 partCentre(LithPart p, Vec3 at, float yaw) {
        float g = growth();
        Vec3 local = new Vec3(p.localX * g, 0, p.localZ * g).yRot(-yaw * Mth.DEG_TO_RAD);
        return at.add(local);
    }

    private void placeParts() {
        if (parts == null) return;
        Vec3 at = position();
        float yaw = getYRot();
        for (LithPart p : parts) {
            Vec3 c = partCentre(p, at, yaw);
            p.xo = p.xOld = p.getX();
            p.yo = p.yOld = p.getY();
            p.zo = p.zOld = p.getZ();
            p.setPos(c.x, c.y, c.z);
        }
    }

    @Override
    public void setPos(double x, double y, double z) {
        super.setPos(x, y, z);
        placeParts();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 4.0).add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_VARIANT, 0);
        b.define(DATA_LANE, 0);
        b.define(DATA_GROWTH, 1.0F);
        b.define(DATA_MODE, DRIFTING);
        b.define(DATA_LIMPING, false);
        b.define(DATA_YAW, 0.0F);
    }

    public int mode() {
        return entityData.get(DATA_MODE);
    }

    /** Under way, and well. */
    public boolean adrift() {
        return mode() == DRIFTING && !entityData.get(DATA_LIMPING);
    }

    private void setMode(int mode) {
        if (mode() == mode) return;
        // leaving a shore it heaves itself up off it (an action over the drift it blends into)
        if (mode() == DOCKED && mode == DRIFTING && isAlive()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "undock");
        entityData.set(DATA_MODE, mode);
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "lith";
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

    private static final software.bernie.geckolib.animation.RawAnimation BREATHE = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "breathe"),
            CRUMBLE = io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, "crumble"),
            PLAY_DEAD = io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, "still"),
            DOCK = software.bernie.geckolib.animation.RawAnimation.begin()
                    .then("animation.lith.dock", software.bernie.geckolib.animation.Animation.LoopType.PLAY_ONCE).thenLoop("animation.lith.docked"),
            LIMP = io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "limp");
    /** Under way: its drift, a slow list, its loose chunks stirring, its tendrils sweeping (T13a). */
    private static final io.github.rowena151.endoverhaul.anim.Anims.Idles DRIFTS =
            io.github.rowena151.endoverhaul.anim.Anims.idles(MODEL, "drift", "drift_roll", "drift_stir", "drift_tendrils");
    /** With nobody on its back it swims: big strokes of its loose rocks that riders, who are placed by the server, could not follow. */
    private static final io.github.rowena151.endoverhaul.anim.Anims.Idles SWIMS =
            io.github.rowena151.endoverhaul.anim.Anims.idles(MODEL, "swim", "swim_peer", "swim_shake", "swim_bank");
    /** Whether anybody stands on its back, looked up twice a second. */
    private boolean laden;
    private long ladenLook = Long.MIN_VALUE / 2; // halved: now - MIN_VALUE overflows

    /** Whether anybody rides it or stands on it (or right beside it: its corners reach past its box when it is turned). Public for tests. */
    public boolean laden() {
        long now = level().getGameTime();
        if (now < ladenLook || now - ladenLook >= 10) {
            ladenLook = now;
            laden = !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.3, 0, 0.3).expandTowards(0, 2, 0), e -> e != this && !(e instanceof Lith)).isEmpty();
        }
        return laden || isVehicle();
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        // Its seams breathe whatever else it does; over that it drifts, settles against a shore, or crumbles.
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "breathe", 0,
                state -> mode() == STILL ? software.bernie.geckolib.animation.PlayState.STOP : state.setAndContinue(BREATHE)));
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "base", 14, state -> {
            String tour = io.github.rowena151.endoverhaul.anim.Anims.tourPose(this);
            if (tour != null) return state.setAndContinue(io.github.rowena151.endoverhaul.anim.Anims.loopOrHold(MODEL, tour));
            if (isDeadOrDying() || mode() == DYING) return state.setAndContinue(CRUMBLE);
            if (mode() == DOCKED) return state.setAndContinue(DOCK);
            if (mode() == STILL) return state.setAndContinue(PLAY_DEAD);
            if (entityData.get(DATA_LIMPING)) return state.setAndContinue(LIMP);
            return state.setAndContinue((laden() ? DRIFTS : SWIMS).pick(this));
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.manners(this, MODEL, true, (l, clip) -> l.adrift() && !l.laden(), java.util.List.of()));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.actions(this, MODEL, "hurt", "undock", "settle", "greet"));
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    public LithVariant variant() {
        LithVariant[] all = LithVariant.values();
        return all[Mth.clamp(entityData.get(DATA_VARIANT), 0, all.length - 1)];
    }

    public int laneId() {
        return level().isClientSide ? entityData.get(DATA_LANE) : laneId;
    }

    /** Server: 0 drifting, 1 docked, 2 limping to shore, 3 wandering the sky, 4 calling at a sky island, -1 no lane (for Jade). */
    public int jadeState() {
        LithLanes.Lane lane = lane();
        if (lane == null || !(level() instanceof ServerLevel sl)) return -1;
        if (lane.dying) return 2;
        return (state(lane, sl.getGameTime()).dock() == LithPath.Dock.NONE ? 0 : 1) + (lane.wanders() ? 3 : 0);
    }

    /** 0.3 to 1: a regrown Lith starts small and reaches full size over a day. */
    public float growth() {
        return entityData.get(DATA_GROWTH);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_GROWTH.equals(key)) {
            refreshDimensions();
            if (parts != null) {
                for (LithPart p : parts) p.refreshDimensions();
                placeParts();
            }
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        return super.getDefaultDimensions(pose).scale(growth());
    }

    /** Binds a fresh entity to its lane (LithManager). */
    public void bind(LithLanes.Lane lane, long now) {
        laneId = lane.id;
        entityData.set(DATA_LANE, lane.id);
        entityData.set(DATA_VARIANT, lane.variant.ordinal());
        float max = (float) EndOverhaulConfig.lithHealth();
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(max);
        setHealth(Mth.clamp(lane.health, 1.0F, max));
        setCustomName(lane.name);
        updateGrowth(lane, now);
        Vec3 at = where(lane, now);
        moveTo(at.x, at.y, at.z, yawOf(lane, now), 0.0F);
        setYaw(getYRot());
    }

    /** Its lane remembers its name, as the Lith itself is never saved. */
    @Override
    public void setCustomName(@Nullable net.minecraft.network.chat.Component name) {
        super.setCustomName(name);
        LithLanes.Lane lane = lane();
        if (lane == null || java.util.Objects.equals(lane.name, name)) return;
        lane.name = name;
        LithLanes.get((ServerLevel) level()).changed();
    }

    private void setYaw(float yaw) {
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
        entityData.set(DATA_YAW, yaw);
        placeParts();
    }

    /**
     * The way it faces this tick: its lane's heading plus a slow sway while it crosses (none near the ends, where it
     * sits against a shore), turned toward at most {@code lith.turnRate} degrees a tick, so a redrawn lane turns it
     * round gradually instead of at once.
     */
    private float nextYaw(LithLanes.Lane lane, Vec3 at, long now) {
        double nearEnd = nearStop(lane, at);
        double fade = Mth.clamp((nearEnd - 2.0) / 8.0, 0.0, 1.0);
        int period = Math.max(20, EndOverhaulConfig.lithSwayPeriod());
        double sway = EndOverhaulConfig.lithSwayDegrees() * fade * Math.sin((now + lane.id * 977L) * (Math.PI * 2) / period);
        float target = yawOf(lane, now) + (float) sway;
        float rate = (float) EndOverhaulConfig.lithTurnRate();
        return getYRot() + Mth.clamp(Mth.wrapDegrees(target - getYRot()), -rate, rate);
    }

    private void updateGrowth(LithLanes.Lane lane, long now) {
        float g = growthAt(lane, now);
        if (Math.abs(g - growth()) > 0.01F || (g == 1.0F && growth() != 1.0F)) entityData.set(DATA_GROWTH, g);
    }

    /** How grown the lane's Lith is at {@code now}: 0.3 to 1. */
    public static float growthAt(LithLanes.Lane lane, long now) {
        return (float) Mth.clamp(0.3 + 0.7 * (now - lane.bornAt) / (double) GROW_TICKS, 0.3, 1.0);
    }

    /** The shore of {@code lane} nearer {@code from}, for something put ashore while the lane's Lith isn't there. */
    public static Vec3 shoreNearer(LithLanes.Lane lane, Vec3 from, long now) {
        if (lane.wanders()) return landing(lane, from);
        boolean toB = from.distanceToSqr(lane.b) < from.distanceToSqr(lane.a);
        return lane.shore(toB, fullHeight());
    }

    /** Where a rider of a wanderer steps off at its stop nearest {@code from}. */
    private static Vec3 landing(LithLanes.Lane lane, Vec3 from) {
        LithRoute.Stop s = lane.route.nearest(from.x, from.y, from.z);
        return s == null ? from : new Vec3(s.x(), s.y(), s.z());
    }

    /** How far {@code at} is from the nearest place the lane's Lith docks. */
    private static double nearStop(LithLanes.Lane lane, Vec3 at) {
        if (!lane.wanders()) return Math.min(at.distanceTo(lane.a), at.distanceTo(lane.b));
        double best = Double.MAX_VALUE;
        for (LithRoute.Stop s : lane.route.stops()) best = Math.min(best, at.distanceTo(lane.point(s.at() / (double) lane.route.points().length)));
        return best;
    }

    private static float yawOf(LithLanes.Lane lane, long now) {
        if (lane.wanders()) {
            double[] h = lane.route.heading(state(lane, now).along());
            return (float) (Mth.atan2(h[1], h[0]) * Mth.RAD_TO_DEG) - 90.0F;
        }
        Vec3 d = lane.b.subtract(lane.a);
        return (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    /** Where the lane's clock puts it now. */
    public static Vec3 where(LithLanes.Lane lane, long now) {
        return afloat(lane.point(state(lane, now).along()), growthAt(lane, now));
    }

    /** A lane is as high as suits a grown one: a small one floats higher, its back level with the shore all the same. */
    private static Vec3 afloat(Vec3 at, float growth) {
        return at.add(0, fullHeight() * (1 - growth), 0);
    }

    /** How high the back of a grown one is over its feet, and so the shore over its dock. */
    private static double fullHeight() {
        return ModLith.LITH.get().getHeight();
    }

    /** Where its clock has it. A wanderer counts as docked at end A whichever island it waits at. */
    public static LithPath.At state(LithLanes.Lane lane, long now) {
        if (lane.wanders()) {
            LithRoute.At at = lane.route.at(SkyFlyersConfig.lithSpeed(), SkyFlyersConfig.lithPause(), now - lane.held);
            return new LithPath.At(at.along(), at.stop() >= 0 ? LithPath.Dock.A : LithPath.Dock.NONE, true);
        }
        return LithPath.at(lane.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), now - lane.held);
    }

    @Nullable
    private LithLanes.Lane lane() {
        return level() instanceof ServerLevel sl ? LithLanes.get(sl).lane(laneId) : null;
    }

    @Override
    public void tick() {
        Vec3 from = position();
        float fromYaw = getYRot();
        super.tick();
        if (!level().isClientSide && tickCount % 10 == 0 && entityData.get(DATA_LIMPING) != limping()) entityData.set(DATA_LIMPING, limping());
        if (level().isClientSide) {
            // Its yaw comes exactly from the server; its own player stands on it here, as only this side moves them.
            float yaw = entityData.get(DATA_YAW);
            setYRot(yaw);
            yBodyRot = yHeadRot = yaw;
            placeParts();
            if (!isDeadOrDying()) LithCarry.carry(this, from, fromYaw, position(), yaw);
            if (isInWater()) wake(position().subtract(from));
            return;
        }
        placeParts();
        lessons.tick();
        if (!(level() instanceof ServerLevel sl) || isDeadOrDying()) return; // crumbling on the shore it was put on
        if (io.github.rowena151.endoverhaul.anim.Anims.tourPose(this) != null) return; // a dev tour's laneless model
        if (laneId == 0 && isAddedToLevel()) ownLane(sl); // put here without being spawned
        LithLanes lanes = LithLanes.get(sl);
        LithLanes.Lane lane = lanes.lane(laneId);
        if (lane == null || !lane.alive()) {
            setAshore(true); // lane gone: to the shore it was last nearest
            discard();
            return;
        }
        if (!getUUID().equals(lane.entity)) {
            // Another Lith holds this lane (one brought back with a rider who logged out on it, say): the one with
            // riders stays, the other goes; a lane nobody holds is claimed.
            Entity other = lane.entity == null ? null : sl.getEntity(lane.entity);
            if (other instanceof Lith o && !o.isRemoved()) {
                if (isVehicle() && !o.isVehicle()) o.discard();
                else {
                    // Its riders go ashore; the lodgers stay, held to the lane's Lith (the winner) by their own tick.
                    setAshore(false);
                    discard();
                    return;
                }
            }
            lane.entity = getUUID();
        }
        long now = sl.getGameTime();
        updateGrowth(lane, now);
        Vec3 next;
        if (lane.dying && lane.wanders()) {
            // Brought down with riders aboard: it lasts to its next call, and crumbles there.
            LithPath.At st = state(lane, now);
            next = afloat(lane.point(st.along()), growth());
            if (st.dock() != LithPath.Dock.NONE) {
                setPos(next);
                crumble(sl, lane);
                return;
            }
            setMode(DYING);
        } else if (lane.dying) {
            // Limping to the nearer end at half speed; it crumbles there.
            Vec3 end = afloat(lane.dyingToB ? lane.b : lane.a, growth());
            Vec3 to = end.subtract(position());
            double step = EndOverhaulConfig.lithSpeed() * 0.5;
            if (to.length() <= step) {
                setPos(end);
                crumble(sl, lane);
                return;
            }
            next = position().add(to.normalize().scale(step));
            lane.held = 0; // the lane's clock no longer matters to a dying Lith
            setMode(DYING);
        } else {
            if (manners.holds(sl, lane, now)) { // its clock stands still with it
                lane.held++;
                lanes.changed();
            }
            LithPath.At st = state(lane, now);
            // Docking and casting off are heard from the shore; the first tick after a load only notes where it is.
            if (lastDock != null && st.dock() != lastDock)
                playSound((st.dock() == LithPath.Dock.NONE ? io.github.rowena151.endoverhaul.registry.ModSounds.LITH_UNDOCK
                        : io.github.rowena151.endoverhaul.registry.ModSounds.LITH_DOCK).get(), 1.2F, 1.0F);
            lastDock = st.dock();
            next = afloat(lane.point(st.along()), growth());
            setMode(st.dock() != LithPath.Dock.NONE ? DOCKED : manners.playingDead() ? STILL : DRIFTING);
            // Something built across the lane: it stops in front of it and waits. Not near the ends, where its box
            // always takes in a little of the shore it docks beside.
            boolean nearEnd = nearStop(lane, next) < 4.5;
            breakIce(sl, next);
            if (st.dock() == LithPath.Dock.NONE && !nearEnd && !sl.noBlockCollision(this, getBoundingBox().move(next.subtract(position())).deflate(0.15))) {
                lane.held++;
                lanes.changed();
                next = position();
            }
        }
        setPos(next.x, next.y, next.z);
        setYaw(nextYaw(lane, next, now));
        setDeltaMovement(Vec3.ZERO);
        // What stands on its back moves and turns with it.
        LithCarry.carry(this, from, fromYaw, position(), getYRot());
        lastShore = nearerShore(lane);
        // What lodged in its pits moves with it this tick, not a tick behind (whichever of them ticked first).
        if (Lith.pitCount() > 0)
            for (var s : level().getEntitiesOfClass(io.github.rowena151.endoverhaul.shellless.ShelllessShulker.class, getBoundingBox().inflate(3.0),
                    s -> s.lodgedLane() == laneId))
                s.followLith(this);
        if (tickCount % 80 == 0 && !position().equals(new Vec3(xo, yo, zo)))
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.LITH_DRIFT.get(), 0.45F, 1.0F);
    }

    /** The water it pushes aside and leaves behind it (client). */
    private void wake(Vec3 moved) {
        if (moved.horizontalDistanceSqr() < 1.0E-4) return;
        Vec3 ahead = moved.multiply(1, 0, 1).normalize();
        double half = getBbWidth() / 2, y = getY();
        for (BlockPos p = blockPosition(); !level().getFluidState(p).isEmpty() && p.getY() < getY() + 4; p = p.above()) y = p.getY() + level().getFluidState(p).getHeight(level(), p);
        for (int i = 0; i < 3; i++) {
            double side = (random.nextDouble() * 2 - 1) * half, fore = i == 0 ? half + 0.2 : -half - random.nextDouble() * 1.5;
            level().addParticle(i == 0 ? ParticleTypes.SPLASH : ParticleTypes.BUBBLE_POP, getX() + ahead.x * fore - ahead.z * side, y + 0.05, getZ() + ahead.z * fore + ahead.x * side,
                    ahead.x * 0.05, 0.02, ahead.z * 0.05);
        }
    }

    /** Out of the End the water it swims in can freeze: it goes through that ice. */
    private void breakIce(ServerLevel sl, Vec3 next) {
        if (sl.dimension() == Level.END || next.equals(position()) && tickCount % 20 != 0) return;
        var box = getBoundingBox().move(next.subtract(position())).inflate(0.3, 0, 0.3);
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState s = sl.getBlockState(p);
            if (!LithMoorings.breaks(sl, s)) continue;
            BlockState under = sl.getBlockState(p.below()); // as when it is mined: no water in the Nether, nor over nothing
            sl.setBlockAndUpdate(p, (sl.dimensionType().ultraWarm() || !under.blocksMotion() && !under.liquid() ? Blocks.AIR : Blocks.WATER).defaultBlockState());
            sl.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, p, net.minecraft.world.level.block.Block.getId(s));
        }
    }

    private final LithManners manners = new LithManners(this);

    /** What it minds besides its lane: who comes running, who steps up, others of its kind, dragons. */
    public LithManners manners() {
        return manners;
    }

    // ---- riders: two seats, like a boat ----

    /** Its rider has nothing to steer: it says so once, and how to get off. */
    private final io.github.rowena151.endoverhaul.mount.RidingLessons lessons = new io.github.rowena151.endoverhaul.mount.RidingLessons(this, java.util.List.of(
            new io.github.rowena151.endoverhaul.mount.RidingLessons.Step("lith", p -> true, p -> true,
                    io.github.rowena151.endoverhaul.config.RidingConfig.lessonDelay() + io.github.rowena151.endoverhaul.config.RidingConfig.lessonShow(),
                    io.github.rowena151.endoverhaul.mount.RidingLessons.SNEAK)));

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (growth() < 1.0F && held.is(Items.DRAGON_BREATH) && MobUsesConfig.lithBreathGrowth() > 0) return breathe(player, hand, held);
        if (player.isSecondaryUseActive() || growth() < 1.0F) return InteractionResult.PASS;
        LithLanes.Lane lane = lane();
        if (held.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.BRUSH_BRUSH) && MobUsesConfig.lithBrushTicks() > 0) {
            if (level() instanceof ServerLevel sl && lane != null && !lane.dying && brush(sl, lane)) held.hurtAndBreak(8, player, getSlotForHand(hand));
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (lane != null && lane.dying) return InteractionResult.PASS;
        // A Lodestone Compass linked to a Lith Mooring points the lane's far end at it.
        BlockPos target = LithMoorings.compassTarget(held, level());
        if (target != null) {
            if (level() instanceof ServerLevel sl && lane != null) LithMoorings.retarget(sl, this, lane, target, player);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (getPassengers().size() < 2 && !level().isClientSide) player.startRiding(this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Dragon's Breath makes a small one grow faster. */
    private InteractionResult breathe(Player player, InteractionHand hand, ItemStack held) {
        LithLanes.Lane lane = lane();
        if (level() instanceof ServerLevel sl && lane != null && !lane.dying) {
            lane.bornAt -= MobUsesConfig.lithBreathGrowth();
            LithLanes.get(sl).changed();
            updateGrowth(lane, sl.getGameTime());
            if (!player.getAbilities().instabuild) player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(held, player, new ItemStack(Items.GLASS_BOTTLE)));
            sl.sendParticles(ParticleTypes.DRAGON_BREATH, getX(), getY() + getBbHeight(), getZ(), 30, getBbWidth() / 4, 0.1, getBbWidth() / 4, 0.02);
            triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "settle");
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.LITH_DRIFT.get(), 1.0F, 1.2F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Brushes loose what gathered in its pits and cracks since the last time: what, goes by what it carries. Returns whether there was anything. */
    public boolean brush(ServerLevel sl, LithLanes.Lane lane) {
        playSound(net.minecraft.sounds.SoundEvents.BRUSH_GENERIC, 1.0F, 0.9F);
        if (sl.getGameTime() < lane.brushAt) return false;
        lane.brushAt = sl.getGameTime() + MobUsesConfig.lithBrushTicks();
        LithLanes.get(sl).changed();
        var table = sl.getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                io.github.rowena151.endoverhaul.EndOverhaul.id("gameplay/lith_brushing/" + variant().id())));
        var ctx = new net.minecraft.world.level.storage.loot.LootParams.Builder(sl).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, position())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, this)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.GIFT);
        for (ItemStack s : table.getRandomItems(ctx)) spawnAtLocation(s, getBbHeight() + 0.1F);
        triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "settle");
        return true;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < 2;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dims, float partialTick) {
        double side = getPassengers().size() > 1 ? (getPassengers().indexOf(entity) == 0 ? 1.0 : -1.0) : 0.0;
        return new Vec3(side, dims.height(), 0.0).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /** Getting off at an end puts you on the shore beside it; mid-gap you step off where you are, as from a boat. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        LithLanes.Lane lane = lane();
        if (lane != null && level() instanceof ServerLevel sl) {
            LithPath.Dock dock = state(lane, sl.getGameTime()).dock();
            if (dock != LithPath.Dock.NONE && !lane.dying && lane.wanders()) return landing(lane, position());
            if (dock != LithPath.Dock.NONE && !lane.dying) return lane.shore(dock == LithPath.Dock.B, fullHeight());
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    // ---- pits: a Shellless Shulker lodges in one and uses it as a shell (ShelllessShulker) ----

    /** The pits on its back, local x and z at full size: the first two diagonal, so two lodgers sit apart. */
    private static final double[][] PITS = {{1.5, 1.5}, {-1.5, -1.5}, {-1.5, 1.5}, {1.5, -1.5}};

    public static int pitCount() {
        return Math.min(PITS.length, Math.max(0, EndOverhaulConfig.shelllessLithPits()));
    }

    /** Where something lodged in pit {@code i} sits: sunk halfway into its back, turning with it. */
    public Vec3 pitPosition(int i, double sink) {
        double[] p = PITS[Mth.clamp(i, 0, PITS.length - 1)];
        float g = growth();
        Vec3 local = new Vec3(p[0] * g, 0, p[1] * g).yRot(-getYRot() * Mth.DEG_TO_RAD);
        return position().add(local.x, getBbHeight() - sink, local.z);
    }

    /** Whether it is limping to an end to crumble (nothing new lodges in it then). */
    public boolean limping() {
        LithLanes.Lane lane = lane();
        return lane != null && lane.dying;
    }

    /** Puts every rider on the nearer shore (the Lith is going away under them), and what lodged in its pits too. */
    public void setAshore() {
        setAshore(true);
    }

    /**
     * Puts every rider on the nearer shore, and with {@code lodgers} what lodged in its pits too. With its lane gone,
     * they go to the shore it was last nearest (or onto its back, if it never ticked), never into the void.
     */
    public void setAshore(boolean lodgers) {
        LithLanes.Lane lane = lane();
        Vec3 shore = lane != null ? nearerShore(lane) : lastShore != null ? lastShore : position().add(0, getBbHeight(), 0);
        if (lodgers)
            for (var s : level().getEntitiesOfClass(io.github.rowena151.endoverhaul.shellless.ShelllessShulker.class, getBoundingBox().inflate(3.0),
                    s -> s.lodgedLane() == laneId)) {
                s.leavePit(false);
                s.teleportTo(shore.x, shore.y, shore.z);
                s.resetFallDistance();
            }
        for (Entity e : java.util.List.copyOf(getPassengers())) {
            e.stopRiding();
            e.teleportTo(shore.x, shore.y, shore.z);
            e.resetFallDistance();
        }
    }

    private Vec3 nearerShore(LithLanes.Lane lane) {
        if (lane.wanders()) return landing(lane, position());
        boolean toB = position().distanceToSqr(lane.b) < position().distanceToSqr(lane.a);
        return lane.shore(toB, fullHeight());
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return null; // nobody steers it
    }

    /** Its parts are what is solid and what is hit; its own (unturned) box is not. */
    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    /** Positions straight from the server, no 3-tick smoothing: what stands on it is carried by exactly its steps. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        super.lerpTo(x, y, z, getYRot(), xRot, 1);
    }

    @Override
    public void lerpHeadTo(float yaw, int steps) {
    }

    /**
     * A Lith from a spawn egg or /summon has no lane: it gets one of its own, from where it is put to
     * {@code lith.eggLaneLength} blocks the way the nearest player faces (or its own way), and sets off at once.
     */
    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.MobSpawnType type,
            @Nullable net.minecraft.world.entity.SpawnGroupData data) {
        net.minecraft.world.entity.SpawnGroupData out = super.finalizeSpawn(level, difficulty, type, data);
        if (laneId == 0 && level.getLevel() instanceof ServerLevel sl) ownLane(sl);
        return out;
    }

    private void ownLane(ServerLevel sl) {
        Player near = sl.getNearestPlayer(this, 8.0);
        float facing = near != null ? near.getYRot() : getYRot();
        Vec3 dir = Vec3.directionFromRotation(0.0F, facing);
        Vec3 a = position(), b = a.add(dir.scale(EndOverhaulConfig.lithEggLaneLength()));
        long now = sl.getGameTime();
        LithLanes lanes = LithLanes.get(sl);
        LithVariant[] all = LithVariant.values();
        LithLanes.Lane lane = lanes.add(a, b, all[random.nextInt(all.length)], (float) EndOverhaulConfig.lithHealth(), now - GROW_TICKS);
        lane.placed = true;
        lane.held = now - LithPath.clockFor(lane.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), 0.0, true);
        lanes.changed();
        bind(lane, now);
        lane.entity = getUUID();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    // ---- killing it ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel sl)) return false;
        // /kill and the like go straight through.
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        // Lanes run well above the sea, so the void can't reach it; it never takes void damage.
        if (isInvulnerableTo(source) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) return false;
        LithLanes.Lane lane = lane();
        if (lane != null && lane.dying) return false;
        // Rock: a pickaxe hurts it properly, anything else barely.
        boolean pick = source.getDirectEntity() instanceof LivingEntity l && l.getMainHandItem().is(ItemTags.PICKAXES);
        if (!pick && !source.isCreativePlayer()) amount *= (float) EndOverhaulConfig.lithOtherDamage();
        float effective = net.minecraft.world.damagesource.CombatRules.getDamageAfterAbsorb(this, amount, source, getArmorValue(),
                (float) getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        if (lane != null && effective >= getHealth() && (invulnerableTime <= 10 || io.github.rowena151.endoverhaul.enhance.ShotEffects.volley(source)) && isVehicle() && state(lane, sl.getGameTime()).dock() == LithPath.Dock.NONE) {
            // Never drops its riders into the void: it limps on to the nearer end and crumbles there.
            setHealth(1.0F);
            lane.dying = true;
            lane.dyingToB = position().distanceToSqr(lane.b) < position().distanceToSqr(lane.a);
            lane.health = 1.0F;
            if (source.getEntity() instanceof Player p) killer = p;
            LithLanes.get(sl).changed();
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.LITH_HURT.get(), 1.5F, 0.9F);
            return true;
        }
        boolean hit = super.hurt(source, amount);
        if (hit) {
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.LITH_HURT.get(), 1.0F, 1.0F);
            if (!isDeadOrDying()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "hurt");
            if (lane != null) {
                lane.health = getHealth();
                LithLanes.get(sl).changed();
            }
        }
        return hit;
    }

    private void crumble(ServerLevel sl, LithLanes.Lane lane) {
        setAshore();
        setHealth(0.0F);
        if (killer != null && killer.isAlive() && killer.level() == sl) {
            setLastHurtByPlayer(killer); // the XP and player-kill drops are still theirs after the limp
            die(damageSources().playerAttack(killer));
        } else die(damageSources().generic());
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel && !isRemoved()) {
            LithLanes.Lane lane = lane();
            // It crumbles onto the nearer shore, so what it carried isn't lost to the void; riders go there too.
            if (lane != null) {
                setAshore();
                if (lane.wanders()) hanging = true; // the next island may be far off: its stone hangs where it fell apart
                else {
                    Vec3 shore = nearerShore(lane);
                    setPos(shore.x, shore.y + 0.2, shore.z);
                }
                // The lane counts it gone now, while its crumble plays: it waits to grow a new one.
                if (getUUID().equals(lane.entity)) laneKilled((ServerLevel) level(), lane);
            }
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.LITH_CRUMBLE.get(), 2.0F, 1.0F);
        }
        super.die(source);
    }

    /** Server: a wanderer that crumbled in the open sky, whose drops hang in the air. */
    private boolean hanging;

    @Nullable
    @Override
    public net.minecraft.world.entity.item.ItemEntity spawnAtLocation(ItemStack stack, float up) {
        var item = super.spawnAtLocation(stack, up);
        if (item != null && hanging) {
            item.setNoGravity(true);
            item.setDeltaMovement(item.getDeltaMovement().multiply(0.6, 0.0, 0.6));
        }
        return item;
    }

    /** A small one, like any young creature, leaves nothing. */
    @Override
    protected boolean shouldDropLoot() {
        return growth() >= 1.0F && super.shouldDropLoot();
    }

    @Override
    public boolean shouldDropExperience() {
        return growth() >= 1.0F && super.shouldDropExperience();
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        // End stone comes from the loot table; what grew or got stuck on it comes from its variant.
        switch (variant()) {
            case GROVE -> spawnAtLocation(new ItemStack(Items.CHORUS_FRUIT, 4 + random.nextInt(5)));
            case SHELF -> spawnAtLocation(new ItemStack(Items.AMETHYST_SHARD, 4 + random.nextInt(5)));
            case POOLED -> spawnAtLocation(new ItemStack(Blocks.CRYING_OBSIDIAN, 2 + random.nextInt(3)));
            case KELP -> spawnAtLocation(new ItemStack(io.github.rowena151.endoverhaul.registry.ModWorldgen.VOID_TENDRIL_ITEM.get(), 3 + random.nextInt(4)));
            case CARVED -> spawnAtLocation(new ItemStack(Blocks.END_STONE_BRICKS, 6 + random.nextInt(6)));
            case RUIN -> spawnAtLocation(new ItemStack(Blocks.PURPUR_BLOCK, 3 + random.nextInt(4)));
            case POCKED -> spawnAtLocation(new ItemStack(Blocks.OBSIDIAN, 1 + random.nextInt(3)));
            case BARE -> {
            }
        }
    }

    @Override
    protected int getBaseExperienceReward() {
        int lo = EndOverhaulConfig.lithXpMin(), hi = Math.max(lo, EndOverhaulConfig.lithXpMax());
        return lo + random.nextInt(hi - lo + 1);
    }

    // ---- it is only ever a view of its lane ----

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void checkDespawn() {
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            LithLanes.Lane lane = lane();
            if (lane != null && getUUID().equals(lane.entity)) {
                lane.entity = null;
                // Dead counts as killed even if it goes before its crumble ends (unloaded, server stopped): no second Lith
                // with its lane's last health comes back to crumble and drop again.
                if ((reason == RemovalReason.KILLED || isDeadOrDying()) && lane.alive()) laneKilled(sl, lane);
            }
        }
        super.remove(reason);
    }

    /** The lane stays; a new Lith grows on it after some days. */
    private static void laneKilled(ServerLevel sl, LithLanes.Lane lane) {
        lane.regrowAt = sl.getGameTime() + Math.max(1, (long) (EndOverhaulConfig.lithRegrowDays() * 24000));
        lane.health = (float) EndOverhaulConfig.lithHealth();
        lane.dying = false;
        lane.name = null;
        lane.held = 0;
        LithLanes.get(sl).changed();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Lane", laneId);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        laneId = tag.getInt("Lane");
        entityData.set(DATA_LANE, laneId);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.LITH_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        // The blow itself: die() plays the crumble, louder, so it carries across the gap.
        return io.github.rowena151.endoverhaul.registry.ModSounds.LITH_HURT.get();
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.0, 9.0, 1.0); // Kelp Liths trail tendrils far below
    }
}
