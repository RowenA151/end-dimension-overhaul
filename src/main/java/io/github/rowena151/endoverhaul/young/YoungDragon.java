package io.github.rowena151.endoverhaul.young;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.MotionCalls;
import io.github.rowena151.endoverhaul.anim.motion.DragonMotion;
import io.github.rowena151.endoverhaul.config.YoungDragonConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A young dragon (docs/20): wildlife at an old wild nest. It glides in circles over the island it settled on at the
 * rim of its parent's domain and now and then perches on it, pounces in play at small creatures there, naps curled up;
 * it freezes, then flees any player who comes near, and never fights. A
 * player who creeps up crouching with a Grazer Flank or Raw Voidfish in hand ({@link #FOOD}) does not startle it, it begs: fed, it stays calm and
 * on its perch for {@code youngDragons.fedCalmTicks}, keeps near whoever fed it and, at most once in {@code fedShedTicks}, sheds a Wing Membrane
 * (the Dragonwing's renewable source that is not a kill). Killed it gives {@code youngDragons.xp} and its loot table (a
 * scale, rarely a membrane). Hurting it sends its parent after you ({@link YoungDragons#onHurt}). When its parent dies it
 * hangs in the air facing where it fell and calls to it, then flies off and is gone. Its small domain is the registry's ({@link io.github.rowena151.endoverhaul.domain.DomainRegistry.Young});
 * one from a spawn egg belongs to no domain and just lives where it was let go. To players it is the Eyas.
 */
public class YoungDragon extends PathfinderMob implements FlyingAnimal, io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    /** Its own model, clips and life layer, on the dragons' shared rig. */
    public static final String MODEL = "young_dragon";
    /** Its beat, and what it does of its own accord on its perch (anim/motion/DragonMotion): it is never still for long. */
    public static final DragonMotion.Nature NATURE = new DragonMotion.Nature(0.66F, 0.5F, 8, 0.47F,
            List.of("practise", "wonder", "wash_lick", "tangle_ruffle", "far_listen", "sprawl", "practise", "wonder", "nod_off", "sneeze", "stretch", "scratch", "shake", "sniff", "yawn", "shift_feet"), 3.5F,
            List.of("flat_perk", "bow_play", "spring_play", "creep_scent", "left_wonder", "small_greet", "tumble_left_play", "tumble_right_play",
                    "tail_whirl", "mote_bat", "brink_peek", "leap_practise", "flail_play", "bough_gnaw", "small_roar", "roll_shake", "tread_tend", "ambush_play", "box_play", "chase_tail"));
    /** The one-shots the server can trigger, and those its client adds. */
    private static final String[] ACTIONS = {"hurt", "call", "beg", "eat", "wiggle", "pounce", "hop_up", "flail_play"};
    private static final List<String> CALLS = List.of("hurt", "flinch_left", "flinch_right", "call", "beg", "eat", "wiggle", "pounce", "hop_up");

    static {
        // so a test finds a clip missing from the file
        DragonMotion.names(NATURE, CALLS).forEach(n -> Anims.name(MODEL, n));
    }

    /** What it is doing, and how it is about it (both sides). */
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(YoungDragon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MANNER = SynchedEntityData.defineId(YoungDragon.class, EntityDataSerializers.INT);
    private static final int EASY = 0, STARTLED = 1, ASLEEP = 2, CROUCHED = 3, MOURNS = 4, WALKS = 5, FALLS = 6;
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(YoungDragon.class, EntityDataSerializers.FLOAT);

    /** Whether it is a Veilwing's, not a Ragwing's. */
    private static final EntityDataAccessor<Boolean> VEIL = SynchedEntityData.defineId(YoungDragon.class, EntityDataSerializers.BOOLEAN);

    /** The id of what it looks at (dragon/Gaze). */
    private static final EntityDataAccessor<Integer> WATCHING = SynchedEntityData.defineId(YoungDragon.class, EntityDataSerializers.INT);
    private final io.github.rowena151.endoverhaul.dragon.Gaze gaze = new io.github.rowena151.endoverhaul.dragon.Gaze();

    /** What it is doing (synced). */
    public static final int GLIDE_MODE = 0, LAND_MODE = 1, PERCH_MODE = 2, FLEE_MODE = 3, LEAVE_MODE = 4, POUNCE_MODE = 5;

    /** What a young dragon eats from a player's hand (Grazer Flank, Raw Voidfish). */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> FOOD =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, io.github.rowena151.endoverhaul.EndOverhaul.id("young_dragon_food"));

    /** Server: game time until which it is calm (fed), and from which its next feed sheds a membrane. Saved. */
    private long calmUntil, shedReadyAt;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /** Server: its domain's key (0: none, a spawn egg's), its island, what it is doing and for how long. */
    private long domainKey;
    @Nullable private BlockPos home;
    /** The Brood Heart it was raised at (home/BroodGifts); null for one of a small domain of its own, or from an egg. */
    @Nullable private BlockPos heart;
    private int modeTicks, modeLength;
    /** Ticks it still gathers its legs under it before it leaves its perch, and until it begs again. */
    private int crouch, begAgain;
    private boolean napping;
    private double circleAngle, glideHeight = -1;
    @Nullable private Vec3 perchSpot, leaveDir;
    /** Where its parent fell, and for how much longer it calls to it before it leaves. */
    @Nullable private Vec3 mourned;
    private int mournLeft;
    @Nullable private Player fleeing;
    /** Whom it stares at, frozen on its perch, before it bolts, and for how much longer. */
    @Nullable private Player startledBy;
    private int startled;
    /** Who fed it last: while it is calm it keeps near them. */
    @Nullable private java.util.UUID friend;
    /** Game time before which it does not look for a spot beside them again (there was none), nor pounce again. */
    private long friendAgain, pounceAgain;
    /** Ticks this nap has lasted, and that it has sat awake since it came down or woke. */
    private int napped, awake;
    /** What it pounces at, and how long it still sits after. */
    @Nullable private net.minecraft.world.entity.LivingEntity toy;
    private int sitLeft;
    /** Where it is walking to, and for how long it has been; the clip it means to play there ({@code alive/antic/GreatPastimes}). */
    @Nullable private io.github.rowena151.endoverhaul.alive.antic.Spot.Place errand;
    private String errandFor = "";
    private int errandTicks, falling;
    private boolean arrived;
    /** A hop up on to something, or down off it: from, to, and how far into it. */
    @Nullable private Vec3 hopFrom, hopTo;
    private int hop;

    public YoungDragon(EntityType<? extends YoungDragon> type, Level level) {
        super(type, level);
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(YoungDragonConfig.health());
        setHealth(getMaxHealth());
        xpReward = YoungDragonConfig.xp();
        setPersistenceRequired();
        // The type is the Eyrie dragon's 16 x 6.4 box; the entity starts with it and SCALE never changes on the server,
        // so without this a young dragon kept that whole box (it could not fit between islands or land on its own).
        refreshDimensions();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FLYING_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(MODE, GLIDE_MODE);
        b.define(MANNER, EASY);
        b.define(VEIL, false);
        b.define(WATCHING, io.github.rowena151.endoverhaul.dragon.Gaze.NOTHING);
        b.define(SCALE, (float) YoungDragonConfig.renderScale());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SCALE.equals(key)) refreshDimensions();
        if ((MODE.equals(key) || MANNER.equals(key)) && level().isClientSide) turnedTo(mode(), manner());
    }

    /** Its size as a share of the Eyrie dragon (its model and its box). */
    public float renderScale() {
        return entityData.get(SCALE);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        // the type is the Eyrie dragon's body box (16 x 6.4), drawn at its scale
        float s = entityData == null ? (float) YoungDragonConfig.renderScale() : renderScale();
        return super.getDefaultDimensions(pose).scale(s);
    }

    /** Whether it is a Veilwing's young: its down is of the sky, and it lives there. */
    public boolean isVeil() {
        return entityData.get(VEIL);
    }

    @Override
    protected net.minecraft.network.chat.Component getTypeName() {
        return isVeil() ? net.minecraft.network.chat.Component.translatable("entity.endoverhaul.young_dragon.veilwing") : super.getTypeName();
    }

    /** A Veilwing's or (any other kind) a Ragwing's. */
    public void setBreed(io.github.rowena151.endoverhaul.home.HomeKind kind) {
        entityData.set(VEIL, kind == io.github.rowena151.endoverhaul.home.HomeKind.VEILWING);
    }

    /** The Brood Heart it was raised at, or null. */
    @Nullable
    public BlockPos heart() {
        return heart;
    }

    /** One raised at a nest stays in its world. */
    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return heart == null && super.canUsePortal(allowPassengers);
    }

    /** It is raised at the Brood Heart at {@code at}, and lives round it. */
    public void raise(BlockPos at) {
        heart = at.immutable();
        settle(at, 0);
    }

    public boolean isPerched() {
        return mode() == PERCH_MODE || manner() == CROUCHED;
    }

    public int mode() {
        return entityData.get(MODE);
    }

    private int manner() {
        return entityData.get(MANNER);
    }

    /** Curled up on its perch. */
    public boolean isAsleep() {
        return manner() == ASLEEP;
    }

    public long domainKey() {
        return domainKey;
    }

    @Nullable
    public BlockPos home() {
        return home;
    }

    /** Settles it on its island, as young dragon of domain {@code key} (0: none). */
    public void settle(BlockPos home, long key) {
        this.home = home.immutable();
        this.domainKey = key;
    }

    /** Its parent died (or its domain is gone): it scatters, flying off away from where it was, and is gone. */
    public void leave() {
        leave(null);
    }

    /** As {@link #leave()}; if its parent fell just now, {@code parentAt}, it first turns there and calls to it. */
    public void leave(@Nullable Vec3 parentAt) {
        if (mode() == LEAVE_MODE) return;
        mourned = parentAt;
        mournLeft = parentAt == null ? 0 : YoungDragonConfig.mournTicks();
        double a = random.nextDouble() * Math.PI * 2;
        leaveDir = new Vec3(Math.cos(a), 0, Math.sin(a));
        setMode(LEAVE_MODE, YoungDragonConfig.leaveTicks());
    }

    public boolean isLeaving() {
        return mode() == LEAVE_MODE;
    }

    private void setMode(int m, int length) {
        crouch = mode() == PERCH_MODE && m != PERCH_MODE && m != POUNCE_MODE ? CROUCH : 0;
        stay();
        if (m != PERCH_MODE) io.github.rowena151.endoverhaul.alive.antic.GreatPastimes.drop(this);
        napping = false;
        awake = 0;
        entityData.set(MODE, m);
        modeTicks = 0;
        modeLength = length;
        mannerNow();
    }

    /** Ticks from the start of its takeoff clip to its feet leaving the ground, and it shakes its rump before it pounces. */
    private static final int CROUCH = 6, WIGGLE = 16;
    /** Ticks it needs to get up from a nap before it can fly. */
    private static final int GETS_UP = 60;

    private void mannerNow() {
        entityData.set(MANNER, switch (mode()) {
            case PERCH_MODE -> startledBy != null ? STARTLED : napping ? ASLEEP : errand != null && !arrived && hopTo == null && errandTicks > 0 ? WALKS : EASY;
            case GLIDE_MODE -> falling > 0 ? FALLS : EASY;
            case POUNCE_MODE -> modeTicks < WIGGLE ? CROUCHED : EASY;
            case LEAVE_MODE -> mournLeft > 0 && mourned != null ? MOURNS : EASY;
            default -> EASY;
        });
    }

    // ---- flight ----

    /** It is always on the wing, or held on its perch: it never falls. (A getter: /summon and NBT reset the flag.) */
    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean isFlying() {
        return !isPerched();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos) {}

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
            calculateEntityAnimation(true);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server)) return;
        if (home == null) home = blockPosition();
        if (tickCount % 40 == 0 && mode() != LEAVE_MODE && !YoungDragons.belongs(server, this)) leave(YoungDragons.slainParent(server, this));
        if (crouch > 0) { // it leaves the ground with its first downstroke
            setDeltaMovement(--crouch > 0 ? Vec3.ZERO : new Vec3(0, 0.35, 0));
            return;
        }
        modeTicks++;
        act(server);
        io.github.rowena151.endoverhaul.alive.antic.GreatAntics.meet(this);
        mannerNow();
    }

    private void act(ServerLevel server) {
        if (mode() == LEAVE_MODE) {
            entityData.set(WATCHING, io.github.rowena151.endoverhaul.dragon.Gaze.NOTHING);
            if (mournLeft > 0 && mourned != null) {
                mourn();
                return;
            }
            steer(leaveDir.add(0, 0.25, 0).normalize().scale(YoungDragonConfig.fleeSpeed()), 0.1);
            if (modeTicks >= modeLength) {
                if (heart != null) io.github.rowena151.endoverhaul.home.BroodGifts.gone(server, this);
                discard();
            }
            return;
        }
        if (startled > 0) startled--;
        if (tickCount % 5 == 0) lookForPlayers();
        if (tickCount % 10 == 0) {
            // curious about everything; fleeing it looks where it goes
            net.minecraft.world.entity.Entity minds = io.github.rowena151.endoverhaul.alive.antic.GreatAntics.minds(this);
            net.minecraft.world.entity.Entity at = napping || busy() && minds == null ? gaze.fix(null) : minds != null ? gaze.fix(minds) : startledBy != null ? gaze.fix(startledBy) : mode() == POUNCE_MODE ? gaze.fix(toy)
                    : mode() == FLEE_MODE || YoungDragonConfig.watchDistance() <= 0 ? gaze.fix(null) : gaze.glance(this, YoungDragonConfig.watchDistance(), 10);
            entityData.set(WATCHING, at == null ? io.github.rowena151.endoverhaul.dragon.Gaze.NOTHING : at.getId());
        }
        switch (mode()) {
            case FLEE_MODE -> flee();
            case LAND_MODE -> land();
            case PERCH_MODE -> perch(server);
            case POUNCE_MODE -> pounce();
            default -> glide();
        }
    }

    /** It rises a little, hangs there facing its slain parent, and calls to it: no one answers. */
    private void mourn() {
        modeTicks = 0; // it has not left yet
        setDeltaMovement(getDeltaMovement().scale(0.85).add(0, onGround() ? 0.06 : 0.003, 0));
        Vec3 to = mourned.subtract(position());
        faceTo(to, 10);
        int gone = YoungDragonConfig.mournTicks() - mournLeft--;
        if (gone % 45 == 15) {
            playAction("call");
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_AMBIENT.get(), 3.0F, gone < 45 ? 1.15F : 0.9F);
        }
    }

    /**
     * A player within {@code youngDragons.fleeDistance} sends it off the other way (off its perch, too), unless it is
     * calm (fed) or the player creeps up crouching with its food in hand. One who sneaks it notices later. On its perch it
     * first freezes and stares, unless they are nearly upon it.
     */
    private void lookForPlayers() {
        int r = YoungDragonConfig.fleeDistance();
        if (r <= 0 || isCalm()) {
            startledBy = null;
            return;
        }
        Player p = level().getNearestPlayer(getX(), getY(), getZ(), r, e -> e instanceof Player pl && !pl.isSpectator() && !offering(pl)
                && (!pl.isShiftKeyDown() || pl.distanceTo(this) <= r * io.github.rowena151.endoverhaul.config.DragonMoodConfig.SNEAK.get()));
        if (p == null) {
            startledBy = null;
            return;
        }
        if (mode() == PERCH_MODE && YoungDragonConfig.startleTicks() > 0 && p.distanceTo(this) > r * 0.5) {
            if (startledBy == null) {
                startledBy = p;
                stay();
                io.github.rowena151.endoverhaul.alive.antic.GreatPastimes.drop(this);
                napping = false;
                startled = YoungDragonConfig.startleTicks();
                playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_AMBIENT.get(), 0.8F, 1.4F);
            }
            if (startled > 0) return;
        }
        fleeFrom(p);
    }

    /** A player crouching with its food in either hand: it lets them come. */
    public static boolean offering(Player p) {
        return p.isShiftKeyDown() && holdsFood(p);
    }

    private static boolean holdsFood(Player p) {
        return p.getMainHandItem().is(FOOD) || p.getOffhandItem().is(FOOD);
    }

    @Override
    protected net.minecraft.world.entity.ai.control.BodyRotationControl createBodyControl() {
        return io.github.rowena151.endoverhaul.dragon.Gaze.body(this);
    }

    /** What it looks at, or null (both sides). */
    @Nullable
    public net.minecraft.world.entity.Entity watching() {
        return level().getEntity(entityData.get(WATCHING));
    }

    /** Whether it was fed lately and flees no one. */
    public boolean isCalm() {
        return level().getGameTime() < calmUntil;
    }

    /** The game time its next feed sheds a membrane from. */
    public long shedReadyAt() {
        return shedReadyAt;
    }

    /**
     * Fed its food by hand: it eats, stays calm (and on its perch) a while, and sheds a Wing Membrane if it has not
     * lately. The stack is used up unless the player is in creative.
     */
    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        net.minecraft.world.item.ItemStack held = player.getItemInHand(hand);
        if (!held.is(FOOD) || mode() == LEAVE_MODE || !isAlive()) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel server) feed(server, player, held);
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Eats one of {@code food} from {@code by}; true if it shed a membrane. Public for tests. */
    public boolean feed(ServerLevel server, Player by, net.minecraft.world.item.ItemStack food) {
        stay();
        io.github.rowena151.endoverhaul.alive.antic.GreatPastimes.drop(this);
        food.consume(1, by);
        long now = server.getGameTime();
        calmUntil = now + YoungDragonConfig.fedCalmTicks();
        napping = false;
        begAgain = YoungDragonConfig.begEvery();
        if (isPerched()) playAction("eat");
        fleeing = null;
        friend = by.getUUID();
        friendAgain = 0;
        if (home == null) home = blockPosition();
        if (mode() == FLEE_MODE) startGlide();
        else if (mode() == PERCH_MODE) modeLength = Math.max(modeLength, modeTicks + YoungDragonConfig.fedCalmTicks());
        else if (mode() == POUNCE_MODE) sitLeft = Math.max(sitLeft, YoungDragonConfig.fedCalmTicks());
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_EAT.get(), 0.8F, 1.0F);
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 3, 0.4, 0.2, 0.4, 0.0);
        io.github.rowena151.endoverhaul.ModAdvancements.moment(by, io.github.rowena151.endoverhaul.advancement.Moment.YOUNG_DRAGON_FED);
        if (now < shedReadyAt) return false;
        shedReadyAt = now + YoungDragonConfig.fedShedTicks();
        var item = new net.minecraft.world.entity.item.ItemEntity(server, getX(), getY() + getBbHeight() * 0.5, getZ(),
                new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.WING_MEMBRANE.get()));
        item.setDefaultPickUpDelay();
        server.addFreshEntity(item);
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.DRAGON_BREATH, getX(), getY() + getBbHeight() * 0.5, getZ(), 12, 0.4, 0.3, 0.4, 0.01);
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_FLAP.get(), 0.8F, 1.0F);
        return true;
    }

    /** Flees {@code p} for a few seconds. */
    public void fleeFrom(Player p) {
        fleeing = p;
        startledBy = null;
        if (mode() != FLEE_MODE) setMode(FLEE_MODE, 60);
        else modeTicks = 0;
    }

    private void flee() {
        Player p = fleeing;
        if (p == null || !p.isAlive() || modeTicks >= modeLength) {
            fleeing = null;
            startGlide();
            return;
        }
        Vec3 away = position().subtract(p.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 1.0e-4) away = new Vec3(1, 0, 0);
        Vec3 want = away.normalize().add(0, 0.35, 0);
        // never strays past its roam: it bends back toward its island
        double roam = YoungDragonConfig.roamRadius();
        Vec3 h = Vec3.atBottomCenterOf(home);
        double out = Math.hypot(getX() - h.x, getZ() - h.z);
        if (out > roam * 0.7) want = want.add(h.subtract(position()).multiply(1, 0, 1).normalize().scale((out - roam * 0.7) / (roam * 0.3)));
        double ceiling = groundY(home) + YoungDragonConfig.glideHeightMax() + 24;
        if (getY() > ceiling) want = new Vec3(want.x, -0.1, want.z);
        steer(want.normalize().scale(YoungDragonConfig.fleeSpeed()), 0.2);
    }

    /** Frozen on its perch, staring at someone. */
    public boolean isStartled() {
        return startledBy != null;
    }

    private void startGlide() {
        glideHeight = YoungDragonConfig.glideHeightMin() + random.nextDouble() * (YoungDragonConfig.glideHeightMax() - YoungDragonConfig.glideHeightMin());
        circleAngle = Math.atan2(getZ() - home.getZ() - 0.5, getX() - home.getX() - 0.5);
        setMode(GLIDE_MODE, between(YoungDragonConfig.glideMin(), YoungDragonConfig.glideMax()));
    }

    private int between(int lo, int hi) {
        return lo + random.nextInt(Math.max(1, hi - lo + 1));
    }

    private void glide() {
        if (falling > 0) {
            fall();
            return;
        }
        if (glideHeight < 0 || modeLength == 0) {
            startGlide();
            return;
        }
        if (modeTicks > 60 && landByFriend() || modeTicks >= modeLength && pickPerch()) return;
        double r = YoungDragonConfig.circleRadius(), speed = YoungDragonConfig.speed();
        circleAngle += speed / r;
        double tx = home.getX() + 0.5 + Math.cos(circleAngle) * r, tz = home.getZ() + 0.5 + Math.sin(circleAngle) * r;
        double ty = groundY(home) + glideHeight;
        Vec3 to = new Vec3(tx - getX(), (ty - getY()) * 0.5, tz - getZ());
        steer(to.lengthSqr() < 1.0e-4 ? Vec3.ZERO : to.normalize().scale(speed), 0.08);
    }

    /** A spot on its island's ground near its home to sit on; false if there is none loaded. */
    private boolean pickPerch() {
        if (landNear(home, null)) return true;
        modeTicks = 0;
        return false;
    }

    /** Lands within {@link #REACH} blocks of {@code about} (beside {@code by}, if given: level with them, and not on them). */
    private boolean landNear(BlockPos about, @Nullable Player by) {
        for (int i = 0; i < 24; i++) {
            // one raised at a nest rests by it, not on the land under its island; another's home may be a treetop
            double rise = by != null ? 6 : heart != null ? SAME_ISLAND : Double.MAX_VALUE;
            Vec3 at = openSpot(about.getX() + random.nextInt(2 * REACH + 1) - REACH, about.getZ() + random.nextInt(2 * REACH + 1) - REACH,
                    by != null ? by.getY() : about.getY(), rise);
            if (at == null || by != null && Math.hypot(at.x - by.getX(), at.z - by.getZ()) < getBbWidth()) continue;
            perchSpot = at;
            setMode(LAND_MODE, 400);
            return true;
        }
        return false;
    }

    /**
     * Where one that comes out of the egg at {@code about} has room for its whole body: the nearest open ground, or the air
     * right over it. Set down among a nest's boughs it would never get out of them.
     */
    public Vec3 roomBy(BlockPos about) {
        Vec3 best = null, from = Vec3.atBottomCenterOf(about);
        for (int x = -REACH; x <= REACH; x++)
            for (int z = -REACH; z <= REACH; z++) {
                Vec3 at = openSpot(about.getX() + x, about.getZ() + z, about.getY(), SAME_ISLAND);
                if (at != null && (best == null || at.distanceToSqr(from) < best.distanceToSqr(from))) best = at;
            }
        if (best != null) return best;
        double top = from.y;
        for (int x = -REACH; x <= REACH; x++) for (int z = -REACH; z <= REACH; z++) top = Math.max(top, surface(from.add(x, 0, z)));
        return new Vec3(from.x, top + 1, from.z); // it takes wing from there
    }

    /** How far over or under its home the ground still counts as its island's, not as land far below the edge. */
    private static final int SAME_ISLAND = 12;
    /** How far from its home it comes down, in blocks along each axis. */
    private static final int REACH = 8;

    /** The ground at {@code x}, {@code z}, at most {@code rise} over or under {@code height}; null if it can't sit there. */
    @Nullable
    private Vec3 openSpot(int x, int z, double height, double rise) {
        if (!level().hasChunk(x >> 4, z >> 4)) return null;
        int y = ground(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= level().getMinBuildHeight() + 5 || Math.abs(y - height) > rise) return null;
        Vec3 at = new Vec3(x + 0.5, y, z + 0.5);
        return openAbove(at) ? at : null;
    }

    /** How far over the ground (and whoever stands on it) it comes in to land. */
    private static final double APPROACH = 3;
    /** How many blocks of its way it looks at, and for how long it backs out from under a roof it bumped into. */
    private static final int LOOK_AHEAD = 6, BACK_OUT = 20;
    private int backOut;

    /** It comes in over whatever lies between, and only right above its spot goes down. */
    private void land() {
        if (perchSpot == null || modeTicks >= modeLength) {
            startGlide();
            return;
        }
        Vec3 to = perchSpot.subtract(position());
        // down to its spot, or as near as the ground lets it
        if (to.lengthSqr() < 0.1 || to.lengthSqr() < 2.0 && (verticalCollisionBelow || horizontalCollision)) {
            moveTo(perchSpot.x, perchSpot.y, perchSpot.z, getYRot(), 0);
            setDeltaMovement(Vec3.ZERO);
            setMode(PERCH_MODE, between(YoungDragonConfig.perchMin(), YoungDragonConfig.perchMax()));
            return;
        }
        // something under a wing or a foot holds it up right over its spot: it sits there
        if (verticalCollisionBelow && to.horizontalDistance() < 0.75 && Math.abs(to.y) < 2.1) {
            sit(between(YoungDragonConfig.perchMin(), YoungDragonConfig.perchMax()));
            return;
        }
        double speed = YoungDragonConfig.speed() * Math.min(1, 0.3 + to.length() / 16);
        double flat = to.horizontalDistance();
        if (flat > 0.75) {
            // each block of the way as wide as its body, so not even a thin wall or a trunk at its wing is missed: slantwise it is its corners that reach farthest
            Vec3 on = to.multiply(1, 0, 1).scale(1 / flat), side = new Vec3(-on.z, 0, on.x);
            double half = getBbWidth() / 2 * (Math.abs(on.x) + Math.abs(on.z));
            int steps = Mth.ceil(half);
            double over = perchSpot.y;
            for (int i = 0; i <= LOOK_AHEAD && i < flat + 1; i++)
                for (int w = -steps; w <= steps; w++) over = Math.max(over, inTheWay(position().add(on.scale(i)).add(side.scale(half * w / steps)), over));
            double climb = over + APPROACH - getY();
            if (climb > 1 && verticalCollision && !verticalCollisionBelow) backOut = BACK_OUT;
            // up before on: it must be over what is in its way by the time it gets there
            double go = backOut > 0 ? -2 : climb > 0 ? Math.min(flat, Math.max(1, climb)) : flat;
            if (backOut > 0) backOut--;
            to = new Vec3(on.x * go, climb, on.z * go);
        }
        steer(to.normalize().scale(speed), 0.12);
    }

    /**
     * What it must get over at {@code at}, if that is higher than {@code low}: the ground, but not an island or a bough that
     * hangs over its head with room under it. Taken for ground, that had it climb up against the underside and stay there.
     */
    private double inTheWay(Vec3 at, double low) {
        double top = surface(at);
        if (top <= at.y || top <= low) return top;
        var p = BlockPos.containing(at).mutable();
        for (int y = Mth.floor(at.y + getBbHeight()); y >= Mth.floor(low); y--)
            if (level().getBlockState(p.setY(y)).blocksMotion()) return y >= Mth.floor(at.y) ? top : y + 1;
        return low;
    }

    /** The top of the ground at {@code at}, or far down where there is none (or it is not loaded). */
    private double surface(Vec3 at) {
        BlockPos b = BlockPos.containing(at);
        return level().hasChunk(b.getX() >> 4, b.getZ() >> 4)
                ? ground(Heightmap.Types.MOTION_BLOCKING, b.getX(), b.getZ()) : level().getMinBuildHeight();
    }

    /**
     * Whether it can come straight down onto {@code at}: nothing round it as far as its wide body reaches stands higher than
     * a step, or it would hang on that brink, or on the crown of a tree over its spot.
     */
    private boolean openAbove(Vec3 at) {
        var box = getDimensions(getPose()).makeBoundingBox(at).inflate(0.1, 0, 0.1);
        for (int x = Mth.floor(box.minX); x <= Mth.floor(box.maxX); x++)
            for (int z = Mth.floor(box.minZ); z <= Mth.floor(box.maxZ); z++) if (surface(new Vec3(x + 0.5, at.y, z + 0.5)) > at.y + 1) return false;
        return true;
    }

    /** Whether it can sit at {@code at} with its head free: a step under it is no matter, a wall is. */
    private boolean fits(Vec3 at) {
        return level().noCollision(this, getDimensions(getPose()).makeBoundingBox(at).deflate(0.2, 0, 0.2).setMinY(at.y + 1.0));
    }

    /** While it is calm it comes down beside whoever fed it, if they are about its island and there is room. */
    private boolean landByFriend() {
        long now = level().getGameTime();
        if (now < friendAgain) return false;
        Player p = leftBehind();
        if (p != null && landNear(p.blockPosition(), p)) return true;
        friendAgain = now + 100;
        return false;
    }

    /** Who fed it, once they have walked off without leaving its island. */
    @Nullable
    private Player leftBehind() {
        if (!isCalm() || friend == null || home == null) return null;
        Player p = level().getPlayerByUUID(friend);
        return p != null && p.isAlive() && !p.isSpectator() && distanceTo(p) > 18
                && p.position().distanceTo(Vec3.atBottomCenterOf(home)) <= YoungDragonConfig.roamRadius() ? p : null;
    }

    /** Sits it down where it is for {@code ticks}. Public for tests and films. */
    public void sit(int ticks) {
        perchSpot = position();
        setDeltaMovement(Vec3.ZERO);
        setMode(PERCH_MODE, ticks);
    }

    // ---- at play ----

    /** Pounces at something small near its perch, if there is any. Public for tests. */
    public boolean goPounce(ServerLevel server) {
        double r = YoungDragonConfig.pounceRange();
        var near = server.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, getBoundingBox().inflate(r, 3, r), e -> isToy(e) && hasLineOfSight(e));
        if (near.isEmpty()) return false;
        pounceAt(near.get(random.nextInt(near.size())));
        return true;
    }

    private boolean isToy(net.minecraft.world.entity.LivingEntity e) {
        return e != this && e.isAlive() && !(e instanceof Player) && !(e instanceof net.minecraft.world.entity.monster.Enemy) && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand)
                && !e.isPassenger() && !e.hasCustomName() && !(e instanceof Mob m && m.isLeashed()) && !(e instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame())
                && !(e instanceof net.minecraft.world.entity.npc.AbstractVillager) && e.onGround() && !e.isInWater()
                && e.position().distanceTo(Vec3.atBottomCenterOf(home)) <= YoungDragonConfig.roamRadius() * 0.7 && e.getBbWidth() <= 1.2 && e.getBbHeight() <= 1.2 && distanceTo(e) > 2;
    }

    /** Leaps at {@code e}, in play. Public for tests. */
    public void pounceAt(net.minecraft.world.entity.LivingEntity e) {
        toy = e;
        sitLeft = Math.max(100, modeLength - modeTicks);
        pounceAgain = level().getGameTime() + YoungDragonConfig.pounceEvery();
        setMode(POUNCE_MODE, 40 + WIGGLE);
        playAction("wiggle");
    }

    /** Up off its feet and down where the creature is: that takes fright and runs, unhurt, and it sits where it came down. */
    private void pounce() {
        var e = toy;
        boolean gone = e == null || !e.isAlive() || e.level() != level();
        Vec3 to = gone ? getForward() : e.position().subtract(position()); // nothing there any more: it leaps all the same
        if (modeTicks < WIGGLE) { // low in front, high behind, and it cannot keep that still
            setDeltaMovement(Vec3.ZERO);
            faceTo(to, 14);
            return;
        }
        if (modeTicks == WIGGLE) {
            playAction("pounce");
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_FLAP.get(), 0.8F, 1.3F);
        }
        if (modeTicks < WIGGLE + 6) {
            steer(to.multiply(1, 0, 1).normalize().scale(0.35).add(0, 0.4, 0), 0.4);
            return;
        }
        if (!gone && modeTicks < modeLength && to.lengthSqr() > 2.5 && !(onGround() && modeTicks > WIGGLE + 10)) {
            steer(to.normalize().scale(0.6), 0.3);
            return;
        }
        if (gone && modeTicks < modeLength && !onGround()) {
            steer(new Vec3(0, -0.5, 0), 0.3);
            return;
        }
        toy = null;
        if (!gone && to.lengthSqr() < 16 && e instanceof PathfinderMob m) {
            Vec3 away = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(m, 10, 4, position());
            if (away != null) m.getNavigation().moveTo(away.x, away.y, away.z, 1.5);
        }
        // the ground right under it, be there a canopy over it or not
        var ground = level().clip(new net.minecraft.world.level.ClipContext(position().add(0, 1.5, 0), position().add(0, -4, 0),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.ANY, this));
        if (ground.getType() == net.minecraft.world.phys.HitResult.Type.MISS || !level().getFluidState(ground.getBlockPos()).isEmpty() || !fits(ground.getLocation())) {
            startGlide(); // it came down over the edge, or against a wall
            return;
        }
        double y = ground.getLocation().y;
        perchSpot = new Vec3(getX(), y, getZ());
        moveTo(perchSpot.x, perchSpot.y, perchSpot.z, getYRot(), 0);
        setDeltaMovement(Vec3.ZERO);
        setMode(PERCH_MODE, sitLeft);
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_AMBIENT.get(), 1.0F, 1.3F);
    }

    private void perch(ServerLevel server) {
        setDeltaMovement(Vec3.ZERO);
        nap();
        if (napping) return;
        awake++;
        begAgain--;
        if (busy()) {
            if (offeredBy() != null) stay();
            if (errand != null) walk();
            if (perchSpot != null && distanceToSqr(perchSpot) > 0.25) moveTo(perchSpot.x, perchSpot.y, perchSpot.z, getYRot(), 0);
            return;
        }
        if (begAgain <= 0 && startledBy == null && modeTicks % 10 == 0) beg();
        if (startledBy == null && modeTicks % 20 == 10 && level().getGameTime() >= pounceAgain && random.nextDouble() < YoungDragonConfig.pounceChance() && goPounce(server)) return;
        if (modeTicks > 60 && awake > GETS_UP && landByFriend()) return;
        if (perchSpot != null && distanceToSqr(perchSpot) > 0.25) moveTo(perchSpot.x, perchSpot.y, perchSpot.z, getYRot(), 0);
        if (modeTicks >= modeLength) {
            startGlide();
        }
    }

    /** Left alone, or beside one it trusts, it curls up now and then, and is up again before it has to fly. */
    private void nap() {
        if (!napping && (busy() || io.github.rowena151.endoverhaul.alive.antic.GreatAntics.minds(this) != null)) { // at play with somebody: wide awake
            awake = 0;
            return;
        }
        if (napping) {
            napped++;
            if (modeTicks >= modeLength - GETS_UP || napped >= YoungDragonConfig.napTicks() || modeTicks % 10 == 0 && wanted()) napping = false;
        } else if (startledBy == null && awake >= YoungDragonConfig.napAfter() && modeTicks % 20 == 0 && modeLength - modeTicks > 3 * GETS_UP
                && random.nextDouble() < YoungDragonConfig.napChance() && !wanted()) napNow();
    }

    /** Something is better than sleep or play: its food held out, or whoever fed it walking off. */
    private boolean wanted() {
        return offeredBy() != null || leftBehind() != null;
    }

    /** Curls up where it sits. Public for tests and films. */
    public void napNow() {
        if (mode() != PERCH_MODE) return;
        napping = true;
        napped = 0;
        awake = 0;
        mannerNow();
    }

    /** Who near it holds its food out, if anyone. */
    @Nullable
    private Player offeredBy() {
        return level().getNearestPlayer(getX(), getY(), getZ(), YoungDragonConfig.begRange(), e -> e instanceof Player pl && !pl.isSpectator() && (offering(pl) || isCalm() && holdsFood(pl)));
    }

    /** Its food in reach: mouth open, wings shivering, until it gets it. */
    private void beg() {
        if (offeredBy() == null) return;
        begAgain = YoungDragonConfig.begEvery();
        playAction("beg");
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_AMBIENT.get(), 1.0F, 1.35F);
    }

    // ---- about its own business ----

    /** At something of its own, or on the way to it. */
    private boolean busy() {
        return errand != null || io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(this) != null;
    }

    /** Whether it has {@code ticks} left on its perch, and nothing on its mind but {@code clip}. */
    public boolean leisure(String clip, int ticks) {
        return mode() == PERCH_MODE && !napping && startledBy == null && modeTicks > LANDS && modeLength - modeTicks > ticks && !wanted() && (errand == null || errandFor.equals(clip));
    }

    /** Sends it on foot to {@code at}, to do {@code clip} there. */
    public void sendTo(io.github.rowena151.endoverhaul.alive.antic.Spot.Place at, String clip) {
        errand = at;
        errandFor = clip;
        errandTicks = 0;
        arrived = false;
    }

    /** The place it was sent to for {@code clip}, once it stands there (asked for once); null before. */
    @Nullable
    public io.github.rowena151.endoverhaul.alive.antic.Spot.Place cameFor(String clip) {
        var at = errand;
        if (at == null || !arrived || !errandFor.equals(clip)) return null;
        stay();
        return at;
    }

    /** Whether it is on its way somewhere. */
    public boolean isOut() {
        return errand != null;
    }

    private void stay() {
        errand = null;
        arrived = false;
        if (hopTo != null) perchSpot = hopTo; // it lands it all the same
        hopFrom = hopTo = null;
    }

    /** Blocks a tick on foot, and ticks after which it gives up. */
    private static final double WADDLE = 0.042;
    private static final int GIVES_UP = 260, HOP = 9;

    /** On foot, a waddle at a time: it turns first, hops what is a block high, and comes round to what it came for. */
    private void walk() {
        if (hopTo != null) {
            float u = ++hop / (float) HOP;
            Vec3 at = hopFrom.lerp(hopTo, Math.min(1, u)).add(0, 0.45 * 4 * u * (1 - u), 0);
            if (u >= 1) {
                at = hopTo;
                hopFrom = hopTo = null;
            }
            setPos(at);
            perchSpot = at;
            return;
        }
        if (++errandTicks > GIVES_UP + (arrived ? 40 : 0) || errand.other() != null && !errand.other().isAlive()) {
            stay();
            return;
        }
        Vec3 to = errand.stand().subtract(position());
        double far = to.horizontalDistance();
        if (far < 0.06) {
            Vec3 look = (errand.other() == null ? errand.look() : errand.other().position()).subtract(position());
            float off = Math.abs(Mth.wrapDegrees((float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90 - getYRot()));
            if (off > 6 && look.horizontalDistanceSqr() > 0.01) faceTo(look, 9);
            else if (!arrived) {
                arrived = true;
                errandTicks = GIVES_UP;
                io.github.rowena151.endoverhaul.alive.antic.Pastimes.ask(this, errandFor);
            }
            return;
        }
        faceTo(to, 10);
        float off = Math.abs(Mth.wrapDegrees((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90 - getYRot()));
        if (off > 35 && far > 0.3) return; // round first
        Vec3 way = to.multiply(1, 0, 1).scale(1 / far), next = position().add(way.scale(Math.min(far, WADDLE)));
        double here = footing(next), ahead = footing(position().add(way.scale(Math.min(far, 0.85))));
        double step = Double.isNaN(ahead) ? Double.NaN : ahead - getY();
        if (Math.abs(step) > 0.4 && Math.abs(step) < 1.3) {
            hopFrom = position();
            hopTo = new Vec3(getX() + way.x * Math.min(far, 0.95), ahead, getZ() + way.z * Math.min(far, 0.95));
            hop = 0;
            playAction("hop_up");
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_FLAP.get(), 0.4F, 1.5F);
            return;
        }
        if (Double.isNaN(here) || Double.isNaN(ahead) || Math.abs(step) >= 1.3) {
            stay(); // no way on
            return;
        }
        setPos(next.x, getY() + Mth.clamp(here - getY(), -0.12, 0.12), next.z);
        perchSpot = position();
    }

    /** The top of what it would stand on at {@code at}, a block up or down; not a number where there is nothing, or a wall. */
    private double footing(Vec3 at) {
        BlockPos p = io.github.rowena151.endoverhaul.alive.antic.Spot.floor(level(), BlockPos.containing(at.x, at.y + 0.3, at.z), 1);
        if (p == null) return Double.NaN;
        return p.getY() - 1 + Math.min(1, level().getBlockState(p.below()).getCollisionShape(level(), p.below()).max(net.minecraft.core.Direction.Axis.Y));
    }

    /** Off the brink it stands on, before it meant to: it drops, wings anyhow, catches itself, and is soon back. */
    public void slipOff(Vec3 way) {
        startGlide();
        crouch = 0;
        falling = FALL;
        modeLength = 100;
        glideHeight = Math.max(3, YoungDragonConfig.glideHeightMin() * 0.5);
        setDeltaMovement(way.x * 0.16, 0.02, way.z * 0.16);
        mannerNow();
        playAction("flail_play");
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_AMBIENT.get(), 1.0F, 1.6F);
    }

    /** Ticks from its foot slipping to its wings having it again. */
    private static final int FALL = 26;

    private void fall() {
        falling--;
        Vec3 v = getDeltaMovement();
        // down like a stone, then its wings open and it swoops out of it
        if (falling > 12 && !verticalCollisionBelow) setDeltaMovement(v.x * 0.97, v.y - 0.035, v.z * 0.97);
        else setDeltaMovement(v.x * 0.99, v.y * 0.72 + 0.09, v.z * 0.99);
        if (falling == 11) playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_FLAP.get(), 1.0F, 1.1F);
    }

    /** Turns on the spot, {@code by} degrees. */
    public void spin(float by) {
        setYRot(getYRot() + by);
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    /** Turns on the spot. */
    private void faceTo(Vec3 to, float most) {
        if (to.horizontalDistanceSqr() < 1.0e-4) return;
        setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, most));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    /** The top of the ground it lives on: a Ragwing's is the End's surface, never a sky island over it; a Veilwing's nest lies on such an island. */
    private int ground(Heightmap.Types type, int x, int z) {
        boolean sky = isVeil() || home != null && home.getY() > io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling();
        return sky ? level().getHeight(type, x, z) : io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level(), type, x, z);
    }

    private double groundY(BlockPos at) {
        if (!level().hasChunk(at.getX() >> 4, at.getZ() >> 4)) return getY() - glideHeight;
        int y = ground(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
        return y <= level().getMinBuildHeight() + 5 ? at.getY() : y;
    }

    /** Eases its motion toward {@code want} and turns it to face where it goes. */
    private void steer(Vec3 want, double ease) {
        Vec3 v = getDeltaMovement().scale(1 - ease).add(want.scale(ease));
        setDeltaMovement(v);
        if (v.horizontalDistanceSqr() > 1.0e-4) {
            float yaw = (float) (Mth.atan2(v.z, v.x) * (180.0 / Math.PI)) - 90.0F;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 10.0F));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
    }

    // ---- never a fight ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) return false; // its wide box brushes many a rock
        boolean hurt = super.hurt(source, amount);
        if (hurt) mournLeft = 0; // it does not hang there to be killed
        // only a hurt that landed calls the parent (not every swing in its invulnerable ticks)
        // any attack counts, not only a player's own (dragonCombat): a blast or a dispenser's arrow is blamed on the nearest player
        Player p = !hurt || level().isClientSide ? null : source.getEntity() instanceof Player pl && !(pl instanceof net.neoforged.neoforge.common.util.FakePlayer) ? pl
                : io.github.rowena151.endoverhaul.config.DragonCombatConfig.anyDamageProvokes()
                        && io.github.rowena151.endoverhaul.dragon.DragonCombat.isAttack(source, this)
                        ? io.github.rowena151.endoverhaul.dragon.DragonCombat.blame(source, this, io.github.rowena151.endoverhaul.config.DragonCombatConfig.blameRange())
                        : null;
        if (p != null) {
            YoungDragons.onHurt((ServerLevel) level(), this, p);
            calmUntil = 0; // a hurt undoes any trust a meal bought
            if (mode() != LEAVE_MODE && isAlive()) fleeFrom(p);
        }
        if (hurt && !level().isClientSide) {
            napping = false; // whatever hurt it, it does not sleep through it
            mannerNow();
            playAction("hurt");
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel server) YoungDragons.onKilled(server, this);
    }

    /** Ticks it lies dying: its wings fold round it as it goes down. */
    private static final int DEATH_TICKS = 52;

    @Override
    protected void tickDeath() {
        if (!level().isClientSide) setDeltaMovement(getDeltaMovement().scale(0.9).add(0, -0.03, 0));
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return !isAsleep() && (isPerched() || random.nextInt(3) == 0) ? io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_AMBIENT.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return (isVeil() ? 1.1F : 0.95F) + random.nextFloat() * 0.15F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    // ---- saving ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (domainKey != 0) tag.putLong("YoungDomain", domainKey);
        if (heart != null) tag.putLong("Heart", heart.asLong());
        if (isVeil()) tag.putBoolean("Veil", true);
        if (home != null) tag.putIntArray("Home", new int[] {home.getX(), home.getY(), home.getZ()});
        if (mode() == LEAVE_MODE) tag.putBoolean("Leaving", true);
        if (calmUntil != 0) tag.putLong("CalmUntil", calmUntil);
        if (friend != null && isCalm()) tag.putUUID("FedBy", friend);
        if (shedReadyAt != 0) tag.putLong("ShedReadyAt", shedReadyAt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        domainKey = tag.getLong("YoungDomain");
        heart = tag.contains("Heart") ? BlockPos.of(tag.getLong("Heart")) : null;
        entityData.set(VEIL, tag.getBoolean("Veil"));
        int[] h = tag.getIntArray("Home");
        if (h.length == 3) home = new BlockPos(h[0], h[1], h[2]);
        if (tag.getBoolean("Leaving")) leave();
        calmUntil = tag.getLong("CalmUntil");
        if (tag.hasUUID("FedBy")) friend = tag.getUUID("FedBy");
        shedReadyAt = tag.getLong("ShedReadyAt");
    }

    // ---- animation ----

    /** Client: how far the model is lowered in flight (the flight clips lift the body), eased. Model blocks. */
    private float drop, dropO, yawO, turn, turnO;
    /** How far that is once it flies: its body hangs level with its box. */
    public static final float DROP = 2.0F;

    public float renderDrop(float partialTick) {
        return Mth.lerp(partialTick, dropO, drop);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        if (!isDeadOrDying()) io.github.rowena151.endoverhaul.dragon.Gaze.turn(this, entityData.get(WATCHING), yBodyRot, isPerched() ? position().add(0, io.github.rowena151.endoverhaul.dragon.Gaze.STANDING * renderScale(), 0) : getEyePosition());
        calls.tick();
        since++;
        mannerSince++;
        flaring = mode() == LAND_MODE && (flaring || Math.sqrt(Mth.square(getX() - xo) + Mth.square(getZ() - zo)) < 0.12);
        dropO = drop;
        turnO = turn;
        String pose = Anims.tourPose(this);
        boolean standing = !isDeadOrDying() && (isPerched() || stance() == DragonMotion.Stance.TAKEOFF && since < CROUCH) || pose != null && standing(pose);
        drop += ((standing ? 0.0F : DROP) - drop) * (standing ? 0.3F : 0.2F);
        float swing = tickCount < 2 ? 0 : Mth.wrapDegrees(getYRot() - yawO);
        yawO = getYRot();
        turn += (swing - turn) * 0.4F;
    }

    /** Whether a clip held for the tour stands on the ground. */
    private static boolean standing(String clip) {
        return !List.of("fly", "fly_tired", "hover", "glide", "dive", "death").contains(clip.split("\\+")[0]);
    }

    /** Client: one-shots not yet drawn. */
    private final MotionCalls calls = new MotionCalls();
    /** Client: its mode and manner, the ones before, ticks since they changed, and whether it is braking to land. */
    private int modeWas = -1, modeBefore = -1, since, mannerWas = -1, mannerBefore = -1, mannerSince;
    private boolean flaring;
    /** Ticks its clips take to land, to spring up and to wake. */
    private static final int LANDS = 34, RISES = 23, WAKES = 52;

    public java.util.Queue<String> motionCalls() {
        return calls.waiting();
    }

    private void call(String move) {
        calls.add(move, random.nextBoolean());
    }

    /** Client: its mode or manner has just come from the server (at once, or its next frame would show the new one as if nothing led to it). */
    private void turnedTo(int mode, int manner) {
        if (mode != modeWas) {
            // on its way up it may turn to something else: it is still the same takeoff
            if (modeWas == PERCH_MODE || mode == PERCH_MODE || !takingOff(modeWas)) {
                modeBefore = modeWas;
                since = 0;
            }
            modeWas = mode;
        }
        if (manner != mannerWas) {
            mannerBefore = mannerWas;
            mannerWas = manner;
            mannerSince = 0;
        }
    }

    private boolean takingOff(int mode) {
        return modeBefore == PERCH_MODE && mode != PERCH_MODE && mode != POUNCE_MODE && since < RISES;
    }

    /** What it is doing, for its body to show (client). */
    public DragonMotion.Stance stance() {
        if (isDeadOrDying()) return DragonMotion.Stance.DEATH;
        int manner = manner();
        if (mode() == PERCH_MODE) {
            if (manner == STARTLED) return DragonMotion.Stance.ALERT;
            if (manner == ASLEEP) return DragonMotion.Stance.REST;
            if ((modeBefore == LAND_MODE || modeBefore == POUNCE_MODE) && since < LANDS) return DragonMotion.Stance.LAND;
            if (manner == WALKS) return DragonMotion.Stance.WALK;
            return mannerBefore == ASLEEP && mannerSince < WAKES ? DragonMotion.Stance.WAKE : DragonMotion.Stance.PERCH;
        }
        if (manner == CROUCHED) return DragonMotion.Stance.PERCH;
        if (manner == FALLS) return DragonMotion.Stance.HANG;
        if (takingOff(mode())) return DragonMotion.Stance.TAKEOFF;
        return manner == MOURNS || flaring ? DragonMotion.Stance.HANG : DragonMotion.Stance.FLY;
    }

    /** What its body shows this frame (client). */
    public DragonMotion.Now motion(float partial) {
        double x = getX() - xo, y = getY() - yo, z = getZ() - zo;
        return new DragonMotion.Now((tickCount % 96000 + partial) / 20F, getId() * 31 + 7, stance(), (float) Math.sqrt(x * x + z * z) * 20, (float) y * 20,
                isPerched() ? 0 : Mth.lerp(partial, turnO, turn) * 20, 0, 0, false, !isPerched(), (deathTime + partial) / 20F, Anims.tourPose(this));
    }

    private void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(Anims.ACTION, anim);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(MotionCalls.carrier(this, MODEL, this::call, ACTIONS));
        controllers.add(MotionCalls.manners(this, clip -> MODEL, this::call));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
