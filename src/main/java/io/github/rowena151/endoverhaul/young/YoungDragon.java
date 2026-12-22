package io.github.rowena151.endoverhaul.young;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.YoungDragonConfig;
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
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A young dragon (docs/20): wildlife at an old wild nest. It glides in circles over the island it settled on at the
 * rim of its parent's domain and now and then perches on it; it flees any player who comes near and never fights. A
 * player who creeps up crouching with a Grazer Flank in hand ({@link #FOOD}) does not startle it: fed, it stays calm and
 * on its perch for {@code youngDragons.fedCalmTicks} and, at most once in {@code fedShedTicks}, sheds a Wing Membrane
 * (the Dragonwing's renewable source that is not a kill). Killed it gives {@code youngDragons.xp} and its loot table (a
 * scale, rarely a membrane). Hurting it sends its parent after you ({@link YoungDragons#onHurt}). When its parent dies it
 * hangs in the air facing where it fell and calls to it, then flies off and is gone. Its small domain is the registry's ({@link io.github.rowena151.endoverhaul.domain.DomainRegistry.Young});
 * one from a spawn egg belongs to no domain and just lives where it was let go. To players it is the Eyas.
 */
public class YoungDragon extends PathfinderMob implements FlyingAnimal, io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    /** Its own model, clips and life layer, on the dragons' shared rig. */
    public static final String MODEL = "young_dragon";
    private static final RawAnimation GLIDE = Anims.loop(MODEL, "glide"), FLY = Anims.loop(MODEL, "fly"), HOVER = Anims.loop(MODEL, "hover"),
            DEATH = Anims.hold(MODEL, "death");
    private static final Anims.Idles PERCH = Anims.idles(MODEL, "perch_idle", "perch_breathe", "perch_look", "perch_wing_stretch", "perch_scratch", "perch_shake",
            "perch_practice", "perch_beg", "perch_nod");

    private static final EntityDataAccessor<Boolean> PERCHED = SynchedEntityData.defineId(YoungDragon.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(YoungDragon.class, EntityDataSerializers.FLOAT);

    /** The id of what it looks at (dragon/Gaze). */
    private static final EntityDataAccessor<Integer> WATCHING = SynchedEntityData.defineId(YoungDragon.class, EntityDataSerializers.INT);
    private final io.github.rowena151.endoverhaul.dragon.Gaze gaze = new io.github.rowena151.endoverhaul.dragon.Gaze();

    /** What it is doing (server). */
    public static final int GLIDE_MODE = 0, LAND_MODE = 1, PERCH_MODE = 2, FLEE_MODE = 3, LEAVE_MODE = 4;

    /** What a young dragon eats from a player's hand (Grazer Flank). */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> FOOD =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, io.github.rowena151.endoverhaul.EndOverhaul.id("young_dragon_food"));

    /** Server: game time until which it is calm (fed), and from which its next feed sheds a membrane. Saved. */
    private long calmUntil, shedReadyAt;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /** Server: its domain's key (0: none, a spawn egg's), its island, what it is doing and for how long. */
    private long domainKey;
    @Nullable private BlockPos home;
    private int mode = GLIDE_MODE, modeTicks, modeLength;
    private double circleAngle, glideHeight = -1;
    @Nullable private Vec3 perchSpot, leaveDir;
    /** Where its parent fell, and for how much longer it calls to it before it leaves. */
    @Nullable private Vec3 mourned;
    private int mournLeft;
    @Nullable private Player fleeing;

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
        b.define(PERCHED, false);
        b.define(WATCHING, io.github.rowena151.endoverhaul.dragon.Gaze.NOTHING);
        b.define(SCALE, (float) YoungDragonConfig.renderScale());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SCALE.equals(key)) refreshDimensions();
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

    public boolean isPerched() {
        return entityData.get(PERCHED);
    }

    public int mode() {
        return mode;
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
        if (mode == LEAVE_MODE) return;
        mourned = parentAt;
        mournLeft = parentAt == null ? 0 : YoungDragonConfig.mournTicks();
        double a = random.nextDouble() * Math.PI * 2;
        leaveDir = new Vec3(Math.cos(a), 0, Math.sin(a));
        setMode(LEAVE_MODE, YoungDragonConfig.leaveTicks());
    }

    public boolean isLeaving() {
        return mode == LEAVE_MODE;
    }

    private void setMode(int m, int length) {
        mode = m;
        modeTicks = 0;
        modeLength = length;
        entityData.set(PERCHED, m == PERCH_MODE);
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
        if (tickCount % 40 == 0 && mode != LEAVE_MODE && !YoungDragons.belongs(server, this)) leave(YoungDragons.slainParent(server, this));
        modeTicks++;
        if (mode == LEAVE_MODE) {
            entityData.set(WATCHING, io.github.rowena151.endoverhaul.dragon.Gaze.NOTHING);
            if (mournLeft > 0 && mourned != null) {
                mourn();
                return;
            }
            steer(leaveDir.add(0, 0.25, 0).normalize().scale(YoungDragonConfig.fleeSpeed()), 0.1);
            if (modeTicks >= modeLength) discard();
            return;
        }
        if (tickCount % 5 == 0) lookForPlayers();
        if (tickCount % 10 == 0) {
            // curious about everything; fleeing it looks where it goes
            net.minecraft.world.entity.Entity at = mode == FLEE_MODE || YoungDragonConfig.watchDistance() <= 0 ? gaze.fix(null) : gaze.glance(this, YoungDragonConfig.watchDistance(), 10);
            entityData.set(WATCHING, at == null ? io.github.rowena151.endoverhaul.dragon.Gaze.NOTHING : at.getId());
        }
        switch (mode) {
            case FLEE_MODE -> flee();
            case LAND_MODE -> land();
            case PERCH_MODE -> perch();
            default -> glide();
        }
    }

    /** It rises a little, hangs there facing its slain parent, and calls to it: no one answers. */
    private void mourn() {
        modeTicks = 0; // it has not left yet
        setDeltaMovement(getDeltaMovement().scale(0.85).add(0, onGround() ? 0.06 : 0.003, 0));
        Vec3 to = mourned.subtract(position());
        if (to.horizontalDistanceSqr() > 1.0e-4) {
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 10.0F));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
        int gone = YoungDragonConfig.mournTicks() - mournLeft--;
        if (gone % 45 == 15) {
            triggerAnim(Anims.ACTION, "call");
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_AMBIENT.get(), 3.0F, gone < 45 ? 1.15F : 0.9F);
        }
    }

    /**
     * A player within {@code youngDragons.fleeDistance} sends it off the other way (off its perch, too), unless it is
     * calm (fed) or the player creeps up crouching with its food in hand.
     */
    private void lookForPlayers() {
        int r = YoungDragonConfig.fleeDistance();
        if (r <= 0 || isCalm()) return;
        Player p = level().getNearestPlayer(getX(), getY(), getZ(), r, e -> e instanceof Player pl && !pl.isSpectator() && !offering(pl));
        if (p == null) return;
        fleeFrom(p);
    }

    /** A player crouching with its food in either hand: it lets them come. */
    public static boolean offering(Player p) {
        return p.isShiftKeyDown() && (p.getMainHandItem().is(FOOD) || p.getOffhandItem().is(FOOD));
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
        if (!held.is(FOOD) || mode == LEAVE_MODE || !isAlive()) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel server) feed(server, player, held);
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Eats one of {@code food} from {@code by}; true if it shed a membrane. Public for tests. */
    public boolean feed(ServerLevel server, Player by, net.minecraft.world.item.ItemStack food) {
        food.consume(1, by);
        long now = server.getGameTime();
        calmUntil = now + YoungDragonConfig.fedCalmTicks();
        fleeing = null;
        if (home == null) home = blockPosition();
        if (mode == FLEE_MODE) startGlide();
        else if (mode == PERCH_MODE) modeLength = Math.max(modeLength, modeTicks + YoungDragonConfig.fedCalmTicks());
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
        if (mode != FLEE_MODE) setMode(FLEE_MODE, 60);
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

    private void startGlide() {
        glideHeight = YoungDragonConfig.glideHeightMin() + random.nextDouble() * (YoungDragonConfig.glideHeightMax() - YoungDragonConfig.glideHeightMin());
        circleAngle = Math.atan2(getZ() - home.getZ() - 0.5, getX() - home.getX() - 0.5);
        setMode(GLIDE_MODE, between(YoungDragonConfig.glideMin(), YoungDragonConfig.glideMax()));
    }

    private int between(int lo, int hi) {
        return lo + random.nextInt(Math.max(1, hi - lo + 1));
    }

    private void glide() {
        if (glideHeight < 0 || modeLength == 0) {
            startGlide();
            return;
        }
        if (modeTicks >= modeLength && pickPerch()) return;
        double r = YoungDragonConfig.circleRadius(), speed = YoungDragonConfig.speed();
        circleAngle += speed / r;
        double tx = home.getX() + 0.5 + Math.cos(circleAngle) * r, tz = home.getZ() + 0.5 + Math.sin(circleAngle) * r;
        double ty = groundY(home) + glideHeight;
        Vec3 to = new Vec3(tx - getX(), (ty - getY()) * 0.5, tz - getZ());
        steer(to.lengthSqr() < 1.0e-4 ? Vec3.ZERO : to.normalize().scale(speed), 0.08);
    }

    /** A spot on its island's ground near its home to sit on; false if there is none loaded. */
    private boolean pickPerch() {
        for (int i = 0; i < 8; i++) {
            int x = home.getX() + random.nextInt(17) - 8, z = home.getZ() + random.nextInt(17) - 8;
            if (!level().hasChunk(x >> 4, z >> 4)) continue;
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level(), Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y <= level().getMinBuildHeight() + 5) continue;
            perchSpot = new Vec3(x + 0.5, y, z + 0.5);
            setMode(LAND_MODE, 400);
            return true;
        }
        modeTicks = 0;
        return false;
    }

    private void land() {
        if (perchSpot == null || modeTicks >= modeLength) {
            startGlide();
            return;
        }
        Vec3 to = perchSpot.subtract(position());
        if (to.lengthSqr() < 2.0) {
            moveTo(perchSpot.x, perchSpot.y, perchSpot.z, getYRot(), 0);
            setDeltaMovement(Vec3.ZERO);
            setMode(PERCH_MODE, between(YoungDragonConfig.perchMin(), YoungDragonConfig.perchMax()));
            return;
        }
        double speed = YoungDragonConfig.speed() * Math.min(1, 0.3 + to.length() / 16);
        steer(to.normalize().scale(speed), 0.12);
    }

    private void perch() {
        setDeltaMovement(Vec3.ZERO);
        if (perchSpot != null && distanceToSqr(perchSpot) > 0.25) moveTo(perchSpot.x, perchSpot.y, perchSpot.z, getYRot(), 0);
        if (modeTicks >= modeLength) {
            setDeltaMovement(new Vec3(0, 0.3, 0));
            startGlide();
        }
    }

    private double groundY(BlockPos at) {
        if (!level().hasChunk(at.getX() >> 4, at.getZ() >> 4)) return getY() - glideHeight;
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level(), Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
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
            if (mode != LEAVE_MODE && isAlive()) fleeFrom(p);
            triggerAnim(Anims.ACTION, "hurt");
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel server) YoungDragons.onKilled(server, this);
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isPerched() || random.nextInt(3) == 0 ? io.github.rowena151.endoverhaul.registry.ModSounds.YOUNG_DRAGON_AMBIENT.get() : null;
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
        return 0.95F + random.nextFloat() * 0.15F;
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
        if (home != null) tag.putIntArray("Home", new int[] {home.getX(), home.getY(), home.getZ()});
        if (mode == LEAVE_MODE) tag.putBoolean("Leaving", true);
        if (calmUntil != 0) tag.putLong("CalmUntil", calmUntil);
        if (shedReadyAt != 0) tag.putLong("ShedReadyAt", shedReadyAt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        domainKey = tag.getLong("YoungDomain");
        int[] h = tag.getIntArray("Home");
        if (h.length == 3) home = new BlockPos(h[0], h[1], h[2]);
        if (tag.getBoolean("Leaving")) leave();
        calmUntil = tag.getLong("CalmUntil");
        shedReadyAt = tag.getLong("ShedReadyAt");
    }

    // ---- animation ----

    /** Client: how far the model is lowered in flight (the flight clips lift the body), eased. Model blocks. */
    private float drop, dropO;
    /** The wild dragon rig's flight lift, as the Eyrie dragon's renderer uses it. */
    public static final float DROP = 4.5F;

    public float renderDrop(float partialTick) {
        return Mth.lerp(partialTick, dropO, drop);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (!isDeadOrDying()) io.github.rowena151.endoverhaul.dragon.Gaze.turn(this, entityData.get(WATCHING), yBodyRot, isPerched() ? position().add(0, io.github.rowena151.endoverhaul.dragon.Gaze.STANDING * renderScale(), 0) : getEyePosition());
            dropO = drop;
            String pose = Anims.tourPose(this);
            boolean standing = isPerched() || isDeadOrDying() || pose != null && (pose.startsWith("perch") || pose.equals("land"));
            drop += ((standing ? 0.0F : DROP) - drop) * 0.12F;
        }
    }

    private RawAnimation basePose() {
        String tour = Anims.tourPose(this);
        if (tour != null) return Anims.loopOrHold(MODEL, tour);
        if (isDeadOrDying()) return DEATH;
        if (isPerched()) return PERCH.pick(this);
        double dx = getX() - xo, dz = getZ() - zo, dy = getY() - yo;
        double speed = Math.sqrt(dx * dx + dz * dz);
        if (speed < 0.08) return HOVER;
        if (speed > YoungDragonConfig.speed() * 1.4 || dy > 0.12) return FLY;
        return GLIDE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 8, state -> state.setAndContinue(basePose())));
        controllers.add(Anims.actions(this, MODEL, "hurt", "call"));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
