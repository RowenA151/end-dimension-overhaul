package io.github.rowena151.endoverhaul.lith;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModLith;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Lith (bestiary sphere 2): a living slab of end stone that ferries up to two riders along its lane between two
 * islands, pausing at each end. It is only a view of its lane (LithLanes): placed near players by LithManager, put
 * where the lane's clock says it is every tick, and never saved in a chunk. It doesn't fight back; only a pickaxe
 * hurts it properly. Brought down mid-gap with riders aboard, it limps to the nearer end and crumbles there.
 */
public class Lith extends Mob implements software.bernie.geckolib.animatable.GeoEntity {
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(Lith.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LANE = SynchedEntityData.defineId(Lith.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_GROWTH = SynchedEntityData.defineId(Lith.class, EntityDataSerializers.FLOAT);
    /** What its model shows: drifting its lane, docked at an end, or limping to an end to crumble. */
    private static final EntityDataAccessor<Integer> DATA_MODE = SynchedEntityData.defineId(Lith.class, EntityDataSerializers.INT);
    public static final int DRIFTING = 0, DOCKED = 1, DYING = 2;
    /** Ticks its crumble animation runs after it dies, before it is removed. */
    private static final int DEATH_TICKS = 64;
    /** Ticks a full-grown regrown Lith takes to reach full size. */
    public static final long GROW_TICKS = 24000;

    private int laneId;
    /** Server: the dock state last tick, to hear it dock and cast off (not saved). */
    @Nullable
    private LithPath.Dock lastDock;
    /** Server: who brought it down, for the XP and drops when it crumbles at the end of its limp. */
    @Nullable
    private Player killer;
    /** Server: the shore nearer it at its last tick, where riders and lodgers go if its lane is taken away. */
    @Nullable
    private Vec3 lastShore;

    public Lith(EntityType<? extends Lith> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
        setPersistenceRequired(); // it never despawns the vanilla way; LithManager takes it away
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 4.0).add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_VARIANT, 0);
        b.define(DATA_LANE, 0);
        b.define(DATA_GROWTH, 1.0F);
        b.define(DATA_MODE, DRIFTING);
    }

    public int mode() {
        return entityData.get(DATA_MODE);
    }

    private void setMode(int mode) {
        if (mode() != mode) entityData.set(DATA_MODE, mode);
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "lith";
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        // Its seams breathe whatever else it does; over that it drifts, settles against a shore, or crumbles.
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "breathe", 0,
                state -> state.setAndContinue(io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "breathe"))));
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "base", 10, state -> {
            if (isDeadOrDying() || mode() == DYING) return state.setAndContinue(io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, "crumble"));
            if (mode() == DOCKED) return state.setAndContinue(io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, "dock"));
            return state.setAndContinue(io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, "drift"));
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.actions(this, MODEL, "hurt"));
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    public LithVariant variant() {
        LithVariant[] all = LithVariant.values();
        return all[Mth.clamp(entityData.get(DATA_VARIANT), 0, all.length - 1)];
    }

    public int laneId() {
        return level().isClientSide ? entityData.get(DATA_LANE) : laneId;
    }

    /** Server: 0 drifting, 1 docked, 2 limping to shore, -1 no lane (for Jade). */
    public int jadeState() {
        LithLanes.Lane lane = lane();
        if (lane == null || !(level() instanceof ServerLevel sl)) return -1;
        if (lane.dying) return 2;
        return state(lane, sl.getGameTime()).dock() == LithPath.Dock.NONE ? 0 : 1;
    }

    /** 0.3 to 1: a regrown Lith starts small and reaches full size over a day. */
    public float growth() {
        return entityData.get(DATA_GROWTH);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_GROWTH.equals(key)) refreshDimensions();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        return super.getDefaultDimensions(pose).scale(growth());
    }

    /** Binds a fresh entity to its lane (LithManager). */
    public void bind(LithLanes.Lane lane, long now) {
        laneId = lane.id;
        entityData.set(DATA_LANE, lane.id);
        entityData.set(DATA_VARIANT, lane.variant.ordinal());
        float max = (float) EndOverhaulConfig.lithHealth();
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(max);
        setHealth(Mth.clamp(lane.health, 1.0F, max));
        updateGrowth(lane, now);
        Vec3 at = where(lane, now);
        moveTo(at.x, at.y, at.z, yawOf(lane), 0.0F);
    }

    private void updateGrowth(LithLanes.Lane lane, long now) {
        float g = growthAt(lane, now);
        if (Math.abs(g - growth()) > 0.01F || (g == 1.0F && growth() != 1.0F)) entityData.set(DATA_GROWTH, g);
    }

    /** How grown the lane's Lith is at {@code now}: 0.3 to 1. */
    public static float growthAt(LithLanes.Lane lane, long now) {
        return (float) Mth.clamp(0.3 + 0.7 * (now - lane.bornAt) / (double) GROW_TICKS, 0.3, 1.0);
    }

    /** The shore of {@code lane} nearer {@code from}, for something put ashore while the lane's Lith isn't there. */
    public static Vec3 shoreNearer(LithLanes.Lane lane, Vec3 from, long now) {
        boolean toB = from.distanceToSqr(lane.b) < from.distanceToSqr(lane.a);
        return lane.shore(toB, ModLith.LITH.get().getHeight() * growthAt(lane, now));
    }

    private static float yawOf(LithLanes.Lane lane) {
        Vec3 d = lane.b.subtract(lane.a);
        return (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    /** Where the lane's clock puts it now. */
    public static Vec3 where(LithLanes.Lane lane, long now) {
        LithPath.At at = LithPath.at(lane.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), now - lane.held);
        return lane.point(at.along());
    }

    public static LithPath.At state(LithLanes.Lane lane, long now) {
        return LithPath.at(lane.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), now - lane.held);
    }

    @Nullable
    private LithLanes.Lane lane() {
        return level() instanceof ServerLevel sl ? LithLanes.get(sl).lane(laneId) : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl) || isDeadOrDying()) return; // crumbling on the shore it was put on
        LithLanes lanes = LithLanes.get(sl);
        LithLanes.Lane lane = lanes.lane(laneId);
        if (lane == null || !lane.alive()) {
            setAshore(true); // lane gone: to the shore it was last nearest
            discard();
            return;
        }
        if (!getUUID().equals(lane.entity)) {
            // Another Lith holds this lane (one brought back with a rider who logged out on it, say): the one with
            // riders stays, the other goes; a lane nobody holds is claimed.
            Entity other = lane.entity == null ? null : sl.getEntity(lane.entity);
            if (other instanceof Lith o && !o.isRemoved()) {
                if (isVehicle() && !o.isVehicle()) o.discard();
                else {
                    // Its riders go ashore; the lodgers stay, held to the lane's Lith (the winner) by their own tick.
                    setAshore(false);
                    discard();
                    return;
                }
            }
            lane.entity = getUUID();
        }
        long now = sl.getGameTime();
        updateGrowth(lane, now);
        Vec3 next;
        if (lane.dying) {
            // Limping to the nearer end at half speed; it crumbles there.
            Vec3 end = lane.dyingToB ? lane.b : lane.a;
            Vec3 to = end.subtract(position());
            double step = EndOverhaulConfig.lithSpeed() * 0.5;
            if (to.length() <= step) {
                setPos(end);
                crumble(sl, lane);
                return;
            }
            next = position().add(to.normalize().scale(step));
            lane.held = 0; // the lane's clock no longer matters to a dying Lith
            setMode(DYING);
        } else {
            LithPath.At st = state(lane, now);
            // Docking and casting off are heard from the shore; the first tick after a load only notes where it is.
            if (lastDock != null && st.dock() != lastDock)
                playSound((st.dock() == LithPath.Dock.NONE ? io.github.rowena151.endoverhaul.registry.ModSounds.LITH_UNDOCK
                        : io.github.rowena151.endoverhaul.registry.ModSounds.LITH_DOCK).get(), 1.2F, 1.0F);
            lastDock = st.dock();
            next = lane.point(st.along());
            setMode(st.dock() == LithPath.Dock.NONE ? DRIFTING : DOCKED);
            // Something built across the lane: it stops in front of it and waits. Not near the ends, where its box
            // always takes in a little of the shore it docks beside.
            boolean nearEnd = next.distanceTo(lane.a) < 4.5 || next.distanceTo(lane.b) < 4.5;
            if (st.dock() == LithPath.Dock.NONE && !nearEnd && !sl.noBlockCollision(this, getBoundingBox().move(next.subtract(position())).deflate(0.15))) {
                lane.held++;
                lanes.changed();
                next = position();
            }
        }
        setPos(next.x, next.y, next.z);
        float yaw = yawOf(lane);
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
        setDeltaMovement(Vec3.ZERO);
        lastShore = nearerShore(lane);
        // What lodged in its pits moves with it this tick, not a tick behind (whichever of them ticked first).
        if (Lith.pitCount() > 0)
            for (var s : level().getEntitiesOfClass(io.github.rowena151.endoverhaul.shellless.ShelllessShulker.class, getBoundingBox().inflate(3.0),
                    s -> s.lodgedLane() == laneId))
                s.followLith(this);
        if (tickCount % 80 == 0 && !position().equals(new Vec3(xo, yo, zo)))
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.LITH_DRIFT.get(), 0.45F, 1.0F);
    }

    // ---- riders: two seats, like a boat ----

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive() || growth() < 1.0F) return InteractionResult.PASS;
        LithLanes.Lane lane = lane();
        if (lane != null && lane.dying) return InteractionResult.PASS;
        // A Lodestone Compass linked to a Lith Mooring points the lane's far end at it.
        net.minecraft.core.BlockPos target = LithMoorings.compassTarget(player.getItemInHand(hand), level());
        if (target != null) {
            if (level() instanceof ServerLevel sl && lane != null) LithMoorings.retarget(sl, this, lane, target, player);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (getPassengers().size() < 2 && !level().isClientSide) player.startRiding(this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < 2;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dims, float partialTick) {
        double side = getPassengers().size() > 1 ? (getPassengers().indexOf(entity) == 0 ? 1.0 : -1.0) : 0.0;
        return new Vec3(side, dims.height(), 0.0).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /** Getting off at an end puts you on the shore beside it; mid-gap you step off where you are, as from a boat. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        LithLanes.Lane lane = lane();
        if (lane != null && level() instanceof ServerLevel sl) {
            LithPath.Dock dock = state(lane, sl.getGameTime()).dock();
            if (dock != LithPath.Dock.NONE && !lane.dying) return lane.shore(dock == LithPath.Dock.B, getBbHeight());
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    // ---- pits: a Shellless Shulker lodges in one and uses it as a shell (ShelllessShulker) ----

    /** The pits on its back, local x and z at full size: the first two diagonal, so two lodgers sit apart. */
    private static final double[][] PITS = {{1.5, 1.5}, {-1.5, -1.5}, {-1.5, 1.5}, {1.5, -1.5}};

    public static int pitCount() {
        return Math.min(PITS.length, Math.max(0, EndOverhaulConfig.shelllessLithPits()));
    }

    /** Where something lodged in pit {@code i} sits: sunk halfway into its back, turning with it. */
    public Vec3 pitPosition(int i, double sink) {
        double[] p = PITS[Mth.clamp(i, 0, PITS.length - 1)];
        float g = growth();
        Vec3 local = new Vec3(p[0] * g, 0, p[1] * g).yRot(-getYRot() * Mth.DEG_TO_RAD);
        return position().add(local.x, getBbHeight() - sink, local.z);
    }

    /** Whether it is limping to an end to crumble (nothing new lodges in it then). */
    public boolean limping() {
        LithLanes.Lane lane = lane();
        return lane != null && lane.dying;
    }

    /** Puts every rider on the nearer shore (the Lith is going away under them), and what lodged in its pits too. */
    public void setAshore() {
        setAshore(true);
    }

    /**
     * Puts every rider on the nearer shore, and with {@code lodgers} what lodged in its pits too. With its lane gone,
     * they go to the shore it was last nearest (or onto its back, if it never ticked), never into the void.
     */
    public void setAshore(boolean lodgers) {
        LithLanes.Lane lane = lane();
        Vec3 shore = lane != null ? nearerShore(lane) : lastShore != null ? lastShore : position().add(0, getBbHeight(), 0);
        if (lodgers)
            for (var s : level().getEntitiesOfClass(io.github.rowena151.endoverhaul.shellless.ShelllessShulker.class, getBoundingBox().inflate(3.0),
                    s -> s.lodgedLane() == laneId)) {
                s.leavePit(false);
                s.teleportTo(shore.x, shore.y, shore.z);
                s.resetFallDistance();
            }
        for (Entity e : java.util.List.copyOf(getPassengers())) {
            e.stopRiding();
            e.teleportTo(shore.x, shore.y, shore.z);
            e.resetFallDistance();
        }
    }

    private Vec3 nearerShore(LithLanes.Lane lane) {
        boolean toB = position().distanceToSqr(lane.b) < position().distanceToSqr(lane.a);
        return lane.shore(toB, getBbHeight());
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return null; // nobody steers it
    }

    @Override
    public boolean canBeCollidedWith() {
        return isAlive();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    // ---- killing it ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel sl)) return false;
        // /kill and the like go straight through.
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        // Lanes run well above the sea, so the void can't reach it; it never takes void damage.
        if (isInvulnerableTo(source) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) return false;
        LithLanes.Lane lane = lane();
        if (lane != null && lane.dying) return false;
        // Rock: a pickaxe hurts it properly, anything else barely.
        boolean pick = source.getDirectEntity() instanceof LivingEntity l && l.getMainHandItem().is(ItemTags.PICKAXES);
        if (!pick && !source.isCreativePlayer()) amount *= (float) EndOverhaulConfig.lithOtherDamage();
        float effective = net.minecraft.world.damagesource.CombatRules.getDamageAfterAbsorb(this, amount, source, getArmorValue(),
                (float) getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        if (lane != null && effective >= getHealth() && invulnerableTime <= 10 && isVehicle() && state(lane, sl.getGameTime()).dock() == LithPath.Dock.NONE) {
            // Never drops its riders into the void: it limps on to the nearer end and crumbles there.
            setHealth(1.0F);
            lane.dying = true;
            lane.dyingToB = position().distanceToSqr(lane.b) < position().distanceToSqr(lane.a);
            lane.health = 1.0F;
            if (source.getEntity() instanceof Player p) killer = p;
            LithLanes.get(sl).changed();
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.LITH_HURT.get(), 1.5F, 0.9F);
            return true;
        }
        boolean hit = super.hurt(source, amount);
        if (hit) {
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.LITH_HURT.get(), 1.0F, 1.0F);
            if (!isDeadOrDying()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "hurt");
            if (lane != null) {
                lane.health = getHealth();
                LithLanes.get(sl).changed();
            }
        }
        return hit;
    }

    private void crumble(ServerLevel sl, LithLanes.Lane lane) {
        setAshore();
        setHealth(0.0F);
        if (killer != null && killer.isAlive() && killer.level() == sl) {
            setLastHurtByPlayer(killer); // the XP and player-kill drops are still theirs after the limp
            die(damageSources().playerAttack(killer));
        } else die(damageSources().generic());
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel && !isRemoved()) {
            LithLanes.Lane lane = lane();
            // It crumbles onto the nearer shore, so what it carried isn't lost to the void; riders go there too.
            if (lane != null) {
                setAshore();
                Vec3 shore = nearerShore(lane);
                setPos(shore.x, shore.y + 0.2, shore.z);
                // The lane counts it gone now, while its crumble plays: it waits to grow a new one.
                if (getUUID().equals(lane.entity)) laneKilled((ServerLevel) level(), lane);
            }
            playSound(io.github.rowena151.endoverhaul.registry.ModSounds.LITH_CRUMBLE.get(), 2.0F, 1.0F);
        }
        super.die(source);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        // End stone comes from the loot table; what grew or got stuck on it comes from its variant.
        switch (variant()) {
            case GROVE -> spawnAtLocation(new ItemStack(Items.CHORUS_FRUIT, 4 + random.nextInt(5)));
            case SHELF -> spawnAtLocation(new ItemStack(Items.AMETHYST_SHARD, 4 + random.nextInt(5)));
            case POOLED -> spawnAtLocation(new ItemStack(Blocks.CRYING_OBSIDIAN, 2 + random.nextInt(3)));
            case KELP -> spawnAtLocation(new ItemStack(io.github.rowena151.endoverhaul.registry.ModWorldgen.VOID_TENDRIL_ITEM.get(), 3 + random.nextInt(4)));
            case CARVED -> spawnAtLocation(new ItemStack(Blocks.END_STONE_BRICKS, 6 + random.nextInt(6)));
            case RUIN -> spawnAtLocation(new ItemStack(Blocks.PURPUR_BLOCK, 3 + random.nextInt(4)));
            case POCKED -> spawnAtLocation(new ItemStack(Blocks.OBSIDIAN, 1 + random.nextInt(3)));
            case BARE -> {
            }
        }
    }

    @Override
    protected int getBaseExperienceReward() {
        return 30 + random.nextInt(21);
    }

    // ---- it is only ever a view of its lane ----

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void checkDespawn() {
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            LithLanes.Lane lane = lane();
            if (lane != null && getUUID().equals(lane.entity)) {
                lane.entity = null;
                // Dead counts as killed even if it goes before its crumble ends (unloaded, server stopped): no second Lith
                // with its lane's last health comes back to crumble and drop again.
                if ((reason == RemovalReason.KILLED || isDeadOrDying()) && lane.alive()) laneKilled(sl, lane);
            }
        }
        super.remove(reason);
    }

    /** The lane stays; a new Lith grows on it after some days. */
    private static void laneKilled(ServerLevel sl, LithLanes.Lane lane) {
        lane.regrowAt = sl.getGameTime() + Math.max(1, (long) (EndOverhaulConfig.lithRegrowDays() * 24000));
        lane.health = (float) EndOverhaulConfig.lithHealth();
        lane.dying = false;
        lane.held = 0;
        LithLanes.get(sl).changed();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Lane", laneId);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        laneId = tag.getInt("Lane");
        entityData.set(DATA_LANE, laneId);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.LITH_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.LITH_CRUMBLE.get();
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.0, 9.0, 1.0); // Kelp Liths trail tendrils far below
    }
}
