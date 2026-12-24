package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.HomesConfig;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Whether somebody is looking at a creature. The deep is open and clear, so one that the game takes away by chance 32
 * blocks off would be seen to blink out: ask {@link #lately} in {@code removeWhenFarAway}. The game calls that only when it is about
 * to take the creature away, but past its kind's own despawn distance it asks every tick: there, look now and then only.
 */
public final class InSight {
    private InSight() {}

    /** Who was last found looked at, and when (game time). Server thread only; the dead and gone fall out by themselves. */
    private static final Map<Mob, Long> SEEN = new WeakHashMap<>();

    /**
     * Whether somebody looks at it, or did within the last {@code seenFor} ticks: one who glances aside must not find the
     * sky empty as they look back.
     */
    public static boolean lately(Mob m) {
        long now = m.level().getGameTime();
        if (of(m)) {
            SEEN.put(m, now);
            return true;
        }
        return remembered(m, now);
    }

    /** Whether somebody looked at it within the last {@code seenFor} ticks before {@code now}, as far as was noted. */
    public static boolean remembered(Mob m, long now) {
        Long last = SEEN.get(m);
        return last != null && now >= last && now - last < HomesConfig.seenFor();
    }

    /** One that stays a while after somebody looked at it. The game rarely asks about it, so once it may go it is looked at every second. */
    public interface Kept {}

    /** The game takes one away by chance once nobody was near for 600 ticks: from a little before that on, note who is seen. */
    public static void onEntityTick(EntityTickEvent.Post e) {
        if (e.getEntity() instanceof Kept && e.getEntity() instanceof Mob m && !m.level().isClientSide && m.getNoActionTime() > 570 && m.tickCount % 20 == 0) lately(m);
    }

    public static boolean of(Mob m) {
        double far = HomesConfig.seenRange(), view = Math.cos(Math.toRadians(HomesConfig.seenAngle()));
        Vec3 mid = m.getBoundingBox().getCenter();
        for (Player p : m.level().players()) {
            if (p.isSpectator() || p.distanceToSqr(m) > far * far) continue;
            Vec3 eye = p.getEyePosition(), to = mid.subtract(eye);
            if (to.normalize().dot(p.getViewVector(1)) < view) continue;
            if (m.level().clip(new ClipContext(eye, mid, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }
}
