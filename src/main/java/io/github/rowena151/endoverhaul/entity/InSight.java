package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.HomesConfig;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Whether somebody is looking at a creature. The deep is open and clear, so one that the game takes away by chance 32
 * blocks off would be seen to blink out: ask this in {@code removeWhenFarAway}. The game calls that only when it is about
 * to take the creature away, but past its kind's own despawn distance it asks every tick: there, look now and then only.
 */
public final class InSight {
    private InSight() {}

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
