package io.github.rowena151.endoverhaul.entity;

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
import software.bernie.geckolib.animatable.GeoEntity;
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
public class BreathGrazer extends Animal implements FlyingAnimal, GeoEntity {
    private static final EntityDataAccessor<Boolean> DATA_FEEDING = SynchedEntityData.defineId(BreathGrazer.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FLEEING = SynchedEntityData.defineId(BreathGrazer.class, EntityDataSerializers.BOOLEAN);
    /** Each orb's growth stage (see {@link GrazerOrbs}), packed: what the client draws. */
    private static final EntityDataAccessor<Integer> DATA_ORBS = SynchedEntityData.defineId(BreathGrazer.class, EntityDataSerializers.INT);
    /** Ticks after an orb pops in which further hits from a player do nothing: one swing, one orb. */
    private static final int POP_GRACE = 10;
    /** The pop animation of each orb, in {@link GrazerOrbs} order. */
    private static final String[] POPS = {"pop_left", "pop_right", "pop_top"};
    private static final String ACTION = "action";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.breath_grazer.idle"),
            DRIFT = RawAnimation.begin().thenLoop("animation.breath_grazer.drift"),
            REST = RawAnimation.begin().thenLoop("animation.breath_grazer.rest_drift"),
            FEED = RawAnimation.begin().thenLoop("animation.breath_grazer.feed"),
            FLEE = RawAnimation.begin().thenLoop("animation.breath_grazer.flee"),
            DEATH = RawAnimation.begin().thenPlayAndHold("animation.breath_grazer.death");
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

    public BreathGrazer(EntityType<? extends BreathGrazer> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 10, true);
        setNoGravity(true);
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
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.0, this::isFood, false));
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
        if (orbFleeTicks > 0) orbFleeTicks--;
        if (fleeTicks > 0) fleeTicks--;
        boolean fleeing = fleeTicks > 0 || isPanicking();
        if (entityData.get(DATA_FLEEING) != fleeing) entityData.set(DATA_FLEEING, fleeing);
        if (nest == null && tickCount % 20 == 0 && sl.dimension() == Level.END && Domains.isActive(sl, getX(), getZ())) nest = findNest(sl);
        boolean feeding = !fleeing && tickCount % 10 == 0 ? (cloudHere(sl) != null || inLayer(sl)) && nourishing(sl, position()) : isFeeding() && !fleeing;
        if (feeding != isFeeding()) entityData.set(DATA_FEEDING, feeding);
        if (!feeding) feedTicks = 0; // one cloud's worth of feeding, not time gathered across many
        else if (++feedTicks >= EndOverhaulConfig.grazerExhaleTicks()) {
            feedTicks = 0;
            exhale(sl);
        }
        // Now and then, at rest, it peeks about.
        if (!feeding && !fleeing && getDeltaMovement().lengthSqr() < 1.0E-3 && random.nextInt(600) == 0) triggerAnim(ACTION, "idle_peek");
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
        int ground = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ());
        if (ground <= level.getMinBuildHeight() + 1) return null;
        BlockPos at = new BlockPos(getBlockX(), ground, getBlockZ());
        if (!level.getFluidState(at.below()).isEmpty()) return null;
        return at;
    }

    /** Farther than this from its nest (led away, tempted off, or moved), a Grazer forgets it and settles where it is. */
    private static final double NEST_LEASH = 96;

    /**
     * The daily round in a living domain: rise to the breath layer overhead and drift through it grazing for a long
     * while (its clouds settle below as it exhales), then come down and rest packed close at the nest.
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

    /** Breathes out a fresh cloud nearby (net-positive breath); returns it, or null if the clouds around are at their cap. */
    @Nullable
    public AreaEffectCloud exhale(ServerLevel level) {
        AreaEffectCloud c = Breath.settle(level, blockPosition(), EndOverhaulConfig.grazerCloudCapFactor());
        if (c != null) level.playSound(null, blockPosition(), SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.NEUTRAL, 0.3F, 1.6F);
        return c;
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
                int ground = level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
                if (ground <= Math.max(level().getMinBuildHeight(), 0) + 1) continue; // the void or the tear ocean
                if (!level().getFluidState(new BlockPos((int) Math.floor(x), ground - 1, (int) Math.floor(z))).isEmpty()) continue;
                if (level() instanceof ServerLevel sl && sl.dimension() == Level.END && !nourishing(sl, new Vec3(x, ground, z))) continue;
                tx = x;
                ty = ground + (nest != null ? 1 + random.nextInt(2) : 2 + random.nextInt(5));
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
            getNavigation().moveTo(tx, ty, tz, 0.7);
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
        setPersistenceRequired(); // harvested: someone's herd now, kept with its missing orbs
        if (intactOrbs() <= 1) {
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
            // Steered by hand, like the rise to the layer: the flying move control is far too slow for a flight.
            double speed = EndOverhaulConfig.grazerFleeSpeed();
            setDeltaMovement(getDeltaMovement().lerp(new Vec3(awayX * speed, speed * 0.5, awayZ * speed), 0.2));
            float yaw = (float) (Math.atan2(awayZ, awayX) * 180.0 / Math.PI) - 90.0F;
            setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), yaw, 10.0F));
            yBodyRot = getYRot();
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
                if (bottled && !player.getAbilities().instabuild && !player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE)))
                    player.drop(new ItemStack(Items.GLASS_BOTTLE), false); // the bottle comes back
            }
            return r;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.DRAGON_BREATH) || stack.is(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get());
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
        if (child != null) child.setPersistenceRequired();
        return child;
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
    }

    // ---- body ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // A player's hit takes an orb, not health, while there is one to spare; the last orb is never taken, and a
        // Grazer down to it is hurt (and can be killed) like any animal.
        if (!level().isClientSide && isAlive() && !isBaby() && source.getEntity() instanceof Player player && !isInvulnerableTo(source)) {
            if (tickCount - lastPopTick < POP_GRACE) return false;
            if (intactOrbs() > 1 && popOrb(orbHit(source, player), player.position())) return true;
        }
        boolean wasCalm = fleeTicks <= 0;
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !level().isClientSide) {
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
        return 0.5F + (random.nextFloat() - 0.5F) * 0.1F;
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
        controllers.add(new AnimationController<>(this, "base", 8, state -> {
            if (isDeadOrDying()) return state.setAndContinue(DEATH);
            if (entityData.get(DATA_FLEEING)) return state.setAndContinue(FLEE);
            if (isFeeding()) return state.setAndContinue(FEED);
            if (state.isMoving()) return state.setAndContinue(DRIFT);
            return state.setAndContinue(isLeashed() ? REST : IDLE);
        }));
        AnimationController<BreathGrazer> action = new AnimationController<>(this, ACTION, 3, state -> PlayState.STOP);
        for (String a : new String[] {"idle_peek", "startled", "hurt", "pop_left", "pop_right", "pop_top"})
            action.triggerableAnim(a, RawAnimation.begin().then("animation.breath_grazer." + a, software.bernie.geckolib.animation.Animation.LoopType.PLAY_ONCE));
        controllers.add(action);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
