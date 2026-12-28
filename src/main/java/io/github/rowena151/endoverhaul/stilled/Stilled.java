package io.github.rowena151.endoverhaul.stilled;

import io.github.rowena151.endoverhaul.fray.Frays;
import io.github.rowena151.endoverhaul.config.FrayConfig;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.FolkCompany;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.GaitController;
import io.github.rowena151.endoverhaul.anim.SafeGeoEntity;
import io.github.rowena151.endoverhaul.city.CityFolk;
import io.github.rowena151.endoverhaul.city.EndCities;
import io.github.rowena151.endoverhaul.combat.Swing;
import io.github.rowena151.endoverhaul.combat.SwingGoal;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.MobCombatConfig;
import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import io.github.rowena151.endoverhaul.config.StilledConfig;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Stilled (docs/12): an Enderman held in one place so long that it came to rest. It has forgotten how to blink; the
 * dragons keep it chained in their cities, bowed under a hod of purpur, setting block after block into the walls.
 * <p>
 * It pays no one any mind. Break a city block near it and it remembers, and in a while comes to put it back. Strike it
 * and it, and every other within {@code stilled.rouseRange}, puts its load down and turns on you: a shove, and a slam of
 * both chained fists, hauled up overhead first, that cracks the floor where it falls. Angry it is quicker on its feet, and it comes
 * after you for {@code stilled.angerTicks} after your last blow, but never further than {@code stilled.chaseRange} from its place.
 * <p>
 * The day its domain's dragon dies its irons fall off. It stands up straight, looks at its hands, then at the sky. A
 * free one owes nobody anything, but it can be led; wherever you let it off its lead it stays, and makes any crumbled
 * purpur round there whole. What a monster blows up near it, it gathers and builds up again, block for block.
 */
public class Stilled extends PathfinderMob implements SafeGeoEntity, FolkCompany.Folk {
    public static final String MODEL = "stilled";
    /** City blocks it puts back. */
    public static final TagKey<Block> MENDS = TagKey.create(Registries.BLOCK, EndOverhaul.id("stilled_mends"));

    private static final EntityDataAccessor<Boolean> FREE = SynchedEntityData.defineId(Stilled.class, EntityDataSerializers.BOOLEAN);
    /** Which irons it still wears, a bit each by {@link CastOff.Part}. */
    private static final EntityDataAccessor<Byte> WORN = SynchedEntityData.defineId(Stilled.class, EntityDataSerializers.BYTE);
    private static final byte ALL_WORN = 0b1111;
    private static final ResourceLocation ANGRY = EndOverhaul.id("stilled_angry");
    /** When each falls once it is freed, in ticks from then: before it lifts its hands to look at them. */
    private static final int[] FALLS = {2, 9, 16, 23};
    private static final EntityDataAccessor<Boolean> CARRYING = SynchedEntityData.defineId(Stilled.class, EntityDataSerializers.BOOLEAN);
    /** What it carries, when that is not the city's purpur. */
    private static final EntityDataAccessor<Optional<BlockState>> LOAD = SynchedEntityData.defineId(Stilled.class, EntityDataSerializers.OPTIONAL_BLOCK_STATE);
    /** Blocks a free one leaves to a blast as they are. */
    public static final TagKey<Block> LEAVES = TagKey.create(Registries.BLOCK, EndOverhaul.id("stilled_leaves"));

    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_shift", "idle_hands", "idle_up", "idle_wrists", "idle_lean", "idle_doze"),
            FREE_IDLES = Anims.idles(MODEL, "free_idle", "free_hands", "free_stretch", "free_far", "free_ache", "free_draught"), LOAD_IDLES = Anims.idles(MODEL, "idle_load", "idle_heft");
    private static final RawAnimation WALK = Anims.loop(MODEL, "walk"), WALK_LOAD = Anims.loop(MODEL, "walk_load"), FREE_WALK = Anims.loop(MODEL, "free_walk"),
            RUN = Anims.loop(MODEL, "run"), DEATH = Anims.hold(MODEL, "death");
    /** Blocks a second its clips' feet are planted at (stilled_anims.py prints them). */
    private static final double WALK_SPEED = 0.882, RUN_SPEED = 2.349;
    /** Its working pace, times its movement speed: with the default 0.24, the walk clip's own speed. */
    private static final double WORK_PACE = 0.6;
    /** Ticks into {@code lift} at which its hands have the block, how long the clip is, and the same for {@code lay}. */
    private static final int LIFT_AT = 10, LIFT_TICKS = 28, LAY_AT = 14, LAY_TICKS = 36;
    private static final int FREED_TICKS = 120, DEATH_TICKS = 52, CRACKS = 3, CRACK_TICKS = 60;
    private static final long UNKNOWN = CityFolk.NOBODY;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /** A broken block it means to put back, and how often it has failed to get there. A held one's are city blocks somebody broke, a free one's what a monster blew up. */
    private record Mend(BlockPos at, BlockState state, int tries) {}

    private final Deque<Mend> mends = new ArrayDeque<>();
    private long mendAfter;
    /** Blocks it has set for good today, and which day that is. */
    private int mendedToday;
    private long mendDay;
    /** The place it keeps to; null until it has one. */
    @Nullable
    private BlockPos home;
    private int keeps;
    /** The dimension its place is in. */
    private ResourceKey<Level> homeDimension = Level.END;
    /** The registry key of the domain whose dragon holds it; worked out once, in the End, from its home. */
    private long domainKey = UNKNOWN;
    /** Freed, and let off its lead somewhere: it mends what is round there. */
    private boolean settled;
    private boolean wasLed;
    private int freedLeft;
    /** The floor its last slam cracked, and for how much longer. */
    private final BlockPos[] cracked = new BlockPos[CRACKS];
    private int cracksLeft;
    private long restUntil;
    /** Ticks for which it is still angry with its target. */
    private int angerLeft;
    private final FolkCompany company = new FolkCompany(this);
    /** Whether it is about its work. */
    private boolean working;

    public Stilled(EntityType<? extends Stilled> type, Level level) {
        super(type, level);
        xpReward = StilledConfig.xp();
        setPersistenceRequired();
        if (!level.isClientSide) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(StilledConfig.health());
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(StilledConfig.movementSpeed());
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(StilledConfig.attackDamage());
            getAttribute(Attributes.ATTACK_KNOCKBACK).setBaseValue(StilledConfig.attackKnockback());
            getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(Math.max(24, StilledConfig.chaseRange() + 8)); // it has to find its way that far
            setHealth(getMaxHealth());
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.8).add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(FREE, false);
        b.define(WORN, ALL_WORN);
        b.define(CARRYING, false);
        b.define(LOAD, Optional.empty());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FreedGoal());
        goalSelector.addGoal(2, new SwingGoal(this, 1.0,
                Swing.of(MobCombatConfig.STILLED_SHOVE, "shove_windup", "shove", "shove_miss", 3, ModSounds.STILLED_WINDUP, ModSounds.STILLED_SHOVE),
                Swing.of(MobCombatConfig.STILLED_SLAM, "slam_windup", "slam", "slam_miss", 4, ModSounds.STILLED_HAUL, ModSounds.STILLED_SLAM).marked()) {
            /** Nothing is drawn on the ground: the fists going up say it, and the grit that sifts off them. */
            @Override
            protected void mark(Swing s, int left) {
                if (s.line()) grit(left);
            }

            @Override
            protected void cameDown(Swing s) {
                if (s.line()) crack();
            }
        });
        goalSelector.addGoal(3, new Goal() {
            {
                setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
            }

            @Override
            public boolean canUse() {
                return company.holding();
            }
        });
        goalSelector.addGoal(4, new WorkGoal());
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, WORK_PACE));
        goalSelector.addGoal(7, new RandomStrollGoal(this, WORK_PACE, 160));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    // ---------------------------------------------------------------- state
    public boolean isFree() {
        return entityData.get(FREE);
    }

    @Override
    public FolkCompany company() {
        return company;
    }

    @Override
    public boolean isUnbound() {
        return isFree();
    }

    @Override
    public boolean calm() {
        return getTarget() == null && !working && !isCarrying() && freedLeft <= 0;
    }

    @Override
    public SoundEvent cringeSound() {
        return ModSounds.STILLED_CHAIN.get();
    }

    public boolean isCarrying() {
        return entityData.get(CARRYING);
    }

    public void setCarrying(boolean carrying) {
        entityData.set(CARRYING, carrying);
        if (!carrying) entityData.set(LOAD, Optional.empty());
    }

    /** The block in its hands, if it is one a blast took; null for purpur, or for nothing. */
    @Nullable
    public BlockState load() {
        return entityData.get(LOAD).orElse(null);
    }

    @Nullable
    public BlockPos home() {
        return home;
    }

    /** Whether it keeps the place you led it to. */
    public boolean isSettled() {
        return settled;
    }

    /** Gives it its place: it works round it and goes back to it. */
    public void setHome(BlockPos at) {
        if (isFree() && !mends.isEmpty() && homeDimension != level().dimension()) { // what it gathered belongs in another world
            mends.forEach(this::letFall);
            mends.clear();
        }
        home = at.immutable();
        homeDimension = level().dimension();
        restrictTo(home, reach());
    }

    /** Has it keep within {@code blocks} of its place, not the {@code homeRadius} of the rest (0); a lead ends that. */
    public void keepWithin(int blocks) {
        keeps = blocks;
        if (home != null) restrictTo(home, reach());
    }

    private int reach() {
        return keeps > 0 ? keeps : StilledConfig.homeRadius();
    }

    /** Whether something (a boat, a gate) has carried it off from its place, further than it goes by itself. */
    private boolean carriedOff() {
        if (home == null) return false;
        double r = 2 * StilledConfig.chaseRange();
        return level().dimension() != homeDimension || home.distSqr(blockPosition()) > r * r;
    }

    /** The domain whose dragon holds it (by registry key): its city's, which it can't tell from its own room at a domain's edge. */
    public void setDomainKey(long key) {
        domainKey = key;
    }

    /** One a Trial Core brings in has broken its irons to fight: no dragon's death stops it halfway. */
    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty,
            net.minecraft.world.entity.MobSpawnType reason, @Nullable net.minecraft.world.entity.SpawnGroupData group) {
        if (reason == net.minecraft.world.entity.MobSpawnType.TRIAL_SPAWNER) setFree();
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    /** Without its irons from the start (a Decaying City's). {@link #release} is the moment itself. */
    public void setFree() {
        entityData.set(FREE, true);
        entityData.set(WORN, (byte) 0);
        setCarrying(false);
        mends.clear();
    }

    /** In a fight it leaves its rooms, but not far. */
    @Override
    public boolean isWithinRestriction(BlockPos pos) {
        if (getTarget() == null || home == null || carriedOff()) return super.isWithinRestriction(pos);
        double r = StilledConfig.chaseRange();
        return home.distSqr(pos) < r * r;
    }

    // ---------------------------------------------------------------- ticking
    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive()) return;
        if (freedLeft > 0) freedLeft--;
        company.tick(sl);
        blinking(sl);
        if (isFree() && entityData.get(WORN) != 0) shed(sl);
        if (cracksLeft > 0 && --cracksLeft == 0) healCracks(sl);
        led();
        LivingEntity t = getTarget();
        if (t != null && (!t.isAlive() || t.isRemoved() || t.level() != sl || !canAttack(t) || !isWithinRestrictionInAnger(t.blockPosition()) || calmsDown())) setTarget(null);
        if (!isFree() && (tickCount + getId()) % StilledConfig.checkTicks() == 0 && !held(sl)) release(sl);
    }

    /** It draws itself in to blink; the ticks at which what should carry it off gathers, and the one at which nothing comes of it (city_moods.py). */
    private static final String TRY_BLINK = "try_blink";
    private static final int GATHERS = 22, FAILS = 46;
    /** Ticks for which one that was at work still has it in mind. */
    private static final int IN_MIND = 400;
    private int tryingFor = -1, tryAgain = 200, minded;

    /**
     * Once it was an Enderman. When another blinks where it can see it ({@code who}: whoever did; null: it thinks of it by
     * itself), it draws in, the sparks come, and it stays where it is. Returns whether it tries.
     */
    public boolean tryToBlink(@Nullable LivingEntity who) {
        if (isFree() || isCarrying() || tickCount < tryAgain || !company.act(TRY_BLINK, who)) return false;
        tryAgain = tickCount + StilledConfig.blinkTryRest();
        tryingFor = 0;
        return true;
    }

    /** In irons, and not just after it tried. */
    boolean mayTryToBlink() {
        return !isFree() && tickCount >= tryAgain;
    }

    /** Somebody blinked before its eyes: it tries, or does so as soon as its hands are free. */
    void sawBlink(@Nullable LivingEntity who) {
        if (tickCount >= tryAgain && !tryToBlink(who)) minded = tickCount + IN_MIND;
    }

    private void blinking(ServerLevel sl) {
        if (tryingFor < 0) {
            if (tickCount < minded && (tickCount + getId()) % 5 == 0 && tryToBlink(null)) minded = 0;
            int alone = StilledConfig.blinkTryInterval();
            if (alone > 0 && !isFree() && random.nextInt(alone) == 0 && sl.hasNearbyAlivePlayer(getX(), getY(), getZ(), 24)) tryToBlink(null);
            return;
        }
        if (!company.holding() || !TRY_BLINK.equals(company.shown())) {
            tryingFor = -1;
            return;
        }
        tryingFor++;
        double mid = getY() + getBbHeight() * 0.6;
        if (tryingFor >= GATHERS && tryingFor < FAILS) { // more and more of them, in toward it
            for (int i = 0; i < 1 + (tryingFor - GATHERS) / 8; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = 0.9 + random.nextDouble() * 0.6, up = random.nextDouble() * 1.6 - 0.8;
                sl.sendParticles(ModWeather.VOID_SPARK.get(), getX() + Math.cos(a) * r, mid + up, getZ() + Math.sin(a) * r, 0, -Math.cos(a) * r, -up * 0.6, -Math.sin(a) * r, 0.09);
            }
        } else if (tryingFor == FAILS) { // and they fall off it
            for (int i = 0; i < 14; i++) sl.sendParticles(ModWeather.VOID_SPARK.get(), getRandomX(0.6), mid + random.nextDouble() * 0.8, getRandomZ(0.6), 0, 0, -1, 0, 0.12);
            playSound(ModSounds.STILLED_CHAIN.get(), 1.0F, 0.8F);
            tryingFor = -1;
        }
    }

    /** On a lead it goes where it is taken; let off, that is its place. */
    private void led() {
        if (isLeashed()) {
            wasLed = true;
            clearRestriction();
        } else if (wasLed) {
            wasLed = false;
            settled = true;
            keeps = 0;
            setHome(blockPosition());
        } else if (home == null) setHome(blockPosition());
        else if (isFree() && carriedOff()) setHome(blockPosition()); // nothing ties a free one to where it was
        else if (!hasRestriction()) restrictTo(home, reach());
    }

    /**
     * Whether a dragon still holds it: the one of the domain it stands in, by the rule its city decays by
     * ({@link EndCities#domainKey}). Out in the Wastes none does. Outside the End nothing changes for it.
     */
    private boolean held(ServerLevel sl) {
        if (domainKey == UNKNOWN) {
            if (sl.dimension() != Level.END || home == null) return true;
            domainKey = EndCities.domainKey(sl.getSeed(), home.getX() + 0.5, home.getZ() + 0.5);
        }
        return CityFolk.dragonHolds(sl, domainKey);
    }

    /** Its dragon is dead: the irons fall off it. */
    public void release(ServerLevel sl) {
        setTarget(null);
        if (isCarrying()) dropLoad();
        byte wore = entityData.get(WORN);
        setFree();
        entityData.set(WORN, wore);
        freedLeft = FREED_TICKS;
        playAction("freed");
        playSound(ModSounds.STILLED_FREED.get(), 1.4F, 1.0F);
    }

    /** Whether it still wears {@code p}. */
    public boolean wears(CastOff.Part p) {
        return (entityData.get(WORN) >> p.ordinal() & 1) != 0;
    }

    /** Its irons fall one by one after it is freed. */
    private void shed(ServerLevel sl) {
        for (int i = 0; i < FALLS.length; i++) {
            CastOff.Part p = CastOff.Part.values()[i];
            if (!wears(p) || FREED_TICKS - freedLeft < FALLS[i]) continue;
            entityData.set(WORN, (byte) (entityData.get(WORN) & ~(1 << i)));
            CastOff.drop(this, p);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHAIN.defaultBlockState()), getX(), getY() + p.height, getZ(), 6, 0.25, 0.1, 0.25, 0.05);
        }
    }

    // ---------------------------------------------------------------- what it remembers
    /** Is {@code at} in the part of the city it keeps? */
    boolean keeps(BlockPos at) {
        return home != null && home.closerThan(at, StilledConfig.mendRadius());
    }

    boolean mayRemember() {
        return isAlive() && !isFree() && mends.size() < StilledConfig.mendMost();
    }

    void remember(BlockPos at, BlockState state) {
        mends.removeIf(m -> m.at().equals(at));
        mends.add(new Mend(at.immutable(), ModCities.wholeShape(state), 0));
        mendAfter = level().getGameTime() + StilledConfig.mendDelayTicks();
    }

    /** Whether it would build {@code at} up again if a monster blew it up: it is free, somebody led it here, and the spot is near enough to its place. {@code already}: how many of the same blast it has. */
    boolean rebuilds(BlockPos at, int already) {
        return isAlive() && isFree() && settled && !isLeashed() && mends.size() + already < MobUsesConfig.blastMost() && !getTags().contains(TrialCoreBlockEntity.MOB_TAG)
                && home != null && level().dimension() == homeDimension && home.closerThan(at, MobUsesConfig.blastMends());
    }

    /** It has {@code state}, blown out of {@code at}, and will put it back: the lowest first, so that there is something to stand on. */
    void gather(BlockPos at, BlockState state) {
        mends.removeIf(m -> m.at().equals(at));
        mends.add(new Mend(at.immutable(), state, 0));
        List<Mend> all = new ArrayList<>(mends);
        all.sort(Comparator.comparingInt(m -> m.at().getY()));
        mends.clear();
        mends.addAll(all);
        mendAfter = level().getGameTime() + MobUsesConfig.blastDelay();
        restUntil = Math.min(restUntil, mendAfter);
    }

    /** Not now: later, after the rest, or never once it has tried often enough. */
    private void again(Mend m) {
        if (m.tries() < MobUsesConfig.blastTries()) mends.add(new Mend(m.at(), m.state(), m.tries() + 1));
        else letFall(m);
    }

    /** It will not put {@code m} back after all: what a player would have got from it falls at its feet. */
    private void letFall(Mend m) {
        if (level() instanceof ServerLevel sl) for (ItemStack s : Block.getDrops(m.state(), sl, m.at(), null)) spawnAtLocation(s);
    }

    /** What it had gathered and not yet put back falls where it dies. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!dead || level().isClientSide || !isFree()) return;
        mends.forEach(this::letFall);
        mends.clear();
    }

    /** Broken blocks it means to put back. */
    public int remembered() {
        return mends.size();
    }

    /** The key {@link #setDomainKey} gave it, or the one it worked out. */
    public long domainKey() {
        return domainKey;
    }

    /** For tests: it has rested and waited enough. */
    public void hurryUp() {
        restUntil = 0;
        mendAfter = 0;
    }

    // ---------------------------------------------------------------- fighting back
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && level() instanceof ServerLevel sl) {
            if (!WindUp.of(this)) playAction(isCarrying() ? "load_hurt" : isFree() ? "free_hurt" : "hurt");
            if (source.getEntity() instanceof LivingEntity a && !(a instanceof Stilled) && canAttack(a)) {
                if (getTarget() == null || a instanceof Player && getTarget() instanceof Mob) setTarget(a); // you before any creature
                if (getTarget() == a) angerLeft = StilledConfig.angerTicks();
                if (!getTags().contains(TrialCoreBlockEntity.MOB_TAG)) rouse(sl, a); // one fought in a trial brings no others down from the city
            }
        }
        return hit;
    }

    /** The others hear it: their heads come up, and they come. */
    private void rouse(ServerLevel sl, LivingEntity attacker) {
        int r = StilledConfig.rouseRange();
        if (r <= 0) return;
        for (Stilled s : sl.getEntitiesOfClass(Stilled.class, getBoundingBox().inflate(r), s -> s != this && s.isAlive() && s.getTarget() == null && s.freedLeft <= 0)) {
            if (attacker instanceof Mob m && FrayConfig.enabled()) Frays.setOn(s, m, null); // so that it tires of one it can't reach
            else s.setTarget(attacker);
            if (s.getTarget() != attacker) continue;
            s.playAction("called");
            s.playSound(ModSounds.STILLED_CALLED.get(), 1.0F, s.getVoicePitch());
        }
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && (freedLeft > 0 || !isWithinRestrictionInAnger(target.blockPosition()))) return;
        LivingEntity before = getTarget();
        super.setTarget(target);
        if (level().isClientSide) return;
        if (getTarget() != null && getTarget() != before) angerLeft = StilledConfig.angerTicks();
        hurry(getTarget() != null);
        if (target != null && isCarrying()) dropLoad();
    }

    /** Whether it has had enough. One fought in a trial never has. */
    private boolean calmsDown() {
        return !getTags().contains(TrialCoreBlockEntity.MOB_TAG) && --angerLeft <= 0;
    }

    /** Anger puts some life in its legs. */
    private void hurry(boolean angry) {
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null || speed.hasModifier(ANGRY) == angry) return;
        if (angry) speed.addTransientModifier(new AttributeModifier(ANGRY, StilledConfig.angrySpeed() - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        else speed.removeModifier(ANGRY);
    }

    private boolean isWithinRestrictionInAnger(BlockPos at) {
        double r = StilledConfig.chaseRange();
        return home == null || carriedOff() || home.distSqr(at) < r * r;
    }

    private void dropLoad() {
        boolean own = load() != null; // still among what it remembers: it will lift it again
        setCarrying(false);
        if (!own) CastOff.drop(this, CastOff.Part.LOAD);
    }

    private void dust(Vec3 at, BlockState of) {
        if (level() instanceof ServerLevel sl)
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, of), at.x, at.y, at.z, 14, 0.25, 0.25, 0.25, 0.05);
    }

    /** Purpur dust and flakes of stone off its fists and chains while they are overhead, more as they are about to fall. */
    private void grit(int left) {
        if (!(level() instanceof ServerLevel sl) || tickCount % 2 != 0 || left > MobCombatConfig.STILLED_SLAM.get().windup() - 6) return;
        Vec3 up = position().add(0, getBbHeight() + 0.7, 0);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PURPUR_BLOCK.defaultBlockState()), up.x, up.y, up.z, left < 10 ? 5 : 2, 0.4, 0.15, 0.4, 0);
    }

    /** Where its fists come down the floor breaks up: chips fly, and cracks stay in it for a moment. Nothing is broken. */
    private void crack() {
        if (!(level() instanceof ServerLevel sl)) return;
        Vec3 dir = Vec3.directionFromRotation(0, yBodyRot);
        for (int i = 0; i < CRACKS; i++) {
            BlockPos at = BlockPos.containing(position().add(dir.scale(0.9 + 0.9 * i)).add(0, -0.3, 0));
            BlockState floor = sl.getBlockState(at);
            if (floor.isAir() || floor.getRenderShape() != net.minecraft.world.level.block.RenderShape.MODEL) continue;
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.getX() + 0.5, at.getY() + 1.1, at.getZ() + 0.5, 22 - 7 * i, 0.35, 0.1, 0.35, 0.18);
            sl.destroyBlockProgress(crackId(i), at, 6 - 2 * i);
            cracked[i] = at;
        }
        cracksLeft = CRACK_TICKS;
    }

    /** Break-progress ids are entity ids; below zero none is anyone's. */
    private int crackId(int i) {
        return -(getId() * CRACKS + i) - 2;
    }

    private void healCracks(ServerLevel sl) {
        for (int i = 0; i < CRACKS; i++) {
            if (cracked[i] != null) sl.destroyBlockProgress(crackId(i), cracked[i], -1);
            cracked[i] = null;
        }
        cracksLeft = 0;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (cracksLeft > 0 && level() instanceof ServerLevel sl) healCracks(sl);
        super.remove(reason);
    }

    @Override
    public boolean canBeLeashed() {
        return isFree() && isAlive() && getTarget() == null && freedLeft <= 0;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    // ---------------------------------------------------------------- goals
    /** Freed: for a while it only stands there. */
    private final class FreedGoal extends Goal {
        FreedGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return freedLeft > 0;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }

    /** Its work: lift a block, carry it to the wall, set it, rest. */
    private final class WorkGoal extends Goal {
        private enum Step { LIFT, CARRY, LAY }

        private Step step = Step.LIFT;
        private int time;
        /** Where the block goes, and what it puts there; no state: it only presses a block to a wall that wants nothing. */
        private BlockPos place;
        @Nullable
        private BlockState state;
        /** The broken block it is on its way to put back. */
        @Nullable
        private Mend mend;
        /** It has jumped, to set the block under its own feet. */
        private boolean hop;
        /** Crumbled blocks a free one could not get to, and when it will try them again. */
        private final Map<BlockPos, Long> failed = new HashMap<>();

        WorkGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (home == null || carriedOff() || getTarget() != null || isLeashed() || !onGround() || level().getGameTime() < restUntil || !nearby()) return false;
            if (choose()) return true;
            restUntil = level().getGameTime() + 40; // nothing to do here: look again in a while
            return false;
        }

        private boolean choose() {
            long now = level().getGameTime();
            failed.values().removeIf(until -> until <= now);
            mend = null;
            state = null;
            if (isFree()) {
                if (blasted()) return true;
                if (!settled || StilledConfig.freeMendRadius() <= 0 || !mayBuild()) return false;
                int r = StilledConfig.freeMendRadius();
                var found = BlockPos.findClosestMatch(home, r, Math.min(r, StilledConfig.homeHeight()), p -> ModCities.isCrumbled(level().getBlockState(p)) && !failed.containsKey(p));
                if (found.isEmpty()) return false;
                place = found.get().immutable();
                state = ModCities.wholeShape(level().getBlockState(place));
                return true;
            }
            while (!mends.isEmpty() && level().getGameTime() >= mendAfter && mayBuild()) {
                Mend m = mends.peek();
                if (level().getBlockState(m.at()).canBeReplaced()) {
                    mend = m;
                    place = m.at();
                    state = m.state();
                    return true;
                }
                mends.poll(); // something else stands there now
            }
            BlockPos wall = wall();
            if (wall == null) return false;
            place = wall;
            return true;
        }

        /** The next block a monster blew up here. One whose place was filled, or that it has been led away from, it lets fall. */
        private boolean blasted() {
            if (level().getGameTime() < mendAfter || !EventHooks.canEntityGrief(level(), Stilled.this)) return false;
            for (int i = mends.size(); i > 0; i--) {
                Mend m = mends.poll();
                if (!home.closerThan(m.at(), MobUsesConfig.blastMends() + 1) || !level().getBlockState(m.at()).canBeReplaced()) {
                    letFall(m);
                    continue;
                }
                if (!m.state().canSurvive(level(), m.at())) {
                    again(m); // it needs something under it first
                    continue;
                }
                if (covers(m)) { // the gap under it would be shut in, out of its reach for good
                    mends.add(m);
                    continue;
                }
                mends.addFirst(m);
                mend = m;
                place = m.at();
                state = m.state();
                return true;
            }
            return false;
        }

        /** Whether a lower block beside or under {@code m} is still to be put back. */
        private boolean covers(Mend m) {
            for (Mend o : mends) if (o.at().getY() < m.at().getY() && Math.abs(o.at().getX() - m.at().getX()) <= 1 && Math.abs(o.at().getZ() - m.at().getZ()) <= 1) return true;
            return false;
        }

        /** A block of a wall it can walk up to, at the height of its hands. */
        @Nullable
        private BlockPos wall() {
            int r = StilledConfig.homeRadius(), h = StilledConfig.homeHeight();
            for (int i = 0; i < 24; i++) {
                BlockPos from = home.offset(random.nextInt(2 * r + 1) - r, 1 + random.nextInt(2 * h + 1) - h, random.nextInt(2 * r + 1) - r);
                if (i < 12) from = from.atY(blockPosition().getY() + 1); // its own floor first
                if (!level().isEmptyBlock(from) || !level().isEmptyBlock(from.below())) continue;
                if (!level().getBlockState(from.below(2)).isFaceSturdy(level(), from.below(2), Direction.UP)) continue;
                for (int j = 0; j < 12; j++, from = from.relative(Direction.SOUTH)) {
                    if (!level().isEmptyBlock(from)) break;
                    for (Direction d : Direction.Plane.HORIZONTAL) if (level().getBlockState(from.relative(d)).is(MENDS)) return from.relative(d);
                }
            }
            return null;
        }

        /** Whether the land its work reaches is loaded: it never loads any itself. */
        private boolean nearby() {
            int r = Math.max(Math.max(StilledConfig.mendRadius(), MobUsesConfig.blastMends()), StilledConfig.homeRadius() + 12);
            return level().hasChunksAt(home.getX() - r, home.getZ() - r, home.getX() + r, home.getZ() + r);
        }

        private boolean mayBuild() {
            long day = level().getGameTime() / 24000L;
            if (day != mendDay) {
                mendDay = day;
                mendedToday = 0;
            }
            return mendedToday < StilledConfig.mendPerDay() && EventHooks.canEntityGrief(level(), Stilled.this);
        }

        @Override
        public boolean canContinueToUse() {
            return place != null && getTarget() == null && !isLeashed() && freedLeft <= 0;
        }

        @Override
        public void start() {
            working = true;
            getNavigation().stop();
            if (isFree() && mend != null) setCarrying(false); // no purpur into the hole
            to(isCarrying() ? Step.CARRY : Step.LIFT);
        }

        @Override
        public void stop() {
            working = false;
            place = null;
            mend = null;
            if (load() != null) setCarrying(false); // called off with a blast's block in its hands: it lifts it afresh, if it still has it
            getNavigation().stop();
            restUntil = level().getGameTime() + (isFree() && !mends.isEmpty() ? MobUsesConfig.blastRest() : Mth.nextInt(random, StilledConfig.restMin(), StilledConfig.restMax()));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void to(Step s) {
            step = s;
            hop = false;
            time = 0;
            if (s == Step.LIFT) {
                playAction("lift");
                playSound(ModSounds.STILLED_LIFT.get(), 0.8F, 1.0F);
            } else if (s == Step.LAY) {
                getNavigation().stop();
                playAction("lay");
            }
        }

        @Override
        public void tick() {
            if (place == null) return; // done: goals are only asked whether to go on every other tick
            time++;
            switch (step) {
                case LIFT -> {
                    if (time == LIFT_AT) {
                        setCarrying(true);
                        if (isFree() && mend != null) entityData.set(LOAD, Optional.of(mend.state()));
                    }
                    if (time >= LIFT_TICKS) to(Step.CARRY);
                }
                case CARRY -> carry();
                case LAY -> {
                    face();
                    if (time == LAY_AT) lay();
                    if (time >= LAY_TICKS) place = null;
                }
            }
        }

        private void carry() {
            Vec3 at = Vec3.atCenterOf(place);
            if (isFree() && mend != null && (hop || standsIn())) {
                outOfTheWay();
                return;
            }
            boolean inReach = getEyePosition().distanceTo(at) <= StilledConfig.reach() && !getBoundingBox().inflate(0.05).intersects(new net.minecraft.world.phys.AABB(place));
            // A wall it only tends it goes right up to; a real gap it fills from wherever it reaches.
            boolean close = Math.abs(at.x - getX()) <= 1.15 && Math.abs(at.z - getZ()) <= 1.15;
            if (inReach && (close || getNavigation().isDone())) {
                to(Step.LAY);
                return;
            }
            if (time > 400 || (getNavigation().isDone() && time > 60)) {
                giveUp();
                return;
            }
            if (time % 20 == 1) getNavigation().moveTo(getNavigation().createPath(place, 1), WORK_PACE);
        }

        private boolean standsIn() {
            return getBoundingBox().inflate(0.05).intersects(new net.minecraft.world.phys.AABB(place));
        }

        /** It stands in the very hole: it steps out of it, or where there is no way out jumps and sets the block under its own feet. */
        private void outOfTheWay() {
            if (time > 200) giveUp();
            else if (time < 60) {
                if (time % 20 != 1) return;
                Vec3 off = DefaultRandomPos.getPosAway(Stilled.this, 5, 3, Vec3.atCenterOf(place));
                if (off != null) getNavigation().moveTo(off.x, off.y, off.z, WORK_PACE);
            } else if (hop && getY() >= place.getY() + 1) {
                lay();
                place = null;
            } else if (onGround() && time % 10 == 0) {
                getNavigation().stop();
                jumpFromGround();
                hop = true;
            }
        }

        /** It can't get there: a gap goes to the back of what it remembers, and is forgotten after three tries; a free one turns to the next crumbled block. */
        private void giveUp() {
            boolean blown = isFree() && mend != null;
            if (mend != null && mends.remove(mend)) {
                if (blown) again(mend);
                else if (mend.tries() < 2) mends.add(new Mend(mend.at(), mend.state(), mend.tries() + 1));
            }
            if (blown) setCarrying(false); // the next may be another block
            else if (isFree()) failed.put(place, level().getGameTime() + StilledConfig.freeRetryTicks());
            place = null;
        }

        private void face() {
            Vec3 at = Vec3.atCenterOf(place);
            getLookControl().setLookAt(at.x, at.y, at.z, 30F, 30F);
            float yaw = (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90F;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 20F));
            yBodyRot = getYRot();
        }

        private void lay() {
            setCarrying(false);
            boolean blown = isFree() && mend != null;
            playSound(ModSounds.STILLED_LAY.get(), 1.0F, 0.95F + random.nextFloat() * 0.1F);
            if (blown) playSound(state.getSoundType(level(), place, Stilled.this).getPlaceSound(), 0.8F, 0.8F);
            dust(Vec3.atCenterOf(place).add(position().subtract(Vec3.atBottomCenterOf(place)).multiply(1, 0, 1).normalize().scale(0.55)), blown ? state : Blocks.PURPUR_BLOCK.defaultBlockState());
            if (state == null) return;
            if (blown) {
                putBack();
                return;
            }
            mends.remove(mend);
            BlockState there = level().getBlockState(place);
            boolean still = isFree() ? ModCities.isCrumbled(there) : there.canBeReplaced();
            // Never into someone standing there: it only looks as if it were done, and the block stays out.
            if (!still || !mayBuild() || !level().isUnobstructed(state, place, CollisionContext.empty())) return;
            if (EventHooks.onBlockPlace(Stilled.this, BlockSnapshot.create(level().dimension(), level(), place), Direction.UP)) return;
            mendedToday++;
            level().setBlockAndUpdate(place, Block.updateFromNeighbourShapes(state, level(), place));
        }

        /** What a blast took goes back into its place. No day's measure on these: nothing new is made. With somebody in the way it comes again later. */
        private void putBack() {
            if (!mends.remove(mend)) return;
            if (!level().getBlockState(place).canBeReplaced()) letFall(mend);
            else if (!state.canSurvive(level(), place) || !level().isUnobstructed(state, place, CollisionContext.empty()) || !EventHooks.canEntityGrief(level(), Stilled.this)
                    || EventHooks.onBlockPlace(Stilled.this, BlockSnapshot.create(level().dimension(), level(), place), Direction.UP)) again(mend);
            else level().setBlockAndUpdate(place, Block.updateFromNeighbourShapes(state, level(), place));
        }
    }

    /** Swims chest deep; the usual 0.4 blocks would stand one this tall on the water. Against a bank it rises to climb out. */
    @Override
    public double getFluidJumpThreshold() {
        return horizontalCollision ? super.getFluidJumpThreshold() : Math.max(super.getFluidJumpThreshold(), 0.5 * getBbHeight());
    }

    // ---------------------------------------------------------------- animation
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new GaitController<>(this, "base", 6, state -> {
            String tour = Anims.tourPose(this);
            if (tour != null) return state.setAndContinue(Anims.loop(MODEL, tour));
            RawAnimation pose = basePose(state.isMoving());
            double nominal = pose == RUN ? RUN_SPEED : pose == WALK || pose == WALK_LOAD || pose == FREE_WALK ? WALK_SPEED : 0;
            state.setControllerSpeed(nominal > 0 ? Anims.gait(this, nominal, 0.5F, 1.8F) : 1F);
            return state.setAndContinue(pose);
        }));
        controllers.add(Anims.folkMoods(this, MODEL, s -> s.isAggressive() || s.isCarrying(), s -> null, TRY_BLINK));
        controllers.add(Anims.fightActions(this, MODEL, "lift", "lay", "free_hands", "called", "freed", "shove_windup", "shove", "shove_miss", "slam_windup", "slam", "slam_miss", "hurt", "free_hurt", "load_hurt"));
    }

    private RawAnimation basePose(boolean moving) {
        if (isDeadOrDying()) return DEATH;
        if (moving) return isAggressive() ? RUN : isCarrying() ? WALK_LOAD : isFree() ? FREE_WALK : WALK;
        return (isCarrying() ? LOAD_IDLES : isFree() ? FREE_IDLES : IDLES).pick(this);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    private void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(Anims.ACTION, anim);
    }

    /** It lies dying for as long as its death animation takes, not vanilla's one second. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    // ---------------------------------------------------------------- sound
    @Override
    protected SoundEvent getAmbientSound() {
        return isFree() ? ModSounds.STILLED_FREE.get() : ModSounds.STILLED_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.STILLED_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.STILLED_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(ModSounds.STILLED_STEP.get(), 0.5F, 1.0F);
        if (!isFree() && random.nextInt(3) == 0) playSound(ModSounds.STILLED_CHAIN.get(), 0.5F, 0.9F + random.nextFloat() * 0.2F);
    }

    // ---------------------------------------------------------------- saving
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.put("Home", NbtUtils.writeBlockPos(home));
        if (keeps > 0) tag.putInt("Keeps", keeps);
        tag.putString("HomeDimension", homeDimension.location().toString());
        if (domainKey != UNKNOWN) tag.putLong("Domain", domainKey);
        tag.putBoolean("Free", isFree());
        tag.putByte("Worn", entityData.get(WORN));
        tag.putBoolean("Carrying", isCarrying());
        tag.putBoolean("Settled", settled);
        tag.putBoolean("Led", wasLed);
        tag.putLong("MendAfter", mendAfter);
        tag.putInt("MendedToday", mendedToday);
        tag.putLong("MendDay", mendDay);
        ListTag list = new ListTag();
        for (Mend m : mends) {
            CompoundTag c = new CompoundTag();
            c.put("At", NbtUtils.writeBlockPos(m.at()));
            c.put("State", NbtUtils.writeBlockState(m.state()));
            c.putInt("Tries", m.tries());
            list.add(c);
        }
        tag.put("Mends", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        keeps = tag.getInt("Keeps");
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
        ResourceLocation dim = ResourceLocation.tryParse(tag.getString("HomeDimension"));
        if (dim != null && !dim.getPath().isEmpty()) homeDimension = ResourceKey.create(Registries.DIMENSION, dim);
        if (tag.contains("Domain")) domainKey = tag.getLong("Domain");
        entityData.set(FREE, tag.getBoolean("Free"));
        entityData.set(WORN, tag.contains("Worn") ? tag.getByte("Worn") : isFree() ? 0 : ALL_WORN);
        setCarrying(tag.getBoolean("Carrying") && !isFree()); // a free one lifts it afresh, and shows what it is
        settled = tag.getBoolean("Settled");
        wasLed = tag.getBoolean("Led");
        mendAfter = tag.getLong("MendAfter");
        mendedToday = tag.getInt("MendedToday");
        mendDay = tag.getLong("MendDay");
        mends.clear();
        for (Tag t : tag.getList("Mends", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            BlockState s = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), c.getCompound("State"));
            NbtUtils.readBlockPos(c, "At").ifPresent(p -> {
                if (!s.isAir()) mends.add(new Mend(p, s, c.getInt("Tries")));
            });
        }
    }
}
