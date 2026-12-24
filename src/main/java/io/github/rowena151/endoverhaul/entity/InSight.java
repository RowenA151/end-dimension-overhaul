package io.github.rowena151.endoverhaul.entity;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Whether somebody is looking at a creature. The deep is open and clear, so one that the game takes away by chance 32
 * blocks off would be seen to blink out: ask this in {@code removeWhenFarAway}, which the game only calls when it is
 * about to take the creature away, so the look costs next to nothing.
 */
public final class InSight {
    private InSight() {}

    /** Further off than this nobody sees one go, blocks. */
    private static final double FAR = 112;
    /** The cosine of half of what a screen shows across, a little over a wide field of view. */
    private static final double VIEW = 0.5;

    public static boolean of(Mob m) {
        Vec3 mid = m.getBoundingBox().getCenter();
        for (Player p : m.level().players()) {
            if (p.isSpectator() || p.distanceToSqr(m) > FAR * FAR) continue;
            Vec3 eye = p.getEyePosition(), to = mid.subtract(eye);
            if (to.normalize().dot(p.getViewVector(1)) < VIEW) continue;
            if (m.level().clip(new ClipContext(eye, mid, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }
}
