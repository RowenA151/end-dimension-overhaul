package io.github.rowena151.endoverhaul.crawler;

import io.github.rowena151.endoverhaul.combat.LeapGoal;
import io.github.rowena151.endoverhaul.combat.Swing;
import io.github.rowena151.endoverhaul.combat.SwingGoal;
import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.CrawlerCombatConfig;
import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MobCombatConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

/**
 * The Seam Crawler (bestiary sphere 2): a pale crawler of the End caves. A vanilla spider underneath (wall climbing,
 * but light-shy: its paths never step into light of {@code seamCrawler.lightLimit} or more, it never pounces or
 * drops onto a target standing in such light, and one caught in light (a torch placed by it) runs for the dark first.
 * It is an ambusher ({@code crawlerCombat.seam}): it moves in short bursts with freezes between, holds dead still while
 * the player it stalks looks its way (until its nerve breaks), crouches and pounces at
 * where its target stood (a miss leaves it sprawled, a hit pins the target a moment and sends it back to the dark), and
 * lets go of a wall, dust falling first, to drop onto a target below. It drops string.
 * A hatchling (from a Crawler Sac) is small and weak, and frogs eat it until it grows up.
 */
public class SeamCrawler extends Spider implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    private boolean hatchling;
    private int grownIn;
    private int dropCooldown;
    private int pounceCooldown = 30;
    /** Ticks it still lies sprawled after a missed pounce, and ticks it still runs from the one it pounced on. */
    private int sprawled, retreating;
    /** Ticks its prey has had it in view (running down again while it looks away), and ticks its nerve stays broken after too long of that. */
    private int stared, bold;
    private boolean watched;
    /** Clinging to a wall with its grip loosening (server side): it neither slides nor lets go until the warning ends. */
    private boolean hanging;
    /** Server side: the way to the wall it is climbing down, or null. */
    @Nullable private Direction ledge;
    /** Stood on something last tick. */
    private boolean footing;
    /** Ticks it has pushed up a wall under a roof without getting any higher, and how high it was. */
    private int pressed;
    private double pressedAt;
    /** On its way down from under a roof. */
    private boolean offRoof;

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

    /** Whether light keeps it away (a Seam Crawler's nature; the Keeper's Chainbound Crawlers are past it, and one a Trial Core called would wait on the rim for ever). */
    public boolean lightShy() {
        return !getTags().contains(io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity.MOB_TAG);
    }

    public static boolean isBright(Level level, BlockPos pos) {
        return level.getMaxLocalRawBrightness(pos) >= EndOverhaulConfig.crawlerLightLimit();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new FleeLightGoal(this));
        addAttackGoals();
        goalSelector.addGoal(5, new SwingGoal(this, 1.0, bite()) {
            @Override
            protected boolean maySwing() {
                return mayBite();
            }

            @Override
            protected void missedOrHit(boolean hit) {
                bitten(hit);
            }

            @Override
            protected boolean mayProwlTo(Vec3 at) {
                return !isBright(BlockPos.containing(at)); // never into the light
            }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return !sizingUp() && super.canUse();
            }
        });
    }

    /** Ticks after it appears in which it only looks. */
    private static final int FRESH = 20;
    private int warnedUntil = FRESH;

    /** It came out for a fight: it doesn't look first, nor warn. */
    public void roused() {
        roused = true;
    }

    private boolean roused;

    /** Whether it is showing somebody something ({@code alive/antic}) or has just done so: a warning is worth nothing with the bite right behind it. */
    protected boolean sizingUp() {
        if (roused) return false;
        if (io.github.rowena151.endoverhaul.alive.antic.Antics.at(this) != null) warnedUntil = tickCount + io.github.rowena151.endoverhaul.config.MobLifeConfig.anticGrace();
        return tickCount < warnedUntil;
    }

    /** Its bite: it rears with its forelegs up, then lunges. */
    protected Swing bite() {
        return Swing.of(MobCombatConfig.CRAWLER_BITE, "bite_windup", "bite", "bite_miss", 3, ModSounds.SEAM_CRAWLER_REAR, ModSounds.SEAM_CRAWLER_BITE);
    }

    /** Its bite is done, landed or not. */
    protected void bitten(boolean hit) {}

    /** Is it on its feet and at it (not sprawled, nor running from what it pounced on)? */
    protected boolean mayBite() {
        return sprawled <= 0 && retreating <= 0;
    }

    /** Its kind's own ways to attack, at priorities 3 and 4 (above the plain bite). The other Crawlers replace these. */
    protected void addAttackGoals() {
        goalSelector.addGoal(3, new RetreatGoal(this));
        goalSelector.addGoal(3, new DropOntoTargetGoal(this));
        goalSelector.addGoal(4, new PounceGoal(this));
    }

    /** May a Crawler's special attacks (not its bite) touch {@code e}? Not creative or spectating players. */
    public static boolean fair(@Nullable LivingEntity e) {
        return e != null && e.isAlive() && !(e instanceof Player p && (p.getAbilities().invulnerable || p.isSpectator()));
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

        /** Stops it dead: vanilla's drops only the path, and the climber would go on heading for its straight-line target. */
        @Override
        public void stop() {
            super.stop();
            pathTo = null;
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

    /**
     * Caught in bright light, it runs for the nearest dark spot it can reach. Where none is near, any dark spot it can set
     * out for will do, and it looks for a near one again {@link #LOOK_AGAIN} ticks later at the soonest.
     */
    static final class FleeLightGoal extends Goal {
        /** Dark floors nearest to it that one path search weighs against each other. */
        private static final int SPOTS = 12;
        private static final int LOOK_AGAIN = 10;
        private final SeamCrawler crawler;
        private int nextLook;

        FleeLightGoal(SeamCrawler crawler) {
            this.crawler = crawler;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return crawler.tickCount >= nextLook && crawler.isBright(crawler.blockPosition());
        }

        @Override
        public void start() {
            int range = EndOverhaulConfig.crawlerFleeRange();
            crawler.getNavigation().stop(); // forget whatever it was heading for
            Path way = crawler.getNavigation().createPath(darkFloors(range), 0);
            if (way != null && way.canReach() && crawler.getNavigation().moveTo(way, 1.3)) return;
            nextLook = crawler.tickCount + LOOK_AGAIN;
            for (int i = 0; i < 16; i++) {
                Vec3 v = DefaultRandomPos.getPos(crawler, range, 4);
                if (v != null && !crawler.isBright(BlockPos.containing(v)) && crawler.getNavigation().moveTo(v.x, v.y, v.z, 1.3)) return;
            }
        }

        /** The floors nearest to it that are dark under its whole body, at most {@link #SPOTS} of them. */
        private Set<BlockPos> darkFloors(int range) {
            int wide = Mth.floor(crawler.getBbWidth() + 1) - 1; // as path nodes count it: from the node's block towards +x and +z
            Set<BlockPos> spots = new HashSet<>();
            for (BlockPos p : BlockPos.withinManhattan(crawler.blockPosition(), range, 4, range)) {
                if (!crawler.level().getBlockState(p).getCollisionShape(crawler.level(), p).isEmpty() || !darkOver(p, wide)) continue;
                BlockPos below = p.below();
                if (!crawler.level().getBlockState(below).isFaceSturdy(crawler.level(), below, Direction.UP)) continue;
                spots.add(p.immutable());
                if (spots.size() >= SPOTS) break;
            }
            return spots;
        }

        private boolean darkOver(BlockPos p, int wide) {
            for (BlockPos at : BlockPos.betweenClosed(p, p.offset(wide, 0, wide))) if (crawler.isBright(at)) return false;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return !crawler.getNavigation().isDone() && crawler.isBright(crawler.blockPosition());
        }
    }

    /**
     * The pounce: at {@code pounceMinRange}-{@code pounceMaxRange} blocks it crouches for {@code pounceWindup} ticks, stops
     * following its target {@code pounceLock} ticks before the end, and springs at that spot. Touching the target on the way
     * is a bite and a moment of Slowness; coming down without it, it lies sprawled.
     */
    static final class PounceGoal extends LeapGoal {
        private final SeamCrawler crawler;

        PounceGoal(SeamCrawler crawler) {
            super(crawler);
            this.crawler = crawler;
        }

        @Override
        protected boolean canLeap(@Nullable LivingEntity t) {
            return crawler.canPounce(t);
        }

        @Override
        protected boolean lost(LivingEntity t) {
            // gone, far off or, while it still crouches, safe in the light
            return !crawler.inReach(t, CrawlerCombatConfig.pounceMax()) || crawler.onGround() && crawler.isBright(t.blockPosition());
        }

        @Override
        protected int windup() {
            return CrawlerCombatConfig.pounceWindup();
        }

        @Override
        protected int lock() {
            return CrawlerCombatConfig.pounceLock();
        }

        @Override
        protected double lift() {
            return CrawlerCombatConfig.pounceLift();
        }

        @Override
        protected void crouch() {
            crawler.pounceCooldown = CrawlerCombatConfig.pounceCooldown();
            crawler.playAction("pounce_windup");
            crawler.playSound(ModSounds.SEAM_CRAWLER_WINDUP.get(), 1.0F, io.github.rowena151.endoverhaul.sound.ChargeSounds.pitch(ModSounds.SEAM_CRAWLER_WINDUP.get(), windup()));
        }

        @Override
        protected void uncrouch() {
            crawler.stopTriggeredAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, null);
        }

        @Override
        protected void pushOff() {
            crawler.playAction("leap");
        }

        @Override
        protected void sprung() {
            crawler.playSound(ModSounds.SEAM_CRAWLER_POUNCE.get(), 1.0F, 1.0F);
        }

        @Override
        protected void landed(LivingEntity t) {
            crawler.pinned(t);
        }

        @Override
        protected void missed() {
            crawler.sprawl();
        }

        @Override
        protected void gaveUp() {
            crawler.playAction("hurt");
        }
    }

    /** Is {@code t} still fair game, in this world and no further than half as far again as {@code range}? (It may have teleported.) */
    private boolean inReach(@Nullable LivingEntity t, double range) {
        return fair(t) && t.level() == level() && distanceTo(t) <= range * 1.5;
    }

    /** May it pounce at {@code t} now? In range on the ground, in sight, in the dark; hatchlings are too small. */
    public boolean canPounce(@Nullable LivingEntity t) {
        if (!fair(t) || pounceCooldown > 0 || retreating > 0 || hatchling || !onGround() || isBright(t.blockPosition())) return false;
        double d = distanceTo(t);
        return d >= CrawlerCombatConfig.pounceMin() && d <= CrawlerCombatConfig.pounceMax() && Math.abs(t.getY() - getY()) <= 2.5 && hasLineOfSight(t);
    }

    /** Test hook: ticks before it may pounce again. */
    public void setPounceCooldown(int ticks) {
        pounceCooldown = ticks;
    }

    /** A pounce that landed: a bite, a moment of Slowness, and it runs for the dark. */
    private void pinned(LivingEntity t) {
        setDeltaMovement(getDeltaMovement().multiply(0.2, 1, 0.2));
        if (!doHurtTarget(t)) return;
        playAction("attack");
        int slow = CrawlerCombatConfig.pounceSlowTicks();
        if (slow > 0) t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slow, CrawlerCombatConfig.pounceSlowLevel() - 1), this);
        retreating = CrawlerCombatConfig.retreatTicks();
    }

    /** A pounce that missed: it lies sprawled for {@code pounceMissTicks}, open to a blow. */
    private void sprawl() {
        sprawled = CrawlerCombatConfig.pounceMissTicks();
        getNavigation().stop();
        if (sprawled > 0) playAction("sprawl");
    }

    public boolean isSprawled() {
        return sprawled > 0;
    }

    public boolean isRetreating() {
        return retreating > 0;
    }

    /** After a pounce that landed it runs from its target, by dark ground only (its navigation sees to that). */
    static final class RetreatGoal extends Goal {
        private final SeamCrawler crawler;

        RetreatGoal(SeamCrawler crawler) {
            this.crawler = crawler;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return crawler.retreating > 0 && crawler.getTarget() != null;
        }

        @Override
        public void tick() {
            LivingEntity from = crawler.getTarget();
            if (from == null || !crawler.getNavigation().isDone()) return;
            Vec3 v = DefaultRandomPos.getPosAway(crawler, CrawlerCombatConfig.retreatRange(), 4, from.position());
            if (v != null && !crawler.isBright(BlockPos.containing(v))) crawler.getNavigation().moveTo(v.x, v.y, v.z, 1.35);
        }

        @Override
        public void stop() {
            crawler.getNavigation().stop();
        }
    }

    /**
     * Clinging to a wall above its target, it loosens its grip for {@code dropWarning} ticks, dust falling from under it,
     * then lets go and drops onto it (never into light).
     */
    static final class DropOntoTargetGoal extends Goal implements WindUp {
        private final SeamCrawler crawler;
        private int warn;
        @Nullable
        private LivingEntity aim;

        DropOntoTargetGoal(SeamCrawler crawler) {
            this.crawler = crawler;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = crawler.getTarget();
            if (t == null || !t.isAlive() || crawler.dropCooldown > 0 || !crawler.isClimbing()) return false;
            double dx = t.getX() - crawler.getX(), dz = t.getZ() - crawler.getZ(), reach = EndOverhaulConfig.crawlerDropReach();
            return t.getY() < crawler.getY() - 2 && dx * dx + dz * dz <= reach * reach && !crawler.isBright(t.blockPosition())
                    && AttackTurns.claim(crawler, t, CrawlerCombatConfig.dropWarning() + 8);
        }

        @Override
        public boolean windingUp() {
            return warn > 0;
        }

        @Override
        public boolean canContinueToUse() {
            return warn > 0 && crawler.getTarget() != null && !crawler.isBright(crawler.getTarget().blockPosition());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            aim = crawler.getTarget();
            warn = CrawlerCombatConfig.dropWarning();
            crawler.getNavigation().stop();
            if (warn <= 0) {
                letGo();
                return;
            }
            crawler.hanging = true;
            crawler.playAction("drop_windup");
            crawler.playSound(ModSounds.SEAM_CRAWLER_WINDUP.get(), 1.0F, io.github.rowena151.endoverhaul.sound.ChargeSounds.pitch(ModSounds.SEAM_CRAWLER_WINDUP.get(), warn));
        }

        @Override
        public void stop() {
            if (warn > 0) crawler.stopTriggeredAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "drop_windup");
            warn = 0;
            if (aim != null) AttackTurns.release(crawler, aim);
            aim = null;
            crawler.hanging = false;
            crawler.dropCooldown = Math.max(crawler.dropCooldown, 20);
        }

        @Override
        public void tick() {
            if (warn <= 0) return;
            crawler.setDeltaMovement(Vec3.ZERO);
            if (crawler.level() instanceof ServerLevel sl && warn % 2 == 0) {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.END_STONE.defaultBlockState()),
                        crawler.getX(), crawler.getY() - 0.1, crawler.getZ(), 3, 0.4, 0.05, 0.4, 0.0);
            }
            if (--warn <= 0) letGo();
        }

        private void letGo() {
            LivingEntity t = crawler.getTarget();
            crawler.hanging = false;
            crawler.ledge = null;
            crawler.setClimbing(false);
            crawler.playAction("leap");
            Vec3 way = t == null || t.level() != crawler.level() ? Vec3.ZERO : new Vec3(t.getX() - crawler.getX(), 0, t.getZ() - crawler.getZ());
            double reach = EndOverhaulConfig.crawlerDropReach();
            if (way.lengthSqr() > reach * reach) way = way.normalize().scale(reach); // it moved off during the warning
            crawler.setDeltaMovement(way.scale(0.2));
            crawler.playSound(ModSounds.SEAM_CRAWLER_DROP.get(), 1.0F, 1.0F);
            crawler.dropCooldown = 60;
        }
    }

    /** Frozen between bursts: only while it isn't about to bite, and only on the ground (never let go of a wall by it). */
    public boolean isFrozen() {
        if (sprawled > 0) return true;
        if (retreating > 0) return false; // no stopping while it runs
        int burst = EndOverhaulConfig.crawlerBurstTicks(), freeze = EndOverhaulConfig.crawlerFreezeTicks();
        if (freeze <= 0 || !onGround() || isClimbing()) return false;
        LivingEntity t = getTarget();
        if (t != null && distanceToSqr(t) < 9) return false;
        if (isStaredDown()) return true;
        return (tickCount + getId() * 7) % (burst + freeze) >= burst;
    }

    /** Does it hold still under its prey's eyes? (The Chime Crawlers' pack comes on regardless.) */
    protected boolean mindsTheGaze() {
        return true;
    }

    /** Has {@code p} got it in view: near the middle of the screen, with nothing between? */
    private boolean inViewOf(Player p) {
        Vec3 to = getBoundingBox().getCenter().subtract(p.getEyePosition());
        double d = to.length();
        return d > 1.0E-4 && p.getViewVector(1.0F).dot(to) / d >= Math.cos(Math.toRadians(CrawlerCombatConfig.gazeDegrees())) && p.hasLineOfSight(this);
    }

    /** Counts how long its prey has watched it: past {@code gazeNerveTicks} it comes on anyway for {@code gazeBoldTicks}. */
    private void feelGaze() {
        if (bold > 0) bold--;
        int nerve = CrawlerCombatConfig.gazeNerveTicks();
        watched = nerve > 0 && mindsTheGaze() && getTarget() instanceof Player p && inViewOf(p) && !isBright(blockPosition()); // light sends it running, watched or not
        if (!watched) stared = Math.max(0, stared - 1); // a glance aside doesn't give it its nerve back
        else if (bold <= 0 && ++stared > nerve) {
            stared = 0;
            bold = CrawlerCombatConfig.gazeBoldTicks();
        }
    }

    /** Is it holding still because its prey looks at it? */
    public boolean isStaredDown() {
        return watched && bold <= 0;
    }

    @Override
    public void travel(Vec3 input) {
        if (ledge != null && !level().isClientSide) {
            // Struck, blown or springing: whatever moves it tears it off the face.
            Vec3 v = getDeltaMovement();
            if (hurtTime > 0 || v.y > 0 || v.horizontalDistanceSqr() > 0.04 || hasEffect(MobEffects.LEVITATION)) ledge = null;
        }
        if (ledge != null && !level().isClientSide) climbDown();
        else super.travel(!level().isClientSide && isFrozen() ? Vec3.ZERO : input);
    }

    /** Walked off an edge with a drop under it: it holds on to the face it came over and runs down that, instead of falling. */
    private void takeLedge() {
        boolean stepped = footing && !onGround();
        footing = onGround();
        if (ledge != null && (onGround() || hanging || hurtTime > 0 || !isAlive() || isInWater() || isPassenger() || !faces(ledge, 0.1))) ledge = null;
        double speed = EndOverhaulConfig.crawlerLedgeSpeed();
        if (!stepped || speed <= 0 || ledge != null || hanging || hurtTime > 0 || !isAlive() || isPassenger() || isInWater()) return;
        Vec3 v = getDeltaMovement();
        if (v.y > 0 || !level().noCollision(this, getBoundingBox().move(0, -0.6, 0))) return; // it sprang, or it is only a step
        // The face behind it first, else one at its side.
        Direction back = Direction.getNearest(-v.x, 0, -v.z);
        if (back.getAxis().isHorizontal() && faces(back, 0.4)) ledge = back;
        else for (Direction d : Direction.Plane.HORIZONTAL) if (faces(d, 0.4)) ledge = d;
        if (ledge != null) setDeltaMovement(0, -speed / 20, 0);
    }

    /** Ticks pressed up under a roof before it climbs down again. */
    private static final int PRESSED = 30;

    /**
     * Up a wall that stands between it and where it wants to go it would push on under the roof for good: paths start from
     * the ground only, and without one a climber heads straight for its prey. So it runs down that wall, and goes round.
     */
    private void leaveRoof() {
        if (offRoof && ledge == null) {
            offRoof = false;
            if (onGround()) { // down: a path at once, before it heads straight for its prey and up again
                getNavigation().stop();
                LivingEntity t = getTarget();
                if (t != null) getNavigation().moveTo(t, 1);
            }
        }
        if (!isClimbing() || onGround() || hanging || ledge != null || isInWater() || Math.abs(getY() - pressedAt) > 0.3) {
            pressed = 0;
            pressedAt = getY();
            return;
        }
        double speed = EndOverhaulConfig.crawlerLedgeSpeed();
        if (++pressed < PRESSED || speed <= 0) return;
        pressed = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) if (faces(d, 0.4)) ledge = d;
        offRoof = ledge != null;
        if (offRoof) setDeltaMovement(0, -speed / 20, 0);
    }

    /** Whether a wall stands at its feet on side {@code d}, within half a block, {@code below} blocks under it at the lowest. */
    private boolean faces(Direction d, double below) {
        AABB b = getBoundingBox();
        return !level().noCollision(this, new AABB(b.minX, b.minY - below, b.minZ, b.maxX, b.minY + 0.05, b.maxZ).deflate(0.05, 0, 0.05).move(d.getStepX() * 0.5, 0, d.getStepZ() * 0.5));
    }

    private void climbDown() {
        double fall = EndOverhaulConfig.crawlerLedgeSpeed() / 20;
        move(net.minecraft.world.entity.MoverType.SELF, new Vec3(ledge.getStepX() * 0.25, -fall, ledge.getStepZ() * 0.25));
        setDeltaMovement(0, -fall, 0);
        resetFallDistance();
        calculateEntityAnimation(false);
    }

    /** Holds on to the wall it is at, or lets go of it. */
    protected void clingHere(boolean on) {
        hanging = on;
        wallUntil = 0;
        if (!on) setClimbing(false);
    }

    /** Until when it is on a wall of its own choice (alive/antic). */
    private int wallUntil;

    /** For the next {@code ticks} it holds on to the wall it stands at, going up it by {@code up} blocks a tick. */
    public void holdWall(int ticks, double up) {
        if (level().isClientSide) return;
        clingHere(true);
        wallUntil = tickCount + ticks;
        setDeltaMovement(0, up, 0);
        resetFallDistance();
    }

    public boolean isClimbingDown() {
        return ledge != null;
    }

    /**
     * It lives in cracks and is wider than a block, so in a passage one block wide its sides overlap both walls, and
     * vanilla's test would choke it there. It chokes only where its middle is in the rock too.
     */
    @Override
    public boolean isInWall() {
        if (!super.isInWall()) return false;
        BlockPos eye = BlockPos.containing(getEyePosition());
        return level().getBlockState(eye).isSuffocating(level(), eye);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            takeLedge();
            leaveRoof();
        }
        if (wallUntil > 0 && tickCount >= wallUntil) clingHere(false);
        if (hanging && !level().isClientSide) setClimbing(true); // the spider only counts as climbing while it pushes at the wall
    }

    @Override
    public boolean isNoGravity() {
        return hanging || super.isNoGravity();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        setAggressive(getTarget() != null); // synced: the client shows its hunting freeze
        feelGaze();
        if (dropCooldown > 0) dropCooldown--;
        if (pounceCooldown > 0) pounceCooldown--;
        if (sprawled > 0) sprawled--;
        if (webIn > 0) webIn--;
        if (retreating > 0) retreating--;
        // Waiting on a wall, now and then it works its spinnerets.
        if (isClimbing() && getTarget() == null && getDeltaMovement().horizontalDistanceSqr() < 1.0E-4 && random.nextInt(600) == 0) playAction("spin");
        if (hatchling && --grownIn <= 0) setHatchling(false);
    }

    // ---- model (GeckoLib) ----

    /** The model, clips and life layer (the other Crawlers have their own: the same bones and shared clips, and some of their own). */
    static final String MODEL = "seam_crawler";

    /** The GeckoLib model (geo, clips and life layer) it plays. */
    protected String model() {
        return MODEL;
    }
    /** What comes between its main idle. */
    protected String[] idles() {
        return new String[] {"idle_groom", "idle_taste", "idle_twitch", "idle_shift", "idle_drowse", "idle_itch", "idle_hark"};
    }
    /** The shared clips' own speeds at controller speed 1 (scripts/models/crawler_clips.py: each model's script prints them). */
    private static final double WALK_BPS = 3.37, SIDLE_BPS = 3.54, STALK_BPS = 0.39, CLIMB_BPS = 2.01, TURN_DPS = 70;
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache = software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);
    /** Client side: smoothed body turn (degrees/second, + to the right) and whether it is bursting (with hysteresis). */
    private float turnRate;
    private boolean bursting;

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        final String model = model();
        final io.github.rowena151.endoverhaul.anim.Anims.Idles idles =
                io.github.rowena151.endoverhaul.anim.Anims.idles(model, "idle", idles());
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
                case "sidle_left", "sidle_right" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(ground, SIDLE_BPS, 0.4F, 2.0F));
                case "stalk" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(ground, STALK_BPS, 0.5F, 2.5F));
                case "climb" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(
                        Math.max(ground, Math.abs(getY() - yo) * 20 / size), CLIMB_BPS, 0.02F, 2.5F));
                case "turn_left", "turn_right" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(Math.abs(turnRate), TURN_DPS, 0.6F, 2.5F));
                default -> { }
            }
            return state.setAndContinue(io.github.rowena151.endoverhaul.anim.Anims.loopOrHold(model, a));
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.moods(this, model, true));
        controllers.add(actions());
    }

    /** Its one-shot actions (triggered by {@link #playAction}), over the base clip. */
    protected io.github.rowena151.endoverhaul.anim.BlowController<SeamCrawler> actions() {
        return actions("pounce_windup", "sprawl", "drop_windup");
    }

    /** The one-shots every Crawler has, and {@code own}. */
    protected final io.github.rowena151.endoverhaul.anim.BlowController<SeamCrawler> actions(String... own) {
        var c = io.github.rowena151.endoverhaul.anim.Anims.fightActions((SeamCrawler) this, model(), "leap", "attack", "bite_windup", "bite", "bite_miss", "spin", "hurt");
        for (String a : own) c.triggerableAnim(a, io.github.rowena151.endoverhaul.anim.Anims.once(model(), a));
        return c;
    }

    /** How it goes to its {@code left}, or right, with its face to its prey; null for one that has no such gait. */
    @Nullable
    protected String sideways(boolean left) {
        return null;
    }

    /** The base clip now, or null for an idle (client side, from the base controller every frame). Hunting, it
     *  freezes dead still between bursts; at peace it grooms, tastes the air, twitches (T13a). */
    private String basePose(boolean moving) {
        if (isDeadOrDying()) return "death";
        // on a wall it climbs even straight up (no sideways motion, so GeckoLib doesn't call it moving), and clings there still
        if (isClimbing() && !onGround()) return "climb";
        double ground = Math.hypot(getX() - xo, getZ() - zo) * 20 / Math.max(0.1, getScale());
        if (moving || ground > 0.1) {
            if (isClimbing()) return "climb";
            bursting = ground > (bursting ? 0.9 : 1.2);
            turnRate = 0;
            double yaw = Math.toRadians(yBodyRot), left = (getX() - xo) * Math.cos(yaw) + (getZ() - zo) * Math.sin(yaw), on = (getZ() - zo) * Math.cos(yaw) - (getX() - xo) * Math.sin(yaw);
            if (bursting && Math.abs(left) > 1.2 * Math.abs(on)) {
                String side = sideways(left > 0);
                if (side != null) return side;
            }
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
        if (sprawled > 0) return false; // on its back
        return super.doHurtTarget(target);
    }

    @Override
    protected void actuallyHurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        if (getHealth() < before && getHealth() > 0.0F && !WindUp.of(this)) playAction("hurt");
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

    /** Ticks before it has web to give again. */
    private int webIn;

    /** Sprawled after a pounce that missed, its web lies open: Shears take it as a Cobweb. */
    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (!held.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.SHEARS_HARVEST)) return super.mobInteract(player, hand);
        if (level().isClientSide) return net.minecraft.world.InteractionResult.PASS; // only the server knows it is sprawled
        if (!isAlive() || !isSprawled() || hatchling || webIn > 0 || MobUsesConfig.crawlerWebTicks() <= 0) return super.mobInteract(player, hand);
        webIn = MobUsesConfig.crawlerWebTicks();
        spawnAtLocation(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBWEB), 0.4F);
        playSound(net.minecraft.sounds.SoundEvents.SHEEP_SHEAR, 1.0F, 1.0F);
        gameEvent(net.minecraft.world.level.gameevent.GameEvent.SHEAR, player);
        held.hurtAndBreak(1, player, getSlotForHand(hand));
        return net.minecraft.world.InteractionResult.SUCCESS;
    }

    /** Test hook: it missed, and lies there. */
    public void sprawlNow() {
        sprawl();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("WebIn", webIn);
        tag.putBoolean("Hatchling", hatchling);
        tag.putInt("GrownIn", grownIn);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        webIn = tag.getInt("WebIn");
        hatchling = tag.getBoolean("Hatchling");
        grownIn = tag.getInt("GrownIn");
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return ModSounds.SEAM_CRAWLER_AMBIENT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return ModSounds.SEAM_CRAWLER_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return ModSounds.SEAM_CRAWLER_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(ModSounds.SEAM_CRAWLER_STEP.get(), 0.15F, 1.0F);
    }
}
