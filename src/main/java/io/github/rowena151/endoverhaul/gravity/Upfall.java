package io.github.rowena151.endoverhaul.gravity;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.GravityConfig;
import io.github.rowena151.endoverhaul.registry.ModGravity;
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
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Upfall flip fields (change plan 2026-12-20): each Upfall Cluster hanging from a ceiling holds a bounded field under it,
 * a cylinder of {@code gravity.*FieldRadius} by {@code *FieldDepth}; the biome never flips anything. Inside one, gravity
 * reverses through a transient {@code generic.gravity} modifier (synced to players, so the Swingline and every other
 * reader of {@link Entity#getGravity()} sees it), eased over {@code gravity.easeTicks}. Only players, the mounts they ride
 * and those riding flip: never mobs on their own, never Void Drifters (a Drifter's rider keeps the Drifter's gravity).
 * The held Gravity Crystal flips its holder the same way. Runtime only: fields are found from cluster POIs at play time,
 * nothing is baked into world gen.
 */
public final class Upfall {
    private Upfall() {}

    public static final ResourceLocation MODIFIER = EndOverhaul.id("upfall");
    /** Player persistent-data flag: the Gravity Crystal holds this player flipped. */
    public static final String CRYSTAL = "endoverhaul.gravityCrystal";

    /** What each flipping entity aims for, as last checked (server thread only). */
    private static final Map<Entity, Boolean> TARGET = new WeakHashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Upfall::onTick);
        NeoForge.EVENT_BUS.addListener(Upfall::onSize);
    }

    private static boolean testServer(Level level) {
        return level.getServer() instanceof net.minecraft.gametest.framework.GameTestServer;
    }

    /** Whether gravity is flipped for {@code e} now (on either side). */
    public static boolean flipped(Entity e) {
        return e instanceof LivingEntity && e.getGravity() < 0;
    }

    /** Whether the cluster at {@code p} holds a field now: hanging from a ceiling; a grown one in the End, a placed one per config. */
    public static boolean holdsField(Level level, BlockPos p, BlockState s) {
        if (!s.is(ModGravity.UPFALL_CLUSTER.get()) || s.getValue(UpfallClusterBlock.FACING) != Direction.DOWN) return false;
        if (level.dimension() == Level.END || testServer(level)) return true;
        return !s.getValue(UpfallClusterBlock.NATURAL) && GravityConfig.placedWorksAnywhere();
    }

    /** The field's {radius, depth} under the cluster at {@code p}: a chandelier tip's, a grown cluster's or a placed one's. */
    public static double[] size(Level level, BlockPos p, BlockState s) {
        if (!s.getValue(UpfallClusterBlock.NATURAL)) return new double[] {GravityConfig.placedFieldRadius(), GravityConfig.placedFieldDepth()};
        boolean prism = level.getBlockState(p.above()).is(ModGravity.UPFALL_CRYSTAL.get());
        double r = prism ? GravityConfig.prismFieldRadius() : GravityConfig.clusterFieldRadius();
        double d = prism ? GravityConfig.prismFieldDepth() : GravityConfig.clusterFieldDepth();
        double scale = 1.0;
        if (level instanceof ServerLevel sl && level.dimension() == Level.END)
            scale = FlipMath.lifeScale(io.github.rowena151.endoverhaul.domain.Domains.life(sl, p.getX() + 0.5, p.getZ() + 0.5), GravityConfig.quietFieldScale());
        return new double[] {r * scale, d * scale};
    }

    /** Whether the field of the cluster at {@code p} holds the point {@code at}. */
    public static boolean holds(Level level, BlockPos p, BlockState s, Vec3 at) {
        if (!holdsField(level, p, s)) return false;
        double[] sz = size(level, p, s);
        return FlipMath.inField(at.x - (p.getX() + 0.5), at.y - (p.getY() + 0.5), at.z - (p.getZ() + 0.5), sz[0], sz[1]);
    }

    /** Whether any working Upfall field holds {@code at}. */
    public static boolean inField(ServerLevel level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        return level.getPoiManager().getInRange(h -> h.is(ModGravity.UPFALL_POI), pos, GravityConfig.maxReach(), PoiManager.Occupancy.ANY)
                .map(q -> q.getPos()).anyMatch(q -> level.isLoaded(q) && holds(level, q, level.getBlockState(q), at));
    }

    /** The cluster at {@code p} is gone: everything in its field gets Slow Falling, so a break is never a death. */
    public static void broken(ServerLevel level, BlockPos p, BlockState s) {
        if (!holdsField(level, p, s)) return;
        double[] sz = size(level, p, s);
        AABB box = new AABB(p.getX() + 0.5 - sz[0], p.getY() + 1 - sz[1] - 1, p.getZ() + 0.5 - sz[0], p.getX() + 0.5 + sz[0], p.getY() + 1, p.getZ() + 0.5 + sz[0]);
        int ticks = GravityConfig.breakSlowFallTicks();
        if (ticks <= 0) return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive()
                && FlipMath.inField(e.getX() - p.getX() - 0.5, e.getY() - p.getY() - 0.5, e.getZ() - p.getZ() - 0.5, sz[0], sz[1] + 1)))
            e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, ticks, 0, false, true));
    }

    /** Whether the Gravity Crystal holds {@code p} flipped. */
    public static boolean crystalOn(Player p) {
        return p.getPersistentData().getBoolean(CRYSTAL);
    }

    private static void onTick(EntityTickEvent.Post e) {
        Entity ent = e.getEntity();
        if (!(ent.level() instanceof ServerLevel level)) return;
        if (ent instanceof LivingEntity le && le.getAttribute(Attributes.GRAVITY) instanceof AttributeInstance g && g.getModifier(MODIFIER) != null
                && flipped(le)) le.fallDistance = Math.min(le.fallDistance, (float) GravityConfig.flipFallCap());
        if (ent.isPassenger()) {
            // The crystal cannot be used while riding (GravityCrystalItem), so mounting lets it go: no free flip after.
            if (ent instanceof Player p && crystalOn(p)) GravityCrystalItem.release(level, p);
            return;
        }
        if (ent instanceof Player p && crystalOn(p)) GravityCrystalItem.tickHeld(level, p);
        update(level, ent);
    }

    /**
     * One tick of the flip for {@code ent}, a bottom vehicle or something standing alone, and everything riding it: a
     * field check every {@code gravity.checkTicks}, then one step of easing. Public for tests.
     */
    public static void update(ServerLevel level, Entity ent) {
        boolean player = ent instanceof Player;
        boolean ridden = !player && ent.isVehicle() && ent.getIndirectPassengers().iterator().hasNext()
                && hasPlayer(ent);
        boolean carrying = hasModifier(ent) || ridden && anyRiderHas(ent);
        if (!player && !ridden && !carrying) return;
        Boolean target = TARGET.get(ent);
        boolean immune = ent instanceof io.github.rowena151.endoverhaul.entity.VoidDrifter
                || player && (((Player) ent).isSpectator() || ((Player) ent).getAbilities().flying);
        if (target == null || (ent.tickCount + ent.getId()) % GravityConfig.checkTicks() == 0) {
            boolean now = !immune && (player || ridden) && (player && crystalOn((Player) ent) || inField(level, ent.position()));
            if (target != null && target && !now && !(player && crystalOn((Player) ent))) leaving(ent);
            target = now;
            TARGET.put(ent, now);
        }
        ease(ent, target);
        for (Entity r : ent.getIndirectPassengers()) ease(r, target);
    }

    /** Called when the Gravity Crystal lets go: the flip ends at the next check. */
    public static void forget(Entity e) {
        TARGET.remove(e);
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

    /** Leaving a field (off a spire tip, or past its edge): a short Slow Falling to land on a Drifter, a pad or a vine. */
    private static void leaving(Entity ent) {
        int t = GravityConfig.leaveSlowFallTicks();
        if (t <= 0) return;
        if (ent instanceof LivingEntity le) le.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, t, 0, false, true));
        for (Entity r : ent.getIndirectPassengers())
            if (r instanceof LivingEntity le) le.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, t, 0, false, true));
    }

    /** One step of the modifier toward flipped or not; the fall so far is forgotten when the flip turns over. */
    private static void ease(Entity e, boolean flipped) {
        if (!(e instanceof LivingEntity le) || !(le.getAttribute(Attributes.GRAVITY) instanceof AttributeInstance g)) return;
        AttributeModifier had = g.getModifier(MODIFIER);
        double now = had == null ? 0.0 : had.amount();
        double next = FlipMath.ease(now, flipped, GravityConfig.easeTicks());
        if (next == now && (had != null || !flipped)) return;
        boolean was = le.getGravity() < 0;
        g.removeModifier(MODIFIER);
        if (next != 0.0) g.addTransientModifier(new AttributeModifier(MODIFIER, next, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        if (was != le.getGravity() < 0) {
            le.resetFallDistance();
            le.refreshDimensions();
        }
    }

    /** A flipped player's eye sits near its box's bottom (its head hangs down), on both sides. */
    private static void onSize(EntityEvent.Size e) {
        if (!(e.getEntity() instanceof Player p) || p.getAttributes() == null) return;
        if (!(p.getAttribute(Attributes.GRAVITY) instanceof AttributeInstance g) || g.getModifier(MODIFIER) == null || p.getGravity() >= 0) return;
        var size = e.getNewSize();
        e.setNewSize(size.withEyeHeight(FlipMath.flippedEye(size.height(), size.eyeHeight())));
    }
}
