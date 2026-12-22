package io.github.rowena151.endoverhaul.crawler;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

/**
 * The Seam Crawler (bestiary sphere 2): a pale crawler of the End caves. A vanilla spider underneath (wall climbing,
 * leap), but light-shy: its paths never step into light of {@code seamCrawler.lightLimit} or more, it never leaps or
 * drops onto a target standing in such light, and one caught in light (a torch placed by it) runs for the dark first.
 * It moves in short bursts with freezes between, lets go of a wall to drop onto a target below, and drops string.
 * A hatchling (from a Crawler Sac) is small and weak, and frogs eat it until it grows up.
 */
public class SeamCrawler extends Spider implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    private boolean hatchling;
    private int grownIn;
    private int dropCooldown;

    public SeamCrawler(EntityType<? extends SeamCrawler> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Spider.createAttributes()
                .add(Attributes.MAX_HEALTH, EndOverhaulConfig.crawlerHealth())
                .add(Attributes.ATTACK_DAMAGE, EndOverhaulConfig.crawlerDamage())
                .add(Attributes.MOVEMENT_SPEED, EndOverhaulConfig.crawlerSpeed())
                .add(Attributes.SAFE_FALL_DISTANCE, EndOverhaulConfig.crawlerSafeFall());
    }

    /** Light the crawler won't enter at {@code pos} (none, for one that isn't {@link #lightShy()}). */
    public boolean isBright(BlockPos pos) {
        return lightShy() && isBright(level(), pos);
    }

    /** Whether light keeps it away (a Seam Crawler's nature; the Keeper's Chainbound Crawlers are past it). */
    public boolean lightShy() {
        return true;
    }

    public static boolean isBright(Level level, BlockPos pos) {
        return level.getMaxLocalRawBrightness(pos) >= EndOverhaulConfig.crawlerLightLimit();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new FleeLightGoal(this));
        goalSelector.addGoal(3, new DropOntoTargetGoal(this));
        goalSelector.addGoal(4, new LeapAtTargetGoal(this, 0.4F) {
            @Override
            public void start() {
                super.start();
                playAction("leap");
                playSound(pounceSound(), 1.0F, 1.0F);
            }

            @Override
            public boolean canUse() {
                LivingEntity t = getTarget();
                return t != null && !isBright(t.blockPosition()) && super.canUse();
            }
        });
        goalSelector.addGoal(5, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new DarkClimberNavigation(this, level);
    }

    /**
     * A spider's wall-climbing navigation that never takes the crawler into bright light (unless it already stands in
     * it): its paths avoid light, and where vanilla's climber steers straight at the target once a path is missing or
     * ends short (the target's own block), it drops that target if it is bright.
     */
    static final class DarkClimberNavigation extends WallClimberNavigation {
        /** Our copy of the climber's straight-line target; vanilla's own is private and never read here. */
        @Nullable
        private BlockPos pathTo;

        DarkClimberNavigation(Mob mob, Level level) {
            super(mob, level);
        }

        @Override
        protected PathFinder createPathFinder(int maxVisitedNodes) {
            this.nodeEvaluator = new DarkNodeEvaluator();
            this.nodeEvaluator.setCanPassDoors(true);
            return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
        }

        /** May the crawler steer straight at {@code pos}? Not into light, unless it is in light already. */
        private boolean mayHead(BlockPos pos) {
            return !(mob instanceof SeamCrawler c) || !c.isBright(pos) || c.isBright(c.blockPosition());
        }

        @Override
        public Path createPath(BlockPos pos, int accuracy) {
            pathTo = pos;
            return super.createPath(pos, accuracy);
        }

        @Override
        public Path createPath(Entity entity, int accuracy) {
            pathTo = entity.blockPosition();
            return super.createPath(entity, accuracy);
        }

        @Override
        public boolean moveTo(Entity entity, double speed) {
            Path path = createPath(entity, 0);
            if (path != null) return moveTo(path, speed);
            if (!mayHead(entity.blockPosition())) {
                pathTo = null;
                return false;
            }
            pathTo = entity.blockPosition();
            speedModifier = speed;
            return true;
        }

        @Override
        public void tick() {
            if (!isDone()) {
                super.tick(); // vanilla's climber only follows the path while one is running
                return;
            }
            if (pathTo == null) return;
            if (!mayHead(pathTo)) {
                pathTo = null;
                return;
            }
            double reach = Math.max(mob.getBbWidth(), 1.0);
            // as vanilla's climber (with Forge's MC-94054 fix): head for it until there, or straight above it
            if (!pathTo.closerToCenterThan(mob.position(), reach)
                    && (!(mob.getY() > pathTo.getY()) || !BlockPos.containing(pathTo.getX(), mob.getY(), pathTo.getZ()).closerToCenterThan(mob.position(), reach))) {
                mob.getMoveControl().setWantedPosition(pathTo.getX(), pathTo.getY(), pathTo.getZ(), speedModifier);
            } else {
                pathTo = null;
            }
        }
    }

    /** Walk nodes where any block of the crawler's footprint is bright are walls, unless it started the search in light. */
    static final class DarkNodeEvaluator extends WalkNodeEvaluator {
        private boolean inLight;

        @Override
        public void prepare(PathNavigationRegion region, Mob mob) {
            super.prepare(region, mob);
            inLight = !(mob instanceof SeamCrawler c) || !c.lightShy() || c.isBright(c.blockPosition());
        }

        @Override
        public PathType getPathTypeOfMob(PathfindingContext ctx, int x, int y, int z, Mob mob) {
            if (!inLight) {
                Level level = mob.level();
                BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
                for (int dx = 0; dx < entityWidth; dx++)
                    for (int dz = 0; dz < entityWidth; dz++)
                        if (isBright(level, m.set(x + dx, y, z + dz))) return PathType.BLOCKED;
            }
            return super.getPathTypeOfMob(ctx, x, y, z, mob);
        }
    }

    /** Caught in bright light, it runs for the nearest dark spot it can find. */
    static final class FleeLightGoal extends Goal {
        private final SeamCrawler crawler;

        FleeLightGoal(SeamCrawler crawler) {
            this.crawler = crawler;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return crawler.isBright(crawler.blockPosition());
        }

        @Override
        public void start() {
            int range = EndOverhaulConfig.crawlerFleeRange();
            for (int i = 0; i < 16; i++) {
                Vec3 v = DefaultRandomPos.getPos(crawler, range, 4);
                if (v != null && !crawler.isBright(BlockPos.containing(v))) {
                    crawler.getNavigation().moveTo(v.x, v.y, v.z, 1.3);
                    return;
                }
            }
        }

        @Override
        public boolean canContinueToUse() {
            return !crawler.getNavigation().isDone() && crawler.isBright(crawler.blockPosition());
        }
    }

    /** Clinging to a wall above its target, it lets go and drops onto it (never into light). */
    static final class DropOntoTargetGoal extends Goal {
        private final SeamCrawler crawler;

        DropOntoTargetGoal(SeamCrawler crawler) {
            this.crawler = crawler;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = crawler.getTarget();
            if (t == null || !t.isAlive() || crawler.dropCooldown > 0 || !crawler.isClimbing()) return false;
            double dx = t.getX() - crawler.getX(), dz = t.getZ() - crawler.getZ(), reach = EndOverhaulConfig.crawlerDropReach();
            return t.getY() < crawler.getY() - 2 && dx * dx + dz * dz <= reach * reach && !crawler.isBright(t.blockPosition());
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            LivingEntity t = crawler.getTarget();
            crawler.getNavigation().stop();
            crawler.setClimbing(false);
            crawler.playAction("leap");
            crawler.setDeltaMovement(new Vec3(t.getX() - crawler.getX(), 0, t.getZ() - crawler.getZ()).scale(0.2));
            crawler.playSound(crawler.dropSound(), 1.0F, 1.0F);
            crawler.dropCooldown = 60;
        }
    }

    /** Letting go of a ceiling onto prey. */
    protected net.minecraft.sounds.SoundEvent dropSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.SEAM_CRAWLER_DROP.get();
    }

    /** Springing at prey along the ground. */
    protected net.minecraft.sounds.SoundEvent pounceSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.SEAM_CRAWLER_POUNCE.get();
    }

    /** Frozen between bursts: only while it isn't about to bite, and only on the ground (never let go of a wall by it). */
    public boolean isFrozen() {
        int burst = EndOverhaulConfig.crawlerBurstTicks(), freeze = EndOverhaulConfig.crawlerFreezeTicks();
        if (freeze <= 0 || !onGround() || isClimbing()) return false;
        LivingEntity t = getTarget();
        if (t != null && distanceToSqr(t) < 9) return false;
        return (tickCount + getId() * 7) % (burst + freeze) >= burst;
    }

    @Override
    public void travel(Vec3 input) {
        super.travel(!level().isClientSide && isFrozen() ? Vec3.ZERO : input);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        setAggressive(getTarget() != null); // synced: the client shows its hunting freeze
        if (dropCooldown > 0) dropCooldown--;
        // Waiting on a wall, now and then it works its spinnerets.
        if (isClimbing() && getTarget() == null && getDeltaMovement().horizontalDistanceSqr() < 1.0E-4 && random.nextInt(600) == 0) playAction("spin");
        if (hatchling && --grownIn <= 0) setHatchling(false);
    }

    // ---- model (GeckoLib) ----

    /** The model, clips and life layer (a Chainbound Crawler has its own: the same bones and clips, and some of its own). */
    static final String MODEL = "seam_crawler";

    /** The GeckoLib model (geo, clips and life layer) it plays. */
    protected String model() {
        return MODEL;
    }
    /** The clips' own speeds at controller speed 1 (scripts/models/seam_crawler_anims.py prints them). */
    private static final double WALK_BPS = 3.37, STALK_BPS = 0.39, CLIMB_BPS = 2.01, TURN_DPS = 70;
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache = software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);
    /** Client side: smoothed body turn (degrees/second, + to the right) and whether it is bursting (with hysteresis). */
    private float turnRate;
    private boolean bursting;

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        final String model = model();
        final io.github.rowena151.endoverhaul.anim.Anims.Idles idles =
                io.github.rowena151.endoverhaul.anim.Anims.idles(model, "idle", "idle_groom", "idle_taste", "idle_twitch");
        // Short jerky bursts and dead-still freezes: almost no blend into or out of a gait.
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.gaitController(this, "base", 1, state -> {
            state.setControllerSpeed(1);
            String a = io.github.rowena151.endoverhaul.anim.Anims.tourPose(this);
            if (a == null) a = basePose(state.isMoving());
            if (a == null) return state.setAndContinue(idles.pick(this));
            // Gaits play at the speed its planted feet need (a hatchling is drawn smaller, so its feet cover less).
            double size = Math.max(0.1, getScale());
            double ground = Math.hypot(getX() - xo, getZ() - zo) * 20 / size;
            switch (a) {
                case "walk" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(ground, WALK_BPS, 0.4F, 2.0F));
                case "stalk" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(ground, STALK_BPS, 0.5F, 2.5F));
                case "climb" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(
                        Math.max(ground, Math.abs(getY() - yo) * 20 / size), CLIMB_BPS, 0.5F, 2.5F));
                case "turn_left", "turn_right" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(Math.abs(turnRate), TURN_DPS, 0.6F, 2.5F));
                default -> { }
            }
            return state.setAndContinue(io.github.rowena151.endoverhaul.anim.Anims.loopOrHold(model, a));
        }));
        controllers.add(actions());
    }

    /** Its one-shot actions (triggered by {@link #playAction}), over the base clip. */
    protected software.bernie.geckolib.animation.AnimationController<SeamCrawler> actions() {
        return io.github.rowena151.endoverhaul.anim.Anims.actions(this, model(), "leap", "attack", "spin", "hurt");
    }

    /** The base clip now, or null for an idle (client side, from the base controller every frame). Hunting, it
     *  freezes dead still between bursts; at peace it grooms, tastes the air, twitches (T13a). */
    private String basePose(boolean moving) {
        if (isDeadOrDying()) return "death";
        // on a wall it climbs even straight up (no sideways motion, so GeckoLib doesn't call it moving)
        if (isClimbing() && !onGround() && (moving || Math.abs(getY() - yo) > 0.01)) return "climb";
        double ground = Math.hypot(getX() - xo, getZ() - zo) * 20 / Math.max(0.1, getScale());
        if (moving || ground > 0.1) {
            if (isClimbing()) return "climb";
            bursting = ground > (bursting ? 0.9 : 1.2);
            turnRate = 0;
            return bursting ? "walk" : "stalk";
        }
        bursting = false;
        turnRate += (net.minecraft.util.Mth.wrapDegrees(yBodyRot - yBodyRotO) * 20 - turnRate) * 0.3F;
        if (Math.abs(turnRate) > 25) return turnRate > 0 ? "turn_right" : "turn_left";
        if (isAggressive() && onGround() && !isClimbing()) return "freeze";
        return null;
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    protected void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, anim);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) playAction("attack");
        return hit;
    }

    @Override
    protected void actuallyHurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        if (getHealth() < before && getHealth() > 0.0F) playAction("hurt");
    }

    /** Its death animation (1.2 s: the flip, then the legs folding in) plays out before it goes. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= 27 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    public boolean isHatchling() {
        return hatchling;
    }

    /** A hatchling is small and weak and frogs eat it; it grows up after {@code seamCrawler.growTicks}. */
    public void setHatchling(boolean h) {
        hatchling = h;
        grownIn = h ? EndOverhaulConfig.crawlerGrowTicks() : 0;
        getAttribute(Attributes.SCALE).setBaseValue(h ? EndOverhaulConfig.crawlerHatchlingScale() : 1.0);
        refreshDimensions(); // at once, not on its next tick, so a path found now fits its size
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(h ? EndOverhaulConfig.crawlerHatchlingHealth() : EndOverhaulConfig.crawlerHealth());
        setHealth(getMaxHealth());
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data);
        // no skeleton jockeys in the End caves
        for (Entity rider : getPassengers()) rider.discard();
        ejectPassengers();
        return out;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Hatchling", hatchling);
        tag.putInt("GrownIn", grownIn);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        hatchling = tag.getBoolean("Hatchling");
        grownIn = tag.getInt("GrownIn");
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.SEAM_CRAWLER_AMBIENT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.SEAM_CRAWLER_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.SEAM_CRAWLER_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SEAM_CRAWLER_STEP.get(), 0.15F, 1.0F);
    }
}
