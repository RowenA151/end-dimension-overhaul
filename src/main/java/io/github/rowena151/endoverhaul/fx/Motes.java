package io.github.rowena151.endoverhaul.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** Motes that hang in the air belong round whoever looks at them, not on their eyes, where one is a flat white blob over the view. */
public final class Motes {
    /** Blocks from the eye within which none begins, and between which one that drifts there fades out. */
    private static final double CLEAR = 1.5, GONE = 0.5;

    private Motes() {}

    /** Whether a mote may begin at (x, y, z): in open air, and not right before somebody's eyes. */
    public static boolean room(Level level, double x, double y, double z) {
        if (!level.getBlockState(BlockPos.containing(x, y, z)).isAir()) return false;
        for (Player p : level.players()) if (p.getEyePosition().distanceToSqr(x, y, z) < CLEAR * CLEAR) return false;
        return true;
    }

    /** Whether a mote may begin anywhere in the block at {@code pos} without being right before somebody's eyes. */
    public static boolean clear(Level level, BlockPos pos) {
        AABB block = new AABB(pos);
        for (Player p : level.players()) if (block.distanceToSqr(p.getEyePosition()) < CLEAR * CLEAR) return false;
        return true;
    }

    /** How much of a mote {@code distance} blocks from the eye is seen, 0 to 1. */
    public static float near(double distance) {
        return (float) Math.clamp((distance - GONE) / (CLEAR - GONE), 0, 1);
    }
}
