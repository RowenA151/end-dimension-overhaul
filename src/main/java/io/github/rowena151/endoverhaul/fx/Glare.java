package io.github.rowena151.endoverhaul.fx;

import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.fray.Strays;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** An Eye lets go of its light (the Shellward's, the Threshold Keeper's): one straight beam that burns the first it meets and stops there. */
public final class Glare {
    private Glare() {}

    /** Heights on a body it looks for, the best first, as shares of it. */
    private static final double[] SPOTS = {0.6, 0.85, 0.2};

    /**
     * Fires from {@code from} at {@code aim}, {@code wide} blocks either side of its middle. Whoever it burns takes {@code damage}:
     * the aim, or another who stands before them. Behind cover, or past {@code range}, nobody: it strikes the cover.
     */
    @Nullable
    public static LivingEntity fire(ServerLevel level, Mob by, Vec3 from, LivingEntity aim, double range, float damage, float wide) {
        double spot = SPOTS[0];
        boolean seen = false;
        if (by.hasLineOfSight(aim) && by.distanceTo(aim) <= range) for (double s : SPOTS)
            if (wall(by, from, on(aim, s)) == null) {
                spot = s;
                seen = true;
                break;
            }
        Vec3 to = on(aim, spot);
        LivingEntity struck = null;
        if (seen) {
            struck = Strays.between(by, from, aim);
            Player before = player(level, by, from, struck == null ? to : on(struck, SPOTS[0]), aim);
            if (before != null) struck = before;
            if (struck == null) struck = aim;
            else to = on(struck, spot = SPOTS[0]);
        } else {
            Vec3 way = to.subtract(from);
            if (way.length() > range) to = from.add(way.normalize().scale(range));
            Vec3 at = wall(by, from, to);
            if (at != null) to = at;
            // whoever stands on its way there still takes it, though its mark is safe
            struck = passed(by, from, to, aim);
            Player before = player(level, by, from, to, aim);
            if (before != null && (struck == null || before.distanceToSqr(from) < struck.distanceToSqr(from))) struck = before;
            if (struck != null) to = on(struck, spot = SPOTS[0]);
        }
        new Ray(Ray.Kind.GLARE, by.getId(), struck == null ? -1 : struck.getId(), from, to, wide, (float) spot, 1, LookConfig.RAY_HOLD.i(), LookConfig.RAY_FADE.i()).send(level);
        if (struck != null) struck.hurt(by.damageSources().indirectMagic(by, by), damage);
        return struck;
    }

    private static Vec3 on(LivingEntity e, double up) {
        return e.position().add(0, e.getBbHeight() * up, 0);
    }

    /** Where a block stops it, or null. */
    @Nullable
    private static Vec3 wall(Mob by, Vec3 from, Vec3 to) {
        var hit = by.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
    }

    /** The first creature it could hurt between {@code from} and {@code to}. */
    @Nullable
    private static LivingEntity passed(Mob by, Vec3 from, Vec3 to, LivingEntity aim) {
        for (LivingEntity e : Strays.in(by, aim, new AABB(from, to).inflate(1))) if (e.getBoundingBox().clip(from, to).isPresent()) return e;
        return null;
    }

    /** The first other player who stands in it. */
    @Nullable
    private static Player player(ServerLevel level, Mob by, Vec3 from, Vec3 to, LivingEntity aim) {
        Player first = null;
        double near = from.distanceToSqr(to);
        for (Player p : level.players()) {
            if (p == aim || !by.canAttack(p) || p.isSpectator() || p.isCreative()) continue;
            var hit = p.getBoundingBox().clip(from, to);
            if (hit.isEmpty() || from.distanceToSqr(hit.get()) >= near) continue;
            near = from.distanceToSqr(hit.get());
            first = p;
        }
        return first;
    }
}
