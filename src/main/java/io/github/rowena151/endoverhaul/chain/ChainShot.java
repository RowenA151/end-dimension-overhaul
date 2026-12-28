package io.github.rowena151.endoverhaul.chain;

import io.github.rowena151.endoverhaul.config.ChainConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.registry.ModChains;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.sound.DragonVoice;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The drawn chain shot: one slow chain, drawn the whole way back to where it is fixed, flying at one target. It is
 * shared by the Chain Post (grounding fliers in a domain), the crystal towers' Crystal Ward Chain, the dragon's Grounding
 * Chain, and the players' Chain Anchors (the other way round: it binds the dragon). A player it catches is pulled to
 * the ground ({@link io.github.rowena151.endoverhaul.domain.Grounding#chainGround}): elytra folded, no fall damage. A
 * block in its way stops it (cover is a counter), and a sharp enough turn dodges it. It is never saved: a chain in
 * flight at a reload is simply gone.
 */
public class ChainShot extends Entity {
    /** What fired it: decides what a catch does. */
    public enum Kind {
        POST, CRYSTAL, DRAGON, ANCHOR, KEEPER, CRAWLER;

        static Kind byId(int id) {
            Kind[] all = values();
            return id >= 0 && id < all.length ? all[id] : POST;
        }
    }

    /** Where the chain is fixed (a post's top, a crystal, the dragon's jaws, an anchor): synced, the renderer draws from it. */
    private static final EntityDataAccessor<Vector3f> ORIGIN = SynchedEntityData.defineId(ChainShot.class, EntityDataSerializers.VECTOR3);
    /** The entity it has caught and holds (-1: still flying): synced, so the chain stays drawn to it while it pulls. */
    private static final EntityDataAccessor<Integer> HELD = SynchedEntityData.defineId(ChainShot.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(ChainShot.class, EntityDataSerializers.BYTE);
    /** The Crawler whose back it hangs from (-1: none), so that it stays there as it walks. */
    private static final EntityDataAccessor<Integer> BEARER = SynchedEntityData.defineId(ChainShot.class, EntityDataSerializers.INT);

    /** Ticks a thrown chain takes to come home, and after which one nobody hauls in goes. */
    private static final int HAUL = 7, LEFT_LYING = 200;

    @Nullable private UUID target;
    private double speed = 1.2, flown, reach = ChainConfig.maxRange();
    private float damage;
    private int foldTicks, holdLeft;
    /** What the dragon whose chain it is growls when it catches a player. */
    private SoundEvent growl = ModSounds.CLUSTER_DRAGON_GROWL.get();
    /** The block it is fixed to (post or anchor), or null (crystal, dragon). */
    @Nullable private BlockPos fixedTo;
    /** The Keeper's: who threw it, where to, how many ticks it takes there, how long it has been out, and whether it is coming back. */
    @Nullable private Entity by;
    @Nullable private Vec3 thrownTo;
    private int out, age;
    /** Whom a Crawler's is after, and whether something solid is in the way. */
    @Nullable private Entity after;
    private boolean blocked;
    private boolean home;
    /** Tests: whether it has caught anything. */
    private boolean caught;

    public ChainShot(EntityType<? extends ChainShot> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /**
     * Fires a chain of {@code kind} from {@code from} at {@code target}: {@code speed} blocks a tick, {@code damage} when it
     * catches a player, who cannot glide again for {@code foldTicks}. {@code fixedTo} is the post or anchor it hangs from.
     */
    public static ChainShot fire(ServerLevel level, Kind kind, Vec3 from, Entity target, double speed, float damage, int foldTicks,
            @Nullable BlockPos fixedTo) {
        ChainShot c = new ChainShot(ModChains.CHAIN_SHOT.get(), level);
        c.setPos(from);
        c.entityData.set(ORIGIN, new Vector3f((float) from.x, (float) from.y, (float) from.z));
        c.entityData.set(KIND, (byte) kind.ordinal());
        c.target = target.getUUID();
        c.speed = speed;
        c.damage = damage;
        c.foldTicks = foldTicks;
        c.fixedTo = fixedTo;
        c.growl = DragonVoice.at(level, from.x, from.z, ModSounds.CLUSTER_DRAGON_GROWL.get());
        c.setDeltaMovement(aim(target).subtract(from).normalize().scale(speed));
        level.addFreshEntity(c);
        level.playSound(null, BlockPos.containing(from), ModSounds.CHAIN_ANCHOR_FIRE.get(), SoundSource.HOSTILE, 1.6F, 1.0F);
        return c;
    }

    /**
     * The Threshold Keeper's: thrown straight from {@code from} to {@code to} in {@code out} ticks, it stays there until it is
     * hauled in ({@link #haul}), or until {@code by} is gone. It follows nobody.
     */
    public static ChainShot cast(ServerLevel level, Entity by, Vec3 from, Vec3 to, int out) {
        ChainShot c = new ChainShot(ModChains.CHAIN_SHOT.get(), level);
        c.setPos(from);
        c.entityData.set(ORIGIN, from.toVector3f());
        c.entityData.set(KIND, (byte) Kind.KEEPER.ordinal());
        c.by = by;
        c.thrownTo = to;
        c.out = Math.max(1, out);
        level.addFreshEntity(c);
        return c;
    }

    /** The Chainbound Crawler's: out of its back at {@code after} in {@code out} ticks, following them on its way; a wall stops it short. */
    public static ChainShot lash(ServerLevel level, io.github.rowena151.endoverhaul.crawler.ChainboundCrawler by, Entity after, int out) {
        ChainShot c = cast(level, by, by.chainRoot(1.0F), aim(after), out);
        c.entityData.set(KIND, (byte) Kind.CRAWLER.ordinal());
        c.entityData.set(BEARER, by.getId());
        c.after = after;
        c.follow();
        return c;
    }

    /** Where it is bound for now, and whether something solid is in its way. */
    private void follow() {
        if (after == null || by == null) return;
        Vec3 from = by.position().add(0, by.getBbHeight() * 0.9, 0), to = aim(after);
        var hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by));
        blocked = hit.getType() != HitResult.Type.MISS;
        thrownTo = blocked ? hit.getLocation() : to;
    }

    /** A wall is between a Crawler and whom its chain is after. */
    public boolean blocked() {
        return blocked;
    }

    /** Client and server: whose back it hangs from, or null. */
    @Nullable
    public io.github.rowena151.endoverhaul.crawler.ChainboundCrawler bearer() {
        int id = entityData.get(BEARER);
        return id >= 0 && level().getEntity(id) instanceof io.github.rowena151.endoverhaul.crawler.ChainboundCrawler c ? c : null;
    }

    /** Draws a {@link #cast} chain back in, with {@code e} on it (null: empty). */
    public void haul(@Nullable Entity e) {
        if (!(level() instanceof ServerLevel) || home) return;
        home = true;
        caught = e != null;
        if (e == null) return;
        holdLeft = HAUL;
        entityData.set(HELD, e.getId());
        setPos(aim(e));
    }

    /** Out, taut where it landed, then home hand over hand; never left behind if whoever threw it is gone. */
    private void castTick(ServerLevel server) {
        if (by instanceof io.github.rowena151.endoverhaul.crawler.ChainboundCrawler c) entityData.set(ORIGIN, c.chainRoot(1.0F).toVector3f());
        Vec3 from = origin();
        if (!home) {
            follow();
            if (by == null || !by.isAlive() || ++age > LEFT_LYING) retract(server);
            else setPos(from.lerp(thrownTo, Math.min(1.0, (double) age / out)));
            return;
        }
        Vec3 back = from.subtract(position());
        double step = thrownTo.distanceTo(from) / HAUL;
        if (back.length() <= step + 0.5) discard();
        else setPos(position().add(back.normalize().scale(step)));
    }

    /** The dragon that threw it, whose voice it then is, wherever it hunts. */
    public ChainShot thrownBy(ClusterDragon d) {
        growl = DragonVoice.of(d, ModSounds.CLUSTER_DRAGON_GROWL.get());
        return this;
    }

    /** It falls slack after flying {@code blocks}, not at {@code chains.maxRange}. */
    public ChainShot reaching(double blocks) {
        reach = blocks;
        return this;
    }

    /** Still on its way: it has neither caught anything nor been drawn back. */
    public boolean flying() {
        return isAlive() && !caught && entityData.get(HELD) < 0;
    }

    /** Where a chain aims on {@code e}: its middle. */
    private static Vec3 aim(Entity e) {
        return e.position().add(0, e.getBbHeight() * 0.5, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ORIGIN, new Vector3f());
        builder.define(HELD, -1);
        builder.define(KIND, (byte) 0);
        builder.define(BEARER, -1);
    }

    public Vec3 origin() {
        Vector3f o = entityData.get(ORIGIN);
        return new Vec3(o.x, o.y, o.z);
    }

    public Kind kind() {
        return Kind.byId(entityData.get(KIND));
    }

    /** The entity it holds now, or null while it flies (either side). */
    @Nullable
    public Entity held() {
        int id = entityData.get(HELD);
        return id < 0 ? null : level().getEntity(id);
    }

    public boolean hasCaught() {
        return caught;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            // the post it is fixed to shows it: thrown open while it flies, clenched while it holds
            if (kind() == Kind.POST && level().getBlockEntity(BlockPos.containing(origin().subtract(0, 0.6, 0)))
                    instanceof io.github.rowena151.endoverhaul.block.ChainPostBlockEntity post)
                post.chainOut(level().getGameTime(), getX(), getZ(), entityData.get(HELD) >= 0);
            var crawler = bearer();
            if (crawler != null) crawler.chainIsOut();
            return;
        }
        Entity held = held();
        if (entityData.get(HELD) >= 0) {
            // holding: it rides on what it caught, drawn taut back to where it is fixed, until the pull is over
            if (held == null || !held.isAlive() || --holdLeft <= 0) {
                retract(server);
                return;
            }
            setPos(aim(held));
            return;
        }
        if (thrownTo != null) {
            castTick(server);
            return;
        }
        Entity t = target == null ? null : server.getEntity(target);
        if (t == null || !t.isAlive() || flown > reach) {
            retract(server);
            return;
        }
        Vec3 pos = position(), v = getDeltaMovement();
        Vec3 want = aim(t).subtract(pos);
        double[] d = ChainAim.turn(new double[] {v.x, v.y, v.z}, new double[] {want.x, want.y, want.z}, ChainConfig.homingDegrees());
        Vec3 dir = new Vec3(d[0], d[1], d[2]).scale(speed);
        Vec3 next = pos.add(dir);
        // cover stops it: a block in its path catches the chain and it is drawn back
        var block = server.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        AABB box = t.getBoundingBox().inflate(0.35);
        var hitT = box.clip(pos, next);
        if (box.contains(pos) || hitT.isPresent() && (block.getType() == HitResult.Type.MISS
                || hitT.get().distanceToSqr(pos) <= block.getLocation().distanceToSqr(pos))) {
            catchIt(server, t);
            return;
        }
        if (block.getType() != HitResult.Type.MISS) {
            server.playSound(null, block.getBlockPos(), ModSounds.CHAIN_RATTLE.get(), SoundSource.HOSTILE, 1.2F, 0.8F);
            retract(server);
            return;
        }
        setDeltaMovement(dir);
        setPos(next);
        flown += speed;
    }

    /** It caught {@code e}: a player is pulled down (folded, no fall damage); a dragon is chained to the anchor. */
    private void catchIt(ServerLevel server, Entity e) {
        caught = true;
        server.playSound(null, e.blockPosition(), ModSounds.CHAIN_SNAP.get(), SoundSource.HOSTILE, 1.8F, 0.8F);
        int hold;
        if (e instanceof ClusterDragon d && kind() == Kind.ANCHOR && fixedTo != null) {
            hold = ChainConfig.bindTicks();
            d.bindTo(fixedTo, hold);
        } else if (e instanceof ServerPlayer p) {
            if (damage > 0) p.hurt(io.github.rowena151.endoverhaul.entity.DeathLines.nobodys(server, "chain"), damage);
            // over a void gap a post's chain draws the player toward the post; a crystal's or the dragon's toward where it was thrown from
            io.github.rowena151.endoverhaul.domain.Grounding.chainGround(p, fixedTo != null ? fixedTo : BlockPos.containing(origin()), foldTicks, growl);
            hold = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.dragTicks();
        } else {
            retract(server);
            return;
        }
        holdLeft = Math.max(1, hold);
        entityData.set(HELD, e.getId());
        setDeltaMovement(Vec3.ZERO);
        setPos(aim(e));
    }

    /** Drawn back: a rattle, and it is gone. */
    private void retract(ServerLevel server) {
        server.playSound(null, blockPosition(), ModSounds.CHAIN_RATTLE.get(), SoundSource.HOSTILE, 0.8F, 0.8F);
        discard();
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
        return d < 160 * 160;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
