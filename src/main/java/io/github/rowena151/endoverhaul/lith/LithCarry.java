package io.github.rowena151.endoverhaul.lith;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Carries what stands on a Lith's back: each tick the Lith moves (and turns), everything standing on its parts is moved
 * by the same step and turned about its centre. The server carries mobs and items (and players without the mod, such as
 * game-test players); each client carries only its own player, as its movement is the client's to predict (the server
 * then hears the carried position in the player's own move packets, like a boat's).
 */
public final class LithCarry {
    private LithCarry() {}

    /** How far above or below a part's top an entity's feet may be and still count as standing on it. */
    static final double STAND_BELOW = 0.25, STAND_ABOVE = 0.15;

    private static final ThreadLocal<Boolean> IGNORE = ThreadLocal.withInitial(() -> false);

    /**
     * While set (the server checking a player's own move packet), Lith parts are not solid: the server's copy of a Lith
     * is a tick or two ahead of what the player's client saw, and on a climbing lane its back would otherwise look like
     * a new collision and send the player back.
     */
    public static boolean ignoringParts() {
        return IGNORE.get();
    }

    public static void ignoreParts(boolean on) {
        IGNORE.set(on);
    }

    /** The part boxes the Lith would have at {@code at} facing {@code yaw}. */
    static List<AABB> partBoxes(Lith lith, Vec3 at, float yaw) {
        List<AABB> out = new ArrayList<>();
        float g = lith.growth();
        double half = Lith.PART_SIZE * g / 2.0, h = lith.getType().getHeight() * g;
        for (LithPart p : lith.getParts()) {
            Vec3 c = lith.partCentre(p, at, yaw);
            out.add(new AABB(c.x - half, at.y, c.z - half, c.x + half, at.y + h, c.z + half));
        }
        return out;
    }

    /** Whether {@code e}'s feet rest on one of {@code parts}. */
    static boolean standsOn(Entity e, List<AABB> parts) {
        AABB b = e.getBoundingBox();
        for (AABB p : parts) {
            if (b.maxX <= p.minX || b.minX >= p.maxX || b.maxZ <= p.minZ || b.minZ >= p.maxZ) continue;
            double d = b.minY - p.maxY;
            if (d >= -STAND_BELOW && d <= STAND_ABOVE) return true;
        }
        return false;
    }

    /** Whether this side moves {@code e} itself (see the class comment). */
    static boolean carriedHere(Lith lith, Entity e) {
        if (e == lith || e instanceof LithPart || e instanceof Lith || e instanceof Projectile) return false;
        if (e.isPassenger() || e.noPhysics || e.isSpectator() || e.isRemoved()) return false;
        if (e instanceof io.github.rowena151.endoverhaul.shellless.ShelllessShulker s && s.lodgedLane() == lith.laneId()) return false;
        if (e instanceof Player p && p.getAbilities().flying) return false;
        if (lith.level().isClientSide) return e instanceof Player p && p.isLocalPlayer();
        if (e instanceof ServerPlayer sp) return !modClient(sp);
        return true;
    }

    /** A player whose client runs this mod (and so carries itself). Game-test players have no mod channels. */
    public static boolean modClient(ServerPlayer p) {
        return p.connection != null && p.connection.hasChannel(io.github.rowena151.endoverhaul.sky.SkySync.Graph.TYPE);
    }

    /**
     * Moves everything standing on the Lith's back (as it was at {@code from}, facing {@code fromYaw}) to where it now
     * is ({@code to}, {@code toYaw}). Players on the server with the mod aren't moved, but kept from being kicked for
     * "floating": standing on a Lith over the void touches no block.
     */
    static void carry(Lith lith, Vec3 from, float fromYaw, Vec3 to, float toYaw) {
        float dyaw = Mth.wrapDegrees(toYaw - fromYaw);
        Vec3 step = to.subtract(from);
        List<AABB> parts = partBoxes(lith, from, fromYaw);
        AABB around = parts.stream().reduce(AABB::minmax).orElse(lith.getBoundingBox()).inflate(0.5, 1.0, 0.5);
        for (Entity e : lith.level().getEntities(lith, around, e -> !(e instanceof LithPart))) {
            if (!lith.level().isClientSide && e instanceof ServerPlayer sp && modClient(sp)) {
                if (standsOnLoosely(e, parts)) io.github.rowena151.endoverhaul.lith.LithCarry.keepGrounded(sp);
                continue;
            }
            if (!carriedHere(lith, e) || !standsOn(e, parts)) continue;
            Vec3 rel = e.position().subtract(from);
            Vec3 turned = dyaw == 0.0F ? rel : rel.yRot(-dyaw * Mth.DEG_TO_RAD);
            Vec3 dest = to.add(turned.x, rel.y, turned.z);
            // Up or down always (it is what it stands on); sideways unless a wall is in the way (docking at a shore).
            double dy = dest.y - e.getY(), dx = dest.x - e.getX(), dz = dest.z - e.getZ();
            AABB moved = e.getBoundingBox().move(dx, dy, dz).deflate(1.0E-4);
            if (lith.level().noBlockCollision(e, moved)) e.setPos(dest.x, dest.y, dest.z);
            else e.setPos(e.getX(), dest.y, e.getZ());
            if (dyaw != 0.0F) {
                e.setYRot(e.getYRot() + dyaw);
                e.setYHeadRot(e.getYHeadRot() + dyaw);
                if (e instanceof LivingEntity l) l.yBodyRot += dyaw;
            }
            e.resetFallDistance();
        }
    }

    /** The Lith on whose back {@code p} stands, or null. */
    @Nullable
    static Lith under(Player p) {
        if (p.isPassenger() || p.isSpectator() || p.getAbilities().flying) return null;
        for (Lith l : p.level().getEntitiesOfClass(Lith.class, p.getBoundingBox().inflate(4, 1, 4)))
            if (standsOnLoosely(p, partBoxes(l, l.position(), l.getYRot()))) return l;
        return null;
    }

    private static boolean standsOnLoosely(Entity e, List<AABB> parts) {
        AABB b = e.getBoundingBox();
        for (AABB p : parts) {
            if (b.maxX <= p.minX || b.minX >= p.maxX || b.maxZ <= p.minZ || b.minZ >= p.maxZ) continue;
            double d = b.minY - p.maxY;
            if (d >= -0.6 && d <= 0.6) return true;
        }
        return false;
    }

    /** Resets the server's "floating too long" count for a player standing on a Lith. */
    public static void keepGrounded(ServerPlayer p) {
        if (p.connection != null) ((io.github.rowena151.endoverhaul.mixin.ServerGamePacketListenerAccessor) p.connection).endoverhaul$setAboveGroundTickCount(0);
    }
}
