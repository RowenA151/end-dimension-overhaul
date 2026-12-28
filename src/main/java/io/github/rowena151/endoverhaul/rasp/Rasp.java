package io.github.rowena151.endoverhaul.rasp;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import io.github.rowena151.endoverhaul.config.RaspConfig;
import io.github.rowena151.endoverhaul.family.Family;
import io.github.rowena151.endoverhaul.family.Member;
import io.github.rowena151.endoverhaul.registry.ModMoult;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Rasp (docs/22): the Moult's lizard. It lies on any face of rock or skin, runs along it and round its corners, and
 * glides from one place to the next on a fan of ribs. A Veilwing at rest draws it: it scrapes the loose skin off, so the
 * dragon has shed sooner. Fed Dragon Slough by hand it is your friend and climbs on your back, where it mends the wings you
 * wear for as long as its meal lasts.
 *
 * <p>It has no pathfinding: a run goes from cell to cell of the surface it lies on, a glide follows a curve found clear
 * before it leaps. On a back it does not ride as a passenger; server and client each work out where it lies.
 */
public class Rasp extends PathfinderMob implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, Member {
    public static final String MODEL = "rasp";
    /** What it eats, and what it mends on whoever carries it. */
    public static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, EndOverhaul.id("rasp_food")), MENDS = TagKey.create(Registries.ITEM, EndOverhaul.id("rasp_mends"));
    public static final int LYING = 0, RUNNING = 1, GLIDING = 2, GROOMING = 3, CARRIED = 4, SCRAPING = 5;
    private static final String STOWED = "endoverhaul:rasp";

    private static final EntityDataAccessor<Byte> MODE = SynchedEntityData.defineId(Rasp.class, EntityDataSerializers.BYTE);
    /** The way the face it lies on looks. */
    private static final EntityDataAccessor<Direction> FACE = SynchedEntityData.defineId(Rasp.class, EntityDataSerializers.DIRECTION);
    /** The way its head points. */
    private static final EntityDataAccessor<Vector3f> AHEAD = SynchedEntityData.defineId(Rasp.class, EntityDataSerializers.VECTOR3);
    /** The dragon it works on or the player it rides, by entity id; -1 none. */
    private static final EntityDataAccessor<Integer> HOST = SynchedEntityData.defineId(Rasp.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MEAL = SynchedEntityData.defineId(Rasp.class, EntityDataSerializers.INT);

    /** Whom it knows; synced, so that both sides answer a click alike. */
    private static final EntityDataAccessor<java.util.Optional<UUID>> FRIEND = SynchedEntityData.defineId(Rasp.class, EntityDataSerializers.OPTIONAL_UUID);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final RaspCompany company = new RaspCompany(this);
    private double run;
    /** Where it climbed off its friend's back: it keeps round there. */
    @Nullable private GlobalPos home;
    /** When it may take a scute again (game time). */
    private long scuteAt;
    private int modeTicks, stay = 40, scareIn = -1, scared, letGo, seek;
    // a glide: its curve, how far along it is, and the face or dragon at its end
    private Vec3 from = Vec3.ZERO, bend1 = Vec3.ZERO, bend2 = Vec3.ZERO, to = Vec3.ZERO;
    private double gone, length;
    @Nullable private Direction toFace;
    @Nullable private Entity toHost;

    public Rasp(EntityType<? extends Rasp> type, Level level) {
        super(type, level);
        xpReward = RaspConfig.xp();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, RaspConfig.health()).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(MODE, (byte) LYING);
        b.define(FACE, Direction.UP);
        b.define(AHEAD, new Vector3f(0, 0, 1));
        b.define(HOST, -1);
        b.define(MEAL, 0);
        b.define(BABY, false);
        b.define(FRIEND, java.util.Optional.empty());
    }

    // ---- young ones ----

    private static final EntityDataAccessor<Boolean> BABY = SynchedEntityData.defineId(Rasp.class, EntityDataSerializers.BOOLEAN);
    /** What two of them are fed to have a young one; {@link #FOOD} is what makes one a friend. */
    public static final TagKey<Item> BREEDS_ON = TagKey.create(Registries.ITEM, EndOverhaul.id("rasp_breeding_food"));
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
        return mode() != CARRIED;
    }

    /** It keeps to its own holds. */
    @Override
    public boolean follows() {
        return false;
    }

    /** It lies beside {@code one}, and knows whoever raised it. */
    @Override
    public void born(Mob one, Mob other) {
        Rasp r = (Rasp) one;
        if (family.feeder() != null) befriend(family.feeder());
        home = r.home;
        lie(r.belly(), r.face());
        head(r.ahead());
        run(alongAny(face()), 1.2);
    }

    /** Off to lie by its mate, if there is a clear way. */
    private boolean toMate() {
        if (!(family.mate() instanceof Rasp m) || m.mode() != LYING || m.belly().distanceTo(belly()) < 1.6) return false;
        for (int i = 0; i < 6; i++) {
            Vec3 at = m.belly().add(alongAny(m.face()).scale(0.9));
            if (holds(level(), at, m.face()) && glideTo(at, m.face(), null)) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- what it is doing

    public int mode() {
        return entityData.get(MODE);
    }

    private void setMode(int m) {
        entityData.set(MODE, (byte) m);
        if (m != GROOMING && m != CARRIED) entityData.set(HOST, -1);
        modeTicks = 0;
    }

    public Direction face() {
        return entityData.get(FACE);
    }

    Vec3 ahead() {
        return new Vec3(entityData.get(AHEAD));
    }

    /** The way its head points, along the face it lies on. */
    public Vec3 facing() {
        return ahead();
    }

    private void head(Vec3 way) {
        Vec3 w = way.normalize();
        entityData.set(AHEAD, new Vector3f((float) w.x, (float) w.y, (float) w.z));
        if (w.horizontalDistanceSqr() > 0.01) setYRot((float) (Mth.atan2(w.z, w.x) * Mth.RAD_TO_DEG) - 90);
        yBodyRot = yHeadRot = getYRot();
    }

    /** Until when it is at something of its own (alive/antic) and goes nowhere for the fun of it. */
    private int heldUntil;

    /** It stays where it lies for {@code ticks}, unless something scares it. */
    public void hold(int ticks) {
        heldUntil = Math.max(heldUntil, tickCount + ticks);
    }

    boolean held() {
        return tickCount < heldUntil;
    }

    /** Lying there with nothing on and nobody it is afraid of. Server only. */
    public boolean atLeisure() {
        return mode() == LYING && !company.busy() && scareIn < 0 && scared == 0 && hurtTime == 0;
    }

    /** Round to face {@code to}, which is on its own face. */
    public void turnTo(Vec3 to) {
        turn(to.subtract(belly()));
    }

    /** Round to {@code way}, along the face it lies on. */
    void turn(Vec3 way) {
        Vec3 n = Vec3.atLowerCornerOf(face().getNormal()), flat = way.subtract(n.scale(way.dot(n)));
        if (flat.lengthSqr() > 0.01) head(flat);
    }

    public RaspCompany company() {
        return company;
    }

    /** Nothing has scared it, and nobody holds out food. */
    boolean calm() {
        return scareIn < 0 && scared == 0 && hurtTime == 0 && !(level() instanceof ServerLevel server && (modeTicks % 10 == 0 || !company.busy()) && waits(server));
    }

    /** Whoever it lies on; null when it lies on none, or they are not here. */
    @Nullable
    public Entity host() {
        int id = entityData.get(HOST);
        return id < 0 ? null : level().getEntity(id);
    }

    @Nullable
    public UUID friend() {
        return entityData.get(FRIEND).orElse(null);
    }

    private void befriend(@Nullable UUID who) {
        entityData.set(FRIEND, java.util.Optional.ofNullable(who));
    }

    /** Durability it can still mend on what it has eaten. */
    public int meal() {
        return entityData.get(MEAL);
    }

    /** The point its belly touches. Its box stands round that, with the box's middle a little out from the face. */
    public Vec3 belly() {
        Direction f = face();
        return f == Direction.UP ? position() : position().add(-f.getStepX() * OUT, getBbHeight() / 2, -f.getStepZ() * OUT);
    }

    private static final double OUT = 0.31;

    /** Lies down with its belly at {@code at} on a face looking {@code f}. */
    private void lie(Vec3 at, Direction f) {
        entityData.set(FACE, f);
        Vec3 p = f == Direction.UP ? at : at.add(f.getStepX() * OUT, -getBbHeight() / 2, f.getStepZ() * OUT);
        setPos(p.x, p.y, p.z);
    }

    /** Whether a face looking {@code f} at {@code at} can be lain on: something firm behind it and room in front. */
    public static boolean holds(Level level, Vec3 at, Direction f) {
        Vec3 n = Vec3.atLowerCornerOf(f.getNormal()).scale(0.25);
        BlockPos in = BlockPos.containing(at.subtract(n)), out = BlockPos.containing(at.add(n));
        return level.getBlockState(in).isFaceSturdy(level, in, f) && level.getBlockState(out).getCollisionShape(level, out).isEmpty()
                && level.getFluidState(out).isEmpty();
    }

    /** Puts a new one on the first face met from {@code at} along {@code way}; whether there was one. */
    public boolean cling(Vec3 at, Vec3 way) {
        BlockHitResult hit = clip(at, at.add(way));
        if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection() == Direction.DOWN || !holds(level(), hit.getLocation(), hit.getDirection())) return false;
        lie(hit.getLocation(), hit.getDirection());
        head(alongAny(hit.getDirection()));
        setMode(LYING);
        return true;
    }

    /** What lies on the way from {@code a} to {@code b}. Water counts, unless it is in some; so does nothing past the loaded chunks. */
    private BlockHitResult clip(Vec3 a, Vec3 b) {
        if (!loaded(a, b)) return BlockHitResult.miss(b, Direction.UP, BlockPos.containing(b));
        boolean wet = !level().getFluidState(BlockPos.containing(a)).isEmpty();
        return level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, wet ? ClipContext.Fluid.NONE : ClipContext.Fluid.ANY, this));
    }

    /** Whether every chunk between the two is there already: a look about must never load one. */
    private boolean loaded(Vec3 a, Vec3 b) {
        return level().hasChunksAt(Mth.floor(Math.min(a.x, b.x)), Mth.floor(Math.min(a.z, b.z)), Mth.floor(Math.max(a.x, b.x)), Mth.floor(Math.max(a.z, b.z)));
    }

    /** One of the four ways along a face; up a wall more often than any other. */
    Vec3 alongAny(Direction f) {
        if (f.getAxis().isHorizontal() && random.nextInt(3) == 0) return new Vec3(0, 1, 0);
        Direction d;
        do d = Direction.getRandom(random);
        while (d.getAxis() == f.getAxis());
        return Vec3.atLowerCornerOf(d.getNormal());
    }

    // ---------------------------------------------------------------- the server's side

    @Override
    protected void customServerAiStep() {
        ServerLevel server = (ServerLevel) level();
        modeTicks++;
        if (scared > 0) scared--;
        company.tick(server);
        family.tick();
        switch (mode()) {
            case LYING -> lying(server);
            case RUNNING -> running();
            case GLIDING -> gliding(server);
            case GROOMING -> grooming(server);
            case SCRAPING -> scraping(server);
            case CARRIED -> carried(server);
        }
    }

    /** A blow is carrying it off: it does not steer. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || io.github.rowena151.endoverhaul.anim.Floored.carried(this);
    }

    /** It moves itself, by {@link #customServerAiStep}. */
    @Override
    public void travel(Vec3 input) {
        if (isImmobile() && isAlive()) move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement()); // knocked off
        setDeltaMovement(Vec3.ZERO);
        calculateEntityAnimation(false);
    }

    private void lying(ServerLevel server) {
        if (!holds(level(), belly(), face())) {
            drop();
            return;
        }
        if (scareIn >= 0) {
            if (scareIn-- == 0 && !leap(server, true)) scareIn = -1;
            return;
        }
        if (modeTicks % 5 == 0 && scared == 0 && scary(server) != null) {
            startle(10);
            // and the others round it, one after another
            for (Rasp o : server.getEntitiesOfClass(Rasp.class, getBoundingBox().inflate(RaspConfig.alarm()), o -> o != this && o.mode() == LYING && o.scared == 0)) o.startle(14 + random.nextInt(14));
            return;
        }
        if (family.mate() != null && !company.busy()) { // courting, it goes nowhere else
            if (modeTicks % 20 == 10 && family.mate().getId() < getId()) toMate();
            return;
        }
        if (company.busy() || held()) return;
        if (modeTicks % 20 == 0 && tempter(server) instanceof Player p && toFood(server, p)) return;
        if (friend() != null && !isBaby() && modeTicks > 10 && calm() && tarnished(server, under(belly(), face()))) {
            setMode(SCRAPING);
            return;
        }
        if (modeTicks < stay) return;
        stay = Mth.nextInt(random, RaspConfig.stayMin(), RaspConfig.stayMax());
        modeTicks = 0;
        if (waits(server)) return; // it waits for what they hold
        if (!isBaby() && random.nextDouble() < RaspConfig.dragonChance() && toDragon(server)) return;
        if (!isBaby() && friend() == null && !hasCustomName() && random.nextDouble() < RaspConfig.rideChance() && toRay(server)) return; // one of yours stays about
        if (strayed() && leap(server, false)) return;
        if (friend() != null && !isBaby() && (toArmadillo(server) || toCopper(server))) return; // the Armadillo first: it is seldom due, and a big copper roof never done
        if (random.nextDouble() < RaspConfig.runShare()) {
            run(alongAny(face()), 2 + random.nextInt(5));
        } else leap(server, false);
    }

    // ---- what it does for its friend: copper and scutes ----

    /** The block behind a face it lies on. */
    private static BlockPos under(Vec3 at, Direction f) {
        return BlockPos.containing(at.subtract(Vec3.atLowerCornerOf(f.getNormal()).scale(0.25)));
    }

    /** Copper it can scrape a stage cleaner. Waxed copper is no such thing. */
    private boolean tarnished(ServerLevel server, BlockPos p) {
        return MobUsesConfig.raspCopper() > 0 && server.isLoaded(p) && server.getBlockState(p).getBlock() instanceof WeatheringCopper && WeatheringCopper.getPrevious(server.getBlockState(p)).isPresent()
                && EventHooks.canEntityGrief(server, this);
    }

    private static Vec3 middleOf(BlockPos p, Direction f) {
        return Vec3.atCenterOf(p).add(Vec3.atLowerCornerOf(f.getNormal()).scale(0.5));
    }

    /** Off to the nearest tarnished copper it can lie on: over the surface to the next block, else by a glide. Public for tests. */
    public boolean toCopper(ServerLevel server) {
        int r = MobUsesConfig.raspCopper();
        if (r <= 0) return false;
        BlockPos here = under(belly(), face());
        for (Direction d : Direction.allShuffled(random)) {
            if (d.getAxis() == face().getAxis() || !tarnished(server, here.relative(d)) || !atHome(Vec3.atCenterOf(here.relative(d))) || !holds(level(), middleOf(here.relative(d), face()), face())) continue;
            Vec3 way = Vec3.atLowerCornerOf(d.getNormal());
            run(way, middleOf(here.relative(d), face()).subtract(belly()).dot(way));
            return true;
        }
        Vec3 at = belly();
        if (!loaded(at.subtract(r, 0, r), at.add(r, 0, r))) return false;
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(here.offset(-r, -r, -r), here.offset(r, r, r)))
            if (server.getBlockState(p).getBlock() instanceof WeatheringCopper && tarnished(server, p) && atHome(Vec3.atCenterOf(p))) found.add(p.immutable());
        found.sort(Comparator.comparingDouble(p -> p.distToCenterSqr(at)));
        int tries = 0;
        for (BlockPos p : found) for (Direction f : Direction.values()) {
            Vec3 on = middleOf(p, f);
            if (f == Direction.DOWN || !holds(level(), on, f)) continue;
            if (glideTo(on, f, null)) return true;
            if (++tries >= 24) return false;
        }
        return false;
    }

    /** Scraping away at the copper it lies on. */
    private void scraping(ServerLevel server) {
        Vec3 at = belly();
        BlockPos p = under(at, face());
        if (!holds(level(), at, face()) || !calm() || scary(server) != null || friend() == null || !tarnished(server, p)) {
            setMode(LYING);
            return;
        }
        if (modeTicks % 40 == 8) playSound(ModSounds.RASP_RASP.get(), 0.6F, getVoicePitch());
        if (modeTicks % 10 == 0) server.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, server.getBlockState(p)), at.x, at.y, at.z, 2, 0.15, 0.1, 0.15, 0.02);
        if (modeTicks < MobUsesConfig.raspScrapeTicks()) return;
        WeatheringCopper.getPrevious(server.getBlockState(p)).ifPresent(clean -> server.setBlockAndUpdate(p, clean));
        server.levelEvent(net.minecraft.world.level.block.LevelEvent.PARTICLES_SCRAPE, p, 0);
        halt();
        stay = 12; // and on to the next
    }

    /** Off to an Armadillo that isn't rolled up, to scrape a scute off it as a Brush does. Public for tests. */
    public boolean toArmadillo(ServerLevel server) {
        if (MobUsesConfig.raspScuteTicks() <= 0 || server.getGameTime() < scuteAt) return false;
        for (Armadillo a : server.getEntitiesOfClass(Armadillo.class, getBoundingBox().inflate(MobUsesConfig.raspArmadillo()), a -> a.isAlive() && !a.isBaby() && !a.isScared() && atHome(a.position())))
            if (server.getEntitiesOfClass(Rasp.class, a.getBoundingBox().inflate(16), o -> o != this && (o.host() == a || o.toHost == a)).isEmpty() && glideTo(lyingOn(a), null, a)) return true;
        return false;
    }

    /** On an Armadillo's back: a while of scraping, and a scute comes off. */
    private void onArmadillo(ServerLevel server, Armadillo a) {
        Vec3 at = lyingOn(a);
        setPos(at.x, at.y, at.z);
        if (modeTicks % 40 == 8) playSound(ModSounds.RASP_RASP.get(), 0.6F, getVoicePitch());
        boolean done = modeTicks >= MobUsesConfig.raspScrapeTicks();
        if (!done && !a.isScared()) return;
        if (done && a.brushOffScute()) scuteAt = server.getGameTime() + MobUsesConfig.raspScuteTicks();
        if (!leap(server, false)) drop();
    }

    /** Whether {@code at} is where one of yours goes by itself: round its home, or at least no further off than it is. */
    private boolean atHome(Vec3 at) {
        if (home == null || home.dimension() != level().dimension()) return true;
        Vec3 h = Vec3.atCenterOf(home.pos());
        double r = MobUsesConfig.raspHome();
        return at.distanceToSqr(h) <= Math.max(r * r, position().distanceToSqr(h));
    }

    private boolean strayed() {
        return home != null && home.dimension() == level().dimension() && !home.pos().closerToCenterThan(position(), MobUsesConfig.raspHome());
    }

    /** Fans up, and off in {@code in} ticks. */
    private void startle(int in) {
        company.end();
        triggerAnim(Anims.ACTION, "startle");
        playSound(ModSounds.RASP_STARTLE.get(), 0.7F, getVoicePitch());
        scareIn = in;
        scared = 100;
    }

    /** Off along the surface, {@code way} first, {@code blocks} far. Public for tests. */
    public void run(Vec3 way, double blocks) {
        run = blocks;
        head(way);
        setMode(RUNNING);
    }

    @Nullable
    private Player scary(ServerLevel server) {
        int r = RaspConfig.wary();
        return r <= 0 ? null : server.getNearestPlayer(getX(), getY(), getZ(), r, e -> e instanceof Player p && !p.isSpectator() && !p.isCreative() && !p.isShiftKeyDown()
                && !p.getUUID().equals(friend()) && !holdsFood(p) && !family.offered(p));
    }

    /** Whether it lies still for food in a hand. Somebody's friend waits for nobody, or it would lie there for as long as they keep the rest in hand. */
    private boolean waits(ServerLevel server) {
        return friend() == null && tempter(server) != null;
    }

    /** Who holds what it eats, near enough to come to: Dragon Slough for one that has no friend yet, what it breeds on for any that is hungry for it. */
    @Nullable
    private Player tempter(ServerLevel server) {
        boolean slough = friend() == null && !isBaby(), husk = family.hungry();
        return !slough && !husk ? null : server.getNearestPlayer(getX(), getY(), getZ(), RaspConfig.tempt(), e -> e instanceof Player p && !p.isSpectator() && (slough && holdsFood(p) || husk && family.offered(p)));
    }

    /** Off to a hold within reach of {@code p}, who holds what it eats, unless it or another is there already. Public for tests. */
    public boolean toFood(ServerLevel server, Player p) {
        double close = RaspConfig.temptClose();
        // only one that would take it, and not to somebody who has one already
        boolean husk = family.hungry() && family.offered(p);
        if (close <= 0 || !husk && (!hungry() || friend() != null || carriedBy(p) != null) || !server.getEntitiesOfClass(Rasp.class, getBoundingBox().inflate(RaspConfig.tempt() * 2),
                o -> o.mode() != CARRIED && (o.mode() == GLIDING && o.length > 0 && o.toHost == null ? o.to : o.middle()).distanceTo(p.getEyePosition()) < close + 0.5).isEmpty()) return false;
        Vec3 eye = p.getEyePosition();
        for (int i = 0; i < 16; i++) {
            Vec3 way = Vec3.directionFromRotation(random.nextFloat() * 110 - 20, random.nextFloat() * 360);
            BlockHitResult hit = clip(eye, eye.add(way.scale(close)));
            if (hit.getType() == HitResult.Type.BLOCK && hit.getDirection() != Direction.DOWN && hit.getLocation().distanceToSqr(eye) > 1 && holds(level(), hit.getLocation(), hit.getDirection())
                    && glideTo(hit.getLocation(), hit.getDirection(), null)) return true;
        }
        return false;
    }

    private static boolean holdsFood(Player p) {
        return p.getMainHandItem().is(FOOD) || p.getOffhandItem().is(FOOD);
    }

    /** A run of some blocks along the surface, over its edges and up whatever stands in the way. */
    private void running() {
        double step = Math.min(run, RaspConfig.crawl());
        run -= step;
        Vec3 at = belly(), way = ahead();
        Direction f = face(), d = Direction.getNearest(way.x, way.y, way.z);
        if (d.getAxis() == f.getAxis()) { // it lay askew: along the face it goes
            head(alongAny(f));
            return;
        }
        way = Vec3.atLowerCornerOf(d.getNormal());
        Vec3 next = at.add(way.scale(step)), nose = at.add(way.scale(0.45));
        Vec3 n = Vec3.atLowerCornerOf(f.getNormal());
        BlockPos before = BlockPos.containing(nose.add(n.scale(0.25)));
        if (!level().getBlockState(before).getCollisionShape(level(), before).isEmpty()) {
            Direction wall = d.getOpposite(); // up against something: onto that, the way its back was
            Vec3 on = new Vec3(face(before, wall, 0, at.x), face(before, wall, 1, at.y), face(before, wall, 2, at.z)).add(n.scale(0.3));
            if (wall == Direction.DOWN || !holds(level(), on, wall)) {
                halt();
                return;
            }
            lie(on, wall);
            head(n);
        } else if (!holds(level(), next, f)) {
            // over the edge: onto the face that looks the way it ran, head down the far side
            BlockPos under = BlockPos.containing(at.subtract(n.scale(0.25)));
            Vec3 on = new Vec3(face(under, d, 0, at.x), face(under, d, 1, at.y), face(under, d, 2, at.z)).subtract(n.scale(0.3));
            if (d == Direction.DOWN || !holds(level(), on, d)) {
                halt();
                return;
            }
            lie(on, d);
            head(n.scale(-1));
        } else {
            lie(next, f);
            head(way);
        }
        if (modeTicks % 4 == 0) playSound(ModSounds.RASP_STEP.get(), 0.2F, 1);
        if (run < 1e-3) halt();
    }

    /** The {@code axis} coordinate of the plane of {@code pos}'s face {@code f}, or {@code or} on the other two axes. */
    private static double face(BlockPos pos, Direction f, int axis, double or) {
        if (f.getAxis().ordinal() != axis) return or;
        return f.getAxis().choose(pos.getX(), pos.getY(), pos.getZ()) + (f.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0);
    }

    void halt() {
        setMode(LYING);
        stay = Mth.nextInt(random, RaspConfig.stayMin(), RaspConfig.stayMax());
    }

    /** Off to another face it can glide to, if it finds one: {@code far} takes the farthest from the nearest player. Public for tests. */
    public boolean leap(ServerLevel server, boolean far) {
        Vec3 at = middle();
        Player p = far ? server.getNearestPlayer(this, 16) : null;
        BlockHitResult best = null;
        double bestAt = -1;
        int reach = RaspConfig.glideRange();
        for (int i = 0; i < 20; i++) {
            double a = random.nextDouble() * Math.PI * 2, dive = -0.5 + random.nextDouble() * 0.62;
            Vec3 way = new Vec3(Math.cos(a), dive, Math.sin(a)).normalize();
            BlockHitResult hit = clip(at, at.add(way.scale(reach)));
            if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection() == Direction.DOWN || hit.getLocation().distanceToSqr(at) < 25
                    || !holds(level(), hit.getLocation(), hit.getDirection()) || !atHome(hit.getLocation())) continue;
            double score = p != null ? hit.getLocation().distanceToSqr(p.position()) : random.nextDouble();
            if (score > bestAt) {
                bestAt = score;
                best = hit;
            }
        }
        return best != null && glideTo(best.getLocation(), best.getDirection(), null);
    }

    /** The middle of its body. */
    private Vec3 middle() {
        return position().add(0, getBbHeight() / 2, 0);
    }

    /** Leaps for {@code end}; false if the way there is not clear. */
    private boolean glideTo(Vec3 end, @Nullable Direction f, @Nullable Entity onto) {
        Vec3 a = middle(), n = Vec3.atLowerCornerOf(face().getNormal());
        Vec3 last = f != null ? Vec3.atLowerCornerOf(f.getNormal()) : new Vec3(0, 1, 0);
        double d = a.distanceTo(end), k = Math.min(5, d * 0.35);
        // out from where it lay and down at first, and up into its place at the end
        Vec3 b = a.add(mode() == GLIDING ? ahead().scale(k) : n.scale(k)).add(0, mode() == GLIDING ? 0 : -k * 0.3, 0);
        Vec3 c = end.add(last.scale(k)).add(0, f != null && f.getAxis().isHorizontal() ? -k * 0.5 : 0, 0);
        Vec3 was = a;
        for (int i = 1; i <= 8; i++) {
            Vec3 now = i == 8 ? end.add(last.scale(0.2)) : point(a, b, c, end, i / 8.0);
            if (!loaded(was, now) || clip(was, now).getType() != HitResult.Type.MISS) return false;
            was = now;
        }
        if (mode() != GLIDING) {
            triggerAnim(Anims.ACTION, "leap");
            playSound(ModSounds.RASP_LEAP.get(), 0.6F, getVoicePitch());
        }
        setMode(GLIDING);
        from = a;
        bend1 = b;
        bend2 = c;
        to = end;
        toFace = f;
        toHost = onto;
        gone = 0;
        length = d * 1.12;
        scareIn = -1;
        return true;
    }

    private static Vec3 point(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double t) {
        return new Vec3(Holds.curve(a.x, b.x, c.x, d.x, t), Holds.curve(a.y, b.y, c.y, d.y, t), Holds.curve(a.z, b.z, c.z, d.z, t));
    }

    /** Nothing under its feet any more: into the air, to look for a place from there. */
    /** A hard blow has thrown it off whatever it clung to, or out of its glide: it looks for a new place when it has come round. */
    public void knockedOff() {
        if (mode() != CARRIED) drop();
    }

    private void drop() {
        setMode(GLIDING);
        toFace = null;
        toHost = null;
        length = 0;
        seek = 0;
        if (Math.abs(ahead().y) > 0.7) head(Vec3.atLowerCornerOf(face().getAxis().isHorizontal() ? face().getNormal() : Direction.SOUTH.getNormal()));
    }

    private void gliding(ServerLevel server) {
        if (length <= 0) { // no place to go yet: it circles down and looks for one
            if (freed()) return;
            boolean wet = !level().getFluidState(BlockPos.containing(middle())).isEmpty(); // out of water it swims up
            Vec3 h = ahead().multiply(1, 0, 1).normalize().yRot(0.05F).scale(wet ? 0.05 : 0.3).add(0, wet ? 0.2 : -0.16, 0);
            Vec3 mid = middle();
            BlockHitResult hit = clip(mid, mid.add(h.scale(2)));
            if (hit.getType() == HitResult.Type.BLOCK && !level().getFluidState(hit.getBlockPos()).isEmpty()) { // low over water, and on
                h = h.multiply(1, 0, 1);
                hit = clip(mid, mid.add(h.scale(2)));
            }
            Vec3 next = mid.add(h);
            if (hit.getType() == HitResult.Type.BLOCK && hit.getDirection() != Direction.DOWN && holds(level(), hit.getLocation(), hit.getDirection())) {
                touch(hit.getLocation(), hit.getDirection());
                return;
            }
            head(h);
            if (hit.getType() == HitResult.Type.MISS) setPos(next.x, next.y - getBbHeight() / 2, next.z);
            else head(h.multiply(-1, 1, -1));
            if (++seek % 5 == 0) leap(server, false);
            return;
        }
        if (toHost != null) {
            if (toHost.isRemoved() || toHost.level() != level() || toHost instanceof Player p && carriedBy(p) != null || !(toHost instanceof SkyDragon d ? d.isPerched() : toHost.isAlive() && toHost.distanceToSqr(this) < 48 * 48)) {
                drop();
                return;
            }
            to = lyingOn(toHost);
        }
        gone += RaspConfig.glide() * (0.6 + 0.8 * Math.min(1, gone / length * 2));
        if (gone >= length) {
            if (toHost != null) board(toHost);
            else if (toFace != null && holds(level(), to, toFace)) touch(to, toFace);
            else drop();
            return;
        }
        Vec3 next = point(from, bend1, bend2, to, gone / length), way = next.subtract(middle());
        if (clip(middle(), next).getType() != HitResult.Type.MISS && toHost == null) { // something new in the way
            drop();
            return;
        }
        if (way.lengthSqr() > 1e-4) head(way);
        setPos(next.x, next.y - getBbHeight() / 2, next.z);
    }

    /** Shut in by a block, it squeezes out to the nearest open one; whether it had to. */
    private boolean freed() {
        BlockPos in = BlockPos.containing(middle());
        if (level().getBlockState(in).getCollisionShape(level(), in).toAabbs().stream().noneMatch(b -> b.move(in).contains(middle()))) return false;
        for (BlockPos p : BlockPos.withinManhattan(in, 3, 3, 3)) if (level().getBlockState(p).getCollisionShape(level(), p).isEmpty()) {
            setPos(p.getX() + 0.5, p.getY() + 0.3, p.getZ() + 0.5);
            return true;
        }
        return true;
    }

    /** Down on a face, head up a wall or on the way it came. */
    private void touch(Vec3 at, Direction f) {
        Vec3 n = Vec3.atLowerCornerOf(f.getNormal()), way = f == Direction.UP ? ahead().multiply(1, 0, 1) : new Vec3(0, 1, 0);
        lie(at, f);
        head(way.lengthSqr() < 0.01 ? alongAny(f) : way.subtract(n.scale(way.dot(n))));
        halt();
        playSound(ModSounds.RASP_LAND.get(), 0.5F, getVoicePitch());
        triggerAnim(Anims.ACTION, "land");
    }

    /** Onto {@code host} at once. Public for tests and the tour. */
    public void board(Entity host) {
        setMode(host instanceof Player ? CARRIED : GROOMING);
        entityData.set(HOST, host.getId());
        triggerAnim(Anims.ACTION, "land");
        playSound(ModSounds.RASP_LAND.get(), 0.5F, getVoicePitch());
        if (host instanceof Player) {
            letGo = 0;
            home = null;
        }
    }

    // ---- dragons ----

    /** Off to a Veilwing at rest that has room for one more. Public for tests. */
    public boolean toDragon(ServerLevel server) {
        int r = RaspConfig.dragonRange();
        if (r <= 0) return false;
        for (SkyDragon d : server.getEntitiesOfClass(SkyDragon.class, getBoundingBox().inflate(r), SkyDragon::isPerched)) {
            int busy = server.getEntitiesOfClass(Rasp.class, d.getBoundingBox().inflate(r), o -> o != this && (o.host() == d || o.toHost == d)).size();
            if (busy < RaspConfig.groomers() && glideTo(lyingOn(d), null, d)) return true;
        }
        return false;
    }

    /** Off to a big enough Skyray going by, to ride on its back a while. Public for tests. */
    public boolean toRay(ServerLevel server) {
        int r = RaspConfig.rideRange();
        if (r <= 0) return false;
        for (Skyfish f : server.getEntitiesOfClass(Skyfish.class, getBoundingBox().inflate(r), f -> f.species() == Skyfish.Species.SKYRAY && f.isAlive() && !f.isBaby() && !f.isPassenger() && f.getScale() >= RaspConfig.rideScale()))
            if (server.getEntitiesOfClass(Rasp.class, f.getBoundingBox().inflate(r), o -> o != this && (o.host() == f || o.toHost == f)).isEmpty() && glideTo(lyingOn(f), null, f)) return true;
        return false;
    }

    /** On a Skyray's back, wherever it goes; off again where there is a hold to glide to. */
    private void riding(ServerLevel server, Skyfish ray) {
        Vec3 at = lyingOn(ray);
        setPos(at.x, at.y, at.z);
        if (modeTicks > RaspConfig.rideTicks() && modeTicks % 10 == 0) leap(server, false);
    }

    private void grooming(ServerLevel server) {
        if (host() instanceof Skyfish ray && ray.isAlive()) {
            riding(server, ray);
            return;
        }
        if (host() instanceof Armadillo a && a.isAlive()) {
            onArmadillo(server, a);
            return;
        }
        if (!(host() instanceof SkyDragon d) || !d.isPerched() || modeTicks > RaspConfig.groomTicks()) {
            if (!leap(server, false)) drop();
            return;
        }
        Vec3 at = lyingOn(d);
        setPos(at.x, at.y, at.z);
        if (modeTicks % 20 == 0) d.groomed(RaspConfig.groomHelp());
        if (modeTicks % 60 == 8) {
            playSound(ModSounds.RASP_RASP.get(), 0.9F, getVoicePitch());
            server.sendParticles(ModWeather.SLOUGH_FLAKE.get(), at.x, at.y + 0.2, at.z, 5, 0.3, 0.1, 0.3, 0.02);
        }
    }

    // ---- friends ----

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack held = p.getItemInHand(hand);
        if (family.isFood(held) && mode() == CARRIED) return InteractionResult.PASS;
        InteractionResult fed = family.interact(p, hand, ModSounds.RASP_EAT.get());
        if (fed != null) {
            if (fed == InteractionResult.SUCCESS && !level().isClientSide) triggerAnim(Anims.ACTION, "eat");
            return fed;
        }
        if (held.is(FOOD)) {
            if (isBaby()) return InteractionResult.PASS;
            if (friend() != null && !p.getUUID().equals(friend()) || !hungry()) return InteractionResult.PASS;
            if (!level().isClientSide) feed(p, held);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.isEmpty() && hand == InteractionHand.MAIN_HAND && p.getUUID().equals(friend()) && mode() != CARRIED && !isBaby()) {
            if (!level().isClientSide && carriedBy(p) == null) climbOn(p);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(p, hand);
    }

    public boolean hungry() {
        return meal() + Math.max(1, RaspConfig.meal() / 2) <= RaspConfig.mealMax() || getHealth() < getMaxHealth();
    }

    /** One bite: it is {@code p}'s friend, and climbs on their back if no other does. Public for tests. */
    public void feed(Player p, ItemStack food) {
        ItemStack bit = food.copyWithCount(1);
        food.consume(1, p);
        befriend(p.getUUID());
        setPersistenceRequired();
        entityData.set(MEAL, Math.min(RaspConfig.mealMax(), meal() + RaspConfig.meal()));
        heal(RaspConfig.heals());
        triggerAnim(Anims.ACTION, "eat");
        playSound(ModSounds.RASP_EAT.get(), 0.8F, getVoicePitch());
        if (level() instanceof ServerLevel server) {
            Vec3 at = middle();
            server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, bit), at.x, at.y, at.z, 8, 0.15, 0.1, 0.15, 0.03);
        }
        if (mode() != CARRIED && carriedBy(p) == null) climbOn(p);
    }

    /** Onto {@code p}'s back: a short glide if the way is clear, else it scrambles up. Public for tests. */
    public void climbOn(Player p) {
        befriend(p.getUUID());
        setPersistenceRequired();
        if (distanceToSqr(p) < 9 || !glideTo(lyingOn(p), null, p)) board(p);
    }

    /** The Rasp on {@code p}'s back; null if none. */
    @Nullable
    public static Rasp carriedBy(Player p) {
        for (Rasp r : p.level().getEntitiesOfClass(Rasp.class, p.getBoundingBox().inflate(6), r -> r.mode() == CARRIED && r.isAlive())) if (r.host() == p) return r;
        return null;
    }

    private void carried(ServerLevel server) {
        Entity h = host();
        if (h == null && friend() != null && server.getPlayerByUUID(friend()) instanceof Player back && back.distanceToSqr(this) < 64 * 64 && carriedBy(back) == null) {
            entityData.set(HOST, back.getId());
            h = back;
        }
        if (!(h instanceof Player p) || h.level() != level()) {
            if (friend() == null || server.getPlayerByUUID(friend()) != null) drop();
            return; // its friend is not in the world: it holds still where it is
        }
        if (!p.isAlive() || p.isSpectator()) {
            letGo(server);
            return;
        }
        Vec3 at = lyingOn(p);
        setPos(at.x, at.y, at.z);
        letGo = p.isShiftKeyDown() && p.getXRot() < -60 ? letGo + 1 : 0;
        if (letGo >= RaspConfig.letGo()) {
            letGo(server);
            return;
        }
        if (modeTicks % RaspConfig.mendTicks() != 0 || meal() <= 0) return;
        ItemStack wings = p.getItemBySlot(EquipmentSlot.CHEST);
        if (!mendable(wings)) { // or a pair worn in a back slot
            var back = io.github.rowena151.endoverhaul.compat.Trinkets.worn(p, Rasp::mendable);
            if (back.isEmpty()) return;
            wings = back.get(0);
        }
        wings.setDamageValue(wings.getDamageValue() - 1);
        entityData.set(MEAL, meal() - 1);
        if (modeTicks / RaspConfig.mendTicks() % 6 == 0) playSound(ModSounds.RASP_RASP.get(), 0.35F, getVoicePitch());
    }

    private static boolean mendable(ItemStack s) {
        return s.is(MENDS) && s.isDamaged();
    }

    /** Off its friend's back. Public for tests. */
    public void letGo(ServerLevel server) {
        Entity h = host();
        Vec3 way = h == null ? ahead() : h.getLookAngle();
        home = GlobalPos.of(level().dimension(), blockPosition());
        setMode(LYING);
        entityData.set(FACE, Direction.UP);
        if (!cling(position().add(0, 0.2, 0), new Vec3(0, -3, 0))) {
            head(way.multiply(1, 0, 1).lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.multiply(1, 0, 1));
            drop();
        }
    }

    /** Packs the Rasp on {@code p}'s back away with them (they leave the world, or this dimension). */
    public static void stow(Player p) {
        Rasp r = carriedBy(p);
        if (r == null) return;
        CompoundTag tag = new CompoundTag();
        if (!r.saveAsPassenger(tag)) return;
        p.getPersistentData().put(STOWED, tag);
        r.discard();
    }

    /** The Rasp packed away with {@code was}, for {@code now}, the body they come back in. */
    static void handOver(Player was, Player now) {
        if (was.getPersistentData().contains(STOWED)) now.getPersistentData().put(STOWED, was.getPersistentData().getCompound(STOWED));
    }

    /** Puts a stowed Rasp back on {@code p}'s back. */
    public static void unstow(Player p) {
        if (!(p.level() instanceof ServerLevel server) || !p.getPersistentData().contains(STOWED)) return;
        CompoundTag tag = p.getPersistentData().getCompound(STOWED);
        Entity e = EntityType.loadEntityRecursive(tag, server, it -> {
            it.moveTo(p.getX(), p.getY() + 1, p.getZ());
            return it;
        });
        if (!(e instanceof Rasp r)) return;
        r.entityData.set(MODE, (byte) CARRIED);
        r.entityData.set(HOST, p.getId());
        if (server.addFreshEntity(r)) p.getPersistentData().remove(STOWED);
    }

    // ---------------------------------------------------------------- where it lies

    private Vec3 lyingOn(Entity host) {
        double[] at = lieOn(host, 1).at();
        return new Vec3(at[0], at[1], at[2]);
    }

    /** How it lies on {@code host} at {@code partial} of this tick: the same sum on both sides. */
    public Holds.Lie lieOn(Entity host, float partial) {
        Vec3 at = host.getPosition(partial);
        if (host instanceof Player p && p.isSleeping() && p.getBedOrientation() instanceof Direction bed) { // it lies on them, over the blanket
            double x = bed.getStepX(), z = bed.getStepZ();
            return new Holds.Lie(new double[] {at.x - x * 0.75, at.y + 0.3, at.z - z * 0.75}, new double[] {0, 1, 0}, new double[] {x, 0, z});
        }
        if (host instanceof Player p) {
            float yaw = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
            double lean = 0, along = 0.98;
            if (p.isFallFlying()) {
                float t = p.getFallFlyingTicks() + partial;
                lean = Mth.clamp(t * t / 100F, 0, 1) * (90 + p.getViewXRot(partial));
            } else if (p.getSwimAmount(partial) > 0) lean = 90 * p.getSwimAmount(partial);
            else if (p.isCrouching()) {
                lean = 28;
                along = 0.86;
            }
            boolean worn = !p.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
            return Holds.onBack(at.x, at.y, at.z, yaw, lean, along, worn ? 0.26 : 0.15);
        }
        if (host instanceof Skyfish ray) { // flat on its back, pitched and rolled with it
            double a = Mth.rotLerp(partial, ray.yBodyRotO, ray.yBodyRot) * Mth.DEG_TO_RAD, b = -Mth.lerp(partial, ray.xRotO, ray.getXRot()) * Mth.DEG_TO_RAD, roll = ray.lean(partial) * Mth.DEG_TO_RAD;
            Vec3 ahead = new Vec3(-Math.sin(a) * Math.cos(b), Math.sin(b), Math.cos(a) * Math.cos(b)), right = new Vec3(-Math.cos(a), 0, -Math.sin(a));
            Vec3 up = right.cross(ahead).scale(Math.cos(roll)).add(right.scale(Math.sin(roll)));
            Vec3 on = at.add(0, ray.getBbHeight() / 2, 0).add(up.scale(RAY_UP * ray.getScale())).add(ahead.scale(RAY_ALONG * ray.getScale()));
            return new Holds.Lie(new double[] {on.x, on.y, on.z}, new double[] {up.x, up.y, up.z}, new double[] {ahead.x, ahead.y, ahead.z});
        }
        if (host instanceof Armadillo a) {
            double y = Mth.rotLerp(partial, a.yBodyRotO, a.yBodyRot) * Mth.DEG_TO_RAD;
            return new Holds.Lie(new double[] {at.x, at.y + a.getBbHeight() * 0.98, at.z}, new double[] {0, 1, 0}, new double[] {-Math.sin(y), 0, Math.cos(y)});
        }
        // Two of them, one either side of the spine: which side goes by its id.
        float yaw = host instanceof LivingEntity l ? Mth.rotLerp(partial, l.yBodyRotO, l.yBodyRot) : host.getYRot();
        double a = yaw * Mth.DEG_TO_RAD, k = (getId() & 1) == 0 ? 1 : -1, fx = -Math.sin(a), fz = Math.cos(a), back = BACK_ALONG + 0.35 * k;
        double creep = Math.sin((tickCount + partial) * 0.01) * 0.5;
        return new Holds.Lie(new double[] {at.x + fx * (back + creep), at.y + host.getBbHeight() * BACK_UP, at.z + fz * (back + creep)}, new double[] {0, 1, 0},
                new double[] {fx * k * 0.94 - fz * 0.34, 0, fz * k * 0.94 + fx * 0.34});
    }

    /** Where a sitting Veilwing's back is: this share of its height, this far ahead of its middle. */
    private static final double BACK_UP = 0.62, BACK_ALONG = 0.6;

    /** Where a Skyray's back is, off the middle of its box, at its own size of 1. */
    private static final double RAY_UP = 0.14, RAY_ALONG = 0.05;

    /** How it is drawn at {@code partial}: where its belly is, and the turn from the model's own pose. Client only. */
    public Vec3 shownAt(float partial) {
        Entity h = host();
        if (h != null && (mode() == CARRIED || mode() == GROOMING)) {
            double[] at = lieOn(h, partial).at();
            return new Vec3(at[0], at[1], at[2]);
        }
        return getPosition(partial).add(Mth.lerp(partial, offO.x, off.x), Mth.lerp(partial, offO.y, off.y), Mth.lerp(partial, offO.z, off.z));
    }

    public Quaternionf shownTurn(float partial) {
        Entity h = host();
        if (h instanceof Player && mode() == CARRIED || h instanceof Skyfish && mode() == GROOMING) {
            Holds.Lie l = lieOn(h, partial);
            return turn(l.up(), l.ahead());
        }
        return new Quaternionf(turnO).slerp(turn, partial);
    }

    private final Quaternionf turn = new Quaternionf(), turnO = new Quaternionf();
    private Vec3 off = Vec3.ZERO, offO = Vec3.ZERO;
    private boolean turned;

    /** The turn that sets a model looking north on a face with {@code up} away from it and its head {@code ahead}. */
    private static Quaternionf turn(double[] up, double[] ahead) {
        double[] f = Holds.flat(ahead, up, Holds.flat(new double[] {0, 1, 0}, up, new double[] {0, 0, 1}));
        Vector3f y = new Vector3f((float) up[0], (float) up[1], (float) up[2]), z = new Vector3f((float) -f[0], (float) -f[1], (float) -f[2]);
        Vector3f x = new Vector3f(y).cross(z);
        return new Quaternionf().setFromNormalized(new Matrix3f(x, y, z));
    }

    @Override
    public void tick() {
        super.tick();
        blocksBuilding = mode() != CARRIED; // on a back it is in nobody's way
        if (!level().isClientSide) return;
        turnO.set(turn);
        offO = off;
        Vector3f h = entityData.get(AHEAD);
        double[] ahead = {h.x, h.y, h.z}, up;
        Vec3 want = Vec3.ZERO;
        Direction f = face();
        int m = mode();
        if (m == GLIDING) {
            up = new double[] {0, 1, 0};
            want = new Vec3(0, getBbHeight() / 2 - 0.1, 0);
        } else if (host() != null && (m == GROOMING || m == CARRIED)) {
            Holds.Lie l = lieOn(host(), 1);
            up = l.up();
            ahead = l.ahead();
        } else {
            up = new double[] {f.getStepX(), f.getStepY(), f.getStepZ()};
            if (f != Direction.UP) want = new Vec3(-f.getStepX() * OUT, getBbHeight() / 2, -f.getStepZ() * OUT);
        }
        Quaternionf goal = turn(up, ahead);
        float k = turned ? 0.4F : 1;
        turned = true;
        turn.slerp(goal, k);
        off = off.lerp(want, k);
        if (k == 1) {
            turnO.set(turn);
            offO = off;
        }
    }

    // ---------------------------------------------------------------- the body

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity e) {}

    /** On a back it is out of the way: nothing its friend swings at or looks through meets it. */
    @Override
    public boolean isPickable() {
        return super.isPickable() && mode() != CARRIED;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return super.canBeHitByProjectile() && mode() != CARRIED;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || mode() == CARRIED && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide && isAlive()) {
            company.end();
            triggerAnim(Anims.ACTION, "hurt");
            if (mode() == LYING || mode() == RUNNING || mode() == SCRAPING) {
                setMode(LYING);
                scareIn = 2;
                scared = 100;
            }
        }
        return hit;
    }

    @Override
    protected void tickDeath() {
        if (!level().isClientSide && mode() != LYING) setMode(LYING);
        if (++deathTime >= 26 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    /** Its box is a third of its length: by that it would go out at 35 blocks. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double far = io.github.rowena151.endoverhaul.config.SkyLifeConfig.raspSeenFrom() * getViewScale();
        return distance < far * far;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return d > 128 * 128 && friend() == null && !hasCustomName();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        family.save(tag);
        tag.putBoolean("Carried", mode() == CARRIED);
        tag.putInt("Face", face().get3DDataValue());
        tag.putInt("Meal", meal());
        if (friend() != null) tag.putUUID("Friend", friend());
        if (home != null) GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, home).ifSuccess(t -> tag.put("Home", t));
        tag.putLong("ScuteAt", scuteAt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        family.load(tag);
        befriend(tag.hasUUID("Friend") ? tag.getUUID("Friend") : null);
        entityData.set(MEAL, tag.getInt("Meal"));
        home = tag.contains("Home") ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("Home")).result().orElse(null) : null;
        scuteAt = tag.getLong("ScuteAt");
        if (!tag.contains("Face")) return;
        Direction f = Direction.from3DDataValue(tag.getInt("Face"));
        entityData.set(FACE, f == Direction.DOWN ? Direction.UP : f);
        entityData.set(AHEAD, f.getAxis().isHorizontal() ? new Vector3f(0, 1, 0) : new Vector3f(0, 0, 1));
        entityData.set(MODE, (byte) (tag.getBoolean("Carried") && friend() != null ? CARRIED : LYING));
    }

    // ---------------------------------------------------------------- sounds and clips

    @Override
    protected SoundEvent getAmbientSound() {
        return mode() == GLIDING || mode() == GROOMING || mode() == SCRAPING || company.asleep() ? null : ModSounds.RASP_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return mode() == CARRIED ? 600 : 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.RASP_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.RASP_DEATH.get();
    }

    private static final Anims.Idles CLING = Anims.idles(MODEL, "cling", "cling_bob", "cling_look", "cling_lick", "cling_fan", "cling_stretch", "cling_warm");
    private static final RawAnimation SCUTTLE = Anims.loop(MODEL, "scuttle"), GLIDE = Anims.loop(MODEL, "glide"), GROOM = Anims.loop(MODEL, "groom"), DOZE = Anims.loop(MODEL, "doze"),
            RIDE = Anims.loop(MODEL, "ride"), RIDE_GLIDE = Anims.loop(MODEL, "ride_glide"), DEATH = Anims.hold(MODEL, "death");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 4, state -> {
            String pose = Anims.tourPose(this);
            if (pose != null) return state.setAndContinue(Anims.loopOrHold(MODEL, pose));
            return state.setAndContinue(basePose());
        }));
        controllers.add(Anims.manners(this, MODEL, true, (r, clip) -> r.mode() == LYING && r.getPose() != io.github.rowena151.endoverhaul.alive.Mind.DOZING, java.util.List.of()));
        controllers.add(Anims.actions(this, MODEL, "leap", "land", "startle", "eat", "hurt", "display", "look_up"));
    }

    private RawAnimation basePose() {
        if (isDeadOrDying()) return DEATH;
        return switch (mode()) {
            case RUNNING -> SCUTTLE;
            case GLIDING -> GLIDE;
            case GROOMING -> host() instanceof Skyfish ? RIDE_GLIDE : GROOM;
            case SCRAPING -> GROOM;
            case CARRIED -> host() instanceof Player p && p.isFallFlying() ? RIDE_GLIDE : RIDE;
            default -> getPose() == io.github.rowena151.endoverhaul.alive.Mind.DOZING ? DOZE : CLING.pick(this);
        };
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
