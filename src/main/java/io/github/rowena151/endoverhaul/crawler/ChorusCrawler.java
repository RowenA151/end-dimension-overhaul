package io.github.rowena151.endoverhaul.crawler;

import io.github.rowena151.endoverhaul.config.CrawlerCombatConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import io.github.rowena151.endoverhaul.pinstone.Pinstone;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.chorus.ChorusType;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock;
import io.github.rowena151.endoverhaul.chorus.UnstableChorusFlowerBlock;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.shelf.DriftFields;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * The Chorus Crawler (bestiary sphere 2): a hand-sized, many-legged colony insect that works chorus the way bees work
 * flowers. It lives in a Chorus Nest or a crafted Chorus Hive, walks and climbs along the stalks (it phases only across
 * a gap it can't walk, wider than {@code crawler.teleportGap}, or when fleeing), and feeds: it clings to the plant and
 * chews for {@code crawler.feedTicks} (a crack-like overlay fills on the block; the progress is kept if it is
 * interrupted), then grows a flower on the plant a step, tends the chunk and now and then drops Chorus Litter. Wild
 * nest Crawlers work only plain chorus and never change it. A crafted hive's Crawlers also weave: every
 * {@code crawler.feedsToWeave} feeds one of them spends {@code crawler.weaveTicks} turning the lowest plain block
 * of the plant their hive tends stable or unstable, or, once it is all turned, charging one of its ripe buds. Full, it
 * swells, goes home and deposits. It can't be tamed and never attacks, but hurt one and
 * the colony near it swells and puffs, blinking whoever is close a few blocks away ({@code crawlerCombat.chorus}). Two fed a Chorus Flower each make a nymph.
 * Ethereal: only those living in a crafted hive (or bred, or named) are saved.
 */
public class ChorusCrawler extends Animal implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    private static final EntityDataAccessor<Boolean> DATA_FULL = SynchedEntityData.defineId(ChorusCrawler.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_CLIMBING = SynchedEntityData.defineId(ChorusCrawler.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FEEDING = SynchedEntityData.defineId(ChorusCrawler.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WEAVING = SynchedEntityData.defineId(ChorusCrawler.class, EntityDataSerializers.BOOLEAN);
    /** The side its stalk is on while it clings to one (a horizontal direction's 2D value, plus {@link #HEAD_DOWN} head down), or -1. */
    private static final EntityDataAccessor<Integer> DATA_STALK = SynchedEntityData.defineId(ChorusCrawler.class, EntityDataSerializers.INT);

    /** The stalks it carries home, cut for its crafted hive. */
    private static final EntityDataAccessor<ItemStack> DATA_CUT = SynchedEntityData.defineId(ChorusCrawler.class, EntityDataSerializers.ITEM_STACK);

    private static final int HEAD_DOWN = 4;

    @Nullable private BlockPos hive;
    /** The hive's dimension: a Crawler that changes dimension forgets it. */
    @Nullable private ResourceKey<Level> hiveDim;
    private boolean hiveCrafted;
    private int load, stableFeeds, unstableFeeds, feedCooldown, hopCooldown;
    @Nullable private BlockPos lastRoot;
    private long scatterUntil;
    /** The block it was chewing and how far along it was: an interrupted feed picks up where it left off. */
    @Nullable private BlockPos chewing;
    private int chewTicks;
    /** Walking: where to, whether a path reaches it, and how long it has made no headway. */
    @Nullable private BlockPos walkGoal;
    private boolean walkable;
    private int stuckTicks, repathTicks;
    private double lastGoalDist;
    /** Ticks a grip on the stalk lasts unless renewed: enough to outlast a goal's last ticks. */
    private static final int GRIP = 5;
    /** Ticks its grip still lasts: whatever holds it there renews it every tick. */
    private int gripTicks;
    /** Ticks it has rested on a stalk, and whether it is on its way down (until it stands). */
    private int stalkRest;
    private boolean comingDown;
    /** Stood on something last tick. */
    private boolean footing;
    /** Something here steers it this tick, so its navigation must not run on by itself. */
    private boolean steered;
    /** The free spot by a block it goes to, kept while it goes there. */
    @Nullable private BlockPos approach, approachFor;
    /** Block whose crack overlay it is showing, to clear it when it stops. */
    @Nullable private BlockPos cracking;
    /** Ticks until it starts to swell (a colony's puffs come one after another), ticks of the swell left, and until it may again. */
    private int startleIn, swelling, puffCooldown;
    /** How many times it has phased (for tests). */
    private int hops;

    public ChorusCrawler(EntityType<? extends ChorusCrawler> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level) {
            /** Right up to a place, not a block short of it: what it does there needs it at the brink or the wall itself. */
            @Override
            public boolean moveTo(double x, double y, double z, double speed) {
                return moveTo(createPath(x, y, z, 0), speed);
            }

            @Override
            public void tick() {
                // stop() alone leaves the climber heading (and jumping) for its last target.
                if (swelling <= 0 && !clinging() && !(steered && isDone())) super.tick();
            }
        };
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(1, new HuskGoal());
        goalSelector.addGoal(2, new TemptGoal(this, 1.0, this::isFood, false));
        goalSelector.addGoal(3, new HomeGoal());
        goalSelector.addGoal(4, new WeaveGoal());
        goalSelector.addGoal(5, new FeedGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8) {
            @Override
            public boolean canUse() {
                return !clinging() && super.canUse();
            }
        });
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_FULL, false);
        b.define(DATA_CLIMBING, false);
        b.define(DATA_FEEDING, false);
        b.define(DATA_WEAVING, false);
        b.define(DATA_STALK, -1);
        b.define(DATA_CUT, ItemStack.EMPTY);
    }

    // ---- state ----

    public boolean isFull() {
        return entityData.get(DATA_FULL);
    }

    /** The stalks in its jaws; empty when it carries none. */
    public ItemStack cut() {
        return entityData.get(DATA_CUT);
    }

    public void carry(ItemStack stalks) {
        entityData.set(DATA_CUT, stalks);
    }

    /** On its way home: with a full load, or with stalks. */
    public boolean laden() {
        return isFull() || !cut().isEmpty() && !hasHusk();
    }

    /** A Vaulter Husk from its hive in its jaws: it chews that up before anything else. */
    public boolean hasHusk() {
        return cut().is(io.github.rowena151.endoverhaul.registry.ModVaulters.VAULTER_HUSK.get());
    }

    /** Whether it is free to come for a husk. */
    public boolean takesHusk() {
        return !isBaby() && cut().isEmpty() && !isFull() && !isInLove() && !scattered();
    }

    public boolean isFeeding() {
        return entityData.get(DATA_FEEDING);
    }

    public boolean isWeaving() {
        return entityData.get(DATA_WEAVING);
    }

    /** Lives in a crafted hive: the only Crawlers that weave. */
    public boolean hiveDweller() {
        return hive != null && hiveCrafted;
    }

    /** Phases so far (tests check that it walks short ways). */
    public int hops() {
        return hops;
    }

    /** For tests: drops its own goals (stroll, tempt, home, ...), so only {@link #moveToward} called from outside steers it. */
    public void dropGoals() {
        goalSelector.removeAllGoals(g -> true);
    }

    /**
     * How fast it works (chewing and weaving progress per tick). 1 normally; a weather or another effect may raise it
     * (the extension point for domain weather, T14).
     */
    public int workRate() {
        return Math.max(1, WORK_RATE.applyAsInt(this));
    }

    /** Extra work speed by place and time; replaced by domain weather (Ember Fall: 2). */
    public static java.util.function.ToIntFunction<ChorusCrawler> WORK_RATE = c -> 1;

    /** What most of its load was fed on, else plain. */
    public ChorusType loadType() {
        return stableFeeds * 2 > load ? ChorusType.STABLE : unstableFeeds * 2 > load ? ChorusType.UNSTABLE : ChorusType.PLAIN;
    }

    public int load() {
        return load;
    }

    /** For tests: as if it had fed to the full on chorus of {@code type}. */
    public void fillUp(ChorusType type) {
        load = EndOverhaulConfig.crawlerFeedsToFill();
        stableFeeds = type == ChorusType.STABLE ? load : 0;
        unstableFeeds = type == ChorusType.UNSTABLE ? load : 0;
        entityData.set(DATA_FULL, true);
    }

    public void emptyLoad() {
        load = 0;
        stableFeeds = unstableFeeds = 0;
        entityData.set(DATA_FULL, false);
    }

    @Nullable
    public BlockPos hive() {
        return hive;
    }

    public void setHive(BlockPos pos, boolean crafted) {
        hive = pos.immutable();
        hiveDim = level().dimension();
        hiveCrafted = crafted;
    }

    public void forgetHive() {
        if (!cut().isEmpty() && !level().isClientSide) { // nowhere to take it any more
            spawnAtLocation(cut().copy());
            carry(ItemStack.EMPTY);
        }
        hive = null;
        hiveDim = null;
        hiveCrafted = false;
    }

    /** How far a Crawler strays from its hive before it forgets it, blocks. */
    private static final int FORGET_RANGE = 64;

    /** Phased out by a harvest: it keeps away from its hive for {@code crawler.scatterTicks}. */
    public void scatter() {
        scatterUntil = level().getGameTime() + EndOverhaulConfig.crawlerScatterTicks();
        hopCooldown = 0;
        if (level() instanceof ServerLevel sl) {
            for (int i = 0; i < 8; i++) {
                Vec3 to = position().add(random.nextInt(13) - 6, random.nextInt(5) - 2, random.nextInt(13) - 6);
                if (hopTo(sl, to)) break;
            }
        }
    }

    public boolean scattered() {
        return level().getGameTime() < scatterUntil;
    }

    // ---- hopping ----

    /** How far one hop reaches: doubled in a Drift field, halved for a nymph. */
    public double hopRange() {
        double r = EndOverhaulConfig.crawlerHopRange();
        if (DriftFields.activeAt(level(), blockPosition())) r *= 2;
        if (isBaby()) r *= 0.5;
        return r;
    }

    private boolean fits(Vec3 at) {
        return level().isLoaded(BlockPos.containing(at)) && level().noCollision(this, getType().getDimensions().makeBoundingBox(at)) && level().getFluidState(BlockPos.containing(at)).isEmpty();
    }

    /** Phases straight to {@code to} (or the nearest free spot by it), as far as one hop reaches. True if it hopped. */
    public boolean hopTo(ServerLevel level, Vec3 to) {
        // In or into a Pinstone field (docs/19) it cannot phase: it walks instead.
        if (io.github.rowena151.endoverhaul.enhance.WornEffects.held(this) || io.github.rowena151.endoverhaul.pinstone.Pinstone.pinned(level, to)) return false;
        Vec3 d = to.subtract(position());
        double range = hopRange();
        boolean whole = d.length() <= range;
        Vec3 aim = whole ? to : position().add(d.normalize().scale(range));
        BlockPos c = BlockPos.containing(aim);
        Vec3 best = null;
        double bestD = Double.MAX_VALUE;
        // Part of the way only: it looks wider about, for somewhere to hold on and go on from.
        int about = whole ? 1 : 3;
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-about, -about, -about), c.offset(about, about, about))) {
            Vec3 at = new Vec3(q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
            if (at.distanceTo(position()) > range + 1.5 || !fits(at)) continue;
            boolean hold = foothold(q);
            if (!whole && !hold) continue;
            double dd = at.distanceToSqr(to) + (hold ? 0 : 4); // rather not into thin air
            if (dd < bestD) {
                bestD = dd;
                best = at;
            }
        }
        if (best == null) return false;
        Vec3 from = position();
        letGo();
        comingDown = false;
        playAction("hop");
        level.playSound(null, from.x, from.y, from.z, io.github.rowena151.endoverhaul.registry.ModSounds.CHORUS_CRAWLER_HOP.get(), SoundSource.NEUTRAL, 0.3F, 1.0F);
        teleportTo(best.x, best.y, best.z);
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
        if (!grips(level, blockPosition().below())) {
            setOnGround(false);
            clingHere();
        }
        level.gameEvent(GameEvent.TELEPORT, from, GameEvent.Context.of(this));
        level.playSound(null, best.x, best.y, best.z, io.github.rowena151.endoverhaul.registry.ModSounds.CHORUS_CRAWLER_HOP.get(), SoundSource.NEUTRAL, 0.3F, 1.0F);
        hopCooldown = 10;
        hops++;
        walkGoal = null;
        return true;
    }

    /**
     * Walks and climbs toward {@code to}. It phases only when the way is a gap wider than {@code crawler.teleportGap}:
     * no path or stalk reaches the spot (or it has made no headway for {@code crawler.stuckTicks}) and the spot is
     * further off than the gap, or up a sheer rise (more than {@code crawler.stuckRise}). Public for tests.
     */
    public void moveToward(ServerLevel level, Vec3 to) {
        steered = true;
        if (comingDown) return;
        BlockPos goal = BlockPos.containing(to);
        double d = position().distanceTo(to);
        // Up or down: by a stalk (or a wall) that runs all the way beside the spot's column.
        Direction stalk = Math.abs(to.y - getY()) > 0.1 || clinging() && !onGround() ? stalkBy(level, goal) : null;
        boolean inColumn = blockPosition().getX() == goal.getX() && blockPosition().getZ() == goal.getZ();
        if (isLeashed() || clinging() && !inColumn) stalk = null; // it holds on somewhere else, and can't step across
        if (!goal.equals(walkGoal)) {
            // A path is only found from the ground: in the air it judges once it stands again.
            boolean footing = onGround();
            net.minecraft.world.level.pathfinder.Path path = footing ? getNavigation().createPath(goal, 0) : null;
            walkGoal = footing || clinging() ? goal : null;
            walkable = stalk != null || (path == null ? !footing && !clinging() : path.canReach() && path.getTarget().getY() >= goal.getY() - 1); // for a spot in the air it finds the floor below
            stuckTicks = 0;
            repathTicks = 0;
            lastGoalDist = d;
        } else if (d < lastGoalDist - 0.05) {
            stuckTicks = 0;
            lastGoalDist = d;
        } else stuckTicks++;
        // A gap: no way on foot to a spot further off than teleportGap, or no headway at all for stuckTicks across a
        // gap that wide or up a sheer rise it can't climb (a nest hanging in the air). Stuck at a gap of teleportGap or
        // less on the level or below, it does not phase (T22c): it keeps trying on foot.
        boolean stuck = stuckTicks >= EndOverhaulConfig.crawlerStuckTicks();
        boolean far = d > EndOverhaulConfig.crawlerTeleportGap();
        boolean rise = to.y - getY() > EndOverhaulConfig.crawlerStuckRise();
        // A last resort, long after: stuck for stuckLastResortTicks it phases even over a narrow gap, so a spot it can
        // never walk to does not hold it for good.
        boolean hopeless = stuckTicks >= EndOverhaulConfig.crawlerStuckLastResortTicks();
        // Clinging with no way along its stalk: it phases across a wide gap; a narrow one (or where it can't phase) it
        // climbs down and goes on foot.
        boolean across = clinging() && stalk == null;
        if (hopCooldown <= 0 && (stuck && (far || rise) || hopeless || (across || !walkable) && (far || rise && !across))) {
            if (hopTo(level, to)) return;
            hopCooldown = 10;
            if (across) comingDown = true;
        }
        if (across) {
            if (far && !comingDown) clingHere();
            else comingDown = true;
            return;
        }
        if (stalk != null) {
            if (inColumn) {
                double step = EndOverhaulConfig.crawlerClimbSpeed() / 20;
                cling(stalk, net.minecraft.util.Mth.clamp(to.y - getY(), -step, step));
                return;
            }
            // Its path ends within a step of the foot: the last bit straight, along the ground.
            if (getNavigation().isDone() && onGround() && net.minecraft.util.Mth.lengthSquared(to.x - getX(), to.z - getZ()) < 2 * 2) {
                getMoveControl().setWantedPosition(to.x, getY(), to.z, 1.0);
                return;
            }
        }
        // A path stops up to a block short of its end: the last bit straight there too, or it stands before its work and never starts.
        if (walkable && getNavigation().isDone() && onGround() && Math.abs(to.y - getY()) < 0.6 && net.minecraft.util.Mth.lengthSquared(to.x - getX(), to.z - getZ()) < 1.5 * 1.5) {
            getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.0);
            return;
        }
        if (--repathTicks <= 0) {
            getNavigation().moveTo(to.x, to.y, to.z, 1.0);
            repathTicks = 20;
        }
    }

    // ---- climbing ----

    /** Farthest up or down a stalk it looks for a way, blocks. */
    private static final int CLIMB_REACH = 32;

    private static boolean grips(Level level, BlockPos p) {
        return level.isLoaded(p) && !level.getBlockState(p).getCollisionShape(level, p).isEmpty();
    }

    /**
     * The side of {@code spot}'s column on which a stalk (or a wall) runs the whole way between the height it is at and
     * the spot, with the column itself free down to there (or to a floor on the way), or null.
     */
    @Nullable
    private Direction stalkBy(ServerLevel level, BlockPos spot) {
        int top = Math.max(spot.getY(), blockPosition().getY()), bottom = Math.min(spot.getY(), blockPosition().getY());
        if (top - bottom > CLIMB_REACH || !level.isLoaded(spot)) return null;
        side:
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos.MutableBlockPos q = spot.mutable();
            for (int y = top; y >= bottom; y--) {
                q.setY(y);
                if (grips(level, q)) {
                    // The spot itself or the way down to it is blocked, or the floor below it is a branch far overhead.
                    if (y >= spot.getY() || y > blockPosition().getY()) continue side;
                    break; // the floor by the stalk's foot: it climbs from there
                }
                if (!grips(level, q.relative(d))) continue side;
            }
            return d;
        }
        return null;
    }

    /** The free spot by {@code target} it goes to: the nearest side it can walk or climb to, or any open one. */
    @Nullable
    private BlockPos spotBy(ServerLevel level, BlockPos target) {
        if (target.equals(approachFor) && approach != null && level.isEmptyBlock(approach)) return approach;
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos q = target.relative(d);
            if (!level.isLoaded(q) || !level.isEmptyBlock(q) || stalkBy(level, q) == null) continue;
            double dd = net.minecraft.util.Mth.lengthSquared(q.getX() + 0.5 - getX(), q.getZ() + 0.5 - getZ());
            if (dd < bestD) {
                bestD = dd;
                best = q;
            }
        }
        approachFor = target.immutable();
        return approach = best != null ? best : openSide(level, target);
    }

    /** Grips the stalk on side {@code d} for this tick, moving {@code dy} along it. */
    private void cling(Direction d, double dy) {
        cling(d, dy, false);
    }

    private void cling(Direction d, double dy, boolean headDown) {
        getNavigation().stop();
        gripTicks = GRIP;
        entityData.set(DATA_STALK, d.get2DDataValue() + (headDown ? HEAD_DOWN : 0));
        // Centred on the stalk and pressed against it.
        double x = d.getStepX() != 0 ? d.getStepX() * 0.1 : (blockPosition().getX() + 0.5 - getX()) * 0.3;
        double z = d.getStepZ() != 0 ? d.getStepZ() * 0.1 : (blockPosition().getZ() + 0.5 - getZ()) * 0.3;
        setDeltaMovement(x, dy, z);
        setYRot(facing().toYRot());
        resetFallDistance();
    }

    /** Off the ground with something to grip beside it: it holds on there. */
    private void clingHere() {
        steered = true;
        if (onGround() || comingDown || isLeashed()) return;
        Direction now = stalkSide();
        if (now != null && grips(level(), blockPosition().relative(now))) {
            cling(now, 0);
            return;
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!grips(level(), blockPosition().relative(d))) continue;
            cling(d, 0);
            return;
        }
    }

    /** One tick of a rest on the stalk, or of the way down from it. */
    private void tickStalk() {
        boolean stepped = footing && !onGround();
        footing = onGround();
        // Walked off an edge with a drop under it: head first down the face it came over.
        if (stepped && !clinging() && !isLeashed() && hurtTime == 0 && getDeltaMovement().y <= 0 && level().noCollision(this, getBoundingBox().move(0, -0.6, 0))) {
            Vec3 v = getDeltaMovement();
            Direction back = Direction.getNearest(-v.x, 0, -v.z);
            if (back.getAxis().isHorizontal() && grips(level(), blockPosition().relative(back))) {
                comingDown = true;
                cling(back, 0, true);
            }
        }
        if (comingDown && onGround()) {
            comingDown = false;
            walkGoal = null; // it judges the way afresh from down here
        }
        if (!clinging()) {
            stalkRest = 0;
            return;
        }
        boolean called = goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && (g.getGoal() instanceof TemptGoal || g.getGoal() instanceof BreedGoal));
        if (isLeashed() || called) {
            letGo();
            return;
        }
        if (gripTicks >= GRIP && !comingDown) {
            stalkRest = 0; // it is busy there
            return;
        }
        if (++stalkRest > EndOverhaulConfig.crawlerStalkRestTicks()) comingDown = true;
        if (!comingDown) {
            clingHere();
            return;
        }
        Direction side = stalkSide();
        if (side == null || !grips(level(), blockPosition().relative(side)) || getY() - blockPosition().getY() < 0.05 && grips(level(), blockPosition().below())) {
            if (headDown()) comingDown = false; // the face ran out under it: it may phase again
            letGo();
        }
        else cling(side, -EndOverhaulConfig.crawlerClimbSpeed() / 20, headDown());
    }

    /** Whether it could stand or cling at {@code p}. */
    private boolean foothold(BlockPos p) {
        if (grips(level(), p.below())) return true;
        for (Direction d : Direction.Plane.HORIZONTAL) if (grips(level(), p.relative(d))) return true;
        return false;
    }

    private void letGo() {
        gripTicks = 0;
        entityData.set(DATA_STALK, -1);
    }

    /** The side its stalk is on while it clings to one, or null. */
    @Nullable
    public Direction stalkSide() {
        int d = entityData.get(DATA_STALK);
        return d < 0 ? null : Direction.from2DDataValue(d);
    }

    public boolean headDown() {
        return entityData.get(DATA_STALK) >= HEAD_DOWN;
    }

    /** Clinging: the way its body is turned, to the stalk as it climbs, or away from it to go down head first. */
    private Direction facing() {
        Direction d = Direction.from2DDataValue(entityData.get(DATA_STALK));
        return headDown() ? d.getOpposite() : d;
    }

    public boolean clinging() {
        return entityData.get(DATA_STALK) >= 0;
    }

    /** Shows (or with {@code progress} below 0 clears) the crack overlay on {@code pos} to players near. */
    private void crack(ServerLevel level, @Nullable BlockPos pos, int progress) {
        if (cracking != null && (pos == null || !cracking.equals(pos) || progress < 0)) {
            level.destroyBlockProgress(getId(), cracking, -1);
            cracking = null;
        }
        if (pos == null || progress < 0) return;
        cracking = pos.immutable();
        level.destroyBlockProgress(getId(), pos, Math.min(9, progress));
    }

    /** Fruit bits round the block it chews, in its type's colour. */
    private void chewBits(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.is(Tending.CUTS)) {
            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, s), pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, 3, 0.1, 0.05, 0.1, 0.02);
            return;
        }
        ItemStack fruit = new ItemStack(java.util.Objects.requireNonNullElse(ChorusType.of(s), ChorusType.PLAIN).fruit());
        Vec3 c = Vec3.atCenterOf(pos).add(position().subtract(Vec3.atCenterOf(pos)).normalize().scale(0.45));
        level.sendParticles(new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM, fruit),
                c.x, c.y, c.z, 3, 0.12, 0.12, 0.12, 0.04);
    }

    private static final org.joml.Vector3f STABLE_THREAD = new org.joml.Vector3f(0.62F, 0.86F, 1.0F), UNSTABLE_THREAD = new org.joml.Vector3f(1.0F, 0.47F, 0.8F);

    /** Threads of the weave, in the colour of what it is turning into. */
    private void weaveBits(ServerLevel level, ChorusHiveBlockEntity hive, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        boolean unstable = Tending.isPlain(s) ? hive.seed(level, Tending.plant(level, pos, 512)) == ChorusType.UNSTABLE : Tending.isUnstable(s);
        Vec3 c = Vec3.atCenterOf(pos);
        level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(unstable ? UNSTABLE_THREAD : STABLE_THREAD, 0.7F),
                c.x, c.y, c.z, 2, 0.35, 0.35, 0.35, 0.0);
        level.sendParticles(ModWeather.VOID_SPARK.get(), c.x, c.y, c.z, 1, 0.3, 0.3, 0.3, 0.01);
    }

    // ---- feeding ----

    /**
     * One feed on the chorus block at {@code pos}: grows a flower of its plant a step, tends the chunk, maybe drops
     * litter, fills the Crawler, and (in a crafted hive) counts toward the next weave. Public for tests.
     */
    public boolean feed(ServerLevel level, BlockPos pos) {
        BlockState fed = level.getBlockState(pos);
        if (!canFeedOn(fed)) return false;
        boolean stable = Tending.isStabilised(fed), unstable = Tending.isUnstable(fed);
        List<BlockPos> plant = Tending.plant(level, pos, 512);
        BlockPos root = Tending.root(plant);
        Tending.tend(level, pos);
        Tending.tend(level, root);
        // A growth step for one of its flowers (a wild Crawler's for plain chorus only).
        List<BlockPos> flowers = new ArrayList<>();
        for (BlockPos p : plant) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof ChorusFlowerBlock && s.getValue(ChorusFlowerBlock.AGE) < 5 && canFeedOn(s)) flowers.add(p);
        }
        if (!flowers.isEmpty()) {
            BlockPos f = flowers.get(random.nextInt(flowers.size()));
            BlockState s = level.getBlockState(f);
            if (s.getBlock() instanceof StabilisedChorusFlowerBlock) {
                if (StabilisedChorusFlowerBlock.fed(level, f)) StabilisedChorusFlowerBlock.grow(level, f, s.getValue(ChorusFlowerBlock.AGE));
            } else if (s.getBlock() instanceof UnstableChorusFlowerBlock u) u.dustStep(s, level, f, random);
            else s.randomTick(level, f, random);
        }
        lastRoot = root;
        // A crafted hive's feeds count toward its Crawlers' next weave (wild ones never weave).
        if (hiveDweller() && hiveBlockEntity() instanceof ChorusHiveBlockEntity h) h.countFeed();
        if (random.nextDouble() < EndOverhaulConfig.crawlerLitterChance()) dropLitter(level, root);
        // Filling, faster while a breath cloud's passing lingers on its hive.
        int gain = hiveBlockEntity() instanceof ChorusHiveBlockEntity h && h.boosted() ? EndOverhaulConfig.crawlerBoostFactor() : 1;
        load = Math.min(EndOverhaulConfig.crawlerFeedsToFill(), load + gain);
        if (stable) stableFeeds = Math.min(load, stableFeeds + gain);
        if (unstable) unstableFeeds = Math.min(load, unstableFeeds + gain);
        if (load >= EndOverhaulConfig.crawlerFeedsToFill()) entityData.set(DATA_FULL, true);
        level.playSound(null, pos, io.github.rowena151.endoverhaul.registry.ModSounds.CHORUS_CRAWLER_GATHER.get(), SoundSource.NEUTRAL, 0.5F, 1.0F);
        return true;
    }

    /** What it feeds on: plain chorus in the wild; a crafted hive's Crawlers any chorus. */
    public boolean canFeedOn(BlockState s) {
        return Tending.isPlain(s) || hiveDweller() && Tending.isChorus(s);
    }

    /** Whether it could work on what stands at {@code pos}: chorus to feed on, or a stalk to cut for its crafted hive. */
    private boolean workable(ServerLevel level, BlockPos pos) {
        return canFeedOn(level.getBlockState(pos)) || mayCut(level) && Tending.cuttable(level, pos);
    }

    private boolean mayCut(ServerLevel level) {
        return hiveDweller() && MobUsesConfig.hiveCutTicks() > 0 && net.neoforged.neoforge.event.EventHooks.canEntityGrief(level, this);
    }

    /** Bites a stalk off over its lowest block and takes up all of it that stood above. Public for tests. */
    public boolean cut(ServerLevel level, BlockPos pos) {
        if (!mayCut(level) || isFull() || !cut().isEmpty() || // nor over a husk in its jaws
                 !Tending.cuttable(level, pos)) return false;
        BlockState stalk = level.getBlockState(pos);
        ItemStack got = ItemStack.EMPTY;
        BlockPos top = pos;
        while (level.getBlockState(top.above()).is(stalk.getBlock())) top = top.above();
        for (BlockPos p = top; p.getY() >= pos.getY(); p = p.below()) {
            for (ItemStack s : Block.getDrops(level.getBlockState(p), level, p, null, this, ItemStack.EMPTY)) {
                if (got.isEmpty()) got = s.copy();
                else if (ItemStack.isSameItemSameComponents(got, s) && got.getCount() + s.getCount() <= got.getMaxStackSize()) got.grow(s.getCount());
                else Block.popResource(level, p, s);
            }
            level.destroyBlock(p, false, this);
        }
        carry(got);
        return true;
    }

    /** A Chorus Litter on the ground by the plant's root, or loose if there's no room for one. */
    private void dropLitter(ServerLevel level, BlockPos root) {
        BlockState litter = ModChorusWood.CHORUS_LITTER.get().defaultBlockState();
        for (int i = 0; i < 6; i++) {
            BlockPos q = root.offset(random.nextInt(5) - 2, random.nextInt(3) - 1, random.nextInt(5) - 2);
            if (level.isLoaded(q) && level.isEmptyBlock(q) && litter.canSurvive(level, q)) {
                level.setBlock(q, litter, Block.UPDATE_ALL);
                return;
            }
        }
        Block.popResource(level, blockPosition(), new ItemStack(ModChorusWood.CHORUS_LITTER_ITEM.get()));
    }

    @Nullable
    private BlockEntity hiveBlockEntity() {
        return hive != null && level().isLoaded(hive) ? level().getBlockEntity(hive) : null;
    }

    /**
     * A chorus block within reach of home (or of itself, homeless, scattered or far from home) with air beside it, to
     * feed on. Samples {@code crawler.scanSamples} random spots rather than the whole cube, and reads only loaded chunks.
     */
    @Nullable
    private BlockPos findChorus(ServerLevel level) {
        int r = (int) Math.ceil(hopRange());
        BlockPos me = blockPosition();
        BlockPos center = hive != null && !scattered() && level.isLoaded(hive) && hive.closerThan(me, 2 * r) ? hive : me;
        // An interrupted feed first: it goes back to the block it was chewing.
        if (chewing != null && chewing.closerThan(center, r + 1) && level.isLoaded(chewing) && canFeedOn(level.getBlockState(chewing))
                && openSide(level, chewing) != null) return chewing;
        // Keep at the plant it was working, while it still has chorus it feeds on.
        if (lastRoot != null && lastRoot.closerThan(center, r + 1) && level.isLoaded(lastRoot) && Tending.isChorus(level.getBlockState(lastRoot))) {
            List<BlockPos> plant = Tending.plant(level, lastRoot, 512);
            BlockPos pick = plant.get(random.nextInt(plant.size()));
            if (canFeedOn(level.getBlockState(pick)) && openSide(level, pick) != null) return pick;
        }
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int i = EndOverhaulConfig.crawlerScanSamples(); i > 0; i--) {
            q.setWithOffset(center, random.nextInt(2 * r + 1) - r, random.nextInt(2 * r + 1) - r, random.nextInt(2 * r + 1) - r);
            if (level.isLoaded(q) && canFeedOn(level.getBlockState(q)) && openSide(level, q) != null) return q.immutable();
        }
        return null;
    }

    @Nullable
    private static BlockPos openSide(ServerLevel level, BlockPos p) {
        for (Direction d : Direction.values()) {
            BlockPos q = p.relative(d);
            if (level.isLoaded(q) && level.isEmptyBlock(q)) return q;
        }
        return null;
    }

    private class FeedGoal extends Goal {
        @Nullable private BlockPos target;
        private int ticks;

        FeedGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || laden() || isInLove() || feedCooldown > 0 || !(level() instanceof ServerLevel sl)) return false;
            // By turns, where a crafted hive has both: a stalk for the store, or chorus.
            boolean stalks = !scattered() && mayCut(sl) && hiveBlockEntity() instanceof ChorusHiveBlockEntity, first = stalks && random.nextBoolean();
            target = first ? ((ChorusHiveBlockEntity) hiveBlockEntity()).stalk(sl) : null;
            if (target == null) target = findChorus(sl);
            if (target == null && stalks && !first) target = ((ChorusHiveBlockEntity) hiveBlockEntity()).stalk(sl);
            if (target == null) feedCooldown = 40;
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && ticks < 400 + EndOverhaulConfig.crawlerFeedTicks() && level().isLoaded(target) && level() instanceof ServerLevel sl && workable(sl, target) && !laden();
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void stop() {
            if (target != null && chewTicks == 0 && ticks > 200 && level() instanceof ServerLevel here && Tending.cuttable(here, target) && hiveBlockEntity() instanceof ChorusHiveBlockEntity h) h.outOfReach(target);
            target = null;
            entityData.set(DATA_FEEDING, false);
            if (level() instanceof ServerLevel sl) crack(sl, null, -1);
            feedCooldown = EndOverhaulConfig.crawlerFeedInterval();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel sl) || target == null) return;
            ticks++;
            Vec3 c = Vec3.atCenterOf(target);
            getLookControl().setLookAt(c.x, c.y, c.z);
            if (distanceToSqr(c) > 2.2 * 2.2) {
                entityData.set(DATA_FEEDING, false);
                crack(sl, null, -1);
                BlockPos side = canFeedOn(sl.getBlockState(target)) ? spotBy(sl, target) : Tending.besideStalk(sl, target, position()); // a stalk it bites off from the ground
                if (side == null) ticks += 20; // walled in: not for long
                if (side != null) moveToward(sl, new Vec3(side.getX() + 0.5, side.getY(), side.getZ() + 0.5));
                return;
            }
            // Clinging to the plant, chewing: the crack fills as it goes, and bits of fruit fly.
            if (!target.equals(chewing)) {
                chewing = target;
                chewTicks = 0;
            }
            entityData.set(DATA_FEEDING, true);
            setDeltaMovement(Vec3.ZERO);
            getNavigation().stop();
            clingHere();
            chewTicks += workRate();
            int need = EndOverhaulConfig.crawlerFeedTicks();
            crack(sl, target, chewTicks * 10 / Math.max(1, need));
            if ((tickCount + getId()) % 8 == 0) chewBits(sl, target);
            if ((tickCount + getId()) % 24 == 0) sl.playSound(null, target, io.github.rowena151.endoverhaul.registry.ModSounds.CHORUS_CRAWLER_NIBBLE.get(), SoundSource.NEUTRAL, 0.4F, 1.0F);
            if (chewTicks >= need) {
                crack(sl, null, -1);
                if (!canFeedOn(sl.getBlockState(target))) cut(sl, target);
                else feed(sl, target);
                chewing = null;
                chewTicks = 0;
                target = null;
            }
        }
    }

    /**
     * A crafted hive's weave: when its Crawlers have fed {@code crawler.feedsToWeave} times since the last, one of
     * them goes to the plant the hive tends and spends {@code crawler.weaveTicks} turning its lowest plain block or, with
     * none left, charging a ripe bud. The progress lives in the hive, so an interrupted weave is carried on.
     */
    private class WeaveGoal extends Goal {
        @Nullable private BlockPos target;
        private int ticks;

        WeaveGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Nullable
        private ChorusHiveBlockEntity home() {
            return hiveDweller() && hiveBlockEntity() instanceof ChorusHiveBlockEntity h ? h : null;
        }

        @Override
        public boolean canUse() {
            if (isBaby() || laden() || isInLove() || scattered() || (tickCount + getId()) % 20 != 0 || !(level() instanceof ServerLevel sl)) return false;
            ChorusHiveBlockEntity h = home();
            if (h == null || !h.weaveDue() || !h.claimWeave(sl, getId())) return false;
            target = h.weaveTarget(sl);
            if (target != null && openSide(sl, target) != null) return true;
            if (target != null) h.weaveOutOfReach(target);
            h.releaseWeave(getId());
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            ChorusHiveBlockEntity h = home();
            return target != null && h != null && ticks < 600 + EndOverhaulConfig.crawlerWeaveTicks() && level().isLoaded(target)
                    && Tending.weavable(level().getBlockState(target)) && h.weaveDue() && level() instanceof ServerLevel sl && h.claimWeave(sl, getId());
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void stop() {
            ChorusHiveBlockEntity h = home();
            if (h != null) {
                if (target != null && ticks >= 600 + EndOverhaulConfig.crawlerWeaveTicks()) h.weaveOutOfReach(target);
                h.releaseWeave(getId());
            }
            target = null;
            entityData.set(DATA_WEAVING, false);
            if (level() instanceof ServerLevel sl) crack(sl, null, -1);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ChorusHiveBlockEntity h = home();
            if (!(level() instanceof ServerLevel sl) || target == null || h == null) return;
            ticks++;
            Vec3 c = Vec3.atCenterOf(target);
            getLookControl().setLookAt(c.x, c.y, c.z);
            if (distanceToSqr(c) > 2.2 * 2.2) {
                entityData.set(DATA_WEAVING, false);
                crack(sl, null, -1);
                BlockPos side = spotBy(sl, target);
                if (side != null) moveToward(sl, new Vec3(side.getX() + 0.5, side.getY(), side.getZ() + 0.5));
                return;
            }
            entityData.set(DATA_WEAVING, true);
            setDeltaMovement(Vec3.ZERO);
            getNavigation().stop();
            clingHere();
            if (weaveTick(sl, h, target)) target = null;
        }
    }

    /**
     * One tick of weaving {@code pos} for {@code hive}: progress, the crack overlay, threads. Returns whether the weave
     * finished (the block is turned, or the bud charged). Public for tests.
     */
    public boolean weaveTick(ServerLevel level, ChorusHiveBlockEntity hive, BlockPos pos) {
        boolean done = hive.weave(level, pos, workRate() * hive.weaveSpeed());
        if (done) {
            crack(level, null, -1);
            level.playSound(null, pos, io.github.rowena151.endoverhaul.registry.ModSounds.CHORUS_CRAWLER_WEAVE.get(), SoundSource.NEUTRAL, 0.6F, 1.0F);
            return true;
        }
        crack(level, pos, hive.weaveProgress(pos) * 10 / Math.max(1, EndOverhaulConfig.crawlerWeaveTicks()));
        if ((tickCount + getId()) % 6 == 0) weaveBits(level, hive, pos);
        return false;
    }

    /** With a husk from its hive: comes to the hive's side, chews it up there, and is off to weave. */
    private class HuskGoal extends Goal {
        private int ticks, chewed;

        HuskGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return hasHusk() && !scattered();
        }

        @Override
        public void start() {
            ticks = chewed = 0;
        }

        @Override
        public void stop() {
            entityData.set(DATA_FEEDING, false);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel sl) || !hasHusk()) return; // goals are asked whether to go on only every other tick
            ticks++;
            // It eats by the hive where it can be seen; after 5 s of trying to get there, where it is.
            if (chewed == 0 && ticks < 100 && hive != null && distanceToSqr(Vec3.atCenterOf(hive)) > 2.5 * 2.5) {
                BlockPos side = spotBy(sl, hive);
                if (side != null) {
                    moveToward(sl, new Vec3(side.getX() + 0.5, side.getY(), side.getZ() + 0.5));
                    return;
                }
            }
            entityData.set(DATA_FEEDING, true);
            setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
            getNavigation().stop();
            clingHere();
            if (chewed++ % 5 == 0) {
                Vec3 jaws = position().add(getLookAngle().multiply(1, 0, 1).normalize().scale(0.45)).add(0, 0.2, 0);
                sl.sendParticles(new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM, cut()), jaws.x, jaws.y, jaws.z, 4, 0.08, 0.06, 0.08, 0.04);
            }
            if (chewed % 20 == 5) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CHORUS_CRAWLER_NIBBLE.get(), 0.5F, 1.0F);
            if (chewed < io.github.rowena151.endoverhaul.config.CommonGoodsConfig.huskChewTicks()) return;
            carry(ItemStack.EMPTY);
            if (hiveBlockEntity() instanceof ChorusHiveBlockEntity h) h.huskEaten();
        }
    }

    /** Home when full (or a nymph that has strayed, or a nest-dweller with nobody about): hops back and goes in. */
    private class HomeGoal extends Goal {
        private int ticks;

        HomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean wantsHome() {
            if (hive == null || scattered() || isInLove()) return false;
            if (laden()) return true;
            if (isBaby()) return distanceToSqr(Vec3.atCenterOf(hive)) > 6 * 6;
            // Goals are polled every other tick, by the parity of tickCount + id: tickCount alone would never match for odd ids.
            return !hiveCrafted && (tickCount + getId()) % 40 == 0 && level().getNearestPlayer(ChorusCrawler.this, EndOverhaulConfig.crawlerNestPlayerRange()) == null;
        }

        @Override
        public boolean canUse() {
            return wantsHome();
        }

        @Override
        public boolean canContinueToUse() {
            return hive != null && ticks < 600 && !scattered();
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel sl) || hive == null) return;
            ticks++;
            if (!sl.isLoaded(hive)) return;
            if (!(sl.getBlockEntity(hive) instanceof ChorusHiveBlockEntity h)) {
                forgetHive();
                return;
            }
            if (distanceToSqr(Vec3.atCenterOf(hive)) <= 2.0 * 2.0) {
                if (!h.enter(ChorusCrawler.this)) ticks = Math.max(ticks, 560); // no room: give up for now
                return;
            }
            BlockPos side = spotBy(sl, hive);
            if (side != null) moveToward(sl, new Vec3(side.getX() + 0.5, side.getY(), side.getZ() + 0.5));
        }
    }

    // ---- ticking: climbing, clinging, finding a hive ----

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            entityData.set(DATA_CLIMBING, horizontalCollision);
            steered = false;
            if (gripTicks > 0 && --gripTicks == 0) letGo();
        }
        if (clinging()) yBodyRot = net.minecraft.util.Mth.approachDegrees(yBodyRotO, facing().toYRot(), 30); // belly to the stalk
        // A fresh nymph: once its spawn has reached watching clients, it unfolds.
        if (hatchPending && !level().isClientSide && tickCount >= 3) {
            hatchPending = false;
            playAction("hatch");
        }
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "chorus_crawler";
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache = software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);
    private boolean hatchPending;

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.gaitController(this, "base", 4, state -> {
            state.setControllerSpeed(1);
            String a = io.github.rowena151.endoverhaul.anim.Anims.tourPose(this);
            if (a == null) a = basePose(state.isMoving());
            if (a == null) {
                if (isBaby()) state.setControllerSpeed(1.2F); // a nymph fidgets quicker
                return state.setAndContinue(IDLES.pick(this));
            }
            // Locomotion plays at the speed its planted feet need (clips made for these blocks/s at speed 1; a
            // nymph is drawn at 0.55 scale, so its feet cover less).
            float size = isBaby() ? 0.55F : 1.0F;
            double ground = Math.hypot(getX() - xo, getZ() - zo) * 20;
            switch (a) {
                case "walk" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(ground, WALK_BPS * size, 0.5F, 2.2F));
                case "scurry" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(ground, SCURRY_BPS * size, 0.5F, 2.5F));
                case "climb" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(Math.abs(getY() - yo) * 20, CLIMB_BPS * size, 0.5F, 2.5F));
                case "turn_left", "turn_right" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(Math.abs(turnRate), TURN_DPS, 0.6F, 2.5F));
                default -> { }
            }
            return state.setAndContinue(io.github.rowena151.endoverhaul.anim.Anims.loopOrHold(MODEL, a));
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.moods(this, MODEL, true));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.actions(this, MODEL, "hop", "hatch", "enter_hive", "hurt", "groom", "swell", "puff"));
    }

    /** The clips' own speeds at controller speed 1 (scripts/models/chorus_crawler.py prints them). */
    private static final double WALK_BPS = 0.43, SCURRY_BPS = 1.25, CLIMB_BPS = 0.82, TURN_DPS = 68;
    private static final io.github.rowena151.endoverhaul.anim.Anims.Idles IDLES =
            io.github.rowena151.endoverhaul.anim.Anims.idles(MODEL, "idle", "idle_scan", "idle_tap", "idle_settle", "idle_drowse", "idle_draw");
    /** Client side: smoothed body turn (degrees/second, + to the right) and whether it is scurrying (with hysteresis). */
    private float turnRate;
    private boolean scurrying;

    /** The base clip now, or null for an idle (client side, from the base controller every frame). */
    private String basePose(boolean moving) {
        if (isDeadOrDying()) return "death";
        if (isWeaving()) return clinging() ? "cling_weave" : "weave";
        if (isFeeding()) return clinging() ? "cling_chew" : "chew";
        if (clinging()) return Math.abs(getY() - yo) > 0.01 ? "climb" : "cling";
        if (onClimbable() && !onGround()) return "climb";
        double ground = Math.hypot(getX() - xo, getZ() - zo) * 20 / (isBaby() ? 0.55 : 1.0);
        if (moving || ground > 0.15) {
            scurrying = ground > (scurrying ? 0.8 : 1.1);
            return scurrying ? "scurry" : "walk";
        }
        scurrying = false;
        turnRate += (net.minecraft.util.Mth.wrapDegrees(yBodyRot - yBodyRotO) * 20 - turnRate) * 0.3F;
        if (Math.abs(turnRate) > 25) return turnRate > 0 ? "turn_right" : "turn_left";
        return null;
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, anim);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) crack(sl, null, -1);
        super.remove(reason);
    }

    /** Its death animation (1.2 s, after a 4-tick blend) plays out before it goes. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= 30 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean onClimbable() {
        return entityData.get(DATA_CLIMBING) && !clinging(); // clinging, it moves itself
    }

    @Override
    public boolean isNoGravity() {
        return clinging() || isFeeding() || isWeaving() || super.isNoGravity();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (feedCooldown > 0) feedCooldown--;
        if (hopCooldown > 0) hopCooldown--;
        if (level() instanceof ServerLevel here) tickPuff(here);
        tickStalk();
        // An idle moment now and then: it grooms its antennae.
        if (!isFeeding() && !isWeaving() && getNavigation().isDone() && random.nextInt(400) == 0) playAction("groom");
        // Too far from home, or in another dimension: it forgets the hive (and never loads chunks looking for it).
        if (hive != null && ((hiveDim != null && !hiveDim.equals(level().dimension())) || !hive.closerThan(blockPosition(), FORGET_RANGE))) forgetHive();
        if (!(level() instanceof ServerLevel sl) || (tickCount + getId()) % 100 != 0) return;
        if (hive != null && sl.isLoaded(hive) && !(sl.getBlockEntity(hive) instanceof ChorusHiveBlockEntity)) forgetHive();
        if (!isBaby() && !scattered() && (hive == null || !hiveCrafted)) adoptHive(sl);
    }

    /** A crafted hive with room nearby draws in a nest-dweller or a homeless Crawler. */
    private void adoptHive(ServerLevel level) {
        int r = EndOverhaulConfig.crawlerDrawRange();
        if (r <= 0) return;
        BlockPos me = blockPosition();
        for (int cx = (me.getX() - r) >> 4; cx <= (me.getX() + r) >> 4; cx++)
            for (int cz = (me.getZ() - r) >> 4; cz <= (me.getZ() + r) >> 4; cz++) {
                if (!(level.getChunk(cx, cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false) instanceof LevelChunk ch)) continue;
                for (BlockEntity be : ch.getBlockEntities().values()) {
                    if (!(be instanceof ChorusHiveBlockEntity h) || h.natural() || !be.getBlockPos().closerThan(me, r)) continue;
                    if (h.claimed(level) >= EndOverhaulConfig.crawlerHiveCapacity()) continue;
                    setHive(be.getBlockPos(), true);
                    return;
                }
            }
    }

    // ---- breeding: a Chorus Flower each; the young is a nymph ----

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ModCrawlers.CRAWLER_FOOD);
    }

    /** Fed by a player, it is theirs and stays. */
    @Override
    public void setInLove(@Nullable net.minecraft.world.entity.player.Player player) {
        super.setInLove(player);
        if (player != null) setPersistenceRequired();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        ChorusCrawler child = ModCrawlers.CHORUS_CRAWLER.get().create(level);
        if (child == null) return null;
        if (hive != null) child.setHive(hive, hiveCrafted);
        child.setPersistenceRequired();
        return child;
    }

    @Override
    public void finalizeSpawnChildFromBreeding(ServerLevel level, Animal mate, @Nullable AgeableMob baby) {
        super.finalizeSpawnChildFromBreeding(level, mate, baby);
        // A nymph: it stays by the hive for crawler.nymphTicks before it works.
        if (baby instanceof ChorusCrawler nymph) {
            nymph.setAge(-EndOverhaulConfig.crawlerNymphTicks());
            nymph.hatchPending = true;
        }
    }

    // ---- killing: a full one drops its load ----

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recent) {
        super.dropCustomDeathLoot(level, source, recent);
        if (!cut().isEmpty()) spawnAtLocation(cut().copy());
        if (!isFull()) return;
        int min = EndOverhaulConfig.crawlerKillMin(), n = min + random.nextInt(EndOverhaulConfig.crawlerKillMax() - min + 1);
        if (n > 0) spawnAtLocation(new ItemStack(loadType().fruit(), n));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide) letGo();
        // Killed outright, the rest of the colony still takes fright.
        if (hit && !isAlive() && !level().isClientSide && source.getEntity() instanceof LivingEntity && CrawlerCombatConfig.puffRadius() > 0) startleMates();
        // Hurt by someone, it and the colony near it swell to puff: it holds its ground for that.
        if (hit && isAlive() && !level().isClientSide && source.getEntity() instanceof LivingEntity && startleColony()) {
            playAction("hurt");
            return true;
        }
        // Startled, it phases a short hop away (the hop is its flinch), or flinches where it is.
        if (hit && isAlive() && !(level() instanceof ServerLevel sl && random.nextInt(3) == 0
                && hopTo(sl, position().add(random.nextInt(9) - 4, random.nextInt(3), random.nextInt(9) - 4)))) playAction("hurt");
        return hit;
    }

    // ---- the puff ----

    /** It and the others within {@code puffColonyRange} get ready to puff. False if it can't now (or puffs are off). */
    private boolean startleColony() {
        if (!startle(0)) return false;
        startleMates();
        return true;
    }

    private void startleMates() {
        double r = CrawlerCombatConfig.puffColonyRange();
        if (r > 0) {
            for (ChorusCrawler c : level().getEntitiesOfClass(ChorusCrawler.class, getBoundingBox().inflate(r), c -> c != this && c.isAlive()))
                c.startle(1 + random.nextInt(CrawlerCombatConfig.puffColonyDelay() + 1));
        }
    }

    /** Swells after {@code delay} ticks, then puffs. A nymph, or one that puffed lately, doesn't. */
    public boolean startle(int delay) {
        if (isBaby() || CrawlerCombatConfig.puffRadius() <= 0) return false;
        if (swelling > 0 || startleIn > 0) return true;
        if (puffCooldown > 0) return false;
        puffCooldown = CrawlerCombatConfig.puffCooldown() + delay;
        if (delay > 0) startleIn = delay;
        else swell();
        return true;
    }

    private void swell() {
        swelling = CrawlerCombatConfig.puffSwell();
        playAction("swell");
        playSound(ModSounds.CHORUS_CRAWLER_SWELL.get(), 1.0F, io.github.rowena151.endoverhaul.sound.ChargeSounds.pitch(ModSounds.CHORUS_CRAWLER_SWELL.get(), swelling));
    }

    public boolean isSwelling() {
        return swelling > 0;
    }

    private void tickPuff(ServerLevel level) {
        if (puffCooldown > 0) puffCooldown--;
        if (startleIn > 0 && --startleIn == 0) swell();
        if (swelling <= 0) return;
        getNavigation().stop();
        if (swelling % 3 == 0) level.sendParticles(ModWeather.VOID_SPARK.get(), getX(), getY() + 0.3, getZ(), 4, 0.25, 0.15, 0.25, 0.03);
        if (--swelling == 0) puff(level);
    }

    /** Blinks every player (and whoever hurt it, unless a boss) in sight within {@code puffRadius} away, then phases off itself. Returns how many. Public for tests. */
    public int puff(ServerLevel level) {
        playAction("puff");
        playSound(ModSounds.CHORUS_CRAWLER_PUFF.get(), 1.0F, 1.0F);
        double r = CrawlerCombatConfig.puffRadius();
        level.sendParticles(ModWeather.VOID_SPARK.get(), getX(), getY() + 0.3, getZ(), 40, r * 0.3, 0.3, r * 0.3, 0.08);
        int n = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r),
                e -> (e instanceof net.minecraft.world.entity.player.Player || e == getLastHurtByMob() && !e.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES))
                        && SeamCrawler.fair(e) && e.distanceToSqr(this) <= r * r && hasLineOfSight(e)))
            if (blink(level, e)) n++;
        for (int i = 0; i < 4 && !hopTo(level, position().add(random.nextInt(9) - 4, random.nextInt(3), random.nextInt(9) - 4)); i++) { }
        return n;
    }

    /** As a Chorus Fruit, but only onto ground about as high as it stands, so never over the edge. */
    private boolean blink(ServerLevel level, LivingEntity e) {
        if (io.github.rowena151.endoverhaul.enhance.WornEffects.held(e)) return false;
        net.minecraft.world.entity.Entity mount = e.getVehicle();
        int r = CrawlerCombatConfig.puffBlinkRange(), drop = CrawlerCombatConfig.puffBlinkDrop();
        double near = CrawlerCombatConfig.puffRadius();
        Vec3 stood = e.position();
        for (int i = 0; i < 24; i++) {
            BlockPos q = floorNear(level, e.blockPosition().offset(random.nextInt(2 * r + 1) - r, 0, random.nextInt(2 * r + 1) - r), drop);
            if (q == null) continue;
            Vec3 to = Vec3.atBottomCenterOf(q);
            // well away from where it stood too, not a step to the side; the last few tries take what there is
            if (to.closerThan(position(), near) || i < 16 && to.closerThan(stood, Math.min(near, r)) || Pinstone.pinned(level, to)) continue;
            var event = net.neoforged.neoforge.event.EventHooks.onChorusFruitTeleport(e, to.x, to.y, to.z);
            if (event.isCanceled()) return false;
            if (e.isPassenger()) e.stopRiding();
            if (!e.randomTeleport(event.getTargetX(), event.getTargetY(), event.getTargetZ(), true)) {
                if (mount != null) e.startRiding(mount, true); // nowhere to go there: it keeps its seat
                continue;
            }
            e.resetFallDistance();
            level.playSound(null, e.getX(), e.getY(), e.getZ(), io.github.rowena151.endoverhaul.registry.ModSounds.VOID_SLIP.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            return true;
        }
        return false;
    }

    /** The standing room (two free blocks on a floor) in this column nearest to its height, {@code drop} up or down at most, or null. */
    @Nullable
    private static BlockPos floorNear(ServerLevel level, BlockPos at, int drop) {
        if (!level.isLoaded(at)) return null;
        for (int i = 0; i <= 2 * drop; i++) {
            BlockPos q = at.above(i % 2 == 0 ? i / 2 : -(i + 1) / 2);
            if (!level.getBlockState(q).blocksMotion() && !level.getBlockState(q.above()).blocksMotion() && level.getBlockState(q.below()).blocksMotion()) return q;
        }
        return null;
    }

    // ---- ethereal ----

    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && (isPersistenceRequired() || requiresCustomPersistence() || hasCustomName() || (hive != null && hiveCrafted));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !hasCustomName() && !(hive != null && hiveCrafted);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (hive != null) {
            tag.putLong("Hive", hive.asLong());
            tag.putBoolean("HiveCrafted", hiveCrafted);
            if (hiveDim != null) tag.putString("HiveDim", hiveDim.location().toString());
        }
        tag.putInt("Load", load);
        tag.putInt("StableFeeds", stableFeeds);
        tag.putInt("UnstableFeeds", unstableFeeds);
        if (lastRoot != null) tag.putLong("LastRoot", lastRoot.asLong());
        if (chewing != null) {
            tag.putLong("Chewing", chewing.asLong());
            tag.putInt("ChewTicks", chewTicks);
        }
        tag.putLong("ScatterUntil", scatterUntil);
        if (!cut().isEmpty()) tag.put("Cut", cut().save(registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        hive = tag.contains("Hive") ? BlockPos.of(tag.getLong("Hive")) : null;
        hiveCrafted = tag.getBoolean("HiveCrafted");
        ResourceLocation dim = tag.contains("HiveDim") ? ResourceLocation.tryParse(tag.getString("HiveDim")) : null;
        hiveDim = dim == null ? null : ResourceKey.create(Registries.DIMENSION, dim);
        load = tag.getInt("Load");
        stableFeeds = tag.getInt("StableFeeds");
        unstableFeeds = tag.getInt("UnstableFeeds");
        chewing = tag.contains("Chewing") ? BlockPos.of(tag.getLong("Chewing")) : null;
        chewTicks = tag.getInt("ChewTicks");
        lastRoot = tag.contains("LastRoot") ? BlockPos.of(tag.getLong("LastRoot")) : null;
        scatterUntil = tag.getLong("ScatterUntil");
        carry(tag.contains("Cut") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Cut")) : ItemStack.EMPTY);
        entityData.set(DATA_FULL, load >= EndOverhaulConfig.crawlerFeedsToFill());
    }

    // ---- body ----

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** It flickers in the End's dark: no light or grass rule for a spawn egg or a nest. */
    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
        return true;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.CHORUS_CRAWLER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.CHORUS_CRAWLER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.CHORUS_CRAWLER_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CHORUS_CRAWLER_STEP.get(), 0.15F, 1.0F);
    }

    @Override
    protected float getSoundVolume() {
        return 0.3F;
    }

    @Override
    public float getVoicePitch() {
        return 1.0F + (random.nextFloat() - 0.5F) * 0.2F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }
}
