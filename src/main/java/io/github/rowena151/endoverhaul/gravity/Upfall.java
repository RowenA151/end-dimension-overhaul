package io.github.rowena151.endoverhaul.gravity;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.GravityConfig;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Upfall flip fields (change plan 2026-12-20, reworked 2026-12-22): each Upfall Cluster holds a bounded field that runs the
 * way the crystal points, a round column {@code gravity.*FieldWidth} in radius and {@code *FieldLength} long; there is
 * nothing behind or beside it, and the biome never flips anything. Inside one, gravity reverses through a transient
 * {@code generic.gravity} modifier (synced to players, so the Swingline and every other reader of
 * {@link Entity#getGravity()} sees it), eased over {@code gravity.easeTicks}, and nobody rises faster than
 * {@code gravity.riseSpeed}, so a field with no ceiling over it bobs you at its top rather than flinging you at the sky.
 * Only players, the mounts they ride and those riding flip: never mobs on their own, never Void Drifters (a Drifter's rider
 * keeps the Drifter's gravity). The held Gravity Crystal flips its holder the same way.
 *
 * <p>Someone gliding on an Elytra is pulled up too, and keeps their speed: the glide itself turns over ({@link #glide}), so
 * climbing gathers speed and diving spends it, while the view stays the right way up. Touching the ceiling is their landing:
 * the wings fold and they stand on it head-down. They leave a field flying as they were, with no Slow Falling.
 *
 * <p>Leaving a field gives Slow Falling and a guarded fall: until you have stood
 * on something for {@code gravity.landTicks}, no fall counts for more than {@code gravity.guardFallCap} blocks. Runtime only: fields are found from cluster POIs at play time, nothing is baked into
 * world gen.
 */
public final class Upfall {
    private Upfall() {}

    public static final ResourceLocation MODIFIER = EndOverhaul.id("upfall");
    /** Player persistent-data flag: the Gravity Crystal holds this player flipped. */
    public static final String CRYSTAL = "endoverhaul.gravityCrystal";

    /** One crystal's field near an entity, as last looked up. */
    private record Field(BlockPos pos, Direction way, double radius, double length, double behind, boolean pushes) {
        /** Whether {@code at} lies in the field grown by {@code reach} blocks every way. */
        boolean by(Vec3 at, double reach) {
            if (shaft()) return Math.hypot(at.x - pos.getX() - 0.5, at.z - pos.getZ() - 0.5) <= radius + reach && at.y >= pos.getY() - 0.1 - reach && at.y <= pos.getY() + 0.6 + length + reach;
            return FlipMath.inField(at.x - pos.getX() - 0.5, at.y - pos.getY() - 0.5, at.z - pos.getZ() - 0.5,
                    way.getStepX(), way.getStepY(), way.getStepZ(), radius + reach, length + reach, reach);
        }

        /** Whether it is the beam in a tower's shaft ({@link Shaft}). */
        boolean shaft() {
            return pushes && way == Direction.UP;
        }

        boolean holds(Vec3 at, boolean behindToo) {
            if (shaft()) return by(at, 0);
            return FlipMath.inField(at.x - pos.getX() - 0.5, at.y - pos.getY() - 0.5, at.z - pos.getZ() - 0.5,
                    way.getStepX(), way.getStepY(), way.getStepZ(), radius, length, behindToo ? behind : 0);
        }
    }

    /** What is known of an entity that may flip (server thread only). */
    private static final class State {
        boolean flipped;
        /** Whether a beam on its side carries it ({@link Push}). */
        boolean pushed;
        /** Whether the beam that last carried it stands in a tower's shaft: that one sets it down itself. */
        boolean shaft;
        /** The fields that may reach it soon, and where, when and at which {@link #changes} they were looked up. */
        List<Field> near = List.of();
        Vec3 lookedAt;
        Level lookedIn;
        long lookedWhen;
        int lookedChanges;
        /** Its height a tick ago, for how fast it rises (a player's own motion never reaches the server). */
        double lastY = Double.NaN;
        long lastWhen;
        double rise;
        /** The game time its guarded fall began and ends (0: none), and when the Slow Falling we gave it runs out (0: none of ours). */
        long guardFrom, guardUntil, slowUntil;
        /** Ticks it has stood on something since, all told: hopping about does not keep the guard. */
        int landed;
        /** How many ticks of Slow Falling we last gave. */
        int slowFor;
        /** Until when nothing flips it ({@link #letGo}). */
        long refusedUntil;
    }

    private static final Map<Entity, State> STATES = new WeakHashMap<>();
    /** Counts crystals set and broken, so everyone looks their fields up again at once. */
    private static int changes;
    /** Blocks an entity may move before its nearby fields are looked up again. */
    private static final double LOOK_SLACK = 12;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Upfall::onTick);
        NeoForge.EVENT_BUS.addListener(Upfall::onSize);
        NeoForge.EVENT_BUS.addListener(Upfall::onFall);
        Lightness.register();
        // a respawned player keeps its entity id, and would find the dead one's state
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone e) -> STATES.remove(e.getOriginal()));
    }

    private static boolean testServer(Level level) {
        return level.getServer() instanceof net.minecraft.gametest.framework.GameTestServer;
    }

    /** Whether gravity is flipped for {@code e} now (on either side). */
    public static boolean flipped(Entity e) {
        return e instanceof LivingEntity && e.getGravity() < 0;
    }

    /**
     * Whether {@code e} hangs head-down from its flipped gravity (on either side): not while it glides, when up stays up. A
     * rider hangs only with what it rides: a boat, a Lith or a flying Elder Wyrm keeps its seats upright in any field.
     */
    public static boolean headDown(Entity e) {
        if (e.isPassenger()) return headDown(e.getRootVehicle());
        return flipped(e) && !((LivingEntity) e).isFallFlying();
    }

    /** Whether the cluster at {@code p} holds a field now: a grown one in the End, a placed one per config; whichever way it points. */
    public static boolean holdsField(Level level, BlockPos p, BlockState s) {
        if (!s.is(ModGravity.UPFALL_CLUSTER.get())) return false;
        if (level.dimension() == Level.END || testServer(level)) return true;
        return !s.getValue(UpfallClusterBlock.NATURAL) && GravityConfig.placedWorksAnywhere();
    }

    /** The field's {radius, length} in front of the cluster at {@code p}: a chandelier tip's, a grown cluster's or a placed one's, and more with veins round it. */
    public static double[] size(Level level, BlockPos p, BlockState s) {
        int span = s.getValue(UpfallClusterBlock.SPAN);
        if (span > 0) return new double[] {Push.shaft(s) ? GravityConfig.shaftFieldWidth() : GravityConfig.beamFieldWidth(), span * UpfallClusterBlock.SPAN_STEP};
        double veins = UpfallVeins.scale(level, p, s.getValue(UpfallClusterBlock.FACING));
        if (!s.getValue(UpfallClusterBlock.NATURAL)) return new double[] {GravityConfig.placedFieldWidth() * veins, GravityConfig.placedFieldLength() * veins};
        boolean prism = level.getBlockState(p.relative(s.getValue(UpfallClusterBlock.FACING).getOpposite())).is(ModGravity.UPFALL_CRYSTAL.get());
        double r = prism ? GravityConfig.prismFieldWidth() : GravityConfig.clusterFieldWidth();
        double d = prism ? GravityConfig.prismFieldLength() : GravityConfig.clusterFieldLength();
        double scale = veins;
        if (level instanceof ServerLevel sl && level.dimension() == Level.END)
            scale *= FlipMath.lifeScale(io.github.rowena151.endoverhaul.domain.Domains.life(sl, p.getX() + 0.5, p.getZ() + 0.5), GravityConfig.quietFieldShare());
        return new double[] {r * scale, d * scale};
    }

    private static Field field(Level level, BlockPos p, BlockState s) {
        double[] sz = size(level, p, s);
        Direction way = s.getValue(UpfallClusterBlock.FACING);
        // rolling ground: a grown crystal on a ceiling still holds those walking the ceiling where it rises behind the crystal
        double behind = way == Direction.DOWN && s.getValue(UpfallClusterBlock.NATURAL) ? GravityConfig.ceilingReach() : 0;
        return new Field(p.immutable(), way, sz[0], sz[1], behind, Push.pushes(s));
    }

    /** Whether the field of the cluster at {@code p} holds the point {@code at}. */
    public static boolean holds(Level level, BlockPos p, BlockState s, Vec3 at) {
        return holdsField(level, p, s) && field(level, p, s).holds(at, false);
    }

    /** Whether any working Upfall field holds {@code at}. */
    public static boolean inField(ServerLevel level, Vec3 at) {
        for (Field f : look(level, at, 0)) if (!f.pushes() && f.holds(at, false)) return true;
        return false;
    }

    /** The working fields within {@code slack} blocks of reaching {@code at}. */
    private static List<Field> look(ServerLevel level, Vec3 at, double slack) {
        List<Field> out = new ArrayList<>();
        NearPoi.within(level, ModGravity.UPFALL_POI, BlockPos.containing(at), GravityConfig.maxReach() + (int) Math.ceil(slack)).forEach(q -> {
                    if (!level.isLoaded(q)) return;
                    BlockState s = level.getBlockState(q);
                    if (holdsField(level, q, s)) out.add(field(level, q, s));
                });
        return out;
    }

    /** Looks the fields near {@code ent} up again when it has moved, time has passed or a crystal changed. */
    private static void lookUp(ServerLevel level, Entity ent, State st) {
        Vec3 at = ent.position();
        long now = level.getGameTime();
        if (st.lookedAt == null || st.lookedIn != level || st.lookedChanges != changes || now - st.lookedWhen >= GravityConfig.searchTicks()
                || at.distanceToSqr(st.lookedAt) > (LOOK_SLACK - 4) * (LOOK_SLACK - 4)) {
            st.near = look(level, at, LOOK_SLACK);
            st.lookedAt = at;
            st.lookedIn = level;
            st.lookedWhen = now;
            st.lookedChanges = changes;
        }
    }

    /** Whether a field holds {@code ent} now. */
    private static boolean held(ServerLevel level, Entity ent, State st) {
        lookUp(level, ent, st);
        Vec3 at = ent.position();
        boolean roof = false, asked = false;
        for (Field f : st.near) {
            if (f.pushes()) continue;
            if (f.holds(at, false)) return true;
            if (!st.flipped || !f.holds(at, true)) continue;
            // behind the crystal: only someone already walking the ceiling, so nobody on the island's top is ever caught
            if (!asked) {
                roof = roofOver(level, ent);
                asked = true;
            }
            if (roof) return true;
        }
        return false;
    }

    /** Whether a beam that carries players has {@code p} now; its client is told of those it is near. */
    private static boolean pushed(net.minecraft.server.level.ServerPlayer p, State st) {
        List<Push.Beam> near = List.of();
        boolean in = false;
        if (st.lookedIn == p.level()) for (Field f : st.near) {
            if (!f.pushes() || !f.by(p.position(), Push.tellWithin(f.shaft()))) continue;
            if (near.isEmpty()) near = new ArrayList<>(2);
            if (near.size() < 16) near.add(new Push.Beam(f.pos(), f.way(), (float) f.radius(), (float) f.length()));
            if (!f.holds(p.position(), false)) continue;
            in = true;
            st.shaft = f.shaft();
        }
        Push.tell(p, near);
        return in && Push.takes(p);
    }

    /** Whether something solid lies within a jump over {@code ent}'s head end. */
    private static boolean roofOver(ServerLevel level, Entity ent) {
        AABB b = ent.getBoundingBox();
        return !level.noCollision(ent, new AABB(b.minX, b.maxY, b.minZ, b.maxX, b.maxY + 3, b.maxZ));
    }

    /** Whether {@code e} is being carried by a field, or drifting down from one and not landed yet. */
    public static boolean carried(Entity e) {
        State st = STATES.get(e);
        return st != null && (st.flipped || st.pushed || st.guardUntil > 0 && e.level().getGameTime() <= st.guardUntil);
    }

    /** {@code e} loses its hold on the ceiling: no field and no crystal flips it for {@code ticks}, and it drifts down as if it had left one; whatever it rides too. */
    public static void letGo(Entity e, int ticks) {
        if (e.isPassenger()) letGo(e.getRootVehicle(), ticks);
        if (e instanceof Player p && crystalOn(p) && p.level() instanceof ServerLevel sl) GravityCrystalItem.release(sl, p);
        STATES.computeIfAbsent(e, k -> new State()).refusedUntil = e.level().getGameTime() + ticks;
    }

    /** A crystal was set or turned: everyone looks their fields up again. */
    static void changed() {
        changes++;
        UpfallVeins.forget();
    }

    /** The cluster at {@code p} is gone: everything in its field gets Slow Falling and a guarded fall, so a break is never a death. */
    public static void broken(ServerLevel level, BlockPos p, BlockState s) {
        changed();
        UpfallVeins.starve(level, p, s.getValue(UpfallClusterBlock.FACING));
        if (!holdsField(level, p, s)) return;
        Field f = field(level, p, s);
        int ticks = GravityConfig.breakSlowFall();
        Vec3 from = Vec3.atCenterOf(p), to = from.add(f.way().getStepX() * f.length(), f.way().getStepY() * f.length(), f.way().getStepZ() * f.length());
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(Math.max(f.radius(), f.behind())), e -> e.isAlive() && f.holds(e.position(), true)))
            soften(level, e, ticks);
    }

    /** Whether the Gravity Crystal holds {@code p} flipped. */
    public static boolean crystalOn(Player p) {
        return p.getPersistentData().getBoolean(CRYSTAL);
    }

    private static void onTick(EntityTickEvent.Post e) {
        Entity ent = e.getEntity();
        if (!(ent.level() instanceof ServerLevel level)) return;
        if (ent instanceof LivingEntity le && le.getAttribute(Attributes.GRAVITY) instanceof AttributeInstance g && g.getModifier(MODIFIER) != null
                && flipped(le)) le.fallDistance = Math.min(le.fallDistance, (float) GravityConfig.ceilingFallCap());
        if (ent.isPassenger()) {
            // The crystal cannot be used while riding (GravityCrystalItem), so mounting lets it go: no free flip after.
            if (ent instanceof Player p && crystalOn(p)) GravityCrystalItem.release(level, p);
            if (ent instanceof net.minecraft.server.level.ServerPlayer p && STATES.get(p) instanceof State st && st.pushed) { // whoever mounts in a beam leaves it
                st.pushed = false;
                Push.tell(p, List.of());
            }
            return;
        }
        if (ent instanceof Player p && crystalOn(p)) GravityCrystalItem.tickHeld(level, p);
        update(level, ent);
    }

    /**
     * One tick of the flip for {@code ent}, a bottom vehicle or something standing alone, and everything riding it: a
     * field check, then one step of easing. Public for tests.
     */
    public static void update(ServerLevel level, Entity ent) {
        boolean player = ent instanceof Player;
        boolean ridden = !player && ent.isVehicle() && ent.getIndirectPassengers().iterator().hasNext()
                && hasPlayer(ent);
        boolean carrying = hasModifier(ent) || ridden && anyRiderHas(ent);
        if (!player && !ridden && !carrying) return;
        State st = STATES.computeIfAbsent(ent, k -> new State());
        long now = level.getGameTime();
        if (now != st.lastWhen) {
            st.rise = now == st.lastWhen + 1 && !Double.isNaN(st.lastY) ? ent.getY() - st.lastY : 0;
            st.lastY = ent.getY();
            st.lastWhen = now;
        }
        boolean immune = ent instanceof io.github.rowena151.endoverhaul.entity.VoidDrifter
                || player && (((Player) ent).isSpectator() || ((Player) ent).getAbilities().flying);
        boolean crystal = player && crystalOn((Player) ent);
        boolean flip = !immune && (player || ridden) && (crystal || held(level, ent, st)) && now >= st.refusedUntil;
        if (ent instanceof net.minecraft.server.level.ServerPlayer p) {
            lookUp(level, p, st); // who flies past a beam sees it too
            boolean pushed = pushed(p, st);
            if (st.pushed && !pushed && !flip) soften(level, p, st.shaft ? 0 : GravityConfig.leaveSlowFall());
            st.pushed = pushed;
            if (pushed) {
                flip = false; // where a beam up meets one on its side, the one on its side takes over
                lifted(p);
                p.resetFallDistance();
            }
        }
        if (st.flipped && !flip) {
            int t = GravityConfig.leaveSlowFall();
            soften(level, ent, t);
            for (Entity r : ent.getIndirectPassengers()) soften(level, r, t);
        }
        st.flipped = flip;
        // wings opened on the way down: they carry now, and our Slow Falling would make the glide endless
        if (st.slowUntil > 0 && ent instanceof LivingEntity le && le.isFallFlying()) {
            if (ours(le, st, now)) le.removeEffect(MobEffects.SLOW_FALLING);
            st.slowUntil = 0;
        }
        if (crystalsNear(ent, st)) {
            renew(level, ent, now);
            for (Entity r : ent.getIndirectPassengers()) renew(level, r, now);
        }
        if (flip) {
            lifted(ent);
            for (Entity r : ent.getIndirectPassengers()) lifted(r);
        }
        int ticks = flip ? FlipMath.easeTicks(st.rise, GravityConfig.riseSpeed(), GravityConfig.easeTicks()) : GravityConfig.easeTicks();
        ease(ent, flip, ticks);
        for (Entity r : ent.getIndirectPassengers()) ease(r, flip, ticks);
        if (flip) return;
        land(ent, ent, st, now);
        for (Entity r : ent.getIndirectPassengers()) if (STATES.get(r) instanceof State rs) land(r, ent, rs, now);
    }

    /** A long rise is no cheating: the server's "floating too long" count starts over, or it would kick them as gravity turns back. */
    private static void lifted(Entity e) {
        if (!(e instanceof net.minecraft.server.level.ServerPlayer p) || p.connection == null) return;
        var c = (io.github.rowena151.endoverhaul.mixin.ServerGamePacketListenerAccessor) p.connection;
        c.endoverhaul$setAboveGroundTickCount(0);
        c.endoverhaul$setAboveGroundVehicleTickCount(0);
    }

    /** Called when the Gravity Crystal starts or lets go: whatever the entity was doing is forgotten, but not a guarded fall. */
    public static void forget(Entity e) {
        State st = STATES.get(e);
        if (st == null) return;
        st.flipped = false;
        st.near = List.of();
        st.lookedAt = null;
    }

    /**
     * Lets {@code e} down gently after a flip: {@code ticks} of Slow Falling, and a guarded fall (no landing counts for more
     * than {@code gravity.guardFallCap} blocks) until it next lands, for {@code gravity.guardTicks} at most. A glider gets
     * only the guarded fall. Public for tests.
     */
    public static void soften(ServerLevel level, Entity e, int ticks) {
        if (!(e instanceof LivingEntity le)) return;
        State st = STATES.computeIfAbsent(e, k -> new State());
        long now = level.getGameTime();
        st.guardFrom = now;
        st.guardUntil = now + Math.max(1, GravityConfig.guardTicks());
        st.landed = 0;
        if (ticks <= 0 || le.isFallFlying()) return;
        if (!le.hasEffect(MobEffects.SLOW_FALLING) || ours(le, st, now)) {
            st.slowUntil = Math.max(st.slowUntil, now + ticks);
            st.slowFor = ticks;
        }
        le.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, ticks, 0, false, true));
    }

    /** Whether {@code ent} is in or within {@code gravity.renewReach} blocks of a working field, as last looked up. */
    private static boolean crystalsNear(Entity ent, State st) {
        if (st.lookedIn != ent.level()) return false;
        for (Field f : st.near) if (f.by(ent.position(), GravityConfig.renewReach())) return true;
        return false;
    }

    /** Near the crystals our Slow Falling never runs low: at {@code gravity.slowFallRenewAt} of its time it starts over, and the guarded fall with it. */
    private static void renew(ServerLevel level, Entity e, long now) {
        State st = STATES.get(e);
        if (st == null || st.slowUntil <= 0 || st.slowUntil - now > st.slowFor * GravityConfig.slowFallRenewAt()) return;
        if (e instanceof LivingEntity le && ours(le, st, now)) {
            int landed = st.landed;
            soften(level, e, st.slowFor);
            st.landed = landed;
        }
    }

    /** Whether the Slow Falling {@code le} has is what we gave it, not a potion that lasts longer. */
    private static boolean ours(LivingEntity le, State st, long now) {
        MobEffectInstance has = le.getEffect(MobEffects.SLOW_FALLING);
        return has != null && st.slowUntil > 0 && has.getAmplifier() == 0 && !has.isInfiniteDuration() && now + has.getDuration() <= st.slowUntil + 20;
    }

    /**
     * Ends a guarded fall once {@code e}, or the mount that {@code stands} for it, has been down for {@code gravity.landTicks}
     * (or it ran out): what is left of our Slow Falling goes with it, so nobody walks off floating. A ledge only brushed on
     * the way down ends nothing.
     */
    private static void land(Entity e, Entity stands, State st, long now) {
        if (st.guardUntil <= 0) return;
        // the first ticks still see the ceiling it stood on as ground
        boolean down = now - st.guardFrom > 10 && !flipped(e) && (stands.onGround() || stands.isInWater());
        if (down) st.landed++;
        if (st.landed < GravityConfig.landTicks() && now < st.guardUntil) return;
        st.guardUntil = 0;
        if (down && e instanceof LivingEntity le && ours(le, st, now)) le.removeEffect(MobEffects.SLOW_FALLING);
        st.slowUntil = 0;
    }

    private static void onFall(LivingFallEvent e) {
        if (e.getEntity().level().isClientSide) return;
        // landing on a ceiling: the cap in onTick is a tick behind a fast fall
        if (flipped(e.getEntity())) e.setDistance(Math.min(e.getDistance(), (float) GravityConfig.ceilingFallCap()));
        State st = STATES.get(e.getEntity());
        if (st != null && st.guardUntil > 0 && e.getEntity().level().getGameTime() <= st.guardUntil)
            e.setDistance(Math.min(e.getDistance(), (float) GravityConfig.guardFallCap()));
    }

    /** One tick of {@code e}'s own motion, on the side that moves it (a player's client): a field lifts only so fast, and catches a fast faller. */
    public static void steady(LivingEntity e) {
        if (Push.carry(e)) return;
        Lightness.steady(e);
        if (!e.isControlledByLocalInstance() || !headDown(e) || !hasModifier(e)) return;
        Vec3 v = e.getDeltaMovement();
        double y = FlipMath.speed(v.y, GravityConfig.riseSpeed(), GravityConfig.fallBrake());
        if (y != v.y) e.setDeltaMovement(v.x, y, v.z);
    }

    /**
     * One tick of {@code e}'s glide, on the side that moves it: {@code vanilla} as it is, or while its gravity is flipped the
     * same glide upside down. {@code e} still has the speed it came into this tick with.
     */
    public static Vec3 glide(LivingEntity e, Vec3 vanilla) {
        if (!flipped(e)) return vanilla;
        Vec3 v = e.getDeltaMovement(), look = e.getLookAngle();
        double[] n = FlipMath.glide(v.x, v.y, v.z, look.x, look.y, look.z, -e.getGravity(), GravityConfig.glideRiseSpeed());
        return new Vec3(n[0], n[1], n[2]);
    }

    /**
     * How far down {@code p} must move for its box to grow to {@code height}: vanilla grows it upward from where it is, so
     * head-down on a ceiling it must sink by what the ceiling leaves no room for. Only a player's own client asks: the
     * server keeps the short box until the client's lower position arrives, or it would stand in the rock and refuse every
     * move until then.
     */
    public static double sink(Player p, float height) {
        if (p.getAttributes() == null || p.isPassenger() || !headDown(p) || !hasModifier(p)) return 0;
        double more = height - p.getBbHeight();
        if (more <= 0) return 0;
        double room = Entity.collideBoundingBox(p, new Vec3(0, more, 0), p.getBoundingBox(), p.level(), List.of()).y;
        return room >= more ? 0 : more - room + 1.0E-4;
    }

    private static boolean hasPlayer(Entity vehicle) {
        for (Entity r : vehicle.getIndirectPassengers()) if (r instanceof Player) return true;
        return false;
    }

    private static boolean hasModifier(Entity e) {
        return e instanceof LivingEntity le && le.getAttribute(Attributes.GRAVITY) instanceof AttributeInstance g && g.getModifier(MODIFIER) != null;
    }

    private static boolean anyRiderHas(Entity vehicle) {
        for (Entity r : vehicle.getIndirectPassengers()) if (hasModifier(r)) return true;
        return false;
    }

    /** One step of the modifier toward flipped or not; the fall so far is forgotten when the flip turns over. */
    private static void ease(Entity e, boolean flip, int ticks) {
        if (!(e instanceof LivingEntity le) || !(le.getAttribute(Attributes.GRAVITY) instanceof AttributeInstance g)) return;
        AttributeModifier had = g.getModifier(MODIFIER);
        double now = had == null ? 0.0 : had.amount();
        double next = FlipMath.ease(now, flip, ticks);
        if (next == now) return;
        boolean was = le.getGravity() < 0;
        g.removeModifier(MODIFIER);
        if (next != 0.0) g.addTransientModifier(new AttributeModifier(MODIFIER, next, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        if (was != le.getGravity() < 0) {
            le.resetFallDistance();
            le.refreshDimensions();
        }
    }

    /** A head-down player's eye sits near its box's bottom, on both sides. */
    private static void onSize(EntityEvent.Size e) {
        if (!(e.getEntity() instanceof Player p) || p.getAttributes() == null) return;
        if (!(p.getAttribute(Attributes.GRAVITY) instanceof AttributeInstance g) || g.getModifier(MODIFIER) == null || !headDown(p)) return;
        var size = e.getNewSize();
        e.setNewSize(size.withEyeHeight(FlipMath.flippedEye(size.height(), size.eyeHeight())));
    }
}
