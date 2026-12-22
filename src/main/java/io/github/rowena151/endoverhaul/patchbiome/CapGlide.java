package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.config.DuskcapConfig;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Gliding into a Duskcap's cap on an Elytra bounces you back up, still gliding (Rowen, 2026-12-22). Coming down on a cap
 * is {@link DuskcapBlock#updateEntityAfterFallOn}'s ({@link #thrown}); flying into the side of one is handled here, on
 * the player's own client, which moves them. Crouch and a cap is an ordinary block to land on.
 */
public final class CapGlide {
    private CapGlide() {}

    /** The client's own player's speed before this tick's move: a collision has already taken it by the time it can be asked for. */
    private static Vec3 before = Vec3.ZERO;
    /** How fast each glider was going up or down a tick ago, for the server to see one bounce. Server thread only. */
    private static final Map<Player, Double> CLIMB = new WeakHashMap<>();

    /** The speed a glider coming down on (or into) a cap leaves with: its way kept, thrown up by its fall or, on a shallow glide, by a share of its speed. */
    public static Vec3 thrown(Vec3 v, double bounce) {
        double up = Math.max(-v.y * bounce, Math.max(DuskcapConfig.glideBounceMin(), v.length() * DuskcapConfig.glideBounceLift()) * bounce);
        return new Vec3(v.x, up, v.z);
    }

    public static void before(PlayerTickEvent.Pre e) {
        if (e.getEntity().isLocalPlayer()) before = e.getEntity().getDeltaMovement();
    }

    public static void after(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        if (p.level() instanceof ServerLevel level) {
            seen(level, p);
            return;
        }
        if (!p.isLocalPlayer() || !p.isFallFlying() || !p.horizontalCollision || p.isSuppressingBounce()) return;
        BlockPos side = touching(p, 0.1, 0);
        if (side == null) return;
        p.setDeltaMovement(turned(before, p.getDeltaMovement(), DuskcapBlock.bounce(p.level().getBlockState(side)), touching(p, 0.1, 1.3) != null));
        p.setOnGround(false);
    }

    /**
     * The speed a glider leaves a cap's side with, from its speed before and after hitting it. A cap's edge is a flight of
     * steps: over a low one it skips on. Off a {@code wall} of cap it is turned back, but only the way it was stopped: one
     * who grazes the wall flies on along it. Public for game tests.
     */
    public static Vec3 turned(Vec3 before, Vec3 after, double bounce, boolean wall) {
        Vec3 up = thrown(new Vec3(before.x, Math.min(before.y, 0), before.z), bounce);
        double back = wall ? -DuskcapConfig.glideBounceBack() : 1;
        return new Vec3(after.x == 0 ? up.x * back : up.x, up.y, after.z == 0 ? up.z * back : up.z);
    }

    /** Flying into a cap never hurts, unless you crouch. */
    public static void soften(LivingIncomingDamageEvent e) {
        LivingEntity who = e.getEntity();
        if (e.getSource().is(DamageTypes.FLY_INTO_WALL) && !who.isSuppressingBounce() && touching(who, 0.6, 0) != null) e.setCanceled(true);
    }

    /** Server: a glider turned from falling to climbing over a cap, so it bounced: spores and a thump for everyone near. */
    private static void seen(ServerLevel level, Player p) {
        if (!p.isFallFlying()) {
            CLIMB.remove(p);
            return;
        }
        double climb = p.getKnownMovement().y; // the client's own, not the server's guess at it
        Double last = CLIMB.put(p, climb);
        if (last == null || last > 0 || climb < 0.1) return;
        BlockPos cap = touching(p, 1.0, -1.5);
        if (cap == null) return;
        p.resetFallDistance();
        DuskcapBlock.thump(level, level.getBlockState(cap), cap, p, (float) (climb * 8));
    }

    /** A bouncing cap block within {@code reach} of {@code who}, no lower than {@code from} blocks over its feet; null if there is none. */
    private static BlockPos touching(Entity who, double reach, double from) {
        AABB b = who.getBoundingBox();
        AABB in = new AABB(b.minX - reach, b.minY + from + 0.01, b.minZ - reach, b.maxX + reach, Math.max(b.maxY, b.minY + from + 0.02), b.maxZ + reach);
        for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(in.minX, in.minY, in.minZ), BlockPos.containing(in.maxX, in.maxY, in.maxZ))) {
            if (DuskcapBlock.bounce(who.level().getBlockState(q)) > 0) return q.immutable();
        }
        return null;
    }
}
