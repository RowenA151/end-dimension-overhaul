package io.github.rowena151.endoverhaul.prey;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import io.github.rowena151.endoverhaul.enhance.Charging;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.family.Family;
import io.github.rowena151.endoverhaul.family.FamilyGoal;
import io.github.rowena151.endoverhaul.family.Member;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Shardmole (2026-12-17): a low dark digger of the Crystal Shelf with Shelf crystals grown through its back. When a
 * player who is not sneaking, or a First, comes close (or something hurts it) it digs itself into the ground, leaving
 * only its crystals showing like a little cluster, and takes far less damage there; with nothing near for a while it
 * climbs back out. The First catch it above ground. It may drop a Small Shelf Crystal Bud.
 *
 * <p>Fed an Amethyst Shard it finds ore (Rowen 2026-12-22: worth taking somewhere else): it feels for the nearest ore buried
 * round it, in any dimension, goes to stand over it, points at it, digs in there and throws up bits of that ore.
 */
public class Shardmole extends PathfinderMob implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, EndPrey, Member {
    private static final EntityDataAccessor<Boolean> BURROWED = SynchedEntityData.defineId(Shardmole.class, EntityDataSerializers.BOOLEAN);
    /** It stands over an ore, pointing at it. */
    private static final EntityDataAccessor<Boolean> POINTS = SynchedEntityData.defineId(Shardmole.class, EntityDataSerializers.BOOLEAN);
    /** Ticks dug in with nothing near (server). */
    private int calm;

    public Shardmole(EntityType<? extends Shardmole> type, Level level) {
        super(type, level);
        xpReward = 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.MOVEMENT_SPEED, 0.17).add(Attributes.ARMOR, 4.0)
                .add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(BURROWED, false);
        b.define(POINTS, false);
        b.define(BABY, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new HoldStillGoal(this, this::burrowed));
        goalSelector.addGoal(1, new SeekGoal());
        goalSelector.addGoal(2, new FamilyGoal(this, 1.1));
        goalSelector.addGoal(4, new TemptGoal(this, 1.2, s -> s.is(FOOD) && !isBaby(), false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    // ---- young ones ----

    private static final EntityDataAccessor<Boolean> BABY = SynchedEntityData.defineId(Shardmole.class, EntityDataSerializers.BOOLEAN);
    /** What two of them are fed to have a young one. */
    public static final TagKey<Item> BREEDS_ON = TagKey.create(Registries.ITEM, EndOverhaul.id("shardmole_breeding_food"));
    private final Family family = new Family(this, BABY, BREEDS_ON);

    @Override
    public Family family() {
        return family;
    }

    @Override
    public boolean isBaby() {
        return entityData.get(BABY);
    }

    @Override
    public void setBaby(boolean young) {
        family.setBaby(young);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (BABY.equals(key)) refreshDimensions();
    }

    @Override
    public boolean courts() {
        return !burrowed() && ore == null;
    }

    @Override
    public String unwilling() {
        return burrowed() && ore == null ? "dug_in" : "busy";
    }

    @Override
    public void declines() {
        if (courts()) triggerAnim(Anims.ACTION, "idle_shake");
    }

    // ---- finding ore ----

    /** What it eats to go looking, and what it looks for. */
    public static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, EndOverhaul.id("shardmole_food"));
    public static final TagKey<Block> FINDS = TagKey.create(Registries.BLOCK, EndOverhaul.id("shardmole_finds"));
    /** How many ores it has shown it remembers, so the next shard finds another. */
    private static final int REMEMBERS = 12;
    /** The ore it is after (server), ticks left to get there, and ticks left to show it once it has dug in. */
    @Nullable
    private BlockPos ore;
    private int walkLeft, pointLeft;
    /** Ticks it has stood pointing at the ore (server). */
    private int stood;
    /** Blocks from the ore at which it forgets it. */
    private static final int FORGETS = 48;
    /** Ticks it is still chewing the shard, before it sets out (server). */
    private int chews;
    private static final int CHEWS = 50;
    private record Shown(BlockPos at, Block ore) {}

    private final Deque<Shown> shown = new ArrayDeque<>();

    @Nullable
    public BlockPos ore() {
        return ore;
    }

    /** Standing still over an ore with its nose to it, before it digs in. */
    public boolean stancing() {
        return entityData.get(POINTS);
    }

    /** Dug in over an ore, throwing up bits of it. */
    public boolean pointing() {
        return ore != null && pointLeft > 0;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        InteractionResult fed = family.interact(player, hand, ModSounds.SHARDMOLE_AMBIENT.get());
        if (fed != null) {
            if (fed == InteractionResult.SUCCESS && !level().isClientSide) triggerAnim(Anims.ACTION, "idle_eat");
            return fed;
        }
        if (!held.is(FOOD) || !isAlive() || isBaby() || MobUsesConfig.oreRange() <= 0) return super.mobInteract(player, hand);
        if (!level().isClientSide) {
            if (ore != null || burrowed()) return InteractionResult.CONSUME; // busy, or it can't reach the shard
            BlockPos found = smell();
            if (found == null) { // nothing down there: it leaves the shard and shakes itself
                triggerAnim(Anims.ACTION, "idle_shake");
                return InteractionResult.CONSUME;
            }
            held.consume(1, player);
            setPersistenceRequired();
            triggerAnim(Anims.ACTION, "idle_eat");
            gameEvent(GameEvent.EAT, player);
            seek(found);
            chews = CHEWS;
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Sets out for the ore at {@code at}. Public for tests and films. */
    public void seek(BlockPos at) {
        ore = at.immutable();
        walkLeft = MobUsesConfig.oreWalkTicks();
        pointLeft = 0;
        if (shown.size() >= REMEMBERS) shown.removeFirst();
        shown.addLast(new Shown(ore, level().getBlockState(ore).getBlock()));
    }

    /** The nearest ore of a vein it hasn't shown lately with no side open to the air (those anybody can see); null for none. Public for tests. */
    @Nullable
    public BlockPos smell() {
        int r = MobUsesConfig.oreRange(), down = MobUsesConfig.oreDepth();
        BlockPos me = blockPosition(), best = null;
        double near = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(me.offset(-r, -down, -r), me.offset(r, -1, r))) {
            double d = p.distSqr(me);
            if (d >= near || !level().isLoaded(p) || !level().getBlockState(p).is(FINDS) || told(p) || !buried(p)) continue;
            near = d;
            best = p.immutable();
        }
        return best;
    }

    /** Whether it has lately shown this ore, or another of the same kind right by it: that is one vein, and the digger is there already. */
    private boolean told(BlockPos p) {
        int vein = MobUsesConfig.oreVein();
        for (Shown q : shown) if (q.at.equals(p) || q.at.distSqr(p) <= vein * vein && level().getBlockState(p).is(q.ore)) return true;
        return false;
    }

    private boolean buried(BlockPos p) {
        for (Direction d : Direction.values()) if (!level().getBlockState(p.relative(d)).isSolidRender(level(), p.relative(d))) return false;
        return true;
    }

    /** On its way to the ore, then dug in over it, every tick (server). Runs here, since dug in it has no goals. */
    private void prospect() {
        int before = stood;
        goAfterOre();
        if (stood == before) stood = 0; // on its way again, dug in, or done
        if (stancing() != stood > 0) entityData.set(POINTS, stood > 0);
    }

    private void goAfterOre() {
        if (ore == null) return;
        if (ore.distSqr(blockPosition()) > FORGETS * FORGETS || !level().isLoaded(ore)) { // carried off, or in another world
            ore = null;
            return;
        }
        BlockState there = level().getBlockState(ore);
        if (!there.is(FINDS)) { // somebody has dug it up
            ore = null;
            return;
        }
        if (chews > 0) {
            getNavigation().stop();
            if (--chews == 0) stopTriggeredAnim(Anims.ACTION, "idle_eat");
            return;
        }
        if (pointLeft > 0) {
            if (burrowed()) calm = 0; // it stays down
            if (--pointLeft == 0) ore = null;
            else if (pointLeft % 12 == 0 && level() instanceof ServerLevel sl) {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, there), getX(), getY() + 0.15, getZ(), 9, 0.2, 0.05, 0.2, 0.12);
                if (pointLeft % 48 == 0) playSound(ModSounds.SHARDMOLE_BURROW.get(), 0.5F, 1.3F);
            }
            return;
        }
        if (burrowed()) { // something hurt it on the way: it goes on once it is out again
            if (--walkLeft <= 0) giveUp();
            return;
        }
        double dx = ore.getX() + 0.5 - getX(), dz = ore.getZ() + 0.5 - getZ();
        boolean over = dx * dx + dz * dz < 0.8;
        if (!over && walkLeft-- > 0) {
            // to the ground over (or, in a cave, under) it: as near as its legs will take it
            if (dx * dx + dz * dz < 4 && getNavigation().isDone()) getMoveControl().setWantedPosition(ore.getX() + 0.5, getY(), ore.getZ() + 0.5, 1.2); // a path ends a block short
            else if (walkLeft % 20 == 19) getNavigation().moveTo(getNavigation().createPath(BlockPos.containing(ore.getX(), getY(), ore.getZ()), 0), 1.5);
            return;
        }
        if (!over || !canDig()) { // it can't get there, or there is no ground to dig in
            if (!over || walkLeft-- <= 0) giveUp();
            return;
        }
        getNavigation().stop();
        if (stood < MobUsesConfig.oreStanceTicks()) {
            stood++;
            return;
        }
        setBurrowed(true);
        pointLeft = MobUsesConfig.orePointTicks();
    }

    /** It can't get to where the ore is: it shakes itself and spits the shard out. The next one finds another. */
    private void giveUp() {
        ore = null;
        getNavigation().stop();
        if (!burrowed()) triggerAnim(Anims.ACTION, "idle_shake");
        spawnAtLocation(Items.AMETHYST_SHARD);
    }

    /** After ore, it pulls its own way on the lead. */
    @Override
    protected boolean shouldStayCloseToLeashHolder() {
        return ore == null && super.shouldStayCloseToLeashHolder();
    }

    private final class SeekGoal extends Goal {
        SeekGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return ore != null && !burrowed(); // the walking itself is prospect()'s
        }
    }

    // ---- digging in ----

    public boolean burrowed() {
        return entityData.get(BURROWED);
    }

    /** Whether it can dig into the ground under it: solid, breakable, not a fluid. */
    public boolean canDig() {
        BlockPos below = blockPosition().below();
        BlockState s = level().getBlockState(below);
        return onGround() && !s.isAir() && s.getFluidState().isEmpty() && s.getDestroySpeed(level(), below) >= 0 && s.isSolidRender(level(), below);
    }

    /** Digs in (true) or climbs out (false). Public for tests. */
    public void setBurrowed(boolean b) {
        if (b == burrowed()) return;
        entityData.set(BURROWED, b);
        calm = 0;
        getNavigation().stop();
        playSound(b ? ModSounds.SHARDMOLE_BURROW.get() : ModSounds.SHARDMOLE_EMERGE.get(), 0.8F, 0.9F + random.nextFloat() * 0.2F);
        dust(12);
    }

    private void dust(int n) {
        if (!(level() instanceof ServerLevel sl)) return;
        BlockState below = level().getBlockState(blockPosition().below());
        if (below.isAir()) return;
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, below), getX(), getY() + 0.1, getZ(), n, 0.35, 0.05, 0.35, 0.08);
    }

    /** Until when it is taken up with a player ({@code alive.antic}). */
    private int shownTo;

    /** A player who is not sneaking (and not in creative or spectator), or a First, within the burrow range. Public for tests. */
    public boolean threatened() {
        double r = EndOverhaulConfig.shardmoleBurrowRange();
        if (r <= 0 || ore != null || Charging.busy(this)) return false; // at work, it minds nobody
        if (io.github.rowena151.endoverhaul.alive.antic.Antics.at(this) != null) shownTo = tickCount + 40;
        double bold = tickCount < shownTo ? Math.min(r, 3.5) : r; // taking a good look at somebody, it lets a player come nearer than else
        return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r), e -> e.isAlive() && e.distanceToSqr(this) <= (e instanceof Player ? bold * bold : r * r)
                && (e instanceof TheFirst || e instanceof Player p && !p.isDiscrete() && !p.isHolding(s -> s.is(FOOD) || family.isFood(s)) && !Charging.trusts(this, p) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(p))).isEmpty();
    }

    /** Watches for threats here, not in the AI step, so it keeps watching (and climbs out) while dug in. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isAlive() || isNoAi()) return;
        prospect();
        family.tick();
        if ((tickCount + getId()) % 5 != 0) return;
        boolean near = threatened();
        if (burrowed()) {
            calm = near ? 0 : calm + 5;
            if (calm >= EndOverhaulConfig.shardmoleEmergeTicks()) setBurrowed(false);
            else if (random.nextInt(8) == 0) dust(2);
        } else if (near && canDig()) setBurrowed(true);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        float a = burrowed() ? (float) (amount * EndOverhaulConfig.shardmoleBurrowedDamage()) : amount;
        boolean hit = super.hurt(source, a);
        if (hit && isAlive() && !level().isClientSide) {
            if (!burrowed() && canDig()) setBurrowed(true);
            calm = 0;
        }
        return hit;
    }

    /** Dug in, nothing pushes it about. */
    @Override
    public boolean isPushable() {
        return !burrowed() && super.isPushable();
    }

    @Override
    public boolean huntable() {
        return !burrowed();
    }

    // ---- spawning and keeping ----

    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType reason) {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isPersistenceRequired() && !hasCustomName() && !isLeashed() && distance > 128 * 128;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        family.save(tag);
        tag.putBoolean("Burrowed", burrowed());
        if (ore != null) {
            tag.putLong("Ore", ore.asLong());
            tag.putInt("OreWalk", walkLeft);
            tag.putInt("OrePoint", pointLeft);
        }
        ListTag told = new ListTag();
        for (Shown q : shown) {
            CompoundTag t = new CompoundTag();
            t.putLong("At", q.at.asLong());
            t.putString("Block", BuiltInRegistries.BLOCK.getKey(q.ore).toString());
            told.add(t);
        }
        if (!told.isEmpty()) tag.put("OreShown", told);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        family.load(tag);
        entityData.set(BURROWED, tag.getBoolean("Burrowed"));
        ore = tag.contains("Ore") ? BlockPos.of(tag.getLong("Ore")) : null;
        walkLeft = tag.getInt("OreWalk");
        pointLeft = tag.getInt("OrePoint");
        shown.clear();
        for (Tag t : tag.getList("OreShown", Tag.TAG_COMPOUND)) {
            CompoundTag q = (CompoundTag) t;
            ResourceLocation id = ResourceLocation.tryParse(q.getString("Block"));
            if (id != null && shown.size() < REMEMBERS) shown.addLast(new Shown(BlockPos.of(q.getLong("At")), BuiltInRegistries.BLOCK.get(id)));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return burrowed() ? null : ModSounds.SHARDMOLE_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SHARDMOLE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SHARDMOLE_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "shardmole";
    private static final RawAnimation WALK = Anims.loop(MODEL, "walk");
    private static final RawAnimation POINT = Anims.loop(MODEL, "point");
    private static final RawAnimation RUN = Anims.loop(MODEL, "run");
    /** Digging in: dig_in once, then the burrowed loop (only the crystals above the ground, twitching now and then). */
    private static final RawAnimation DIG = RawAnimation.begin().thenPlay(Anims.name(MODEL, "dig_in")).thenLoop(Anims.name(MODEL, "burrowed"));
    private static final RawAnimation BURROWED_LOOP = Anims.loop(MODEL, "burrowed");
    private static final RawAnimation DIG_OUT = Anims.hold(MODEL, "dig_out");
    private static final RawAnimation DEATH = Anims.hold(MODEL, "death");
    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_sniff", "idle_scratch", "idle_shake", "idle_eat", "idle_itch", "idle_nod", "idle_sneeze");
    /** The clips' own speeds at controller speed 1 (scripts/models/shardmole_anims.py prints them). */
    private static final double WALK_BPS = 0.53, RUN_BPS = 1.33;
    /** Ticks dig_out lasts (1.2 s). */
    private static final int DIG_OUT_TICKS = 24;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    /** Client side: the burrow state the animations last saw, whether it was already dug in when it came into view, until when it climbs out, whether it runs. */
    private boolean wasBurrowed, skipDig, running;
    private int emergeUntil;

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 5, state -> {
            String tour = Anims.tourPose(this);
            if (tour != null) return state.setAndContinue(Anims.loopOrHold(MODEL, tour));
            // Its feet plant: play the gait at the pace the body covers.
            double ground = Math.hypot(getX() - xo, getZ() - zo) * 20 / getAgeScale();
            RawAnimation a = basePose(ground);
            state.setControllerSpeed(a == WALK ? Anims.gaitFor(ground, WALK_BPS, 0.4F, 2.0F)
                    : a == RUN ? Anims.gaitFor(ground, RUN_BPS, 0.6F, 1.8F) : 1F);
            return state.setAndContinue(a != null ? a : IDLES.pick(this));
        }));
        controllers.add(Anims.moods(this, MODEL, false, m -> m.burrowed() || m.stancing()));
        // the shake is an idle's loop: asked for, it plays once
        controllers.add(Anims.actions(this, MODEL, "hurt", "idle_eat", "idle_shake")
                .triggerableAnim("idle_shake", RawAnimation.begin().then(Anims.name(MODEL, "idle_shake"), software.bernie.geckolib.animation.Animation.LoopType.PLAY_ONCE)));
    }

    /** The base clip now, or null for one of its idles (client side; speed in blocks/s). */
    private RawAnimation basePose(double speed) {
        if (burrowed()) {
            if (!wasBurrowed) {
                wasBurrowed = true;
                skipDig = tickCount < 5; // already dug in when it came into view
            }
            return skipDig || isDeadOrDying() ? BURROWED_LOOP : DIG; // killed dug in, it stays in the ground
        }
        if (isDeadOrDying()) return DEATH;
        if (wasBurrowed) {
            wasBurrowed = false;
            emergeUntil = tickCount + DIG_OUT_TICKS;
        }
        if (tickCount < emergeUntil) return DIG_OUT;
        if (stancing()) return POINT;
        if (speed <= 0.05) {
            running = false;
            return null;
        }
        running = speed > (running ? 0.9 : 1.1);
        return running ? RUN : WALK;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        if (getHealth() < before && getHealth() > 0.0F) triggerAnim(Anims.ACTION, "hurt");
    }

    /** Its death animation (1.3 s, after a 5-tick blend) plays out before it goes. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= 31 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(ModSounds.SHARDMOLE_STEP.get(), 0.5F, 1.0F);
    }
}
