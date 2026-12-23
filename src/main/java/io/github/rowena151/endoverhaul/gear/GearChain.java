package io.github.rowena151.endoverhaul.gear;

import io.github.rowena151.endoverhaul.config.GearConfig;
import io.github.rowena151.endoverhaul.enhance.Enhancement;
import io.github.rowena151.endoverhaul.enhance.Enhancements;
import io.github.rowena151.endoverhaul.enhance.WornEffects;
import io.github.rowena151.endoverhaul.registry.ModGear;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The chain a player's own gear puts on something: a Chained Arrow's or blade's stake, or the chain a Chained weapon shoots
 * on. It moves nothing by itself on the client; the server pulls, and every client draws the links between its two ends
 * ({@code client/GearChainRenderer}). Never saved: a chain in play at a reload is gone.
 */
public class GearChain extends Entity {
    /** What the chain is doing. */
    public enum State {
        /** Running out behind the shot. */
        SHOT,
        /** Pulling what the arrow hit back to the shooter. */
        REEL,
        /** Fixed in the ground. */
        STAKE,
        /** No ground in reach: hanging from its target, dragging it down. */
        HANG
    }

    /** The length of chain that hangs over the void. */
    private static final double HANGING = 3.0;
    /** Ticks without getting nearer after which a reel gives up. */
    private static final int STUCK = 8;

    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(GearChain.class, EntityDataSerializers.BYTE);
    /** What hangs on it: the arrow while it flies, then what it hit. */
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(GearChain.class, EntityDataSerializers.INT);
    /** Who holds the weapon it runs from (-1: a stake). */
    private static final EntityDataAccessor<Integer> HOLDER = SynchedEntityData.defineId(GearChain.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> PEG = SynchedEntityData.defineId(GearChain.class, EntityDataSerializers.VECTOR3);
    /** How much chain there is to a stake, so its slack can be drawn. */
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(GearChain.class, EntityDataSerializers.FLOAT);

    private int left, stuck;
    /** How fast it pulls, times the usual, and whether what it ran from left the hand with it (a trident). */
    private double times = 1;
    private boolean thrown;
    /** Where the arrow on it was a tick ago. */
    @Nullable
    private Vec3 arrowWas;
    /** Where the creature on it was a tick ago: one that is suddenly somewhere else has teleported off the chain. */
    @Nullable
    private Vec3 was;

    public GearChain(EntityType<? extends GearChain> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Whether a chain can get a hold on it at all: not the great ones, nor a creature shut in a shell. */
    public static boolean holds(Entity e) {
        return e instanceof LivingEntity l && l.isAlive() && !e.getType().is(ModGear.SHRUGS_OFF_CHAINS) && !e.isSpectator()
                && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand) && !WornEffects.rooted(l);
    }

    /** The chain runs out of {@code shooter}'s weapon behind {@code arrow}, to pull {@code times} as fast. Of a volley only the first is on it. */
    public static void shoot(ServerLevel level, LivingEntity shooter, Projectile arrow, double times) {
        for (GearChain other : level.getEntitiesOfClass(GearChain.class, shooter.getBoundingBox().inflate(4)))
            if (other.state() == State.SHOT && other.tickCount == 0 && other.holder() == shooter) return;
        GearChain c = new GearChain(ModGear.GEAR_CHAIN.get(), level);
        c.entityData.set(STATE, (byte) State.SHOT.ordinal());
        c.entityData.set(TARGET, arrow.getId());
        c.entityData.set(HOLDER, shooter.getId());
        c.times = times;
        c.thrown = arrow instanceof ThrownTrident;
        c.setPos(arrow.position());
        level.addFreshEntity(c);
    }

    /** {@code arrow}, still on its chain, has hurt {@code hit}: the chain starts to pull. False if there is no chain on it now. */
    public static boolean hook(ServerLevel level, Projectile arrow, LivingEntity hit) {
        if (!(arrow.getOwner() instanceof LivingEntity shooter)) return false;
        double r = GearConfig.reach();
        for (GearChain c : level.getEntitiesOfClass(GearChain.class, shooter.getBoundingBox().inflate(r + 8))) {
            if (c.state() != State.SHOT || c.target() != arrow) continue;
            // an arrow sent back by a shield is no longer the shooter's
            if (c.holder() != shooter || !holds(hit) || hit == shooter || hit.distanceTo(shooter) > r) {
                c.letGo();
                return false;
            }
            for (GearChain other : on(hit)) other.discard(); // one chain at a time: the one that pulls wins
            hit.stopRiding();
            unseat(hit);
            c.left = GearConfig.reelTicks();
            c.entityData.set(TARGET, hit.getId());
            c.entityData.set(STATE, (byte) State.REEL.ordinal());
            c.setPos(mid(hit));
            c.sound(ModSounds.GEAR_CHAIN_REEL.get());
            return true;
        }
        return false;
    }

    /** Stakes {@code hit} to the ground under it. A second arrow only starts the hold again. */
    public static void stake(ServerLevel level, LivingEntity hit) {
        stake(level, hit, GearConfig.holdTicks());
    }

    /** As {@link #stake(ServerLevel, LivingEntity)}, for {@code ticks}. */
    public static void stake(ServerLevel level, LivingEntity hit, int ticks) {
        if (!holds(hit)) return;
        for (GearChain c : on(hit)) {
            if (c.state() != State.REEL) c.left = Math.max(c.left, ticks);
            return;
        }
        hit.stopRiding();
        unseat(hit);
        GearChain c = new GearChain(ModGear.GEAR_CHAIN.get(), level);
        c.entityData.set(STATE, (byte) State.HANG.ordinal());
        c.entityData.set(TARGET, hit.getId());
        c.left = ticks;
        c.setPos(mid(hit));
        c.findGround(level, hit);
        level.addFreshEntity(c);
        c.sound(ModSounds.CHAINED_ARROW_HOLD.get());
    }

    /** Whether {@code stack} is a weapon that shoots on a chain. */
    public static boolean chained(ItemStack stack) {
        return Enhancements.on(stack).level(Enhancement.CHAINED) > 0;
    }

    /** The gear chains that have hold of {@code e}. */
    public static List<GearChain> on(Entity e) {
        return e.level().getEntitiesOfClass(GearChain.class, e.getBoundingBox().inflate(4), c -> c.isAlive() && c.state() != State.SHOT && c.target() == e);
    }

    public State state() {
        return State.values()[Math.floorMod(entityData.get(STATE), State.values().length)];
    }

    @Nullable
    public Entity target() {
        return level().getEntity(entityData.get(TARGET));
    }

    @Nullable
    public Entity holder() {
        int id = entityData.get(HOLDER);
        return id < 0 ? null : level().getEntity(id);
    }

    /** Where it is staked. */
    public Vec3 peg() {
        return new Vec3(entityData.get(PEG));
    }

    public double length() {
        return entityData.get(LENGTH);
    }

    private static Vec3 mid(Entity e) {
        return e.position().add(0, e.getBbHeight() * 0.5, 0);
    }

    /** A player on its back would steer it straight off the chain: their own client moves a mount. */
    private static void unseat(Entity t) {
        if (t.getControllingPassenger() instanceof Player) t.ejectPassengers();
    }

    /** How fast {@code t} is really going: what the server holds for a player is only the last knock it gave them. */
    private static Vec3 speed(Entity t) {
        return t instanceof ServerPlayer p ? p.getKnownMovement() : t.getDeltaMovement();
    }

    /** Sets {@code t}'s speed. A player's own client is told, and the server keeps none of it, or every pull would add to the last. */
    private static void drive(Entity t, Vec3 v) {
        if (t instanceof ServerPlayer p) p.connection.send(new ClientboundSetEntityMotionPacket(p.getId(), v));
        else t.setDeltaMovement(v);
    }

    private void findGround(ServerLevel level, Entity t) {
        Vec3 from = mid(t);
        var hit = level.clip(new ClipContext(from, from.add(0, -GearConfig.stakeDepth(), 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, t));
        if (hit.getType() == HitResult.Type.MISS) return;
        entityData.set(PEG, hit.getLocation().toVector3f());
        entityData.set(LENGTH, (float) Math.max(GearConfig.slack(), from.distanceTo(hit.getLocation())));
        entityData.set(STATE, (byte) State.STAKE.ordinal());
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        Entity t = target();
        if (t == null || !t.isAlive()) {
            letGo();
            return;
        }
        if (t instanceof LivingEntity) {
            if (was != null && was.distanceTo(t.position()) > GearConfig.teleportAt()) {
                letGo();
                return;
            }
            was = t.position();
            unseat(t);
        }
        switch (state()) {
            case SHOT -> run((Projectile) t);
            case REEL -> reel((LivingEntity) t);
            case STAKE -> strain((LivingEntity) t);
            case HANG -> {
                findGround(level, t);
                if (state() == State.HANG) {
                    Vec3 v = speed(t);
                    drive(t, new Vec3(v.x * 0.9, Math.min(v.y, -GearConfig.dragSpeed()), v.z * 0.9));
                }
                if (--left <= 0) letGo();
            }
        }
        if (!isRemoved()) setPos(mid(t));
    }

    private void run(Projectile arrow) {
        Entity h = holder();
        // a landed arrow lies still, whatever speed it keeps; one that flew past the end of the chain goes on without it
        boolean landed = arrow.position().equals(arrowWas);
        arrowWas = arrow.position();
        if (h == null || !h.isAlive() || landed || arrow.getOwner() != h || arrow.distanceTo(h) > GearConfig.reach() || tickCount > 100) letGo();
    }

    private void reel(LivingEntity t) {
        if (!(holder() instanceof LivingEntity h) || !h.isAlive() || h.level() != t.level() || --left <= 0
                || !thrown && !chained(h.getMainHandItem()) && !chained(h.getOffhandItem())) {
            letGo();
            return;
        }
        Vec3 to = h.position().add(0, 0.2, 0).subtract(t.position());
        double gap = to.length() - GearConfig.reelStop() - (t.getBbWidth() + h.getBbWidth()) * 0.5;
        double speed = GearConfig.reelSpeed() * times * (1 - Math.min(1, t.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)));
        if (gap <= 0.1 || speed < 0.02 || to.length() > GearConfig.reach() + GearConfig.snapAt()) {
            letGo();
            return;
        }
        Vec3 step = to.normalize().scale(Math.min(speed, gap));
        if (t.horizontalCollision) step = step.add(0, 0.45, 0); // up and over a ledge
        t.fallDistance = 0;
        if (t instanceof ServerPlayer) { // a player's own client moves them
            drive(t, step);
            return;
        }
        Vec3 was = t.position();
        t.move(MoverType.SELF, step);
        t.setDeltaMovement(Vec3.ZERO);
        t.hasImpulse = true;
        stuck = was.distanceToSqr(t.position()) < 0.05 * 0.05 ? stuck + 1 : 0;
        if (stuck > STUCK) letGo();
    }

    private void strain(LivingEntity t) {
        double length = length();
        Vec3 d = mid(t).subtract(peg());
        if (d.length() > length + GearConfig.snapAt()) {
            letGo();
            return;
        }
        double[] pull = GearMath.pull(d.x, d.y, d.z, length, GearConfig.strength());
        if (pull != null) {
            Vec3 out = d.normalize(), v = speed(t);
            double[] kept = GearMath.noFurther(new double[] {v.x, v.y, v.z}, new double[] {out.x, out.y, out.z});
            t.fallDistance = 0;
            if (t instanceof ServerPlayer) {
                drive(t, new Vec3(kept[0] + pull[0], kept[1] + pull[1], kept[2] + pull[2]));
            } else {
                t.move(MoverType.SELF, new Vec3(pull[0], pull[1], pull[2]));
                t.setDeltaMovement(kept[0], kept[1], kept[2]);
                t.hasImpulse = true;
            }
            if (tickCount % 12 == 0) sound(ModSounds.CHAIN_RATTLE.get());
        }
        double slack = GearConfig.slack();
        if (length > slack) entityData.set(LENGTH, (float) GearMath.wind(length, slack, GearConfig.windIn()));
        else if (--left <= 0) letGo();
    }

    /** The chain comes off, with a rattle if it had hold of something. */
    private void letGo() {
        if (state() != State.SHOT) sound(ModSounds.CHAIN_RATTLE.get());
        discard();
    }

    private void sound(SoundEvent s) {
        Entity h = holder();
        level().playSound(null, getX(), getY(), getZ(), s, h != null ? h.getSoundSource() : net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(STATE, (byte) 0);
        b.define(TARGET, -1);
        b.define(HOLDER, -1);
        b.define(PEG, new Vector3f());
        b.define(LENGTH, 0.0F);
    }

    /** The length of chain that hangs under what it drags down. */
    public static double hanging() {
        return HANGING;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 96 * 96;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
