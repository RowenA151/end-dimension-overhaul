package io.github.rowena151.endoverhaul.brewer;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;

/**
 * Finds a Brewer's or an Ingestor's way to the very place it is sent to. The game's own stops a block short, and a wide body's
 * half its width short of that: too far from a wall to lean on it.
 */
final class ToTheSpot extends GroundPathNavigation {
    ToTheSpot(Mob mob, Level level) {
        super(mob, level);
    }

    @Override
    public boolean moveTo(double x, double y, double z, double speed) {
        // a path goes by the corner of the cells a body fills, not by its middle
        double corner = (int) (mob.getBbWidth() + 1) * 0.5 - 0.5;
        Path path = createPath(BlockPos.containing(x - corner, y, z - corner), 0);
        return path != null && path.canReach() ? moveTo(path, speed) : super.moveTo(x, y, z, speed);
    }

    @Override
    protected void followThePath() {
        if (mob.getBbWidth() > 2 && path.getNextNodeIndex() == path.getNodeCount() - 1) {
            var end = path.getNextEntityPos(mob);
            if (Math.max(Math.abs(end.x - mob.getX()), Math.abs(end.z - mob.getZ())) > 0.6 && Mth.abs((float) (end.y - mob.getY())) < 1) {
                doStuckDetection(getTempMobPos());
                return;
            }
        }
        super.followThePath();
    }
}
