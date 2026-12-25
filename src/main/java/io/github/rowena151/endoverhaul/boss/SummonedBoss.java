package io.github.rowena151.endoverhaul.boss;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Manners;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.SafeGeoEntity;
import io.github.rowena151.endoverhaul.config.BossConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.BossFighters;
import io.github.rowena151.endoverhaul.entity.KeeperRules;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * What the bosses you call yourself share (Rowen 2026-12-25): its bar and music for those who fight it, more health for
 * more of them, one act at a time, an arrival in which nothing touches it, a death played to its end, and its wounds
 * closing once everybody has gone. What it does is an "act" of the boss's own, a number the clients see too; the clip that
 * goes with it is triggered as the act begins, so {@link #actTicks} runs along with the clip on both sides.
 */
public abstract class SummonedBoss extends Monster implements SafeGeoEntity, Manners.Mannered {
    /** Nothing in hand, and coming to where it was called: every boss has these two. */
    public static final int NONE = 0, ARRIVE = 1;

    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(SummonedBoss.class, EntityDataSerializers.INT);
    private static final ResourceLocation COOP_HEALTH = EndOverhaul.id("boss_coop_health");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar = new ServerBossEvent(getType().getDescription(), barColor(), BossEvent.BossBarOverlay.NOTCHED_6);
    {
        bar.setPlayBossMusic(true); // its own piece: client/EndMusic
    }
    private final BossFighters fighters = new BossFighters();
    /** Everyone its health counts: who was near as it came, and who has hurt it. Forgotten once it is whole again. */
    private final Set<UUID> counted = new HashSet<>();
    /** Players whose client knows of it. */
    private final Set<UUID> watching = new HashSet<>();
    private boolean letting;
    private int actSince, alone, lastBlow = -100;
    /** The last solid ground it stood on: where it comes back up if it is pushed off its island. */
    @Nullable
    protected Vec3 footing;

    protected SummonedBoss(EntityType<? extends SummonedBoss> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        if (!level.isClientSide) {
            measure();
            setHealth(getMaxHealth());
        }
    }

    /** Sets its health, damage and speed from the config. */
    protected abstract void measure();

    protected abstract BossEvent.BossBarColor barColor();

    /** Its own part of a server tick, alive and not on Peaceful. */
    protected abstract void fight(ServerLevel level);

    /** Ticks its death clip takes, and the blow of it, whatever that is, each tick. */
    protected abstract int deathTicks();

    protected void dying(ServerLevel level, int tick) {}

    // ---------------------------------------------------------------- acts

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ACT, NONE);
    }

    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACT.equals(key)) actSince = tickCount;
    }

    /** What it is at. The upper bits count the acts, so the same one twice is still a new one. */
    public int act() {
        return entityData.get(ACT) & 0xFF;
    }

    /** Ticks since it began that. */
    public int actTicks() {
        return tickCount - actSince;
    }

    /** Begins {@code act}, with its {@code clip} unless that is null (a pose of the base controller). */
    public void begin(int act, @Nullable String clip) {
        entityData.set(ACT, (entityData.get(ACT) >> 8) + 1 << 8 | act);
        actSince = tickCount;
        if (clip != null) triggerAnim(Anims.ACTION, clip);
    }

    /** Over: it is free again. */
    protected void done() {
        begin(NONE, null);
    }

    // ---------------------------------------------------------------- ticking

    /** It has just been called: it comes up out of the ground, for the players round it. */
    public void arrive() {
        begin(ARRIVE, "arrive");
        footing = position();
        if (!(level() instanceof ServerLevel sl)) return;
        double r = BossConfig.coopRange();
        for (ServerPlayer p : sl.players()) if (canFight(p) && p.distanceToSqr(stage()) <= r * r) counted.add(p.getUUID());
        rescale();
        setHealth(getMaxHealth());
    }

    protected static boolean canFight(Player p) {
        return p.isAlive() && !p.isSpectator() && !p.getAbilities().instabuild;
    }

    protected boolean peaceful() {
        return level().getDifficulty() == Difficulty.PEACEFUL;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive()) return;
        if (tickCount % 10 == 0) bars(sl);
        if (isNoAi()) return;
        if (!leavesAtFooting() && onGround() && tickCount % 10 == 0) footing = position();
        manners().tick(sl);
        LivingEntity t = getTarget();
        if (t != null && (!canAttack(t) || t instanceof Player p && !canFight(p) || t.level() != sl || tooFar(t))) setTarget(null);
        if (peaceful()) setTarget(null);
        setAggressive(getTarget() != null);
        mend();
        fight(sl);
    }

    /** The middle of the place it is fought at. */
    protected Vec3 stage() {
        return position();
    }

    /** Beyond where it cares for anybody. */
    protected boolean tooFar(Entity e) {
        return e.distanceToSqr(this) > sqr(BossConfig.forgetRange());
    }

    private static double sqr(double v) {
        return v * v;
    }

    /** With nobody near to fight for a while its wounds close, whoever shoots at it from out of its reach, and it forgets how many they were. */
    private void mend() {
        if (getTarget() != null || tickCount - lastBlow < 100) {
            alone = 0;
            return;
        }
        if (++alone < BossConfig.mendAfter() || tickCount % 20 != 0) return;
        if (getHealth() < getMaxHealth()) heal((float) (getMaxHealth() * BossConfig.mendShare()));
        else if (!counted.isEmpty()) {
            counted.clear();
            rescale();
        }
    }

    private void bars(ServerLevel sl) {
        bar.setProgress(getHealth() / getMaxHealth());
        fighters.prune(this, sl.getServer().getPlayerList().getPlayers(), EndOverhaulConfig.dragonBarRange());
        for (ServerPlayer p : new ArrayList<>(bar.getPlayers())) if (!fighters.has(p.getUUID()) || !watching.contains(p.getUUID())) bar.removePlayer(p);
        for (ServerPlayer p : sl.players()) if (fighters.has(p.getUUID()) && watching.contains(p.getUUID())) bar.addPlayer(p);
    }

    /** Who sees its bar. */
    public ServerBossEvent bar() {
        return bar;
    }

    /** Players its health counts. */
    public int counted() {
        return counted.size();
    }

    /** Its health for as many as fight it, as the Keeper's: its share of it stays the same. */
    private void rescale() {
        var attr = getAttribute(Attributes.MAX_HEALTH);
        double mult = KeeperRules.healthMultiplier(counted.size(), BossConfig.healthPerFighter(), BossConfig.maxFighters());
        var old = attr.getModifier(COOP_HEALTH);
        if (Math.abs((old == null ? 0 : old.amount()) - (mult - 1)) < 1e-6) return;
        float share = getHealth() / getMaxHealth();
        attr.removeModifier(COOP_HEALTH);
        if (mult > 1) attr.addPermanentModifier(new AttributeModifier(COOP_HEALTH, mult - 1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        setHealth(getMaxHealth() * share);
    }

    // ---------------------------------------------------------------- what its acts are made of

    /** Toward {@code at}: straight where it can walk, round about where it can't, no nearer than {@code stop}, turning on the spot there. */
    protected void approach(ServerLevel sl, Vec3 at, @Nullable Entity look, double stop, double speed) {
        if (look != null) getLookControl().setLookAt(look, 12, 20);
        Vec3 way = at.subtract(position()).multiply(1, 0, 1);
        if (way.length() < stop) {
            getNavigation().stop();
            face(at, 0, 5);
            return;
        }
        if ((look == null || hasLineOfSight(look)) && !horizontalCollision && ground(sl, way.normalize(), Math.min(3.5, getBbWidth() / 2 + 1.4))) {
            getNavigation().stop();
            getMoveControl().setWantedPosition(at.x, getY(), at.z, speed);
        } else if (tickCount % 10 == 0) {
            getNavigation().moveTo(at.x, at.y, at.z, speed);
        }
    }

    /** Whether there is something to stand on {@code far} blocks {@code way}, no more than a few blocks down. */
    protected boolean ground(ServerLevel sl, Vec3 way, double far) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int side = -1; side <= 1; side++) {
            double x = getX() + way.x * far - way.z * side * 1.3, z = getZ() + way.z * far + way.x * side * 1.3;
            boolean found = false;
            for (int down = -2; down <= 4 && !found; down++) {
                p.set(Mth.floor(x), Mth.floor(getY()) - down, Mth.floor(z));
                found = !sl.getBlockState(p).getCollisionShape(sl, p).isEmpty();
            }
            if (!found) return false;
        }
        return true;
    }

    protected float yawTo(Vec3 at) {
        return (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90;
    }

    /** Turns to {@code at}, {@code lead} degrees short of it (for a claw that hangs to one side), {@code most} degrees a tick. */
    protected void face(Vec3 at, float lead, float most) {
        float yaw = Mth.approachDegrees(getYRot(), yawTo(at) - lead, most);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    /** The point {@code right}, {@code up} and {@code ahead} blocks from its feet, as it stands. */
    protected Vec3 from(double right, double up, double ahead) {
        double r = yBodyRot * Mth.DEG_TO_RAD, s = Math.sin(r), c = Math.cos(r);
        return position().add(-s * ahead - c * right, up, c * ahead - s * right);
    }

    protected static float lead(double right, double ahead) {
        return (float) (Mth.atan2(right, ahead) * Mth.RAD_TO_DEG);
    }

    /** Those on its own side, whom its blows pass by. */
    protected boolean spares(LivingEntity e) {
        return false;
    }

    protected boolean mayHurt(LivingEntity e) {
        return e != this && e.isAlive() && !spares(e) && !(e instanceof ArmorStand) && canAttack(e) && !(e instanceof SummonedBoss) && e.getVehicle() != this;
    }

    protected List<LivingEntity> within(Vec3 at, double r, double tall) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r, tall, r), e -> mayHurt(e) && Math.hypot(e.getX() - at.x, e.getZ() - at.z) <= r + e.getBbWidth() / 2);
    }

    protected boolean strike(LivingEntity e, double damage, Vec3 push) {
        if (!e.hurt(damageSources().mobAttack(this), (float) damage)) return false;
        double keeps = 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        push = heldBack(e.position(), push);
        e.push(push.x * keeps, push.y * keeps, push.z * keeps);
        e.hurtMarked = true;
        return true;
    }

    /** {@code push}, or as much of it as does not throw whoever stands at {@code at} off the island: a blow is not the void. Public for tests. */
    public Vec3 heldBack(Vec3 at, Vec3 push) {
        if (!groundUnder(at.add(0, 0.5, 0), 6)) return push;
        for (double much = 1; much > 0.2; much -= 0.25) {
            boolean lands = true;
            for (double far = 2; lands && far <= 8; far += 2) lands = groundUnder(at.add(push.x * far * much, 2, push.z * far * much), 26);
            if (lands) return push.multiply(much, 1, much);
        }
        return push.multiply(0.1, 1, 0.1);
    }

    protected void say(Supplier<SoundEvent> what, float volume, float pitch) {
        level().playSound(null, getX(), getY(0.4), getZ(), what.get(), getSoundSource(), volume, pitch * (0.96F + random.nextFloat() * 0.08F));
    }

    protected static BlockState under(ServerLevel sl, Vec3 at) {
        BlockPos.MutableBlockPos p = BlockPos.containing(at).mutable().move(0, 1, 0);
        for (int i = 0; i < 6; i++, p.move(0, -1, 0)) {
            BlockState s = sl.getBlockState(p);
            if (!s.getCollisionShape(sl, p).isEmpty() && s.getRenderShape() == net.minecraft.world.level.block.RenderShape.MODEL) return s;
        }
        return Blocks.BONE_BLOCK.defaultBlockState();
    }

    // ---------------------------------------------------------------- blows

    /** What of a blow reaches it now: more where it is open, less where it is covered. */
    protected float share(DamageSource source) {
        return 1;
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        boolean beyond = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY); // /kill and the void
        if (!level().isClientSide && !beyond) {
            if (act() == ARRIVE) return false;
            amount *= share(source);
        }
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide) {
            if (source.getEntity() != null && !tooFar(source.getEntity())) lastBlow = tickCount;
            fighters.attackedBy(source.getEntity());
            if (source.getEntity() instanceof ServerPlayer p && canFight(p) && counted.add(p.getUUID()) && isAlive()) rescale();
        }
        return hit;
    }

    @Override
    public void die(@NotNull DamageSource source) {
        super.die(source);
        if (level().isClientSide || !dead) return;
        ejectPassengers();
        entityData.set(ACT, NONE);
        stopTriggeredAnim(Anims.ACTION, null);
        bar.setProgress(0);
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel sl)) return;
        dying(sl, deathTime);
        if (deathTime >= deathTicks() && !isRemoved()) {
            sl.broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    /** What it leaves lies there for good, and nothing burns it. */
    @Override
    @Nullable
    public ItemEntity spawnAtLocation(@NotNull ItemStack stack, float up) {
        ItemEntity e = super.spawnAtLocation(stack, up);
        if (e != null) {
            e.setUnlimitedLifetime();
            e.setInvulnerable(true);
            if (footing != null && (leavesAtFooting() || !groundUnder(position(), 512))) e.setPos(footing.x, footing.y + 0.5, footing.z);
        }
        return e;
    }

    /** Whether what it leaves lies where it was fought from, wherever it died. */
    protected boolean leavesAtFooting() {
        return false;
    }

    /** Something to stand on at most {@code down} blocks below {@code at}. */
    private boolean groundUnder(Vec3 at, int down) {
        BlockPos.MutableBlockPos p = BlockPos.containing(at).mutable();
        for (int i = 0; i <= down && p.getY() >= level().getMinBuildHeight(); i++, p.move(0, -1, 0)) if (!level().getBlockState(p).getCollisionShape(level(), p).isEmpty()) return true;
        return false;
    }

    /** Where what it leaves can lie: at {@code at}, on the nearest ground there is, or by whoever fought it. */
    protected Vec3 leaves(Vec3 at) {
        footing = at;
        Vec3 to = backUp();
        if (groundUnder(to.add(0, 1, 0), 24)) return to;
        Vec3 near = to;
        return level().players().stream().filter(p -> fighters.has(p.getUUID()) && groundUnder(p.position(), 24)).min(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(near))).map(Entity::position).orElse(to);
    }

    /** Whether somebody near enough has struck it within {@code ticks}. */
    protected boolean struckIn(int ticks) {
        return lastBlow > 0 && tickCount - lastBlow < ticks;
    }

    /** Where it last stood, or if that ground is gone the nearest there is. */
    private Vec3 backUp() {
        if (groundUnder(footing.add(0, -0.5, 0), 1)) return footing;
        for (int r = 1; r <= 24; r++) for (int a = 0; a < 16; a++) {
            double x = footing.x + Math.cos(a * Math.PI / 8) * r, z = footing.z + Math.sin(a * Math.PI / 8) * r;
            for (int y = 8; y >= -16; y--) {
                BlockPos p = BlockPos.containing(x, footing.y + y, z);
                if (level().getBlockState(p).getCollisionShape(level(), p).isEmpty() && !level().getBlockState(p.below()).getCollisionShape(level(), p.below()).isEmpty()) return Vec3.atBottomCenterOf(p);
            }
        }
        return footing;
    }

    /** Off the edge of the world it would be gone, and what it was called with: it digs itself out again where it last stood. */
    @Override
    protected void onBelowWorld() {
        if (level().isClientSide || footing == null || !isAlive()) {
            super.onBelowWorld();
            return;
        }
        letGo();
        setDeltaMovement(Vec3.ZERO);
        resetFallDistance();
        footing = backUp();
        teleportTo(footing.x, footing.y, footing.z);
        begin(ARRIVE, "arrive");
    }

    // ---------------------------------------------------------------- what it is not

    @Override
    public void startSeenByPlayer(@NotNull ServerPlayer player) {
        super.startSeenByPlayer(player);
        watching.add(player.getUUID());
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        bar.removeAllPlayers();
    }

    @Override
    public void stopSeenByPlayer(@NotNull ServerPlayer player) {
        super.stopSeenByPlayer(player);
        watching.remove(player.getUUID());
        bar.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        if (bar != null) bar.setName(getDisplayName());
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    /** It walks on the bottom, and no water stops or drowns it. */
    @Override
    public boolean isPushedByFluid(@NotNull FluidType type) {
        return false;
    }

    @Override
    public boolean canDrownInFluidType(@NotNull FluidType type) {
        return false;
    }

    /** Lets whoever it holds go. */
    public void letGo() {
        letting = true;
        ejectPassengers();
        letting = false;
    }

    /** In the middle of {@link #letGo}. */
    protected boolean letting() {
        return letting;
    }

    /** Too big to walk into: whoever stands in it is moved out, on their own client, where a player's movement is worked out. */
    private void shoveOut() {
        for (Player p : level().players()) {
            if (!p.isLocalPlayer() || p.isSpectator() || p.isPassenger() || p.noPhysics || p.getY() > getBoundingBox().maxY || p.getBoundingBox().maxY < getY()) continue;
            double r = yBodyRot * Mth.DEG_TO_RAD, dx = p.getX() - getX() + Math.sin(r) * bulkAhead(), dz = p.getZ() - getZ() - Math.cos(r) * bulkAhead(), far = Math.hypot(dx, dz);
            double in = bulk() + p.getBbWidth() / 2 - far;
            if (in <= 0) continue;
            double by = Math.min(0.35, in) / Math.max(1e-3, far);
            p.move(MoverType.SELF, new Vec3(dx * by, 0, dz * by));
        }
    }

    /** Its body as a round one, seen from above: how far from its middle nobody can come, and how far ahead of its feet that middle is. */
    protected double bulk() {
        return getBbWidth() / 2;
    }

    protected double bulkAhead() {
        return 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide || !isAlive()) return;
        if (solid()) shoveOut();
        // the game tells whoever it picks up how to dismount; they can't
        if (actTicks() < 5 && getFirstPassenger() instanceof Player p && p.isLocalPlayer()) p.displayClientMessage(Component.empty(), true);
    }

    /** Whoever it holds is no rider: no hearts of its own on their screen. */
    @Override
    public boolean showVehicleHealth() {
        return false;
    }

    /** Whether nobody can stand in it now. */
    protected boolean solid() {
        return act() != ARRIVE || actTicks() > 55;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean canChangeDimensions(@NotNull Level from, @NotNull Level to) {
        return false;
    }

    @Override
    protected boolean canRide(@NotNull Entity vehicle) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, @NotNull DamageSource source) {
        return false;
    }

    @Override
    public boolean calm() {
        return isAlive() && getTarget() == null && act() == NONE;
    }

    @Override
    public boolean wary() {
        return false; // whoever walks up is somebody to fight
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    // ---------------------------------------------------------------- saving

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        fighters.save(tag);
        ListTag list = new ListTag();
        for (UUID id : counted) list.add(NbtUtils.createUUID(id));
        tag.put("Counted", list);
        if (footing != null) {
            tag.putDouble("FootingX", footing.x);
            tag.putDouble("FootingY", footing.y);
            tag.putDouble("FootingZ", footing.z);
        }
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fighters.load(tag);
        counted.clear();
        for (Tag id : tag.getList("Counted", Tag.TAG_INT_ARRAY)) counted.add(NbtUtils.loadUUID(id));
        if (tag.contains("FootingY")) footing = new Vec3(tag.getDouble("FootingX"), tag.getDouble("FootingY"), tag.getDouble("FootingZ"));
        if (hasCustomName()) bar.setName(getDisplayName());
    }
}
