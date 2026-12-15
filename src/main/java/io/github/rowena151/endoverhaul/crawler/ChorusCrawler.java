package io.github.rowena151.endoverhaul.crawler;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.shelf.DriftFields;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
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
 * flowers. It lives in a Chorus Nest or a crafted Chorus Hive, flickers out to chorus in short hops, and feeds: each
 * feed grows a flower on the plant a step, tends the chunk, now and then drops Chorus Litter, and every few feeds on
 * one plant outside stable space turns its lowest block into tended Stabilised Chorus. Full, it swells, hops home and
 * deposits. It can't be tamed and ignores players. Two fed a Chorus Flower each make a nymph.
 * Ethereal: only those living in a crafted hive (or bred, or named) are saved.
 */
public class ChorusCrawler extends Animal implements software.bernie.geckolib.animatable.GeoEntity {
    private static final EntityDataAccessor<Boolean> DATA_FULL = SynchedEntityData.defineId(ChorusCrawler.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_CLIMBING = SynchedEntityData.defineId(ChorusCrawler.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FEEDING = SynchedEntityData.defineId(ChorusCrawler.class, EntityDataSerializers.BOOLEAN);

    @Nullable private BlockPos hive;
    /** The hive's dimension: a Crawler that changes dimension forgets it. */
    @Nullable private ResourceKey<Level> hiveDim;
    private boolean hiveCrafted;
    private int load, stableFeeds, rootFeeds, feedCooldown, hopCooldown;
    @Nullable private BlockPos lastRoot;
    private long scatterUntil;

    public ChorusCrawler(EntityType<? extends ChorusCrawler> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.0, this::isFood, false));
        goalSelector.addGoal(3, new HomeGoal());
        goalSelector.addGoal(4, new FeedGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_FULL, false);
        b.define(DATA_CLIMBING, false);
        b.define(DATA_FEEDING, false);
    }

    // ---- state ----

    public boolean isFull() {
        return entityData.get(DATA_FULL);
    }

    public boolean isFeeding() {
        return entityData.get(DATA_FEEDING);
    }

    /** Whether most of its load was fed on Stabilised Chorus. */
    public boolean stableLoad() {
        return load > 0 && stableFeeds * 2 > load;
    }

    public int load() {
        return load;
    }

    /** For tests: as if it had fed to the full, on Stabilised Chorus or not. */
    public void fillUp(boolean stable) {
        load = EndOverhaulConfig.crawlerFeedsToFill();
        stableFeeds = stable ? load : 0;
        entityData.set(DATA_FULL, true);
    }

    public void emptyLoad() {
        load = 0;
        stableFeeds = 0;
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
        Vec3 d = to.subtract(position());
        double range = hopRange();
        Vec3 aim = d.length() <= range ? to : position().add(d.normalize().scale(range));
        BlockPos c = BlockPos.containing(aim);
        Vec3 best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-1, -1, -1), c.offset(1, 1, 1))) {
            Vec3 at = new Vec3(q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
            if (at.distanceTo(position()) > range + 1.5 || !fits(at)) continue;
            double dd = at.distanceToSqr(to);
            if (dd < bestD) {
                bestD = dd;
                best = at;
            }
        }
        if (best == null) return false;
        Vec3 from = position();
        playAction("hop");
        level.playSound(null, from.x, from.y, from.z, io.github.rowena151.endoverhaul.registry.ModSounds.CHORUS_CRAWLER_HOP.get(), SoundSource.NEUTRAL, 0.3F, 1.0F);
        teleportTo(best.x, best.y, best.z);
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
        level.gameEvent(GameEvent.TELEPORT, from, GameEvent.Context.of(this));
        level.playSound(null, best.x, best.y, best.z, io.github.rowena151.endoverhaul.registry.ModSounds.CHORUS_CRAWLER_HOP.get(), SoundSource.NEUTRAL, 0.3F, 1.0F);
        hopCooldown = 10;
        return true;
    }

    /** Hops (or walks, once close) toward {@code to}. */
    private void moveToward(ServerLevel level, Vec3 to) {
        if (hopCooldown > 0) return;
        if (position().distanceTo(to) > 3 && hopTo(level, to)) return;
        if (position().distanceTo(to) <= 3 && !hopTo(level, to)) getNavigation().moveTo(to.x, to.y, to.z, 1.0);
        hopCooldown = 10;
    }

    // ---- feeding ----

    /**
     * One feed on the chorus block at {@code pos}: grows a flower of its plant a step, tends the chunk, maybe drops
     * litter, fills the Crawler, and (outside stable space) counts toward stabilising the plant. Public for tests.
     */
    public boolean feed(ServerLevel level, BlockPos pos) {
        BlockState fed = level.getBlockState(pos);
        if (!Tending.isChorus(fed)) return false;
        boolean stable = Tending.isStabilised(fed);
        List<BlockPos> plant = Tending.plant(level, pos, 512);
        BlockPos root = Tending.root(plant);
        Tending.tend(level, pos);
        Tending.tend(level, root);
        // A growth step for one of its flowers.
        List<BlockPos> flowers = new ArrayList<>();
        for (BlockPos p : plant) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof ChorusFlowerBlock && s.getValue(ChorusFlowerBlock.AGE) < 5) flowers.add(p);
        }
        if (!flowers.isEmpty()) {
            BlockPos f = flowers.get(random.nextInt(flowers.size()));
            BlockState s = level.getBlockState(f);
            if (s.getBlock() instanceof StabilisedChorusFlowerBlock) {
                if (StabilisedChorusFlowerBlock.fed(level, f)) StabilisedChorusFlowerBlock.grow(level, f, s.getValue(ChorusFlowerBlock.AGE));
            } else s.randomTick(level, f, random);
        }
        // Stabilising, root first, only where the place itself isn't stable.
        rootFeeds = root.equals(lastRoot) ? rootFeeds + 1 : 1;
        lastRoot = root;
        if (rootFeeds >= EndOverhaulConfig.crawlerFeedsToStabilise()) {
            rootFeeds = 0;
            if (!Tending.stableSpace(level, root)) Tending.stabiliseOne(level, plant);
        }
        if (random.nextDouble() < EndOverhaulConfig.crawlerLitterChance()) dropLitter(level, root);
        // Filling, faster while a breath cloud's passing lingers on its hive.
        int gain = hiveBlockEntity() instanceof ChorusHiveBlockEntity h && h.boosted() ? EndOverhaulConfig.crawlerBoostFactor() : 1;
        load = Math.min(EndOverhaulConfig.crawlerFeedsToFill(), load + gain);
        if (stable) stableFeeds = Math.min(load, stableFeeds + gain);
        if (load >= EndOverhaulConfig.crawlerFeedsToFill()) entityData.set(DATA_FULL, true);
        level.playSound(null, pos, SoundEvents.CHORUS_FLOWER_GROW, SoundSource.NEUTRAL, 0.3F, 1.6F);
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
        // Keep at the plant it was working, while it still has ordinary chorus or growing flowers.
        if (lastRoot != null && lastRoot.closerThan(center, r + 1) && level.isLoaded(lastRoot) && Tending.isChorus(level.getBlockState(lastRoot))) {
            List<BlockPos> plant = Tending.plant(level, lastRoot, 512);
            BlockPos pick = plant.get(random.nextInt(plant.size()));
            if (openSide(level, pick) != null) return pick;
        }
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int i = EndOverhaulConfig.crawlerScanSamples(); i > 0; i--) {
            q.setWithOffset(center, random.nextInt(2 * r + 1) - r, random.nextInt(2 * r + 1) - r, random.nextInt(2 * r + 1) - r);
            if (level.isLoaded(q) && Tending.isChorus(level.getBlockState(q)) && openSide(level, q) != null) return q.immutable();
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
        private int ticks, feeding;

        FeedGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isFull() || isInLove() || feedCooldown > 0 || !(level() instanceof ServerLevel sl)) return false;
            target = findChorus(sl);
            if (target == null) feedCooldown = 40;
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && ticks < 400 && level().isLoaded(target) && Tending.isChorus(level().getBlockState(target)) && !isFull();
        }

        @Override
        public void start() {
            ticks = 0;
            feeding = 0;
        }

        @Override
        public void stop() {
            target = null;
            entityData.set(DATA_FEEDING, false);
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
                BlockPos side = openSide(sl, target);
                if (side != null) moveToward(sl, new Vec3(side.getX() + 0.5, side.getY(), side.getZ() + 0.5));
                return;
            }
            // Clinging to the plant while it feeds.
            entityData.set(DATA_FEEDING, true);
            setDeltaMovement(Vec3.ZERO);
            getNavigation().stop();
            if (++feeding >= EndOverhaulConfig.crawlerFeedTicks()) {
                feed(sl, target);
                target = null;
            }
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
            if (isFull()) return true;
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
            BlockPos side = openSide(sl, hive);
            if (side != null) moveToward(sl, new Vec3(side.getX() + 0.5, side.getY(), side.getZ() + 0.5));
        }
    }

    // ---- ticking: climbing, clinging, finding a hive ----

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) entityData.set(DATA_CLIMBING, horizontalCollision);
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
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "base", 3, state -> {
            String a = isDeadOrDying() ? "death" : isFeeding() ? "tend" : onClimbable() && !onGround() ? "climb" : state.isMoving() ? "walk" : "idle";
            return state.setAndContinue(io.github.rowena151.endoverhaul.anim.Anims.loopOrHold(MODEL, a));
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.actions(this, MODEL, "hop", "hatch", "enter_hive", "hurt"));
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, anim);
    }

    /** Its death animation (1 s, after a short blend) plays out before it goes. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= 25 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean onClimbable() {
        return entityData.get(DATA_CLIMBING);
    }

    @Override
    public boolean isNoGravity() {
        return isFeeding() || super.isNoGravity();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (feedCooldown > 0) feedCooldown--;
        if (hopCooldown > 0) hopCooldown--;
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
        if (!isFull()) return;
        int min = EndOverhaulConfig.crawlerKillMin(), n = min + random.nextInt(EndOverhaulConfig.crawlerKillMax() - min + 1);
        if (n > 0) spawnAtLocation(new ItemStack(stableLoad() ? ModItems.STABILISED_CHORUS_FRUIT.get() : Items.CHORUS_FRUIT, n));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        // Startled, it phases a short hop away (the hop is its flinch), or flinches where it is.
        if (hit && isAlive() && !(level() instanceof ServerLevel sl && random.nextInt(3) == 0
                && hopTo(sl, position().add(random.nextInt(9) - 4, random.nextInt(3), random.nextInt(9) - 4)))) playAction("hurt");
        return hit;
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
        tag.putInt("RootFeeds", rootFeeds);
        if (lastRoot != null) tag.putLong("LastRoot", lastRoot.asLong());
        tag.putLong("ScatterUntil", scatterUntil);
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
        rootFeeds = tag.getInt("RootFeeds");
        lastRoot = tag.contains("LastRoot") ? BlockPos.of(tag.getLong("LastRoot")) : null;
        scatterUntil = tag.getLong("ScatterUntil");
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
    protected float getSoundVolume() {
        return 0.3F;
    }

    @Override
    public float getVoicePitch() {
        return 1.4F + (random.nextFloat() - 0.5F) * 0.2F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }
}
